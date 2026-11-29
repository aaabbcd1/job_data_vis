package com.jobinsight.module.stats.vo;

import java.util.List;

public record EducationExperienceVO(
        List<NameCountVO> education,
        List<NameCountVO> experience
) {
    public record NameCountVO(String name, long count, double ratio) {
    }
}
