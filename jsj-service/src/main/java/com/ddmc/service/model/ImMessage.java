package com.ddmc.service.model;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * IM消息表
 */
@Data
@TableName("im_message")
public class ImMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private String conversationId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long senderId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long receiverId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long groupId;

    /** 消息类型: 1=文本 2=图片 3=语音 4=视频 5=文件 6=系统通知 */
    private Integer msgType;

    private String content;

    /** 客户端消息ID — 与 sender_id 组合做去重 */
    private String clientMsgId;

    /** 扩展字段JSON */
    private String extra;

    /** 消息状态: 0=未送达 1=已送达 2=已读 3=已撤回 */
    private Integer status;

    /** 逻辑删除：0未删 1已删 */
    @TableLogic
    private Integer isDelete;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
