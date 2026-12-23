#!/usr/bin/env python3
"""Lab 5 run: the dealer main screen, BEFORE (scalar subquery per figure per dealer) vs AFTER (aggregate once, join).
Usage: bench/run-dealer.py [--quick]

  scale   50 / 200 / 100 dealers (reseeded each time, 100 last so the live demo runs on it):
          server-side time, median of 3 after 1 warm-up; both variants must return identical rows;
          blocks read from EXPLAIN (ANALYZE, BUFFERS)
  rush    at 100 dealers: N dealers open the main screen at the same moment (one request each)
Writes bench/results/dealer-dashboard.json.
"""
import json, os, statistics, subprocess, sys, time, urllib.request, urllib.error
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
URL = 'http://localhost:8081/lab/dealer/dashboard?variant='
TOKEN = next(l.split('=', 1)[1].strip() for l in open(os.path.join(ROOT, '.env')) if l.startswith('LAB_ADMIN_TOKEN='))
QUICK = '--quick' in sys.argv
SQL = {}


def psql(sql, *args):
    return subprocess.run(['docker', 'exec', '-i', 'lab-db', 'psql', '-U', 'lab', '-d', 'lab', '-tAq', *args],
                          input=sql, check=True, capture_output=True, text=True).stdout.strip()


def seed(n):
    t0 = time.time()
    with open(os.path.join(ROOT, 'bench', 'seed-dealer.sql')) as f:
        subprocess.run(['docker', 'exec', '-i', 'lab-db', 'psql', '-U', 'lab', '-d', 'lab', '-q', '-v', f'dealers={n}'],
                       stdin=f, check=True, capture_output=True)
    return round(time.time() - t0, 1)


def call(variant, trusted=True):
    req = urllib.request.Request(URL + variant, headers={'X-Lab-Token': TOKEN} if trusted else {})
    t0 = time.perf_counter()
    with urllib.request.urlopen(req, timeout=600) as r:
        body = json.loads(r.read())
    return body, (time.perf_counter() - t0) * 1000


def blocks(variant):
    """Shared blocks touched (hit + read) by the whole statement, from EXPLAIN (ANALYZE, BUFFERS)."""
    plan = json.loads(psql('EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) ' + SQL[variant]))[0]['Plan']
    return plan.get('Shared Hit Blocks', 0) + plan.get('Shared Read Blocks', 0)


def counts():
    q = """SELECT (SELECT count(*) FROM dl_job), (SELECT count(*) FROM dl_assignment), (SELECT count(*) FROM dl_payment),
           (SELECT count(*) FROM dl_payment WHERE due_on >= date_trunc('month', current_date)::date
              AND due_on < (date_trunc('month', current_date) + interval '1 month')::date)"""
    j, a, p, m = map(int, psql(q).split('|'))
    return {'jobs': j, 'assignments': a, 'payments': p, 'paymentsThisMonth': m}


def measure(n):
    secs = seed(n)
    out = {'dealers': n, 'seedSeconds': secs, **counts()}
    rows = {}
    for v in ('before', 'after'):
        body, _ = call(v)                                # warm-up
        rows[v] = body['rows']
        ms = [call(v)[0]['elapsedMs'] for _ in range(1 if QUICK else 3)]
        out[v + 'Ms'] = round(statistics.median(ms), 1)
        out[v + 'Blocks'] = blocks(v)
    out['sameRows'] = rows['before'] == rows['after']
    print(json.dumps(out, ensure_ascii=False), flush=True)
    return out


def rush(variant, users):
    barrier = Barrier(users)

    def one(_):
        barrier.wait()
        try:
            return call(variant)[1], None
        except Exception as e:                           # noqa: BLE001 - record and keep going
            return None, type(e).__name__

    with ThreadPoolExecutor(users) as pool:
        res = list(pool.map(one, range(users)))
    ok = sorted(t for t, e in res if t is not None)
    q = lambda p: round(ok[min(len(ok) - 1, int(p * len(ok)))], 1) if ok else None
    out = {'variant': variant, 'users': users, 'ok': len(ok), 'errors': len(res) - len(ok),
           'p50Ms': q(0.5), 'p95Ms': q(0.95), 'maxMs': round(ok[-1], 1) if ok else None}
    print(json.dumps(out), flush=True)
    return out


def main():
    for v in ('before', 'after'):
        SQL[v] = None
    # the SQL the app runs, taken from the app itself so EXPLAIN measures exactly that
    src = open(os.path.join(ROOT, 'app/src/main/java/dev/m3/lab/dealer/domain/DashboardVariant.java')).read()
    parts = src.split('"""')
    SQL['before'], SQL['after'] = parts[1], parts[3]
    scale = [measure(n) for n in ((100,) if QUICK else (50, 200, 100))]
    users = (1, 5) if QUICK else (1, 5, 10, 20, 50)
    rushes = []
    for v in ('before', 'after'):
        for u in users + (() if v == 'before' or QUICK else (100,)):
            rushes.append(rush(v, u))
            time.sleep(2)
    out = {'lab': 'dealer-dashboard', 'at': time.strftime('%Y-%m-%d %H:%M'), 'cpus': os.cpu_count(),
           'pool': 10, 'scale': scale, 'rush': rushes}
    with open(os.path.join(ROOT, 'bench', 'results', 'dealer-dashboard.json'), 'w') as f:
        json.dump(out, f, ensure_ascii=False, indent=1)


if __name__ == '__main__':
    main()
