<p align="center" style="text-align: center;">
<img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/coinage-banner.webp" alt="Coinage — Coins, shops, and trading for Minecraft" width="100%">
</p>

<div align="center" style="display: block; width: 100%; text-align: center;">
<a style="display: inline-block; float: none; vertical-align: middle; margin: 2px 0;" href="https://modrinth.com/mod/coinages"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/modrinth.webp" width="126" height="30" alt="Modrinth"></a>
<a style="display: inline-block; float: none; vertical-align: middle; margin: 2px 0;" href="https://www.curseforge.com/minecraft/mc-mods/coinages"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/curseforge.webp" width="145" height="30" alt="CurseForge"></a>
<a style="display: inline-block; float: none; vertical-align: middle; margin: 2px 0;" href="https://github.com/BareMinimumStudios/coinage/blob/main/docs/shop-management.md"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/guide.webp" width="97" height="30" alt="Guide"></a>
<a style="display: inline-block; float: none; vertical-align: middle; margin: 2px 0;" href="https://github.com/BareMinimumStudios/coinage"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/source.webp" width="108" height="30" alt="Source"></a>
<a style="display: inline-block; float: none; vertical-align: middle; margin: 2px 0;" href="https://discord.gg/pcRw79hwey"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/community.webp" width="144" height="30" alt="Community"></a>
</div>

<p align="center" style="text-align: center;"><strong>Minecraft 1.21.1 &amp; 26.3<br>Fabric &amp; NeoForge · Client &amp; Server</strong></p>

Coinage gives your world a physical currency and places to spend it. Pick up coins from loot or eligible mobs, carry them in your purse, and trade with merchants or other players.

## Coins and purses

- **Bronze, silver, gold, and platinum.** Each coin tier stacks to 100. By default, 100 coins equal one coin of the next tier. Servers can adjust those rates.
- **A purse for every player.** Press **B** in game or run `/coinage purse`. The button appears only in your inventory, the Creative inventory tab and Coinage shops. Use the popup to withdraw coins or fill a money bag. The balance display steps aside for Minecraft notifications. Use `/coinage pay` when player payments are enabled.
- **Optional automatic collection.** Run `/coinage autocollect toggle` to send picked-up coins directly to your purse.
- **Piggy banks and money bags.** Store spare change or carry a fixed amount in a bag. If the server drops purse money on death, compatible versions of You're in Grave Danger and GraveStone Mod can capture the dropped bag.

## Run a shop

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/41-orchard-market.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/41-orchard-market.webp" loading="lazy" decoding="async" alt="A walk past priced merchant crates and a glass display case at the orchard stall" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>
</p>

A **shop** sells your stock. A **pawn shop** buys goods from visitors and puts them in a separate register. Set a coin price or ask for an item in exchange. Use **−** and **+** to adjust an order, or choose **Once**, **Stack** or **Max**. Check the quantity and total before selecting **Buy** or **Sell**. Item trades stay at a fixed price, even when coin prices change.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.webp" loading="lazy" decoding="async" alt="Shop selling items" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.webp" loading="lazy" decoding="async" alt="Bulk order with the total in coins" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

Open the purse without losing your place. While it’s open, scrolling leaves the offers underneath alone. If another customer changes the shop before you confirm, choose the quantity again and check the new total.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/46-purse-overlay.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/46-purse-overlay.webp" loading="lazy" decoding="async" alt="Choosing coins from the purse without leaving the shop" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/47-barter-order.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/47-barter-order.webp" loading="lazy" decoding="async" alt="A loaf of bread for two emeralds at a fixed price" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

### Pick a display

Sneak and use a shop in the air to choose a design before placing it. A counter holds multiple offers. For one product, choose a merchant crate, angled glass case, two-tier shelf, hanging hook, market blanket or window sill. Preview the display, turn it around and change the finish in **Manage → Display**. Cases, shelves and hooks have 11 wood finishes. Blankets come in 16 colors.

**Shelves and hooks** · Stack books on two tiers or hang a single product from a chain. Each display has its own price. The yellow warning marks low stock.

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/43-books-and-hooks.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/43-books-and-hooks.webp" loading="lazy" decoding="async" alt="Books, clocks and amethyst on two-tier shelves with hanging hooks between them" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>
</p>

**Blankets and window sills** · Lay out a flower market with dyed blankets and low displays.

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/44-flower-market.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/44-flower-market.webp" loading="lazy" decoding="async" alt="A flower stall with blossoms on market blankets and window sills" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>
</p>

**Counters** · The regular shop sells to visitors and the pawn shop buys from them. The gold fittings on the left mark the operator versions with unlimited funds or stock. Hover over an offer for its price and stock. Hold **Shift** to see how the price is set.

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/45-trading-counters.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/45-trading-counters.webp" loading="lazy" decoding="async" alt="Unlimited pawn and regular shops on the left, player-owned pawn and regular shops on the right" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>
</p>

### Name your shop and reuse offers

Open **Settings → Shop tools** to name your shop, copy offers between counters and check earnings after staff pay. Pawn shops show spending instead. Item trades have their own count.

Select a product, then choose **Paste as new** at the destination. This copies the offer and leaves stock and money in place. The summary covers the last nine orders. Willow Farm took in one silver and ten bronze from two coin orders. The bread sold for emeralds counts as a separate item trade. Market Manager shows the last six trades for each item.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/39-shop-tools.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/39-shop-tools.webp" loading="lazy" decoding="async" alt="Shop tools showing sales, payroll and net earnings" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/40-price-history.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/40-price-history.webp" loading="lazy" decoding="async" alt="Market history showing five bronze per carrot" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

### Manage stock and payments

