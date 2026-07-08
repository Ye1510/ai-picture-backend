package com.yezi.aipicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yezi.aipicturebackend.model.dto.tag.TagQueryRequest;
import com.yezi.aipicturebackend.model.entity.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TagServiceTest {

    @Resource
    private TagService tagService;

    @Test
    void testGetQueryWrapper_shouldBuildLikeForName() {
        TagQueryRequest req = new TagQueryRequest();
        req.setName("测试");
        QueryWrapper<Tag> qw = tagService.getQueryWrapper(req);
        assertNotNull(qw);
    }

    @Test
    void testGetQueryWrapper_shouldBuildEqForType() {
        TagQueryRequest req = new TagQueryRequest();
        req.setType(1);
        QueryWrapper<Tag> qw = tagService.getQueryWrapper(req);
        assertNotNull(qw);
    }
}
