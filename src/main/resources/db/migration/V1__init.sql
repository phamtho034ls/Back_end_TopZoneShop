CREATE TABLE categories (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  slug        VARCHAR(100)  NOT NULL,
  name        VARCHAR(150)  NOT NULL,
  description TEXT          NULL,
  image_url   VARCHAR(500)  NULL,
  banner_url  VARCHAR(500)  NULL,
  sort_order  INT           NOT NULL DEFAULT 0,
  created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE products (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  category_id      BIGINT        NOT NULL,
  slug             VARCHAR(200)  NOT NULL,
  name             VARCHAR(255)  NOT NULL,
  description      TEXT          NULL,
  meta_title       VARCHAR(70)   NULL,
  meta_description VARCHAR(170)  NULL,
  status           VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',   -- DRAFT | ACTIVE | ARCHIVED
  min_price        BIGINT        NULL,                       -- min(price) của biến thể active
  created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_products_slug UNIQUE (slug),
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
  INDEX idx_products_category_status (category_id, status),
  INDEX idx_products_status_price (status, min_price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_images (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT       NOT NULL,
  url        VARCHAR(500) NOT NULL,
  alt        VARCHAR(255) NULL,
  sort_order INT          NOT NULL DEFAULT 0,
  CONSTRAINT fk_images_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
  INDEX idx_images_product_order (product_id, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE product_variants (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id       BIGINT      NOT NULL,
  sku              VARCHAR(64) NOT NULL,
  color_name       VARCHAR(50) NULL,
  color_hex        CHAR(7)     NULL,
  storage          VARCHAR(20) NULL,
  price            BIGINT      NOT NULL,
  compare_at_price BIGINT      NULL,
  stock            INT         NOT NULL DEFAULT 0,
  active           BOOLEAN     NOT NULL DEFAULT TRUE,
  created_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at       DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_variants_sku UNIQUE (sku),
  CONSTRAINT fk_variants_product FOREIGN KEY (product_id) REFERENCES products (id) ON DELETE CASCADE,
  CONSTRAINT ck_variants_price CHECK (price >= 0),
  CONSTRAINT ck_variants_stock CHECK (stock >= 0),
  INDEX idx_variants_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  email         VARCHAR(255) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  full_name     VARCHAR(150) NOT NULL,
  role          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
  enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE orders (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  code             VARCHAR(20)   NOT NULL,
  customer_name    VARCHAR(150)  NOT NULL,
  customer_phone   VARCHAR(15)   NOT NULL,
  customer_email   VARCHAR(255)  NULL,
  delivery_method  VARCHAR(20)   NOT NULL,                  -- DELIVERY | PICKUP
  shipping_address VARCHAR(500)  NULL,
  note             VARCHAR(1000) NULL,
  status           VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
  total            BIGINT        NOT NULL,
  created_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at       DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CONSTRAINT uq_orders_code UNIQUE (code),
  INDEX idx_orders_phone (customer_phone),
  INDEX idx_orders_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id      BIGINT       NOT NULL,
  variant_id    BIGINT       NULL,
  product_name  VARCHAR(255) NOT NULL,
  variant_label VARCHAR(100) NULL,
  unit_price    BIGINT       NOT NULL,
  quantity      INT          NOT NULL,
  line_total    BIGINT       NOT NULL,
  CONSTRAINT fk_items_order   FOREIGN KEY (order_id)   REFERENCES orders (id) ON DELETE CASCADE,
  CONSTRAINT fk_items_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id) ON DELETE SET NULL,
  CONSTRAINT ck_items_quantity CHECK (quantity > 0),
  INDEX idx_items_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
