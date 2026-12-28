package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.refund.AdminRefundAuditCommand;
import com.ddmc.service.dto.refund.AdminRefundDetailVo;
import com.ddmc.service.dto.refund.AdminRefundListVo;
import com.ddmc.service.dto.refund.AdminRefundQuery;
import com.ddmc.service.dto.refund.RefundProofFileVo;
import com.ddmc.service.service.IRefundManageService;

/**
 * 后台售后退款管理（平台管理员，A14）
 *
 * <p>仅提供查询、审核、模拟退款及凭证图片受控预览；不提供任意修改退款状态、退款金额、删除退款记录接口。</p>
 */
@RestController
@RequestMapping("/dd/refund")
public class DdRefundController extends BaseController
{
    @Resource
    private IRefundManageService refundManageService;

    /**
     * 分页查询退款申请列表（退款单号/订单编号/消费者/自提点/退款状态/申请时间范围）
     */
    @PreAuthorize("@ss.hasPermi('dd:refund:list')")
    @GetMapping("/list")
    public TableDataInfo list(AdminRefundQuery query)
    {
        startPage();
        List<AdminRefundListVo> list = refundManageService.selectRefundList(query);
        return getDataTable(list);
    }

    /**
     * 查询退款详情（申请信息、消费者、订单、商品快照、自提点及配送状态、凭证、审核及退款记录）
     */
    @PreAuthorize("@ss.hasPermi('dd:refund:query')")
    @GetMapping("/{refundId}")
    public AjaxResult getInfo(@PathVariable("refundId") Long refundId)
    {
        AdminRefundDetailVo detail = refundManageService.selectRefundDetail(refundId);
        return success(detail);
    }

    /**
     * 审核退款申请（仅待审核可审核；拒绝必须填写原因；审核通过不执行退款）
     */
    @PreAuthorize("@ss.hasPermi('dd:refund:audit')")
    @Log(title = "售后退款审核", businessType = BusinessType.UPDATE)
    @PostMapping("/audit")
    public AjaxResult audit(@RequestBody AdminRefundAuditCommand command)
    {
        if (command == null)
        {
            return error("审核参数不能为空");
        }
        // 审核人取当前登录后台账号ID，不接收前端传值
        command.setOperatorId(getUserId());
        return success(refundManageService.auditRefund(command));
    }

    /**
     * 模拟退款（仅审核通过可执行；按履约情况处理库存；已退款重复请求幂等返回原退款结果）
     */
    @PreAuthorize("@ss.hasPermi('dd:refund:execute')")
    @Log(title = "售后退款执行", businessType = BusinessType.UPDATE)
    @PostMapping("/{refundId}/execute")
    public AjaxResult execute(@PathVariable("refundId") Long refundId)
    {
        return success(refundManageService.executeRefund(refundId, getUserId()));
    }

    /**
     * 受控预览消费者售后凭证图片（需登录且有退款查询权限，凭证不作为公开静态资源）
     * 必须同时传入退款记录ID与图片路径，服务端校验退款记录存在、图片属于该退款记录及对应消费者
     */
    @PreAuthorize("@ss.hasPermi('dd:refund:query')")
    @GetMapping("/proof")
    public ResponseEntity<byte[]> proof(@RequestParam("refundId") Long refundId,
                                        @RequestParam("path") String path)
    {
        RefundProofFileVo file = refundManageService.loadRefundProof(refundId, path);
        MediaType mediaType = MediaType.parseMediaType(
                file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : file.getContentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Cache-Control", "no-store")
                .body(file.getContent());
    }
}
