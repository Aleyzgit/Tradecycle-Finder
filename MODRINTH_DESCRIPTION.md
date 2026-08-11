# TradeCycle Finder

**Automatically find the librarian trade you want.**

TradeCycle Finder is an unofficial client-side Fabric companion for the server-side [TradeCycle](https://modrinth.com/plugin/tradecycle) plugin. Select an enchanted book, its level, and an optional emerald-price condition; the mod then triggers TradeCycle as quickly as the server allows and stops automatically when a matching offer appears.

## What it can do

- Select any librarian book enchantment available in the installed Minecraft version
- Choose the exact enchantment level
- Filter emerald cost using **Any**, **Equal to (`=`)**, **Less than (`<`)**, or **Greater than (`>`)**
- See vanilla minimum and maximum emerald prices in the enchantment list and for the selected level
- Search enchantments by name in a simple configuration screen
- Configure both keybinds in Minecraft's standard Controls menu
- Start or stop cycling at any time
- Stop automatically and play a sound when the target trade is found

## Requirements

On the client, install:

- Fabric Loader
- Fabric API
- TradeCycle Finder

The server must run [TradeCycle](https://modrinth.com/plugin/tradecycle) with its keyboard/offhand-swap cycling strategy enabled. This mod does not contain or replace the server plugin and cannot reroll trades by itself.

## How to use

1. Look at an eligible librarian.
2. Open the settings screen (default: `F8`).
3. Select the enchantment, level, and optional emerald-price rule.
4. Start the search (default: `R`).
5. Wait while offers are cycled. The search stops automatically as soon as the requested trade appears.

Both default keys can be changed under **Options > Controls > Key Binds**.

## Emerald price guide

The list shows each enchantment's maximum-level base range, while the selected-level line updates as you change levels. For example, Mending I is 10-38 emeralds, Unbreaking III is 11-45, and Protection IV is 14-58. These are vanilla base prices before discounts, demand changes, datapacks, or server-side modifications.

## Compatibility

Separate client builds are provided for Minecraft 1.21 through 1.21.11, 26.1.x, and 26.2. Always download the file for your exact Minecraft version.

## Important

TradeCycle Finder is an unofficial companion project and is not affiliated with or endorsed by the TradeCycle authors, Mojang Studios, Microsoft, Fabric, or Modrinth. Always follow the rules of the server where you use it.
