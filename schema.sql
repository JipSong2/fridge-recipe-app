-- =====================================================================
-- Fridge Recipe Recommender - database schema (MySQL, utf8mb4)
-- Run:  mysql -u <user> -p < db/schema.sql      (or run it in MySQL Workbench)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS fridge_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE fridge_db;

-- ---------------------------------------------------------------------
-- (Optional) Reset: uncomment to drop all tables. Children first!
-- ---------------------------------------------------------------------
-- DROP TABLE IF EXISTS favorite_recipes;
-- DROP TABLE IF EXISTS my_fridge;
-- DROP TABLE IF EXISTS recipe_ingredients;
-- DROP TABLE IF EXISTS recipes;
-- DROP TABLE IF EXISTS users;

-- ---------------------------------------------------------------------
-- 1. users : members
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id        INT          NOT NULL AUTO_INCREMENT,
    username       VARCHAR(30)  NOT NULL,                 -- login id (4-20 letters/digits, checked in Java)
    password_hash  VARCHAR(64)  NOT NULL,                 -- SHA-256 hex (salt + password)
    salt           VARCHAR(32)  NOT NULL,                 -- random salt (hex)
    nickname       VARCHAR(30)  NOT NULL,                 -- display name (2-20 chars, checked in Java)
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2. recipes : recipes collected from the Open API (COOKRCP01)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recipes (
    recipe_id       INT           NOT NULL,                -- RCP_SEQ
    name            VARCHAR(100)  NOT NULL,                -- RCP_NM
    category        VARCHAR(50)   NULL,                    -- RCP_PAT2
    cooking_method  VARCHAR(50)   NULL,                    -- RCP_WAY2
    calories        INT           NOT NULL DEFAULT 0,      -- INFO_ENG (0 when empty)
    ingredients_raw TEXT          NULL,                    -- RCP_PARTS_DTLS (original text)
    thumbnail_url   VARCHAR(255)  NULL,                    -- ATT_FILE_NO_MAIN
    manual_steps    TEXT          NULL,                    -- MANUAL01~20 joined by '||'
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (recipe_id),
    KEY idx_recipes_category (category),
    KEY idx_recipes_method (cooking_method),
    KEY idx_recipes_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3. recipe_ingredients : cleaned ingredients, one row per ingredient
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recipe_ingredients (
    ri_id            INT         NOT NULL AUTO_INCREMENT,
    recipe_id        INT         NOT NULL,
    ingredient_name  VARCHAR(50) NOT NULL,
    is_basic         TINYINT(1)  NOT NULL DEFAULT 0,       -- 1 = basic seasoning
    PRIMARY KEY (ri_id),
    UNIQUE KEY uq_recipe_ingredient (recipe_id, ingredient_name),
    KEY idx_ri_ingredient_name (ingredient_name),
    CONSTRAINT fk_ri_recipe FOREIGN KEY (recipe_id)
        REFERENCES recipes (recipe_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 4. my_fridge : ingredients each user has
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS my_fridge (
    fridge_id        INT         NOT NULL AUTO_INCREMENT,
    user_id          INT         NOT NULL,
    ingredient_name  VARCHAR(50) NOT NULL,
    reg_date         TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (fridge_id),
    UNIQUE KEY uq_fridge_user_ingredient (user_id, ingredient_name),
    CONSTRAINT fk_fridge_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 5. favorite_recipes : bookmarks with a one-line memo
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS favorite_recipes (
    fav_id     INT          NOT NULL AUTO_INCREMENT,
    user_id    INT          NOT NULL,
    recipe_id  INT          NOT NULL,
    memo       VARCHAR(300) NULL,
    saved_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (fav_id),
    UNIQUE KEY uq_fav_user_recipe (user_id, recipe_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_recipe FOREIGN KEY (recipe_id)
        REFERENCES recipes (recipe_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
