package com.justword.content;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.elasticsearch.ElasticsearchDataAutoConfiguration;
import org.springframework.boot.autoconfigure.elasticsearch.ElasticsearchClientAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.context.annotation.ComponentScan;
import com.justword.feign.config.FeignConfiguration;

/**
 * 内容服务启动类
 */
@SpringBootApplication(exclude = {ElasticsearchClientAutoConfiguration.class, ElasticsearchDataAutoConfiguration.class})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.justword.feign", defaultConfiguration = FeignConfiguration.class)
@EnableAsync
//@MapperScan("com.justword.content.mapper")
//@ComponentScan("com.justword.content")
public class ContentApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(ContentApplication.class, args);
    }
}











