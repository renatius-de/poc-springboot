package de.renatius.poc.springboot.data.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

class EntityEqualityTest {

  @Test
  void keepsDistinctTransientEntitiesInHashBasedRelationships() {
    final Student student = new Student();
    final Course firstCourse = new Course();
    final Course secondCourse = new Course();
    final Course course = new Course();
    final Student firstStudent = new Student();
    final Student secondStudent = new Student();

    student.addCourse(firstCourse);
    student.addCourse(secondCourse);
    course.addStudent(firstStudent);
    course.addStudent(secondStudent);

    assertThat(firstCourse).isNotEqualTo(secondCourse);
    assertThat(student.getCourses()).containsExactlyInAnyOrder(firstCourse, secondCourse);
    assertThat(course.getStudents()).containsExactlyInAnyOrder(firstStudent, secondStudent);

    firstCourse.setId(UUID.randomUUID());
    firstStudent.setId(UUID.randomUUID());

    assertThat(student.getCourses()).contains(firstCourse);
    assertThat(course.getStudents()).contains(firstStudent);
  }

  @Test
  void comparesPersistedEntitiesByIdentifier() {
    final UUID id = UUID.randomUUID();

    assertThat(Student.builder().id(id).build()).isEqualTo(Student.builder().id(id).build());
    assertThat(Course.builder().id(id).build()).isEqualTo(Course.builder().id(id).build());
    assertThat(Professor.builder().id(id).build()).isEqualTo(Professor.builder().id(id).build());
  }

  @Test
  void keepsProfessorCourseAndStudentCourseAssociationsBidirectional() {
    final Professor firstProfessor =
        Professor.builder().firstName("Ada").lastName("Lovelace").build();
    final Professor secondProfessor =
        Professor.builder().firstName("Grace").lastName("Hopper").build();
    final Course course = Course.builder().name("Compilers").build();
    final Student student = Student.builder().firstName("Alan").lastName("Turing").build();

    firstProfessor.addCourse(null);
    firstProfessor.addCourse(course);
    firstProfessor.addCourse(course);
    assertThat(course.getProfessor()).isSameAs(firstProfessor);
    assertThat(firstProfessor.getCourses()).containsExactly(course);

    secondProfessor.addCourse(course);
    assertThat(firstProfessor.getCourses()).isEmpty();
    assertThat(secondProfessor.getCourses()).containsExactly(course);

    secondProfessor.removeCourse(null);
    secondProfessor.removeCourse(course);
    assertThat(course.getProfessor()).isNull();
    assertThat(secondProfessor.getCourses()).isEmpty();

    student.addCourse(null);
    student.addCourse(course);
    student.addCourse(course);
    assertThat(course.getStudents()).containsExactly(student);

    student.removeCourse(null);
    student.removeCourse(course);
    assertThat(student.getCourses()).isEmpty();
    assertThat(course.getStudents()).isEmpty();
  }
}
