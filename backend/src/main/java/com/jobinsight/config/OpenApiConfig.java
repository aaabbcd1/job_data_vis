package com.jobinsight.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI jobInsightOpenApi() {
        return new OpenAPI().info(new Info()
                .title("职数洞察 API")
                .description("招聘信息数据可视化平台服务端接口")
                .version("1.0.0"));
    }
}
