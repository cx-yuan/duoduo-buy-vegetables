package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.consumer.ConsumerDetailVo;
import com.ddmc.service.dto.consumer.ConsumerListQuery;
import com.ddmc.service.dto.consumer.ConsumerListVo;
import com.ddmc.service.dto.consumer.ConsumerStatusCommand;
import com.ddmc.service.service.IConsumerService;

/**
 * 消费者管理（后台管理端）
 *
 * <p>消费者数据复用移动端 user / user_sensitive_info / user_login_session 体系，
 * 业务校验与数据查询统一由 jsj-service 的 IConsumerService 完成；
 * 本控制器只负责参数接收、权限校验、操作人注入与响应。</p>
 */
@RestController
@RequestMapping("/dd/consumer")
public class DdConsumerController extends BaseController
{
    @Resource
    private IConsumerService consumerService;

    /**
     * 分页查询消费者列表
     */
    @PreAuthorize("@ss.hasPermi('dd:consumer:list')")
    @GetMapping("/list")
    public TableDataInfo list(ConsumerListQuery query)
    {
        startPage();
        List<ConsumerListVo> list = consumerService.selectConsumerList(query);
        return getDataTable(list);
    }

    /**
     * 查询消费者详情（只读）
     */
    @PreAuthorize("@ss.hasPermi('dd:consumer:query')")
    @GetMapping("/{userId}")
    public AjaxResult getInfo(@PathVariable("userId") Long userId)
    {
        ConsumerDetailVo detail = consumerService.selectConsumerDetail(userId);
        return success(detail);
    }

    /**
     * 启用/停用消费者账号
     */
    @PreAuthorize("@ss.hasPermi('dd:consumer:status')")
    @Log(title = "消费者管理", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody ConsumerStatusCommand command)
    {
        if (command.getUserId() == null || command.getStatus() == null)
        {
            return error("消费者ID和账号状态不能为空");
        }
        command.setOperatorId(getUserId());
        return toAjax(consumerService.changeStatus(command));
    }
}
