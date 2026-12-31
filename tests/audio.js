const fs=require('fs'),assert=require('assert'),vm=require('vm')
let ui={},noop=()=>{},element=()=>({children:[{classList:{toggle:noop}},{classList:{toggle:noop}},{classList:{toggle:noop}}],querySelectorAll:()=>[],append:noop,getContext:()=>({beginPath:noop,arc:noop,fill:noop}),value:100})
let box={window:{},localStorage:{getItem:()=>null},document:{getElementById:id=>ui[id]||(ui[id]=element()),createElement:element},Phone:{send:noop},setTimeout:noop,clearTimeout:noop,assert}
vm.createContext(box)
vm.runInContext(fs.readFileSync('assets/app.js','utf8')+`
render=()=>{}
let sample=Array(79).fill(0)
sample.fill(255,34,42)
receive(sample,'')
assert(!validEQ())
sample.fill(120,34,42)
assert(validEQ())
send('mode',2)
receive(sample,'',0)
assert(waiting)
sample[64]=2
receive(sample,'',1)
assert(!waiting)
assert($('toast').textContent==='Confirmed by earbuds')
preset(2);assert(+$('width').value===115&&+$('depth').value===65)
bypass=true;mix();assert($('percent').textContent==='100%'&&$('amount').textContent==='0%')
`,box)
console.log('EQ data, reply correlation, Cinema preset and bypass controls passed')
