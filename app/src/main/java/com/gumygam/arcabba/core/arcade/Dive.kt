package com.gumygam.arcabba.core.arcade

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Reef Dive: an original diving game. Swim down, catch fish in bubbles, mind the air, bring the catch home. */
enum class FishKind { CALM, SKITTISH, FAST, JELLY, SHARK }

/**
 * A kind of sea creature. Depths are in metres, [size] is body length in metres, colours are ARGB.
 * [shape]: 0 oval, 1 tall disc, 2 long torpedo, 3 round, 4 jellyfish, 5 shark.
 */
data class Species(
    val id: String, val minDepth: Float, val maxDepth: Float, val size: Float, val speed: Float, val value: Int,
    val hp: Int, val kind: FishKind, val body: Long, val accent: Long, val shape: Int, val stripes: Int = 0, val glow: Boolean = false,
) {
    val catchable get() = kind != FishKind.JELLY && kind != FishKind.SHARK

    companion object {
        val ALL = listOf(
            Species("sardine", 0f, 38f, 0.7f, 2.4f, 3, 1, FishKind.SKITTISH, 0xFFB8C7D9, 0xFF6F8AA8, 2),
            Species("clownfish", 4f, 48f, 0.7f, 1.6f, 5, 1, FishKind.CALM, 0xFFFF851B, 0xFFFFFFFF, 0, stripes = 3),
            Species("bluetang", 10f, 58f, 0.85f, 2.0f, 6, 1, FishKind.CALM, 0xFF0074D9, 0xFFFFDC00, 0, stripes = 1),
            Species("butterfly", 15f, 64f, 0.8f, 1.8f, 7, 1, FishKind.CALM, 0xFFFFDC00, 0xFF111111, 1, stripes = 2),
            Species("puffer", 24f, 78f, 0.9f, 1.2f, 10, 2, FishKind.CALM, 0xFFE8C98A, 0xFF8A6A3A, 3),
            Species("parrotfish", 30f, 88f, 1.1f, 2.0f, 12, 2, FishKind.CALM, 0xFF2ECC40, 0xFFF012BE, 0, stripes = 1),
            Species("angelfish", 40f, 98f, 1.0f, 1.9f, 14, 2, FishKind.SKITTISH, 0xFF7FDBFF, 0xFFFF851B, 1, stripes = 3),
            Species("tuna", 50f, 112f, 1.6f, 4.2f, 20, 2, FishKind.FAST, 0xFF27408B, 0xFFC0CCE0, 2),
            Species("lionfish", 60f, 122f, 1.1f, 1.4f, 24, 3, FishKind.CALM, 0xFFB22222, 0xFFFFE4C4, 3, stripes = 4),
            Species("lanternfish", 84f, 150f, 0.8f, 2.3f, 28, 2, FishKind.SKITTISH, 0xFF223355, 0xFF7FFFD4, 0, glow = true),
            Species("swordfish", 72f, 142f, 2.0f, 4.8f, 45, 3, FishKind.FAST, 0xFF4169E1, 0xFFDDE6F5, 2),
            Species("anglerfish", 100f, 150f, 1.3f, 1.3f, 40, 3, FishKind.CALM, 0xFF3A2A3F, 0xFFFFF59D, 3, glow = true),
            Species("golden", 60f, 150f, 0.9f, 4.4f, 150, 2, FishKind.FAST, 0xFFFFD700, 0xFFFFF8C4, 0, glow = true),
            Species("jelly", 14f, 150f, 1.0f, 0.5f, 0, 2, FishKind.JELLY, 0xFFF012BE, 0xFFFFB3F0, 4, glow = true),
            Species("shark", 55f, 150f, 3.0f, 2.2f, 0, 3, FishKind.SHARK, 0xFF5B6770, 0xFFDDE3E8, 5),
        )
        val BOOK = ALL.filter { it.catchable && it.id != "golden" }
        fun get(id: String) = ALL.first { it.id == id }
    }
}

