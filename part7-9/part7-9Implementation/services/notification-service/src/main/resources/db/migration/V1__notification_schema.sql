CREATE TABLE notifications (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,event_id VARCHAR(36) NOT NULL,recipient_id BIGINT NOT NULL,type VARCHAR(80) NOT NULL,title VARCHAR(160) NOT NULL,body VARCHAR(1000) NOT NULL,target_type VARCHAR(20) NOT NULL,target_id BIGINT NOT NULL,occurred_at DATETIME(6),read_at DATETIME(6),
 CONSTRAINT uq_notification_recipient UNIQUE(event_id,recipient_id),INDEX ix_inbox(recipient_id,occurred_at)
) CHARACTER SET utf8mb4;
CREATE TABLE processed_events(event_id VARCHAR(36) PRIMARY KEY,processed_at DATETIME(6)) CHARACTER SET utf8mb4;
