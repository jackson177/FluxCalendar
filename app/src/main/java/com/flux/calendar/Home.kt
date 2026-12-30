package com.flux.calendar

import android.content.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.foundation.selection.*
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

@Composable fun Planner.Root(){
 val dark=if(pref.num("theme")==0)isSystemInDarkTheme() else pref.num("theme")!=1
 val colors=remember(pref,dark){Palette(host,pref,dark)}
 LaunchedEffect(dark){
  val style=if(dark)SystemBarStyle.dark(0) else SystemBarStyle.light(0,0)
  host.enableEdgeToEdge(style,style)
  if(Build.VERSION.SDK_INT>=29)host.window.isNavigationBarContrastEnforced=false
 }
 LaunchedEffect(Unit){while(true){delay(15000);nowMinute=LocalTime.now().toSecondOfDay()/60;val d=Day.now();if(today!=d){if(date==today)date=d;today=d}}}
 CompositionLocalProvider(palette provides colors,planner provides this,LocalLayoutDirection provides if(pref.b("ar"))LayoutDirection.Rtl else LayoutDirection.Ltr){
  if(locked){
   Box(M.fillMaxSize().background(C.bg),Alignment.Center){Action("Unlock Flux Calendar"){unlock(false)}}
   return@CompositionLocalProvider
  }
  LaunchedEffect(pref.values("accounts")){
   while(true){
    for(name in pref.values("accounts")){
     if(!cloud.busy)cloud.connect(name)
     while(cloud.busy)delay(500)
    }
    delay(120000)
   }
  }
  LaunchedEffect(pref.b("device")){
   while(true){delay(60000);if(pref.b("device"))loadDevice()}
  }
  LaunchedEffect(Unit){while(true){delay(1800000);refreshFeeds()}}
  val scroll=key(tab,mode){rememberScrollState()}
  val fold=remember(reset,tab,mode,pref){MonthFold(ms(170))}
  var mini by remember(scroll){mutableStateOf(false)}
  LaunchedEffect(scroll){
   var anchor=0
   snapshotFlow{scroll.value}.collect{
    if(it==0||kotlin.math.abs(it-anchor)>32){mini=it>anchor;anchor=it}
   }
  }
  LaunchedEffect(reset){scroll.scrollTo(0);mini=false}
  val appear=remember(tab,mode){Animatable(if(still)1f else 0f)}
  LaunchedEffect(appear){appear.animateTo(1f,tween(ms(220),easing=LinearOutSlowInEasing))}
  BackHandler(sheet!=""||tab!=0||mode!=0){if(sheet!="")close() else{tab=0;mode=0;reset++}}
  BoxWithConstraints(M.fillMaxSize().background(C.bg).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),contentAlignment=Alignment.TopCenter){
   CompositionLocalProvider(compactWindow provides (maxHeight<=790.dp)){
   Column(M.widthIn(max=680.dp).fillMaxSize().statusBarsPadding().then(if(sheet!="")M.clearAndSetSemantics{} else M)){
    Header()
    Column(M.weight(1f).fillMaxWidth().then(if(tab==0)zoomable().nestedScroll(fold) else M).graphicsLayer{alpha=if(tab==0)1f else .65f+.35f*appear.value}.verticalScroll(scroll).padding(horizontal=15.dp)){
     gap(4)
     when(tab){0->CalendarPage(fold,appear);1->AgendaPage();2->TasksPage();else->MenuPage()}
     gap(14)
    }
    if(tab!=3)Controls(mini)
    Nav()
   }
   if(sheet!="")Overlay()
   }
  }
 }
}
@Composable fun Planner.Header(){
 val width=LocalConfiguration.current.screenWidthDp
 Row(M.fillMaxWidth().padding(horizontal=15.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
  Box(M.press("Quick add"){open("quick")}){Badge()}
  T("flux "+listOf("calendar","agenda","tasks","menu")[tab],(width*.07).toInt().coerceIn(22,30),C.fg,M.weight(1f),1)
  CircleButton("search","Search"){open("search")}
  Box(M.size(46.dp).clip(round).border(2.dp,C.accent,round).press("Profile"){open("profile")}.padding(4.dp).clip(round).background(C.hero),Alignment.Center){
   val image=remember(avatar){runCatching{val bytes=android.util.Base64.decode(avatar.substringAfter(","),0);android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)?.asImageBitmap()}.getOrNull()}
   if(image!=null)Image(image,null,M.fillMaxSize()) else if(pref.str("name").isNotBlank())T(pref.str("name").take(1).uppercase(),16,C.ink) else IconPath("person",C.ink)
  }
 }
}
@Composable fun Planner.Nav(){
 Box(M.fillMaxWidth().background(C.dock).navigationBarsPadding()){
  Row(M.fillMaxWidth().selectableGroup()){
   listOf("Calendar","Agenda","Tasks","Menu").forEachIndexed{i,s->
    val active=tab==i
    Column(M.weight(1f).selectable(selected=active,role=Role.Tab,onClick={
     if(!active)buzz()
     tab=i;reset++
    }).padding(top=11.dp,bottom=10.dp),horizontalAlignment=Alignment.CenterHorizontally){
     Box(M.size(56.dp,32.dp),Alignment.Center){
      if(active){
       val width=remember{Animatable(if(still)1f else .2f)}
       LaunchedEffect(Unit){width.animateTo(1f,tween(ms(240),easing=LinearOutSlowInEasing))}
       Box(M.fillMaxHeight().fillMaxWidth(width.value).background(C.nav,round))
      }
      IconPath(if(active)"filled"+i else listOf("calendar","agenda","task","menu")[i],
       if(active)C.fg else C.muted,25,fill=active)
     }
     gap(4);T(s,13,if(active)C.fg else C.muted,lines=1)
    }
   }
  }
 }
}
@Composable fun Planner.Controls(mini:Boolean){
 val d=if(tab==2)today else date
 val plans=on(d)
 val e=plans.firstOrNull{!it.done(d)&&!it.all&&(d!=today||it.end>nowMinute)}
 Row(M.fillMaxWidth().padding(horizontal=15.dp,vertical=if(compact)6.dp else 10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
  Column(M.weight(1f).press{when{tab==2->{tab=0;visit(today)};e!=null->details(e,d);else->open("free")}}){
   if(e!=null&&tab!=2){T(d.short+" · "+time(e.time),12,C.muted,lines=1);T(e.title,15,lines=1)}
   else{T(if(tab==2)"Today" else d.short);T(if(tab==2)"Open calendar" else if(plans.isEmpty())"Find free time" else count(plans.size,"item")+" · Find time",12,C.muted,lines=1)}
  }
  Row(M.height(54.dp).clip(RoundedCornerShape(20.dp,6.dp,6.dp,20.dp)).background(C.accent).press("Create"){edit()}.padding(horizontal=if(LocalConfiguration.current.screenWidthDp<=345)10.dp else 13.dp),verticalAlignment=Alignment.CenterVertically){
   IconPath("add",C.on)
   AnimatedVisibility(!mini,enter=expandHorizontally(tween(ms(240))),exit=shrinkHorizontally(tween(ms(240)))){
    T(if(tab==2)"New task" else "New event",15,C.on,M.padding(start=5.dp),1)
   }
  }
  Box(M.size(54.dp).clip(RoundedCornerShape(6.dp,20.dp,20.dp,6.dp)).background(C.accent).press("Jump to today"){if(tab>1)tab=0;visit(today,if(mode==3)0 else mode)},Alignment.Center){Badge(true)}
 }
}
@Composable fun Planner.Banner(label:String,sub:String,arrows:Boolean=true){
 gap(if(compact)7 else 10)
 val hero=C.hero
 Box(M.fillMaxWidth().height(if(compact)71.dp else 84.dp).clip(RoundedCornerShape(25.dp,25.dp,8.dp,8.dp)).background(hero).press("Go to date"){open("jump")},Alignment.CenterStart){
  Season()

  Column(M.padding(start=14.dp,end=if(arrows)82.dp else 10.dp)){
   T(label,(LocalConfiguration.current.screenWidthDp*.0565).toInt().coerceIn(19,25),C.ink,lines=1);gap(4);small(sub,color=C.ink.copy(alpha=.88f))
  }
  if(arrows)Row(M.align(Alignment.BottomEnd).padding(end=9.dp,bottom=8.dp)){
   CircleButton("left","Previous",36,C.bg){navigate(-1)};gap(3);CircleButton("right","Next",36,C.bg){navigate(1)}
  }
 }
 gap(6)
}
@Composable fun Planner.Swipe(body:@Composable ()->Unit){
 val f=remember{Animatable(1f)}
 val initial=remember{slide}
 LaunchedEffect(slide){if(slide!=initial&&!still){f.snapTo(0f);f.animateTo(1f,tween(ms(235),easing=CubicBezierEasing(.2f,.7f,.2f,1f)))}}
 Box(M.fillMaxWidth().graphicsLayer{alpha=.45f+.55f*f.value;translationX=direction*22.dp.toPx()*(1-f.value)}.pointerInput(Unit){
  var x=0f
  detectHorizontalDragGestures(onDragStart={x=0f},onDragEnd={if(kotlin.math.abs(x)>42.dp.toPx()){buzz();navigate(if((x<0)!=pref.b("ar"))1 else -1)}}){_,dx->x+=dx}
 }){body()}
}
@Composable fun Planner.Grid(days:List<Day>, fold:MonthFold?=null){
 DisposableEffect(days){onDispose{days.forEach{cells.remove(it)}}}
 val height=when(pref.num("density")){1->46;2->60;else->51}
 val fontScale=LocalDensity.current.fontScale
 val rowHeight=maxOf(if(dual)height.dp else if(compact)39.dp else 43.dp,
  ((if(dual)36 else 21)*fontScale+12).dp)
 val week=days.indexOf(date).coerceAtLeast(0)/7
 val rows=days.size/7
 val extent=with(LocalDensity.current){rowHeight.roundToPx()*(rows-1)}
 SideEffect{fold?.limit=if(pref.b("fixedMonth"))0f else extent.toFloat()}

 Swipe{
  Column(M.fillMaxWidth().background(C.card,RoundedCornerShape(8.dp,8.dp,26.dp,26.dp)).padding(horizontal=6.dp,vertical=if(compact)5.dp else 7.dp)){
   Weekdays()
   Column(M.clipToBounds().layout{measurable,constraints->
    val grid=measurable.measure(constraints)
    val cut=(fold?.offset?.toInt()?:0).coerceIn(0,extent)
    layout(grid.width,grid.height-cut){grid.place(0,-cut*week/maxOf(1,rows-1))}
   }){
   days.chunked(7).forEach{row->Row(verticalAlignment=Alignment.CenterVertically){
    if(pref.b("weeks"))T(row[3].get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString(),10,C.accent,M.width(17.dp))
    row.forEach{d->
     val a=d==date
     val progress by animateFloatAsState(if(a)1f else 0f,tween(ms(190)),label="date")
     val size by animateFloatAsState(if(a||d==today)1f else 0f,tween(ms(230)),label="day scale")
     val h=if(dual)hijri(d) else null
     val ink=mix(if(d==today)C.accent else if(wknd(d))C.tones[2] else C.fg,C.on,progress)
     Box(M.weight(1f).then(dayDrag(d)).height(rowHeight).semantics{selected=a}.alpha(if(!a&&d!=today&&mode==0&&d.month!=date.month).48f else 1f).press(d.full){
      if(a&&mode==0)visit(d,2) else if(mode==0&&d.month==date.month)date=d else visit(d)
     },Alignment.Center){
      Box(M.width(if(dual)34.dp else 30.dp).height(rowHeight-4.dp).scale(.78f+.22f*size).background(C.accent.copy(alpha=maxOf(if(d==dragDay).35f else 0f,progress)),round).then(if(d==today&&!a)M.border(1.5.dp,C.accent,round) else M))
      val list=on(d)
      Column(M.offset(y=if(list.isNotEmpty()||!h?.event.isNullOrEmpty())(-3).dp else 0.dp),horizontalAlignment=Alignment.CenterHorizontally){
       T(d.dayOfMonth.toString(),16,ink)
       if(h!=null)T(h.d.toString(),11,ink.copy(alpha=.74f))
      }
      Row(M.align(Alignment.BottomCenter).padding(bottom=5.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)){
       if(!h?.event.isNullOrEmpty())Box(M.size(4.dp).rotate(45f).background(ink))
       list.take(3).forEach{Box(M.size(4.dp).background(if(a)C.on else C.tones[it.cat],round))}
      }
     }
    }
   }}
   }
  }
 }
}
@Composable fun Planner.Weekdays(){
 Row{if(pref.b("weeks"))gap(17);repeat(7){Box(M.weight(1f).height(if(compact)22.dp else 25.dp),Alignment.Center){T((if(pref.b("ar"))"حنثرخجس" else "SMTWTFS")[(start+it)%7].toString(),12,C.muted)}}}
}


// Consume only the distance hidden by the grid. The list takes the remainder.
class MonthFold(private val duration:Int):NestedScrollConnection {
 var offset by mutableFloatStateOf(0f)
 var limit=0f
  set(value){field=value;offset=offset.coerceIn(0f,value)}
 private fun move(y:Float):Offset{
  val before=offset
  offset=(before-y).coerceIn(0f,limit)
  return Offset(0f,before-offset)
 }
 override fun onPreScroll(available:Offset,source:NestedScrollSource)=move(minOf(0f,available.y))
 override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource)=move(maxOf(0f,available.y))
 override suspend fun onPostFling(consumed:Velocity,available:Velocity):Velocity{
  if(offset>0f&&offset<limit){
   val target=if(offset>limit/2)limit else 0f
   animate(offset,target,animationSpec=tween(duration)){v,_->offset=v.coerceIn(0f,limit)}
  }
  return Velocity.Zero
 }
}
