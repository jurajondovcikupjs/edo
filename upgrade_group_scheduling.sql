-- Apply once to an existing database created before group scheduling was added.
ALTER TABLE `users`
    MODIFY COLUMN `email` VARCHAR(255) NULL,
    MODIFY COLUMN `password_hash` VARCHAR(128) NULL,
    ADD COLUMN `is_group` BOOLEAN NOT NULL DEFAULT false AFTER `active`;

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