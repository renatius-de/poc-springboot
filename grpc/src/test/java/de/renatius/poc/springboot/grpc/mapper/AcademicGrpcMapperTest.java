package de.renatius.poc.springboot.grpc.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.grpc.v1.Course;
import de.renatius.poc.springboot.grpc.v1.Professor;
import de.renatius.poc.springboot.grpc.v1.SearchCoursesResponse;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsResponse;
import de.renatius.poc.springboot.grpc.v1.SearchStudentsResponse;
import de.renatius.poc.springboot.grpc.v1.Student;

import org.junit.jupiter.api.Test;
import org.jspecify.annotations.Nullable;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.UUID;

class AcademicGrpcMapperTest {

  private final AcademicGrpcMapper mapper = Mappers.getMapper(AcademicGrpcMapper.class);

  @Test
  void mapsStudent() {
    final UUID id = UUID.randomUUID();
    final @Nullable Student proto = mapper.toProto(new StudentDto(id, "Ada", "Lovelace"));
    assertThat(proto).isNotNull();
    if (proto == null) {
      return;
    }
    assertThat(proto.getId()).isEqualTo(id.toString());
    assertThat(proto.getFirstName()).isEqualTo("Ada");
    assertThat(proto.getLastName()).isEqualTo("Lovelace");
  }

  @Test
  void mapsNullsToNull() {
    assertThat(mapper.toProto((StudentDto) null)).isNull();
    assertThat(mapper.toProto((ProfessorDto) null)).isNull();
    assertThat(mapper.toProto((CourseDto) null)).isNull();
  }

  @Test
  void mapsProfessorWithAndWithoutTitle() {
    final UUID id = UUID.randomUUID();
    final @Nullable Professor withTitle = mapper.toProto(new ProfessorDto(id, "Dr.", "Alan", "Turing"));
    assertThat(withTitle).isNotNull();
    if (withTitle == null) {
      return;
    }
    assertThat(withTitle.getId()).isEqualTo(id.toString());
    assertThat(withTitle.getTitle()).isEqualTo("Dr.");
    assertThat(withTitle.getFirstName()).isEqualTo("Alan");
    assertThat(withTitle.getLastName()).isEqualTo("Turing");
    final @Nullable Professor withoutTitle = mapper.toProto(new ProfessorDto(id, null, "Alan", "Turing"));
    assertThat(withoutTitle).isNotNull();
    if (withoutTitle != null) {
      assertThat(withoutTitle.getTitle()).isEmpty();
    }
  }

  @Test
  void mapsCourseWithAndWithoutOptionalFields() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final @Nullable Course full = mapper.toProto(new CourseDto(id, "Math", "A1", professorId));
    assertThat(full).isNotNull();
    if (full == null) {
      return;
    }
    assertThat(full.getId()).isEqualTo(id.toString());
    assertThat(full.getName()).isEqualTo("Math");
    assertThat(full.getRoom()).isEqualTo("A1");
    assertThat(full.getProfessorId()).isEqualTo(professorId.toString());

    final @Nullable Course minimal = mapper.toProto(new CourseDto(id, "Math", null, null));
    assertThat(minimal).isNotNull();
    if (minimal == null) {
      return;
    }
    assertThat(minimal.getRoom()).isEmpty();
    assertThat(minimal.getProfessorId()).isEmpty();
  }

  @Test
  void mapsStudentPage() {
    final Page<StudentDto> page = new PageImpl<>(
        List.of(new StudentDto(UUID.randomUUID(), "A", "B")), PageRequest.of(1, 1), 3);
    final SearchStudentsResponse response = mapper.toStudentSearchResponse(page);
    assertThat(response.getStudentsCount()).isEqualTo(1);
    assertThat(response.getTotalElements()).isEqualTo(3);
    assertThat(response.getTotalPages()).isEqualTo(3);
    assertThat(response.getPage()).isEqualTo(1);
    assertThat(response.getSize()).isEqualTo(1);
  }

  @Test
  void mapsProfessorPage() {
    final Page<ProfessorDto> page = new PageImpl<>(
        List.of(new ProfessorDto(UUID.randomUUID(), null, "A", "B")), PageRequest.of(0, 2), 1);
    final SearchProfessorsResponse response = mapper.toProfessorSearchResponse(page);
    assertThat(response.getProfessorsCount()).isEqualTo(1);
    assertThat(response.getTotalElements()).isEqualTo(1);
    assertThat(response.getSize()).isEqualTo(2);
  }

  @Test
  void mapsEmptyCoursePage() {
    final SearchCoursesResponse empty = mapper.toCourseSearchResponse(Page.empty());
    assertThat(empty.getCoursesCount()).isZero();
    final Page<CourseDto> page = new PageImpl<>(List.of(new CourseDto(UUID.randomUUID(), "N", "R", null)));
    assertThat(mapper.toCourseSearchResponse(page).getCoursesList()).hasSize(1);
  }
}
