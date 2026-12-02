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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "professor")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Professor {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @ToString.Include
  private @Nullable UUID id;

  @Column(name = "title")
  private @Nullable String title;

  @Column(name = "first_name", nullable = false)
  @ToString.Include
  private String firstName;

  @Column(name = "last_name", nullable = false)
  @ToString.Include
  private String lastName;

  @Builder.Default
  @OneToMany(mappedBy = "professor")
  @Setter(AccessLevel.NONE)
  private final List<Course> courses = new ArrayList<>();

  public void addCourse(final Course course) {
    if (course == null) {
      return;
    }
    course.setProfessor(this);
  }

  public void removeCourse(final Course course) {
    if (course == null) {
      return;
    }
    courses.remove(course);
    if (Objects.equals(course.getProfessor(), this)) {
      course.setProfessor(null);
    }
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof final Professor professor)) {
      return false;
    }
    final UUID localId = getId();
    return localId != null && localId.equals(professor.getId());
  }

  @Override
  public int hashCode() {
    return Professor.class.hashCode();
  }
}
