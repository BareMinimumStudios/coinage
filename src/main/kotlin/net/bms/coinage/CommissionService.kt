package net.bms.coinage

import java.util.UUID
import java.util.WeakHashMap
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.Component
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

    fun history(player: ServerPlayer, index: Int = 0) {
        val book = book(player) ?: return
        val entries = book.history(player.uuid)
        val page = index.coerceIn(0, maxOf(0, entries.lastIndex))
        send(player, CommissionPage(entries.getOrNull(page), page, entries.size))
    }

    fun review(player: ServerPlayer, key: String): Boolean {
        val book = book(player) ?: return false
        val order = runCatching { UUID.fromString(key) }.getOrNull()?.let { book[it] }
        if (order == null || (!order.involves(player.uuid) && order.state != CommissionState.OPEN)) {
            player.sendSystemMessage(Component.translatable("gui.coinage.order.unavailable"))
            return false
        }
        player.inventoryMenu.broadcastChanges()
        show(player, book, order)
        return true
    }

    private fun show(player: ServerPlayer, book: CommissionBook, order: Commission, notice: String = "") {
        val entries = book.history(player.uuid)
        val index = entries.indexOfFirst { it.id == order.id }
        send(player, CommissionPage(order, maxOf(0, index), if (index < 0) 0 else entries.size, notice))
    }

    private fun fail(player: ServerPlayer, key: String) = send(player, CommissionPage(null, notice = key))

    fun handle(player: ServerPlayer, request: CommissionRequest) {
        val now = System.nanoTime()
        if (now - (lastRequest[player] ?: (now - 100_000_000)) < 75_000_000) return fail(player, "wait")
        lastRequest[player] = now
        val book = book(player) ?: return fail(player, "unavailable")
        when (request.action) {
            CommissionAction.HISTORY -> return history(player, request.progress)
            CommissionAction.FUND -> return fund(player, book, request)
            else -> Unit
        }
        val order = book[request.id] ?: return fail(player, "unavailable")
        val id = player.uuid
        val scroll = InteractionHand.values().map { player.getItemInHand(it) }.firstOrNull {
            it.item === CoinageItems.contract && ShopEditorData.commission(it) == order.id.toString()
        }
        if (!order.involves(id) && (scroll == null || order.state != CommissionState.OPEN)) {
            return fail(player, "unavailable")
        }
        if (request.progress != order.revision) return show(player, book, order, "changed")
        val updated = when (request.action) {
            CommissionAction.ACCEPT, CommissionAction.DECLINE -> {
                if (scroll == null || order.buyer == id) return fail(player, "unavailable")
                val result = if (request.action == CommissionAction.ACCEPT) {
                    if (book.atLimit(id)) return fail(player, "limit")
                    book.accept(order, id, player.name.string)
                } else book.decline(order)
                if (result != null) scroll.shrink(1)
                result
            }
            CommissionAction.CANCEL -> book.cancel(order, id)
            CommissionAction.REFUND -> book.retryRefund(order, id)
            CommissionAction.DELIVER -> {
                if (id != order.worker || order.state != CommissionState.ACCEPTED) return fail(player, "unavailable")
                val count = (0 until 36).sumOf {
                    val stack = player.inventory.getItem(it)
                    if (ItemStack.isSameItemSameComponents(stack, order.item)) stack.count else 0
                }.coerceAtMost(order.quantity - order.delivered)
                if (count == 0) return fail(player, "missing")
                // Count first. No inventory mutation if the final payout would overflow.
                val result = book.deliver(order, id, count) ?: return fail(player, "capacity")
                check(InventoryTransactions.removeMatching(player.inventory, order.item.copyWithCount(count)))
                result
            }
            CommissionAction.COLLECT -> {
                if (!order.canCollect(id)) return fail(player, "unavailable")
                var remaining = order.remaining
                while (remaining > 0) {
                    val stack = order.item.copyWithCount(minOf(order.item.maxStackSize, remaining))
                    val before = stack.count
                    val fits = InventoryTransactions.insert(player.inventory, stack)
                    remaining -= before - stack.count
                    if (!fits) break
                }
                if (remaining == order.remaining) return fail(player, "full")
                book.collect(order, id, order.remaining - remaining)
            }
            else -> null
        } ?: return fail(player, "unavailable")
        player.inventoryMenu.broadcastChanges()
        show(player, book, updated)
        if (updated != order && request.action != CommissionAction.COLLECT) {
            val other = if (id == order.buyer) order.worker else order.buyer
            if (other != id) player.level().server?.playerList?.getPlayer(other)?.sendSystemMessage(
                Component.translatable("gui.coinage.order.update", order.item.hoverName)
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
            request.hours !in 1..rules.hours.get()) return fail(player, "invalid")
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
        val order = Commission(UUID.randomUUID(), player.uuid, player.name.string, item.copyWithCount(1),
            request.quantity, request.price, System.currentTimeMillis() + request.hours * 3_600_000L)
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
        set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.order.title"))
        set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("coinage_commission", order.id.toString())
        }))
        set(DataComponents.LORE, menuLore(listOf(
            Component.translatable("gui.coinage.order.by", order.customer).withStyle(ChatFormatting.GOLD),
            Component.translatable("gui.coinage.order.product", order.quantity, order.item.hoverName),
            CurrencyTooltip.inline(order.price, CurrencyValues.current(), ChatFormatting.YELLOW),
            Component.translatable("gui.coinage.order.read").withStyle(ChatFormatting.AQUA)
        )))
    }
}
