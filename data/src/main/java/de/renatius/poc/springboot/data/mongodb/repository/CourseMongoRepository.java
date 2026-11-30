package de.renatius.poc.springboot.data.mongodb.repository;

import de.renatius.poc.springboot.data.mongodb.document.CourseDocument;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface CourseMongoRepository extends MongoRepository<CourseDocument, UUID> {
}
