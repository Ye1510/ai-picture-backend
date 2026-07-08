package com.yezi.aipicturebackend.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class TagControllerTest {

    @Resource
    private WebApplicationContext wac;

    @Test
    void contextLoads() {
        // 验证应用上下文可以加载
    }
}
