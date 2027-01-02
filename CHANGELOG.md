# Changelog

All notable changes to Coinage are documented here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and Coinage uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html) for mod versions.

## [Unreleased]

## [2.1.4] - 2027-01-02

### Changed

- The shop owner screen now shows **Coin Balance** and **Item Payments** separately. Hover over **Collect** to see where payments will go.

### Fixed

- Regular shops now credit coins and filled money bags received as item payments to the shop balance. **Collect** sends their value to your purse and other payments, such as emeralds, to your inventory.
- Existing shops count coins and filled bags left in the register when they load. Reloading the shop or pressing **Collect** again cannot credit the same payment twice. Merchandise and pawn shop purchases stay in place.

## [2.1.3] - 2026-12-29

### Added

- Commission items with a Shop Contract. Choose exact, any variant or custom requirements, add notes and set a deadline. Both players can sign with a display name or privately.
- Specify Temper and Tang grades, traits, ranked finishes and bow quality, or a Root and Remedy recipe and minimum batch quality.
- Review stacks before each delivery and track orders in the purse. Escrow pays the supplier on completion and returns coins and partial deliveries on cancellation or expiry.
- Invite a specific player to a commission or replace an unsigned scroll from Orders without reserving coins twice.
- Receive delivery, payment and refund notices, including updates missed while offline.
- Operators can refund unfinished commissions and check offline purse balances by name or UUID. Remnant can supply missing offline profiles when installed.
- Configure minimum and maximum durations and deadline reminders in Fzzy Config. Operators can inspect commission participants.
- Use the minus and plus buttons to adjust an order one offer at a time. Market arrows compare the current price with the base price.
- Review the signer and stack size on a parchment screen before signing shop contracts.
- Client settings for high contrast, reduced motion, compact balance and shop previews, automatic balance fading and trade sounds.

### Changed

- Shop warnings and prices fade near the edge of their display range. Shop tabs use matching pixel icons and completed trades show a green confirmation.
- Shop offers show stock and price together. Hold Shift over an offer to see its pricing rules and any market changes.
- Bulk orders separate quantity from payment and highlight the selected amount. Sold-out rows have a darker background.
- Shop controls and the purse amount editor share the walnut frame, gold highlights and higher-contrast text.

### Fixed

- Coin conversion respects trade and crafting output slots. Merchant refunds require the payment to leave the input slot.
- Repeated shop removal, trade confirmations and commission pickups can no longer release the same goods or coins twice.
- Purse withdrawals and piggy bank transfers check available space before moving any coins.
- Preview server nicknames before signing and prevent fallback to account names. Private deliveries hide the supplier’s Temper and Tang and Root and Remedy stamps. Returned items keep their original attribution.
- A replacement shop no longer inherits floating stock or register alerts from the previous shop.
- Rapid quantity changes refresh the order preview even on slower connections. Confirming still requires a current price.
- Barter orders keep their fixed pricing label after a trade completes or fails.
- The balance display makes room for Minecraft notifications. Scrolling with the purse open leaves the shop page in place.
- Opening the purse hides underlying shop button tooltips and keeps your inventory or shop on screen so recipe viewers can keep drawing their panels.
- Restored shop offer and trade history tooltips on Minecraft 1.21.1.

## [2.1.2] - 2026-12-29

### Fixed

- The purse button and shortcut now work only in your player inventory, Creative inventory tab and Coinage shops while a screen is open. You can still open the purse from gameplay and pay merchants from your balance.
- Long payment and result labels no longer overlap on the merchant screen.

## [2.1.1] - 2026-12-28

### Added

- Adjust how far away shop items appear, choose their display quality, and turn item animations on or off in client settings.

### Changed

- Shops reuse item models and price labels and draw fewer duplicate items at a distance.
- Clients no longer allocate stock and register inventories just to display a shop.
- Servers avoid resending unchanged shop warnings when players briefly leave and reenter icon range.

## [2.1.0] - 2026-12-27

### Added

- Name shops, copy offers between shops and review earnings or spending for the last nine orders under **Settings → Shop tools**.
- See the six most recent trades for an item in **Market Manager → History**, including eligible Easy NPC trades.

### Changed

- Reduced allocations when calculating market prices while preserving rounding and balance limits.

### Fixed

- Corrected the offer copy hint in Shop tools. A book is only needed to copy a staff contract.
- Refresh remaining stock after fixed-price Easy NPC trades.
- Check the acting player’s operator permissions when a redirected command changes market prices.

## [2.0.0] - 2026-12-14

### Added

- Operators can open Market Manager with `/coinage market` to set fixed or dynamic prices in Fzzy Config. Participating shops automatically lock coin prices and scale them by quantity.

