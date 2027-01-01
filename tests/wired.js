// Append to the asset page in a temporary directory for a browser integration test.
;(async()=>{
 const result=document.createElement('pre');document.body.prepend(result)
 const keep=setInterval(()=>{},10)
 function check(ok,msg){if(!ok)throw Error(msg)}
 try{
 localStorage.removeItem('jack-v1');let enabled=false,preview=false,savedName=''
 window.Phone={jackEnabled:()=>enabled,saveJack:n=>savedName=n,toggleJack:()=>{enabled=!enabled;refreshJack()},previewJack:()=>preview=true}
 preset(2);wiredStatus(true,true)
 check(window.wiredMode&&$('jack').textContent==='Jack + mic','jack')
 check($('depth').value==='0','profile isolation')
 check($('jackPreview').disabled,'preview off')
 $('jackToggle').click();$('jackPreview').click()
 check(preview&&$('jackToggle').getAttribute('aria-checked')==='true','preview on')
 $('tunings').children[1].click();check(savedName==='More bass','saved preset');$('pan').value=100;adjust();preset(1)
 receive(null,'No Bluetooth')
 check(window.wiredMode&&bands[0].value==='4','Bluetooth refresh')
 async function output(original,hz=100){
  const c=new OfflineAudioContext(2,24000,48000),osc=c.createOscillator()
  osc.frequency.value=hz
  stage=wireAudio(c,osc);bypass=original;mix();osc.start()
  const rendered=await c.startRendering()
  stage=null;wiredGraph=null
  return [0,1].map(i=>Math.max(...rendered.getChannelData(i).slice(12000)))
 }
 const [l,r]=await output(false)
 check(l<.00001&&r>.27&&r<.33,'EQ and hard right '+l+' '+r)
 const high=await output(false,4000)
 check(r>high[1]*1.18,"bass response")
 const dry=await output(true)
 check(dry.every(x=>Math.abs(x-.45)<.001),'dry '+dry)
 let paused=false;audio.pause=()=>paused=true
 wiredStatus(false,false)
 check(paused&&!window.wiredMode&&view==='home'&&$('depth').value==='65','unplug')
 wiredStatus(true,false)
 check(bands[0].value==='4'&&$('pan').value==='100'&&$('depth').value==='30','restore')
 go('home');wiredStatus(true,false);check(view==='home','manual switch')
 result.textContent='PASS wired routing, EQ, pan, bypass, unplug, persistence'
 }catch(e){result.textContent='FAIL '+e.stack}
 clearInterval(keep)
})()
