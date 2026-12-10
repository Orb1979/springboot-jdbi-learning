-- Trigram index so name searches with ILIKE '%term%' need not scan the whole table.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX product_name_trgm_idx ON product USING gin (name gin_trgm_ops);
