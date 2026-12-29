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

import kotlin.math.*
val fixedHolidays=mapOf("01-01" to "New Year’s Day","01-06" to "Iraqi Army Day","03-16" to "National Remembrance Day","03-21" to "Newroz","05-01" to "Labour Day")
val lunarNotes=mapOf(
 "1-1" to "The first day of Muharram begins the Hijri year.",
 "1-10" to "Ashura commemorates Imam Hussein at Karbala. Some communities observe a fast.",
 "2-20" to "Forty days after Ashura, pilgrims gather in Karbala.",
 "3-12" to "Commemoration of the birth of the Prophet Muhammad.",
 "3-17" to "The date observed for Mawlid in many Shia communities.",
 "7-27" to "Commemoration of the Night Journey and Ascension.",
 "8-15" to "A night of worship and reflection in many communities.",
 "9-1" to "The month of fasting from dawn until sunset begins.",
 "9-21" to "The closing nights of Ramadan include the search for Laylat al-Qadr.",
 "10-1" to "A celebration marking the completion of Ramadan.",
 "12-1" to "The first ten days of Dhu al-Hijjah begin.",
 "12-8" to "Pilgrims travel to Mina on the Day of Tarwiyah.",
 "12-9" to "Pilgrims gather at Arafat for prayer.",
 "12-10" to "The feast of sacrifice during the Hajj pilgrimage.",
 "12-11" to "The three days following the first day of Eid al-Adha.",
 "12-18" to "Eid al-Ghadir commemorates the gathering at Ghadir Khumm."
)
fun moonDate(d:Day,p:J):Lunar{
 val cal=android.icu.util.IslamicCalendar()
 cal.calculationType=android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
 cal.timeInMillis=d.plusDays(p.num("shiftAH").toLong()).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
 return Lunar(cal.get(5),cal.get(2)+1,cal.get(1),p.num("tradition"))
}
fun holiday(d:Day,h:Lunar,p:J):String{
 if(!p.b("iraq"))return ""
 return fixedHolidays[d.toString().takeLast(5)]?:when{
  h.m==10&&h.d<=3->"Eid al-Fitr"
  h.m==12&&h.d in 10..13->"Eid al-Adha"
  h.m==12&&h.d==18->"Eid al-Ghadir"
  h.m==1&&h.d in listOf(1,10)||h.m==3&&h.d==12->observances[h.m.toString()+"-"+h.d].orEmpty()
  else->""
 }
}
fun religiousAlerts(p:J):List<J>{
 if(!p.b("holyAlerts"))return emptyList()
 return Day.now().range(366).mapNotNull{d->
  val h=moonDate(d,p)
  val label=h.event.ifEmpty{holiday(d,h,p)}
  if(label=="")null else blank(d).put("id","holy"+d.toEpochDay()).put("name",label).put("time",540).put("lead",0)
 }
}
val places=listOf("Mosul","Baghdad","Basra","Erbil","Najaf","Karbala","Custom")
val coords=listOf(36.34 to 43.13,33.315 to 44.366,30.51 to 47.78,36.19 to 44.01,32.0 to 44.33,32.62 to 44.02)
fun J.position()=optDouble("lat",36.34) to optDouble("lon",43.13)
fun solar(d:Day,lat:Double,lon:Double,zone:ZoneId):List<Int?>{
 val g=2*PI/d.lengthOfYear()*(d.dayOfYear-1)
 val eq=229.18*(.000075+.001868*cos(g)-.032077*sin(g)-.014615*cos(2*g)-.040849*sin(2*g))
 val dec=.006918-.399912*cos(g)+.070257*sin(g)-.006758*cos(2*g)+.000907*sin(2*g)-.002697*cos(3*g)+.00148*sin(3*g)
 val phi=Math.toRadians(lat)
 val noon=720-4*lon-eq+d.atTime(12,0).atZone(zone).offset.totalSeconds/60
 fun at(angle:Double,sign:Int):Int?{
  val c=(sin(angle)-sin(phi)*sin(dec))/(cos(phi)*cos(dec))
  if(abs(c)>1)return null
  return Math.floorMod((noon+sign*4*Math.toDegrees(acos(c))).roundToInt(),1440)
 }
 return listOf(at(Math.toRadians(-18.0),-1),at(Math.toRadians(-.833),-1),Math.floorMod(noon.roundToInt(),1440),at(atan(1/(1+tan(abs(phi-dec)))),1),at(Math.toRadians(-.833),1),at(Math.toRadians(-17.0),1))
}
@Composable fun Planner.Prayers(d:Day){
 val (lat,lon)=pref.position()
 val zone=if(pref.str("city")=="Custom")ZoneId.systemDefault() else ZoneId.of("Asia/Baghdad")
 val times=solar(d,lat,lon,zone)
 fun label(i:Int)=times[i]?.let{time(it)}?:"—"
 Panel(C.hero){
  T(pref.str("city").ifBlank{"Mosul"}+" · "+d.short,18,C.ink)
  repeat(2){row->gap();Row{repeat(3){i->val k=row*3+i
   Column(M.weight(1f)){small(listOf("Fajr","Sunrise","Dhuhr","Asr","Maghrib","Isha")[k],color=C.ink);T(label(k),14,C.ink)}
  }}}
  gap();T("Suhoor by "+label(0)+" · Iftar "+label(4),14,C.ink)
  small("Estimated · 18° / 17° · "+zone.id,color=C.ink)
 }
}
@Composable fun Planner.Faith(){
 Drop("Observances",listOf("All traditions","Sunni","Shia"),pref.num("tradition")){change("tradition",it)}
 gap()
 Setting("calendar","Iraqi public holidays","National and lunar dates · estimates",pref.b("iraq"),0,3){change("iraq",!pref.b("iraq"))}
 Setting("clock","Observance reminders","9 AM on the day",pref.b("holyAlerts"),1,3){change("holyAlerts",!pref.b("holyAlerts"));if(pref.b("holyAlerts"))askAlerts()}
 Setting("moon","Prayer times","Sunrise, Suhoor and Iftar",pref.b("prayer"),2,3){change("prayer",!pref.b("prayer"))}
 PlacePicker()
 if(pref.b("prayer")){gap();Prayers(date)}
 Title("Date converter")
 var chosen by remember{mutableStateOf(date)}
 val h=hijri(chosen)
 Select("Gregorian",chosen.full){pick(chosen){chosen=it}}
 var y by remember(chosen){mutableStateOf(h.y.toString())}
 var m by remember(chosen){mutableIntStateOf(h.m-1)}
 var day by remember(chosen){mutableStateOf(h.d.toString())}
 Label("Hijri year");Field(y,"Year"){y=it.take(4)}
 Drop("Month",lunarMonths,m){m=it}
 Label("Day");Field(day,"Day"){day=it.take(2)}
 gap();Action("Convert"){
  runCatching{
   val cal=android.icu.util.IslamicCalendar()
   cal.calculationType=android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
   cal.isLenient=false;cal.clear();cal.set(y.toInt(),m,day.toInt(),12,0)
   val v=Instant.ofEpochMilli(cal.timeInMillis).atZone(ZoneId.systemDefault()).toLocalDate().minusDays(pref.num("shiftAH").toLong())
   require(v.year in 1901..2199);chosen=v
  }.onFailure{toast("Choose a valid Hijri date")}
 }
 gap();Setting("calendar",chosen.full,h.label){tab=0;visit(chosen,2)}
 if(pref.b("iraq")){
  Title("Iraqi public holidays")
  val rows=remember(pref,today){today.range(366).map{it to holiday(it,hijri(it),pref)}.filter{it.second!=""}}
  rows.forEachIndexed{i,(d,label)->Setting("star",label,d.full,i=i,n=rows.size){tab=0;visit(d,2)}}
 }
}
@Composable fun Planner.PlacePicker(){
 val index=places.indexOf(pref.str("city")).coerceAtLeast(0)
 var custom by remember{mutableStateOf(index==6)}
 Drop("Location",places,if(custom)6 else index){
  custom=it==6
  if(!custom){pref=pref.copyJ().put("city",places[it]).put("lat",coords[it].first).put("lon",coords[it].second);save();refreshWeather()}
 }
 if(custom){
  var lat by remember{mutableStateOf(pref.position().first.toString())}
  var lon by remember{mutableStateOf(pref.position().second.toString())}
  Label("Latitude");Field(lat,"Latitude"){lat=it};Label("Longitude");Field(lon,"Longitude"){lon=it}
  small("Custom locations use your phone’s time zone.");gap()
  Action("Use coordinates"){
   val a=lat.toDoubleOrNull();val b=lon.toDoubleOrNull()
   if(a!=null&&b!=null&&a in -90.0..90.0&&b in -180.0..180.0){pref=pref.copyJ().put("city","Custom").put("lat",a).put("lon",b);save();refreshWeather()}
   else toast("Check coordinates")
  }
 }
}
@Composable fun Planner.Countdowns(events:List<Pair<Day,Lunar>>){
 val dates=events.filter{it.second.event in listOf("Ramadan begins","Eid al-Fitr","Eid al-Adha")}.take(3)
 gap();Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)){
  dates.forEach{(d,h)->Column(M.weight(1f).clip(r(17)).background(C.card).press{lunar=d}.padding(10.dp)){
   T(h.event.removeSuffix(" begins"),12,C.muted)
   T(count((d.toEpochDay()-lunar.toEpochDay()).toInt(),"day"),16,C.accent)
  }}
 }
 gap();Setting("moon","Observances & prayer","Convert dates · Prayer times · Iraq"){open("faith")}
}
