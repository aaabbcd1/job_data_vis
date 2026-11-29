package com.jobinsight.common.util;

import com.jobinsight.module.stats.dto.JobFilter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class FilterHashUtilTest {

    private JobFilter filter(List<String> cities, String education, String keyword) {
        return new JobFilter(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 1),
                cities, education, null, null, null, keyword, null, null);
    }

    @Test
    void cityOrderDoesNotMatter() {
        assertEquals(
                FilterHashUtil.hash(filter(List.of("330100", "110100"), null, null)),
                FilterHashUtil.hash(filter(List.of("110100", "330100"), null, null)));
    }

    @Test
    void nullEqualsEmptyString() {
        assertEquals(
                FilterHashUtil.hash(filter(List.of(), null, null)),
                FilterHashUtil.hash(filter(List.of(), "", "  ")));
    }

    @Test
    void anyParamChangesHash() {
        String base = FilterHashUtil.hash(filter(List.of("330100"), "本科", null));
        assertNotEquals(base, FilterHashUtil.hash(filter(List.of("330100"), "硕士", null)));
        assertNotEquals(base, FilterHashUtil.hash(filter(List.of("330100"), "本科", "java")));
        assertNotEquals(base, FilterHashUtil.hash(filter(List.of("310100"), "本科", null)));
    }

    @Test
    void keywordCaseAndTrimInsensitive() {
        assertEquals(
                FilterHashUtil.hash(filter(List.of(), null, " Java ")),
                FilterHashUtil.hash(filter(List.of(), null, "java")));
    }

    @Test
    void hashIs12Chars() {
        assertEquals(12, FilterHashUtil.hash(filter(List.of(), null, null)).length());
    }
}
