-- New companies start absent until the admin marks them present on job fair day.
ALTER TABLE companies ALTER COLUMN absent SET DEFAULT TRUE;
UPDATE companies SET absent = TRUE;
