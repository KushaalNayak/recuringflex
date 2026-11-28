ALTER TABLE users
  ADD COLUMN google_id VARCHAR(255) NULL UNIQUE,
  ADD COLUMN picture_url VARCHAR(500) NULL,
  ADD COLUMN provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL';

CREATE TABLE notifications (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  subscription_id BIGINT NOT NULL,
  type VARCHAR(30) NOT NULL,
  title VARCHAR(150) NOT NULL,
  message VARCHAR(500) NOT NULL,
  event_date DATETIME NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_notification_once UNIQUE (user_id, subscription_id, type, event_date),
  INDEX idx_notifications_user_created (user_id, created_at)
);
