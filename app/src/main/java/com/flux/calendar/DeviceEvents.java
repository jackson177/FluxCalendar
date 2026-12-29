package com.flux.calendar;

import android.content.*;
import android.database.Cursor;
import android.provider.CalendarContract.Instances;
import java.time.*;
import org.json.*;

final class DeviceEvents {
    static JSONObject read(Context ctx)throws JSONException {
        LocalDate today=LocalDate.now();
        ZoneId local=ZoneId.systemDefault();
        LocalDate first=today.minusDays(30),last=today.plusDays(365);
        long from=first.minusDays(1).atStartOfDay(local).toInstant().toEpochMilli();
        long to=last.plusDays(2).atStartOfDay(local).toInstant().toEpochMilli();
        String[] fields={Instances.EVENT_ID,Instances.TITLE,Instances.BEGIN,Instances.END,Instances.ALL_DAY,Instances.EVENT_LOCATION,Instances.CALENDAR_DISPLAY_NAME,Instances.STATUS};
        JSONArray plans=new JSONArray();
        try(Cursor c=Instances.query(ctx.getContentResolver(),fields,from,to)){
            if(c==null)throw new IllegalStateException();
            while(c.moveToNext()&&plans.length()<2000){
                if(c.getInt(7)==Instances.STATUS_CANCELED)continue;
                boolean all=c.getInt(4)!=0;
                ZoneId tz=all?ZoneOffset.UTC:local;
                ZonedDateTime a=Instant.ofEpochMilli(c.getLong(2)).atZone(tz);
                ZonedDateTime b=Instant.ofEpochMilli(Math.max(c.getLong(3),c.getLong(2)+60000)).atZone(tz);
                LocalDate d=a.toLocalDate().isBefore(first)?first:a.toLocalDate();
                while(!d.isAfter(last)&&d.atStartOfDay(tz).isBefore(b)&&plans.length()<2000){
                    int t=d.equals(a.toLocalDate())?a.toLocalTime().toSecondOfDay()/60:0;
                    int end=d.equals(b.toLocalDate())?b.toLocalTime().toSecondOfDay()/60:1440;
                    plans.put(new JSONObject().put("id","device_"+c.getLong(0)+"_"+c.getLong(2)+"_"+d)
                        .put("name",c.isNull(1)?"Untitled event":c.getString(1)).put("date",d.toString())
                        .put("time",t).put("len",Math.max(end-t,1)).put("all",all).put("freq",0)
                        .put("place",c.isNull(5)?"":c.getString(5)).put("source",c.isNull(6)?"Device":c.getString(6))
                        .put("cat",5).put("device",true).put("task",false));
                    d=d.plusDays(1);
                }
            }
        }
        return new JSONObject().put("rows",plans).put("limited",plans.length()>=2000);
    }
}
