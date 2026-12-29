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

@Composable fun Planner.Root(){
 val dark=if(pref.num("theme")==0)isSystemInDarkTheme() else pref.num("theme")!=1
 val colors=remember(pref,dark){Palette(host,pref,dark)}
 SideEffect{
  host.window.statusBarColor=colors.bg.toArgb()
  host.window.navigationBarColor=colors.dock.toArgb()
  host.window.decorView.systemUiVisibility=if(dark)0 else 8208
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
  val scroll=rememberScrollState()
  var mini by remember{mutableStateOf(false)}
  LaunchedEffect(scroll){var prev=0;snapshotFlow{scroll.value}.collect{scrollY=it;mini=it>prev&&it>10;prev=it}}
  LaunchedEffect(reset){scroll.scrollTo(0);mini=false}
  val appear=remember{Animatable(1f)}
  LaunchedEffect(tab,mode){if(!still){appear.snapTo(0f);appear.animateTo(1f,tween(ms(180)))}}
  BackHandler(sheet!=""||tab!=0||mode!=0){if(sheet!="")close() else{tab=0;mode=0;reset++}}
  BoxWithConstraints(M.fillMaxSize().background(C.bg),contentAlignment=Alignment.TopCenter){
   CompositionLocalProvider(compactWindow provides (maxHeight<=735.dp)){
   Column(M.widthIn(max=680.dp).fillMaxSize().then(if(sheet!="")M.clearAndSetSemantics{} else M)){
    Header()
    Column(M.weight(1f).fillMaxWidth().then(if(tab==0)zoomable() else M).graphicsLayer{alpha=.6f+.4f*appear.value;translationY=5.dp.toPx()*(1-appear.value)}.verticalScroll(scroll).padding(horizontal=15.dp)){
     gap(4)
     when(tab){0->CalendarPage();1->AgendaPage();2->TasksPage();else->MenuPage()}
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
 val pos by animateFloatAsState(tab.toFloat(),tween(ms(285),easing=CubicBezierEasing(.22f,.7f,.18f,1f)),label="runner")
 BoxWithConstraints(M.fillMaxWidth().background(C.dock).padding(top=9.dp,bottom=10.dp)){
  Box(M.offset(x=maxWidth*((pos+.5f)/4f)-29.dp).size(58.dp,32.dp).background(C.nav,round))
  Row{
   listOf("Calendar","Agenda","Tasks","Menu").forEachIndexed{i,s->
    Column(M.weight(1f).press{tab=i;reset++},horizontalAlignment=Alignment.CenterHorizontally){
     val f by animateFloatAsState(if(tab==i)1f else 0f,tween(ms(170)),label="fill")
     val scale by animateFloatAsState(if(tab==i)1f else 0f,tween(ms(230)),label="icon size")
     Box(M.size(58.dp,32.dp),Alignment.Center){
      IconPath(listOf("calendar","agenda","task","menu")[i],C.muted,24,M.alpha(1-f).scale(1-.2f*scale))
      IconPath("filled"+i,C.accent,24,M.alpha(f).scale(.8f+.25f*scale),true)
     }
     gap(4);T(s,12,if(i==tab)C.fg else C.muted)
    }
   }
  }
 }
}
@Composable fun Planner.Controls(mini:Boolean){
 val d=if(tab==2)today else date
 val plans=on(d)
 val e=plans.firstOrNull{!it.done(d)&&!it.all&&(d!=today||it.end>LocalTime.now().toSecondOfDay()/60)}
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
  Box(M.fillMaxSize().background(Brush.horizontalGradient(0f to hero,.28f to hero,.68f to hero.copy(alpha=0f))))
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
 LaunchedEffect(slide){if(slide>0&&!still){f.snapTo(0f);f.animateTo(1f,tween(ms(235),easing=CubicBezierEasing(.2f,.7f,.2f,1f)))}}
 Box(M.fillMaxWidth().graphicsLayer{alpha=.45f+.55f*f.value;translationX=direction*22.dp.toPx()*(1-f.value)}.pointerInput(Unit){
  var x=0f
  detectHorizontalDragGestures(onDragStart={x=0f},onDragEnd={if(kotlin.math.abs(x)>42.dp.toPx()){buzz();navigate(if((x<0)!=pref.b("ar"))1 else -1)}}){_,dx->x+=dx}
 }){body()}
}
@Composable fun Planner.Grid(allDays:List<Day>){
 val folded=mode==0&&scrollY>140&&!pref.b("fixedMonth")
 val days=if(folded)date.week(start).range(7) else allDays
 DisposableEffect(days){onDispose{days.forEach{cells.remove(it)}}}
 val height=when(pref.num("density")){1->40;2->60;else->51}

 Swipe{
  Column(M.fillMaxWidth().animateContentSize(tween(ms(260))).background(C.card,RoundedCornerShape(8.dp,8.dp,26.dp,26.dp)).padding(horizontal=6.dp,vertical=if(compact)5.dp else 7.dp)){
   Weekdays()
   days.chunked(7).forEach{row->Row(verticalAlignment=Alignment.CenterVertically){
    if(pref.b("weeks"))T(row[3].get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR).toString(),10,C.accent,M.width(17.dp))
    row.forEach{d->
     val a=d==date
     val progress by animateFloatAsState(if(a)1f else 0f,tween(ms(190)),label="date")
     val size by animateFloatAsState(if(a||d==today)1f else 0f,tween(ms(230)),label="day scale")
     val h=if(dual)hijri(d) else null
     val ink=if(a)C.on else if(d==today)C.accent else if(wknd(d))C.tones[2] else C.fg
     Box(M.weight(1f).then(dayDrag(d)).height(if(dual)height.dp else if(compact)39.dp else 43.dp).alpha(if(mode==0&&d.month!=date.month).35f else 1f).press(d.full){
      if(a&&mode==0)visit(d,2) else if(mode==0&&d.month==date.month)date=d else visit(d)
     },Alignment.Center){
      Box(M.width(if(compact)36.dp else 39.dp).height(if(dual)(height-4).dp else 37.dp).scale(.78f+.22f*size).background(C.accent.copy(alpha=maxOf(if(d==dragDay).35f else 0f,progress)),cookie).then(if(d==today&&!a)M.border(1.5.dp,C.accent,round) else M))
      val list=on(d)
      Column(M.offset(y=if(dual||list.isNotEmpty())(-3).dp else 0.dp),horizontalAlignment=Alignment.CenterHorizontally){
       T(d.dayOfMonth.toString(),16,ink)
       if(h!=null)T(h.d.toString(),11,ink.copy(alpha=.74f))
      }
      Row(M.align(Alignment.BottomCenter).padding(bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)){
       if(!h?.event.isNullOrEmpty())Box(M.size(4.dp).rotate(45f).background(ink))
       list.take(3).forEach{Box(M.size(4.dp).background(if(a)C.on else C.tones[it.cat],round))}
      }
     }
    }
   }}
  }
 }
}
@Composable fun Planner.Weekdays(){
 Row{if(pref.b("weeks"))gap(17);repeat(7){Box(M.weight(1f).height(if(compact)22.dp else 25.dp),Alignment.Center){T((if(pref.b("ar"))"حنثرخجس" else "SMTWTFS")[(start+it)%7].toString(),12,C.muted)}}}
}
