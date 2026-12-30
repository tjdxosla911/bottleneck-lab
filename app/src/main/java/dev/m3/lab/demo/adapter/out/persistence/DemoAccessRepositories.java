package dev.m3.lab.demo.adapter.out.persistence;

import dev.m3.lab.demo.adapter.out.persistence.DemoAccessEntities.DemoRequestJpa;
import dev.m3.lab.demo.adapter.out.persistence.DemoAccessEntities.DemoTokenJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface DemoTokenRepository extends JpaRepository<DemoTokenJpa, Long> {

    Optional<DemoTokenJpa> findByTokenHash(String tokenHash);

    List<DemoTokenJpa> findAllByOrderByCreatedAtDesc();

    /** Compare-and-set: two runs started at once cannot both take the last run. */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DemoTokenJpa t set t.usedRuns = t.usedRuns + 1, t.lastUsedAt = :now"
            + " where t.id = :id and t.revoked = false and t.expiresAt > :now and t.usedRuns < t.maxRuns")
    int useRun(long id, Instant now);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DemoTokenJpa t set t.usedRuns = t.usedRuns - 1 where t.id = :id and t.usedRuns > 0")
    int giveBackRun(long id);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DemoTokenJpa t set t.revoked = true where t.id = :id")
    int revoke(long id);
}

interface DemoRequestRepository extends JpaRepository<DemoRequestJpa, Long> {

    List<DemoRequestJpa> findTop100ByOrderByCreatedAtDesc();

    long countByIpAndCreatedAtAfter(String ip, Instant since);

    long countByStatus(String status);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update DemoRequestJpa r set r.status = :status where r.id = :id")
    int setStatus(long id, String status);
}
