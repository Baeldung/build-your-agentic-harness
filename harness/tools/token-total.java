///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 25

import java.nio.file.*;
import java.util.List;
import java.util.regex.*;
import java.util.stream.Stream;

class TokenTotal {

    static final Path RUNS = Path.of("harness", "runs");
    static final Pattern TOKENS = Pattern.compile("^Metrics:.*estimated tokens (\\d+)", Pattern.MULTILINE);

    public static void main(String[] args) throws Exception {
        if (!Files.isDirectory(RUNS)) {
            System.err.println("FAIL: harness/runs not found, run this from the repo root");
            System.exit(1);
        }
        List<Path> runFolders;
        try (Stream<Path> entries = Files.list(RUNS)) {
            runFolders = entries.filter(Files::isDirectory).sorted().toList();
        }
        int counted = 0;
        long total = 0;
        for (Path folder : runFolders) {
            String run = folder.getFileName().toString();
            Path log = folder.resolve("run-log.md");
            if (!Files.isRegularFile(log)) {
                System.out.printf("%-8s no run log%n", run);
                continue;
            }
            Matcher metrics = TOKENS.matcher(Files.readString(log));
            if (!metrics.find()) {
                System.out.printf("%-8s no metrics footer%n", run);
                continue;
            }
            long tokens = Long.parseLong(metrics.group(1));
            total += tokens;
            counted++;
            System.out.printf("%-8s %d%n", run, tokens);
        }
        System.out.printf("%n%d of %d runs counted, estimated tokens %d%n", counted, runFolders.size(), total);
    }
}
