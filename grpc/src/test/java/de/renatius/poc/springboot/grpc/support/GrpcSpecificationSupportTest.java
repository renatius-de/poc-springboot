package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

class GrpcSpecificationSupportTest {

  @Test
  void returnsAnAlwaysTrueSpecificationForBlankFilters() {
    final Root<Object> root = mock();
    final CriteriaBuilder criteriaBuilder = mock();
    final Predicate predicate = mock();
    when(criteriaBuilder.conjunction()).thenReturn(predicate);

    final var specification = GrpcSpecificationSupport.likeIgnoreCase("name", " ");

    assertThat(specification.toPredicate(root, null, criteriaBuilder)).isSameAs(predicate);
  }

  @Test
  void appliesCaseInsensitiveEscapedFilterForSearchText() {
    final Root<Object> root = mock();
    final CriteriaBuilder criteriaBuilder = mock();
    final Path<String> path = mock();
    final Expression<String> lowerPath = mock();
    final Predicate predicate = mock();
    when(root.<String>get("name")).thenReturn(path);
    when(criteriaBuilder.lower(path)).thenReturn(lowerPath);
    when(criteriaBuilder.like(lowerPath, "%a\\%%", '\\')).thenReturn(predicate);

    final var specification = GrpcSpecificationSupport.likeIgnoreCase("name", "A%");

    assertThat(specification.toPredicate(root, null, criteriaBuilder)).isSameAs(predicate);
  }
}
