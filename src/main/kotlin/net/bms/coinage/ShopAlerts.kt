package net.bms.coinage

import java.lang.ref.WeakReference
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer

internal enum class ShopAlert { NONE, LOW, EMPTY, FULL }

// One session per viewer. Never put private register status in a chunk's public update tag.
internal class ShopAlerts {
    private class Tracked(shop: ShopEntity) : WeakReference<ShopEntity>(shop) {
        var alert = ShopAlert.NONE
    }

    private val sent = HashMap<BlockPos, Tracked>()

    fun update(player: ServerPlayer) {
        val level = player.level() as? ServerLevel ?: return
        val center = player.blockPosition()
        val chunks = level.chunkSource
        sent.entries.removeIf { (pos, tracked) ->
            val shop = tracked.get()
            val last = tracked.alert
            when {
                shop == null || shop.isRemoved -> {
                    // Same-tick replacements can reuse the old client block entity and its warning.
                    if (last != ShopAlert.NONE) {
                        val replacement = chunks.getChunkNow(pos.x shr 4, pos.z shr 4)?.blockEntities?.get(pos)
                        if (replacement is ShopEntity) send(player, replacement, ShopAlert.NONE)
                    }
                    true
                }
                shop.level !== level -> true
                shop.blockPos.closerThan(center, RANGE.toDouble()) -> false
                last == ShopAlert.NONE -> true
                // The renderer hides icons at RANGE. Keep an unchanged warning across short
                // trips out of view, but clear it if the stock or viewer permission changes.
                shop.blockPos.closerThan(center, RETAIN_RANGE.toDouble()) && shop.alertFor(player) == last -> false
                else -> {
                    send(player, shop, ShopAlert.NONE)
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
                    val tracked = sent[shop.blockPos]
                    if (tracked == null) {
                        sent[shop.blockPos] = Tracked(shop)
                        continue
                    }
                    val status = shop.alertFor(player)
                    if (status == tracked.alert) continue
                    tracked.alert = status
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
        private const val RETAIN_RANGE = RANGE + 8
    }
}
