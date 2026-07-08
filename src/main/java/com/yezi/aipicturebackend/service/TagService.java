package com.yezi.aipicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yezi.aipicturebackend.model.dto.tag.TagAddRequest;
import com.yezi.aipicturebackend.model.dto.tag.TagQueryRequest;
import com.yezi.aipicturebackend.model.entity.Tag;
import com.yezi.aipicturebackend.model.entity.User;
import com.yezi.aipicturebackend.model.vo.TagVO;

import javax.servlet.http.HttpServletRequest;

public interface TagService extends IService<Tag> {

    long addTag(TagAddRequest req, User loginUser);

    void validTag(Tag tag, boolean add);

    TagVO getTagVO(Tag tag, HttpServletRequest request);

    Page<TagVO> getTagVOPage(Page<Tag> page, HttpServletRequest request);

    QueryWrapper<Tag> getQueryWrapper(TagQueryRequest req);
}
