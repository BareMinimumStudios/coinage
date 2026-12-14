package net.bms.coinage

import net.minecraft.network.chat.Component
import net.minecraft.world.item.component.ItemLore

// Minecraft italicizes lore by default. Leave the original item's lines alone.
internal fun menuLore(lines: List<Component>, original: List<Component> = emptyList()): ItemLore {
    val added = lines.map { it.copy().withStyle { style -> style.withItalic(false) } }
    return ItemLore(original.take(256 - added.size) + added)
}
