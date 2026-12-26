<div align="center">

# CurseResonance

**Curse resonance and debuff synergy engine for PaperMC servers.**

Players suffer amplified effects when matching debuffs or cursed equipment align, forming combos and chain reactions.
Every message, menu entry, visual cue, and balance value is configurable, with optional WorldGuard region flags and PlaceholderAPI stats.

[![Platform](https://img.shields.io/badge/platform-PaperMC-ED8106?style=flat-square)](#requirements)
[![Minecraft](https://img.shields.io/badge/minecraft-1.20%20--%2026.3-4C9A2A?style=flat-square)](#requirements)
[![Java](https://img.shields.io/badge/java-17%2B%20-orange?style=flat-square&logo=openjdk&logoColor=white)](#requirements)
[![Version](https://img.shields.io/badge/version-1.0.0-blue?style=flat-square)](#building)
[![License](https://img.shields.io/badge/license-MIT-lightgrey?style=flat-square)](#license)

[Features](#features) · [Requirements](#requirements) · [Installation](#installation) · [Commands](#commands) · [Configuration](#configuration) · [Resonances](#resonances) · [Building](#building)

</div>

CurseResonance is a standalone PvP resonance plugin for PaperMC **1.20+**. It evaluates active potion effects and cursed gear in real time, prevents recursive trigger loops, enforces per-region WorldGuard rules, and keeps feedback clean with cooldown-controlled action bars, boss bars, and optional titles.

## Features

| Area | Details |
|:-----|:--------|
| Resonance engine | Event-driven evaluation for potion effects (`ADDED`, `CHANGED`, `REMOVED`, `CLEARED`) with equipment checks for cursed armor sets |
| 15 resonances | 13 potion-based and 2 equipment-based resonances with consistent combo, chain, and WorldGuard scaling |
| Chain system | Configurable multi-step sequences that grant bonus damage and duration multipliers to follow-up resonances |
| Combo & stacking | Per-resonance combo stacks, post-activation immunity windows, and capped multi-resonance stacking damage |
| Anti-spam display | Action bar, boss bar, optional chat messages, and optional titles with independent cooldowns |
| Counter items | Soul Shield, Purification Totem, Anti-Resonance Potion, and Soul Totem identified via `PersistentDataContainer` |
| PvP integration | Recent-attacker tracking for Soul Drain healing, optional shared resonance damage, and kill bonus commands |
| Interface | YAML-driven overview menu (`/cr gui`) showing all 15 resonances with live admin toggles |
| Statistics | Persistent YAML stats tracking received, triggered, max combo, chains, kills, deaths, and per-resonance counts |
| Integrations | Optional WorldGuard custom flags (`cr-resonance`, `cr-damage-multiplier`) and PlaceholderAPI expansion |

## Requirements

| Component | Requirement |
|:----------|:------------|
| Server | Spigot, Paper, or Purpur **1.20+** (Folia is not supported yet) |
| Java | **17 or newer** |
| Optional | WorldGuard and PlaceholderAPI |

### Optional plugins

| Plugin | Integration |
|:-------|:------------|
| [WorldGuard](https://enginehub.org/worldguard/) | Registers and enforces `cr-resonance` (allow/deny) and `cr-damage-multiplier` (numeric scaling) |
| [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) | Registers the `curseresonance` expansion for player statistics |

## Installation

1. Build `CurseResonance-1.0.0.jar` from source or download it from your release artifacts.
2. Place the jar inside the server's `plugins/` directory.
3. Start the server to generate `config.yml`, `messages.yml`, and `gui.yml` under `plugins/CurseResonance/`.
4. Adjust settings, messages, or menu layout as needed.
5. Run `/cr reload` to apply changes without restarting.

## Commands

The main command is `/curseresonance`, with aliases `/cr`, `/curse`, and `/resonance`.

| Command | Description | Permission |
|:--------|:------------|:-----------|
| `/cr help` | Show available commands | None |
| `/cr info` | List all resonances and triggers | `curseresonance.info` |
| `/cr gui` | Open the resonance overview menu | `curseresonance.gui` |
| `/cr stats [player]` | Show player statistics | `curseresonance.stats` (`stats.others` for others) |
| `/cr test <resonance\|clear> [player]` | Trigger a test resonance or clear active state | `curseresonance.test` |
| `/cr give <item> [player]` | Give a counter item (`soulshield`, `purification`, `antipotion`, `soultotem`) | `curseresonance.give` |
| `/cr reload` | Reload `config.yml`, `messages.yml`, and `gui.yml` | `curseresonance.reload` |

## Menus

`/cr gui` opens a configurable 54-slot overview menu defined in `plugins/CurseResonance/gui.yml`. All 15 resonances are displayed with their trigger, effect, cooldown, combo cap, and live status. Administrators with `curseresonance.admin` can click any resonance tile to toggle it on or off and immediately re-evaluate online players.

## Permissions

| Permission | Default | Description |
|:-----------|:-------:|:------------|
| `curseresonance.use` | `true` | Grants `info` and `stats` |
| `curseresonance.info` | `true` | View resonance list |
| `curseresonance.stats` | `true` | View personal statistics |
| `curseresonance.stats.others` | `op` | View statistics for other players |
| `curseresonance.gui` | `op` | Open the overview menu |
| `curseresonance.test` | `op` | Run test triggers |
| `curseresonance.give` | `op` | Give counter items |
| `curseresonance.reload` | `op` | Reload plugin configuration |
| `curseresonance.bypass` | `false` | Bypass resonances when explicitly granted |
| `curseresonance.admin` | `op` | Grants all administrative permissions |
| `curseresonance.*` | `op` | Grants all plugin permissions |

## Configuration

| File | Purpose |
|:-----|:--------|
| `config.yml` | World allowlist, timings, notifications, visuals, mechanics, PvP, counter items, and per-resonance settings |
| `messages.yml` | All player-facing text including prefix, commands, resonance names/triggers/effects, chains, stats, and items |
| `gui.yml` | Menu title, size, filler, static buttons, lore template, slots, and materials |

`config.yml` groups all controls into clean sections:

| Section | Purpose |
|:--------|:--------|
| `general` | Allowed worlds, evaluation delays, cleanup interval, global cooldown, and debug toggle (`false` by default) |
| `notifications` | Independent toggles and cooldowns for chat, action bar, boss bar, and titles |
| `visuals` | Particle intensity, spiral combo toggle, sound volume cap, and screen-pulse thresholds |
| `mechanics` | Combo stacking, post-trigger immunity, multi-resonance stacking, and chain definitions |
| `pvp` | Attacker tracking window, shared damage, and kill bonus commands |
| `counter-items` | Material, custom model data, cooldown, duration, and resurrection heal values |
| `resonances.<key>` | Enabled toggle, cooldown, boss bar color, particle, sound, and effect parameters |

All text in `messages.yml` and `gui.yml` supports legacy `&0`-`&f` color codes as well as `&#RRGGBB` and `<#RRGGBB>` hex colors.

### WorldGuard flags

When WorldGuard is installed, CurseResonance registers two custom flags during `onLoad()`:

| Flag | Type | Default | Behavior |
|:-----|:-----|:-------:|:---------|
| `cr-resonance` | State (`allow`/`deny`) | `allow` | Setting `deny` prevents new activations and deactivates active resonances in the region |
| `cr-damage-multiplier` | Double | `1.0` | Multiplies all resonance and stacking damage inside the region (e.g. `0.5` or `1.5`) |

Example usage:

```text
/rg flag spawn cr-resonance deny
/rg flag pvp_arena cr-damage-multiplier 1.25
```

## Resonances

| Key | Trigger | Effect |
|:----|:--------|:-------|
| `total-decay` | Poison + Wither | Decaying damage over time based on max health |
| `despair` | Armor with Curse of Vanishing + Curse of Binding | Mining Fatigue and Weakness |
| `endless-haunting` | Blindness + Slowness + Weakness | Nausea and Hunger |
| `destructive-darkness` | Darkness + Mining Fatigue | Health-scaled damage and Unluck |
| `frozen-soul` | Slowness + Mining Fatigue | Amplified Slowness and suppressed jump |
| `toxic-corruption` | Poison + Hunger | Venom damage and intensified Hunger |
| `void-erosion` | Levitation + Wither | Cancels Levitation, deals damage, pulls downward |
| `cursed-flame` | Weakness without Fire Resistance | Ignites target and deals bonus burn damage |
| `nightmare-prison` | Blindness + Nausea + Darkness | Heavy Slowness and Mining Fatigue |
| `blood-curse` | Wither + Weakness + Hunger | Blood damage and reduced incoming healing |
| `frozen-abyss` | Slowness + Darkness | Roots target briefly and deals frost damage |
| `soul-drain` | Wither + Blindness | Drains health and heals recent attacker |
| `cursed-armor` | Full cursed armor set (4 pieces) | Reflects melee damage back while increasing damage taken |
| `venomous-lethargy` | Poison + Slowness | Toxic damage, Weakness, and Slowness |
| `shattered-mind` | Weakness + Nausea | Blindness, Mining Fatigue, and optional Darkness |

### Default chains

| Key | Sequence | Effect |
|:----|:---------|:-------|
| `cascade-of-death` | `total-decay` → `blood-curse` | `EXPLOSION` |
| `frozen-nightmare` | `frozen-abyss` → `nightmare-prison` | `FREEZE` |
| `soul-corruption` | `soul-drain` → `toxic-corruption` | `POISON_CLOUD` |
| `void-flame` | `void-erosion` → `cursed-flame` | `FIRE_TRAIL` |
| `ultimate-despair` | `despair` → `endless-haunting` → `blood-curse` | `WITHER_STORM` |

## Counter Items

| Item | ID | Behavior |
|:-----|:---|:---------|
| Soul Shield | `soulshield` | Automatically blocks one incoming resonance when in inventory |
| Purification Totem | `purification` | Right-click to cleanse negative effects and stop active resonances |
| Anti-Resonance Potion | `antipotion` | Right-click to grant temporary resonance immunity |
| Soul Totem | `soultotem` | Right-click to cleanse debuffs; also revives on death with configured heal and debuff clear |

## PlaceholderAPI

When PlaceholderAPI is installed, the following placeholders are registered automatically:

| Placeholder | Description |
|:------------|:------------|
| `%curseresonance_total_triggered%` | Resonances triggered against other players |
| `%curseresonance_total_received%` | Resonances received by the player |
| `%curseresonance_most_triggered%` | Most frequently triggered resonance key |
| `%curseresonance_current_combo%` | Most recent combo level |
| `%curseresonance_max_combo%` | Highest combo achieved |
| `%curseresonance_kills_with_resonance%` | PvP kills involving recent resonance damage |
| `%curseresonance_deaths_by_resonance%` | Deaths involving recent resonance damage |
| `%curseresonance_chains_triggered%` | Chain resonances triggered |
| `%curseresonance_resonance_<key>_count%` | Trigger count for a specific resonance key |

## Building

```bash
mvn clean package
```

The compiled jar is written to `target/CurseResonance-1.0.0.jar`.

## Support

Include your server software and version (Paper 1.20–26.3), Java version, CurseResonance version, and the relevant excerpt from `logs/latest.log` when reporting issues.

## License

CurseResonance is released under the MIT License.
