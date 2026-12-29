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

data class Lunar(val d:Int,val m:Int,val y:Int){
 val label get()="$d "+lunarMonths[m-1]+" $y AH"
 val event get()=observances["$m-$d"].orEmpty()
}
fun Planner.hijri(d:Day):Lunar{
 val cal=android.icu.util.IslamicCalendar()
 cal.calculationType=android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
 cal.timeInMillis=d.plusDays(pref.num("shiftAH").toLong()).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
 return Lunar(cal.get(5),cal.get(2)+1,cal.get(1))
}
@Composable fun Planner.Moon(d:Day,only:Boolean=false){
 if(!dual)return
 val h=hijri(d)
 if(only&&h.event=="")return
 Row(M.fillMaxWidth().padding(vertical=8.dp).clip(r(20)).background(C.hero).press{lunar=d;open("lunar")}.padding(horizontal=14.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
  IconPath("moon",C.ink,20);gap()
  Column(M.weight(1f)){if(h.event!="")T(h.event,15,C.ink);T(h.label,if(h.event=="")15 else 13,C.ink)}
  IconPath("right",C.ink,20)
 }
}
@Composable fun Planner.Entry(e:J,d:Day,i:Int,n:Int,taskRow:Boolean=false,search:Boolean=false){
 val tone=C.tones[e.cat]
 val done=e.done(d)
 Cell(i,n,{details(e,d)}){
  when{
   search->Medal(if(e.task)"task" else symbols[e.cat],tone,mix(C.card,tone,.16f))
   e.task->Medal(if(done)"check" else "circle",tone,mix(C.card,tone,.16f)){toggleTask(e,d)}
   e.all->Medal(symbols[e.cat],tone,mix(C.card,tone,.16f))
   else->Column(M.width(52.dp),horizontalAlignment=Alignment.CenterHorizontally){T(time(e.time).substringBefore(" "),18);T(time(e.time).substringAfter(" ",""),11,C.muted)}
  }
  if(!taskRow&&!search)Box(M.size(4.dp,36.dp).background(tone,round))
  Column(M.weight(1f).alpha(if(done).55f else 1f)){
   T(e.title)
   val source=e.str("source").ifEmpty{categories[e.cat]}
   if(search)small((if(e.b("inbox"))"Inbox" else d.full)+if(e.freq>0)" · "+repeats[e.freq] else "")
   val sub=when{
    taskRow&&e.b("inbox")->"No due date"
    taskRow->d.short+" · "+times(e)
    e.all->"All day"
    search||e.task->time(e.time)
    else->e.num("len").toString()+" min"
   }
   small(sub+" · "+if(taskRow)source else e.str("place").ifEmpty{source})
   if(taskRow&&e.arr("steps").length()>0)small((e.optJSONObject("checked")?.arr(d.toString())?.length()?:0).toString()+" of "+e.arr("steps").length()+" steps")
  }
  if(taskRow)IconPath("star",if(e.b("star"))C.accent else C.muted,22,M.press("Star task"){replace(e.copyJ().put("star",!e.b("star")))},e.b("star"))
  else IconPath(if(e.freq>0&&!search)"repeat" else "right",n=21)
 }
}
@Composable fun Planner.Empty(label:String,sub:String){
 Row(M.fillMaxWidth().clip(r(24)).background(C.hero).press{edit()}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
  Art(bloom,M.size(70.dp,58.dp));gap()
  Column(M.weight(1f)){T(label,17,C.ink);small(sub,color=C.ink)}
  IconPath("add",C.ink)
 }
}
@Composable fun Planner.DayList(){
 Title(if(date==today)"Today" else date.f("EEEE"),date.short){Chip("Free time","clock",tag=true){open("free")}}
 Moon(date)
 val prev=date.minusDays(1)
 val carry=on(prev).filter{!it.all&&!it.task&&it.end>1440}
 carry.forEach{e->Setting("clock",e.title,"From yesterday · until "+time(e.end)){details(e,prev)}}
 val list=on(date)
 if(list.isEmpty()&&carry.isEmpty())Empty("Room to breathe","Plan something for "+date.short)
 list.forEachIndexed{i,e->Entry(e,date,i,list.size)}
}
fun summary(rows:List<J>):String{
 val tasks=rows.count{it.task}
 return count(rows.size-tasks,"event")+" · "+count(tasks,"task")
}
@Composable fun Planner.Free(){
 Title("Find time")
 small("Open blocks of 30 min or more · "+time(pref.num("from",9)*60)+" – "+time(pref.num("to",18)*60));gap()
 val slots=schedule.slots(date)
 slots.forEachIndexed{i,(a,b)->Cell(i,slots.size,{edit(blank(date).put("time",a).put("len",minOf(60,b-a)))}){
  Medal("clock");Column(M.weight(1f)){T(time(a)+" – "+time(b));small((b-a).toString()+" min available")};IconPath("add")
 }}
 if(slots.isEmpty())Panel{T("No open blocks in these hours.")}
}
fun Planner.gridDates(first:Day):List<Day>{
 val a=first.week(start)
 val b=first.plusMonths(1).minusDays(1).week(start)
 return a.range((b.toEpochDay()-a.toEpochDay()).toInt()+7)
}
@Composable fun Planner.CalendarPage(){
 Seg(listOf("Month","Week","Day","Year"),mode){mode=it;reset++}
 val first=date.withDayOfMonth(1)
 val days=date.week(start).range(7)
 when(mode){
  0->{
   Banner(date.f("MMMM yyyy"),summary(first.range(date.lengthOfMonth()).flatMap{on(it)}))
   Grid(gridDates(first))
   val fade=remember(first){Animatable(1f)}
   var previous by remember(first){mutableStateOf(date)}
   LaunchedEffect(date){
    if(previous!=date&&!still){previous=date;fade.snapTo(0f);fade.animateTo(1f,tween(200))}
   }
   Column(M.graphicsLayer{alpha=.5f+.5f*fade.value;translationY=(1-fade.value)*5.dp.toPx()}){DayList()}
  }
  1->{
   Banner(days.first().short+" – "+days.last().short,summary(days.flatMap{on(it)}))
   Grid(days);Moon(date);Title("Daily load"){small("Scheduled items")}
   val peak=maxOf(1,days.maxOf{on(it).size})
   Row(M.fillMaxWidth().background(C.card,r(24)).padding(10.dp),verticalAlignment=Alignment.Bottom){
    days.forEach{d->
     val n=on(d).size
     Column(M.weight(1f).press{visit(d,2)},horizontalAlignment=Alignment.CenterHorizontally){
      T(n.toString());gap(4);Box(M.fillMaxWidth(.6f).height((4+n*33/peak).dp).background(if(date==d)C.accent else C.raised,round));gap(4);small(d.f("EEE"))
     }
    }
   }
   days.forEach{d->
    Row(M.fillMaxWidth().padding(top=10.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
     T(d.f("EEEE · MMM d"),17,m=M.weight(1f).press{visit(d,2)});CircleButton("add","New event"){edit(blank(d))}
    }
    Moon(d,true)
    val list=on(d)
    if(list.isEmpty())Box(M.fillMaxWidth().clip(r(22)).background(C.card).press{edit(blank(d))}.padding(14.dp),Alignment.Center){small("Open day · Add event")}
    list.forEachIndexed{i,e->Entry(e,d,i,list.size)}
   }
  }
  2->{
   Banner(date.f("EEEE"),date.short+" · "+count(schedule.slots(date).size,"free block"))
   Grid(days);gap(6)
   Panel{
    BoxWithConstraints(M.fillMaxWidth().height(16.dp).clip(round).background(C.raised)){
     on(date).filter{!it.all}.forEach{e->
      Box(M.offset(x=maxWidth*(e.time/1440f)).width(maxWidth*(if(e.task).015f else e.num("len")/1440f)).fillMaxHeight().background(C.tones[e.cat],round))
     }
     if(date==today)Box(M.offset(x=maxWidth*(LocalTime.now().toSecondOfDay()/86400f)).width(2.dp).fillMaxHeight().background(C.fg))
    }
    gap(4);Row{listOf("12 am","6 am","Noon","6 pm").forEach{small(it,M.weight(1f))}}
   }
   DayList();Free()
  }
  else->{
   val months=List(12){first.withMonth(it+1)}
   val counts=months.map{it.range(it.lengthOfMonth()).count{d->on(d).isNotEmpty()}}
   Banner(date.year.toString(),count(counts.sum(),"busy day")+" · Day "+date.dayOfYear)
   Swipe{Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
    months.chunked(if(LocalConfiguration.current.screenWidthDp>=540)3 else 2).forEach{pair->
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      pair.forEach{month->Column(M.weight(1f).clip(r(20)).background(C.card).press{visit(month,0)}.padding(10.dp)){
       T(month.f("MMMM"),17);small(count(counts[month.monthValue-1],"busy day"));gap(8)
       gridDates(month).chunked(7).forEach{row->Row{
        row.forEach{d->
         val busy=d.month==month.month&&on(d).isNotEmpty()
         Box(M.weight(1f).height(18.dp).background(if(d==today)C.accent else if(busy)C.hero else Color.Transparent,round),Alignment.Center){
          if(d.month==month.month)T(d.dayOfMonth.toString(),10,if(d==today)C.on else if(busy)C.ink else C.muted)
         }
        }
       }}
      }}
     }
    }
   }}
  }
 }
}
@Composable fun Planner.AgendaPage(){
 val dates=date.range(31).filter{on(it).isNotEmpty()||dual&&hijri(it).event!=""}
 Banner(count(dates.size,"day"),summary(dates.flatMap{on(it)}),false)
 gap()
 Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  CircleButton("left","Earlier"){navigate(-1)}
  Chip(date.short+" – "+date.plusDays(30).short,"calendar"){open("jump")}
  CircleButton("right","Later"){navigate(1)}
 }
 if(dates.isEmpty()){gap();Empty("Nothing scheduled","Create your first event")}
 dates.forEach{d->
  Row(M.padding(vertical=12.dp).press{tab=0;visit(d,2)},verticalAlignment=Alignment.CenterVertically){T((if(d==today)"Today" else d.f("EEEE"))+" · "+d.short,17);IconPath("right")}
  Moon(d,true)
  on(d).forEachIndexed{i,e->Entry(e,d,i,on(d).size)}
 }
}
@Composable fun Choices(labels:List<String>,which:Int,select:(Int)->Unit){
 Row(M.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){
  labels.forEachIndexed{i,s->Chip(s,active=i==which,choice=true){select(i)}}
 }
}
@Composable fun Planner.TasksPage(){
 val rows=(schedule.active.filter{it.task&&it.freq==0}.map{it to it.day}+today.range(31).flatMap{d->on(d).filter{it.task&&it.freq!=0}.map{it to d}}).sortedBy{it.second}
 val done=rows.count{it.first.done(it.second)}
 val late=rows.count{(e,d)->!e.b("inbox")&&!e.done(d)&&d<today}
 val pct=done.toFloat()/maxOf(1,rows.size)
 Row(M.fillMaxWidth().background(C.hero,r(28)).padding(18.dp),verticalAlignment=Alignment.CenterVertically){
  Column(M.weight(1f)){
   small("All tasks · Repeats over 31 days",color=C.ink)
   T(count(rows.size-done,"open task"),26,C.ink);small("$done complete · $late overdue",color=C.ink)
  }
  val a=C.ink;val b=C.raised
  Box(M.size(77.dp),Alignment.Center){
   Canvas(M.size(69.dp)){drawCircle(b,style=Stroke(8.dp.toPx()));drawArc(a,-90f,360f*pct,false,style=Stroke(8.dp.toPx()))}
   T((pct*100+.5f).toInt().toString()+"%",17,C.ink)
  }
 }
 gap();Seg(listOf("Open","Done","All"),filter){filter=it}
 Choices(listOf("Everything","Inbox","Starred","Today","Overdue","Repeating"),group){group=it}
 Title("My tasks"){Chip(if(sort)"Calendar" else "Due date","filter",tag=true){sort=!sort}}
 val groups=rows.filter{(e,d)->(filter==2||e.done(d)==(filter==1))&&when(group){
  1->e.b("inbox");2->e.b("star");3->!e.b("inbox")&&d==today;4->!e.b("inbox")&&d<today;5->e.freq!=0;else->true
 }}.groupBy{(e,d)->when{
  e.b("inbox")->"Inbox";sort->categories[e.cat];d<today->if(e.done(d))"Completed earlier" else "Overdue";d==today->"Today";d==today.plusDays(1)->"Tomorrow";d<=today.plusDays(7)->"Next 7 days";else->"Later"
 }}
 if(groups.isEmpty())Empty("All clear","Add a task or change filters")
 groups.forEach{(label,list)->
  Row(M.fillMaxWidth().padding(vertical=8.dp)){T(label,17,m=M.weight(1f));small(list.size.toString())}
  list.forEachIndexed{i,(e,d)->Entry(e,d,i,list.size,true)}
 }
}
