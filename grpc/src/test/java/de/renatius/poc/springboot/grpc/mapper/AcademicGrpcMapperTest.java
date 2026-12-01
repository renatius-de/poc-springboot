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
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

class AcademicGrpcMapperTest {

  private final AcademicGrpcMapper mapper = Mappers.getMapper(AcademicGrpcMapper.class);

  @Test
  void mapsStudent() {
    final UUID id = UUID.randomUUID();
    final Student proto =
        Objects.requireNonNull(
            mapper.toProto(new StudentDto(id, "Ada", "Lovelace")),
            "gRPC mapper returned null for a non-null DTO");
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
    final Professor withTitle =
        Objects.requireNonNull(
            mapper.toProto(new ProfessorDto(id, "Dr.", "Alan", "Turing")),
            "gRPC mapper returned null for a non-null DTO");
    assertThat(withTitle.getId()).isEqualTo(id.toString());
    assertThat(withTitle.getTitle()).isEqualTo("Dr.");
    assertThat(withTitle.getFirstName()).isEqualTo("Alan");
    assertThat(withTitle.getLastName()).isEqualTo("Turing");
    final Professor withoutTitle =
        Objects.requireNonNull(
            mapper.toProto(new ProfessorDto(id, null, "Alan", "Turing")),
            "gRPC mapper returned null for a non-null DTO");
    assertThat(withoutTitle.getTitle()).isEmpty();
  }

  @Test
  void mapsCourseWithAndWithoutOptionalFields() {
    final UUID id = UUID.randomUUID();
    final UUID professorId = UUID.randomUUID();
    final Course full =
        Objects.requireNonNull(
            mapper.toProto(new CourseDto(id, "Math", "A1", professorId)),
            "gRPC mapper returned null for a non-null DTO");
    assertThat(full.getId()).isEqualTo(id.toString());
    assertThat(full.getName()).isEqualTo("Math");
    assertThat(full.getRoom()).isEqualTo("A1");
    assertThat(full.getProfessorId()).isEqualTo(professorId.toString());

    final Course minimal =
        Objects.requireNonNull(
            mapper.toProto(new CourseDto(id, "Math", null, null)),
            "gRPC mapper returned null for a non-null DTO");
    assertThat(minimal.getRoom()).isEmpty();
    assertThat(minimal.getProfessorId()).isEmpty();
  }

  @Test
  void mapsStudentPage() {
    final Page<StudentDto> page =
        new PageImpl<>(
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
    final Page<ProfessorDto> page =
        new PageImpl<>(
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
    final Page<CourseDto> page =
        new PageImpl<>(List.of(new CourseDto(UUID.randomUUID(), "N", "R", null)));
    assertThat(mapper.toCourseSearchResponse(page).getCoursesList()).hasSize(1);
  }
}
