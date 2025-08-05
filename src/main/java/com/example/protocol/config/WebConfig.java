package com.example.protocol.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration // 标记这是一个配置类
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // **对所有路径应用 CORS 规则**
//                .allowedOrigins(
//                        "http://localhost:8081", // 允许本地前端开发环境访问
//                        "http://192.168.0.119:3000",
//                        "https://your-production-frontend.com" // 允许你的生产环境前端域名访问
//                )
                // 或者，如果你确定需要允许所有源，但**不推荐在生产环境使用**：
                .allowedOrigins("*")

                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的 HTTP 方法
                .allowedHeaders("*") // 允许所有请求头，你也可以指定具体的请求头
                //.allowCredentials(true) // **是否允许发送 Cookie 等凭证信息**。如果设置为 true，allowedOrigins 不能为 "*"
                .maxAge(3600); // 预检请求（OPTIONS）的缓存时间，单位秒。3600 秒 = 1 小时
    }
}
