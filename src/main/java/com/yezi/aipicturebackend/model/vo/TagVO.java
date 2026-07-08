package com.yezi.aipicturebackend.model.vo;

import com.yezi.aipicturebackend.model.entity.Tag;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 标签视图对象
 */
@Data
public class TagVO implements Serializable {

    private Long id;

    private String name;

    private Integer type;

    private Long userId;

    private Date createTime;

    private Date editTime;

    private Date updateTime;

    /**
     * 创建用户信息
     */
    private UserVO user;

    /**
     * 权限列表
     */
    private List<String> permissionList = new ArrayList<>();

    private static final long serialVersionUID = 1L;

    public static Tag voToObj(TagVO vo) {
        if (vo == null) {
            return null;
        }
        Tag entity = new Tag();
        BeanUtils.copyProperties(vo, entity);
        return entity;
    }

    public static TagVO objToVo(Tag entity) {
        if (entity == null) {
            return null;
        }
        TagVO vo = new TagVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
