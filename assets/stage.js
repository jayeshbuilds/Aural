// Difference signal drives four virtual reflections. Keep the dry centre intact.
function createStage(ctx,source,destination=ctx.destination){
 const stereo=ctx.createGain(),split=ctx.createChannelSplitter(2),merge=ctx.createChannelMerger(2)
 stereo.channelCount=2;stereo.channelCountMode='explicit'
 source.connect(stereo).connect(split)
 const widthGains=[],side=ctx.createGain(),room=ctx.createGain()
 for(let i=0;i<2;i++){
  let diff=ctx.createGain();diff.gain.value=i?-.5:.5;split.connect(diff,i);diff.connect(side)
  split.connect(merge,i,i)
 }
 // The unmodified stereo path carries bass and centre. Add differential width only above the bass.
 const band=ctx.createIIRFilter([1,-1],[1,-Math.exp(-2*Math.PI*190/ctx.sampleRate)])
 side.connect(band)
 for(let i=0;i<2;i++){
  const amount=ctx.createGain();amount.gain.value=0
  band.connect(amount).connect(merge,0,i);widthGains.push(amount)
 }
 let high=ctx.createBiquadFilter(),low=ctx.createBiquadFilter()
 high.type='highpass';high.frequency.value=380;high.Q.value=.6
 low.type='lowpass';low.frequency.value=6900;low.Q.value=.6
 side.connect(high).connect(low)
 let binaural=true
 for(const [x,y,z,ms,amount] of [[-1,.12,.65,5,.31],[1,.12,.65,6.5,-.31],[-.63,.85,-.45,10,.15],[.63,.85,-.45,12.5,-.15]]){
  let delay=ctx.createDelay(.08),gain=ctx.createGain(),p=ctx.createPanner()
  delay.delayTime.value=ms/1000;gain.gain.value=amount
  try{p.panningModel='HRTF'}catch(e){binaural=false}
  p.rolloffFactor=0;p.setPosition(x,y,z)
  low.connect(delay).connect(gain).connect(p).connect(room)
 }
 room.gain.value=0
 let out=ctx.createGain();out.gain.value=.45
 merge.connect(out);room.connect(out);out.connect(destination)
 let first=true
 function apply(w,depth,bypass){
  if(bypass){w=1;depth=0}
  function set(n,v){if(first)n.gain.value=v;else n.gain.setTargetAtTime(v,ctx.currentTime,.015)}
  set(widthGains[0],w-1);set(widthGains[1],1-w)
  set(room,depth*.38);first=false
 }
 return {apply,binaural}
}
