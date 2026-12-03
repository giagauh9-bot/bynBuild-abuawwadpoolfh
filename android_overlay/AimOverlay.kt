package com.poolhack.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.view.View

class AimOverlay(c: Context) : View(c) {
    private val feltP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x3300FF00; strokeWidth = 2f; style = Paint.Style.STROKE
    }
    private val cueP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt(); strokeWidth = 4f; style = Paint.Style.STROKE
    }
    private val targetP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFEB3B.toInt(); strokeWidth = 3f; style = Paint.Style.STROKE
    }
    private val ghostP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt(); strokeWidth = 2f; style = Paint.Style.STROKE
        pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
    }
    private val pocketP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFF1744.toInt(); strokeWidth = 3f; style = Paint.Style.STROKE
    }
    private val pathP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 3f; style = Paint.Style.STROKE
    }

    private var det: Detection? = null
    private var paths: List<PathLine> = emptyList()

    fun update(d: Detection?, p: List<PathLine>) {
        det = d
        paths = p
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        det?.felt?.let {
            c.drawRect(it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat(), feltP)
        }
        det?.pockets?.forEach { p -> c.drawCircle(p.x, p.y, 14f, pocketP) }

        paths.forEach { l ->
            pathP.color = l.color
            c.drawLine(l.cueX, l.cueY, l.ghostX, l.ghostY, pathP)
            c.drawLine(l.ghostX, l.ghostY, l.targetX, l.targetY, pathP)
            c.drawLine(l.targetX, l.targetY, l.pocketX, l.pocketY, pathP)
            c.drawCircle(l.ghostX, l.ghostY, 10f, ghostP)
        }

        det?.cue?.let { c.drawCircle(it.cx, it.cy, it.radius + 4f, cueP) }
        det?.targets?.forEach { t -> c.drawCircle(t.cx, t.cy, t.radius + 3f, targetP) }
    }
}