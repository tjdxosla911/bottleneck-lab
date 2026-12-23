// Lab 5 live run: ask the server to execute BEFORE or AFTER and show the server-side time and the first rows.
(function () {
  var status = document.getElementById('dl-status'), body = document.getElementById('dl-rows');
  if (!status) return;
  var won = function (n) { return Math.round(n / 10000).toLocaleString('ko-KR') + '만원'; };
  var buttons = document.querySelectorAll('[data-variant]');
  buttons.forEach(function (b) {
    b.addEventListener('click', function () {
      var v = b.dataset.variant, label = v === 'before' ? 'Before' : 'After';
      buttons.forEach(function (x) { x.disabled = true; });
      status.className = 'dl-status run';
      status.textContent = label + ' 실행 중…';
      var t0 = performance.now();
      fetch('/lab/dealer/dashboard?variant=' + v).then(function (r) {
        return r.json().then(function (j) { return { ok: r.ok, j: j }; });
      }).then(function (res) {
        if (!res.ok) { status.className = 'dl-status no'; status.textContent = res.j.message || '실행하지 못했습니다'; return; }
        var d = res.j, ms = d.elapsedMs;
        status.className = 'dl-status ' + (v === 'before' ? 'bad' : 'good');
        status.textContent = label + ' · DB ' + (ms >= 1000 ? (ms / 1000).toFixed(2) + '초' : ms.toFixed(0) + 'ms') +
          ' · 대리점 ' + d.rows.length + '곳 · 화면까지 ' + ((performance.now() - t0) / 1000).toFixed(2) + '초';
        body.innerHTML = '';
        d.rows.slice(0, 10).forEach(function (r) {
          var tr = document.createElement('tr');
          [r.name, r.region, won(r.paidAmount) + ' (' + r.paidCount + '건)', won(r.waitAmount), r.techs + '명', r.helpers + '명',
           r.onSiteToday + '명', r.jobsThisMonth + '건'].forEach(function (x) {
            var td = document.createElement('td'); td.textContent = x; tr.appendChild(td);
          });
          body.appendChild(tr);
        });
      }).catch(function () {
        status.className = 'dl-status no'; status.textContent = '연결이 끊겼습니다. 다시 눌러 주세요';
      }).finally(function () { buttons.forEach(function (x) { x.disabled = false; }); });
    });
  });
})();
