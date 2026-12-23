package dev.m3.lab.progress.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface ProgressPolicyJpaRepository extends JpaRepository<ProgressPolicyJpaEntity, Integer> {

    List<ProgressPolicyJpaEntity> findAllByOrderByVersionAsc();
}
