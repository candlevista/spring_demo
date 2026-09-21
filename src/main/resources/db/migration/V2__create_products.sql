-- 商品表。详情以这张表为准；搜索索引进 Elasticsearch 的 demo_products。
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    price DECIMAL(10, 2) NOT NULL
);
