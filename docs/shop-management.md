# Running a shop

Choose **Manage** to open the side tabs. Hover over an icon to see its name. Choose **Offers** to return to the customer view.

## Make an offer

Open **Manage → Edit offers**. On a counter, choose **New offer** to add another trade.

1. Click the product and pick an item from your inventory. The shop copies the item as a sample. You keep the original.
2. Type the quantity per trade or use **−** and **+**. You can sell a stack even if you only have one sample.
3. Choose the payment. For coins, enter a bronze amount or an expression such as `2 * silver + 5`. For barter, click **Coins**, select an item and enter the number required. Named tokens must match their item data.
4. Choose **Save**. Add merchandise or payment items in **Stock**.

![Choosing a product from the inventory](screenshots/17-choose-product.png)

The price covers the entire stack. At the default rates, `200` buys four diamonds for two silver in this example. A regular shop sells the diamonds. A pawn shop buys them from the customer.

![Setting a pawn shop payout for four diamonds](screenshots/16-pawn-editor.png)

![Editing the number of emeralds a customer pays](screenshots/11-barter.png)

Choose a filled **Money Bag** as the payment item to require a matching physical pouch. Hover over the offer to see the coins inside. Each trade needs its own matching pouch. For example, buying twice requires two pouches with 20 silver and 3 bronze each. Choose **Coins** instead to accept the equivalent value without requiring a bag.

![A pouch payment and an ordinary coin price](screenshots/18-pouch-payment.png)

A regular shop sells goods from stock. A pawn shop buys goods from customers. Both currently support the same display styles. On a pawn shop, the display shows what the shop wants to buy.

| Shop | Coin trades | Item trades |
| --- | --- | --- |
| Regular | The customer pays into the shop balance. | The customer's payment goes into the register. |
| Pawn | The shop pays from its balance and stores purchases in stock. | The shop pays from stock and stores purchases in the register. |

Item trades put what the customer hands over in a separate 27-slot register. Choose **Manage → Stock → Collect** to move those items into your inventory and any stored coins into your purse. Items that don’t fit stay in the register. A full register blocks new trades that need more space.

## Display

![Seven display styles in Minecraft](screenshots/07-displays.png)

The **Counter** supports multiple offers. Use **Items** to set the number of products on the counter, from one to three. Choose **Still**, **Rotate** or **Float**. Drag the preview to turn the counter. This changes your viewing angle only.

Click an item under **Pin (optional)** to keep it on the counter. Click it again to unpin it. Use the arrows or mouse wheel to browse other offers. The remaining spots cycle through the other products every four seconds.

Choose **Style** to switch between the original counter, merchant crate, angled display case, two-tier shelf, hanging hooks, enchanted pedestal, market blanket and window sill. Every design except the counter accepts one offer. Remove extra offers before switching. Stock and staff stay with the shop.

Use the button below the design name to cycle through 11 wood finishes, 16 blanket colors or two stone finishes for the sill. Both shelf levels show the same product. Hang a single hook below a beam with room for the item underneath. Its tag reads from both sides. Items on a market blanket bob gently above the fabric.

Item payments use the requested item’s icon and count. Their prices stay fixed even when the shared market is enabled. Each single-product display shows the quantity per trade in gold and the base price beside it or below it. The items on display are decorative. A shelf marked **×4** with two silver coins sells four items for two silver.

![Regular counter and merchant crate](screenshots/12-counter-crate.png)
![Glass display case and two-tier shelf](screenshots/13-case-shelf.png)
![Hanging hooks and enchanted pedestal](screenshots/14-hooks-pedestal.png)
![Market blanket and window sill](screenshots/15-blanket-sill.png)

Look at the shop to see up to three offers at their base prices. The coin amount buys the whole quantity shown. Open the shop for current market prices. In client settings, **Show shop prices** controls this preview separately from your purse balance.

![An amethyst shard for two emeralds](screenshots/08-prices.png)

To move a pinned item, choose **Style**. Cycle through the positions and turn the item in 45-degree steps. Other products change places to make room. Choose **Done** to return to the display controls. Check the shop in the world to see the item’s angle.

![Single-offer display settings](screenshots/09-style.png)

**Available only** hides offers without enough stock for one trade. A pawn shop also needs enough room and coins to buy the goods. The offer stays in the list so you can still edit it.

## Staff

1. The worker uses plain paper on the shop to sign a contract. Give the signed paper to the owner.
2. The owner holds it in their main hand and opens **Manage → Staff**.
3. Choose the role, agree on any pay and select **Hire**. Hiring consumes the paper. A copy cannot hire the same player again.

| Role | Access |
| --- | --- |
| Clerk | Add stock |
| Stockkeeper | Add and take stock, view trades |
| Manager | Stockkeeper access, plus editing offers and displays |

Shop owners control staffing, hopper settings, funding and collections. A contract grants access only at that shop. Ownership stays with the shopkeeper. Each shop can have up to 24 signed and pending contracts combined.

### Pay

![Offering a clerk a daily wage and commission](screenshots/10-pay.png)

Before hiring, click the daily amount and percentage to change them. Both start at zero. Inexhaustible shops only support unpaid roles.

- The first qualifying customer coin trade in each 24,000 ticks of world time pays the daily wage in bronze. Missed days do not accumulate.
- Barter does not trigger payroll. Commission uses the coin total for the whole order and rounds down to whole bronze. A 5% share of a two-silver sale earns 10 bronze at the default exchange rates. The shop can promise up to 100% across all invitations and signed contracts.
- The shop pays from its balance after the trade. Pawn shops need enough left after paying the seller. The owner’s and signed employees’ own trades never trigger pay.
- Contracts are paid in roster order. If the shop cannot cover an employee’s payment, that employee skips the commission and the wage can still be paid on a later trade that day. Staff can receive funds offline. Hover over a receipt in **Trades** to see total staff pay.

After signing, bring a plain book and choose **Staff → Copy** to keep a signed record. This uses one book. The document records the role, pay and shop coordinates. Giving it to another player does not give them permission to work at the shop.

Choose **Revoke** and confirm to cancel an invitation or end a contract. An employee can choose **Leave job** from the same tab.

## Operator controls

Look at a shop or pawn shop within six blocks. These commands require permission level 2.

| Command | What it does |
| --- | --- |
| `/coinage shop inspect` | Privately lists the owner, coin balance in bronze, market status, offers, current prices and available units. Add a page number to see more offers. |
| `/coinage shop market` | Checks whether the shop is approved and whether the server market is running. |
| `/coinage shop market true` | Approves the shop for shared pricing. |
| `/coinage shop market false` | Restores fixed prices and stops trades from affecting the market. |

A shop starts approved if an operator places it or claims it first. Opening someone else’s shop leaves their pricing alone. Inspection works without ownership or a staff contract and never claims an unowned shop. Approval stays with the shop across restarts. Shops saved before this setting was added start with fixed prices.

Enable the shared market in Fzzy Config to activate approved shops. Only Coinage payments participate. Trades for emeralds or other items always use the amount the owner set. Opening a shop remotely uses the same rules as visiting it in person.
