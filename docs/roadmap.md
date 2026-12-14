# Coinage 2.0.0

One release for Minecraft 1.21.1 and 26.3 on Fabric and NeoForge. The NeoForge recipe sync fix is included. The checklists below track planned work. Add features to the changelog as they land.

## Merchandise displays

- [x] Show up to three offers together on existing shops.
- [ ] Check clearance for oversized tools, block models and weapons from other mods.
- [x] Add a Display tab with a live preview, featured offers, automatic cycling and a choice of static, rotating or floating items.
- [x] Let owners hide sold-out offers. For pawn shops, show what the shop wants to buy.
- [x] Render item models without spawning display entities.
- [ ] Check frame times in a busy market.

## Shop variants

- [x] Add a merchant’s crate, display case, market shelf, hanging hook, market blanket and enchanted pedestal.
- [x] Share display settings across variants. Support wood finishes and fabric dyes where applicable.
- [ ] Keep the walnut and gold controls, recessed slots and compact labels. Check placement, lighting and the floor under each model.

## Merchant contracts

- [x] Let players review, sign or decline a job offer at the shop.
- [x] Let employees make a signed book copy of their contract.
- [x] Add a Staff tab for clerks, stockkeepers and managers. Keep ownership, shop removal and earnings collection under owner control.
- [x] Support optional wages and commissions. Show terms before signing and record payments in shop history.
- [ ] Enforce permissions on the server. Test copied contracts, revocation, reconnects and automation.

## Before publishing

- [ ] Load existing shops on all four builds and verify offers, stock, balances and ownership survive a save and restart.
- [ ] Verify new and existing world joins with crafting recipe sync enabled on NeoForge 26.3.
- [ ] Review in-game screenshots, update player docs and release notes, set the release date and dry-run all four artifacts.
