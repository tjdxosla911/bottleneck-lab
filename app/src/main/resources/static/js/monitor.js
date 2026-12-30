// Task-manager style monitor. Two modes, one renderer:
//  - replay: a recorded k6 run (1-second series) is played back, sped up
//  - live:   samples stream in from a real run against the demo server (Server-Sent Events)
// Drawing runs on requestAnimationFrame at the display's refresh rate. Between samples the head of
// each line is interpolated, lines are drawn as curves, and the y-scale eases, so nothing jumps.
(function () {
  const COLORS = { before: '#ff2d55', after: '#39ff14', grid: '#0f2a1a', limit: '#ffd60a' };
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const LIVE_DELAY = 0.45; // seconds the live view trails the newest sample, so it can interpolate

  function fmt(v, unit) {
    if (v == null || Number.isNaN(v)) return '–';
    if (unit === 'ms') return v >= 1000 ? (v / 1000).toFixed(1) + '초' : Math.round(v) + 'ms';
    return Math.round(v).toLocaleString() + unit;
  }

  // value of a track at time t, linearly interpolated between samples
  function valueAt(pts, t) {
    if (!pts.length || t < pts[0].t) return null;
    let lo = 0, hi = pts.length - 1;
    if (t >= pts[hi].t) return pts[hi].v;
    while (hi - lo > 1) { const mid = (lo + hi) >> 1; if (pts[mid].t <= t) lo = mid; else hi = mid; }
    const a = pts[lo], b = pts[hi];
    return a.v + (b.v - a.v) * ((t - a.t) / (b.t - a.t));
  }

  // recorded 1-second series -> tracks of {t, v}; empty seconds carry the last value
  function tracksFromSeries(series) {
    const tracks = {};
    for (const [key, arr] of Object.entries(series)) {
      if (key === 't') continue;
      let last = 0;
      tracks[key] = arr.map((v, i) => ({ t: i, v: v == null ? last : (last = v) }));
    }
    tracks._end = series.t.length - 1;
    return tracks;
  }

  class Panel {
    constructor(cfg, host) {
      this.cfg = cfg;
      this.el = document.createElement('div');
      this.el.className = 'mon-panel';
      this.el.innerHTML = '<div class="mon-head"><span></span><b>대기</b></div><canvas></canvas>';
      this.el.querySelector('span').textContent = cfg.title;
      this.value = this.el.querySelector('b');
      this.canvas = this.el.querySelector('canvas');
      host.appendChild(this.el);
      this.shownMax = cfg.minMax || 1;
    }

    draw(pts, view, color, fixedMax) {
      const c = this.canvas, dpr = window.devicePixelRatio || 1;
      const w = c.clientWidth, h = c.clientHeight;
      if (!w || !h) return;
      if (c.width !== Math.round(w * dpr) || c.height !== Math.round(h * dpr)) {
        c.width = Math.round(w * dpr); c.height = Math.round(h * dpr);
      }
      const g = c.getContext('2d');
      g.setTransform(dpr, 0, 0, dpr, 0, 0);
      g.fillStyle = '#05080a'; g.fillRect(0, 0, w, h);

      // grid scrolls with time in live mode, like a task manager
      g.strokeStyle = COLORS.grid; g.lineWidth = 1;
      for (let i = 1; i < 4; i++) { const y = Math.round(h * i / 4) + .5; g.beginPath(); g.moveTo(0, y); g.lineTo(w, y); g.stroke(); }
      const span = view.t1 - view.t0, step = span / 12;
      const off = view.scroll ? (view.t0 % step) / span * w : 0;
      for (let i = 0; i <= 12; i++) { const x = Math.round(i * w / 12 - off) + .5; if (x < 0) continue; g.beginPath(); g.moveTo(x, 0); g.lineTo(x, h); g.stroke(); }

      // y-scale: fixed for replays (both runs on the same scale), eased for live
      let target = fixedMax;
      if (target == null) {
        target = this.cfg.minMax || 1;
        for (const p of pts) if (p.t >= view.t0 - 1 && p.v > target) target = p.v;
        if (this.cfg.limit) target = Math.max(target, this.cfg.limit);
        target *= 1.15;
        this.shownMax += (target - this.shownMax) * 0.12;
        target = this.shownMax;
      }
      const max = target || 1;
      const X = t => ((t - view.t0) / span) * w;
      const Y = v => h - (v / max) * (h - 10) - 5;

      if (this.cfg.limit) {
        const y = Y(this.cfg.limit);
        g.setLineDash([6, 5]); g.strokeStyle = COLORS.limit; g.beginPath(); g.moveTo(0, y); g.lineTo(w, y); g.stroke(); g.setLineDash([]);
        g.fillStyle = COLORS.limit; g.font = '12px system-ui, sans-serif'; g.textAlign = 'right';
        g.fillText(this.cfg.limitLabel || '', w - 6, y - 6); g.textAlign = 'left';
      }
      if (!pts || !pts.length || view.head < pts[0].t) { return null; }

      // visible samples up to the head, plus an interpolated point exactly at the head
      const xy = [];
      for (const p of pts) {
        if (p.t > view.head) break;
        if (p.t >= view.t0 - 1) xy.push([X(p.t), Y(p.v)]);
      }
      const headV = valueAt(pts, view.head);
      xy.push([X(view.head), Y(headV)]);
      if (xy.length < 2) return headV;

      const curve = () => {
        g.beginPath(); g.moveTo(xy[0][0], xy[0][1]);
        for (let i = 1; i < xy.length - 1; i++) {
          const mx = (xy[i][0] + xy[i + 1][0]) / 2, my = (xy[i][1] + xy[i + 1][1]) / 2;
          g.quadraticCurveTo(xy[i][0], xy[i][1], mx, my);
        }
        g.lineTo(xy[xy.length - 1][0], xy[xy.length - 1][1]);
      };
      // area
      curve(); g.lineTo(xy[xy.length - 1][0], h); g.lineTo(xy[0][0], h); g.closePath();
      const grad = g.createLinearGradient(0, 0, 0, h); grad.addColorStop(0, color + '40'); grad.addColorStop(1, color + '05');
      g.fillStyle = grad; g.fill();
      // glow (wide, faint) then the line itself: cheaper than shadowBlur, so frames stay smooth
      g.lineJoin = 'round'; g.lineCap = 'round';
      curve(); g.strokeStyle = color + '40'; g.lineWidth = 7; g.stroke();
      curve(); g.strokeStyle = color; g.lineWidth = 2; g.stroke();
      const [hx, hy] = xy[xy.length - 1];
      g.fillStyle = '#fff'; g.beginPath(); g.arc(hx, hy, 3.2, 0, Math.PI * 2); g.fill();
      return headV;
    }
  }

  function setup(root) {
    const cfg = JSON.parse(root.querySelector('script[type="application/json"]').textContent);
    const lampEl = root.querySelector('.mon-lamp');
    const clockEl = root.querySelector('.mon-clock');
    const msgEl = root.querySelector('.mon-msg');
    const buttons = [...root.querySelectorAll('button[data-variant]')];
    const panels = cfg.panels.map(p => new Panel(p, root.querySelector('.mon-grid')));

    const recorded = {};       // replay: variant -> tracks
    let state = null;          // { variant, tracks, start, mode, ... }
    let raf = 0;

    function fixedMax(key) {
      let m = 0;
      for (const v of ['before', 'after']) for (const p of (recorded[v] && recorded[v][key]) || []) if (p.v > m) m = p.v;
      const lim = cfg.panels.find(p => p.key === key).limit || 0;
      return Math.max(m, lim) * 1.12 || 1;
    }

    function frame(now) {
      raf = 0;
      if (!state) return;
      let head, view;
      const tr = state.tracks;
      if (state.mode === 'replay') {
        head = reduceMotion ? tr._end : Math.min(tr._end, ((now - state.start) / 1000) * state.speed);
        view = { t0: 0, t1: Math.max(tr._end, 1), head, scroll: false };
      } else {
        const newest = tr._end || 0;
        head = Math.max(0, Math.min(newest, (now - state.start) / 1000 - LIVE_DELAY));
        const span = cfg.span || 40;
        const t1 = Math.max(span, head + 1);
        view = { t0: t1 - span, t1, head, scroll: true };
      }
      const color = COLORS[state.variant];
      const heads = {};
      for (const p of panels) {
        const pts = tr[p.cfg.key] || [];
        const v = p.draw(pts, view, color, state.mode === 'replay' ? fixedMax(p.cfg.key) : null);
        heads[p.cfg.key] = v;
        p.value.textContent = v == null ? '–' : fmt(v, p.cfg.unit);
        p.value.style.color = color;
      }
      for (const a of cfg.alerts) if (!(a.key in heads)) heads[a.key] = valueAt(tr[a.key] || [], head);
      const up = state.mode === 'live' ? valueAt(tr.serverUp || [], head) : 1;
      status(heads, head, up);
      const finished = state.mode === 'replay' ? head >= tr._end : state.done && head >= (tr._end || 0) - 0.01;
      if (finished) {
        msgEl.textContent = msgEl.textContent || '완료';
        buttons.forEach(b => (b.disabled = false));
        if (state.mode === 'replay' || state.done) { state.finished = true; return; }
      }
      raf = requestAnimationFrame(frame);
    }

    function status(heads, head, up) {
      const label = (state.mode === 'live' ? 'LIVE · ' : 'REPLAY · ') + state.variant.toUpperCase() + ' · ' + cfg.users;
      clockEl.textContent = label + ' · t+' + head.toFixed(1) + 's';
      if (up != null && up < 0.5) {
        // a single slow reading under load is not "down": wait for 3 s of silence before the popup
        const ups = state.tracks.serverUp || [];
        let since = head;
        for (let i = ups.length - 1; i >= 0; i--) { if (ups[i].t > head) continue; if (ups[i].v >= 0.5) break; since = ups[i].t; }
        const silent = head - since;
        lampEl.className = 'mon-lamp bad'; lampEl.textContent = '● 서버 응답 없음';
        msgEl.textContent = '데모 서버 과부하 · 안전하게 종료 후 재시작 중';
        if (silent >= 3 && window.ServerPopup) window.ServerPopup.down('demo');
        return;
      }
      const hits = cfg.alerts.filter(a => heads[a.key] != null && heads[a.key] > a.over);
      if (hits.length) {
        lampEl.className = 'mon-lamp bad'; lampEl.textContent = '● 병목 발생';
        msgEl.textContent = hits.map(a => a.text).join(' · ');
      } else {
        lampEl.className = 'mon-lamp good'; lampEl.textContent = '● 정상';
        msgEl.textContent = state.finished ? '완료' : '처리 중';
      }
    }

    function begin(variant, tracks, mode, extra) {
      buttons.forEach(b => { b.classList.toggle('on', b.dataset.variant === variant); b.disabled = true; });
      for (const p of panels) p.shownMax = p.cfg.minMax || 1;
      state = Object.assign({ variant, tracks, mode, start: performance.now() }, extra);
      if (!raf) raf = requestAnimationFrame(frame);
    }

    function replay(variant) {
      const tracks = recorded[variant];
      if (!tracks) return;
      // a counter that never moved (e.g. 0 downloads finished) is absent from the file: a flat 0
      for (const p of cfg.panels) if (!tracks[p.cfg ? p.cfg.key : p.key]) tracks[p.key] = Array.from({ length: tracks._end + 1 }, (_, t) => ({ t, v: 0 }));
      begin(variant, tracks, 'replay', { speed: (tracks._end + 1) / (cfg.playSeconds || 12) });
    }

    async function live(variant) {
      const token = (document.getElementById(cfg.tokenInput || 'live-token') || {}).value || '';
      if (!token) { msgEl.textContent = '시연 토큰을 입력하세요.'; return; }
      const tracks = { _end: 0 };
      begin(variant, tracks, 'live', { started: false, done: false });
      msgEl.textContent = '데모 서버에 연결 중…';
      let res;
      try {
        res = await fetch(cfg.liveUrl + '/' + variant, { method: 'POST', headers: { 'X-Lab-Token': token } });
      } catch (e) { msgEl.textContent = '연결 실패'; state.done = true; buttons.forEach(b => (b.disabled = false)); return; }
      if (!res.ok) {
        let m = res.status === 403 ? '토큰이 맞지 않습니다.' : '실행하지 못했습니다.';
        try { m = (await res.json()).message || m; } catch (e) { /* keep the default */ }
        msgEl.textContent = m; state.done = true; buttons.forEach(b => (b.disabled = false)); return;
      }
      const reader = res.body.getReader(), dec = new TextDecoder();
      let buf = '';
      for (;;) {
        const { value, done } = await reader.read();
        if (done) break;
        buf += dec.decode(value, { stream: true });
        let i;
        while ((i = buf.indexOf('\n\n')) >= 0) {
          const block = buf.slice(0, i); buf = buf.slice(i + 2);
          const ev = (block.match(/^event:(.*)$/m) || [])[1]?.trim();
          const data = block.split('\n').filter(l => l.startsWith('data:')).map(l => l.slice(5)).join('');
          if (ev === 'busy') { msgEl.textContent = '다른 시연이 진행 중입니다.'; state.done = true; }
          if (ev !== 'sample' || !data) continue;
          const s = JSON.parse(data);
          if (!state.started) { state.started = true; state.start = performance.now() - s.t * 1000; }
          for (const k of ['heapMb', 'dbWaiting', 'screenMs', 'screenFailTotal', 'orderedTotal', 'soldOutTotal', 'downloadOkTotal', 'downloadFailTotal']) {
            const v = s[k];
            const arr = tracks[k] || (tracks[k] = []);
            arr.push({ t: s.t, v: v == null ? (arr.length ? arr[arr.length - 1].v : 0) : v });
          }
          (tracks.serverUp || (tracks.serverUp = [])).push({ t: s.t, v: s.serverUp ? 1 : 0 });
          tracks._end = s.t;
        }
      }
      state.done = true;
      if (!raf) raf = requestAnimationFrame(frame);
    }

    buttons.forEach(b => b.addEventListener('click', () => (cfg.mode === 'live' ? live : replay)(b.dataset.variant)));
    const idle = () => panels.forEach(p => p.draw([], { t0: 0, t1: 1, head: 0 }, '#ffffff', 1));
    const ro = new ResizeObserver(() => { if (state) { if (!raf) raf = requestAnimationFrame(frame); } else idle(); });
    ro.observe(root);

    if (cfg.mode === 'live') return;
    Promise.all(['before', 'after'].map(v =>
      fetch(cfg.runs[v]).then(r => (r.ok ? r.json() : null)).then(j => { if (j) recorded[v] = tracksFromSeries(j.series); }).catch(() => {})))
      .then(() => buttons.forEach(b => { if (!recorded[b.dataset.variant]) { b.disabled = true; b.title = '측정 데이터 없음'; } }));
  }

  document.querySelectorAll('.monitor').forEach(setup);
})();
