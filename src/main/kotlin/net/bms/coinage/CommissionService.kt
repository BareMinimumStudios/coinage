package net.bms.coinage

import java.util.UUID
import java.util.WeakHashMap
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal object CommissionService {
    var send: (ServerPlayer, CommissionPage) -> Unit = { _, _ -> }
    private val lastRequest = WeakHashMap<ServerPlayer, Long>()

    private fun book(player: ServerPlayer): CommissionBook? {
        if (!player.isAlive || player.isSpectator || player.containerMenu !== player.inventoryMenu) return null
        return PurseLedger.get(player.level().server ?: return null).commissions.also {
            it.expire(System.currentTimeMillis())
        }
    }

    private val previews = WeakHashMap<ServerPlayer, DeliveryPreview>()

    fun tick(server: MinecraftServer) {
        val book = PurseLedger.get(server).commissions
        val now = System.currentTimeMillis()
        book.expire(now)
        for (player in server.playerList.players) {
            book.notifyPending(player.uuid) { notify(player, it) }
        }
        book.remind(now, CurrencyValues.configuration?.commissions?.reminderSeconds?.get() ?: 0) { id, order ->
            val player = server.playerList.getPlayer(id) ?: return@remind false
            val time = OrderTime.format(((order.deadline - now + 999) / 1000).toInt())
            player.sendSystemMessage(Component.translatable("gui.coinage.order.reminder",
                order.terms.title.ifEmpty { order.publicItem().hoverName.string }, time).withStyle(ChatFormatting.GOLD))
            true
        }
    }

    private fun notify(player: ServerPlayer, order: Commission) {
        val buyer = order.buyer == player.uuid
        if (order.remaining == 0 && order.delivered > 0 && order.paid == buyer) return
        val key = when {
            order.active -> "progress"
            order.paid -> if (buyer) "pickup" else "payment"
            buyer -> if (order.refunded) "refund" else "retry"
            order.delivered > 0 -> "return"
            else -> "closed"
        }
        val color = when (key) {
            "pickup", "payment", "refund" -> ChatFormatting.GREEN
            "retry" -> ChatFormatting.RED
            else -> ChatFormatting.GOLD
        }
        player.sendSystemMessage(Component.translatable("gui.coinage.order.notify_$key",
            order.publicItem().hoverName, order.delivered, order.quantity).withStyle(color))
    }

    fun resolve(player: ServerPlayer, key: String): Int {
        if (!player.isMarketOperator()) return 0
        val book = book(player) ?: return 0
        val order = runCatching { UUID.fromString(key) }.getOrNull()?.let { book[it] }
        val closed = order?.let(book::resolve)
        if (closed == null) {
            player.sendSystemMessage(Component.translatable("gui.coinage.order.unavailable"))
            return 0
        }
        player.sendSystemMessage(Component.translatable("gui.coinage.order.resolved", key))
        return 1
    }

    fun inspect(player: ServerPlayer, key: String = ShopEditorData.commission(player.mainHandItem)): Int {
        if (!player.isMarketOperator()) return 0
        val book = book(player) ?: return 0
        val id = runCatching { UUID.fromString(key) }.getOrNull()
        val orders = if (id != null) listOfNotNull(book[id]) else book.snapshot().asReversed().filter {
            key.isNotEmpty() && (it.storage.buyerName.equals(key, true) || it.storage.workerName.equals(key, true))
        }.take(12)
        if (orders.isEmpty()) player.sendSystemMessage(Component.translatable("gui.coinage.order.inspect_help"))
        for (order in orders) {
            val buyer = order.storage.buyerName.ifBlank { order.customer }
            val supplier = if (order.worker == order.buyer) "—" else
                "${order.storage.workerName.ifBlank { order.supplier }} (${order.worker})"
            player.sendSystemMessage(Component.translatable("gui.coinage.order.audit", order.id.toString(),
                order.item.hoverName, "$buyer (${order.buyer})", supplier))
            if (order.active) player.sendSystemMessage(Component.translatable("gui.coinage.order.resolve_hint",
                order.delivered, order.quantity, order.id.toString()))
        }
        return orders.size
    }

    private fun ServerPlayer.identity(request: CommissionRequest): String? = when (request.identity) {
        OrderIdentity.ACCOUNT -> orderAccount()
        OrderIdentity.NICKNAME -> commissionNickname()?.takeIf { it == request.alias }
        OrderIdentity.CUSTOM -> request.alias.trim().takeIf { it.isNotBlank() && it.orderText(24) }?.let { "~$it" }
        OrderIdentity.ANONYMOUS -> PRIVATE_SIGNATURE
    }

    private fun CommissionRequest.identityError() = when (identity) {
        OrderIdentity.NICKNAME -> "nick_changed"
        else -> "alias_required"
    }

    fun history(player: ServerPlayer, index: Int = 0, tab: OrderTab? = null) {
        val book = book(player) ?: return
        val all = book.history(player.uuid)
        val selected = tab ?: all.firstOrNull()?.tab(player.uuid) ?: OrderTab.REQUESTED
        val entries = all.filter { it.tab(player.uuid) == selected }
        val page = index.coerceIn(0, maxOf(0, entries.lastIndex))
        send(player, CommissionPage(entries.getOrNull(page)?.visibleTo(player.uuid), page, entries.size, tab = selected))
    }

    fun review(player: ServerPlayer, key: String, held: ItemStack): Boolean {
        val book = book(player) ?: return false
        val order = runCatching { UUID.fromString(key) }.getOrNull()?.let { book[it] }
        if (order == null || !order.validScroll(held) ||
            (!order.involves(player.uuid) && !order.invited(player.uuid))) {
            player.sendSystemMessage(Component.translatable("gui.coinage.order.unavailable"))
            return false
        }
        player.inventoryMenu.broadcastChanges()
        show(player, book, order)
        return true
    }

    private fun show(player: ServerPlayer, book: CommissionBook, order: Commission, notice: String = "") {
        val tab = if (order.involves(player.uuid)) order.tab(player.uuid) else null
        val entries = if (tab == null) emptyList() else book.history(player.uuid).filter { it.tab(player.uuid) == tab }
        val index = entries.indexOfFirst { it.id == order.id }
        send(player, CommissionPage(order.visibleTo(player.uuid), maxOf(0, index), entries.size, notice, tab))
    }

    private fun fail(player: ServerPlayer, key: String) = send(player, CommissionPage(null, notice = key))

    fun handle(player: ServerPlayer, request: CommissionRequest) {
        val now = System.nanoTime()
        if (now - (lastRequest[player] ?: (now - 100_000_000)) < 75_000_000) return fail(player, "wait")
        lastRequest[player] = now
        val book = book(player) ?: return fail(player, "unavailable")
        when (request.action) {
            CommissionAction.NICKNAME -> return send(player, CommissionPage(null, nickname = player.commissionNickname().orEmpty()))
            CommissionAction.HISTORY -> return history(player, request.progress, request.tab)
            CommissionAction.FUND -> return fund(player, book, request)
            else -> Unit
        }
        val order = book[request.id] ?: return fail(player, "unavailable")
        val id = player.uuid
        val scroll = InteractionHand.values().map { player.getItemInHand(it) }.firstOrNull(order::validScroll)
        if (!order.involves(id) && (scroll == null || !order.invited(id))) {
            return fail(player, "unavailable")
        }
        if (request.progress != order.revision) return show(player, book, order, "changed")
        val updated = when (request.action) {
            CommissionAction.REISSUE -> {
                if (order.buyer != id || order.state != CommissionState.OPEN) return fail(player, "unavailable")
                val inventory = player.inventory
                // Prefer a single blank so the new scroll fits even in a full inventory.
                val blank = (0 until 36).asSequence().filter {
                    val stack = inventory.getItem(it)
                    stack.item === CoinageItems.contract && !stack.has(DataComponents.CUSTOM_DATA)
                }.minByOrNull { inventory.getItem(it).count } ?: return fail(player, "need_blank")
                val stack = inventory.getItem(blank)
                val slot = if (stack.count == 1) blank else (0 until 36).firstOrNull { inventory.getItem(it).isEmpty }
                    ?: return fail(player, "full")
                val replacement = book.reissue(order, id) ?: return fail(player, "unavailable")
                if (slot != blank) stack.shrink(1)
                inventory.setItem(slot, contract(replacement))
                replacement
            }
            CommissionAction.ACCEPT, CommissionAction.DECLINE -> {
                if (scroll == null || !order.invited(id)) return fail(player, "unavailable")
                val result = if (request.action == CommissionAction.ACCEPT) {
                    if (book.atLimit(id)) return fail(player, "limit")
                    val identity = player.identity(request) ?: return fail(player, request.identityError())
                    book.accept(order, id, identity, player.orderAccount(),
                        if (identity == PRIVATE_SIGNATURE) player.makerNames() else emptyList())
                } else book.decline(order, id)
                if (result != null) scroll.shrink(1)
                result
            }
            CommissionAction.CANCEL -> book.cancel(order, id)
            CommissionAction.REFUND -> book.retryRefund(order, id)
            CommissionAction.PREVIEW, CommissionAction.DELIVER -> {
                if (id != order.worker || order.state != CommissionState.ACCEPTED) return fail(player, "unavailable")
                if (request.action == CommissionAction.PREVIEW) {
                    previews.remove(player)
                    val privacy = if (order.supplier == PRIVATE_SIGNATURE) OrderPrivacy(player, order.privateNames) else null
                    val preview = DeliveryPreview(order, player.inventory, privacy?.names.orEmpty()) {
                        privacy?.reveals(it) != true
                    }
                    if (preview.stacks.isEmpty()) return fail(player, if (preview.hidden) "private_item" else "missing")
                    previews[player] = preview
                    val accepted = book.history(id).filter { it.tab(id) == OrderTab.ACCEPTED }
                    return send(player, CommissionPage(order.visibleTo(id), accepted.indexOf(order), accepted.size,
                        tab = OrderTab.ACCEPTED, preview = preview.id, stacks = preview.stacks))
                }
                val ledger = PurseLedger.get(player.level().server ?: return fail(player, "unavailable"))
                if (request.quantity == order.quantity - order.delivered && ledger.balance(id) > Long.MAX_VALUE - order.price)
                    return fail(player, "capacity")
                previews.remove(player)?.submit(request, order, book, id, player.inventory)
                    ?: return show(player, book, order, "stale")
            }
            CommissionAction.COLLECT -> {
                if (!order.canCollect(id)) return fail(player, "unavailable")
                val count = order.transferTo(player.inventory)
                if (count == 0) return fail(player, "full")
                book.collect(order, id, count)
            }
            else -> null
        } ?: return fail(player, "unavailable")
        player.inventoryMenu.broadcastChanges()
        show(player, book, updated, if (request.action == CommissionAction.REISSUE) "replaced" else "")
        if (updated.active && (request.action == CommissionAction.ACCEPT || request.action == CommissionAction.CANCEL)) {
            val other = if (id == order.buyer) order.worker else order.buyer
            if (other != id) player.level().server?.playerList?.getPlayer(other)?.sendSystemMessage(
                Component.translatable("gui.coinage.order.update", updated.publicItem().hoverName)
            )
        }
    }

    private fun fund(player: ServerPlayer, book: CommissionBook, request: CommissionRequest) {
        val config = CurrencyValues.configuration
        val rules = config?.commissions ?: return fail(player, "disabled")
        if (!rules.enabled || !config.playerPayments) return fail(player, "disabled")
        val hand = if (request.offhand) InteractionHand.OFF_HAND else InteractionHand.MAIN_HAND
        if (!Contracts.canSign(player, hand, request.progress)) return fail(player, "blank")
        if (request.quantity !in 1..rules.quantity.get() || request.price <= 0 ||
            request.seconds !in rules.durations()) return fail(player, "invalid")
        val registry = BuiltInRegistries.ITEM
        if (request.itemId !in 0 until registry.size()) return fail(player, "invalid")
        val item = when (request.slot) {
            -1 -> registry.byId(request.itemId)?.defaultInstance
            in 0..35 -> player.inventory.getItem(request.slot)
            else -> null
        }
        if (item == null || item.isEmpty || registry.getId(item.item) != request.itemId) return fail(player, "invalid")
        val blank = player.getItemInHand(hand)
        val free = if (blank.count == 1) -1 else (0 until 36).firstOrNull { player.inventory.getItem(it).isEmpty }
            ?: return fail(player, "full")
        if (book.atLimit(player.uuid)) return fail(player, "limit")
        val terms = request.terms
        val enchants = if (terms.enchantments.isBlank()) emptyMap() else player.orderEnchantments()
        if (!terms.valid(item, enchants)) return fail(player, "bad_rules")
        val identity = player.identity(request) ?: return fail(player, request.identityError())
        val sample = if (terms.mode == MatchMode.EXACT) item.copyWithCount(1) else item.item.defaultInstance
        if (identity == PRIVATE_SIGNATURE) {
            val privacy = OrderPrivacy(player)
            if (listOf(terms.title, terms.notes, terms.name, terms.craft["recipe"].orEmpty()).any(privacy::reveals))
                return fail(player, "private_text")
            if (privacy.reveals(sample)) return fail(player, "private_item")
        }
        val recipient = request.recipient.trim().takeIf { it.isNotEmpty() }?.let { name ->
            player.level().server?.playerList?.players?.firstOrNull {
                it.uuid != player.uuid && it.orderAccount().equals(name, ignoreCase = true)
            } ?: return fail(player, "unknown_recipient")
        }
        val now = System.currentTimeMillis()
        val order = Commission(UUID.randomUUID(), player.uuid, identity, sample, request.quantity, request.price,
            now + request.seconds * 1000L, terms = terms, storage = OrderStorage(player.orderAccount(), created = now,
                recipient = recipient?.uuid?.toString().orEmpty(), recipientName = recipient?.orderAccount().orEmpty(),
                seal = UUID.randomUUID().toString()))
        val ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE)
        if (!Commission.codec.encodeStart(ops, order).isSuccess) return fail(player, "invalid")
        val scroll = contract(order)
        if (!book.fund(order)) return fail(player, "funds")
        if (free == -1) player.setItemInHand(hand, scroll) else {
            blank.shrink(1)
            player.inventory.setItem(free, scroll)
        }
        player.inventoryMenu.broadcastChanges()
        show(player, book, order)
    }

    private fun contract(order: Commission) = ItemStack(CoinageItems.contract).apply {
        set(DataComponents.ITEM_NAME, if (order.terms.title.isBlank()) Component.translatable("gui.coinage.order.title")
            else Component.literal(order.terms.title))
        set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("coinage_commission", order.id.toString())
            putString("coinage_seal", order.storage.seal)
        }))
        set(DataComponents.LORE, menuLore(listOf(
            Component.translatable("gui.coinage.order.by", order.customer).withStyle(ChatFormatting.GOLD),
            Component.translatable("gui.coinage.order.product", order.quantity, order.item.hoverName),
            CurrencyTooltip.inline(order.price, CurrencyValues.current(), ChatFormatting.YELLOW),
            Component.translatable("gui.coinage.order.read").withStyle(ChatFormatting.AQUA)
        )))
    }
}
