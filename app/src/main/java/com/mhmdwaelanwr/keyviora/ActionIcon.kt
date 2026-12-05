package com.mhmdwaelanwr.keyviora

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** Consistent native line icons; no emoji fonts, bitmaps or bundled icon library. */
internal class ActionIcon(context: Context, private val action: String, tint: Int) : View(context) {
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = minOf(width, height) * 0.57f
        canvas.save()
        canvas.translate((width - side) / 2, (height - side) / 2)
        canvas.scale(side / 24, side / 24)
        fun line(x: Float, y: Float, x2: Float, y2: Float) = canvas.drawLine(x, y, x2, y2, pen)
        fun rect(l: Float, t: Float, r: Float, b: Float) = canvas.drawRoundRect(l,t,r,b,2f,2f,pen)
        fun path(vararg points: Float) {
            val p = Path().apply {
                moveTo(points[0], points[1])
                for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
            }
            canvas.drawPath(p, pen)
        }
        when (action) {
            "LOCK" -> { rect(5f,10f,19f,21f); canvas.drawArc(8f,2f,16f,16f,180f,180f,false,pen); line(12f,14f,12f,17f) }
            "POWER" -> { canvas.drawArc(4f,4f,20f,20f,-55f,290f,false,pen); line(12f,2f,12f,11f) }
            "SCREENSHOT" -> { path(3f,8f,3f,3f,8f,3f); path(16f,3f,21f,3f,21f,8f); path(21f,16f,21f,21f,16f,21f); path(8f,21f,3f,21f,3f,16f); rect(7f,8f,17f,16f) }
            "VOLUME_UP", "VOLUME_DOWN", "SOUND" -> {
                path(3f,9f,7f,9f,11f,5f,11f,19f,7f,15f,3f,15f,3f,9f)
                line(15f,12f,21f,12f)
                if (action == "VOLUME_UP") line(18f,9f,18f,15f)
                if (action == "SOUND") canvas.drawArc(9f,5f,23f,19f,-65f,130f,false,pen)
            }
            "HOME" -> path(3f,11f,12f,3f,21f,11f,18f,11f,18f,21f,6f,21f,6f,11f,3f,11f)
            "BACK" -> { path(10f,5f,3f,12f,10f,19f); line(3f,12f,21f,12f) }
            "RECENTS" -> { rect(5f,5f,19f,21f); path(2f,17f,2f,2f,16f,2f) }
            "FLASHLIGHT" -> { path(7f,3f,17f,3f,17f,8f,15f,12f,15f,21f,9f,21f,9f,12f,7f,8f,7f,3f); line(7f,8f,17f,8f) }
            "WIFI" -> { for (r in listOf(10f,7f,4f)) canvas.drawArc(12-r,18-r,12+r,18+r,225f,90f,false,pen); canvas.drawCircle(12f,18f,0.7f,pen) }
            "BLUETOOTH" -> path(6f,6f,18f,17f,12f,22f,12f,2f,18f,7f,6f,18f)
            "NOTIFICATIONS" -> { path(5f,17f,7f,14f,7f,8f,9f,5f,15f,5f,17f,8f,17f,14f,19f,17f,5f,17f); line(10f,21f,14f,21f) }
            "DISPLAY" -> { rect(3f,4f,21f,17f); line(12f,17f,12f,21f); line(8f,21f,16f,21f) }
            "SCREENSHOT_DELAYED" -> { canvas.drawCircle(12f,12f,9f,pen); path(12f,6f,12f,12f,16f,14f) }
            "MEDIA_PLAY_PAUSE" -> { path(4f,4f,13f,12f,4f,20f,4f,4f); line(17f,5f,17f,19f); line(21f,5f,21f,19f) }
            "MEDIA_NEXT" -> { path(5f,4f,16f,12f,5f,20f,5f,4f); line(20f,4f,20f,20f) }
            "MEDIA_PREVIOUS" -> { path(19f,4f,8f,12f,19f,20f,19f,4f); line(4f,4f,4f,20f) }
            "MUTE" -> { path(3f,9f,7f,9f,11f,5f,11f,19f,7f,15f,3f,15f,3f,9f); line(15f,9f,21f,15f); line(21f,9f,15f,15f) }
            "FAVORITE_APP" -> path(12f,2f,15f,9f,22f,9f,17f,14f,19f,22f,12f,17f,5f,22f,7f,14f,2f,9f,9f,9f,12f,2f)
            "SPLIT_SCREEN" -> { rect(4f,2f,20f,22f); line(4f,12f,20f,12f) }
            "HIDE" -> { line(5f,5f,19f,19f); line(19f,5f,5f,19f) }
            "NONE" -> { canvas.drawCircle(12f,12f,9f,pen); line(6f,18f,18f,6f) }
            "APP" -> { rect(3f,3f,21f,21f); canvas.drawCircle(12f,12f,4f,pen) }
            else -> { for (x in listOf(4f,14f)) for (y in listOf(4f,14f)) rect(x,y,x+6,y+6) }
        }
        canvas.restore()
    }
}
