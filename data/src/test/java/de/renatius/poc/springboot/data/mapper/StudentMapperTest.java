package de.renatius.poc.springboot.data.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Student;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Objects;
import java.util.UUID;

class StudentMapperTest {

  private final StudentMapper mapper = Mappers.getMapper(StudentMapper.class);

  @Test
  void toDtoMapsAllFields() {
    final UUID id = UUID.randomUUID();
    final Student entity = Student.builder().id(id).firstName("Ada").lastName("Lovelace").build();

    assertThat(mapper.toDto(entity)).isEqualTo(new StudentDto(id, "Ada", "Lovelace"));
    assertThat(mapper.toDto(null)).isEqualTo(new StudentDto(null, "", ""));
  }

  @Test
  void toEntityMapsAllFieldsAndIgnoresCourses() {
    final UUID id = UUID.randomUUID();
    final Student entity =
        Objects.requireNonNull(
            mapper.toEntity(new StudentDto(id, "Alan", "Turing")),
            "Student mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getFirstName()).isEqualTo("Alan");
    assertThat(entity.getLastName()).isEqualTo("Turing");
    assertThat(entity.getCourses()).isEmpty();
    assertThat(mapper.toEntity(null)).isNull();
  }

  @Test
  void inverseRoundTripIsStable() {
    final UUID id = UUID.randomUUID();
    final Student source = Student.builder().id(id).firstName("Grace").lastName("Hopper").build();

    final StudentDto dto = mapper.toDto(source);
    final Student roundTrip =
        Objects.requireNonNull(
            mapper.toEntity(dto), "Student mapper returned null for a non-null DTO");

    assertThat(roundTrip.getId()).isEqualTo(id);
    assertThat(roundTrip.getFirstName()).isEqualTo("Grace");
    assertThat(roundTrip.getLastName()).isEqualTo("Hopper");
    assertThat(roundTrip.getCourses()).isEmpty();
  }

  @Test
  void toEntityHandlesNullValues() {
    final Student entity =
        Objects.requireNonNull(
            mapper.toEntity(new StudentDto(null, "", "")),
            "Student mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isNull();
    assertThat(entity.getFirstName()).isEqualTo("");
    assertThat(entity.getLastName()).isEqualTo("");
    assertThat(entity.getCourses()).isEmpty();
  }
}
