// Admin RPM charts: requests per minute (all requests, page views) and p95 response time, one shared crosshair.
(function () {
  var D = window.RPM;
  if (!D || !D.times.length) return;
  var NS = 'http://www.w3.org/2000/svg', C1 = '#257de0', C2 = '#f47230', INK = '#191919', MUTED = '#666666', GRID = '#eeeeee';
  var M = { l: 44, r: 64, t: 10, b: 24 }, n = D.times.length, tip = document.getElementById('rpm-tip');
  var two = function (x) { return (x < 10 ? '0' : '') + x; };
  var kst = function (ms) { var d = new Date(ms + 9 * 3600e3); return d; };
  var fmtT = function (ms, withDay) {
    var d = kst(ms), hm = two(d.getUTCHours()) + ':' + two(d.getUTCMinutes());
    return withDay ? two(d.getUTCMonth() + 1) + '-' + two(d.getUTCDate()) + ' ' + hm : hm;
  };
  var num = function (v) { return v >= 10 ? Math.round(v).toLocaleString('ko-KR') : (Math.round(v * 10) / 10).toString(); };
  var el = function (tag, attrs, parent) {
    var e = document.createElementNS(NS, tag);
    for (var k in attrs) e.setAttribute(k, attrs[k]);
    if (parent) parent.appendChild(e);
    return e;
  };
  // Axis top = 4 round steps (1, 2 or 5 x 10^k each) covering the largest value.
  var nice = function (max) {
    if (max <= 0) return 4;
    var raw = max / 4, p = Math.pow(10, Math.floor(Math.log10(raw))), f = raw / p;
    return (f <= 1 ? 1 : f <= 2 ? 2 : f <= 5 ? 5 : 10) * p * 4;
  };
  var charts = [];

  function chart(id, series, unit) {
    var box = document.getElementById(id), W = box.clientWidth, H = box.clientHeight;
    var svg = el('svg', { viewBox: '0 0 ' + W + ' ' + H }, box);
    var max = nice(Math.max.apply(null, series.map(function (s) { return Math.max.apply(null, s.v); })));
    var x = function (i) { return M.l + (n === 1 ? 0 : i * (W - M.l - M.r) / (n - 1)); };
    var y = function (v) { return H - M.b - v / max * (H - M.t - M.b); };
    for (var g = 0; g <= 4; g++) {
      var gv = max * g / 4;
      el('line', { x1: M.l, x2: W - M.r, y1: y(gv), y2: y(gv), stroke: g ? GRID : '#cccccc', 'stroke-width': 1 }, svg);
      el('text', { x: M.l - 8, y: y(gv) + 4, 'text-anchor': 'end', 'font-size': 11, fill: MUTED }, svg).textContent = num(gv);
    }
    var ticks = 6, withDay = D.hours > 24;
    for (var t = 0; t <= ticks; t++) {
      var i = Math.round(t * (n - 1) / ticks);
      el('text', { x: x(i), y: H - 6, 'text-anchor': t === 0 ? 'start' : t === ticks ? 'end' : 'middle', 'font-size': 11, fill: MUTED },
        svg).textContent = fmtT(D.times[i], withDay);
    }
    var ends = [];
    series.forEach(function (s) {
      var d = s.v.map(function (v, i) { return (i ? 'L' : 'M') + x(i).toFixed(1) + ',' + y(v).toFixed(1); }).join('');
      el('path', { d: d, fill: 'none', stroke: s.c, 'stroke-width': 2, 'stroke-linejoin': 'round', 'stroke-linecap': 'round' }, svg);
      if (s.label) ends.push({ y: y(s.v[n - 1]), s: s });
    });
    // Direct labels at line ends, nudged apart when they would collide.
    ends.sort(function (a, b) { return a.y - b.y; });
    for (var k = 1; k < ends.length; k++) if (ends[k].y - ends[k - 1].y < 14) ends[k].y = ends[k - 1].y + 14;
    ends.forEach(function (e) {
      el('text', { x: W - M.r + 6, y: e.y + 4, 'font-size': 12, fill: INK }, svg).textContent = e.s.label;
    });
    var hair = el('line', { y1: M.t, y2: H - M.b, stroke: '#999999', 'stroke-width': 1, visibility: 'hidden' }, svg);
    var dots = series.map(function (s) {
      return el('circle', { r: 4, fill: s.c, stroke: '#ffffff', 'stroke-width': 2, visibility: 'hidden' }, svg);
    });
    var hit = el('rect', { x: M.l, y: 0, width: W - M.l - M.r, height: H, fill: 'transparent' }, svg);
    var c = {
      show: function (i) {
        hair.setAttribute('x1', x(i)); hair.setAttribute('x2', x(i)); hair.setAttribute('visibility', 'visible');
        dots.forEach(function (dot, j) {
          dot.setAttribute('cx', x(i)); dot.setAttribute('cy', y(series[j].v[i])); dot.setAttribute('visibility', 'visible');
        });
      },
      hide: function () {
        hair.setAttribute('visibility', 'hidden');
        dots.forEach(function (d) { d.setAttribute('visibility', 'hidden'); });
      }
    };
    hit.addEventListener('pointermove', function (ev) {
      var r = svg.getBoundingClientRect(), px = (ev.clientX - r.left) * W / r.width;
      var i = Math.max(0, Math.min(n - 1, Math.round((px - M.l) / (W - M.l - M.r) * (n - 1))));
      charts.forEach(function (ch) { ch.show(i); });
      tooltip(i, ev.clientX, ev.clientY);
    });
    hit.addEventListener('pointerleave', function () { charts.forEach(function (ch) { ch.hide(); }); tip.hidden = true; });
    charts.push(c);
  }

  function tooltip(i, cx, cy) {
    tip.textContent = '';
    var head = document.createElement('b'); head.textContent = fmtT(D.times[i], true); tip.appendChild(head);
    [['전체 요청', C1, num(D.rpm[i]) + '/분'], ['페이지 조회', C2, num(D.page[i]) + '/분'],
     ['p95', '#191919', D.p95[i] + 'ms'], ['5xx', null, D.errors[i] + '건']].forEach(function (r) {
      var line = document.createElement('div');
      if (r[1]) { var sw = document.createElement('i'); sw.style.background = r[1]; line.appendChild(sw); }
      line.appendChild(document.createTextNode(r[0] + ' ' + r[2]));
      tip.appendChild(line);
    });
    tip.hidden = false;
    var w = tip.offsetWidth;
    tip.style.left = (cx + 14 + w > window.innerWidth ? cx - 14 - w : cx + 14) + 'px';
    tip.style.top = (cy + 14) + 'px';
  }

  chart('rpm-chart', [{ v: D.rpm, c: C1, label: '전체' }, { v: D.page, c: C2, label: '페이지' }]);
  chart('rpm-p95', [{ v: D.p95, c: INK }]);

  var rows = document.getElementById('rpm-rows');
  for (var i = n - 1; i >= 0; i--) {
    if (!D.rpm[i] && !D.errors[i]) continue;
    var tr = document.createElement('tr');
    [fmtT(D.times[i], true), num(D.rpm[i]), num(D.page[i]), D.errors[i], D.p95[i]].forEach(function (v) {
      var td = document.createElement('td'); td.textContent = v; tr.appendChild(td);
    });
    rows.appendChild(tr);
  }
  if (!rows.children.length) {
    var tr0 = document.createElement('tr'), td0 = document.createElement('td');
    td0.colSpan = 5; td0.className = 'adm-empty'; td0.textContent = '이 구간에는 요청이 없습니다'; tr0.appendChild(td0); rows.appendChild(tr0);
  }
})();
