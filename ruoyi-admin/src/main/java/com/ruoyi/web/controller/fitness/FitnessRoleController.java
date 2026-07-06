package com.ruoyi.web.controller.fitness;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysUserService;

/**
 * 健身角色选择与注册控制器
 * 实现前置角色分流机制：用户首次进入系统时选择「学员」或「教练」
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/fitness/role")
public class FitnessRoleController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    /**
     * 设置当前登录用户的健身角色
     * 前置分流：用户选择后写入 sys_user.fitness_role
     */
    @Log(title = "健身角色选择", businessType = BusinessType.UPDATE)
    @PostMapping("/select")
    public AjaxResult selectRole(@RequestBody Map<String, String> params)
    {
        String fitnessRole = params.get("fitnessRole");
        if (fitnessRole == null || (!fitnessRole.equals("student") && !fitnessRole.equals("coach")))
        {
            return error("请选择有效角色：student（学员）或 coach（教练）");
        }

        // 获取当前登录用户
        Long userId = SecurityUtils.getUserId();
        SysUser user = userService.selectUserById(userId);
        if (user == null)
        {
            return error("用户不存在");
        }

        // 更新健身角色
        user.setFitnessRole(fitnessRole);
        userService.updateUser(user);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("fitnessRole", fitnessRole);
        result.put("roleName", fitnessRole.equals("student") ? "学员" : "教练");
        return success(result);
    }

    /**
     * 获取当前用户的健身角色
     */
    @GetMapping("/current")
    public AjaxResult getCurrentRole()
    {
        Long userId = SecurityUtils.getUserId();
        SysUser user = userService.selectUserById(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("fitnessRole", user != null ? user.getFitnessRole() : null);
        result.put("isSet", user != null && user.getFitnessRole() != null);
        return success(result);
    }

    /**
     * 获取当前用户的完整健身角色信息
     */
    @GetMapping("/info")
    public AjaxResult getRoleInfo()
    {
        Long userId = SecurityUtils.getUserId();
        SysUser user = userService.selectUserById(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("nickName", user != null ? user.getNickName() : "");
        result.put("fitnessRole", user != null ? user.getFitnessRole() : null);
        result.put("roleName", user != null && "coach".equals(user.getFitnessRole()) ? "教练" : "学员");
        result.put("isSet", user != null && user.getFitnessRole() != null);

        return success(result);
    }
}
