package com.poolhack.overlay

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import kotlin.math.*

data class Blob(val cx: Float, val cy: Float, val count: Int, val radius: Float)
data class Detection(val cue: Blob?, val targets: List<Blob>, val felt: Rect?, val pockets: List<PointF>)
data class PathLine(
    val cueX: Float, val cueY: Float,
    val ghostX: Float, val ghostY: Float,
    val targetX: Float, val targetY: Float,
    val pocketX: Float, val pocketY: Float,
    val color: Int
)

object Vision {
    fun analyze(src: Bitmap): Detection {
        val W = 400
        val H = (src.height * W / src.width).coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(src, W, H, false)
        val px = IntArray(W * H)
        small.getPixels(px, 0, W, 0, 0, W, H)

        val whiteCells = HashMap<Int, IntArray>()
        val colorCells = HashMap<Int, IntArray>()
        var minX = W; var minY = H; var maxX = 0; var maxY = 0; var feltN = 0
        val CS = 14

        for (y in 0 until H) for (x in 0 until W) {
            val p = px[y * W + x]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
            val sat = if (mx == 0) 0 else (mx - mn) * 100 / mx

            val isRedFelt = r > 90 && r > g * 1.6 && r > b * 1.5 && g < 80
            val isWhite = mx > 210 && sat < 12
            val isColored = mx > 80 && sat > 50 && !isRedFelt && !isWhite

            if (isRedFelt) {
                feltN++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }

            val key = (y / CS) * 1000 + (x / CS)
            if (isWhite) {
                val a = whiteCells.getOrPut(key) { intArrayOf(0, 0, 0) }
                a[0]++; a[1] += x; a[2] += y
            } else if (isColored) {
                val a = colorCells.getOrPut(key) { intArrayOf(0, 0, 0) }
                a[0]++; a[1] += x; a[2] += y
            }
        }

        val sx = src.width.toFloat() / W
        val sy = src.height.toFloat() / H
        val dpm = (sx + sy) / 2f

        fun toBlob(a: IntArray): Blob {
            val cx = a[1].toFloat() / a[0] * sx
            val cy = a[2].toFloat() / a[0] * sy
            val area = a[0] * CS.toFloat() * CS * sx * sy
            val rad = sqrt(area / Math.PI).toFloat().coerceIn(10f * dpm, 28f * dpm)
            return Blob(cx, cy, a[0], rad)
        }

        val cue = whiteCells.values.filter { it[0] >= 4 }.maxByOrNull { it[0] }?.let { toBlob(it) }

        val targets = colorCells.values
            .filter { it[0] >= 5 }
            .sortedByDescending { it[0] }
            .take(15)
            .map { toBlob(it) }
            .filter { b ->
                b.cx > 30 * dpm && b.cx < src.width - 30 * dpm &&
                b.cy > 120 * dpm && b.cy < src.height - 30 * dpm &&
                (cue == null || hypot(b.cx - cue.cx, b.cy - cue.cy) > b.radius * 2)
            }

        val felt = if (feltN > 1500)
            Rect((minX * sx).toInt(), (minY * sy).toInt(), (maxX * sx).toInt(), (maxY * sy).toInt())
        else null

        val pockets = if (felt != null) listOf(
            PointF(felt.left.toFloat(),  felt.top.toFloat()),
            PointF(felt.centerX().toFloat(), felt.top.toFloat()),
            PointF(felt.right.toFloat(), felt.top.toFloat()),
            PointF(felt.left.toFloat(),  felt.bottom.toFloat()),
            PointF(felt.centerX().toFloat(), felt.bottom.toFloat()),
            PointF(felt.right.toFloat(), felt.bottom.toFloat())
        ) else emptyList()

        return Detection(cue, targets, felt, pockets)
    }

    fun buildPaths(d: Detection): List<PathLine> {
        val c = d.cue ?: return emptyList()
        val out = ArrayList<PathLine>()
        val palette = intArrayOf(0xFFFF1744.toInt(), 0xFF00E676.toInt(), 0xFF29B6F6.toInt(), 0xFFFFC400.toInt())
        var colorIdx = 0

        for (t in d.targets) {
            val r = ((c.radius + t.radius) / 2f).coerceIn(8f, 30f)
            for (p in d.pockets) {
                val dxp = p.x - t.cx
                val dyp = p.y - t.cy
                val lp = hypot(dxp, dyp)
                if (lp < 3 * r) continue
                val ux = dxp / lp; val uy = dyp / lp

                val gx = t.cx - ux * 2f * r
                val gy = t.cy - uy * 2f * r

                val dxc = gx - c.cx
                val dyc = gy - c.cy
                val lc = hypot(dxc, dyc)
                if (lc < r) continue

                val cosCut = (dxc * ux + dyc * uy) / (lc + 0.0001f)
                if (cosCut < -0.05f) continue

                out.add(PathLine(c.cx, c.cy, gx, gy, t.cx, t.cy, p.x, p.y, palette[colorIdx % palette.size]))
                colorIdx++
                if (out.size >= 12) return out
            }
        }
        return out
    }
}