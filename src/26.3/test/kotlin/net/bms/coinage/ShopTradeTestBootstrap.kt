package net.bms.coinage

import net.minecraft.SharedConstants
import net.minecraft.server.Bootstrap
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.Items

internal fun bootstrapShopTradeItems() {
    SharedConstants.tryDetectVersion()
    Bootstrap.bootStrap()
    // Item defaults normally come from the world's datapacks on 26.3.
    val defaults = DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build()
    for (item in listOf(Items.WHEAT, Items.DIRT, Items.APPLE, Items.GOLDEN_APPLE, Items.PAPER, Items.STONE,
            Items.EMERALD, Items.IRON_SWORD, Items.BOW)) {
        val holder = item.builtInRegistryHolder()
        if (!holder.areComponentsBound()) holder.bindComponents(defaults)
    }
}
