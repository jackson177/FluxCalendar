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

val M=Modifier
val round=CircleShape
fun r(n:Int)=RoundedCornerShape(n.dp)
fun hex(s:String)=Color(android.graphics.Color.parseColor("#"+s))
fun mix(a:Color,b:Color,p:Float)=Color(a.red+(b.red-a.red)*p,a.green+(b.green-a.green)*p,a.blue+(b.blue-a.blue)*p)
val accents=listOf("c0c7cf","b2dfb5","ffc499","f5b8cf","b4ceff")
class Palette(private val c:Context,p:J,val dark:Boolean){
 val wall=Build.VERSION.SDK_INT>=31&&p.num("accent")==0
 val oled=p.num("theme")==3
 fun sys(id:Int,fallback:String)=if(wall)Color(c.getColor(id)) else hex(fallback)
 val a=sys(android.R.color.system_accent1_200,accents[p.num("accent")])
 val h=sys(android.R.color.system_accent1_800,"253147")
 val accent=if(dark)a else mix(hex("101826"),a,.32f)
 val on=if(dark)h else Color.White
 val bg=when{!dark->mix(hex("fafaff"),a,.08f);oled->Color.Black;else->sys(android.R.color.system_neutral1_900,"1c1c1e")}
 val fg=hex(if(dark)"f2f3f6" else "191c21")
 val card=when{!dark->mix(hex("eceef4"),a,.12f);oled->hex("17181a");else->sys(android.R.color.system_neutral2_800,"2e3032")}
 val raised=if(dark)mix(card,fg,.085f) else mix(hex("dfe2ea"),a,.16f)
 val nav=if(dark)sys(android.R.color.system_accent2_700,"404349") else mix(hex("d4def2"),a,.44f)
 val dock=when{!dark->mix(hex("f2f3f8"),a,.12f);oled->hex("101113");else->mix(mix(bg,card,.5f),sys(android.R.color.system_accent2_700,"414754"),.1f)}
 val hero=when{p.num("accent")!=0->if(dark)mix(bg,a,.21f) else mix(Color.White,a,.5f);dark->mix(h,hex("1c1c1e"),.22f);else->mix(hex("f0f4ff"),a,.48f)}
 val ink=if(!dark)accent else if(wall)Color(c.getColor(android.R.color.system_accent1_100)) else mix(a,Color.White,.45f)
 val muted=hex(if(dark)"c1c7ce" else "474c55")
 val red=hex(if(dark)"ffb4ab" else "a22727")
 val tones=(if(dark)listOf("a9cdf9","b9dfa1","f4afce","8edbd5","ffcf89","d9bfff") else listOf("335fa4","3e7027","a03967","10746e","915000","623c94")).mapIndexed{i,s->if(p.str("tone"+i).matches(Regex("[0-9a-fA-F]{6}")))hex(p.str("tone"+i)) else hex(s)}
}
val palette=staticCompositionLocalOf<Palette>{error("Missing colors")}
val C:Palette @Composable get()=palette.current
val planner=staticCompositionLocalOf<Planner>{error("Missing planner")}
val compactWindow=staticCompositionLocalOf{false}
val compact:Boolean @Composable get()=compactWindow.current
@Composable fun Modifier.press(name:String="",block:()->Unit):Modifier{
 val app=planner.current
 return this.then(if(name.isBlank())M else M.semantics{contentDescription=name}).clickable(role=Role.Button){app.buzz(name=="Save");block()}
}
@Composable fun T(s:String,n:Int=15,color:Color=C.fg,m:Modifier=M,lines:Int=2,bold:Boolean=true,localize:Boolean=true){
 Text(if(localize&&planner.current.pref.b("ar"))arabic(s) else s,m,color=color,fontSize=n.sp,lineHeight=(n*1.3f).sp,fontWeight=if(bold)FontWeight.Bold else FontWeight.Medium,
  letterSpacing=(when{n>=22->-.065f;n>=19->-.045f;else->-.02f}).em,maxLines=lines,overflow=TextOverflow.Ellipsis,fontFamily=FontFamily.Default)
}
@Composable fun small(s:String,m:Modifier=M,color:Color=C.muted)=T(s,13,color,m,3,false)
@Composable fun gap(n:Int=10)=Spacer(M.size(n.dp))
@Composable fun IconPath(key:String,color:Color=C.muted,n:Int=24,m:Modifier=M,fill:Boolean=false){
 val path=remember(key){androidx.core.graphics.PathParser.createPathFromPathData(paths.getValue(key))!!.asComposePath().apply{fillType=PathFillType.EvenOdd}}
 Canvas(m.size(n.dp)){scale(size.width/24f,size.height/24f,androidx.compose.ui.geometry.Offset.Zero){
  drawPath(path,color,style=if(fill)Fill else Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
 }}
}
@Composable fun Art(raw:String,m:Modifier,color:Color=C.ink){
 val hero=C.hero
 val svg=remember(raw,color,hero){
  fun css(c:Color)="#%06x".format(c.toArgb() and 0xffffff)
  com.caverock.androidsvg.SVG.getFromString(raw.replace("currentColor",css(color)).replace("var(--hero)",css(hero)).replace("<svg ","<svg xmlns=\"http://www.w3.org/2000/svg\" "))
 }
 Canvas(m){drawIntoCanvas{svg.renderToCanvas(it.nativeCanvas,android.graphics.RectF(0f,0f,size.width,size.height))}}
}
@Composable fun CircleButton(key:String,desc:String,n:Int=43,bg:Color=C.card,action:()->Unit){
 Box(M.size(n.dp).clip(round).background(bg).press(desc,action),Alignment.Center){IconPath(key,if(bg==C.bg)C.fg else C.muted,if(n<40)18 else 24)}
}
@Composable fun Chip(text:String,icon:String="",active:Boolean=false,tag:Boolean=false,choice:Boolean=false,action:()->Unit){
 val color=if(active)C.on else if(tag)C.muted else C.fg
 Row(M.clip(round).background(if(active)C.accent else if(tag||choice)C.card else C.raised).press(block=action).padding(horizontal=if(tag)11.dp else 14.dp,vertical=if(tag)6.dp else 10.dp),verticalAlignment=Alignment.CenterVertically){
  if(icon!=""){IconPath(icon,color,18);gap(5)};T(text,if(tag)12 else 13,color,lines=1,bold=!tag)
 }
}
@Composable fun Seg(labels:List<String>,choice:Int,action:(Int)->Unit){
 Row(M.fillMaxWidth().background(C.card,round).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
  labels.forEachIndexed{i,s->
   val shape=RoundedCornerShape(if(i==0)25.dp else 8.dp,if(i==labels.lastIndex)25.dp else 8.dp,if(i==labels.lastIndex)25.dp else 8.dp,if(i==0)25.dp else 8.dp)
   val active=i==choice
   Box(M.weight(1f).heightIn(min=if(compact)41.dp else 43.dp).clip(shape).background(if(active)C.accent else C.raised).semantics{selected=active}.press{action(i)},Alignment.Center){T(s,14,if(active)C.on else C.fg,lines=1)}
  }
 }
}
@Composable fun Title(text:String,sub:String="",end:@Composable ()->Unit={}){
 Row(M.fillMaxWidth().padding(top=if(compact)8.dp else 16.dp,bottom=if(compact)5.dp else 7.dp,start=2.dp),verticalAlignment=Alignment.CenterVertically){
  T(text,21);if(sub!=""){gap(5);small(sub)};Spacer(M.weight(1f));end()
 }
}
@Composable fun Panel(color:Color=C.card,pad:Int=16,body:@Composable ColumnScope.()->Unit){
 Column(M.fillMaxWidth().background(color,r(26)).padding(pad.dp),content=body)
}
@Composable fun Cell(index:Int=0,total:Int=1,action:(()->Unit)?=null,body:@Composable RowScope.()->Unit){
 val top=if(index==0)26.dp else 7.dp
 val bottom=if(index==total-1)26.dp else 7.dp
 if(index>0)gap(4)
 Row(M.fillMaxWidth().heightIn(min=if(compact)64.dp else 68.dp).clip(RoundedCornerShape(top,top,bottom,bottom)).background(C.card).then(if(action!=null)M.press(block=action) else M).padding(horizontal=13.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp),content=body)
}
@Composable fun Medal(key:String,tone:Color=C.accent,bg:Color=C.raised,action:(()->Unit)?=null){
 Box(M.size(45.dp).clip(r(16)).background(bg).then(if(action!=null)M.press(key,action) else M),Alignment.Center){IconPath(key,tone)}
}
@Composable fun Setting(key:String,label:String,sub:String="",checked:Boolean?=null,i:Int=0,n:Int=1,action:()->Unit){
 Cell(i,n,action){
  Medal(key)
  Column(M.weight(1f)){T(label);if(sub!="")small(sub)}
  IconPath(when(checked){true->"check";false->"circle";else->"right"})
 }
}
@Composable fun Badge(inverse:Boolean=false){
 val bg=if(inverse)C.on else C.accent
 val fg=if(inverse)C.accent else C.bg
 Box(M.scale(if(inverse).76f else 1f).size(34.dp,30.dp).background(bg,RoundedCornerShape(8.dp,8.dp,12.dp,12.dp)),Alignment.Center){
  T(Day.now().dayOfMonth.toString(),17,fg,M.offset(y=2.dp))
  for(x in listOf(-7,7))Box(M.offset(x.dp,(-15).dp).size(4.dp,10.dp).background(fg,round).padding(bottom=2.dp).background(bg,round))
 }
}
