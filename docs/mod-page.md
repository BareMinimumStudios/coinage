![Coinage banner](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/branding/coinage-banner.png)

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

## Shops and trading

- **Player shops and pawn shops.** Regular shops sell goods from stock. Pawn shops buy goods at a multi-offer counter. Purchases go into a separate register so collecting them leaves the shop funded. Accept coins or a specific item per offer and collect item payments from a separate register. The header shows which way the trade goes, and each offer shows its price and availability. Use the wheel, gold scrollbar, or arrows to browse longer offer lists.
- **Shop displays.** Show up to three products on a multi-offer counter. For a single offer in a regular shop, choose a crate, angled case, two-tier shelf, hanging hooks, blanket or window sill. Sneak and use the shop in the air to pick its design before placement. Cases, shelves and hooks have 11 wood finishes. Blankets have 16 colors and sills have two stone finishes. Look at the shop for quantities and base prices, then open it to check the live quote.
- **Staff contracts.** Craft a Shop Contract with paper and an ink sac, then use it in hand to sign. Hand the contract to the owner to become a clerk, stockkeeper or manager. Offer a daily wage, commission or both. [See how pay works](https://github.com/BareMinimumStudios/coinage/blob/main/docs/shop-management.md).
- **Order previews and trade history.** Buy or sell one offer, one stack, or as much as the shop and your inventory allow. See the item count and total payment before confirming. Owners can restock, edit offers, and review the last nine completed orders. Server operators can set up shops with unlimited stock or funds.
- **Villagers and wandering traders.** Trade in the familiar layout with recessed slots and clear **You pay** and **You get** labels. Coin prices and payouts show their icons and counts, and eligible trades can draw directly from your purse.
- **Shared supply and demand.** When enabled, Coinage payments affect prices across operator-approved shops. Item payments stay fixed. Prices return to their base values on a configurable timer, which defaults to two hours of game time at 20 TPS.
- **Easy NPC integration.** Open a named Coinage shop from an NPC command, or trade through Easy NPC’s built-in screen. Eligible NPC offers show the shared market quote with the same coin icons and trade labels.

Server owners can configure the economy through Fzzy Config and use datapacks to customize merchant offers and coin drops.

## Shop alerts

A gold warning triangle means an offer has three or fewer trades left. A crate with a red cross marks an unavailable offer. Only the owner sees the full-register icon. Turn off **Shop icons** in Fzzy Config to hide floating warnings. Stock text and price previews remain available.

## Screenshots

![Player shop showing coin prices and stock](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/01-player-shop.png)

![Bulk order showing the item count and total payment](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/03-bulk-order.png)

![Easy NPC trade showing a shared market price and the gold scrollbar](https://raw.githubusercontent.com/BareMinimumStudios/coinage/main/docs/screenshots/06-easynpc-trading.png)

[Browse the in-game gallery](https://github.com/BareMinimumStudios/coinage/tree/main/docs/screenshots).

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
