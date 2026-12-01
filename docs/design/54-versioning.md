# 54: Versioning

The app gets one version number with written rules for when each part changes, one place the number lives, and a build check that keeps the number, the version code and the release record in step.
A release is a commit that changes the number, adds a section to `CHANGELOG.md` and a local tag; publishing it stays with the owner.

## Decisions

- The scheme is MAJOR.MINOR.PATCH (Semantic Versioning, semver.org).
  It is simple, tools understand it, and each part has a plain meaning for a phone app that one person uses.
- The number lives in one file, `version.properties`, with one line `VERSION_NAME=0.1.0`.
  `app/build.gradle.kts` reads it for `versionName`; nothing else repeats the number.
- `versionCode` is computed from the name as MAJOR times 10000 plus MINOR times 100 plus PATCH, so it can never fall behind or be edited by hand.
  Android needs a rising integer to allow an upgrade; this formula rises whenever the name rises, up to 99 minor and 99 patch releases per major.
- The first number is 0.1.0, not 1.0.0.
  The README says to expect rough edges, and 0.x says the same.
  The owner moves to 1.0.0 by a decision recorded in the changelog, not by a count of features.
- Debug builds add the suffix `-debug` to the name, so an installed debug build and a release build are told apart.
- Three records have three jobs: `docs/OPEN_ITEMS.md` is work still to do, `docs/TASK_LEDGER.md` is work finished, and `CHANGELOG.md` at the repository root is work that has shipped in a numbered release, written for a user of the app.
  At a release, the ledger lines added since the last tag become the new changelog section, reworded under Added, Changed and Fixed.
  The changelog holds no dates (the tag has one), no commit hashes and no process, so it carries no status and rule 5 of the owner's standards holds.
- Rejected: a Releases table inside the ledger, because the ledger would then mix finished work with shipped work.
- Rejected: a version taken from git tags alone, because a build from a fresh clone without tags would have no number.
- Rejected: a version bump on every commit, because most commits are not releases.

### When each part changes

| Part | Changes when | Examples |
|---|---|---|
| MAJOR | Before 1.0.0 it does not change; at 1.0.0 the owner declares the app stable. After that: a change that needs action from the owner, such as a stored setting or the API key that must be entered again, a higher minimum Android version, or dropping support for a Bambuddy version. | a new minimum Android release; a changed encrypted-storage format |
| MINOR | A new feature or a visible change in behavior, which is any change that needs a design. Before 1.0.0 it also covers a breaking change. | a new tab, barcode intake, a new slot rule |
| PATCH | A fix or a change with no new behavior: a wrong value, a crash, wording, a dependency update, internal clean-up. | a corrected text, a safe dependency bump |

- If a release holds several kinds of change, the highest one decides, and the lower parts reset to 0.
- A change to safety behavior (a gate, a confirmation, a command the app can send) is always at least MINOR, so it is never hidden in a patch.
- A release with no user-visible change (only docs or tests) is not released.

## Wireframe

Nothing on screen changes; the version appears in the Android app settings and in `adb` output only.

```text
 $ adb shell dumpsys package <app id> | grep version
     versionCode=100          (0.1.0)
     versionName=0.1.0-debug
```

## Flow

```mermaid
flowchart TD
  want[want a release] --> fmt["./gradlew :app:ktlintSourcesFormat :app:check"]
  fmt -- fails --> fix1["fix first; no release"]
  fmt -- passes --> list["list the finished items since the last release: ledger lines added since the last tag, git diff vLAST -- docs/TASK_LEDGER.md"]
  list -- "none that change behavior" --> stop["stop; nothing to release"]
  list -- "some" --> pick["pick the part by the table: highest kind wins"]
  pick --> edit["edit version.properties, write the new CHANGELOG.md section from those lines"]
  edit --> check["./gradlew :app:check"]
  check -- "VersionTest fails: format, missing section, version not above the last section" --> fix2[fix]
  check -- passes --> commit["commit 'Release X.Y.Z': owner asks for the commit"]
  commit --> tag["git tag -a vX.Y.Z: local; the owner approves any push or published release, rule 6"]
```

## Data flow

```mermaid
flowchart TD
  props[version.properties] -- read --> gradle[app/build.gradle.kts]
  gradle --> name["versionName, plus -debug in debug builds"]
  gradle --> code["versionCode = M*10000 + m*100 + p"]
  props -- read --> test["VersionTest: pure rules in VersionRules"]
  log[CHANGELOG.md] -- read --> test
  test --> result["fail with the reason, or pass"]
```

Facts shown: none; this design changes build metadata, not screens.

## Behavior

- `VersionRules.parse` accepts only three numbers separated by dots, each 0 to 99, with no leading zeros and no suffix.
- `VersionRules.code` gives MAJOR times 10000 plus MINOR times 100 plus PATCH.
- `VersionRules.isAbove` compares two versions part by part.
- The check fails when `version.properties` is missing or malformed, when `CHANGELOG.md` has no section for the current version, or when its newest section is not the current version.
- The check fails when the sections are not in descending order, because a repeated or lower number means a release was mislabelled.
- A change to the version without a changelog section, or a section without the version change, fails the same check.
- A section heading is `## X.Y.Z` with no date; its lines sit under `### Added`, `### Changed` or `### Fixed`.
- `VersionRules.code` is compared with the built `versionCode`, and the built name with `version.properties`, so the build script and the rule cannot drift.

## Risks

- The check cannot tell whether the bump matches the changes; the table is applied in review.
  Mitigation: the release steps list the finished items before the number is chosen.
- The changelog duplicates the wording of the ledger lines in a user-facing form; the release steps derive it from the tag diff, so it is written once per release.
- The code formula limits a major to 99 minor and 99 patch releases; the check fails above that, and the formula is changed at that time.

## Tests

- `VersionRules` is tested on small samples: a valid number, a missing part, a leading zero, a part above 99, a suffix, the code for 0.1.0 and 1.2.3, and the comparison.
- The changelog check is tested on text samples: a matching newest section, a missing section, a section out of order and a repeated section.
- The build reading `version.properties` is checked by `./gradlew :app:assembleDebug` and the name in `adb shell dumpsys package`, which is read only.
- Live check: none; no server data is read.
