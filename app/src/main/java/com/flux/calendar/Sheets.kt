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
import androidx.compose.ui.focus.focusRequester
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

@Composable fun Planner.Device(){
 gap()
 Setting("calendar","Device calendars",if(pref.b("device"))count(device.size,"event")+" · Read only" else "Show synced events · Read only",pref.b("device")){
  if(pref.b("device")){change("device",false);loadDevice()} else permission.launch(android.Manifest.permission.READ_CALENDAR)
 }
 small("Previous 30 days through the next year. Device events stay out of backups and widgets.",M.padding(9.dp))
}
@Composable fun Planner.MenuPage(){
 Row(M.fillMaxWidth().background(C.hero,r(28)).padding(18.dp),verticalAlignment=Alignment.CenterVertically){
  Column(M.weight(1f)){small("On this device",color=C.ink);T("My calendar",26,C.ink);gap(9);T(items.size.toString()+" saved items",15,C.ink)}
  Art(bloom,M.size(100.dp,90.dp))
 }
 gap()
 Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
  Chip("Insights","agenda"){open("insights")};Chip("Customize","filter"){open("custom")}
 }
 Title("Calendars & imports")
 Setting("moon","Islamic calendar",hijri(today).label,i=0,n=3){lunar=today;open("lunar")}
 Setting("calendar","Hijri dates","Dates and observances in your planner",dual,1,3){change("noAH",dual)}
 Setting("backup","Import from Google","Calendar and Tasks · Local copies",i=2,n=3){open("imports")}
 Title("Planning & feedback")
 Setting("clock","Planning hours",time(pref.num("from",9)*60)+" – "+time(pref.num("to",18)*60),i=0,n=3){open("hours")}
 Setting("pulse","Touch feedback","Use system haptics",!pref.b("quiet"),1,3){change("quiet",!pref.b("quiet"))}
 Setting("spark","Reduce motion","Limit transitions and animations",still,2,3){change("still",!still)}
 Title("Local calendars")
 categories.take(5).forEachIndexed{i,s->
  Cell(i,5,{val p=pref.copyJ();p.toggle("hidden",i);pref=p;save()}){
   Medal(symbols[i],C.tones[i],mix(C.card,C.tones[i],.16f))
   Column(M.weight(1f)){T(s);small(count(items.count{it.cat==i},"item"))}
   IconPath(if(i.toString() in pref.values("hidden"))"circle" else "check")
  }
 }
 gap()
 Setting("repeat","Accounts & services","Google, birthdays, subscriptions and weather",i=0,n=3){open("accounts")}
 Setting("moon","Observances & prayer","Iraq · Hijri calendar",i=1,n=3){open("faith")}
 Setting("person","Privacy & backups","App lock, reminders and storage",i=2,n=3){open("privacy")}
 Device()
 Title("Appearance")
 Cell(action={
  host.getSharedPreferences("appearance",0).edit().putBoolean("date",pref.b("fixed")).apply()
  change("fixed",!pref.b("fixed"));DateIcon.refresh(host)
 }){
  Badge();Column(M.weight(1f)){T("Daily launcher icon");small("Some launchers may reset shortcuts")}
  IconPath(if(pref.b("fixed"))"circle" else "check")
 }
 gap();Seg(listOf("System","Light","Dark","OLED"),pref.num("theme")){change("theme",it)}
 gap();Panel{
  T("Accent",17);gap()
  val names=listOf("Wallpaper","Mint","Peach","Rose","Blue")
  Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
   accents.forEachIndexed{i,s->Box(M.size(42.dp).clip(round).background(hex(s)).press(names[i]){change("accent",i)},Alignment.Center){
    if(pref.num("accent")==i||i==0)IconPath(if(pref.num("accent")==i)"check" else "spark",hex("21242a"))
   }}
  };gap();small(if(pref.num("accent")==0)"Wallpaper on Android 12+" else names[pref.num("accent")])
 }
 Title("Start week on");Seg(listOf("Sun","Mon","Sat"),listOf(0,1,6).indexOf(start)){change("start",listOf(0,1,6)[it])}
 Title("Time format");Seg(listOf("12 hour","24 hour"),if(pref.b("clock"))1 else 0){change("clock",it==1)}
 Title("Data");ActionRow("backup","Backup & restore",0,2){open("backup")};ActionRow("search","Search all saved items",1,2){open("search")}
 gap();small("Flux Calendar 2.0")
}
@Composable fun ActionRow(icon:String,label:String,i:Int=0,n:Int=1,action:()->Unit){
 Cell(i,n,action){IconPath(icon);T(label,color=if(icon=="trash")C.red else C.fg)}
}
@Composable fun Action(label:String,wide:Boolean=false,action:()->Unit){
 Box((if(wide)M.fillMaxWidth() else M).clip(round).background(C.accent).press(label,action).padding(horizontal=18.dp,vertical=13.dp),Alignment.Center){T(label,15,C.on)}
}
@Composable fun Field(s:String,hint:String,lines:Int=1,focus:Boolean=false,update:(String)->Unit){
 val requester=remember{androidx.compose.ui.focus.FocusRequester()}
 BasicTextField(s,update,M.fillMaxWidth().focusRequester(requester).semantics{contentDescription=hint}.background(if(focus)Color.Transparent else C.card,r(16)).padding(horizontal=13.dp,vertical=if(focus)10.dp else 14.dp),textStyle=TextStyle(color=C.fg,fontSize=16.sp,fontWeight=FontWeight.Medium),singleLine=lines==1,minLines=lines,maxLines=if(lines==1)1 else lines+3,cursorBrush=SolidColor(C.accent),decorationBox={inner->Box{if(s=="")T(hint,15,C.muted);inner()}})
 if(focus)LaunchedEffect(Unit){requester.requestFocus()}
}
@Composable fun Label(s:String){gap(12);small(s);gap(6)}
@Composable fun Select(label:String,content:String,action:()->Unit){
 Column{if(label!="")Label(label);Row(M.fillMaxWidth().clip(r(16)).background(C.card).press(label,action).padding(14.dp),verticalAlignment=Alignment.CenterVertically){
  T(content,15,m=M.weight(1f));IconPath("down",n=19)
 }}
}
@Composable fun Drop(label:String,entries:List<String>,index:Int,change:(Int)->Unit){
 var show by remember{mutableStateOf(false)}
 Box{
  Select(label,entries.getOrElse(index){entries.first()}){show=true}
  DropdownMenu(show,{show=false},containerColor=C.raised){
   entries.forEachIndexed{i,s->DropdownMenuItem({T(s)},onClick={show=false;change(i)})}
  }
 }
}
fun Planner.pick(d:Day,action:(Day)->Unit){
 val dialog=android.app.DatePickerDialog(host,{_,y,m,day->action(Day.of(y,m+1,day))},d.year,d.monthValue-1,d.dayOfMonth)
 dialog.datePicker.minDate=Day.of(1901,1,1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
 dialog.datePicker.maxDate=Day.of(2199,12,31).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
 dialog.show()
}
@Composable fun Planner.Overlay(){
 val search=sheet=="search"
 val f=remember(sheet){Animatable(if(still)1f else 0f)}
 LaunchedEffect(sheet){f.animateTo(1f,tween(if(search)300 else 240,easing=CubicBezierEasing(.2f,.75f,.1f,1f)))}
 val title=when(sheet){
  "jump"->"Go to date";"search"->"Search";"profile"->"My profile";"lunar"->"Islamic calendar";"hours"->"Planning hours";"backup"->"Backup & restore"
  "imports"->"Import from Google";"review"->"Review import";"delete"->"Delete item?"
  "edit"->if(items.none{it.id==draft.id})"Create" else if(draft.freq>0)"Edit series" else "Edit item"
  "detail"->if(focus.b("device"))"Device event" else if(focus.task)"Task" else "Event"
  "metric"->metricNames[metric];"insights"->"Insights";"custom"->"Customize";"move"->"Move to "+dragTo.short
  "quick"->"Quick add";"lists"->"Task lists";"history"->"Task activity";"snooze"->"Snooze reminder"
  "accounts"->"Accounts & services";"faith"->"Observances & prayer";"privacy"->"Privacy & backups";"ai"->"Gemini"
  else->date.short
 }
 Box(M.fillMaxSize().background(Color.Black.copy(alpha=.533f)).statusBarsPadding().pointerInput(Unit){detectTapGestures{close()}},Alignment.BottomCenter){
  key(sheet){
   Column(M.widthIn(max=680.dp).fillMaxWidth().fillMaxHeight(if(search).9f else .95f).then(if(search)M else M.wrapContentHeight(Alignment.Bottom)).graphicsLayer{
    alpha=f.value;translationY=(1-f.value)*(if(search)50.dp else 13.dp).toPx();scaleX=if(search).96f+.04f*f.value else 1f;scaleY=scaleX
   }.clip(RoundedCornerShape(topStart=32.dp,topEnd=32.dp)).background(C.bg).navigationBarsPadding().imePadding().pointerInput(Unit){detectTapGestures{}}.padding(horizontal=16.dp)){
    Column(M.fillMaxWidth().pointerInput(Unit){
     var dy=0f;detectVerticalDragGestures(onDragStart={dy=0f},onDragEnd={if(dy>90.dp.toPx())close()}){_,amount->dy+=amount}
    }){
     gap();Box(M.align(Alignment.CenterHorizontally).size(38.dp,4.dp).background(C.muted.copy(alpha=.6f),round));gap()
     Row(verticalAlignment=Alignment.CenterVertically){
      T(title,21,m=M.weight(1f))
      if(sheet=="edit"){Action("Save"){submit()};gap(6)}
      CircleButton("close","Close"){close()}
     };gap(13)
    }
    Column(M.fillMaxWidth().weight(1f,fill=search).verticalScroll(rememberScrollState())){
     when(sheet){
      "jump"->JumpCalendar()
      "edit"->Editor()
      "detail"->Details()
      "quick"->Quick()
      "metric","insights"->Insights()
      "custom"->Personalize()
      "lists"->Lists()
      "history"->History()
      "move"->on(dragFrom).filter{!it.b("device")&&!it.b("google")}.forEach{e->ActionRow("calendar",e.title){movePlan(e,dragFrom,dragTo);close()}}
      "accounts"->Accounts()
      "ai"->AssistantPage()
      "privacy"->Privacy()
      "faith"->Faith()
      "snooze"->listOf(5,10,15,30,60,120).forEach{delay->ActionRow("clock",minutes(delay)){snooze(delay)}}
      "free"->Free()
      "delete"->{T(focus.title,20);gap();Action("Delete"){items=items.filter{it.id!=focus.id};save();close()}}
      "lunar"->LunarPage()
      "search"->Search()
      "profile"->Profile()
      "imports","review"->ImportPage()
      "backup"->Backup()
      "hours"->Hours()
     }
     gap(22)
    }
   }
  }
 }
}
@Composable fun Planner.Hours(){
 var a by remember{mutableIntStateOf(pref.num("from",9))}
 var b by remember{mutableIntStateOf(pref.num("to",18))}
 Panel(C.hero){T("Find time",17,C.ink);gap();T("Show free blocks of at least 30 minutes within this window.",15,C.ink)}
 Drop("Start",List(24){time(it*60)},a){a=it}
 Drop("End",List(24){if(it==23)"Midnight" else time((it+1)*60)},b-1){b=it+1}
 gap();Action("Save hours"){if(a>=b)toast("End must be after start") else{pref=pref.copyJ().put("from",a).put("to",b);save();close()}}
}
@Composable fun Planner.Backup(){
 var value by remember{mutableStateOf(JSONArray(items).toString())}
 T("Copy your private backup to a safe place. Paste a previous backup below to merge missing items.",15,lines=6,bold=false)
 gap();Field(value,"Calendar backup",8){value=it}
 gap();Row{Action("Copy backup"){host.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Calendar",value));toast("Copied")};gap()
 Chip("Merge"){
  runCatching{val extra=verified(value).distinctBy{it.id}.filter{row->items.none{it.id==row.id}}
   items=items+extra;save();close();toast(count(extra.size,"item")+" restored")
  }.onFailure{toast("Invalid backup")}
 }}
}
@Composable fun Planner.Profile(){
 var name by remember{mutableStateOf(pref.str("name"))}
 Row(M.fillMaxWidth().background(C.hero,r(28)).padding(18.dp),verticalAlignment=Alignment.CenterVertically){
  Column(M.weight(1f)){T(pref.str("name").ifEmpty{"My calendar"},21,C.ink);small("Stored on this device",color=C.ink)}
  Art(bloom,M.size(94.dp,84.dp))
 }
 Label("Display name");Field(name,"Display name"){name=it.take(36)}
 gap();Action("Save name"){change("name",name.trim());close()};gap()
 Row{Chip("Choose photo"){picture.launch(arrayOf("image/*"))};if(avatar!=""){gap();Chip("Remove photo"){avatar="";save();close()}}}
}
@Composable fun Planner.Search(){
 var q by remember{mutableStateOf("")}
 var kind by remember{mutableIntStateOf(0)}
 var range by remember{mutableIntStateOf(0)}
 Row(M.background(C.card,round).padding(5.dp),verticalAlignment=Alignment.CenterVertically){
  Box(M.size(52.dp,44.dp).background(C.accent,RoundedCornerShape(23.dp,8.dp,8.dp,23.dp)),Alignment.Center){IconPath("search",C.on)};Box(M.weight(1f)){Field(q,"Search your calendar",focus=true){q=it}}
 }
 gap();Seg(listOf("All","Events","Tasks"),kind){kind=it}
 Choices(listOf("Any time","Today","7 days","31 days"),range){range=it}
 val found=(items+device+extras+google).filter{e->(kind==0||e.task==(kind==2))&&listOf(e.title,e.str("place"),e.str("notes"),categories[e.cat],e.str("source"),e.str("date")).any{it.contains(q.trim(),true)}}.flatMap{e->
  if(range==0)listOf(e to e.day) else today.range(listOf(0,1,7,31)[range]).filter{e.matchesDate(it)}.map{e to it}
 }.sortedWith(compareBy({if(it.second<today)1 else 0},{kotlin.math.abs(it.second.toEpochDay()-today.toEpochDay())},{it.first.time}))
 Title(found.size.toString()+if(found.size==1)" match" else " matches")
 if(found.isEmpty())Panel{T("No results",17);small("Try another title, location or date range.")}
 found.forEachIndexed{i,(e,d)->Entry(e,d,i,found.size,search=true)}
}


@Composable fun Planner.JumpCalendar(){
 var target by remember{mutableStateOf(date)}
 var years by remember{mutableStateOf(false)}
 var base by remember{mutableIntStateOf(target.year-5)}
 val first=target.withDayOfMonth(1)
 val rtl=pref.b("ar")
 fun step(n:Int){
  if(years)base=(base+n*12).coerceIn(1901,2188)
  else target.plusMonths(n.toLong()).takeIf{it.year in 1901..2199}?.let{target=it}
 }
 Column(M.fillMaxWidth().background(C.hero,RoundedCornerShape(26.dp,26.dp,8.dp,8.dp)).padding(16.dp)){
  T(target.f("EEE, MMM d, yyyy"),24,C.ink,lines=1)
  if(dual)small(hijri(target).label,color=C.ink)
 }
 gap(4)
 Column(M.fillMaxWidth().background(C.card,RoundedCornerShape(8.dp,8.dp,26.dp,26.dp)).padding(7.dp)){
  Row(M.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
   CircleButton(if(rtl)"right" else "left","Earlier",44,C.raised){step(-1)}
   Chip(if(years)"$base – ${base+11}" else first.f("MMMM yyyy"),"calendar",active=years){
    base=(target.year-5).coerceIn(1901,2188);years=!years
   }
   CircleButton(if(rtl)"left" else "right","Later",44,C.raised){step(1)}
  }
  gap(6)
  if(years){
   repeat(4){row->Row{
    repeat(3){col->
     val y=base+row*3+col
     val active=y==target.year
     Box(M.weight(1f).padding(3.dp).height(56.dp).clip(r(18)).background(if(active)C.accent else C.raised).press{
      target=target.withYear(y);years=false
     },Alignment.Center){T(y.toString(),16,if(active)C.on else C.fg)}
    }
   }}
  }else{
   Row{repeat(7){Box(M.weight(1f).height(28.dp),Alignment.Center){
    T((if(rtl)"حنثرخجس" else "SMTWTFS")[(start+it)%7].toString(),12,C.muted)
   }}}
   val lead=(first.dayOfWeek.value-start+7)%7
   Column(M.pointerInput(first){
    var dx=0f
    detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
     if(kotlin.math.abs(dx)>42.dp.toPx())step(if((dx<0)!=rtl)1 else -1)
    }){_,amount->dx+=amount}
   }){
    repeat(6){row->Row{
     repeat(7){col->
      val d=first.plusDays((row*7+col-lead).toLong())
      val chosen=d==target
      val available=d.year in 1901..2199
      Box(M.weight(1f).height(43.dp).then(if(available)M.press(d.full){target=d} else M),Alignment.Center){
       Box(M.size(32.dp,40.dp).background(if(chosen)C.accent else Color.Transparent,round)
        .then(if(d==today&&!chosen)M.border(1.5.dp,C.accent,round) else M),Alignment.Center){
        T(d.dayOfMonth.toString(),15,when{chosen->C.on;d.month!=first.month->C.muted.copy(alpha=.55f);wknd(d)->C.tones[2];else->C.fg})
       }
      }
     }
    }}
   }
  }
 }
 gap(12)
 Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
  Chip("Today","calendar"){target=today;years=false}
  Box(M.weight(1f)){Action("Show date",wide=true){visit(target,if(mode==3)0 else mode)}}
 }
}
