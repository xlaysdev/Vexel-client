# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Each release section
heading must look like `## [1.0.0]`, because the release workflow copies the
section that matches the pushed tag into the GitHub Release notes.

## [Unreleased]

### Added
- Paged, tabbed menu (Right Shift): one tab per category plus HUD, Prev/Next page buttons, sliders and
  toggles for module settings, no scrolling.
- Movement: Spider, Glide, AutoJump, Strafe, SafeWalk, ElytraFly, NoFall, NoJumpDelay, AntiWeb.
- Player: AutoEat, AutoArmor, AutoReplenish, ChestSwap, FastUse. Combat: Reach. Misc: AutoFish.
- HUD: FPS, Potion Effects, Armor Status, Inventory Viewer.
- Access transformers for LivingEntity.noJumpDelay, Entity.stuckSpeedMultiplier, Minecraft.rightClickDelay.

### Changed
- Smoother rendering: lines are drawn as pixel runs, block scans are spread over ticks, HUD text is cached.

## [1.0.0]

### Added
- Initial NeoForge client mod project for Minecraft 1.21.11.
- GitHub Actions pipeline: build and test on push and pull request, manual runs,
  JAR artifact upload, and automatic GitHub Releases for `v*` tags.
- Unit-tested startup banner helper.
