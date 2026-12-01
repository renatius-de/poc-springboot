package de.renatius.poc.springboot.rest.student;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Objects;
import java.util.UUID;

class StudentRestMapperTest {

  private final StudentRestMapper mapper = Mappers.getMapper(StudentRestMapper.class);

  @Test
  void toDto() {
    UUID id = UUID.randomUUID();
    Student entity = Student.builder().id(id).firstName("Ada").lastName("L").build();
    assertThat(mapper.toDto(entity)).isEqualTo(new StudentDto(id, "Ada", "L"));
    assertThat(mapper.toDto(null)).isEqualTo(new StudentDto(null, "", ""));
  }

  @Test
  void toEntityForCreateIgnoresId() {
    final Student entity =
        Objects.requireNonNull(
            mapper.toEntityForCreate(new StudentDto(UUID.randomUUID(), "Ada", "L")),
            "Student REST mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isNull();
    assertThat(entity.getFirstName()).isEqualTo("Ada");
    assertThat(entity.getLastName()).isEqualTo("L");
    assertThat(entity.getCourses()).isEmpty();
    assertThat(mapper.toEntityForCreate(null)).isNull();
  }

  @Test
  void toEntityForUpdateUsesPathId() {
    UUID id = UUID.randomUUID();
    final Student entity =
        Objects.requireNonNull(
            mapper.toEntityForUpdate(id, new StudentDto(UUID.randomUUID(), "Ada", "L")),
            "Student REST mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getFirstName()).isEqualTo("Ada");
    assertThat(entity.getLastName()).isEqualTo("L");
    assertThat(mapper.toEntityForUpdate(null, null)).isNull();
  }
}
