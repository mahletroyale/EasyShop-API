USE easyshop;

CREATE TABLE IF NOT EXISTS return_requests (
                                               return_id INT NOT NULL AUTO_INCREMENT,
                                               order_line_item_id INT NOT NULL,
                                               reason VARCHAR(500) NOT NULL,
    request_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    PRIMARY KEY (return_id),

    -- Connect each return request to a purchased item
    FOREIGN KEY (order_line_item_id)
    REFERENCES order_line_items(order_line_item_id),

    -- Prevent duplicate return requests for the same order item
    UNIQUE (order_line_item_id)
    );