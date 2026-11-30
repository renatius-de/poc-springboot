package de.renatius.poc.springboot.data.repository;

import de.renatius.poc.springboot.data.entity.Student;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface StudentRepository
    extends JpaRepository<Student, UUID>, JpaSpecificationExecutor<Student> {
}
