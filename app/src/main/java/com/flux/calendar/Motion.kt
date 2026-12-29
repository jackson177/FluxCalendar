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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

val scenes=listOf("Snow peaks","Blossoms","Meadows","Showers","Wildflowers","Coast","Palms","Sunset","Harvest","Maples","Mist","Village")
@Composable fun Planner.zoomable():Modifier=M.pointerInput(mode){
 awaitEachGesture{
  awaitFirstDown(false)
  var factor=1f
  var switched=false
  do{
   val event=awaitPointerEvent()
   if(event.changes.size>=2){
    factor*=event.calculateZoom()
    event.changes.forEach{it.consume()}
    if(!switched&&(factor>1.25f||factor<.78f)){
     val order=listOf(3,0,1,2)
     mode=order[(order.indexOf(mode)+if(factor>1)1 else -1).coerceIn(0,3)]
     reset++;buzz();switched=true
    }
   }
  }while(event.changes.any{it.pressed})
 }
}
fun Planner.movePlan(e:J,d:Day,to:Day){
 if(e.b("device")||e.b("google"))return toast("Edit in the source calendar")
 if(d==to&&!e.b("inbox"))return
 val updated=e.copyJ().put("date",to.toString()).put("inbox",false)
 if(e.freq>0){
  updated.put("id",uid()).put("freq",0).put("until","").put("skip",JSONArray()).put("done",JSONArray()).put("origin","")
  val original=e.copyJ().also{it.toggle("skip",d.toString())}
  items=items.map{if(it.id==e.id)original else it}
 }
 if(e.done(d)){if(e.freq==0)updated.toggle("done",d.toString());if(!updated.done(to))updated.toggle("done",to.toString())}
 updated.optJSONObject("checked")?.let{it.put(to.toString(),it.remove(d.toString()))}
 replace(updated);buzz(true);toast("Moved to "+to.short)
}
@Composable fun Planner.dayDrag(d:Day):Modifier{
 var origin by remember{mutableStateOf(Offset.Zero)}
 return M.onGloballyPositioned{origin=it.positionInRoot();cells[d]=Rect(origin,Size(it.size.width.toFloat(),it.size.height.toFloat()))}
  .pointerInput(d){
   var pos=Offset.Zero
   detectDragGesturesAfterLongPress(onDragStart={pos=origin+it;buzz();dragDay=d},onDragCancel={dragDay=null},onDragEnd={
    val to=dragDay;dragDay=null
    if(to==d)edit(blank(d)) else if(to!=null){
     val rows=on(d).filter{!it.b("device")&&!it.b("google")}
     when(rows.size){0->edit(blank(to));1->movePlan(rows.first(),d,to);else->{dragFrom=d;dragTo=to;open("move")}}
    }
   }){change,delta->change.consume();pos+=delta;dragDay=cells.entries.firstOrNull{it.value.contains(pos)}?.key}
  }
}
@Composable fun Planner.TaskDrag(e:J,d:Day,order:List<J>):Modifier{
 var dx by remember{mutableFloatStateOf(0f)}
 var dy by remember{mutableFloatStateOf(0f)}
 return M.graphicsLayer{translationX=dx;translationY=dy;alpha=if(dy==0f)1f else .82f}
  .pointerInput(e.id,d){
   detectHorizontalDragGestures(onDragCancel={dx=0f},onDragEnd={
    if(dx>60.dp.toPx())toggleTask(e,d)
    if(dx<(-60).dp.toPx())pick(d){movePlan(e,d,it)}
    dx=0f
   }){_,v->dx+=v}
  }.pointerInput(order){
   detectDragGesturesAfterLongPress(onDragStart={buzz()},onDragCancel={dy=0f},onDragEnd={
    val index=order.indexOf(e)
    if(index>=0){
     val row=order.toMutableList()
     row.removeAt(index);row.add((index+dy/size.height).roundToInt().coerceIn(0,row.size),e)
     val ranks=row.mapIndexed{i,v->v.id to i}.toMap()
     items=items.map{v->ranks[v.id]?.let{v.copyJ().put("rank",it)}?:v};save()
    };dy=0f
   }){_,delta->dy+=delta.y}
  }
}
@Composable fun Planner.DayTimeline(d:Day){
 val list=on(d)
 if(list.isEmpty())return
 val hasOverlap=list.any{e->!e.all&&!e.task&&list.any{it!=e&&!it.task&&!it.all&&it.time-it.travel()<e.end&&it.end>e.time-e.travel()}}
 if(hasOverlap||d==today){
  Panel(pad=12){
   if(d==today)small("Now · "+time(nowMinute),color=C.accent)
   if(hasOverlap)small("Overlapping plans",color=C.red)
   list.filter{!it.all&&!it.task}.forEach{e->
    BoxWithConstraints(M.fillMaxWidth().height(12.dp).padding(vertical=2.dp).background(C.raised,round)){
     Box(M.offset(x=maxWidth*(e.time/1440f)).width(maxWidth*max(.02f,e.num("len")/1440f)).fillMaxHeight().background(C.tones[e.cat],round))
     if(d==today)Box(M.offset(x=maxWidth*(nowMinute/1440f)).width(2.dp).fillMaxHeight().background(C.fg))
    }
   }
  };gap(5)
 }
 list.forEachIndexed{i,e->
  Row{
   Column(M.width(21.dp),horizontalAlignment=Alignment.CenterHorizontally){
    Box(M.width(2.dp).height(25.dp).background(C.raised))
    Box(M.size(10.dp).background(C.tones[e.cat],round))
    Box(M.width(2.dp).height(35.dp).background(C.raised))
   }
   Column(M.weight(1f)){
    if(e.travel()>0)small("Leave at "+time((e.time-e.travel()+1440)%1440)+" · "+minutes(e.travel()))
    Entry(e,d,i,list.size)
   }
  }
 }
}
