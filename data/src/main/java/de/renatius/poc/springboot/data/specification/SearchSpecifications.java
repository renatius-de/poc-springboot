package de.renatius.poc.springboot.data.specification;

import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class SearchSpecifications {

  private SearchSpecifications() {}

  public static <T> @Nullable Specification<T> likeIgnoreCase(
      final String field, final @Nullable String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    final String escapedValue =
        value
            .toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
    final String pattern = "%" + escapedValue + "%";

    return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern, '\\');
  }
}
