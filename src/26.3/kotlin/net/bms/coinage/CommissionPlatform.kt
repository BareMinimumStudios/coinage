package net.bms.coinage

import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.enchantment.Enchantment

internal fun Player.orderAccount(): String = gameProfile.name()

internal fun enchantmentId(key: ResourceKey<Enchantment>) = key.identifier().toString()

internal fun Player.orderEnchantments() = registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
    .entrySet().associate { enchantmentId(it.key) to it.value.maxLevel }

internal fun CompoundTag.child(key: String) = getCompoundOrEmpty(key)
internal fun CompoundTag.stringValue(key: String) = getStringOr(key, "")
internal fun CompoundTag.intValue(key: String) = getIntOr(key, 0)
