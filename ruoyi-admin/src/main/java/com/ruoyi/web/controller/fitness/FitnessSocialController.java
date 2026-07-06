package com.ruoyi.web.controller.fitness;

import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;

/**
 * 健身社交模块 - 好友PK + 一键分享
 */
@RestController
@RequestMapping("/fitness/social")
public class FitnessSocialController extends BaseController
{
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AIService ai;

    /** 搜索用户（加好友用） */
    @GetMapping("/search")
    public AjaxResult search(@RequestParam String keyword) {
        Long uid = SecurityUtils.getUserId();
        return success(jdbc.queryForList(
            "SELECT user_id,nick_name,user_name,phonenumber,fitness_role FROM sys_user WHERE del_flag='0' AND user_id!=? AND (nick_name LIKE ? OR user_name LIKE ?) LIMIT 20",
            uid, "%"+keyword+"%", "%"+keyword+"%"));
    }

    /** 好友列表 */
    @GetMapping("/friends")
    public AjaxResult friends() {
        Long uid = SecurityUtils.getUserId();
        return success(jdbc.queryForList(
            "SELECT f.*,u.nick_name,u.user_name,u.fitness_role,u.phonenumber FROM fitness_friend f JOIN sys_user u ON f.friend_user_id=u.user_id WHERE f.user_id=? AND f.status='1'", uid));
    }

    /** 添加好友 */
    @PostMapping("/friends")
    public AjaxResult addFriend(@RequestBody Map<String,Object> body) {
        Long uid = SecurityUtils.getUserId();
        Long fid = Long.valueOf(body.get("friendUserId").toString());
        jdbc.update("INSERT IGNORE INTO fitness_friend(user_id,friend_user_id,status,create_time) VALUES(?,?,'1',sysdate())", uid, fid);
        jdbc.update("INSERT IGNORE INTO fitness_friend(user_id,friend_user_id,status,create_time) VALUES(?,?,'1',sysdate())", fid, uid);
        return success("已添加好友");
    }

    /** 好友PK数据 */
    @GetMapping("/pk")
    public AjaxResult pk(@RequestParam Long friendId) {
        Long me = SecurityUtils.getUserId();
        Map<String,Object> result = new HashMap<>();
        result.put("me", getUserStats(me));
        result.put("friend", getUserStats(friendId));
        result.put("aiCompare", generateAiCompare(me, friendId));
        return success(result);
    }

    private Map<String,Object> getUserStats(Long uid) {
        Map<String,Object> s = new HashMap<>();
        s.put("userId", uid);
        try {
            var u = jdbc.queryForMap("SELECT nick_name,fitness_role FROM sys_user WHERE user_id=?", uid);
            s.put("nickName", u.get("nick_name"));
            s.put("role", u.get("fitness_role"));
        } catch(Exception e) {}

        s.put("totalTrainDays", jdbc.queryForObject("SELECT COUNT(DISTINCT training_date) FROM fitness_training_record WHERE user_id=?", Integer.class, uid));
        s.put("totalVolume", jdbc.queryForObject("SELECT COALESCE(SUM(weight_kg*reps),0) FROM fitness_training_record WHERE user_id=?", Double.class, uid));
        s.put("totalPoints", jdbc.queryForObject("SELECT COALESCE(SUM(points),0) FROM fitness_points WHERE user_id=?", Integer.class, uid));
        s.put("streakDays", calcStreak(uid));
        s.put("recentVolume", jdbc.queryForObject("SELECT COALESCE(SUM(weight_kg*reps),0) FROM fitness_training_record WHERE user_id=? AND training_date>=DATE_SUB(CURDATE(),INTERVAL 7 DAY)", Double.class, uid));
        // 体重变化
        try {
            var w = jdbc.queryForList("SELECT weight FROM fitness_data WHERE user_id=? ORDER BY create_time DESC LIMIT 1", uid);
            if(!w.isEmpty()) s.put("latestWeight", w.get(0).get("weight"));
        } catch(Exception e) {}
        return s;
    }

    private int calcStreak(Long uid) {
        try {
            var dates = jdbc.queryForList("SELECT DISTINCT training_date FROM fitness_training_record WHERE user_id=? ORDER BY training_date DESC LIMIT 30", uid);
            if(dates.isEmpty()) return 0;
            int streak = 1;
            LocalDate prev = ((java.sql.Date)dates.get(0).get("training_date")).toLocalDate();
            for(int i=1;i<dates.size();i++) {
                LocalDate cur = ((java.sql.Date)dates.get(i).get("training_date")).toLocalDate();
                if(prev.minusDays(1).equals(cur)) { streak++; prev = cur; }
                else break;
            }
            return streak;
        } catch(Exception e) { return 0; }
    }

    private String generateAiCompare(Long me, Long friend) {
        try {
            var ms = getUserStats(me); var fs = getUserStats(friend);
            String prompt = String.format("对比两位健身用户数据，生成一段有趣的PK总结(80-120字)：\n我:训练%d天/总量%.0fkg/连签%d天\n好友:训练%d天/总量%.0fkg/连签%d天\n风格：幽默鼓励，突出各自的优点",
                ms.get("totalTrainDays"), ms.get("totalVolume"), ms.get("streakDays"), fs.get("totalTrainDays"), fs.get("totalVolume"), fs.get("streakDays"));
            List<Map<String,Object>> msgs = new ArrayList<>();
            Map<String,Object> m = new HashMap<>(); m.put("role","user"); m.put("content",prompt); msgs.add(m);
            return ai.fitnessChat(msgs, "你是健身圈幽默评论员，风格轻松有趣。");
        } catch(Exception e) { return "两位健身爱好者正在激烈PK中！💪"; }
    }

    /** 一键分享 */
    @PostMapping("/share")
    public AjaxResult share(@RequestBody Map<String,Object> body) {
        Long uid = SecurityUtils.getUserId();
        String type = (String)body.getOrDefault("shareType","training");
        String content = (String)body.getOrDefault("content","");

        // 生成分享摘要
        var stats = getUserStats(uid);
        String summary = String.format("🏋️ 累计训练%d天 | 🔥 总训练量%.0fkg | ⭐ %d积分 | 📆 连签%d天",
            stats.get("totalTrainDays"), stats.get("totalVolume"), stats.get("totalPoints"), stats.get("streakDays"));
        if(type.equals("training")) content = summary + "\n\n" + content;

        jdbc.update("INSERT INTO fitness_share_record(user_id,share_type,share_content,create_time) VALUES(?,?,?,sysdate())", uid, type, content);
        Map<String,Object> result = new HashMap<>();
        result.put("summary", summary);
        result.put("copyText", content);
        result.put("message", "分享内容已生成，点击复制即可转发给好友！");
        return success(result);
    }
}
