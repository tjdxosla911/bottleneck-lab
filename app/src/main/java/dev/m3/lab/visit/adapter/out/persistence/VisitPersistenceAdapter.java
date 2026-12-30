package dev.m3.lab.visit.adapter.out.persistence;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import dev.m3.lab.visit.application.port.out.VisitStorePort;
import dev.m3.lab.visit.domain.Visit;
import dev.m3.lab.visit.domain.VisitReport.Count;
import dev.m3.lab.visit.domain.VisitReport.Tester;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Component
class VisitPersistenceAdapter implements VisitStorePort {

    private static final QVisitJpa v = QVisitJpa.visitJpa;

    private final VisitRepository repository;
    private final JPAQueryFactory query;

    VisitPersistenceAdapter(VisitRepository repository, JPAQueryFactory query) {
        this.repository = repository;
        this.query = query;
    }

    private static final String PAGE = Visit.Kind.PAGE.name();
    private static final String ACTION = Visit.Kind.ACTION.name();

    /** Everything in the period: page views and demo tries. */
    private static BooleanExpression since(LocalDate from, boolean bots) {
        BooleanExpression p = v.day.goe(from);
        return bots ? p : p.and(v.bot.isFalse());
    }

    private static Predicate pages(LocalDate from, boolean bots) {
        return since(from, bots).and(v.kind.eq(PAGE));
    }

    private static Predicate tries(LocalDate from, boolean bots, boolean onlyTries) {
        return onlyTries ? since(from, bots).and(v.kind.eq(ACTION)) : since(from, bots);
    }

    private static Visit toVisit(VisitJpa j) {
        return new Visit(j.at, j.ip, j.country, j.city, j.path, j.referrer, j.userAgent, j.bot,
                Visit.Kind.valueOf(j.kind), j.action, j.result);
    }

    @Override
    public void save(Visit x) {
        repository.save(new VisitJpa(x.at(), x.day(), x.ip(), x.country(), x.city(), x.path(), x.referrer(),
                x.referrerHost(), x.userAgent(), x.bot(), x.kind().name(), x.action(), x.result()));
    }

    @Override
    public long pageViews(LocalDate from, boolean bots) {
        Long n = query.select(v.count()).from(v).where(pages(from, bots)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public long tries(LocalDate from, boolean bots) {
        Long n = query.select(v.count()).from(v).where(tries(from, bots, true)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public long testers(LocalDate from, boolean bots) {
        Long n = query.select(v.ip.countDistinct()).from(v).where(tries(from, bots, true)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public List<Count> tryKinds(LocalDate from, boolean bots) {
        var count = v.count();
        return query.select(v.action, count).from(v).where(tries(from, bots, true)).groupBy(v.action)
                .orderBy(count.desc(), v.action.asc()).fetch().stream()
                .map(t -> new Count(t.get(v.action), t.get(count))).toList();
    }

    @Override
    public List<Tester> testerList(LocalDate from, boolean bots, int limit) {
        NumberExpression<Long> tried = Expressions.numberTemplate(Long.class, "sum({0})",
                new CaseBuilder().when(v.kind.eq(ACTION)).then(1L).otherwise(0L));
        NumberExpression<Long> read = Expressions.numberTemplate(Long.class, "sum({0})",
                new CaseBuilder().when(v.kind.eq(PAGE)).then(1L).otherwise(0L));
        var first = v.at.min();
        var last = v.at.max();
        return query.select(v.ip, v.country.max(), v.city.max(), tried, read, first, last).from(v)
                .where(since(from, bots)).groupBy(v.ip).having(tried.gt(0L)).orderBy(last.desc()).limit(limit)
                .fetch().stream()
                .map(t -> new Tester(t.get(v.ip), t.get(1, String.class), t.get(2, String.class), t.get(tried),
                        t.get(read), t.get(first), t.get(last))).toList();
    }

    @Override
    public List<Visit> recentTries(LocalDate from, boolean bots, int limit) {
        return query.selectFrom(v).where(tries(from, bots, true)).orderBy(v.at.desc()).limit(limit).fetch().stream()
                .map(VisitPersistenceAdapter::toVisit).toList();
    }

    @Override
    public long visitors(LocalDate from, boolean bots) {
        Long n = query.select(v.ip.countDistinct()).from(v).where(since(from, bots)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public long pathHits(LocalDate from, boolean bots, String pathPrefix) {
        Long n = query.select(v.count()).from(v).where(pages(from, bots), v.path.startsWith(pathPrefix)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public List<Count> daily(LocalDate from, boolean bots) {
        return query.select(v.day, v.count()).from(v).where(pages(from, bots)).groupBy(v.day).orderBy(v.day.asc())
                .fetch().stream().map(t -> new Count(String.valueOf(t.get(v.day)), t.get(1, Long.class))).toList();
    }

    @Override
    public List<Count> top(Dimension dimension, LocalDate from, boolean bots, int limit) {
        ComparableExpressionBase<String> col = switch (dimension) {
            case PATH -> v.path;
            case COUNTRY -> v.country;
            case REFERRER_HOST -> v.referrerHost;
        };
        var count = v.count();
        List<Tuple> rows = query.select(col, count).from(v).where(pages(from, bots), col.isNotNull())
                .groupBy(col).orderBy(count.desc(), col.asc()).limit(limit).fetch();
        return rows.stream().map(t -> new Count(t.get(col), t.get(count))).toList();
    }

    @Override
    public List<Visit> recent(LocalDate from, boolean bots, int limit) {
        return query.selectFrom(v).where(pages(from, bots)).orderBy(v.at.desc()).limit(limit).fetch().stream()
                .map(VisitPersistenceAdapter::toVisit).toList();
    }

    @Override
    @Transactional
    public long deleteBefore(Instant before) {
        return query.delete(v).where(v.at.lt(before)).execute();
    }
}
