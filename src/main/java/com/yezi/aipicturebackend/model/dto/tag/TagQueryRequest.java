package com.yezi.aipicturebackend.model.dto.tag;

import com.yezi.aipicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 标签查询请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class TagQueryRequest extends PageRequest implements Serializable {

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
