package com.justword.feign.config;

import feign.Logger;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignConfiguration {
    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    //在openFeign远程调用前，使用这个拦截器将user-info添加到请求头上。
    @Bean
    public RequestInterceptor feignRequestInterceptor() {

        RequestInterceptor requestInterceptor = new RequestInterceptor() {
            @Override
            public void apply(RequestTemplate requestTemplate) {
                ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
//                Long userId = (Long) requestAttributes.getRequest().getAttribute("user-id");
                String userId = requestAttributes.getRequest().getHeader("user-id");
                if (userId != null && !userId.equals("")) {
                    requestTemplate.header("user-id",userId);
                }
            }
        };
        return requestInterceptor;
    }
}
