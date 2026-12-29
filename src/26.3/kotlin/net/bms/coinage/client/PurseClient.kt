package net.bms.coinage.client

import com.mojang.blaze3d.platform.InputConstants
import java.text.NumberFormat
import java.util.Locale
import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava
import net.bms.coinage.ClientPurseState
import net.bms.coinage.CoinTier
import net.bms.coinage.CoinageItems
import net.bms.coinage.PurseClientConfig
import net.bms.coinage.PurseNotifications
import net.bms.coinage.PursePayloads
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.MultiLineEditBox
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack

internal object PurseClient {
    val key = KeyMapping("key.coinage.purse", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, KeyMapping.Category(Identifier.fromNamespaceAndPath("coinage", "controls")))
    var requestOpen: () -> Unit = {}
    lateinit var config: PurseClientConfig
        private set
    private val numbers = NumberFormat.getIntegerInstance(Locale.ROOT)
    private var purseKeyHeld = false
    private var revision = -1L
    private var previousBalance: Long? = null
    private var entries = emptyList<Pair<ItemStack, String>>()

    fun initialize() {
        config = PurseClientConfig.register()
        PursePayloads.show = { PursePopupClient.open() }
    }

    fun reset() {
        PursePopupClient.close()
        purseKeyHeld = false
        ClientPurseState.reset()
        previousBalance = null
        revision = -1
        entries = emptyList()
    }

    fun tick() {
        val client = Minecraft.getInstance()
        PursePopupClient.tick()
        if (client.player == null) {
            if (ClientPurseState.ready) reset()
            while (key.consumeClick()) { }
            return
        }
        if (client.gui.screen() == null && !key.isDown) purseKeyHeld = false
        while (key.consumeClick()) {
            if (client.gui.screen() == null && !purseKeyHeld && PursePopupClient.open()) purseKeyHeld = true
        }
        if (!ClientPurseState.ready || revision == ClientPurseState.revision) return
        val balance = ClientPurseState.balance
        val old = previousBalance
        if (old != null && old != balance && config.notifications != PurseNotifications.OFF) {
            val difference = balance - old
            val message = Component.translatable(if (difference > 0) "gui.coinage.gained" else "gui.coinage.lost",
                numbers.format(if (difference < 0) -difference else difference))
            if (config.notifications == PurseNotifications.ACTION_BAR) client.gui.hud.setOverlayMessage(message, false)
            else client.gui.hud.chat.addClientSystemMessage(message)
        }
        previousBalance = balance
        revision = ClientPurseState.revision
        var remaining = balance
        val display = mutableListOf<Pair<ItemStack, String>>()
        for (tier in CoinTier.entries.reversed()) {
            val denomination = ClientPurseState.rates.value(tier)
            val count = remaining / denomination
            remaining %= denomination
            if (count > 0 || (balance == 0L && tier == CoinTier.BRONZE)) {
                val item = CoinageItems.descending.first { it.tier == tier }
                display.add(ItemStack(item) to numbers.format(count))
            }
        }
        entries = display
    }

    fun onScreenKeyPressed(screen: Screen, event: KeyEvent): Boolean {
        if (screen !is AbstractContainerScreen<*>) return false
        if (!key.matches(event)) {
            val popup = PursePopupClient.active(screen) ?: return false
            if (Minecraft.getInstance().options.keyInventory.matches(event)) {
                PursePopupClient.close()
                return false
            }
            popup.key(event.key())
            return true
        }
        // Creative focuses its search box independently of the screen's focus chain.
        if (screen is CreativeModeInventoryScreen && screen.children().any { it is EditBox && it.visible && it.isFocused }) return false
        var focused = screen.focused
        while (focused is ContainerEventHandler) focused = focused.focused
        if (focused is EditBox || focused is MultiLineEditBox) return false
        if (purseKeyHeld) return true

        val opened = PursePopupClient.open(screen)
        if (opened) purseKeyHeld = true
        return opened
    }

    fun onScreenKeyReleased(event: KeyEvent) {
        if (key.matches(event)) purseKeyHeld = false
    }

    fun inventoryButtons(screen: Screen): List<Button> {
        val controls = PursePopupClient.buttons(screen)
        if (screen !is InventoryScreen || !config.inventoryButton) return controls
        val settingsX = (screen.width - 26).coerceAtLeast(0)
        val purseButton = controls.firstOrNull()
        val x = if (purseButton != null && settingsX < purseButton.x + purseButton.width &&
            settingsX + 20 > purseButton.x && 6 < purseButton.y + purseButton.height && 26 > purseButton.y
        ) (purseButton.x - 24).coerceAtLeast(0) else settingsX
        return controls + Button.builder(Component.literal("...")) {
            ConfigApiJava.openScreen("coinage")
        }.bounds(x, 6, 20, 20)
            .tooltip(Tooltip.create(Component.translatable("gui.coinage.configure"))).build()
    }

    fun render(graphics: GuiGraphicsExtractor) {
        val client = Minecraft.getInstance()
        if (!ClientPurseState.ready || client.gui.hud.isHidden || client.gui.screen() != null) return
        if (config.showShopPrices) ShopPriceTag.draw(client, graphics)
        if (!config.showHud || entries.isEmpty()) return
        val font = client.font
        val panelWidth = entries.sumOf { 22 + font.width(it.second) } + 8
        val panelHeight = 24
        val x = 4 + ((graphics.guiWidth() - panelWidth - 8).coerceAtLeast(0) * config.hudX.get() / 100)
        val y = 4 + ((graphics.guiHeight() - panelHeight - 8).coerceAtLeast(0) * config.hudY.get() / 100)
        ShopTheme.bevel(graphics, x, y, x + panelWidth, y + panelHeight,
            ShopTheme.HEADER, ShopTheme.WOOD_LIGHT, ShopTheme.OUTLINE)
        ShopTheme.bevel(graphics, x + 2, y + 2, x + panelWidth - 2, y + panelHeight - 2,
            ShopTheme.SLOT, ShopTheme.SLOT_SHADE, ShopTheme.BORDER)
        graphics.fill(x + 4, y, x + panelWidth - 4, y + 1, ShopTheme.GOLD_EDGE)
        var cursor = x + 4
        for ((stack, count) in entries) {
            graphics.item(stack, cursor, y + 4)
            graphics.text(font, count, cursor + 18, y + 8, ShopTheme.INK, true)
            cursor += 22 + font.width(count)
        }
    }
}
