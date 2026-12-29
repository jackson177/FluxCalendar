package com.flux.calendar

import android.app.Activity
import android.os.Bundle
import android.widget.*

class WidgetCheck : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val layout = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        fun dp(n:Int)=(resources.displayMetrics.density*n).toInt()
        fun addRow(h:Int,vararg views:RemoteViews){
            val row=LinearLayout(this)
            views.forEach { remote ->
                val params=LinearLayout.LayoutParams(0,dp(h),1f)
                params.setMargins(dp(4),dp(4),dp(4),dp(4))
                row.addView(remote.apply(this,row),params)
            }
            layout.addView(row)
        }
        addRow(130,SquareTile().render(this),HijriTile().render(this))
        addRow(64,PillTile().render(this))
        addRow(90,BriefTile().render(this))
        addRow(95,RamadanTile().render(this))
        addRow(124,AgendaWidget.views(this))
        addRow(134,TasksTile().render(this))
        addRow(320,MonthTile().render(this))
        setContentView(ScrollView(this).apply{addView(layout)})
    }
}
