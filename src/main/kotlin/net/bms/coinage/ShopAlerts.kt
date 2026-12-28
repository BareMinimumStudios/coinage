package net.bms.coinage

import java.util.WeakHashMap
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer

internal enum class ShopAlert { NONE, LOW, EMPTY, FULL }

// One session per viewer. Never put private register status in a chunk's public update tag.
internal class ShopAlerts {
    private val sent = WeakHashMap<ShopEntity, ShopAlert>()

    fun update(player: ServerPlayer) {
        val level = player.level() as? ServerLevel ?: return
        val center = player.blockPosition()
        val chunks = level.chunkSource
        sent.keys.removeIf { shop ->
            when {
                shop.isRemoved || shop.level !== level -> true
                shop.blockPos.closerThan(center, RANGE.toDouble()) -> false
                else -> {
                    if (sent[shop] != ShopAlert.NONE) send(player, shop, ShopAlert.NONE)
                    true
                }
            }
        }
        for (x in ((center.x - RANGE) shr 4)..((center.x + RANGE) shr 4)) {
            for (z in ((center.z - RANGE) shr 4)..((center.z + RANGE) shr 4)) {
                val chunk = chunks.getChunkNow(x, z) ?: continue
                for (shop in chunk.blockEntities.values) {
                    if (shop !is ShopEntity || shop.isRemoved || !shop.blockPos.closerThan(center, RANGE.toDouble())) continue
                    // A placement and its chunk update may still be in flight on the first scan.
                    if (sent.putIfAbsent(shop, ShopAlert.NONE) == null) continue
                    val status = shop.alertFor(player)
                    if (status == sent[shop]) continue
                    sent[shop] = status
                    send(player, shop, status)
                }
            }
        }
    }

    private fun send(player: ServerPlayer, shop: ShopEntity, status: ShopAlert) {
        player.connection.send(ClientboundBlockEntityDataPacket.create(shop) { _, _ ->
            CompoundTag().apply { putInt("coinage_alert", status.ordinal) }
        })
    }

    companion object {
        const val RANGE = 12
    }
}
