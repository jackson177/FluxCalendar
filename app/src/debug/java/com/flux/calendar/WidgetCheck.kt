package com.flux.calendar

import android.app.Activity
import android.os.Bundle
import android.widget.FrameLayout
import android.view.Gravity

class WidgetCheck : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val frame = FrameLayout(this)
        val scale = resources.displayMetrics.density
        val params = FrameLayout.LayoutParams((326 * scale).toInt(), (150 * scale).toInt(), Gravity.CENTER)
        frame.addView(AgendaWidget.views(this).apply(this, frame), params)
        setContentView(frame)
    }
}
