package com.flux.calendar;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
import android.view.View;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.json.*;

public class AgendaWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){refresh(c);}
    static void refresh(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        ComponentName name=new ComponentName(c,AgendaWidget.class);
        if(manager.getAppWidgetIds(name).length!=0) manager.updateAppWidget(name,views(c));
    }
    static boolean contains(JSONArray list,String s){
        if(list!=null)for(int n=0;n<list.length();n++)if(s.equals(list.optString(n)))return true;
        return false;
    }
    static boolean occurs(JSONObject row,LocalDate day)throws JSONException{
        String s=day.toString(),until=row.optString("until");
        LocalDate first=LocalDate.parse(row.getString("date"));
        if(day.isBefore(first)||(!until.isEmpty()&&s.compareTo(until)>0)||contains(row.optJSONArray("skip"),s)||contains(row.optJSONArray("done"),s))return false;
        if(first.equals(day))return true;
        switch(row.optInt("freq")){
            case 1:return true;
            case 2:return day.getDayOfWeek().getValue()<=5;
            case 3:return first.getDayOfWeek()==day.getDayOfWeek();
            case 4:return first.getDayOfMonth()==day.getDayOfMonth();
            case 5:return MonthDay.from(first).equals(MonthDay.from(day));
            default:return false;
        }
    }
    static RemoteViews views(Context c){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.agenda);
        LocalDate today=LocalDate.now();
        v.setTextViewText(R.id.weekday,today.format(DateTimeFormatter.ofPattern("EEE",Locale.US)));
        v.setTextViewText(R.id.month,today.format(DateTimeFormatter.ofPattern("MMM",Locale.US)).toUpperCase(Locale.US));
        v.setTextViewText(R.id.day,""+today.getDayOfMonth());
        v.setViewVisibility(R.id.when2,View.GONE);
        v.setViewVisibility(R.id.what2,View.GONE);
        v.setTextViewText(R.id.when1,"Next 7 days");
        v.setTextViewText(R.id.what1,"No upcoming plans");
        try{
            JSONArray a=new JSONArray(c.getSharedPreferences("reminders",0).getString("widget","[]"));
            int count=0;
            DateTimeFormatter fmt=DateTimeFormatter.ofPattern(c.getSharedPreferences("reminders",0).getBoolean("clock",false)?"HH:mm":"h:mm a",Locale.US);
            List<JSONObject> all=new ArrayList<>();
            for(int i=0;i<a.length();i++)all.add(a.getJSONObject(i));
            all.sort(Comparator.comparingInt(o->o.optBoolean("all")?-1:o.optInt("time")));
            for(int offset=0;offset<7 && count<2;offset++){
                LocalDate d=today.plusDays(offset);
                for(JSONObject row:all){
                    if(!occurs(row,d))continue;
                    LocalDateTime start=d.atStartOfDay().plusMinutes(row.optInt("time"));
                    if(!row.optBoolean("all")&&!row.optBoolean("task")&&start.plusMinutes(row.optInt("len")).isBefore(LocalDateTime.now()))continue;
                    if(count==1){v.setViewVisibility(R.id.when2,View.VISIBLE);v.setViewVisibility(R.id.what2,View.VISIBLE);}
                    String label=offset==0?"Today":offset==1?"Tomorrow":d.format(DateTimeFormatter.ofPattern("EEE",Locale.US));
                    v.setTextViewText(count==0?R.id.when1:R.id.when2,label+" · "+(row.optBoolean("all")?"All day":start.format(fmt)));
                    v.setTextViewText(count==0?R.id.what1:R.id.what2,row.getString("name"));
                    if(++count==2)break;
                }
            }
        }catch(Exception ignored){}
        v.setOnClickPendingIntent(R.id.whole,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
