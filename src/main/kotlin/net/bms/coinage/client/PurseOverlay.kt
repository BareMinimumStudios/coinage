package net.bms.coinage.client

import com.mojang.blaze3d.platform.InputConstants
import java.util.Locale
import net.bms.coinage.ClientPurseState
import net.bms.coinage.CommissionAction
import net.bms.coinage.CommissionRequest
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.CoinTier
import net.bms.coinage.PurseSelection
import net.bms.coinage.PurseWithdrawPayloads
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component

// The inventory stays current so recipe viewers and other screen listeners keep rendering.
internal class PurseOverlay(val parent: AbstractContainerScreen<*>) {
    private val title = Component.translatable("container.coinage.purse")
    private val font get() = client.font
    private val width get() = parent.width
    private val height get() = parent.height
    private val controls = mutableListOf<Button>()
    private val showOrders = parent !is CoinageShopScreen && ShopEditPayloads.commissionsAvailable()
    private val panelHeight = if (showOrders) 88 else 71
    private var focus = -1
    private val client get() = Minecraft.getInstance()
    private val menu = parent.menu
    private val selection = PurseSelection()
    private val selectors = mutableListOf<Triple<CoinTier, Button, Button>>()
    private lateinit var purse: Button
    private var tooltipRevision = -1L
    private lateinit var extract: Button
    private var pending: Int? = null
    private var sentAt = 0L
    private var error = Component.empty()
    private var left = 0
    private var top = 0

    private fun add(button: PurseSpriteButton) = button.also { controls.add(it) }

    init {
        layout(PursePopupClient.anchor(parent))
    }

    private fun layout(anchor: Pair<Int, Int>) {
        controls.clear()
        focus = -1
        left = (anchor.first - 36).coerceIn(0, (width - 43).coerceAtLeast(0))
        top = (anchor.second + 15).coerceIn(0, (height - panelHeight).coerceAtLeast(0))
        purse = add(PurseSpriteButton(anchor.first, anchor.second, 11, 13, title, 62, 0, inset = PursePopupClient.usesInsetIcon(parent)) {
            if (PurseDraw.shiftDown() && PursePopupClient.quickAvailable()) deposit() else PursePopupClient.close()
        })
        tooltipRevision = -1L
        selectors.clear()
        for ((index, tier) in CoinTier.entries.reversed().withIndex()) {
            fun adjust(change: Int) {
                selection.adjust(tier, change * if (PurseDraw.shiftDown()) 10 else 1,
                    ClientPurseState.balance, ClientPurseState.rates)
                error = Component.empty()
                updateButtons()
            }
            val row = top + 10 + index * 12
            val name = Component.translatable("item.coinage.${tier.name.lowercase(Locale.ROOT)}_coin")
            val up = add(PurseSpriteButton(left + 24, row, 9, 5,
                Component.translatable("gui.coinage.purse_increase", name), 37, 24) { adjust(1) })
            val down = add(PurseSpriteButton(left + 24, row + 6, 9, 5,
                Component.translatable("gui.coinage.purse_decrease", name), 46, 24) { adjust(-1) })
            up.setTooltip(Tooltip.create(Component.translatable("gui.coinage.purse_step", name)))
            down.setTooltip(Tooltip.create(Component.translatable("gui.coinage.purse_step", name)))
            selectors.add(Triple(tier, up, down))
        }
        extract = add(PurseSpriteButton(left + 3, top + 58, 24, 8,
            Component.translatable("gui.coinage.withdraw_coins"), 37, 0) { submit(PurseDraw.controlDown() && !PurseDraw.shiftDown()) })
        extract.setTooltip(Tooltip.create(Component.translatable("gui.coinage.purse_extract_hint")))
        if (showOrders) {
            val label = Component.translatable("gui.coinage.order.orders")
            controls += ShopTheme.Control(font, left, top + 72, 43, 16, label, false, { ShopTheme.Finish.WALNUT }) {
                openOrders()
            }.apply { setTooltip(Tooltip.create(Component.translatable("gui.coinage.order.history_hint"))) }
        }
        updateButtons()
    }

    private fun openOrders() {
        PursePopupClient.close()
        parent.onClose()
        ShopEditPayloads.sendCommission(CommissionRequest(CommissionAction.HISTORY))
    }

    private fun Button.activate() {
        if (this is PurseSpriteButton) this.activate() else openOrders()
    }

