-- Apply once to an existing database created before usernames and friends were added.
ALTER TABLE `users`
    ADD COLUMN `username` VARCHAR(30) NULL AFTER `name`;

UPDATE `users`
SET `username` = CONCAT('user', `user_id`)
WHERE `username` IS NULL;

ALTER TABLE `users`
    MODIFY COLUMN `username` VARCHAR(30) NOT NULL,
    ADD UNIQUE INDEX `uq_users_username` (`username`);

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