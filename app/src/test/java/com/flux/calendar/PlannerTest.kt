package com.flux.calendar

import org.junit.Test
import org.junit.Assert.*
import org.json.JSONArray
class PlannerTest {
 @Test fun recurrenceAndSchedule(){
  val d=Day.parse("2024-02-29")
  val e=blank(d).put("freq",5).put("name","Leap").put("time",600)
  assertTrue(e.matchesDate(Day.parse("2028-02-29")))
  assertFalse(e.matchesDate(d.plusYears(1)))
  e.put("freq",3)
  assertTrue(e.matchesDate(d.plusWeeks(2)))
  e.toggle("skip",d.plusWeeks(2).toString())
  assertFalse(e.matchesDate(d.plusWeeks(2)))
  assertEquals(listOf(540 to 600,660 to 1080),Schedule(listOf(e),J()).slots(d))
  assertEquals(e.id,verified(JSONArray(listOf(e)).toString()).single().id)
 }
 @Test fun imports(){
  val tasks="""{"items":[{"title":"Travel","items":[{"title":"Bag","id":"x"},{"title":"Trip","due":"2027-02-02","status":"completed"}]}]}"""
  val imported=importFile(tasks.byteInputStream(),true,emptyList())
  assertEquals(2,imported.rows.size)
  assertTrue(imported.rows.first().b("inbox"))
  assertTrue(imported.rows.last().done(Day.parse("2027-02-02")))
  assertEquals(2,importFile(tasks.byteInputStream(),true,imported.rows).duplicates)
  val ics="BEGIN:VCALENDAR\nBEGIN:VEVENT\nDTSTART;TZID=Asia/Baghdad:20261229T101500\nDTEND;TZID=Asia/Baghdad:20261229T114500\nSUMMARY:Product\n  review\nRRULE:FREQ=WEEKLY\nEND:VEVENT\nEND:VCALENDAR"
  val e=importFile(ics.byteInputStream(),false,emptyList()).rows.single()
  assertEquals(90,e.num("len"));assertEquals("Product review",e.title);assertEquals(3,e.freq)
 }
}
