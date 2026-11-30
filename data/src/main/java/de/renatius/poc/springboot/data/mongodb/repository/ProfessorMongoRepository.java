package de.renatius.poc.springboot.data.mongodb.repository;

import de.renatius.poc.springboot.data.mongodb.document.ProfessorDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface ProfessorMongoRepository extends MongoRepository<ProfessorDocument, UUID> {
}
