<p align="center">
<img src="docs/branding/coinage-banner.webp" alt="Coinage" width="100%">
</p>

<p align="center">
<a href="https://modrinth.com/mod/coinage-poke097"><img src="docs/branding/modrinth.webp" width="126" height="30" alt="Modrinth"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/coinages"><img src="docs/branding/curseforge.webp" width="145" height="30" alt="CurseForge"></a>
<a href="docs/shop-management.md"><img src="docs/branding/guide.webp" width="97" height="30" alt="Guide"></a>
<a href="https://github.com/BareMinimumStudios/coinage"><img src="docs/branding/source.webp" width="108" height="30" alt="Source"></a>
<a href="https://discord.gg/pcRw79hwey"><img src="docs/branding/community.webp" width="144" height="30" alt="Community"></a>
</p>

<p align="center">
<a href="https://github.com/BareMinimumStudios/coinage/stargazers"><img src="https://img.shields.io/github/stars/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Stars&amp;labelColor=38281B&amp;color=8B591C" alt="Stars" height="30"></a>
<a href="https://github.com/BareMinimumStudios/coinage/forks"><img src="https://img.shields.io/github/forks/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Forks&amp;labelColor=38281B&amp;color=8B591C" alt="Forks" height="30"></a>
<a href="https://github.com/BareMinimumStudios/coinage/issues?q=is%3Aissue%20is%3Aopen"><img src="https://img.shields.io/github/issues-raw/BareMinimumStudios/coinage?style=for-the-badge&amp;label=Open%20issues&amp;labelColor=38281B&amp;color=8B591C" alt="Open issues" height="30"></a>
</p>

<p align="center"><strong>Minecraft 1.21.1 &amp; 26.3 · Fabric &amp; NeoForge · Client &amp; Server</strong></p>

Coinage adds physical coins, a personal purse, piggy banks, player shops, pawn shops, and currency trades for villagers and wandering traders.

By pokesmells and Bare Minimum Studios.

- Earn four tiers of physical coins from eligible mobs, loot, and trading.
- Carry coins in a personal purse, bundle them into money bags, or store them in piggy banks.
- Buy and sell through player shops, pawn shops, and configurable merchant offers.
- Enable shared supply-and-demand pricing and optional Easy NPC integration on your server.

## Run a shop

<p align="center">
<a href="docs/screenshots/41-orchard-market.webp"><img src="docs/screenshots/41-orchard-market.webp" loading="lazy" decoding="async" alt="A walk past priced merchant crates and a glass display case at the orchard stall" width="736"></a>
</p>

A **shop** sells your stock. A **pawn shop** buys goods from visitors and puts them in a separate register. Set a coin price or ask for an item in exchange. Use **−** and **+** to adjust an order, or choose **Once**, **Stack** or **Max**. Check the quantity and total before selecting **Buy** or **Sell**. Item trades stay at a fixed price, even when coin prices change.

<p align="center">
<a href="docs/screenshots/01-player-shop.webp"><img src="docs/screenshots/01-player-shop.webp" loading="lazy" decoding="async" alt="Shop selling items" width="360"></a>
<a href="docs/screenshots/03-bulk-order.webp"><img src="docs/screenshots/03-bulk-order.webp" loading="lazy" decoding="async" alt="Bulk order with the total in coins" width="360"></a>
</p>

Open the purse without losing your place. While it’s open, scrolling leaves the offers underneath alone. If another customer changes the shop before you confirm, choose the quantity again and check the new total.

<p align="center">
<a href="docs/screenshots/46-purse-overlay.webp"><img src="docs/screenshots/46-purse-overlay.webp" loading="lazy" decoding="async" alt="Choosing coins from the purse without leaving the shop" width="360"></a>
<a href="docs/screenshots/47-barter-order.webp"><img src="docs/screenshots/47-barter-order.webp" loading="lazy" decoding="async" alt="A loaf of bread for two emeralds at a fixed price" width="360"></a>
</p>

### Pick a display

