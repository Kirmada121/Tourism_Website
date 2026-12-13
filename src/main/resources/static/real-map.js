'use strict';
(() => {
  const landmarks = new Map([
    ['clock', ['Clock Tower', 'Clock Tower, Paltan Bazaar, Dehradun, Uttarakhand, India']],
    ['fri', ['Forest Research Institute', 'Forest Research Institute, Dehradun, Uttarakhand, India']],
    ['cave', ['Robber’s Cave', 'Robbers Cave, Guchhupani, Dehradun, Uttarakhand, India']],
    ['sahastradhara', ['Sahastradhara', 'Sahastradhara, Dehradun, Uttarakhand, India']],
    ['tapkeshwar', ['Tapkeshwar Temple', 'Tapkeshwar Mahadev Temple, Dehradun, Uttarakhand, India']]
  ]);
  const id = name => document.getElementById(name);
  const from = id('real-from'), to = id('real-to'), link = id('real-external');
  const canvas = id('real-map-canvas'), keyPanel = id('real-key-panel');
  const keyInput = id('maps-key'), keyButton = id('maps-key-submit'), routeButton = id('real-route-submit');
  let map, Route, lines = [], loadingRoute = false, rejected = false, loadAttempted = false;
  const keyHelp = 'Check that you entered a Google Maps Demo Key and that Google Maps is available. Refresh this page before trying a different key.';
  const providerStatus = (message, error = false) => setStatus('real-provider-status', message, error);
  const routeStatus = (message, error = false) => setStatus('real-route-status', message, error);

  function setStatus(name, message, error) {
    const target = id(name);
    target.textContent = message;
    target.classList.toggle('error', error);
  }
  function clearRoute() {
    for (const polyline of lines) polyline.setMap(null);
    lines = [];
    id('real-stats').hidden = true;
  }
  function updateSelection() {
    const valid = from.value !== to.value;
    routeButton.disabled = !map || !Route || !valid || loadingRoute || rejected;
    if (!valid) {
      link.removeAttribute('href');
      link.setAttribute('aria-disabled', 'true');
      routeStatus('Choose two different landmarks.', true);
      return;
    }
    const params = new URLSearchParams({
      api: '1', origin: landmarks.get(from.value)[1],
      destination: landmarks.get(to.value)[1], travelmode: 'driving'
    });
    link.href = 'https://www.google.com/maps/dir/?' + params;
    link.removeAttribute('aria-disabled');
  }
  for (const [value, [label]] of landmarks) {
    from.add(new Option(label, value));
    to.add(new Option(label, value));
  }
  from.value = 'clock';
  to.value = 'fri';
  for (const select of [from, to]) select.addEventListener('change', () => {
    clearRoute();
    routeStatus('');
    updateSelection();
  });
  updateSelection();

  function loadProvider(key) {
    return new Promise((resolve, reject) => {
      const script = document.createElement('script');
      const timeout = window.setTimeout(() => finish(new Error('Map loading timed out.')), 16000);
      const params = new URLSearchParams({key, loading:'async', callback:'tourRouteGoogleReady', v:'weekly'});
      function finish(error) {
        window.clearTimeout(timeout);
        delete window.tourRouteGoogleReady;
        if (error) reject(error); else resolve();
      }
      window.tourRouteGoogleReady = () => finish();
      window.gm_authFailure = () => {
        rejected = true;
        clearRoute();
        canvas.hidden = true;
        keyPanel.hidden = false;
        providerStatus('Google rejected this key. ' + keyHelp, true);
        updateSelection();
        finish(new Error('Authentication failed.'));
      };
      script.async = true;
      script.onerror = () => finish(new Error('Map script did not load.'));
      script.src = 'https://maps.googleapis.com/maps/api/js?' + params;
      document.head.append(script);
    });
  }
  id('maps-key-form').addEventListener('submit', async event => {
    event.preventDefault();
    if (loadAttempted) return;
    const key = keyInput.value.trim();
    if (!/^AIza[A-Za-z0-9_-]{30,50}$/.test(key)) {
      providerStatus('Paste the Maps Demo Key from Google Cloud, not the page URL.', true);
      return;
    }
    loadAttempted = true;
    keyInput.value = '';
    keyButton.disabled = true;
    providerStatus('Loading Google Maps…');
    try {
      await loadProvider(key);
      const [{Map: GoogleMap}, {Route: GoogleRoute}] = await Promise.all([
        google.maps.importLibrary('maps'), google.maps.importLibrary('routes')
      ]);
      if (rejected) return;
      canvas.hidden = false;
      map = new GoogleMap(canvas, {center:{lat:30.3165,lng:78.0322},zoom:12,streetViewControl:false,mapTypeControl:false});
      Route = GoogleRoute;
      keyPanel.hidden = true;
      providerStatus('Map ready. Choose a pair and show a route.');
    } catch {
      if (!rejected) providerStatus('Could not load the map. ' + keyHelp, true);
    } finally {
      updateSelection();
    }
  });

  id('real-route-form').addEventListener('submit', async event => {
    event.preventDefault();
    if (routeButton.disabled) return;
    loadingRoute = true;
    from.disabled = to.disabled = true;
    updateSelection();
    clearRoute();
    routeStatus('Calculating a driving route…');
    try {
      const result = await Route.computeRoutes({
        origin:landmarks.get(from.value)[1],
        destination:landmarks.get(to.value)[1],
        travelMode:'DRIVING',
        routingPreference:'TRAFFIC_UNAWARE',
        fields:['path','distanceMeters','durationMillis']
      });
      const route = result.routes?.[0];
      if (!route?.path?.length) throw new Error('No route');
      if (rejected) return;
      lines = route.createPolylines();
      const bounds = new google.maps.LatLngBounds();
      for (const point of route.path) bounds.extend(point);
      for (const line of lines) {
        line.setOptions({strokeColor:'#2274e2',strokeOpacity:1,strokeWeight:5});
        line.setMap(map);
      }
      map.fitBounds(bounds, 46);
      id('real-distance').textContent = Number.isFinite(route.distanceMeters) ? (route.distanceMeters/1000).toFixed(1)+' km' : 'Not available';
      if (Number.isFinite(route.durationMillis)) {
        const min = Math.max(1, Math.round(route.durationMillis/60000));
        id('real-duration').textContent = min < 60 ? min+' min' : Math.floor(min/60)+' hr '+min%60+' min';
      } else id('real-duration').textContent = 'Not available';
      id('real-stats').hidden = false;
      routeStatus('Route drawn. Driving time is an estimate without live traffic.');
    } catch {
      if (!rejected) routeStatus('No route could be loaded. Check the daily Demo Key limit, try a different pair, or open directions in Google Maps.', true);
    } finally {
      loadingRoute = false;
      from.disabled = to.disabled = false;
      updateSelection();
    }
  });
})();
