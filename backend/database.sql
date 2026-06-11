-- Tamil Box Live - Database Schema
-- Optimized for high concurrent reads & scale

CREATE DATABASE IF NOT EXISTS `tamil_box_live` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `tamil_box_live`;

-- 1. Admin Users Table
CREATE TABLE IF NOT EXISTS `admins` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `username` VARCHAR(50) NOT NULL UNIQUE,
  `password` VARCHAR(255) NOT NULL,
  `fullname` VARCHAR(100) NOT NULL,
  `status` ENUM('Active', 'Inactive') DEFAULT 'Active',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert default secure admin credentials
-- Password is 'admin123' (securely hashed via PHP password_hash BCrypt)
INSERT INTO `admins` (`id`, `username`, `password`, `fullname`, `status`) 
VALUES (1, 'anas', '$2y$10$YbeXbQOnb9hY8rGZfX2LCO7f6XpZpLIdT8P2h4iJ9/I5u9g46r7yG', 'Anas Administrator', 'Active')
ON DUPLICATE KEY UPDATE `id`=`id`;

-- 2. Categories Table
CREATE TABLE IF NOT EXISTS `categories` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(100) NOT NULL UNIQUE,
  `slug` VARCHAR(100) NOT NULL UNIQUE,
  `type` ENUM('LiveTV', 'Movie', 'General') DEFAULT 'General',
  `status` ENUM('Active', 'Inactive') DEFAULT 'Active',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Pre-populate standard categories
INSERT INTO `categories` (`name`, `slug`, `type`, `status`) VALUES
('Live TV', 'live-tv', 'LiveTV', 'Active'),
('Movies', 'movies', 'Movie', 'Active'),
('Sports', 'sports', 'LiveTV', 'Active'),
('News', 'news', 'LiveTV', 'Active'),
('Entertainment', 'entertainment', 'LiveTV', 'Active'),
('Kids', 'kids', 'LiveTV', 'Active'),
('Music', 'music', 'LiveTV', 'Active')
ON DUPLICATE KEY UPDATE `id`=`id`;

-- 3. Channels Table
CREATE TABLE IF NOT EXISTS `channels` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(150) NOT NULL,
  `description` TEXT,
  `logo_url` VARCHAR(255) DEFAULT '',
  `stream_type` ENUM('HLS', 'MPEG-TS', 'DASH', 'DASH_DRM', 'MP4', 'MKV') DEFAULT 'HLS',
  `stream_url` TEXT NOT NULL,
  `drm_key_id` VARCHAR(255) DEFAULT '',
  `drm_key` VARCHAR(255) DEFAULT '',
  `category_id` INT,
  `status` ENUM('Active', 'Inactive') DEFAULT 'Active',
  `views` INT DEFAULT 0,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`category_id`) REFERENCES `categories`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Movies Table
CREATE TABLE IF NOT EXISTS `movies` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `name` VARCHAR(150) NOT NULL,
  `description` TEXT,
  `poster_url` VARCHAR(255) DEFAULT '',
  `video_url` TEXT NOT NULL,
  `format` ENUM('MP4', 'MKV', 'HLS', 'DASH') DEFAULT 'MP4',
  `category_id` INT,
  `release_year` INT,
  `status` ENUM('Active', 'Inactive') DEFAULT 'Active',
  `views` INT DEFAULT 0,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (`category_id`) REFERENCES `categories`(`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Banners Table (Banners displaying featured streams/movies)
CREATE TABLE IF NOT EXISTS `banners` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `title` VARCHAR(150) NOT NULL,
  `subtitle` VARCHAR(255) DEFAULT '',
  `image_url` VARCHAR(255) NOT NULL,
  `action_type` ENUM('Channel', 'Movie', 'External') NOT NULL,
  `action_id` INT DEFAULT NULL, -- Channel ID or Movie ID
  `external_url` TEXT DEFAULT NULL,
  `status` ENUM('Active', 'Inactive') DEFAULT 'Active',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. User Activity & Action Logs
CREATE TABLE IF NOT EXISTS `logs` (
  `id` INT AUTO_INCREMENT PRIMARY KEY,
  `username` VARCHAR(50) NOT NULL,
  `action` VARCHAR(255) NOT NULL,
  `details` TEXT,
  `ip_address` VARCHAR(45) NOT NULL,
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
