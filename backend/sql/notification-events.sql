-- Before rolling out the new backend, append event types to legacy native MySQL ENUMs.
-- Preserve all existing literals and their ordinal positions. VARCHAR installations
-- and fresh databases need no enum change. Hibernate update adds the nullable columns
-- and the recipient/id index on startup.
SET @event_type = (
    SELECT COLUMN_TYPE FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notifications'
      AND COLUMN_NAME = 'type' AND DATA_TYPE = 'enum'
);
SET @extend_events = IF(@event_type IS NULL OR
    (LOCATE('SALE_REGISTERED', @event_type) > 0 AND LOCATE('EMPLOYEE_REGISTERED', @event_type) > 0),
    'SELECT 1',
    CONCAT('ALTER TABLE notifications MODIFY COLUMN type ',
        LEFT(@event_type, CHAR_LENGTH(@event_type) - 1),
        IF(LOCATE('SALE_REGISTERED', @event_type) = 0, ',''SALE_REGISTERED''', ''),
        IF(LOCATE('EMPLOYEE_REGISTERED', @event_type) = 0, ',''EMPLOYEE_REGISTERED''', ''),
        ') NOT NULL'));
PREPARE extend_events FROM @extend_events;
EXECUTE extend_events;
DEALLOCATE PREPARE extend_events;
