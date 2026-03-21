package com.platform.tail.core.shared.query;

public record PageRequest(int page, int size) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_SIZE = 20;
  public static final int MAX_SIZE = 100;

  public PageRequest {
    if (page < 1) {
      page = DEFAULT_PAGE;
    }
    if (size < 1) {
      size = DEFAULT_SIZE;
    }
    if (size > MAX_SIZE) {
      size = MAX_SIZE;
    }
  }

  public static PageRequest of(Integer page, Integer size) {
    return new PageRequest(
        page != null ? page : DEFAULT_PAGE,
        size != null ? size : DEFAULT_SIZE
    );
  }

  public static PageRequest defaultPage() {
    return new PageRequest(DEFAULT_PAGE, DEFAULT_SIZE);
  }

  public int offset() {
    return (page - 1) * size;
  }
}
