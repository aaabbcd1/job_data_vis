package com.jobinsight.module.job.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobQueryTest {

    @Test
    void pageAndSizeDefaults() {
        JobQuery query = new JobQuery();
        assertEquals(1, query.safePage());
        assertEquals(20, query.safeSize());
        assertEquals(0, query.offset());
    }

    @Test
    void sizeIsTruncatedNotRejected() {
        JobQuery query = new JobQuery();
        query.setSize(500);
        assertEquals(100, query.safeSize());
    }

    @Test
    void invalidPageFallsBackToOne() {
        JobQuery query = new JobQuery();
        query.setPage(0);
        query.setSize(10);
        assertEquals(1, query.safePage());
        assertEquals(0, query.offset());
    }

    @Test
    void sortWhitelist() {
        JobQuery query = new JobQuery();
        query.setSort("id desc; drop table");
        assertEquals("newest", query.safeSort());
        query.setSort("salaryDesc");
        assertEquals("salaryDesc", query.safeSort());
    }
}
