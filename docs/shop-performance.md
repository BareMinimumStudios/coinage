# Shop rendering performance check

Coinage 2.1.0 at `d3225bf` retains the existing crate piles and shelf displays. Reducing distant copies failed to improve FPS consistently across the four targets.

## Test setup

Run two automated Minecraft clients at 1120 × 768 against a local dedicated server with EasyNPC installed. Use Balanced quality, a 32-block display distance and VSync off. Give each JVM four processors and 2,400 MiB of heap. These measurements came from an i7-14700K and RTX 5070 shared by all three processes.

1. Place rows of 20 shops, stepping up one block every two rows. Mix crates, glass cases, shelves, hooks, blankets, sills and counters. Change one fifth of the stock every second.
2. Walk the clients in opposite directions and back. Open the same shop twice per 260-tick stage. Buy one emerald for 30 bronze each time, staggering confirmations by ten client ticks.
3. Warm up at 50 shops. Compare current and experimental rendering in the same processes. Run current then experimental at 50 and 250, reverse that order at 100, then run current, experimental, experimental, current at 500. Average the two clients' reported FPS over seconds 2–13, including the trade menus.
4. Verify 22 emeralds and 9,340 bronze per player after all eleven stages. Check the shop has four emeralds and 1,320 bronze. Leave the market and check that all 500 shop references clear after chunk unload and garbage collection.

## Same-session measurements

The experiment drew one item per crate and one per shelf level from 12 blocks away. These figures compare that change alone. Both paths kept the memory and network changes enabled.

| Build | Shops | Current FPS | Reduced detail FPS | Change |
|---|---:|---:|---:|---:|
| Fabric 1.21.1 | 50 | 652.0 | 613.2 | -5.9% |
| Fabric 1.21.1 | 100 | 487.9 | 483.5 | -0.9% |
| Fabric 1.21.1 | 250 | 362.3 | 360.5 | -0.5% |
| Fabric 1.21.1 | 500 | 279.1 | 280.6 | +0.5% |
| Fabric 26.3 | 50 | 825.8 | 825.4 | -0.1% |
| Fabric 26.3 | 100 | 553.2 | 578.0 | +4.5% |
| Fabric 26.3 | 250 | 343.2 | 346.5 | +1.0% |
| Fabric 26.3 | 500 | 262.6 | 249.8 | -4.9% |
| NeoForge 1.21.1 | 50 | 650.3 | 645.5 | -0.7% |
| NeoForge 1.21.1 | 100 | 467.2 | 467.2 | +0.0% |
| NeoForge 1.21.1 | 250 | 332.1 | 331.1 | -0.3% |
| NeoForge 1.21.1 | 500 | 248.4 | 248.1 | -0.1% |
| NeoForge 26.3 | 50 | 739.0 | 787.2 | +6.5% |
| NeoForge 26.3 | 100 | 535.0 | 533.8 | -0.2% |
| NeoForge 26.3 | 250 | 340.8 | 343.2 | +0.7% |
| NeoForge 26.3 | 500 | 234.5 | 233.3 | -0.5% |

## Interpreting the results

Separate launches of the same build produced substantially different results. For example, Fabric 26.3 went from 231 to 270 FPS at 500 shops without a code change. Use repeated same-session comparisons before attributing small differences to a renderer change. The exact cause of the earlier slowdown remains unconfirmed.

In the separate four-stage rerun of the current build, all eight clients left both shop inventories uninitialized at all 500 displays. No block-entity update packets arrived during the measured 500-shop windows. Other traffic, including chunk data and trades, still used bandwidth. Both clients and each server released all tracked shops after leaving.
