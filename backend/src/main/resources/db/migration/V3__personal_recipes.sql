ALTER TABLE recipe
    ADD COLUMN owner_id BIGINT NULL,
    ADD CONSTRAINT fk_recipe_owner FOREIGN KEY (owner_id) REFERENCES account(id);
