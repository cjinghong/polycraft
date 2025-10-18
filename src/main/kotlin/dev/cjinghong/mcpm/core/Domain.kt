package dev.cjinghong.mcpm.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.Contextual
import java.util.*

enum class Side { YES, NO; companion object { fun from(s: String) = values().first { it.name.equals(s, true) } } }

@Serializable
data class Market(
    val id: String,
    val question: String,
    var open: Boolean = true,
    var resolved: Side? = null,
    // LMSR state: share quantities held by the market-maker (can be negative when users hold net shares)
    var qYes: Int = 0,
    var qNo: Int = 0,
    val b: Double = 30.0,
)
{
    fun pYes(): Double {
        val ey = kotlin.math.exp(qYes / b)
        val en = kotlin.math.exp(qNo / b)
        return ey / (ey + en)
    }
}

@Serializable
data class Position(
    val marketId: String,
    @Serializable(with = UUIDSerializer::class)
    val owner: UUID,
    var yes: Int = 0,
    var no: Int = 0,
)

@Serializable
data class Ledger(
    val emeralds: MutableMap<String, Int> = mutableMapOf(), // uuid -> balance (virtual)
)

@Serializable
data class Db(
    val markets: MutableMap<String, Market> = mutableMapOf(),
    val positions: MutableMap<String, Position> = mutableMapOf(), // key = marketId|uuid
    val ledger: Ledger = Ledger(),
)

fun key(marketId: String, uuid: UUID) = "$marketId|$uuid"
