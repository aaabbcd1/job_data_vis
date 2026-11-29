package com.jobinsight.module.job;

import com.jobinsight.common.api.PageResult;
import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.module.job.dto.JobDetailVO;
import com.jobinsight.module.job.dto.JobItemVO;
import com.jobinsight.module.job.dto.JobQuery;
import com.jobinsight.module.job.mapper.JobMapper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 职位检索、详情、收藏与后台管理。
 */
@Service
public class JobService {

    private static final int BATCH_LIMIT = 500;

    private final JobMapper jobMapper;
    private final int exportMaxRows;
    private final Semaphore exportPermits = new Semaphore(2);

    public JobService(JobMapper jobMapper,
                      @Value("${jobinsight.export.max-rows:50000}") int exportMaxRows) {
        this.jobMapper = jobMapper;
        this.exportMaxRows = exportMaxRows;
    }

    public PageResult<JobItemVO> search(JobQuery query) {
        query.setSort(query.safeSort());
        long total = jobMapper.countSearch(query);
        List<JobItemVO> list = List.of();
        if (total > 0) {
            List<Map<String, Object>> rows = jobMapper.search(query, query.offset(), query.safeSize());
            Map<Long, List<String>> skills = loadSkills(rows);
            list = rows.stream().map(row -> toItem(row, skills)).toList();
        }
        return PageResult.of(total, query.safePage(), query.safeSize(), list);
    }

    public JobDetailVO detail(Long id) {
        Map<String, Object> row = jobMapper.findById(id);
        if (row == null) {
            throw new BizException(ResultCode.NOT_FOUND, "职位不存在或已下线");
        }
        boolean unknown = toInt(row.get("salaryUnknown")) == 1;
        return new JobDetailVO(
                toLong(row.get("id")),
                str(row.get("title")),
                str(row.get("companyName")),
                str(row.get("companySize")),
                str(row.get("industry")),
                str(row.get("cityName")),
                str(row.get("district")),
                toInt(row.get("salaryMin")),
                toInt(row.get("salaryMax")),
                toInt(row.get("salaryMedian")),
                salaryText(row.get("salaryMin"), row.get("salaryMax"),
                        row.get("salaryMonths"), unknown),
                toInt(row.get("salaryMonths")) == null ? 12 : toInt(row.get("salaryMonths")),
                unknown,
                str(row.get("education")),
                str(row.get("experience")),
                str(row.get("jobCategory")),
                str(row.get("description")),
                jobMapper.findSkillNames(id),
                toDate(row.get("publishDate")),
                toDateTime(row.get("firstCrawlTime")),
                toDateTime(row.get("lastCrawlTime")));
    }

    public PageResult<JobItemVO> favorites(Long userId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = jobMapper.countFavorites(userId);
        List<JobItemVO> list = List.of();
        if (total > 0) {
            List<Map<String, Object>> rows = jobMapper.listFavorites(
                    userId, (safePage - 1) * safeSize, safeSize);
            Map<Long, List<String>> skills = loadSkills(rows);
            list = rows.stream().map(row -> toItem(row, skills)).toList();
        }
        return PageResult.of(total, safePage, safeSize, list);
    }

    @Transactional
    public boolean favorite(Long userId, Long jobId, boolean favorite) {
        if (jobMapper.findById(jobId) == null) {
            throw new BizException(ResultCode.NOT_FOUND, "职位不存在");
        }
        if (favorite) {
            jobMapper.insertFavorite(userId, jobId);
        } else {
            jobMapper.deleteFavorite(userId, jobId);
        }
        return favorite;
    }

    @Transactional
    public int softDelete(Long id) {
        return jobMapper.softDelete(id);
    }

