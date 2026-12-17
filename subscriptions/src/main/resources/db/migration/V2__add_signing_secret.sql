ALTER TABLE subscription ADD COLUMN signing_secret varchar(128);

UPDATE subscription
SET signing_secret = replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', '');

ALTER TABLE subscription ALTER COLUMN signing_secret SET NOT NULL;
