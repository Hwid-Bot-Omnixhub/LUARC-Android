
package com.omnix.luarc

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    companion object {
        const val EXTRA_CAPTURE = "capture"
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_RESULT_DATA = "resultData"

        private const val CHANNEL_ID = "luarc_overlay"
        private const val NOTIFICATION_ID = 71
    }

    private lateinit var windowManager: WindowManager

    private var panel: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var collapsed = false
    private var hidden = false

    private var currentTab = "ANALYSIS"
    private var captureFrames = 0

    private var statusText: TextView? = null

    override fun onCreate() {
        super.onCreate()

        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(
            NOTIFICATION_ID,
            createNotification()
        )

        if (panel == null) {
            createOverlay()
        }

        if (intent?.getBooleanExtra(EXTRA_CAPTURE, false) == true) {
            startScreenCapture(intent)
        }

        return START_NOT_STICKY
    }

    private fun createOverlay() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(15, 13, 15, 13)
            background = roundedBackground(
                0xF20D111A.toInt(),
                22
            )
        }

        // HEADER

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logo = TextView(this).apply {
            text = "♞ LUARC"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }

        header.addView(
            logo,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        header.addView(
            smallButton("−") {
                toggleCollapse(root)
            }
        )

        header.addView(
            smallButton("×") {
                toggleHidden()
            }
        )

        root.addView(header)

        // NAVIGATION

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 10)
        }

        listOf(
            "ANALYSIS",
            "STATS",
            "SETTINGS"
        ).forEach { tab ->

            navigation.addView(
                smallButton(tab) {
                    currentTab = tab
                    refreshContent(root)
                },
                LinearLayout.LayoutParams(
                    0,
                    40,
                    1f
                )
            )
        }

        root.addView(navigation)

        // CONTENT

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            tag = "content"
        }

        root.addView(content)

        statusText = text(
            "LUARC READY",
            10f,
            0xFF8FA1BB.toInt()
        )

        root.addView(statusText)

        panel = root

        params = WindowManager.LayoutParams(
            dp(310),
            WindowManager.LayoutParams.WRAP_CONTENT,

            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,

            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,

            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(110)
        }

        // DRAGGABLE HEADER

        header.setOnTouchListener(
            object : View.OnTouchListener {

                private var startX = 0f
                private var startY = 0f

                private var originalX = 0
                private var originalY = 0

                override fun onTouch(
                    view: View,
                    event: MotionEvent
                ): Boolean {

                    val layout = params ?: return false

                    when (event.action) {

                        MotionEvent.ACTION_DOWN -> {
                            startX = event.rawX
                            startY = event.rawY

                            originalX = layout.x
                            originalY = layout.y

                            return true
                        }

                        MotionEvent.ACTION_MOVE -> {

                            layout.x =
                                originalX +
                                (event.rawX - startX).toInt()

                            layout.y =
                                originalY +
                                (event.rawY - startY).toInt()

                            try {
                                windowManager.updateViewLayout(
                                    root,
                                    layout
                                )
                            } catch (_: Exception) {}

                            return true
                        }
                    }

                    return false
                }
            }
        )

        refreshContent(root)

        windowManager.addView(root, params)
    }

    private fun refreshContent(root: LinearLayout) {

        val content =
            root.findViewWithTag<LinearLayout>("content")
                ?: return

        content.removeAllViews()

        when (currentTab) {

            "ANALYSIS" -> {

                content.addView(
                    text(
                        "POSITION ANALYSIS",
                        12f,
                        0xFFB8C8DF.toInt()
                    )
                )

                content.addView(
                    text(
                        "Board scanner: Waiting",
                        14f,
                        Color.WHITE
                    )
                )

                content.addView(
                    text(
                        "Engine: Not connected",
                        12f,
                        0xFF9AA8BC.toInt()
                    )
                )

                content.addView(
                    text(
                        "Best move: —",
                        14f,
                        Color.WHITE
                    )
                )

                content.addView(
                    text(
                        "Evaluation: —",
                        13f,
                        0xFF9AA8BC.toInt()
                    )
                )
            }

            "STATS" -> {

                content.addView(
                    text(
                        "PERFORMANCE",
                        12f,
                        0xFFB8C8DF.toInt()
                    )
                )

                content.addView(
                    text(
                        "Moves analyzed: 0",
                        14f,
                        Color.WHITE
                    )
                )

                content.addView(
                    text(
                        "Accuracy: —",
                        14f,
                        Color.WHITE
                    )
                )

                content.addView(
                    text(
                        "No verified move records yet.",
                        11f,
                        0xFF9AA8BC.toInt()
                    )
                )
            }

            "SETTINGS" -> {

                content.addView(
                    text(
                        "OVERLAY SETTINGS",
                        12f,
                        0xFFB8C8DF.toInt()
                    )
                )

                content.addView(
                    smallButton("HIDE OVERLAY") {
                        toggleHidden()
                    }
                )

                content.addView(
                    smallButton("COLLAPSE PANEL") {
                        toggleCollapse(root)
                    }
                )

                content.addView(
                    smallButton("STOP LUARC") {
                        stopSelf()
                    }
                )
            }
        }
    }

    private fun toggleCollapse(root: LinearLayout) {

        collapsed = !collapsed

        for (i in 1 until root.childCount) {
            root.getChildAt(i).visibility =
                if (collapsed) View.GONE
                else View.VISIBLE
        }
    }

    private fun toggleHidden() {

        hidden = !hidden

        panel?.visibility =
            if (hidden) View.GONE
            else View.VISIBLE

        statusText?.text =
            if (hidden)
                "OVERLAY HIDDEN — USE NOTIFICATION TO RESTORE"
            else
                "LUARC READY"
    }

    private fun startScreenCapture(intent: Intent) {

        try {

            val resultCode = intent.getIntExtra(
                EXTRA_RESULT_CODE,
                Activity.RESULT_CANCELED
            )

            @Suppress("DEPRECATION")
            val data =
                if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(
                        EXTRA_RESULT_DATA,
                        Intent::class.java
                    )
                } else {
                    intent.getParcelableExtra(
                        EXTRA_RESULT_DATA
                    ) as? Intent
                }

            if (data == null || resultCode != Activity.RESULT_OK) {
                return
            }

            val manager =
                getSystemService(
                    Context.MEDIA_PROJECTION_SERVICE
                ) as MediaProjectionManager

            projection =
                manager.getMediaProjection(resultCode, data)

            projection?.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        statusText?.text = "SCREEN CAPTURE STOPPED"
                        stopSelf()
                    }
                },
                Handler(Looper.getMainLooper())
            )

            val metrics =
                resources.displayMetrics

            imageReader = ImageReader.newInstance(
                metrics.widthPixels,
                metrics.heightPixels,
                PixelFormat.RGBA_8888,
                2
            )

            virtualDisplay =
                projection?.createVirtualDisplay(
                    "LUARC-ScreenCapture",
                    metrics.widthPixels,
                    metrics.heightPixels,
                    metrics.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader?.surface,
                    null,
                    null
                )

            imageReader?.setOnImageAvailableListener(
                { reader ->

                    val image = reader.acquireLatestImage()

                    if (image != null) {
                        captureFrames++
                        image.close()

                        statusText?.text =
                            "SCREEN CAPTURE ACTIVE • $captureFrames"
                    }

                },
                Handler(Looper.getMainLooper())
            )

        } catch (error: Exception) {

            statusText?.text =
                "CAPTURE ERROR: ${error.message}"
        }
    }

    private fun createNotification(): Notification {

        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, OverlayService::class.java)
                .setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("LUARC is running")
            .setContentText("Floating overlay is active")
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "LUARC Overlay",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(
                NotificationManager::class.java
            ).createNotificationChannel(channel)
        }
    }

    private fun smallButton(
        value: String,
        action: () -> Unit
    ) = Button(this).apply {

        text = value
        textSize = 9f
        isAllCaps = false

        setTextColor(Color.WHITE)
        setBackgroundColor(0xFF26354B.toInt())

        setOnClickListener {
            action()
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int
    ) = TextView(this).apply {

        text = value
        textSize = size
        setTextColor(color)

        setPadding(3, 6, 3, 6)
    }

    private fun roundedBackground(
        color: Int,
        radius: Int
    ) = GradientDrawable().apply {

        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0xFF39465A.toInt())
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {

        virtualDisplay?.release()
        imageReader?.close()
        projection?.stop()

        panel?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }

        panel = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
