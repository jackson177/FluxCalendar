package com.flux.calendar

import android.content.Context
import java.io.*
import java.nio.*
import java.nio.charset.StandardCharsets.*

/** Read the old private file-origin storage without starting a browser or modifying its database. */
object Legacy {
 private fun ByteBuffer.byte()=get().toInt() and 255
 private fun ByteBuffer.takeBytes(n:Int)=ByteArray(n.also{require(it in 0..remaining())}).also{get(it)}
 private fun ByteBuffer.variable():Int{
  var n=0
  for(i in 0..28 step 7){
   val v=byte()
   n=n or ((v and 127) shl i)
   if(v<128)return n
  }
  error("Invalid length")
 }
 private fun ByteArray.buf()=ByteBuffer.wrap(this).order(ByteOrder.LITTLE_ENDIAN)
 private fun unpack(data:ByteArray):ByteArray{
  val b=data.buf()
  val out=ByteArray(b.variable().also{require(it in 0..33554432)})
  var p=0
  while(b.hasRemaining()){
   val tag=b.byte()
   val n=tag shr 2
   if(tag and 3==0){
    var length=n
    if(n>=60){
     length=0
     repeat(n-59){length=length or (b.byte() shl (8*it))}
    }
    b.get(out,p,length+1)
    p+=length+1
   }else{
    val offset=when(tag and 3){
     1->((tag and 224) shl 3)+b.byte()
     2->b.short.toInt() and 65535
     else->b.int
    }
    require(offset in 1..p)
    repeat(if(tag and 3==1)4+(n and 7) else n+1){out[p]=out[p-offset];p++}
   }
  }
  require(p==out.size)
  return out
 }
 private fun table(file:File,emit:(Long,ByteArray,ByteArray?)->Unit){
  val raw=file.readBytes().buf()
  fun entries(handle:ByteBuffer,action:(ByteArray,ByteArray)->Unit){
   val offset=handle.variable()
   val length=handle.variable()
   raw.position(offset)
   val bytes=raw.takeBytes(length)
   val b=when(raw.byte()){0->bytes;1->unpack(bytes);else->error("Compression")}.buf()
   val stop=b.limit()-4-4*b.getInt(b.limit()-4)
   var key=byteArrayOf()
   while(b.position()<stop){
    val common=b.variable()
    val extra=b.variable()
    val size=b.variable()
    require(common<=key.size)
    key=key.copyOf(common)+b.takeBytes(extra)
    action(key,b.takeBytes(size))
   }
  }
  raw.position(raw.limit()-48)
  raw.variable();raw.variable()
  entries(raw){_,block->entries(block.buf()){k,v->
   val tag=k.buf().getLong(k.size-8)
   emit(tag ushr 8,k.copyOf(k.size-8),if(tag and 255L==0L)null else v)
  }}
 }
 private fun log(file:File,emit:(Long,ByteArray,ByteArray?)->Unit){
  val b=file.readBytes().buf()
  val batch=ByteArrayOutputStream()
  while(b.remaining()>=7){
   val left=32768-b.position()%32768
   if(left<7){b.position(b.position()+left);continue}
   b.int
   val size=b.short.toInt() and 65535
   val type=b.byte()
   if(size>b.remaining())break
   if(type==0){b.position(minOf(b.limit(),b.position()+left-7));continue}
   if(type==1||type==2)batch.reset()
   batch.write(b.takeBytes(size))
   if(type==1||type==4){
    val record=batch.toByteArray().buf()
    val sequence=record.long
    repeat(record.int){
     val write=record.byte()==1
     val key=record.takeBytes(record.variable())
     emit(sequence+it,key,if(write)record.takeBytes(record.variable()) else null)
    }
   }
  }
 }
 fun read(c:Context):Map<String,String>{
  val root=File(c.applicationInfo.dataDir,"app_webview")
  val result=mutableMapOf<String,String>()
  val seq=mutableMapOf<String,Long>()
  fun emit(index:Long,key:ByteArray,value:ByteArray?){
   val full=String(key,ISO_8859_1)
   if(!full.startsWith("_file:"))return
   val name=full.substringAfter('\u0000').drop(1)
   if(name !in listOf("events","prefs","avatar")||index<seq.getOrDefault(name,-1L))return
   seq[name]=index
   if(value==null)result.remove(name) else result[name]=String(value,1,value.size-1,if(value[0].toInt()==1)ISO_8859_1 else UTF_16LE)
  }
  root.walkTopDown().maxDepth(5).filter{it.parentFile?.name=="leveldb"&&it.parentFile?.parentFile?.name=="Local Storage"}.forEach{
   when(it.extension){"ldb","sst"->table(it,::emit);"log"->log(it,::emit)}
  }
  return result
 }
}