    @Transactional
    public int batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException(ResultCode.PARAM_INVALID, "ids 不能为空");
        }
        if (ids.size() > BATCH_LIMIT) {
            throw new BizException(ResultCode.PARAM_INVALID, "单次最多删除 500 条");
        }
        return jobMapper.batchSoftDelete(ids);
    }

    /** 导出为 Excel 二进制流；SXSSF 流式写出，并发上限 2。 */
    public int export(JobQuery query, OutputStream outputStream) throws IOException {
        boolean acquired;
        try {
            acquired = exportPermits.tryAcquire(60, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BizException(ResultCode.UNAVAILABLE, "导出排队被中断");
        }
        if (!acquired) {
            throw new BizException(ResultCode.TOO_MANY_REQUESTS, "导出任务排队过多，请稍后重试");
        }
        try {
            query.setSort(query.safeSort());
            List<Map<String, Object>> rows = jobMapper.exportRows(query, exportMaxRows);
            String[] headers = {"ID", "职位名称", "公司", "城市", "薪资", "学历", "经验", "类别", "发布日期", "入库时间"};
            try (SXSSFWorkbook workbook = new SXSSFWorkbook(200)) {
                Sheet sheet = workbook.createSheet("职位");
                Row headerRow = sheet.createRow(0);
                for (int i = 0; i < headers.length; i++) {
                    headerRow.createCell(i).setCellValue(headers[i]);
                }
                int rowIndex = 1;
                for (Map<String, Object> data : rows) {
                    Row row = sheet.createRow(rowIndex++);
                    boolean unknown = toInt(data.get("salaryUnknown")) == 1;
                    Cell[] cells = new Cell[headers.length];
                    for (int i = 0; i < headers.length; i++) {
                        cells[i] = row.createCell(i);
                    }
                    cells[0].setCellValue(toLong(data.get("id")));
                    cells[1].setCellValue(str(data.get("title")));
                    cells[2].setCellValue(str(data.get("companyName")));
                    cells[3].setCellValue(str(data.get("cityName")));
                    cells[4].setCellValue(salaryText(data.get("salaryMin"), data.get("salaryMax"), 12, unknown));
                    cells[5].setCellValue(str(data.get("education")));
                    cells[6].setCellValue(str(data.get("experience")));
                    cells[7].setCellValue(str(data.get("jobCategory")));
                    cells[8].setCellValue(str(data.get("publishDate")));
                    cells[9].setCellValue(str(data.get("firstCrawlTime")));
                }
                workbook.write(outputStream);
                workbook.dispose();
            }
            return rows.size();
        } finally {
            exportPermits.release();
        }
    }

    private Map<Long, List<String>> loadSkills(List<Map<String, Object>> rows) {
        List<Long> ids = rows.stream().map(row -> toLong(row.get("id")))
                .filter(id -> id > 0).toList();
        Map<Long, List<String>> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Map<String, Object> row : jobMapper.findSkillsByJobIds(ids)) {
            result.computeIfAbsent(toLong(row.get("jobId")), key -> new ArrayList<>())
                    .add(str(row.get("name")));
        }
        return result;
    }

    private JobItemVO toItem(Map<String, Object> row, Map<Long, List<String>> skillMap) {
        Long id = toLong(row.get("id"));
        boolean unknown = toInt(row.get("salaryUnknown")) == 1;
        return new JobItemVO(
                id,
                str(row.get("title")),
                str(row.get("companyName")),
                str(row.get("cityName")),
                str(row.get("district")),
                toInt(row.get("salaryMin")),
                toInt(row.get("salaryMax")),
                salaryText(row.get("salaryMin"), row.get("salaryMax"), row.get("salaryMonths"), unknown),
                str(row.get("education")),
                str(row.get("experience")),
                str(row.get("jobCategory")),
                skillMap.getOrDefault(id, List.of()),
                toDate(row.get("publishDate")),
                toDateTime(row.get("firstCrawlTime")));
    }

    private String salaryText(Object min, Object max, Object months, boolean unknown) {
        if (unknown) {
            return "面议";
        }
        Integer low = toInt(min);
        Integer high = toInt(max);
        if (low == null || high == null) {
            return "薪资未知";
        }
        String text = low.equals(high) ? formatK(low) : formatK(low) + "-" + formatK(high);
        Integer monthCount = toInt(months);
        if (monthCount != null && monthCount != 12) {
            text += "·" + monthCount + "薪";
        }
        return text;
    }

    private String formatK(int value) {
        if (value < 1000) {
            return value + "元";
        }
        return BigDecimal.valueOf(value / 1000.0).setScale(1, RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString() + "K";
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean flag) {
            // Connector/J 默认把 TINYINT(1)（如 salary_unknown）映射为 Boolean
            return flag ? 1 : 0;
        }
        return ((Number) value).intValue();
    }

    private static String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private static java.time.LocalDate toDate(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.LocalDate date) {
            return date;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return java.time.LocalDate.parse(value.toString());
    }

    private static java.time.LocalDateTime toDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof java.time.LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        return java.time.LocalDateTime.parse(value.toString().replace(' ', 'T'));
    }
}
