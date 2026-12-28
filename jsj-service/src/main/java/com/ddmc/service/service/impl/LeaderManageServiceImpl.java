package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.leader.LeaderDetailVo;
import com.ddmc.service.dto.leader.LeaderListQuery;
import com.ddmc.service.dto.leader.LeaderListVo;
import com.ddmc.service.dto.leader.LeaderOptionVo;
import com.ddmc.service.dto.leader.LeaderStatusCommand;
import com.ddmc.service.dto.leader.LeaderUpdateCommand;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 社区团长管理服务实现（jsj-service）
 *
 * <p>业务规则：</p>
 * <ul>
 *     <li>团长状态：0停用，1启用；与 sys_user.status（0正常 1停用）语义不同，状态同步由管理端负责转换</li>
 *     <li>同一后台账号只能对应一个团长记录</li>
 *     <li>停用团长前校验：不允许存在启用中的自提点、未完成订单</li>
 *     <li>团长业务（L02 等）按当前登录后台账号ID解析团长，不信任前端传入的团长ID</li>
 * </ul>
 */
@Service
@Slf4j
public class LeaderManageServiceImpl implements ILeaderManageService {

    /** 团长状态：停用 */
    private static final int STATUS_DISABLED = 0;
    /** 团长状态：启用 */
    private static final int STATUS_ENABLED = 1;
    /** 手机号格式 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_PHONE_LENGTH = 20;

    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;

    @Override
    public List<LeaderListVo> selectLeaderList(LeaderListQuery query) {
        return ddLeaderMapper.selectLeaderList(query == null ? new LeaderListQuery() : query);
    }

    @Override
    public List<LeaderOptionVo> selectLeaderOptions() {
        return ddLeaderMapper.selectLeaderOptions();
    }

    @Override
    public LeaderDetailVo selectLeaderDetail(Long leaderId) {
        if (leaderId == null) {
            throw new BusinessException("团长ID不能为空");
        }
        LeaderDetailVo detail = ddLeaderMapper.selectLeaderDetail(leaderId);
        if (detail == null) {
            throw new BusinessException("团长不存在或已删除");
        }
        detail.setPickupPoints(ddPickupPointMapper.selectLeaderPickupPoints(leaderId));
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createLeaderRecord(Long userId, String leaderName, String phone, Long operatorId) {
        if (userId == null) {
            throw new BusinessException("后台账号不能为空");
        }
        String name = normalizeText(leaderName);
        String mobile = normalizeText(phone);
        validateProfile(name, mobile);
        if (ddLeaderMapper.countByUserId(userId) > 0) {
            throw new BusinessException("该后台账号已绑定团长记录，同一账号只能对应一个团长");
        }
        DdLeader leader = new DdLeader();
        leader.setUserId(userId);
        leader.setLeaderName(name);
        leader.setPhone(mobile);
        leader.setStatus(STATUS_ENABLED);
        leader.setIsDelete(0);
        leader.setCreateBy(operatorId);
        leader.setUpdateBy(operatorId);
        try {
            int rows = ddLeaderMapper.insert(leader);
            if (rows <= 0 || leader.getId() == null) {
                throw new BusinessException("团长档案创建失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            log.warn("创建团长触发唯一约束冲突, userId={}", userId, e);
            throw new BusinessException("该后台账号已绑定团长记录，同一账号只能对应一个团长");
        }
        return leader.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DdLeader updateLeaderProfile(LeaderUpdateCommand command) {
        if (command == null || command.getId() == null) {
            throw new BusinessException("团长ID不能为空");
        }
        DdLeader existing = ddLeaderMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("团长不存在或已删除");
        }
        String name = normalizeText(command.getLeaderName());
        String mobile = normalizeText(command.getPhone());
        validateProfile(name, mobile);
        int rows = ddLeaderMapper.update(null, Wrappers.<DdLeader>lambdaUpdate()
                .eq(DdLeader::getId, existing.getId())
                .set(DdLeader::getLeaderName, name)
                .set(DdLeader::getPhone, mobile)
                .set(DdLeader::getUpdateBy, command.getOperatorId()));
        if (rows <= 0) {
            throw new BusinessException("团长信息更新失败，请重试");
        }
        existing.setLeaderName(name);
        existing.setPhone(mobile);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DdLeader changeLeaderStatus(LeaderStatusCommand command) {
        if (command == null || command.getId() == null) {
            throw new BusinessException("团长ID不能为空");
        }
        Integer status = command.getStatus();
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new BusinessException("团长状态不合法");
        }
        DdLeader existing = ddLeaderMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("团长不存在或已删除");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return existing;
        }
        if (status == STATUS_DISABLED) {
            long enabledPoints = ddLeaderMapper.countEnabledPickupPoints(existing.getId());
            if (enabledPoints > 0) {
                throw new BusinessException("该团长仍有启用中的自提点，请先停用自提点后再停用团长");
            }
            long pendingOrders = ddLeaderMapper.countPendingOrders(existing.getId());
            if (pendingOrders > 0) {
                throw new BusinessException("该团长存在未完成订单，请先完成订单或业务交接后再停用");
            }
        }
        int rows = ddLeaderMapper.update(null, Wrappers.<DdLeader>lambdaUpdate()
                .eq(DdLeader::getId, existing.getId())
                .set(DdLeader::getStatus, status)
                .set(DdLeader::getUpdateBy, command.getOperatorId()));
        if (rows <= 0) {
            throw new BusinessException("团长状态更新失败，请重试");
        }
        existing.setStatus(status);
        return existing;
    }

    @Override
    public DdLeader requireLeaderBySysUserId(Long sysUserId) {
        if (sysUserId == null) {
            throw new BusinessException("未获取到登录账号信息");
        }
        // 同时校验团长状态、关联后台账号状态及有效社区团长角色
        DdLeader leader = ddLeaderMapper.selectValidLeaderBySysUserId(sysUserId);
        if (leader == null) {
            throw new BusinessException("当前账号未绑定有效团长或账号/角色已失效，请联系平台管理员");
        }
        return leader;
    }

    @Override
    public LeaderDetailVo selectLeaderProfileBySysUserId(Long sysUserId) {
        if (sysUserId == null) {
            throw new BusinessException("未获取到登录账号信息");
        }
        // 严格按当前登录后台账号查询，不接受客户端传入的团长ID
        DdLeader leader = ddLeaderMapper.selectOne(Wrappers.<DdLeader>lambdaQuery()
                .eq(DdLeader::getUserId, sysUserId)
                .last("limit 1"));
        if (leader == null) {
            return null;
        }
        return selectLeaderDetail(leader.getId());
    }

    @Override
    public boolean isLeaderAccount(Long userId) {
        return userId != null && ddLeaderMapper.countByUserId(userId) > 0;
    }

    private void validateProfile(String leaderName, String phone) {
        if (!StringUtils.hasText(leaderName)) {
            throw new BusinessException("团长姓名不能为空");
        }
        if (leaderName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("团长姓名长度不能超过" + MAX_NAME_LENGTH + "个字符");
        }
        if (!StringUtils.hasText(phone)) {
            throw new BusinessException("手机号不能为空");
        }
        if (phone.length() > MAX_PHONE_LENGTH || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
