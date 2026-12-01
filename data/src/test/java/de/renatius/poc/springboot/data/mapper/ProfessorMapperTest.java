package de.renatius.poc.springboot.data.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;

import org.junit.jupiter.api.Test;
import org.jspecify.annotations.Nullable;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

class ProfessorMapperTest {

  private final ProfessorMapper mapper = Mappers.getMapper(ProfessorMapper.class);

  @Test
  void toDtoMapsAllFields() {
    final UUID id = UUID.randomUUID();
    final Professor entity = Professor.builder().id(id).title("Dr.").firstName("Alan").lastName("Turing").build();

    assertThat(mapper.toDto(entity)).isEqualTo(new ProfessorDto(id, "Dr.", "Alan", "Turing"));
    assertThat(mapper.toDto(null)).isEqualTo(new ProfessorDto(null, null, "", ""));
  }

  @Test
  void toEntityMapsAllFieldsAndIgnoresCourses() {
    final UUID id = UUID.randomUUID();
    final @Nullable Professor entity = mapper.toEntity(new ProfessorDto(id, "Prof.", "Ada", "Lovelace"));

    assertThat(entity).isNotNull();
    if (entity == null) {
      return;
    }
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
    final Professor source = Professor.builder().id(id).title("Dr.").firstName("Margaret").lastName("Hamilton").build();

    final ProfessorDto dto = mapper.toDto(source);
    final @Nullable Professor roundTrip = mapper.toEntity(dto);
    assertThat(roundTrip).isNotNull();
    if (roundTrip == null) {
      return;
    }

    assertThat(roundTrip.getId()).isEqualTo(id);
    assertThat(roundTrip.getTitle()).isEqualTo("Dr.");
    assertThat(roundTrip.getFirstName()).isEqualTo("Margaret");
    assertThat(roundTrip.getLastName()).isEqualTo("Hamilton");
    assertThat(roundTrip.getCourses()).isEmpty();
  }

  @Test
  void toEntityHandlesNullValues() {
    final @Nullable Professor entity = mapper.toEntity(new ProfessorDto(null, null, "", ""));

    assertThat(entity).isNotNull();
    if (entity == null) {
      return;
    }
    assertThat(entity.getId()).isNull();
    assertThat(entity.getTitle()).isNull();
    assertThat(entity.getFirstName()).isEqualTo("");
    assertThat(entity.getLastName()).isEqualTo("");
    assertThat(entity.getCourses()).isEmpty();
  }
}
