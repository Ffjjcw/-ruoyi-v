package com.ruoyi.web.controller.fitness;

import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

/**
 * 分化训练计划控制器 - 胸/背/腿自由分化计划
 */
@RestController
@RequestMapping("/fitness/split")
public class FitnessSplitPlanController extends BaseController
{
    @Autowired private JdbcTemplate jdbcTemplate;
    private final ObjectMapper om = new ObjectMapper();

    /** 计划列表 */
    @PreAuthorize("@ss.hasPermi('fitness:split:list')")
    @GetMapping("/list")
    public TableDataInfo list() {
        startPage();
        Long userId = SecurityUtils.getUserId();
        return getDataTable(jdbcTemplate.queryForList(
            "SELECT id,plan_name,split_type,is_active,create_time,update_time FROM fitness_split_plan WHERE user_id=? ORDER BY create_time DESC",
            userId));
    }

    /** 获取当前激活计划 */
    @GetMapping("/active")
    public AjaxResult getActive() {
        Long userId = SecurityUtils.getUserId();
        List<Map<String,Object>> list = jdbcTemplate.queryForList(
            "SELECT * FROM fitness_split_plan WHERE user_id=? AND is_active='1' LIMIT 1", userId);
        if (list.isEmpty()) {
            // 返回默认推拉腿模板
            return success(buildPPLTemplate());
        }
        Map<String,Object> plan = list.get(0);
        try {
            if (plan.get("schedule_json") != null) {
                plan.put("schedule", om.readValue((String)plan.get("schedule_json"), new TypeReference<Map<String,Object>>(){}));
            }
        } catch(Exception e) { logger.error("解析计划JSON失败",e); }
        return success(plan);
    }

    /** 创建/更新计划 */
    @PreAuthorize("@ss.hasPermi('fitness:split:list')")
    @Log(title="分化计划",businessType=BusinessType.INSERT)
    @PostMapping
    public AjaxResult save(@RequestBody Map<String,Object> body) {
        Long userId = SecurityUtils.getUserId();
        String planName = (String)body.get("planName");
        String splitType = (String)body.get("splitType");
        String isActive = (String)body.getOrDefault("isActive","0");
        try {
            String scheduleJson = om.writeValueAsString(body.get("schedule"));
            // 如果设置为激活，先将其他计划取消激活
            if ("1".equals(isActive)) {
                jdbcTemplate.update("UPDATE fitness_split_plan SET is_active='0' WHERE user_id=?", userId);
            }
            jdbcTemplate.update(
                "INSERT INTO fitness_split_plan (user_id,plan_name,split_type,schedule_json,is_active,create_time) VALUES (?,?,?,?,?,sysdate())",
                userId, planName, splitType, scheduleJson, isActive);
        } catch(Exception e) { return error("保存失败："+e.getMessage()); }
        return success();
    }

    /** 激活计划 */
    @PutMapping("/{id}/activate")
    public AjaxResult activate(@PathVariable Long id) {
        Long userId = SecurityUtils.getUserId();
        jdbcTemplate.update("UPDATE fitness_split_plan SET is_active='0' WHERE user_id=?", userId);
        jdbcTemplate.update("UPDATE fitness_split_plan SET is_active='1',update_time=sysdate() WHERE id=? AND user_id=?", id, userId);
        return success();
    }

    /** 删除计划 */
    @DeleteMapping("/{id}")
    public AjaxResult delete(@PathVariable Long id) {
        jdbcTemplate.update("DELETE FROM fitness_split_plan WHERE id=? AND user_id=?", id, SecurityUtils.getUserId());
        return success();
    }

    /** 获取预设模板 */
    @GetMapping("/templates")
    public AjaxResult getTemplates() {
        List<Map<String,Object>> templates = new ArrayList<>();
        templates.add(buildPPLTemplate());
        templates.add(buildBroSplitTemplate());
        templates.add(buildUpperLowerTemplate());
        return success(templates);
    }

    // ===== 预设模板 =====

    /** 推拉腿(PPL) */
    private Map<String,Object> buildPPLTemplate() {
        Map<String,Object> t = new HashMap<>();
        t.put("type","push_pull_legs");
        t.put("name","推拉腿分化(PPL)");
        t.put("description","6天循环：推-拉-腿-推-拉-腿-休息");
        t.put("route","ppl");
        Map<String,Object> sched = new LinkedHashMap<>();
        sched.put("周一(推)", buildDay("胸/肩/三头", new String[]{
            "杠铃平板卧推(4x6-8)","上斜杠铃卧推(4x8-10)","哑铃坐姿推举(4x8-10)",
            "哑铃侧平举(4x12-15)","窄距卧推(3x8-10)","龙门架三头下压(3x12-15)"}));
        sched.put("周二(拉)", buildDay("背/二头/后束", new String[]{
            "引体向上(4x6-8)","杠铃划船(4x8-10)","高位下拉(3x10-12)",
            "坐姿窄距划船(3x10-12)","杠铃弯举(3x8-10)","蝴蝶机反向飞鸟(3x12-15)"}));
        sched.put("周三(腿)", buildDay("股四/腘绳/臀", new String[]{
            "杠铃深蹲(4x6-8)","罗马尼亚硬拉(4x8-10)","保加利亚分腿蹲(3x10/侧)",
            "腿屈伸(3x12-15)","腿弯举(3x12-15)","悬垂举腿(3x10-12)"}));
        sched.put("周四(推)", buildDay("胸/肩/三头", new String[]{
            "哑铃平板卧推(4x8-10)","上斜哑铃飞鸟(3x12-15)","杠铃坐姿推举(4x8-10)",
            "哑铃侧平举(4x12-15)","上斜哑铃弯举→三头(超集3x12)","龙门架夹胸(3x12-15)"}));
        sched.put("周五(拉)", buildDay("背/二头/后束", new String[]{
            "杠铃划船(4x6-8)","单臂哑铃划船(4x10/侧)","高位下拉(宽握)(3x10-12)",
            "锤式弯举(3x10-12)","直臂下压(3x12-15)","蝴蝶机反向飞鸟(3x12-15)"}));
        sched.put("周六(腿)", buildDay("股四/腘绳/臀+腹", new String[]{
            "腿举(4x8-10)","罗马尼亚硬拉(4x8-10)","杠铃臀推(3x10-12)",
            "腿屈伸(3x12-15)","腿弯举(3x12-15)","绳索卷腹(3x12-15)"}));
        sched.put("周日","完全休息/主动恢复");
        t.put("schedule",sched);
        return t;
    }

