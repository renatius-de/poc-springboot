package de.renatius.poc.springboot.data.mapper;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public interface ProfessorMapper {

  default ProfessorDto toDto(final @Nullable Professor professor) {
    if (professor == null) {
      return new ProfessorDto(null, null, "", "");
    }
    return new ProfessorDto(
        professor.getId(),
        professor.getTitle(),
        professor.getFirstName() == null ? "" : professor.getFirstName(),
        professor.getLastName() == null ? "" : professor.getLastName());
  }

  default @Nullable Professor toEntity(final @Nullable ProfessorDto professorDto) {
    if (professorDto == null) {
      return null;
    }
    final Professor professor = new Professor();
    professor.setId(professorDto.id());
    professor.setTitle(professorDto.title());
    professor.setFirstName(professorDto.firstName());
    professor.setLastName(professorDto.lastName());
    return professor;
  }
}
