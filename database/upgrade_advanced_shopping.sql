USE easyshop;

CREATE TABLE IF NOT EXISTS return_requests (
                                               return_id INT NOT NULL AUTO_INCREMENT,
                                               order_line_item_id INT NOT NULL,
                                               reason VARCHAR(500) NOT NULL,
    request_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    refund_amount DECIMAL(20, 2) NULL,
    refunded_at DATETIME NULL,
    reviewed_at DATETIME NULL,
    notification_read_at DATETIME NULL,

    PRIMARY KEY (return_id),

    -- Connect each return request to a purchased item
    FOREIGN KEY (order_line_item_id)
    REFERENCES order_line_items(order_line_item_id),

    -- Prevent duplicate return requests for the same order item
    UNIQUE (order_line_item_id)
    );
-- Store customer requests for out-of-stock product notifications
CREATE TABLE IF NOT EXISTS stock_alerts (
                                            alert_id INT NOT NULL AUTO_INCREMENT,
                                            user_id INT NOT NULL,
                                            product_id INT NOT NULL,
                                            created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                            available_at DATETIME DEFAULT NULL,

                                            PRIMARY KEY (alert_id),

    FOREIGN KEY (user_id)
    REFERENCES users(user_id) ON DELETE CASCADE,

    FOREIGN KEY (product_id)
    REFERENCES products(product_id) ON DELETE CASCADE,

    -- Prevent duplicate notifications for the same customer and product
    UNIQUE (user_id, product_id)
    );