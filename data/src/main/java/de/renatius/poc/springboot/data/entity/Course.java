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
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "course")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
public class Course {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @ToString.Include
  private @Nullable UUID id;

  @Column(name = "name", nullable = false)
  @ToString.Include
  private String name;

  @Column(name = "room")
  private @Nullable String room;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "professor_id")
  private @Nullable Professor professor;

  @Builder.Default
  @ManyToMany(mappedBy = "courses")
  @Setter(AccessLevel.NONE)
  private final Set<Student> students = new HashSet<>();

  public void setProfessor(final @Nullable Professor professor) {
    if (Objects.equals(this.professor, professor)) {
      return;
    }

    final Professor oldProfessor = this.professor;
    this.professor = professor;

    if (oldProfessor != null) {
      oldProfessor.getCourses().remove(this);
    }
    if (professor != null && !professor.getCourses().contains(this)) {
      professor.getCourses().add(this);
    }
  }

  public void addStudent(final Student student) {
    if (student == null || !students.add(student)) {
      return;
    }
    student.getCourses().add(this);
  }

  public void removeStudent(final Student student) {
    if (student == null || !students.remove(student)) {
      return;
    }
    student.getCourses().remove(this);
  }

  @Override
  public boolean equals(final Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof final Course course)) {
      return false;
    }
    final UUID localId = getId();
    return localId != null && localId.equals(course.getId());
  }

  @Override
  public int hashCode() {
    return Course.class.hashCode();
  }
}
