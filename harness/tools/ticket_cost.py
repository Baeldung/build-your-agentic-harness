"""Price one Claude Code invocation at standard first-party API rates from July 26, 2026."""

import argparse
import json
from collections.abc import Iterable
from dataclasses import dataclass
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

# USD per million for uncached input, cache reads, 5-minute writes, 1-hour writes, and output.
RATE_CARD = {
    "claude-opus-4-8": ("5", "0.50", "6.25", "10", "25"),
    "claude-sonnet-5": ("2", "0.20", "2.50", "4", "10"),
}
FIVE_MINUTES = "ephemeral_5m_input_tokens"
ONE_HOUR = "ephemeral_1h_input_tokens"


@dataclass(frozen=True)
class ModelUsage:
    uncached: int
    cache_reads: int
    writes_5m: int
    writes_1h: int
    writes_unknown: int
    output: int


def token_count(value: object, field: str) -> int:
    if type(value) is not int or value < 0:
        raise ValueError(f"{field} must be a nonnegative token count")
    return value


def check_rate_scope(usage: dict) -> None:
    """Reject recorded charges and modes outside this dated token rate card."""
    if usage.get("service_tier") not in (None, "standard") or usage.get("speed") not in (None, "standard"):
        raise ValueError("Nonstandard service tier or speed has no rate in this calculator")
    if usage.get("inference_geo") not in (None, "not_available", "global"):
        raise ValueError("Regional inference has no rate in this calculator")
    if any((usage.get("server_tool_use") or {}).values()):
        raise ValueError("Server-tool charges have no rate in this calculator")


def extract_usage(lines: Iterable[str]) -> tuple[dict[str, ModelUsage], dict]:
    """Take final model totals and recover cache-write durations from assistant events."""
    results = []
    assistant_models = set()
    writes_by_message = {}
    for line in lines:
        if not line.strip():
            continue
        event = json.loads(line, parse_float=Decimal)
        if event.get("type") == "result":
            results.append(event)
        elif event.get("type") == "assistant":
            message = event["message"]
            usage = message.get("usage") or {}
            if not usage:
                continue
            model = message["model"]
            assistant_models.add(model)
            check_rate_scope(usage)
            cache = usage.get("cache_creation") or {}
            if not cache:
                continue
            if any(count for field, count in cache.items() if field not in (FIVE_MINUTES, ONE_HOUR)):
                raise ValueError(f"{model}: unsupported cache-write duration")
            if not message.get("id"):
                raise ValueError(f"{model}: missing message ID for cache writes")
            key = (model, message["id"])
            old_short, old_long = writes_by_message.get(key, (0, 0))
            short = token_count(cache.get(FIVE_MINUTES, 0), FIVE_MINUTES)
            long = token_count(cache.get(ONE_HOUR, 0), ONE_HOUR)
            writes_by_message[key] = max(old_short, short), max(old_long, long)

    if len(results) != 1 or not results[0].get("modelUsage"):
        raise ValueError("Expected one final result with modelUsage")
    result = results[0]
    final_models = result["modelUsage"]
    if missing_models := assistant_models.difference(final_models):
        raise ValueError(f"Missing final modelUsage for {', '.join(sorted(missing_models))}")

    # These tags qualify the rate card. The overlapping top-level token counts are ignored.
    check_rate_scope(result.get("usage") or {})
    if result.get("fast_mode_state") not in (None, "off"):
        raise ValueError("Fast mode has no rate in this calculator")

    model_usage = {}
    for model, totals in sorted(final_models.items()):
        if totals.get("provider", "firstParty") != "firstParty":
            raise ValueError(f"{model}: pricing is for first-party API usage")
        if totals.get("webSearchRequests", 0):
            raise ValueError(f"{model}: web-search charges have no rate in this calculator")

        observed = [counts for (name, _), counts in writes_by_message.items() if name == model]
        short = sum(five_minutes for five_minutes, _ in observed)
        long = sum(one_hour for _, one_hour in observed)
        all_writes = token_count(totals.get("cacheCreationInputTokens"), f"{model} cacheCreationInputTokens")
        unknown = all_writes - short - long
        if unknown < 0:
            raise ValueError(f"{model}: observed cache writes exceed final writes")

        model_usage[model] = ModelUsage(
            uncached=token_count(totals.get("inputTokens"), f"{model} inputTokens"),
            cache_reads=token_count(totals.get("cacheReadInputTokens"), f"{model} cacheReadInputTokens"),
            writes_5m=short,
            writes_1h=long,
            writes_unknown=unknown,
            output=token_count(totals.get("outputTokens"), f"{model} outputTokens"),
        )
    return model_usage, result


def price_usage(model: str, usage: ModelUsage) -> tuple[Decimal, Decimal]:
    """Price the unknown-duration writes at each end of the supported rate range."""
    if model not in RATE_CARD:
        raise ValueError(f"Missing rate for {model}")
    uncached, reads, writes_5m, writes_1h, output = map(Decimal, RATE_CARD[model])
    known = (
        usage.uncached * uncached
        + usage.cache_reads * reads
        + usage.writes_5m * writes_5m
        + usage.writes_1h * writes_1h
        + usage.output * output
    )
    lower = (known + usage.writes_unknown * writes_5m) / 1_000_000
    upper = (known + usage.writes_unknown * writes_1h) / 1_000_000
    return lower, upper


def build_report(model_usage: dict[str, ModelUsage], result: dict) -> str:
    prices = {model: price_usage(model, usage) for model, usage in model_usage.items()}
    report = ["Standard first-party API token estimate (2026-07-26 rates)"]
    for model, (lower, upper) in prices.items():
        cli_cost = result["modelUsage"][model].get("costUSD")
        comparison = f" (CLI USD {cli_cost:.2f})" if cli_cost is not None else ""
        report.append(f"{model}: USD {lower:.7f} to {upper:.7f}{comparison}")

    lower = sum(low for low, _ in prices.values())
    upper = sum(high for _, high in prices.values())
    report.append(f"API-equivalent range: USD {lower:.7f} to {upper:.7f}")
    cent = Decimal("0.01")
    rounded_low = lower.quantize(cent, rounding=ROUND_HALF_UP)
    rounded_high = upper.quantize(cent, rounding=ROUND_HALF_UP)
    if rounded_low == rounded_high:
        report.append(f"Rounded estimate: USD {rounded_low}")
    else:
        report.append(f"Rounded range: USD {rounded_low} to {rounded_high}")
    if (cli_total := result.get("total_cost_usd")) is not None:
        report.append(f"CLI-reported invocation cost: USD {cli_total:.2f}")
    return "\n".join(report)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, epilog="The detailed ranges are shown to seven decimal places.")
    parser.add_argument("capture", type=Path, help="stream-json capture for one invocation")
    args = parser.parse_args()
    try:
        with args.capture.open(encoding="utf-8-sig") as lines:
            model_usage, result = extract_usage(lines)
        print(build_report(model_usage, result))
    except (OSError, AttributeError, KeyError, TypeError, ValueError) as error:
        parser.exit(1, f"Cannot price this invocation: {error}\n")


if __name__ == "__main__":
    main()
