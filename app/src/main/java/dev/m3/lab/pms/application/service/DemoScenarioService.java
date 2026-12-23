package dev.m3.lab.pms.application.service;

import dev.m3.lab.pms.application.port.in.ResetDemoUseCase;
import dev.m3.lab.pms.application.port.out.PmsReadPort.HistoryEntry;
import dev.m3.lab.pms.application.port.out.PmsReadPort.TaskRow;
import dev.m3.lab.pms.application.port.out.PmsWritePort;
import dev.m3.lab.pms.domain.BusinessCalendar;
import dev.m3.lab.pms.domain.WorkItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A small project in mid-flight: analysis nearly done, design under review, development started, one task late.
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
        phase(tasks, 10, "1.1", "0001.0001", "분석", 20);
        leaf(tasks, 11, 10, "1.1.1", "0001.0001.0001", "요구사항 정의", t, -16, -9);
        leaf(tasks, 12, 10, "1.1.2", "0001.0001.0002", "현행 시스템 분석", t, -13, -7);
        phase(tasks, 20, "1.2", "0001.0002", "설계", 30);
        leaf(tasks, 21, 20, "1.2.1", "0001.0002.0001", "화면 설계", t, -7, 3);
        leaf(tasks, 22, 20, "1.2.2", "0001.0002.0002", "DB 설계", t, -5, 2);
        phase(tasks, 30, "1.3", "0001.0003", "개발", 40);
        leaf(tasks, 31, 30, "1.3.1", "0001.0003.0001", "공통 모듈", t, -3, 8);
        leaf(tasks, 32, 30, "1.3.2", "0001.0003.0002", "일정 관리 화면", t, 1, 12);
        leaf(tasks, 33, 30, "1.3.3", "0001.0003.0003", "결함 조치", t, -2, 6);
        phase(tasks, 40, "1.4", "0001.0004", "테스트", 10);
        leaf(tasks, 41, 40, "1.4.1", "0001.0004.0001", "통합 테스트", t, 10, 18);

        List<WorkItem> items = List.of(
                item(101, 11, "REQ", "회원 요구사항 정의서", "kim", "APPROVED", false),
                item(102, 11, "REQ", "일정 요구사항 정의서", "lee", "APPROVED", false),
                item(103, 11, "REQ", "권한 요구사항 정의서", "kim", "REVIEWED", false),
                item(104, 12, "REQ", "현행 업무 흐름도", "lee", "APPROVED", false),
                item(105, 12, "REQ", "현행 데이터 분석서", "kim", "REVIEW", false),
                item(106, 21, "REQ", "메인 대시보드 화면 설계", "kim", "REVIEW", false),
                item(107, 21, "REQ", "WBS 화면 설계", "lee", "DRAFT", false),
                item(108, 21, "REQ", "결재 화면 설계", "kim", "DRAFT", false),
                item(109, 22, "REQ", "ERD", "lee", "REVIEWED", false),
                item(110, 22, "REQ", "테이블 정의서", "lee", "DRAFT", false),
                item(111, 31, "DEV", "공통 코드 API", "kim", "CODING", false),
                item(112, 31, "DEV", "권한 체크 모듈", "lee", "CR", false),
                item(113, 31, "DEV", "엑셀 다운로드 공통", "kim", "START", false),
                item(114, 32, "DEV", "WBS 트리 조회", "lee", "START", false),
                item(115, 32, "DEV", "진척률 입력", "kim", "START", false),
                item(116, 33, "DEF", "정렬 순서 오류", "kim", "FIXED", true),
                item(117, 33, "DEF", "권한 없는 버튼 노출", "lee", "FIXING", false),
                item(118, 33, "DEF", "날짜 입력 검증 누락", "kim", "VERIFIED", false),
                item(119, 41, "DEV", "통합 테스트 시나리오", "lee", "START", false));

        var at = clock.now();
        List<HistoryEntry> history = List.of(
                new HistoryEntry(116, "park", "FIXED", "FIXED", "REJECT", "반려 · 상태 유지", at.minusMinutes(40)),
                new HistoryEntry(112, "lee", "CODING", "CR", "FORWARD", "리뷰 요청", at.minusMinutes(25)),
                new HistoryEntry(109, "park", "REVIEW", "REVIEWED", "FORWARD", "검토 완료", at.minusMinutes(10)));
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

    private static WorkItem item(long id, long task, String type, String title, String who, String step, boolean rejected) {
        return new WorkItem(id, task, type, title, who, step, rejected);
    }
}