Sneak and use a shop in the air to choose a design before placing it. A counter holds multiple offers. For one product, choose a merchant crate, angled glass case, two-tier shelf, hanging hook, market blanket or window sill. Preview the display, turn it around and change the finish in **Manage → Display**. Cases, shelves and hooks have 11 wood finishes. Blankets come in 16 colors.

**Shelves and hooks** · Stack books on two tiers or hang a single product from a chain. Each display has its own price. The yellow warning marks low stock.

<p align="center">
<a href="docs/screenshots/43-books-and-hooks.webp"><img src="docs/screenshots/43-books-and-hooks.webp" loading="lazy" decoding="async" alt="Books, clocks and amethyst on two-tier shelves with hanging hooks between them" width="736"></a>
</p>

**Blankets and window sills** · Lay out a flower market with dyed blankets and low displays.

<p align="center">
<a href="docs/screenshots/44-flower-market.webp"><img src="docs/screenshots/44-flower-market.webp" loading="lazy" decoding="async" alt="A flower stall with blossoms on market blankets and window sills" width="736"></a>
</p>

**Counters** · The regular shop sells to visitors and the pawn shop buys from them. The gold fittings on the left mark the operator versions with unlimited funds or stock. Hover over an offer for its price and stock. Hold **Shift** to see how the price is set.

<p align="center">
<a href="docs/screenshots/45-trading-counters.webp"><img src="docs/screenshots/45-trading-counters.webp" loading="lazy" decoding="async" alt="Unlimited pawn and regular shops on the left, player-owned pawn and regular shops on the right" width="736"></a>
</p>

### Name your shop and reuse offers

Open **Settings → Shop tools** to name your shop, copy offers between counters and check earnings after staff pay. Pawn shops show spending instead. Item trades have their own count.

Select a product, then choose **Paste as new** at the destination. This copies the offer and leaves stock and money in place. The summary covers the last nine orders. Willow Farm took in one silver and ten bronze from two coin orders. The bread sold for emeralds counts as a separate item trade. Market Manager shows the last six trades for each item.

<p align="center">
<a href="docs/screenshots/39-shop-tools.webp"><img src="docs/screenshots/39-shop-tools.webp" loading="lazy" decoding="async" alt="Shop tools showing sales, payroll and net earnings" width="360"></a>
<a href="docs/screenshots/40-price-history.webp"><img src="docs/screenshots/40-price-history.webp" loading="lazy" decoding="async" alt="Market history showing five bronze per carrot" width="360"></a>
</p>

### Manage stock and payments

- **Stock alerts** warn you when three or fewer trades remain or an offer runs out. Only the owner sees a full register warning. Hide floating icons in Fzzy Config under **Shop icons**.
- **Shop controls** let you review the last nine orders, restock, collect payments and enable hoppers. Operators can also provide unlimited stock or funds.

<p align="center">
<a href="docs/screenshots/20-pawn-payouts.webp"><img src="docs/screenshots/20-pawn-payouts.webp" loading="lazy" decoding="async" alt="Funding a pawn shop" width="360"></a>
<a href="docs/screenshots/21-pawn-purchases.webp"><img src="docs/screenshots/21-pawn-purchases.webp" loading="lazy" decoding="async" alt="Collecting purchased goods from the register" width="360"></a>
</p>

### Commission an item

Need a dozen golden apples for a festival? Use a blank **Shop Contract** and choose **Commission an item**. Search the catalogue without owning a sample. Accept any variant, copy an exact item, or specify enchantments, minimum durability and a custom item name.

Ordering a steel sword? With **Temper and Tang**, ask for a Fine or better blade with Honed and Keen II. You can also specify armor finishes and bow quality. With **Root and Remedy**, request a particular recipe and minimum batch quality.

Set a total payment and a deadline like `2d 6h 30m`. Add a title and notes, then sign with your player name, nickname, a custom name or **Private**. Enter an online account name to reserve the job for one player, or leave it open to anyone with the scroll. Hand it to the supplier. They can review each stack and deliver in batches. The coins stay in escrow until the final delivery.

Open **Orders** in your purse to track requests, deliver items or collect finished work. Lost the scroll? Before anyone accepts, use **Replace scroll** with a blank contract. Coinage alerts you when a batch arrives, payment clears or a refund is ready.

