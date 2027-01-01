const reduced=window.matchMedia('(prefers-reduced-motion: reduce)')
function animate(el,frames,duration=350,delay=0){
 if(!reduced.matches&&el?.animate)el.animate(frames,{duration,delay,easing:'cubic-bezier(.2,.82,.26,1)',fill:'backwards'})
}
function enter(){
 const root=view==='lab'?lab:page
 animate(root,[{opacity:.3,transform:'translateY(12px)'},{opacity:1,transform:'none'}],300)
 root.querySelectorAll('.tile,.card').forEach((el,i)=>animate(el,[{opacity:0,transform:'translateY(14px)'},{opacity:1,transform:'none'}],360,Math.min(i,5)*45))
 if(view==='home')dock()
}
function dock(){
 document.querySelectorAll('.hero img').forEach((el,i)=>animate(el,[{opacity:0,transform:'translateX('+(i?50:-50)+'px) scaleX('+(i?1:-1)+') rotate(0deg)'},{opacity:1,transform:getComputedStyle(el).transform}],650))
 document.querySelectorAll('.track i').forEach(el=>animate(el,[{width:'0%'},{width:el.style.width}],720,80))
}
function confirmed(k){
 const selector={mode:'.modes .chosen span',kind:'.seg .on',scene:'.seg:last-child .on',level:'.steps [aria-pressed=true]',eq:'#apply'}[k]
 if(selector)animate(document.querySelector(selector),[{transform:'scale(.78)'},{transform:'scale(1.08)',offset:.6},{transform:'scale(1)'}],390)
}
let orbitFrame=0
function orbit(t){
 orbitFrame=0
 if(document.hidden)return
 const ring=document.querySelector('.hero .orbit')
 if(!ring)return
 const phase=reduced.matches?0:t*.00038
 const x=Math.cos(phase)*50,y=Math.sin(phase)*50
 for(let i=0;i<2;i++){let dot=ring.children[i],sign=i?1:-1;dot.style.left=(50+x*sign)+'%';dot.style.top=(50+y*sign)+'%'}
 if(!reduced.matches)orbitFrame=requestAnimationFrame(orbit)
}
function startOrbit(){cancelAnimationFrame(orbitFrame);orbitFrame=requestAnimationFrame(orbit)}
document.addEventListener('visibilitychange',startOrbit)
reduced.addEventListener('change',startOrbit)
let analyser,bins,pulseFrame=0
function watchAudio(ctx,source){
 analyser=ctx.createAnalyser();analyser.fftSize=512;analyser.smoothingTimeConstant=.8
 bins=new Uint8Array(analyser.frequencyBinCount);source.connect(analyser)
}
function pulse(){
 const art=$('spaceArt')
 if(!analyser||audio.paused||document.hidden||reduced.matches||view!=='lab'){
  art.classList.remove('playing')
  art.querySelectorAll('i').forEach(el=>{el.style.height='';el.style.opacity=''})
  return
 }
 art.classList.add('playing');analyser.getByteFrequencyData(bins)
 art.querySelectorAll('i').forEach((el,i)=>{
  let value=bins[[2,3,5,8,12,19,28,46,75][i]]/255
  el.style.height=(64+value*65)+'px';el.style.opacity=.28+.72*value
 })
 pulseFrame=requestAnimationFrame(pulse)
}
function syncPulse(){cancelAnimationFrame(pulseFrame);pulseFrame=requestAnimationFrame(pulse)}
document.addEventListener('visibilitychange',syncPulse)
reduced.addEventListener('change',syncPulse)
