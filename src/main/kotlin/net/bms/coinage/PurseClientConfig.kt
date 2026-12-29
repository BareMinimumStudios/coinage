package net.bms.coinage

import me.fzzyhmstrs.fzzy_config.annotations.RootConfig
import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava
import me.fzzyhmstrs.fzzy_config.api.RegisterType
import me.fzzyhmstrs.fzzy_config.config.Config
import me.fzzyhmstrs.fzzy_config.config.ConfigSection
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt
import net.minecraft.resources.ResourceLocation

internal enum class PurseNotifications { ACTION_BAR, CHAT, OFF }

@Translatable.Name("Purse button position")
@Translatable.Desc("Move the purse button in GUI pixels. Negative values move it left or up.")
internal class PurseButtonOffsets : ConfigSection() {
    @Translatable.Name("Inventory horizontal offset")
    var inventoryX = ValidatedInt(0, -128..128)
    @Translatable.Name("Inventory vertical offset")
    var inventoryY = ValidatedInt(0, -128..128)
    @Translatable.Name("Creative inventory horizontal offset")
    var creativeX = ValidatedInt(0, -128..128)
    @Translatable.Name("Creative inventory vertical offset")
    var creativeY = ValidatedInt(0, -128..128)
    @Translatable.Name("Pawn shop horizontal offset")
    var pawnShopX = ValidatedInt(0, -128..128)
    @Translatable.Name("Pawn shop vertical offset")
    var pawnShopY = ValidatedInt(0, -128..128)
}

@RootConfig
@Translatable.Name("Client")
@Translatable.Desc("Your purse display and controls. These settings do not change the server economy.")
internal class PurseClientConfig : Config(ResourceLocation.fromNamespaceAndPath(MOD_ID, "client")) {
    @Translatable.Name("Show purse HUD")
    var showHud = true
    @Translatable.Name("Compact HUD and shop previews")
    var compactHud = false
    @Translatable.Name("Fade balance after five seconds")
    var fadeHud = false
    @Translatable.Name("High contrast shop text")
    var highContrast = false
    @Translatable.Name("Reduce motion")
    @Translatable.Desc("Keep merchandise still and skip animated transitions.")
    var reducedMotion = false
    @Translatable.Name("Trade confirmation sound")
    var tradeSound = true
    var showShopPrices = true
    @Translatable.Name("Shop icons")
    @Translatable.Desc("Show floating warnings above nearby shops. Only the owner sees a full register.")
    var showShopIcons = true
    @Translatable.Name("Shop display distance")
    @Translatable.Desc("Show merchandise within this many blocks. Shop blocks stay visible.")
    var shopDisplayDistance = ValidatedInt(32, 12..48)
    @Translatable.Name("Shop display quality")
    @Translatable.Desc("Full keeps dense piles up close. Balanced reduces copies beyond eight blocks. Fast uses fewer copies everywhere.")
    var shopDisplayQuality = ShopDisplayQuality.BALANCED
    @Translatable.Name("Animate merchandise")
    @Translatable.Desc("Let merchandise turn and float. This does not affect the display editor.")
    var animateShopItems = true
    @Translatable.Name("Inventory purse button")
    var inventoryButton = true
    var purseOffsets = PurseButtonOffsets()
    @Translatable.Name("Balance change notifications")
    var notifications = PurseNotifications.ACTION_BAR
    @Translatable.Name("HUD horizontal position (%)")
    var hudX = ValidatedInt(100, 100, 0)
    @Translatable.Name("HUD vertical position (%)")
    var hudY = ValidatedInt(0, 100, 0)

    companion object {
        fun register(): PurseClientConfig = ConfigApiJava.registerAndLoadConfig(::PurseClientConfig, RegisterType.CLIENT)
    }
}
