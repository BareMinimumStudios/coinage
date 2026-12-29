package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.minecraft.ChatFormatting
import net.bms.coinage.PurseWithdrawPayloads
import net.bms.coinage.ShopEditorData
import net.bms.coinage.mixin.ContainerScreenAccessor
import net.bms.coinage.mixin.CreativeScreenAccessor
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab

internal object PursePopupClient {
    var selected: (PurseWithdrawPayloads.Selected) -> Unit = {}
    var selectionAvailable: () -> Boolean = { false }
    var quick: (PurseWithdrawPayloads.Quick) -> Unit = {}
    var quickAvailable: () -> Boolean = { false }
    private var overlay: PurseOverlay? = null

    fun active(screen: Screen?) = overlay?.takeIf { it.parent === screen }

    fun close() {
        overlay = null
        attached?.let { (parent, button) -> button.visible = isButtonVisible(parent) }
    }

    fun click(screen: Screen, x: Double, y: Double, button: Int): Boolean {
        val popup = active(screen) ?: return false
        popup.click(x, y, button)
        return true
    }

    private var attached: Pair<AbstractContainerScreen<*>, Button>? = null
    private var tooltipRevision = -1L

    private fun supportsPurse(screen: Screen) =
        screen is InventoryScreen || screen is CreativeModeInventoryScreen || screen is CoinageShopScreen

    fun usesInsetIcon(screen: AbstractContainerScreen<*>) = screen is CoinageShopScreen

    fun anchor(screen: AbstractContainerScreen<*>): Pair<Int, Int> {
        val settings = PurseClient.config.purseOffsets
        val (dx, dy) = when {
            screen is CreativeModeInventoryScreen -> settings.creativeX.get() to settings.creativeY.get()
            screen is CoinageShopScreen && ShopEditorData.isPawnShop(screen.menu.slots[53].item) ->
                settings.pawnShopX.get() to settings.pawnShopY.get()
            else -> settings.inventoryX.get() to settings.inventoryY.get()
        }
        val access = screen as ContainerScreenAccessor
        val offset = access.`coinage$getWidth`() - if (usesInsetIcon(screen)) 23 else 16
        val x = (access.`coinage$getLeft`() + offset + dx).coerceIn(0, (screen.width - 11).coerceAtLeast(0))
        val y = (access.`coinage$getTop`() + (if (usesInsetIcon(screen)) 3 else 5) + dy).coerceIn(0, (screen.height - 13).coerceAtLeast(0))
        return x to y
    }

    fun open(screen: Screen? = Minecraft.getInstance().gui.screen()): Boolean {
        val client = Minecraft.getInstance()
        val player = client.player ?: return false
        if (!ClientPurseState.ready || !player.isAlive) return false
        if (active(screen) != null) { close(); return true }
        // Creative replaces InventoryScreen during init. Use the screen that actually opened.
        if (screen == null) client.gui.setScreen(InventoryScreen(player))
        val parent = client.gui.screen() as? AbstractContainerScreen<*> ?: return false
        if (!supportsPurse(parent) || pendingContract(parent)) return false
        if (screen != null && (parent !== screen || !isButtonVisible(parent))) return false
        if (parent.menu !== player.containerMenu || !parent.menu.carried.isEmpty) return false
        if (parent is CreativeModeInventoryScreen && !isButtonVisible(parent)) {
            val inventory = BuiltInRegistries.CREATIVE_MODE_TAB.firstOrNull { it.type == CreativeModeTab.Type.INVENTORY }
                ?: return false
            (parent as CreativeScreenAccessor).`coinage$selectTab`(inventory)
        }
        overlay = PurseOverlay(parent)
        attached?.second?.visible = false
        return true
    }

    fun buttons(screen: Screen): List<Button> {
        if (screen !is AbstractContainerScreen<*> || !supportsPurse(screen) || !PurseClient.config.inventoryButton) return emptyList()
        if (pendingContract(screen)) return emptyList()
        val (x, y) = anchor(screen)
        val button = PurseSpriteButton(x, y, 11, 13, Component.translatable("container.coinage.purse"), 62, 0, inset = usesInsetIcon(screen)) {
            if (PurseDraw.shiftDown() && quickAvailable()) {
                quick(PurseWithdrawPayloads.Quick(screen.menu.containerId, PurseAmountClient.nextRequest(), 0))
            } else open(screen)
        }
        button.visible = active(screen) == null && isButtonVisible(screen)
        // Creative inventory can replace InventoryScreen during its initialization.
        val current = Minecraft.getInstance().gui.screen()
        if (current === screen) {
            attached = screen to button
            tooltipRevision = -1
        }
        return listOf(button)
    }

    private fun pendingContract(screen: AbstractContainerScreen<*>) =
        screen is CoinageShopScreen && ShopEditorData.panel(screen.menu.slots[53].item).pending

    private fun isButtonVisible(screen: AbstractContainerScreen<*>): Boolean =
        screen !is CreativeModeInventoryScreen || CreativeScreenAccessor.`coinage$getTab`().type == CreativeModeTab.Type.INVENTORY

    fun tick() {
        val current = Minecraft.getInstance().gui.screen()
        overlay?.let { popup ->
            val player = Minecraft.getInstance().player
            if (popup.parent !== current || player?.isAlive != true || player.containerMenu !== popup.parent.menu ||
                !isButtonVisible(popup.parent)) close()
            else popup.tick()
        }
        val (screen, button) = attached ?: return
        if (current !== screen) {
            attached = null
            return
        }
        if (overlay != null) {
            button.visible = false
            return
        }
        val (x, y) = anchor(screen)
        button.x = x
        button.y = y
        button.visible = isButtonVisible(screen)
        button.active = ClientPurseState.ready
        if (tooltipRevision != ClientPurseState.revision) {
            tooltipRevision = ClientPurseState.revision
            button.setTooltip(Tooltip.create(tooltip()))
        }
    }

    fun tooltip(): Component {
        val tooltip = Component.empty().append(Component.translatable("container.coinage.purse").withStyle(ChatFormatting.GOLD))
        CurrencyTooltip.appendRows(ClientPurseState.balance, ClientPurseState.rates) { row ->
            tooltip.append(Component.literal("\n")).append(row)
        }
        return tooltip
    }
}
