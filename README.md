# MLobbySystem

[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE.txt)
[![Java](https://img.shields.io/badge/Java-21%2B-orange.svg)](https://adoptium.net/)
[![Paper API](https://img.shields.io/badge/Paper-1.21.11%20--%2026.3-2c2c2c.svg)](https://papermc.io/)
[![Folia](https://img.shields.io/badge/Folia-supported-brightgreen.svg)](https://github.com/PaperMC/Folia)
[![GitHub last commit](https://img.shields.io/github/last-commit/M4xi2312/LobbySystem)](https://github.com/M4xi2312/LobbySystem/commits/master)
[![GitHub issues](https://img.shields.io/github/issues/M4xi2312/LobbySystem)](https://github.com/M4xi2312/LobbySystem/issues)

A lobby (hub) plugin for Paper and Folia servers behind a BungeeCord or Velocity proxy.

## ✨ Features

* 🧭 **Server Selector** – Menu with one icon per game server, live online counts, click to join
* 🏠 **Lobby Selector** – Switch between hub servers; the hub you're on is highlighted
* 📖 **Information** – Sends clickable server links (Twitter, store, Discord, ...)
* 👀 **Player Visibility** – Show/hide other players, with a cooldown; the choice is remembered
* 🗡️ **Hub PvP** – Hold the PvP sword for 5 seconds to turn PvP on (armor is equipped), hold
  something else to turn it off again. Kills are announced with player-head icons, the loser goes
  back to spawn instead of seeing a death screen
* 🎬 **Join Title** – Big title and welcome subtitle on join
* 🦘 **Double Jump & Launchpads** – Jump again in mid-air; pressure plates fling players forward
* 🛡️ **Protection** – Adventure mode, clean inventory, no hunger, no damage outside PvP, no
  breaking/placing/dropping/moving items, no block/entity/vehicle/portal use, and the map stays as
  built (no leaf decay, melting, spreading, growing or liquid flow) - each rule can be switched off
* 🔨 **Build Mode** – `/build` switches to creative with an empty inventory; the only way to build
* 🌀 **Void Teleport** – Players falling below `void-y` go back to spawn
* 🎛️ **Configurable** – Every item, menu, slot, text (MiniMessage) and sound is in `config.yml` /
  `messages.yml`; hotbar items can be added, removed and moved freely

## 🧩 Compatibility

* ✅ Paper and Folia 1.21.11, 26.1.x, 26.2, 26.3
* ✅ BungeeCord and Velocity (uses the `BungeeCord` plugin channel for online counts and switching)
* The plugin is Java 21 bytecode; Paper/Folia 26.x itself needs Java 25

The hub PvP needs vanilla PvP to be enabled in the lobby world (the `pvp` game rule, on by default).

## 🕹️ Commands

| Command | Permission | Description |
| --- | --- | --- |
| `/spawn` | — | Teleport to the lobby spawn |
| `/setspawn` | `lobbysystem.setspawn` | Set the lobby spawn at your position |
| `/build` | `lobbysystem.build` | Toggle build mode |
| `/lobbysystem reload` | `lobbysystem.reload` | Reload `config.yml` and `messages.yml` |

## 🛠️ Building

Requires Gradle 9.8.1 (included via the wrapper) and a JDK 21+.

```bash
./gradlew build                                       # release jar (build/libs), compiled against 1.21.11
./gradlew build -PpaperApi=26.3.build.273-stable      # compatibility check against the 26.3 API (JDK 25)
./gradlew runServer -PtestVersion=26.3                # local Paper test server
./gradlew runFolia -PtestVersion=26.3                 # local Folia test server
```

## 💬 Support

If you encounter issues or have suggestions, feel free to open an issue or contribute.
