-- Bep Nha D2. MySQL 8.4 / InnoDB. Run in an empty schema. UTC timestamps.

SET NAMES utf8mb4;

CREATE TABLE account (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(254) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('USER','ADMIN') NOT NULL,
  UNIQUE(email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE revoked_token (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  jti CHAR(36) NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  UNIQUE(jti),
  INDEX(expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE unit (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  symbol VARCHAR(16) NOT NULL,
  dimension ENUM('MASS','VOLUME','COUNT') NOT NULL,
  factor DECIMAL(15,3) NOT NULL,
  active BOOLEAN NOT NULL,
  UNIQUE(symbol),
  CHECK(factor>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE food (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  category VARCHAR(60) NOT NULL,
  base_unit_id BIGINT NOT NULL,
  verified BOOLEAN NOT NULL,
  active BOOLEAN NOT NULL,
  FOREIGN KEY (base_unit_id) REFERENCES unit(id),
  UNIQUE(name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE food_alias (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  food_id BIGINT NOT NULL,
  alias VARCHAR(100) NOT NULL,
  FOREIGN KEY (food_id) REFERENCES food(id),
  UNIQUE(alias)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE recipe (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  servings INT NOT NULL,
  steps TEXT NOT NULL,
  published BOOLEAN NOT NULL,
  CHECK(servings>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE recipe_tag (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  recipe_id BIGINT NOT NULL,
  tag VARCHAR(60) NOT NULL,
  FOREIGN KEY (recipe_id) REFERENCES recipe(id),
  UNIQUE(recipe_id,tag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE ingredient (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  recipe_id BIGINT NOT NULL,
  food_id BIGINT NOT NULL,
  qty DECIMAL(15,3) NOT NULL,
  FOREIGN KEY (recipe_id) REFERENCES recipe(id),
  FOREIGN KEY (food_id) REFERENCES food(id),
  UNIQUE(recipe_id,food_id),
  CHECK(qty>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE day_plan (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  plan_day DATE NOT NULL,
  version INT NOT NULL,
  FOREIGN KEY (owner_id) REFERENCES account(id),
  UNIQUE(owner_id,plan_day)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE meal (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  plan_id BIGINT NOT NULL,
  slot ENUM('AM','NOON','PM') NOT NULL,
  recipe_id BIGINT NOT NULL,
  servings INT NOT NULL,
  cooked BOOLEAN NOT NULL,
  FOREIGN KEY (plan_id) REFERENCES day_plan(id),
  FOREIGN KEY (recipe_id) REFERENCES recipe(id),
  UNIQUE(plan_id,slot,recipe_id),
  CHECK(servings>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE shopping_list (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  shop_day DATE NOT NULL,
  version INT NOT NULL,
  FOREIGN KEY (owner_id) REFERENCES account(id),
  UNIQUE(owner_id,shop_day)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE shopping_item (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  list_id BIGINT NOT NULL,
  food_id BIGINT NOT NULL,
  origin ENUM('MANUAL','PLAN') NOT NULL,
  planned DECIMAL(15,3) NOT NULL,
  actual DECIMAL(15,3) NULL,
  state ENUM('OPEN','BOUGHT','POSTED') NOT NULL,
  FOREIGN KEY (list_id) REFERENCES shopping_list(id),
  FOREIGN KEY (food_id) REFERENCES food(id),
  CHECK(planned>0),
  CHECK((state='OPEN' AND actual IS NULL) OR (state<>'OPEN' AND actual IS NOT NULL AND actual>0)),
  INDEX(list_id,state,origin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE stock_lot (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  food_id BIGINT NOT NULL,
  expiry DATE NOT NULL,
  location VARCHAR(80) NOT NULL,
  archived BOOLEAN NOT NULL,
  version INT NOT NULL,
  FOREIGN KEY (owner_id) REFERENCES account(id),
  FOREIGN KEY (food_id) REFERENCES food(id),
  INDEX(owner_id,food_id,expiry)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE receipt (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  item_id BIGINT NOT NULL,
  lot_id BIGINT NOT NULL,
  FOREIGN KEY (item_id) REFERENCES shopping_item(id),
  FOREIGN KEY (lot_id) REFERENCES stock_lot(id),
  UNIQUE(item_id),
  UNIQUE(lot_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE movement (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  lot_id BIGINT NOT NULL,
  kind ENUM('IN','USE','WASTE','ADJUST') NOT NULL,
  delta DECIMAL(15,3) NOT NULL,
  recorded_at DATETIME(6) NOT NULL,
  FOREIGN KEY (lot_id) REFERENCES stock_lot(id),
  CHECK((kind='IN' AND delta>0) OR (kind IN ('USE','WASTE') AND delta<0) OR (kind='ADJUST' AND delta<>0)),
  INDEX(lot_id,recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE alert (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  lot_id BIGINT NOT NULL,
  expiry DATE NOT NULL,
  sent_at DATETIME(6) NOT NULL,
  read_at DATETIME(6) NULL,
  FOREIGN KEY (lot_id) REFERENCES stock_lot(id),
  UNIQUE(lot_id,expiry)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE operation_log (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  request_key CHAR(36) NOT NULL,
  operation VARCHAR(80) NOT NULL,
  payload_digest VARCHAR(64) NOT NULL,
  result_json JSON NOT NULL,
  created_at DATETIME(6) NOT NULL,
  FOREIGN KEY (owner_id) REFERENCES account(id),
  UNIQUE(owner_id,request_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE VIEW lot_balance AS SELECT lot_id, SUM(delta) AS remaining FROM movement GROUP BY lot_id;

INSERT INTO unit(symbol,dimension,factor,active) VALUES ('g','MASS',1,1),('kg','MASS',1000,1),('ml','VOLUME',1,1),('l','VOLUME',1000,1),('quả','COUNT',1,1);