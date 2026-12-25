package net.bms.coinage

import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal class ShopMenu(id: Int, playerInventory: Inventory, internal val shop: ShopEntity, private val remoteName: String? = null) :
    AbstractContainerMenu(MenuType.GENERIC_9x6, id) {
    private val display = SimpleContainer(54)
    private val trades = ShopTradeControls(shop, display)
    private val viewer = playerInventory.player
    private var page = 0
    private var stockView = false
    private val management = ShopManagement(shop, viewer, remoteName == null)

    fun canEdit(player: Player) = remoteName == null && shop.canEdit(player)
    private var operator = false
    private var marketEnabled = false
    private var limits = emptyMap<String, String>()
    private var manager = false
    private var shownPage = -1
    private var shownRevision = -1L
    private var shownOffers = emptyList<ShopOffer>()
    private var shownPrices = emptyList<Long>()
    private var marketRevision = -1L
    private var marketResetMinutes: Long? = null
    private var marketExpression: String? = null

    init {
        for (slot in 0 until 54) {
            val x = 8 + slot % 9 * 18
            val y = 18 + slot / 9 * 18
            if (slot in 9..35) {
                addSlot(object : Slot(shop.stock, slot - 9, x, y) {
                    override fun getItem(): ItemStack = if (stockView) super.getItem() else ItemStack.EMPTY
                    override fun mayPlace(stack: ItemStack): Boolean = stockView && management.canStock(playerInventory.player)
                    override fun mayPickup(player: Player): Boolean = stockView && management.canTake(player)
                })
            } else {
                addSlot(object : Slot(display, slot, x, y) {
                    override fun mayPlace(stack: ItemStack) = false
                    override fun mayPickup(player: Player) = false
                })
            }
        }
        for (row in 0..2) for (column in 0..8) {
            addSlot(Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 139 + row * 18))
        }
        for (column in 0..8) addSlot(Slot(playerInventory, column, 8 + column * 18, 197))
        updateDisplay()
    }

    private fun updateDisplay() {
        val authorized = canManage(viewer)
        if (manager != authorized || stockView && !management.canStock(viewer)) {
            manager = authorized
            if (!management.canStock(viewer)) stockView = false
            shownRevision = -1
        }
        page = page.coerceIn(0, shop.pageCount - 1)
        val player = viewer as? ServerPlayer
        val market = player?.let(shop::market)
        val resetMinutes = market?.let { (shop.secondsUntilReset(player, it) + 59) / 60 }
        val revision = market?.revision ?: -1
        val config = CurrencyValues.configuration?.market
        val expression = config?.pricePercent
        val enabled = config?.enabled == true
        val admin = remoteName == null && shop.isOperator(viewer)
        if (shownPage == page && shownRevision == shop.revision && marketRevision == revision &&
            operator == admin && marketEnabled == enabled && limits == config?.priceLimits.orEmpty() &&
            marketExpression == expression && marketResetMinutes == resetMinutes) return
        operator = admin
        marketEnabled = enabled
        limits = config?.priceLimits.orEmpty().toMap()
        marketResetMinutes = resetMinutes
        marketRevision = revision
        marketExpression = expression
        shownPage = page
        shownRevision = shop.revision
        shownOffers = shop.pageOffers(page)
        shownPrices = shownOffers.map { shop.quote(it, market) }
        for (slot in 0..8) {
            val offer = shownOffers.getOrNull(slot)
            val item = offer?.stack?.copy() ?: ItemStack.EMPTY
            if (offer != null) {
                ShopEditorData.markOffer(item, offer.number + 1, if (stockView) offer.price else shownPrices[slot], shop.availability(offer, shownPrices[slot]))
                if (offer.barter) {
                    ShopEditorData.markPayment(item, offer.payment)
                    ShopTradeControls.barterPreview(item, offer, shop.shopBlock.pawn)
                } else {
                    val rule = if (market != null) config?.rule(BuiltInRegistries.ITEM.getKey(item.item).toString()) else null
                    val range = rule?.takeUnless { it.fixed }?.let { it.minimum..it.maximum }
                    ShopTradeControls.preview(item, rule?.bundle(item.count) ?: offer.price, shownPrices[slot],
                        if (rule?.fixed == true) null else resetMinutes, shop.shopBlock.pawn, range)
                }
            }
            display.setItem(slot, item)
        }
        display.setItem(46, if (page > 0) ItemStack(Items.ARROW).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.previous_shop_page"))
        } else ItemStack.EMPTY)
        display.setItem(48, ItemStack(Items.PAPER).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.shop_page", page + 1, shop.pageCount))
        })
        display.setItem(52, if (page + 1 < shop.pageCount) ItemStack(Items.ARROW).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.next_shop_page"))
        } else ItemStack.EMPTY)
        display.setItem(45, ItemStack(Items.HOPPER).apply {
            set(DataComponents.ITEM_NAME, Component.translatable(
                if (shop.shopBlock.pawn) "gui.coinage.automation_output" else "gui.coinage.automation_input",
                Component.translatable(if (shop.automationEnabled) "options.on" else "options.off")
            ))
        })
        display.setItem(49, if (canManage(viewer)) ItemStack(Items.GOLD_INGOT).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.collect", shop.storedCoins))
        } else ItemStack.EMPTY)
        display.setItem(50, if (shop.shopBlock.pawn && canManage(viewer)) ItemStack(CoinageItems.moneyBag).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.fund_pawn_shop"))
            set(DataComponents.LORE, menuLore(listOf(
                Component.translatable("gui.coinage.fund_inventory"), Component.translatable("gui.coinage.fund_purse"))))
        } else ItemStack.EMPTY)
        display.setItem(53, ItemStack(Items.PAPER).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.shop_help"))
            set(DataComponents.CUSTOM_NAME, shop.displayName)
            set(DataComponents.LORE, menuLore(buildList {
                add(Component.translatable("gui.coinage.trade_instructions"))
                add(Component.translatable(if (shop.shopBlock.pawn) "gui.coinage.pawn_payment_instructions"
                    else "gui.coinage.shop_payment_instructions"))
                if (canManage(viewer)) add(Component.translatable("gui.coinage.shop_owner_instructions"))
            }))
            val manage = management.canStock(viewer)
            val panel = management.panel(stockView, resetMinutes)
            ShopEditorData.markMenu(this, manage, shop.nextOfferNumber, shop.shopBlock.pawn, stockView && manage)
            ShopEditorData.markPanel(this, panel)
            if (stockView && panel.owner && !shop.register.isEmpty) ShopEditorData.markRegister(this)
            if (stockView && panel.owner) ShopEditorData.markOwnerControls(this, shop.automationEnabled, shop.storedCoins)
        })
        trades.render(management.canTake(viewer))
    }

    internal fun openManagement(player: ServerPlayer): Int {
        if (!stillValid(player) || !shop.isOperator(player) || remoteName != null) return 0
        stockView = true
        shownRevision = -1
        broadcastChanges()
        return 1
    }

    fun rejectStaleClick(player: ServerPlayer) {
        if (trades.rejectStaleOrder(player)) {
            trades.render(management.canTake(player))
        } else {
            player.sendOverlayMessage(Component.translatable("gui.coinage.shop_changed"))
        }
        updateDisplay()
        broadcastFullState()
    }

    override fun broadcastChanges() {
        updateDisplay()
        super.broadcastChanges()
    }

    fun canManage(player: Player): Boolean = remoteName == null && shop.canManage(player)

    override fun stillValid(player: Player): Boolean {
        if (player !== viewer || !player.isAlive || player.isSpectator || shop.isRemoved) return false
        if (remoteName != null) return player is ServerPlayer && RemoteShops.resolve(player, remoteName) === shop
        val level = player.level()
        return level === shop.level && level.getBlockEntity(shop.blockPos) === shop &&
            player.distanceToSqr(shop.blockPos.x + .5, shop.blockPos.y + .5, shop.blockPos.z + .5) <= 64
    }

    override fun clickMenuButton(player: Player, id: Int): Boolean {
        if (stockView || !stillValid(player) || !carried.isEmpty || id !in 0 until shop.pageCount) return false
        page = id
        broadcastChanges()
        return true
    }

    override fun clicked(slot: Int, rawButton: Int, type: ContainerInput, player: Player) {
        if (!stillValid(player)) return
        val button = ShopClickGuard.decode(slot, rawButton, !carried.isEmpty) ?: return
        if (slot in 0..8) {
            if (!stockView && player is ServerPlayer && type == ContainerInput.PICKUP && button == 0) {
                val offer = shownOffers.getOrNull(slot) ?: return
                trades.select(offer, shownPrices[slot])
                trades.render(management.canTake(player))
                broadcastChanges()
            }
            return
        }
        if (slot in 36..53) {
            if (slot == 53 && player is ServerPlayer && type == ContainerInput.PICKUP && carried.isEmpty) {
                val action = ShopAction.entries.getOrNull(button) ?: return
                val index = when (action) {
                    ShopAction.FEATURE_SECOND -> 1
                    ShopAction.FEATURE_THIRD -> 2
                    else -> 0
                }
                management.act(player, action, stockView, shownOffers.getOrNull(index)?.number?.plus(1) ?: 0)
                shownRevision = -1
                broadcastChanges()
                return
            }
            if (slot == 47 && player is ServerPlayer && type == ContainerInput.PICKUP && button == 0 && management.canStock(player)) {
                if (ShopEditorData.isActivityOpen(display.getItem(51))) trades.click(51, player, true)
                stockView = !stockView
                shownRevision = -1L
                broadcastChanges()
                return
            }
            if ((slot == 51 || (!stockView && slot in 36..44)) && player is ServerPlayer && type == ContainerInput.PICKUP && button == 0) {
                trades.click(slot, player, management.canTake(player))
                trades.render(management.canTake(player))
                broadcastChanges()
                return
            }
            if (type == ContainerInput.PICKUP && button in 0..1) {
                if (slot == 46) page = if (button == 1) 0 else (page - 1).coerceAtLeast(0)
                if (slot == 52) page = if (button == 1) shop.pageCount - 1 else (page + 1).coerceAtMost(shop.pageCount - 1)
            }
            if (slot == 45 && stockView && canManage(player) && type == ContainerInput.PICKUP && button == 0) shop.setAutomation(player, !shop.automationEnabled)
            if (slot == 49 && stockView && canManage(player) && player is ServerPlayer && type == ContainerInput.PICKUP &&
                (button == 0 || button == 1 && shop.shopBlock.pawn)) shop.withdraw(player, fundsOnly = button == 1)
            if (slot == 50 && stockView && player is ServerPlayer && type == ContainerInput.PICKUP && button in 0..1 &&
                shop.shopBlock.pawn && canManage(player)) {
                val success = if (button == 0) shop.fundInventory(player)
                    else shop.fund(player, PurseLedger.get(player.level().server).balance(player.uuid))
                if (!success) player.sendOverlayMessage(Component.translatable("gui.coinage.fund_failed"))
            }
            broadcastChanges()
            return
        }
        if (slot in 9..35 && (!stockView || !management.canStock(player))) return
        super.clicked(slot, button, type, player)
    }

    override fun quickMoveStack(player: Player, index: Int): ItemStack {
        if (!stillValid(player) || index !in slots.indices || !stockView || !management.canStock(player)) return ItemStack.EMPTY
        if (index < 9 || index in 36..53 || (index < 36 && !management.canTake(player))) return ItemStack.EMPTY
        val slot = slots[index]
        if (!slot.hasItem()) return ItemStack.EMPTY
        val stack = slot.item
        val original = stack.copy()
        val moved = if (index in 9..35) moveItemStackTo(stack, 54, slots.size, true)
            else moveItemStackTo(stack, 9, 36, false)
        if (!moved) return ItemStack.EMPTY
        if (stack.isEmpty) slot.setByPlayer(ItemStack.EMPTY) else slot.setChanged()
        slot.onTake(player, stack)
        return original
    }
}
