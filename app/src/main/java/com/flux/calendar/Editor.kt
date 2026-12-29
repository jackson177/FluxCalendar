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

@Composable fun Planner.Editor(){
 val e=draft
 fun put(k:String,v:Any){draft=e.copyJ().put(k,v)}
 if(items.none{it.id==e.id}&&!split){Row{Chip("Quick add","spark"){open("quick")};gap();Chip("Templates","star"){open("quick")}};gap()}
 Field(e.title,"Add a title"){put("name",it.take(140))}
 gap();Seg(listOf("Event","Task"),if(e.task)1 else 0){put("task",it==1)}
 Row(verticalAlignment=Alignment.CenterVertically){
  small("Date",M.weight(1f));small("All day");Checkbox(e.all,{put("all",it)},colors=CheckboxDefaults.colors(checkedColor=C.accent,checkmarkColor=C.on,uncheckedColor=C.muted))
 }
 Select("",e.day.f("MM/dd/yyyy")){pick(draft.day){draft=draft.copyJ().put("date",it.toString())}}
 if(!e.all){
  Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
   Box(M.weight(1f)){Select("Starts",time(e.time)){
    android.app.TimePickerDialog(host,{_,h,m->put("time",h*60+m)},e.time/60,e.time%60,pref.b("clock")).show()
   }}
   if(!e.task)Column(M.weight(1f)){Label("Minutes");Field(e.str("len"),"Minutes"){if(it.length<5&&it.all(Char::isDigit))put("len",it)}}
  }
  val conflicts=schedule.intervals(e.day,e.id).filter{it.first<e.end&&it.second>e.time}
  if(!e.task&&conflicts.isNotEmpty())small("Overlaps "+conflicts.joinToString{it.third},color=C.red)
 }
 Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
  Box(M.weight(1f)){Drop("Calendar",categories.take(5),e.cat){put("cat",it)}}
  Box(M.weight(1f)){Drop("Repeat",repeats,e.freq){put("freq",it)}}
 }
 if(e.freq>0){
  Select("Repeat until · optional",e.str("until").ifEmpty{"mm/dd/yyyy"}){pick(if(e.str("until")=="")e.day else Day.parse(e.str("until"))){put("until",it.toString())}}
  if(e.str("until")!="")Chip("Clear"){put("until","")}
 }
 Drop("Reminder · all-day items start at 9 am",listOf("None","At start","5 minutes before","10 minutes before","30 minutes before","1 hour before","1 day before"),leads.indexOf(e.num("lead",-1))){put("lead",leads[it])}
 if(e.task){Label("Checklist · prefix subtasks with >");Field(e.values("steps").joinToString("\n"),"Break this task into steps",3){put("steps",JSONArray(it.take(1600).split("\n")))}}
 AdvancedEditor()
 Label("Location");Field(e.str("place"),"Place or meeting link"){put("place",it.take(180))}
 Label("Notes");Field(e.str("notes"),"Add details",3){put("notes",it.take(4000))}
 gap();Action("Save",true){submit()}
}
fun Planner.submit(){
 val e=draft.copyJ()
 if(e.title.isBlank())return toast("Add a title")
 if(!e.task&&!e.all&&e.num("len") !in 1..1440)return toast("Enter 1 to 1440 minutes")
 if(!e.task)e.put("habit",false) else if(e.b("habit"))e.put("freq",1)
 if(e.all||e.task)e.put("travel",0)
 if(e.freq==0)e.put("until","")
 if(e.str("until")!=""&&e.str("until")<e.str("date"))return toast("Choose a later end date")
 if(e.all)e.put("time",540)
 e.put("len",if(e.task||e.all)60 else e.num("len"))
 e.put("inbox",false).put("name",e.title.trim())
 val old=items.find{it.id==e.id}
 if(old==null||old.day!=e.day||old.freq!=e.freq){
  e.put("done",JSONArray()).put("skip",JSONArray()).put("checked",J())
 }
 val steps=if(e.task)e.values("steps").map{it.trim()}.filter{it!=""} else emptyList()
 if(old?.values("steps")!=steps)e.put("checked",J())
 e.put("steps",JSONArray(steps))
 if(split)items=items.map{if(it.id!=focus.id)it else it.copyJ().also{v->v.toggle("skip",occurrence.toString())}}
 if(e.cat.toString() in pref.values("hidden"))pref=pref.copyJ().also{it.toggle("hidden",e.cat)}
 replace(e)
 date=e.day
 if(e.task&&tab==2){filter=0;group=0}else{tab=0;mode=2}
 reset++;close();toast(if(old==null)"Saved on this device" else "Changes saved")
 if((e.num("lead",-1)>=0||e.arr("alerts").length()>0)&&Build.VERSION.SDK_INT>=33&&host.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
}
@Composable fun Planner.Details(){
 val e=focus
 val d=occurrence
 val key=d.toString()
 val deviceItem=e.b("device")
 Panel(C.hero,18){
  Row(verticalAlignment=Alignment.CenterVertically){
   Medal(symbols[e.cat],C.tones[e.cat],mix(C.card,C.tones[e.cat],.16f));gap();T(e.title,21,C.ink,lines=8,localize=false)
  }
  gap();T(if(e.b("inbox"))"Inbox" else d.full,17,C.ink);gap()
  T(if(e.b("inbox"))"No due date" else times(e),15,C.ink);gap()
  small(if(deviceItem)e.str("source")+" · Read only" else categories[e.cat]+if(e.freq==0)"" else " · "+repeats[e.freq]+if(e.str("until")=="")"" else " until "+Day.parse(e.str("until")).short,color=C.ink)
 }
 if(e.str("place")!=""){gap();Panel{T(e.str("place"),lines=8)}}
 if(e.b("google")){
  gap();Action(if(e.done(d))"Mark incomplete" else "Complete task"){toggleTask(e,d)};return
 }
 if(deviceItem){
  gap();Action("Copy to Flux Calendar"){edit(e.copyJ().put("device",false).put("cat",0).put("id",uid()).put("source",""))};return
 }
 e.values("files").forEach{uri->gap();ActionRow("pin",fileName(uri)){
  runCatching{
   val u=android.net.Uri.parse(uri);require(u.scheme=="content"&&host.contentResolver.persistedUriPermissions.any{it.uri==u&&it.isReadPermission})
   host.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u,host.contentResolver.getType(u)?:"*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
  }.onFailure{toast("File unavailable")}
 }}
 if(e.travel()>0)small("Leave at "+time((e.time+1440-e.travel())%1440))
 val steps=e.values("steps")
 if(e.task&&steps.isNotEmpty()){
  val checked=e.optJSONObject("checked")?:J()
  val ids=checked.values(key)
  Title("Checklist"){small(ids.size.toString()+" of "+steps.size)}
  steps.forEachIndexed{i,s->Cell(i,steps.size,{
   val v=checked.copyJ();v.toggle(key,i);replace(e.copyJ().put("checked",v))
  }){if(s.startsWith(">"))gap((s.takeWhile{it=='>'}.length*12).coerceAtMost(48));IconPath(if(i.toString() in ids)"check" else "circle",C.accent);T(s.trimStart('>',' '),lines=5)}}
 }
 if(e.str("notes")!=""){gap();Panel{T(e.str("notes"),lines=4000,bold=false,localize=false)}}
 gap()
 fun copy()=e.copyJ().put("id",uid()).put("date",key).put("freq",0).put("until","").put("origin","")
 val actions=mutableListOf<Triple<String,String,()->Unit>>()
 fun addAction(k:String,label:String,action:()->Unit){actions.add(Triple(k,label,action))}
 if(e.task)addAction("task",if(e.done(d))"Mark incomplete" else "Complete task"){toggleTask(e,d)}
 if(e.task&&e.freq==0&&!e.done(d)&&d!=today.plusDays(1))addAction("calendar","Move to tomorrow"){
  val dst=today.plusDays(1).toString()
  val next=e.copyJ().put("inbox",false).put("date",dst)
  next.optJSONObject("checked")?.let{it.put(dst,it.remove(key))}
  replace(next);close();toast("Moved to tomorrow")
 }
 if(e.freq!=0)addAction("calendar","Edit this occurrence"){edit(copy(),true)}
 addAction("calendar","Copy date to device calendar"){systemEvent(e,d)}
 addAction("edit",if(e.freq==0)"Edit" else "Edit whole series"){edit(e)}
 addAction("copy","Duplicate"){edit(copy())}
 if(e.freq!=0)addAction("close","Skip this date"){val v=e.copyJ();v.toggle("skip",key);replace(v);close()}
 if(e.task)addAction("sun",if(e.str("myDay")==today.toString())"Remove from My Day" else "Add to My Day"){replace(e.copyJ().put("myDay",if(e.str("myDay")==today.toString())"" else today.toString()));close()}
 if(!e.task)addAction("person","Invite guests"){invite(e,d)}
 addAction("calendar","Reschedule"){pick(d){movePlan(e,d,it);close()}}
 addAction("clock","Snooze reminder"){open("snooze")}
 addAction("star","Save as template"){change("templates",JSONArray(pref.arr("templates").rows()+e));toast("Template saved")}
 addAction("trash",if(e.freq==0)"Delete" else "Delete series"){open("delete")}
 actions.forEachIndexed{i,(k,s,fn)->ActionRow(k,s,i,actions.size,fn)}
}
@Composable fun Planner.LunarPage(){
 val h=remember(lunar,pref){hijri(lunar)}
 val first=lunar.minusDays(h.d-1L)
 val next=first.plusDays(if(hijri(first.plusDays(29)).d==30)30L else 29L)
 val days=remember(first,pref){first.range((next.toEpochDay()-first.toEpochDay()).toInt()).map{it to hijri(it)}}
 val events=remember(lunar,pref){lunar.range(366).map{it to hijri(it)}.filter{it.second.event!=""}}
 Box(M.fillMaxWidth().heightIn(min=126.dp).clip(r(28)).background(C.hero),Alignment.CenterStart){
  Column(M.padding(start=18.dp,end=92.dp)){
   small(lunar.full,color=C.ink);gap(5);T(h.d.toString()+" "+lunarMonths[h.m-1],21,C.ink);gap(5);T(h.y.toString()+" AH",15,C.ink)
  }
  Art(mosque,M.align(Alignment.BottomEnd).fillMaxWidth(.34f).aspectRatio(1.17f).alpha(.82f))
 }
 Row(M.fillMaxWidth().padding(vertical=9.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
  CircleButton("left","Previous month"){lunar=first.minusDays(1)}
  Chip("Today"){lunar=today}
  CircleButton("right","Next month"){lunar=next}
 }
 Panel{
  Weekdays()
  val offset=(first.toEpochDay()-first.week(start).toEpochDay()).toInt()
  repeat((offset+days.size+6)/7){row->
   Row(horizontalArrangement=Arrangement.spacedBy(3.dp)){
    repeat(7){col->
     val entry=days.getOrNull(row*7+col-offset)
     if(entry==null)Spacer(M.weight(1f)) else{
      val (d,a)=entry
      val selected=d==lunar
      val color=if(selected)C.on else C.fg
      Box(M.weight(1f).height(46.dp).clip(r(if(selected)19 else 12)).background(if(selected)C.accent else C.raised).press(d.full){tab=0;visit(d,2)},Alignment.Center){
       Column(horizontalAlignment=Alignment.CenterHorizontally){T(a.d.toString(),15,color);T(d.dayOfMonth.toString(),11,color.copy(alpha=.77f))}
       if(a.event!="")Box(M.align(Alignment.TopEnd).padding(4.dp).size(5.dp).background(color,round))
      }
     }
    }
   };gap(3)
  }
  gap(7);small(first.short+" – "+next.minusDays(1).short+" · Tap to open day")
 }
 Title("Date adjustment");Seg(listOf("−2","−1","0","+1","+2"),pref.num("shiftAH")+2){change("shiftAH",it-2)}
 gap();T("Umm al-Qura estimates. Local sightings and traditions may differ. Dates mark the daytime portion.",lines=5,bold=false)
 Countdowns(events)
 Title("Next 12 months")
 events.forEachIndexed{i,(d,a)->Cell(i,events.size,{tab=0;visit(d,2)}){
  Box(M.size(45.dp).background(C.raised,r(16)),Alignment.Center){T(a.d.toString(),15,C.accent)}
  Column(M.weight(1f)){T(a.event);small(lunarMonths[a.m-1]+" · "+d.full);small(lunarNotes[a.m.toString()+"-"+a.d].orEmpty())};IconPath("right")
 }}
}
