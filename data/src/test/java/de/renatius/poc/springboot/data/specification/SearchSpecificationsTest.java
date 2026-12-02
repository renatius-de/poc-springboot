package de.renatius.poc.springboot.data.specification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class SearchSpecificationsTest {

  private static final String NAME = "name";

  @Test
  void returnsNoFilterForMissingOrBlankValues() {
    assertThat(SearchSpecifications.likeIgnoreCase(NAME, null)).isNull();
    assertThat(SearchSpecifications.likeIgnoreCase(NAME, "  ")).isNull();
  }

  @Test
  void escapesLikeWildcardsAndMatchesCaseInsensitively() {
    final Root<Object> root = mock();
    final CriteriaBuilder criteriaBuilder = mock();
    final Path<String> path = mock();
    final Expression<String> lowerPath = mock();
    final Predicate predicate = mock();
    when(root.<String>get(NAME)).thenReturn(path);
    when(criteriaBuilder.lower(path)).thenReturn(lowerPath);
    when(criteriaBuilder.like(eq(lowerPath), anyString(), eq('\\'))).thenReturn(predicate);

    final Specification<Object> specification =
        SearchSpecifications.likeIgnoreCase(NAME, "A%B_C\\");

    assertThat(specification).isNotNull();
    assertThat(specification.toPredicate(root, null, criteriaBuilder)).isSameAs(predicate);
  }
}
