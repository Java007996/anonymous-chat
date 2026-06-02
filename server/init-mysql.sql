CREATE DATABASE IF NOT EXISTS opencod DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE opencod;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL DEFAULT '',
    nickname VARCHAR(30) NOT NULL,
    signature VARCHAR(200) DEFAULT '',
    gender TINYINT NOT NULL,
    birth_year SMALLINT NOT NULL,
    city VARCHAR(50) DEFAULT '',
    province VARCHAR(50) DEFAULT '',
    ip VARCHAR(45) DEFAULT '',
    avatar_url VARCHAR(255) DEFAULT '',
    status TINYINT DEFAULT 0,
    is_temp TINYINT DEFAULT 0,
    expect_gender TINYINT DEFAULT 2,
    expect_age_group TINYINT DEFAULT -1,
    expect_city VARCHAR(50) DEFAULT '',
    tags VARCHAR(200) DEFAULT '',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    last_login_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_gender_city (gender, city),
    INDEX idx_status (status),
    INDEX idx_temp_created (is_temp, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 聊天会话表
CREATE TABLE IF NOT EXISTS chat_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_a_id BIGINT NOT NULL,
    user_b_id BIGINT NOT NULL,
    started_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    ended_at DATETIME NULL,
    end_reason VARCHAR(20) DEFAULT '',
    INDEX idx_users (user_a_id, user_b_id),
    INDEX idx_time (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 举报表
CREATE TABLE IF NOT EXISTS report (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reporter_id BIGINT NOT NULL,
    reported_id BIGINT NOT NULL,
    session_id BIGINT NOT NULL,
    reason VARCHAR(200) NOT NULL,
    status TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reported (reported_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入测试用户
INSERT INTO user (username, password, nickname, signature, gender, birth_year, city, province, avatar_url, status, is_temp, expect_gender, tags) VALUES
('test1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '快乐熊猫', '随缘聊天', 1, 1995, '北京', '北京', '/avatars/1.png', 0, 0, 2, '游戏,音乐'),
('test2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '温柔兔子', '开心就好', 0, 1998, '上海', '上海', '/avatars/2.png', 0, 0, 2, '电影,音乐'),
('test3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '神秘猫咪', '找人聊天', 1, 1992, '广州', '广东', '/avatars/3.png', 0, 0, 2, '游戏,旅行');

-- VIP套餐表
CREATE TABLE IF NOT EXISTS vip_package (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    duration_days INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    description VARCHAR(200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户VIP记录表
CREATE TABLE IF NOT EXISTS user_vip (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT UNIQUE NOT NULL,
    expire_at DATETIME NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_expire (expire_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入套餐数据
INSERT INTO vip_package (name, duration_days, price, description) VALUES
('日卡', 1, 1.99, '24小时VIP，体验匹配条件'),
('月卡', 30, 19.90, '30天VIP，享受精准匹配'),
('年卡', 365, 168.00, '365天VIP，最划算的选择');

-- 兴趣标签表
CREATE TABLE IF NOT EXISTS tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(20) NOT NULL,
    icon VARCHAR(50) DEFAULT '',
    sort_order INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认兴趣标签
INSERT INTO tag (name, icon, sort_order) VALUES
('游戏', 'game-o', 1),
('音乐', 'music-o', 2),
('电影', 'video-o', 3),
('健身', 'fitness-o', 4),
('美食', 'food-o', 5),
('旅行', 'location-o', 6),
('读书', 'bookmark-o', 7),
('追剧', 'tv-o', 8),
('摄影', 'photograph-o', 9),
('宠物', 'smile-o', 10),
('动漫', 'smile-circle-o', 11),
('科技', 'desktop-o', 12),
('篮球', 'circle-o', 13),
('购物', 'shopping-cart-o', 14),
('社交', 'friends-o', 15);

-- 帖子表
CREATE TABLE IF NOT EXISTS post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    nickname VARCHAR(30) NOT NULL,
    content VARCHAR(500) NOT NULL,
    tag VARCHAR(20) DEFAULT '',
    like_count INT DEFAULT 0,
    reply_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_tag (tag),
    INDEX idx_time (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 回复表
CREATE TABLE IF NOT EXISTS post_reply (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    nickname VARCHAR(30) NOT NULL,
    content VARCHAR(300) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 点赞表
CREATE TABLE IF NOT EXISTS post_like (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_user (post_id, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI好友配置表
CREATE TABLE IF NOT EXISTS ai_friend (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    character_type VARCHAR(20) NOT NULL DEFAULT 'warm',
    friend_name VARCHAR(20) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI对话记录表
CREATE TABLE IF NOT EXISTS ai_chat (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    role VARCHAR(10) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
