package com.flux.calendar

import android.app.*
import android.appwidget.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CalendarContract.Instances
import android.widget.RemoteViews
import java.time.*
import org.json.JSONArray

class DateIcon:BroadcastReceiver(){
 override fun onReceive(c:Context,i:Intent)=refresh(c)
 companion object{
  @Synchronized fun refresh(c:Context){
   val pm=c.packageManager
   val d=Day.now()
   val target=if(c.getSharedPreferences("appearance",0).getBoolean("date",true))d.dayOfMonth else 0
   val edits=linkedMapOf<ComponentName,Int>()
   repeat(32){
    val i=(target+it)%32
    val component=ComponentName(c.packageName,c.packageName+".Date"+i)
    val state=pm.getComponentEnabledSetting(component)
    if((state==1||state==0&&i==0)!=(i==target))edits[component]=if(i==target)1 else 2
   }
   if(edits.isNotEmpty()&&Build.VERSION.SDK_INT>=33)pm.setComponentEnabledSettings(edits.map{PackageManager.ComponentEnabledSetting(it.key,it.value,1)})
   else edits.forEach{(k,v)->pm.setComponentEnabledSetting(k,v,1)}
   val am=c.getSystemService(AlarmManager::class.java)
   val pi=PendingIntent.getBroadcast(c,31,Intent(c,DateIcon::class.java).setAction("com.flux.calendar.MIDNIGHT"),PendingIntent.FLAG_IMMUTABLE)
   if(target==0)am.cancel(pi) else am.set(AlarmManager.RTC,d.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),pi)
  }
 }
}
fun openApp(c:Context,id:Int)=PendingIntent.getActivity(c,id,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
class AgendaWidget:AppWidgetProvider(){
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=refresh(c)
 companion object{
  fun refresh(c:Context){
   val m=AppWidgetManager.getInstance(c)
   val component=ComponentName(c,AgendaWidget::class.java)
   if(m.getAppWidgetIds(component).isNotEmpty())m.updateAppWidget(component,views(c))
  }
  fun views(c:Context)=RemoteViews(c.packageName,R.layout.agenda).apply{
   val today=Day.now()
   setTextViewText(R.id.weekday,today.f("EEE"))
   setTextViewText(R.id.month,today.f("MMM").uppercase())
   setTextViewText(R.id.day,today.dayOfMonth.toString())
   setViewVisibility(R.id.when2,8);setViewVisibility(R.id.what2,8)
   setTextViewText(R.id.when1,"Next 7 days");setTextViewText(R.id.what1,"No upcoming plans")
   val prefs=c.getSharedPreferences("reminders",0)
   runCatching{
    val rows=Schedule(JSONArray(prefs.getString("widget","[]")).rows(),J())
    var n=0
    loop@for(d in today.range(7))for(e in rows.on(d)){
     if(e.done(d)||!e.all&&!e.task&&d.atStartOfDay().plusMinutes(e.end.toLong())<LocalDateTime.now())continue
     val label=when(d){today->"Today";today.plusDays(1)->"Tomorrow";else->d.f("EEE")}
     val t=if(e.all)"All day" else clock(e.time,prefs.getBoolean("clock",false))
     if(n==1){setViewVisibility(R.id.when2,0);setViewVisibility(R.id.what2,0)}
     setTextViewText(if(n==0)R.id.when1 else R.id.when2,"$label · $t")
     setTextViewText(if(n==0)R.id.what1 else R.id.what2,e.title)
     if(++n==2)break@loop
    }
   }
   setOnClickPendingIntent(R.id.whole,openApp(c,0))
  }
 }
}
class Reminders:BroadcastReceiver(){
 override fun onReceive(c:Context,i:Intent){
  if(i.action!="com.flux.calendar.ALARM"){AgendaWidget.refresh(c);refreshTiles(c)}
  arm(c,i.action=="com.flux.calendar.ALARM")
 }
 companion object{
  fun update(c:Context,raw:String){
   c.getSharedPreferences("reminders",0).edit().putString("list",raw).apply()
   arm(c,false)
  }
  @Synchronized fun arm(c:Context,fire:Boolean){
   val p=c.getSharedPreferences("reminders",0)
   val am=c.getSystemService(AlarmManager::class.java)
   val pi=PendingIntent.getBroadcast(c,0,Intent(c,Reminders::class.java).setAction("com.flux.calendar.ALARM"),PendingIntent.FLAG_IMMUTABLE)
   am.cancel(pi)
   val now=System.currentTimeMillis()
   var next=Long.MAX_VALUE
   val zone=ZoneId.systemDefault()
   for(e in JSONArray(p.getString("list","[]")).rows()){
    val first=maxOf(e.day,Day.now().minusDays(1))
    for(n in 0..when(e.freq){0->0;5->3000;4->192;else->21}){
     val d=first.plusDays(n.toLong())
     if(!e.matchesDate(d)||e.done(d))continue
     val start=d.atStartOfDay().plusMinutes(e.time.toLong()).atZone(zone).toInstant().toEpochMilli()
     val at=start-e.num("lead")*60000L
     if(at>now){next=minOf(next,at);break}
     if(fire&&at>maxOf(p.getLong("last",now),now-3600000L)){
      val m=c.getSystemService(NotificationManager::class.java)
      val config=J(p.getString("config","{}"))
      val sound=config.str("sound")
      val channel=if(sound=="")"plans" else "plans"+sound.hashCode()
      val settings=NotificationChannel(channel,"Calendar reminders",4)
      if(sound.startsWith("content://"))settings.setSound(android.net.Uri.parse(sound),android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build())
      m.createNotificationChannel(settings)
      if(m.areNotificationsEnabled())m.notify(e.id,1,Notification.Builder(c,channel).setSmallIcon(R.drawable.icon).setContentTitle(if(config.b("lock"))"Flux Calendar" else e.title)
       .setContentText(java.text.DateFormat.getDateTimeInstance(2,3).format(java.util.Date(start))).setContentIntent(openApp(c,e.id.hashCode())).setAutoCancel(true).build())
     }
    }
   }
   p.edit().putLong("last",now).apply()
   if(next<Long.MAX_VALUE)am.setAndAllowWhileIdle(0,next,pi)
  }
 }
}
fun deviceEvents(c:Context):List<J> = buildList{
 val first=Day.now().minusDays(30)
 val last=Day.now().plusDays(365)
 val zone=ZoneId.systemDefault()
 val fields=arrayOf(Instances.EVENT_ID,Instances.TITLE,Instances.BEGIN,Instances.END,Instances.ALL_DAY,Instances.EVENT_LOCATION,Instances.CALENDAR_DISPLAY_NAME,Instances.STATUS)
 Instances.query(c.contentResolver,fields,first.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),last.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli())?.use{r->
  while(size<2000&&r.moveToNext()){
   if(r.getInt(7)==2)continue
   val all=r.getInt(4)!=0
   val tz=if(all)ZoneOffset.UTC else zone
   val a=Instant.ofEpochMilli(r.getLong(2)).atZone(tz)
   val b=Instant.ofEpochMilli(maxOf(r.getLong(3),r.getLong(2)+60000)).atZone(tz)
   var d=maxOf(first,a.toLocalDate())
   while(d<=last&&d.atStartOfDay(tz)<b&&size<2000){
    val t=if(d==a.toLocalDate())a.toLocalTime().toSecondOfDay()/60 else 0
    val end=if(d==b.toLocalDate())b.toLocalTime().toSecondOfDay()/60 else 1440
    add(blank(d).put("time",t).put("len",maxOf(1,end-t)).put("name",r.getString(1)?:"Untitled event").put("place",r.getString(5)?:"").put("source",r.getString(6)?:"Device").put("device",true).put("all",all).put("cat",5))
    d=d.plusDays(1)
   }
  }
 }
}
