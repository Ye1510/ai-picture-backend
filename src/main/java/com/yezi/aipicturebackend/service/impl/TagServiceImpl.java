package com.yezi.aipicturebackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yezi.aipicturebackend.exception.BusinessException;
import com.yezi.aipicturebackend.exception.ErrorCode;
import com.yezi.aipicturebackend.exception.ThrowUtils;
import com.yezi.aipicturebackend.mapper.TagMapper;
import com.yezi.aipicturebackend.model.dto.tag.TagAddRequest;
import com.yezi.aipicturebackend.model.dto.tag.TagQueryRequest;
import com.yezi.aipicturebackend.model.entity.Tag;
import com.yezi.aipicturebackend.model.entity.User;
import com.yezi.aipicturebackend.model.vo.TagVO;
import com.yezi.aipicturebackend.service.TagService;
import com.yezi.aipicturebackend.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 标签服务实现
 */
@Service
public class TagServiceImpl
        extends ServiceImpl<TagMapper, Tag>
        implements TagService {

    @Resource
    private UserService userService;

    @Override
    public long addTag(TagAddRequest req, User loginUser) {
        Tag tag = new Tag();
        BeanUtils.copyProperties(req, tag);
        // 设置默认值
        if (StrUtil.isBlank(tag.getName())) {
            tag.setName("默认标签");
        }
        // 校验
        validTag(tag, true);
        tag.setUserId(loginUser.getId());
        // 保存
        boolean result = this.save(tag);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "保存标签失败");
        return tag.getId();
    }

    @Override
    public void validTag(Tag tag, boolean add) {
        ThrowUtils.throwIf(tag == null, ErrorCode.PARAMS_ERROR);
        String name = tag.getName();
        Integer type = tag.getType();
        if (add) {
            ThrowUtils.throwIf(StrUtil.isBlank(name), ErrorCode.PARAMS_ERROR, "标签名称不能为空");
            ThrowUtils.throwIf(type == null, ErrorCode.PARAMS_ERROR, "标签类型不能为空");
        }
        if (StrUtil.isNotBlank(name) && name.length() > 30) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "标签名称过长");
        }
    }

    @Override
    public TagVO getTagVO(Tag tag, HttpServletRequest request) {
        TagVO vo = TagVO.objToVo(tag);
        // 填充关联用户
        Long userId = tag.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            vo.setUser(userService.getUserVO(user));
        }
        return vo;
    }

    @Override
    public Page<TagVO> getTagVOPage(Page<Tag> page, HttpServletRequest request) {
        List<Tag> list = page.getRecords();
        Page<TagVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isEmpty(list)) {
            return voPage;
        }
        // 对象列表 => 封装对象列表
        List<TagVO> voList = list.stream()
                .map(TagVO::objToVo)
                .collect(Collectors.toList());
        // 批量查询关联用户（防 N+1）
        Set<Long> userIdSet = list.stream()
                .map(Tag::getUserId)
                .collect(Collectors.toSet());
        Map<Long, List<User>> userMap = userService.listByIds(userIdSet)
                .stream()
                .collect(Collectors.groupingBy(User::getId));
        // 填充每个 VO
        voList.forEach(vo -> {
            Long uid = vo.getUserId();
            User user = userMap.containsKey(uid) ? userMap.get(uid).get(0) : null;
            vo.setUser(userService.getUserVO(user));
        });
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public QueryWrapper<Tag> getQueryWrapper(TagQueryRequest req) {
        QueryWrapper<Tag> qw = new QueryWrapper<>();
        if (req == null) {
            return qw;
        }
        Long id = req.getId();
        String name = req.getName();
        Integer type = req.getType();
        qw.eq(ObjUtil.isNotEmpty(id), "id", id);
        qw.like(StrUtil.isNotBlank(name), "name", name);
        qw.eq(ObjUtil.isNotEmpty(type), "type", type);
        // 排序
        String sortField = req.getSortField();
        String sortOrder = req.getSortOrder();
        if (StrUtil.isNotEmpty(sortField)) {
            qw.orderBy(true, "ascend".equals(sortOrder), sortField);
        }
        return qw;
    }
}
