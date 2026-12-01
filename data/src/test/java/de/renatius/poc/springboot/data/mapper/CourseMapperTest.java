package de.renatius.poc.springboot.data.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Objects;
import java.util.UUID;

class CourseMapperTest {

  private final CourseMapper mapper = Mappers.getMapper(CourseMapper.class);

  @Test
  void toDtoMapsAllFields() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course entity =
        Course.builder()
            .id(id)
            .name("Algorithms")
            .room("B-204")
            .professor(Professor.builder().id(professorId).build())
            .build();

    assertThat(mapper.toDto(entity))
        .isEqualTo(new CourseDto(id, "Algorithms", "B-204", professorId));
    assertThat(mapper.toDto(null)).isEqualTo(new CourseDto(null, "", null, null));
  }

  @Test
  void toDtoHandlesMissingProfessor() {
    final Course entity = Course.builder().id(UUID.randomUUID()).name("Math").room("A1").build();

    assertThat(mapper.toDto(entity).professorId()).isNull();
  }

  @Test
  void toEntityMapsAllFieldsAndIgnoresStudents() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course entity =
        Objects.requireNonNull(
            mapper.toEntity(new CourseDto(id, "History", "C-3", professorId)),
            "Course mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getName()).isEqualTo("History");
    assertThat(entity.getRoom()).isEqualTo("C-3");
    assertThat(entity.getProfessor()).isNotNull();
    assertThat(entity.getProfessor()).extracting(Professor::getId).isEqualTo(professorId);
    assertThat(entity.getStudents()).isEmpty();
    assertThat(mapper.toEntity(null)).isNull();
  }

  @Test
  void inverseRoundTripIsStable() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course source =
        Course.builder()
            .id(id)
            .name("Biology")
            .room("D-4")
            .professor(Professor.builder().id(professorId).build())
            .build();

    final CourseDto dto = mapper.toDto(source);
    final Course roundTrip =
        Objects.requireNonNull(
            mapper.toEntity(dto), "Course mapper returned null for a non-null DTO");

    assertThat(roundTrip.getId()).isEqualTo(id);
    assertThat(roundTrip.getName()).isEqualTo("Biology");
    assertThat(roundTrip.getRoom()).isEqualTo("D-4");
    assertThat(roundTrip.getProfessor()).isNotNull();
    assertThat(roundTrip.getProfessor()).extracting(Professor::getId).isEqualTo(professorId);
    assertThat(roundTrip.getStudents()).isEmpty();
  }

  @Test
  void toEntityHandlesNullValues() {
    final Course entity =
        Objects.requireNonNull(
            mapper.toEntity(new CourseDto(null, "", null, null)),
            "Course mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isNull();
    assertThat(entity.getName()).isEqualTo("");
    assertThat(entity.getRoom()).isNull();
    assertThat(entity.getProfessor()).isNull();
    assertThat(entity.getStudents()).isEmpty();
  }

  @Test
  void mapProfessorHandlesNullAndNonNull() {
    assertThat(mapper.mapProfessor(null)).isNull();
    final UUID professorId = UUID.randomUUID();
    final Professor professor =
        Objects.requireNonNull(
            mapper.mapProfessor(professorId), "Course mapper returned null for a professor ID");
    assertThat(professor.getId()).isEqualTo(professorId);
  }
}
