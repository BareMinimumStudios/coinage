package net.bms.coinage

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.world.item.ItemStack

internal data class ShopActivity(val player: String, val item: ItemStack, val units: Int, val price: Long, val payroll: Long = 0, val payment: ItemStack = ItemStack.EMPTY) {
    companion object {
        const val LIMIT = 9
        private val CODEC: Codec<ShopActivity> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.STRING.fieldOf("player").forGetter(ShopActivity::player),
                ItemStack.CODEC.fieldOf("item").forGetter(ShopActivity::item),
                Codec.intRange(1, Int.MAX_VALUE).fieldOf("units").forGetter(ShopActivity::units),
                Codec.LONG.fieldOf("price").forGetter(ShopActivity::price),
                Codec.LONG.optionalFieldOf("payroll", 0L).forGetter(ShopActivity::payroll),
                ItemStack.OPTIONAL_CODEC.optionalFieldOf("payment", ItemStack.EMPTY).forGetter(ShopActivity::payment)
            ).apply(instance, ::ShopActivity)
        }
        val LIST_CODEC = CODEC.listOf(0, LIMIT)
    }
}
