package com.jobinsight;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@MapperScan({
        "com.jobinsight.module.auth.mapper",
        "com.jobinsight.module.job.mapper",
        "com.jobinsight.module.stats.mapper",
        "com.jobinsight.module.crawl.mapper",
        "com.jobinsight.module.system.mapper"
})
@SpringBootApplication
public class JobInsightApplication {

    public static void main(String[] args) {
        SpringApplication.run(JobInsightApplication.class, args);
    }
}