<a href="docs/screenshots/50-item-commission.webp"><img src="docs/screenshots/50-item-commission.webp" loading="lazy" decoding="async" alt="Willow Farm orders 12 golden apples and an anonymous supplier delivers them in two batches" width="736"></a>

### Hire staff with a signed contract

Craft a **Shop Contract** with paper and an ink sac. Use it to review the stack, choose **Sign** or **Sign all**, then give one to the owner. Contracts with the same signature stack to 16. The owner holds one in their main hand, opens **Manage → Staff**, chooses a role and pay, then selects **Hire**.

- **Clerks** can restock. **Stockkeepers** can also take stock and check recent trades. **Managers** can edit offers and displays too.
- Choose a daily wage, a commission, both or neither. The first eligible coin order each Minecraft day triggers the wage. Barter and purchases by the owner or staff don’t count.

<p align="center">
<a href="docs/screenshots/42-contract.webp"><img src="docs/screenshots/42-contract.webp" loading="lazy" decoding="async" alt="From signing a contract to hiring Hazel as a manager for 25 bronze a day and 5% commission" width="736"></a>
</p>

## Set prices across the server

Enable **Shop market** in Fzzy Config. Operators can open any shop’s **Market** tab to enroll it. Open **Manage prices** or run `/coinage market` to search for an item and set its price across participating shops.

<p align="center">
<a href="docs/screenshots/36-market-manager.webp"><img src="docs/screenshots/36-market-manager.webp" loading="lazy" decoding="async" alt="Operator price list" width="360"></a>
<a href="docs/screenshots/37-market-price.webp"><img src="docs/screenshots/37-market-price.webp" loading="lazy" decoding="async" alt="Minimum, base and maximum price for carrots" width="360"></a>
</p>

- **Fixed** keeps the same price per item. Four apples at seven bronze each cost 28 bronze.
- **Dynamic** follows supply and demand within your limits. With a minimum of three, a base of five and a maximum of eight bronze, four carrots start at 20 bronze and stay between 12 and 32.
- **Limits only** lets owners set the base within server bounds. Pack makers can enter a range such as `3..8` in **Market Manager prices**.

Choose **History** on an item in Market Manager to compare recent prices and bundle sizes. Fixed and dynamic rules lock the coin price while owners control quantity. Leaving the market restores previous prices. Barter stays separate. The market resets every two hours of game time by default.

<p align="center">
<a href="docs/screenshots/38-market-lock.webp"><img src="docs/screenshots/38-market-lock.webp" loading="lazy" decoding="async" alt="Locked price in the shop owner’s editor" width="360"></a>
<a href="docs/screenshots/35-dynamic-prices.webp"><img src="docs/screenshots/35-dynamic-prices.webp" loading="lazy" decoding="async" alt="Coin and item offers in a participating shop" width="360"></a>
</p>

## Trade with villagers and NPCs

Villagers and wandering traders show **You pay** and **You get** with coin icons and counts. Pay from your purse on eligible trades. Easy NPC can open a named shop by command or use shared market prices in its own trading screen. Pack makers can customize merchant offers and coin drops with datapacks.

<p align="center">
<a href="docs/screenshots/05-villager-trading.webp"><img src="docs/screenshots/05-villager-trading.webp" loading="lazy" decoding="async" alt="A librarian sells a book for ten bronze" width="360"></a>
<a href="docs/screenshots/06-easynpc-trading.webp"><img src="docs/screenshots/06-easynpc-trading.webp" loading="lazy" decoding="async" alt="An Easy NPC merchant sells an apple for ten bronze" width="360"></a>
</p>

[Shop guide and operator commands](docs/shop-management.md) · [Full screenshot gallery](docs/screenshots/)

## Upgrading from 0.1.x

Back up the world and update the server and clients together. In a pawn shop, open **Manage → Purchases** to review bought goods and **Payouts → Collect** to take them. Existing purchases move to the register when the shop loads.

## Install

