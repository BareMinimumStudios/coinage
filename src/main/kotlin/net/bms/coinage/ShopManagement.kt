package net.bms.coinage

import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player

internal class ShopManagement(private val shop: ShopEntity, private val viewer: Player, private val local: Boolean) {
    private var candidate = 0
    private var role = ShopRole.CLERK
    private val staff get() = shop.staff
    private val people by lazy {
        val online = viewer.level().players().associate { it.uuid to it.name.string }
        (staff.roster() + online).filterKeys { it != viewer.uuid && it != shop.owner }.toList()
    }

    fun canStock(player: Player) = local && (shop.canManage(player) || staff.role(player.uuid) != null)

    fun canTake(player: Player) = canStock(player) &&
        (shop.canManage(player) || staff.role(player.uuid) != ShopRole.CLERK)

    fun panel(stockView: Boolean): ShopPanel {
        val owner = local && shop.canManage(viewer)
        val person = if (owner && stockView) people.getOrNull(candidate) else null
        val job = person?.let { staff[it.first] }
        val own = if (local) staff[viewer.uuid] else null
        return ShopPanel(shop.presentation, owner, own?.role, own?.signed == false,
            person?.second.orEmpty(), job?.role ?: role,
            when (job?.signed) { true -> 2; false -> 1; null -> 0 },
            if (stockView && local) shop.blockPos.asLong() else 0L,
            if (person != null) people.size else 0)
    }

    private fun select(delta: Int) {
        candidate = Math.floorMod(candidate + delta, people.size)
        role = ShopRole.CLERK
    }

    fun act(player: ServerPlayer, action: ShopAction, stockView: Boolean, offer: Int) {
        if (!local || player !== viewer) return
        when (action) {
            ShopAction.SIGN, ShopAction.DECLINE -> {
                if (staff[player.uuid]?.signed != false) return
                if (action == ShopAction.SIGN) staff.sign(player.uuid) else staff.remove(player.uuid)
            }
            ShopAction.LEAVE -> {
                if (!stockView || staff.role(player.uuid) == null) return
                staff.remove(player.uuid)
            }
            ShopAction.NEXT, ShopAction.PREVIOUS, ShopAction.ROLE, ShopAction.INVITE, ShopAction.REMOVE -> {
                if (!stockView || !shop.canManage(player)) return
                val (id, name) = people.getOrNull(candidate) ?: return
                if (action == ShopAction.NEXT) return select(1)
                if (action == ShopAction.PREVIOUS) return select(-1)
                if (action == ShopAction.ROLE) {
                    role = ShopRole.entries[(role.ordinal + 1) % ShopRole.entries.size]
                    return
                }
                if (action == ShopAction.INVITE) {
                    if (!staff.invite(id, name, role)) {
                        player.sendSystemMessage(Component.translatable("gui.coinage.invite_failed"))
                        return
                    }
                    player.level().players().find { it.uuid == id }?.sendSystemMessage(
                        Component.translatable("gui.coinage.invitation", player.name, shop.blockPos.toShortString()))
                } else if (!staff.remove(id)) return
            }
            else -> {
                if (stockView && shop.canEdit(player)) shop.changeDisplay(action, offer)
                return
            }
        }
        shop.setChanged()
    }
}