- Craft a Shop Contract with paper and an ink sac. Sign up to 16 at once and give them to shop owners.
- Center the single platinum coin in inventory slots.
- Spot low stock, sold-out offers and full registers by the gold triangle, crossed-out crate and coin register above nearby shops. Turn off **Shop icons** in client settings to hide the floating warnings. Offer rows now show availability as text only.
- Set a coin price or request a specific item. Collect item payments from a separate register.
- Use a counter for multiple offers or a single-product display for one. Shelves, crates and cases show the base price.
- Restyle a shop with a crate, angled case, two-tier shelf, hanging hooks, blanket or window sill. Choose a design before placing the shop by sneaking and using it in the air, or pick one from Creative. Cases, shelves and hooks have 11 wood finishes. Merchant crates have one finish and keep uneven piles inside the rim. Models, textures and interface artwork adapted from Spud’s Shops by Spudacious5705 under MIT.
- See quantities and base prices when looking at a shop. The optional preview has its own client setting.
- Offer daily wages and commissions from shop funds. Signed copies record the terms and trade receipts show staff pay.
- Display up to three items together. Drag the preview to turn the counter, position a pinned item, hide unavailable goods, or set items to rotate or float.
- Hire clerks, stockkeepers or managers with signed contracts. Review permissions on parchment and keep a signed book copy.

### Changed

- Pawn shops now use counters only. Collect purchases from the register and keep payout items separate. Upgrading a 0.1.x world moves previous pawn shop purchases into the register.
- Regular shops and pawn shops share the same colors. **Sells items** and **Buys items** show the direction of trade. Coin and item prices line up in one column.
- Shared pricing is off by default. Only approved shops and eligible Easy NPC trades participate. Item payments stay fixed.
- Manage stock, offers, displays, staff, trades, and hopper settings from the shop’s side tabs.
- Show prices in coins on offer cards and tooltips. Give the optional balance overlay the same walnut and gold finish.

### Fixed

- Inventory sorting can no longer activate shop controls. Players can sort their inventory without collecting purchases or transferring coins.
- Fit oversized merchandise to the available display space and keep the current management tab when the screen resizes.
- Fixed the Creative purse shortcut interfering with search and opening against the wrong inventory.
- Fixed dragging the offer scrollbar and display preview on 26.3. Leave room for EMI search on short screens on both Minecraft versions.
- Rotate the merchandise with the shop in the preview, including crate piles, case inserts and both shelf levels.
- Prevent flowing water from washing away thin shop displays on 1.21.1.
- Refresh the staff list while management is open and hide stock slots outside management.
- Fixed a disconnect when NeoForge 26.3 syncs the piggy bank coloring recipe on world join (#2).

## [0.1.3] - 2026-12-04

### Fixed

- Keep the top face of blocks visible beneath regular, pawn, and inexhaustible shops.

## [0.1.2] - 2026-11-29

### Added

- Shop price previews show the base price, current price, and time until the shared market resets.
- Buy or sell in bulk from the dedicated shop screen with a visible order total before confirming. Shop owners can inspect their last nine completed trades.
- Customer offer lists show current prices and availability. Shop owners restock in a separate Manage view, and rejected orders explain what needs to change.

### Changed

- Updated Coinage to the Bare Minimum License v1.1.
- Gave regular and pawn shops distinct wood finishes, compact controls, and clear buying and selling labels.
- Retained the merchant layout for villagers and Easy NPC while adding recessed slots, gold scrollbars, and coin totals under **You pay** and **You get**.
- Recolored the purse popup in walnut and gold while preserving the four coin icons.

### Fixed

- Kept the purse icon clear of the frame on shop and merchant screens.
- Updated the 26.3 NeoForge mod icon metadata to use the supported field.

## [0.1.1] - 2026-11-27

### Changed

- Shared market price quotes now use a running supply total, so looking up a price avoids scanning every traded item.
- Build and publish scripts validate the changelog entry for the current version. Modrinth, CurseForge, and GitHub Releases share those notes.

## [0.1.0-dev] - 2026-11-27

### Added

- First Coinage alpha for Minecraft 1.21.1 and 26.3 on Fabric and NeoForge.
- Earn, carry, and exchange bronze, silver, gold, and platinum coins. Each tier stacks to 100 and defaults to a 100:1 exchange rate with the next tier.
- Store money in your purse or piggy bank, withdraw coins or money bags, and opt in to automatic coin collection.
- Set up player shops, pawn shops, and merchant trades. Server owners can enable shared supply and demand pricing with a configurable reset interval.
- Open Coinage shops through Easy NPC or apply market prices to eligible Easy NPC trades.
- Configure the economy through Fzzy Config and customize merchant offers and loot through datapacks.

[Unreleased]: https://github.com/BareMinimumStudios/coinage/compare/v2.1.4...HEAD
[2.1.4]: https://github.com/BareMinimumStudios/coinage/compare/v2.1.3...v2.1.4
[2.1.3]: https://github.com/BareMinimumStudios/coinage/compare/v2.1.2...v2.1.3
[2.1.2]: https://github.com/BareMinimumStudios/coinage/compare/v2.1.1...v2.1.2
[2.1.1]: https://github.com/BareMinimumStudios/coinage/compare/v2.1.0...v2.1.1
[2.1.0]: https://github.com/BareMinimumStudios/coinage/compare/v2.0.0...v2.1.0
[2.0.0]: https://github.com/BareMinimumStudios/coinage/compare/v0.1.3...v2.0.0
[0.1.3]: https://github.com/BareMinimumStudios/coinage/compare/v0.1.2...v0.1.3
[0.1.2]: https://github.com/BareMinimumStudios/coinage/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/BareMinimumStudios/coinage/compare/7c9dbe9...v0.1.1
[0.1.0-dev]: https://modrinth.com/mod/coinages/versions
