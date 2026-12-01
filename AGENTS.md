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

A release only when the user asks, at the end of a round: an annotated, signed `v<semver>` tag whose message is a
bullet changelog, pushed to GitHub; the Release workflow builds, tests, attests and publishes it. Pushing needs the
user's go.

## Commit conventions

See the `commit-messages` skill: `<area>: Subject`, brief bullet-list bodies, referencing the patch a fix regresses.
No `Co-Authored-By` or similar trailers.

## Docs

A README states what is, this file and the skills state what to do. Plans (what will or might happen, with the
reasoning) live in `.claude/plans/YYYY-MM-DD-title.md` and stay after they are applied.

Knowledge about working in this repo (a correction, a "remember" / "emlékezz", a rule for runs, commits or docs) goes
into this file or the repo's `.claude/skills/` in the same turn, never into Claude's private memory: memory is not
versioned, and other sessions and agents do not see it.