See the [2.1.3 changelog](CHANGELOG.md#213---2026-12-29) for the latest shop and tooltip changes.

Pick the Coinage JAR for your exact Minecraft version and loader. Install Coinage and its dependencies on the server and on each modded client.

| Minecraft | Java | Fabric dependencies | NeoForge dependencies |
| --- | --- | --- | --- |
| 1.21.1 | 21 | Fabric API, Fabric Language Kotlin, Fzzy Config | Kotlin for Forge, Fzzy Config |
| 26.3 | 25 | Fabric API, Fabric Language Kotlin, Fzzy Config | Kotlin for Forge, Fzzy Config |

The [target files](targets/) record the versions used to build and test each release. Crunch is bundled inside the Coinage JAR.

## Use the purse

Press **B** in game or run `/coinage purse`. The balance display hides while a Minecraft notification occupies the same corner. The purse button appears only in your inventory, the Creative inventory tab and Coinage shops. The walnut-and-gold popup shows your selection beside the four coin icons. Use the arrows to adjust the number of coins for each denomination. Hold **Shift** to adjust by ten. The extraction button withdraws the selected coins, and **Ctrl**-clicking it puts the selected value into one money bag. **Shift**-click the purse icon to deposit all currency from your inventory. Hold **Shift + Ctrl** while clicking the extraction button to withdraw the full balance as coins if they fit.

Coins stack to 100. The default rates are 100 bronze to 1 silver, 100 silver to 1 gold, and 100 gold to 1 platinum. Servers can change the three ratios in Fzzy Config. Enter plain amounts in bronze or use expressions such as `2 * silver + 5 * bronze`. Press Tab in a command to complete a coin name and see its value in bronze.

| Command | Use |
| --- | --- |
| `/coinage commissions` | Review your orders, deliver items or collect a delivery. |
| `/coinage commissions inspect <account or ID>` | Operators can check an order and its delivery progress. |
| `/coinage commissions resolve <ID> refund` | Operators can close an unfinished order and return coins and goods. |
| `/coinage balance offline <name or UUID>` | Operators can check a saved purse balance. |
| `/coinage balance` | Check your purse balance. |
| `/coinage rates` | Show the server's exchange rates. |
| `/coinage deposit` | Deposit currency from your inventory. |
| `/coinage withdraw <amount>` | Withdraw physical coins. |
| `/coinage bag <amount>` | Put an amount into a money bag. |
| `/coinage pay <player> <amount>` | Transfer purse funds when player payments are enabled. |
| `/coinage balance <players> [get\|set\|add\|subtract]` | Inspect or update selected players' balances. Requires operator permission. Include an amount with set, add, or subtract. |
| `/coinage serverworth` | Total all player purse balances, including offline players. Requires operator permission. |
| `/coinage top [limit]` | Rank purse balances. Requires operator permission. |

## Piggy banks

A money bag stores one total. At the default rates, 100 platinum and 100 gold show as 101 platinum. Use the bag to deposit it into your purse, then choose the denominations you want to withdraw.

Each piggy bank has 27 slots for coins and money bags. Anyone who can open the block can take its contents. Keep private funds in your purse. Open a bank and click the hopper button to quick-stack currency from your inventory.

## Purse funds on death

The server's `deathLossPercent` sets how much of the purse becomes a money bag on death. With a compatible version of You're in Grave Danger or GraveStone Mod, the grave captures that bag along with the other death drops. With `keepInventory` enabled, the purse keeps its balance.

## Automatic coin collection

Run `/coinage autocollect toggle` to change your preference, or use `/coinage autocollect true` or `false` to set it directly. Run `/coinage autocollect` to check the current setting. It starts off and saves separately for each player in each world. When enabled, picking up dropped coins puts them in your purse. Money bags and coins with custom item data still go into your inventory.

## Shops and server settings

Regular shops **sell items** to players. Pawn shops **buy items** from players. Each offer can use coins or a specific item. Owners collect item payments from a separate register. The shop header shows the trade direction, and each offer lists its price and has a stock or buying-capacity indicator. Use the wheel over the list, drag the gold scrollbar, or use the page arrows to browse longer lists. Hover over an offer to see what it costs or pays. Arrows show whether a market price is above or below its base price. Hold **Shift** to compare. Select an offer and choose **Once**, **Stack** or **Max** to preview the item count and total payment before choosing **Buy** or **Sell**. If a trade cannot go through, the order panel shows the reason.

Look at a shop to see quantities and base prices. Open it to check the current price. For instance, a stack marked **4 × Apple** beside two silver coins costs two silver for all four apples. Turn off **Show shop prices** in client settings to hide the preview.

Sneak and use a regular shop in the air to cycle through designs before placement, or pick a design from the Coinage Creative tab. For a placed shop, use the block icon in **Manage → Display** to choose a counter, crate, angled case, shelf, hooks, blanket or window sill. The counter supports multiple offers. Other displays hold one offer each. To hire someone, have them craft a Shop Contract from paper and an ink sac, use it in hand and give you one signed copy. Hold it and open **Staff** to choose their role and pay. See [Running a shop](docs/shop-management.md) for examples.

Shop owners can open **Manage** to restock goods, collect shop funds, toggle automation, or open **Edit Offers**. Pawn shops always use a multi-offer counter. Set up **Wanted items** and supply **Payouts**. Every purchase goes to the register, including goods bought with coins. **Collect** takes purchases and **Refund** returns the coin balance. **Coins** funds the shop from physical coins in your inventory and **Purse** funds it from your personal balance. The automation toggle starts disabled. **Sales** or **Purchases** shows the shop’s last nine completed orders with item counts and coin totals.

Server settings use Fzzy Config under `config/coinage/`. Client settings include higher contrast, reduced motion, compact balance and shop previews, a trade sound toggle and an option to fade the balance after five seconds. Open **Purse button position** in Coinage's client settings to move the button in your inventory, Creative inventory tab and pawn shops.

Use the same Coinage version on clients and servers.

## NPC shops and shared prices

Place and configure a shop or pawn shop. Use an inexhaustible variant for a server-run shop with unlimited stock or purchasing funds. Add its location to the server's Fzzy Config, `config/coinage/economy.toml`.

```toml
[market]
enabled = true
pricePercent = "100 + pressure + spillover"
resetIntervalSeconds = 7200
remoteShops = { town_goods = "minecraft:overworld 20 64 8", town_buyer = "minecraft:overworld 22 64 8" }
```

Add an **Execute as player** command action in Easy NPC with `coinage shop open town_goods`. If your Easy NPC version uses a command allowlist, add `coinage` as a normal player command. The player can also run this command directly. List only public locations and keep their chunks loaded, for example with `/forceload add 20 8` in the shop's dimension. Remote menus allow trades and leave management at the physical shop. See [Easy NPC command actions](https://github.com/MarkusBordihn/BOs-Easy-NPC/wiki/Actions).

Market pricing is opt-in. Only Coinage payments at operator-approved shops and pawn shops share a market per world, keyed by the traded item ID. Item payments stay fixed. Shops first claimed by an operator start approved. Existing shops and player shops start with fixed prices. Aim at a shop and use `/coinage shop inspect` to check it or `/coinage shop market true` to approve it. See [operator controls](docs/shop-management.md#operator-controls). Purchases raise its pressure and sales lower it. Oversupply of other goods adds a small positive spillover. The default Crunch expression uses `pressure` from −50 to 50 and `spillover` from 0 to 10. Ordinary quotes range from 50% to 150% of the base. Server rules take precedence. Check buyback prices against retail prices before enabling a market. See [Market Manager settings](docs/shop-management.md#market-pricing).

The market persists across restarts and resets to base prices every two hours of world time by default (144,000 ticks). Set `resetIntervalSeconds` under `[market]` to change the interval. The current reset deadline is kept, and the new setting takes effect when the following deadline is scheduled.

To use the built-in Easy NPC trading screen instead, set up an NPC trade with one item on each side and a plain Coinage coin stack or money bag on one side. With market pricing enabled, those trades use the same world market as Coinage shops. The built-in trade screen uses the walnut merchant theme and shows the current quote with coin icons under **You pay** or **You get**. The NPC editor keeps the configured base price. Emerald trades, two-input trades, and vanilla villagers keep their existing pricing.

## Merchant datapacks

Villagers, wandering traders, and Easy NPC use the familiar merchant layout with recessed slots and a gold scrollbar. The selected offer has **You pay** and **You get** labels, with coin icons and counts for Coinage currency.

In `config/coinage/economy.toml`, use the `[merchantTrades]` section to choose how Coinage handles newly generated offers.

| Mode | Newly generated offers |
| --- | --- |
| `REPLACE` | Use Coinage profiles for the professions they cover. |
| `APPEND` | Keep native offers and add Coinage offers. Set `convertEmeralds = false` to keep native emerald prices and payouts. |
| `DISABLED` | Leave offer generation and emerald prices to Minecraft and other mods. |

Use `excludedProfessions` to keep individual professions out of Coinage's trade generation and emerald conversion without changing the mode for other merchants. Existing villagers keep their saved offers when a profile is reloaded.

Both Minecraft targets read Coinage profiles from `data/<namespace>/villager_trades/`. For example, put this file at `data/example/villager_trades/librarian.json` to offer a water potion for 205 bronze at the default exchange rates.

```json
{
  "profession": "minecraft:librarian",
  "replace": true,
  "trades": {
    "novice": [
      {
        "type": "coinage:sell_stack",
        "price": "2 * silver + 5",
        "sell": {
          "id": "minecraft:potion",
          "components": {
            "minecraft:potion_contents": { "potion": "minecraft:water" }
          }
        }
      }
    ]
  }
}
```

Use `"replace": true` to replace the profession's entire Coinage profile. Omit it to add offers to the existing profile. Run `/reload` after editing a datapack and `/coinage trades status` to check the loaded and rejected definitions.

On **26.3**, you can also use Minecraft's native `villager_trade` and `villager_trade_set` registries. Pick `APPEND` to use native trades alongside Coinage profiles, or `DISABLED` to let the native registries control offer generation entirely. Use Coinage profiles on either version for prices such as `2 * silver + 5`, which follow the server's configured exchange rates.

## Mob currency drops

Edit the `[mobDrops]` table in the server's `config/coinage/economy.toml`. Entries set the base value in bronze coins for kills credited to a player. The default rule pays 75 bronze for entities in `#coinage:currency_drops`. Datapacks can extend that tag through `data/coinage/tags/entity_type/currency_drops.json`.

```toml
[mobDrops]
"minecraft:pillager" = 75
"#example:currency_drops" = 40
```

To use the tag in this example, add `data/example/tags/entity_type/currency_drops.json` to a datapack.

```json
{
  "values": ["minecraft:zombie", "minecraft:skeleton"]
}
```

An exact entity ID takes precedence over a tag, a tag takes precedence over a namespace such as `@example`, and a namespace takes precedence over a mob category such as `€monster`. Add an exact entry with value `0` to exclude one mob. Reload datapacks after editing tags. The economy settings also control random variation, health scaling, and the Looting bonus.

## Money bags in loot tables

Put a `coinage:money_bag` in a loot entry and apply `coinage:set_money` to give it a value in bronze. Coinage preserves other custom item data.

For **1.21.1**, add `{"function":"coinage:set_money","value":250}` to the loot entry's `functions` list. The `value` also accepts a vanilla number provider.

For **26.3**, you can share one reward across multiple tables. Put the number `250` in `data/example/context_int_provider/chest_reward.json`, then create `data/example/item_modifier/money_bag_reward.json`.

```json
{
  "type": "coinage:set_money",
  "value": "example:chest_reward"
}
```

Set the money bag loot entry's `"modifier"` to `"example:money_bag_reward"`, or include that reference in its list of modifiers. Change the provider file and reload the datapack to update every table that uses it.

## Build locally

- Windows · `./scripts/build.ps1 -Loader both -Target all`
- Linux · `bash scripts/build.sh both all`

The scripts build each selected target and verify the release JARs in `build/<version>/<loader>/libs/`. Artifact verification requires Python 3.11 or newer.

Coinage uses the [Bare Minimum License](LICENSE). See [NOTICE.md](NOTICE.md) and [LICENSE-UPSTREAM](LICENSE-UPSTREAM) for upstream attribution.
