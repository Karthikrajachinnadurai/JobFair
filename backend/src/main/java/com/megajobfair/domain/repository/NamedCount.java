package com.megajobfair.domain.repository;

/** id + name + count, filled by JPQL "select new ..." queries. */
public record NamedCount(Long id, String name, long count) {
}
