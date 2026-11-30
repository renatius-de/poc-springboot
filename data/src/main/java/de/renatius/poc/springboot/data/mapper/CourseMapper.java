package de.renatius.poc.springboot.data.mapper;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;

import org.mapstruct.InheritInverseConfiguration;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(config = CentralMapperConfig.class)
public interface CourseMapper {

  @Mapping(target = "id", source = "id")
  @Mapping(target = "name", source = "name")
  @Mapping(target = "room", source = "room")
  @Mapping(target = "professorId", source = "professor.id")
  CourseDto toDto(Course course);

  @InheritInverseConfiguration
  @Mapping(target = "students", ignore = true)
  @Mapping(target = "professor", source = "professorId")
  Course toEntity(CourseDto courseDto);

  default Professor mapProfessor(final UUID professorId) {
    if (professorId == null) {
      return null;
    }
    final Professor professor = new Professor();
    professor.setId(professorId);
    return professor;
  }
}
