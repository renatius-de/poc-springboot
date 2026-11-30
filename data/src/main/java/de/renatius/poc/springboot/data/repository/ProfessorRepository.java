package de.renatius.poc.springboot.data.repository;

import de.renatius.poc.springboot.data.entity.Professor;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface ProfessorRepository
    extends JpaRepository<Professor, UUID>, JpaSpecificationExecutor<Professor> {
}
