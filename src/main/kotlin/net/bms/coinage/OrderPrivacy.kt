package net.bms.coinage

import com.google.gson.JsonElement
import com.mojang.serialization.JsonOps
import net.minecraft.core.UUIDUtil
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal const val PRIVATE_SIGNATURE = "Anonymous"

// Nickname mods can put a real name in a hover event, insertion or click action.
// Carry only the visible text. A decorated account name is not a nickname.
internal fun nicknameSignature(value: String?, account: String): String? {
    val text = value?.trim()?.trimStart('~', '#')?.trim().orEmpty()
    if (text.isEmpty() || !text.orderText(32) || text.contains(account, ignoreCase = true)) return null
    return "~$text"
}

internal fun ServerPlayer.commissionNickname(): String? =
    nicknameSignature(displayName?.string, orderAccount()) ?: nicknameSignature(tabListDisplayName?.string, orderAccount())

// These are server-provided identities, never the free-form contract signature.
internal fun ServerPlayer.makerNames() = listOfNotNull(orderAccount(), commissionNickname()?.removePrefix("~"))

// Only call on a copy. A nonblank maker keeps Temper and Tang's original mastery
// and reforging history intact. Never rewrite a different smith's attribution.
internal fun ItemStack.maskMaker(names: Collection<String>) {
    if (names.isEmpty() || componentsPatch.isEmpty) return
    fun own(value: String) = value.isNotBlank() && names.any { value.trimStart('~', '#').equals(it, true) }
    fun CompoundTag.mask(key: String): Boolean {
        if (!own(stringValue(key))) return false
        putString(key, PRIVATE_SIGNATURE)
        return true
    }

    val data = get(DataComponents.CUSTOM_DATA)?.copyTag()
    if (data != null) {
        val root = data.child("temperandtang")
        val craft = root.child("craftsmanship")
        val bow = data.child("temperandtang:bowyer")
        val maker = craft.mask("maker")
        val reforger = craft.mask("reforged_by")
        val jeweler = root.mask("jeweler")
        val bowyer = bow.mask("maker")
        if (maker || reforger) root.put("craftsmanship", craft)
        if (maker || reforger || jeweler) data.put("temperandtang", root)
        if (bowyer) data.put("temperandtang:bowyer", bow)
        if (maker || reforger || jeweler || bowyer) set(DataComponents.CUSTOM_DATA, CustomData.of(data))
    }

    val stamp = components.firstOrNull {
        it.value() is String && BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(it.type()).toString() == "rootandremedy:maker"
    }
    if (stamp != null && own(stamp.value() as String)) remove(stamp.type())
}

// Scan the entire outgoing copy after masking known attribution fields.
internal class OrderPrivacy(player: ServerPlayer, previous: List<String> = emptyList()) {
    private val ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE)
    private val id = player.uuid
    private val idParts = UUIDUtil.uuidToIntArray(id)
    val names = (previous + player.makerNames()).distinct()
    private val words = names + listOf(id.toString(), id.toString().replace("-", ""))

    fun reveals(text: String) = words.any { text.contains(it, ignoreCase = true) }

    fun reveals(stack: ItemStack): Boolean {
        if (stack.componentsPatch.isEmpty) return false
        val data = ItemStack.CODEC.encodeStart(ops, stack).result().orElse(null) ?: return true
        return data.asJsonObject.get("components")?.let(::identifies) == true
    }

    private fun identifies(value: JsonElement): Boolean = when {
        value.isJsonObject -> value.asJsonObject.entrySet().any {
            it.key in words || identifies(it.value)
        }
        value.isJsonArray -> {
            val array = value.asJsonArray
            (array.size() == 4 && idParts.withIndex().all { (i, n) -> array[i].toString() == n.toString() }) ||
                array.any(::identifies)
        }
        value.isJsonPrimitive && value.asJsonPrimitive.isString -> reveals(value.asString)
        else -> false
    }
}
