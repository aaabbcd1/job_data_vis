package com.jobinsight.module.stats.support;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * MyBatis 返回 Map 时的类型转换工具，避免各查询重复判空与强转。
 */
public final class RowValues {

    private RowValues() {
    }

    /**
     * MySQL 驱动默认把 TINYINT(1) 映射成 Boolean（如 salary_unknown / status），
     * 统一转成 1/0，避免 Map 结果强转 Number 时抛 ClassCastException。
     */
    private static Number number(Object value) {
        if (value instanceof Boolean flag) {
            return flag ? 1 : 0;
        }
        return (Number) value;
    }

    public static long toLong(Object value) {
        return value == null ? 0L : number(value).longValue();
    }

    public static Integer toInt(Object value) {
        return value == null ? null : number(value).intValue();
    }

    public static double toDouble(Object value) {
        return value == null ? 0.0 : number(value).doubleValue();
    }

    public static String toStr(Object value) {
        return value == null ? null : value.toString();
    }

    public static LocalDate toDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    public static Map<String, Object> emptyIfNull(Map<String, Object> row) {
        return row == null ? Map.of() : row;
    }

    public static double ratio(long part, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf((double) part / total)
                .setScale(4, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }
}
