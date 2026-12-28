package net.bms.coinage

import java.util.TreeMap
import java.util.UUID
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.NonNullList
import net.minecraft.core.UUIDUtil
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.permissions.Permission
import net.minecraft.server.permissions.PermissionLevel
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.Containers
import net.minecraft.world.MenuProvider
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import org.slf4j.LoggerFactory

class ShopEntity(pos: BlockPos, state: BlockState) : BlockEntity(CoinageBlocks.shopType, pos, state), MenuProvider, WorldlyContainer {
    var owner: UUID? = null
        private set
    internal var marketApproved = false
        private set
    var automationEnabled = false
        private set
    var storedCoins = 0L
        private set
    private val offers = TreeMap<Int, ShopOffer>()
    private val activity = ArrayDeque<ShopActivity>()

    internal fun recentActivity(): List<ShopActivity> = activity.toList()
    private var cachedOffers: List<ShopOffer>? = null
    private var cachedNextOfferNumber = 1
    internal var revision = 0L
        private set
    internal val pageCount: Int get() = maxOf(1, ((offers.size.toLong() + ShopTrade.OFFERS_PER_PAGE - 1) / ShopTrade.OFFERS_PER_PAGE).toInt())
    // Display-only clients never need the two 27-slot inventories.
    val stock by lazy { ShopStock(this) }
    internal val register by lazy { ShopStock(this) }
    val automationInventory get() = if (shopBlock.pawn) register else stock

    private var displayItems: List<ShopOffer> = emptyList()

    internal val staff = ShopStaff()
    internal var presentation = ShopPresentation(style = ShopDesign.canonical(state.getValue(ShopBlock.STYLE)))
        private set

    internal fun canEdit(player: Player) = canManage(player) || staff.role(player.uuid) == ShopRole.MANAGER

    internal val multipleOffers get() = offers.size > 1
    internal fun acceptsOffer(slot: Int) = !presentation.design.single || offers.isEmpty() || offers.containsKey(slot)

    internal fun changeDisplay(action: ShopAction, offer: Int) {
        if (shopBlock.pawn) return
        val next = presentation.change(action, offer)
        if (next == presentation || !next.design.accepts(offers.size)) return
        if (next.style != presentation.style) {
            val world = level ?: return
            if (!world.setBlock(blockPos, blockState.setValue(ShopBlock.STYLE, next.style), Block.UPDATE_ALL)) return
        }
        presentation = next
        visibleOffers = null
        setChanged()
        if (!presentation.hideEmpty) updateDisplay()
    }

    internal val hasSingleProduct get() = displayItems.size == 1
    internal val displayCount get() = minOf(displayItems.size, presentation.count)

    internal fun displayItem(index: Int) = displayOffer(index).stack

    internal fun displayOffer(index: Int): ShopOffer {
        val fixed = if (presentation.featured > 0) 1 else 0
        if (index < fixed || displayItems.size <= displayCount) return displayItems[index]
        val page = (level?.gameTime ?: 0L) / 80L
        return displayItems[fixed + Math.floorMod(page * (displayCount - fixed) + index - fixed, displayItems.size - fixed)]
    }

    internal var alert = ShopAlert.NONE
        private set
    private var checkedStock = -1L
    private var checkedMarket = -1L
    private var stockAlert = ShopAlert.NONE
    private var fullRegister = false

    internal fun alertFor(player: ServerPlayer): ShopAlert {
        if (offers.isEmpty()) return ShopAlert.NONE
        val market = if (shopBlock.pawn) market(player) else null
        val prices = market?.revision ?: -1L
        if (checkedStock != revision || checkedMarket != prices) {
            checkedStock = revision
            checkedMarket = prices
            stockAlert = ShopAlert.NONE
            fullRegister = false
            for (offer in orderedOffers()) {
                if (shopBlock.pawn || offer.barter && !shopBlock.unlimited) {
                    val incoming = if (shopBlock.pawn) offer.stack else offer.payment
                    if (ShopTrade.registerBatches(register, incoming) == 0) {
                        fullRegister = true
                        continue
                    }
                }
                if (shopBlock.unlimited || stockAlert == ShopAlert.EMPTY) continue
                val units = availability(offer, quote(offer, market))
                if (units == 0) stockAlert = ShopAlert.EMPTY
                else if (units <= offer.stack.count * 3) stockAlert = ShopAlert.LOW
            }
        }
        return if (fullRegister && owner == player.uuid) ShopAlert.FULL else stockAlert
    }

