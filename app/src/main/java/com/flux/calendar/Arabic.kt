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
 labels[s]?.let{return it}
 if(s.length>80)return s
 val key=monthNames.keys.firstOrNull{s.contains(it)}?:return s
 return s.replace(key,monthNames.getValue(key)).replace(" AH"," هـ")
}
private val labels = """
Accent|لون التمييز
Active calendars|التقاويم النشطة
Add a task or change filters|أضف مهمة أو غيّر عوامل التصفية
Add a title|أضف عنواناً
Add account|إضافة حساب
Add details|أضف تفاصيل
Add to My Day|إضافة إلى يومي
All clear|لا مهام متبقية
All insights|كل الإحصاءات
All tasks · Repeats over 31 days|كل المهام · التكرار خلال ٣١ يوماً
All traditions|الكل
Anniversary|ذكرى سنوية
App lock|قفل التطبيق
App lock, reminders and storage|القفل والتذكيرات والتخزين
Apply|تطبيق
Arabic · RTL|من اليمين إلى اليسار
At start|عند البدء
Attach a file|إرفاق ملف
Attachment|مرفق
Automatic backups|النسخ الاحتياطي التلقائي
Backup & restore|النسخ الاحتياطي والاستعادة
Baghdad|بغداد
Basra|البصرة
Birthday|عيد ميلاد
Blue|أزرق
Break this task into steps|قسّم المهمة إلى خطوات
Bring your plans over|انقل خططك
Busiest day|أكثر الأيام انشغالاً
Busy hours|ساعات الانشغال
Calendar and Tasks · Local copies|التقويم والمهام · نسخ محلية
Calendar backup|نسخة التقويم
Calendar reminders|تذكيرات التقويم
Calendar subscriptions|اشتراكات التقويم
Cancel|إلغاء
Categories|الفئات
Category colors|ألوان الفئات
Changes saved|حُفظت التغييرات
Checklist|قائمة التحقق
Checklist · prefix subtasks with >|قائمة التحقق · ابدأ المهام الفرعية بالرمز >
Choose Tasks.json or a Tasks ZIP|اختر ملف Tasks.json أو ZIP للمهام
Choose an .ics or calendar export ZIP|اختر ملف ICS أو ZIP للتقويم
Choose another file|اختر ملفاً آخر
Choose photo|اختيار صورة
Clear|مسح
Collapse on scroll|طي عند التمرير
Compact|مضغوط
Complete task|إكمال المهمة
Completed|مكتملة
Completed earlier|أُنجزت سابقاً
Connecting…|جارٍ الاتصال…
Contact birthdays|أعياد ميلاد جهات الاتصال
Contacts|جهات الاتصال
Convert|تحويل
Convert dates · Prayer times · Iraq|تحويل التواريخ · أوقات الصلاة · العراق
Copy backup|نسخ النسخة الاحتياطية
Copy date to device calendar|نسخ الموعد لتقويم الجهاز
Copy to Flux Calendar|نسخ إلى تقويم فلكس
Create list|إنشاء قائمة
Create your first event|أنشئ حدثك الأول
Custom|مخصص
Custom locations use your phone’s time zone.|تستخدم المواقع المخصصة توقيت هاتفك.
Daily|يومياً
Daily habit|عادة يومية
Daily launcher icon|أيقونة بتاريخ اليوم
Data|البيانات
Date adjustment|تعديل التاريخ
Date converter|تحويل التاريخ
Dates and observances in your planner|التواريخ والمناسبات في التقويم
Delete item?|حذف العنصر؟
Delete series|حذف السلسلة
Device event|حدث الجهاز
Dinner tomorrow at 8 PM|عشاء غداً الساعة 8 م
Display name|الاسم المعروض
Due date|تاريخ الاستحقاق
Duplicate|تكرار
Edit item|تعديل العنصر
Edit series|تعديل السلسلة
Edit this occurrence|تعديل هذا الموعد
Edit whole series|تعديل السلسلة بأكملها
Eid al-Ghadir|عيد الغدير
End|النهاية
Erbil|أربيل
Event duration|مدة الأحداث
Friday|الجمعة
Friday & Saturday|الجمعة والسبت
Getting your files|الحصول على ملفاتك
Go to date|الانتقال إلى تاريخ
Google Calendar|تقويم جوجل
Google Tasks|مهام جوجل
Google, birthdays, subscriptions and weather|جوجل وأعياد الميلاد والاشتراكات والطقس
Gregorian|ميلادي
Habits|العادات
Hex color|رمز اللون
High|عالية
Hijri year|السنة الهجرية
Invite guests|دعوة ضيوف
Iraq · Hijri calendar|العراق · التقويم الهجري
Iraqi Army Day|عيد الجيش العراقي
Iraqi public holidays|العطل الرسمية العراقية
Karbala|كربلاء
Labour Day|عيد العمال
Later|لاحقاً
Latitude|خط العرض
Limit transitions and animations|تقليل التأثيرات الحركية
List name|اسم القائمة
Local snapshots|النسخ المحلية
Longitude|خط الطول
Low|منخفضة
Mark incomplete|وضع علامة غير مكتملة
Medium|متوسطة
Merge|دمج
Midnight|منتصف الليل
Mint|نعناعي
Monthly|شهرياً
More reminders|تذكيرات إضافية
Mosul|الموصل
Motion|الحركة
Move to tomorrow|النقل إلى الغد
My profile|ملفي الشخصي
Najaf|النجف
National Remembrance Day|يوم ذكرى ضحايا النظام السابق
National and lunar dates · estimates|مناسبات وطنية وهجرية · تقديرية
Never|أبداً
New Year’s Day|رأس السنة الميلادية
Newroz|نوروز
Next 12 months|الأشهر الـ١٢ المقبلة
Next 31 days|الـ٣١ يوماً المقبلة
Next 7 days|الأيام السبعة المقبلة
No due date|بلا موعد
No list|بلا قائمة
No open blocks|لا وقت متاح
No open blocks in these hours.|لا يوجد وقت متاح خلال هذه الساعات.
No results|لا نتائج
No saved snapshots yet.|لا توجد نسخ محفوظة بعد.
None|بدون
Noon|الظهر
Normal|عادي
Nothing scheduled|لا مواعيد
Notification sound|صوت الإشعار
Observance reminders|تذكيرات المناسبات
Occasion|المناسبة
Open Flux Weather|فتح طقس فلكس
Open calendar|فتح التقويم
Open day · Add event|يوم فارغ · إضافة حدث
Optional · Use your own API key|اختياري · استخدم مفتاحك الخاص
Overlapping plans|مواعيد متداخلة
Place or meeting link|مكان أو رابط الاجتماع
Priority|الأولوية
Productivity|الإنتاجية
Quick|سريع
Ramadan begins|بداية رمضان
Read only · On this device|للقراءة فقط · على الجهاز
Refresh|تحديث
Relaxed|هادئ
Reminder · all-day items start at 9 am|التذكير · أحداث اليوم الكامل تبدأ الساعة ٩ صباحاً
Remove from My Day|إزالة من يومي
Remove photo|إزالة الصورة
Repeat until · optional|تكرار حتى · اختياري
Reschedule|تغيير الموعد
Reset|إعادة ضبط
Review event|مراجعة الحدث
Review import|مراجعة الاستيراد
Room to breathe|متسع من الوقت
Roomy|واسع
Saturday & Sunday|السبت والأحد
Save as template|حفظ كقالب
Save name|حفظ الاسم
Search all saved items|البحث في جميع العناصر
Search your calendar|ابحث في تقويمك
Select all|تحديد الكل
Shia|شيعي
Show date|عرض التاريخ
Show synced events · Read only|عرض الأحداث المتزامنة · قراءة فقط
Show weather|عرض الطقس
Skip this date|تخطي هذا التاريخ
Snooze reminder|تأجيل التذكير
Some launchers may reset shortcuts|قد تُعيد بعض المشغّلات ضبط الاختصارات
Standard|قياسي
Start|البداية
Start week on|بداية الأسبوع
Stored on this device|محفوظ على هذا الجهاز
Stronger haptics|اهتزاز أقوى
Subscribe|اشتراك
Suggest time|اقتراح وقت
Summarize|تلخيص
Sunni|سنّي
Sunrise, Suhoor and Iftar|الشروق والسحور والإفطار
Task activity|نشاط المهام
Task completion|إنجاز المهام
Task list|قائمة المهام
Task lists|قوائم المهام
This week|هذا الأسبوع
Time distribution|توزيع الوقت
Time format|تنسيق الوقت
Track a daily streak|تتبع الأيام المتتالية
Travel time|وقت التنقل
Unlock Flux Calendar|فتح تقويم فلكس
Upcoming events|الأحداث القادمة
Use Android sound picker|اختيار صوت من أندرويد
Use coordinates|استخدام الإحداثيات
Use system haptics|استخدام اهتزاز النظام
Wallpaper|الخلفية
Wallpaper on Android 12+|ألوان الخلفية على أندرويد ١٢ فأحدث
Week numbers|أرقام الأسابيع
Weekdays|أيام العمل
Weekend|عطلة الأسبوع
Weekly|أسبوعياً
Yearly|سنوياً
12 hour|١٢ ساعة
24 hour|٢٤ ساعة
7 days|٧ أيام
31 days|٣١ يوماً
Ashura|عاشوراء
Mawlid|المولد النبوي
Arbaeen|الأربعين
Islamic New Year|رأس السنة الهجرية
Day of Arafah|يوم عرفة
Hajj begins|بداية الحج
""".trim().lines().associate{it.substringBefore('|') to it.substringAfter('|')}

