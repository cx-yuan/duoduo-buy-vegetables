package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.leaderapply.SubmitLeaderApplicationReq;
import com.ddmc.service.dto.leaderapply.LeaderApplicationSubmitCommand;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationOverviewVo;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationVo;
import com.ddmc.service.service.ILeaderApplicationManageService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消费者端团长入驻申请（C14）
 *
 * <p>所有接口均需登录（默认鉴权拦截），消费者ID统一从服务端 UserContext 获取，不接受前端传入；
 * 仅能查询本人申请记录，不开放任何通用 CRUD 接口。</p>
 */
@RestController
@RequestMapping("/api/leader-application")
public class LeaderApplicationController {

    @Resource
    private ILeaderApplicationManageService applicationManageService;

    /**
     * 我的入驻申请：当前是否可申请 + 历次申请记录（含审核状态、审核时间、审核意见）
     */
    @GetMapping("/mine")
    public Result<MyLeaderApplicationOverviewVo> mine() {
        return Result.ok(applicationManageService.selectMyApplications(requireUserId()));
    }

    /**
     * 我的申请详情（服务端校验归属，禁止查询他人申请）
     */
    @GetMapping("/mine/{id}")
    public Result<MyLeaderApplicationVo> detail(@PathVariable("id") Long id) {
        return Result.ok(applicationManageService.selectMyApplicationDetail(requireUserId(), id));
    }

    /**
     * 提交团长入驻申请（新申请默认待审核；存在待审核或已通过申请时禁止重复提交）
     */
    @PostMapping("/submit")
    public Result<String> submit(@RequestBody SubmitLeaderApplicationReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("申请信息不能为空");
        }
        LeaderApplicationSubmitCommand command = new LeaderApplicationSubmitCommand();
        command.setApplicantName(req.getApplicantName());
        command.setPhone(req.getPhone());
        command.setPointName(req.getPointName());
        command.setProvince(req.getProvince());
        command.setCity(req.getCity());
        command.setDistrict(req.getDistrict());
        command.setAddress(req.getAddress());
        command.setApplyRemark(req.getApplyRemark());
        Long id = applicationManageService.submitApplication(userId, command);
        // 雪花ID以字符串返回，避免前端精度丢失
        return Result.ok(String.valueOf(id));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
