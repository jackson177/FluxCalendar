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

class MainActivity:ComponentActivity(){
 lateinit var app:Planner
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  app=Planner(this)
  setContent{MaterialTheme{if(app.ready)app.Root()}}
  app.load()
 }
 override fun onNewIntent(intent:Intent){super.onNewIntent(intent);setIntent(intent);if(app.ready)app.checkWidget()}
 override fun onStop(){super.onStop();if(!isChangingConfigurations)app.lock()}
 override fun onResume(){
  super.onResume()
  DateIcon.refresh(this)
  if(app.ready){app.loadDevice();app.checkWidget()}
 }
}
fun clock(t:Int,military:Boolean)=LocalTime.ofSecondOfDay((t%1440)*60L).format(java.time.format.DateTimeFormatter.ofPattern(if(military)"HH:mm" else "h:mm a",Locale.US))
class Planner(val host:MainActivity){
 val scope=host.lifecycleScope
 val storage=Storage(host)
 var locked by mutableStateOf(false)
 var enableLock=false
 var feedJob:Job?=null
 var weatherJob:Job?=null
 val cloud=TasksClient(this)
 val contactPermission=host.registerForActivityResult(ActivityResultContracts.RequestPermission()){change("contacts",it);refreshFeeds()}
 val credential=host.registerForActivityResult(ActivityResultContracts.StartActivityForResult()){if(it.resultCode==-1)unlocked()}
 val sound=host.registerForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
  if(result.resultCode==-1)result.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)?.let{change("sound",it.toString())}
 }
 var ready by mutableStateOf(false)
 var items by mutableStateOf(emptyList<J>())
 var device by mutableStateOf(emptyList<J>())
 var pref by mutableStateOf(J())
 var avatar by mutableStateOf("")
 var tick by mutableIntStateOf(0)
 var today by mutableStateOf(Day.now())
 var date by mutableStateOf(today)
 var tab by mutableIntStateOf(0)
 var mode by mutableIntStateOf(0)
 var filter by mutableIntStateOf(0)
 var group by mutableIntStateOf(0)
 var sort by mutableStateOf(false)
 var sheet by mutableStateOf("")
 var reset by mutableIntStateOf(0)
 var focus by mutableStateOf(blank(today))
 var occurrence by mutableStateOf(today)
 var draft by mutableStateOf(blank(today))
 var split by mutableStateOf(false)
 var lunar by mutableStateOf(today)
 var batch by mutableStateOf(ImportBatch())
 var sourceTasks=false
 var metric by mutableIntStateOf(0)
 var nowMinute by mutableIntStateOf(LocalTime.now().toSecondOfDay()/60)
 var scrollY by mutableIntStateOf(0)
 var dragDay by mutableStateOf<Day?>(null)
 var dragFrom=today
 var dragTo=today
 val cells=linkedMapOf<Day,androidx.compose.ui.geometry.Rect>()
 var taskList by mutableStateOf("")
 var weather by mutableStateOf("")
 var extras by mutableStateOf(emptyList<J>())
 var google by mutableStateOf(emptyList<J>())
 var slide by mutableIntStateOf(0)
 var direction=1
 val schedule by derivedStateOf{tick;Schedule(items+device+extras+google,pref)}
 val start get()=pref.num("start",1)
 val dual get()=!pref.b("noAH")
 fun ms(n:Int)=if(still)0 else when(pref.num("speed",1)){0->n*2/3;2->n*3/2;else->n}
 val still get()=pref.b("still")
 fun time(t:Int)=clock(t,pref.b("clock"))
 fun times(e:J)=if(e.all)"All day" else time(e.time)+if(e.task)"" else " – "+time(e.end)+if(e.end>=1440)" (+1 day)" else ""
 fun on(d:Day)=schedule.on(d)
 fun toast(t:String)=Toast.makeText(host,t,Toast.LENGTH_SHORT).show()
 fun buzz(ok:Boolean=false){
  if(!pref.b("quiet"))host.window.decorView.performHapticFeedback(if((ok||pref.b("strong"))&&Build.VERSION.SDK_INT>=30)HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CLOCK_TICK)
 }
 fun open(key:String){sheet=key}
 fun close(){sheet=""}
 fun visit(d:Day,m:Int=mode){
  if(d.year !in 1901..2199)return
  date=d;mode=m;reset++;close()
 }
 fun navigate(n:Int){
  direction=n
  visit(when{tab==1->date.plusDays(31L*n);mode==0->date.plusMonths(n.toLong());mode==1->date.plusWeeks(n.toLong());mode==2->date.plusDays(n.toLong());else->date.plusYears(n.toLong())})
  slide++
 }
 fun details(e:J,d:Day){focus=e;occurrence=d;open("detail")}
 fun edit(e:J=blank(if(tab==2)today else date,tab==2),one:Boolean=false){
  draft=e.copyJ();if(e.task&&items.none{it.id==e.id}&&taskList!="")draft.put("list",taskList);split=one;open("edit")
 }
 fun change(k:String,v:Any){pref=pref.copyJ().put(k,v);save()}
 fun replace(e:J){items=items.filter{it.id!=e.id}+e;focus=e;save()}
 fun toggleTask(e:J,d:Day){if(e.b("google")){cloud.connect(e.str("account"),true,e);close();return};val next=e.copyJ();next.toggle("done",d.toString());replace(next);close()}
 private val writes=kotlinx.coroutines.channels.Channel<Triple<List<J>,J,String>>(kotlinx.coroutines.channels.Channel.CONFLATED)
 fun save(){
  tick++
  writes.trySend(Triple(items,pref,avatar))
 }
 fun load(){
  scope.launch{
   val state=try{withContext(Dispatchers.IO){storage.load()}}catch(e:Exception){
    android.util.Log.e("Flux","Migration failed",e)
    android.app.AlertDialog.Builder(host).setTitle("Couldn’t load calendar").setMessage("Your original data is still on this device.").setPositiveButton("Retry"){_,_->load()}.setCancelable(false).show();return@launch
   }
   items=state.first;pref=state.second;avatar=state.third
   mode=pref.num("default");lock();ready=true;loadDevice();save();refreshFeeds();checkWidget()
   for((plans,settings,image) in writes)try{
    withContext(Dispatchers.IO){storage.save(plans,settings,image)}
   }catch(e:Exception){toast("Could not save changes")}
  }
 }
 val notifications=host.registerForActivityResult(ActivityResultContracts.RequestPermission()){if(!it)toast("Reminders need notification permission")}
 val permission=host.registerForActivityResult(ActivityResultContracts.RequestPermission()){change("device",it);loadDevice()}
 fun loadDevice(){
  if(!pref.b("device")||host.checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=0){device=emptyList();return}
  scope.launch{
   val found=runCatching{withContext(Dispatchers.IO){deviceEvents(host)}}.getOrDefault(emptyList())
   if(pref.b("device"))device=found
  }
 }
 val picture=host.registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)scope.launch{
   try{
    avatar=withContext(Dispatchers.IO){
     val options=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
     fun decode()=host.contentResolver.openInputStream(uri).use{android.graphics.BitmapFactory.decodeStream(it,null,options)}
     decode();options.inJustDecodeBounds=false;options.inSampleSize=1
     while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize>768)options.inSampleSize*=2
     val out=java.io.ByteArrayOutputStream()
     android.media.ThumbnailUtils.extractThumbnail(decode(),192,192).compress(android.graphics.Bitmap.CompressFormat.JPEG,92,out)
     "data:image/jpeg;base64,"+android.util.Base64.encodeToString(out.toByteArray(),2)
    };save();close()
   }catch(e:Exception){toast("Could not open photo")}
  }
 }
 val attach=host.registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)runCatching{
   host.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
   draft=draft.copyJ().also{if(uri.toString() !in it.values("files"))it.toggle("files",uri.toString())}
  }.onFailure{toast("File access unavailable")}
 }
 val files=host.registerForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)scope.launch{
   try{
    batch=withContext(Dispatchers.IO){importFile(host.contentResolver.openInputStream(uri)!!,sourceTasks,items+device)}
    open("review")
   }catch(e:Exception){toast("Choose a readable export under 8 MB uncompressed")}
  }
 }
 fun systemEvent(e:J,d:Day){
  val a=d.atStartOfDay(if(e.all)ZoneOffset.UTC else ZoneId.systemDefault()).plusMinutes(if(e.all)0L else e.time.toLong())
  runCatching{host.startActivity(Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
   .putExtra("title",e.title).putExtra("eventLocation",e.str("place")).putExtra("description",e.str("notes"))
   .putExtra("allDay",e.all).putExtra("beginTime",a.toInstant().toEpochMilli()).putExtra("endTime",a.plusMinutes(if(e.all)1440L else e.num("len").toLong()).toInstant().toEpochMilli()))}.onFailure{toast("No calendar editor available")}
 }
}
