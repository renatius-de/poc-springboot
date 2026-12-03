package de.renatius.poc.springboot.graphql;

import de.renatius.poc.springboot.data.dto.CourseDto;
import de.renatius.poc.springboot.data.dto.ProfessorDto;
import de.renatius.poc.springboot.data.dto.StudentDto;
import de.renatius.poc.springboot.data.entity.Course;
import de.renatius.poc.springboot.data.entity.Professor;
import de.renatius.poc.springboot.data.entity.Student;
import de.renatius.poc.springboot.data.mapper.CourseMapper;
import de.renatius.poc.springboot.data.mapper.ProfessorMapper;
import de.renatius.poc.springboot.data.mapper.StudentMapper;
import de.renatius.poc.springboot.data.repository.CourseRepository;
import de.renatius.poc.springboot.data.repository.ProfessorRepository;
import de.renatius.poc.springboot.data.repository.StudentRepository;
import de.renatius.poc.springboot.data.specification.SearchSpecifications;

import io.opentelemetry.instrumentation.annotations.WithSpan;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class AcademicController {

  private static final String RESOURCE_STUDENT = "Student";
  private static final String RESOURCE_PROFESSOR = "Professor";
  private static final String RESOURCE_COURSE = "Course";

  private static final String NAME = "name";
  private static final String LAST_NAME = "lastName";
  private static final String FIRST_NAME = "firstName";

  private final StudentRepository studentRepository;
  private final ProfessorRepository professorRepository;
  private final CourseRepository courseRepository;
  private final StudentMapper studentMapper;
  private final ProfessorMapper professorMapper;
  private final CourseMapper courseMapper;

  @WithSpan
  @QueryMapping
  public StudentDto student(@Argument final String id) {
    final UUID uuid = parseUuid(id);

    return studentMapper.toDto(
        studentRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_STUDENT, uuid)));
  }

  @WithSpan
  @QueryMapping
  public StudentPage students(
      @Argument final @Nullable String firstName,
      @Argument final @Nullable String lastName,
      @Argument final int page,
      @Argument final int size) {
    Specification<Student> specification =
        (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    if (firstName != null && !firstName.isBlank()) {
      final Specification<Student> filter =
          SearchSpecifications.likeIgnoreCase(FIRST_NAME, firstName);
      if (filter != null) {
        specification = specification.and(filter);
      }
    }
    if (lastName != null && !lastName.isBlank()) {
      final Specification<Student> filter =
          SearchSpecifications.likeIgnoreCase(LAST_NAME, lastName);
      if (filter != null) {
        specification = specification.and(filter);
      }
    }

    final Page<StudentDto> result =
        studentRepository
            .findAll(
                specification,
                PageRequest.of(page, size, Sort.by(LAST_NAME, FIRST_NAME).ascending()))
            .map(studentMapper::toDto);

    return new StudentPage(
        result.getContent(),
        result.getTotalElements(),
        result.getTotalPages(),
        result.getNumber(),
        result.getSize());
  }

  @WithSpan
  @MutationMapping
  public StudentDto createStudent(@Argument final StudentInput input) {
    validateStudent(input);
    final Student student =
        studentMapper.toEntity(new StudentDto(null, input.firstName, input.lastName));
    if (student == null) {
      throw new IllegalArgumentException("Student input could not be mapped");
    }
    final Student saved = studentRepository.save(student);

    return studentMapper.toDto(saved);
  }

  @WithSpan
  @MutationMapping
  public StudentDto updateStudent(@Argument final String id, @Argument final StudentInput input) {
    final UUID uuid = parseUuid(id);
    validateStudent(input);
    final Student existing =
        studentRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_STUDENT, uuid));
    existing.setFirstName(input.firstName);
    existing.setLastName(input.lastName);

    return studentMapper.toDto(studentRepository.save(existing));
  }

  @WithSpan
  @MutationMapping
  public boolean deleteStudent(@Argument final String id) {
    final UUID uuid = parseUuid(id);
    final Student existing =
        studentRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_STUDENT, uuid));
    studentRepository.delete(existing);

    return true;
  }

  @WithSpan
  @QueryMapping
  public ProfessorDto professor(@Argument final String id) {
    final UUID uuid = parseUuid(id);

    return professorMapper.toDto(
        professorRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, uuid)));
  }

  @WithSpan
  @QueryMapping
  public ProfessorPage professors(
      @Argument final @Nullable String firstName,
      @Argument final @Nullable String lastName,
      @Argument final int page,
      @Argument final int size) {
    Specification<Professor> specification =
        (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    if (firstName != null && !firstName.isBlank()) {
      final Specification<Professor> filter =
          SearchSpecifications.likeIgnoreCase(FIRST_NAME, firstName);
      if (filter != null) {
        specification = specification.and(filter);
      }
    }
    if (lastName != null && !lastName.isBlank()) {
      final Specification<Professor> filter =
          SearchSpecifications.likeIgnoreCase(LAST_NAME, lastName);
      if (filter != null) {
        specification = specification.and(filter);
      }
    }

    final Page<ProfessorDto> result =
        professorRepository
            .findAll(
                specification,
                PageRequest.of(page, size, Sort.by(LAST_NAME, FIRST_NAME).ascending()))
            .map(professorMapper::toDto);

    return new ProfessorPage(
        result.getContent(),
        result.getTotalElements(),
        result.getTotalPages(),
        result.getNumber(),
        result.getSize());
  }

  @WithSpan
  @MutationMapping
  public ProfessorDto createProfessor(@Argument final ProfessorInput input) {
    validateProfessor(input);
    final Professor professor =
        professorMapper.toEntity(
            new ProfessorDto(null, input.title, input.firstName, input.lastName));
    if (professor == null) {
      throw new IllegalArgumentException("Professor input could not be mapped");
    }
    final Professor saved = professorRepository.save(professor);

    return professorMapper.toDto(saved);
  }

  @WithSpan
  @MutationMapping
  public ProfessorDto updateProfessor(
      @Argument final String id, @Argument final ProfessorInput input) {
    final UUID uuid = parseUuid(id);
    validateProfessor(input);
    final Professor existing =
        professorRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, uuid));
    existing.setTitle(input.title);
    existing.setFirstName(input.firstName);
    existing.setLastName(input.lastName);

    return professorMapper.toDto(professorRepository.save(existing));
  }

  @WithSpan
  @MutationMapping
  public boolean deleteProfessor(@Argument final String id) {
    final UUID uuid = parseUuid(id);
    final Professor existing =
        professorRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_PROFESSOR, uuid));
    professorRepository.delete(existing);

    return true;
  }

  @WithSpan
  @QueryMapping
  public CourseDto course(@Argument final String id) {
    final UUID uuid = parseUuid(id);

    return courseMapper.toDto(
        courseRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_COURSE, uuid)));
  }

  @WithSpan
  @QueryMapping
  public CoursePage courses(
      @Argument final @Nullable String name, @Argument final int page, @Argument final int size) {
    Specification<Course> specification =
        (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    if (name != null && !name.isBlank()) {
      final Specification<Course> filter = SearchSpecifications.likeIgnoreCase(NAME, name);
      if (filter != null) {
        specification = specification.and(filter);
      }
    }
    final Page<CourseDto> result =
        courseRepository
            .findAll(specification, PageRequest.of(page, size, Sort.by(NAME).ascending()))
            .map(courseMapper::toDto);

    return new CoursePage(
        result.getContent(),
        result.getTotalElements(),
        result.getTotalPages(),
        result.getNumber(),
        result.getSize());
  }

  @WithSpan
  @MutationMapping
  public CourseDto createCourse(@Argument final CourseInput input) {
    validateCourse(input);
    final Course course =
        Course.builder()
            .name(input.name)
            .room(input.room)
            .professor(professorRepository.getReferenceById(input.professorId))
            .build();

    return courseMapper.toDto(courseRepository.save(course));
  }

  @WithSpan
  @MutationMapping
  public CourseDto updateCourse(@Argument final String id, @Argument final CourseInput input) {
    final UUID uuid = parseUuid(id);
    validateCourse(input);
    final Course existing =
        courseRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_COURSE, uuid));
    existing.setName(input.name);
    existing.setRoom(input.room);
    existing.setProfessor(professorRepository.getReferenceById(input.professorId));

    return courseMapper.toDto(courseRepository.save(existing));
  }

  @WithSpan
  @MutationMapping
  public boolean deleteCourse(@Argument final String id) {
    final UUID uuid = parseUuid(id);
    final Course existing =
        courseRepository.findById(uuid).orElseThrow(() -> notFound(RESOURCE_COURSE, uuid));
    courseRepository.delete(existing);

    return true;
  }

  private static UUID parseUuid(final String id) {
    try {
      return UUID.fromString(id);
    } catch (final IllegalArgumentException exception) {
      throw new IllegalArgumentException("id must be a valid UUID", exception);
    }
  }

  private static IllegalArgumentException notFound(final String resource, final UUID id) {
    return new IllegalArgumentException("%s %s was not found".formatted(resource, id));
  }

  private static void validateStudent(final StudentInput input) {
    if (input == null
        || !StringUtils.hasText(input.firstName)
        || !StringUtils.hasText(input.lastName)) {
      throw new IllegalArgumentException("firstName and lastName must not be blank");
    }
  }

  private static void validateProfessor(final ProfessorInput input) {
    if (input == null
        || !StringUtils.hasText(input.firstName)
        || !StringUtils.hasText(input.lastName)) {
      throw new IllegalArgumentException("firstName and lastName must not be blank");
    }
  }

  private void validateCourse(final CourseInput input) {
    final UUID professorId = input == null ? null : input.professorId;
    if (input == null || !StringUtils.hasText(input.name) || professorId == null) {
      throw new IllegalArgumentException("name must not be blank and professorId is required");
    }

    if (!professorRepository.existsById(professorId)) {
      throw new IllegalArgumentException(
          "professorId '%s' does not exist".formatted(professorId));
    }
  }

  public record StudentInput(String firstName, String lastName) {}

  public record ProfessorInput(String title, String firstName, String lastName) {}

  public record CourseInput(String name, String room, UUID professorId) {}

  public record StudentPage(
      List<StudentDto> content, long totalElements, int totalPages, int page, int size) {
    public StudentPage {
      content = List.copyOf(content);
    }

    @Override
    public List<StudentDto> content() {
      return List.copyOf(content);
    }
  }

  public record ProfessorPage(
      List<ProfessorDto> content, long totalElements, int totalPages, int page, int size) {
    public ProfessorPage {
      content = List.copyOf(content);
    }

    @Override
    public List<ProfessorDto> content() {
      return List.copyOf(content);
    }
  }

  public record CoursePage(
      List<CourseDto> content, long totalElements, int totalPages, int page, int size) {
    public CoursePage {
      content = List.copyOf(content);
    }

    @Override
    public List<CourseDto> content() {
      return List.copyOf(content);
    }
  }
}
