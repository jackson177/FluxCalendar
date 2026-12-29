"""Exercise the actual Android WebView on an isolated emulator using sample plans."""
from pathlib import Path
import json,time,subprocess as sp,urllib.request,websocket
out=Path('screens')
out.mkdir(exist_ok=True)
app='com.flux.calendar'
def adb(*args):return sp.check_output(['adb',*map(str,args)],timeout=70)
def shot(name):
    time.sleep(.55)
    (out/(name+'.png')).write_bytes(adb('exec-out','screencap','-p'))
def attach():
    adb('shell','am','start','-W','-n',app+'/.MainActivity')
    time.sleep(3)
    pid=adb('shell','pidof',app).decode().strip()
    adb('forward','tcp:9222','localabstract:webview_devtools_remote_'+pid)
    for i in range(10):
        pages=json.load(urllib.request.urlopen('http://127.0.0.1:9222/json'))
        if pages:break
        time.sleep(1)
    return websocket.create_connection(pages[0]['webSocketDebuggerUrl'],suppress_origin=True,timeout=15)
seq=0
def js(s):
    global seq
    seq+=1
    ws.send(json.dumps(dict(id=seq,method='Runtime.evaluate',params=dict(expression=s,returnByValue=True))))
    while True:
        r=json.loads(ws.recv())
        if r.get('id')==seq:break
    assert 'error' not in r and 'exceptionDetails' not in r['result'],str(r)[:500]
    return r['result']['result'].get('value')
def wait_for(expression):
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        if js(expression):return
        time.sleep(.2)
    raise AssertionError(expression)
def tap(a):
    pos=js("""(()=>{let el=document.querySelector('[data-a="%s"]');el.scrollIntoView({block:'nearest'});let r=el.getBoundingClientRect();return [(r.x+r.width/2)/innerWidth,(r.y+r.height/2)*devicePixelRatio]})()"""%a)
    adb('shell','input','tap',round(pos[0]*720),round(pos[1]+48))
    time.sleep(.5)
def click(a):
    js('document.querySelector(\'[data-a="'+a+'"]\').click()')
    time.sleep(.25)
def check():
    assert js('document.documentElement.scrollWidth<=innerWidth')
    assert js('document.querySelector("main").scrollWidth<=innerWidth')
