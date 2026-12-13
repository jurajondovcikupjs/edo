CREATE TABLE IF NOT EXISTS `enum_languages` (
                                                `language_id` TINYINT AUTO_INCREMENT,
                                                `code` VARCHAR(10) NOT NULL UNIQUE,
                                                `name` VARCHAR(50) NOT NULL,
                                                PRIMARY KEY(`language_id`)
);


CREATE TABLE IF NOT EXISTS `enum_theme_modes` (
                                                  `theme_mode_id` TINYINT AUTO_INCREMENT,
                                                  `code` VARCHAR(20) NOT NULL UNIQUE,
                                                  `name` VARCHAR(50) NOT NULL,
                                                  PRIMARY KEY(`theme_mode_id`)
);


CREATE TABLE IF NOT EXISTS `enum_accent_colors` (
                                                    `accent_color_id` TINYINT AUTO_INCREMENT,
                                                    `code` VARCHAR(30) NOT NULL UNIQUE,
                                                    `hex_value` VARCHAR(7) NOT NULL,
                                                    PRIMARY KEY(`accent_color_id`)
);

INSERT IGNORE INTO `enum_languages` (`code`, `name`) VALUES
    ('sk', 'Slovenčina'),
    ('en', 'English'),
    ('de', 'Deutsch'),
    ('cs', 'Čeština');

INSERT IGNORE INTO `enum_theme_modes` (`code`, `name`) VALUES
    ('light', 'Svetlá'),
    ('dark', 'Tmavá'),
    ('system', 'Systémová');

INSERT IGNORE INTO `enum_accent_colors` (`code`, `hex_value`) VALUES
    ('blue', '#2196F3'),
    ('green', '#4CAF50'),
    ('red', '#F44336'),
    ('purple', '#9C27B0');


