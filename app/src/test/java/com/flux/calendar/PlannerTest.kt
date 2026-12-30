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
class NewFeaturesTest {
 @Test fun naturalLanguage(){
  val d=Day.parse("2026-12-31")
  val e=quickPlan("Dinner tomorrow at 8 PM",d)
  assertEquals("Dinner",e.title)
  assertEquals("2027-01-01",e.str("date"))
  assertEquals(1200,e.time)
  assertEquals(5,quickPlan("Walk today at 12:05 AM",d).time)
 }
 @Test fun travelAndStreak(){
  val d=Day.parse("2026-12-29")
  val e=blank(d).put("time",600).put("len",60).put("travel",30)
  assertEquals(540 to 570,Schedule(listOf(e),J()).slots(d).first())
  e.toggle("done",d.toString());e.toggle("done",d.minusDays(1).toString())
  assertEquals(2,streak(e,d))
  val prayers=solar(d,36.34,43.13,java.time.ZoneId.of("Asia/Baghdad")).filterNotNull()
  assertEquals(6,prayers.size)
  assertEquals(prayers.sorted(),prayers)
 }
}

class ReleasePlannerTest {
 @Test fun remindersContinueAfterExceptions(){
  val d=Day.parse("2026-12-31")
  val e=blank(d).put("freq",3)
  repeat(8){e.toggle(if(it%2==0)"skip" else "done",d.plusWeeks(it.toLong()).toString())}
  assertEquals(d.plusWeeks(8),e.reminderDates(d).first())
  e.put("until",d.plusWeeks(7).toString())
  assertNull(e.reminderDates(d).firstOrNull())
  assertNull(blank(d).reminderDates(d.plusDays(1)).firstOrNull())
 }
 @Test fun remindersKeepOriginalMonthDay(){
  val e=blank(Day.parse("2024-02-29")).put("freq",5)
  assertEquals(Day.parse("2028-02-29"),e.reminderDates(Day.parse("2025-01-01")).first())
  val monthly=blank(Day.parse("2026-01-31")).put("freq",4)
  assertEquals(listOf("2026-03-31","2026-05-31"),monthly.reminderDates(Day.parse("2026-02-01")).take(2).map{it.toString()}.toList())
 }
 @Test fun overnightAndTravelConflicts(){
  val d=Day.parse("2026-12-31")
  val next=blank(d.plusDays(1)).put("name","Train").put("time",15).put("travel",45)
  val late=blank(d).put("name","Dinner").put("time",1380).put("len",30)
  val s=Schedule(listOf(next,late),J().put("from",22).put("to",24))
  assertTrue(s.conflicts(late).isEmpty())
  assertEquals(listOf(1320 to 1380),s.slots(d))
  assertEquals(listOf("Train"),s.conflicts(late.copyJ().put("len",90)))
  val other=blank(d).put("name","Taxi").put("time",1410).put("len",15)
  assertEquals(listOf("Taxi"),Schedule(listOf(other),J()).conflicts(next))
 }
}
