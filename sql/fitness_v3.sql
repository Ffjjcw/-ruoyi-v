-- =====================================================
-- AI健身系统 V3 - 撸铁专项版（力量训练/增肌/器械）
-- =====================================================

DELIMITER $$

CREATE PROCEDURE init_fitness_v3()
BEGIN

    -- ========================
    -- 1. 重建动作教学库（撸铁专用）
    -- ========================
    DROP TABLE IF EXISTS `fitness_exercise`;
    CREATE TABLE `fitness_exercise` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `exercise_name` varchar(200) NOT NULL COMMENT '动作名称',
      `category` varchar(30) DEFAULT NULL COMMENT '目标肌群分组(muscle_group)',
      `sub_category` varchar(50) DEFAULT NULL COMMENT '细分肌群',
      `equipment_type` varchar(30) DEFAULT NULL COMMENT '器械类型(barbell/dumbbell/cable/machine/smith/bodyweight)',
      `compound_isolation` varchar(20) DEFAULT NULL COMMENT '复合/孤立(compound/isolation)',
      `difficulty` varchar(20) DEFAULT NULL COMMENT '难度(beginner/intermediate/advanced)',
      `target_muscle` varchar(200) DEFAULT NULL COMMENT '目标肌群',
      `synergist_muscle` varchar(200) DEFAULT NULL COMMENT '协同肌群',
      `description` text COMMENT '动作描述',
      `setup_guide` text COMMENT '器械/姿势准备指南',
      `execution_steps` text COMMENT '动作执行步骤(JSON)',
      `form_tips` text COMMENT '动作要领/技巧',
      `common_mistakes` text COMMENT '常见错误(JSON)',
      `breath_pattern` varchar(200) DEFAULT NULL COMMENT '呼吸模式',
      `tempo` varchar(50) DEFAULT NULL COMMENT '动作节奏(如4-1-2-0)',
      `rep_range_beg` varchar(30) DEFAULT '12-15' COMMENT '新手建议次数',
      `rep_range_int` varchar(30) DEFAULT '8-12' COMMENT '进阶建议次数',
      `rep_range_adv` varchar(30) DEFAULT '6-8' COMMENT '高阶建议次数',
      `set_range` varchar(30) DEFAULT '3-4' COMMENT '建议组数',
      `rest_between_sets` int DEFAULT 90 COMMENT '组间休息(秒)',
      `rpe_target` varchar(20) DEFAULT '7-9' COMMENT 'RPE目标',
      `image_url` varchar(500) DEFAULT NULL COMMENT '动作示意图',
      `gif_url` varchar(500) DEFAULT NULL COMMENT '动图',
      `video_url` varchar(500) DEFAULT NULL COMMENT '教学视频',
      `etimated_cal_per_min` decimal(8,2) DEFAULT NULL COMMENT '每分钟消耗热量',
      `is_active` char(1) DEFAULT '1',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_cat_equip` (`category`,`equipment_type`),
      KEY `idx_difficulty` (`difficulty`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='撸铁动作教学库';

    -- ========================
    -- 2. 插入撸铁动作数据
    -- ========================

    -- === 胸部 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('杠铃平板卧推','chest','胸大肌整体','barbell','compound','intermediate','胸大肌中束','三角肌前束/肱三头肌','杠铃平板卧推是胸部力量训练的黄金动作，主要刺激胸大肌中束','仰卧平板凳，双脚踩地稳定身体，握距略宽于肩，肩胛骨后缩下沉','8-10','6-8','4-6','3-4',120,'3-1-2-0','下放吸气发力呼气','8-9'),
    ('哑铃平板卧推','chest','胸大肌整体','dumbbell','compound','beginner','胸大肌中束','三角肌前束/肱三头肌','哑铃卧推能提供更大的运动幅度和更自然的力线','仰卧平板凳，哑铃置于胸部两侧','10-12','8-10','6-8','3-4',90,'3-0-2-0','下放吸气推呼气','7-8'),
    ('上斜杠铃卧推','chest','胸大肌上部','barbell','compound','intermediate','胸大肌上束/锁骨部','三角肌前束/肱三头肌','针对上胸部的王牌动作，打造饱满胸型','仰卧斜板凳30-45度，杠铃置于锁骨上方','8-10','6-8','5-6','3-4',120,'3-1-2-0','下放吸气发力呼气','8-9'),
    ('上斜哑铃飞鸟','chest','胸大肌内缘','dumbbell','isolation','intermediate','胸大肌/胸肋部','三角肌前束','拉伸胸肌内缘和外侧，增加胸肌宽度','仰卧斜板30度，哑铃于胸口上方对持','12-15','10-12','8-10','3',60,'3-0-2-0','张开吸气合拢呼气','7-8'),
    ('双杠臂屈伸(胸)','chest','胸大肌下部','bodyweight','compound','advanced','胸大肌下束','肱三头肌/三角肌前束','下胸王牌动作，募集度高','双杠，身体前倾30度，肘略外展','8-10','6-8','4-6','3',90,'3-1-2-0','下落吸气推起呼气','8-9'),
    ('龙门架夹胸','chest','胸大肌内缘','cable','isolation','beginner','胸大肌/胸肋部','三角肌前束','绳索夹胸可全程保持胸部张力','龙门架调至高位或中位，握绳索手柄','12-15','12-15','10-12','3-4',60,'2-0-2-1','收缩时呼气','7-8'),
    ('器械推胸','chest','胸大肌整体','machine','compound','beginner','胸大肌','三角肌前束/肱三头肌','固定轨迹训练，安全系数高，适合新手','调节座椅高度使握把对齐胸中部','10-12','8-10','8-10','3-4',90,'2-0-2-0','推时呼气','7-8');

    -- === 背部 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('杠铃划船','back','背阔肌整体','barbell','compound','intermediate','背阔肌/大圆肌','菱形肌/斜方肌/肱二头肌','背部厚度之王，发开背阔肌整体','髋关节铰链位，背部挺直，握距与肩同宽','8-10','6-8','4-6','4',120,'2-0-2-1','拉时呼气下落吸气','8-9'),
    ('高位下拉(宽握)','back','背阔肌宽度','cable','compound','beginner','背阔肌/大小圆肌','肱二头肌/菱形肌','打造背阔肌宽度的核心动作','宽握横杆，挺胸后仰约15度','10-12','8-10','6-8','3-4',90,'2-1-2-1','下拉呼气回放吸气','7-8'),
    ('单臂哑铃划船','back','背阔肌','dumbbell','compound','intermediate','背阔肌/大圆肌','菱形肌/肱二头肌','单侧训练纠正肌力不平衡','支撑手扶凳，同侧膝置凳上，躯干平行地面','10-12','8-10','6-8','3-4',60,'2-0-2-1','拉时呼气','8-9'),
    ('坐姿窄位划船','back','中背部','cable','compound','beginner','中斜方肌/菱形肌','背阔肌/肱二头肌','发展中背部厚度和背阔肌','坐姿V字柄或窄距柄，腿部微屈支撑','10-12','8-10','8-10','3-4',90,'2-1-2-1','拉时呼气','7-8'),
    ('引体向上','back','背阔肌宽度','bodyweight','compound','advanced','背阔肌/大圆肌','肱二头肌/前臂','自重之王，背阔肌宽度终极训练','宽握正手握杠，肘略前，从完全悬垂开始','6-8','4-6','3-5','3-4',120,'3-0-1-0','拉时呼气下落吸气','9-10'),
    ('直臂下压','back','背阔肌','cable','isolation','beginner','背阔肌','三头长头/大圆肌','孤立刺激背阔肌，收尾动作','龙门架高位，直臂握直杆，微屈','12-15','12-15','10-12','3',60,'2-0-2-0','下压呼气','7-8'),
    ('T杠划船','back','中背部','machine','compound','intermediate','菱形肌/中斜方肌','背阔肌/肱二头肌','发展中背部厚度的强力动作','跨坐T杠，胸部贴靠垫支撑','8-10','6-8','5-6','3-4',120,'2-0-2-1','拉时呼气','8-9');

    -- === 腿部 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('杠铃深蹲','legs','股四头肌整体','barbell','compound','intermediate','股四头肌/臀大肌','腘绳肌/核心/竖脊肌','下肢力量之王，全身肌肉增长的最大驱动力','杠铃置于斜方肌上，挺胸核心收紧，脚与肩同宽','8-10','6-8','4-6','4',180,'3-1-2-0','下蹲吸气起身呼气','8-10'),
    ('罗马尼亚硬拉','legs','腘绳肌','barbell','compound','intermediate','腘绳肌/臀大肌','竖脊肌','发展腘绳肌和臀部的王牌动作','杠铃置于大腿前，肩宽的握距，微屈膝','8-10','6-8','5-6','3-4',120,'3-0-2-0','下落吸气起身呼气','8-9'),
    ('腿举(倒蹬)','legs','股四头肌','machine','compound','beginner','股四头肌','腘绳肌/臀大肌','高负荷刺激腿部整体增长','调节靠背角度，脚放置在踏板上，宽站距','10-12','8-10','6-8','3-4',120,'2-0-2-0','蹬时呼气','8-9'),
    ('保加利亚分腿蹲','legs','股四头肌/臀','dumbbell','compound','intermediate','股四头肌/臀大肌','核心稳定性','单侧下肢训练之王','非支撑脚搭于凳上，手持哑铃，与肩同宽','10-12','8-10','8-10','3',120,'3-1-2-0','下蹲吸气起身呼气','8-9'),
    ('腿屈伸','legs','股四头肌','machine','isolation','beginner','股四头肌','-','孤立刺激股四头肌','调节靠背和脚垫，脚踝置于脚垫后','12-15','12-15','10-12','3-4',60,'2-0-2-1','伸时呼气','7-8'),
    ('腿弯举','legs','腘绳肌','machine','isolation','beginner','腘绳肌','小腿','孤立刺激腘绳肌','俯卧或坐姿，脚踝勾住脚垫','12-15','12-15','10-12','3-4',60,'2-0-2-1','弯时呼气','7-8'),
    ('杠铃臀推','legs','臀大肌','barbell','compound','intermediate','臀大肌','腘绳肌','臀大肌增肌最佳动作','上背靠在凳边缘，杠铃置于髋部，臀向上推','10-12','8-10','6-8','3-4',120,'2-1-2-1','推时呼气','8-9');

    -- === 肩部 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('杠铃坐姿推举','shoulders','三角肌整体','barbell','compound','advanced','三角肌前束/中束','肱三头肌/斜方肌','肩部整体维度的王牌动作','挺胸背直坐于凳，杠铃置于锁骨上方，握距略宽于肩','8-10','6-8','4-6','3-4',120,'2-1-2-0','上推呼气','8-10'),
    ('哑铃坐姿推举','shoulders','三角肌整体','dumbbell','compound','intermediate','三角肌前束/中束','肱三头肌/斜方肌','增加运动幅度，减少肩关节压力','坐直，哑铃置于肩侧掌心向前','10-12','8-10','6-8','3-4',90,'2-0-2-0','上推呼气','8-9'),
    ('哑铃侧平举','shoulders','三角肌中束','dumbbell','isolation','beginner','三角肌中束','斜方肌','肩部宽度的关键动作','站立微前倾，哑铃在大腿两侧，肘微屈','12-15','12-15','10-12','4',60,'2-0-2-1','举起呼气','7-8'),
    ('蝴蝶机反向飞鸟','shoulders','三角肌后束','machine','isolation','beginner','三角肌后束','菱形肌/中斜方肌','发展后束改善体态','面朝靠垫，手臂打开与肩水平','12-15','12-15','10-12','3-4',60,'2-1-2-1','开时呼气','7-8'),
    ('杠铃直立划船','shoulders','三角肌中束/斜方肌','barbell','compound','intermediate','三角肌中束/斜方肌','肱二头肌','增加肩上维度的复合动作','握距与肩同宽，杠铃贴身，肘向上','10-12','8-10','6-8','3',90,'2-0-2-0','提时呼气','7-8');

    -- === 手臂 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('杠铃弯举','arms','肱二头肌','barbell','isolation','beginner','肱二头肌','前臂','肱二头肌围度的基础动作','肩宽握距，手臂伸直，肘关节锁定','10-12','8-10','6-8','3-4',60,'2-0-2-1','弯举呼气','7-8'),
    ('上斜哑铃弯举','arms','肱二头肌长头','dumbbell','isolation','intermediate','肱二头肌长头','前臂','充分拉伸肱二头肌长头','仰卧斜板45度，手臂完全下垂','12-15','10-12','8-10','3',60,'3-0-2-0','弯举呼气','7-8'),
    ('锤式弯举','arms','肱肌/前臂','dumbbell','isolation','beginner','肱肌/肱二头肌/肱桡肌','前臂','增加上臂厚度','中立位握(锤式)握哑铃','12-15','10-12','8-10','3',60,'2-0-2-0','弯举呼气','7-8'),
    ('窄距卧推','arms','肱三头肌','barbell','compound','intermediate','肱三头肌','胸大肌/三角肌前束','三头围度主力动作','与肩同宽或略窄握距','8-10','6-8','5-6','3-4',90,'2-0-2-0','推时呼气','8-9'),
    ('龙门架三头下压','arms','肱三头肌外侧头','cable','isolation','beginner','肱三头肌外侧头','-','三头孤立训练的王牌','龙门架高位，正握绳索，夹肘','12-15','12-15','10-12','3-4',60,'2-0-2-1','下压呼气','7-8'),
    ('单臂哑铃颈后臂屈伸','arms','肱三头肌长头','dumbbell','isolation','intermediate','肱三头肌长头','-','拉伸三头长头达最佳效果','单手举哑铃过头，肘贴耳','12-15','10-12','8-10','3',60,'3-1-2-0','伸时呼气','7-8');

    -- === 核心 ===
    INSERT INTO `fitness_exercise` (`exercise_name`,`category`,`sub_category`,`equipment_type`,`compound_isolation`,`difficulty`,`target_muscle`,`synergist_muscle`,`description`,`setup_guide`,`rep_range_beg`,`rep_range_int`,`rep_range_adv`,`set_range`,`rest_between_sets`,`tempo`,`breath_pattern`,`rpe_target`) VALUES
    ('悬垂举腿','core','腹直肌/腹肌','bodyweight','compound','advanced','腹直肌/腹横肌','髋屈肌','训练腹肌的最佳动作','悬垂于引体向上杆，腿伸直','8-10','6-8','5-6','3',90,'2-0-2-0','举腿呼气','8-9'),
    ('绳索卷腹','core','腹直肌','cable','isolation','beginner','腹直肌','-','用绳索加重获取渐进超负荷','跪姿在龙门架前，握绳索于颈部两侧','12-15','12-15','10-12','3-4',60,'2-0-2-1','收腹呼气','7-8'),
    ('平板支撑','core','核心稳定性','bodyweight','isolation','beginner','核心整体','-','核心稳定性和耐力基础训练','前臂支撑趴地，身体呈板状','30-60s','60-90s','90-120s','3',60,'-','平稳呼吸','6-7');

    -- ========================
    -- 3. 分化训练计划表
    -- ========================
    DROP TABLE IF EXISTS `fitness_split_plan`;
    CREATE TABLE `fitness_split_plan` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `plan_name` varchar(100) NOT NULL COMMENT '计划名称',
      `split_type` varchar(30) NOT NULL COMMENT '分化类型(push_pull_legs/bro_split/upper_lower/full_body/custom)',
      `schedule_json` text COMMENT '周计划安排(JSON)',
      `is_active` char(1) DEFAULT '0' COMMENT '当前使用中',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      `update_time` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_active` (`user_id`,`is_active`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分化训练计划表';

    -- ========================
    -- 4. 训练记录表（跟踪渐进超负荷）
    -- ========================
    DROP TABLE IF EXISTS `fitness_training_record`;
    CREATE TABLE `fitness_training_record` (
      `id` bigint NOT NULL AUTO_INCREMENT,
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `training_date` date NOT NULL COMMENT '训练日期',
      `exercise_name` varchar(200) NOT NULL COMMENT '动作名称',
      `exercise_category` varchar(30) DEFAULT NULL COMMENT '动作分组',
      `set_number` int DEFAULT NULL COMMENT '第几组',
      `weight_kg` decimal(8,2) DEFAULT NULL COMMENT '重量(kg)',
      `reps` int DEFAULT NULL COMMENT '次数',
      `rm_estimated` decimal(8,2) DEFAULT NULL COMMENT '估算1RM',
      `rpe` int DEFAULT NULL COMMENT '训练自觉强度RPE(1-10)',
      `rest_seconds` int DEFAULT NULL COMMENT '组间休息(秒)',
      `notes` varchar(300) DEFAULT NULL COMMENT '备注',
      `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
      PRIMARY KEY (`id`),
      KEY `idx_user_exercise_date` (`user_id`,`exercise_name`,`training_date`),
      KEY `idx_training_date` (`training_date`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练记录表（渐进超负荷追踪）';

    -- ========================
    -- 5. 扩展字典数据
    -- ========================
    INSERT IGNORE INTO `sys_dict_type` (`dict_name`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    ('器械类型','fitness_equipment_type','0','admin',sysdate()),
    ('分化类型','fitness_split_type','0','admin',sysdate()),
    ('训练强度RPE','fitness_rpe','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'自由杠铃','barbell','fitness_equipment_type','0','admin',sysdate()),
    (2,'哑铃','dumbbell','fitness_equipment_type','0','admin',sysdate()),
    (3,'龙门架/绳索','cable','fitness_equipment_type','0','admin',sysdate()),
    (4,'固定器械','machine','fitness_equipment_type','0','admin',sysdate()),
    (5,'史密斯机','smith','fitness_equipment_type','0','admin',sysdate()),
    (6,'自重','bodyweight','fitness_equipment_type','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'推拉腿分化(PPL)','push_pull_legs','fitness_split_type','0','admin',sysdate()),
    (2,'五分化(胸背腿肩臂)','bro_split','fitness_split_type','0','admin',sysdate()),
    (3,'上下肢分化','upper_lower','fitness_split_type','0','admin',sysdate()),
    (4,'全身训练','full_body','fitness_split_type','0','admin',sysdate()),
    (5,'自定义','custom','fitness_split_type','0','admin',sysdate());

    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`,`dict_label`,`dict_value`,`dict_type`,`status`,`create_by`,`create_time`) VALUES
    (1,'RPE 6 - 轻松','6','fitness_rpe','0','admin',sysdate()),
    (2,'RPE 7 - 中等','7','fitness_rpe','0','admin',sysdate()),
    (3,'RPE 8 - 挑战','8','fitness_rpe','0','admin',sysdate()),
    (4,'RPE 9 - 困难','9','fitness_rpe','0','admin',sysdate()),
    (5,'RPE 10 - 极限','10','fitness_rpe','0','admin',sysdate());

    -- ========================
    -- 6. 菜单权限
    -- ========================
    SET @fm_id = (SELECT menu_id FROM sys_menu WHERE menu_name='健身管理' AND parent_id=0 AND menu_type='M' LIMIT 1);

    INSERT IGNORE INTO `sys_menu` (`menu_name`,`parent_id`,`order_num`,`path`,`component`,`is_frame`,`is_cache`,`menu_type`,`visible`,`status`,`perms`,`icon`,`create_by`,`create_time`) VALUES
    ('分化计划',@fm_id,10,'split','fitness/split/index',1,0,'C','0','0','fitness:split:list','list','admin',sysdate()),
    ('训练记录',@fm_id,11,'record','fitness/record/index',1,0,'C','0','0','fitness:record:list','chart','admin',sysdate());

    INSERT IGNORE INTO `sys_role_menu` (`role_id`,`menu_id`)
    SELECT 1, menu_id FROM sys_menu WHERE perms IN ('fitness:split:list','fitness:record:list');

    SELECT 'Fitness V3 initialized!' AS result;
END$$

DELIMITER ;

CALL init_fitness_v3();
DROP PROCEDURE IF EXISTS init_fitness_v3;
