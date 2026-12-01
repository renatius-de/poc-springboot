package de.renatius.poc.springboot.grpc.mapper;

import de.renatius.poc.springboot.data.config.CentralMapperConfig;
import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.grpc.v1.Course;
import de.renatius.poc.springboot.grpc.v1.Professor;
import de.renatius.poc.springboot.grpc.v1.SearchCoursesResponse;
import de.renatius.poc.springboot.grpc.v1.SearchProfessorsResponse;
import de.renatius.poc.springboot.grpc.v1.SearchStudentsResponse;
import de.renatius.poc.springboot.grpc.v1.Student;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;
import org.springframework.data.domain.Page;

@Mapper(config = CentralMapperConfig.class, unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface AcademicGrpcMapper {

  default @Nullable Student toProto(final @Nullable StudentDto dto) {
    if (dto == null) {
      return null;
    }
    final Student.Builder builder =
        Student.newBuilder().setFirstName(dto.firstName()).setLastName(dto.lastName());
    if (dto.id() != null) {
      builder.setId(dto.id().toString());
    }
    return builder.build();
  }

  default @Nullable Professor toProto(final @Nullable ProfessorDto dto) {
    if (dto == null) {
      return null;
    }
    final Professor.Builder builder =
        Professor.newBuilder().setFirstName(dto.firstName()).setLastName(dto.lastName());
    if (dto.id() != null) {
      builder.setId(dto.id().toString());
    }
    if (dto.title() != null) {
      builder.setTitle(dto.title());
    }
    return builder.build();
  }

  default @Nullable Course toProto(final @Nullable CourseDto dto) {
    if (dto == null) {
      return null;
    }
    final Course.Builder builder = Course.newBuilder().setName(dto.name());
    if (dto.id() != null) {
      builder.setId(dto.id().toString());
    }
    if (dto.room() != null) {
      builder.setRoom(dto.room());
    }
    if (dto.professorId() != null) {
      builder.setProfessorId(dto.professorId().toString());
    }
    return builder.build();
  }

  default SearchStudentsResponse toStudentSearchResponse(final Page<StudentDto> page) {
    final SearchStudentsResponse.Builder builder =
        SearchStudentsResponse.newBuilder()
            .setTotalElements(page.getTotalElements())
            .setTotalPages(page.getTotalPages())
            .setPage(page.getNumber())
            .setSize(page.getSize());
    page.forEach(
        dto -> {
          final Student proto = toProto(dto);
          if (proto != null) {
            builder.addStudents(proto);
          }
        });
    return builder.build();
  }

  default SearchProfessorsResponse toProfessorSearchResponse(final Page<ProfessorDto> page) {
    final SearchProfessorsResponse.Builder builder =
        SearchProfessorsResponse.newBuilder()
            .setTotalElements(page.getTotalElements())
            .setTotalPages(page.getTotalPages())
            .setPage(page.getNumber())
            .setSize(page.getSize());
    page.forEach(
        dto -> {
          final Professor proto = toProto(dto);
          if (proto != null) {
            builder.addProfessors(proto);
          }
        });
    return builder.build();
  }

  default SearchCoursesResponse toCourseSearchResponse(final Page<CourseDto> page) {
    final SearchCoursesResponse.Builder builder =
        SearchCoursesResponse.newBuilder()
            .setTotalElements(page.getTotalElements())
            .setTotalPages(page.getTotalPages())
            .setPage(page.getNumber())
            .setSize(page.getSize());
    page.forEach(
        dto -> {
          final Course proto = toProto(dto);
          if (proto != null) {
            builder.addCourses(proto);
          }
        });
    return builder.build();
  }
}
