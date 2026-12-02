# velocity-uuid-whitelist

A [Velocity](https://papermc.io/software/velocity) proxy plugin that lets in only the players whose account UUID is
on a list, and **fails closed**: when the list is missing, unreadable, empty or has a single invalid line, or anything
goes wrong, nobody gets in.

Many whitelist plugins fail open: a missing config, a database that does not open, or an event handler that throws
leaves Velocity's login event in its default, allowed state. This one is small on purpose (two classes, no
dependencies beyond the Velocity API), so the whole decision path can be read in a few minutes.

## How it works

- **The list:** `plugins/uuid-whitelist/players.txt`, one UUID per line in its dashed lowercase form; `#` starts a
  comment, blank lines are skipped. UUIDs, not names: a name is not verified before the Microsoft login, a UUID after
  it is.
- **When:** on `LoginEvent`, after the Microsoft account check, at the lowest priority, so it runs last and no other
  plugin can turn a denial back into an allow. A second check on `ServerPreConnectEvent` keeps a player that got past
  the login off every backend server.
- **Fails closed:** every error, including an unexpected exception, ends in a denial.
- **No restart:** the file is read at every check, so an edit applies at the next login.
- **Leaks nothing:** every denied player gets the same kick text; the reason is only in the proxy log.

```text
# players.txt
069a79f4-44e9-4726-a5be-fca90e38aaf5  # Notch
```

The UUID of a name: `https://api.mojang.com/users/profiles/minecraft/<name>` (`id`, add the dashes), or the proxy
log: a denied player is logged with the UUID.

Use it with `online-mode = true`: in offline mode a UUID is derived from the name the client sends, so anyone can
claim it.

## Install

1. Download `velocity-uuid-whitelist-<version>.jar` from the [releases](../../releases) and check it:
   `sha256sum -c velocity-uuid-whitelist-<version>.jar.sha256`, or the build provenance:
   `gh attestation verify velocity-uuid-whitelist-<version>.jar -R andras-tim/velocity-uuid-whitelist` (gh 2.49+).
2. Put it into Velocity's `plugins/` directory.
3. Write `plugins/uuid-whitelist/players.txt`. Until it exists, everyone is denied.

## Compatibility

| plugin | Velocity | Java |
|---|---|---|
| 1.x | 4.3.x | 25 |

CI builds against the Velocity API of `gradle/libs.versions.toml` and runs a smoke test in the latest build of that
Velocity version.

## Build

```sh
./gradlew build                     # needs JDK 25
scripts/gradle-docker.sh build      # the same in a JDK container, for a machine without a JDK
```

`build` compiles with [Error Prone](https://errorprone.info/) and [NullAway](https://github.com/uber/NullAway), runs
the tests, [Spotless](https://github.com/diffplug/spotless) (google-java-format) and
[SpotBugs](https://spotbugs.github.io/); any finding fails it. `./gradlew spotlessApply` fixes the formatting. The jar
lands in `build/libs/`; `scripts/smoke-test.sh <jar>` starts a real Velocity with it.

## License

[MIT](LICENSE)
