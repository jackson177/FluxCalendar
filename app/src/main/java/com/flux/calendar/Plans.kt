package com.flux.calendar

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.*
import org.json.*
import android.content.Context
import androidx.room.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.first

typealias Day=LocalDate
typealias J=JSONObject
val categories=listOf("Personal","Work","Family","Health","Celebration","Device")
val symbols=listOf("person","work","heart","task","star","calendar")
val repeats=listOf("Never","Daily","Weekdays","Weekly","Monthly","Yearly")
val leads=listOf(-1,0,5,10,30,60,1440)
fun Day.f(pattern:String)=format(DateTimeFormatter.ofPattern(pattern,Locale.US))
val Day.short get()=f("MMM d")
val Day.full get()=f("EEE, MMM d, yyyy")
fun Day.week(start:Int)=minusDays(Math.floorMod(dayOfWeek.value-start,7).toLong())
fun Day.range(count:Int)=List(count){plusDays(it.toLong())}
fun count(n:Int,unit:String)=n.toString()+" "+unit+if(n==1)"" else "s"
fun J.str(k:String)=optString(k,"")
fun J.b(k:String)=optBoolean(k)
fun J.num(k:String,n:Int=0)=optInt(k,n)
fun J.arr(k:String)=optJSONArray(k)?:JSONArray()
fun J.values(k:String)=arr(k).let{a->List(a.length()){a.get(it).toString()}}
fun J.copyJ()=J(toString())
fun J.toggle(k:String,v:Any){
 val a=arr(k)
 val i=(0 until a.length()).firstOrNull{a[it].toString()==v.toString()}
 if(i==null)a.put(v) else a.remove(i)
 put(k,a)
}
fun uid()=UUID.randomUUID().toString().replace("-","")
fun blank(d:Day,task:Boolean=false)=J().put("id",uid()).put("name","").put("date",d.toString()).put("time",minOf(1380,(LocalTime.now().hour+1)*60)).put("len",60).put("place","").put("notes","").put("task",task).put("all",false).put("freq",0).put("cat",0).put("until","").put("done",JSONArray()).put("skip",JSONArray()).put("lead",-1)
val J.day get()=Day.parse(getString("date"))
val J.title get()=str("name")
val J.id get()=str("id")
val J.time get()=num("time")
val J.end get()=time+num("len")
val J.task get()=b("task")
val J.all get()=b("all")
val J.cat get()=num("cat")
val J.freq get()=num("freq")
fun J.done(d:Day)=d.toString() in values("done")
fun J.matchesDate(d:Day):Boolean{
 if(b("inbox"))return false
 val s=d.toString()
 if(s<str("date")||str("until").let{it.isNotEmpty()&&s>it}||s in values("skip"))return false
 if(s==str("date"))return true
 return when(freq){
  1->true
  2->d.dayOfWeek.value<=5
  3->d.dayOfWeek==day.dayOfWeek
  4->d.dayOfMonth==day.dayOfMonth
  5->MonthDay.from(d)==MonthDay.from(day)
  else->false
 }
}
// Jump between candidate dates instead of expiring after a fixed look-ahead.
fun J.reminderDates(from:Day):Sequence<Day> = sequence {
 if(b("inbox"))return@sequence
 val anchor=day
 val stop=str("until").takeIf{it.isNotEmpty()}?.let{Day.parse(it)} ?: Day.MAX
 val completed=values("done").toHashSet()
 var d=maxOf(anchor,from)
 if(freq==3)d=d.with(java.time.temporal.TemporalAdjusters.nextOrSame(anchor.dayOfWeek))
 while(d<=stop){
  if(matchesDate(d)&&d.toString() !in completed)yield(d)
  d=when(freq){
   1,2->d.plusDays(1)
   3->d.plusWeeks(1)
   4,5->{
    // Keep the original day, even after February or a short month.
    var month=YearMonth.from(d)
    if(freq==5)month=month.withMonth(anchor.monthValue)
    if(month<YearMonth.from(d)||month==YearMonth.from(d)&&anchor.dayOfMonth<=d.dayOfMonth)
     month=month.plusMonths(if(freq==4)1L else 12L)
    while(!month.isValidDay(anchor.dayOfMonth))month=month.plusMonths(if(freq==4)1L else 12L)
    month.atDay(anchor.dayOfMonth)
   }
   else->return@sequence
  }
 }
}
fun JSONArray.rows()=List(length()){getJSONObject(it)}
fun verified(raw:String)=JSONArray(raw).rows().onEach{
 require(it.id.matches(Regex("[a-z0-9]{1,50}")) && it.title.isNotBlank() && it.day.year in 1901..2199 && it.cat in 0..4 && it.freq in 0..5 && it.time in 0..1439 && it.num("len") in 1..1440)
 require(!it.b("google")&&!it.b("device")&&it.num("priority") in 0..3&&it.num("occasion") in 0..2)
 require(it.values("files").all{uri->uri.startsWith("content://")})
 (it.values("done")+it.values("skip")).forEach{v->Day.parse(v)}
 require(it.str("until").isEmpty()||Day.parse(it.str("until"))>=it.day)
}
class Schedule(items:List<J>,val pref:J){
 val active=items.filter{it.cat.toString() !in pref.values("hidden")}
 private val singles=active.filter{it.freq==0&&!it.b("inbox")}.groupBy{it.str("date")}
 private val series=active.filter{it.freq!=0}
 private val cache=mutableMapOf<Day,List<J>>()
 fun on(d:Day)=cache.getOrPut(d){
  (singles[d.toString()].orEmpty()+series).filter{it.matchesDate(d)}.sortedBy{if(it.all)-1 else it.time}
 }
 // Minutes relative to d. Travel can start the evening before an event.
 private fun occupied(d:Day,ignore:String,days:Int)=(-1..days).flatMap{offset->
  on(d.plusDays(offset.toLong())).filter{!it.task&&it.id!=ignore}.map{
   val start=(if(it.all)0 else it.time)+offset*1440
   Triple(start-if(it.all)0 else it.travel(),start+if(it.all)1440 else it.num("len"),it.title)
  }
 }.sortedBy{it.first}
 fun intervals(d:Day,ignore:String="")=occupied(d,ignore,1).filter{it.second>0&&it.first<1440}
 fun conflicts(e:J):List<String>{
  if(e.task||e.all||e.num("len") !in 1..1440)return emptyList()
  val begin=e.time-e.travel()
  return occupied(e.day,e.id,if(e.end>1440)2 else 1)
   .filter{it.first<e.end&&it.second>begin}.map{it.third}.distinct()
 }
 fun slots(d:Day)=buildList<Pair<Int,Int>>{
  var p=pref.num("from",9)*60
  val stop=pref.num("to",18)*60
  for((a,b) in intervals(d)+Triple(stop,stop,"")){
   if(minOf(a,stop)-p>=30)add(p to minOf(a,stop))
   p=maxOf(p,b)
   if(p>=stop)break
  }
 }
}

