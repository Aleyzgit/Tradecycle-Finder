# TradeCycle Finder

TradeCycle Finder is an unofficial client-side Fabric companion for the server-side [TradeCycle](https://modrinth.com/plugin/tradecycle) plugin. It automatically cycles a librarian's offers until the enchanted book, level, and optional emerald-price condition you selected appears.

[Download TradeCycle Finder on Modrinth](https://modrinth.com/project/tradecycle-finder)

## Features

- Search and select any librarian book enchantment available in your Minecraft version.
- Choose the required enchantment level.
- Filter the emerald price by **Any**, **Equal to (`=`)**, **Less than (`<`)**, or **Greater than (`>`)**.
- See the vanilla minimum and maximum emerald price for every enchantment at its maximum level.
- See the exact vanilla price range for the enchantment level currently selected.
- Configure the settings-screen and start/stop keybinds in Minecraft's Controls menu.
- Stop automatically and play a notification sound when a matching trade is found.
- Start or stop the search at any time with a keybind.
- Client-side only: this project does not include a server plugin.

## Requirements

### Client

- Fabric Loader
- Fabric API
- TradeCycle Finder

### Server

- The TradeCycle plugin must be installed and configured with its keyboard/offhand-swap cycling strategy enabled.

TradeCycle Finder controls the existing TradeCycle interaction. It cannot reroll villagers on a server that does not provide that functionality.

## Installation

1. Install Fabric Loader for your Minecraft version.
2. Put Fabric API and the matching TradeCycle Finder JAR in your client `mods` folder.
3. Join a server that has TradeCycle configured for keyboard/offhand-swap cycling.
4. Open **Options > Controls > Key Binds** to configure the TradeCycle Finder keys.

## Usage

1. Look at an eligible librarian.
2. Open the TradeCycle Finder settings screen (default: `F8`).
3. Search for and select an enchantment, choose its level, and optionally set an emerald-price rule.
4. Start the search with the configured toggle key (default: `R`).
5. Keep the librarian in range. The mod stops automatically when a matching offer appears; press the toggle key again to stop early.

## Emerald price guide

The selection list shows each enchantment's maximum-level base price range. After selecting a level, the exact range for that level appears above the price filter.

Examples:

- Mending I: **10-38 emeralds**
- Unbreaking III: **11-45 emeralds**
- Protection IV: **14-58 emeralds**
- Efficiency V: **17-64 emeralds**

Vanilla chooses a normal book price from `2 + 3 x level` through `6 + 13 x level`. Treasure enchantments such as Mending and Frost Walker cost twice that amount, and the final cost is capped at 64 emeralds. These are natural base ranges; discounts, demand, server plugins, datapacks, or experimental trade rebalance settings can change the price shown in an actual trade.

## Supported Minecraft versions

- 1.21 through 1.21.11 (individual builds)
- 26.1.x
- 26.2

Use the JAR that exactly matches your Minecraft version. Minecraft 1.21–1.21.5 builds require Java 21; newer game versions use the Java version required by that Minecraft release.

## Building

Run the Gradle build for the desired version module/configuration. Release artifacts are collected in `dist`.

## Disclaimer

This is an unofficial companion project and is not affiliated with or endorsed by the authors of TradeCycle, Mojang Studios, Microsoft, Fabric, or Modrinth. Follow the rules of the server on which you use it.

## License

TradeCycle Finder is released under the [CC0 1.0 Universal](LICENSE) license.
