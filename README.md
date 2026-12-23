# Vexel

A client-side NeoForge mod client for **Minecraft 1.21.11**.

| | |
|---|---|
| Minecraft | 1.21.11 |
| Loader | NeoForge 21.11.x (built against the `neo_version` in `gradle.properties`) |
| Java | 21 |
| Side | Client only |

## Install

1. Install Minecraft 1.21.11 with NeoForge 21.11.x and Java 21.
2. Download the latest `vexel-<version>.jar` from the
   [Releases](../../releases) page.
3. Put the JAR in your `.minecraft/mods` folder.
4. Launch the NeoForge 1.21.11 profile.

## Using it

Press **Right Shift** in game to open the menu. Pick a tab, click a module to switch it on or off, click
`...` next to a module for its settings, and use **Prev / Next** at the bottom to change page. Settings
are saved to `config/vexel.properties` when the menu closes. There are no per-module keybinds.

Some modules only work with the mixin layer (Freecam, FreeLook, XRay, Glow, Velocity, NoSlow, NoHurtCam).
If one of them does nothing, check `logs/latest.log` for a line about a Vexel mixin that did not apply.
XRay works best together with Fullbright.

Builds are pre-releases until they have been played in game; see the release notes for what was checked.

## Build

Everything builds on GitHub Actions; nothing has to be installed locally.

- **Every push and pull request** runs dependency resolution, compile, tests and
  packaging, then uploads the JAR as a workflow artifact (Actions tab, open the run,
  Artifacts section).
- **Manual build:** Actions tab, Build, "Run workflow".
- **Release:** push a version tag and the workflow publishes a GitHub Release with
  the JAR, version, Minecraft compatibility, build status, notes and install steps.
  You can also open Actions, choose Build, click *Run workflow* and type a version
  (for example `1.0.0-beta.1`): it builds and publishes the release without needing a tag push.

```
git tag v1.0.0
git push origin v1.0.0
```

The release notes body is taken from the matching `## [1.0.0]` section of
`CHANGELOG.md`, so update the changelog before tagging.

## Project layout

```
.github/workflows/build.yml          CI, artifact and release pipeline
src/main/java/dev/xlays/vexel/       mod sources
src/main/templates/META-INF/         neoforge.mods.toml template
src/test/java/dev/xlays/vexel/       unit tests
gradle.properties                    versions and mod identity (rename the client here)
```

## Renaming the client

Change `mod_id`, `mod_name` and `mod_group_id` in `gradle.properties`, update
`MOD_ID` in `Vexel.java`, and move the Java package to match.
