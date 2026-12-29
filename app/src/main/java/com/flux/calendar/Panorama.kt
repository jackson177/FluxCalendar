package com.flux.calendar

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

// A river through the seasons. Place the skyline in height units, independent
// of the label area. The shorter agenda strip gets its own composition.
private val skies=listOf(
 "354480 92cedb f6c987","6f568c f2abb0 fbe1ad","298187 8fd2ae ffeaab",
 "406398 98ceda fdd0a2","297789 97dcd0 ffce9c","2762a1 6ad4da ffd789",
 "395ba4 e59b90 ffc877","754286 ec7881 ffba73","a45565 f7a16c ffe59a",
 "713965 dd7453 ffd380","404873 b28b99 f7c5a2","222d64 677dc3 f09b90"
).map{line->line.split(" ").map{hex(it)}}

@Composable fun Planner.Season(day:Day=date,strip:Boolean=false){
 val lunar=hijri(day)
 val festival=lunar.m==9||lunar.m==10&&lunar.d<=3||lunar.m==12&&lunar.d in 10..13
 val rtl=pref.b("ar")
 val theme=C
 val drift=if(still||strip)null else rememberInfiniteTransition(label="River")
  .animateFloat(0f,1f,infiniteRepeatable(tween(14000,easing=LinearEasing)),label="Ripples")
 Crossfade(day.monthValue,modifier=M.fillMaxSize(),animationSpec=tween(ms(310)),label="Month art"){month->
  Canvas(M.fillMaxSize()){
   val sky=skies[month-1]
   val dusk=month in listOf(1,2,8,11,12)
   val deep=mix(hex("142349"),sky[0],.21f)
   val near=mix(deep,sky[0],.52f)
   val light=hex("ffedb7")
   val phase=(drift?.value?:0f)*2f*PI.toFloat()
   val u=size.height/100
   val w=size.width/u
   val focus=w*(if(strip).72f else .65f)
   val ink=theme.hero
   drawRect(Brush.verticalGradient(sky))
   scale(if(rtl)-u else u,u,Offset.Zero){
    translate(if(rtl)-w else 0f,0f){
     fun line(c:Color,x:Float,y:Float,a:Float,b:Float,t:Float=1f)=
      drawLine(c,Offset(x,y),Offset(a,b),t,StrokeCap.Round)
     fun shape(c:Color,path:Path.()->Unit)=drawPath(Path().apply{path();close()},c)
     val sx=focus+if(strip)44f else 23f
     val sy=if(dusk)28f else 33f
     drawCircle(light.copy(alpha=.13f),31f,Offset(sx,sy))
     drawCircle(light.copy(alpha=.22f),23f,Offset(sx,sy))
     drawCircle(light,if(dusk)14f else 18f,Offset(sx,sy))
     repeat(28){i->
      val x=w*((i*37%101)/100f)
      val y=5f+i*17%43
      if(dusk){
       val radius=if(i%6==0)2.2f else .65f
       line(light,x-radius,y,x+radius,y,.85f)
       line(light,x,y-radius*1.6f,x,y+radius*1.6f,.85f)
      }else if(i%4==0)drawRoundRect(Color.White.copy(alpha=.38f),Offset(x,y),Size(15f+i,2.5f),CornerRadius(2f))
     }
     repeat(2){i->
      val y=44f+i*10
      shape(mix(sky[1],near,.33f+i*.21f)){
       moveTo(-1f,80f);lineTo(-1f,y)
       var x=-1f
       while(x<=w){
        cubicTo(x+45,y-33+i*12,x+74,y+32,x+136,y);x+=136
       }
       lineTo(x,80f)
      }
     }
     drawRect(Brush.verticalGradient(listOf(sky[1],near),62f,100f),Offset(0f,62f),Size(w,39f))
     repeat(42){i->
      val y=64f+i*11%34
      val x=(i*79f)%w+sin(phase+i)*3
      line(near.copy(alpha=.42f),x,y,x+5+i%12,y,1.1f)
     }
     repeat(8){i->
      val x=sx+sin(phase+i*4)*5
      line(light.copy(alpha=.76f),x-12+i,64f+i*4,x+12-i,64f+i*4,1.6f)
     }
     fun dome(x:Float,y:Float,r:Float,c:Color){
      drawRect(c,Offset(x-r,y),Size(2*r,65-y))
      shape(c){
       moveTo(x-r,y);cubicTo(x-r,y-r,x-3,y-r,x,y-1.6f*r)
       cubicTo(x+3,y-r,x+r,y-r,x+r,y)
      }
      line(light,x,y-1.6f*r,x,y-1.6f*r-4)
      line(sky[2],x-r,y,x+r,y,1.6f)
      for(k in -1..1)line(light,x+k*r*.55f,y+4,x+k*r*.55f,y+8,2f)
     }
     fun palm(x:Float,y:Float){
      drawPath(Path().apply{moveTo(x-9,99f);quadraticBezierTo(x+2,68f,x,y)},deep,style=Stroke(4f))
      repeat(9){i->
       rotate(-115f+i*28f,Offset(x,y)){
        shape(if(i%3==0)near else deep){
         moveTo(x,y);quadraticBezierTo(x+7,y-27,x+26,y-24)
         quadraticBezierTo(x+11,y-18,x,y)
        }
       }
      }
     }
     when(month){
      12,1,2->{
       repeat(22){i->
        val x=focus-105+i*11
        val y=43f+(i*13+month)%16
        drawRect(near,Offset(x,y),Size(12f,65-y))
        line(light,x+4,y+4,x+4,y+6,2f)
       }
       dome(focus-12,46f,15f,deep);dome(focus+12,53f,9f,near)
       dome(focus+60,40f,5f,deep)
       line(deep,focus+60,41f,focus+60,63f,9f)
       line(sky[2],focus+53,43f,focus+67,43f,2f)
       if(month!=2)repeat(34){i->drawCircle(Color.White.copy(alpha=.8f),.9f+i%3*.22f,Offset((i*67f)%w,i*29f%100))}
      }
      3,4,5->{
       repeat(3){i->
        val x=focus-18+i*30
        val y=18f+(i*13+month*7)%25
        val petal=if(i==1)light else hex(if(month==5)"ff6579" else "ee557f")
        drawPath(Path().apply{moveTo(x,y);cubicTo(x+4,y+18,x-24,y+12,x-25,y+36)},deep,style=Stroke(1f))
        shape(petal){moveTo(x-9,y);lineTo(x,y-8);lineTo(x+9,y);lineTo(x,y+12)}
        shape(deep){moveTo(x-9,y);lineTo(x,y-8);lineTo(x,y+12)}
       }
      }
      6,7,8->{palm(w-20,32f);palm(w-52,48f)}
      else->{
       repeat(9){i->
        val x=focus-55+i*15
        val y=31f+(i*7+month*4)%20
        drawRoundRect(if(i%2==0)near else hex("ba4d39"),Offset(x-8,y),Size(17f,64-y),CornerRadius(9f))
        line(deep,x,y+8,x,65f,2f);line(deep,x,y+16,x+4,y+11)
       }
      }
     }
     // A long mashoof with a standing boatman.
     val bx=focus-10+sin(phase)*2
     shape(deep){moveTo(bx-32,73f);quadraticBezierTo(bx,80f,bx+32,71f);lineTo(bx+21,82f);lineTo(bx-20,82f)}
     line(sky[2],bx-15,79f,bx+15,79f)
     line(deep,bx-11,75f,bx-8,59f,5f);drawCircle(deep,3.4f,Offset(bx-8,54f))
     line(deep,bx-8,62f,bx+1,65f,2.4f);line(deep,bx+4,53f,bx-5,84f,1.5f)
     for(edge in listOf(0f,w)){
      drawOval(deep,Offset(edge-w*.34f,86f),Size(w*.68f,44f))
      repeat(18){i->
       val x=edge+(if(edge==0f)1 else -1)*(i*4f)
       val y=55f+(i*23%31)
       line(deep,x,100f,x-5,y,1.8f)
       line(if(month in 3..5)hex("f79898") else near,x-5,y,x-7,y-7,4f)
      }
     }
     if(festival)dome(focus+48,48f,11f,deep)
    }
   }
   val shade=Brush.horizontalGradient(0f to ink.copy(alpha=.86f),.31f to ink.copy(alpha=.78f),.62f to ink.copy(alpha=0f))
   scale(if(rtl)-1f else 1f,1f,center){drawRect(shade)}
  }
 }
}
