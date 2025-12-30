-- 创建数据库
CREATE DATABASE IF NOT EXISTS campus_activity DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE campus_activity;

-- 用户表
CREATE TABLE t_user (
                        id BIGINT PRIMARY KEY COMMENT '用户ID',
                        school_id INT NOT NULL COMMENT '学院ID',
                        student_no VARCHAR(20) NOT NULL COMMENT '学号',
                        name VARCHAR(50) NOT NULL COMMENT '姓名',
                        phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
                        email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
                        password VARCHAR(100) NOT NULL COMMENT '密码',
                        avatar VARCHAR(200) DEFAULT NULL COMMENT '头像',
                        status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
                        last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
                        last_login_ip VARCHAR(50) DEFAULT NULL COMMENT '最后登录IP',
                        login_count INT DEFAULT 0 COMMENT '登录次数',
                        create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                        update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        UNIQUE KEY uk_student_no (student_no),
                        KEY idx_school_id (school_id),
                        KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 活动表（分表）
CREATE TABLE t_activity_000 (
                                id BIGINT PRIMARY KEY COMMENT '活动ID',
                                school_id INT NOT NULL COMMENT '学院ID',
                                title VARCHAR(200) NOT NULL COMMENT '活动标题',
                                description TEXT COMMENT '活动描述',
                                cover_image VARCHAR(200) DEFAULT NULL COMMENT '封面图',
                                start_time DATETIME NOT NULL COMMENT '开始时间',
                                end_time DATETIME NOT NULL COMMENT '结束时间',
                                location VARCHAR(200) DEFAULT NULL COMMENT '活动地点',
                                quota INT NOT NULL COMMENT '名额限制',
                                registered_count INT DEFAULT 0 COMMENT '已报名人数',
                                status TINYINT DEFAULT 1 COMMENT '状态：1-进行中，2-已结束，0-取消',
                                creator_id BIGINT NOT NULL COMMENT '创建人ID',
                                category_id INT DEFAULT 0 COMMENT '分类ID',
                                tags VARCHAR(200) DEFAULT NULL COMMENT '标签',
                                view_count INT DEFAULT 0 COMMENT '浏览数',
                                like_count INT DEFAULT 0 COMMENT '点赞数',
                                collect_count INT DEFAULT 0 COMMENT '收藏数',
                                create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                KEY idx_school_time (school_id, start_time),
                                KEY idx_status (status),
                                KEY idx_creator (creator_id),
                                KEY idx_category (category_id),
                                FULLTEXT KEY ft_title_desc (title, description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动表';

-- 报名表（分表）
CREATE TABLE t_registration_000 (
                                    id BIGINT PRIMARY KEY COMMENT '报名ID',
                                    activity_id BIGINT NOT NULL COMMENT '活动ID',
                                    user_id BIGINT NOT NULL COMMENT '用户ID',
                                    status TINYINT DEFAULT 0 COMMENT '状态：0-待处理，1-成功，2-失败',
                                    submit_time DATETIME NOT NULL COMMENT '提交时间',
                                    process_time DATETIME DEFAULT NULL COMMENT '处理时间',
                                    source VARCHAR(20) DEFAULT 'web' COMMENT '来源：web/app',
                                    remark VARCHAR(200) DEFAULT NULL COMMENT '备注',
                                    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                    UNIQUE KEY uk_activity_user (activity_id, user_id),
                                    KEY idx_activity (activity_id),
                                    KEY idx_user (user_id),
                                    KEY idx_status (status),
                                    KEY idx_submit_time (submit_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报名表';

-- 活动分类表
CREATE TABLE t_activity_category (
                                     id INT PRIMARY KEY AUTO_INCREMENT,
                                     name VARCHAR(50) NOT NULL COMMENT '分类名称',
                                     parent_id INT DEFAULT 0 COMMENT '父分类ID',
                                     level TINYINT DEFAULT 1 COMMENT '层级',
                                     sort INT DEFAULT 0 COMMENT '排序',
                                     status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
                                     create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                     update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                     KEY idx_parent (parent_id),
                                     KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动分类表';

-- 学院表
CREATE TABLE t_school (
                          id INT PRIMARY KEY AUTO_INCREMENT,
                          name VARCHAR(50) NOT NULL COMMENT '学院名称',
                          code VARCHAR(20) NOT NULL COMMENT '学院代码',
                          dean VARCHAR(50) DEFAULT NULL COMMENT '院长',
                          phone VARCHAR(20) DEFAULT NULL COMMENT '联系电话',
                          address VARCHAR(200) DEFAULT NULL COMMENT '地址',
                          status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
                          create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                          update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          UNIQUE KEY uk_code (code),
                          KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学院表';

-- 用户登录日志表
CREATE TABLE t_user_login_log (
                                  id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                  user_id BIGINT NOT NULL COMMENT '用户ID',
                                  login_time DATETIME NOT NULL COMMENT '登录时间',
                                  login_ip VARCHAR(50) DEFAULT NULL COMMENT '登录IP',
                                  user_agent TEXT COMMENT '用户代理',
                                  login_type VARCHAR(20) DEFAULT 'password' COMMENT '登录方式',
                                  status TINYINT DEFAULT 1 COMMENT '状态：1-成功，0-失败',
                                  message VARCHAR(200) DEFAULT NULL COMMENT '消息',
                                  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                  KEY idx_user_time (user_id, login_time),
                                  KEY idx_login_time (login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录日志';

-- 操作日志表
CREATE TABLE t_operation_log (
                                 id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                 user_id BIGINT DEFAULT NULL COMMENT '操作用户ID',
                                 username VARCHAR(50) DEFAULT NULL COMMENT '用户名',
                                 operation VARCHAR(100) DEFAULT NULL COMMENT '操作',
                                 method VARCHAR(200) DEFAULT NULL COMMENT '方法',
                                 params TEXT COMMENT '参数',
                                 ip VARCHAR(50) DEFAULT NULL COMMENT 'IP地址',
                                 location VARCHAR(100) DEFAULT NULL COMMENT '地址',
                                 browser VARCHAR(100) DEFAULT NULL COMMENT '浏览器',
                                 os VARCHAR(50) DEFAULT NULL COMMENT '操作系统',
                                 status TINYINT DEFAULT 1 COMMENT '状态：1-成功，0-失败',
                                 error_msg TEXT COMMENT '错误信息',
                                 execute_time BIGINT DEFAULT NULL COMMENT '执行时间(ms)',
                                 create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                 KEY idx_user_id (user_id),
                                 KEY idx_operation (operation),
                                 KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- 系统配置表
CREATE TABLE t_system_config (
                                 id INT PRIMARY KEY AUTO_INCREMENT,
                                 config_key VARCHAR(100) NOT NULL COMMENT '配置键',
                                 config_value TEXT COMMENT '配置值',
                                 config_type VARCHAR(20) DEFAULT 'text' COMMENT '配置类型',
                                 description VARCHAR(200) DEFAULT NULL COMMENT '描述',
                                 status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-禁用',
                                 create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                 update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                 UNIQUE KEY uk_config_key (config_key),
                                 KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 消息通知表
CREATE TABLE t_notification (
                                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                user_id BIGINT NOT NULL COMMENT '接收用户ID',
                                title VARCHAR(100) NOT NULL COMMENT '标题',
                                content TEXT COMMENT '内容',
                                type VARCHAR(20) DEFAULT 'system' COMMENT '类型：system/activity/registration',
                                related_id BIGINT DEFAULT NULL COMMENT '关联ID',
                                is_read TINYINT DEFAULT 0 COMMENT '是否已读：0-未读，1-已读',
                                read_time DATETIME DEFAULT NULL COMMENT '阅读时间',
                                status TINYINT DEFAULT 1 COMMENT '状态：1-正常，0-删除',
                                create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
                                update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                KEY idx_user (user_id),
                                KEY idx_type (type),
                                KEY idx_is_read (is_read),
                                KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

-- 创建分表存储过程
DELIMITER $$

CREATE PROCEDURE create_sharding_tables()
BEGIN
    DECLARE i INT DEFAULT 0;
    
    -- 创建活动分表（32张）
    WHILE i < 32 DO
        SET @table_suffix = LPAD(i, 3, '0');
        SET @sql = CONCAT(
            'CREATE TABLE IF NOT EXISTS t_activity_', @table_suffix, ' LIKE t_activity_000'
        );
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = CONCAT(
            'ALTER TABLE t_activity_', @table_suffix, ' COMMENT="活动表"'
        );
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET i = i + 1;
END WHILE;
    
    -- 创建报名分表（32张）
    SET i = 0;
    WHILE i < 32 DO
        SET @table_suffix = LPAD(i, 3, '0');
        SET @sql = CONCAT(
            'CREATE TABLE IF NOT EXISTS t_registration_', @table_suffix, ' LIKE t_registration_000'
        );
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = CONCAT(
            'ALTER TABLE t_registration_', @table_suffix, ' COMMENT="报名表"'
        );
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET i = i + 1;
END WHILE;
END$$

DELIMITER ;

-- 执行创建分表
CALL create_sharding_tables();

-- 删除临时表
DROP TABLE IF EXISTS t_activity_000;
DROP TABLE IF EXISTS t_registration_000;

-- 删除存储过程
DROP PROCEDURE IF EXISTS create_sharding_tables;