package de.renatius.poc.springboot.data.entity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.Nullable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "student")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Student {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @ToString.Include
  private @Nullable UUID id;

  @Column(name = "first_name", nullable = false)
  @ToString.Include
  private String firstName;

  @Column(name = "last_name", nullable = false)
  @ToString.Include
  private String lastName;

  @Builder.Default
  @ManyToMany
  @JoinTable(
      name = "student_course",
      joinColumns = @JoinColumn(name = "student_id"),
      inverseJoinColumns = @JoinColumn(name = "course_id"))
  @Setter(AccessLevel.NONE)
  private final Set<Course> courses = new HashSet<>();

  public void addCourse(final Course course) {
    if (course == null || !courses.add(course)) {
      return;
    }
    course.getStudents().add(this);
  }

  public void removeCourse(final Course course) {
    if (course == null || !courses.remove(course)) {
      return;
    }
    course.getStudents().remove(this);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof final Student student)) {
      return false;
    }
    final UUID localId = getId();
    return localId != null && localId.equals(student.getId());
  }

  @Override
  public int hashCode() {
    return Student.class.hashCode();
  }
}
