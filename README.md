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

Press **Right Shift** in game to open the menu (Right Shift again, or Esc, closes it). Pick a category tab
or type in the search box. Click a module to switch it on or off; right-click it, or click the arrow, to open
its settings (sliders, switches, dropdowns, text fields and an optional keybind; no key is bound by default).
Drag the title bar to move the window and the bottom-right corner to resize it. The **HUD** tab holds the
theme, font and watermark settings, every HUD element, and *Edit HUD layout*, where you drag elements into
place. The **Config** tab manages profiles (`config/vexel/profiles/*.json`), copies the current settings to
the clipboard as JSON and imports them back. Settings are saved when the menu closes; a damaged file is
moved aside and the last good backup is used.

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
