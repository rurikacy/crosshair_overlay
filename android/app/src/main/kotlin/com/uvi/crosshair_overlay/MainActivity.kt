package com.uvi.crosshair_overlay

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.widget.LinearLayout.LayoutParams
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var settings: CrosshairSettings
    private lateinit var cards: LinearLayout
    private lateinit var permission: LinearLayout
    private lateinit var status: TextView
    private lateinit var toggle: TextView
    private lateinit var thickness: SeekBar
    private val previews = mutableListOf<CrosshairView>()
    private val swatches = mutableMapOf<Int, TextView>()
    private val accent = 0xFF86E6B6.toInt()
    private val muted = 0xFFBFC7C5.toInt()
    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = CrosshairSettings.load(this)
        setContentView(R.layout.activity_main)
        cards = findViewById(R.id.cards)
        buildStatus()
        buildStyles()
        buildColors()
        buildAppearance()
        buildGlow()
        card("使用说明").addView(label(
            "1. 授权「显示在其他应用上层」权限。\n" +
            "2. 下拉通知栏，添加「准星开关」磁贴。\n" +
            "3. 点击磁贴或通知按钮即可显示或隐藏准星。\n" +
            "4. 触控穿透准星，位置和外观自动保存。\n" +
            "5. 点击通知中的「退出」停止服务。"
        ).apply { setLineSpacing(dp(5).toFloat(), 1f) })
        refreshPreviews()
        if (Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(CrosshairOverlayService.ACTION_TILE_STATE)
        val flags = if (Build.VERSION.SDK_INT >= 33) RECEIVER_NOT_EXPORTED else 0
        registerReceiver(stateReceiver, filter, flags)
    }

    override fun onStop() {
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (Settings.canDrawOverlays(this) && !CrosshairOverlayService.serviceActive) {
            startOverlayService(CrosshairOverlayService.ACTION_IDLE)
        }
    }

    private fun startOverlayService(action: String) {
        startForegroundService(Intent(this, CrosshairOverlayService::class.java).setAction(action))
    }

    private fun refreshStatus() {
        val granted = Settings.canDrawOverlays(this)
        permission.visibility = if (granted) View.GONE else View.VISIBLE
        val running = CrosshairOverlayService.isRunning
        status.text = if (running) "●  准星悬浮窗运行中" else "○  准星未开启"
        status.setTextColor(if (running) accent else muted)
        toggle.text = if (running) "关闭准星" else "开启准星"
        toggle.isEnabled = granted
        toggle.alpha = if (granted) 1f else 0.45f
    }

    private fun buildStatus() = with(card("运行状态")) {
        permission = row()
        permission.addView(label("需要「显示在其他应用上层」权限才能显示准星"), weight())
        permission.addView(button("去授权") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        status = label("")
        toggle = button("") {
            if (CrosshairOverlayService.isRunning) {
                stopService(Intent(this@MainActivity, CrosshairOverlayService::class.java))
            } else {
                startOverlayService(CrosshairOverlayService.ACTION_SHOW)
            }
        }.apply {
            background = rounded(accent, 24)
            setTextColor(0xFF073826.toInt())
            setPadding(dp(20), 0, dp(20), 0)
        }
        row().apply {
            addView(status, weight())
            addView(toggle)
        }
        val metrics = DisplayMetrics()
        if (Build.VERSION.SDK_INT >= 30) {
            val bounds = windowManager.currentWindowMetrics.bounds
            metrics.widthPixels = bounds.width()
            metrics.heightPixels = bounds.height()
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
        }
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        val ratio = (90f * maxOf(w, h) / minOf(w, h)).roundToInt() / 10f
        val aspect = when (ratio) {
            13.5f -> "3:2"
            ratio.toInt().toFloat() -> "${ratio.toInt()}:9"
            else -> "$ratio:9"
        }
        addView(label("分辨率  $w × $h     比例  $aspect     密度  ${resources.displayMetrics.density}x", 12).apply {
            setPadding(0, dp(12), 0, 0)
        })
    }

    private fun update(next: CrosshairSettings) {
        val old = settings
        settings = next
        next.save(this)
        CrosshairOverlayService.instance?.applySettings(next)
        if (old.style != next.style || old.color != next.color || old.strokeWidth != next.strokeWidth ||
            old.glowEnabled != next.glowEnabled || old.glowStrength != next.glowStrength
        ) refreshPreviews()
    }

    private fun buildStyles() {
        val card = card("准星样式")
        val names = listOf("实心点", "实心十字", "中空十字", "T 字型", "圆环+点", "圆环+十字", "四角括号", "菱形")
        for (group in CrosshairSettings.STYLES.indices.chunked(4)) {
            val row = card.row()
            for (index in group) {
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(0, 0, 0, dp(6))
                    setOnClickListener { update(settings.copy(style = CrosshairSettings.STYLES[index])) }
                }
                val preview = CrosshairView(this)
                previews.add(preview)
                tile.addView(preview, LayoutParams(MATCH_PARENT, dp(52)))
                tile.addView(label(names[index], 11).apply { gravity = Gravity.CENTER })
                row.addView(tile, weight().apply { setMargins(dp(3), dp(4), dp(3), dp(4)) })
            }
        }
    }

    private fun refreshPreviews() {
        thickness.isEnabled = settings.style != CrosshairSettings.STYLE_DOT
        previews.forEachIndexed { i, preview ->
            val style = CrosshairSettings.STYLES[i]
            val selected = settings.style == style
            val tile = preview.parent as LinearLayout
            tile.isSelected = selected
            tile.background = if (selected) rounded(0xFF104C38.toInt(), 12, accent)
                else rounded(0xFF26292E.toInt(), 12, 0xFF393D43.toInt())
            preview.settings = settings.copy(style = style, size = 28f, opacity = 1f,
                strokeWidth = settings.strokeWidth * 0.7f, offsetX = 0, offsetY = 0)
        }
        swatches.forEach { (color, view) ->
            view.isSelected = color == settings.color
            view.text = if (view.isSelected) "✓" else ""
        }
    }

    private fun buildColors() {
        val card = card("准星颜色")
        val palette = card.row()
        val hsv = FloatArray(3)
        Color.colorToHSV(settings.color, hsv)
        val sliders = listOf("色调 H", "饱和度 S", "明度 V").mapIndexed { index, name ->
            val scale = if (index == 0) 1 else 100
            card.slider(name, 0, if (index == 0) 360 else 100, (hsv[index] * scale).roundToInt()) {
                hsv[index] = it.toFloat() / scale
                update(settings.copy(color = Color.HSVToColor(hsv)))
            }
        }
        for (hex in listOf("00FF9E", "FF3B3B", "00D0FF", "FFD500", "FFFFFF", "FF6BFF", "00FF00", "FF7F00")) {
            val color = Color.parseColor("#$hex")
            val swatch = label("", 18).apply {
                gravity = Gravity.CENTER
                contentDescription = "#$hex"
                background = rounded(color, 20)
                setTextColor(Color.BLACK)
                setOnClickListener {
                    Color.colorToHSV(color, hsv)
                    sliders.forEachIndexed { i, bar ->
                        bar.progress = (hsv[i] * if (i == 0) 1 else 100).roundToInt()
                    }
                    update(settings.copy(color = color))
                }
            }
            swatches[color] = swatch
            val cell = FrameLayout(this)
            cell.addView(swatch, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER))
            palette.addView(cell, LayoutParams(0, dp(44), 1f))
        }
    }

    private fun buildAppearance() = with(card("大小与透明度")) {
        val size = button(getString(R.string.dp_value, settings.size.roundToInt())) { editSize() }
        sizeBar = slider("大小", 0, 120, settings.size.roundToInt(), size) {
            size.text = getString(R.string.dp_value, it)
            update(settings.copy(size = it.toFloat()))
        }
        val width = label(getString(R.string.width_value, settings.strokeWidth))
        thickness = slider("线条粗细", 1, 24, (settings.strokeWidth * 2).roundToInt(), width) {
            width.text = getString(R.string.width_value, it / 2f)
            update(settings.copy(strokeWidth = it / 2f))
        }
        val opacity = label(getString(R.string.percent_value, (settings.opacity * 100).roundToInt()))
        slider("透明度", 0, 100, (settings.opacity * 100).roundToInt(), opacity) {
            opacity.text = getString(R.string.percent_value, it)
            update(settings.copy(opacity = it / 100f))
        }
    }

    private lateinit var sizeBar: SeekBar

    private fun editSize() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            setText(getString(R.string.number_value, settings.size.roundToInt()))
            selectAll()
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("准星大小（dp）")
            .setMessage("请输入 0 到 120 的整数，设为 0 时隐藏准星。")
            .setView(FrameLayout(this).apply {
                setPadding(dp(24), 0, dp(24), 0)
                addView(input)
            })
            .setNegativeButton("取消", null)
            .setPositiveButton("确定", null)
            .show()
        val confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        confirm.setOnClickListener {
            val value = input.text.toString().toIntOrNull()
            if (value == null || value !in 0..120) {
                input.error = "请输入 0 到 120 的整数"
            } else {
                if (sizeBar.progress == value) update(settings.copy(size = value.toFloat()))
                else sizeBar.progress = value
                dialog.dismiss()
            }
        }
        input.setOnEditorActionListener { _, _, _ -> confirm.performClick() }
        input.requestFocus()
        input.post { getSystemService(InputMethodManager::class.java).showSoftInput(input, 0) }
    }

    private fun buildGlow() = with(card("发光效果")) {
        addView(Switch(this@MainActivity).apply {
            text = "启用发光"
            textSize = 14f
            minHeight = dp(44)
            isChecked = settings.glowEnabled
            setOnCheckedChangeListener { _, enabled -> update(settings.copy(glowEnabled = enabled)) }
        })
        val strength = label(settings.glowStrength.toString())
        slider("强度", 0, 100, settings.glowStrength, strength) {
            strength.text = getString(R.string.number_value, it)
            update(settings.copy(glowStrength = it))
        }
        addView(View(this@MainActivity).apply { setBackgroundColor(0xFF393D43.toInt()) },
            LayoutParams(MATCH_PARENT, dp(1)).apply { topMargin = dp(8) })
        val heading = row()
        heading.addView(label("偏移调整", 15), weight())
        addView(label("向右、向下为正，点击 − / + 微调 1 px", 12))
        val x = offset("水平", settings.offsetX) { update(settings.copy(offsetX = it)) }
        val y = offset("垂直", settings.offsetY) { update(settings.copy(offsetY = it)) }
        heading.addView(button("恢复居中") { x.progress = 0; y.progress = 0 })
    }

    private fun LinearLayout.offset(name: String, initial: Int, change: (Int) -> Unit): SeekBar {
        val value = label(getString(R.string.px_value, initial))
        val bar = slider(name, -100, 100, initial, value) {
            value.text = getString(R.string.px_value, it)
            change(it)
        }
        val row = bar.parent as LinearLayout
        for (step in listOf(-1, 1)) {
            val btn = button(if (step < 0) "−" else "+") { bar.progress += step }
            btn.contentDescription = name + if (step < 0) "减小" else "增大"
            btn.textSize = 21f
            row.addView(btn, if (step < 0) 1 else 3, LayoutParams(dp(36), dp(44)))
        }
        return bar
    }

    private fun LinearLayout.slider(name: String, low: Int, high: Int, initial: Int,
                                    value: TextView? = null, change: (Int) -> Unit): SeekBar {
        val row = row()
        row.addView(label(name), LayoutParams(dp(if (low < 0) 34 else 62), WRAP_CONTENT))
        val bar = SeekBar(this@MainActivity).apply {
            contentDescription = name
            min = low
            max = high
            progress = initial
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    // 预设颜色会同步三个 HSV 滑块，避免写回取整后的颜色。
                    if (fromUser || value != null) change(progress)
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }
        row.addView(bar, LayoutParams(0, dp(46), 1f))
        if (value != null) {
            value.gravity = Gravity.CENTER
            row.addView(value, LayoutParams(dp(60), dp(44)))
        }
        return bar
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
    private fun weight() = LayoutParams(0, WRAP_CONTENT, 1f)

    private fun rounded(color: Int, radius: Int, border: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), border)
        }

    private fun label(title: String, size: Int = 14) = TextView(this).apply {
        text = title
        textSize = size.toFloat()
        setTextColor(muted)
    }

    private fun button(title: String, action: () -> Unit) = label(title).apply {
        gravity = Gravity.CENTER
        minHeight = dp(44)
        minWidth = dp(60)
        setTextColor(accent)
        setOnClickListener { action() }
    }

    private fun LinearLayout.row() = LinearLayout(this@MainActivity).also {
        it.gravity = Gravity.CENTER_VERTICAL
        addView(it, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun card(title: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(16), dp(14), dp(14))
        background = rounded(0xFF1C1F24.toInt(), 16, 0xFF32363D.toInt())
        addView(label(title, 15).apply {
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        })
        cards.addView(this, LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12) })
    }
}
