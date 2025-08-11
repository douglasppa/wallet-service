-- Switch currency to VARCHAR(3) to match JPA mapping
ALTER TABLE wallet
  ALTER COLUMN currency DROP DEFAULT;

ALTER TABLE wallet
  ALTER COLUMN currency TYPE varchar(3) USING trim(currency);

ALTER TABLE wallet
  ALTER COLUMN currency SET NOT NULL,
  ALTER COLUMN currency SET DEFAULT 'BRL';