    /** 五分化(Bro Split) */
    private Map<String,Object> buildBroSplitTemplate() {
        Map<String,Object> t = new HashMap<>();
        t.put("type","bro_split");
        t.put("name","五分化(Bro Split)");
        t.put("description","5天循环：胸-背-肩-腿-臂，每个肌群高训练量");
        t.put("route","bro");
        Map<String,Object> sched = new LinkedHashMap<>();
        sched.put("周一(胸)", buildDay("胸大肌整体", new String[]{
            "杠铃平板卧推(4x6-8)","上斜杠铃卧推(4x8-10)","哑铃平板卧推(3x10-12)",
            "双杠臂屈伸(3x8-10)","龙门架夹胸(4x12-15)","上斜哑铃飞鸟(3x12-15)"}));
        sched.put("周二(背)", buildDay("背阔肌/斜方肌", new String[]{
            "杠铃划船(4x6-8)","引体向上(4x6-8)","T杠划船(3x8-10)",
            "高位下拉(3x10-12)","坐姿窄距划船(3x10-12)","直臂下压(3x12-15)"}));
        sched.put("周三(肩)", buildDay("三角肌/斜方肌", new String[]{
            "杠铃坐姿推举(4x6-8)","哑铃侧平举(4x12-15)","蝴蝶机反向飞鸟(4x12-15)",
            "杠铃直立划船(3x8-10)","哑铃前平举(3x12-15)","杠铃耸肩(3x10-12)"}));
        sched.put("周四(腿)", buildDay("股四/腘绳/臀/小腿", new String[]{
            "杠铃深蹲(4x6-8)","腿举(4x8-10)","罗马尼亚硬拉(4x8-10)",
            "保加利亚分腿蹲(3x10/侧)","腿屈伸(3x12-15)","腿弯举(3x12-15)"}));
        sched.put("周五(臂)", buildDay("肱二/肱三/前臂", new String[]{
            "杠铃弯举(4x8-10)","窄距卧推(4x8-10)","上斜哑铃弯举(3x10-12)",
            "龙门架三头下压(3x12-15)","锤式弯举(3x10-12)","单臂哑铃颈后臂屈伸(3x12)"}));
        sched.put("周六","主动恢复/有氧");
        sched.put("周日","完全休息");
        t.put("schedule",sched);
        return t;
    }

    /** 上下肢分化 */
    private Map<String,Object> buildUpperLowerTemplate() {
        Map<String,Object> t = new HashMap<>();
        t.put("type","upper_lower");
        t.put("name","上下肢分化(UL/UL)");
        t.put("description","4天循环：上肢-下肢-上肢-下肢-休息");
        t.put("route","ul");
        Map<String,Object> sched = new LinkedHashMap<>();
        sched.put("周一(上肢1-大重量)", buildDay("胸/背/肩(大重量)", new String[]{
            "杠铃平板卧推(4x5-6)","杠铃划船(4x5-6)","杠铃坐姿推举(4x6-8)",
            "引体向上(3x5-6)","哑铃侧平举(3x12-15)","杠铃弯举(3x8-10)"}));
        sched.put("周二(下肢1-大重量)", buildDay("股四/腘绳(大重量)", new String[]{
            "杠铃深蹲(4x4-6)","罗马尼亚硬拉(4x5-6)","腿举(3x6-8)",
            "保加利亚分腿蹲(3x8/侧)","腿弯举(3x10-12)","悬垂举腿(3x10)"}));
        sched.put("周三","休息");
        sched.put("周四(上肢2-容量日)", buildDay("胸/背/臂(中高次数)", new String[]{
            "哑铃平板卧推(4x10-12)","高位下拉(4x10-12)","哑铃坐姿推举(4x10-12)",
            "单臂哑铃划船(3x12/侧)","蝴蝶机反向飞鸟(3x12-15)","龙门架三头下压(3x15)"}));
        sched.put("周五(下肢2-容量日)", buildDay("股四/腘绳/臀(中高次数)", new String[]{
            "腿举(4x10-12)","罗马尼亚硬拉(4x10-12)","杠铃臀推(3x12-15)",
            "腿屈伸(3x15-20)","腿弯举(3x15-20)","绳索卷腹(3x15)"}));
        sched.put("周六","主动恢复");
        sched.put("周日","完全休息");
        t.put("schedule",sched);
        return t;
    }

    private Map<String,Object> buildDay(String focus, String[] exercises) {
        Map<String,Object> day = new HashMap<>();
        day.put("focus",focus);
        day.put("exercises", Arrays.asList(exercises));
        day.put("warmUp","5-10分钟动态热身+目标动作轻重量热身组");
        day.put("coolDown","5-10分钟静态拉伸目标肌群");
        return day;
    }
}