class Fish(val sp: Species, var x: Float, var y: Float, var dir: Int, val seed: Float) {
    var hp = sp.hp
    var vx = 0f
    var vy = 0f
    /** 0 swimming, 1 held in a bubble and floating to the diver, 2 gone. */
    var state = 0
    /** Seconds a stunned shark keeps away. */
    var scared = 0f
    var hitFlash = 0f
    var baseY = y
    var t = 0f
}

class Bubble(var x: Float, var y: Float, val vx: Float, val vy: Float, var life: Float)
class Pickup(val x: Float, val y: Float, val chest: Boolean, val pearls: Int) { var cooldown = 0f; var taken = false }

sealed interface DiveEvent {
    data class Shot(val x: Float, val y: Float) : DiveEvent
    data class Hit(val x: Float, val y: Float) : DiveEvent
    data class Caught(val species: String, val x: Float, val y: Float) : DiveEvent
    data class BagFull(val x: Float, val y: Float) : DiveEvent
    data class Hurt(val x: Float, val y: Float, val shark: Boolean) : DiveEvent
    data class Air(val x: Float, val y: Float) : DiveEvent
    data class Chest(val x: Float, val y: Float, val pearls: Int) : DiveEvent
    data object LowAir : DiveEvent
}

data class DiveResult(val fish: List<String>, val treasure: Int, val maxDepth: Int, val blackout: Boolean) {
    val fishPearls get() = fish.sumOf { Species.get(it).value }
    val pearls get() = fishPearls + treasure
    val golden get() = "golden" in fish
}

class DiveWorld(seed: Long, gear: ArcadeState = ArcadeState()) {
    val rnd = Random(seed)
    val airMax = DiveGear.airSeconds(gear)
    val speed = DiveGear.speed(gear)
    val cooldownTime = DiveGear.netCooldown(gear)
    val range = DiveGear.netRange(gear)
    val power = DiveGear.netPower(gear)
    val bagSize = DiveGear.bagSize(gear)
    val safeDepth = DiveGear.safeDepth(gear)

    var x = WIDTH / 2
    var y = 0.4f
    var vx = 0f
    var vy = 0f
    var facing = 1
    var air = airMax
    var time = 0f
    var maxDepth = 0f
    var cooldown = 0f
    var invuln = 0f
    var treasure = 0
    val bag = ArrayList<String>()
    val fish = ArrayList<Fish>()
    val bubbles = ArrayList<Bubble>()
    val pickups = ArrayList<Pickup>()
    val events = ArrayList<DiveEvent>()
    var result: DiveResult? = null
        private set
    private var spawnTimer = 0f
    private var warned = false
    val deep get() = y > safeDepth

    init {
        // Air vents down the reef and treasure chests on ledges, the same for a given seed.
        var d = 18f
        while (d < MAX_DEPTH - 4) { pickups += Pickup(2f + rnd.nextFloat() * (WIDTH - 4f), d, false, 0); d += 14f + rnd.nextFloat() * 8f }
        for (k in 0 until 7) {
            val depth = 26f + k * 19f + rnd.nextFloat() * 6f
            pickups += Pickup(if (k % 2 == 0) 1.6f else WIDTH - 1.6f, minOf(depth, MAX_DEPTH - 1.5f), true, 12 + (depth / 3).toInt())
        }
        repeat(16) { spawn(initial = true) }
    }

    private fun spawn(initial: Boolean) {
        val depth = (y + (if (initial) rnd.nextFloat() * 22f + 3f else rnd.nextFloat() * 26f - 10f)).coerceIn(2.5f, MAX_DEPTH - 1.5f)
        val pool = Species.ALL.filter { depth >= it.minDepth && depth <= it.maxDepth && it.id != "golden" }
        if (pool.isEmpty()) return
        val roll = rnd.nextFloat()
        val hazards = pool.filter { !it.catchable }
        val sp = when {
            depth > 60f && roll < 0.012f -> Species.get("golden")
            hazards.isNotEmpty() && roll < 0.2f -> hazards[rnd.nextInt(hazards.size)]
            else -> pool.filter { it.catchable }.let { if (it.isEmpty()) return else it[rnd.nextInt(it.size)] }
        }
        if (sp.kind == FishKind.SHARK && fish.count { it.sp.kind == FishKind.SHARK } >= 2) return
        val fromLeft = rnd.nextBoolean()
        val fx = if (initial || abs(depth - y) > 9f) 1f + rnd.nextFloat() * (WIDTH - 2f) else if (fromLeft) 0.5f else WIDTH - 0.5f
        if (abs(fx - x) < 3f && abs(depth - y) < 3f) return
        fish += Fish(sp, fx, depth, if (fromLeft) 1 else -1, rnd.nextFloat() * 6.28f)
    }

