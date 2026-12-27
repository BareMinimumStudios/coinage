![Coinage banner](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/coinage-banner.webp)

<div align="center" style="display: block; width: 100%; text-align: center;">
<a style="display: inline-block; float: none;" href="https://modrinth.com/mod/coinage-poke097"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/modrinth.webp" width="126" height="30" alt="Modrinth"></a>
<a style="display: inline-block; float: none;" href="https://www.curseforge.com/minecraft/mc-mods/coinages"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/curseforge.webp" width="145" height="30" alt="CurseForge"></a>
<a style="display: inline-block; float: none;" href="https://github.com/BareMinimumStudios/coinage/blob/main/docs/shop-management.md"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/guide.webp" width="97" height="30" alt="Guide"></a>
<a style="display: inline-block; float: none;" href="https://github.com/BareMinimumStudios/coinage"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/source.webp" width="108" height="30" alt="Source"></a>
<a style="display: inline-block; float: none;" href="https://discord.gg/pcRw79hwey"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/community.webp" width="144" height="30" alt="Community"></a>
</div>

<p align="center" style="text-align: center;">
  <a href="https://github.com/BareMinimumStudios/coinage/stargazers"><img src="https://img.shields.io/github/stars/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Stars&amp;labelColor=38281B&amp;color=8B591C" alt="Stars" height="28"></a>
  <a href="https://github.com/BareMinimumStudios/coinage/forks"><img src="https://img.shields.io/github/forks/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Forks&amp;labelColor=38281B&amp;color=8B591C" alt="Forks" height="28"></a>
  <a href="https://github.com/BareMinimumStudios/coinage/issues?q=is%3Aissue%20is%3Aopen"><img src="https://img.shields.io/github/issues-raw/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Open%20issues&amp;labelColor=38281B&amp;color=8B591C" alt="Open issues" height="28"></a>
</p>

**Minecraft 1.21.1 and 26.3 · Fabric and NeoForge · Client and server**

Coinage gives your world a physical currency and places to spend it. Pick up coins from loot or eligible mobs, carry them in your purse, and trade with merchants or other players.

## Coins and purses

- **Bronze, silver, gold, and platinum.** Each coin tier stacks to 100. By default, 100 coins equal one coin of the next tier. Servers can adjust those rates.
- **A purse for every player.** Press **B**, use the inventory button, or run `/coinage purse`. Use the walnut-and-gold popup to withdraw coins or bundle money into bags. Use `/coinage pay` when player payments are enabled.
- **Optional automatic collection.** Run `/coinage autocollect toggle` to send picked-up coins directly to your purse.
- **Piggy banks and money bags.** Store spare change or carry a fixed amount in a bag. If the server drops purse money on death, compatible versions of You're in Grave Danger and GraveStone Mod can capture the dropped bag.

## Run a shop

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/41-orchard-market.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/41-orchard-market.webp" width="100%" alt="A walk past priced merchant crates and a glass display case at the orchard stall"></a></p>

A **shop** sells your stock. A **pawn shop** buys goods from visitors and puts them in a separate register. Set a coin price or ask for an item in exchange. Customers can see what’s available and check the total for one trade, a stack or the largest order they can afford.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp" width="49%" alt="Shop selling items"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp" width="49%" alt="Bulk order with the total in coins"></a></p>

### Pick a display

Sneak and use a shop in the air to choose a design before placing it. A counter holds multiple offers. For one product, choose a merchant crate, angled glass case, two-tier shelf, hanging hook, market blanket or window sill. Preview the display, turn it around and change the finish in **Manage → Display**. Cases, shelves and hooks have 11 wood finishes. Blankets come in 16 colors.

**Shelves and hooks** · Stack books on two tiers or hang a single product from a chain. Each display has its own price. The yellow warning marks low stock.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/43-books-and-hooks.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/43-books-and-hooks.webp" width="100%" alt="Books, clocks and amethyst on two-tier shelves with hanging hooks between them"></a></p>

**Blankets and window sills** · Lay out a flower market with dyed blankets and low displays.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/44-flower-market.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/44-flower-market.webp" width="100%" alt="A flower stall with blossoms on market blankets and window sills"></a></p>

**Counters** · The regular shop sells to visitors and the pawn shop buys from them. The gold fittings on the left mark the operator versions with unlimited funds or stock.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/45-trading-counters.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/45-trading-counters.webp" width="100%" alt="Unlimited pawn and regular shops on the left, player-owned pawn and regular shops on the right"></a></p>

### Name your shop and reuse offers

Open **Settings → Shop tools** to name your shop, copy offers between counters and check earnings after staff pay. Pawn shops show spending instead. Item trades have their own count.

Select a product, then choose **Paste as new** at the destination. This copies the offer and leaves stock and money in place. The summary covers the last nine orders. In the example below, two silver in sales minus 30 bronze in staff pay leaves one silver and 70 bronze. Market Manager keeps the last six trades for each item.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/39-shop-tools.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/39-shop-tools.webp" width="49%" alt="Shop tools showing sales, payroll and net earnings"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/40-price-history.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/40-price-history.webp" width="49%" alt="Market history for a four-carrot order"></a></p>

### Manage stock and payments

- **Stock alerts** warn you when three or fewer trades remain or an offer runs out. Only the owner sees a full register warning. Hide floating icons in Fzzy Config under **Shop icons**.
- **Shop controls** let you review the last nine orders, restock, collect payments and enable hoppers. Operators can also provide unlimited stock or funds.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp" width="49%" alt="Funding a pawn shop"></a> <a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp" width="49%" alt="Collecting purchased goods from the register"></a></p>

### Hire staff with a signed contract

Craft a **Shop Contract** with paper and an ink sac. Use it to sign the stack, then give one to the owner. Contracts with the same signature stack to 16. The owner holds one in their main hand, opens **Manage → Staff**, chooses a role and pay, then selects **Hire**.

- **Clerks** can restock. **Stockkeepers** can also take stock and check recent trades. **Managers** can edit offers and displays too.
- Choose a daily wage, a commission, both or neither. The first eligible coin order each Minecraft day triggers the wage. Barter and purchases by the owner or staff don’t count.

<p align="center"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/42-contract.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/42-contract.webp" width="100%" alt="Choosing a role, daily wage and commission, then hiring a manager with a signed contract"></a></p>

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

[Support pokesmells on Ko-fi](https://ko-fi.com/pokesmells)

## Sponsor

[![BisectHosting sponsor banner](https://www.bisecthosting.com/partners/custom-banners/db76a74a-a111-4660-98b7-5a75c15a5951.png)](https://bisecthosting.com/bareminimum)

Use code **`bareminimum`** to get **25% off your first month**!
