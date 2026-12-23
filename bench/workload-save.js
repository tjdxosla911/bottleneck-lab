// Lab 4 scale run: work-item saves arrive at a fixed rate that steps up stage by stage.
// MODE=random picks any of the work items; MODE=hot keeps every save inside one group of tasks,
// so saves collide on the same task and the same parents.
import http from 'k6/http';
import { Counter } from 'k6/metrics';

const BASE = __ENV.BASE || 'http://localhost:8081';
const TOKEN = __ENV.LAB_TOKEN;
const MODE = __ENV.MODE || 'random';
const LOCK = __ENV.LOCK || 'path';
const MAX_ID = parseInt(__ENV.MAX_ID || '1');
const RATES = (__ENV.RATES || '50,100,200,400,800').split(',').map(Number);
const STAGE = parseInt(__ENV.STAGE_SEC || '15');
const OUT = __ENV.OUT || 'workload-save';
const HOT = MODE === 'hot' ? JSON.parse(open('/results/.hot-ids.json')) : [];
const STEPS = [0, 10, 30, 50, 70, 90, 100];

const saveError = new Counter('save_error');

const scenarios = {};
const thresholds = {};
RATES.forEach((rate, i) => {
  const name = `r${rate}`;
  scenarios[name] = { executor: 'constant-arrival-rate', rate, timeUnit: '1s', duration: `${STAGE}s`,
    preAllocatedVUs: Math.min(rate, 500), maxVUs: 2000, startTime: `${i * (STAGE + 3)}s`,
    gracefulStop: '10s', exec: 'save' };
  for (const m of ['http_reqs', 'http_req_duration', 'save_error', 'dropped_iterations']) {
    thresholds[`${m}{scenario:${name}}`] = m === 'http_req_duration' ? ['max>=0'] : ['count>=0'];
  }
});
export const options = { scenarios, thresholds, discardResponseBodies: true,
  summaryTrendStats: ['avg', 'p(50)', 'p(95)', 'p(99)', 'max'] };

export function save() {
  const id = MODE === 'hot' ? HOT[Math.floor(Math.random() * HOT.length)] : 1 + Math.floor(Math.random() * MAX_ID);
  const p = STEPS[Math.floor(Math.random() * STEPS.length)];
  const res = http.post(`${BASE}/lab/progress/workload/items/${id}?progress=${p}&lock=${LOCK}`, null,
                        { headers: { 'X-Lab-Token': TOKEN }, timeout: '30s' });
  if (res.status !== 200) saveError.add(1);
}

export function handleSummary(data) {
  const m = data.metrics;
  const v = (k, f) => (m[k] ? m[k].values[f] : 0) || 0;
  const stages = RATES.map((rate) => {
    const t = `{scenario:r${rate}}`;
    const reqs = v(`http_reqs${t}`, 'count');
    return { targetRps: rate, sent: reqs, achievedRps: Math.round(reqs / STAGE),
      dropped: v(`dropped_iterations${t}`, 'count'), errors: v(`save_error${t}`, 'count'),
      p50Ms: Math.round(v(`http_req_duration${t}`, 'p(50)')), p95Ms: Math.round(v(`http_req_duration${t}`, 'p(95)')),
      p99Ms: Math.round(v(`http_req_duration${t}`, 'p(99)')) };
  });
  const result = { mode: MODE, lock: LOCK, stageSec: STAGE, stages };
  return { stdout: '', [`/results/.${OUT}.json`]: JSON.stringify(result) };
}
