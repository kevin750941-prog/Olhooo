package com.example.olhowallpaper

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.View
import android.webkit.WebView

class CodeEyeWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = EyeEngine()

    inner class EyeEngine : Engine() {
        private var webView: WebView? = null
        private var lastW = 1
        private var lastH = 1
        private var visible = false
        private val handler = Handler(Looper.getMainLooper())

        private val loopRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                handler.postDelayed(this, 40L)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)

            webView = WebView(applicationContext).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                setBackgroundColor(Color.BLACK)
                loadUrl("file:///android_asset/index.html")
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            lastW = width.coerceAtLeast(1)
            lastH = height.coerceAtLeast(1)
            handler.post {
                webView?.measure(
                    View.MeasureSpec.makeMeasureSpec(lastW, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(lastH, View.MeasureSpec.EXACTLY)
                )
                webView?.layout(0, 0, lastW, lastH)
                drawFrame()
            }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            handler.removeCallbacks(loopRunnable)
            if (isVisible) {
                handler.post {
                    webView?.onResume()
                    webView?.resumeTimers()
                }
                handler.post(loopRunnable)
            } else {
                handler.post {
                    webView?.onPause()
                    webView?.pauseTimers()
                }
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            val nx = (event.x / lastW).coerceIn(0f, 1f)
            val ny = (event.y / lastH).coerceIn(0f, 1f)
            handler.post {
                webView?.evaluateJavascript(
                    "window.setLookTarget && window.setLookTarget($nx, $ny);",
                    null
                )
            }
            super.onTouchEvent(event)
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            val wv = webView ?: return
            val canvas = try {
                holder.lockCanvas()
            } catch (_: Exception) {
                null
            } ?: return

            try {
                canvas.drawColor(Color.BLACK)
                wv.draw(canvas)
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                }
            }
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacksAndMessages(null)
            webView?.destroy()
            webView = null
            super.onDestroy()
        }
    }
}

