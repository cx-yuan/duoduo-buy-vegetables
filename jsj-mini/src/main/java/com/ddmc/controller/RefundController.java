package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.refund.RefundApplyReq;
import com.ddmc.service.dto.refund.RefundApplyCommand;
import com.ddmc.service.dto.refund.RefundApplyInfoVo;
import com.ddmc.service.dto.refund.RefundApplyResultVo;
import com.ddmc.service.dto.refund.RefundDetailVo;
import com.ddmc.service.dto.refund.RefundListQuery;
import com.ddmc.service.dto.refund.RefundPageVo;
import com.ddmc.service.service.IRefundService;
import com.ddmc.service.support.RefundProofStorage;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;

/**
 * 消费者售后退款（C12：申请、我的售后记录、售后凭证上传与受控预览）
 *
 * <p>默认鉴权拦截（需登录），消费者身份统一从 UserContext 获取；
 * 退款金额由服务端按实付金额与已退款金额计算，不接收客户端金额；
 * 售后凭证不作为公开静态资源，仅当前消费者本人或具备退款查询权限的管理员可预览。</p>
 */
@RestController
@RequestMapping("/api/refund")
public class RefundController {

    @Resource
    private IRefundService refundService;

    @Resource
    private RefundProofStorage refundProofStorage;

    /**
     * 退款申请页信息（订单摘要、实付/可退金额、是否可申请及原因）
     */
    @GetMapping("/apply-info/{orderId}")
    public Result<RefundApplyInfoVo> applyInfo(@PathVariable("orderId") Long orderId) {
        return Result.ok(refundService.getRefundApplyInfo(requireUserId(), orderId));
    }

    /**
     * 提交退款申请（整单全额退款；不修改订单/支付状态、不返还库存）
     */
    @PostMapping("/apply")
    public Result<RefundApplyResultVo> apply(@RequestBody RefundApplyReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("退款申请参数不能为空");
        }
        RefundApplyCommand command = new RefundApplyCommand();
        command.setOrderId(req.getOrderId());
        command.setReason(req.getReason());
        command.setDescription(req.getDescription());
        command.setImageUrls(req.getImageUrls());
        return Result.ok(refundService.applyRefund(userId, command));
    }

    /**
     * 我的售后记录分页列表（全部/待审核/待退款/审核拒绝/已退款）
     */
    @GetMapping("/list")
    public Result<RefundPageVo> list(@RequestParam(value = "status", required = false) Integer status,
                                     @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                     @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        RefundListQuery query = new RefundListQuery();
        query.setStatus(status);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return Result.ok(refundService.selectMyRefunds(requireUserId(), query));
    }

    /**
     * 售后详情（仅本人退款记录）
     */
    @GetMapping("/{refundId}")
    public Result<RefundDetailVo> detail(@PathVariable("refundId") Long refundId) {
        return Result.ok(refundService.selectMyRefundDetail(requireUserId(), refundId));
    }

    /**
     * 上传售后凭证图片（单张最大5MB，仅 jpg/jpeg/png/gif/bmp/webp，校验真实图片内容，按当前消费者隔离存储）
     */
    @PostMapping("/proof/upload")
    public Result<Map<String, String>> uploadProof(@RequestParam("file") MultipartFile file) {
        Long userId = requireUserId();
        if (file == null || file.isEmpty()) {
            throw new ServiceException("请选择要上传的凭证图片");
        }
        try {
            String path = refundProofStorage.storeProof(userId, file.getOriginalFilename(), file.getBytes());
            return Result.ok(Collections.singletonMap("path", path));
        } catch (IOException e) {
            throw new ServiceException("凭证图片读取失败，请重试");
        }
    }

    /**
     * 受控预览本人上传的售后凭证图片（仅允许当前消费者本人路径）
     */
    @GetMapping("/proof")
    public ResponseEntity<byte[]> proof(@RequestParam("path") String path) {
        Long userId = requireUserId();
        byte[] content = refundProofStorage.loadProof(path, userId);
        MediaType mediaType = MediaType.parseMediaType(refundProofStorage.contentType(path));
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Cache-Control", "no-store")
                .body(content);
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
