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

import android.app.*
import android.net.Uri
import android.media.RingtoneManager

fun Planner.askAlerts(){
 if(Build.VERSION.SDK_INT>=33&&host.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)notifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
}
fun Planner.snooze(delay:Int){
 askAlerts()
 val v=LocalDateTime.now().plusMinutes(delay.toLong())
 val row=blank(v.toLocalDate()).put("time",v.toLocalTime().toSecondOfDay()/60).put("lead",0).put("name",focus.title)
 val future=pref.arr("snoozed").rows().filter{it.day>=today}+row
 change("snoozed",JSONArray(future))
 close();toast("Reminder in "+minutes(delay))
}
fun Planner.lock(){
 if(pref.b("lock")){
  locked=true;host.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
 }
}
fun Planner.unlock(setting:Boolean){
 val service=host.getSystemService(KeyguardManager::class.java)
 if(!service.isDeviceSecure){
  if(!setting){locked=false;change("lock",false)}
  return toast("Set up a screen lock in Android first")
 }
 enableLock=setting
 if(Build.VERSION.SDK_INT>=30){
  val auth=android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
  android.hardware.biometrics.BiometricPrompt.Builder(host).setTitle("Flux Calendar").setAllowedAuthenticators(auth).build().authenticate(
   CancellationSignal(),host.mainExecutor,object:android.hardware.biometrics.BiometricPrompt.AuthenticationCallback(){
    override fun onAuthenticationSucceeded(result:android.hardware.biometrics.BiometricPrompt.AuthenticationResult){unlocked()}
   })
 }else service.createConfirmDeviceCredentialIntent("Flux Calendar","Unlock")?.let{credential.launch(it)}
}
fun Planner.unlocked(){
 if(enableLock){
  change("lock",!pref.b("lock"))
  if(pref.b("lock"))host.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE) else host.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
 }
 enableLock=false;locked=false
}
fun autoBackup(c:Context,p:J,rows:List<J>){
 if(!p.b("backup"))return
 val root=java.io.File(c.filesDir,"daily").apply{mkdirs()}
 val target=java.io.File(root,Day.now().toString()+".json")
 val tmp=java.io.File(root,"temp")
 tmp.writeText(JSONArray(rows).toString())
 if(tmp.renameTo(target))root.listFiles()?.filter{it.extension=="json"}?.sortedByDescending{it.name}?.drop(7)?.forEach{it.delete()}
}
@Composable fun Planner.Privacy(){
 Setting("person","App lock","Device credentials or biometrics. Hides widget content.",pref.b("lock"),0,3){unlock(true)}
 Setting("backup","Automatic backups","Keep seven local days with changes. Removed on uninstall.",pref.b("backup"),1,3){change("backup",!pref.b("backup"))}
 Setting("clock","Notification sound","Use Android sound picker",i=2,n=3){
  sound.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER).putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_NOTIFICATION).putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,false))
 }
 Title("Local snapshots")
 val copies=java.io.File(host.filesDir,"daily").listFiles()?.filter{it.extension=="json"}?.sortedByDescending{it.name}.orEmpty()
 if(copies.isEmpty())small("No saved snapshots yet.")
 copies.forEach{file->
  ActionRow("backup","Merge missing items · "+file.nameWithoutExtension){
   runCatching{
    val ids=items.map{it.id}.toSet()
    val extra=verified(file.readText()).filter{it.id !in ids}
    items=items+extra;save();toast(count(extra.size,"item")+" restored")
   }.onFailure{toast("Unable to restore")}
  }
 }
 gap();Chip("Backup & restore"){open("backup")}
}
