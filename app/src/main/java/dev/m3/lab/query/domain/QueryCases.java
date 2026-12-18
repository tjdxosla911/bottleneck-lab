package dev.m3.lab.query.domain;

import java.util.List;
import java.util.Optional;

/** The cases, written as they typically appear in SI code reviews. Data: 1,000,000 fake PMS tasks. */
public final class QueryCases {

    private QueryCases() {
    }

    public static final List<QueryCase> ALL = List.of(
            new QueryCase("function-on-column",
                    "인덱스 컬럼에 함수를 씌움",
                    "\"특정 시간대에 수정된 업무\" 조회가 인덱스가 있는데도 느림",
                    "인덱스에는 updated_at 원래 값이 저장되어 있다. to_char(updated_at)로 비교하면 DB는 100만 행 모두에 함수를 적용해 본 뒤에야 비교할 수 있다.",
                    "컬럼은 그대로 두고, 비교 값을 범위로 바꾼다 (>= 시작 AND < 끝).",
                    Probe.of("SELECT id, name, updated_at FROM task WHERE to_char(updated_at, 'YYYY-MM-DD HH24') = '2026-11-20 14'"),
                    Probe.of("SELECT id, name, updated_at FROM task WHERE updated_at >= TIMESTAMP '2026-11-20 14:00' AND updated_at < TIMESTAMP '2026-11-20 15:00'")),
            new QueryCase("cast-on-column",
                    "인덱스 컬럼을 형변환함",
                    "업무 번호로 한 건 찾는 화면이 0.1초 넘게 걸림",
                    "파라미터를 문자열로 받아 컬럼 쪽을 CAST 하면, DB는 기본키 인덱스 대신 전체를 읽는다. "
                            + "Oracle·MySQL에서는 타입이 다를 때 DB가 몰래(묵시적으로) 컬럼을 변환해 같은 일이 생긴다.",
                    "컬럼이 아니라 파라미터의 타입을 컬럼에 맞춘다.",
                    Probe.of("SELECT * FROM task WHERE CAST(id AS TEXT) = '777777'"),
                    Probe.of("SELECT * FROM task WHERE id = 777777")),
            new QueryCase("leading-wildcard",
                    "LIKE '%검색어%' (앞에 와일드카드)",
                    "작업명 검색이 항상 느림",
                    "B-Tree 인덱스는 앞글자부터 정렬되어 있다. 앞이 '%'이면 시작 위치를 정할 방법이 사라져 전체를 읽는다.",
                    "업무 협의로 \"작업 번호로 시작\" 검색으로 바꾸고 접두 검색용 인덱스(varchar_pattern_ops)를 탄다. "
                            + "중간 일치가 꼭 필요하면 pg_trgm 같은 전문 검색 인덱스를 쓴다.",
                    Probe.of("SELECT id, name FROM task WHERE name LIKE '%777777%'"),
                    Probe.of("SELECT id, name FROM task WHERE name LIKE '작업 777777 %'")),
            new QueryCase("missing-leading-column",
                    "조건이 복합 인덱스의 두 번째 컬럼부터 시작함",
                    "(project_id, status) 인덱스가 있는데 \"상태 + 종료일\" 조회는 느림",
                    "복합 인덱스는 첫 컬럼 순으로 정렬된다. status만 조건으로 주면 project_id 순서로 정렬된 인덱스를 처음부터 끝까지 훑게 된다.",
                    "실제 조회 패턴(상태 + 기간)에 맞는 순서로 인덱스를 만든다: (status, planned_end).",
                    Probe.of("SELECT id, project_id, name, planned_end FROM task WHERE status = 'HOLD' AND planned_end BETWEEN DATE '2026-03-01' AND DATE '2026-03-07'")
                            .without("idx_task_status_end"),
                    Probe.of("SELECT id, project_id, name, planned_end FROM task WHERE status = 'HOLD' AND planned_end BETWEEN DATE '2026-03-01' AND DATE '2026-03-07'")),
            new QueryCase("select-star",
                    "SELECT * 대신 필요한 컬럼만 (커버링 인덱스)",
                    "담당자별 업무 현황 조회가 데이터가 늘수록 느려짐",
                    "SELECT * 이면 인덱스로 행 위치를 찾은 뒤 테이블에서 행 전체를 다시 읽어야 한다 (행마다 테이블 접근).",
                    "화면에 필요한 컬럼만 조회하고, 그 컬럼을 전부 인덱스에 포함(INCLUDE)해 인덱스만 읽고 끝낸다 (Index Only Scan). "
                            + "조회 컬럼이 전부 들어 있어야 효과가 난다: 처음 만든 인덱스는 id를 빠뜨려 실패했고, V6에서 id를 넣어 다시 만들었다.",
                    Probe.of("SELECT * FROM task WHERE assignee = '김민준'"),
                    Probe.of("SELECT id, status, progress, planned_end FROM task WHERE assignee = '김민준'")),
            new QueryCase("index-hint",
                    "인덱스 힌트로 강제했더니 더 느려짐",
                    "\"인덱스를 안 탄다\"며 인덱스를 강제했더니 오히려 2배 느려짐",
                    "진행중 업무는 전체의 40%다. 인덱스를 강제하면 40만 행을 한 건씩 찾아가며 같은 페이지를 수십 번 다시 읽는다. "
                            + "옵티마이저가 고른 비트맵 스캔은 인덱스로 읽을 페이지만 추린 뒤 각 페이지를 한 번씩만 읽는다.",
                    "힌트를 빼고 옵티마이저에 맡긴다. 많이 가져오는 화면이면 조회 범위(페이징·기간)를 줄이는 쪽을 먼저 본다.",
                    Probe.of("SELECT id, name FROM task WHERE status = 'IN_PROGRESS'").forcingIndex(),
                    Probe.of("SELECT id, name FROM task WHERE status = 'IN_PROGRESS'")));

    public static Optional<QueryCase> find(String id) {
        return ALL.stream().filter(c -> c.id().equals(id)).findFirst();
    }
}
