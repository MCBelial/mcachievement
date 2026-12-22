# Releasing

Releases are cut by CI, never by hand. Two thin workflows call the shared
[MCEngine/actions](https://github.com/MCEngine/actions) workflows, so the release logic
lives in one place for every plugin in the family.

| Workflow | Runs when | What it does |
|---|---|---|
| `.github/workflows/publish.yml` | A pull request from a `release/{version}` branch merges into `master` | Checks that `{version}` is the merged `project-version`, builds and tests, publishes `mcachievement-api`, `-common`, `-bukkit` and `-tools` to GitHub Packages, then tags `v{version}`. |
| `.github/workflows/release.yml` | Publish finishes successfully | Builds `MCAchievement-{version}.jar` from `platforms/engine` and attaches it to a GitHub release for the tag, with `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` as the notes. |

An ordinary merge into `master` publishes nothing. A tag that already exists stops Publish
before it builds, so a version is never published twice.

## Cutting a release

1. On a `release/{version}` branch, set `project-version` in `gradle.properties` to
   `{version}` and add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md`.
2. Open the pull request into `master` and merge it.
3. Watch the Publish run, then the Release run it starts.

## Retrying

Both workflows also run on `workflow_dispatch`. Running Publish from `master` repeats the
version check and publishes the merged version when its tag is missing. Running Release with
a `tag` input releases an earlier tag that has no release yet.
