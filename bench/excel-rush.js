// Lab 2: 9 AM rush. N users hit "download Excel" at the same moment
// while other users keep opening a normal screen (probe).
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';

const BASE = __ENV.BASE || 'http://localhost:8081';
const VARIANT = __ENV.VARIANT || 'after';           // before | after
const USERS = parseInt(__ENV.USERS || '20');
const DURATION = __ENV.DURATION || '90s';

const heapMb = new Trend('jvm_heap_used_mb');
const dbWaiting = new Trend('db_waiting');
const probeMs = new Trend('probe_ms', true);
const downloadMs = new Trend('download_ms', true);
const downloadOk = new Counter('download_ok');
const downloadFail = new Counter('download_fail');
const probeFail = new Counter('probe_fail');

export const options = {
  scenarios: {
    rush: { executor: 'per-vu-iterations', vus: USERS, iterations: 1, exec: 'download', maxDuration: DURATION },
    screen: { executor: 'constant-arrival-rate', rate: 5, timeUnit: '1s', duration: DURATION,
              preAllocatedVUs: 20, maxVUs: 200, exec: 'probe' },
    sampler: { executor: 'constant-vus', vus: 1, duration: DURATION, exec: 'sample' },
  },
  summaryTrendStats: ['avg', 'p(50)', 'p(95)', 'p(99)', 'max'],
};

export function download() {
  const res = http.get(`${BASE}/lab/excel/${VARIANT}`, { timeout: '180s', responseType: 'none', tags: { name: 'download' } });
  const ok = check(res, { 'download 200': (r) => r.status === 200 });
  if (ok) { downloadMs.add(res.timings.duration); downloadOk.add(1); } else downloadFail.add(1);
}

export function probe() {
  const res = http.get(`${BASE}/lab/excel/probe`, { timeout: '30s', tags: { name: 'probe' } });
  if (res.status === 200) probeMs.add(res.timings.duration); else probeFail.add(1);
}

export function sample() {
  const res = http.get(`${BASE}/lab/excel/jvm`, { timeout: '5s', tags: { name: 'jvm' } });
  if (res.status === 200) { heapMb.add(res.json('heapUsedMb')); dbWaiting.add(res.json('dbWaiting')); }
  sleep(0.5);
}

export function handleSummary(data) {
  const m = data.metrics;
  const pick = (k, s) => (m[k] && m[k].values[s] !== undefined ? Math.round(m[k].values[s]) : null);
  const result = {
    lab: 'excel-rush', variant: VARIANT, users: USERS, at: new Date().toISOString(),
    downloadOk: m.download_ok ? m.download_ok.values.count : 0,
    downloadUnfinished: USERS - (m.download_ok ? m.download_ok.values.count : 0) - (m.download_fail ? m.download_fail.values.count : 0),
    downloadFail: m.download_fail ? m.download_fail.values.count : 0,
    downloadP95Ms: pick('download_ms', 'p(95)'), downloadMaxMs: pick('download_ms', 'max'),
    probeP50Ms: pick('probe_ms', 'p(50)'), probeP95Ms: pick('probe_ms', 'p(95)'), probeMaxMs: pick('probe_ms', 'max'),
    probeFail: m.probe_fail ? m.probe_fail.values.count : 0,
    heapPeakMb: pick('jvm_heap_used_mb', 'max'),
    dbWaitingMax: pick('db_waiting', 'max'),
  };
  return { stdout: JSON.stringify(result, null, 2) + '\n', [`/results/excel-${VARIANT}-${USERS}.json`]: JSON.stringify(result, null, 2) };
}
