
package com.omnix.luarc

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable

class MainActivity : Activity() {

    private lateinit var packageInput: EditText
    private lateinit var statusText: TextView

    private val captureRequest = 4102
    private var pendingPackage = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(8, 10, 15)
        window.navigationBarColor = Color.rgb(8, 10, 15)

        buildUI()
    }

    private fun buildUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(26, 45, 26, 25)
            setBackgroundColor(Color.rgb(8, 10, 15))
        }

        val logo = TextView(this).apply {
            text = "♞"
            textSize = 64f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "LUARC"
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "CHESS ANALYSIS SYSTEM"
            textSize = 11f
            letterSpacing = 3f
            setTextColor(0xFF8996AC.toInt())
            gravity = Gravity.CENTER
        }

        root.addView(logo)
        root.addView(title)
        root.addView(subtitle)
        root.addView(space(45))

        val packageLabel = label("CHESS APP PACKAGE NAME")
        root.addView(packageLabel)

        packageInput = EditText(this).apply {
            hint = "Enter package name"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF687386.toInt())
            setPadding(16, 12, 16, 12)
            background = rounded(0xFF171D29.toInt())
        }

        root.addView(
            packageInput,
            LinearLayout.LayoutParams(-1, 54)
        )

        root.addView(space(24))

        val startButton = button("START LUARC")
        startButton.setOnClickListener {
            startLuarc()
        }

        root.addView(
            startButton,
            LinearLayout.LayoutParams(-1, 58)
        )

        val permissionButton = button("OVERLAY PERMISSIONS")
        permissionButton.setOnClickListener {
            requestOverlayPermission()
        }

        root.addView(
            permissionButton,
            LinearLayout.LayoutParams(-1, 48)
        )

        statusText = label("SYSTEM READY")
        root.addView(space(25))
        root.addView(statusText)

        root.addView(space(35))

        val footer = TextView(this).apply {
            text = "LUARC ANDROID BETA\nFLOATING CHESS ANALYSIS"
            textSize = 10f
            gravity = Gravity.CENTER
            letterSpacing = 1.5f
            setTextColor(0xFF667187.toInt())
        }

        root.addView(footer)

        setContentView(root)
    }

    private fun startLuarc() {
        if (!Settings.canDrawOverlays(this)) {
            updateStatus("Overlay permission required")
            requestOverlayPermission()
            return
        }

        pendingPackage = packageInput.text.toString().trim()

        if (pendingPackage.isBlank()) {
            updateStatus("Enter a chess app package name")
            return
        }

        val launchIntent =
            packageManager.getLaunchIntentForPackage(pendingPackage)

        if (launchIntent == null) {
            updateStatus("Chess app not found")
            return
        }

        requestScreenCapture()
    }

    private fun requestOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } else {
            updateStatus("Overlay permission granted")
        }
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        startActivityForResult(
            manager.createScreenCaptureIntent(),
            captureRequest
        )
    }

    @Deprecated("Android compatibility callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode != captureRequest) return

        if (resultCode != RESULT_OK || data == null) {
            updateStatus("Screen capture permission denied")
            return
        }

        val serviceIntent = Intent(
            this,
            OverlayService::class.java
        ).apply {
            putExtra(OverlayService.EXTRA_CAPTURE, true)
            putExtra(OverlayService.EXTRA_RESULT_CODE, resultCode)
            putExtra(OverlayService.EXTRA_RESULT_DATA, data)
        }

        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        val chessIntent =
            packageManager.getLaunchIntentForPackage(pendingPackage)

        chessIntent?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(it)
        }

        updateStatus("LUARC overlay started")
    }

    private fun updateStatus(message: String) {
        statusText.text = message.uppercase()
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 11f
        letterSpacing = 1.2f
        setTextColor(0xFF9BA9BE.toInt())
        setPadding(0, 8, 0, 8)
    }

    private fun button(value: String) = Button(this).apply {
        text = value
        textSize = 12f
        isAllCaps = false
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = rounded(0xFF26354B.toInt())
    }

    private fun rounded(color: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = 18f
            setStroke(1, 0xFF39465A.toInt())
        }

    private fun space(height: Int) =
        View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, height)
        }
}
