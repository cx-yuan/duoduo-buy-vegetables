package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.pickup.PickupPointListQuery;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.dto.pickup.PickupPointSaveCommand;
import com.ddmc.service.dto.pickup.PickupPointStatusCommand;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.IPickupPointManageService;

/**
 * 自提点管理（平台管理员，A08）
 */
@RestController
@RequestMapping("/dd/pickupPoint")
public class DdPickupPointController extends BaseController
{
    @Resource
    private IPickupPointManageService pickupPointManageService;

    @Resource
    private ILeaderManageService leaderManageService;

    /**
     * 分页查询自提点列表
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:list')")
    @GetMapping("/list")
    public TableDataInfo list(PickupPointListQuery query)
    {
        startPage();
        List<PickupPointListVo> list = pickupPointManageService.selectPickupPointList(query);
        return getDataTable(list);
    }

    /**
     * 团长下拉选项（负责人选择用，仅返回真实团长数据）
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:list')")
    @GetMapping("/leaderOptions")
    public AjaxResult leaderOptions()
    {
        return success(leaderManageService.selectLeaderOptions());
    }

    /**
     * 查询自提点详情
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(pickupPointManageService.selectPickupPointDetail(id));
    }

    /**
     * 新增自提点
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:add')")
    @Log(title = "自提点管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody PickupPointSaveCommand command)
    {
        command.setId(null);
        command.setOperatorId(getUserId());
        Long id = pickupPointManageService.savePickupPoint(command);
        return success(id);
    }

    /**
     * 编辑自提点
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:edit')")
    @Log(title = "自提点管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody PickupPointSaveCommand command)
    {
        if (command.getId() == null)
        {
            return error("自提点ID不能为空");
        }
        command.setOperatorId(getUserId());
        pickupPointManageService.savePickupPoint(command);
        return success();
    }

    /**
     * 启用/停用自提点
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupPoint:status')")
    @Log(title = "自提点启停", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody PickupPointStatusCommand command)
    {
        if (command.getId() == null || command.getStatus() == null)
        {
            return error("自提点ID和状态不能为空");
        }
        command.setOperatorId(getUserId());
        return toAjax(pickupPointManageService.changeStatus(command));
    }
}
