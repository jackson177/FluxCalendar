package com.flux.calendar

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import org.json.JSONArray

class SquareTile:FluxTile("Square")
class PillTile:FluxTile("Pill")
class MonthTile:FluxTile("Month")
class TasksTile:FluxTile("Tasks")
class HijriTile:FluxTile("Hijri")
class RamadanTile:FluxTile("Ramadan")
class BriefTile:FluxTile("Brief")
fun refreshTiles(c:Context){
 val m=AppWidgetManager.getInstance(c)
 for(tile in listOf(SquareTile(),PillTile(),MonthTile(),TasksTile(),HijriTile(),RamadanTile(),BriefTile())){
  val ids=m.getAppWidgetIds(ComponentName(c,tile.javaClass))
  if(ids.isNotEmpty())tile.onUpdate(c,m,ids)
 }
}
fun Planner.checkWidget(){
 val i=host.intent?:return
 val destination=i.getStringExtra("destination")?:return
 i.removeExtra("destination")
 when(destination){
  "Hijri","Ramadan"->{lunar=today;open("lunar")}
  "Tasks"->{
   tab=2
   val id=i.getStringExtra("task")
   items.firstOrNull{it.id==id&&it.task}?.let{details(it,if(it.freq==0)it.day else today)}
  }
  else->{tab=0;visit(runCatching{Day.parse(i.getStringExtra("day"))}.getOrDefault(today),if(destination=="Month")2 else 0)}
 }
}
open class FluxTile(val type:String):AppWidgetProvider(){
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){
  m.updateAppWidget(ids,render(c))
 }
 fun render(c:Context):RemoteViews{
  val prefs=c.getSharedPreferences("reminders",0)
  val config=J(prefs.getString("config","{}"))
  val d=Day.now()
  val h=moonDate(d,config)
  val rows=JSONArray(prefs.getString("widget","[]")).rows()
  val schedule=Schedule(rows,config)
  fun action(day:Day=d,id:String=""):PendingIntent{
   val intent=Intent(c,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    .putExtra("destination",type).putExtra("day",day.toString()).putExtra("task",id)
   return PendingIntent.getActivity(c,(type+day+id).hashCode(),intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  }
  val layout=when(type){"Month"->R.layout.month_tile;"Tasks"->R.layout.task_tile;else->R.layout.tile}
  val v=RemoteViews(c.packageName,layout)
  v.setOnClickPendingIntent(R.id.whole,action())
  val lock=config.b("lock")
  fun text(title:String,value:String){v.setTextViewText(R.id.caption,title);v.setTextViewText(R.id.value,value)}
  when(type){
   "Month"->{
    v.setTextViewText(R.id.caption,d.f("MMMM yyyy"))
    val start=config.num("start",1)
    val first=d.withDayOfMonth(1).week(start)
    repeat(49){i->
     val id=c.resources.getIdentifier("d"+i,"id",c.packageName)
     if(i<7)v.setTextViewText(id,"SMTWTFS"[(i+start)%7].toString()) else{
      val day=first.plusDays(i-7L)
      val mark=if(schedule.on(day).isEmpty())"" else " •"
      v.setTextViewText(id,if(day.month==d.month)day.dayOfMonth.toString()+mark else "")
      if(day==d){v.setInt(id,"setBackgroundResource",R.drawable.chip);v.setTextColor(id,c.getColor(R.color.surface))}
      v.setOnClickPendingIntent(id,action(day))
     }
    }
   }
   "Tasks"->{
    val tasks=rows.filter{it.task&&(it.freq==0||it.matchesDate(d))&&!it.done(if(it.freq==0)it.day else d)}.sortedBy{it.day}
    v.setTextViewText(R.id.caption,if(lock)"Flux Calendar" else count(tasks.size,"open task"))
    repeat(5){i->
     val id=c.resources.getIdentifier("task"+i,"id",c.packageName)
     val row=tasks.getOrNull(i)
     if(row==null||lock)v.setViewVisibility(id,8) else{
      v.setTextViewText(id,"○  "+row.title+" · "+(if(row.freq==0)row.day else d).short)
      v.setOnClickPendingIntent(id,action(id=row.id))
     }
    }
   }
   "Pill"->{text(d.f("EEE · MMM d"),"");v.setViewVisibility(R.id.value,8)}
   "Hijri"->text(h.y.toString()+" AH",h.d.toString()+" "+lunarMonths[h.m-1])
   "Ramadan"->{
    val left=(0..365).firstOrNull{moonDate(d.plusDays(it.toLong()),config).m==9}
    text("Ramadan",if(h.m==9)"Day "+h.d else count(left?:0,"day"))
   }
   "Brief"->text(d.short+if(config.b("weather"))" · "+prefs.getString("weather","") else "",if(lock)"Unlock Calendar" else summary(schedule.on(d)))
   else->{
    text(d.f("EEEE"),d.short)
    val image=android.graphics.Bitmap.createBitmap(440,120,android.graphics.Bitmap.Config.ARGB_8888)
    val svg=com.caverock.androidsvg.SVG.getFromString(landscapes[d.monthValue-1])
    svg.renderToCanvas(android.graphics.Canvas(image),android.graphics.RectF(0f,0f,440f,120f))
    v.setImageViewBitmap(R.id.scene,image);v.setViewVisibility(R.id.scene,0)
   }
  }
  return v
 }
}
