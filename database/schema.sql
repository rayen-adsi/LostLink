CREATE DATABASE IF NOT EXISTS lostlink CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lostlink;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS messages, notifications, matches, reports, sessions, locations, categories, users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
                       id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                       full_name     VARCHAR(100) NOT NULL,
                       email         VARCHAR(150) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       phone         VARCHAR(20),
                       user_type     ENUM('STUDENT','TEACHER','STAFF') NOT NULL DEFAULT 'STUDENT',
                       created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE sessions (
                          token      CHAR(36) PRIMARY KEY,
                          user_id    BIGINT NOT NULL,
                          created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          expires_at DATETIME NOT NULL,
                          FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE categories (
                            id   INT AUTO_INCREMENT PRIMARY KEY,
                            name VARCHAR(60) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE locations (
                           id   INT AUTO_INCREMENT PRIMARY KEY,
                           name VARCHAR(100) NOT NULL UNIQUE,
                           zone VARCHAR(60) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE reports (
                         id              BIGINT AUTO_INCREMENT PRIMARY KEY,
                         user_id         BIGINT NOT NULL,
                         type            ENUM('LOST','FOUND') NOT NULL,
                         title           VARCHAR(120) NOT NULL,
                         description     TEXT NOT NULL,
                         category_id     INT NOT NULL,
                         color           VARCHAR(40),
                         brand           VARCHAR(60),
                         location_id     INT NOT NULL,
                         event_date      DATE NOT NULL,
                         private_details TEXT,
                         image_data      MEDIUMBLOB,
                         status          ENUM('ACTIVE','MATCHED','RETURNED') NOT NULL DEFAULT 'ACTIVE',
                         created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                         FOREIGN KEY (user_id)     REFERENCES users(id) ON DELETE CASCADE,
                         FOREIGN KEY (category_id) REFERENCES categories(id),
                         FOREIGN KEY (location_id) REFERENCES locations(id),
                         INDEX idx_reports_type_status (type, status),
                         INDEX idx_reports_category (category_id)
) ENGINE=InnoDB;

CREATE TABLE matches (
                         id                BIGINT AUTO_INCREMENT PRIMARY KEY,
                         lost_report_id    BIGINT NOT NULL,
                         found_report_id   BIGINT NOT NULL,
                         score             DECIMAL(5,2) NOT NULL,
                         score_category    DECIMAL(5,2) NOT NULL,
                         score_description DECIMAL(5,2) NOT NULL,
                         score_location    DECIMAL(5,2) NOT NULL,
                         score_date        DECIMAL(5,2) NOT NULL,
                         score_features    DECIMAL(5,2) NOT NULL,
                         level             ENUM('VERY_LIKELY','POSSIBLE') NOT NULL,
                         created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         UNIQUE KEY uq_match_pair (lost_report_id, found_report_id),
                         FOREIGN KEY (lost_report_id)  REFERENCES reports(id) ON DELETE CASCADE,
                         FOREIGN KEY (found_report_id) REFERENCES reports(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE notifications (
                               id         BIGINT AUTO_INCREMENT PRIMARY KEY,
                               user_id    BIGINT NOT NULL,
                               type       ENUM('MATCH_FOUND','ITEM_RETURNED') NOT NULL,
                               message    VARCHAR(255) NOT NULL,
                               match_id   BIGINT NULL,
                               is_read    BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               FOREIGN KEY (user_id)  REFERENCES users(id) ON DELETE CASCADE,
                               FOREIGN KEY (match_id) REFERENCES matches(id) ON DELETE CASCADE,
                               INDEX idx_notif_user_read (user_id, is_read)
) ENGINE=InnoDB;

CREATE TABLE messages (
                          id        BIGINT AUTO_INCREMENT PRIMARY KEY,
                          match_id  BIGINT NOT NULL,
                          sender_id BIGINT NOT NULL,
                          content   VARCHAR(1000) NOT NULL,
                          sent_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          FOREIGN KEY (match_id)  REFERENCES matches(id) ON DELETE CASCADE,
                          FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE,
                          INDEX idx_messages_match (match_id, sent_at)
) ENGINE=InnoDB;