const $=s=>document.getElementById(s), page=$('page'), lab=$('lab')
let view='home',state=null,statusText='Connect your earbuds',side=0,eq=[0,0,0,0,0,0,0,0],timer,poptimer,waiting=null,sequence=0
const names=['100','200','400','800','1.6k','3.2k','6.4k','12.8k']
const profiles={'Your curve':[47,38,23,0,7,-13,-23,-23],'More bass':[40,30,10,0,0,0,0,0],'Less bass':[-40,-30,-10,0,0,0,0,0],'Cinema':[25,12,-5,-8,10,18,13,5],'Vocal':[0,-12,-5,8,20,15,5,0],'Flat':[0,0,0,0,0,0,0,0]}
let saved=JSON.parse(localStorage.getItem('aural')||'[]')
const icons=[
'M3 8v8M7 5v14M11 8v8M15 10v4M19 11v2M3 21L21 3',
'M3 12h3l3-7 5 14 3-7h4',
'M4 5a11 11 0 0 0 0 14M8 8a6 6 0 0 0 0 8M20 5a11 11 0 0 1 0 14M16 8a6 6 0 0 1 0 8M12 11v2',
'M4 4v6m0 4v6M12 4v10m0 4v2M20 4v3m0 4v9M1 10h6M9 16h6M17 8h6',
'M3 12a9 9 0 1 0 18 0a9 9 0 1 0-18 0M1 16C1 10 21 4 23 8S3 21 1 16',
'M10 14V5a2 2 0 1 1 4 0v6l5 2q2 1 1 5l-1 3H9l-5-7q0-3 3-2l3 3M5 8Q3 3 8 1',
'M4 7h16v11H4zM8 10v5M6 12.5h4m5 1h.1m2-2h.1',
'M3 7h18M3 17h18M10 7a3 3 0 1 1-6 0a3 3 0 1 1 6 0M20 17a3 3 0 1 1-6 0a3 3 0 1 1 6 0',
'M14 5l-7 7 7 7']
function icon(i){return '<svg width="25" height="25" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round"><path d="'+icons[i]+'"/></svg>'}
function brand(){
 const b=$('brand');b.width=324;b.height=66;const ctx=b.getContext('2d')
 ;['0e11111f111111','1111111111110e','1e11111e141211','0e11111f111111','1010101010101f'].forEach((bits,k)=>{
 for(let j=0;j<7;j++)for(let i=0;i<5;i++)if(parseInt(bits.slice(j*2,j*2+2),16)&(16>>i)){
 ctx.fillStyle='#fff';ctx.beginPath();ctx.arc(k*63+i*9+5,j*9+6,3.7,0,7);ctx.fill()}})
 ctx.fillStyle='#ff3931';ctx.beginPath();ctx.arc(310,59,7,0,7);ctx.fill()
}
function toast(x){clearTimeout(timer);$('toast').textContent=x;$('toast').hidden=false;timer=setTimeout(()=>$('toast').hidden=true,2700)}
const battery=n=>n<=10?n*10+'%':'—'
const firmware=i=>state?String.fromCharCode(...state.slice(i,i+5)).match(/^\d\d\.\d\d$/)?.[0]||'—':'—'
const validEQ=()=>state&&state.slice(34,42).every(n=>n>=60&&n<=180)
const currentEQ=()=>validEQ()?state.slice(34,42).map(n=>Math.min(60,Math.max(-60,n-120))):Array(8).fill(0)
function receive(s,msg,ticket=0){
 let fresh=!state&&s;state=s;statusText=msg||'Ready to connect'
 if(view==='eq'&&!dirty)eq=currentEQ()
 if(waiting&&waiting.ticket===ticket){
 let [k,...v]=waiting;waiting=null
 let same=!msg&&s&&({mode:s[64],kind:s[67],level:s[65]>>4,scene:s[70],wind:s[68]&1,dual:s[73],game:s[78],tone:s[72],space:s[74],tap:(s[55+v[0]]>>(s[1]===1?0:4))&15,eq:s.slice(34,42).map(n=>n-120).join()})[k]===(k==='eq'?v.join():v[v.length-1])
 toast(same?'Confirmed by earbuds':'Change unconfirmed · check the earbuds')
 }
 render()
 if(fresh){
 $('pop').innerHTML='<h2>R50i NC</h2><div><img src="bud.svg"><img src="bud.svg"></div><div class="mono"><span class="dot"></span>Connected　 L '+battery(s[2])+'　R '+battery(s[3])+'</div>'
 $('pop').hidden=false;clearTimeout(poptimer);poptimer=setTimeout(()=>$('pop').hidden=true,2800)
 }
}
function send(k,...v){if(!state)return toast('Connect your R50i NC first');if(waiting)return toast('Waiting for earbuds');const pending=waiting=[k,...v];pending.ticket=++sequence;Phone.send(k,JSON.stringify(v),sequence);setTimeout(()=>{if(waiting===pending){waiting=null;toast('Refresh to check this change')}},5000)}
function connect(){toast('Checking paired devices…');Phone.connect()}
function go(x){$('pop').hidden=true;if(view==='lab'&&x!=='lab')audio.pause();view=x;if(x==='eq'){eq=currentEQ().slice();dirty=false}render();window.scrollTo(0,0)}
function back(){if(view==='home')return false;go('home');return true}
function group(k,list,value,offset=0){return '<div class="seg" style="grid-template-columns:repeat('+list.length+',1fr)">'+list.map((t,i)=>'<button class="'+(value===i+offset?'on':'')+'" onclick="send(\''+k+'\','+(i+offset)+')">'+t+'</button>').join('')+'</div>'}
function toggle(k,t,val,hint=''){return '<button class="row" '+(!state?'disabled':'')+' onclick="send(\''+k+'\','+(val?0:1)+')"><span>'+t+(hint?'<small>'+hint+'</small>':'')+'</span><span class="switch '+(val?'active':'')+'"></span></button>'}
function tile(x,t,i,sub){return '<button class="tile" onclick="go(\''+x+'\')"><div class="line">'+icon(i)+'<span class="muted">↗</span></div><div>'+t+'<small>'+sub+'</small></div></button>'}
function title(t){return '<div class="title"><h1>'+t+'</h1></div>'}
function home(s){
 const m=s[64],type=s[67]
 return '<div class="line" style="margin:20px 4px 0"><div><label>Soundcore</label><h1>R50i NC</h1></div><button class="tag '+(state?'live':'')+'" onclick="connect()">'+(state?'Connected':'Connect ↗')+'</button></div>'+
 '<div class="hero"><img src="bud.svg" alt="Left"><img src="bud.svg" alt="Right"></div><div class="levels">'+['Left','Case','Right'].map((x,i)=>{
 let n=i===1?255:s[2+i/2];return '<div><label>'+x+'</label><b>'+battery(n)+'</b><div class="track"><i style="width:'+(n<=10?10*n:0)+'%"></i></div></div>'}).join('')+'</div>'+
 (!state?'<div class="card"><h2 id="status"></h2><p>Pair in Android, close Soundcore, then allow Nearby devices.</p><div class="split"><button onclick="Phone.bluetooth()">Bluetooth</button><button class="red" onclick="connect()">Connect</button></div></div>':'')+
 '<div class="card"><div class="line"><h2>Noise control</h2><label>'+(state?'FW '+firmware(6):'Offline')+'</label></div><fieldset '+(state?'':'disabled')+'><div class="modes">'+[0,2,1].map(i=>'<button class="'+(m===i?'chosen':'')+'" onclick="send(\'mode\','+i+')"><span>'+icon([0,2,1][i])+'</span>'+['ANC','Transparency','Normal'][i]+'</button>').join('')+'</div>'+
 (m===0?group('kind',['Manual','Adaptive','Scene'],type)+(type===0?group('level',[1,2,3,4,5],s[65]>>4,1):type===2?group('scene',['Transport','Outdoor','Indoor'],s[70]):''):'')+
 '</fieldset></div><div class="grid">'+tile('eq','Equalizer',3,'8 bands')+tile('lab','Soundstage',4,state?'3D '+(s[74]?'on':'off'):'3D + width')+tile('gestures','Gestures',5,'Left & right')+tile('settings','Device',7,'Alerts & more')+'</div>'
}
const acts=['Volume up','Volume down','Previous','Next','Noise control','Assistant','Play / pause']
function gestures(s){return title('Gestures')+'<div class="card">'+(state?'<label>'+(s[1]===1?'Both earbuds':'Single earbud')+'</label>':'<p>Connect to see current mappings.</p>')+
 '<div class="seg" style="grid-template-columns:1fr 1fr">'+['Left','Right'].map((x,i)=>'<button class="'+(side===i?'on':'')+'" onclick="side='+i+';render()">'+x+'</button>').join('')+'</div>'+
 ['Single tap','Double tap','Triple tap','Hold'].map((x,i)=>{
 let j=i*2+side,v=(s[55+j]>>(s[1]===1?0:4))&15;return '<div class="row">'+x+'<select '+(!state?'disabled':'')+' onchange="send(\'tap\','+j+',+this.value)"><option disabled '+(!state||v>6&&v!==15?'selected':'')+'>—</option>'+[0,1,2,3,4,5,6,15].map(a=>'<option value="'+a+'" '+(state&&a===v?'selected':'')+'>'+(acts[a]||'None')+'</option>').join('')+'</select></div>'}).join('')+'</div><div class="card"><h2>Calls</h2><p>Double tap to answer. Hold to decline. These controls are fixed.</p></div>'}
