# Running a shop

Choose **Manage** to open the side tabs. Hover over an icon to see its name. Choose **Offers** to return to the customer view.

## Buy or sell

Choose an offer to check the total. Each tap of **−** or **+** changes the order by one bundle. **Once** selects one bundle, **Stack** aims for a stack, and **Max** checks what you and the shop can trade right now. If you click quickly, wait for the updated total before you confirm. If the shop changes in the meantime, select the amount again.

![Three bundles of wheat cost 90 bronze](screenshots/03-bulk-order.webp)

You can open the purse without changing shop pages. Close it to scroll through offers again. Recipe viewers stay on screen. The balance overlay briefly hides when a Minecraft notification occupies the same corner.

![Purse open above the first page of Willow Farm](screenshots/46-purse-overlay.webp)

## Name a shop and copy offers

Open **Manage → Settings → Shop tools** as the owner or an operator. Enter a name of up to 32 characters and select **Save**. Clear the field and save to restore the default title. The name appears above the customer offers. It doesn't change the command used to open a shop remotely.

Select a product icon to copy that offer. Open **Shop tools** at the destination and select **Paste as new**. This adds a listing in the first free slot. You can also duplicate a listing at the same counter. The clipboard lasts until you disconnect.

- Only the product, quantity and payment terms travel with an offer. Stock, register contents, staff and sales stay where they are.
- A single-product display must be empty. The destination shop’s market rules apply.
- The summary covers up to nine recent orders. Shops show sales minus staff pay. Pawn shops show purchases plus staff pay. Item trades are counted separately.

![Shop name, offer copying and recent earnings](screenshots/39-shop-tools.webp)

## Shop alerts

Look toward a shop from within 12 blocks. The icon turns to face you. It can take a couple of seconds to appear.

| Icon | Meaning |
| --- | --- |
| Gold warning triangle | An offer has only one to three complete trades left. A pawn shop may be short on payout items or coins. |
| Crate with a red cross | At least one offer is out of stock or out of funds. Open the shop to see which one. |
| Register with a gold coin | Only the owner sees this. The register cannot fit a complete payment or purchase. Collect its contents to free space. |

Turn off **Shop icons** in the client settings to hide these warnings. The text still shows availability. Price previews have a separate switch.

![Owner view showing low stock, a sold-out offer and a full register from left to right](screenshots/30-shop-alerts.webp)

Replacing a shop clears its warnings. On a hanging shop, look beside the chain for the low-stock icon.

![Hanging hook with a low stock warning beside the chain](screenshots/32-chain-hook.webp)

## Display performance

Open **Fzzy Config → Coinage → Client**. Each player can adjust how the market looks without changing stock, offers or prices.

- **Shop display distance** controls how far away you can see merchandise. The default is 32 blocks. Choose 12 to 48. The shop blocks themselves stay visible.
- **Shop display quality** starts on **Balanced**. Piles stay full within eight blocks and use fewer copies farther away. **Fast** uses smaller piles even up close. **Full** keeps all the nearby copies. For the previous product distances, use **Full** and 48 blocks.
- **Animate merchandise** turns floating and rotation on or off. With motion enabled, it slows to ten updates per second from 12 blocks away and stops at 20. The editor keeps the detailed preview.

In a crowded market, try **Fast** and 16 blocks first. Price tags and stock warnings keep their usual 12-block range.

## Make an offer

Open **Manage → Edit offers** in a regular shop or **Manage → Wanted items** in a pawn shop. On a counter, click a product icon to switch offers on the current page. The gold border marks the selected offer. Click the **+** beside the icons to start a new offer.

1. Click the product and pick an item from your inventory. The shop copies the item as a sample. You keep the original.
2. Type the quantity, scroll over the quantity field or click **−** and **+**. Hold **Shift** while scrolling or clicking to change it by ten. You can sell a stack even if you only have one sample.
3. Choose the payment. For coins, enter a bronze amount or an expression such as `2 * silver + 5`. For barter, click **Coins**, select an item and enter the number required. Named tokens must match their item data.
4. Choose **Save**. Add goods in **Merchandise** or fund the pawn shop in **Payouts**.

