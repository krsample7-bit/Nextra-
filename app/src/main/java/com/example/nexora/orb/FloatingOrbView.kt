package com.example.nexora.orb

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.nexora.voice.VoiceUiState
import kotlin.math.abs

class JarvisOrbCoreView(context: Context) : View(context) {

    private var voiceState: VoiceUiState = VoiceUiState.Idle
    private var animPhase: Float = 0f

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 2600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animPhase = it.animatedValue as Float
            invalidate()
        }
    }

    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.5f)
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
    }
    private val arcRect = RectF()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    fun updateState(state: VoiceUiState) {
        voiceState = state
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = (minOf(width, height) / 2f) - dp(4f)
        if (radius <= 0f) return

        val accentColor = when (voiceState) {
            is VoiceUiState.Listening -> Color.parseColor("#00E5FF")
            is VoiceUiState.Processing -> Color.parseColor("#64F4FF")
            is VoiceUiState.Speaking -> Color.parseColor("#2979FF")
            is VoiceUiState.Error -> Color.parseColor("#FF5252")
            VoiceUiState.Paused, VoiceUiState.Muted -> Color.parseColor("#FFB300")
            VoiceUiState.Idle -> Color.parseColor("#00B0FF")
        }

        val pulse = 0.85f + 0.15f * kotlin.math.sin(Math.toRadians(animPhase.toDouble())).toFloat()

        // Dark space backing
        corePaint.color = Color.parseColor("#EE050B16")
        canvas.drawCircle(cx, cy, radius, corePaint)

        // Outer holographic ring
        ringPaint.color = Color.argb((170 * pulse).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawCircle(cx, cy, radius * 0.90f, ringPaint)

        // Inner energy core
        corePaint.color = Color.argb(
            if (voiceState is VoiceUiState.Listening || voiceState is VoiceUiState.Speaking) 210 else 140,
            Color.red(accentColor),
            Color.green(accentColor),
            Color.blue(accentColor)
        )
        val coreScale = when (val s = voiceState) {
            is VoiceUiState.Listening -> 0.42f + (s.rmsDb / 45f)
            is VoiceUiState.Speaking -> 0.44f + 0.10f * pulse
            else -> 0.36f * pulse
        }
        canvas.drawCircle(cx, cy, radius * coreScale, corePaint)

        // Rotating arc for Processing / Listening
        if (voiceState is VoiceUiState.Processing || voiceState is VoiceUiState.Listening) {
            arcPaint.color = Color.parseColor("#00E5FF")
            val r = radius * 0.72f
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(arcRect, animPhase, 110f, false, arcPaint)
            canvas.drawArc(arcRect, animPhase + 180f, 80f, false, arcPaint)
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

@SuppressLint("ViewConstructor")
class FloatingOrbContainerView(
    context: Context,
    private val onMoveBy: (dx: Int, dy: Int) -> Unit,
    private val onListenClick: () -> Unit,
    private val onPauseResumeClick: () -> Unit,
    private val onOpenAppClick: () -> Unit,
    private val onCloseClick: () -> Unit
) : FrameLayout(context) {

    private val orbView: JarvisOrbCoreView
    private val panelLayout: LinearLayout
    private val statusLabel: TextView
    private val pauseButton: Button
    private var isExpanded = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    init {
        val orbSize = dpInt(62f)
        orbView = JarvisOrbCoreView(context).apply {
            layoutParams = LayoutParams(orbSize, orbSize)
        }

        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#F20B1528"))
            setStroke(dpInt(1.2f), Color.parseColor("#00E5FF"))
            cornerRadius = dp(18f)
        }

        statusLabel = TextView(context).apply {
            text = "NEXORA প্রস্তুত"
            setTextColor(Color.parseColor("#EAF4FF"))
            textSize = 13f
            setPadding(0, 0, 0, dpInt(8f))
        }

        val listenBtn = createCompactButton("শুনুন", "#00E5FF", "#050B16") {
            onListenClick()
        }
        pauseButton = createCompactButton("বিরতি", "#1E365D", "#EAF4FF") {
            onPauseResumeClick()
        }
        val openBtn = createCompactButton("NEXORA", "#2979FF", "#EAF4FF") {
            onOpenAppClick()
        }
        val minBtn = createCompactButton("ছোট করুন", "#11203B", "#98B0D1") {
            setExpanded(false)
        }
        val closeBtn = createCompactButton("বন্ধ", "#4A151B", "#FF8A80") {
            onCloseClick()
        }

        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(listenBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dpInt(6f)
            })
            addView(pauseButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dpInt(6f), 0, 0)
            addView(openBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dpInt(4f)
            })
            addView(minBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dpInt(4f)
            })
            addView(closeBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }

        panelLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dpInt(12f), dpInt(10f), dpInt(12f), dpInt(10f))
            visibility = View.GONE
            layoutParams = LayoutParams(dpInt(240f), LayoutParams.WRAP_CONTENT)
            addView(statusLabel)
            addView(row1)
            addView(row2)
        }

        addView(orbView)
        addView(panelLayout)

        orbView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    lastTouchX = event.rawX
                    lastTouchY = event.rawY
                    isDragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val totalDx = event.rawX - initialTouchX
                    val totalDy = event.rawY - initialTouchY
                    if (!isDragging && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        val stepDx = (event.rawX - lastTouchX).toInt()
                        val stepDy = (event.rawY - lastTouchY).toInt()
                        lastTouchX = event.rawX
                        lastTouchY = event.rawY
                        onMoveBy(stepDx, stepDy)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        setExpanded(!isExpanded)
                    }
                    true
                }
                else -> false
            }
        }
    }

    fun updateVoiceState(state: VoiceUiState, isPaused: Boolean, statusOverride: String? = null) {
        orbView.updateState(state)
        pauseButton.text = if (isPaused) "চালু" else "বিরতি"
        statusLabel.text = statusOverride ?: when (state) {
            is VoiceUiState.Listening -> state.partialText.ifBlank { "শুনছি... বাংলায় বলুন" }
            is VoiceUiState.Processing -> "প্রক্রিয়াকরণ: ${state.transcript}"
            is VoiceUiState.Speaking -> "NEXORA: ${state.text}"
            is VoiceUiState.Error -> state.messageBn
            VoiceUiState.Paused -> "ভয়েস বিরতিতে আছে"
            VoiceUiState.Muted -> "মাইক্রোফোন মিউট করা"
            VoiceUiState.Idle -> "NEXORA প্রস্তুত"
        }
    }

    private fun setExpanded(expanded: Boolean) {
        isExpanded = expanded
        orbView.visibility = if (expanded) View.GONE else View.VISIBLE
        panelLayout.visibility = if (expanded) View.VISIBLE else View.GONE
    }

    private fun createCompactButton(
        label: String,
        bgHex: String,
        fgHex: String,
        onClick: () -> Unit
    ): Button {
        return Button(context).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(fgHex))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = dp(10f)
            }
            setPadding(dpInt(6f), dpInt(4f), dpInt(6f), dpInt(4f))
            minHeight = dpInt(36f)
            minimumHeight = dpInt(36f)
            setOnClickListener { onClick() }
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    private fun dpInt(v: Float): Int = dp(v).toInt()
}
