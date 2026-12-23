// Lab 1 capacity: order requests arrive at a fixed rate that steps up stage by stage.
// Every request is a different user, so the gate sees a real rush, not repeats.
import http from 'k6/http';
import exec from 'k6/execution';
import { Counter } from 'k6/metrics';

const BASE = __ENV.BASE || 'http://localhost:8081';
const VARIANT = __ENV.VARIANT || 'after';
const RATES = (__ENV.RATES || '1000,2000,4000,8000,12000').split(',').map(Number);
const STAGE = parseInt(__ENV.STAGE_SEC || '15');

const ordered = new Counter('ordered');
const soldOut = new Counter('sold_out');
const orderError = new Counter('order_error');

const scenarios = {};
const thresholds = {};
RATES.forEach((rate, i) => {
  const name = `r${rate}`;
  scenarios[name] = { executor: 'constant-arrival-rate', rate, timeUnit: '1s', duration: `${STAGE}s`,
    preAllocatedVUs: Math.min(rate, 2000), maxVUs: 6000, startTime: `${i * (STAGE + 3)}s`,
    gracefulStop: '10s', exec: 'order' };
  for (const m of ['http_reqs', 'http_req_duration', 'ordered', 'sold_out', 'order_error', 'dropped_iterations']) {
    thresholds[`${m}{scenario:${name}}`] = m === 'http_req_duration' ? ['max>=0'] : ['count>=0'];
  }
});
export const options = { scenarios, thresholds, discardResponseBodies: true,
  summaryTrendStats: ['avg', 'p(50)', 'p(95)', 'p(99)', 'max'] };

export function order() {
  const s = exec.scenario;
  const res = http.post(`${BASE}/lab/event/${VARIANT}/order?userId=${s.name}-${s.iterationInTest}`, null,
                        { timeout: '30s' });
  if (res.status === 200) ordered.add(1);
  else if (res.status === 409) soldOut.add(1);
  else orderError.add(1);
}

export function handleSummary(data) {
  const m = data.metrics;
  const v = (k, f) => (m[k] ? m[k].values[f] : 0) || 0;
  const stages = RATES.map((rate) => {
    const t = `{scenario:r${rate}}`;
    const reqs = v(`http_reqs${t}`, 'count');
    return { targetRps: rate, sent: reqs, achievedRps: Math.round(reqs / STAGE),
      dropped: v(`dropped_iterations${t}`, 'count'),
      ordered: v(`ordered${t}`, 'count'), soldOut: v(`sold_out${t}`, 'count'), errors: v(`order_error${t}`, 'count'),
      p50Ms: Math.round(v(`http_req_duration${t}`, 'p(50)')), p95Ms: Math.round(v(`http_req_duration${t}`, 'p(95)')),
      p99Ms: Math.round(v(`http_req_duration${t}`, 'p(99)')) };
  });
  const result = { lab: 'event-ramp', variant: VARIANT, stageSec: STAGE, at: new Date().toISOString(), stages };
  return { stdout: JSON.stringify(result) + '\n', [`/results/event-ramp-${VARIANT}.json`]: JSON.stringify(result, null, 2) };
}
