package de.renatius.poc.springboot.grpc.support;

import de.renatius.poc.springboot.data.specification.SearchSpecifications;

import org.springframework.data.jpa.domain.Specification;
import org.jspecify.annotations.Nullable;

public final class GrpcSpecificationSupport {

  private GrpcSpecificationSupport() {
  }

  public static <T> Specification<T> likeIgnoreCase(final String field, final @Nullable String value) {
    if (value == null || value.isBlank()) {
      return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    }
    final Specification<T> specification = SearchSpecifications.likeIgnoreCase(field, value);
    return specification == null
        ? (root, query, criteriaBuilder) -> criteriaBuilder.conjunction()
        : specification;
  }
}