    private fun merchandise(): List<ShopOffer> {
        val result = ArrayList<ShopOffer>()
        for (offer in orderedOffers()) {
            if (presentation.hideEmpty && availability(offer, offer.price) == 0) continue
            if (offer.number + 1 == presentation.featured) result.add(0, offer) else result.add(offer)
        }
        return result
    }

    private var visibleOffers: List<ShopOffer>? = null

    private fun refreshAvailability() {
        if (!presentation.hideEmpty || level !is ServerLevel) return
        val previous = visibleOffers
        // Allocate only when the visible products or their order change.
        var changed = if (previous == null) ArrayList<ShopOffer>() else null
        var matched = 0
        for (offer in orderedOffers()) {
            if (availability(offer, offer.price) == 0) continue
            if (changed == null && previous?.getOrNull(matched) === offer) {
                matched++
                continue
            }
            if (changed == null) changed = ArrayList(previous.orEmpty().subList(0, matched))
            changed.add(offer)
        }
        if (changed == null && previous?.size == matched) return
        visibleOffers = changed ?: previous.orEmpty().take(matched)
        updateDisplay()
    }

    private fun updateDisplay() {
        val serverLevel = level as? ServerLevel ?: return
        serverLevel.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
    }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket = ClientboundBlockEntityDataPacket.create(this)

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = CompoundTag().apply {
        putBoolean("display_update", true)
        putBoolean("marketApproved", marketApproved)
        putInt("presentation", presentation.packed())
        putInt("featured", presentation.featured.takeIf { number ->
            val offer = offers[number - 1]
            offer != null && (!presentation.hideEmpty || availability(offer, offer.price) != 0)
        } ?: 0)
        if (offers.isNotEmpty()) {
            val ops = registries.createSerializationContext(NbtOps.INSTANCE)
            val items = merchandise()
            ShopOffer.LIST_CODEC.encodeStart(ops, items).result().ifPresent { put("display", it) }
        }
    }

    val shopBlock: ShopBlock get() = blockState.block as ShopBlock

    override fun setChanged() {
        revision++
        super.setChanged()
        refreshAvailability()
    }

    private fun orderedOffers(): List<ShopOffer> =
        cachedOffers ?: offers.values.toList().also { entries ->
            cachedOffers = entries
            var candidate = 0
            for (offer in entries) {
                if (offer.number != candidate) break
                if (candidate == Int.MAX_VALUE - 1) break
                candidate++
            }
            cachedNextOfferNumber = candidate + 1
        }

    internal val nextOfferNumber: Int get() {
        orderedOffers()
        return cachedNextOfferNumber
    }

    internal fun offerPayment(number: Int) = offers[number]?.payment ?: ItemStack.EMPTY

    internal fun offerStack(number: Int): ItemStack? = offers[number]?.stack?.copy()

    internal fun pageOffers(page: Int): List<ShopOffer> {
        val entries = orderedOffers()
        val start = page.coerceIn(0, pageCount - 1) * ShopTrade.OFFERS_PER_PAGE
        return entries.subList(start, minOf(start + ShopTrade.OFFERS_PER_PAGE, entries.size)).toList()
    }

    private fun loadOffer(offer: ShopOffer) {
        if (!offer.stack.isEmpty && offer.stack.count <= offer.stack.maxStackSize) offers[offer.number] = offer
    }

    fun setAutomation(player: Player, enabled: Boolean): Boolean {
        if (!canManage(player)) return false
        if (automationEnabled != enabled) {
            automationEnabled = enabled
            setChanged()
        }
        return true
    }

