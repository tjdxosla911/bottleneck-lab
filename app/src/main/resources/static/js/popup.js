// "Overload detected -> safe restart -> recovered" popup.
// Two sources: this site's own server (checked quietly every 15 s on every page) and the live demo server
// (monitor.js reports it the moment its samples say the server stopped answering).
(function () {
  const TEXT = {
    site: {
      title: '과부하 감지',
      body: '요청이 처리 한계를 넘어 서버가 응답하지 않습니다.<br>원활한 서비스를 위해 서버를 <b>안전하게 종료하고 재시작</b>합니다.',
      wait: '재시작 진행 중',
      ok: '서버가 정상 상태로 복구되었습니다.',
      url: '/actuator/health', isUp: r => r.ok, alwaysRestart: true,
    },
    demo: {
      title: '과부하 감지 · 데모 서버',
      body: '부하가 처리 한계를 넘어 데모 서버가 응답을 멈췄습니다.<br>15초 안에 회복하지 못하면 원활한 진행을 위해<br><b>안전하게 종료하고 재시작</b>합니다.<br><small>포트폴리오 사이트는 별도 서버라 영향이 없습니다.</small>',
      wait: '복구 대기 중',
      ok: '데모 서버가 재시작되어 정상 상태로 돌아왔습니다.',
      okNoRestart: '부하가 풀려 데모 서버가 재시작 없이 회복했습니다.',
      url: '/live/target-health',
      isUp: async r => { if (!r.ok) return false; const j = await r.json(); return j.up ? { uptimeMs: j.uptimeMs } : false; },
    },
  };

  let open = null; // { kind, since, timer }

  function el() {
    let o = document.getElementById('srv-popup');
    if (o) return o;
    o = document.createElement('div');
    o.id = 'srv-popup';
    o.setAttribute('role', 'alertdialog');
    o.setAttribute('aria-live', 'assertive');
    o.innerHTML = '<div class="srv-box"><div class="srv-icon"></div><h3></h3><p class="srv-body"></p>' +
      '<div class="srv-bar"><i></i></div><p class="srv-state"></p><button type="button" hidden>확인</button></div>';
    o.querySelector('button').addEventListener('click', close);
    document.body.appendChild(o);
    return o;
  }

  function close() {
    if (!open) return;
    clearInterval(open.timer);
    el().classList.remove('show');
    open = null;
  }

  async function check(t) {
    try {
      const r = await fetch(t.url, { cache: 'no-store', signal: AbortSignal.timeout(4000) });
      return await t.isUp(r);
    } catch (e) { return false; }
  }

  function down(kind) {
    if (open) return;
    const t = TEXT[kind], o = el();
    o.className = 'show down';
    o.querySelector('.srv-icon').textContent = '⚠';
    o.querySelector('h3').textContent = t.title;
    o.querySelector('.srv-body').innerHTML = t.body;
    o.querySelector('button').hidden = true;
    open = { kind, since: Date.now() };
    const state = o.querySelector('.srv-state');
    const tick = async () => {
      const s = Math.round((Date.now() - open.since) / 1000);
      state.textContent = t.wait + ' · ' + s + '초';
      const up = await check(t);
      if (up) recovered(t, s, t.alwaysRestart || (up.uptimeMs != null && up.uptimeMs < Date.now() - open.since + 5000));
    };
    tick();
    open.timer = setInterval(tick, 1500);
  }

  function recovered(t, seconds, restarted) {
    clearInterval(open.timer);
    const o = el();
    o.className = 'show up';
    o.querySelector('.srv-icon').textContent = '✓';
    o.querySelector('h3').textContent = restarted ? '재시작 완료' : '정상 복구';
    o.querySelector('.srv-body').textContent = restarted ? t.ok : t.okNoRestart;
    o.querySelector('.srv-state').textContent = '중단 시간 약 ' + seconds + '초 · ' + (restarted ? '자동 재시작' : '자체 회복');
    o.querySelector('button').hidden = false;
    o.querySelector('button').focus();
    open.timer = setTimeout(close, 6000);
  }

  window.ServerPopup = { down };

  // quiet watch on this site's own server: two misses in a row before saying anything
  let misses = 0;
  setInterval(async () => {
    if (open || document.hidden) return;
    misses = (await check(TEXT.site)) ? 0 : misses + 1;
    if (misses >= 2) { misses = 0; down('site'); }
  }, 15000);

})();
