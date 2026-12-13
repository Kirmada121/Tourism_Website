'use strict';
const $ = id => document.getElementById(id);
const state = {locations: [], roads: [], routes: [], active: 0, busy: false};
const levels = ['', 'Clear', 'Moderate', 'Heavy'];
const schematic = {Gateway:[86,181], Museum:[215,120], Beach:[178,280], Fort:[304,217], Park:[425,240], Temple:[301,64], Market:[420,62], Hotel:[507,124], Airport:[561,218], Stadium:[552,300]};
const svgNS = 'http://www.w3.org/2000/svg';

function element(name, text, css) {
  const e = document.createElement(name);
  if (text !== undefined) e.textContent = text;
  if (css) e.className = css;
  return e;
}
function svg(name, attributes, text) {
  const e = document.createElementNS(svgNS,name);
  for (const [key,value] of Object.entries(attributes)) e.setAttribute(key,String(value));
  if (text !== undefined) e.textContent = text;
  return e;
}
function status(id, message, error=false) {
  const e = $(id);
  e.textContent = message;
  e.classList.toggle('error', error);
  if (id === 'global-status') e.hidden = !message;
}
async function api(path, method='GET', data) {
  const options = {method};
  if (data !== undefined) {options.headers = {'Content-Type':'application/json'};options.body = JSON.stringify(data);}
  let res;
  try {res = await fetch('/api/' + path, options);}
  catch {throw new Error('Could not reach the app server. Check that it’s running and try again.');}
  const body = await res.json().catch(() => null);
  if (!res.ok) throw new Error(body?.message || 'The request couldn’t be completed. Try again.');
  if (body === null) throw new Error('The server returned an unexpected response.');
  return body;
}
function badge(level) { return element('span',levels[level] || 'Unknown','badge level-'+level); }
function roadLabel(road) {
  const names = new Map(state.locations.map(l => [l.id,l.name]));
  return (names.get(road.sourceId) || 'Location '+road.sourceId)+' → '+(names.get(road.destinationId) || 'Location '+road.destinationId);
}
function renderMap() {
  const map = $('network'), nodes = new Map(), namesToId = new Map();
  map.replaceChildren();
  if (!state.locations.length) {
    map.append(svg('text',{x:320,y:176,'text-anchor':'middle',class:'map-label'},'Road network unavailable'));
    return;
  }
  const allKnown = state.locations.every(l => schematic[l.name]);
  state.locations.forEach((l,i) => {
    const a = (i/state.locations.length)*Math.PI*2 - Math.PI/2;
    nodes.set(l.id,allKnown ? schematic[l.name] : [320+226*Math.cos(a),175+117*Math.sin(a)]);
    namesToId.set(l.name,l.id);
  });
  const path = (state.routes[state.active]?.path || []).map(name=>namesToId.get(name));
  const edges = new Map();
  for (const r of state.roads) {
    const key = [r.sourceId,r.destinationId].sort((a,b)=>a-b).join(':');
    if (!edges.has(key) || edges.get(key).trafficLevel < r.trafficLevel) edges.set(key,r);
  }
  function draw(a,b,css) {
    if (!nodes.has(a)||!nodes.has(b)) return;
    const [x1,y1]=nodes.get(a), [x2,y2]=nodes.get(b);
    map.append(svg('line',{x1,y1,x2,y2,class:'map-road '+css}));
  }
  for (const r of edges.values()) draw(r.sourceId,r.destinationId,r.trafficLevel===3?'heavy':'');
  for(let i=1;i<path.length;i++) draw(path[i-1],path[i],'selected');
  for (const l of state.locations) {
    const [cx,cy]=nodes.get(l.id);
    map.append(svg('circle',{cx,cy,r:path.includes(l.id)?8:6,class:'map-node '+(path.includes(l.id)?'selected':'')}));
    map.append(svg('text',{x:cx,y:cy-14,'text-anchor':'middle',class:'map-label'},l.name));
  }
  map.setAttribute('aria-label', path.length ? 'Route through ' + state.routes[state.active].path.join(', ') : 'Schematic of the sample city road network');
}
function renderRoads() {
  const select = $('road-select'), prior=select.value;
  select.replaceChildren(new Option('Choose a road',''));
  const rows = $('road-rows');
  rows.replaceChildren();
  for (const r of state.roads) {
    const name = roadLabel(r);
    select.add(new Option(name,r.id));
    const row = element('tr'), label = element('th',name), traffic=element('td');
    label.scope='row';
    traffic.append(badge(r.trafficLevel));
    row.append(label,element('td',r.distance+' km'),traffic,element('td',String(r.distance*r.trafficLevel)));
    rows.append(row);
  }
  select.value=prior;
  if (!state.roads.length) placeholder(rows,4,'No roads are available.');
}
function placeholder(tbody, columns, message) {
  const td = element('td',message), tr=element('tr');
  td.colSpan=columns;tr.append(td);tbody.replaceChildren(tr);
}
function renderRoutes() {
  const list = $('route-results');list.replaceChildren();
  state.routes.forEach((route, index) => {
    const article = element('article',undefined,'panel result');
    const mode = route.vehicleType==='EMERGENCY'?'Distance only':'Traffic-aware route';
    const stats = element('div',undefined,'stats');
    stats.append(element('span',route.distanceKm+' km','stat'),element('span','Cost '+route.totalCost,'stat'),element('span',(route.path.length-1)+' road segments','stat'));
    const steps=element('ol',undefined,'steps');
    for(const stop of route.path) steps.append(element('li',stop));
    article.append(element('h3',mode),stats,steps);
    if (state.routes.length>1) {
      const show=element('button',index===state.active?'On schematic':'Show on schematic','secondary');
      show.type='button';show.setAttribute('aria-pressed', String(index===state.active));show.style.marginTop='12px';
      show.addEventListener('click',()=>{state.active=index;renderRoutes();renderMap();$('route-results').querySelectorAll('button')[index]?.focus();});
      article.append(show);
    }
    list.append(article);
  });
}
function routeButtons() {
  const disabled = state.busy || state.locations.length < 2;
  $('route-submit').disabled=disabled;$('compare').disabled=disabled;
}
async function route(compare) {
  if (state.busy || !$('route-form').reportValidity()) return;
  const source=$('source').value,destination=$('destination').value;
  if(source===destination) {status('route-status','Choose two different landmarks.',true);return;}
  state.routes=[];renderRoutes();renderMap();
  state.busy=true;routeButtons();
  status('route-status',compare?'Comparing routes…':'Finding a route…');
  try {
    const options=compare?['NORMAL','EMERGENCY']:[$('mode').value];
    state.routes=await Promise.all(options.map(vehicleType=>api('route','POST',{source,destination,vehicleType})));
    state.active=0;renderRoutes();renderMap();
    status('route-status',compare?'Route comparison ready.':'Route found.');
  } catch(error){ status('route-status',error.message,true); }
  finally {state.busy=false;routeButtons();}
}
async function refreshSignals() {
  const rows=$('signal-rows'), button=$('refresh-signals');
  button.disabled=true;status('signals-status','Calculating allocations…');
  try {
    const entries=await api('signals');rows.replaceChildren();
    for(const item of entries) {
      const row=element('tr'), header=element('th',item.roadLabel), traffic=element('td');
      header.scope='row';traffic.append(badge(item.trafficLevel));
      row.append(header,traffic,element('td',item.greenTimeSeconds+' sec'));rows.append(row);
    }
    if(!entries.length) placeholder(rows,3,'No roads are available.');
    status('signals-status',entries.length ? 'Allocated '+entries.reduce((a,b)=>a+b.greenTimeSeconds,0)+' seconds across '+entries.length+' directed roads.':'');
  } catch(error){placeholder(rows,3,'Allocations unavailable.');status('signals-status',error.message,true);}
  finally {button.disabled=false;}
}
async function refreshRoads() {state.roads=(await api('roads')).sort((a,b)=>a.id-b.id);renderRoads();renderMap();}
function invalidateRoute() {
  if (!state.routes.length) return;
  state.routes=[];renderRoutes();renderMap();
  status('route-status','Traffic changed. Calculate the route again for current conditions.');
}
async function changeTraffic(simulate) {
  const control=simulate?$('simulate'):$('traffic-form').querySelector('button');
  if(control.disabled || (!simulate && !$('traffic-form').reportValidity()))return;
  control.disabled=true;status('traffic-status',simulate?'Simulating…':'Saving change…');
  try {
    const result=simulate?await api('simulate','POST'):await api('traffic','PUT',{roadId:Number($('road-select').value),trafficLevel:Number($('level').value)});
    invalidateRoute();
    await refreshRoads();
    status('traffic-status',simulate ? 'Updated '+result.updates.length+' roads. '+result.updates.join('; ') : result.message);
  } catch(error){status('traffic-status',error.message,true);}
  finally{control.disabled=false;}
}
function navigate() {
  const key=['planner','roads','signals','real-map'].includes(location.hash.slice(1))?location.hash.slice(1):'planner';
  document.querySelectorAll('.view').forEach(s=>s.hidden=s.id!==key);
  document.querySelectorAll('[data-nav]').forEach(a=>{if(a.dataset.nav===key)a.setAttribute('aria-current','page');else a.removeAttribute('aria-current');});
  if(key==='signals')refreshSignals();
}
$('route-form').addEventListener('submit',event=>{event.preventDefault();route(false);});
$('compare').addEventListener('click',()=>route(true));
$('swap').addEventListener('click',()=>{const a=$('source'),b=$('destination');[a.value,b.value]=[b.value,a.value];});
$('traffic-form').addEventListener('submit',event=>{event.preventDefault();changeTraffic(false);});
$('simulate').addEventListener('click',()=>changeTraffic(true));
$('refresh-signals').addEventListener('click',refreshSignals);
window.addEventListener('hashchange',navigate);
navigate();
(async()=>{
  try {
    state.locations=await api('locations');
    for(const id of ['source','destination']){
      const select=$(id);select.replaceChildren(new Option('Choose a landmark',''));
      for(const location of state.locations)select.add(new Option(location.name,location.name));
    }
    if(state.locations.some(l=>l.name==='Gateway'))$('source').value='Gateway';
    if(state.locations.some(l=>l.name==='Hotel'))$('destination').value='Hotel';
    await refreshRoads();
    if(!state.locations.length)status('global-status','No landmarks were found. Load the sample database and refresh.');
  } catch(error){status('global-status',error.message,true);placeholder($('road-rows'),4,'Road data unavailable.');renderMap();}
  finally{routeButtons();}
})();
