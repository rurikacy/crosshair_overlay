package com.uvi.crosshair_overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.graphics.BlurMaskFilter

/**
 * 悬浮准星绘制 View。
 * 全屏透明 View，以屏幕中心为原点绘制 8 种样式。
 * 发光效果：离屏 Bitmap + BlurMaskFilter，局部渲染，避免全屏软件绘制。
 */
class CrosshairView(context: Context) : View(context) {

    var settings: CrosshairSettings = CrosshairSettings()
        set(value) {
            if (field == value && bitmap != null) return
            val movedOnly = bitmap != null &&
                field.copy(offsetX = value.offsetX, offsetY = value.offsetY) == value
            field = value
            if (!movedOnly) bitmap = render()
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var bitmap: Bitmap? = null

    override fun onDraw(canvas: Canvas) {
        val image = bitmap ?: return
        val cx = width / 2f + settings.offsetX
        val cy = height / 2f + settings.offsetY
        canvas.drawBitmap(image, cx - image.width / 2f, cy - image.height / 2f, null)
    }

    // 每个准星视图缓存自己的绘制结果，滚动或微调位置时无需重新生成位图。
    private fun render(): Bitmap? {
        val density = resources.displayMetrics.density
        val s = settings

        val alpha = (255f * s.opacity).toInt().coerceIn(0, 255)
        val color = (s.color and 0x00FFFFFF) or (alpha shl 24)
        val sizePx = (s.size * density)
        val glowR = if (s.glowEnabled) s.glowStrength / 100f * 28f * density else 0f
        if (sizePx <= 0f) return null

        val pad = glowR + 6f * density
        val span = sizePx * 0.7f
        val w = ((span + pad) * 2f).toInt()
        val h = ((span + pad) * 2f).toInt()

        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        val bc = Canvas(bitmap)

        paint.reset()
        paint.isAntiAlias = true
        paint.color = color
        paint.strokeWidth = (s.strokeWidth * density).coerceAtMost(sizePx * 0.4f)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND

        bc.translate(w / 2f, h / 2f)

        // 发光层：先模糊绘制一层
        if (glowR > 0f) {
            paint.maskFilter = BlurMaskFilter(glowR, BlurMaskFilter.Blur.NORMAL)
            drawCrosshair(bc, sizePx)
            paint.maskFilter = null
        }
        // 实心层：清晰绘制覆盖
        drawCrosshair(bc, sizePx)

        return bitmap
    }

    /** 以 (0,0) 为中心绘制当前样式的准星 */
    private fun drawCrosshair(c: Canvas, s: Float) {
        val style = settings.style
        val t = paint.strokeWidth
        when (style) {
            CrosshairSettings.STYLE_DOT -> drawDot(c, s, t)
            CrosshairSettings.STYLE_CROSS -> drawCross(c, s, t)
            CrosshairSettings.STYLE_CROSS_GAP -> drawCrossGap(c, s, t)
            CrosshairSettings.STYLE_T -> drawT(c, s, t)
            CrosshairSettings.STYLE_CIRCLE_DOT -> drawCircleDot(c, s, t)
            CrosshairSettings.STYLE_CIRCLE_CROSS -> drawCircleCross(c, s, t)
            CrosshairSettings.STYLE_BRACKETS -> drawBrackets(c, s, t)
            CrosshairSettings.STYLE_DIAMOND -> drawDiamond(c, s, t)
            else -> drawCrossGap(c, s, t)
        }
    }

    private fun drawDot(c: Canvas, s: Float, t: Float) {
        paint.style = Paint.Style.FILL
        c.drawCircle(0f, 0f, s * 0.10f, paint)
        paint.style = Paint.Style.STROKE
    }

    private fun drawCross(c: Canvas, s: Float, t: Float) {
        paint.style = Paint.Style.FILL
        val half = s * 0.48f
        c.drawRect(RectF(-t / 2f, -half, t / 2f, half), paint)
        c.drawRect(RectF(-half, -t / 2f, half, t / 2f), paint)
        paint.style = Paint.Style.STROKE
    }

    // 圆头和描边各向外延伸半个线宽，向内补偿以固定外边界。
    private fun inset(s: Float, t: Float) = (t - s * 0.1f) / 2f

    private fun drawCrossGap(c: Canvas, s: Float, t: Float) {
        val len = s * 0.38f - inset(s, t)
        val gap = s * 0.26f
        c.drawLine(gap, 0f, gap + len, 0f, paint)                       // 右
        c.drawLine(-gap, 0f, -gap - len, 0f, paint)                     // 左
        c.drawLine(0f, gap, 0f, gap + len, paint)                       // 下
        c.drawLine(0f, -gap, 0f, -gap - len, paint)                     // 上
    }

    private fun drawT(c: Canvas, s: Float, t: Float) {
        val half = s * 0.42f - inset(s, t)
        c.drawLine(-half, -half, half, -half, paint)                    // 顶部横线
        c.drawLine(0f, -half, 0f, half, paint)                          // 竖线
    }

    private fun drawCircleDot(c: Canvas, s: Float, t: Float) {
        c.drawCircle(0f, 0f, s * 0.42f - inset(s, t), paint)                          // 外环
        paint.style = Paint.Style.FILL
        c.drawCircle(0f, 0f, s * 0.07f, paint)                          // 中心点
        paint.style = Paint.Style.STROKE
    }

    private fun drawCircleCross(c: Canvas, s: Float, t: Float) {
        c.drawCircle(0f, 0f, s * 0.42f - inset(s, t), paint)                          // 外环
        val len = s * 0.34f - inset(s, t)
        val gap = s * 0.10f
        c.drawLine(gap, 0f, gap + len, 0f, paint)
        c.drawLine(-gap, 0f, -gap - len, 0f, paint)
        c.drawLine(0f, gap, 0f, gap + len, paint)
        c.drawLine(0f, -gap, 0f, -gap - len, paint)
    }

    private fun drawBrackets(c: Canvas, s: Float, t: Float) {
        val r = s * 0.36f - inset(s, t)
        val arm = s * 0.16f
        // 左上
        c.drawLine(-r - arm, -r, -r, -r, paint)
        c.drawLine(-r, -r, -r, -r - arm, paint)
        // 右上
        c.drawLine(r + arm, -r, r, -r, paint)
        c.drawLine(r, -r, r, -r - arm, paint)
        // 左下
        c.drawLine(-r - arm, r, -r, r, paint)
        c.drawLine(-r, r, -r, r + arm, paint)
        // 右下
        c.drawLine(r + arm, r, r, r, paint)
        c.drawLine(r, r, r, r + arm, paint)
    }

    private fun drawDiamond(c: Canvas, s: Float, t: Float) {
        val r = s * 0.44f - inset(s, t)
        val p = android.graphics.Path()
        p.moveTo(0f, -r)
        p.lineTo(r, 0f)
        p.lineTo(0f, r)
        p.lineTo(-r, 0f)
        p.close()
        c.drawPath(p, paint)
    }
}
