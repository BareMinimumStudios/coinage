package net.bms.coinage

import net.minecraft.SharedConstants
import net.minecraft.server.Bootstrap

internal fun bootstrapShopTradeItems() {
    SharedConstants.tryDetectVersion()
    Bootstrap.bootStrap()
}
