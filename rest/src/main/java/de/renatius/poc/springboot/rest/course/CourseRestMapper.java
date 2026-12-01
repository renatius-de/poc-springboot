package de.renatius.poc.springboot.rest.course;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

import java.util.UUID;

@Mapper(config = CentralMapperConfig.class)
public interface CourseRestMapper {

  default CourseDto toDto(final @Nullable Course course) {
    if (course == null) {
      return new CourseDto(null, "", null, null);
    }
    return new CourseDto(
        course.getId(),
        course.getName() == null ? "" : course.getName(),
        course.getRoom(),
        mapProfessorId(course.getProfessor()));
  }

  default @Nullable Course toEntityForCreate(final @Nullable CourseDto request) {
    if (request == null) {
      return null;
    }
    final Course course = new Course();
    course.setName(request.name());
    course.setRoom(request.room());
    course.setProfessor(mapProfessor(request.professorId()));
    return course;
  }

  default @Nullable Course toEntityForUpdate(
      final @Nullable UUID id, final @Nullable CourseDto request) {
    if (request == null) {
      return null;
    }
    final Course course = new Course();
    if (id != null) {
      course.setId(id);
    }
    course.setName(request.name());
    course.setRoom(request.room());
    course.setProfessor(mapProfessor(request.professorId()));
    return course;
  }

  default @Nullable Professor mapProfessor(final @Nullable UUID professorId) {
    if (professorId == null) {
      return null;
    }
    final Professor professor = new Professor();
    professor.setId(professorId);
    return professor;
  }

  default @Nullable UUID mapProfessorId(final @Nullable Professor professor) {
    return professor == null ? null : professor.getId();
  }
}
