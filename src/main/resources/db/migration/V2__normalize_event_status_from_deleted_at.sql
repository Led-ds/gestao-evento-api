UPDATE events
SET status = CASE
    WHEN deleted_at IS NULL THEN 'PUBLISHED'
    ELSE 'CANCELLED'
END
WHERE (deleted_at IS NULL AND status <> 'PUBLISHED')
   OR (deleted_at IS NOT NULL AND status <> 'CANCELLED');