    /** Advance the world. [ix], [iy] is the stick (length up to 1); [fire] shoots a bubble when ready. */
    fun step(dt: Float, ix: Float, iy: Float, fire: Boolean) {
        if (result != null) return
        time += dt
        cooldown -= dt
        invuln -= dt

        // Diver: ease toward the stick, with water drag.
        val k = minOf(1f, dt * 5f)
        vx += (ix * speed - vx) * k
        vy += (iy * speed - vy) * k
        x = (x + vx * dt).coerceIn(0.8f, WIDTH - 0.8f)
        y = (y + vy * dt).coerceIn(0f, MAX_DEPTH - 0.8f)
        if (abs(ix) > 0.15f) facing = if (ix > 0) 1 else -1
        maxDepth = maxOf(maxDepth, y)

        if (y < 0.8f) air = minOf(airMax, air + dt * 25f) else air -= dt * (if (deep) 2.5f else 1f)
        if (air < 12f && !warned && y > 0.8f) { warned = true; events += DiveEvent.LowAir }
        if (air > 15f) warned = false

        if (fire && cooldown <= 0f && y > 0.5f) {
            cooldown = cooldownTime
            val target = fish.filter { it.state == 0 && it.sp.kind != FishKind.JELLY || it.state == 0 && dist(it) < 3f }
                .filter { dist(it) <= range }.minByOrNull { dist(it) }
            var dx = facing.toFloat(); var dy = 0f
            if (target != null) {
                // Lead the target a little so fast fish can be hit.
                val lead = dist(target) / BUBBLE_SPEED
                val tx = target.x + target.vx * lead - x; val ty = target.y + target.vy * lead - y
                val l = hypot(tx, ty).coerceAtLeast(0.01f)
                dx = tx / l; dy = ty / l
                facing = if (dx >= 0) 1 else -1
            }
            bubbles += Bubble(x + dx * 0.6f, y + dy * 0.6f, dx * BUBBLE_SPEED, dy * BUBBLE_SPEED, range / BUBBLE_SPEED)
            events += DiveEvent.Shot(x, y)
        }

        stepBubbles(dt)
        stepFish(dt)
        stepPickups(dt)

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnTimer = 0.25f
            fish.removeAll { it.state == 2 || abs(it.y - y) > 26f }
            if (fish.size < 24) spawn(initial = false)
        }

