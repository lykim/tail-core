package com.platform.tail.core.shared.query;

import java.util.List;
import java.util.Objects;

public record PageResult<T>(
    List<T> items,
    int page,
    int size,
    long totalItems
) {
  public PageResult {
    Objects.requireNonNull(items, "items");
  }

  public int totalPages() {
    if (totalItems == 0) return 0;
    return (int) Math.ceil((double) totalItems / size);
  }

  public boolean hasNext() {
    return page < totalPages();
  }

  public boolean hasPrevious() {
    return page > 1;
  }

  public static <T> PageResult<T> of(List<T> items, PageRequest pageRequest, long totalItems) {
    return new PageResult<>(items, pageRequest.page(), pageRequest.size(), totalItems);
  }

  public static <T> PageResult<T> empty(PageRequest pageRequest) {
    return new PageResult<>(List.of(), pageRequest.page(), pageRequest.size(), 0);
  }
}
