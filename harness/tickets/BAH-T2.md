# BAH-T2: Type the JiraLite configuration surface

## Intent
Introduce a typed @ConfigurationProperties class for the jiralite.* settings and
migrate the existing JWT bindings (secret and expiration) onto it, so
configuration is bound in one place instead of scattered @Value injections.

Boundaries:
- Migrate only the JWT keys already bound today. Add no new configuration knobs.
- Keep the jiralite.* names and namespace unchanged.
- Preserve behavior exactly: this is a structural change, not a behavioral one.

## Completion checks
- JWT secret and expiration are read from a typed @ConfigurationProperties class.
- No @Value bindings remain for the migrated JWT keys.
- The existing test suite passes unchanged.
- Tokens issued and parsed after the change behave exactly as before.
