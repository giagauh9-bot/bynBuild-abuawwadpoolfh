package com.poolhack.overlay

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val REQ = 7117
    private var pending: MethodChannel.Result? = null

    override fun configureFlutterEngine(engine: FlutterEngine) {
        super.configureFlutterEngine(engine)
        MethodChannel(engine.dartExecutor.binaryMessenger, "pool_hack/overlay")
            .setMethodCallHandler { call, res ->
                when (call.method) {
                    "requestCapture" -> {
                        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                        pending = res
                        startActivityForResult(mgr.createScreenCaptureIntent(), REQ)
                    }
                    "start" -> res.success(PoolHackService.instance != null)
                    "stop" -> {
                        PoolHackService.instance?.stopCapture()
                        res.success(true)
                    }
                    "launchGame" -> {
                        val pkg = call.argument<String>("pkg") ?: ""
                        val intent = packageManager.getLaunchIntentForPackage(pkg)
                        if (intent != null) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(intent)
                            res.success(true)
                        } else res.success(false)
                    }
                    "isAccessibilityEnabled" -> {
                        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
                        val list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                        val enabled = list.any {
                            it.resolveInfo.serviceInfo.packageName == packageName
                        }
                        res.success(enabled)
                    }
                    "openAccessibility" -> {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        res.success(true)
                    }
                    else -> res.notImplemented()
                }
            }
    }

    override fun onActivityResult(req: Int, code: Int, data: Intent?) {
        super.onActivityResult(req, code, data)
        if (req != REQ) return
        val svc = PoolHackService.instance
        if (code == RESULT_OK && data != null && svc != null) {
            svc.startCapture(code, data)
            pending?.success(true)
        } else pending?.success(false)
        pending = null
    }
}