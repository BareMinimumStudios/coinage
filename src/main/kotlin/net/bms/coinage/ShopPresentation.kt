package net.bms.coinage

import java.util.UUID

internal enum class DisplayMode { STILL, TURN, FLOAT }

internal data class ShopPresentation(
    val mode: DisplayMode = DisplayMode.STILL,
    val count: Int = 3,
    val hideEmpty: Boolean = false,
    val featured: Int = 0,
    val position: Int = 0,
    val turns: Int = 0
) {
    fun packed() = mode.ordinal or (count shl 2) or (if (hideEmpty) 16 else 0) or
        (position shl 5) or (turns shl 7)

    fun place(index: Int, visible: Int): Int {
        if (featured == 0 || visible < 2) return index
        val target = if (visible == 2) {
            if (position == 2) 1 else 0
        } else position
        return when (index) {
            0 -> target
            target -> 0
            else -> index
        }
    }

    fun change(action: ShopAction, offer: Int) = when (action) {
        ShopAction.POSITION -> copy(position = (position + 1) % 3)
        ShopAction.ROTATE -> copy(turns = (turns + 1) % 8)
        ShopAction.MOTION -> copy(mode = DisplayMode.entries[(mode.ordinal + 1) % DisplayMode.entries.size])
        ShopAction.COUNT -> copy(count = count % 3 + 1)
        ShopAction.EMPTY -> copy(hideEmpty = !hideEmpty)
        ShopAction.FEATURE, ShopAction.FEATURE_SECOND, ShopAction.FEATURE_THIRD -> copy(featured = if (featured == offer) 0 else offer)
        else -> this
    }

    companion object {
        fun unpack(bits: Int, featured: Int) = ShopPresentation(
            DisplayMode.entries.getOrNull(bits and 3) ?: DisplayMode.STILL,
            ((bits shr 2) and 3).takeIf { it > 0 } ?: 3,
            bits and 16 != 0, featured.coerceAtLeast(0),
            ((bits shr 5) and 3).coerceAtMost(2), (bits shr 7) and 7
        )
    }
}

internal enum class ShopAction {
    MOTION, COUNT, EMPTY, FEATURE, PREVIOUS, NEXT, ROLE, INVITE, REMOVE, SIGN, DECLINE, LEAVE, FEATURE_SECOND, FEATURE_THIRD, COPY, POSITION, ROTATE
}

internal enum class ShopRole { CLERK, STOCKKEEPER, MANAGER }

internal data class ShopContract(val name: String, val role: ShopRole, val signed: Boolean)

internal class ShopStaff {
    private val entries = linkedMapOf<UUID, ShopContract>()

    operator fun get(id: UUID) = entries[id]
    fun role(id: UUID) = entries[id]?.takeIf { it.signed }?.role
    fun roster() = entries.mapValues { it.value.name }

    fun invite(id: UUID, name: String, role: ShopRole): Boolean {
        if (entries.size >= 24 || id in entries || !validName.matches(name)) return false
        entries[id] = ShopContract(name, role, false)
        return true
    }

    fun remove(id: UUID) = entries.remove(id) != null

    fun sign(id: UUID): Boolean {
        val contract = entries[id] ?: return false
        if (contract.signed) return false
        entries[id] = contract.copy(signed = true)
        return true
    }

    fun save() = entries.entries.joinToString(";") { (id, job) ->
        "$id,${job.name},${job.role},${job.signed}"
    }

    fun load(value: String) {
        entries.clear()
        for (record in value.split(';', limit = 25).take(24)) {
            val fields = record.split(',')
            if (fields.size != 4) continue
            val id = runCatching { UUID.fromString(fields[0]) }.getOrNull() ?: continue
            val role = ShopRole.entries.find { it.name == fields[2] } ?: continue
            if (invite(id, fields[1], role) && fields[3] == "true") sign(id)
        }
    }

    private companion object {
        val validName = Regex("[a-zA-Z0-9_]{1,16}")
    }
}

internal data class ShopPanel(
    val presentation: ShopPresentation,
    val owner: Boolean,
    val role: ShopRole?,
    val pending: Boolean,
    val name: String,
    val job: ShopRole,
    val status: Int,
    val position: Long,
    val choices: Int
)
