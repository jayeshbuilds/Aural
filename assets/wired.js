// The analogue jack reports a route type, never a product identifier.
let plugged=false, previousMix, wiredGraph
const wiredPresets={
 Flat:[0,0,0,0,0,0,0,0], 'More bass':[6,3,0,-1,0,0,0,0],
 'Less bass':[-4,-3,-1,0,0,0,0,0], Vocals:[-2,-2,-1,1,2,2,0,0],
 Cinema:[3,1,-1,-1,1,2,1,1], Clarity:[-1,-3,-2,0,1,2,1,0]
}
const bands=names.map((name,i)=>{
 const label=document.createElement('label')
 label.innerHTML='<output></output><div><input aria-label="'+name+' Hz" type="range" min="-6" max="6" value="0"></div>'+name
 $('bands').append(label)
 return label.querySelector('input')
})
function setBands(values){bands.forEach((b,i)=>b.value=values[i])}
for(const [name,values] of Object.entries(wiredPresets)){
 const button=document.createElement('button')
 button.textContent=name
 button.onclick=()=>{setBands(values);adjust()}
 $('tunings').append(button)
}
for(const input of [...bands,$('pan')])input.oninput=adjust
$('centre').onclick=()=>{$('pan').value=0;adjust()}
function routeMix(){return [+$('width').value,+$('depth').value,bypass]}
function loadMix([width,depth,original]){
 $('width').value=width;$('depth').value=depth;bypass=original;mix()
}
function openWired(){
 if(window.wiredMode)return
 previousMix=routeMix()
 audio.pause()
 window.wiredMode=true
 view='lab'
 document.body.classList.add('wired')
 $('btTab').setAttribute('aria-pressed','false')
 $('jackTab').setAttribute('aria-pressed','true')
 $('top').ariaLabel='Back';$('top').innerHTML=icon(8);$('top').onclick=back
 $('pop').hidden=true
 page.innerHTML='';lab.hidden=false
 $('wired').append($('playControls'),$('jackCard'));refreshJack();renderTarget()
 let profile
 try{profile=JSON.parse(localStorage.getItem('jack-v1'))}catch{}
 const nativeMix=window.Phone?.wiredMix?.()
 if(nativeMix)profile=decodeMix(nativeMix)
 setBands(profile?.eq||wiredPresets.Flat)
 $('pan').value=profile?.pan||0
 loadMix([profile?.width??100,profile?.depth??0,false])
 window.scrollTo(0,0);enter()
 animate(document.querySelector('.phones img'),[{opacity:0,transform:'translateY(24px) scale(.8)'},{opacity:1,transform:'none'}],550)
}
function leaveWired(){
 audio.pause()
 window.wiredMode=false
 document.body.classList.remove('wired')
 $('btTab').setAttribute('aria-pressed','true')
 $('jackTab').setAttribute('aria-pressed','false')
 $('spaceCard').append($('playControls'))
 loadMix(previousMix)
}
window.wiredStatus=(connected,mic)=>{
 $('jack').textContent=connected?(mic?'Jack + mic':'Plugged in'):'Unplugged'
 $('jack').classList.toggle('live',connected)
 if(connected===plugged)return
 plugged=connected
 if(connected)openWired()
 else{
  audio.pause()
  if(window.wiredMode)go('home')
  toast('Earphones unplugged')
 }
}
function wireAudio(context,source){
 const input=context.createGain()
 input.channelCount=2;input.channelCountMode='explicit'
 source.connect(input)
 let last=input
 const filters=bands.map((_,i)=>{
  const f=context.createBiquadFilter()
  f.type=i===0?'lowshelf':i===7?'highshelf':'peaking'
  f.frequency.value=Math.min(i===0?145:100*2**i,context.sampleRate*.45)
  f.Q.value=1.4
  last.connect(f);last=f
  return f
 })
 const split=context.createChannelSplitter(2),merge=context.createChannelMerger(2)
 const spatial=createStage(context,last,split)
 merge.connect(context.destination)
 const channels=[0,1].map(i=>{
  const gain=context.createGain()
  split.connect(gain,i);gain.connect(merge,0,i)
  return gain
 })
 let first=true
 wiredGraph=(eq,pan)=>{
  function set(param,value){
   if(first)param.value=value
   else param.setTargetAtTime(value,context.currentTime,.012)
  }
  // Stage already reserves 6.9 dB. Trim dense custom boosts, not the entire bass preset.
  const overlap=Math.max(0,...eq.map((v,i)=>v+.35*(Math.max(0,eq[i-1]||0)+Math.max(0,eq[i+1]||0))))
  set(input.gain,10**(-Math.max(0,overlap-7.1)/20))
  filters.forEach((f,i)=>set(f.gain,eq[i]))
  set(channels[0].gain,1-Math.max(0,pan))
  set(channels[1].gain,1+Math.min(0,pan))
  first=false
 }
 return spatial
}
window.updateWired=()=>{
 const eq=bands.map(b=>+b.value),pan=+$('pan').value
 if(window.wiredMode){
  bands.forEach((b,i)=>b.closest('label').querySelector('output').textContent=(eq[i]>0?'+':'')+eq[i])
  for(const button of $('tunings').children)
   button.setAttribute('aria-pressed',String(eq.join()===wiredPresets[button.textContent].join()))
  $('centre').textContent=pan?(pan<0?'L ':'R ')+Math.abs(pan)+'%':'Centre'
  const preset=Object.keys(wiredPresets).find(k=>wiredPresets[k].join()===eq.join())||'Custom'
  $('tuningName').textContent=preset+(bypass?' · Aural player bypassed':'')
  window.Phone?.saveJack?.(preset)
  const [width,depth]=routeMix()
  window.Phone?.playerCurve?.(eq.join(),pan,width,depth)
  try{localStorage.setItem('jack-v1',JSON.stringify({eq,pan,width,depth}))}catch{}
 }
 const active=window.wiredMode&&!bypass
 wiredGraph?.(active?eq:wiredPresets.Flat,active?pan/100:0)
}
function refreshJack(){
 if(!window.Phone?.jackEnabled)return
 const enabled=Phone.jackEnabled()
 $('jackCard').hidden=false
 $('jackToggle').setAttribute('aria-checked',String(enabled))
 $('jackToggle').querySelector('span').classList.toggle('active',enabled)
 $('jackPreview').disabled=!enabled
}
$('jackToggle').onclick=()=>Phone.toggleJack()
$('jackPreview').onclick=()=>Phone.previewJack()
function renderTarget(){
 if(!window.Phone?.eqTarget)return
 $('targetCard').hidden=false
 const mode=Phone.eqTarget()
 Array.from($('targets').children).forEach((button,i)=>{
  button.classList.toggle('on',mode===i)
  button.setAttribute('aria-pressed',String(mode===i))
  button.onclick=()=>Phone.playerMode(i)
 })
 $('targetInfo').textContent=Phone.eqStatus()
}
function decodeMix(text){
 const values=text.split(',').map(Number)
 return {eq:values.slice(0,8),pan:values[8],width:values[9],depth:values[10]}
}
function widgetMix(text){
 if(!window.wiredMode)return
 const m=decodeMix(text)
 setBands(m.eq);$('pan').value=m.pan;loadMix([m.width,m.depth,false])
}