@Entity data class Record(@PrimaryKey val key:String,val payload:String)
@Dao interface Records{
 @Query("SELECT * FROM Record ORDER BY rowid") suspend fun read():List<Record>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun write(rows:List<Record>)
 @Query("DELETE FROM Record WHERE `key`=:key") suspend fun drop(key:String)
}
@Database(entities=[Record::class],version=1,exportSchema=false)
abstract class CalendarDb:RoomDatabase(){abstract fun records():Records}
private val Context.store by preferencesDataStore("calendar")
class Storage(val c:Context){
 private val db=Room.databaseBuilder(c.applicationContext,CalendarDb::class.java,"calendar.db").build()
 private val settings=stringPreferencesKey("prefs")
 private val avatar=stringPreferencesKey("avatar")
 private val migrated=booleanPreferencesKey("migrated")
 private var last=emptyMap<String,String>()
 suspend fun load():Triple<List<J>,J,String>{
  var prefs=c.store.data.first()
  if(prefs[migrated]!=true){
   val old=Legacy.read(c)
   val rows=verified(old["events"]?:"[]")
   val config=J(old["prefs"]?:"{}")
   db.records().write(rows.map{Record(it.id,it.toString())})
   prefs=c.store.edit{
    it[settings]=config.toString()
    it[avatar]=old["avatar"]?.let{v->JSONTokener(v).nextValue() as? String}.orEmpty()
    it[migrated]=true
   }
  }
  val rows=db.records().read()
  last=rows.associate{it.key to it.payload}
  return Triple(rows.map{J(it.payload)},J(prefs[settings]?:"{}"),prefs[avatar].orEmpty())
 }
 suspend fun save(items:List<J>,pref:J,photo:String){
  val next=items.associate{it.id to it.toString()}
  db.withTransaction{
   (last.keys-next.keys).forEach{db.records().drop(it)}
   db.records().write(next.filter{last[it.key]!=it.value}.map{Record(it.key,it.value)})
  }
  last=next
  c.store.edit{it[settings]=pref.toString();it[avatar]=photo}
  runCatching{autoBackup(c,pref,items)}
  val visible=if(pref.b("lock"))emptyList() else items.filter{!it.b("inbox")&&it.cat.toString() !in pref.values("hidden")}
  c.getSharedPreferences("reminders",0).edit().putString("config",pref.toString()).putString("widget",JSONArray(visible).toString()).putBoolean("clock",pref.b("clock")).apply()
  AgendaWidget.refresh(c)
  refreshTiles(c)
  val alarms=items.filterNot{it.b("inbox")}.flatMap{e->
   (e.values("alerts").mapNotNull{it.toIntOrNull()}+e.num("lead",-1)).distinct().filter{it in 0..1440}.map{lead->
    e.copyJ().put("id",e.id+"-"+lead).put("lead",lead).put("time",if(e.all)540 else e.time)
   }
  }+religiousAlerts(pref)+pref.arr("snoozed").rows().filter{it.day>=Day.now()}
  Reminders.update(c,JSONArray(alarms).toString())
 }
}
