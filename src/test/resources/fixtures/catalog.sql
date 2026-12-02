INSERT INTO categories (id, slug, name, sort_order) VALUES (1, 'iphone', 'iPhone', 1), (2, 'am-thanh', 'Âm thanh', 2);

INSERT INTO products (id, category_id, slug, name, status, min_price, created_at, updated_at) VALUES
 (1, 1, 'ip-a',     'iPhone A',     'ACTIVE', 20000000, '2026-12-02 03:00:00.000000', '2026-12-02 03:00:00.000000'),
 (2, 1, 'ip-b',     'iPhone B',     'ACTIVE', 10000000, '2026-12-01 03:00:00.000000', '2026-12-01 03:00:00.000000'),
 (3, 1, 'ip-draft', 'iPhone Draft', 'DRAFT',   1000000, '2026-11-30 03:00:00.000000', '2026-11-30 03:00:00.000000'),
 (4, 2, 'loa-x',    'Loa X',        'ACTIVE',  5000000, '2026-11-29 03:00:00.000000', '2026-11-29 03:00:00.000000');

INSERT INTO product_variants (id, product_id, sku, color_name, storage, price, compare_at_price, stock, active) VALUES
 (1, 1, 'IPA-1',  'Đen',   '256GB', 20000000, 25000000, 3, TRUE),
 (2, 1, 'IPA-2',  'Trắng', '128GB', 15000000, NULL,     9, FALSE),
 (3, 2, 'IPB-1',  'Đen',   '128GB', 10000000, NULL,     0, TRUE),
 (4, 3, 'IPD-1',  'Đen',   '128GB',  1000000, NULL,     9, TRUE),
 (5, 4, 'LOAX-1', NULL,    NULL,     5000000, NULL,     5, TRUE);

INSERT INTO product_images (id, product_id, url, alt, sort_order) VALUES
 (1, 1, 'https://img/ip-a-1.jpg', 'ip-a 1', 0),
 (2, 1, 'https://img/ip-a-2.jpg', 'ip-a 2', 1),
 (3, 2, 'https://img/ip-b.jpg', 'ip-b', 0),
 (4, 3, 'https://img/ip-draft.jpg', 'ip-draft', 0),
 (5, 4, 'https://img/loa-x.jpg', 'loa-x', 0);
