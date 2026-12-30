package dev.m3.lab.visit.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

interface TrafficMinuteRepository extends JpaRepository<TrafficMinuteJpa, Instant> {

    List<TrafficMinuteJpa> findByMinuteGreaterThanEqualAndMinuteLessThanOrderByMinuteAsc(Instant from, Instant to);

    @Transactional
    @Modifying
    @Query("delete from TrafficMinuteJpa t where t.minute < :before")
    int deleteBefore(Instant before);
}