try:
    sp.run(['gradle','--stop'],timeout=90)
    adb('shell','wm','size','720x1520')
    adb('shell','wm','density','320')
    adb('shell','cmd','uimode','night','yes')
    adb('install','-g','app/build/outputs/apk/debug/app-debug.apk')
    ws=attach()
    shot('empty')
    print(js('document.body.innerText'),flush=True)
    assert js('nativeApp && document.querySelectorAll(".date").length>=28')
    def alias():
        return adb('shell','cmd','package','resolve-activity','--brief','-a','android.intent.action.MAIN','-c','android.intent.category.LAUNCHER',app).decode().strip()
    expected='.Date'+str(js('new Date().getDate()'))
    assert alias().endswith(expected),alias()
    js('window.gridNode=document.querySelector(".grid");window.navNode=document.querySelector("nav button");document.querySelectorAll(".date:not(.dim)")[2].click()')
    assert js('window.gridNode===document.querySelector(".grid") && window.navNode===document.querySelector("nav button")')
    click('today')
    assert js('selected===now()')
    tap('new')
    wait_for('!!document.querySelector("#edit")')
    js("""document.querySelector('#name').value='Product review';document.querySelector('#time').value='09:30';document.querySelector('#freq').value='3';document.querySelector('#cat').value='1';document.querySelector('#place').value='Studio';warning()""")
    shot('editor')
    click('save')
    assert js("items.length===1")
    ws.close()
    time.sleep(1)
    adb('shell','am','force-stop',app)
    ws=attach()
    assert js('items[0].name==="Product review"')
    js("""[['Lunch with Noor',750,2,0],['Pick up prints',975,0,0],['Morning run',420,3,1],['Dinner with family',1080,2,3],['Book club',1020,0,5],['Birthday',540,4,7],['Team catch-up',660,1,2]].forEach(([name,time,cat,i])=>items.push({...newEvent(),id:uid(),name,time,cat,date:add(now(),i),task:time===975,all:name==='Birthday'}));save();render()""")
    for i,n in enumerate(['month','week','day','year']):
        click('mode:'+str(i));shot(n);check()
    click('tab:1');shot('agenda');check()
    click('tab:2');shot('tasks');check()
    js('document.querySelector("[data-a^=star]").click()')
    click('taskgroup:star')
    assert js("document.body.innerText.includes('Pick up prints')")
    click('taskgroup:all')
    js("document.querySelector('.taskrow .fill').click()")
    click('edit')
    js("document.querySelector('#steps').value='Confirm size\\nCollect package'")
    click('save')
    js("document.querySelector('.taskrow .fill').click()")
    click('step:0')
    assert js("document.querySelector('#checks').innerText.includes('1 of 2')")
    shot('checklist')
    click('tomorrow')
    assert js("items.find(e=>e.task).date===add(now(),1)")
    shot('task-moved')
    js('document.querySelector("[data-a^=tick]").click()')
    click('filter:1')
    assert js("document.body.innerText.includes('Pick up prints')")
    click('tab:3');shot('menu');check()
    click('dateicon')
    assert alias().endswith('.Date0'),alias()
    click('dateicon')
    assert alias().endswith(expected),alias()
    click('device')
    time.sleep(1)
    wait_for("pref.device===true && Array.isArray(deviceRows) && deviceStatus.includes('device entries')")
    click('device')
    assert js("!pref.device && !deviceRows.length")
    click('theme:1');click('tab:0');click('mode:0');shot('light')
    click('search')
    click('period:2')
    click('searchkind:1')
    shot('search')
    assert js("!document.querySelector('#matches').innerText.includes('Pick up prints')")
    click('period:0')
    js("document.querySelector('#query').value='Studio';document.querySelector('#query').oninput();document.querySelector('#matches button').click()")
    shot('detail')
    click('one')
    js("document.querySelector('#name').value='Moved review'")
    click('save')
    assert js("onDay(now()).some(e=>e.name==='Moved review')&&!onDay(now()).some(e=>e.name==='Product review')")
    click('slots');shot('free');click('close')
    click('search');js("document.querySelector('#query').value='Moved review';document.querySelector('#query').oninput();document.querySelector('#matches button').click()")
    click('delete');click('confirm')
    assert js("!items.some(e=>e.name==='Moved review')")
    shot('final')
    click('profile')
    assert js("document.body.innerText.includes('Choose photo')")
    click('close')
    adb('shell','wm','size','640x1380')
    time.sleep(1)
    click('mode:0');shot('small');check()
    adb('shell','wm','size','720x1520')
    time.sleep(1)
    click('tab:3');click('theme:2');click('tab:0')
    js("items=[{...newEvent(),id:uid(),name:'Team breakfast',date:add(now(),1),time:540}];items.push({...newEvent(),id:uid(),name:'Weekly planning',date:add(now(),1),time:600,freq:3,lead:10});save()")
    assert 'com.flux.calendar.ALARM' in adb('shell','dumpsys','alarm').decode()
    adb('shell','am','start','-W','-n',app+'/.WidgetCheck')
    shot('widget')
    adb('shell','uiautomator','dump','/sdcard/calendar.xml')
    assert b'Weekly planning' in adb('exec-out','cat','/sdcard/calendar.xml')
    adb('shell','input','keyevent','KEYCODE_HOME')
    time.sleep(1)
    adb('shell','input','swipe',360,1300,360,200,550)
    time.sleep(1)
    shot('drawer')
    if adb("shell","getprop","ro.kernel.qemu").strip()==b"1" or "emulator" in adb("get-serialno").decode():
        original=adb('shell','getprop','persist.sys.timezone').decode().strip() or 'UTC'
        localday=adb('shell','date','+%d').strip()
        try:
            for area in ['Pacific/Kiritimati','Pacific/Honolulu','Etc/GMT+12']:
                print(adb('shell','cmd','alarm','set-timezone',area))
                time.sleep(2)
                newday=adb('shell','date','+%d').strip()
                if newday!=localday:break
            assert newday!=localday, 'Emulator timezone did not change date'
            time.sleep(3)
            assert alias().endswith('.Date'+str(int(newday))),alias()
            shot('rollover')
        finally:
            adb('shell','cmd','alarm','set-timezone',original)
finally:
    shot('last')
    (out/'crashes.txt').write_bytes(adb('logcat','-b','crash','-d'))
