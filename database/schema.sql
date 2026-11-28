-- Normalised schema for the reengineered POS (SQLite, 3NF)
PRAGMA foreign_keys = ON;

CREATE TABLE store_keeper (
  username       TEXT PRIMARY KEY,
  password_hash  TEXT NOT NULL            -- salt:sha256 (no clear-text passwords, D7)
);

CREATE TABLE category (
  code  TEXT PRIMARY KEY CHECK (length(code) = 3),
  name  TEXT NOT NULL UNIQUE
);

CREATE TABLE vendor (
  vendor_id    INTEGER PRIMARY KEY AUTOINCREMENT,
  name         TEXT NOT NULL UNIQUE,
  description  TEXT
);

-- many-to-many: replaces the 5 duplicated Vendors{CAT}.dat files (D3)
CREATE TABLE category_vendor (
  category_code  TEXT    NOT NULL REFERENCES category(code),
  vendor_id      INTEGER NOT NULL REFERENCES vendor(vendor_id),
  preference     INTEGER NOT NULL,        -- line order in the legacy file
  PRIMARY KEY (category_code, vendor_id)
);

CREATE TABLE product (
  product_id         TEXT PRIMARY KEY,                       -- e.g. CLO/1
  category_code      TEXT NOT NULL REFERENCES category(code), -- explicit FK instead of splitting the ID (D4)
  name               TEXT NOT NULL,
  description        TEXT,
  quantity           INTEGER NOT NULL CHECK (quantity >= 0),
  price              NUMERIC NOT NULL CHECK (price >= 0),     -- 2 decimal places (D1)
  barcode            TEXT NOT NULL UNIQUE,
  reorder_threshold  INTEGER NOT NULL CHECK (reorder_threshold >= 0),
  reorder_quantity   INTEGER NOT NULL CHECK (reorder_quantity > 0)
);

CREATE TABLE member (
  member_id       TEXT PRIMARY KEY,
  name            TEXT NOT NULL,
  loyalty_points  INTEGER NOT NULL DEFAULT 0 CHECK (loyalty_points >= 0),
  has_purchased   INTEGER NOT NULL DEFAULT 0 CHECK (has_purchased IN (0,1))  -- replaces -1 sentinel (D2)
);

CREATE TABLE discount (
  code         TEXT PRIMARY KEY,
  description  TEXT NOT NULL,
  start_date   TEXT,                       -- NULL = always (was "ALWAYS")
  period_days  INTEGER CHECK (period_days > 0), -- NULL = always
  percent      INTEGER NOT NULL CHECK (percent BETWEEN 1 AND 100),
  audience     TEXT NOT NULL CHECK (audience IN ('MEMBER','ALL'))  -- was M / A
);

CREATE TABLE sales_transaction (
  transaction_id  INTEGER PRIMARY KEY,
  member_id       TEXT REFERENCES member(member_id),  -- NULL = public customer (was "PUBLIC")
  sale_date       TEXT NOT NULL
);

CREATE TABLE transaction_item (
  transaction_id  INTEGER NOT NULL REFERENCES sales_transaction(transaction_id),
  product_id      TEXT    NOT NULL REFERENCES product(product_id),
  quantity        INTEGER NOT NULL CHECK (quantity > 0),
  unit_price      NUMERIC,                -- legacy kept no price (D5); filled from current product price
  PRIMARY KEY (transaction_id, product_id)
);