- **Stock alerts** warn you when three or fewer trades remain or an offer runs out. Only the owner sees a full register warning. Hide floating icons in Fzzy Config under **Shop icons**.
- **Shop controls** let you review the last nine orders, restock, collect payments and enable hoppers. Operators can also provide unlimited stock or funds.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/20-pawn-payouts.webp" loading="lazy" decoding="async" alt="Funding a pawn shop" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/21-pawn-purchases.webp" loading="lazy" decoding="async" alt="Collecting purchased goods from the register" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

### Commission an item

Need a dozen golden apples for a festival? Use a blank **Shop Contract** and choose **Commission an item**. Search the catalogue without owning a sample. Accept any variant, copy an exact item, or specify enchantments, minimum durability and a custom item name.

Ordering a steel sword? With **Temper and Tang**, ask for a Fine or better blade with Honed and Keen II. You can also specify armor finishes and bow quality. With **Root and Remedy**, request a particular recipe and minimum batch quality.

Set a total payment and a deadline like `2d 6h 30m`. Add a title and notes, then sign with your player name, nickname, a custom name or **Private**. Enter an online account name to reserve the job for one player, or leave it open to anyone with the scroll. Hand it to the supplier. They can review each stack and deliver in batches. The coins stay in escrow until the final delivery.

Open **Orders** in your purse to track requests, deliver items or collect finished work. Lost the scroll? Before anyone accepts, use **Replace scroll** with a blank contract. Coinage alerts you when a batch arrives, payment clears or a refund is ready.

<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/50-item-commission.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/50-item-commission.webp" loading="lazy" decoding="async" alt="Willow Farm orders 12 golden apples and an anonymous supplier delivers them in two batches" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>

### Hire staff with a signed contract

Craft a **Shop Contract** with paper and an ink sac. Use it to review the stack, choose **Sign** or **Sign all**, then give one to the owner. Contracts with the same signature stack to 16. The owner holds one in their main hand, opens **Manage → Staff**, chooses a role and pay, then selects **Hire**.

- **Clerks** can restock. **Stockkeepers** can also take stock and check recent trades. **Managers** can edit offers and displays too.
- Choose a daily wage, a commission, both or neither. The first eligible coin order each Minecraft day triggers the wage. Barter and purchases by the owner or staff don’t count.

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/42-contract.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/42-contract.webp" loading="lazy" decoding="async" alt="From signing a contract to hiring Hazel as a manager for 25 bronze a day and 5% commission" width="100%" style="width: 100%; max-width: 736px; height: auto;"></a>
</p>

## Set prices across the server

Enable **Shop market** in Fzzy Config. Operators can open any shop’s **Market** tab to enroll it. Open **Manage prices** or run `/coinage market` to search for an item and set its price across participating shops.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/36-market-manager.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/36-market-manager.webp" loading="lazy" decoding="async" alt="Operator price list" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/37-market-price.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/37-market-price.webp" loading="lazy" decoding="async" alt="Minimum, base and maximum price for carrots" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

- **Fixed** keeps the same price per item. Four apples at seven bronze each cost 28 bronze.
- **Dynamic** follows supply and demand within your limits. With a minimum of three, a base of five and a maximum of eight bronze, four carrots start at 20 bronze and stay between 12 and 32.
- **Limits only** lets owners set the base within server bounds. Pack makers can enter a range such as `3..8` in **Market Manager prices**.

Choose **History** on an item in Market Manager to compare recent prices and bundle sizes. Fixed and dynamic rules lock the coin price while owners control quantity. Leaving the market restores previous prices. Barter stays separate. The market resets every two hours of game time by default.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/38-market-lock.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/38-market-lock.webp" loading="lazy" decoding="async" alt="Locked price in the shop owner’s editor" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/35-dynamic-prices.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/35-dynamic-prices.webp" loading="lazy" decoding="async" alt="Coin and item offers in a participating shop" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

## Trade with villagers and NPCs

Villagers and wandering traders show **You pay** and **You get** with coin icons and counts. Pay from your purse on eligible trades. Easy NPC can open a named shop by command or use shared market prices in its own trading screen. Pack makers can customize merchant offers and coin drops with datapacks.

<div align="center" style="display: block; width: 100%; clear: both; margin: 16px 0;">
<table width="100%" style="display: table; table-layout: fixed; width: 100%; max-width: 736px; margin: 0 auto; border-collapse: collapse; border: 0;">
<tbody><tr>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 1% 0 0; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/05-villager-trading.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/05-villager-trading.webp" loading="lazy" decoding="async" alt="A librarian sells a book for ten bronze" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
<td align="center" width="50%" style="width: 50%; vertical-align: middle; padding: 0 0 0 1%; border: 0;"><a href="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/06-easynpc-trading.webp"><img src="https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/06-easynpc-trading.webp" loading="lazy" decoding="async" alt="An Easy NPC merchant sells an apple for ten bronze" width="100%" style="display: block; width: 100%; height: auto;"></a></td>
</tr></tbody>
</table>
</div>

<p align="center" style="clear: both; text-align: center; margin: 16px 0;"><a href="https://github.com/BareMinimumStudios/coinage/blob/main/docs/shop-management.md">Shop guide and operator commands</a> · <a href="https://github.com/BareMinimumStudios/coinage/tree/main/docs/screenshots">Full screenshot gallery</a></p>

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

<p align="center" style="text-align: center; clear: both; margin: 16px 0;">
<a href="https://bisecthosting.com/bareminimum"><img src="https://www.bisecthosting.com/partners/custom-banners/db76a74a-a111-4660-98b7-5a75c15a5951.png" alt="BisectHosting sponsor banner" width="100%"></a>
</p>

<p align="center" style="text-align: center;">Use code <strong><code>bareminimum</code></strong> to get <strong>25% off your first month</strong>!</p>
