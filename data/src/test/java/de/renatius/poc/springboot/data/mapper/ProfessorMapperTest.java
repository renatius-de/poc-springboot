package de.renatius.poc.springboot.data.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Objects;
import java.util.UUID;

class ProfessorMapperTest {

  private static final String DR = "Dr.";

  private final ProfessorMapper mapper = Mappers.getMapper(ProfessorMapper.class);

  @Test
  void toDtoMapsAllFields() {
    final UUID id = UUID.randomUUID();
    final Professor entity =
        Professor.builder().id(id).title(DR).firstName("Alan").lastName("Turing").build();

    assertThat(mapper.toDto(entity)).isEqualTo(new ProfessorDto(id, DR, "Alan", "Turing"));
    assertThat(mapper.toDto(null)).isEqualTo(new ProfessorDto(null, null, "", ""));
  }

  @Test
  void toEntityMapsAllFieldsAndIgnoresCourses() {
    final UUID id = UUID.randomUUID();
    final Professor entity =
        Objects.requireNonNull(
            mapper.toEntity(new ProfessorDto(id, "Prof.", "Ada", "Lovelace")),
            "Professor mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getTitle()).isEqualTo("Prof.");
    assertThat(entity.getFirstName()).isEqualTo("Ada");
    assertThat(entity.getLastName()).isEqualTo("Lovelace");
    assertThat(entity.getCourses()).isEmpty();
    assertThat(mapper.toEntity(null)).isNull();
  }

  @Test
  void inverseRoundTripIsStable() {
    final UUID id = UUID.randomUUID();
    final Professor source =
        Professor.builder().id(id).title(DR).firstName("Margaret").lastName("Hamilton").build();

    final ProfessorDto dto = mapper.toDto(source);
    final Professor roundTrip =
        Objects.requireNonNull(
            mapper.toEntity(dto), "Professor mapper returned null for a non-null DTO");

    assertThat(roundTrip.getId()).isEqualTo(id);
    assertThat(roundTrip.getTitle()).isEqualTo(DR);
    assertThat(roundTrip.getFirstName()).isEqualTo("Margaret");
    assertThat(roundTrip.getLastName()).isEqualTo("Hamilton");
    assertThat(roundTrip.getCourses()).isEmpty();
  }

  @Test
  void toEntityHandlesNullValues() {
    final Professor entity =
        Objects.requireNonNull(
            mapper.toEntity(new ProfessorDto(null, null, "", "")),
            "Professor mapper returned null for a non-null DTO");
    assertThat(entity.getId()).isNull();
    assertThat(entity.getTitle()).isNull();
    assertThat(entity.getFirstName()).isEmpty();
    assertThat(entity.getLastName()).isEmpty();
    assertThat(entity.getCourses()).isEmpty();
  }
}