To remove an offer, click the trash can and check the offer number and item. Choose **Delete** to remove it or **Cancel** to keep editing.

![Confirming which offer to remove](screenshots/27-delete-offer.webp)

![Choosing a product from the inventory](screenshots/17-choose-product.webp)

The price covers the whole bundle. Seed Exchange pays 120 bronze for two wheat. At the default rates that’s one silver and 20 bronze.

![Setting a payout of 120 bronze for two wheat](screenshots/16-pawn-editor.webp)

![Willow Farm asks for two emeralds per loaf of bread](screenshots/11-barter.webp)

The customer sees the requested item and count. **Fixed pricing** stays visible even if the customer can’t afford the order.

![One loaf of bread costs two emeralds](screenshots/47-barter-order.webp)

Choose a filled **Money Bag** as the payment item to require a matching physical pouch. Hover over the offer to see the coins inside. Each trade needs its own matching pouch. For example, buying twice requires two pouches with 20 silver and 3 bronze each. Choose **Coins** instead to accept the equivalent value without requiring a bag.

![Hovering over the diamond offer shows a bag worth 20 silver and 3 bronze](screenshots/18-pouch-payment.webp)

![A diamond costs one filled bag](screenshots/19-pouch-order.webp)

A pawn shop buys from you. At Seed Exchange, pressing **+** once takes the order from two wheat to four. Check the payout before selecting **Sell**. You can trade up to 64 bundles at once.

![Selling two wheat for one silver and 20 bronze](screenshots/22-pawn-bulk.webp)

## Stock and purchases

Hover over **?** for a quick explanation. Click it to keep the instructions open, then click **<** to return to the items.

![Regular shop stock and collection](screenshots/23-shop-merchandise.webp)

**Regular shops** sell from **Merchandise**. **Collect** sends your **Coin Balance** to your purse and **Item Payments** such as emeralds to your inventory. **Sales** lists recent orders.

If you ask for specific Coinage coins or a filled money bag as an item payment, buyers still hand over the exact items you requested. Their value goes into the shop’s coin balance. Existing shops also count coins and filled bags still in the register when the shop loads. Coins in your merchandise stay on sale.

**Pawn shops** buy from customers at a multi-offer counter. Set the goods you want under **Wanted items**. Open **Payouts** to add payment items, deposit physical coins with **Coins**, or transfer your balance with **Purse**.

![Pawn shop payouts and separate collection controls](screenshots/20-pawn-payouts.webp)

- **Collect** takes purchased goods from the register and leaves payout funds in place.
- **Refund** returns the remaining coin balance to your purse.
- **Purchases** lists recent orders. With automation enabled, hoppers can take purchases from the register. They cannot take payment items.

Scroll through the trade history or use the arrows below the receipts. The shop records what changed hands, including item payments.

![Rowan and Hazel bought bread and wheat at Willow Farm](screenshots/49-recent-trades.webp)

![Hazel sold carrots and wheat to the pawn shop](screenshots/21-pawn-purchases.webp)

Each register has 27 slots. Anything that won’t fit in your inventory stays there. Even an inexhaustible pawn shop needs space for the goods it buys. A full register stops purchases that won’t fit before money or items change hands.

Existing pawn shops use the counter automatically. When loading a shop saved before the register was introduced, Coinage moves old purchases into the register.

Under **Manage → Settings**, click the hopper to turn automation on or off. The label and the colored square show the current setting.

![Hoppers enabled](screenshots/24-hoppers.webp)

## Regular shop displays

Before placing a shop, sneak and use it while looking into the air. Each use changes the design of the stack in your hand. Stop when you see the design you want, then place it. In Creative you can pick each design directly from the Coinage tab. Pawn shops always use the counter.

The **Counter** supports multiple offers. Use **Items** to set the number of products on the counter, from one to three. Choose **Still**, **Rotate** or **Float**. Drag the preview to turn the counter. This changes your viewing angle only.

Click an item under **Pin (optional)** to keep it on the counter. Click it again to unpin it. Use the arrows or mouse wheel to browse other offers. The remaining spots cycle through the other products every four seconds.

