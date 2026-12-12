-- Apply once to an existing database to enable confirmed friend meetups.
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

ALTER TABLE `meetup_events`
    MODIFY COLUMN `requester_availability_slot_id` BIGINT NULL,
    MODIFY COLUMN `invitee_availability_slot_id` BIGINT NULL,
    MODIFY COLUMN `requester_availability_meeting_id` BIGINT NULL,
    MODIFY COLUMN `invitee_availability_meeting_id` BIGINT NULL,
    MODIFY COLUMN `requester_priority` TINYINT NULL,
    MODIFY COLUMN `invitee_priority` TINYINT NULL,
    MODIFY COLUMN `requester_source` ENUM('manual', 'ics_import') NULL,
    MODIFY COLUMN `invitee_source` ENUM('manual', 'ics_import') NULL;