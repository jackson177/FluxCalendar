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


val priorities=listOf("","Low","Medium","High")
val listIcons=listOf("task","heart","work","star","person","calendar","spark")
fun streak(e:J,today:Day):Int{
 val set=e.values("done").toSet()
 var day=if(today.toString() in set)today else today.minusDays(1)
 var n=0
 while(day.toString() in set){n++;day=day.minusDays(1)}
 return n
}
fun quickPlan(s:String,base:Day):J{
 val raw=s.trim()
 val rel=Regex("""(?i)\b(today|tomorrow|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b|غداً|غدا|اليوم""")
 val day=rel.find(raw)?.value?.lowercase(Locale.US)
 val d=when(day){null,"today","tonight","اليوم"->base;"tomorrow","غداً","غدا"->base.plusDays(1);else->base.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.valueOf(day.uppercase(Locale.US))))}
 val pattern=Regex("""(?i)(?:\bat\s+|الساعة\s*|\b(?=\d{1,2}(?::\d{2}|\s*[ap]m)))([01]?\d|2[0-3])(?::([0-5]\d))?\s*(am|pm|ص|م)?\b""")
 val t=pattern.find(raw)
 val e=blank(d)
 if(t!=null){
  var h=t.groupValues[1].toInt()
  val part=t.groupValues[3].lowercase()
  if(part!="")h=h%12+if(part=="pm"||part=="م")12 else 0
  e.put("time",h*60+(t.groupValues[2].toIntOrNull()?:0))
 }
 return e.put("name",rel.replace(pattern.replace(raw," ")," ").trim().replace(Regex("\\s+")," "))
}
@Composable fun Planner.TaskTools(){
 val lists=pref.values("lists")
 Row(M.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
  Chip("My Day","sun",group==6){group=if(group==6)0 else 6;filter=0}
  Chip("Lists","add"){open("lists")}
  Chip("History","clock"){open("history")}
  Chip("Habit","repeat"){edit(blank(today,true).put("freq",1).put("habit",true))}
 }
 if(lists.isNotEmpty()){
  gap(6)
  Row(M.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
   lists.forEachIndexed{i,s->
    val tag=pref.arr("listMeta").optJSONObject(i)?:J()
    Row(M.clip(round).background(mix(C.card,C.tones[tag.num("color")],if(taskList==s).65f else .18f)).press{taskList=if(taskList==s)"" else s}.padding(10.dp)){
     IconPath(listIcons[tag.num("icon")],C.fg,19);gap(4);T(s,13)
    }
   }
  }
 }
}
@Composable fun Planner.Lists(){
 var name by remember{mutableStateOf("")}
 var icon by remember{mutableIntStateOf(0)}
 var color by remember{mutableIntStateOf(0)}
 Field(name,"List name"){name=it.take(45)}
 gap();Row{listIcons.forEachIndexed{i,key->Box(M.weight(1f).height(42.dp).clip(round).background(if(icon==i)C.hero else C.card).press{icon=i},Alignment.Center){IconPath(key,if(icon==i)C.ink else C.muted)}}}
 gap();Colors(color){color=it}
 gap();Action("Create list"){
  val label=name.trim()
  if(label!=""&&label !in pref.values("lists")){
   val p=pref.copyJ()
   p.put("lists",p.arr("lists").put(label)).put("listMeta",p.arr("listMeta").put(J().put("color",color).put("icon",icon)))
   pref=p;save();taskList=label;close()
  }
 }
 gap()
 pref.values("lists").forEachIndexed{i,s->Cell(i,pref.values("lists").size,{taskList=s;close()}){
  T(s,m=M.weight(1f));small(count(items.count{it.str("list")==s},"task"))
  if(items.none{it.str("list")==s})CircleButton("trash","Delete empty list"){val p=pref.copyJ();p.arr("lists").remove(i);p.arr("listMeta").remove(i);pref=p;save();taskList=""}
 }}
}
@Composable fun Planner.History(){
 val rows=items.filter{it.task}.flatMap{e->e.values("done").map{e to Day.parse(it)}}.sortedByDescending{it.second}
 Panel(C.hero){T(count(rows.size,"completion"),22,C.ink);small(count(rows.count{it.second==today},"today")+" · "+rows.count{it.second in today.week(start).range(7)}+" this week",color=C.ink)}
 Title("History");rows.forEachIndexed{i,(e,d)->Entry(e,d,i,rows.size,search=true)}
}
@Composable fun Planner.AdvancedEditor(){
 val e=draft
 fun set(k:String,v:Any){draft=draft.copyJ().put(k,v)}
 var expanded by remember{mutableStateOf(false)}
 if(e.task){
  val labels=listOf("No list")+pref.values("lists")
  Drop("Task list",labels,labels.indexOf(e.str("list")).coerceAtLeast(0)){set("list",if(it==0)"" else labels[it])}
  Label("Priority");Seg(listOf("None","Low","Medium","High"),e.num("priority")){set("priority",it)}
  gap();Setting("repeat","Daily habit","Track a daily streak",e.b("habit")){set("habit",!e.b("habit"));set("freq",if(e.b("habit"))0 else 1)}
 }else{
  Drop("Occasion",listOf("Event","Birthday","Anniversary"),e.num("occasion")){set("occasion",it);if(it>0){set("all",true);set("freq",5);set("cat",4)}}
  val buffers=listOf(0,5,10,15,20,30,45,60,90,120,180)
  if(!e.all)Drop("Travel time",buffers.map{if(it==0)"None" else minutes(it)},buffers.indexOf(e.travel())){set("travel",buffers[it])}
 }
 gap();Chip("More reminders","clock"){expanded=!expanded}
 if(expanded||e.values("alerts").isNotEmpty()){
  val options=leads.drop(1).filter{it!=e.num("lead",-1)}
  options.forEachIndexed{i,n->Setting("clock",if(n==0)"At start" else minutes(n)+" before",checked=n.toString() in e.values("alerts"),i=i,n=options.size){
   draft=e.copyJ().also{it.toggle("alerts",n)}
  }}
 }
 gap();ActionRow("add","Attach a file"){attach.launch(arrayOf("*/*"))}
 e.values("files").forEach{uri->Cell{T(fileName(uri),14,m=M.weight(1f));CircleButton("close","Remove file"){draft=e.copyJ().also{it.toggle("files",uri)}}}}
}
fun Planner.fileName(s:String)=runCatching{
 require(host.contentResolver.persistedUriPermissions.any{it.uri.toString()==s&&it.isReadPermission})
 host.contentResolver.query(android.net.Uri.parse(s),arrayOf("_display_name"),null,null,null)?.use{if(it.moveToFirst())it.getString(0) else null}
}.getOrNull()?:"Attachment"
@Composable fun Planner.Quick(){
 var raw by remember{mutableStateOf("")}
 Field(raw,"Dinner tomorrow at 8 PM"){raw=it}
 gap();Action("Review event"){if(raw.isNotBlank())edit(quickPlan(raw,today))}
 Title("Templates")
 val templates=pref.arr("templates").rows()
 templates.forEachIndexed{i,e->Cell(i,templates.size,{edit(e.copyJ().put("id",uid()).put("date",date.toString()).put("until","").put("done",JSONArray()).put("skip",JSONArray()).put("origin",""))}){
  T(e.title,m=M.weight(1f));CircleButton("trash","Remove template"){val p=pref.copyJ();p.arr("templates").remove(i);pref=p;save()}
 }}
 if(templates.isEmpty())small("Open an event or task and choose Save as template.")
}
fun Planner.invite(e:J,d:Day){
 val i=Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
 val a=d.atStartOfDay(if(e.all)ZoneOffset.UTC else ZoneId.systemDefault()).plusMinutes(if(e.all)0 else e.time.toLong())
 i.putExtra("title",e.title).putExtra("description",e.str("notes")).putExtra("eventLocation",e.str("place")).putExtra("beginTime",a.toInstant().toEpochMilli()).putExtra("endTime",a.plusMinutes(if(e.all)1440 else e.num("len").toLong()).toInstant().toEpochMilli()).putExtra("allDay",e.all)
 val input=android.widget.EditText(host).apply{hint="Guest email addresses"}
 android.app.AlertDialog.Builder(host).setTitle("Invite guests").setView(input).setPositiveButton("Review in calendar"){_,_->
  runCatching{host.startActivity(i.putExtra(Intent.EXTRA_EMAIL,input.text.toString()))}.onFailure{toast("No calendar editor available")}
 }.setNegativeButton("Cancel",null).show()
}
@Composable fun Colors(index:Int,fn:(Int)->Unit){
 Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){C.tones.forEachIndexed{i,t->
  Box(M.size(39.dp).clip(round).background(t).press{fn(i)},Alignment.Center){if(index==i)IconPath("check",C.bg)}
 }}
}
@Composable fun Planner.Personalize(){
 Title("Dashboard")
 val panels=pref.dashboard()
 panels.forEachIndexed{i,s->Cell(i,panels.size,{val p=pref.copyJ();p.toggle("off",s);pref=p;save()}){
  IconPath(if(s in pref.values("off"))"circle" else "check")
  T(s,m=M.weight(1f))
  fun move(n:Int){val v=panels.toMutableList();java.util.Collections.swap(v,i,n);change("panels",JSONArray(v))}
  if(i>0)CircleButton("up","Move up",32){move(i-1)}
  if(i<panels.lastIndex)CircleButton("down","Move down",32){move(i+1)}
 }}
 Title("Default view");Seg(listOf("Month","Week","Day","Year"),pref.num("default")){change("default",it)}
 Title("Calendar density");Seg(listOf("Normal","Compact","Roomy"),pref.num("density")){change("density",it)}
 Drop("Weekend",listOf("Friday & Saturday","Saturday & Sunday","Friday","None"),pref.num("weekend")){change("weekend",it)}
 gap()
 Setting("calendar","Week numbers",checked=pref.b("weeks"),i=0,n=4){change("weeks",!pref.b("weeks"))}
 Setting("agenda","Collapse on scroll",checked=!pref.b("fixedMonth"),i=1,n=4){change("fixedMonth",!pref.b("fixedMonth"))}
 Setting("pulse","Stronger haptics",checked=pref.b("strong"),i=2,n=4){change("strong",!pref.b("strong"))}
 Setting("menu","العربية","Arabic · RTL",pref.b("ar"),3,4){change("ar",!pref.b("ar"))}
 Title("Motion");Seg(listOf("Quick","Standard","Relaxed"),pref.num("speed",1)){change("speed",it)}
 Title("Category colors")
 var which by remember{mutableIntStateOf(0)}
 Drop("Calendar",categories.take(5),which){which=it}
 gap()
 Row(M.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  listOf("ff8288","ffbf73","ebdb84","96d48e","7ad3df","aabdff","d594f5","ffabd8").forEach{s->
   Box(M.size(38.dp).clip(round).background(hex(s)).press{change("tone"+which,s)},Alignment.Center){if(pref.str("tone"+which)==s)IconPath("check",Color.Black)}
  }
 }
 var custom by remember(which){mutableStateOf(pref.str("tone"+which))}
 gap();Field(custom,"Hex color"){custom=it.trim().removePrefix("#").take(6)}
 gap();Row{Chip("Apply"){if(custom.matches(Regex("[0-9a-fA-F]{6}")))change("tone"+which,custom)};gap();Chip("Reset"){change("tone"+which,"")}}
}

