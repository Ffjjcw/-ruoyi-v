-- =====================================================
-- AI健身系统 - 数据库脚本 (修复版)
-- 用存储过程实现，避免MySQL子查询限制
-- =====================================================

DELIMITER $$

CREATE PROCEDURE IF NOT EXISTS init_fitness_system()
BEGIN
    DECLARE v_fitness_menu_id BIGINT;
    DECLARE v_fitness_data_id BIGINT;
    DECLARE v_ai_report_id BIGINT;
    DECLARE v_ai_rec_id BIGINT;
    DECLARE v_student_mgr_id BIGINT;

    -- 表创建（跳过已存在的）
    DROP TABLE IF EXISTS `fitness_data`;
    CREATE TABLE `fitness_data` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `height` decimal(5,2) DEFAULT NULL COMMENT '身高(cm)',
      `weight` decimal(5,2) DEFAULT NULL COMMENT '体重(kg)',
      `bmi` decimal(5,2) DEFAULT NULL COMMENT 'BMI指数',
      `exercise_frequency` varchar(20) DEFAULT NULL COMMENT '运动频次',
      `exercise_type` varchar(200) DEFAULT NULL COMMENT '运动类型',
      `fitness_stage` varchar(20) DEFAULT NULL COMMENT '健身阶段',
      `fitness_goal` varchar(200) DEFAULT NULL COMMENT '健身目标',
      `body_data` text COMMENT '补充数据(JSON)',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
      `update_time` datetime DEFAULT NULL COMMENT '更新时间',
      `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`),
      KEY `idx_fitness_stage` (`fitness_stage`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='健身数据表';

    DROP TABLE IF EXISTS `ai_report`;
    CREATE TABLE `ai_report` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `fitness_data_id` bigint DEFAULT NULL COMMENT '关联健身数据ID',
      `report_title` varchar(200) DEFAULT NULL COMMENT '报告标题',
      `report_content` text COMMENT '报告内容(JSON)',
      `body_analysis` text COMMENT '身体状态分析',
      `exercise_evaluation` text COMMENT '运动习惯评价',
      `weaknesses` text COMMENT '体能薄弱项',
      `suggestions` text COMMENT '综合建议',
      `coach_review` varchar(500) DEFAULT NULL COMMENT '教练审核意见',
      `review_status` char(1) DEFAULT '0' COMMENT '审核状态(0未审核 1已通过 2需修改)',
      `review_by` varchar(64) DEFAULT NULL COMMENT '审核人',
      `review_time` datetime DEFAULT NULL COMMENT '审核时间',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
      `update_time` datetime DEFAULT NULL COMMENT '更新时间',
      `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`),
      KEY `idx_fitness_data_id` (`fitness_data_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI分析报告表';

    DROP TABLE IF EXISTS `ai_recommendation`;
    CREATE TABLE `ai_recommendation` (
      `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
      `user_id` bigint NOT NULL COMMENT '用户ID',
      `report_id` bigint DEFAULT NULL COMMENT '关联报告ID',
      `exercise_plan` text COMMENT '运动计划(JSON)',
      `diet_plan` text COMMENT '饮食方案(JSON)',
      `coach_review` varchar(500) DEFAULT NULL COMMENT '教练审核意见',
      `review_status` char(1) DEFAULT '0' COMMENT '审核状态',
      `review_by` varchar(64) DEFAULT NULL COMMENT '审核人',
      `review_time` datetime DEFAULT NULL COMMENT '审核时间',
      `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
      `create_time` datetime DEFAULT NULL COMMENT '创建时间',
      `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
      `update_time` datetime DEFAULT NULL COMMENT '更新时间',
      `del_flag` char(1) DEFAULT '0' COMMENT '删除标志',
      PRIMARY KEY (`id`),
      KEY `idx_user_id` (`user_id`),
      KEY `idx_report_id` (`report_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI推荐方案表';

    -- 字典数据（已存在则跳过）
    INSERT IGNORE INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`) VALUES ('运动频次', 'fitness_exercise_frequency', '0', 'admin', sysdate(), '健身运动频次');
    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES
    (1, '偶尔运动（<1次/周）', 'rarely', 'fitness_exercise_frequency', '0', 'admin', sysdate()),
    (2, '轻度运动（1-2次/周）', 'light', 'fitness_exercise_frequency', '0', 'admin', sysdate()),
    (3, '适度运动（3-4次/周）', 'moderate', 'fitness_exercise_frequency', '0', 'admin', sysdate()),
    (4, '积极运动（5-6次/周）', 'active', 'fitness_exercise_frequency', '0', 'admin', sysdate()),
    (5, '每日运动（7次/周）', 'daily', 'fitness_exercise_frequency', '0', 'admin', sysdate());

    INSERT IGNORE INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`) VALUES ('健身阶段', 'fitness_stage', '0', 'admin', sysdate(), '健身训练阶段');
    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES
    (1, '新手入门', 'beginner', 'fitness_stage', '0', 'admin', sysdate()),
    (2, '进阶训练', 'intermediate', 'fitness_stage', '0', 'admin', sysdate()),
    (3, '高阶训练', 'advanced', 'fitness_stage', '0', 'admin', sysdate());

    INSERT IGNORE INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`) VALUES ('健身用户角色', 'fitness_user_role', '0', 'admin', sysdate(), '健身系统用户角色');
    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES
    (1, '学员', 'student', 'fitness_user_role', '0', 'admin', sysdate()),
    (2, '教练（资深健身人士）', 'coach', 'fitness_user_role', '0', 'admin', sysdate());

    INSERT IGNORE INTO `sys_dict_type` (`dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`) VALUES ('审核状态', 'fitness_review_status', '0', 'admin', sysdate(), '教练审核状态');
    INSERT IGNORE INTO `sys_dict_data` (`dict_sort`, `dict_label`, `dict_value`, `dict_type`, `status`, `create_by`, `create_time`) VALUES
    (1, '未审核', '0', 'fitness_review_status', '0', 'admin', sysdate()),
    (2, '已通过', '1', 'fitness_review_status', '0', 'admin', sysdate()),
    (3, '需修改', '2', 'fitness_review_status', '0', 'admin', sysdate());

    -- 菜单（已存在则跳过）
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('健身管理', 0, 5, 'fitness', NULL, 1, 0, 'M', '0', '0', '', 'guide', 'admin', sysdate());

    SELECT menu_id INTO v_fitness_menu_id FROM sys_menu WHERE menu_name='健身管理' AND parent_id=0 AND menu_type='M' LIMIT 1;

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('健身仪表盘', v_fitness_menu_id, 1, 'dashboard', 'fitness/dashboard', 1, 0, 'C', '0', '0', 'fitness:dashboard:view', 'dashboard', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('健身数据', v_fitness_menu_id, 2, 'data', 'fitness/data/index', 1, 0, 'C', '0', '0', 'fitness:data:list', 'form', 'admin', sysdate());

    SELECT menu_id INTO v_fitness_data_id FROM sys_menu WHERE menu_name='健身数据' AND perms='fitness:data:list' LIMIT 1;

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('健身数据新增', v_fitness_data_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'fitness:data:add', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('健身数据修改', v_fitness_data_id, 2, '', NULL, 1, 0, 'F', '0', '0', 'fitness:data:edit', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('健身数据删除', v_fitness_data_id, 3, '', NULL, 1, 0, 'F', '0', '0', 'fitness:data:remove', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('健身数据查询', v_fitness_data_id, 4, '', NULL, 1, 0, 'F', '0', '0', 'fitness:data:query', 'admin', sysdate());

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('AI分析报告', v_fitness_menu_id, 3, 'report', 'fitness/report/index', 1, 0, 'C', '0', '0', 'fitness:report:list', 'documentation', 'admin', sysdate());

    SELECT menu_id INTO v_ai_report_id FROM sys_menu WHERE menu_name='AI分析报告' AND perms='fitness:report:list' LIMIT 1;

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI报告生成', v_ai_report_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'fitness:report:analyze', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI报告查询', v_ai_report_id, 2, '', NULL, 1, 0, 'F', '0', '0', 'fitness:report:query', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI报告审核', v_ai_report_id, 3, '', NULL, 1, 0, 'F', '0', '0', 'fitness:report:review', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI报告删除', v_ai_report_id, 4, '', NULL, 1, 0, 'F', '0', '0', 'fitness:report:remove', 'admin', sysdate());

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('AI推荐方案', v_fitness_menu_id, 4, 'recommendation', 'fitness/recommendation/index', 1, 0, 'C', '0', '0', 'fitness:recommendation:list', 'star', 'admin', sysdate());

    SELECT menu_id INTO v_ai_rec_id FROM sys_menu WHERE menu_name='AI推荐方案' AND perms='fitness:recommendation:list' LIMIT 1;

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI推荐生成', v_ai_rec_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'fitness:recommendation:generate', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI推荐查询', v_ai_rec_id, 2, '', NULL, 1, 0, 'F', '0', '0', 'fitness:recommendation:query', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI推荐修改', v_ai_rec_id, 3, '', NULL, 1, 0, 'F', '0', '0', 'fitness:recommendation:edit', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI推荐审核', v_ai_rec_id, 4, '', NULL, 1, 0, 'F', '0', '0', 'fitness:recommendation:review', 'admin', sysdate());
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('AI推荐删除', v_ai_rec_id, 5, '', NULL, 1, 0, 'F', '0', '0', 'fitness:recommendation:remove', 'admin', sysdate());

    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES 
    ('学员管理', v_fitness_menu_id, 5, 'student', 'fitness/student/index', 1, 0, 'C', '0', '0', 'fitness:student:list', 'people', 'admin', sysdate());

    SELECT menu_id INTO v_student_mgr_id FROM sys_menu WHERE menu_name='学员管理' AND perms='fitness:student:list' LIMIT 1;
    INSERT IGNORE INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `create_by`, `create_time`) VALUES 
    ('学员数据查看', v_student_mgr_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'fitness:student:query', 'admin', sysdate());

    -- 角色权限分配
    INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
    SELECT 1, menu_id FROM sys_menu WHERE perms LIKE 'fitness:%'
    AND menu_id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id = 1);

    INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
    SELECT 1, menu_id FROM sys_menu WHERE perms = ''
    AND menu_name = '健身管理'
    AND menu_id NOT IN (SELECT menu_id FROM sys_role_menu WHERE role_id = 1);

    -- 扩展sys_user表（如果字段不存在则添加）
    IF NOT EXISTS (SELECT * FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ruoyi' AND TABLE_NAME='sys_user' AND COLUMN_NAME='fitness_role') THEN
        ALTER TABLE `sys_user` ADD COLUMN `fitness_role` varchar(20) DEFAULT NULL COMMENT '健身角色（student/coach）' AFTER `login_date`;
    END IF;

    SELECT 'Fitness system initialized successfully!' AS result;
END$$

DELIMITER ;

-- 执行存储过程
CALL init_fitness_system();

-- 清理存储过程
DROP PROCEDURE IF EXISTS init_fitness_system;