CREATE TABLE IF NOT EXISTS `users` (
                                       `user_id` BIGINT AUTO_INCREMENT UNIQUE,
                                       `username` VARCHAR(30) NOT NULL UNIQUE,
                                       `name` VARCHAR(100) NOT NULL,
                                       `email` VARCHAR(255) NULL UNIQUE,
                                       `password_hash` VARCHAR(128) NULL,
                                       `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                       `active` BOOLEAN NOT NULL DEFAULT true,
                                       `is_group` BOOLEAN NOT NULL DEFAULT false,
                                       `group_creator_id` BIGINT NULL,
                                       PRIMARY KEY(`user_id`),
                                       CONSTRAINT `fk_users_group_creator` FOREIGN KEY (`group_creator_id`)
                                           REFERENCES `users`(`user_id`) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS `user_friends` (
                                             `user_id` BIGINT NOT NULL,
                                             `friend_user_id` BIGINT NOT NULL,
                                             `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                             PRIMARY KEY (`user_id`, `friend_user_id`),
                                             CONSTRAINT `chk_user_friends_order` CHECK (`user_id` < `friend_user_id`),
                                             CONSTRAINT `fk_user_friends_user` FOREIGN KEY (`user_id`)
                                                 REFERENCES `users`(`user_id`) ON DELETE CASCADE,
                                             CONSTRAINT `fk_user_friends_friend` FOREIGN KEY (`friend_user_id`)
                                                 REFERENCES `users`(`user_id`) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS `group_members` (
                                             `group_user_id` BIGINT NOT NULL,
                                             `member_user_id` BIGINT NOT NULL,
                                             `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                             PRIMARY KEY (`group_user_id`, `member_user_id`),
                                             CONSTRAINT `chk_group_members_distinct` CHECK (`group_user_id` <> `member_user_id`),
                                             CONSTRAINT `fk_group_members_group` FOREIGN KEY (`group_user_id`)
                                                 REFERENCES `users`(`user_id`) ON DELETE CASCADE,
                                             CONSTRAINT `fk_group_members_member` FOREIGN KEY (`member_user_id`)
                                                 REFERENCES `users`(`user_id`) ON DELETE CASCADE
);


CREATE TABLE IF NOT EXISTS `app_settings` (
                                              `user_id` BIGINT,
                                              `language_id` TINYINT NOT NULL DEFAULT 1,
                                              `theme_mode_id` TINYINT NOT NULL DEFAULT 3,
                                              `accent_color_id` TINYINT NOT NULL DEFAULT 1,
                                              `notifications_enabled` BOOLEAN NOT NULL DEFAULT true,
                                              PRIMARY KEY(`user_id`)
);


CREATE TABLE IF NOT EXISTS `meetings` (
                                          `meeting_id` BIGINT AUTO_INCREMENT,
                                          `title` VARCHAR(150) NOT NULL,
                                          `duration_minutes` INTEGER NOT NULL DEFAULT 60,
                                          `search_window_start` DATETIME NOT NULL,
                                          `search_window_end` DATETIME NOT NULL,
                                          `created_by` BIGINT NOT NULL,
                                          `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                          PRIMARY KEY(`meeting_id`)
);


CREATE TABLE IF NOT EXISTS `user_availability_slots` (
                                                         `slot_id` BIGINT AUTO_INCREMENT,
                                                         `user_id` BIGINT NOT NULL,
                                                         `meeting_id` BIGINT NOT NULL,
                                                         `start_time` DATETIME NOT NULL,
                                                         `end_time` DATETIME NOT NULL,
                                                         `priority` TINYINT NOT NULL DEFAULT 3,
                                                         `source` ENUM('manual', 'ics_import') NOT NULL DEFAULT 'manual',
                                                         PRIMARY KEY(`slot_id`)
);


CREATE TABLE IF NOT EXISTS `meetup_events` (
                                              `meetup_id` BIGINT AUTO_INCREMENT,
                                              `requester_id` BIGINT NOT NULL,
                                              `invitee_id` BIGINT NOT NULL,
                                              `requester_availability_slot_id` BIGINT NULL,
                                              `invitee_availability_slot_id` BIGINT NULL,
                                              `requester_availability_meeting_id` BIGINT NULL,
                                              `invitee_availability_meeting_id` BIGINT NULL,
                                              `requester_priority` TINYINT NULL,
                                              `invitee_priority` TINYINT NULL,
                                              `requester_source` ENUM('manual', 'ics_import') NULL,
                                              `invitee_source` ENUM('manual', 'ics_import') NULL,
                                              `start_time` DATETIME NOT NULL,
                                              `duration_minutes` INTEGER NOT NULL,
                                              `status` ENUM('PENDING', 'CONFIRMED', 'DECLINED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
                                              `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                              PRIMARY KEY (`meetup_id`),
                                              CONSTRAINT `chk_meetup_distinct_participants` CHECK (`requester_id` <> `invitee_id`),
                                              CONSTRAINT `chk_meetup_duration` CHECK (`duration_minutes` BETWEEN 1 AND 1440),
                                              CONSTRAINT `fk_meetup_requester` FOREIGN KEY (`requester_id`)
                                                  REFERENCES `users`(`user_id`) ON DELETE CASCADE,
                                              CONSTRAINT `fk_meetup_invitee` FOREIGN KEY (`invitee_id`)
                                                  REFERENCES `users`(`user_id`) ON DELETE CASCADE,
                                              INDEX `idx_meetup_requester_status_start` (`requester_id`, `status`, `start_time`),
                                              INDEX `idx_meetup_invitee_status_start` (`invitee_id`, `status`, `start_time`)
);


ALTER TABLE `app_settings`
    ADD FOREIGN KEY(`user_id`) REFERENCES `users`(`user_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE;
ALTER TABLE `app_settings`
    ADD FOREIGN KEY(`language_id`) REFERENCES `enum_languages`(`language_id`)
        ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE `app_settings`
    ADD FOREIGN KEY(`theme_mode_id`) REFERENCES `enum_theme_modes`(`theme_mode_id`)
        ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE `app_settings`
    ADD FOREIGN KEY(`accent_color_id`) REFERENCES `enum_accent_colors`(`accent_color_id`)
        ON UPDATE NO ACTION ON DELETE NO ACTION;
ALTER TABLE `meetings`
    ADD FOREIGN KEY(`created_by`) REFERENCES `users`(`user_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE;
ALTER TABLE `user_availability_slots`
    ADD FOREIGN KEY(`user_id`) REFERENCES `users`(`user_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE;
ALTER TABLE `user_availability_slots`
    ADD FOREIGN KEY(`meeting_id`) REFERENCES `meetings`(`meeting_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE;