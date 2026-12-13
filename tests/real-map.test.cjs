const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const code=fs.readFileSync(new URL('../src/main/resources/static/real-map.js', 'file://'+__filename),'utf8');

function harness() {
  const fields=new Map(), scripts=[], drawn=[], calls=[];
  function get(name) {
    if (fields.has(name)) return fields.get(name);
    const e={name,handlers:{},value:'',options:[],attrs:{},classList:{toggle(){}},
      add(option){this.options.push(option);},
      addEventListener(type,fn){this.handlers[type]=fn;},
      setAttribute(k,v){this.attrs[k]=v;},
      removeAttribute(k){delete this.attrs[k];if(k==='href')this.href=undefined;}};
    fields.set(name,e);
    return e;
  }
  const root={URLSearchParams,Option:class {constructor(label,value){this.label=label;this.value=value;}},
    document:{getElementById:get,createElement:()=>({}),head:{append(script){scripts.push(script);}}},
    window:{setTimeout,clearTimeout}, google:{maps:{
      importLibrary:async name=>name==='maps'?{Map:class {fitBounds(){}}}:{Route:{
        async computeRoutes(args) {calls.push(args);return {routes:[{
          path:[{lat:30,lng:78},{lat:30.1,lng:78.1}],distanceMeters:7100,durationMillis:900000,
          createPolylines:()=>[{setMap(m){drawn.push(m);},setOptions(){}}]
        }]};}
      }}, LatLngBounds:class {extend(){}}
    }}};
  vm.runInNewContext(code,root);
  return {get, scripts, root, drawn, calls};
}
test('five landmarks and directions link work without loading Google’s API',()=>{
  const {get,scripts}=harness();
  assert.equal(get('real-from').options.length,5);
  const url=new URL(get('real-external').href);
  assert.equal(url.origin,'https://www.google.com');
  assert.match(url.searchParams.get('origin'),/Clock Tower.*Dehradun/);
  assert.match(url.searchParams.get('destination'),/Forest Research Institute/);
  assert.equal(get('real-route-submit').disabled,true);
  assert.equal(scripts.length,0);
  get('real-to').value='clock';
  get('real-to').handlers.change();
  assert.equal(get('real-external').attrs['aria-disabled'],'true');
});
test('validates the key, then requests basic directions and displays metrics with a stub provider',async()=>{
  const {get,scripts,root,drawn,calls}=harness();
  const event={preventDefault(){}};
  get('maps-key').value='not a key';
  await get('maps-key-form').handlers.submit(event);
  assert.equal(scripts.length,0);
  get('maps-key').value='AIza'+'A'.repeat(35);
  const loaded=get('maps-key-form').handlers.submit(event);
  assert.equal(get('maps-key').value,'');
  assert.equal(new URL(scripts[0].src).origin,'https://maps.googleapis.com');
  root.window.tourRouteGoogleReady();
  await loaded;
  await get('real-route-form').handlers.submit(event);
  assert.equal(calls[0].routingPreference,'TRAFFIC_UNAWARE');
  assert.equal(get('real-distance').textContent,'7.1 km');
  assert.equal(get('real-duration').textContent,'15 min');
  assert.equal(drawn.length,1);
});