To change an existing shop, click the block icon beside **Offers** to preview and switch between the original counter, merchant crate, angled display case, two-tier shelf, hanging hooks, market blanket and window sill. Every design except the counter accepts one offer. Remove extra offers before switching. Stock and staff stay with the shop.

Both shelf levels show the same product. Hang a single hook below a chain or beam with room for the item underneath. Its tag reads from both sides. Items on a market blanket bob gently above the fabric.

Item payments use the requested item’s icon and count. Their prices stay fixed even when the shared market is enabled. Each single-product display shows the quantity per trade in gold and the base price beside it or below it. The items on display are decorative. A shelf marked **×4** with two silver coins sells four items for two silver.

![A glass case next to four produce crates at the orchard stall](screenshots/31-shop-placement.webp)
![A bookshelf, hanging apple and diamond display case](screenshots/13-case-shelf.webp)
![Market blanket and window sill](screenshots/15-blanket-sill.webp)

Look at the shop to see up to three offers at their base prices. The coin amount buys the whole quantity shown. Open the shop for current market prices. In client settings, **Show shop prices** controls this preview separately from your purse balance.

![An amethyst shard for two emeralds](screenshots/08-prices.webp)

To move a pinned item, click the block icon. Cycle through the positions and click the circular arrow to turn the item 45 degrees at a time. Other products change places to make room. Choose **Done** to return to the display controls. Check the shop in the world to see the item’s angle.

**Available only** hides offers without enough stock for one trade. The offer stays in the list so you can still edit it.

Click the finish name to cycle through 11 woods on cases, shelves and hooks. Blankets have 16 colors and window sills have two finishes. The counter and merchant crate each have one finish. Drag in the preview to inspect the shop from another angle. This only changes your view.

![Merchant crates displaying oak logs, apples and iron ingots](screenshots/33-merchant-crates.webp)

![Orange blanket in the display editor](screenshots/29-blanket-preview.webp)

![Block icon beside Offers and live counter preview](screenshots/25-display-style.webp)

![Rotate a pinned item with the circular arrow](screenshots/26-rotate.webp)

## Item commissions

You can order items from another player without a shop. Craft a **Shop Contract** with paper and an ink sac. Use it and select **Commission an item**. The **Sign** button on the parchment is for shop jobs.

### Choose what counts

Search the catalogue for any registered item. You don’t need to have one. If you already own an example, **Use a sample** copies its details and leaves the item in your inventory.

| Match | What the supplier can deliver |
| --- | --- |
| Exact match | The same item with the same components, including its name, enchantments and wear. A catalogue entry uses the default item. |
| Any variant | Any stack of that item, including damaged or renamed versions. A different item type won’t count. |
| Custom | An item that meets every listed requirement. Extra enchantments are fine. |

For a diamond sword, select **Custom → Requirements**. Enter `sharpness 3, unbreaking 2` and `75` for durability. The sword needs at least Sharpness III, Unbreaking II and 75% durability left. **Browse** lists enchantments from the server, including modded IDs. Pick up to four and edit their minimum levels. If you enter an item name, capitalization must match. Check that the combination can be obtained in your pack.

### Order a crafted item

Start with the finished item in the catalogue. Choose **Custom → Requirements** and open the workshop or brewing options. You can leave the enchantment field empty. The supplier can check all requirements under **Details** before signing.

- **Steel sword** — Pick **Temper and Tang**, choose **Fine** for minimum grade, **Honed** for the trait and **Keen** under Geometry. Click the rank until it reads **2+**. A Superior blade with Keen III qualifies if it also has Honed. A blade that used to have Keen III and now has Keen I fails.
- **Armor** — Pick a chestplate and request Adamant with Plated III or better. Helmet and boot finishes depend on the piece.
- **Bows and crossbows** — Set the minimum bowyer quality as a percentage. You can also choose a trait tier. Crossbows support Ratchet Lock and a minimum rank.
- **Root and Remedy** — Choose an antidote, open **Root and Remedy**, enter `cleansing` for the recipe and choose **Refined** for minimum quality. This means `rootandremedy:cleansing`. Use a full recipe ID for a different namespace. Recipe IDs and available combinations depend on your pack.

