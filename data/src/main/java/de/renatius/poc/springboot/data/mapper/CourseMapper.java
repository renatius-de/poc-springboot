package de.renatius.poc.springboot.data.mapper;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

import java.util.UUID;

@Mapper(config = CentralMapperConfig.class)
public interface CourseMapper {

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

  default @Nullable Course toEntity(final @Nullable CourseDto courseDto) {
    if (courseDto == null) {
      return null;
    }
    final Course course = new Course();
    course.setId(courseDto.id());
    course.setName(courseDto.name());
    course.setRoom(courseDto.room());
    course.setProfessor(mapProfessor(courseDto.professorId()));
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
