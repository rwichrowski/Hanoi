package com.diligentia.hanoi

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/**
 * Plansza wieży Hanoi. Trzymane są trzy paliki (peg), każdy jako lista rozmiarów
 * krążków od dołu (większy) do góry (mniejszy). Sterowanie: dotknięcie palika
 * podnosi górny krążek, kolejne dotknięcie palika docelowego próbuje go położyć.
 */
class HanoiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** Zdarzenia gry przekazywane do aktywności. */
    interface Listener {
        fun onMove(moveCount: Int)
        fun onWin(moveCount: Int, optimalMoves: Int)
        fun onInvalidMove()
    }

    var listener: Listener? = null

    var numDisks: Int = 3
        private set

    /** Trzy paliki; index 0 = lewy, 2 = prawy. Bottom-of-stack na początku listy. */
    private val pegs = Array(3) { ArrayList<Int>() }

    private var selectedPeg: Int = -1
    var moveCount: Int = 0
        private set
    private var solved = false

    private val pegPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8D6E63") }
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5D4037") }
    private val diskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val diskStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#33000000")
        strokeWidth = 2f
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#FFC107")
        strokeWidth = 6f
    }

    private val rect = RectF()

    init {
        setup(numDisks)
    }

    /** Resetuje grę z podaną liczbą krążków (3..8). */
    fun setup(disks: Int) {
        numDisks = disks.coerceIn(3, 8)
        for (p in pegs) p.clear()
        // Wszystkie krążki na lewym paliku, od największego (numDisks) do najmniejszego (1).
        for (size in numDisks downTo 1) pegs[0].add(size)
        selectedPeg = -1
        moveCount = 0
        solved = false
        invalidate()
        listener?.onMove(moveCount)
    }

    fun optimalMoves(): Int = (1 shl numDisks) - 1

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return true
        if (solved) return true

        val peg = pegAtX(event.x)
        if (peg < 0) return true

        if (selectedPeg == -1) {
            // Podnoszenie krążka — tylko z niepustego palika.
            if (pegs[peg].isNotEmpty()) {
                selectedPeg = peg
                invalidate()
            }
        } else if (peg == selectedPeg) {
            // Ponowne dotknięcie tego samego palika = odłożenie (anulowanie).
            selectedPeg = -1
            invalidate()
        } else {
            tryMove(selectedPeg, peg)
        }
        return true
    }

    private fun tryMove(from: Int, to: Int) {
        val moving = pegs[from].last()
        val target = pegs[to].lastOrNull()
        if (target != null && moving > target) {
            // Większy na mniejszy — ruch niedozwolony.
            selectedPeg = -1
            invalidate()
            listener?.onInvalidMove()
            return
        }
        pegs[from].removeAt(pegs[from].size - 1)
        pegs[to].add(moving)
        selectedPeg = -1
        moveCount++
        invalidate()
        listener?.onMove(moveCount)

        // Wygrana: wszystkie krążki na paliku innym niż startowy (0).
        if (pegs[1].size == numDisks || pegs[2].size == numDisks) {
            solved = true
            listener?.onWin(moveCount, optimalMoves())
        }
    }

    /** Zwraca index palika dla współrzędnej x, lub -1. */
    private fun pegAtX(x: Float): Int {
        val third = width / 3f
        return when {
            x < third -> 0
            x < 2 * third -> 1
            x <= width -> 2
            else -> -1
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w == 0f || h == 0f) return

        val baseHeight = h * 0.06f
        val baseTop = h - baseHeight
        // Podstawa
        canvas.drawRect(0f, baseTop, w, h, basePaint)

        val pegWidth = w * 0.02f
        val pegHeight = h * 0.62f
        val pegTop = baseTop - pegHeight
        val slotWidth = w / 3f

        // Wymiary krążków
        val maxDiskWidth = slotWidth * 0.86f
        val minDiskWidth = slotWidth * 0.30f
        val diskHeight = min(pegHeight / (numDisks + 1f), baseHeight * 1.6f)
        val corner = diskHeight * 0.35f

        for (i in 0 until 3) {
            val cx = slotWidth * i + slotWidth / 2f
            // Słupek
            rect.set(cx - pegWidth / 2f, pegTop, cx + pegWidth / 2f, baseTop)
            canvas.drawRoundRect(rect, pegWidth / 2f, pegWidth / 2f, pegPaint)

            // Krążki na paliku
            val stack = pegs[i]
            for (level in stack.indices) {
                val size = stack[level]
                // Jeśli to wybrany palik, górny krążek jest "podniesiony".
                val lifted = (i == selectedPeg && level == stack.size - 1)
                val frac = (size - 1f) / (numDisks - 1f).coerceAtLeast(1f)
                val diskW = minDiskWidth + (maxDiskWidth - minDiskWidth) * frac

                val bottom: Float
                if (lifted) {
                    // Unosimy krążek nad palik
                    bottom = pegTop - diskHeight * 0.3f
                    rect.set(cx - diskW / 2f, bottom - diskHeight, cx + diskW / 2f, bottom)
                } else {
                    bottom = baseTop - diskHeight * level
                    rect.set(cx - diskW / 2f, bottom - diskHeight, cx + diskW / 2f, bottom)
                }

                diskPaint.color = colorForSize(size)
                canvas.drawRoundRect(rect, corner, corner, diskPaint)
                canvas.drawRoundRect(rect, corner, corner, diskStroke)
            }

            // Podświetlenie wybranego palika
            if (i == selectedPeg) {
                rect.set(slotWidth * i + 6f, pegTop - diskHeight * 1.5f, slotWidth * (i + 1) - 6f, h - 4f)
                canvas.drawRoundRect(rect, 16f, 16f, highlightPaint)
            }
        }
    }

    /** Kolor krążka zależny od rozmiaru (gradient barwy). */
    private fun colorForSize(size: Int): Int {
        val hue = 360f * (size - 1) / numDisks
        return Color.HSVToColor(floatArrayOf(hue, 0.65f, 0.9f))
    }
}
