-- =====================================================
-- AI健身系统 V4 - 五大核心创新功能升级
-- 自适应训练 | 伤病适配 | 饮食联动 | 风险预警 | 可视化激励
-- =====================================================

DELIMITER $$

CREATE PROCEDURE init_fitness_v4()
BEGIN

    -- ========================
    -- 1. 训练反馈表（酸痛/完成度）
    -- ========================
    DROP TABLE IF EXISTS `fitness_training_feedback`;
    CREATE TABLE `fitness_training_feedback` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `training_date` date NOT NULL COMMENT '训练日期',
      `body_part` varchar(30) DEFAULT NULL COMMENT '训练肌群',
      `completion_rate` int DEFAULT NULL COMMENT '完成度1-100%',
      `soreness_level` int DEFAULT NULL COMMENT '肌肉酸痛程度1-10',
      `fatigue_level` int DEFAULT NULL COMMENT '整体疲劳度1-10',
      `pain_areas` varchar(300) DEFAULT NULL COMMENT '异常疼痛部位',
      `mood` varchar(20) DEFAULT NULL COMMENT '训练心情(great/good/normal/tired/poor)',
      `adjustment_suggestion` varchar(500) DEFAULT NULL COMMENT 'AI调整建议',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_date` (`user_id`,`training_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练反馈表（自适应训练数据源）';

    -- ========================
    -- 2. 用户伤病档案表
    -- ========================
    DROP TABLE IF EXISTS `fitness_injury_profile`;
    CREATE TABLE `fitness_injury_profile` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `injury_type` varchar(50) DEFAULT NULL COMMENT '伤病类型(knee/shoulder/back/neck/wrist/ankle/other)',
      `injury_name` varchar(200) DEFAULT NULL COMMENT '具体伤病名称',
      `severity` varchar(20) DEFAULT NULL COMMENT '严重程度(mild/moderate/severe)',
      `injured_body_part` varchar(100) DEFAULT NULL COMMENT '受伤部位',
      `restricted_movements` text COMMENT '禁止或限制的动作(JSON数组)',
      `recommended_exercises` text COMMENT '推荐替代动作(JSON数组)',
      `doctor_advice` varchar(500) DEFAULT NULL COMMENT '医嘱建议',
      `posture_issue` varchar(200) DEFAULT NULL COMMENT '不良体态(forward_head/rounded_shoulders/pelvic_tilt/scoliosis等)',
      `correction_exercises` text COMMENT '矫正训练方案(JSON)',
      `is_active` char(1) DEFAULT '1' COMMENT '是否当前有效',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户伤病体态档案';

    -- ========================
    -- 3. 动作风险规则库
    -- ========================
    DROP TABLE IF EXISTS `fitness_injury_rule`;
    CREATE TABLE `fitness_injury_rule` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `injury_type` varchar(50) NOT NULL COMMENT '伤病/体态类型',
      `dangerous_exercise` varchar(200) NOT NULL COMMENT '危险动作名称',
      `risk_level` varchar(20) DEFAULT 'high' COMMENT '风险等级(high/medium/low)',
      `risk_reason` varchar(500) DEFAULT NULL COMMENT '风险原因说明',
      `alternative_exercise` varchar(200) DEFAULT NULL COMMENT '推荐替代动作',
      `modification_tip` varchar(500) DEFAULT NULL COMMENT '动作修改建议',
      `is_active` char(1) DEFAULT '1',
      PRIMARY KEY (`id`),
      KEY `idx_injury` (`injury_type`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动作风险规则库';

    -- ========================
    -- 4. 运动饮食联动表
    -- ========================
    DROP TABLE IF EXISTS `fitness_diet_intake`;
    CREATE TABLE `fitness_diet_intake` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `record_date` date NOT NULL COMMENT '日期',
      `meal_type` varchar(20) DEFAULT NULL COMMENT '餐次',
      `food_name` varchar(200) DEFAULT NULL COMMENT '食物名称',
      `portion_g` decimal(10,2) DEFAULT NULL COMMENT '份量(g)',
      `calories` decimal(10,2) DEFAULT NULL COMMENT '热量(kcal)',
      `protein` decimal(10,2) DEFAULT NULL COMMENT '蛋白质(g)',
      `carbs` decimal(10,2) DEFAULT NULL COMMENT '碳水(g)',
      `fat` decimal(10,2) DEFAULT NULL COMMENT '脂肪(g)',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_date` (`user_id`,`record_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日饮食摄入表';

    -- ========================
    -- 5. 训练风险预警记录表
    -- ========================
    DROP TABLE IF EXISTS `fitness_risk_alert`;
    CREATE TABLE `fitness_risk_alert` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `alert_type` varchar(30) DEFAULT NULL COMMENT '预警类型(overtrain_volume/overtrain_intensity/imbalance/recovery_deficit)',
      `alert_title` varchar(200) DEFAULT NULL COMMENT '预警标题',
      `alert_content` text COMMENT '预警详情',
      `severity` varchar(20) DEFAULT NULL COMMENT '严重程度(info/warning/danger)',
      `is_read` char(1) DEFAULT '0' COMMENT '是否已读',
      `is_dismissed` char(1) DEFAULT '0' COMMENT '是否已关闭',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_read` (`user_id`,`is_read`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练风险预警表';

    -- ========================
    -- 6. 积分系统表
    -- ========================
    DROP TABLE IF EXISTS `fitness_points`;
    CREATE TABLE `fitness_points` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `event_type` varchar(50) DEFAULT NULL COMMENT '事件类型(checkin/training/achievement/streak_bonus/report)',
      `points` int DEFAULT 0 COMMENT '积分变动(+/-)',
      `description` varchar(200) DEFAULT NULL COMMENT '描述',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_time` (`user_id`,`create_time`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分记录表';

    -- ========================
    -- 7. 插入风险规则库数据
    -- ========================
    INSERT IGNORE INTO `fitness_injury_rule` (`injury_type`,`dangerous_exercise`,`risk_level`,`risk_reason`,`alternative_exercise`,`modification_tip`) VALUES
    ('knee','杠铃深蹲','high','膝关节在深蹲时承受巨大压力，半月板损伤加重风险','腿举（器械）','缩短动作幅度，下蹲至大腿平行地面即止'),
    ('knee','腿屈伸','high','孤立伸膝时膝关节产生前剪切力','靠墙静蹲','减小动作幅度，降重增加次数'),
    ('shoulder','杠铃坐姿推举','high','肩峰下撞击风险，肩袖损伤加重','哑铃侧平举（轻重量）','将杠铃改为哑铃，手臂略微前移减轻冲击'),
    ('shoulder','双杠臂屈伸','high','肩关节前脱臼风险','窄距卧推','放弃此动作，改用器械替代'),
    ('back','杠铃划船','high','腰椎间盘突出压迫风险','坐姿窄距划船','保持脊柱中立位，屈膝支撑减轻腰椎负荷'),
    ('back','罗马尼亚硬拉','high','腰椎剪切力大','屈腿硬拉（轻重量）','大幅降重，使用腰带，控制动作幅度'),
    ('neck','杠铃深蹲','medium','杠铃放置位置不当压迫颈椎','史密斯机深蹲','改用前蹲或器械，杠铃放置于斜方肌中部'),
    ('wrist','杠铃弯举','medium','腕关节过度伸展','锤式弯举','使用EZ杠或哑铃，减小腕部角度偏移'),
    ('forward_head','杠铃坐姿推举','medium','头前伸体态加重上颈椎压力','哑铃前平举+YTWL矫正','降低重量，重点做矫正训练'),
    ('rounded_shoulders','杠铃平板卧推','medium','圆肩体态下前胸紧张后背上部拉长','上斜哑铃飞鸟+面拉','多用划船面拉等后束训练，少做过大重量的推');

    -- ========================
    -- 8. 扩展字典数据
    -- ========================
    INSERT IGNORE INTO `sys_dict_type` (`dict_name`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    ('伤病类型','fitness_injury_type','0','admin',sysdate()),
    ('不良体态','fitness_posture_type','0','admin',sysdate()),
    ('肌肉酸痛','fitness_soreness','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'膝关节损伤','knee','fitness_injury_type','0','admin',sysdate()),
    (2,'肩关节/肩袖损伤','shoulder','fitness_injury_type','0','admin',sysdate()),
    (3,'腰椎/腰肌损伤','back','fitness_injury_type','0','admin',sysdate()),
    (4,'颈椎/颈部损伤','neck','fitness_injury_type','0','admin',sysdate()),
    (5,'手腕/腕管','wrist','fitness_injury_type','0','admin',sysdate()),
    (6,'踝关节损伤','ankle','fitness_injury_type','0','admin',sysdate()),
    (7,'其他','other','fitness_injury_type','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'头前伸','forward_head','fitness_posture_type','0','admin',sysdate()),
    (2,'圆肩驼背','rounded_shoulders','fitness_posture_type','0','admin',sysdate()),
    (3,'骨盆前倾','pelvic_tilt','fitness_posture_type','0','admin',sysdate()),
    (4,'脊柱侧弯','scoliosis','fitness_posture_type','0','admin',sysdate()),
    (5,'高低肩','uneven_shoulders','fitness_posture_type','0','admin',sysdate()),
    (6,'无不良体态','none','fitness_posture_type','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'完全不酸(1)','1','fitness_soreness','0','admin',sysdate()),
    (2,'轻微(2-3)','2','fitness_soreness','0','admin',sysdate()),
    (3,'中度(4-6)','4','fitness_soreness','0','admin',sysdate()),
    (4,'较酸(7-8)','7','fitness_soreness','0','admin',sysdate()),
    (5,'非常酸痛(9-10)','9','fitness_soreness','0','admin',sysdate());

    -- ========================
    -- 9. 更新原有表字段
    -- ========================
    -- 扩展fitness_data字段（忽略已存在错误）
    SET @sql1 = 'ALTER TABLE `fitness_data` ADD COLUMN `resting_heart_rate` int DEFAULT NULL COMMENT ''静息心率'' AFTER `body_data`';
    SET @sql2 = 'ALTER TABLE `fitness_data` ADD COLUMN `waist_cm` decimal(5,1) DEFAULT NULL COMMENT ''腰围(cm)'' AFTER `resting_heart_rate`';
    -- 安全执行，字段已存在则跳过
    SET @exists1 = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ruoyi' AND TABLE_NAME='fitness_data' AND COLUMN_NAME='resting_heart_rate');
    SET @exists2 = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ruoyi' AND TABLE_NAME='fitness_data' AND COLUMN_NAME='waist_cm');
    SET @exec1 = IF(@exists1=0, @sql1, 'SELECT ''column resting_heart_rate already exists''');
    SET @exec2 = IF(@exists2=0, @sql2, 'SELECT ''column waist_cm already exists''');
    PREPARE stmt1 FROM @exec1; EXECUTE stmt1; DEALLOCATE PREPARE stmt1;
    PREPARE stmt2 FROM @exec2; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

    -- ========================
    -- 10. 菜单扩展
    -- ========================
    SET @fm_id = (SELECT menu_id FROM sys_menu WHERE menu_name='健身管理' AND parent_id=0 AND menu_type='M' LIMIT 1);
    INSERT IGNORE INTO `sys_menu` (`menu_name`,`parent_id`,`order_num`,`path`,`component`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`) VALUES
    ('伤病档案',@fm_id,12,'injury','fitness/injury/index',1,0,'C','0','0','fitness:dashboard:view','warning','admin',sysdate()),
    ('营养联动',@fm_id,13,'nutrition','fitness/nutrition/index',1,0,'C','0','0','fitness:dashboard:view','food','admin',sysdate()),
    ('数据看板',@fm_id,14,'board','fitness/board/index',1,0,'C','0','0','fitness:dashboard:view','dashboard','admin',sysdate());

    INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`)
    SELECT 1, menu_id FROM sys_menu WHERE perms='fitness:dashboard:view' AND menu_id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id=1);

    SELECT 'Fitness V4 initialized!' AS result;
END$$

DELIMITER ;

CALL init_fitness_v4();
DROP PROCEDURE IF EXISTS init_fitness_v4;
