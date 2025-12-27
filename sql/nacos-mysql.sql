-- Nacos 配置数据库初始化脚本
-- 如果使用 MySQL 作为 Nacos 的配置存储，需要执行此脚本

CREATE DATABASE IF NOT EXISTS `nacos_config` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `nacos_config`;

-- 注意：Nacos 2.x 版本的数据库表结构请参考官方文档
-- 这里仅提供参考，实际使用时请从 Nacos 官方获取最新的 SQL 脚本
-- https://github.com/alibaba/nacos/blob/master/distribution/conf/mysql-schema.sql




















