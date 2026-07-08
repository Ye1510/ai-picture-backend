package com.yezi.aipicturebackend.model.dto.tag;

import lombok.Data;

import java.io.Serializable;

/**
 * 标签更新请求（管理员）
 */
@Data
public class TagUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 标签名称
     */
    private String name;

    /**
     * 标签类型：0=分类标签 1=内容标签
     */
    private Integer type;

    private static final long serialVersionUID = 1L;
}
