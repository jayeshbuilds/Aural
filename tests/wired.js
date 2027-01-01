// Append to the asset page in a temporary directory for a browser integration test.
;(async()=>{
 const result=document.createElement('pre');document.body.prepend(result)
 const keep=setInterval(()=>{},10)
 function check(ok,msg){if(!ok)throw Error(msg)}
 try{
 localStorage.removeItem('jack-v1');let enabled=false,preview=false,savedName=''
 let target=0,transmitted=''
 window.Phone={eqTarget:()=>target,eqStatus:()=>'target '+target,playerMode:m=>{target=m;renderTarget()},playerCurve:text=>transmitted=text,jackEnabled:()=>enabled,saveJack:n=>savedName=n,toggleJack:()=>{enabled=!enabled;refreshJack()},previewJack:()=>preview=true}
 preset(2);wiredStatus(true,true)
 check(window.wiredMode&&$('jack').textContent==='Jack + mic','jack')
 check($('depth').value==='0','profile isolation')
 check($('jackPreview').disabled,'preview off')
 $('jackToggle').click();$('jackPreview').click()
 check(preview&&$('jackToggle').getAttribute('aria-checked')==='true','preview on')
 $('tunings').children[1].click();check(savedName==='More bass','saved preset');$('pan').value=100;adjust();preset(1)
 receive(null,'No Bluetooth')
 check(window.wiredMode&&bands[0].value==='6','Bluetooth refresh')
 async function output(original,hz=100){
  const c=new OfflineAudioContext(2,24000,48000),osc=c.createOscillator()
  osc.frequency.value=hz
  stage=wireAudio(c,osc);bypass=original;mix();osc.start()
  const rendered=await c.startRendering()
  stage=null;wiredGraph=null
  return [0,1].map(i=>Math.max(...rendered.getChannelData(i).slice(12000)))
 }
 $('targets').children[1].click()
 check(target===1&&$('targetInfo').textContent==='target 1','session mode')
 $('targets').children[2].click()
 check(target===2&&transmitted==='6,3,0,-1,0,0,0,0','phone curve')
 $('tunings').children[0].click()
 const flat=await output(false)
 check(transmitted==='0,0,0,0,0,0,0,0','native flat')
 $('tunings').children[1].click()
 const [l,r]=await output(false)
 const delta=20*Math.log10(r/flat[1])
 check(delta>4.5&&delta<7,'100 Hz gain '+delta)
 check(l<.00001&&r>.7&&r<1,'EQ and hard right '+l+' '+r)
 const high=await output(false,4000)
 check(r>high[1]*1.6,"bass response")
 const dry=await output(true)
 check(dry.every(x=>Math.abs(x-.45)<.001),'dry '+dry)
 let paused=false;audio.pause=()=>paused=true
 wiredStatus(false,false)
 check(paused&&!window.wiredMode&&view==='home'&&$('depth').value==='65','unplug')
 wiredStatus(true,false)
 check(bands[0].value==='6'&&$('pan').value==='100'&&$('depth').value==='30','restore')
 widgetMix('0,0,0,0,0,0,0,0,-10,115,65')
 check($('pan').value==='-10'&&$('depth').value==='65'&&savedName==='Flat','widget sync')
 go('home');wiredStatus(true,false);check(view==='home','manual switch')
 result.textContent='PASS 100 Hz gain '+delta.toFixed(2)+' dB, routing, pan, bypass, unplug, persistence'
 }catch(e){result.textContent='FAIL '+e.stack}
 clearInterval(keep)
})()
