![Coinage banner](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/coinage-banner.webp)

<p align="center" style="text-align: center;">
  <a href="https://modrinth.com/mod/coinage-poke097"><img src="https://img.shields.io/badge/Modrinth-79501D?style=for-the-badge&amp;logo=modrinth&amp;logoColor=FFE6A1" alt="Modrinth" height="28"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/coinages"><img src="https://img.shields.io/badge/CurseForge-79501D?style=for-the-badge&amp;logo=curseforge&amp;logoColor=FFE6A1" alt="CurseForge" height="28"></a>
  <a href="https://github.com/BareMinimumStudios/coinage/stargazers"><img src="https://img.shields.io/github/stars/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Stars&amp;labelColor=38281B&amp;color=8B591C" alt="Stars" height="28"></a>
  <a href="https://github.com/BareMinimumStudios/coinage/forks"><img src="https://img.shields.io/github/forks/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Forks&amp;labelColor=38281B&amp;color=8B591C" alt="Forks" height="28"></a>
  <a href="https://github.com/BareMinimumStudios/coinage/issues?q=is%3Aissue%20is%3Aopen"><img src="https://img.shields.io/github/issues-raw/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Open%20issues&amp;labelColor=38281B&amp;color=8B591C" alt="Open issues" height="28"></a>
</p>

**Minecraft 1.21.1 and 26.3 · Fabric and NeoForge · Client and server**

[Documentation](https://github.com/BareMinimumStudios/coinage#readme) · [Source code](https://github.com/BareMinimumStudios/coinage) · [Discord](https://discord.gg/pcRw79hwey) · [Ko-fi](https://ko-fi.com/pokesmells)

Coinage gives your world a physical currency and places to spend it. Pick up coins from loot or eligible mobs, carry them in your purse, and trade with merchants or other players.

## Coins and purses

- **Bronze, silver, gold, and platinum.** Each coin tier stacks to 100. By default, 100 coins equal one coin of the next tier. Servers can adjust those rates.
- **A purse for every player.** Press **B**, use the inventory button, or run `/coinage purse`. Use the walnut-and-gold popup to withdraw coins or bundle money into bags. Use `/coinage pay` when player payments are enabled.
- **Optional automatic collection.** Run `/coinage autocollect toggle` to send picked-up coins directly to your purse.
- **Piggy banks and money bags.** Store spare change or carry a fixed amount in a bag. If the server drops purse money on death, compatible versions of You're in Grave Danger and GraveStone Mod can capture the dropped bag.

## Run a shop

A **shop** sells your stock. A **pawn shop** buys goods from visitors and puts them in a separate register. Set a coin price or ask for an item in exchange. Customers can see what’s available and check the total for one trade, a stack or the largest order they can afford.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp" width="49%" alt="Shop selling items"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp" width="49%" alt="Bulk order with the total in coins"></a></p>

### Pick a display

Sneak and use a shop in the air to choose a design before placing it. A counter holds multiple offers. For one product, choose a merchant crate, angled glass case, two-tier shelf, hanging hook, market blanket or window sill. Preview the display, turn it around and change the finish in **Manage → Display**. Cases, shelves and hooks have 11 wood finishes. Blankets come in 16 colors.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/33-merchant-crates.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/33-merchant-crates.webp" width="49%" alt="Merchant crates with quantity and price tags"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/32-chain-hook.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/32-chain-hook.webp" width="49%" alt="Hanging shop hook on a chain"></a></p>

### Name your shop and reuse offers

Open **Settings → Shop tools** to name your shop, copy offers between counters and check earnings after staff pay. Pawn shops show spending instead. Item trades have their own count.

### Manage stock and hire staff

- **Stock alerts** warn you when three or fewer trades remain or an offer runs out. Only the owner sees a full register warning. Hide floating icons in Fzzy Config under **Shop icons**.
- **Contracts** let you hire a clerk, stockkeeper or manager. Have the applicant craft a contract with paper and an ink sac, sign it and give it to you. Hold it and open **Staff** to set a role, daily wage or commission.
- **Shop controls** let you review the last nine orders, restock, collect payments and enable hoppers. Operators can also provide unlimited stock or funds.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp" width="49%" alt="Funding a pawn shop"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp" width="49%" alt="Collecting purchased goods from the register"></a></p>

## Set prices across the server

Enable **Shop market** in Fzzy Config. Operators can open any shop’s **Market** tab to enroll it. Open **Manage prices** or run `/coinage market` to search for an item and set its price across participating shops.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/36-market-manager.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/36-market-manager.webp" width="49%" alt="Operator price list"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/37-market-price.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/37-market-price.webp" width="49%" alt="Minimum, base and maximum price for carrots"></a></p>

- **Fixed** keeps the same price per item. Four apples at seven bronze each cost 28 bronze.
- **Dynamic** follows supply and demand within your limits. With a minimum of three, a base of five and a maximum of eight bronze, four carrots start at 20 bronze and stay between 12 and 32.
- **Limits only** lets owners set the base within server bounds. Pack makers can enter a range such as `3..8` in **Market Manager prices**.

Choose **History** on an item in Market Manager to compare recent prices and bundle sizes. Fixed and dynamic rules lock the coin price while owners control quantity. Leaving the market restores previous prices. Barter stays separate. The market resets every two hours of game time by default.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/38-market-lock.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/38-market-lock.webp" width="49%" alt="Locked price in the shop owner’s editor"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/35-dynamic-prices.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/35-dynamic-prices.webp" width="49%" alt="Coin and item offers in a participating shop"></a></p>

## Trade with villagers and NPCs

Villagers and wandering traders show **You pay** and **You get** with coin icons and counts. Pay from your purse on eligible trades. Easy NPC can open a named shop by command or use shared market prices in its own trading screen. Pack makers can customize merchant offers and coin drops with datapacks.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/05-villager-purse.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/05-villager-purse.webp" width="49%" alt="Purse open during a villager trade"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/06-easynpc-trading.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/06-easynpc-trading.webp" width="49%" alt="Easy NPC trading with coin prices"></a></p>

[Shop guide and operator commands](https://github.com/BareMinimumStudios/coinage/blob/main/docs/shop-management.md) · [Full screenshot gallery](https://github.com/BareMinimumStudios/coinage/tree/main/docs/screenshots)

## Upgrading from 0.1.x

Back up the world and update the server and clients together. In a pawn shop, open **Manage → Purchases** to review bought goods and **Payouts → Collect** to take them. Existing purchases move to the register when the shop loads.

## Installation

See the [release notes](https://github.com/BareMinimumStudios/coinage/blob/main/CHANGELOG.md). Install the matching Coinage build and its dependencies on the server and each modded client. Use **Java 21** for Minecraft **1.21.1** or **Java 25** for **26.3**.

- **Fabric:** Fabric API, Fabric Language Kotlin, and Fzzy Config.
- **NeoForge:** Kotlin for Forge and Fzzy Config.

## Credits

Created by pokesmells and Bare Minimum Studios under the [Bare Minimum License v1.1](https://github.com/BareMinimumStudios/coinage/blob/main/LICENSE). See the [upstream attribution](https://github.com/BareMinimumStudios/coinage/blob/main/NOTICE.md) for material adapted from Numismatic Overhaul.

## Sponsor

[![BisectHosting sponsor banner](https://www.bisecthosting.com/partners/custom-banners/db76a74a-a111-4660-98b7-5a75c15a5951.png)](https://bisecthosting.com/bareminimum)

Use code **`bareminimum`** to get **25% off your first month**!
