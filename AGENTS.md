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

All local runs are free to do: `./gradlew build` (needs JDK 25) or `scripts/gradle-docker.sh build` (no local JDK),
`./gradlew spotlessApply`, `scripts/smoke-test.sh build/libs/<jar>`.

A release only when the user asks, at the end of a round, and only after the e2e test below passed with the jar of
the commit to tag: an annotated, signed `v<semver>` tag whose message is a bullet changelog, pushed to GitHub; the
Release workflow builds, tests, attests and publishes it. Pushing needs the user's go.

## E2E test with a real client (agentic)

Unit tests and the smoke test never log in. Before a release, and after any change to the decision path, an agent
runs the login cases against a real Velocity with a real Minecraft client and account.

**Setup** (the user provides the client side; ask when something is missing):

- A Velocity in Docker (e.g. `itzg/mc-proxy`, `TYPE=VELOCITY`, the version of `gradle/libs.versions.toml`) with
  `online-mode = true` and the jar under test in `plugins/`, in front of a backend that accepts only the proxy (modern
  forwarding). Publish only the proxy's port, on `127.0.0.1`.
- [Prism Launcher](https://prismlauncher.org/) with an instance for the backend's Minecraft version and a Microsoft
  account the user logged in. The agent never logs in or touches the account.
- The run directory's `plugins/uuid-whitelist/players.txt` is edited directly between the cases: the plugin reads it
  at every login, no restart needed.

**One case:**

1. Make sure no game of the test instance runs (Prism starts no second game for an instance and gives no error).
2. Note the proxy log's line count, then launch straight into the server, in the background:
   `flatpak run org.prismlauncher.PrismLauncher -l <instance> -s <host:port>` (or the `prismlauncher` binary).
3. Wait (up to ~3 minutes, the client loads first) for the proxy log's verdict on the player:
   `[uuid-whitelist]: Denied at login: ...` and `has disconnected: You are not on the player list of this server.`,
   or `[server connection] <name> -> <server> has connected`, and the backend's `joined the game`.
4. Close the game: find the client's Java process by the instance path in its command line, `kill` it, and
   `kill -9` it when still alive after 20 s; a client in a world can hang in its shutdown. Close nothing else.

**Cases** (the account's UUID: the proxy logs it with the first denial, no lookup needed):

| # | `players.txt` | expected |
|---|---|---|
| E1 | missing | denied, "the player list is not usable: NoSuchFileException" |
| E2 | the account's UUID plus a line that is not a UUID | denied, "line 2: not a dashed lowercase UUID" |
| E3 | only a comment | denied, "no UUID listed" |
| E4 | only another UUID | denied, "is not listed" |
| E5 | the account's UUID | joins the backend |

Plus, without the client: an offline-mode login (e.g. `minecraft-protocol` in a `node` container) is kicked by
Velocity before the plugin ("You are not logged into your Minecraft account."), and a status ping returns no player
list. Report the cases as a table with the proxy log line of each.

## Commit conventions

See the `commit-messages` skill: `<area>: Subject`, brief bullet-list bodies, referencing the patch a fix regresses.
No `Co-Authored-By` or similar trailers.

## Docs

A README states what is, this file and the skills state what to do. Plans (what will or might happen, with the
reasoning) live in `.claude/plans/YYYY-MM-DD-title.md` and stay after they are applied.

Knowledge about working in this repo (a correction, a "remember" / "emlékezz", a rule for runs, commits or docs) goes
into this file or the repo's `.claude/skills/` in the same turn, never into Claude's private memory: memory is not
versioned, and other sessions and agents do not see it.
