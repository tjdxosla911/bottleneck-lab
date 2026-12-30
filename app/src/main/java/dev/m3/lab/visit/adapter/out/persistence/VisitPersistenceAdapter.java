package dev.m3.lab.visit.adapter.out.persistence;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.jpa.impl.JPAQueryFactory;
import dev.m3.lab.visit.application.port.out.VisitStorePort;
import dev.m3.lab.visit.domain.Visit;
import dev.m3.lab.visit.domain.VisitReport.Count;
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

    private static Predicate since(LocalDate from, boolean bots) {
        BooleanExpression p = v.day.goe(from);
        return bots ? p : p.and(v.bot.isFalse());
    }

    @Override
    public void save(Visit x) {
        repository.save(new VisitJpa(x.at(), x.day(), x.ip(), x.country(), x.city(), x.path(), x.referrer(),
                x.referrerHost(), x.userAgent(), x.bot()));
    }

    @Override
    public long pageViews(LocalDate from, boolean bots) {
        Long n = query.select(v.count()).from(v).where(since(from, bots)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public long visitors(LocalDate from, boolean bots) {
        Long n = query.select(v.ip.countDistinct()).from(v).where(since(from, bots)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public long pathHits(LocalDate from, boolean bots, String pathPrefix) {
        Long n = query.select(v.count()).from(v).where(since(from, bots), v.path.startsWith(pathPrefix)).fetchOne();
        return n == null ? 0 : n;
    }

    @Override
    public List<Count> daily(LocalDate from, boolean bots) {
        return query.select(v.day, v.count()).from(v).where(since(from, bots)).groupBy(v.day).orderBy(v.day.asc())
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
        List<Tuple> rows = query.select(col, count).from(v).where(since(from, bots), col.isNotNull())
                .groupBy(col).orderBy(count.desc(), col.asc()).limit(limit).fetch();
        return rows.stream().map(t -> new Count(t.get(col), t.get(count))).toList();
    }

    @Override
    public List<Visit> recent(LocalDate from, boolean bots, int limit) {
        return query.selectFrom(v).where(since(from, bots)).orderBy(v.at.desc()).limit(limit).fetch().stream()
                .map(j -> new Visit(j.at, j.ip, j.country, j.city, j.path, j.referrer, j.userAgent, j.bot)).toList();
    }

    @Override
    @Transactional
    public long deleteBefore(Instant before) {
        return query.delete(v).where(v.at.lt(before)).execute();
    }
}
