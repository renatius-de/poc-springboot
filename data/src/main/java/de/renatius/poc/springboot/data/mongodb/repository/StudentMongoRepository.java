package de.renatius.poc.springboot.data.mongodb.repository;

import de.renatius.poc.springboot.data.mongodb.document.StudentDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface StudentMongoRepository extends MongoRepository<StudentDocument, UUID> {
}
