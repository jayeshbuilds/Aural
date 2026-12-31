// Difference signal drives four virtual reflections. Keep the dry centre intact.
function createStage(ctx,source){
 const stereo=ctx.createGain(),split=ctx.createChannelSplitter(2),merge=ctx.createChannelMerger(2)
 stereo.channelCount=2;stereo.channelCountMode='explicit'
 source.connect(stereo).connect(split)
 const direct=[],cross=[],side=ctx.createGain(),room=ctx.createGain()
 for(let i=0;i<2;i++){
  let diff=ctx.createGain();diff.gain.value=i?-.5:.5;split.connect(diff,i);diff.connect(side)
  for(let j=0;j<2;j++){
   let g=ctx.createGain();g.gain.value=0;split.connect(g,i);g.connect(merge,0,j)
   ;(i===j?direct:cross).push(g)
  }
 }
 let high=ctx.createBiquadFilter(),low=ctx.createBiquadFilter()
 high.type='highpass';high.frequency.value=220;high.Q.value=.6
 low.type='lowpass';low.frequency.value=8500;low.Q.value=.6
 side.connect(high).connect(low)
 let binaural=true
 for(const [x,y,z,ms,amount] of [[-1,.12,.65,11,.32],[1,.12,.65,14,-.32],[-.63,.85,-.45,23,.18],[.63,.85,-.45,29,-.18]]){
  let delay=ctx.createDelay(.08),gain=ctx.createGain(),p=ctx.createPanner()
  delay.delayTime.value=ms/1000;gain.gain.value=amount
  try{p.panningModel='HRTF'}catch(e){binaural=false}
  p.rolloffFactor=0;p.setPosition(x,y,z)
  low.connect(delay).connect(gain).connect(p).connect(room)
 }
 room.gain.value=0
 let out=ctx.createGain();out.gain.value=.45
 merge.connect(out);room.connect(out);out.connect(ctx.destination)
 let first=true
 function apply(w,depth,bypass){
  if(bypass){w=1;depth=0}
  function set(n,v){if(first)n.gain.value=v;else n.gain.setTargetAtTime(v,ctx.currentTime,.015)}
  direct.forEach(n=>set(n,(1+w)/2));cross.forEach(n=>set(n,(1-w)/2))
  set(room,depth*.54);first=false
 }
 return {apply,binaural}
}
