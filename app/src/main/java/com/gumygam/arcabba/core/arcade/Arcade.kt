package com.gumygam.arcabba.core.arcade

import com.gumygam.arcabba.core.Progress
import kotlinx.serialization.Serializable

/** Everything the Arcade games and the Collection remember. Absent in older progress files, which still import. */
@Serializable
data class ArcadeState(
    // Reef Dive
    val pearls: Int = 0,
    /** Gear id -> level 0..[DiveGear.MAX]. */
    val gear: Map<String, Int> = emptyMap(),
    /** Species id -> how many were ever caught. */
    val fishBook: Map<String, Int> = emptyMap(),
    val diveBestDepth: Int = 0,
    val dives: Int = 0,
    // Beat Hop
    /** Level index -> best progress in percent (100 = cleared). */
    val runnerBest: Map<Int, Int> = emptyMap(),
    /** Level index -> bit mask of collected gems. */
    val runnerGems: Map<Int, Int> = emptyMap(),
    val runnerDeaths: Int = 0,
    // Backgammon
    /** "easy" | "medium" | "hard" | "friend" -> games won by the bottom player. */
    val bgWins: Map<String, Int> = emptyMap(),
    val bgGames: Int = 0,
    val bgGammons: Int = 0,
    // Collection
    val owned: Set<String> = emptySet(),
    /** Slot -> equipped cosmetic id. */
    val equipped: Map<String, String> = emptyMap(),
    // Daily gift track
    val giftDay: Long? = null,
    val giftCount: Int = 0,
) {
    val fishTotal get() = fishBook.values.sum()
    val runnerCleared get() = runnerBest.values.count { it >= 100 }
    val gemsTotal get() = runnerGems.values.sumOf { Integer.bitCount(it) }
    val bgWinsVsComputer get() = bgWins.filterKeys { it != "friend" }.values.sum()
    fun gearLevel(id: String) = (gear[id] ?: 0).coerceIn(0, DiveGear.MAX)
}

/** A skin. Free ones are owned from the start; others are bought with coins or come with an achievement. */
data class Cosmetic(val id: String, val slot: String, val price: Int = 0, val achievement: String? = null)

object Cosmetics {
    const val HERO = "hero"
    const val SUIT = "suit"
    const val BOARD = "board"
    const val DICE = "dice"
    val SLOTS = listOf(HERO, SUIT, BOARD, DICE)

    val ALL = listOf(
        Cosmetic("hero_sky", HERO), Cosmetic("hero_sun", HERO, 150), Cosmetic("hero_mint", HERO, 150),
        Cosmetic("hero_berry", HERO, 300), Cosmetic("hero_ember", HERO, 300), Cosmetic("hero_glitch", HERO, achievement = "persistent"),
        Cosmetic("suit_orange", SUIT), Cosmetic("suit_teal", SUIT, 200), Cosmetic("suit_pink", SUIT, 200),
        Cosmetic("suit_violet", SUIT, 350), Cosmetic("suit_gold", SUIT, achievement = "golden_fish"),
        Cosmetic("board_classic", BOARD), Cosmetic("board_ocean", BOARD, 250), Cosmetic("board_neon", BOARD, 250),
        Cosmetic("board_royal", BOARD, achievement = "bg_hard"),
        Cosmetic("dice_ivory", DICE), Cosmetic("dice_ruby", DICE, 120), Cosmetic("dice_onyx", DICE, 120),
        Cosmetic("dice_gold", DICE, achievement = "boxcars"),
    )
    private val byId = ALL.associateBy { it.id }
    fun get(id: String) = byId[id]
    fun inSlot(slot: String) = ALL.filter { it.slot == slot }
    fun default(slot: String) = ALL.first { it.slot == slot && it.price == 0 && it.achievement == null }.id

    fun owned(p: Progress, c: Cosmetic): Boolean =
        (c.price == 0 && c.achievement == null) || c.id in p.arcade.owned || (c.achievement != null && c.achievement in p.rewards.achievements)

    fun equipped(p: Progress, slot: String): String {
        val id = p.arcade.equipped[slot]
        val c = id?.let { byId[it] }
        return if (c != null && c.slot == slot && owned(p, c)) c.id else default(slot)
    }
}

