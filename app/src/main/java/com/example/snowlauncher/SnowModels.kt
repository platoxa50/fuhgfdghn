package com.example.snowlauncher

import kotlin.math.max
import kotlin.math.min

data class Flake(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var r: Float
)

data class Snowball(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var held: Boolean = false
)

data class SprayParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float
)

data class Plow(
    var active: Boolean = false,
    var x: Float = -200f,
    var speed: Float = 420f,
    var width: Float = 170f,
    var height: Float = 88f
)

data class Penguin(
    var x: Float,
    var vx: Float,
    var facingRight: Boolean,
    var hopPhase: Float,
    var slideTimer: Float = 0f,
    var stunnedTimer: Float = 0f
)

class SnowField(
    val columns: Int,
    val maxDepth: Float
) {
    val heights = FloatArray(columns)

    fun addAt(worldX: Float, width: Float, amount: Float) {
        if (width <= 0f) return
        val idx = ((worldX / width) * columns).toInt().coerceIn(0, columns - 1)
        heights[idx] = min(maxDepth, heights[idx] + amount)
    }

    fun heightAt(worldX: Float, width: Float): Float {
        if (width <= 0f) return 0f
        val idx = ((worldX / width) * columns).toInt().coerceIn(0, columns - 1)
        return heights[idx]
    }

    fun takeAt(worldX: Float, width: Float, radiusPx: Float): Float {
        if (width <= 0f) return 0f
        val center = ((worldX / width) * columns).toInt().coerceIn(0, columns - 1)
        val span = max(1, ((radiusPx / width) * columns).toInt())
        var taken = 0f
        for (i in (center - span)..(center + span)) {
            if (i in 0 until columns) {
                val delta = min(heights[i], 26f)
                heights[i] -= delta
                taken += delta
            }
        }
        return taken
    }

    fun averageHeight(): Float {
        var sum = 0f
        for (h in heights) sum += h
        return sum / columns
    }

    fun clear() {
        heights.fill(0f)
    }

    fun relax(dt: Float) {
        val copy = heights.copyOf()
        val rate = min(1f, dt * 4.5f)
        for (i in 0 until columns) {
            val left = if (i > 0) copy[i - 1] else copy[i]
            val right = if (i < columns - 1) copy[i + 1] else copy[i]
            val target = (left + copy[i] * 2f + right) * 0.25f
            heights[i] += (target - copy[i]) * rate
        }
    }
}
