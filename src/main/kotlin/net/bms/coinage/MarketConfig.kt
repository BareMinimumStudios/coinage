package net.bms.coinage

import me.fzzyhmstrs.fzzy_config.config.ConfigSection
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt

@Translatable.Name("Shop market")
class MarketConfig : ConfigSection() {
    @Translatable.Desc("Share prices for Coinage payments at operator-approved shops and eligible Easy NPC trades. Item payments stay fixed.")
    var enabled = false

    @Translatable.Name("Market reset interval (seconds)")
    @Translatable.Desc("Seconds of world time at 20 TPS between price resets. Changes apply when the next interval is scheduled.")
    var resetIntervalSeconds = ValidatedInt(7_200, 1..Int.MAX_VALUE)

    @Translatable.Desc("Crunch expression returning a price percentage from pressure and spillover.")
    var pricePercent = "100 + pressure + spillover"

    @Translatable.Name("Price limits per item")
    @Translatable.Desc("Use item IDs and minimum..maximum in bronze per item. Example: minecraft:apple = 3..8. Coin offers only. Applies after pricing, including resets.")
    var priceLimits: Map<String, String> = emptyMap()

    @Translatable.Name("Public shop shortcuts")
    @Translatable.Desc("Anyone can open a loaded shop with /coinage shop open <name>. For example, set bakery to minecraft:overworld 20 64 8 (dimension X Y Z). Works with fixed prices too.")
    var remoteShops: Map<String, String> = emptyMap()
}
