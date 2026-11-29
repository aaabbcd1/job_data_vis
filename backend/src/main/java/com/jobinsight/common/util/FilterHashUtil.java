package com.jobinsight.common.util;

import com.jobinsight.module.stats.dto.JobFilter;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.Collectors;

/**
 * 缓存键哈希。任何新增筛选参数若未进入 hash，会造成「筛选了但数据不变」，属 P0 缺陷。
 */
public final class FilterHashUtil {

    private FilterHashUtil() {
    }

    public static String hash(JobFilter f) {
        String raw = "s=" + empty(f.getStartDate())
                + "&e=" + empty(f.getEndDate())
                + "&c=" + (f.getCityCodes() == null ? "" : f.getCityCodes().stream()
                        .filter(c -> c != null && !c.isBlank())
                        .distinct().sorted().collect(Collectors.joining(",")))
                + "&edu=" + lower(f.getEducation())
                + "&exp=" + lower(f.getExperience())
                + "&smin=" + empty(f.getSalaryMin())
                + "&smax=" + empty(f.getSalaryMax())
                + "&kw=" + lower(f.getKeyword())
                + "&sk=" + empty(f.getSkillId())
                + "&cat=" + lower(f.getJobCategory());
        return md5Hex(raw).substring(0, 12);
    }

    private static String empty(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String lower(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    public static String md5Hex(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("MD5 不可用", ex);
        }
    }
}
