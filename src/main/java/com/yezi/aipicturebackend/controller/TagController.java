package com.yezi.aipicturebackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yezi.aipicturebackend.annotation.AuthCheck;
import com.yezi.aipicturebackend.common.BaseResponse;
import com.yezi.aipicturebackend.common.DeleteRequest;
import com.yezi.aipicturebackend.common.ResultUtils;
import com.yezi.aipicturebackend.constant.UserConstant;
import com.yezi.aipicturebackend.exception.BusinessException;
import com.yezi.aipicturebackend.exception.ErrorCode;
import com.yezi.aipicturebackend.exception.ThrowUtils;
import com.yezi.aipicturebackend.model.dto.tag.TagAddRequest;
import com.yezi.aipicturebackend.model.dto.tag.TagEditRequest;
import com.yezi.aipicturebackend.model.dto.tag.TagQueryRequest;
import com.yezi.aipicturebackend.model.dto.tag.TagUpdateRequest;
import com.yezi.aipicturebackend.model.entity.Tag;
import com.yezi.aipicturebackend.model.entity.User;
import com.yezi.aipicturebackend.model.vo.TagVO;
import com.yezi.aipicturebackend.service.TagService;
import com.yezi.aipicturebackend.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 标签控制器
 */
@RestController
@RequestMapping("/tag")
public class TagController {

    @Resource
    private TagService tagService;

    @Resource
    private UserService userService;

    // ==================== 新增 ====================

    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Long> addTag(
            @RequestBody TagAddRequest req, HttpServletRequest request) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        long id = tagService.addTag(req, loginUser);
        return ResultUtils.success(id);
    }

    // ==================== 删除 ====================

    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteTag(@RequestBody DeleteRequest deleteRequest) {
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR);
        Tag old = tagService.getById(deleteRequest.getId());
        ThrowUtils.throwIf(old == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = tagService.removeById(deleteRequest.getId());
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    // ==================== 管理员更新 ====================

    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateTag(@RequestBody TagUpdateRequest req) {
        ThrowUtils.throwIf(req == null || req.getId() <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = new Tag();
        BeanUtils.copyProperties(req, tag);
        tagService.validTag(tag, false);
        Tag old = tagService.getById(req.getId());
        ThrowUtils.throwIf(old == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = tagService.updateById(tag);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    // ==================== 按 ID 查询（管理员）====================

    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Tag> getTagById(long id) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = tagService.getById(id);
        ThrowUtils.throwIf(tag == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(tag);
    }

    // ==================== 按 ID 查询 VO ====================

    @GetMapping("/get/vo")
    public BaseResponse<TagVO> getTagVOById(
            long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = tagService.getById(id);
        ThrowUtils.throwIf(tag == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(tagService.getTagVO(tag, request));
    }

    // ==================== 分页查询（管理员）====================

    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Tag>> listTagByPage(
            @RequestBody TagQueryRequest req) {
        Page<Tag> page = tagService.page(
                new Page<>(req.getCurrent(), req.getPageSize()),
                tagService.getQueryWrapper(req));
        return ResultUtils.success(page);
    }

    // ==================== 分页查询 VO ====================

    @PostMapping("/list/page/vo")
    public BaseResponse<Page<TagVO>> listTagVOByPage(
            @RequestBody TagQueryRequest req, HttpServletRequest request) {
        ThrowUtils.throwIf(req.getPageSize() > 20, ErrorCode.PARAMS_ERROR);
        Page<Tag> page = tagService.page(
                new Page<>(req.getCurrent(), req.getPageSize()),
                tagService.getQueryWrapper(req));
        return ResultUtils.success(tagService.getTagVOPage(page, request));
    }

    // ==================== 用户编辑 ====================

    @PostMapping("/edit")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> editTag(
            @RequestBody TagEditRequest req, HttpServletRequest request) {
        ThrowUtils.throwIf(req == null || req.getId() <= 0, ErrorCode.PARAMS_ERROR);
        Tag tag = new Tag();
        BeanUtils.copyProperties(req, tag);
        tagService.validTag(tag, false);
        Tag old = tagService.getById(req.getId());
        ThrowUtils.throwIf(old == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = tagService.updateById(tag);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }
}
