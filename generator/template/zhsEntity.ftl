package ${content.entity.classPackage};

<#assign tableReMarks = "">
<#list content.entity.attrs as item>
    <#if item.field == "id">
        <#if content.table.remarks?? && content.table.remarks != "">
            <#assign tableReMarks = content.table.remarks>
        <#elseif item.remarks?? && item.remarks != "">
            <#assign tableReMarks = item.remarks>
        <#else>
            <#assign tableReMarks = content.entity.tableName + "实体类">
        </#if>
    </#if>
</#list>

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;


/**
 * ${tableReMarks}（jsj-service）
 *
 * @author ${content.author!}
 * @since ${content.now!}
 */
@Data
@TableName("${content.entity.tableName}")
public class ${content.entity.className} implements Serializable {

    <#list content.entity.attrs as item>
    <#if item.field == "id">
    @JsonSerialize(using = ToStringSerializer.class)
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long ${item.field};

    <#elseif item.field == "isDelete">
    @TableLogic
    private Integer ${item.field};

    <#elseif item.javaType = "java.util.Date">
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    <#if item.field == "createTime">
    @TableField(fill = FieldFill.INSERT)
    <#elseif item.field == "updateTime">
    @TableField(fill = FieldFill.INSERT_UPDATE)
    </#if>
    private Date ${item.field};

    <#elseif item.javaType = "Long">
    @JsonSerialize(using = ToStringSerializer.class)
    private Long ${item.field};

    <#else>
    private ${item.javaType} ${item.field};
    </#if>
    </#list>
}