Click a choice to cycle through it. Leave any field optional to accept any value for that property. **Clear** resets the crafting choices. Coinage checks the item's recorded grade, trait, finishes or batch when you deliver. Wear, grade, traits and finishes stay on the item. Public deliveries also keep the original maker stamps.

![Requesting a Fine or better steel sword with Honed and Keen II on NeoForge 26.3](screenshots/52-steel-sword.webp)

![Diamond sword requirements and the enchantment picker](screenshots/51-custom-requirements.webp)

### Set the deadline and sign

1. Enter the quantity and **total** price. For example, `2 * silver + 3` covers the entire batch of 12 golden apples.
2. Use a preset, select seconds, minutes, hours or days for a number, or enter a mixed duration such as `2d 6h 30m`. Deadlines start when you reserve payment and use real time, including server downtime.
3. In **Order details**, add an optional title and notes. Notes are instructions for the supplier. Only the match settings control what counts.
4. Enter an online player's account name in **Invited player** to restrict the scroll to that account. Leave it blank to let anyone holding the scroll accept or decline. A private signature hides the supplier's name after acceptance, though the customer still knows whom they invited.
5. Choose how to sign. **Player** uses your account name. **Nickname** previews the name supplied by the server. If no nickname is available, choose **Custom** or **Private**. If it changes before signing, select **Nickname** again to confirm. **Custom** lets you enter a name such as Willow Farm. **Private** displays Anonymous. A tilde marks a custom name or a nickname that differs from the account name.
6. **Sign & reserve** uses one blank contract and sets the full payment aside. Give the scroll to the intended supplier. A copied scroll cannot claim a second payment.

![Inviting Hazel and replacing a lost scroll in Orders](screenshots/53-invite-and-replace.webp)

### Deliver and collect

The supplier can read **Details** before selecting **Review & sign** and choosing their own display name. **Review delivery** shows matching stacks. Select the stacks to include, hover to check their details and set a batch quantity. The count beside each stack shows how many will be taken out of that stack. Confirm with **Deliver items**. A changed stack requires another review.

![Willow Farm commissions golden apples and the supplier delivers two batches](screenshots/50-item-commission.webp)

Open **Orders** in the inventory purse or type `/coinage commissions`. **Requested** shows orders you placed. **Accepted** shows work you took on. **Completed** includes paid, declined, expired and cancelled orders. The supplier gets paid automatically on the last delivery, even when the customer is offline. **Collect items** takes what fits and leaves the rest for later.

If a scroll goes missing before acceptance, put a blank contract in your inventory. Open **Orders → Requested → Replace scroll** and confirm. Only the new scroll will work. The invitation, price, reserved coins and deadline stay the same.

Delivery notices show how many items have arrived and when payment clears. If you're away, the latest update for each order waits until you reconnect. Open **Completed** for pickups, refunds and returned items.

Before acceptance, the customer can cancel even if the scroll is lost. After acceptance, both players must agree. A decline, cancellation or missed deadline refunds the customer. The supplier can recover partial deliveries with **Take items back**. If a purse is full, make room and retry.

### Server settings and privacy

Fzzy Config’s **Item commissions** section defaults to 12 outstanding orders per player, 4,096 items per order and deadlines from one second to seven days. The form starts at 48 hours within the configured range. Set minimum and maximum durations in seconds. The reminder defaults to one hour before expiry or the last quarter of a shorter order. Set it to zero to disable reminders. Disabling commissions or player payments stops new orders while allowing existing orders to settle.

Display names never grant access. The server uses the original player IDs for permissions and payments. **Private** shows Anonymous on the commission. If you supply a private order, your Temper and Tang maker, reforger, bowyer or jeweler credit reads **Anonymous** on the delivered item. Root and Remedy batches omit your maker credit. Other crafters keep theirs. The preview shows what the buyer will receive. If the order expires or both players cancel, you get your items back with their original stamps.

Coinage still checks request text, samples and deliveries for identifying information such as a name in custom lore. The handoff, player list, chat and personal clues in your notes can still identify you. Operators can hold a scroll and run `/coinage commissions inspect`, or append the order ID or the account name used when signing to look up participants.

