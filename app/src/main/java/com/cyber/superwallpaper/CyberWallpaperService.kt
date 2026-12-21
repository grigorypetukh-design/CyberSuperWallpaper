package com.cyber.superwallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

class CyberWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = CyberEngine()

    private inner class CyberEngine : Engine(), SensorEventListener {

        private val handler = Handler(Looper.getMainLooper())
        private var sensorManager: SensorManager? = null
        private var gyroSensor: Sensor? = null

        private var visible = false
        private var width = 1080
        private var height = 1920

        // Анимация и интерактив
        private var timeSec = 0f
        private var unlockZoom = 1.15f
        private var targetZoom = 1.0f

        private var gyroX = 0f
        private var gyroY = 0f
        private var swipeOffsetX = 0f
        private var targetSwipeX = 0f
        private var lastTouchX = 0f

        private val bgPaint = Paint()
        private val buildingPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val neonPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val drawRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                updateState()
                drawFrame()
                handler.postDelayed(this, 16L) // ~60 FPS
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
            gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width.coerceAtLeast(1)
            this.height = height.coerceAtLeast(1)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                // Имитация "влёта" камеры при появлении экрана / разблокировке
                unlockZoom = 1.22f
                targetZoom = 1.0f
                gyroSensor?.let {
                    sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
                handler.post(drawRunnable)
            } else {
                sensorManager?.unregisterListener(this)
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> lastTouchX = event.x
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.x - lastTouchX) / width.toFloat()
                    targetSwipeX = (targetSwipeX - dx * 240f).coerceIn(-180f, 180f)
                    lastTouchX = event.x
                }
            }
            super.onTouchEvent(event)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            targetSwipeX = (xOffset - 0.5f) * -220f
        }

        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
                gyroX = (gyroX + event.values[1] * 8f).coerceIn(-60f, 60f)
                gyroY = (gyroY + event.values[0] * 6f).coerceIn(-40f, 40f)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

        private fun updateState() {
            timeSec += 0.016f
            unlockZoom += (targetZoom - unlockZoom) * 0.08f
            swipeOffsetX += (targetSwipeX - swipeOffsetX) * 0.10f
            gyroX *= 0.94f
            gyroY *= 0.94f
        }

        private fun currentPalette(): Triple<Int, Int, Int> {
            val prefs = getSharedPreferences("cyber_prefs", Context.MODE_PRIVATE)
            val mode = prefs.getString("time_mode", "auto") ?: "auto"
            val effectiveMode = if (mode == "auto") {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                when {
                    hour in 7..17 -> "day"
                    hour in 18..20 -> "sunset"
                    else -> "night"
                }
            } else mode

            return when (effectiveMode) {
                "day" -> Triple(Color.parseColor("#283B52"), Color.parseColor("#6E88A6"), Color.parseColor("#00E5FF"))
                "sunset" -> Triple(Color.parseColor("#2A1338"), Color.parseColor("#FF5E7E"), Color.parseColor("#FFB86C"))
                else -> Triple(Color.parseColor("#070913"), Color.parseColor("#181E3A"), Color.parseColor("#00F0FF"))
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                val (skyTop, skyBottom, accent) = currentPalette()

                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    skyTop, skyBottom, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                canvas.save()
                val cx = width * 0.5f + swipeOffsetX * 0.35f + gyroX * 0.5f
                val cy = height * 0.5f + gyroY * 0.5f
                canvas.scale(unlockZoom, unlockZoom, cx, cy)

                // Дальний слой зданий
                drawCityLayer(canvas, parallax = 0.35f, baseColor = Color.parseColor("#12172A"), accent = accent, count = 10)
                // Ближний слой зданий
                drawCityLayer(canvas, parallax = 0.85f, baseColor = Color.parseColor("#0A0D1A"), accent = Color.parseColor("#FF2A85"), count = 7)

                // Спидеры
                neonPaint.color = accent
                neonPaint.alpha = 210
                for (i in 0..3) {
                    val speed = 0.35f + i * 0.12f
                    val px = ((timeSec * width * speed + i * 290f) % (width + 200f)) - 100f
                    val py = height * (0.35f + i * 0.11f) + sin(timeSec * 2f + i) * 18f
                    canvas.drawRoundRect(px, py, px + 70f, py + 8f, 4f, 4f, neonPaint)
                }

                canvas.restore()
            } finally {
                canvas?.let { holder.unlockCanvasAndPost(it) }
            }
        }

        private fun drawCityLayer(
            canvas: Canvas,
            parallax: Float,
            baseColor: Int,
            accent: Int,
            count: Int
        ) {
            buildingPaint.color = baseColor
            neonPaint.color = accent
            neonPaint.alpha = 150

            val shiftX = swipeOffsetX * parallax + gyroX * parallax * 1.4f
            val slotW = width.toFloat() / count.toFloat()

            for (i in 0 until count) {
                val hFactor = 0.28f + 0.32f * (0.5f + 0.5f * cos(i * 1.7f + parallax))
                val top = height * (1f - hFactor)
                val left = i * slotW + shiftX % slotW - slotW
                val right = left + slotW * 0.86f
                canvas.drawRect(left, top, right, height.toFloat(), buildingPaint)

                // Неоновая полоса по краю
                canvas.drawRect(right - 4f, top + 16f, right, height * 0.88f, neonPaint)
            }
        }

        override fun onDestroy() {
            super.onDestroy()
            sensorManager?.unregisterListener(this)
            handler.removeCallbacks(drawRunnable)
        }
    }
}
