const vm=require('vm'),fs=require('fs'),assert=require('node:assert/strict')
const src=fs.readFileSync('app/src/main/assets/index.html','utf8').split('<script>')[1].split('</script>')[0];
const nodes={},storage=new Map(),node=k=>nodes[k]??={style:{setProperty(){}},dataset:{},classList:{remove(){},toggle(){}},innerHTML:'',scrollTop:0,dataset:{},querySelectorAll(){return []},focus(){},value:''};
const ctx=vm.createContext({crypto:globalThis.crypto,location:{search:''},matchMedia:()=>({matches:true,addEventListener(){}}),setInterval(){},setTimeout(){},clearTimeout(){},localStorage:{getItem:k=>storage.get(k)??null,setItem:(k,v)=>storage.set(k,v)},document:{querySelector:node,body:node('body'),addEventListener(){}}});
vm.runInContext(src,ctx);const run=s=>vm.runInContext(s,ctx);
let pass=0;function ok(expr){assert.ok(run(expr),expr);pass++}
for(const x of ["add('2024-02-28',1)==='2024-02-29'","shift('2024-01-31',1)==='2024-02-29'","shift('2025-03-31',-1)==='2025-02-28'","add('2026-12-31',1)==='2027-01-01'","week('2026-12-27')==='2026-12-21'","!occurs({date:'2026-12-21',freq:2},'2026-12-26')","occurs({date:'2026-12-21',freq:3},'2026-12-28')","!occurs({date:'2026-12-21',freq:3,skip:['2026-12-28']},'2026-12-28')","!occurs({date:'2026-12-21',freq:1,until:'2026-12-25'},'2026-12-26')","occurs({date:'2024-02-29',freq:5},'2028-02-29')","!occurs({date:'2024-02-29',freq:5},'2027-02-28')","!occurs({date:'2024-01-31',freq:4},'2024-02-29')","time(0)==='12:00 AM'","time(720)==='12:00 PM'","!validDate('2026-02-29')","validDate('2028-02-29')"])ok(x);
run("act('new')");
for(const [k,v] of Object.entries({name:'Design <review>',time:'09:30',day:run('now()'),cat:'1',freq:'3',len:'60',place:'Studio',notes:'Plan'}))node('#'+k).value=v;
node('#all').checked=false;run("submit({preventDefault(){}})");
ok("items.length===1 && items[0].time===570 && JSON.parse(localStorage.getItem('events'))[0].name==='Design <review>'")
ok("dayList(now()).includes('Design &lt;review&gt;')")
ok("slots(now()).length===2 && slots(now())[1][0]===630")
run("items.push({...newEvent(),task:true,id:'test',name:'task'});act('tick:test:'+now())")
ok("items[1].done.includes(now())")
run("act('hide:1')");ok('onDay(now()).length===1');run("act('hide:1')")
for(let i=0;i<4;i++){run("act('mode:"+i+"')");ok("main.innerHTML.length>100")}
for(let i=0;i<4;i++){run("act('tab:"+i+"')");ok("main.innerHTML.length>100")}
run("act('search');act('view:'+items[0].id+':'+now());act('skip')")
ok('onDay(now()).length===1')
run("act('backup');$('#data').value=JSON.stringify(items);restore()");ok('items.length===2')
run("act('view:test:'+now());act('delete');act('confirm')");ok('items.length===1')
run("items.push({...newEvent(),time:540,len:540,id:'all'});");ok('slots(now()).length===0')
run("items.push({...newEvent(),id:'check',task:true,name:'List',steps:['One','Two']});act('view:check:'+now());act('step:0')");ok("current.e.checked[now()][0]===0");run("act('tomorrow')");ok("current.e.checked[add(now(),1)][0]===0");ok("!current.e.checked[now()]")

ok("hijri('2024-03-11').event==='Ramadan begins'")
ok("hijri('2024-04-10').event==='Eid al-Fitr'")
run("pref.shiftAH=1");ok("hijri('2024-04-09').event==='Eid al-Fitr'");run("pref.shiftAH=0")
run("pref.from=6;pref.to=8");ok("slots(now())[0].join()==='360,480'")
const ics='BEGIN:VCALENDAR\nBEGIN:VEVENT\nUID:flux@example.com\nDTSTART;TZID=Asia/Baghdad:20261231T100000\nDTEND;TZID=Asia/Baghdad:20261231T113000\nSUMMARY:Team\\, plan\n ning\nRRULE:FREQ=WEEKLY\nEXDATE;TZID=Asia/Baghdad:20270107T100000\nEND:VEVENT\nEND:VCALENDAR'
run('previewFiles(false,['+JSON.stringify(ics)+'])')
ok("pending.length===1&&pending[0].e.len===90&&pending[0].e.name==='Team, planning'&&pending[0].e.skip.length===1")
ok("instant(['TZID=Asia/Baghdad','20261231T100000']).toISOString()==='2026-12-31T07:00:00.000Z'")
run('commitImport();previewFiles(false,['+JSON.stringify(ics)+'])')
ok("!pending.length&&duplicates===1")
run('previewFiles(false,['+JSON.stringify(ics.replace('WEEKLY','WEEKLY;COUNT=3'))+'])')
ok("!pending.length&&skipped===1")
const takeout=JSON.stringify({items:[{title:'Shopping',items:[{title:'Milk',id:'a'},{title:'Bread',due:'2026-12-30T00:00:00Z',status:'completed'},{deleted:true,title:'Oats'}]}]})
run('previewFiles(true,['+JSON.stringify(takeout)+'])')
ok("pending.length===2&&pending[1].e.done.includes('2026-12-30')")
run("commitImport();tab=2;filter=0;taskGroup='inbox';render()")
ok("main.innerHTML.includes('Milk')&&!onDay(now()).some(e=>e.name==='Milk')")
run("act('view:'+items[items.length-2].id+':'+now());act('tomorrow')")
ok("onDay(add(now(),1)).some(e=>e.name==='Milk')")

console.log(pass,'checks passed')
