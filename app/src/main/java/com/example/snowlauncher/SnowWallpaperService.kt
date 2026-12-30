package com.example.snowlauncher

import android.content.SharedPreferences
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder

class SnowWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = SnowEngineWrapper()

    private inner class SnowEngineWrapper : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val engine = SnowEngine()
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var lastFrameNs = 0L
        private var lastResetToken = 0L

        private val frameRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                val now = System.nanoTime()
                val dt = if (lastFrameNs == 0L) 0.016f else (now - lastFrameNs) / 1_000_000_000f
                lastFrameNs = now

                engine.step(dt)
                drawFrame()
                handler.postDelayed(this, 16L)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            SnowPrefs.prefs(this@SnowWallpaperService).registerOnSharedPreferenceChangeListener(this)
            reloadConfig()
        }

        override fun onDestroy() {
            handler.removeCallbacks(frameRunnable)
            SnowPrefs.prefs(this@SnowWallpaperService).unregisterOnSharedPreferenceChangeListener(this)
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            engine.resize(width, height)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            lastFrameNs = 0L
            handler.removeCallbacks(frameRunnable)
            if (visible) {
                reloadConfig()
                handler.post(frameRunnable)
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> engine.onTouchDown(event.x, event.y)
                MotionEvent.ACTION_MOVE -> engine.onTouchMove(event.x, event.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> engine.onTouchUp(event.x, event.y)
            }
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            reloadConfig()
        }

        private fun reloadConfig() {
            val ctx = this@SnowWallpaperService
            engine.applyConfig(
                density = SnowPrefs.density(ctx),
                wind = SnowPrefs.wind(ctx),
                thresholdPx = SnowPrefs.thresholdPx(ctx),
                penguinsCount = SnowPrefs.penguinCount(ctx)
            )
            val token = SnowPrefs.prefs(ctx).getLong(SnowPrefs.KEY_RESET_TOKEN, 0L)
            if (token != lastResetToken) {
                lastResetToken = token
                engine.resetSnow()
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    engine.draw(canvas)
                }
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }
    }
}
