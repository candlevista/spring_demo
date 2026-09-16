package com.example.demo;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.config.JwtProperties;
import com.example.demo.config.RedisCacheProperties;
import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * 启动类。
 * <p>
 * {@code @SpringBootApplication} 会自动扫描本包及子包里的组件（Controller、Service 等）。
 * {@code @MapperScan} 扫 {@code com.example.demo} 下所有包，满足下面任一条件就会注册：
 * 带 {@code @Mapper}，或继承 {@code BaseMapper}。两种可以只写一种。
 * Elasticsearch 的 Repository 两个都不沾，不会被当成 Mapper。
 * {@code @EnableConfigurationProperties} 让 {@code application.yml} 里的 {@code app.jwt.*}、
 * {@code app.redis.*} 能注入到 {@link JwtProperties}、{@link RedisCacheProperties}。
 */
@SpringBootApplication
@MapperScan(basePackages = "com.example.demo", annotationClass = Mapper.class, markerInterface = BaseMapper.class)
@EnableConfigurationProperties({JwtProperties.class, RedisCacheProperties.class})
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

}
