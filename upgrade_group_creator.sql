-- Apply once to an existing database after group scheduling was installed.
ALTER TABLE `users`
    ADD COLUMN `group_creator_id` BIGINT NULL AFTER `is_group`,
    ADD CONSTRAINT `fk_users_group_creator` FOREIGN KEY (`group_creator_id`)
        REFERENCES `users`(`user_id`) ON DELETE CASCADE;