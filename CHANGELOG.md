# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Each release section
heading must look like `## [1.0.0-beta.1]`, because the release workflow copies the
section that matches the pushed tag into the GitHub Release notes.

## [Unreleased]

### Added
- In-game updater: checks the rolling `latest` GitHub release on start, says so in chat and at the top of the menu, downloads the jar and installs it after the game closes (tries to relaunch with the same command line). The menu title shows the running build.
- AutoReconnect, AutoSell, Jarona (new Abilities tab, elytra + mace combo) and a scrollable block picker for BlockESP.
- New ClickGUI: movable, resizable window with open/close animation, search box, category tabs with item icons, animated switches, sliders, dropdowns, text fields, per-module keybind selector (no key bound by default), scrolling, saved position and size.
- HUD: animated module list (slides in and out, sorted by rendered width), theme gradients (Vexel, Ocean, Sunset, Mint, Rose, Mono, Rainbow), background and shadow options, font choice (default, uniform, illager, or any resource-pack font id), watermark text, and a drag-and-drop HUD editor (positions are saved).
- New HUD elements: Keystrokes, CPS, Reach Display (measurement only), World Time, Item Counter, Durability.
- New modules: AutoGG, ChatTimestamp, ScreenshotManager, AutoSort, InventoryManager, StructureFinder.
- JSON configuration with profiles (config/vexel/profiles), import/export through the clipboard, automatic backup, and recovery from a damaged file. Old vexel.properties settings are imported once.

### Changed
- AntiAFK no longer turns your camera by default (new Turn Head option).
- Modules that keep counters now reset them when switched off (AutoArmor, AutoTotem, AutoReplenish, AntiAFK).
- Per-tick, per-frame and tooltip loops only visit enabled modules.
- The old paged menu was replaced by the scrolling ClickGUI.

## [1.0.0-beta.1]

First public build. It compiles and its unit tests pass on GitHub Actions, but it has not been
played in game yet, which is why it is marked as a pre-release.

### Menu
- Press Right Shift for a tabbed, paged menu: one tab per category plus HUD, Prev / Next page
  buttons instead of scrolling, sliders and toggles for module settings. There are no per-module keybinds.
- Settings are saved to `config/vexel.properties` when the menu closes.

### Modules
- **Combat:** KillAura, Triggerbot, Reach, Velocity.
- **Movement:** Fly, Speed, Sprint, Step, FastClimb, Parkour, ReverseStep, AutoWalk, Spider, Glide,
  AutoJump, Strafe, SafeWalk, ElytraFly, NoFall, NoJumpDelay, AntiWeb, NoSlow, InventoryMove, Jesus,
  HighJump, Jetpack.
- **Render:** EntityESP, StorageESP, BlockESP, HoleESP, Tracers, Trajectories, Breadcrumbs, LogoutSpots,
  ItemHighlight, BetterTooltips, Ambience, Fullbright, Zoom, Freecam, FreeLook, XRay, Glow, NoHurtCam.
- **Player:** AutoTotem, AutoTool, AutoEat, AutoArmor, AutoReplenish, ChestSwap, FastUse, Sneak.
- **World:** AutoMine, Scaffold, Nuker, FastBreak.
- **Misc:** AutoRespawn, AutoFish, AntiAFK.
- **HUD:** Watermark, FPS, Speed, Clock, Active Modules, Coordinates, Direction, Biome, Server Info, Ping,
  Target Info, Potion Effects, Armor Status, Inventory Viewer, Last Death, Notifications.

### Technical
- Mixins for Freecam, FreeLook, XRay, Glow, Velocity, NoSlow and NoHurtCam. Their targets were checked
  against the 1.21.11 jar, and the mixin config is non-required, so a target that does not match turns
  that feature off instead of stopping the game.
- Access transformers for `LivingEntity.noJumpDelay`, `Entity.stuckSpeedMultiplier`,
  `Minecraft.rightClickDelay` and `MultiPlayerGameMode.destroyDelay`.
- Rendering and scanning are tuned to avoid frame spikes (pixel-run lines, block scans spread over ticks,
  cached HUD text).
- GitHub Actions: build, test, JAR artifact, and automatic GitHub Releases for `v*` tags; tags with a
  suffix such as `-beta.1` are published as pre-releases.
