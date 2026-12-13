# Coinage 2.0.0

One release for Minecraft 1.21.1 and 26.3 on Fabric and NeoForge. The NeoForge recipe sync fix is included. The checklists below track planned work. Add features to the changelog as they land.

## Merchandise displays

- [ ] Show several offers together on existing shops. Arrange blocks, weapons, tools and small items without clipping.
- [ ] Add a Display tab with a live preview, featured offers, automatic cycling and a choice of static, rotating or floating items.
- [ ] Let owners hide sold-out offers. For pawn shops, show what the shop wants to buy.
- [ ] Reuse item models and avoid spawning display entities. Check frame times in a busy market.

## Shop variants

- [ ] Add a merchant’s crate, display case, market shelf, hanging hook, market blanket and enchanted pedestal.
- [ ] Share display settings across variants. Support wood finishes and fabric dyes where applicable.
- [ ] Keep the walnut and gold controls, recessed slots and compact labels. Check placement, lighting and the floor under each model.

## Merchant contracts

- [ ] Let owners issue parchment contracts that show the shop, employee, role and permissions before signing or declining.
- [ ] Add a Staff tab for clerks, stockkeepers and managers. Keep ownership, shop removal and earnings collection under owner control.
- [ ] Support optional wages and commissions. Show terms before signing and record payments in shop history.
- [ ] Enforce permissions on the server. Test copied contracts, revocation, reconnects and automation.

## Before publishing

- [ ] Load existing shops on all four builds and verify offers, stock, balances and ownership survive a save and restart.
- [ ] Verify new and existing world joins with crafting recipe sync enabled on NeoForge 26.3.
- [ ] Review in-game screenshots, update player docs and release notes, set the release date and dry-run all four artifacts.
