package com.satvik.mibandnavigator

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Android Canvas bitmap renderer for watches whose companion apps support
 * NotificationCompat.BigPictureStyle image previews (e.g., Huawei Watch Fit / GT,
 * Honor, Redmi/Xiaomi Watch). Never called on Mi Band or watches that ignore images.
 */
object ArrowBitmapRenderer {
    fun renderNavBitmap(
        navData: NavData,
        sizePx: Int = 256
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val pad = sizePx * 0.16f
        val stroke = sizePx * 0.085f
        val head = sizePx * 0.22f

        val whiteStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cyanStroke = Paint(whiteStroke).apply {
            color = Color.rgb(34, 211, 238)
        }
        val dimStroke = Paint(whiteStroke).apply {
            color = Color.rgb(100, 116, 139)
            strokeWidth = stroke * 0.85f
        }

        fun drawHead(tipX: Float, tipY: Float, angleRad: Double, paint: Paint) {
            val spread = Math.PI / 4.2
            val lx = tipX - (head * cos(angleRad - spread)).toFloat()
            val ly = tipY - (head * sin(angleRad - spread)).toFloat()
            val rx = tipX - (head * cos(angleRad + spread)).toFloat()
            val ry = tipY - (head * sin(angleRad + spread)).toFloat()
            canvas.drawLine(tipX, tipY, lx, ly, paint)
            canvas.drawLine(tipX, tipY, rx, ry, paint)
        }

        if (navData.direction == NavDirection.ROUNDABOUT) {
            val r = sizePx * 0.22f
            canvas.drawLine(cx, sizePx - pad * 0.5f, cx, cy + r, dimStroke)
            canvas.drawCircle(cx, cy, r, whiteStroke)

            val deg = when (navData.roundaboutDirection) {
                NavDirection.SHARP_LEFT -> 135.0
                NavDirection.TURN_LEFT, NavDirection.KEEP_LEFT -> 180.0
                NavDirection.SLIGHT_LEFT -> 225.0
                NavDirection.SLIGHT_RIGHT -> 315.0
                NavDirection.TURN_RIGHT, NavDirection.KEEP_RIGHT -> 0.0
                NavDirection.SHARP_RIGHT -> 45.0
                NavDirection.U_TURN, NavDirection.U_TURN_LEFT, NavDirection.U_TURN_RIGHT -> 90.0
                else -> 270.0
            }
            val rad = Math.toRadians(deg)
            val sx = cx + (r * cos(rad)).toFloat()
            val sy = cy + (r * sin(rad)).toFloat()
            val ex = cx + ((r + sizePx * 0.21f) * cos(rad)).toFloat()
            val ey = cy + ((r + sizePx * 0.21f) * sin(rad)).toFloat()
            canvas.drawLine(sx, sy, ex, ey, cyanStroke)
            drawHead(ex, ey, rad, cyanStroke)

            navData.exitNumber?.let { exitNum ->
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = sizePx * 0.24f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(exitNum.toString(), cx, textY, textPaint)
            }
            return bitmap
        }

        when (navData.direction) {
            NavDirection.TURN_LEFT, NavDirection.KEEP_LEFT, NavDirection.RAMP_LEFT -> {
                val stemX = cx + sizePx * 0.14f
                canvas.drawLine(stemX, sizePx - pad, stemX, cy, whiteStroke)
                canvas.drawLine(stemX, cy, pad, cy, whiteStroke)
                drawHead(pad, cy, Math.PI, whiteStroke)
            }
            NavDirection.TURN_RIGHT, NavDirection.KEEP_RIGHT, NavDirection.RAMP_RIGHT -> {
                val stemX = cx - sizePx * 0.14f
                canvas.drawLine(stemX, sizePx - pad, stemX, cy, whiteStroke)
                canvas.drawLine(stemX, cy, sizePx - pad, cy, whiteStroke)
                drawHead(sizePx - pad, cy, 0.0, whiteStroke)
            }
            NavDirection.SLIGHT_LEFT -> {
                val stemX = cx + sizePx * 0.10f
                canvas.drawLine(stemX, sizePx - pad, stemX, cy + sizePx * 0.08f, whiteStroke)
                canvas.drawLine(stemX, cy + sizePx * 0.08f, pad + sizePx * 0.06f, pad + sizePx * 0.04f, whiteStroke)
                drawHead(pad + sizePx * 0.06f, pad + sizePx * 0.04f, -3.0 * Math.PI / 4.0, whiteStroke)
            }
            NavDirection.SLIGHT_RIGHT -> {
                val stemX = cx - sizePx * 0.10f
                canvas.drawLine(stemX, sizePx - pad, stemX, cy + sizePx * 0.08f, whiteStroke)
                canvas.drawLine(stemX, cy + sizePx * 0.08f, sizePx - pad - sizePx * 0.06f, pad + sizePx * 0.04f, whiteStroke)
                drawHead(sizePx - pad - sizePx * 0.06f, pad + sizePx * 0.04f, -Math.PI / 4.0, whiteStroke)
            }
            NavDirection.SHARP_LEFT -> {
                val stemX = cx + sizePx * 0.16f
                canvas.drawLine(stemX, sizePx - pad, stemX, pad + sizePx * 0.10f, whiteStroke)
                canvas.drawLine(stemX, pad + sizePx * 0.10f, pad + sizePx * 0.04f, sizePx - pad - sizePx * 0.10f, whiteStroke)
                drawHead(pad + sizePx * 0.04f, sizePx - pad - sizePx * 0.10f, 3.0 * Math.PI / 4.0, whiteStroke)
            }
            NavDirection.SHARP_RIGHT -> {
                val stemX = cx - sizePx * 0.16f
                canvas.drawLine(stemX, sizePx - pad, stemX, pad + sizePx * 0.10f, whiteStroke)
                canvas.drawLine(stemX, pad + sizePx * 0.10f, sizePx - pad - sizePx * 0.04f, sizePx - pad - sizePx * 0.10f, whiteStroke)
                drawHead(sizePx - pad - sizePx * 0.04f, sizePx - pad - sizePx * 0.10f, Math.PI / 4.0, whiteStroke)
            }
            NavDirection.U_TURN, NavDirection.U_TURN_LEFT -> {
                val rx = cx + sizePx * 0.18f
                val lx = cx - sizePx * 0.18f
                val topY = pad + sizePx * 0.10f
                canvas.drawLine(rx, sizePx - pad, rx, topY, whiteStroke)
                canvas.drawLine(rx, topY, lx, topY, whiteStroke)
                canvas.drawLine(lx, topY, lx, cy + sizePx * 0.22f, whiteStroke)
                drawHead(lx, cy + sizePx * 0.22f, Math.PI / 2.0, whiteStroke)
            }
            NavDirection.U_TURN_RIGHT -> {
                val lx = cx - sizePx * 0.18f
                val rx = cx + sizePx * 0.18f
                val topY = pad + sizePx * 0.10f
                canvas.drawLine(lx, sizePx - pad, lx, topY, whiteStroke)
                canvas.drawLine(lx, topY, rx, topY, whiteStroke)
                canvas.drawLine(rx, topY, rx, cy + sizePx * 0.22f, whiteStroke)
                drawHead(rx, cy + sizePx * 0.22f, Math.PI / 2.0, whiteStroke)
            }
            NavDirection.ARRIVE, NavDirection.ARRIVE_LEFT, NavDirection.ARRIVE_RIGHT -> {
                canvas.drawCircle(cx, cy - sizePx * 0.08f, sizePx * 0.18f, cyanStroke)
                val pin = Path().apply {
                    moveTo(cx, sizePx - pad)
                    lineTo(cx - sizePx * 0.14f, cy + sizePx * 0.04f)
                    lineTo(cx + sizePx * 0.14f, cy + sizePx * 0.04f)
                    close()
                }
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(34, 211, 238)
                    style = Paint.Style.FILL
                }
                canvas.drawPath(pin, fillPaint)
            }
            else -> {
                canvas.drawLine(cx, sizePx - pad, cx, pad, whiteStroke)
                drawHead(cx, pad, -Math.PI / 2.0, whiteStroke)
            }
        }
        return bitmap
    }
}
