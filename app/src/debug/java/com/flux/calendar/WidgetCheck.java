package com.flux.calendar;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
public class WidgetCheck extends Activity {
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        FrameLayout frame=new FrameLayout(this);
        float scale=getResources().getDisplayMetrics().density;
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams((int)(326*scale),(int)(150*scale),17);
        frame.addView(AgendaWidget.Companion.views(this).apply(this,frame),p);
        setContentView(frame);
    }
}