        if (air <= 0f) finish(blackout = true)
        else if (y < 0.5f && maxDepth > 4f && vy <= 0f) finish(blackout = false)
    }

    private fun dist(f: Fish) = hypot(f.x - x, f.y - y)

    private fun stepBubbles(dt: Float) {
        val it = bubbles.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.x += b.vx * dt; b.y += b.vy * dt; b.life -= dt
            var gone = b.life <= 0f || b.x < 0f || b.x > WIDTH || b.y < 0f
            if (!gone) for (f in fish) {
                if (f.state != 0) continue
                if (hypot(f.x - b.x, f.y - b.y) < f.sp.size * 0.55f + 0.25f) {
                    f.hp -= power
                    f.hitFlash = 0.18f
                    events += DiveEvent.Hit(f.x, f.y)
                    if (f.hp <= 0) when (f.sp.kind) {
                        FishKind.SHARK -> { f.hp = f.sp.hp; f.scared = 7f }
                        FishKind.JELLY -> f.state = 2
                        else -> f.state = 1
                    }
                    gone = true
                    break
                }
            }
            if (gone) it.remove()
        }
    }

    private fun stepFish(dt: Float) {
        for (f in fish) {
            f.t += dt
            f.hitFlash -= dt
            if (f.state == 1) { // in a bubble, drifting to the diver
                val d = dist(f).coerceAtLeast(0.01f)
                f.x += (x - f.x) / d * 7f * dt; f.y += (y - f.y) / d * 7f * dt
                if (d < 0.8f) {
                    if (bag.size < bagSize) { bag += f.sp.id; events += DiveEvent.Caught(f.sp.id, f.x, f.y) }
                    else events += DiveEvent.BagFull(f.x, f.y)
                    f.state = 2
                }
                continue
            }
            if (f.state != 0) continue
            val d = dist(f)
            val sp = f.sp
            when (sp.kind) {
                FishKind.JELLY -> {
                    f.vx = sin(f.t * 0.6f + f.seed) * 0.3f
                    f.vy = -cos(f.t * 1.7f + f.seed) * sp.speed
                }
                FishKind.SHARK -> {
                    f.scared -= dt
                    if (f.scared > 0f) { f.dir = if (f.x > x) 1 else -1; f.vx = f.dir * 4.5f; f.vy = (f.baseY - f.y) * 0.5f }
                    else if (d < 9f && y > 3f && invuln <= 0f) {
                        f.vx += ((x - f.x) / d * 4.3f - f.vx) * minOf(1f, dt * 2.5f)
                        f.vy += ((y - f.y) / d * 4.3f - f.vy) * minOf(1f, dt * 2.5f)
                        f.dir = if (f.vx >= 0) 1 else -1
                    } else { f.vx = f.dir * sp.speed; f.vy = (f.baseY - f.y) * 0.4f + sin(f.t + f.seed) * 0.3f }
                }
                else -> {
                    var s = sp.speed
                    if (sp.kind == FishKind.SKITTISH && d < 4.5f) { s *= 1.9f; f.dir = if (f.x > x) 1 else -1 }
                    if (sp.kind == FishKind.FAST && sin(f.t * 0.9f + f.seed) > 0.8f) s *= 1.5f
                    f.vx = f.dir * s
                    f.vy = sin(f.t * 1.3f + f.seed) * 0.5f + (f.baseY - f.y) * 0.3f
                }
            }
            f.x += f.vx * dt; f.y += f.vy * dt
            if (f.x < 0.6f) { f.x = 0.6f; f.dir = 1 } else if (f.x > WIDTH - 0.6f) { f.x = WIDTH - 0.6f; f.dir = -1 }
            f.y = f.y.coerceIn(1.5f, MAX_DEPTH - 0.6f)

            if (!sp.catchable && invuln <= 0f && d < sp.size * 0.4f + 0.55f && y > 1f) {
                val shark = sp.kind == FishKind.SHARK
                air -= if (shark) 10f else 6f
                invuln = 1.6f
                val l = d.coerceAtLeast(0.01f)
                vx = (x - f.x) / l * 7f; vy = (y - f.y) / l * 7f
                if (shark) { f.scared = 4f; if (bag.isNotEmpty()) bag.removeAt(bag.size - 1) }
                events += DiveEvent.Hurt(x, y, shark)
            }
        }
    }

    private fun stepPickups(dt: Float) {
        for (p in pickups) {
            p.cooldown -= dt
            if (p.taken || p.cooldown > 0f || hypot(p.x - x, p.y - y) > 1.1f) continue
            if (p.chest) { p.taken = true; treasure += p.pearls; events += DiveEvent.Chest(p.x, p.y, p.pearls) }
            else if (air < airMax - 1f) { air = minOf(airMax, air + 9f); p.cooldown = 18f; events += DiveEvent.Air(p.x, p.y) }
        }
    }

    private fun finish(blackout: Boolean) {
        // Blacking out costs half the bag (rounded in the diver's favour) and the treasure stays below.
        val kept = if (blackout) bag.take((bag.size + 1) / 2) else bag.toList()
        result = DiveResult(kept, if (blackout) treasure / 2 else treasure, maxDepth.toInt(), blackout)
    }

    companion object {
        const val WIDTH = 20f
        const val MAX_DEPTH = 150f
        const val BUBBLE_SPEED = 12f
        const val STEP = 1f / 60f
    }
}
