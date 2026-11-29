package com.jobinsight.module.stats.dto;

import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * 筛选参数组是 8 个统计接口的共同入口，任何越界参数都必须显式报 40001，不能静默纠正。
 */
class JobFilterRequestTest {

    private BizException invalid(JobFilterRequest request) {
        return catchThrowableOfType(request::toFilter, BizException.class);
    }

    @Test
    void defaultRangeIs30Days() {
        JobFilter filter = new JobFilterRequest().toFilter();

        assertThat(filter.getEndDate()).isEqualTo(LocalDate.now());
        assertThat(filter.getStartDate()).isEqualTo(LocalDate.now().minusDays(29));
    }

    @Test
    void rangeOutsideEnumIsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setRange(45);

        BizException ex = invalid(request);

        assertThat(ex).isNotNull();
        assertThat(ex.getResultCode()).isEqualTo(ResultCode.PARAM_INVALID);
    }

    @Test
    void rangeAcceptsAllAllowedValues() {
        for (int range : new int[]{7, 30, 90, 180}) {
            JobFilterRequest request = new JobFilterRequest();
            request.setRange(range);

            JobFilter filter = request.toFilter();

            assertThat(filter.getStartDate()).isEqualTo(LocalDate.now().minusDays(range - 1L));
        }
    }

    @Test
    void explicitDatesWinOverRange() {
        JobFilterRequest request = new JobFilterRequest();
        request.setRange(7);
        request.setStartDate(LocalDate.now().minusDays(10));
        request.setEndDate(LocalDate.now().minusDays(1));

        JobFilter filter = request.toFilter();

        assertThat(filter.getStartDate()).isEqualTo(LocalDate.now().minusDays(10));
        assertThat(filter.getEndDate()).isEqualTo(LocalDate.now().minusDays(1));
    }

    @Test
    void singleSidedDateIsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setStartDate(LocalDate.now().minusDays(3));

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void startAfterEndIsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().minusDays(1));

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void spanLongerThan365DaysIsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setStartDate(LocalDate.now().minusDays(366));
        request.setEndDate(LocalDate.now());

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void futureEndDateIsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setStartDate(LocalDate.now().minusDays(1));
        request.setEndDate(LocalDate.now().plusDays(1));

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void citiesOver20IsRejected() {
        JobFilterRequest request = new JobFilterRequest();
        request.setCities(IntStream.rangeClosed(1, 21)
                .mapToObj(i -> String.format("1101%02d", i))
                .collect(Collectors.joining(",")));

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void citiesAreDeduplicatedAndTrimmed() {
        JobFilterRequest request = new JobFilterRequest();
        request.setCities(" 110100 , 110100 ,310100");

        JobFilter filter = request.toFilter();

        assertThat(filter.getCityCodes()).containsExactly("110100", "310100");
    }

    @Test
    void unknownEducationIsRejectedButUnlimitedBecomesNull() {
        JobFilterRequest bad = new JobFilterRequest();
        bad.setEducation("高中");
        assertThat(invalid(bad)).isNotNull();

        JobFilterRequest unlimited = new JobFilterRequest();
        unlimited.setEducation("不限");
        assertThat(unlimited.toFilter().getEducation()).isNull();
    }

    @Test
    void salaryRangeOrderIsValidated() {
        JobFilterRequest request = new JobFilterRequest();
        request.setSalaryMin(30000);
        request.setSalaryMax(10000);

        assertThat(invalid(request)).isNotNull();

        JobFilterRequest negative = new JobFilterRequest();
        negative.setSalaryMin(-1);
        assertThat(invalid(negative)).isNotNull();
    }

    @Test
    void skillIdMustBePositive() {
        JobFilterRequest request = new JobFilterRequest();
        request.setSkillId(0);

        assertThat(invalid(request)).isNotNull();
    }

    @Test
    void keywordIsTrimmedAndLengthCapped() {
        JobFilterRequest blank = new JobFilterRequest();
        blank.setKeyword("   ");
        assertThat(blank.toFilter().getKeyword()).isNull();

        JobFilterRequest tooLong = new JobFilterRequest();
        tooLong.setKeyword("a".repeat(33));
        assertThat(invalid(tooLong)).isNotNull();
    }

    @Test
    void detailOnlyReflectsFiltersThatAggregateCannotServe() {
        JobFilterRequest request = new JobFilterRequest();
        request.setRange(30);
        assertThat(request.toFilter().detailOnly()).isFalse();

        request.setSkillId(1);
        assertThat(request.toFilter().detailOnly()).isTrue();
    }
}
