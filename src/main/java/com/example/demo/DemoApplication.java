package com.example.demo;

import com.example.demo.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 启动类。
 * <p>
 * {@code @SpringBootApplication} 会自动扫描本包及子包里的组件（Controller、Service 等）。
 * {@code @EnableConfigurationProperties} 让 {@code application.properties} 里的 {@code app.jwt.*}
 * 能注入到 {@link JwtProperties}。
 */
@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

}
