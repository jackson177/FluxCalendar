package com.flux.calendar

import android.content.*
import android.os.*
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.time.*
import java.util.Locale
import org.json.JSONArray

import androidx.compose.ui.geometry.*
import kotlin.math.*

val dashboards=listOf("Daily briefing","Next event","Celebrations","Weather","Prayer times","Insights")
fun J.dashboard()=values("panels").ifEmpty{dashboards}.filter{it in dashboards}
fun minutes(n:Int)=if(n<60)"$n min" else (n/60).toString()+" h "+if(n%60>0)(n%60).toString()+" min" else ""
fun J.travel()=num("travel").coerceIn(0,180)
fun J.isParty()=num("occasion")>0||title.contains("birthday",true)||title.contains("anniversary",true)
fun Planner.focusToday(e:J,d:Day)=e.str("myDay")==today.toString()||(!e.b("inbox")&&d==today)
fun Planner.wknd(d:Day)=d.dayOfWeek.value%7 in when(pref.num("weekend")){1->listOf(6,0);2->listOf(5);3->emptyList();else->listOf(5,6)}
val cookie=object:Shape{
 override fun createOutline(size:Size,layoutDirection:LayoutDirection,density:Density):Outline{
  val p=Path()
  repeat(121){
   val a=it*PI/60
   val k=(.464+.035*cos(10*a)).toFloat()
   val x=size.width*(.5f+k*cos(a).toFloat());val y=size.height*(.5f+k*sin(a).toFloat())
   if(it==0)p.moveTo(x,y) else p.lineTo(x,y)
  }
  p.close()
  return Outline.Generic(p)
 }
}
@Composable fun Wave(p:Float,ink:Color=C.accent){
 val a by animateFloatAsState(p.coerceIn(0f,1f),tween(if(planner.current.still)0 else 480),label="progress")
 val phase=if(planner.current.still)0f else rememberInfiniteTransition(label="wave").animateFloat(0f,6.283185f,infiniteRepeatable(tween(2300,easing=LinearEasing)),label="phase").value
 Canvas(M.fillMaxWidth().height(15.dp)){
  val end=a*size.width
  val y=size.height/2
  drawLine(ink.copy(alpha=.21f),Offset(min(size.width,end+6.dp.toPx()),y),Offset(size.width,y),4.dp.toPx(),StrokeCap.Round)
  val path=Path()
  for(i in 0..end.toInt() step 2){
   val v=y+sin(i/(3.dp.toPx())-phase)*2.2.dp.toPx()
   if(i==0)path.moveTo(0f,v) else path.lineTo(i.toFloat(),v)
  }
  drawPath(path,ink,style=Stroke(4.dp.toPx(),cap=StrokeCap.Round))
 }
}
@Composable fun Planner.Dashboard(){
 val d=date
 val plans=on(d)
 val now=nowMinute
 val next=plans.firstOrNull{!it.task&&!it.all&&(d!=today||it.end>now)}
 val open=schedule.slots(d).sumOf{(a,b)->(b-max(a,if(d==today)now else 0)).coerceAtLeast(0)}
 val tasks=plans.filter{it.task}
 val done=tasks.count{it.done(d)}
 val parties=remember(d,schedule){d.range(60).mapNotNull{day->on(day).firstOrNull{it.isParty()}?.let{it to day}}.take(3)}
 for(name in pref.dashboard().filterNot{it in pref.values("off")})when(name){
  "Daily briefing"->{
   gap(8)
   Row(M.fillMaxWidth().clip(RoundedCornerShape(26.dp,26.dp,12.dp,12.dp)).background(C.hero).press{open("insights")}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
    Column(M.weight(1f)){
     small(if(d==today)"Today · "+d.short else d.full,color=C.ink)
     T(if(open==0)"No open blocks" else minutes(open)+" free",23,C.ink)
     small(count(plans.size-tasks.size,"event")+" · "+(tasks.size-done)+" tasks left",color=C.ink)
     if(tasks.isNotEmpty()){gap(5);Wave(done.toFloat()/tasks.size,C.ink)}
    }
    Art(if(hijri(d).m==9)mosque else bloom,M.size(80.dp,70.dp))
   }
  }
  "Next event"->if(next!=null){
   gap(4)
   val active=d==today&&next.time<=now
   Row(M.fillMaxWidth().clip(RoundedCornerShape(12.dp,12.dp,26.dp,26.dp)).background(C.card).press{details(next,d)}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
    Medal("clock",C.tones[next.cat]);gap()
    Column(M.weight(1f)){
     small(when{active->"Now · "+minutes(next.end-now)+" left";d==today->"Up next · in "+minutes(next.time-now);else->times(next)})
     T(next.title,17)
     if(d==today)Wave(if(active)(now-next.time).toFloat()/next.num("len") else 1-(next.time-now)/1440f,C.tones[next.cat])
    };gap(6);IconPath("right")
   }
  }
  "Celebrations"->if(parties.isNotEmpty()){
   Title("Celebrations")
   parties.forEachIndexed{i,(e,day)->Cell(i,parties.size,{details(e,day)}){
    Box(M.size(45.dp).background(C.tones[4],cookie),Alignment.Center){IconPath(if(e.num("occasion")==2)"heart" else "star",C.bg)}
    Column(M.weight(1f)){T(e.title);small(day.full)}
    T(if(day==today)"Today" else "+"+(day.toEpochDay()-today.toEpochDay())+"d",14,C.accent)
   }}
  }
  "Weather"->if(pref.b("weather")&&date==today){gap(8);Setting("sun",weather.ifEmpty{"Weather"},"Open-Meteo · "+pref.str("city")){launchWeather()}}
  "Prayer times"->if(pref.b("prayer")){gap(8);Prayers(d)}
  "Insights"->{gap(8);Setting("agenda","Insights","Weekly overview · "+count(date.week(start).range(7).sumOf{on(it).size},"item")){open("insights")}}
 }
}
val metricNames=listOf("Busy hours","Task completion","Free time","Busiest day","Categories","Productivity","Upcoming events","Time distribution")
val metricIcons=listOf("clock","task","spark","calendar","work","star","agenda","repeat")
data class Metric(val main:String,val note:String,val rows:List<Pair<String,Int>>,val unit:String="")
fun Planner.metrics():List<Metric>{
 val days=date.week(start).range(7)
 val plans=days.flatMap{d->on(d).map{it to d}}
 val events=plans.filterNot{it.first.task}
 val tasks=plans.filter{it.first.task}
 val done=tasks.count{(e,d)->e.done(d)}
 val hours=days.map{d->
  var stop=0
  val n=schedule.intervals(d).sumOf{(a,b,_)->val v=(min(1440,b)-max(stop,max(a,0))).coerceAtLeast(0);stop=max(stop,b);v}
  d.short to n
 }
 val free=days.map{d->d.short to schedule.slots(d).sumOf{it.second-it.first}}
 val busy=days.map{it.short to on(it).size}
 val high=busy.maxBy{it.second}
 val category=categories.mapIndexed{i,c->c to plans.count{it.first.cat==i}}.filter{it.second>0}
 val range=date.withDayOfMonth(1).range(date.lengthOfMonth()).map{d->d.short to on(d).count{it.done(d)}}
 val next=date.range(31).flatMap{d->on(d).filter{!it.task&&(d!=today||it.all||it.end>nowMinute)}.map{(d.short+" · "+it.title) to (if(it.all)1440 else it.num("len"))}}
 val lengths=categories.mapIndexed{i,c->c to events.filter{it.first.cat==i}.sumOf{if(it.first.all)1440 else it.first.num("len")}}.filter{it.second>0}
 return listOf(Metric(minutes(hours.sumOf{it.second}),"This week",hours,"min"),
  Metric(if(tasks.isEmpty())"—" else (100*done/tasks.size).toString()+"%","$done of "+tasks.size+" tasks",listOf("Done" to done,"Open" to tasks.size-done)),
  Metric(minutes(free.sumOf{it.second}),"Planning hours",free,"min"),
  Metric(if(high.second==0)"—" else high.first,count(high.second,"item"),busy),
  Metric(category.size.toString(),"Active calendars",category),
  Metric(range.sumOf{it.second}.toString(),date.f("MMMM")+" · completed",range),
  Metric(next.size.toString(),"Next 31 days",next,"min"),
  Metric(minutes(lengths.sumOf{it.second}),"Event duration",lengths,"min"))
}
@Composable fun Chart(i:Int,v:Metric){
 val tones=C.tones;val ink=C.accent;val muted=C.raised
 val rows=v.rows.map{it.second}
 val max=max(1,rows.maxOrNull()?:0)
 val sum=max(1,rows.sum())
 val noMotion=planner.current.still
 val f=remember(noMotion){Animatable(if(noMotion)1f else 0f)}
 LaunchedEffect(Unit){f.animateTo(1f,tween(450))}
 if(i==2){Wave(rows.firstOrNull()?.toFloat()?.div(max)?:0f);return}
 Canvas(M.fillMaxWidth().height(55.dp)){
  val h=size.height;val w=size.width
  when(i){
   1,4,7->{
    var angle=-90f
    val box=Size(h*.8f,h*.8f)
    drawArc(muted,0f,360f,false,Offset(h*.1f,h*.1f),box,style=Stroke(h*.14f))
    rows.forEachIndexed{k,n->
     val sweep=n*360f/sum*f.value
     drawArc(if(i==1&&k==1)muted else tones[k%6],angle,sweep,false,Offset(h*.1f,h*.1f),box,style=Stroke(h*.14f));angle+=sweep
    }
   }
   5->rows.forEachIndexed{k,n->drawRoundRect(if(n==0)muted else ink.copy(alpha=.35f+.65f*n/max),Offset(k%8*w/8,k/8*h/4),Size(w/9,h/5),CornerRadius(5f))}
   0,6->rows.take(4).forEachIndexed{k,n->drawRoundRect(tones[k],Offset(0f,h*k/4),Size(w*n/max*f.value,h*.16f),CornerRadius(h*.1f))}
   else->rows.forEachIndexed{k,n->val bar=maxOf(h*.08f,h*n/max*f.value);drawRoundRect(if(n==max)ink else ink.copy(alpha=.45f),Offset(w*k/7,h-bar),Size(w/10,bar),CornerRadius(12f))}
  }
 }
}
@Composable fun Planner.Insights(){
 val metrics=remember(date,schedule,nowMinute){metrics()}
 if(sheet=="metric"){
  val v=metrics[metric]
  Panel(C.hero){T(v.main,28,C.ink);small(v.note,color=C.ink);gap();Chart(metric,v)}
  gap()
  if(v.rows.isEmpty())small("Nothing scheduled")
  v.rows.forEachIndexed{i,(label,n)->Cell(i,v.rows.size){T(label,15,m=M.weight(1f));T(if(v.unit=="min")minutes(n) else n.toString(),15,C.accent)}}
  gap();Chip("All insights"){open("insights")};return
 }
 val week=date.week(start)
 Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  CircleButton("left","Previous week"){date=date.minusWeeks(1)}
  T(week.short+" – "+week.plusDays(6).short,17)
  CircleButton("right","Next week"){date=date.plusWeeks(1)}
 }
 for(row in 0..3){
  gap(9);Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
   repeat(2){col->val i=row*2+col;val v=metrics[i]
    Column(M.weight(1f).clip(r(25)).background(C.card).press{metric=i;open("metric")}.padding(14.dp)){
     IconPath(metricIcons[i],C.accent,22);gap(6);T(metricNames[i],14,C.muted);T(v.main,22);small(v.note);gap(8);Chart(i,v)
    }
   }
  }
 }
}
