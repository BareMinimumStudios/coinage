package net.bms.coinage

import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack

internal object CoinageCreative {
    fun fill(output: CreativeModeTab.Output) {
        CoinageItems.entries.values.forEach { output.accept(it) }
        CoinageBlocks.items.values.forEach { output.accept(it) }
        CoinageBlocks.shopItems.values.forEach { output.accept(it) }
        val shop = CoinageBlocks.shopItems.getValue("shop")
        for (design in ShopDesign.entries) {
            if (design.single) output.accept(ItemStack(shop).apply { selectShopDesign(design) })
        }
    }
}
