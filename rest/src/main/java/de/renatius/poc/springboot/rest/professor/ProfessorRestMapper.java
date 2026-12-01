package de.renatius.poc.springboot.rest.professor;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.entity.Professor;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.UUID;

@Mapper(config = CentralMapperConfig.class)
public interface ProfessorRestMapper {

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

  default @Nullable Professor toEntityForCreate(final @Nullable ProfessorDto request) {
    if (request == null) {
      return null;
    }
    final Professor professor = new Professor();
    professor.setTitle(request.title());
    professor.setFirstName(request.firstName());
    professor.setLastName(request.lastName());
    return professor;
  }

  @Mapping(target = "id", source = "id")
  @Mapping(target = "title", source = "request.title")
  @Mapping(target = "firstName", source = "request.firstName")
  @Mapping(target = "lastName", source = "request.lastName")
  @Mapping(target = "courses", ignore = true)
  default @Nullable Professor toEntityForUpdate(
      final @Nullable UUID id, final @Nullable ProfessorDto request) {
    if (request == null) {
      return null;
    }
    final Professor professor = new Professor();
    if (id != null) {
      professor.setId(id);
    }
    professor.setTitle(request.title());
    professor.setFirstName(request.firstName());
    professor.setLastName(request.lastName());
    return professor;
  }
}
