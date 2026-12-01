package de.renatius.poc.springboot.rest.student;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(config = CentralMapperConfig.class)
public interface StudentRestMapper {

  default StudentDto toDto(final @Nullable Student student) {
    if (student == null) {
      return new StudentDto(null, "", "");
    }
    return new StudentDto(
        student.getId(),
        student.getFirstName() == null ? "" : student.getFirstName(),
        student.getLastName() == null ? "" : student.getLastName());
  }

  default @Nullable Student toEntityForCreate(final @Nullable StudentDto request) {
    if (request == null) {
      return null;
    }
    final Student student = new Student();
    student.setFirstName(request.firstName());
    student.setLastName(request.lastName());
    return student;
  }

  @Mapping(target = "id", source = "id")
  @Mapping(target = "firstName", source = "request.firstName")
  @Mapping(target = "lastName", source = "request.lastName")
  @Mapping(target = "courses", ignore = true)
  default @Nullable Student toEntityForUpdate(
      final @Nullable UUID id, final @Nullable StudentDto request) {
    if (request == null) {
      return null;
    }
    final Student student = new Student();
    if (id != null) {
      student.setId(id);
    }
    student.setFirstName(request.firstName());
    student.setLastName(request.lastName());
    return student;
  }
}
