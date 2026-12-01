-- A course with enrolled students is archived instead of deleted: it leaves the catalog and takes no new
-- students, but enrolled students keep their progress, grades and certificates. The instructor can restore it.
ALTER TABLE course ADD COLUMN archived BOOLEAN NOT NULL DEFAULT FALSE;
