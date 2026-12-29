package com.flux.calendar

private val words=mapOf(
 "flux calendar" to "تقويم فلكس","flux tasks" to "مهام فلكس","flux agenda" to "أجندة فلكس","flux menu" to "قائمة فلكس",
 "Calendar" to "التقويم","Agenda" to "الأجندة","Tasks" to "المهام","Menu" to "القائمة","Month" to "شهر","Week" to "أسبوع","Day" to "يوم","Year" to "سنة",
 "Today" to "اليوم","Tomorrow" to "غداً","New event" to "حدث جديد","New task" to "مهمة جديدة","Free time" to "وقت الفراغ",
 "Daily load" to "الجدول اليومي","Scheduled items" to "المواعيد","Find time" to "إيجاد وقت","Find free time" to "إيجاد وقت فراغ",
 "My calendar" to "تقويمي","On this device" to "على هذا الجهاز","Insights" to "الإحصاءات","Customize" to "تخصيص","Calendars & imports" to "التقاويم والاستيراد",
 "Islamic calendar" to "التقويم الهجري","Hijri dates" to "التواريخ الهجرية","Import from Google" to "استيراد من جوجل","Planning & feedback" to "التخطيط والتفاعل",
 "Planning hours" to "ساعات التخطيط","Touch feedback" to "الاهتزاز","Reduce motion" to "تقليل الحركة","Local calendars" to "التقاويم المحلية","Personal" to "شخصي",
 "Work" to "العمل","Family" to "العائلة","Health" to "الصحة","Celebration" to "مناسبة","Appearance" to "المظهر","System" to "النظام","Light" to "فاتح","Dark" to "داكن",
 "Device calendars" to "تقاويم الجهاز","Accounts & services" to "الحسابات والخدمات","Privacy & backups" to "الخصوصية والنسخ الاحتياطي",
 "Observances & prayer" to "المناسبات والصلاة","Dashboard" to "لوحة اليوم","Default view" to "العرض الافتراضي","Calendar density" to "كثافة التقويم","Quick add" to "إضافة سريعة",
 "Search" to "البحث","All" to "الكل","Events" to "الأحداث","Any time" to "أي وقت","Event" to "حدث","Task" to "مهمة","Save" to "حفظ","Create" to "إنشاء",
 "Starts" to "البداية","Repeat" to "التكرار","Date" to "التاريخ","All day" to "طوال اليوم","Location" to "الموقع","Notes" to "ملاحظات","Minutes" to "الدقائق",
 "Open" to "مفتوحة","Done" to "مكتملة","Everything" to "الكل","My tasks" to "مهامي","My Day" to "يومي","Starred" to "المفضلة","Repeating" to "متكررة","Inbox" to "الوارد",
 "Daily briefing" to "ملخص اليوم","Next event" to "الحدث التالي","Celebrations" to "المناسبات","Weather" to "الطقس","Prayer times" to "أوقات الصلاة",
 "Fajr" to "الفجر","Sunrise" to "الشروق","Dhuhr" to "الظهر","Asr" to "العصر","Maghrib" to "المغرب","Isha" to "العشاء","Ramadan" to "رمضان","Eid al-Fitr" to "عيد الفطر","Eid al-Adha" to "عيد الأضحى",
 "Save hours" to "حفظ الساعات","Close" to "إغلاق","Edit" to "تعديل","Delete" to "حذف","Templates" to "القوالب","History" to "السجل","Lists" to "القوائم","Habit" to "عادة","Overdue" to "متأخرة"
)
private val monthNames=(java.time.Month.values().map{it.name.lowercase().replaceFirstChar{c->c.uppercase()}}+lunarMonths).zip("كانون الثاني|شباط|آذار|نيسان|أيار|حزيران|تموز|آب|أيلول|تشرين الأول|تشرين الثاني|كانون الأول|محرم|صفر|ربيع الأول|ربيع الآخر|جمادى الأولى|جمادى الآخرة|رجب|شعبان|رمضان|شوال|ذو القعدة|ذو الحجة".split("|")).toMap()
fun arabic(s:String):String{
 words[s]?.let{return it}
 if(s.length>80)return s
 val key=monthNames.keys.firstOrNull{s.contains(it)}?:return s
 return s.replace(key,monthNames.getValue(key)).replace(" AH"," هـ")
}
