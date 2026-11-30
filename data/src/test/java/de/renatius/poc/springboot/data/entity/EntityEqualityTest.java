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
}
