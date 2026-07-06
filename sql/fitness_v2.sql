-- =====================================================
-- AI健身系统 V2.0 - 迭代升级SQL
-- =====================================================

DELIMITER $$

CREATE PROCEDURE IF NOT EXISTS init_fitness_v2()
BEGIN
    -- ----------------------------
    -- 1. 智能穿戴设备数据表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_device_data`;
    CREATE TABLE `fitness_device_data` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `device_type` varchar(50) DEFAULT NULL COMMENT '设备类型(miband/apple_watch/huawei_band/fitbit/garmin)',
      `device_name` varchar(100) DEFAULT NULL COMMENT '设备名称',
      `sync_time` datetime DEFAULT NULL COMMENT '同步时间',
      `data_json` text COMMENT '设备原始数据(JSON)',
      `heart_rate_avg` int DEFAULT NULL COMMENT '平均心率',
      `heart_rate_max` int DEFAULT NULL COMMENT '最大心率',
      `heart_rate_rest` int DEFAULT NULL COMMENT '静息心率',
      `steps` int DEFAULT NULL COMMENT '步数',
      `calories_burned` decimal(10,2) DEFAULT NULL COMMENT '消耗卡路里',
      `distance_km` decimal(10,2) DEFAULT NULL COMMENT '运动距离(km)',
      `sleep_deep_min` int DEFAULT NULL COMMENT '深睡时长(分钟)',
      `sleep_light_min` int DEFAULT NULL COMMENT '浅睡时长(分钟)',
      `sleep_total_min` int DEFAULT NULL COMMENT '总睡眠时长(分钟)',
      `blood_oxygen` decimal(5,2) DEFAULT NULL COMMENT '血氧饱和度(%)',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`),
      KEY `idx_device_type` (`device_type`),
      KEY `idx_sync_time` (`sync_time`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='智能穿戴设备数据表';

    -- ----------------------------
    -- 2. 动作教学素材库表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_exercise`;
    CREATE TABLE `fitness_exercise` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `exercise_name` varchar(200) NOT NULL COMMENT '动作名称',
      `category` varchar(50) DEFAULT NULL COMMENT '分类(chest/back/shoulders/arms/legs/core/cardio/stretch)',
      `difficulty` varchar(20) DEFAULT NULL COMMENT '难度(beginner/intermediate/advanced)',
      `target_muscle` varchar(200) DEFAULT NULL COMMENT '目标肌群',
      `description` text COMMENT '动作描述',
      `steps` text COMMENT '动作步骤(JSON数组)',
      `tips` text COMMENT '动作要领/注意事项',
      `breath_pattern` varchar(200) DEFAULT NULL COMMENT '呼吸模式',
      `rest_seconds` int DEFAULT 60 COMMENT '组间休息(秒)',
      `rep_range` varchar(50) DEFAULT NULL COMMENT '建议次数范围',
      `set_range` varchar(50) DEFAULT NULL COMMENT '建议组数范围',
      `image_url` varchar(500) DEFAULT NULL COMMENT '动作示意图URL',
      `video_url` varchar(500) DEFAULT NULL COMMENT '教学视频URL',
      `gif_url` varchar(500) DEFAULT NULL COMMENT '动图URL',
      `calories_per_min` decimal(10,2) DEFAULT NULL COMMENT '每分钟消耗热量(参考)',
      `equipment` varchar(200) DEFAULT NULL COMMENT '所需器械',
      `is_active` char(1) DEFAULT '1' COMMENT '是否启用',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
      `update_time` datetime DEFAULT NULL COMMENT '更新时间',
      PRIMARY KEY (`id`),
      KEY `idx_category` (`category`),
      KEY `idx_difficulty` (`difficulty`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动作教学素材库';

    -- ----------------------------
    -- 3. 饮食记录表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_diet_record`;
    CREATE TABLE `fitness_diet_record` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `record_date` date DEFAULT NULL COMMENT '记录日期',
      `meal_type` varchar(20) DEFAULT NULL COMMENT '餐次(breakfast/lunch/dinner/snack)',
      `food_name` varchar(200) DEFAULT NULL COMMENT '食物名称',
      `food_category` varchar(50) DEFAULT NULL COMMENT '食物分类',
      `portion` decimal(10,2) DEFAULT NULL COMMENT '份量(g)',
      `calories` decimal(10,2) DEFAULT NULL COMMENT '热量(kcal)',
      `protein` decimal(10,2) DEFAULT NULL COMMENT '蛋白质(g)',
      `carbs` decimal(10,2) DEFAULT NULL COMMENT '碳水(g)',
      `fat` decimal(10,2) DEFAULT NULL COMMENT '脂肪(g)',
      `fiber` decimal(10,2) DEFAULT NULL COMMENT '膳食纤维(g)',
      `notes` varchar(500) DEFAULT NULL COMMENT '备注',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
      PRIMARY KEY (`id`),
      KEY `idx_user_date` (`user_id`, `record_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='饮食记录表';

    -- ----------------------------
    -- 4. 打卡记录表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_checkin`;
    CREATE TABLE `fitness_checkin` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `checkin_date` date NOT NULL COMMENT '打卡日期',
      `exercise_type` varchar(200) DEFAULT NULL COMMENT '运动类型',
      `exercise_duration_min` int DEFAULT NULL COMMENT '运动时长(分钟)',
      `exercise_intensity` varchar(20) DEFAULT NULL COMMENT '运动强度(low/medium/high)',
      `calories_burned` decimal(10,2) DEFAULT NULL COMMENT '消耗热量',
      `feeling` varchar(20) DEFAULT NULL COMMENT '训练感受(great/good/normal/tired)',
      `notes` varchar(500) DEFAULT NULL COMMENT '备注',
      `photo_url` varchar(500) DEFAULT NULL COMMENT '打卡照片',
      `create_time` datetime DEFAULT NULL COMMENT '打卡时间',
      PRIMARY KEY (`id`),
      UNIQUE KEY `uk_user_date` (`user_id`, `checkin_date`),
      KEY `idx_checkin_date` (`checkin_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打卡记录表';

    -- ----------------------------
    -- 5. 成就徽章表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_achievement`;
    CREATE TABLE `fitness_achievement` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `achievement_name` varchar(100) NOT NULL COMMENT '成就名称',
      `achievement_key` varchar(50) NOT NULL COMMENT '成就标识',
      `achievement_icon` varchar(50) DEFAULT NULL COMMENT '成就图标',
      `description` varchar(500) DEFAULT NULL COMMENT '成就描述',
      `category` varchar(30) DEFAULT NULL COMMENT '分类(streak/volume/intensity/variety)',
      `requirement_type` varchar(30) DEFAULT NULL COMMENT '达成条件类型(checkin_days/total_calories/total_minutes/streak_days)',
      `requirement_value` int DEFAULT NULL COMMENT '达成条件值',
      `reward_points` int DEFAULT 10 COMMENT '奖励积分',
      `sort_order` int DEFAULT 0 COMMENT '排序',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      PRIMARY KEY (`id`),
      UNIQUE KEY `uk_achievement_key` (`achievement_key`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成就徽章表';

    -- ----------------------------
    -- 6. 用户成就表
    -- ----------------------------
    DROP TABLE IF EXISTS `fitness_user_achievement`;
    CREATE TABLE `fitness_user_achievement` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `achievement_id` bigint NOT NULL COMMENT '成就ID',
      `unlocked_time` datetime DEFAULT NULL COMMENT '解锁时间',
      `progress` decimal(5,2) DEFAULT 0 COMMENT '当前进度(%)',
      `is_unlocked` char(1) DEFAULT '0' COMMENT '是否已解锁(0未解锁 1已解锁)',
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户成就表';

    -- ----------------------------
    -- 7. 默认成就数据
    -- ----------------------------
    INSERT IGNORE INTO `fitness_achievement` (`achievement_name`,`achievement_key`,`achievement_icon`,`description`,`category`,`requirement_type`,`requirement_value`,`reward_points`,`sort_order`,`create_time`) VALUES
    ('初来乍到','first_checkin','el-icon-star-off','完成第一次打卡','streak','checkin_days',1,10,1,sysdate()),
    ('坚持一周','streak_7','el-icon-medal','连续打卡7天','streak','streak_days',7,50,2,sysdate()),
    ('月度达人','streak_30','el-icon-trophy','累计打卡30天','streak','checkin_days',30,100,3,sysdate()),
    ('百日修行','streak_100','el-icon-trophy-1','累计打卡100天','streak','checkin_days',100,300,4,sysdate()),
    ('千卡燃烧','calories_1000','el-icon-fire','单日消耗1000+千卡','volume','total_calories',1000,30,5,sysdate()),
    ('万卡达人','calories_10000','el-icon-fire','累计消耗10000千卡','volume','total_calories',10000,100,6,sysdate()),
    ('耐力考验','minutes_60','el-icon-timer','单次运动60分钟以上','intensity','total_minutes',60,30,7,sysdate()),
    ('运动达人','minutes_3000','el-icon-stopwatch','累计运动3000分钟','volume','total_minutes',3000,150,8,sysdate()),
    ('全面发展','variety_5','el-icon-aim','尝试过5种不同运动','variety','checkin_days',5,40,9,sysdate());

    -- ----------------------------
    -- 8. 字典数据扩展
    -- ----------------------------
    INSERT IGNORE INTO `sys_dict_type` (`dict_name`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    ('设备类型','fitness_device_type','0','admin',sysdate()),
    ('食物分类','fitness_food_category','0','admin',sysdate()),
    ('动作分类','fitness_exercise_category','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'小米手环','miband','fitness_device_type','0','admin',sysdate()),
    (2,'Apple Watch','apple_watch','fitness_device_type','0','admin',sysdate()),
    (3,'华为手环','huawei_band','fitness_device_type','0', 'admin',sysdate()),
    (4,'Fitbit','fitbit','fitness_device_type','0','admin',sysdate()),
    (5,'Garmin','garmin','fitness_device_type','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'主食','staple','fitness_food_category','0','admin',sysdate()),
    (2,'肉类','meat','fitness_food_category','0','admin',sysdate()),
    (3,'蔬菜','vegetable','fitness_food_category','0','admin',sysdate()),
    (4,'水果','fruit','fitness_food_category','0','admin',sysdate()),
    (5,'乳制品','dairy','fitness_food_category','0','admin',sysdate()),
    (6,'零食','snack','fitness_food_category','0','admin',sysdate()),
    (7,'饮品','beverage','fitness_food_category','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'胸部','chest','fitness_exercise_category','0','admin',sysdate()),
    (2,'背部','back','fitness_exercise_category','0','admin',sysdate()),
    (3,'肩部','shoulders','fitness_exercise_category','0','admin',sysdate()),
    (4,'手臂','arms','fitness_exercise_category','0','admin',sysdate()),
    (5,'腿部','legs','fitness_exercise_category','0','admin',sysdate()),
    (6,'核心','core','fitness_exercise_category','0','admin',sysdate()),
    (7,'有氧','cardio','fitness_exercise_category','0','admin',sysdate()),
    (8,'拉伸','stretch','fitness_exercise_category','0','admin',sysdate());

    -- ----------------------------
    -- 9. 菜单权限扩展（用变量）
    -- ----------------------------
    SET @fitness_menu_id = (SELECT menu_id FROM sys_menu WHERE menu_name='健身管理' AND parent_id=0 AND menu_type='M' LIMIT 1);
 
     INSERT IGNORE INTO `sys_menu` (`menu_name`,`parent_id`,`order_num`,`path`,`component`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`) VALUES
     ('穿戴设备',@fitness_menu_id,6,'device','fitness/device/index',1,0,'C','0','0','fitness:device:list','monitor','admin',sysdate()),
     ('饮食记录',@fitness_menu_id,7,'diet','fitness/diet/index',1,0,'C','0','0','fitness:diet:list','food','admin',sysdate()),
     ('动作库',@fitness_menu_id,8,'exercise','fitness/exercise/index',1,0,'C','0','0','fitness:exercise:list','skill','admin',sysdate()),
     ('打卡成就',@fitness_menu_id,9,'checkin','fitness/checkin/index',1,0,'C','0','0','fitness:checkin:list','medal','admin',sysdate());

     INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`)
     SELECT 1, menu_id FROM sys_menu WHERE perms IN ('fitness:device:list','fitness:diet:list','fitness:exercise:list','fitness:checkin:list');

    SELECT 'Fitness V2 initialized!' AS result;
END$$

DELIMITER ;

CALL init_fitness_v2();
DROP PROCEDURE IF EXISTS init_fitness_v2;
