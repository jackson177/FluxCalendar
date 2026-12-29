package com.flux.calendar;
import android.app.*;
import android.content.*;
import java.time.*;
import org.json.*;
import java.util.*;

public final class Reminders extends BroadcastReceiver {
    private static final String CHANNEL="plans";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("reminders",0);}
    static synchronized void update(Context c,String text){
        prefs(c).edit().putString("list",text).apply();
        arm(c,false);
    }
    @Override public void onReceive(Context c,Intent i){arm(c,"com.flux.calendar.ALARM".equals(i.getAction()));}
    private static synchronized void arm(Context c,boolean fire){
        AlarmManager am=c.getSystemService(AlarmManager.class);
        PendingIntent pi=PendingIntent.getBroadcast(c,0,new Intent(c,Reminders.class).setAction("com.flux.calendar.ALARM"),PendingIntent.FLAG_IMMUTABLE);
        am.cancel(pi);
        long now=System.currentTimeMillis(),next=Long.MAX_VALUE,last=prefs(c).getLong("last",now);
        try{
            JSONArray entries=new JSONArray(prefs(c).getString("list","[]"));
            for(int i=0;i<entries.length();i++){
                JSONObject r=entries.getJSONObject(i);
                LocalDate date=LocalDate.parse(r.getString("date"));
                LocalDate today=LocalDate.now();
                if(date.isBefore(today.minusDays(1)))date=today.minusDays(1);
                int period=r.optInt("freq");
                int limit=period==0?1:period==5?3000:period==4?192:21;
                for(int day=0;day<limit;day++,date=date.plusDays(1)){
                    if(!AgendaWidget.occurs(r,date))continue;
                    long start=date.atTime(LocalTime.ofSecondOfDay(60L*r.getInt("time"))).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    long at=start-r.getInt("lead")*60000L;
                    if(at>now){next=Math.min(next,at);break;}
                    if(fire && at>last && at>now-3600000L)notifyEvent(c,r.getString("id"),r.getString("name"),start);
                }
            }
        }catch(JSONException | DateTimeException ignored){}
        prefs(c).edit().putLong("last",now).apply();
        if(next<Long.MAX_VALUE)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,pi);
    }
    private static void notifyEvent(Context c,String id,String title,long start){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Calendar reminders",NotificationManager.IMPORTANCE_HIGH));
        if(!nm.areNotificationsEnabled())return;
        PendingIntent open=PendingIntent.getActivity(c,id.hashCode(),new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);
        nm.notify(id,1,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.icon).setContentTitle(title)
            .setContentText(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(new Date(start)))
            .setContentIntent(open).setAutoCancel(true).build());
    }
}
