insert into wallets (customer_name, balance) values
    ('Nguyen Van A', 2000000.00),
    ('Tran Thi B', 950000.00);

insert into vendors (name, revenue) values
    ('Rikkei Books', 0),
    ('Rikkei Gadget', 0),
    ('Rikkei Home', 0);

insert into products (name, vendor_id, price, stock, active) values
    ('Java Core Mastery', 1, 180000.00, 12, true),
    ('Spring Transaction Deep Dive', 1, 250000.00, 5, true),
    ('Mechanical Keyboard RK84', 2, 1250000.00, 3, true),
    ('Wireless Mouse Silent Pro', 2, 320000.00, 9, true),
    ('Smart Desk Lamp', 3, 410000.00, 4, true),
    ('Standing Desk Mini', 3, 2250000.00, 2, true);
