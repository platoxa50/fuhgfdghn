package com.example.snowlauncher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class SnowEngine {
    private var width = 1080f
    private var height = 2400f
    private var field = SnowField(columns = 72, maxDepth = 460f)

    private val flakes = ArrayList<Flake>(400)
    private val spray = ArrayList<SprayParticle>(300)
    private val penguins = ArrayList<Penguin>()
    private var activeSnowball: Snowball? = null
    private val flyingSnowballs = ArrayList<Snowball>()
    private val plow = Plow()

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var spawnAccumulator = 0f

    private var density = 1.0f
    private var wind = 0.25f
    private var thresholdPx = 190f
    private var targetPenguins = 2

    private val skyPaint = Paint().apply {
        color = Color.argb(60, 15, 28, 48)
    }
    private val flakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
    }
    private val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(242, 248, 255)
    }
    private val plowBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(235, 110, 35)
    }
    private val plowBladePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(55, 65, 78)
    }
    private val penguinBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(28, 32, 40)
    }
    private val penguinBellyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
    }
    private val penguinBeakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 165, 35)
    }
    private val snowPath = Path()

    fun resize(w: Int, h: Int) {
        width = max(1f, w.toFloat())
        height = max(1f, h.toFloat())
        val cols = (width / 16f).toInt().coerceIn(36, 120)
        val old = field.heights
        field = SnowField(columns = cols, maxDepth = height * 0.28f)
        for (i in 0 until cols) {
            val srcIdx = ((i.toFloat() / cols) * old.size).toInt().coerceIn(0, max(0, old.size - 1))
            if (old.isNotEmpty()) field.heights[i] = old[srcIdx]
        }
        syncPenguins(targetPenguins)
    }

    fun applyConfig(density: Float, wind: Float, thresholdPx: Float, penguinsCount: Int) {
        this.density = density.coerceIn(0.2f, 3.0f)
        this.wind = wind.coerceIn(-1.5f, 1.5f)
        this.thresholdPx = thresholdPx.coerceIn(60f, height * 0.25f)
        if (penguinsCount != targetPenguins) {
            targetPenguins = penguinsCount.coerceIn(0, 10)
            syncPenguins(targetPenguins)
        }
    }

    fun resetSnow() {
        field.clear()
        flyingSnowballs.clear()
        activeSnowball = null
        plow.active = false
    }

    private fun syncPenguins(count: Int) {
        while (penguins.size < count) {
            val dir = Random.nextBoolean()
            penguins.add(
                Penguin(
                    x = Random.nextFloat() * width,
                    vx = if (dir) 55f else -55f,
                    facingRight = dir,
                    hopPhase = Random.nextFloat() * 6.28f
                )
            )
        }
        while (penguins.size > count) {
            penguins.removeAt(penguins.lastIndex)
        }
    }

    fun onTouchDown(x: Float, y: Float) {
        lastTouchX = x
        lastTouchY = y
        val surfaceY = height - field.heightAt(x, width)
        if (y >= surfaceY - 120f && field.heightAt(x, width) > 12f) {
            val taken = field.takeAt(x, width, 54f)
            val radius = (22f + min(26f, taken * 0.4f))
            activeSnowball = Snowball(
                x = x,
                y = min(y, surfaceY - radius),
                vx = 0f,
                vy = 0f,
                radius = radius,
                held = true
            )
        }
    }

    fun onTouchMove(x: Float, y: Float) {
        val sb = activeSnowball ?: return
        sb.vx = (x - lastTouchX) * 28f
        sb.vy = (y - lastTouchY) * 28f
        sb.x = x
        sb.y = y
        lastTouchX = x
        lastTouchY = y
    }

    fun onTouchUp(x: Float, y: Float) {
        val sb = activeSnowball ?: return
        sb.held = false
        sb.vx = ((x - lastTouchX) * 24f).coerceIn(-2200f, 2200f)
        sb.vy = (((y - lastTouchY) * 24f) - 260f).coerceIn(-2400f, 1800f)
        flyingSnowballs.add(sb)
        activeSnowball = null
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        spawnAccumulator += dt * 55f * density
        while (spawnAccumulator >= 1f && flakes.size < 450) {
            spawnAccumulator -= 1f
            flakes.add(
                Flake(
                    x = Random.nextFloat() * width,
                    y = -12f,
                    vx = wind * 95f + Random.nextFloat() * 40f - 20f,
                    vy = 95f + Random.nextFloat() * 110f,
                    r = 2.2f + Random.nextFloat() * 4.2f
                )
            )
        }

        val it = flakes.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.x += (f.vx + sin(f.y * 0.015f + f.r) * 18f) * dt
            f.y += f.vy * dt
            if (f.x < 0f) f.x += width
            if (f.x >= width) f.x -= width

            val surfaceY = height - field.heightAt(f.x, width)
            if (f.y >= surfaceY) {
                field.addAt(f.x, width, f.r * 1.15f)
                it.remove()
            }
        }

        field.relax(dt)

        val sbIter = flyingSnowballs.iterator()
        while (sbIter.hasNext()) {
            val sb = sbIter.next()
            sb.vy += 1650f * dt
            sb.x += sb.vx * dt
            sb.y += sb.vy * dt

            for (p in penguins) {
                val pY = height - field.heightAt(p.x, width) - 24f
                if (abs(sb.x - p.x) < 38f && abs(sb.y - pY) < 38f) {
                    p.stunnedTimer = 1.4f
                    p.vx = if (sb.vx >= 0f) 140f else -140f
                }
            }

            val surfaceY = height - field.heightAt(sb.x, width)
            if (sb.y + sb.radius >= surfaceY) {
                field.addAt(sb.x, width, sb.radius * 1.5f)
                spawnSpray(sb.x, surfaceY, 14)
                sbIter.remove()
            }
        }

        if (!plow.active && field.averageHeight() >= thresholdPx) {
            plow.active = true
            plow.x = -plow.width
            plow.speed = max(360f, width * 0.38f)
        }

        if (plow.active) {
            plow.x += plow.speed * dt
            val bladeX = plow.x + plow.width * 0.85f
            val cleared = field.takeAt(bladeX, width, plow.width * 0.55f)
            if (cleared > 0.5f) {
                spawnSpray(bladeX, height - field.heightAt(bladeX, width) - 20f, 3)
            }
            if (plow.x - plow.width > width) {
                plow.active = false
            }
        }

        val spIter = spray.iterator()
        while (spIter.hasNext()) {
            val s = spIter.next()
            s.vy += 1200f * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.life -= dt * 2.1f
            if (s.life <= 0f) spIter.remove()
        }

        for (p in penguins) {
            if (p.stunnedTimer > 0f) {
                p.stunnedTimer = max(0f, p.stunnedTimer - dt)
                continue
            }
            p.hopPhase += dt * 7f
            if (Random.nextFloat() < dt * 0.25f) {
                p.slideTimer = 1.2f
            }
            val speedMult = if (p.slideTimer > 0f) {
                p.slideTimer = max(0f, p.slideTimer - dt)
                2.2f
            } else 1f
            p.x += p.vx * speedMult * dt
            if (p.x < 36f) {
                p.x = 36f
                p.vx = abs(p.vx)
                p.facingRight = true
            } else if (p.x > width - 36f) {
                p.x = width - 36f
                p.vx = -abs(p.vx)
                p.facingRight = false
            }
        }
    }

    private fun spawnSpray(x: Float, y: Float, count: Int) {
        repeat(count) {
            spray.add(
                SprayParticle(
                    x = x,
                    y = y,
                    vx = Random.nextFloat() * 440f - 220f,
                    vy = -Random.nextFloat() * 520f - 120f,
                    life = 1f
                )
            )
        }
    }

    fun draw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width, height, skyPaint)

        for (f in flakes) {
            canvas.drawCircle(f.x, f.y, f.r, flakePaint)
        }

        snowPath.reset()
        snowPath.moveTo(0f, height)
        val step = width / max(1, field.columns - 1)
        for (i in 0 until field.columns) {
            val x = i * step
            val y = height - field.heights[i]
            snowPath.lineTo(x, y)
        }
        snowPath.lineTo(width, height)
        snowPath.close()
        canvas.drawPath(snowPath, snowPaint)

        for (p in penguins) {
            val baseY = height - field.heightAt(p.x, width)
            val hop = if (p.slideTimer > 0f) 0f else abs(sin(p.hopPhase)) * 8f
            val y = baseY - hop
            val dir = if (p.facingRight) 1f else -1f

            canvas.save()
            canvas.translate(p.x, y)
            canvas.scale(dir, 1f)
            canvas.drawOval(RectF(-20f, -54f, 20f, 0f), penguinBodyPaint)
            canvas.drawOval(RectF(-10f, -42f, 18f, -4f), penguinBellyPaint)
            canvas.drawCircle(6f, -58f, 12f, penguinBodyPaint)
            val beak = Path().apply {
                moveTo(16f, -61f)
                lineTo(28f, -57f)
                lineTo(16f, -53f)
                close()
            }
            canvas.drawPath(beak, penguinBeakPaint)
            canvas.restore()
        }

        if (plow.active) {
            val top = height - plow.height
            canvas.drawRoundRect(
                RectF(plow.x, top, plow.x + plow.width * 0.8f, height),
                18f, 18f, plowBodyPaint
            )
            val blade = Path().apply {
                moveTo(plow.x + plow.width * 0.75f, height - 10f)
                lineTo(plow.x + plow.width * 1.18f, height - 6f)
                lineTo(plow.x + plow.width * 1.05f, height - plow.height * 0.55f)
                close()
            }
            canvas.drawPath(blade, plowBladePaint)
        }

        for (s in spray) {
            flakePaint.alpha = (s.life * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x, s.y, 4.5f * s.life + 1.5f, flakePaint)
        }
        flakePaint.alpha = 255

        for (sb in flyingSnowballs) {
            canvas.drawCircle(sb.x, sb.y, sb.radius, snowPaint)
        }
        activeSnowball?.let {
            canvas.drawCircle(it.x, it.y, it.radius, snowPaint)
        }
    }
}
