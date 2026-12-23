#!/usr/bin/env python3
"""Lab 4 scale run: 100k tasks, each with linked work items. Usage: bench/run-workload.py [--quick]

Measures, all on this machine:
  before.batch   full recalculation (GROUP BY per level), median of 3
  after.save     one work-item save, median of 7 after 2 warm-ups
  ops            add / deactivate / delete / clear, then compare with a fresh full recalculation
  throughput     saves per second stepped up (random items, row locks on the path)
  contention     saves packed into one group of tasks, with and without the path locks
  scale          10 / 50 / 100 items per task: batch vs single save
Writes bench/results/workload-scale.json.
"""
import json, os, statistics, subprocess, sys, time, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BASE = 'http://localhost:8081/lab/progress/workload'
TOKEN = next(l.split('=', 1)[1].strip() for l in open(os.path.join(ROOT, '.env')) if l.startswith('LAB_ADMIN_TOKEN='))
QUICK = '--quick' in sys.argv


def call(method, path):
    req = urllib.request.Request(BASE + path, method=method, headers={'X-Lab-Token': TOKEN})
    with urllib.request.urlopen(req, timeout=600) as r:
        return json.loads(r.read())


def psql(sql):
    return subprocess.run(['docker', 'exec', '-i', 'lab-db', 'psql', '-U', 'lab', '-d', 'lab', '-tAq', '-c', sql],
                          check=True, capture_output=True, text=True).stdout.strip()


def seed(lo, hi):
    t0 = time.time()
    with open(os.path.join(ROOT, 'bench', 'seed-workload.sql')) as f:
        subprocess.run(['docker', 'exec', '-i', 'lab-db', 'psql', '-U', 'lab', '-d', 'lab', '-q',
                        '-v', f'min={lo}', '-v', f'max={hi}'], stdin=f, check=True, capture_output=True)
    return int(psql('SELECT count(*) FROM work_item')), round(time.time() - t0, 1)


def batch_median(n=3):
    runs = [call('POST', '/batch') for _ in range(n)]
    return {'ms': round(statistics.median(r['ms'] for r in runs)), 'itemsRead': runs[0]['itemsRead'],
            'rowsWritten': runs[0]['rowsWritten']}


def save_median(max_id, n=7):
    import random
    rnd = random.Random(7)
    for _ in range(2):
        call('POST', f'/items/{rnd.randint(1, max_id)}?progress=50')
    runs = [call('POST', f'/items/{rnd.randint(1, max_id)}?progress={rnd.choice([0, 30, 70, 100])}') for _ in range(n)]
    return {'ms': round(statistics.median(r['ms'] for r in runs), 2),
            'itemsRead': round(statistics.median(r['itemsRead'] for r in runs)),
            'nodesRead': runs[0]['nodesRead'], 'rowsWritten': runs[0]['rowsWritten']}


def fresh_check():
    call('POST', '/batch')
    return call('GET', '/mismatches')['mismatches']


def k6(mode, lock, rates, stage, max_id, out):
    subprocess.run(['docker', 'run', '--rm', '--network', 'host', '-u', f'{os.getuid()}:{os.getgid()}',
                    '-v', f'{ROOT}/bench:/bench:ro', '-v', f'{ROOT}/bench/results:/results',
                    '-e', f'LAB_TOKEN={TOKEN}', '-e', f'MODE={mode}', '-e', f'LOCK={lock}', '-e', f'MAX_ID={max_id}',
                    '-e', f'RATES={rates}', '-e', f'STAGE_SEC={stage}', '-e', f'OUT={out}',
                    'grafana/k6', 'run', '--quiet', '/bench/workload-save.js'], check=True, capture_output=True)
    path = os.path.join(ROOT, 'bench', 'results', f'.{out}.json')
    r = json.load(open(path))
    os.remove(path)
    return r


def main():
    res = {'lab': 'workload-scale', 'at': time.strftime('%Y-%m-%dT%H:%M:%S%z'),
           'host': f'{os.cpu_count()} cores, k6 on the same machine', 'tasks': int(psql(
               'SELECT count(*) FROM wl_node n WHERE NOT EXISTS (SELECT 1 FROM wl_node c WHERE c.parent_id = n.id)'))}

    items, secs = seed(10, 100)
    res['condition'] = {'itemsPerTask': '10~100', 'workItems': items, 'seedSec': secs}
    res['before'] = {'batch': batch_median()}
    call('POST', '/start')
    res['after'] = {'save': save_median(items)}

    # Every kind of change, then compare with a fresh full recalculation.
    task = int(psql('SELECT task_id FROM work_item WHERE id = 1'))
    added = call('POST', f'/tasks/{task}/items?progress=40')
    new_id = int(psql(f'SELECT max(id) FROM work_item WHERE task_id = {task}'))
    ops = {'add': added['ms'], 'deactivate': call('POST', '/items/2/deactivate')['ms'],
           'delete': call('DELETE', f'/items/{new_id}')['ms'], 'clear': call('POST', '/items/3')['ms']}
    ops['mismatches'] = fresh_check()
    res['after']['ops'] = ops

    # Throughput: random items, path locks on.
    rates = '50,100,200' if QUICK else '50,100,200,400,800'
    call('POST', '/start')
    tp = k6('random', 'path', rates, 15, items, 'wl-random')
    tp['mismatches'] = fresh_check()
    res['throughput'] = tp

    # Contention: one group of 20 tasks, ~1,100 items, everyone saving into it at once.
    ids = psql('SELECT json_agg(w.id) FROM work_item w JOIN wl_node t ON t.id = w.task_id WHERE t.parent_id = 200001')
    open(os.path.join(ROOT, 'bench', 'results', '.hot-ids.json'), 'w').write(ids)
    contention = {}
    for lock in ('path', 'none'):
        call('POST', '/start')
        r = k6('hot', lock, '200', 15, items, f'wl-hot-{lock}')
        r['mismatches'] = fresh_check()
        contention[lock] = r
    os.remove(os.path.join(ROOT, 'bench', 'results', '.hot-ids.json'))
    res['contention'] = contention

    # Scale: the same tree with 10, 50, 100 items per task.
    scale = []
    for n in ([10, 100] if QUICK else [10, 50, 100]):
        cnt, _ = seed(n, n)
        b = batch_median()
        call('POST', '/start')
        s = save_median(cnt)
        scale.append({'itemsPerTask': n, 'workItems': cnt, 'batchMs': b['ms'], 'saveMs': s['ms'],
                      'saveItemsRead': s['itemsRead']})
    res['scale'] = scale

    seed(10, 100)
    call('POST', '/batch')
    call('POST', '/start')

    out = os.path.join(ROOT, 'bench', 'results', 'workload-scale.json')
    json.dump(res, open(out, 'w'), indent=2, ensure_ascii=False)
    print(json.dumps(res, ensure_ascii=False))


if __name__ == '__main__':
    main()
