# Bottleneck Lab

현업에서 시스템을 멈추게 했던 **병목을 재현하고, 해결 전후(Before & After)를 실측으로 증명**하는 실험실입니다.

| Lab | 상황 | Before → After (실측) |
|---|---|---|
| 1. 이벤트 오픈 | 재고 100개 상품에 1,000명 동시 주문 | 초과판매 900건 → 0건, 상품 페이지 p95 16초 → 8ms |
| 2. 출근 시간 엑셀 | 20명 동시 4만 행 다운로드 | 다운로드 성공 0/20 → 20/20, 다른 화면 응답 10초 → 13ms |
| 3. 인덱스가 있는데 왜 느린가 | 100만 건, 6가지 인덱스 오용 (EXPLAIN ANALYZE) | 함수 제거 178ms → 0.4ms, 커버링 인덱스 블록 12,597 → 98, 힌트 제거 149ms → 71ms |
| 4. 진척률은 왜 이 숫자인가 | 10만 업무 WBS, 업무 1건 저장 | 상위 진척률 반영: 다음 배치(전체 재계산 5.8초) → 저장 즉시(16.9ms, 쓰기 4행, 정합성 차이 0행). 하드코딩 계산 27.8% → 정책 v2 33.3% + 계산 대기 3건 |

## Stack

Java 25 · Spring Boot 4.2 · Spring Data JPA · QueryDSL · PostgreSQL 17 · Redis 8 · Apache POI ·
Thymeleaf · k6 · Docker Compose · ArchUnit

## Architecture

Hexagonal (ports and adapters), one hexagon per lab. Before/After are two strategies of the same
use case, so the fix shows up as an adapter swap. See [ADR-0001](docs/adr/0001-hexagonal-architecture.md).

The public server heals itself: OOM exits cleanly, a self-watchdog halts a hung JVM, Docker restarts it,
and the page shows an overload → restart → recovered popup. See [ADR-0002](docs/adr/0002-self-healing.md).

```
dev.m3.lab
├── event/    Lab 1  domain · application(port/in, port/out, service) · adapter(in/web, out/persistence|redis|payment|pool)
├── query/    Lab 3  domain(cases) · application(compare, median policy) · adapter(in/web, out/persistence: EXPLAIN)
├── progress/ Lab 4  domain(policy, calculator) · application(record-only save | incremental recalc, batch rebuild, explain) · adapter(in/web, out/persistence: upsert, advisory lock)
├── excel/    Lab 2  domain · application(port/in, port/out, service) · adapter(in/web, out/persistence|spreadsheet)
├── global/   config, variant (strategy lookup), web helpers, DB pool status (shared by both labs)
└── site/     showcase pages reading bench/results
```

Layer rules are enforced by `HexagonalArchitectureTest` (ArchUnit).

## Run

```bash
cp .env.example .env            # set DB_PASSWORD, LAB_ADMIN_TOKEN
docker compose up -d --build    # http://localhost:8081
bench/run-event.sh before 1000  # Lab 1
bench/run-excel.sh after 20     # Lab 2
bench/run-query.sh              # Lab 3
bench/run-progress.sh           # Lab 4
```

All data is generated. No client code or data is used.
