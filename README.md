# TradeCycle Finder

TradeCycle Finder is an unofficial client-side Fabric companion for the server-side [TradeCycle](https://modrinth.com/plugin/tradecycle) plugin. It automatically cycles a librarian's offers until the enchanted book, level, and optional emerald-price condition you selected appears.

[Download TradeCycle Finder on Modrinth](https://modrinth.com/project/tradecycle-finder)

## Features

- Search and select any librarian book enchantment available in your Minecraft version.
- Choose the required enchantment level.
- Save multiple enchanted-book targets and stop when any one of them appears.
- Give every saved target its own inclusive emerald range, such as **10 to 20**.
- Select whether the server/world uses villager rules from **up to 26.1** or **26.2+**.
- See the vanilla minimum and maximum emerald price for every enchantment at its maximum level.
- See the exact vanilla price range for the enchantment level currently selected.
- Configure the settings-screen and start/stop keybinds in Minecraft's Controls menu.
- On Minecraft 26.2 and later, the settings screen shows fewer enchantments per page when space is limited. The price controls and Done button stay reachable.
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
3. Select an enchantment and level, enter the minimum and maximum emerald price, then click **Add / update**.
4. Repeat for every acceptable trade and select the server/world's villager-rules version.
5. Start the search with the configured toggle key (default: `R`).
6. Keep the librarian in range. The mod stops automatically when any saved target appears; press the toggle key again to stop early.

## Emerald price guide

The selection list shows each enchantment's maximum-level base price range. Each saved target must have an inclusive minimum and maximum: a range of `10` to `20` accepts both 10 and 20 emeralds.

Examples:

- Mending I: **10-38 emeralds**
- Unbreaking III: **11-45 emeralds**
- Protection IV: **14-58 emeralds**
- Efficiency V: **17-64 emeralds**

Vanilla chooses a normal book price from `2 + 3 x level` through `6 + 13 x level`. Treasure enchantments such as Mending and Frost Walker cost twice that amount, and the final cost is capped at 64 emeralds. These are natural base ranges; discounts, demand, server plugins, datapacks, or experimental trade rebalance settings can change the price shown in an actual trade.

Minecraft 26.2 moved villager trades to data-driven definitions. The vanilla enchanted-book price formula remains the same, but TradeCycle Finder lets you select the world/server rule generation independently from the client build.

## Supported Minecraft versions

- 1.21 through 1.21.11 (individual builds)
- 26.1.x
- 26.2
- 26.3
- 26.4 and 26.4.1 (use the same 26.4 JAR)

Choose the JAR using the supported game versions on its Modrinth listing. Minecraft 1.21–1.21.5 builds require Java 21; newer game versions use the Java version required by that Minecraft release.

The search was verified with the [TradeCycle 2.1.0 server plugin](https://modrinth.com/plugin/tradecycle/version/oYCeMLy6) on Paper 58 (alpha) and Purpur 2663 (experimental) for Minecraft 26.4, and on Paper 81 (alpha) and Purpur 2668 (experimental) for Minecraft 26.4.1.

## Building

Run the Gradle build for the desired version module/configuration. Release artifacts are collected in `dist`.

## Disclaimer

This is an unofficial companion project and is not affiliated with or endorsed by the authors of TradeCycle, Mojang Studios, Microsoft, Fabric, or Modrinth. Follow the rules of the server on which you use it.

## License

TradeCycle Finder is released under the [CC0 1.0 Universal](LICENSE) license.
