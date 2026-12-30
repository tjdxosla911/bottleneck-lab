package dev.m3.lab.visit.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface VisitRepository extends JpaRepository<VisitJpa, Long> { }
