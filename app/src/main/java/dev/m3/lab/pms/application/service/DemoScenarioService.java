package dev.m3.lab.pms.application.service;

import dev.m3.lab.pms.application.port.in.ResetDemoUseCase;
import dev.m3.lab.pms.application.port.out.PmsReadPort.HistoryEntry;
import dev.m3.lab.pms.application.port.out.PmsReadPort.TaskRow;
import dev.m3.lab.pms.application.port.out.PmsWritePort;
import dev.m3.lab.pms.domain.BusinessCalendar;
import dev.m3.lab.pms.domain.Trace;
import dev.m3.lab.pms.domain.WorkItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A small project in mid-flight: sign-up has reached test and migration, the rest trails behind.
 * Dates are business-day offsets from today, so planned progress always means something.
 */
@Service
public class DemoScenarioService implements ResetDemoUseCase {

    private final PmsWritePort write;
    private final PmsClock clock;

    public DemoScenarioService(PmsWritePort write, PmsClock clock) {
        this.write = write;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void reset() {
        LocalDate t = clock.today();
        List<TaskRow> tasks = new ArrayList<>();
        tasks.add(new TaskRow(1, null, "1", "0001", "고객 포털 구축", null, null, null));
        phase(tasks, 10, "1.1", "0001.0001", "회원", 30);
        leaf(tasks, 11, 10, "1.1.1", "0001.0001.0001", "회원가입", t, -18, -2);
        leaf(tasks, 12, 10, "1.1.2", "0001.0001.0002", "로그인 · 권한", t, -12, 4);
        phase(tasks, 20, "1.2", "0001.0002", "일정 관리", 50);
        leaf(tasks, 21, 20, "1.2.1", "0001.0002.0001", "WBS 조회", t, -8, 8);
        leaf(tasks, 22, 20, "1.2.2", "0001.0002.0002", "진척률 입력", t, -3, 12);
        phase(tasks, 30, "1.3", "0001.0003", "공지", 20);
        leaf(tasks, 31, 30, "1.3.1", "0001.0003.0001", "공지 게시판", t, 2, 15);

        // Parents before children. Chain: 요구사항 > 설계 > 개발 > 테스트 (> 결함) > 이행 > 산출물.
        List<WorkItem> items = List.of(
                item(101, 11, null, "REQ", "회원가입 요구사항", "kim", "APPROVED", false),
                item(102, 11, 101L, "DES", "회원가입 화면 설계", "kim", "APPROVED", false),
                item(103, 11, 102L, "DEV", "회원가입 API", "lee", "DONE", false),
                item(104, 11, 103L, "TST", "회원가입 통합 테스트", "lee", "RAN", false),
                item(105, 11, 104L, "DEF", "중복 가입 허용", "kim", "FIXED", true),
                item(106, 11, 104L, "MIG", "기존 회원 데이터 이행", "lee", "PLAN", false),
                item(107, 11, 106L, "DOC", "회원 이행 결과서", "lee", "DRAFT", false),
                item(111, 12, null, "REQ", "로그인 요구사항", "kim", "APPROVED", false),
                item(112, 12, 111L, "DES", "로그인 화면 설계", "kim", "APPROVED", false),
                item(113, 12, 112L, "DEV", "로그인 API", "kim", "CR", false),
                item(114, 12, 112L, "DEV", "비밀번호 재설정", "lee", "CODING", false),
                item(115, 12, null, "REQ", "권한 요구사항", "lee", "REVIEWED", false),
                item(116, 12, 115L, "DES", "권한 체크 설계", "lee", "REVIEW", false),
                item(121, 21, null, "REQ", "WBS 조회 요구사항", "lee", "APPROVED", false),
                item(122, 21, 121L, "DES", "WBS 트리 화면 설계", "lee", "REVIEW", false),
                item(123, 21, 121L, "DES", "WBS 엑셀 다운로드 설계", "kim", "DRAFT", false),
                item(131, 22, null, "REQ", "진척률 입력 요구사항", "kim", "REVIEWED", false),
                item(141, 31, null, "REQ", "공지 게시판 요구사항", "lee", "DRAFT", false));
        Trace.check(items);

        var at = clock.now();
        List<HistoryEntry> history = List.of(
                new HistoryEntry(105, "park", "FIXED", "FIXED", "REJECT", "반려 · 상태 유지", at.minusMinutes(40)),
                new HistoryEntry(113, "kim", "CODING", "CR", "FORWARD", "리뷰 요청", at.minusMinutes(25)),
                new HistoryEntry(104, "lee", "RUNNING", "RAN", "FORWARD", "수행 완료", at.minusMinutes(10)));
        write.replaceScenario(tasks, items, history);
    }

    private static void phase(List<TaskRow> tasks, long id, String code, String key, String name, double weight) {
        tasks.add(new TaskRow(id, 1L, code, key, name, weight, null, null));
    }

    private static void leaf(List<TaskRow> tasks, long id, long parent, String code, String key, String name,
                             LocalDate today, int from, int to) {
        tasks.add(new TaskRow(id, parent, code, key, name, 1.0,
                BusinessCalendar.shift(today, from), BusinessCalendar.shift(today, to)));
    }

    private static WorkItem item(long id, long task, Long parent, String type, String title, String who, String step,
                                 boolean rejected) {
        return new WorkItem(id, task, parent, type, title, who, step, rejected);
    }
}
