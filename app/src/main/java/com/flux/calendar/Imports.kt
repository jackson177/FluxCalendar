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

import java.io.*
import java.util.zip.ZipInputStream
import java.time.format.DateTimeFormatter

class ImportBatch{
 val rows=mutableListOf<J>()
 var skipped=0
 var duplicates=0
}
fun importFile(input:InputStream,tasks:Boolean,existing:List<J>):ImportBatch{
 val batch=ImportBatch()
 val signatures=mutableSetOf<List<Any>>()
 val origins=mutableSetOf<String>()
 fun signature(e:J)=listOf(e.task,e.title,if(e.b("inbox"))"" else e.str("date"),if(e.all)-1 else e.time,e.freq)
 existing.forEach{signatures.add(signature(it));origins.add(it.str("origin"))}
 fun emit(e:J){
  val origin=e.str("origin")
  if(e.day.year !in 1901..2199||existing.size+batch.rows.size>=5000){batch.skipped++;return}
  if(origin!=""&&origin in origins||!signatures.add(signature(e))){batch.duplicates++;return}
  origins.add(origin);batch.rows.add(e)
 }
 fun task(t:J,source:String){
  if(t.b("deleted")||t.str("title").isBlank()){batch.skipped++;return}
  val due=t.str("due")
  val d=if(due=="")Day.now() else Day.parse(due.take(10))
  val e=blank(d,true).put("name",t.str("title").trim()).put("notes",t.str("notes")).put("source",source).put("inbox",due=="").put("all",true).put("time",540).put("star",t.b("starred"))
  if(t.id!="")e.put("origin","task/"+t.id)
  if(t.str("status")=="completed"||t.str("completed").isNotEmpty())e.toggle("done",d.toString())
  emit(e)
 }
 fun parse(raw:String){
  val text=raw.removePrefix("\uFEFF")
  if(tasks){
   val obj=if(text.trimStart().startsWith("["))J().put("items",JSONArray(text)) else J(text)
   val lists=obj.optJSONArray("items")?:obj.optJSONArray("taskLists")?:obj.getJSONArray("tasks")
   for(root in lists.rows()){
    if(root.b("deleted"))continue
    val children=root.optJSONArray("items")?:root.optJSONArray("tasks")
    if(children==null)runCatching{task(root,obj.str("title").ifBlank{"Google Tasks"})}.onFailure{batch.skipped++}
    else children.rows().forEach{runCatching{task(it,root.str("title"))}.onFailure{batch.skipped++}}
   }
  }else parseCalendar(text,batch,::emit)
 }
 var bytes=8000000
 fun read(stream:InputStream,keep:Boolean){
  val output=ByteArrayOutputStream()
  val buffer=ByteArray(8192)
  while(true){
   val n=stream.read(buffer)
   if(n<0)break
   bytes-=n;require(bytes>=0)
   if(keep)output.write(buffer,0,n)
  }
  if(keep)runCatching{parse(output.toString("UTF-8"))}.onFailure{batch.skipped++}
 }
 input.buffered().use{raw->
  raw.mark(4);val zip=raw.read()==80&&raw.read()==75;raw.reset()
  if(!zip)read(raw,true) else ZipInputStream(raw).use{z->
   var n=0
   while(true){
    val name=z.nextEntry?.name?.lowercase()?:break
    require(++n<=512)
    read(z,if(tasks)name.endsWith(".json")&&("task" in name||"مهام" in name) else name.endsWith(".ics"))
   }
  }
 }
 return batch
}
private fun instant(spec:String,value:String):LocalDateTime{
 if(value.length==8)return Day.parse(value,DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay()
 val zone=if(value.endsWith("Z"))ZoneOffset.UTC else Regex("TZID=\"?([^;\"]+)").find(spec)?.groupValues?.get(1)?.let{ZoneId.of(it)}?:ZoneId.systemDefault()
 return LocalDateTime.parse(value.removeSuffix("Z"),DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")).atZone(zone).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
}
private fun parseCalendar(raw:String,batch:ImportBatch,emit:(J)->Unit){
 val blocks=raw.replace("\r","").replace(Regex("\n[ \\t]"),"").split("BEGIN:VEVENT\n")
 require(blocks.size>1)
 val exceptions=mutableMapOf<String,MutableList<String>>()
 val plans=mutableListOf<Pair<String,J>>()
 for(block in blocks.drop(1))try{
  require("END:VEVENT" in block)
  val lines=block.substringBefore("END:VEVENT").lineSequence().takeWhile{!it.startsWith("BEGIN:")}.filter{':' in it}.toList()
  val fields=lines.associateBy{it.substringBefore(':').substringBefore(';').uppercase()}
  fun text(key:String)=fields[key]?.substringAfter(':').orEmpty().replace("\\n","\n").replace("\\,",",").replace("\\;",";").replace("\\\\","\\")
  fun stamp(key:String)=instant(fields.getValue(key).substringBefore(':'),text(key))
  val id=text("UID")
  val instance=if("RECURRENCE-ID" in fields)stamp("RECURRENCE-ID").toLocalDate().toString() else ""
  if(id!=""&&instance!="")exceptions.getOrPut(id){mutableListOf()}.add(instance)
  if(text("STATUS")=="CANCELLED")continue
  require(listOf("RDATE","EXRULE","DURATION").none{it in fields})
  val a=stamp("DTSTART")
  val all=text("DTSTART").length==8
  val b=if("DTEND" in fields)stamp("DTEND") else if(all)a.plusDays(1) else a.plusHours(1)
  val days=if(all)Duration.between(a,b).toDays().toInt() else 1
  val len=if(all)60 else Duration.between(a,b).toMinutes().toInt()
  require(days in 1..366&&len in 1..1440)
  var freq=0
  var until=""
  if("RRULE" in fields){
   val rule=text("RRULE").split(';').associate{it.substringBefore('=') to it.substringAfter('=')}
   require(days==1&&rule.keys.all{it in listOf("FREQ","INTERVAL","BYDAY","WKST","UNTIL")}&&(rule["INTERVAL"]?:"1")=="1")
   freq=mapOf("DAILY" to 1,"WEEKLY" to 3,"MONTHLY" to 4,"YEARLY" to 5).getValue(rule.getValue("FREQ"))
   rule["BYDAY"]?.let{
    require(freq==3)
    if(it.split(',').sorted().joinToString(",")=="FR,MO,TH,TU,WE")freq=2 else require(it==a.dayOfWeek.name.take(2))
   }
   rule["UNTIL"]?.let{until=instant("",it).toLocalDate().toString();require(until>=a.toLocalDate().toString())}
  }
  val skip=lines.filter{it.startsWith("EXDATE")}.flatMap{line->line.substringAfter(':').split(',').map{instant(line.substringBefore(':'),it).toLocalDate().toString()}}
  repeat(days){i->
   val e=blank(a.toLocalDate().plusDays(i.toLong())).put("all",all).put("time",if(all)540 else a.toLocalTime().toSecondOfDay()/60).put("len",len)
    .put("name",text("SUMMARY").ifBlank{"Untitled event"}).put("place",text("LOCATION")).put("notes",text("DESCRIPTION"))
    .put("freq",freq).put("until",until).put("skip",JSONArray(skip))
   if(id!="")e.put("origin","ical/"+id+"/"+instance+"/"+i)
   plans.add(id to e)
  }
 }catch(e:Exception){batch.skipped++}
 plans.forEach{(id,e)->if(e.freq!=0)exceptions[id]?.forEach{e.arr("skip").put(it)};emit(e)}
}
@Composable fun Planner.ImportPage(){
 if(sheet=="imports"){
  Panel(C.hero){T("Bring your plans over",21,C.ink);gap();T("One-time copies on this device. You can review each item before saving.",15,C.ink,lines=5,bold=false)}
  gap()
  Setting("calendar","Google Calendar","Choose an .ics or calendar export ZIP",i=0,n=2){sourceTasks=false;files.launch(arrayOf("*/*"))}
  Setting("task","Google Tasks","Choose Tasks.json or a Tasks ZIP",i=1,n=2){sourceTasks=true;files.launch(arrayOf("*/*"))}
  Title("Getting your files")
  T("In Google Calendar on the web, open Settings → Import & export → Export. For tasks, select Tasks in Google Takeout and create an export.",lines=10,bold=false)
  gap();T("Up to 8 MB uncompressed. For larger exports, extract and select a smaller file. No changes are sent back to Google.",13,C.muted,lines=8,bold=false)
  Device();return
 }
 val rows=batch.rows
 var selected by remember{mutableStateOf(rows.indices.toSet())}
 var cat by remember{mutableIntStateOf(0)}
 var page by remember{mutableIntStateOf(0)}
 Panel(C.hero){
  T(selected.size.toString()+" selected",21,C.ink);gap()
  T(batch.duplicates.toString()+" duplicates · "+batch.skipped+" skipped",15,C.ink);gap()
  small(if(rows.isEmpty())"No new items found. Check the export type." else "Local copies only. Repeating times use local time.",color=C.ink)
 }
 gap()
 if(rows.isEmpty()){Action("Choose another file"){open("imports")};return}
 Action("Import "+selected.size+" to "+categories[cat]){
  if(selected.isNotEmpty()){
   items=items+selected.map{rows[it].put("cat",cat)}
   if(cat.toString() in pref.values("hidden"))pref=pref.copyJ().also{it.toggle("hidden",cat)}
   save();close();toast(count(selected.size,"item")+" imported")
  }
 }
 gap();Row(verticalAlignment=Alignment.CenterVertically){
  Box(M.weight(1f)){Drop("",categories.take(5),cat){cat=it}};gap()
  Chip(if(selected.isEmpty())"Select all" else "Clear"){selected=if(selected.isEmpty())rows.indices.toSet() else emptySet()}
 }
 if(rows.size>40)Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
  CircleButton("left","Previous"){if(page>0)page--};T((page+1).toString()+" / "+((rows.size+39)/40))
  CircleButton("right","Next"){if((page+1)*40<rows.size)page++}
 }
 gap()
 val shown=rows.drop(40*page).take(40)
 shown.forEachIndexed{i,e->
  val k=40*page+i
  Setting(if(e.task)"task" else "calendar",e.title,(if(e.b("inbox"))"Inbox" else e.day.full+" · "+times(e))+(if(e.str("source")!="")" · "+e.str("source") else "")+(if(e.freq>0)" · "+repeats[e.freq] else "")+(if(e.done(e.day))" · Done" else ""),k in selected,i,shown.size){selected=if(k in selected)selected-k else selected+k}
 }
}
