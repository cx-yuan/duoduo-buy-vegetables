package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.review.ReviewSubmitReq;
import com.ddmc.service.dto.mall.MallReviewPageVo;
import com.ddmc.service.dto.review.MyReviewItemVo;
import com.ddmc.service.dto.review.MyReviewPageVo;
import com.ddmc.service.dto.review.MyReviewQuery;
import com.ddmc.service.dto.review.OrderReviewInfoVo;
import com.ddmc.service.dto.review.ReviewSubmitCommand;
import com.ddmc.service.dto.review.ReviewSubmitResultVo;
import com.ddmc.service.service.IMallQueryService;
import com.ddmc.service.service.IProductReviewService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消费者商品评价（C13）
 *
 * <p>默认鉴权拦截（需登录），消费者身份统一从 UserContext 获取；
 * 仅允许评价本人已完成且已支付、无进行中退款申请的订单商品，每条订单明细仅可评价一次；
 * 不开放通用评价 CRUD 接口。</p>
 */
@RestController
@RequestMapping("/api/review")
public class ReviewController {

    @Resource
    private IProductReviewService productReviewService;

    @Resource
    private IMallQueryService mallQueryService;

    /**
     * 查询订单待评价商品及评价资格（后端返回资格与评价状态）
     */
    @GetMapping("/order/{orderId}")
    public Result<OrderReviewInfoVo> orderReviewInfo(@PathVariable("orderId") Long orderId) {
        return Result.ok(productReviewService.getOrderReviewInfo(requireUserId(), orderId));
    }

    /**
     * 提交指定订单明细评价（评分1-5，内容最多1000字符，允许仅评分）
     */
    @PostMapping
    public Result<ReviewSubmitResultVo> submit(@RequestBody ReviewSubmitReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("评价参数不能为空");
        }
        ReviewSubmitCommand command = new ReviewSubmitCommand();
        command.setOrderItemId(req.getOrderItemId());
        command.setScore(req.getScore());
        command.setContent(req.getContent());
        return Result.ok(productReviewService.submitReview(userId, command));
    }

    /**
     * 分页查询本人评价记录（含被隐藏评价及其展示状态）
     */
    @GetMapping("/my")
    public Result<MyReviewPageVo> myReviews(@RequestParam(value = "pageNum", required = false) Integer pageNum,
                                            @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        MyReviewQuery query = new MyReviewQuery();
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return Result.ok(productReviewService.selectMyReviews(requireUserId(), query));
    }

    /**
     * 查询本人评价详情（仅本人评价）
     */
    @GetMapping("/my/{reviewId}")
    public Result<MyReviewItemVo> myReviewDetail(@PathVariable("reviewId") Long reviewId) {
        return Result.ok(productReviewService.selectMyReviewDetail(requireUserId(), reviewId));
    }

    /**
     * 分页查询商品公开评价（仅显示中评价，昵称脱敏，不暴露用户ID/手机号/订单信息）
     */
    @GetMapping("/product/{spuId}")
    public Result<MallReviewPageVo> productReviews(@PathVariable("spuId") Long spuId,
                                                   @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                                   @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return Result.ok(mallQueryService.selectPublicReviews(spuId, pageNum, pageSize));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
