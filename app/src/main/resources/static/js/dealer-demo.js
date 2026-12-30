// Lab 5 live run: open one dealer owner's home screen with BEFORE or AFTER and show the server-side time.
(function () {
  var status = document.getElementById('dl-status'), app = document.getElementById('dl-app');
  if (!status) return;
  var $ = function (id) { return document.getElementById(id); };
  var won = function (n) { return (n / 10000).toLocaleString('ko-KR', { maximumFractionDigits: 0 }) + '만원'; };
  var md = function (d) { var p = d.split('-'); return +p[1] + '/' + +p[2]; };
  var today = new Date(); today.setHours(0, 0, 0, 0);
  var state = function (j) {
    var s = new Date(j.start + 'T00:00:00'), e = new Date(j.end + 'T00:00:00');
    return e < today ? '완료' : s > today ? '예정' : '시공 중';
  };
  var buttons = document.querySelectorAll('[data-variant]');
  buttons.forEach(function (b) {
    b.addEventListener('click', function () {
      var v = b.dataset.variant, label = v === 'before' ? 'Before' : 'After', dealer = $('dl-dealer').value;
      buttons.forEach(function (x) { x.disabled = true; });
      status.className = 'dl-status run';
      status.textContent = label + ' 실행 중…';
      var t0 = performance.now();
      fetch('/lab/dealer/dashboard?variant=' + v + '&dealer=' + dealer).then(function (r) {
        return r.json().then(function (j) { return { ok: r.ok, j: j }; });
      }).then(function (res) {
        if (!res.ok) { status.className = 'dl-status no'; status.textContent = res.j.message || '실행하지 못했습니다'; return; }
        var d = res.j, h = d.home, ms = d.elapsedMs;
        status.className = 'dl-status ' + (v === 'before' ? 'bad' : 'good');
        status.textContent = label + ' · 숫자 카드 쿼리 ' + (ms >= 1000 ? (ms / 1000).toFixed(2) + '초' : ms.toFixed(0) + 'ms') +
          ' · 화면까지 ' + ((performance.now() - t0) / 1000).toFixed(2) + '초';
        $('dl-name').textContent = h.name + ' 사장님';
        $('dl-today').textContent = h.region + ' · ' + (today.getMonth() + 1) + '월';
        $('dl-jobs').textContent = (h.jobsDone + h.jobsDoing + h.jobsPlanned) + '건';
        $('dl-jobs-sub').textContent = '완료 ' + h.jobsDone + ' · 시공 중 ' + h.jobsDoing + ' · 예정 ' + h.jobsPlanned;
        $('dl-wait').textContent = won(h.toBePaid);
        $('dl-paid').textContent = '이번 달 지급 완료 ' + won(h.paidThisMonth);
        $('dl-crew').textContent = '기술자 ' + h.techs + ' · 조공 ' + h.helpers;
        $('dl-onsite').textContent = '오늘 현장 투입 ' + h.onSiteToday + '명';
        var body = $('dl-rows');
        body.innerHTML = '';
        d.jobs.slice(0, 8).forEach(function (j) {
          var tr = document.createElement('tr');
          [j.site, j.product, md(j.start) + ' ~ ' + md(j.end), state(j), won(j.amount),
           j.amount === 0 ? '–' : j.paid >= j.amount ? '지급 완료' : '지급 예정'].forEach(function (x) {
            var td = document.createElement('td'); td.textContent = x; tr.appendChild(td);
          });
          body.appendChild(tr);
        });
        if (d.jobs.length > 8) {
          var more = document.createElement('tr'), td = document.createElement('td');
          td.colSpan = 6; td.className = 'dl-empty'; td.textContent = '외 ' + (d.jobs.length - 8) + '건';
          more.appendChild(td); body.appendChild(more);
        }
        app.hidden = false;
      }).catch(function () {
        status.className = 'dl-status no'; status.textContent = '연결이 끊겼습니다. 다시 눌러 주세요';
      }).finally(function () { buttons.forEach(function (x) { x.disabled = false; }); });
    });
  });
})();
