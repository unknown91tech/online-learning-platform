-- Remove columns the application never reads.
--  course.created_at        the catalog's "newest" sort uses start_date, nothing else read it
--  enrollment.completed_at  duplicated certificate.issued_at (a course is completed exactly when the certificate is issued)
--  submission.graded_at     never shown; "is it graded?" is answered by grade IS NOT NULL
ALTER TABLE course     DROP COLUMN created_at;
ALTER TABLE enrollment DROP COLUMN completed_at;
ALTER TABLE submission DROP COLUMN graded_at;
