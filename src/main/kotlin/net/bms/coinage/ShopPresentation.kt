package net.bms.coinage

import java.util.UUID

internal enum class DisplayMode { STILL, TURN, FLOAT }

internal data class ShopPresentation(
    val mode: DisplayMode = DisplayMode.STILL,
    val count: Int = 3,
    val hideEmpty: Boolean = false,
    val featured: Int = 0,
    val position: Int = 0,
    val turns: Int = 0,
    val style: Int = 0
) {
    val design get() = ShopDesign.of(style)

    fun packed() = mode.ordinal or (count shl 2) or (if (hideEmpty) 16 else 0) or
        (position shl 5) or (turns shl 7) or (style shl 10)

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
        ShopAction.DESIGN -> copy(style = design.next().first)
        ShopAction.FINISH -> copy(style = design.nextFinish(style))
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
            ((bits shr 5) and 3).coerceAtMost(2), (bits shr 7) and 7, ShopDesign.canonical(bits ushr 10)
        )
    }
}

internal enum class ShopAction {
    MOTION, COUNT, EMPTY, FEATURE, PREVIOUS, NEXT, ROLE, INVITE, REMOVE, SIGN, DECLINE, LEAVE, FEATURE_SECOND, FEATURE_THIRD, COPY, POSITION, ROTATE, DESIGN, FINISH, WAGE, COMMISSION, MARKET_ON, MARKET_OFF
}

internal enum class ShopRole { CLERK, STOCKKEEPER, MANAGER }

internal data class PayTerms(val wage: Int = 0, val percent: Int = 0) {
    fun nextWage() = copy(wage = wages[(wages.indexOf(wage) + 1) % wages.size])
    fun nextPercent() = copy(percent = rates[(rates.indexOf(percent) + 1) % rates.size])
    fun commission(total: Long) = total / 100 * percent + total % 100 * percent / 100

    companion object {
        val wages = listOf(0, 5, 10, 25, 50, 100, 250, 500)
        val rates = listOf(0, 1, 2, 5, 10, 15, 20)
    }
}

internal data class ShopContract(
    val name: String, val role: ShopRole, val signed: Boolean,
    val pay: PayTerms, val lastPaid: Long = -1
)

internal class ShopStaff {
    private val entries = linkedMapOf<UUID, ShopContract>()

    operator fun get(id: UUID) = entries[id]
    fun role(id: UUID) = entries[id]?.takeIf { it.signed }?.role
    fun roster() = entries.mapValues { it.value.name }

    fun invite(id: UUID, name: String, role: ShopRole, pay: PayTerms = PayTerms()): Boolean {
        if (entries.size >= 24 || id in entries || !validName.matches(name)) return false
        if (pay.wage !in PayTerms.wages || pay.percent !in PayTerms.rates) return false
        if (entries.values.sumOf { it.pay.percent } + pay.percent > 100) return false
        entries[id] = ShopContract(name, role, false, pay)
        return true
    }

    fun remove(id: UUID) = entries.remove(id) != null

    fun sign(id: UUID): Boolean {
        val contract = entries[id] ?: return false
        if (contract.signed) return false
        entries[id] = contract.copy(signed = true)
        return true
    }

    // Settle from shop funds only. A trade never pays its own customer or generates coins.
    fun settle(day: Long, total: Long, funds: Long, customer: UUID, credit: (UUID, Long) -> Boolean): Long {
        if (funds <= 0 || entries.isEmpty() || entries[customer]?.signed == true) return 0
        var remaining = funds
        for (entry in entries.entries) {
            val job = entry.value
            if (!job.signed) continue
            val wage = if (day > job.lastPaid) job.pay.wage else 0
            val commission = job.pay.commission(total)
            if (commission > remaining || wage > remaining - commission) continue
            val amount = commission + wage
            if (amount == 0L || !credit(entry.key, amount)) continue
            remaining -= amount
            if (wage > 0) entry.setValue(job.copy(lastPaid = day))
        }
        return funds - remaining
    }

    fun save() = entries.entries.joinToString(";") { (id, job) ->
        "$id,${job.name},${job.role},${job.signed},${job.pay.wage},${job.pay.percent},${job.lastPaid}"
    }

    fun load(value: String) {
        entries.clear()
        for (record in value.split(';', limit = 25).take(24)) {
            val fields = record.split(',')
            if (fields.size != 4 && fields.size != 7) continue
            val id = runCatching { UUID.fromString(fields[0]) }.getOrNull() ?: continue
            val role = ShopRole.entries.find { it.name == fields[2] } ?: continue
            val pay = if (fields.size == 4) PayTerms() else
                PayTerms(fields[4].toIntOrNull() ?: continue, fields[5].toIntOrNull() ?: continue)
            if (invite(id, fields[1], role, pay) && fields[3] == "true") {
                sign(id)
                entries[id] = entries.getValue(id).copy(lastPaid = fields.getOrNull(6)?.toLongOrNull() ?: -1)
            }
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
    val choices: Int,
    val pay: PayTerms,
    val payroll: Boolean,
    val operator: Boolean = false,
    val approved: Boolean = false,
    val enabled: Boolean = false,
    val resetMinutes: Long = 0
)
