// Task-manager style replay of a measured k6 run.
// Press "Before" or "After": the recorded 1-second series is replayed on a dark canvas with neon lines,
// status lamps flip when a threshold is crossed. The numbers are the real measurements, sped up.
(function () {
  const COLORS = { before: '#ff2d55', after: '#39ff14', grid: '#0f2a1a', axis: '#3d6b4f', limit: '#ffd60a', text: '#b8f5c8' };
  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  function fmt(v, unit) {
    if (v == null) return '–';
    if (unit === 'ms') return v >= 1000 ? (v / 1000).toFixed(1) + '초' : Math.round(v) + 'ms';
    return Math.round(v).toLocaleString() + unit;
  }

  // gauges/latency: carry the last value through empty seconds (nothing completed = still stuck)
  function filled(arr) {
    let last = 0;
    return (arr || []).map(v => (v == null ? last : (last = v)));
  }

  function setup(root) {
    const cfg = JSON.parse(root.querySelector('script[type="application/json"]').textContent);
    const runs = {};
    const lampEl = root.querySelector('.mon-lamp');
    const clockEl = root.querySelector('.mon-clock');
    const msgEl = root.querySelector('.mon-msg');
    const buttons = root.querySelectorAll('button[data-variant]');
    const panels = cfg.panels.map(p => {
      const el = document.createElement('div');
      el.className = 'mon-panel';
      el.innerHTML = '<div class="mon-head"><span></span><b></b></div><canvas></canvas>';
      el.querySelector('span').textContent = p.title;
      root.querySelector('.mon-grid').appendChild(el);
      return { cfg: p, el, canvas: el.querySelector('canvas'), value: el.querySelector('b') };
    });

    let playing = null; // { variant, start, length }
    let progress = 0;   // seconds of the run shown so far

    function scaleMax(p) {
      let m = p.cfg.limit || 0;
      for (const v of ['before', 'after']) {
        const s = runs[v] && runs[v].series[p.cfg.key];
        if (s) for (const x of s) if (x != null && x > m) m = x;
      }
      return m * 1.12 || 1;
    }

    function draw() {
      const variant = playing ? playing.variant : root.dataset.shown;
      const run = variant && runs[variant];
      for (const p of panels) {
        const c = p.canvas, dpr = window.devicePixelRatio || 1;
        const w = c.clientWidth, h = c.clientHeight;
        if (c.width !== w * dpr) { c.width = w * dpr; c.height = h * dpr; }
        const g = c.getContext('2d');
        g.setTransform(dpr, 0, 0, dpr, 0, 0);
        g.fillStyle = '#05080a'; g.fillRect(0, 0, w, h);
        g.strokeStyle = COLORS.grid; g.lineWidth = 1;
        for (let i = 1; i < 4; i++) { const y = Math.round(h * i / 4) + .5; g.beginPath(); g.moveTo(0, y); g.lineTo(w, y); g.stroke(); }
        for (let i = 1; i < 12; i++) { const x = Math.round(w * i / 12) + .5; g.beginPath(); g.moveTo(x, 0); g.lineTo(x, h); g.stroke(); }
        const max = scaleMax(p);
        if (p.cfg.limit) {
          const y = h - (p.cfg.limit / max) * (h - 8) - 4;
          g.setLineDash([6, 5]); g.strokeStyle = COLORS.limit; g.beginPath(); g.moveTo(0, y); g.lineTo(w, y); g.stroke(); g.setLineDash([]);
          g.fillStyle = COLORS.limit; g.font = '12px system-ui, sans-serif'; g.textAlign = 'right'; g.fillText(p.cfg.limitLabel || '', w - 6, y - 6); g.textAlign = 'left';
        }
        if (!run) { p.value.textContent = '대기'; continue; }
        // a counter that never moved (e.g. 0 downloads finished) is absent from the file: show it as a flat 0
        const data = filled(run.series[p.cfg.key] || run.series.t.map(() => 0));
        const total = cfg.window || data.length;
        const n = Math.min(data.length, Math.floor(progress) + 1);
        if (n < 1) continue;
        const color = COLORS[variant];
        const xy = i => [(i / Math.max(total - 1, 1)) * w, h - (data[i] / max) * (h - 8) - 4];
        // filled area
        g.beginPath(); g.moveTo(0, h);
        for (let i = 0; i < n; i++) g.lineTo(...xy(i));
        g.lineTo(xy(n - 1)[0], h); g.closePath();
        g.fillStyle = color + '22'; g.fill();
        // glowing line
        g.shadowColor = color; g.shadowBlur = 10; g.strokeStyle = color; g.lineWidth = 2;
        g.beginPath();
        for (let i = 0; i < n; i++) { const [x, y] = xy(i); i ? g.lineTo(x, y) : g.moveTo(x, y); }
        g.stroke(); g.shadowBlur = 0;
        const [hx, hy] = xy(n - 1);
        g.fillStyle = '#fff'; g.beginPath(); g.arc(hx, hy, 3, 0, Math.PI * 2); g.fill();
        p.value.textContent = fmt(data[n - 1], p.cfg.unit);
        p.value.style.color = color;
      }
      status(run, variant);
    }

    function status(run, variant) {
      if (!run) { lampEl.className = 'mon-lamp'; lampEl.textContent = '● 대기'; msgEl.textContent = '버튼을 누르면 실측 데이터를 재생합니다.'; clockEl.textContent = ''; return; }
      const i = Math.min(Math.floor(progress), run.series.t.length - 1);
      clockEl.textContent = variant.toUpperCase() + ' · ' + cfg.users + ' · t+' + i + 's';
      const hits = cfg.alerts.filter(a => {
        const v = filled(run.series[a.key] || [])[i];
        return v != null && v > a.over;
      });
      if (hits.length) {
        lampEl.className = 'mon-lamp bad'; lampEl.textContent = '● 병목 발생';
        msgEl.textContent = hits.map(a => a.text).join(' · ');
      } else {
        lampEl.className = 'mon-lamp good'; lampEl.textContent = '● 정상';
        msgEl.textContent = progress >= run.series.t.length - 1 ? '재생 완료' : '처리 중';
      }
    }

    function frame(now) {
      if (!playing) return;
      const elapsed = (now - playing.start) / 1000;
      progress = elapsed * playing.speed;
      if (progress >= playing.length - 1) { progress = playing.length - 1; playing = null; buttons.forEach(b => b.disabled = false); }
      draw();
      if (playing) requestAnimationFrame(frame);
    }

    function play(variant) {
      const run = runs[variant];
      if (!run) return;
      root.dataset.shown = variant;
      buttons.forEach(b => b.classList.toggle('on', b.dataset.variant === variant));
      const length = run.series.t.length;
      if (reduceMotion) { progress = length - 1; draw(); return; }
      buttons.forEach(b => b.disabled = true);
      playing = { variant, start: performance.now(), length, speed: length / (cfg.playSeconds || 12) };
      progress = 0;
      requestAnimationFrame(frame);
    }

    buttons.forEach(b => b.addEventListener('click', () => play(b.dataset.variant)));
    const ro = new ResizeObserver(draw);
    ro.observe(root);

    Promise.all(['before', 'after'].map(v =>
      fetch(cfg.runs[v]).then(r => (r.ok ? r.json() : null)).then(j => { if (j) runs[v] = j; }).catch(() => {})))
      .then(() => {
        buttons.forEach(b => { if (!runs[b.dataset.variant]) { b.disabled = true; b.title = '측정 데이터 없음'; } });
        draw();
      });
  }

  document.querySelectorAll('.monitor').forEach(setup);
})();
