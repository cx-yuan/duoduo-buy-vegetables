package com.ddmc.web.controller.system;

import java.util.Arrays;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.config.RuoYiConfig;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.system.model.SysUser;
import com.ddmc.system.model.LoginUser;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.common.utils.DateUtils;
import com.ddmc.common.utils.SecurityUtils;
import com.ddmc.common.utils.StringUtils;
import com.ddmc.common.utils.file.FileUploadUtils;
import com.ddmc.common.utils.file.FileUtils;
import com.ddmc.framework.web.service.TokenService;
import com.ddmc.service.dto.leader.LeaderDetailVo;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.system.service.ILeaderAccountService;
import com.ddmc.system.service.ISysUserService;

/**
 * 个人信息 业务处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ILeaderAccountService leaderAccountService;

    @Autowired
    private ILeaderManageService leaderManageService;

    /**
     * 个人信息
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        // 重新查询数据库并清除密码哈希，避免向页面返回或暴露密码字段
        SysUser user = userService.selectUserById(loginUser.getUserId());
        if (user == null)
        {
            return error("用户信息不存在");
        }
        user.setPassword(null);
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        boolean leaderAccount = leaderAccountService.isLeaderAccount(loginUser.getUserId());
        ajax.put("leaderAccount", leaderAccount);
        if (leaderAccount)
        {
            // 严格按当前登录账号查询团长档案与所属自提点，不接受客户端指定团长ID
            LeaderDetailVo leaderProfile = leaderManageService.selectLeaderProfileBySysUserId(loginUser.getUserId());
            ajax.put("leaderProfile", leaderProfile);
        }
        return ajax;
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult updateProfile(@RequestBody SysUser user)
    {
        if (user == null)
        {
            return error("个人资料参数不能为空");
        }
        LoginUser loginUser = getLoginUser();
        SysUser currentUser = loginUser.getUser();
        // 社区团长业务档案（姓名、联系电话、自提点、账号状态、角色）由「团长管理」统一维护；
        // 个人中心仅允许团长修改头像（独立接口）及不影响业务档案的邮箱/性别
        if (leaderAccountService.isLeaderAccount(loginUser.getUserId()))
        {
            return updateLeaderPersonalInfo(loginUser, user);
        }
        currentUser.setNickName(user.getNickName());
        currentUser.setEmail(user.getEmail());
        currentUser.setPhonenumber(user.getPhonenumber());
        currentUser.setSex(user.getSex());
        if (StringUtils.isNotEmpty(user.getPhonenumber()) && !userService.checkPhoneUnique(currentUser))
        {
            return error("修改用户'" + loginUser.getUsername() + "'失败，手机号码已存在");
        }
        if (StringUtils.isNotEmpty(user.getEmail()) && !userService.checkEmailUnique(currentUser))
        {
            return error("修改用户'" + loginUser.getUsername() + "'失败，邮箱账号已存在");
        }
        if (userService.updateUserProfile(currentUser) > 0)
        {
            // 更新缓存用户信息
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改个人信息异常，请联系管理员");
    }

    /**
     * 社区团长个人中心仅允许修改邮箱/性别等不影响业务档案的个人信息
     */
    private AjaxResult updateLeaderPersonalInfo(LoginUser loginUser, SysUser req)
    {
        Long userId = loginUser.getUserId();
        SysUser currentUser = loginUser.getUser();
        String email = req.getEmail() == null ? "" : req.getEmail().trim();
        if (email.length() > 50)
        {
            return error("邮箱长度不能超过50个字符");
        }
        if (StringUtils.isNotEmpty(email) && !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
        {
            return error("邮箱格式不正确");
        }
        String sex = req.getSex();
        if (StringUtils.isNotEmpty(sex) && !Arrays.asList("0", "1", "2").contains(sex))
        {
            return error("性别参数不合法");
        }
        if (StringUtils.isNotEmpty(email))
        {
            SysUser emailCheck = new SysUser();
            emailCheck.setUserId(userId);
            emailCheck.setEmail(email);
            if (!userService.checkEmailUnique(emailCheck))
            {
                return error("邮箱账号已存在");
            }
        }
        // 仅构建可修改字段，不接收前端传入的昵称/手机号/状态/角色等业务档案字段
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setDeptId(0L);
        update.setEmail(email);
        if (StringUtils.isNotEmpty(sex))
        {
            update.setSex(sex);
        }
        update.setUpdateBy(loginUser.getUsername());
        if (userService.updateUserProfile(update) > 0)
        {
            currentUser.setEmail(email);
            if (StringUtils.isNotEmpty(sex))
            {
                currentUser.setSex(sex);
            }
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改个人信息异常，请联系管理员");
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE, isSaveRequestData = false)
    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody Map<String, String> params)
    {
        if (params == null)
        {
            return error("密码参数不能为空");
        }
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        String confirmPassword = params.get("confirmPassword");
        if (StringUtils.isEmpty(oldPassword))
        {
            return error("旧密码不能为空");
        }
        if (StringUtils.isEmpty(newPassword))
        {
            return error("新密码不能为空");
        }
        if (StringUtils.isEmpty(confirmPassword))
        {
            return error("确认密码不能为空");
        }
        if (newPassword.length() < 6 || newPassword.length() > 20)
        {
            return error("新密码长度需为6到20个字符");
        }
        if (newPassword.matches(".*[<>\"'|\\\\].*"))
        {
            return error("新密码不能包含非法字符：< > \" ' \\ |");
        }
        if (!newPassword.equals(confirmPassword))
        {
            return error("两次输入的密码不一致");
        }
        if (newPassword.equals(oldPassword))
        {
            return error("新密码不能与旧密码相同");
        }
        LoginUser loginUser = getLoginUser();
        Long userId = loginUser.getUserId();
        SysUser user = userService.selectUserById(userId);
        if (user == null || StringUtils.isEmpty(user.getPassword()))
        {
            return error("用户信息异常，请联系管理员");
        }
        String password = user.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("新密码不能与旧密码相同");
        }
        String encryptedPassword = SecurityUtils.encryptPassword(newPassword);
        if (userService.resetUserPwd(userId, encryptedPassword) > 0)
        {
            // 更新缓存用户密码&密码最后更新时间，仅保留当前会话，其他终端会话失效
            loginUser.getUser().setPwdUpdateDate(DateUtils.getNowDate());
            loginUser.getUser().setPassword(encryptedPassword);
            tokenService.delOtherLoginUsers(userId, loginUser.getToken());
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }

    /**
     * 头像上传
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public AjaxResult avatar(@RequestParam("avatarfile") MultipartFile file) throws Exception
    {
        if (!file.isEmpty())
        {
            LoginUser loginUser = getLoginUser();
            String avatar = FileUploadUtils.uploadImage(RuoYiConfig.getAvatarPath(), file, true);
            if (userService.updateUserAvatar(loginUser.getUserId(), avatar))
            {
                String oldAvatar = loginUser.getUser().getAvatar();
                if (StringUtils.isNotEmpty(oldAvatar))
                {
                    FileUtils.deleteFile(RuoYiConfig.getProfile() + FileUtils.stripPrefix(oldAvatar));
                }
                AjaxResult ajax = AjaxResult.success();
                ajax.put("imgUrl", avatar);
                // 更新缓存用户头像
                loginUser.getUser().setAvatar(avatar);
                tokenService.setLoginUser(loginUser);
                return ajax;
            }
        }
        return error("上传图片异常，请联系管理员");
    }
}
