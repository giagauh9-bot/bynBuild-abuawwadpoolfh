package com.poolhack.overlay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.HandlerThread
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

class PoolHackService : AccessibilityService() {
    companion object { var instance: PoolHackService? = null }

    private var wm: WindowManager? = null
    private var overlay: AimOverlay? = null
    private var projection: MediaProjection? = null
    private var vDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var vThread: HandlerThread? = null
    private var vHandler: Handler? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun showOverlay() {
        if (overlay != null) return
        val dm = resources.displayMetrics
        val p = WindowManager.LayoutParams(
            dm.widthPixels, dm.heightPixels,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        val ov = AimOverlay(this)
        wm?.addView(ov, p)
        overlay = ov
    }

    fun startCapture(code: Int, data: Intent) {
        stopCapture()
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(code, data) ?: return
        val dm = resources.displayMetrics
        reader = ImageReader.newInstance(dm.widthPixels, dm.heightPixels, PixelFormat.RGBA_8888, 2)
        vThread = HandlerThread("poolhack-vision").also { it.start() }
        vHandler = Handler(vThread!!.looper)

        projection!!.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopCapture() }
        }, vHandler)

        vDisplay = projection!!.createVirtualDisplay(
            "poolhack", dm.widthPixels, dm.heightPixels, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, vHandler
        )

        reader!!.setOnImageAvailableListener({ r ->
            val img = r.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val pl = img.planes[0]
                val w = pl.rowStride / pl.pixelStride
                val bmp = Bitmap.createBitmap(w, img.height, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(pl.buffer)
                val det = Vision.analyze(bmp)
                val paths = Vision.buildPaths(det)
                overlay?.post { overlay?.update(det, paths) }
            } catch (_: Throwable) {
            } finally {
                img.close()
            }
        }, vHandler)
    }

    fun stopCapture() {
        reader?.close(); reader = null
        vDisplay?.release(); vDisplay = null
        projection?.stop(); projection = null
        vThread?.quitSafely(); vThread = null; vHandler = null
        overlay?.post { overlay?.update(null, emptyList()) }
    }

    override fun onDestroy() {
        stopCapture()
        overlay?.let { runCatching { wm?.removeView(it) } }
        overlay = null
        instance = null
        super.onDestroy()
    }
}