const $=s=>document.getElementById(s), page=$('page'), lab=$('lab')
let view='home',state=null,statusText='Connect your earbuds',side=0,eq=[0,0,0,0,0,0,0,0],timer,poptimer,waiting=null,sequence=0
const names=['100','200','400','800','1.6k','3.2k','6.4k','12.8k']
const profiles={'Clear Stereo':[-15,-30,-20,-10,0,0,-5,-5],'Your curve':[47,38,23,0,7,-13,-23,-23],'More bass':[40,30,10,0,0,0,0,0],'Less bass':[-40,-30,-10,0,0,0,0,0],'Cinema':[25,12,-5,-8,10,18,13,5],'Vocal':[0,-12,-5,8,20,15,5,0],'Flat':[0,0,0,0,0,0,0,0]}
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
const modeLabels=['ANC','Transparency','Normal']
const noiseKeys=['mode','kind','level','scene','wind']
let noiseIssue=false
function modeLine(s){
 if(!s)return 'Waiting for earbuds'
 if(waiting&&noiseKeys.includes(waiting[0])){
  if(waiting[0]==='mode')return 'Switching to '+modeLabels[waiting[1]]+'…'
  if(waiting[0]==='level')return 'Setting ANC level '+waiting[1]+'…'
  return 'Checking noise control…'
 }
 return (noiseIssue?'Last reported · ':'')+modeLabels[s[64]]
}
function pairLine(s){
 return !s?'Offline':s[1]===1?'Both buds':s[1]===0?'Single bud':'Pair unknown'
}
function pendingNoise(){
 const el=$('modeLine')
 if(el)el.textContent=modeLine(state)
}
let recovering=false
function linkRetry(){
 recovering=true
 const tag=document.querySelector(".tag")
 if(tag){tag.textContent="Reconnecting";tag.classList.remove("live");tag.classList.add('trying')}
 toast("Reconnecting to earbuds…")
}
const clarity=profiles['Clear Stereo']
let previous=JSON.parse(localStorage.getItem('beforeClear')||'null'),plan=null,notice=''
const clearActive=()=>state&&state[74]===0&&validEQ()&&currentEQ().join()===clarity.join()
function storePrevious(value){
 try{localStorage.setItem('beforeClear',JSON.stringify(value));previous=value;return true}
 catch(e){toast('Could not save the previous settings');return false}
}
function tune(restore=false){
 if(!state||waiting||recovering||plan)return
 if(restore&&!previous)return
 if(!restore&&!previous&&!storePrevious({curve:validEQ()?currentEQ():null,space:state[74]===1?1:0}))return
 const steps=[]
 if(state[74]===1)steps.push(['space',0])
 if(!restore||previous.curve)steps.push(['eq',...(restore?previous.curve:clarity)])
 if(restore&&previous.space)steps.push(['space',1])
 plan={restore,steps};advance(true)
}
function advance(ok){
 if(!plan)return
 const {restore,steps}=plan
 if(ok&&steps.length){
  if(!restore&&steps[0][0]==='eq'&&!previous.curve&&validEQ()){
   if(!storePrevious({...previous,curve:currentEQ()})){plan=null;return}
  }
  const [k,...args]=steps.shift()
  notice=k==='eq'?'Checking EQ…':'Checking 3D setting…'
  send(k,...args);render();return
 }
 if(ok&&!restore)ok=clearActive()
 if(ok&&restore)ok=state&&state[74]===previous.space&&(!previous.curve||state[74]===1||currentEQ().join()===previous.curve.join())
 notice=ok?(restore?(previous.curve?'Restore steps confirmed.':'Only the 3D setting could be restored.'):'Clear Stereo confirmed.'):'Stopped early. Check 3D and EQ before retrying.'
 if(ok&&restore)storePrevious(null)
 plan=null;toast(notice);render()
}
function earbudCard(s){
 let disabled=(!state||plan||waiting||recovering)?'disabled':''
 return '<div class="card"><div class="line"><h2>Clear Stereo</h2><label>Earbud EQ</label></div>'+
 '<p>For Spotify, YouTube and other apps. Turns off Soundcore 3D and trims bass and low mids to bring out instruments.</p>'+
 (state&&!validEQ()&&!previous?'<small>Current EQ unreadable. Applying may replace a curve you cannot restore.</small>':'')+
 '<button class="wide red" '+disabled+(clearActive()?' disabled':'')+' onclick="tune()">'+(plan?notice:clearActive()?'Clear Stereo active':state?'Apply Clear Stereo':'Connect earbuds first')+'</button>'+
 (previous?'<button class="wide" '+disabled+' onclick="tune(true)">'+(previous.curve?'Restore EQ & 3D':'Restore 3D only')+'</button>':'')+
 (notice&&!plan?'<small>'+notice+'</small>':'')+
 toggle('space','Soundcore 3D',s[74],state?'Built-in surround':'Connect to enable')+'</div>'
}
function receive(s,msg,ticket=0){
 if(!s||ticket===-1||ticket===0)noiseIssue=false;
 if(!s)notice='';if(!recovering&&ticket<=0&&s&&state&&s.join()===state.join()){pendingNoise();return}
 let confirmedKey=''
 recovering=false
 let fresh=!state&&s;state=s;statusText=msg||'Ready to connect'
 if(view==='eq'&&!dirty)eq=currentEQ()
 if(waiting&&waiting.ticket===ticket){
 let [k,...v]=waiting;waiting=null;document.body.classList.remove('pending')
 let same=!msg&&s&&({mode:s[64],kind:s[67],level:s[65]>>4,scene:s[70],wind:s[68]&1,dual:s[73],game:s[78],tone:s[72],space:s[74],tap:(s[55+v[0]]>>(s[1]===1?0:4))&15,eq:s.slice(34,42).map(n=>n-120).join()})[k]===(k==='eq'?v.join():v[v.length-1])
 if(same&&['kind','scene','level'].includes(k))same=s[64]===0&&(k==='kind'||s[67]===(k==='level'?0:2))
 if(noiseKeys.includes(k))noiseIssue=!same
 if(plan){advance(same);return}
 if(same)confirmedKey=k
 toast(same?'Confirmed by earbuds':'Change unconfirmed · check the earbuds')
 }
 render()
 if(confirmedKey)confirmed(confirmedKey)
 if(fresh&&!window.wiredMode){
 dock()
 showCard(s)
 }
}
function showCard(s){
 const preview=!s
 let card=$('pop')
 clearTimeout(poptimer);card.hidden=true
 card.innerHTML='<label style="color:#ff5349">●　A U R A L</label><h2>R50i NC</h2><div class="popupBuds">'+[0,1].map(i=>{
  const n=preview?255:s[i+2]
  return '<div><img src="bud.svg"><div class="percent">'+(i?'R':'L')+'　'+battery(n)+'</div><div class="track"><i style="width:'+(n<=10?n*10:0)+'%"></i></div></div>'
 }).join('')+'</div><small>'+(preview?'Preview':'Connected')+'　·　Tap to dismiss</small>'
 card.hidden=false
 if(card.querySelectorAll){
  card.querySelectorAll('img').forEach((el,i)=>animate(el,[{opacity:0,transform:'translateX('+(i?30:-30)+'px) scaleX('+(i?1:-1)+') rotate(-28deg)'},{opacity:1,transform:getComputedStyle(el).transform}],520,120+i*65))
  card.querySelectorAll('.track i').forEach(el=>animate(el,[{width:'0%'},{width:el.style.width}],560,360))
 }
 poptimer=setTimeout(()=>card.hidden=true,5100)
}
function popupSettings(){
 let on=typeof Phone!=='undefined'&&Phone.popupEnabled&&Phone.popupEnabled()
 return '<div class="card"><h2>Connection pop-up</h2><button class="row" onclick="Phone.popup()">Show over other apps<span class="switch '+(on?'active':'')+'"></span></button><p>To show the card when Aural is closed, allow Nearby devices and enable Display over other apps for Aural. The card appears on Bluetooth connection while your screen is unlocked.</p><button class="wide" onclick="'+(on?'Phone.previewOverlay()':'showCard(state)')+'">'+(on?'Preview Android overlay':'Preview in app')+'</button></div>'
}
function cancelPending(){
 recovering=false
 if(!waiting)return
 waiting=null
 if(plan){notice='Interrupted. Check 3D and EQ before retrying.';plan=null}
 document.body.classList.remove('pending')
 pendingNoise()
 render()
}
function send(k,...v){if(!plan)notice='';if(recovering)return toast('Reconnecting…');if(!state)return toast('Connect your R50i NC first');if(waiting)return toast('Waiting for earbuds');const pending=waiting=[k,...v];pending.ticket=++sequence;pendingNoise();document.body.classList.add('pending');Phone.send(k,JSON.stringify(v),sequence);setTimeout(()=>{if(waiting===pending){waiting=null;pendingNoise();document.body.classList.remove('pending');if(plan)advance(false);else toast('Refresh to check this change')}},35000)}
function connect(){toast('Checking paired devices…');Phone.connect()}
function go(x){if(window.wiredMode)leaveWired();$('pop').hidden=true;if(view==='lab'&&x!=='lab')audio.pause();view=x;if(x==='eq'){eq=currentEQ().slice();dirty=false}render();window.scrollTo(0,0);enter()}
function back(){if(view==='home')return false;go('home');return true}
function group(k,list,value,offset=0){return '<div class="seg" style="grid-template-columns:repeat('+list.length+',1fr)">'+list.map((t,i)=>'<button class="'+(value===i+offset?'on':'')+'" onclick="send(\''+k+'\','+(i+offset)+')">'+t+'</button>').join('')+'</div>'}
function toggle(k,t,val,hint=''){return '<button class="row" '+(!state?'disabled':'')+' onclick="send(\''+k+'\','+(val?0:1)+')"><span>'+t+(hint?'<small>'+hint+'</small>':'')+'</span><span class="switch '+(val?'active':'')+'"></span></button>'}
function tile(x,t,i,sub){return '<button class="tile" onclick="go(\''+x+'\')"><div class="line">'+icon(i)+'<span class="muted">↗</span></div><div>'+t+'<small>'+sub+'</small></div></button>'}
function title(t){return '<div class="title"><h1>'+t+'</h1></div>'}
function strength(s){
 const n=s[65]>>4,manual=s[64]===0&&s[67]===0,valid=n>=1&&n<=5
 const level=valid?n:3
 const label=manual&&valid?'Level '+n+' / 5':'Select 1–5'
 const buttons=[1,2,3,4,5].map(i=>'<button aria-label="ANC level '+i+'" aria-pressed="'+(manual&&n===i)+'" onclick="setLevel('+i+')">'+i+'</button>').join('')
 return '<div class="strength"><div class="line"><b>Manual ANC</b><label>'+label+'</label></div><div class="steps">'+
 '<button aria-label="Decrease ANC" '+(!valid||n<=1?'disabled':'')+' onclick="setLevel('+(level-1)+')">−</button>'+buttons+
 '<button aria-label="Increase ANC" '+(!valid||n>=5?'disabled':'')+' onclick="setLevel('+(level+1)+')">+</button></div><div class="line mono"><span>Min</span><span>Max</span></div></div>'
}
function setLevel(n){if(n>=1&&n<=5)send('level',n)}
function home(s){
 const m=s[64],type=s[67]
 return '<div class="line" style="margin:20px 4px 0"><div><label>Soundcore</label><h1>R50i NC</h1></div><button class="tag '+(state?'live':'')+'" onclick="connect()">'+(state?'Connected':'Connect ↗')+'</button></div>'+
 '<div class="hero"><img src="bud.svg" alt="Left"><img src="bud.svg" alt="Right"><div class="orbit" aria-hidden="true"><i></i><i></i></div></div><div class="levels">'+['Left','Case','Right'].map((x,i)=>{
 let n=i===1?255:s[2+i/2];return '<div><label>'+x+'</label><b>'+battery(n)+'</b><div class="track"><i style="width:'+(n<=10?10*n:0)+'%"></i></div></div>'}).join('')+'</div>'+
 (!state?'<div class="card"><h2 id="status"></h2><p>Pair in Android, close Soundcore, then allow Nearby devices.</p><div class="split"><button onclick="Phone.bluetooth()">Bluetooth</button><button class="red" onclick="connect()">Connect</button></div></div>':'')+
 '<div class="card"><div class="line"><h2>Noise control</h2><label>'+pairLine(state)+'</label></div><div class="syncLine"><span id="modeLine">'+modeLine(state)+'</span><button aria-label="Refresh earbud status" onclick="connect()">↻ Refresh</button></div><fieldset '+(state?'':'disabled')+'><div class="modes">'+[0,2,1].map(i=>'<button aria-pressed="'+(m===i)+'" class="'+(m===i?'chosen':'')+'" onclick="send(\'mode\','+i+')"><span>'+icon([0,2,1][i])+'</span>'+['ANC','Transparency','Normal'][i]+'</button>').join('')+'</div>'+
 strength(s)+
 (m===0?group('kind',['Manual','Adaptive','Scene'],type)+(type===2?group('scene',['Transport','Outdoor','Indoor'],s[70]):''):'')+
 '</fieldset></div><div class="grid">'+tile('eq','Equalizer',3,'8 bands')+tile('lab','Soundstage',4,clearActive()?'Clear Stereo':state?'3D '+(s[74]?'on':'off'):'3D + width')+tile('gestures','Gestures',5,'Left & right')+tile('settings','Device',7,'Alerts & more')+'</div>'
}
const acts=['Volume up','Volume down','Previous','Next','Noise control','Assistant','Play / pause']
function gestures(s){return title('Gestures')+'<div class="card">'+(state?'<label>'+pairLine(s)+'</label>':'<p>Connect to see current mappings.</p>')+
 '<div class="seg" style="grid-template-columns:1fr 1fr">'+['Left','Right'].map((x,i)=>'<button class="'+(side===i?'on':'')+'" onclick="side='+i+';render()">'+x+'</button>').join('')+'</div>'+
 ['Single tap','Double tap','Triple tap','Hold'].map((x,i)=>{
 let j=i*2+side,v=(s[55+j]>>(s[1]===1?0:4))&15;return '<div class="row">'+x+'<select '+(!state?'disabled':'')+' onchange="send(\'tap\','+j+',+this.value)"><option disabled '+(!state||v>6&&v!==15?'selected':'')+'>—</option>'+[0,1,2,3,4,5,6,15].map(a=>'<option value="'+a+'" '+(state&&a===v?'selected':'')+'>'+(acts[a]||'None')+'</option>').join('')+'</select></div>'}).join('')+'</div><div class="card"><h2>Calls</h2><p>Double tap to answer. Hold to decline. These controls are fixed.</p></div>'}
