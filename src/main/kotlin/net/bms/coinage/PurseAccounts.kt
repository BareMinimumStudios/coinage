package net.bms.coinage

import com.mojang.serialization.Codec
import java.util.UUID
import net.minecraft.core.UUIDUtil
import net.minecraft.server.MinecraftServer
import net.minecraft.world.entity.player.Player

internal class PurseAccounts(private val changed: () -> Unit) {
    private val names = mutableMapOf<UUID, String>()

    fun remember(player: Player) {
        val name = player.orderAccount()
        if (names.put(player.uuid, name) != name) changed()
    }

    fun name(id: UUID) = names[id]
    fun snapshot() = names.toMap()
    fun restore(saved: Map<UUID, String>) = names.putAll(saved)

    fun find(server: MinecraftServer, name: String): UUID? {
        server.playerList.players.firstOrNull { it.orderAccount().equals(name, true) }?.let { return it.uuid }
        val matches = names.entries.filter { it.value.equals(name, true) }
        if (matches.isNotEmpty()) return matches.singleOrNull()?.key

        // Remnant may know accounts from before Coinage was installed. Only read the profile ID.
        val method = offlinePlayer ?: return null
        val player = runCatching { method.invoke(null, server, name) as? Player }.getOrNull() ?: return null
        return player.uuid.takeIf { names[it]?.equals(name, true) != false }
    }

    companion object {
        val codec: Codec<Map<UUID, String>> = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING)
        private val offlinePlayer by lazy {
            runCatching {
                Class.forName("net.bms.remnant.api.PlayerLedger")
                    .getMethod("getOfflinePlayer", MinecraftServer::class.java, String::class.java)
            }.getOrNull()
        }
    }
}
