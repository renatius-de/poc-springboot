package de.renatius.poc.springboot.grpc.support;

import static org.assertj.core.api.Assertions.assertThat;

import de.renatius.poc.springboot.grpc.v1.SearchPageRequest;
import de.renatius.poc.springboot.grpc.v1.SortDirection;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class GrpcPagingSupportTest {

  @Test
  void appliesDefaultPageSizeAndSortWhenPageIsMissing() {
    final var pageable = GrpcPagingSupport.toPageable(null, "lastName", "firstName");

    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(20);
    assertThat(pageable.getSort().getOrderFor("lastName").getDirection())
        .isEqualTo(Sort.Direction.ASC);
    assertThat(pageable.getSort().getOrderFor("firstName")).isNotNull();
  }

  @Test
  void normalizesNegativePageAndInvalidSizeAndUsesRequestedSort() {
    final SearchPageRequest request =
        SearchPageRequest.newBuilder()
            .setPage(-1)
            .setSize(0)
            .setSortBy("firstName")
            .setSortDirection(SortDirection.SORT_DIRECTION_DESC)
            .build();

    final var pageable = GrpcPagingSupport.toPageable(request, "lastName");

    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(20);
    assertThat(pageable.getSort().getOrderFor("firstName").getDirection())
        .isEqualTo(Sort.Direction.DESC);
    assertThat(pageable.getSort().getOrderFor("lastName")).isNull();
  }
}
