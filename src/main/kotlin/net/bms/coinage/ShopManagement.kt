package net.bms.coinage

import java.util.UUID
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.network.Filterable
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.WrittenBookContent

internal class ShopManagement(private val shop: ShopEntity, private val viewer: Player, private val local: Boolean) {
    private var candidate = 0
    private var role = ShopRole.CLERK
    private var pay = PayTerms()
    private val contracts get() = (shop.level as? ServerLevel)?.let { PurseLedger.get(it.server).contracts }
    private val staff get() = shop.staff
    private var people = emptyList<Pair<UUID, String>>()

    private fun refreshPeople() {
        val selected = people.getOrNull(candidate)?.first
        val applicant = contracts?.read(viewer.mainHandItem)
        people = (listOfNotNull(applicant) + staff.roster().toList()).distinctBy { it.first }
            .filter { it.first != viewer.uuid && it.first != shop.owner }
        candidate = people.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        if (people.getOrNull(candidate)?.first != selected) {
            role = ShopRole.CLERK
            pay = PayTerms()
        }
    }

    fun canStock(player: Player) = local && (shop.canManage(player) || staff.role(player.uuid) != null)

    fun canTake(player: Player) = canStock(player) &&
        (shop.canManage(player) || staff.role(player.uuid) != ShopRole.CLERK)

    fun panel(stockView: Boolean, minutes: Long? = null): ShopPanel {
        val owner = local && shop.canManage(viewer)
        if (owner && stockView) refreshPeople()
        val person = if (owner && stockView) people.getOrNull(candidate) else null
        val job = person?.let { staff[it.first] }
        val own = if (local) staff[viewer.uuid] else null
        return ShopPanel(shop.presentation, owner, own?.role, own?.signed == false,
            person?.second.orEmpty(), job?.role ?: role,
            when (job?.signed) { true -> 2; false -> 1; null -> 0 },
            if (stockView && local) shop.blockPos.asLong() else 0L,
            if (person != null) people.size else 0,
            job?.pay ?: own?.pay ?: pay, !shop.shopBlock.unlimited,
            owner && shop.isOperator(viewer), shop.marketApproved,
            CurrencyValues.configuration?.market?.enabled == true, minutes ?: 0)
    }

    private fun select(delta: Int) {
        candidate = Math.floorMod(candidate + delta, people.size)
        role = ShopRole.CLERK
        pay = PayTerms()
    }

    fun act(player: ServerPlayer, action: ShopAction, stockView: Boolean, offer: Int) {
        if (!local || player !== viewer) return
        when (action) {
            ShopAction.MARKET_ON, ShopAction.MARKET_OFF -> {
                if (stockView && !shop.approveMarket(player, action == ShopAction.MARKET_ON) && shop.isOperator(player)) {
                    player.sendSystemMessage(Component.translatable("command.coinage.market.unclaimed"))
                }
            }
            ShopAction.SIGN, ShopAction.DECLINE -> {
                if (staff[player.uuid]?.signed != false) return
                if (action == ShopAction.SIGN) staff.sign(player.uuid) else staff.remove(player.uuid)
            }
            ShopAction.COPY -> {
                if (!stockView) return
                val contract = staff[player.uuid]?.takeIf { it.signed } ?: return
                val job = contract.role
                val inventory = player.inventory
                val plain = ItemStack(Items.BOOK)
                val slot = (0 until 36).firstOrNull {
                    ItemStack.isSameItemSameComponents(inventory.getItem(it), plain)
                }
                if (slot == null) {
                    player.sendSystemMessage(Component.translatable("gui.coinage.need_book"))
                    return
                }
                val author = player.name.string
                val page = Component.translatable("gui.coinage.contract").append("\n")
                    .append(shop.displayName).append("\n").append(shop.blockPos.toShortString()).append("\n\n")
                    .append(Component.translatable("gui.coinage.role_" + job.name.lowercase())).append("\n")
                    .append(Component.translatable("gui.coinage.rights_" + job.name.lowercase())).append("\n\n")
                    .append(contract.pay.description()).append("\n\n")
                    .append(Component.translatable("gui.coinage.signed_by", author))
                val book = ItemStack(Items.WRITTEN_BOOK)
                book.set(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent(
                    Filterable.passThrough("Shop contract"), author, 0, listOf(Filterable.passThrough<Component>(page)), true
                ))
                val destination = if (inventory.getItem(slot).count == 1) slot else
                    (0 until 36).firstOrNull { inventory.getItem(it).isEmpty }
                if (destination == null) {
                    player.sendSystemMessage(Component.translatable("gui.coinage.book_space"))
                    return
                }
                inventory.removeItem(slot, 1)
                inventory.setItem(destination, book)
                inventory.setChanged()
                return
            }
            ShopAction.LEAVE -> {
                if (!stockView || staff.role(player.uuid) == null) return
                staff.remove(player.uuid)
            }
            ShopAction.NEXT, ShopAction.PREVIOUS, ShopAction.ROLE, ShopAction.WAGE, ShopAction.COMMISSION, ShopAction.INVITE, ShopAction.REMOVE -> {
                if (!stockView || !shop.canManage(player)) return
                val (id, name) = people.getOrNull(candidate) ?: return
                if (action == ShopAction.NEXT) return select(1)
                if (action == ShopAction.PREVIOUS) return select(-1)
                if (action == ShopAction.WAGE || action == ShopAction.COMMISSION) {
                    if (shop.shopBlock.unlimited || staff[id] != null) return
                    pay = if (action == ShopAction.WAGE) pay.nextWage() else pay.nextPercent()
                    return
                }
                if (action == ShopAction.ROLE) {
                    role = ShopRole.entries[(role.ordinal + 1) % ShopRole.entries.size]
                    return
                }
                if (action == ShopAction.INVITE) {
                    val registry = contracts ?: return
                    val contract = player.mainHandItem
                    if (shop.owner != player.uuid || registry.read(contract) != (id to name)) {
                        player.sendSystemMessage(Component.translatable("gui.coinage.hold_contract"))
                        return
                    }
                    if (!staff.invite(id, name, role, pay)) {
                        player.sendSystemMessage(Component.translatable("gui.coinage.invite_failed"))
                        return
                    }
                    staff.sign(id)
                    registry.consume(id, contract)
                    player.level().players().find { it.uuid == id }?.sendSystemMessage(
                        Component.translatable("gui.coinage.invitation", player.name, shop.blockPos.toShortString()))
                } else if (!staff.remove(id)) return
            }
            else -> {
                if (!stockView || shop.shopBlock.pawn || !shop.canEdit(player)) return
                if (action == ShopAction.DESIGN && shop.multipleOffers) {
                    player.sendSystemMessage(Component.translatable("gui.coinage.remove_extra"))
                    return
                }
                shop.changeDisplay(action, offer)
                return
            }
        }
        shop.setChanged()
    }
}

internal fun PayTerms.description(): Component =
    if (wage == 0 && percent == 0) Component.translatable("gui.coinage.contract_terms")
    else Component.translatable("gui.coinage.pay_terms", wage, percent)
