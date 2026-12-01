package de.renatius.poc.springboot.rest.professor;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.jspecify.annotations.Nullable;

class ProfessorRestMapperTest {

  private final ProfessorRestMapper mapper = Mappers.getMapper(ProfessorRestMapper.class);

  @Test
  void toDto() {
    UUID id = UUID.randomUUID();
    Professor entity =
        Professor.builder().id(id).title("Dr.").firstName("Alan").lastName("T").build();
    assertThat(mapper.toDto(entity)).isEqualTo(new ProfessorDto(id, "Dr.", "Alan", "T"));
    assertThat(mapper.toDto(null)).isEqualTo(new ProfessorDto(null, null, "", ""));
  }

  @Test
  void toEntityForCreateIgnoresId() {
    final @Nullable Professor entity =
        mapper.toEntityForCreate(new ProfessorDto(UUID.randomUUID(), null, "Alan", "T"));
    assertThat(entity).isNotNull();
    if (entity == null) {
      return;
    }
    assertThat(entity.getId()).isNull();
    assertThat(entity.getTitle()).isNull();
    assertThat(entity.getFirstName()).isEqualTo("Alan");
    assertThat(entity.getLastName()).isEqualTo("T");
    assertThat(entity.getCourses()).isEmpty();
    assertThat(mapper.toEntityForCreate(null)).isNull();
  }

  @Test
  void toEntityForUpdateUsesPathId() {
    UUID id = UUID.randomUUID();
    final @Nullable Professor entity =
        mapper.toEntityForUpdate(id, new ProfessorDto(UUID.randomUUID(), "Dr.", "Alan", "T"));
    assertThat(entity).isNotNull();
    if (entity == null) {
      return;
    }
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getTitle()).isEqualTo("Dr.");
    assertThat(mapper.toEntityForUpdate(null, null)).isNull();
  }
}
