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
@Composable fun Planner.Season(){
 val month=date.monthValue
 val h=hijri(date)
 val special=h.m==9||h.m==10&&h.d<=3||h.m==12&&h.d in 10..13
 val motion=if(still)0f else rememberInfiniteTransition(label="Sky").animateFloat(0f,1f,infiniteRepeatable(tween(9500,easing=LinearEasing)),label="Drift").value
 val accent=C.accent
 val dark=C.dark
 val ink=C.ink
 val scroll=scrollY
 Crossfade(month,animationSpec=tween(ms(340)),label="Seasons"){m->
  val sky=listOf("a3c6ea","f6bcca","a7dbc2","98bad4","fed19e","80d6e9","7cdbce","f39581","f5c786","eb9973","acb6cf","bccff5")[m-1]
  Box(M.fillMaxSize().background(mix(hex(sky),accent,.22f))){
   if(m !in 6..8)Art(landscapes[m-1],M.fillMaxSize().graphicsLayer{translationY=scroll.coerceAtMost(60)*.1f;scaleX=1.04f;translationX=sin(motion*6.28f)*5f})
   Canvas(M.fillMaxSize()){
    scale(size.width/330f,size.height/90f,Offset.Zero){
     val leaf=hex(listOf("284766","773e64","39634c","30536b","386754","23647f","0b5657","713956","86483b","8a382a","445071","34466a")[m-1])
     val sun=hex("ffe5a6")
     if(m in 6..8){
      drawCircle(sun,if(m==8)30f else 17f,Offset(237f,if(m==8)47f else 23f))
      drawRect(if(m==8)hex("ad617d") else hex("408ca1"),Offset(0f,53f),Size(330f,37f))
      repeat(9){i->val x=220+sin(motion*6.28f+i)*10;drawLine(sun.copy(alpha=.6f),Offset(x,55f+i*4),Offset(x+20,55f+i*4),1.5f)}
      drawOval(leaf,Offset(96f,67f),Size(139f,60f))
      if(m==7){
       drawLine(leaf,Offset(191f,80f),Offset(206f,26f),6f)
       repeat(6){rotate(it*54f,Offset(206f,26f)){drawOval(leaf,Offset(202f,20f),Size(34f,11f))}}
      }else{
       val sail=Path().apply{moveTo(194f,52f);lineTo(213f,22f);lineTo(213f,52f);close()}
       drawPath(sail,Color.White);drawRoundRect(leaf,Offset(190f,54f),Size(34f,7f),CornerRadius(7f))
      }
     }
     if(m in listOf(2,3,5,9,10)){
      repeat(24){i->
       val x=150f+i*47%181;val y=if(m==3||m==5)66f+i*7%24 else (i*17+90*motion)%90
       val petal=when(m){2->hex("ffbfd4");3->hex("e9ff95");5->if(i%2==0)Color.White else hex("ff97a5");9->sun;else->hex("ff7a37")}
       if(m==5||m==3){repeat(5){k->drawCircle(petal,2.1f,Offset(x+cos(k*1.256f)*3,y+sin(k*1.256f)*3))};drawCircle(sun,1.5f,Offset(x,y))}
       else rotate(i*23f+motion*180f,Offset(x,y)){drawOval(petal,Offset(x,y),Size(6f,3.5f))}
      }
     }
     if(m==4||m==1||m==12)repeat(45){i->
      val x=152f+i*71%180;val y=(i*37+motion*180)%90
      if(m==4)drawLine(Color.White.copy(alpha=.56f),Offset(x,y),Offset(x-3,y+7),1.2f)
      else drawCircle(Color.White,1.2f,Offset(x,y))
     }
     if(m==12)repeat(3){i->
      val x=170f+24*i;val y=53f+i%2*9
      drawRect(leaf,Offset(x,y),Size(23f,20f))
      drawPath(Path().apply{moveTo(x-3,y);lineTo(x+11,y-15);lineTo(x+26,y);close()},Color.White)
      drawRect(sun,Offset(x+7,y+5),Size(6f,9f))
     }
     if(m==11)repeat(5){drawOval(Color.White.copy(alpha=.26f),Offset(110f+12*it+sin(motion*6.28f)*15,35f+10*it),Size(190f,19f))}
     drawRect(if(dark)hex("122045").copy(alpha=.26f) else accent.copy(alpha=.06f))
    }
   }
   if(special)Art(mosque,M.align(Alignment.BottomEnd).padding(end=55.dp).width(105.dp).fillMaxHeight(),ink)
  }
 }
}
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
