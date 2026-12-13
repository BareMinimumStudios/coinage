package net.bms.coinage.client

import net.bms.coinage.ShopEntity
import net.minecraft.core.BlockPos
import net.minecraft.client.Minecraft
import net.bms.coinage.ShopAction
import net.bms.coinage.ShopEditorData
import net.bms.coinage.ShopRole
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal enum class ShopTab(val key: String) {
    STOCK("owner_stock"), OFFERS("edit_offers"), DISPLAY("display"), STAFF("staff"),
    HISTORY("recent_activity"), SETTINGS("settings")
}

internal class ShopDesk(
    private val menu: ChestMenu,
    private val click: (Int, Int) -> Unit,
    private val edit: () -> Unit,
    private val button: (String, Int, Int, Int, Int, () -> Unit) -> ShopTheme.Control
) {
    private fun label(key: String, vararg args: Any) = Component.translatable("gui.coinage.$key", *args)
    private fun act(action: ShopAction) = click(53, action.ordinal)
    private fun control(action: ShopAction, x: Int, y: Int, width: Int) =
        button("gui.coinage.desk_" + action.name.lowercase(), x, y, width, 14) { act(action) }

    var tab = ShopTab.STOCK
        private set
    private var marker = ItemStack.EMPTY
    var panel = ShopEditorData.panel(menu.slots[53].item)
        private set
    val pending get() = panel.pending && !panel.owner
    val canRead get() = panel.owner || panel.role != ShopRole.CLERK
    val balance get() = ShopEditorData.storedCoins(menu.slots[53].item)
    val stock get() = tab == ShopTab.STOCK
    val settings get() = tab == ShopTab.SETTINGS
    val display get() = tab == ShopTab.DISPLAY
    val title get() = label(if (pending) "contract" else tab.key)
    private var confirmRemove = false
    private val tabs = ShopTab.entries.associateWith { target ->
        val icon = when (target) {
            ShopTab.STOCK -> Items.CHEST
            ShopTab.OFFERS -> Items.WRITABLE_BOOK
            ShopTab.DISPLAY -> Items.ITEM_FRAME
            ShopTab.STAFF -> Items.FEATHER
            ShopTab.HISTORY -> Items.BOOK
            ShopTab.SETTINGS -> Items.COMPARATOR
        }
        button("gui.coinage." + target.key, -21, 7 + target.ordinal * 24, 22, 22) {
            if (menu.carried.isEmpty) {
                if (target == ShopTab.OFFERS) edit()
                else {
                    if ((target == ShopTab.HISTORY) != (tab == ShopTab.HISTORY)) click(51, 0)
                    tab = target
                    confirmRemove = false
                }
            }
        }.apply {
            this.icon = ItemStack(icon)
            setTooltip(Tooltip.create(message))
        }
    }
    private val count = control(ShopAction.COUNT, 86, 36, 78)
    private val motion = control(ShopAction.MOTION, 86, 52, 78)
    private val empty = control(ShopAction.EMPTY, 86, 68, 78)
    private val pins = listOf(ShopAction.FEATURE, ShopAction.FEATURE_SECOND, ShopAction.FEATURE_THIRD)
        .mapIndexed { index, action ->
            button("gui.coinage.pin", 99 + index * 23, 102, 20, 20) { act(action) }
        }
    private val previous = control(ShopAction.PREVIOUS, 14, 39, 16)
    private val next = control(ShopAction.NEXT, 146, 39, 16)
    private val role = control(ShopAction.ROLE, 46, 55, 84)
    private val invite = control(ShopAction.INVITE, 45, 104, 86)
    private val revoke = button("gui.coinage.revoke", 45, 104, 86, 14) {
        if (confirmRemove) act(if (panel.owner) ShopAction.REMOVE else ShopAction.LEAVE)
        confirmRemove = !confirmRemove
    }
    private val sign = control(ShopAction.SIGN, 26, 102, 58)
    private val decline = control(ShopAction.DECLINE, 92, 102, 58)

    fun refresh(ownerView: Boolean, browsing: Boolean, history: Boolean) {
        val item = menu.slots[53].item
        if (marker !== item) {
            marker = item
            val updated = ShopEditorData.panel(item)
            if (updated.name != panel.name || updated.status != panel.status) confirmRemove = false
            panel = updated
        }
        if (!ownerView) {
            tab = ShopTab.STOCK
            confirmRemove = false
        } else if (history) tab = ShopTab.HISTORY
        val editor = panel.owner || panel.role == ShopRole.MANAGER
        var y = tabs.getValue(ShopTab.STOCK).y
        for ((target, widget) in tabs) {
            widget.visible = ownerView && when (target) {
                ShopTab.HISTORY -> canRead
                ShopTab.OFFERS -> editor && ShopClient.available()
                ShopTab.DISPLAY -> editor
                ShopTab.SETTINGS -> panel.owner
                else -> true
            }
            if (widget.visible) {
                widget.setY(y)
                y += 24
            }
            widget.chosen = tab == target
        }
        val preview = ownerView && display
        count.visible = preview
        motion.visible = preview
        empty.visible = preview
        val layout = panel.presentation
        for ((index, pin) in pins.withIndex()) {
            val stack = menu.slots[index].item
            pin.visible = preview && !stack.isEmpty
            if (!pin.visible) continue
            val selected = layout.featured == ShopEditorData.offerNumber(stack)
            if (pin.icon !== stack || pin.chosen != selected) {
                pin.icon = stack
                pin.chosen = selected
                pin.message = label(if (selected) "unpin_hint" else "pin_hint", stack.hoverName)
                pin.setTooltip(Tooltip.create(pin.message))
            }
        }
        if (preview) {
            count.message = label("desk_count", layout.count)
            motion.message = label("motion_" + layout.mode.name.lowercase())
            empty.message = label(if (layout.hideEmpty) "in_stock_only" else "show_all")
        }
        val staff = ownerView && tab == ShopTab.STAFF
        previous.visible = staff && panel.choices > 1
        next.visible = previous.visible
        role.visible = staff && panel.owner && panel.choices > 0 && panel.status == 0
        if (role.visible) role.message = label("role_" + panel.job.name.lowercase())
        invite.visible = role.visible
        revoke.visible = staff && (!panel.owner || panel.status != 0)
        if (revoke.visible) revoke.message = label(if (confirmRemove) "confirm_remove" else if (panel.owner) "revoke" else "leave")
        sign.visible = pending && browsing
        decline.visible = sign.visible
    }

    val layout = Countertop()
    private var portraitName = ""
    private var portraitItem = ItemStack.EMPTY
    private var block = ItemStack.EMPTY

    fun face(name: String): ItemStack {
        if (portraitName != name) {
            portraitName = name
            portraitItem = portrait(name)
        }
        return portraitItem
    }

    fun shopItem(shop: ShopEntity): ItemStack {
        if (block.item != shop.shopBlock.asItem()) block = ItemStack(shop.shopBlock)
        return block
    }

    fun counter() = Minecraft.getInstance().level?.getBlockEntity(BlockPos.of(panel.position)) as? ShopEntity
}