### Operator tools

- Run `/coinage commissions inspect Hazel` to find order IDs and see delivery progress. To close an abandoned or disputed order, run `/coinage commissions resolve <id> refund` with its ID. This bypasses mutual cancellation. The buyer gets the full payment back and the supplier can collect any partial deliveries. A paid or closed order cannot be reversed.
- Run `/coinage balance offline Hazel` or supply a UUID to check a purse in bronze. This read-only command uses the current balance, including payments and refunds since logout. Coinage remembers account names when players connect. With Remnant installed, it can also look up older names from offline profiles. If a name is unknown or ambiguous, use the UUID.

## Staff

1. Craft **one paper and one ink sac** together. Picking up paper unlocks the recipe. You can also find **Shop Contract** in the Coinage Creative tab.
2. Use the contract in hand. Check your name and the stack size, then choose **Sign** or **Sign all**. Cancel to leave the stack blank. Signed contracts shimmer and show the signer in gold. Contracts signed by the same player stack up to 16. Split off one and hand it to the owner.
3. The owner holds it in their main hand and opens **Manage → Staff**.
4. Choose the role, agree on any pay and select **Hire**. Each successful hire consumes one signed contract. Only give contracts to owners you want to work for.

![Hazel reviews three contracts before signing](screenshots/48-contract-signing.webp)

| Role | Access |
| --- | --- |
| Clerk | Add stock |
| Stockkeeper | Add and take stock, view trades |
| Manager | Stockkeeper access, plus editing offers and displays |

Shop owners control staffing, hopper settings, funding and collections. A contract grants access only at that shop. Ownership stays with the shopkeeper. Each shop can have up to 24 signed and pending contracts combined.

### Pay

![Hazel signs a contract and Rowan chooses a role, daily wage and commission](screenshots/42-contract.webp)

| Pay setting | Choices |
| --- | --- |
| Daily wage in bronze | Off, 5, 10, 25, 50, 100, 250 or 500 |
| Commission per coin order | Off, 1%, 2%, 5%, 10%, 15% or 20% |

Select each control to cycle through the choices. For example, a manager on 25 bronze a day plus 5% earns 35 bronze on the first eligible two-silver order of the day at default rates. Another identical order that day pays 10 bronze. Orders by the owner or staff don’t trigger pay.

![Manager with a daily wage of 25 bronze and 5% commission](screenshots/10-pay.webp)

Before hiring, click the daily amount and percentage to change them. Both start at zero. Inexhaustible shops only support unpaid roles.

- The first qualifying customer coin trade in each 24,000 ticks of world time pays the daily wage in bronze. Missed days do not accumulate.
- Barter does not trigger payroll. Commission uses the coin total for the whole order and rounds down to whole bronze. A 5% share of a two-silver sale earns 10 bronze at the default exchange rates. The shop can promise up to 100% across all invitations and signed contracts.
- The shop pays from its balance after the trade. Pawn shops need enough left after paying the seller. The owner’s and signed employees’ own trades never trigger pay.
- Contracts are paid in roster order. If the shop cannot cover an employee’s payment, that employee skips the commission and the wage can still be paid on a later trade that day. Staff can receive funds offline. Hover over a receipt in **Sales** or **Purchases** to see total staff pay.

After signing, bring a plain book and choose **Staff → Copy** to keep a signed record. This uses one book. The document records the role, pay and shop coordinates. Giving it to another player does not give them permission to work at the shop.

Choose **Revoke** and confirm to cancel an invitation or end a contract. An employee can choose **Leave job** from the same tab.

## Open a shop by name

In Fzzy Config, go to **Shop market > Public shop shortcuts** (remoteShops). Leave this empty if you want players to visit shops in person.

Enter **bakery** as the name and **minecraft:overworld 20 64 8** as the value. Replace the dimension and X, Y, Z coordinates with the location of an existing shop block.

Players can run **/coinage shop open bakery** from anywhere. For Easy NPC, select **Execute as player** and enter **coinage shop open bakery**. The name appears in command suggestions, so use this only for public shops. Players can skip the NPC and open the shop directly.

