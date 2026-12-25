package ${content.serviceImpl.classPackage};

<#assign tableReMarks = "">
<#list content.entity.attrs as item>
    <#if item.field == "id">
        <#if content.table.remarks?? && content.table.remarks != "">
            <#assign tableReMarks = content.table.remarks >
        <#elseif item.remarks?? && item.remarks != "">
            <#assign tableReMarks = item.remarks>
        <#else>
            <#assign tableReMarks = content.entity.tableName>
        </#if>
        <#break>
    </#if>
</#list>

import ${content.entity.classPackage}.${content.entity.className};
import ${content.dao.classPackage}.${content.dao.className};
import ${content.service.classPackage}.${content.service.className};
import ${content.createDto.classPackage}.${content.createDto.className};

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * ${tableReMarks} Service 实现（jsj-service）
 *
 * @author ${content.author!}
 * @since ${content.now!}
 */
@Service
@Slf4j
public class ${content.serviceImpl.className} extends ServiceImpl<${content.dao.className}, ${content.entity.className}> implements ${content.service.className} {

    @Override
    public Long addOrUpdate(${content.createDto.className} ${content.createDto.className?uncap_first}) {
        if (${content.createDto.className?uncap_first} == null) {
            throw new BusinessException("数据不能为空");
        }
        ${content.entity.className} ${content.entity.className?uncap_first} = new ${content.entity.className}();
        BeanUtils.copyProperties(${content.createDto.className?uncap_first}, ${content.entity.className?uncap_first});
        if (${content.createDto.className?uncap_first}.getId() == null) {
            save(${content.entity.className?uncap_first});
        } else {
            updateById(${content.entity.className?uncap_first});
        }
        return ${content.entity.className?uncap_first}.getId();
    }
}
