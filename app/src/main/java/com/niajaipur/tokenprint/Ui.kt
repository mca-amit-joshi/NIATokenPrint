package com.niajaipur.tokenprint

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

object Ui {
    val G1: Int = Color.parseColor("#0F4C45")
    val G2: Int = Color.parseColor("#1B8A55")
    val BG: Int = Color.parseColor("#EEF3F1")

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density).toInt()

    fun rounded(c: Context, color: Int, radiusDp: Int, stroke: Int = 0): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        if (stroke != 0) g.setStroke(dp(c, 1), stroke)
        return g
    }

    fun params(c: Context, top: Int = 0): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(c, top)
        return lp
    }

    fun button(c: Context, t: String, primary: Boolean = true, onClick: () -> Unit): Button {
        val b = Button(c)
        b.text = t
        b.isAllCaps = false
        b.textSize = 15f
        b.typeface = Typeface.DEFAULT_BOLD
        b.setTextColor(if (primary) Color.WHITE else G2)
        b.background = rounded(c, if (primary) G2 else Color.WHITE, 12, G2)
        b.stateListAnimator = null
        b.setOnClickListener { onClick() }
        return b
    }

    fun card(c: Context, title: String?): LinearLayout {
        val l = LinearLayout(c)
        l.orientation = LinearLayout.VERTICAL
        l.background = rounded(c, Color.WHITE, 16)
        l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 16))
        l.elevation = dp(c, 3).toFloat()
        if (title != null) {
            val t = TextView(c)
            t.text = title
            t.textSize = 17f
            t.typeface = Typeface.DEFAULT_BOLD
            t.setTextColor(G1)
            t.setPadding(0, 0, 0, dp(c, 8))
            l.addView(t)
        }
        return l
    }

    fun label(c: Context, t: String): TextView {
        val v = TextView(c)
        v.text = t
        v.textSize = 13f
        v.setTextColor(Color.parseColor("#555555"))
        v.setPadding(0, dp(c, 10), 0, dp(c, 4))
        return v
    }

    fun edit(c: Context, hint: String): EditText {
        val e = EditText(c)
        e.hint = hint
        e.textSize = 15f
        e.background = rounded(c, Color.parseColor("#FBFCFD"), 8, Color.parseColor("#D5DBE0"))
        e.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10))
        return e
    }

    fun logoView(c: Context, size: Int): ImageView {
        val iv = ImageView(c)
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.OVAL
        bg.setColor(Color.WHITE)
        iv.background = bg
        iv.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4))
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        iv.setImageBitmap(Logo.get(c))
        iv.layoutParams = LinearLayout.LayoutParams(dp(c, size), dp(c, size))
        return iv
    }

    fun header(c: Context, title: String, sub: String): LinearLayout {
        val h = LinearLayout(c)
        h.orientation = LinearLayout.HORIZONTAL
        h.gravity = Gravity.CENTER_VERTICAL
        h.background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#0C5A4A"), G1))
        h.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14))
        h.elevation = dp(c, 4).toFloat()
        h.addView(logoView(c, 48))
        val col = LinearLayout(c)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(c, 12), 0, 0, 0)
        val t = TextView(c)
        t.text = title
        t.textSize = 18f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(Color.WHITE)
        val s = TextView(c)
        s.text = sub
        s.textSize = 12f
        s.setTextColor(Color.parseColor("#CFE8DC"))
        col.addView(t)
        col.addView(s)
        h.addView(col)
        return h
    }
}
