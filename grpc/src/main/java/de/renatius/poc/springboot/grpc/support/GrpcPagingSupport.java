package de.renatius.poc.springboot.grpc.support;

import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SortDirection;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class GrpcPagingSupport {

  private static final int DEFAULT_PAGE = 0;
  private static final int DEFAULT_SIZE = 20;

  private GrpcPagingSupport() {}

  public static Pageable toPageable(
      final @Nullable SearchPageRequest pageRequest, final String... defaultSortProperties) {
    if (pageRequest == null) {
      return PageRequest.of(
          DEFAULT_PAGE, DEFAULT_SIZE, Sort.by(Sort.Direction.ASC, defaultSortProperties));
    }

    final int page = Math.max(pageRequest.getPage(), DEFAULT_PAGE);
    final int size = pageRequest.getSize() > 0 ? pageRequest.getSize() : DEFAULT_SIZE;
    final Sort.Direction direction =
        pageRequest.getSortDirection() == SortDirection.SORT_DIRECTION_DESC
            ? Sort.Direction.DESC
            : Sort.Direction.ASC;

    final String sortBy = pageRequest.getSortBy();
    if (sortBy.isBlank()) {
      return PageRequest.of(page, size, Sort.by(direction, defaultSortProperties));
    }

    return PageRequest.of(page, size, Sort.by(direction, sortBy));
  }
}