function settings(s){return title('Device')+'<div class="card"><div class="line"><h2>R50i NC</h2><label>A3959</label></div><p>Firmware　 L '+firmware(6)+'　 R '+firmware(11)+'</p>'+
 toggle('wind','Wind reduction',s[68]&1)+toggle('dual','Dual connection',s[73])+toggle('tone','Touch tones',s[72])+
 (state&&[6,11].every(i=>/^\d/.test(firmware(i))&&firmware(i)>='01.60')?toggle('game','Gaming mode',s[78]):'<p>Gaming needs both buds on firmware 01.60 or later.</p>')+
 '</div><div class="card"><button class="row" onclick="Phone.alerts()">Connection alerts <span>↗</span></button><button class="row" onclick="Phone.bluetooth()">Bluetooth settings <span>↗</span></button><p>For the widget, hold a blank area of your home screen and choose Widgets → Aural. Tap its time to refresh. A dash means no reading. Case charge is unavailable on this model’s known protocol.</p></div><p>Aural 0.2 · Independent companion<br>Protocol research by OpenSCQ30 and PearPair · GPLv3</p>'}
function render(){
 const s=state||[]
 $('top').innerHTML=icon(view==='home'?7:8);$('top').onclick=()=>go(view==='home'?'settings':'home');$('top').ariaLabel=view==='home'?'Settings':'Back'
 lab.hidden=view!=='lab'
 if(view==='lab'){$('hardware').innerHTML='<div class="card">'+toggle('space','3D surround',s[74],state?'Built into your R50i NC':'Connect to enable')+'</div>';page.innerHTML='';return}
 if(view==='eq'&&$('curve')){draw();return}
 page.innerHTML=view==='home'?home(s):view==='settings'?settings(s):view==='gestures'?gestures(s):equalizer()
 if($('status'))$('status').textContent=statusText
 if(view==='eq')setup()
}
let dirty=false
function equalizer(){
 return title('Equalizer')+'<div class="card"><div class="line"><label>Gain / dB</label><label>± 6</label></div><canvas id="curve" height="264"></canvas><p id="eqNote"></p><div class="chips" id="chips"></div><button class="wide" onclick="save()">Save as new preset</button><button id="apply" class="wide red" onclick="send(\'eq\',...eq)" '+(state?'':'disabled')+'>Apply to earbuds</button></div><p>Presets stay on this phone. Applying replaces the earbuds’ current EQ.</p>'
}
function save(){saved.push(eq.slice());try{localStorage.setItem('aural',JSON.stringify(saved));chips();toast('Saved as Mix '+saved.length)}catch(e){toast('Could not save')}}
function chips(){
 $('chips').innerHTML=''
 for(const [key,v] of [...Object.entries(profiles),...saved.map((e,i)=>['Mix '+(i+1),e])]){
 let b=document.createElement('button');b.textContent=key;b.className=eq.join()===v.join()?'on':'';b.onclick=()=>{eq=v.slice();dirty=true;draw()};$('chips').append(b)
 }
}
function setup(){
 let c=$('curve'),band=-1
 function drag(e){
 if(band<0)return
 let y=e.clientY-c.getBoundingClientRect().top
 eq[band]=Math.min(60,Math.max(-60,Math.round((130-y)*.6)));dirty=true;draw()
 }
 c.onpointerdown=e=>{band=Math.max(0,Math.min(7,Math.round((e.clientX-c.getBoundingClientRect().left-17)*7/(c.clientWidth-34))));c.setPointerCapture(e.pointerId);drag(e)}
 c.onpointermove=drag;c.onpointercancel=c.onpointerup=()=>band=-1;draw()
}
function draw(){
 const missing=!dirty&&!validEQ()
 $('eqNote').textContent=missing?'No readable device EQ. Flat starting point shown. Select a preset or drag a dot to edit.':'Drag to adjust. Your curve is based on the original screenshot.'
 $('apply').disabled=!state||missing
 let c=$('curve'),w=c.clientWidth;c.style.height='264px';c.width=w*3;c.height=792
 let g=c.getContext('2d');g.scale(3,3);g.font='10px monospace';g.textAlign='center'
 let x=i=>17+i*(w-34)/7,y=i=>130-eq[i]/.6
 for(let i=0;i<8;i++){g.fillStyle='#38383a';g.fillRect(x(i),30,1,200);g.fillStyle='#ddd';g.fillText(names[i],x(i),254);g.fillText((eq[i]/10).toFixed(1),x(i),12)}
 g.fillStyle='#555';g.fillRect(12,130,w-24,1);g.beginPath();g.moveTo(x(0),y(0))
 for(let i=1;i<8;i++){let a=(x(i-1)+x(i))/2;g.bezierCurveTo(a,y(i-1),a,y(i),x(i),y(i))}
 g.lineWidth=2;g.strokeStyle='#ff3931';g.stroke()
 for(let i=0;i<8;i++){g.beginPath();g.arc(x(i),y(i),7,0,7);g.fillStyle='#fff';g.fill()}
 chips()
}
window.onresize=()=>{if($('curve'))draw()}
let ctx,stage,bypass=false,url
function preset(i){
 const [w,d]=[[100,0],[108,30],[115,65]][i]
 $('width').value=w;$('depth').value=d;adjust()
}
function adjust(){bypass=false;mix()}
function mix(){
 let w=bypass?1:+$('width').value/100,depth=bypass?0:+$('depth').value
 $('amount').textContent=depth+'%'
 ;[[100,0],[108,30],[115,65]].forEach(([v,d],i)=>$('profiles').children[i].classList.toggle('on',Math.round(w*100)===v&&depth===d))
 $('percent').textContent=Math.round(w*100)+'%'
 $('compare').textContent=bypass?'Return to effect':'Compare with original'
 $('spaceArt').querySelectorAll('i').forEach((el,i)=>el.style.transform='translate(-50%,-50%) rotate('+(i-4)*w*9+'deg) scaleX('+(0.6+.3*w)+')')
 if(stage)stage.apply(w,depth/100,bypass)
}
for(let i=0;i<9;i++)$('spaceArt').append(document.createElement('i'))
const audio=$('player')
audio.onerror=()=>toast('Choose a supported audio file')
$('file').onchange=async e=>{
 let f=e.target.files[0];if(!f)return
 try{
 if(!ctx){
 ctx=new AudioContext()
 stage=createStage(ctx,ctx.createMediaElementSource(audio));mix()
 if(!stage.binaural)$('note').textContent='This player supports stereo reflections only.'
 }
 await ctx.resume();audio.pause();if(url)URL.revokeObjectURL(url)
 audio.src=url=URL.createObjectURL(f);$('track').textContent=f.name
 }catch(e){toast('Audio unavailable on this phone')}
}
audio.onplay=()=>ctx?.resume()
brand();mix();render()
