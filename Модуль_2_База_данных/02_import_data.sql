-- =====================================================================
-- Модуль 2. Шаг 2: импорт данных из файлов заказчика (папка B1_import_БытСервис)
-- Источники: inputDataUsers.csv, inputDataRequests.csv, inputDataComments.csv
-- Значение null из файлов превращается в NULL, пустые поля — тоже в NULL.
-- =====================================================================

USE byt_service;

-- Справочник ролей (порядок — по первому появлению в файле)
INSERT INTO user_roles (name) VALUES
    ('Менеджер'),
    ('Мастер'),
    ('Оператор'),
    ('Заказчик');

-- Справочник статусов: три статуса из файла и «Ожидание запчастей» из п. 2.2 ТЗ
INSERT INTO request_statuses (name) VALUES
    ('Новая заявка'),
    ('В процессе ремонта'),
    ('Ожидание запчастей'),
    ('Готова к выдаче');

INSERT INTO home_tech_types (name) VALUES
    ('Фен'),
    ('Тостер'),
    ('Холодильник'),
    ('Стиральная машина'),
    ('Мультиварка');

INSERT INTO home_tech_models (name, home_tech_type_id) VALUES
    ('Ладомир ТА112 белый', (SELECT id FROM home_tech_types WHERE name = 'Фен')),
    ('Redmond RT-437 черный', (SELECT id FROM home_tech_types WHERE name = 'Тостер')),
    ('Indesit DS 316 W белый', (SELECT id FROM home_tech_types WHERE name = 'Холодильник')),
    ('DEXP WM-F610NTMA/WW белый', (SELECT id FROM home_tech_types WHERE name = 'Стиральная машина')),
    ('Redmond RMC-M95 черный', (SELECT id FROM home_tech_types WHERE name = 'Мультиварка')),
    ('Ладомир ТА113 чёрный', (SELECT id FROM home_tech_types WHERE name = 'Фен')),
    ('Indesit DS 314 W серый', (SELECT id FROM home_tech_types WHERE name = 'Холодильник'));

-- Пользователи: пароль сохраняется как SHA-256
INSERT INTO users (id, full_name, phone, login, password_hash, user_role_id) VALUES
    (1, 'Трубин Никита Юрьевич', '89210563128', 'kasoo', SHA2('root', 256), (SELECT id FROM user_roles WHERE name = 'Менеджер')),
    (2, 'Мурашов Андрей Юрьевич', '89535078985', 'murashov123', SHA2('qwerty', 256), (SELECT id FROM user_roles WHERE name = 'Мастер')),
    (3, 'Степанов Андрей Викторович', '89210673849', 'test1', SHA2('test1', 256), (SELECT id FROM user_roles WHERE name = 'Мастер')),
    (4, 'Перина Анастасия Денисовна', '89990563748', 'perinaAD', SHA2('250519', 256), (SELECT id FROM user_roles WHERE name = 'Оператор')),
    (5, 'Мажитова Ксения Сергеевна', '89994563847', 'krutiha1234567', SHA2('1234567890', 256), (SELECT id FROM user_roles WHERE name = 'Оператор')),
    (6, 'Семенова Ясмина Марковна', '89994563847', 'login1', SHA2('pass1', 256), (SELECT id FROM user_roles WHERE name = 'Мастер')),
    (7, 'Баранова Эмилия Марковна', '89994563841', 'login2', SHA2('pass2', 256), (SELECT id FROM user_roles WHERE name = 'Заказчик')),
    (8, 'Егорова Алиса Платоновна', '89994563842', 'login3', SHA2('pass3', 256), (SELECT id FROM user_roles WHERE name = 'Заказчик')),
    (9, 'Титов Максим Иванович', '89994563843', 'login4', SHA2('pass4', 256), (SELECT id FROM user_roles WHERE name = 'Заказчик')),
    (10, 'Иванов Марк Максимович', '89994563844', 'login5', SHA2('pass5', 256), (SELECT id FROM user_roles WHERE name = 'Мастер'));

INSERT INTO requests (id, start_date, home_tech_model_id, problem_description, request_status_id, completion_date, master_id, client_id) VALUES
    (1, '2023-06-06', (SELECT id FROM home_tech_models WHERE name = 'Ладомир ТА112 белый'), 'Перестал работать', (SELECT id FROM request_statuses WHERE name = 'В процессе ремонта'), NULL, '2', 7),
    (2, '2023-05-05', (SELECT id FROM home_tech_models WHERE name = 'Redmond RT-437 черный'), 'Перестал работать', (SELECT id FROM request_statuses WHERE name = 'В процессе ремонта'), NULL, '3', 7),
    (3, '2022-07-07', (SELECT id FROM home_tech_models WHERE name = 'Indesit DS 316 W белый'), 'Не морозит одна из камер холодильника', (SELECT id FROM request_statuses WHERE name = 'Готова к выдаче'), '2023-01-01', '2', 8),
    (4, '2023-08-02', (SELECT id FROM home_tech_models WHERE name = 'DEXP WM-F610NTMA/WW белый'), 'Перестали работать многие режимы стирки', (SELECT id FROM request_statuses WHERE name = 'Новая заявка'), NULL, NULL, 8),
    (5, '2023-08-02', (SELECT id FROM home_tech_models WHERE name = 'Redmond RMC-M95 черный'), 'Перестала включаться', (SELECT id FROM request_statuses WHERE name = 'Новая заявка'), NULL, NULL, 9),
    (6, '2023-08-02', (SELECT id FROM home_tech_models WHERE name = 'Ладомир ТА113 чёрный'), 'Перестал работать', (SELECT id FROM request_statuses WHERE name = 'Готова к выдаче'), '2023-08-03', '2', 7),
    (7, '2023-07-09', (SELECT id FROM home_tech_models WHERE name = 'Indesit DS 314 W серый'), 'Гудит, но не замораживает', (SELECT id FROM request_statuses WHERE name = 'Готова к выдаче'), '2023-08-03', '2', 8);

-- Запчасти (поле repairParts)
INSERT INTO request_parts (request_id, part_name) VALUES
    (7, 'Мотор обдува морозильной камеры холодильника');

INSERT INTO comments (id, message, master_id, request_id) VALUES
    (1, 'Интересная поломка', 2, 1),
    (2, 'Очень странно, будем разбираться!', 3, 2),
    (3, 'Скорее всего потребуется мотор обдува!', 2, 7),
    (4, 'Интересная проблема', 2, 1),
    (5, 'Очень странно, будем разбираться!', 3, 6);

-- Контроль количества строк: ожидается 4, 4, 5, 7, 10, 7, 1, 5
SELECT 'user_roles' AS tbl, COUNT(*) AS cnt FROM user_roles
UNION ALL SELECT 'request_statuses', COUNT(*) FROM request_statuses
UNION ALL SELECT 'home_tech_types', COUNT(*) FROM home_tech_types
UNION ALL SELECT 'home_tech_models', COUNT(*) FROM home_tech_models
UNION ALL SELECT 'users', COUNT(*) FROM users
UNION ALL SELECT 'requests', COUNT(*) FROM requests
UNION ALL SELECT 'request_parts', COUNT(*) FROM request_parts
UNION ALL SELECT 'comments', COUNT(*) FROM comments;
