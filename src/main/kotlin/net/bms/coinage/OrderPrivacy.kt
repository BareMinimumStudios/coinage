package net.bms.coinage

import com.google.gson.JsonElement
import com.mojang.serialization.JsonOps
import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.ItemStack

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

// Fail closed on unreadable components. Never erase provenance or change an item to make it eligible.
internal class OrderPrivacy(player: ServerPlayer, signedAccount: String = "") {
    private val ops = player.registryAccess().createSerializationContext(JsonOps.INSTANCE)
    private val id = player.uuid
    private val idParts = UUIDUtil.uuidToIntArray(id)
    private val words = setOfNotNull(player.orderAccount(), signedAccount.takeIf { it.isNotBlank() },
        player.commissionNickname()?.removePrefix("~"), id.toString(), id.toString().replace("-", ""))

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
