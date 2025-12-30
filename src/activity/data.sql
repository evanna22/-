-- 初始化学院数据
INSERT INTO t_school (id, name, code, dean, phone, address, status) VALUES
                                                                        (1, '计算机学院', 'CSE', '张教授', '0772-1234567', '广西柳州市东环路268号', 1),
                                                                        (2, '机械学院', 'MECH', '李教授', '0772-1234568', '广西柳州市东环路269号', 1),
                                                                        (3, '管理学院', 'MANAGE', '王教授', '0772-1234569', '广西柳州市东环路270号', 1),
                                                                        (4, '电气学院', 'EE', '赵教授', '0772-1234570', '广西柳州市东环路271号', 1),
                                                                        (5, '土木学院', 'CIVIL', '钱教授', '0772-1234571', '广西柳州市东环路272号', 1),
                                                                        (6, '汽车学院', 'AUTO', '孙教授', '0772-1234572', '广西柳州市东环路273号', 1),
                                                                        (7, '艺术学院', 'ART', '周教授', '0772-1234573', '广西柳州市东环路274号', 1),
                                                                        (8, '外语学院', 'FOREIGN', '吴教授', '0772-1234574', '广西柳州市东环路275号', 1);

-- 初始化活动分类
INSERT INTO t_activity_category (name, parent_id, level, sort, status) VALUES
                                                                           ('学术讲座', 0, 1, 1, 1),
                                                                           ('技术培训', 0, 1, 2, 1),
                                                                           ('文体活动', 0, 1, 3, 1),
                                                                           ('志愿服务', 0, 1, 4, 1),
                                                                           ('竞赛比赛', 0, 1, 5, 1),
                                                                           ('社会实践', 0, 1, 6, 1),
                                                                           ('社团活动', 0, 1, 7, 1),
                                                                           ('校园招聘', 0, 1, 8, 1);

-- 初始化系统配置
INSERT INTO t_system_config (config_key, config_value, config_type, description) VALUES
                                                                                     ('system.name', '广西科技大学校园活动报名系统', 'text', '系统名称'),
                                                                                     ('system.version', '1.0.0', 'text', '系统版本'),
                                                                                     ('system.copyright', '© 2025 广西科技大学 网络空间安全专业', 'text', '版权信息'),
                                                                                     ('registration.max_per_user', '10', 'number', '单个用户最大报名数'),
                                                                                     ('registration.timeout', '300', 'number', '报名超时时间(秒)'),
                                                                                     ('cache.activity.ttl', '1800', 'number', '活动缓存时间(秒)'),
                                                                                     ('cache.user.ttl', '3600', 'number', '用户缓存时间(秒)'),
                                                                                     ('rate.limit.register', '10', 'number', '报名接口限流(次/分钟)'),
                                                                                     ('rate.limit.login', '5', 'number', '登录接口限流(次/分钟)'),
                                                                                     ('captcha.enable', 'true', 'boolean', '是否启用验证码'),
                                                                                     ('kafka.enable', 'true', 'boolean', '是否启用Kafka');

-- 初始化管理员用户
INSERT INTO t_user (id, school_id, student_no, name, phone, email, password, status) VALUES
                                                                                         (1, 1, '202300001', '管理员', '13800138000', 'admin@gxust.edu.cn', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', 1),
                                                                                         (2, 1, '202309603013', '李汶妤', '13800138001', 'liwenyu@gxust.edu.cn', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', 1);

-- 初始化测试活动数据
-- 注意：实际项目中，这些数据应该通过程序动态生成到对应的分表中