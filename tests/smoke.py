"""Install the pinned previous release on an isolated emulator, then test the native upgrade."""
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

import re,xml.etree.ElementTree as ET
def start():
    adb('shell','am','start','-W','-n',app+'/.MainActivity')
    time.sleep(3)
def find(label):
    adb('shell','uiautomator','dump','/sdcard/window.xml')
    tree=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
    for el in reversed(list(tree.iter())):
        if label in [el.get('text'),el.get('content-desc')]:
            x,y,r,b=map(int,re.findall(r'\d+',el.get('bounds')))
            return (x+r)//2,(y+b)//2
    print([el.get("text") for el in tree.iter() if el.get("text")])
    raise AssertionError(label)
def click(label):
    adb('shell','input','tap',*find(label))
    time.sleep(.55)
try:
    sp.run(['gradle','--stop'],timeout=90)
    adb('shell','wm','size','720x1520')
    adb('shell','wm','density','320')
    adb('shell','cmd','uimode','night','yes')
    adb('install','-g','../previous/app/build/outputs/apk/debug/app-debug.apk')
    ws=attach()
    js("""[['Product review',570,1,0],['Lunch with Noor',750,2,0],['Pick up prints',975,0,0],['Morning run',420,3,1],['Dinner with family',1080,2,3],['Book club',1020,0,5],['Birthday',540,4,7],['Team catch-up',660,1,2]].forEach(([name,time,cat,i])=>items.push({...newEvent(),id:uid(),name,time,cat,date:add(now(),i),task:time===975,all:name==='Birthday',steps:time===975?['Collect','Deliver']:[],freq:time===570?3:0,lead:time===570?10:-1,notes:'مرحبا'}));pref.name='Noor';save();render()""")
    time.sleep(6)
    shot('previous');ws.close()
    adb('shell','am','force-stop',app)
    adb('install','-r','-g','../native121/app/build/outputs/apk/debug/app-debug.apk')
    start();shot('before');find("flux calendar")
    adb('shell','am','force-stop',app)
    adb('install','-r','-g','app/build/outputs/apk/debug/app-debug.apk')
    start();shot('month')
    find('flux calendar')
    click('Go to date');shot('jump');click('Later');shot('jump-next')
    click('Today');click('Show date')
    adb('shell','input','swipe',360,800,360,440,600);shot('fold')
    adb('shell','input','swipe',360,440,360,1120,700);shot('unfold')
    find('Month')
    for label in ['Week','Day','Year','Agenda','Tasks']:
        click(label);shot(label.lower())
    click('Lists');shot('lists');click('Close')
    click('Pick up prints');shot('detail')
    click('Collect');shot('checklist')
    click('Close')
    click('Menu');shot('menu')
    click('Insights');shot('insights');click('Busy hours');shot('metric');click('Close')
    click('Customize');shot('custom');click('Close')
    click('Islamic calendar');shot('hijri')
    adb('shell','input','swipe',360,1130,360,485,620);time.sleep(.6);click('Observances & prayer');shot('faith');click('Prayer times');shot('prayer')
    click('Close');click('Import from Google');shot('imports');click('Close')
    click('Calendar');click('Month');adb('shell','input','swipe',400,1060,400,510,600);time.sleep(.6);shot('briefing');click('Profile');shot('profile');find('Noor');click('Close')
    click('Search');shot('search')
    adb('shell','input','keyevent',4);time.sleep(.6)
    click('Product review');shot('event');find('مرحبا')
    click('Close');click('Create');shot('editor')
    click('Add a title');adb('shell','input','text','NativePlan')
    click('Save');time.sleep(2);shot('native-day')
    adb('shell','am','force-stop',app);start()
    click('Search');time.sleep(.8);adb('shell','input','text','NativePlan');time.sleep(.8);shot('saved');find('1 match');find('NativePlan')
    assert 'com.flux.calendar.ALARM' in adb('shell','dumpsys','alarm').decode()
    adb('shell','am','start','-W','-n',app+'/.WidgetCheck');shot('widget')
    find('Ramadan');adb('shell','input','swipe',360,1200,360,250,400);shot('widget-month')
    assert b'FATAL EXCEPTION' not in adb('logcat','-b','crash','-d')
finally:
    shot('last')
    (out/'crashes.txt').write_bytes(adb('logcat','-b','crash','-d'))
    print(adb('logcat','-d','Flux:E','AndroidRuntime:E','*:S').decode()[-4000:])