The shop chunk must stay loaded. Remote customers trade against the same stock and register. Management still requires visiting the shop. Adding a shortcut leaves market approval unchanged and works even when dynamic pricing is off.

## Market pricing

Look at a shop and run `/coinage shop manage` as an operator. You can also open **Manage** at the shop. Choose the chart tab, **Market**, then **Join market** or **Leave market**. This works on another player's shop without taking ownership. Only operators can change approval. Remote shop shortcuts remain trading-only.

![Operator market controls](screenshots/34-shop-market.webp)

Enable **Shop market** in Fzzy Config. An operator can then open **Market → Manage prices** or run `/coinage market` anywhere. The list applies to every participating shop. Choose **Add item**, search by name or item ID, and select the item.

![Market Manager](screenshots/36-market-manager.webp)

- **Fixed** sets one price per item. At 7 bronze each, four apples always cost 28 bronze.
- **Dynamic** sets a minimum, base and maximum. At 3, 5 and 8 bronze per carrot, four carrots start at 20 bronze and stay between 12 and 32. You can enter expressions such as `2 * silver + 10`. Save stores the result in bronze.
- **Limits only** keeps the owner's base and bounds the final price. Use two values in Fzzy Config for this option.

![Setting a dynamic carrot price](screenshots/37-market-price.webp)

Owners can change the quantity. For fixed and dynamic rules, the server calculates the coin amount automatically and locks the price field. Leaving the market restores the shop's previous prices. A new offer created under a lock starts with the server base. Item payments stay unchanged. Eligible Easy NPC coin trades also use the rules.

![A locked price in the owner's offer editor](screenshots/38-market-lock.webp)

### Price history

In **Market Manager**, select an item and choose **History**. The latest six market orders show what a customer bought or sold and the price of one bundle. In this example, Hazel bought four individual carrots for 20 bronze. History shows the price for a single carrot, five bronze.

The world keeps the 256 most recently traded item types through price resets and restarts. Eligible Easy NPC trades count too. Owner self-trades, barter and independent shops stay out of this history.

![Carrot trade in Market Manager](screenshots/40-price-history.webp)

### Pack settings

Use **Shop market → Market Manager prices** or edit the matching section in `config/coinage/economy.toml`. Prices are positive whole numbers in bronze per item.

```toml
[market.priceLimits]
"minecraft:apple" = "7"
"minecraft:carrot" = "3..5..8"
"minecraft:bread" = "20..30"
```

Operators can also run `/coinage market set minecraft:carrot 3..5..8` or `/coinage market remove minecraft:carrot`. Removing the rule returns the item to ordinary supply and demand in participating shops. Pausing the market keeps enrollment and uses the shop's own prices.

## Operator controls

Look at a shop or pawn shop within six blocks. These commands require permission level 2.

| Command | What it does |
| --- | --- |
| `/coinage shop manage` | Opens the management screen for the shop you are looking at. |
| `/coinage shop inspect` | Privately lists the owner, coin balance in bronze, market status, offers, current prices and available units. Add a page number to see more offers. |
| `/coinage shop market` | Checks whether the shop is approved and whether the server market is running. |
| `/coinage shop market true` | Approves the shop for shared pricing. |
| `/coinage shop market false` | Restores fixed prices and stops trades from affecting the market. |

A shop starts approved if an operator places it or claims it first. Opening someone else’s shop leaves their pricing alone. Inspection works without ownership or a staff contract and never claims an unowned shop. Approval stays with the shop across restarts. Shops saved before this setting was added start with fixed prices.

Enable the shared market in Fzzy Config to activate approved shops. Only Coinage payments participate. Trades for emeralds or other items always use the amount the owner set. Opening a shop remotely uses the same rules as visiting it in person.

### Avoid profitable buyback loops

The price limits apply to each offer independently. Players can wait for the reset or move the price by trading in bulk. Compare prices for the same quantity, including trades at other shops and NPCs.

For example, a shop with a base price of 100 bronze can sell as low as 50. A pawn shop with a base payout of 30 can pay up to 45. Even at those extremes, buying and reselling the same item loses at least five bronze. If the payout can exceed the lowest selling price, reduce the payout or keep those offers at fixed prices.
