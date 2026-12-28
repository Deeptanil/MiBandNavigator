var NAV_URL = 'http://127.0.0.1:47892/nav';
var pollTimer = null;
var lastSeq = -1;

function pollNav() {
  var xhr = new XMLHttpRequest();
  xhr.timeout = 2000;
  xhr.onreadystatechange = function () {
    if (xhr.readyState !== 4) return;
    if (xhr.status === 200) {
      try {
        var data = JSON.parse(xhr.responseText);
        var seq = typeof data.seq === 'number' ? data.seq : -1;
        if (seq !== lastSeq) {
          lastSeq = seq;
          Pebble.sendAppMessage({
            KEY_ACTIVE: data.active ? 1 : 0,
            KEY_ACTION: data.action || 'NAVIGATOR',
            KEY_DIRECTION: data.direction || 'STRAIGHT',
            KEY_ROUNDABOUT_DIR: data.roundaboutDirection || '',
            KEY_EXIT_NUMBER: data.exitNumber || 0,
            KEY_DISTANCE: data.distance || '',
            KEY_ETA: data.next || data.eta || '',
            KEY_ROAD: data.road || '',
            KEY_ALERT: data.alert ? (data.alertCount || 1) : 0
          });
        }
        scheduleNext(data.active ? 1500 : 4000);
        return;
      } catch (e) {}
    }
    scheduleNext(4000);
  };
  xhr.onerror = function () {
    scheduleNext(4000);
  };
  xhr.open('GET', NAV_URL, true);
  xhr.send();
}

function scheduleNext(ms) {
  if (pollTimer) clearTimeout(pollTimer);
  pollTimer = setTimeout(pollNav, ms);
}

Pebble.addEventListener('ready', function () {
  pollNav();
});