function settings(s){return title('Device')+popupSettings()+'<div class="card"><div class="line"><h2>R50i NC</h2><label>A3959</label></div><p>Firmware　 L '+firmware(6)+'　 R '+firmware(11)+'</p>'+
 toggle('wind','Wind reduction',s[68]&1)+toggle('dual','Dual connection',s[73])+toggle('tone','Touch tones',s[72])+
 (state&&[6,11].every(i=>/^\d/.test(firmware(i))&&firmware(i)>='01.60')?toggle('game','Gaming mode',s[78]):'<p>Gaming needs both buds on firmware 01.60 or later.</p>')+
 '</div><div class="card"><button class="row" onclick="Phone.alerts()">Connection alerts <span>↗</span></button><button class="row" onclick="Phone.bluetooth()">Bluetooth settings <span>↗</span></button><p>For the widget, hold a blank area of your home screen and choose Widgets → Aural. Tap its time to refresh. A dash means no reading. Case charge is unavailable on this model’s known protocol.</p></div><p>Aural 0.8 · Independent companion<br>Protocol research by OpenSCQ30 and PearPair · GPLv3</p>'}
function render(){
 if(window.wiredMode)return
 const s=state||[]
 $('top').innerHTML=icon(view==='home'?7:8);$('top').onclick=()=>go(view==='home'?'settings':'home');$('top').ariaLabel=view==='home'?'Settings':'Back'
 lab.hidden=view!=='lab'
 if(view==='lab'){$('hardware').innerHTML=earbudCard(s);page.innerHTML='';return}
 if(view==='eq'&&$('curve')){if(!dirty||$('apply').disabled!==!state)draw();return}
 page.innerHTML=view==='home'?home(s):view==='settings'?settings(s):view==='gestures'?gestures(s):equalizer()
 if($('status'))$('status').textContent=statusText
 if(view==='eq')setup()
 if(view==='home')startOrbit()
}
let dirty=false
function equalizer(){
 return title('Equalizer')+'<div class="card"><div class="line"><label>Gain / dB</label><label>± 6</label></div><canvas id="curve" height="264"></canvas><p id="eqNote"></p><div class="chips" id="chips"></div><button class="wide" onclick="save()">Save as new preset</button><button id="apply" class="wide red" onclick="send(\'eq\',...eq)" '+(state?'':'disabled')+'>Apply to earbuds</button></div><p>Presets stay on this phone. Applying replaces the earbuds’ current EQ.</p>'
}
function save(){saved.push(eq.slice());try{localStorage.setItem('aural',JSON.stringify(saved));chips();toast('Saved as Mix '+saved.length)}catch(e){toast('Could not save')}}
function chips(){
 $('chips').innerHTML=''
 for(const [key,v] of [...Object.entries(profiles),...saved.map((e,i)=>['Mix '+(i+1),e])]){
 let b=document.createElement('button');b.textContent=key;b.className=eq.join()===v.join()?'on':'';b.onclick=()=>{const from=eq.slice();eq=v.slice();dirty=true;tweenEQ(from)};$('chips').append(b)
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
 c.onpointermove=drag;c.onpointercancel=c.onpointerup=()=>band=-1;tweenEQ(Array(8).fill(0))
}
let curveFrame=0
function tweenEQ(from){
 draw()
 if(reduced.matches)return
 const c=$('curve'),start=performance.now()
 function step(t){
  if(c!==$('curve'))return
  const f=1-Math.pow(1-Math.min(1,Math.max(0,(t-start)/360)),3)
  paint(eq.map((n,i)=>from[i]+f*(n-from[i])))
  if(f<1)curveFrame=requestAnimationFrame(step)
 }
 step(start)
}
function draw(){
 cancelAnimationFrame(curveFrame)
 const missing=!dirty&&!validEQ()
 $('eqNote').textContent=missing?'No readable device EQ. Flat starting point shown. Select a preset or drag a dot to edit.':'Drag to adjust. Your curve is based on the original screenshot.'
 $('apply').disabled=!state||missing
 chips();paint(eq)
}
function paint(values){
 let c=$('curve'),w=c.clientWidth;c.style.height='264px';c.width=w*3;c.height=792
 let g=c.getContext('2d');g.scale(3,3);g.font='10px monospace';g.textAlign='center'
 let x=i=>17+i*(w-34)/7,y=i=>130-values[i]/.6
 for(let i=0;i<8;i++){g.fillStyle='#38383a';g.fillRect(x(i),30,1,200);g.fillStyle='#ddd';g.fillText(names[i],x(i),254);g.fillText((values[i]/10).toFixed(1),x(i),12)}
 g.fillStyle='#555';g.fillRect(12,130,w-24,1);g.beginPath();g.moveTo(x(0),y(0))
 for(let i=1;i<8;i++){let a=(x(i-1)+x(i))/2;g.bezierCurveTo(a,y(i-1),a,y(i),x(i),y(i))}
 g.lineWidth=2;g.strokeStyle='#ff3931';g.stroke()
 for(let i=0;i<8;i++){g.beginPath();g.arc(x(i),y(i),7,0,7);g.fillStyle='#fff';g.fill()}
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
 window.updateWired?.();if(stage)stage.apply(w,depth/100,bypass)
}
for(let i=0;i<9;i++)$('spaceArt').append(document.createElement('i'))
const audio=$('player')
audio.onerror=()=>toast('Choose a supported audio file')
$('file').onchange=async e=>{
 let f=e.target.files[0];if(!f)return
 try{
 if(!ctx){
 ctx=new AudioContext()
 const src=ctx.createMediaElementSource(audio);stage=wireAudio(ctx,src);watchAudio(ctx,src);mix()
 if(!stage.binaural)$('note').textContent='This player supports stereo reflections only.'
 }
 await ctx.resume();audio.pause();if(url)URL.revokeObjectURL(url)
 audio.src=url=URL.createObjectURL(f);$('track').textContent=f.name
 }catch(e){toast('Audio unavailable on this phone')}
}
audio.onplay=()=>{window.Phone?.localPlaying?.(true);ctx?.resume();syncPulse()}
audio.onpause=()=>{window.Phone?.localPlaying?.(false);syncPulse()}
brand();mix();render();enter()
