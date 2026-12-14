# Coinage 2.0.0

One release for Minecraft 1.21.1 and 26.3 on Fabric and NeoForge. The NeoForge recipe sync fix is included.

## Merchandise displays

- [x] Show up to three offers together on existing shops.
- [x] Check rotating bounds on every display and try oversized tool and block models in game.
- [x] Add a Display tab with a live preview, featured offers, automatic cycling and a choice of static, rotating or floating items.
- [x] Let owners hide sold-out offers. For pawn shops, show what the shop wants to buy.
- [x] Render item models without spawning display entities.
- [x] Check frame times in a busy market.

## Shop variants

- [x] Add a merchant’s crate, display case, market shelf, hanging hook, market blanket and enchanted pedestal.
- [x] Share display settings across variants. Support wood finishes and fabric dyes where applicable.
- [x] Keep the walnut and gold controls, recessed slots and compact labels. Check placement, lighting and the floor under each model.

## Merchant contracts

- [x] Let players sign a contract and give it to a shop owner.
- [x] Let employees make a signed book copy of their contract.
- [x] Add a Staff tab for clerks, stockkeepers and managers. Keep ownership, shop removal and earnings collection under owner control.
- [x] Support optional wages and commissions. Show terms before signing and record payments in shop history.
- [x] Enforce permissions on the server. Test copied contracts, revocation, reconnects and automation.

## Before publishing

- [x] Load existing shops on all four builds and verify offers, stock, balances and ownership survive a save and restart.
- [x] Verify new and existing world joins with crafting recipe sync enabled on NeoForge 26.3.
- [x] Review in-game screenshots, update player docs and release notes, set the release date and dry-run all four artifacts.

## Local release checks, December 14, 2026

Two Minecraft clients joined a dedicated server on each build using local test identities. The worlds came from a 0.1.3 fixture. After upgrading and restarting, pawn purchases were in the register and payout items stayed separate. Both players tried to buy the final item. Only one received it and the shop was paid once. The runs also covered barter, payroll, hopper deposits, stale prices and market resets.

The owner saw the full-register alert. Both players saw low stock and sold-out alerts. Restocking and collecting cleared them. An additional NeoForge 1.21.1 run used oversized tool and block models in a temporary resource pack.

### Client frame times

The owner looked toward a market with 100 shops covering all eight designs. The client limit was 120 FPS. Each sample covers about four seconds. Lower values are better.

| Build | Before market, p95 | With market, p95 |
| --- | ---: | ---: |
| Fabric 1.21.1 | 8.72 ms | 8.56 ms |
| NeoForge 1.21.1 | 8.66 ms | 8.75 ms |
| Fabric 26.3 | 8.62 ms | 8.66 ms |
| NeoForge 26.3 | 8.61 ms | 8.74 ms |

These short runs check rendering on one machine. They do not establish server capacity. The local release scripts verified and staged all four JARs. Hosted CI and publishing remain separate steps.
