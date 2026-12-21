INSERT INTO destinations (id, name, active)
SELECT 'da-nang', 'Đà Nẵng', TRUE
WHERE NOT EXISTS (SELECT 1 FROM destinations WHERE id = 'da-nang');

INSERT INTO attractions (id, destination_id, name, interest, visit_minutes, estimated_cost_vnd, active)
SELECT 'museum', 'da-nang', 'Bảo tàng Đà Nẵng', 'Văn hóa', 60, 50000, TRUE
WHERE NOT EXISTS (SELECT 1 FROM attractions WHERE id = 'museum');

INSERT INTO attractions (id, destination_id, name, interest, visit_minutes, estimated_cost_vnd, active)
SELECT 'market', 'da-nang', 'Chợ Cồn', 'Ẩm thực', 45, 0, TRUE
WHERE NOT EXISTS (SELECT 1 FROM attractions WHERE id = 'market');

INSERT INTO attractions (id, destination_id, name, interest, visit_minutes, estimated_cost_vnd, active)
SELECT 'beach', 'da-nang', 'Bãi biển Mỹ Khê', 'Thiên nhiên', 60, 0, TRUE
WHERE NOT EXISTS (SELECT 1 FROM attractions WHERE id = 'beach');
