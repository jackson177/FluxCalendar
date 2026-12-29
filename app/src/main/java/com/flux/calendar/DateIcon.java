package com.flux.calendar;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.time.*;
import java.util.*;

public final class DateIcon extends BroadcastReceiver {
    public void onReceive(Context c,Intent i){refresh(c);}
    static synchronized void refresh(Context c){
        PackageManager pm=c.getPackageManager();
        LocalDate today=LocalDate.now();
        boolean active=c.getSharedPreferences("appearance",0).getBoolean("date",true);
        int target=active?today.getDayOfMonth():0;
        LinkedHashMap<ComponentName,Integer> edits=new LinkedHashMap<>();
        for(int pass=0;pass<=31;pass++){
            int i=(target+pass)%32;
            ComponentName name=new ComponentName(c.getPackageName(),c.getPackageName()+".Date"+i);
            int state=pm.getComponentEnabledSetting(name);
            boolean enabled=state==1||(state==0&&i==0);
            if(enabled!=(i==target))edits.put(name,i==target?1:2);
        }
        if(!edits.isEmpty()){
            if(Build.VERSION.SDK_INT>=33)applyBatch(pm,edits);
            else edits.forEach((name,state)->pm.setComponentEnabledSetting(name,state,PackageManager.DONT_KILL_APP));
        }
        AlarmManager am=c.getSystemService(AlarmManager.class);
        PendingIntent pi=PendingIntent.getBroadcast(c,31,new Intent(c,DateIcon.class).setAction("com.flux.calendar.MIDNIGHT"),PendingIntent.FLAG_IMMUTABLE);
        if(active)am.set(AlarmManager.RTC,today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),pi);
        else am.cancel(pi);
    }
    private static void applyBatch(PackageManager pm,Map<ComponentName,Integer> edits){
        List<PackageManager.ComponentEnabledSetting> settings=new ArrayList<>();
        edits.forEach((name,state)->settings.add(new PackageManager.ComponentEnabledSetting(name,state,PackageManager.DONT_KILL_APP)));
        pm.setComponentEnabledSettings(settings);
    }
}
