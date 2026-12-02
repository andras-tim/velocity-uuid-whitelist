# velocity-uuid-whitelist - agent instructions

## Repo overview

A Velocity proxy plugin: only the account UUIDs in `plugins/uuid-whitelist/players.txt` get in, and every error denies.
Public repo, MIT; the README is the user documentation.

- `src/main/java/.../PlayerList.java`: reads and validates the list (strict: one bad line rejects the whole list)
- `src/main/java/.../UuidWhitelistPlugin.java`: the Velocity event handlers
- `src/main/resources/velocity-plugin.json`: the plugin descriptor, `${version}` filled in by the build
- `src/test/`: JUnit tests; `scripts/smoke-test.sh`: loads the built jar into a real Velocity
- `gradle/libs.versions.toml`: every version; `config/spotbugs/exclude.xml`: SpotBugs exceptions, each with a reason
- `.github/`: CI, CodeQL, the tag-driven release, Dependabot

## Rules

- **Fail closed is the product.** Any change keeps it: an error, an exception, a missing or invalid list, or an
  unknown state denies. A handler that throws leaves Velocity's event allowed, so every handler catches and denies.
  A change to the decision path comes with a test for its failure case.
- **No suppressions to make the build pass:** fix the Error Prone, NullAway or SpotBugs finding; an exception in
  `config/spotbugs/exclude.xml` or a `@SuppressWarnings` needs a comment with the reason.
- **No new runtime dependency:** the jar carries only its own classes; Velocity provides the rest.
- **Actions stay pinned** to a commit SHA with the version as a comment.

## Running

`./gradlew build` (needs JDK 25) or `scripts/gradle-docker.sh build` (no local JDK), `./gradlew spotlessApply`,
`scripts/smoke-test.sh build/libs/<jar>`.

A release is an annotated, signed `v<semver>` tag whose message is a bullet changelog, made only after the e2e test
below passed with the jar of the commit to tag; the Release workflow builds, tests, attests and publishes it.

## E2E test with a real client

Unit tests and the smoke test never log in. Before a release, and after any change to the decision path, the login
cases run against a real Velocity with a real Minecraft client and account:

- A Velocity (e.g. `itzg/mc-proxy`, `TYPE=VELOCITY`, the version of `gradle/libs.versions.toml`) with
  `online-mode = true` and the jar under test in `plugins/`, in front of a backend that accepts only the proxy (modern
  forwarding).
- A Minecraft client logged in with a real account, joining the proxy once per case.
- `plugins/uuid-whitelist/players.txt` of the run directory is edited between the cases: the plugin reads it at every
  login, no restart needed. The account's UUID is in the proxy log with the first denial.
- The verdict is in the proxy log: `[uuid-whitelist]: Denied at login: ...` and `has disconnected: You are not on the
  player list of this server.`, or `[server connection] <name> -> <server> has connected` and the backend's join.

| # | `players.txt` | expected |
|---|---|---|
| E1 | missing | denied, "the player list is not usable: NoSuchFileException" |
| E2 | the account's UUID plus a line that is not a UUID | denied, "line 2: not a dashed lowercase UUID" |
| E3 | only a comment | denied, "no UUID listed" |
| E4 | only another UUID | denied, "is not listed" |
| E5 | the account's UUID | joins the backend |

Plus, without the client: an offline-mode login (e.g. `minecraft-protocol` in a `node` container) is kicked by
Velocity before the plugin ("You are not logged into your Minecraft account."), and a status ping returns no player
list.

## Commit conventions

See the `commit-messages` skill: `<area>: Subject`, brief bullet-list bodies, referencing the patch a fix regresses.
No `Co-Authored-By` or similar trailers.
