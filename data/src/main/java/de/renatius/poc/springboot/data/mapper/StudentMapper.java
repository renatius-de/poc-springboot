package de.renatius.poc.springboot.data.mapper;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public interface StudentMapper {

  default StudentDto toDto(final @Nullable Student student) {
    if (student == null) {
      return new StudentDto(null, "", "");
    }
    return new StudentDto(
        student.getId(),
        student.getFirstName() == null ? "" : student.getFirstName(),
        student.getLastName() == null ? "" : student.getLastName());
  }

  default @Nullable Student toEntity(final @Nullable StudentDto studentDto) {
    if (studentDto == null) {
      return null;
    }
    final Student student = new Student();
    student.setId(studentDto.id());
    student.setFirstName(studentDto.firstName());
    student.setLastName(studentDto.lastName());
    return student;
  }
}
