package net.bms.coinage

import java.util.WeakHashMap
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack

internal object ShopEditing {
    private val lastRequest = WeakHashMap<ServerPlayer, Long>()
    var send: (ServerPlayer, ShopEditPayloads.Result) -> Unit = { _, _ -> }

    fun edit(player: ServerPlayer, packet: ShopEditPayloads.Edit) {
        val now = System.nanoTime()
        val previous = lastRequest.put(player, now)
        val menu = player.containerMenu as? ShopMenu
        val code = when {
            previous != null && now - previous < 250_000_000 -> 5
            menu == null || menu.containerId != packet.containerId || !menu.stillValid(player) -> 4
            !player.isAlive || !menu.canEdit(player) -> 1
            !packet.removing && packet.offerNumber > 0 && !menu.shop.acceptsOffer(packet.offerNumber - 1) -> 6
            packet.offerNumber < 1 || packet.expression.length > ShopEditPayloads.MAX_EXPRESSION -> 3
            else -> {
                fun sample(slot: Int): ItemStack = if (slot in 54..89) menu.slots[slot].item else ItemStack.EMPTY
                val itemPayment = packet.expression.startsWith("item:")
                val keep = packet.expression.startsWith("keep:")
                val payment = when {
                    packet.removing -> ItemStack.EMPTY
                    keep -> menu.shop.offerPayment(packet.offerNumber - 1)
                    itemPayment -> if (packet.paymentSlot == -1) player.offhandItem else sample(packet.paymentSlot)
                    else -> ItemStack.EMPTY
                }
                val price = when {
                    packet.removing -> 0L
                    itemPayment || keep -> packet.expression.substringAfter(':').toLongOrNull()
                        ?.takeIf { !payment.isEmpty && it in 1L..payment.maxStackSize.toLong() }
                    else -> CoinAmount.parse(packet.expression, 1)
                }
                if (price == null) 3 else {
                    val template = when {
                        packet.removing -> ItemStack.EMPTY
                        packet.useExisting -> menu.shop.offerStack(packet.offerNumber - 1) ?: ItemStack.EMPTY
                        packet.productSlot != -1 -> sample(packet.productSlot)
                        !menu.carried.isEmpty -> menu.carried
                        else -> player.mainHandItem
                    }
                    if (!packet.removing && template.isEmpty) 2
                    else if (!packet.removing && packet.quantity !in 1..template.maxStackSize) 7
                    else if (menu.shop.configure(player, packet.offerNumber - 1, price,
                            if (packet.removing) ItemStack.EMPTY else template.copyWithCount(packet.quantity),
                            if (payment.isEmpty) ItemStack.EMPTY else payment.copyWithCount(price.toInt()))) {
                        menu.broadcastChanges()
                        0
                    } else 2
                }
            }
        }
        send(player, ShopEditPayloads.Result(packet.containerId, packet.requestId, code))
    }
}
