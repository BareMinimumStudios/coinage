package net.bms.coinage.client

import net.bms.coinage.ShopAction
import net.bms.coinage.ShopEditorData
import net.bms.coinage.ShopEntity
import net.bms.coinage.ShopPanel
import net.bms.coinage.ShopRole
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

internal enum class ShopTab(val key: String) {
    STOCK("owner_stock"), OFFERS("edit_offers"), DISPLAY("display"), STAFF("staff"),
    HISTORY("recent_activity"), SETTINGS("settings"), MARKET("market")
}

internal class ShopDesk(
    private val menu: ShopClientMenu,
    private val click: (Int, Int) -> Unit,
    private val edit: () -> Unit,
    private val button: (String, Int, Int, Int, Int, () -> Unit) -> ShopTheme.Control
) {
    private fun label(key: String, vararg args: Any) = Component.translatable("gui.coinage.$key", *args)
    private fun act(action: ShopAction) = click(53, action.ordinal)
    private fun control(action: ShopAction, x: Int, y: Int, width: Int) =
        button("gui.coinage.desk_" + action.name.lowercase(), x, y, width, 14) { act(action) }

    val automation get() = ShopEditorData.isAutomationEnabled(menu.slots[53].item)
    var tab = ShopTab.STOCK
        private set

    fun restore(previous: ShopDesk) {
        tab = previous.tab
        angle = previous.angle
        adjusting = previous.adjusting
    }

    private var marker = ItemStack.EMPTY
    var panel = ShopEditorData.panel(menu.slots[53].item)
        private set
    val pending get() = panel.pending && !panel.owner
    val canRead get() = panel.owner || panel.role != ShopRole.CLERK
    val hasPayments get() = ShopEditorData.hasPayments(menu.slots[53].item)
    val balance get() = ShopEditorData.storedCoins(menu.slots[53].item)
    val stock get() = tab == ShopTab.STOCK
    val settings get() = tab == ShopTab.SETTINGS
    val display get() = tab == ShopTab.DISPLAY
    val pawn get() = ShopEditorData.isPawnShop(menu.slots[53].item)
    private fun tabKey(target: ShopTab) = when (target) {
        ShopTab.STOCK -> if (pawn) "payouts" else "stock_label"
        ShopTab.OFFERS -> if (pawn) "wanted_items" else target.key
        ShopTab.HISTORY -> if (pawn) "purchases" else "sales"
        else -> target.key
    }
    val title get() = label(if (pending) "contract" else tabKey(tab))
    private var confirmRemove = false
    var adjusting = false
        private set
    private var lastPanel: ShopPanel? = null
    private val tabs = ShopTab.entries.associateWith { target ->
        button("gui.coinage." + target.key, -19, 16 + target.ordinal * 21, 21, 20) {
            if (menu.carried.isEmpty) {
                if (target == ShopTab.OFFERS) edit()
                else {
                    if ((target == ShopTab.HISTORY) != (tab == ShopTab.HISTORY)) click(51, 0)
                    tab = target
                    confirmRemove = false
                }
            }
        }.apply {
            this.tab = target
            setTooltip(Tooltip.create(message.copy().withColor(0xFFD494)))
        }
    }
    private val prices = button("gui.coinage.manage_prices", 89, 101, 79, 16) {
        Minecraft.getInstance().connection?.sendCommand("coinage market")
    }
    private val marketToggle = button("gui.coinage.market", 8, 101, 78, 16) {
        act(if (panel.approved) ShopAction.MARKET_OFF else ShopAction.MARKET_ON)
    }

    private val adjust = button("gui.coinage.adjust", 100, 112, 20, 14) {
        adjusting = !adjusting
    }.apply { setTooltip(Tooltip.create(label("pin_adjust"))) }
    private val design = control(ShopAction.DESIGN, 93, 22, 74)
    private val finish = control(ShopAction.FINISH, 93, 39, 74)
    private val position = control(ShopAction.POSITION, 93, 56, 43)
    private val turn = control(ShopAction.ROTATE, 143, 56, 19).apply { symbol = ShopSymbol.ROTATE }
    private val count = control(ShopAction.COUNT, 93, 22, 74)
    private val motion = control(ShopAction.MOTION, 93, 39, 74)
    private val empty = control(ShopAction.EMPTY, 93, 56, 74)
    private val pins = listOf(ShopAction.FEATURE, ShopAction.FEATURE_SECOND, ShopAction.FEATURE_THIRD)
        .mapIndexed { index, action ->
            button("gui.coinage.pin", 96 + index * 24, 91, 20, 20) { act(action) }
        }
    private val previous = control(ShopAction.PREVIOUS, 14, 39, 16)
    private val next = control(ShopAction.NEXT, 146, 39, 16)
    private val role = control(ShopAction.ROLE, 46, 55, 84)
    private val wage = control(ShopAction.WAGE, 21, 87, 66).apply {
        setTooltip(ShopTips.hint(label("daily_wage"), label("wage_hint")))
    }
    private val commission = control(ShopAction.COMMISSION, 89, 87, 66).apply {
        setTooltip(ShopTips.hint(label("commission"), label("commission_hint")))
    }
    private val invite = control(ShopAction.INVITE, 45, 104, 86)
    private val revoke = button("gui.coinage.revoke", 45, 104, 86, 14) {
        if (confirmRemove) act(if (panel.owner) ShopAction.REMOVE else ShopAction.LEAVE)
        confirmRemove = !confirmRemove
    }
    private val copy = control(ShopAction.COPY, 20, 104, 62).apply {
        setTooltip(Tooltip.create(label("copy_hint")))
    }
    private val sign = control(ShopAction.SIGN, 24, 183, 60)
    private val decline = control(ShopAction.DECLINE, 92, 183, 60)

    fun refresh(ownerView: Boolean, browsing: Boolean, history: Boolean) {
        val item = menu.slots[53].item
        if (marker !== item) {
            marker = item
            val updated = ShopEditorData.panel(item)
            if (updated.name != panel.name || updated.status != panel.status) confirmRemove = false
            panel = updated
        }
        if (!ownerView) {
            dragging = false
            tab = ShopTab.STOCK
            confirmRemove = false
        } else if (history) tab = ShopTab.HISTORY
        if (!panel.operator && tab == ShopTab.MARKET) tab = ShopTab.STOCK
        marketToggle.visible = ownerView && panel.operator && tab == ShopTab.MARKET
        prices.visible = marketToggle.visible
        if (panel.operator && panel != lastPanel) {
            marketToggle.message = label(if (panel.approved) "market_remove" else "market_join")
        }
        val editor = panel.owner || panel.role == ShopRole.MANAGER
        var y = tabs.getValue(ShopTab.STOCK).y
        for ((target, widget) in tabs) {
            widget.visible = ownerView && when (target) {
                ShopTab.HISTORY -> canRead
                ShopTab.OFFERS -> editor && ShopClient.available()
                ShopTab.DISPLAY -> editor && !pawn
                ShopTab.MARKET -> panel.operator
                ShopTab.SETTINGS -> panel.owner
                else -> true
            }
            if (widget.visible) {
                val name = label(tabKey(target))
                if (widget.message != name) {
                    widget.message = name
                    widget.setTooltip(Tooltip.create(name.copy().withColor(0xFFD494)))
                }
                widget.setY(y)
                y += 21
            }
            widget.chosen = tab == target
        }
        val preview = ownerView && display
        if (!preview) adjusting = false
        adjust.visible = preview
        design.visible = adjusting
        val multiple = !menu.slots[1].item.isEmpty || !menu.slots[46].item.isEmpty
        if (design.active == multiple) {
            design.active = !multiple
            design.setTooltip(if (multiple) Tooltip.create(label("remove_extra")) else null)
        }
        finish.visible = adjusting && panel.presentation.design.finishes > 1
        if (adjust.visible) {
            adjust.message = label(if (adjusting) "finish_adjust" else "adjust")
            adjust.width = if (adjusting) 37 else 20
            adjust.setX(design.x + if (adjusting) -2 else 7)
            adjust.icon = if (adjusting) ItemStack.EMPTY else counter()?.let(::shopItem) ?: ItemStack.EMPTY
            adjust.setTooltip(Tooltip.create(if (adjusting) adjust.message else label("pin_adjust")))
        }
        position.visible = adjusting && !panel.presentation.design.single && panel.presentation.featured != 0
        position.active = panel.presentation.count > 1
        turn.visible = position.visible
        count.visible = preview && !adjusting && !panel.presentation.design.single
        motion.visible = preview && !adjusting
        empty.visible = motion.visible
        val layout = panel.presentation
        for ((index, pin) in pins.withIndex()) {
            val stack = menu.slots[index].item
            pin.visible = preview && !layout.design.single && !stack.isEmpty
            if (!pin.visible) continue
            val selected = layout.featured == ShopEditorData.offerNumber(stack)
            if (pin.icon !== stack || pin.chosen != selected) {
                pin.icon = stack
                pin.chosen = selected
                pin.message = label(if (selected) "unpin_hint" else "pin_hint", stack.hoverName)
                pin.setTooltip(Tooltip.create(pin.message))
            }
        }
        val changed = lastPanel != panel
        if (changed) {
            lastPanel = panel
            design.message = label("design_" + layout.design.name.lowercase())
            finish.message = label(layout.design.finishKey(layout.style))
            position.message = label("position_" + layout.position)
            turn.message = label("rotate_display", layout.turns * 45)
            turn.setTooltip(Tooltip.create(turn.message))
            count.message = label("desk_count", layout.count)
            motion.message = label("motion_" + layout.mode.name.lowercase())
            empty.message = label(if (layout.hideEmpty) "in_stock_only" else "show_all")
        }
        val staff = ownerView && tab == ShopTab.STAFF
        previous.visible = staff && panel.choices > 1
        next.visible = previous.visible
        role.visible = staff && panel.owner && panel.choices > 0 && panel.status == 0
        if (panel.owner && changed) {
            role.message = label("role_" + panel.job.name.lowercase())
            role.setTooltip(ShopTips.hint(role.message, label("rights_" + panel.job.name.lowercase())))
        }
        invite.visible = role.visible
        wage.visible = role.visible && panel.payroll
        commission.visible = wage.visible
        if (changed) {
            wage.message = label("desk_wage", panel.pay.wage)
            commission.message = label("desk_commission", panel.pay.percent)
        }
        revoke.visible = staff && (!panel.owner || panel.status != 0)
        if (revoke.visible) revoke.message = label(if (confirmRemove) "confirm_remove" else if (panel.owner) "revoke" else "leave")
        copy.visible = staff && !panel.owner
        revoke.width = if (panel.owner) 86 else 68
        revoke.setX(invite.x + if (panel.owner) 0 else 43)
        sign.visible = pending && browsing
        decline.visible = sign.visible
    }

    var angle = 28f
        private set
    private var dragging = false

    fun grab(x: Double, y: Double, button: Int): Boolean {
        dragging = display && button == 0 && x in 8.0..88.0 && y in 21.0..98.0
        return dragging
    }

    fun rotate(dx: Double, button: Int): Boolean {
        if (!dragging || button != 0 || !display) return false
        angle = (angle + dx.toFloat() * 2f) % 360f
        return true
    }

    fun release(button: Int): Boolean {
        if (!dragging || button != 0) return false
        dragging = false
        return true
    }

    private var cachedStyle = -1
    private var block = ItemStack.EMPTY

    fun shopItem(shop: ShopEntity): ItemStack {
        val style = panel.presentation.style
        if (block.item != shop.shopBlock.asItem() || cachedStyle != style) {
            cachedStyle = style
            block = ItemStack(shop.shopBlock).apply { previewStyle(style) }
        }
        return block
    }

    fun counter() = Minecraft.getInstance().level?.getBlockEntity(BlockPos.of(panel.position)) as? ShopEntity
}
