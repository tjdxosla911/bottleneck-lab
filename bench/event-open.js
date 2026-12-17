// Lab 1: the moment a limited event opens. USERS people press "order" at once
// while other visitors keep opening the product page.
import http from 'k6/http';
import { sleep } from 'k6';
import { Trend, Counter } from 'k6/metrics';

const BASE = __ENV.BASE || 'http://localhost:8081';
const VARIANT = __ENV.VARIANT || 'after';
const USERS = parseInt(__ENV.USERS || '1000');
const DURATION = __ENV.DURATION || '60s';

const orderMs = new Trend('order_ms', true);
const pageMs = new Trend('page_ms', true);
const dbWaiting = new Trend('db_waiting');
const ordered = new Counter('ordered');
const soldOut = new Counter('sold_out');
const orderError = new Counter('order_error');
const pageFail = new Counter('page_fail');

export const options = {
  scenarios: {
    browse: { executor: 'constant-arrival-rate', rate: 20, timeUnit: '1s', duration: DURATION,
              preAllocatedVUs: 50, maxVUs: 1000, exec: 'page' },
    rush: { executor: 'per-vu-iterations', vus: USERS, iterations: 1, exec: 'order',
            startTime: '5s', maxDuration: DURATION },
    sampler: { executor: 'constant-vus', vus: 1, duration: DURATION, exec: 'sample' },
  },
  summaryTrendStats: ['avg', 'p(50)', 'p(95)', 'p(99)', 'max'],
};

export function order() {
  const res = http.post(`${BASE}/lab/event/${VARIANT}/order?userId=user-${__VU}`, null,
                        { timeout: '60s', tags: { name: 'order' } });
  orderMs.add(res.timings.duration);
  if (res.status === 200) ordered.add(1);
  else if (res.status === 409) soldOut.add(1);
  else orderError.add(1);
}

export function page() {
  const res = http.get(`${BASE}/lab/event/${VARIANT}/product`, { timeout: '30s', tags: { name: 'page' } });
  if (res.status === 200) pageMs.add(res.timings.duration); else pageFail.add(1);
}

export function sample() {
  const res = http.get(`${BASE}/lab/event/pool`, { timeout: '5s', tags: { name: 'pool' } });
  if (res.status === 200) dbWaiting.add(res.json('dbWaiting'));
  sleep(0.5);
}

export function handleSummary(data) {
  const m = data.metrics;
  const n = (k) => (m[k] ? m[k].values.count : 0);
  const t = (k, s) => (m[k] && m[k].values[s] !== undefined ? Math.round(m[k].values[s]) : null);
  const result = {
    lab: 'event-open', variant: VARIANT, users: USERS, at: new Date().toISOString(),
    ordered: n('ordered'), soldOut: n('sold_out'), orderError: n('order_error'),
    orderUnfinished: USERS - n('ordered') - n('sold_out') - n('order_error'),
    orderP95Ms: t('order_ms', 'p(95)'), orderMaxMs: t('order_ms', 'max'),
    pageP50Ms: t('page_ms', 'p(50)'), pageP95Ms: t('page_ms', 'p(95)'), pageMaxMs: t('page_ms', 'max'),
    pageFail: n('page_fail'), dbWaitingMax: t('db_waiting', 'max'),
  };
  return { stdout: JSON.stringify(result) + '\n', [`/results/event-${VARIANT}-${USERS}.json`]: JSON.stringify(result, null, 2) };
}