object DiveGear {
    const val MAX = 4
    val IDS = listOf("tank", "fins", "net", "bag", "suit")
    private val COST = listOf(40, 90, 180, 320)
    /** Pearls for the next level, or null at the top level. */
    fun cost(level: Int): Int? = COST.getOrNull(level)

    fun airSeconds(a: ArcadeState) = 50f + 15f * a.gearLevel("tank")
    fun speed(a: ArcadeState) = 3.4f + 0.45f * a.gearLevel("fins")
    fun netCooldown(a: ArcadeState) = 0.62f - 0.08f * a.gearLevel("net")
    fun netRange(a: ArcadeState) = 6f + 0.8f * a.gearLevel("net")
    fun netPower(a: ArcadeState) = 1 + a.gearLevel("net") / 2
    fun bagSize(a: ArcadeState) = 4 + 2 * a.gearLevel("bag")
    fun safeDepth(a: ArcadeState) = 40f + 28f * a.gearLevel("suit")
}

/** Rules for buying, equipping, upgrading and the daily gift. All pure; coins and pearls never go negative. */
object Arcade {
    /** Coins for gift 1..7; the 7th also comes with a chest. The track then starts again. */
    val GIFTS = listOf(10, 15, 20, 30, 40, 60, 100)

    fun buy(p: Progress, id: String): Progress? {
        val c = Cosmetics.get(id) ?: return null
        if (Cosmetics.owned(p, c) || c.achievement != null || p.rewards.coins < c.price) return null
        return p.copy(
            rewards = p.rewards.copy(coins = p.rewards.coins - c.price),
            arcade = p.arcade.copy(owned = p.arcade.owned + id, equipped = p.arcade.equipped + (c.slot to id)),
        )
    }

    fun equip(p: Progress, id: String): Progress? {
        val c = Cosmetics.get(id) ?: return null
        if (!Cosmetics.owned(p, c)) return null
        return p.copy(arcade = p.arcade.copy(equipped = p.arcade.equipped + (c.slot to id)))
    }

    fun upgrade(p: Progress, gear: String): Progress? {
        if (gear !in DiveGear.IDS) return null
        val lvl = p.arcade.gearLevel(gear)
        val cost = DiveGear.cost(lvl) ?: return null
        if (p.arcade.pearls < cost) return null
        return p.copy(arcade = p.arcade.copy(pearls = p.arcade.pearls - cost, gear = p.arcade.gear + (gear to lvl + 1)))
    }

    fun giftReady(a: ArcadeState, day: Long) = a.giftDay != day
    /** Index 0..6 of the gift that is next (or was taken today). */
    fun giftIndex(a: ArcadeState, day: Long) = (if (giftReady(a, day)) a.giftCount else a.giftCount - 1).coerceAtLeast(0) % GIFTS.size

    fun validate(a: ArcadeState) {
        require(a.pearls in 0..100_000_000 && a.dives in 0..10_000_000 && a.diveBestDepth in 0..1000) { "invalid dive data" }
        require(a.gear.all { (k, v) -> k in DiveGear.IDS && v in 0..DiveGear.MAX }) { "invalid gear" }
        val species = Species.ALL.map { it.id }.toSet()
        require(a.fishBook.all { (k, v) -> k in species && v in 1..10_000_000 }) { "invalid fish book" }
        require(a.runnerBest.all { (k, v) -> k in 0 until RunnerLevels.COUNT && v in 0..100 }) { "invalid runner record" }
        require(a.runnerGems.all { (k, v) -> k in 0 until RunnerLevels.COUNT && v in 0..7 }) { "invalid runner gems" }
        require(a.runnerDeaths in 0..100_000_000 && a.bgGames in 0..10_000_000 && a.bgGammons in 0..10_000_000) { "invalid counters" }
        require(a.bgWins.all { (k, v) -> k in setOf("easy", "medium", "hard", "friend") && v in 0..10_000_000 }) { "invalid backgammon wins" }
        require(a.owned.all { Cosmetics.get(it) != null } && a.equipped.all { (k, v) -> k in Cosmetics.SLOTS && Cosmetics.get(v)?.slot == k }) { "invalid collection" }
        require(a.giftCount in 0..10_000_000) { "invalid gift count" }
    }
}