    override fun getContainerSize(): Int = automationInventory.containerSize
    override fun isEmpty(): Boolean = automationInventory.isEmpty
    override fun getItem(slot: Int): ItemStack = automationInventory.getItem(slot)
    override fun removeItem(slot: Int, amount: Int): ItemStack = automationInventory.removeItem(slot, amount)
    override fun removeItemNoUpdate(slot: Int): ItemStack = automationInventory.removeItemNoUpdate(slot)
    override fun setItem(slot: Int, stack: ItemStack) = automationInventory.setItem(slot, stack)
    override fun clearContent() = automationInventory.clearContent()
    override fun stillValid(player: Player): Boolean = canManage(player) &&
        level?.getBlockEntity(blockPos) === this && player.distanceToSqr(blockPos.x + .5, blockPos.y + .5, blockPos.z + .5) <= 64
    override fun getSlotsForFace(side: Direction): IntArray = automationInventory.getSlotsForFace(side)
    override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = automationEnabled && !shopBlock.pawn
    override fun canTakeItem(target: Container, slot: Int, stack: ItemStack): Boolean = automationEnabled && shopBlock.pawn
    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, side: Direction?): Boolean = canPlaceItem(slot, stack)
    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, side: Direction): Boolean = automationEnabled && shopBlock.pawn

    fun claim(player: Player) {
        if (owner == null) {
            owner = player.uuid
            marketApproved = isOperator(player)
            setChanged()
        }
    }

    fun canManage(player: Player): Boolean = owner == player.uuid || isOperator(player)

    internal fun isOperator(player: Player): Boolean = player.isMarketOperator()

    internal fun approveMarket(player: ServerPlayer, enabled: Boolean): Boolean {
        if (!isOperator(player) || owner == null) return false
        if (marketApproved != enabled) {
            marketApproved = enabled
            setChanged()
            updateDisplay()
        }
        return true
    }

    fun configure(player: Player, slot: Int, price: Long, template: ItemStack = player.mainHandItem, payment: ItemStack = ItemStack.EMPTY): Boolean {
        if (!canEdit(player) || slot < 0 || slot == Int.MAX_VALUE || price < 0) return false
        if (price == 0L) {
            if (offers.remove(slot) != null) {
                if (presentation.featured == slot + 1) presentation = presentation.copy(featured = 0)
                cachedOffers = null
                setChanged()
                if (!presentation.hideEmpty) updateDisplay()
            }
            return true
        }
        if (!acceptsOffer(slot)) return false
        val stack = template
        if (stack.isEmpty || stack.count > stack.maxStackSize) return false
        if (!payment.isEmpty && (payment.count > payment.maxStackSize || payment.count.toLong() != price)) return false
        val previous = offers[slot]
        val config = CurrencyValues.configuration?.market
        val managed = if (payment.isEmpty && marketApproved && config?.enabled == true)
            config.rule(BuiltInRegistries.ITEM.getKey(stack.item).toString())?.bundle(stack.count) else null
        // Preserve the independent price when editing an existing listed product.
        val storedPrice = when {
            managed == null -> price
            previous != null && !previous.barter && previous.stack.item === stack.item -> previous.price
            else -> managed
        }
        if (previous != null && previous.price == storedPrice && ItemStack.matches(previous.stack, stack) && ItemStack.matches(previous.payment, payment)) return true
        offers[slot] = ShopOffer(slot, storedPrice, stack.copy(), payment.copy())
        cachedOffers = null
        setChanged()
        if (!presentation.hideEmpty) updateDisplay()
        return true
    }

    fun withdraw(player: ServerPlayer, fundsOnly: Boolean = false): Boolean {
        if (!canManage(player)) return false
        var collected = false
        if (!fundsOnly && !register.isEmpty) {
            for (i in 0 until register.containerSize) {
                val stack = register.getItem(i)
                if (stack.isEmpty) continue
                val before = stack.count
                InventoryTransactions.insert(player.inventory, stack, 36)
                if (before != stack.count) collected = true
            }
            if (collected) setChanged()
            if (!register.isEmpty) player.sendSystemMessage(Component.translatable("gui.coinage.register_space"))
        }
        if ((shopBlock.pawn && !fundsOnly) || storedCoins == 0L) return collected
        val ledger = PurseLedger.get(player.level().server)
        val balance = ledger.balance(player.uuid)
        if (balance > Long.MAX_VALUE - storedCoins) return false
        ledger.setBalance(player.uuid, balance + storedCoins)
        storedCoins = 0L
        setChanged()
        return true
    }

    fun fundInventory(player: ServerPlayer): Boolean {
        if (!canManage(player) || !shopBlock.pawn) return false
        var amount = 0L
        val currencySlots = mutableListOf<Int>()
        for (slot in 0 until player.inventory.containerSize) {
            val value = PurseTransactions.value(player.inventory.getItem(slot)) ?: return false
            if (amount > Long.MAX_VALUE - value) return false
            amount += value
            if (value > 0) currencySlots.add(slot)
        }
        if (amount == 0L || storedCoins > Long.MAX_VALUE - amount) return false
        for (slot in currencySlots) player.inventory.setItem(slot, ItemStack.EMPTY)
        storedCoins += amount
        player.inventory.setChanged()
        setChanged()
        player.containerMenu.broadcastChanges()
        return true
    }

    fun fund(player: ServerPlayer, amount: Long): Boolean {
        if (!canManage(player) || amount <= 0 || storedCoins > Long.MAX_VALUE - amount) return false
        val ledger = PurseLedger.get(player.level().server)
        val balance = ledger.balance(player.uuid)
        if (balance < amount) return false
        ledger.setBalance(player.uuid, balance - amount)
        storedCoins += amount
        setChanged()
        return true
    }

    internal fun market(player: ServerPlayer): ShopMarket? {
        if (!marketApproved) return null
        val config = CurrencyValues.configuration?.market ?: return null
        if (!config.enabled) return null
        val server = player.level().server
        val ledger = PurseLedger.get(server)
        return ledger.shopMarket.also { it.refresh(server.overworld().gameTime, config.resetIntervalSeconds.get(), ledger::setDirty) }
    }

    internal fun quote(offer: ShopOffer, market: ShopMarket?): Long {
        if (!marketApproved || offer.barter) return offer.price
        val config = CurrencyValues.configuration?.market ?: return offer.price
        val item = BuiltInRegistries.ITEM.getKey(offer.stack.item).toString()
        return market?.quote(item, offer.price, config.pricePercent, offer.stack.count, config.priceLimits) ?: offer.price
    }

    internal fun secondsUntilReset(player: ServerPlayer, market: ShopMarket): Long =
        market.secondsUntilReset(player.level().server.overworld().gameTime)

    internal fun hasOffer(offer: ShopOffer): Boolean = offers[offer.number] === offer

    internal fun availability(offer: ShopOffer, unitPrice: Long): Int =
        ShopTrade.availableUnits(stock, storedCoins, offer, unitPrice, shopBlock.pawn, shopBlock.unlimited, register)

    internal fun maxBatches(player: ServerPlayer, offer: ShopOffer, unitPrice: Long): Int {
        if (!hasOffer(offer)) return 0
        val balance = PurseLedger.get(player.level().server).balance(player.uuid)
        val max = minOf(ShopTrade.MAX_BATCHES.toLong(), Long.MAX_VALUE / unitPrice).toInt()
        for (batches in max downTo 1) {
            if (evaluate(player, offer, unitPrice, batches, balance) is ShopTrade.Plan) return batches
        }
        return 0
    }

    internal fun evaluate(player: ServerPlayer, offer: ShopOffer, unitPrice: Long, batches: Int): ShopTrade.Result =
        evaluate(player, offer, unitPrice, batches, PurseLedger.get(player.level().server).balance(player.uuid))

    private fun evaluate(player: ServerPlayer, offer: ShopOffer, unitPrice: Long, batches: Int, balance: Long): ShopTrade.Result =
        ShopTrade.evaluate(player.inventory, stock, balance, storedCoins, offer, unitPrice, batches, shopBlock.pawn, shopBlock.unlimited, register)

    fun trade(player: ServerPlayer, offer: Int): Boolean =
        offers[offer]?.let { trade(player, it, 1) == null } ?: false

    internal fun trade(player: ServerPlayer, offer: ShopOffer, batches: Int, quotedPrice: Long? = null): ShopTrade.Failure? {
        if (!hasOffer(offer)) return ShopTrade.Failure.OFFER_CHANGED
        val market = if (offer.barter) null else market(player)
        val price = quote(offer, market)
        if (quotedPrice != null && price != quotedPrice) return ShopTrade.Failure.PRICE_CHANGED
        val total = ShopTrade.total(price, batches) ?: return ShopTrade.Failure.ORDER_LIMIT
        val ledger = PurseLedger.get(player.level().server)
        val result = evaluate(player, offer, price, batches, ledger.balance(player.uuid))
        if (result is ShopTrade.Rejected) return result.reason
        val plan = result as ShopTrade.Plan
        plan.apply(player.inventory, stock, register)
        ledger.setBalance(player.uuid, plan.balance)
        storedCoins = plan.storedCoins
        val units = offer.stack.count * batches
        val paid = if (offer.barter || shopBlock.unlimited || owner == player.uuid) 0L else
            staff.settle(player.level().gameTime / 24000L, total, storedCoins, player.uuid) { id, amount ->
                val balance = ledger.balance(id)
                if (balance > Long.MAX_VALUE - amount) false else {
                    ledger.setBalance(id, balance + amount)
                    true
                }
            }
        storedCoins -= paid
        activity.addFirst(ShopActivity(player.name.string, offer.stack.copyWithCount(1), units, total, paid, offer.payment.copy()))
        if (activity.size > ShopActivity.LIMIT) activity.removeLast()
        setChanged()
        if (market != null && owner != player.uuid) {
            val item = BuiltInRegistries.ITEM.getKey(offer.stack.item).toString()
            val fixed = CurrencyValues.configuration?.market?.rule(item)?.fixed == true
            val direction = if (shopBlock.pawn) -1 else 1
            market.sale(item, price, direction * offer.stack.count, if (fixed) 0 else direction * units)
            ledger.setDirty()
        }
        player.containerMenu.broadcastChanges()
        return null
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        level?.let { world ->
            Containers.dropContents(world, pos, stock)
            Containers.dropContents(world, pos, register)
            if (!world.isClientSide() && storedCoins > 0) Containers.dropItemStack(world, pos.x + .5, pos.y + .5, pos.z + .5, MoneyBagItem.create(storedCoins))
        }
    }

    internal var shopName = ""
        private set

    internal fun rename(name: String) {
        shopName = name
        setChanged()
    }

    internal fun template(number: Int) = offers[number]?.let {
        it.copy(stack = it.stack.copy(), payment = it.payment.copy())
    }

    override fun getDisplayName(): Component =
        shopName.takeIf { it.isNotBlank() }?.let { Component.literal(it) } ?:
        components().get(DataComponents.CUSTOM_NAME) ?:
            Component.translatable(if (shopBlock.pawn) "container.coinage.pawn_shop" else "container.coinage.shop")
    override fun createMenu(id: Int, inventory: Inventory, player: Player): AbstractContainerMenu = ShopMenu(id, inventory, this)

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        owner?.let { tag.store("owner", UUIDUtil.CODEC, it) }
        tag.putLong("coins", storedCoins)
        tag.putString("shopName", shopName)
        tag.putBoolean("marketApproved", marketApproved)
        tag.putBoolean("automation", automationEnabled)
        tag.putInt("presentation", presentation.packed())
        tag.putInt("featured", presentation.featured)
        tag.putString("staff", staff.save())
        tag.store("offerList", ShopOffer.LIST_CODEC, orderedOffers())
        if (activity.isNotEmpty()) tag.store("recentTrades", ShopActivity.LIST_CODEC, activity.toList())
        ContainerHelper.saveAllItems(tag.child("register"), register.items)
        val stockTag = tag.child("stock")
        ContainerHelper.saveAllItems(stockTag, NonNullList.withSize(27, ItemStack.EMPTY).also { list ->
            for (slot in list.indices) list[slot] = stock.getItem(slot)
        })
    }

    override fun loadAdditional(tag: ValueInput) {
        val warning = tag.getIntOr("coinage_alert", -1)
        if (warning >= 0) {
            alert = ShopAlert.entries.getOrElse(warning) { ShopAlert.NONE }
            return
        }
        super.loadAdditional(tag)
        presentation = if (shopBlock.pawn) ShopPresentation() else ShopPresentation.unpack(tag.getIntOr("presentation", 0), tag.getIntOr("featured", 0))
        if (tag.getBooleanOr("display_update", false)) {
            marketApproved = tag.getBooleanOr("marketApproved", false)
            displayItems = tag.read("display", ShopOffer.LIST_CODEC).orElse(emptyList())
            return
        }
        owner = tag.read("owner", UUIDUtil.CODEC).orElse(null)
        storedCoins = tag.getLongOr("coins", 0).coerceAtLeast(0)
        visibleOffers = null
        shopName = tag.getStringOr("shopName", "").take(32)
        staff.load(tag.getStringOr("staff", ""))
        marketApproved = owner != null && tag.getBooleanOr("marketApproved", false)
        automationEnabled = tag.getBooleanOr("automation", false)
        activity.clear()
        activity.addAll(tag.read("recentTrades", ShopActivity.LIST_CODEC).orElse(emptyList()))
        offers.clear()
        cachedOffers = null
        val savedOffers = tag.childrenList("offerList")
        if (savedOffers.isPresent) {
            for (entry in savedOffers.get()) {
                val number = entry.getIntOr("slot", -1)
                val price = entry.getLongOr("price", 0)
                val item = entry.read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY)
                if (number >= 0 && number < Int.MAX_VALUE && price > 0) loadOffer(ShopOffer(number, price, item, entry.read("payment", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY)))
                else LOGGER.warn("Ignored an invalid shop offer at {}", blockPos)
            }
        }
        register.clearContent()
        ContainerHelper.loadAllItems(tag.childOrEmpty("register"), register.items)
        val list = NonNullList.withSize(27, ItemStack.EMPTY)
        ContainerHelper.loadAllItems(tag.childOrEmpty("stock"), list)
        // Before the register existed, pawn shops kept purchased goods in stock.
        val destination = if (shopBlock.pawn && tag.child("register").isEmpty) register else stock
        if (destination === register) stock.clearContent()
        for (slot in list.indices) destination.setItem(slot, list[slot])
    }

    companion object {
        private val LOGGER = LoggerFactory.getLogger("Coinage/Shops")
    }
}

internal fun Player.isMarketOperator(): Boolean = (this as? ServerPlayer)?.permissions()?.hasPermission(Permission.HasCommandLevel(PermissionLevel.byId(2))) == true
