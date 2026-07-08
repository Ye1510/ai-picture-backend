package com.yezi.aipicturebackend;

import org.apache.shardingsphere.spring.boot.ShardingSphereAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(exclude = {ShardingSphereAutoConfiguration.class})
@EnableAsync
// 移除重复的@MapperScan注解，避免与MybatisPlusConfig类中的重复
//@MapperScan("com.yezi.aipicturebackend.mapper")
@EnableAspectJAutoProxy(exposeProxy = true)
public class AiPictureBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiPictureBackendApplication.class, args);
    }

}