package dev.m3.lab.progress.domain;

import java.util.List;
import java.util.Map;

/** The V8/V9 seed for project 1, in memory. */
public final class DemoWbs {

    private DemoWbs() {
    }

    public static final StatusMapping MAPPING = new StatusMapping(Map.of(
            "대기", StatusCategory.TODO, "진행", StatusCategory.IN_PROGRESS,
            "완료", StatusCategory.DONE, "완료됨", StatusCategory.DONE));
    public static final ProgressPolicy EQUAL = new ProgressPolicy(1, Weighting.EQUAL, true, "");
    public static final ProgressPolicy HOURS = new ProgressPolicy(2, Weighting.PLANNED_HOURS, true, "");

    //                       id  parent name           status    progress hours  manual weight
    public static final List<WbsNode> NODES = List.of(
            node(1, null, "시스템 구축", null, null, null, null),
            node(2, 1L, "분석", null, null, null, 20.0),
            node(3, 2L, "요구사항 정의", "완료", 100, 40.0, 50.0),
            node(4, 2L, "현행 분석", "완료됨", 70, 24.0, 50.0),
            node(5, 1L, "설계", null, null, null, 20.0),
            node(6, 5L, "화면 설계", "진행", 60, 80.0, 50.0),
            node(7, 5L, "DB 설계", "진행", 40, null, null),
            node(8, 5L, "API 설계", "대기", 0, 32.0, 50.0),
            node(9, 1L, "개발", null, null, null, 40.0),
            node(10, 9L, "공통 모듈", "진행", 30, 120.0, 30.0),
            node(11, 9L, "업무 화면", "진행", null, 200.0, 40.0),
            node(12, 9L, "배치", "보류", 20, 60.0, 15.0),
            node(13, 9L, "인터페이스", "대기", 0, 48.0, 15.0),
            node(14, 1L, "테스트", null, null, null, 20.0),
            node(15, 14L, "단위 테스트", "대기", 0, 40.0, 50.0),
            node(16, 14L, "통합 테스트", "대기", 0, 60.0, 50.0));

    public static WbsNode node(long id, Long parent, String name, String status, Integer progress, Double hours, Double weight) {
        return new WbsNode(id, parent, String.valueOf(id), String.format("%04d", id), name, status, progress, hours, weight);
    }
}