    private fun updateButtons() {
        if (tooltipRevision != ClientPurseState.revision) {
            tooltipRevision = ClientPurseState.revision
            purse.setTooltip(Tooltip.create(PursePopupClient.tooltip()))
            selection.limit(ClientPurseState.balance, ClientPurseState.rates)
        }
        val ready = pending == null && ClientPurseState.ready && PursePopupClient.selectionAvailable()
        val total = selection.total(ClientPurseState.rates)
        for ((tier, up, down) in selectors) {
            up.active = ready && selection[tier] < 100 && ClientPurseState.balance - total >= ClientPurseState.rates.value(tier)
            down.active = ready && selection[tier] > 0
        }
        extract.active = ready && (total > 0 || (PurseDraw.shiftDown() && PurseDraw.controlDown() && ClientPurseState.balance > 0))
    }

    private fun deposit() {
        if (pending != null || !PursePopupClient.quickAvailable()) return
        val request = PurseAmountClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        error = Component.empty()
        PursePopupClient.quick(PurseWithdrawPayloads.Quick(menu.containerId, request, 0))
        updateButtons()
    }

    private fun submit(asBag: Boolean) {
        if (pending != null || !PursePopupClient.selectionAvailable()) return
        val all = !asBag && PurseDraw.shiftDown() && PurseDraw.controlDown()
        if (all && !PursePopupClient.quickAvailable()) return
        val total = selection.total(ClientPurseState.rates)
        if (!all && total <= 0) return
        val request = PurseAmountClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        error = Component.empty()
        if (all) PursePopupClient.quick(PurseWithdrawPayloads.Quick(menu.containerId, request, 1))
        else PursePopupClient.selected(PurseWithdrawPayloads.Selected(menu.containerId, request, CoinTier.entries.map { selection[it] }, asBag))
        updateButtons()
    }

    fun receive(reply: PurseWithdrawPayloads.Result) {
        if (reply.containerId != menu.containerId || reply.requestId != pending) return
        pending = null
        if (reply.code != 0) error = Component.translatable("gui.coinage.purse_withdraw_error_" + reply.code).withStyle(ChatFormatting.RED)
        updateButtons()
    }

    fun tick() {
        val anchor = PursePopupClient.anchor(parent)
        if (anchor.first != purse.x || anchor.second != purse.y) layout(anchor)
        if (pending != null && System.nanoTime() - sentAt > 5_000_000_000L) {
            pending = null
            error = Component.translatable("gui.coinage.purse_withdraw_timeout").withStyle(ChatFormatting.RED)
        }
        updateButtons()
    }

    fun contains(x: Double, y: Double) = x >= left && x < left + 43 && y >= top && y < top + panelHeight

    fun click(x: Double, y: Double, button: Int) {
        val target = controls.firstOrNull { it.isMouseOver(x, y) }
        if (target != null) {
            if (button == InputConstants.MOUSE_BUTTON_LEFT) target.activate()
        } else if (!contains(x, y)) {
            PursePopupClient.close()
        }
    }

    fun key(code: Int) {
        when (code) {
            InputConstants.KEY_ESCAPE -> PursePopupClient.close()
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE ->
                controls.getOrNull(focus)?.activate()
            InputConstants.KEY_TAB, InputConstants.KEY_UP, InputConstants.KEY_DOWN -> {
                val reverse = code == InputConstants.KEY_UP || code == InputConstants.KEY_TAB && PurseDraw.shiftDown()
                controls.getOrNull(focus)?.isFocused = false
                if (focus < 0 && reverse) focus = 0
                do {
                    focus = Math.floorMod(focus + if (reverse) -1 else 1, controls.size)
                } while (!controls[focus].active)
                controls[focus].isFocused = true
            }
        }
    }

    fun render(graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) {
        PurseDraw.begin(graphics)
        PurseDraw.background(graphics, left, top)
        for (index in selectors.indices) {
            val tier = selectors[index].first
            graphics.write(font, selection[tier].toString(), left + 5, top + 12 + index * 12, ShopTheme.INK)
        }
        if (error.string.isNotEmpty()) {
            val spaceLeft = left - 10
            val spaceRight = width - left - 53
            val useLeft = spaceLeft >= spaceRight
            val textWidth = maxOf(spaceLeft, spaceRight).coerceIn(1, 180)
            val x = if (useLeft) (left - textWidth - 6).coerceAtLeast(4) else left + 49
            val lines = font.split(error, textWidth)
            val y = top.coerceIn(4, (height - lines.size * 10 - 4).coerceAtLeast(4))
            graphics.fill(x - 3, y - 3, x + textWidth + 3, y + lines.size * 10 + 3, ShopTheme.HEADER)
            lines.forEachIndexed { index, line -> graphics.write(font, line, x, y + index * 10, ShopTheme.ERROR) }
        }
        for (control in controls) PurseDraw.draw(control, graphics, mouseX, mouseY, partialTick)
        PurseDraw.end(graphics)
    }
}
