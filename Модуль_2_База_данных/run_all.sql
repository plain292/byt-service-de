-- =====================================================================
-- ИС «Учёт заявок на ремонт бытовой техники» (ООО «БытСервис»)
-- Модуль 2. Шаг 1: создание базы данных и таблиц (MySQL 8.0)
-- Приведение к 3НФ, ссылочная целостность, единый стиль имён:
--   таблицы — snake_case, множественное число; внешние ключи — <сущность>_id.
-- =====================================================================

DROP DATABASE IF EXISTS byt_service;
CREATE DATABASE byt_service CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE byt_service;

-- ---------- Справочники ----------

CREATE TABLE user_roles (
    id   INT         NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_user_roles_name (name)
);

CREATE TABLE request_statuses (
    id   INT         NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_request_statuses_name (name)
);

CREATE TABLE home_tech_types (
    id   INT         NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_home_tech_types_name (name)
);

-- Модель однозначно определяет вид техники, поэтому вид хранится у модели,
-- а не в заявке (иначе нарушится 3НФ: вид зависел бы от модели, а не от заявки).
CREATE TABLE home_tech_models (
    id                INT          NOT NULL AUTO_INCREMENT,
    name              VARCHAR(150) NOT NULL,
    home_tech_type_id INT          NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_home_tech_models_name (name),
    CONSTRAINT fk_home_tech_models_type
        FOREIGN KEY (home_tech_type_id) REFERENCES home_tech_types (id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- ---------- Пользователи ----------
-- Клиенты, операторы, мастера и менеджеры — одна сущность с ролью.
-- Пароль хранится только в виде хеша SHA-256.

CREATE TABLE users (
    id            INT          NOT NULL,
    full_name     VARCHAR(150) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    login         VARCHAR(50)  NOT NULL,
    password_hash CHAR(64)     NOT NULL,
    user_role_id  INT          NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_login (login),
    CONSTRAINT fk_users_role
        FOREIGN KEY (user_role_id) REFERENCES user_roles (id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- ---------- Заявки ----------
-- Нельзя удалить клиента, у которого есть заявки (RESTRICT).
-- При удалении мастера заявка остаётся без исполнителя (SET NULL).

CREATE TABLE requests (
    id                   INT          NOT NULL,
    start_date           DATE         NOT NULL,
    home_tech_model_id   INT          NOT NULL,
    problem_description  VARCHAR(500) NOT NULL,
    request_status_id    INT          NOT NULL,
    completion_date      DATE         NULL,
    master_id            INT          NULL,
    client_id            INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_requests_model
        FOREIGN KEY (home_tech_model_id) REFERENCES home_tech_models (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_requests_status
        FOREIGN KEY (request_status_id) REFERENCES request_statuses (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_requests_master
        FOREIGN KEY (master_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE SET NULL,
    CONSTRAINT fk_requests_client
        FOREIGN KEY (client_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT ck_requests_dates
        CHECK (completion_date IS NULL OR completion_date >= start_date)
);

-- Заказанные запчасти и материалы: у заявки их может быть несколько.
-- Запчасти удаляются вместе с заявкой (CASCADE).

CREATE TABLE request_parts (
    id         INT          NOT NULL AUTO_INCREMENT,
    request_id INT          NOT NULL,
    part_name  VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_request_parts_request
        FOREIGN KEY (request_id) REFERENCES requests (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

-- Комментарии мастеров к заявкам. Комментарии удаляются вместе с заявкой.

CREATE TABLE comments (
    id         INT           NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    master_id  INT           NOT NULL,
    request_id INT           NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_comments_master
        FOREIGN KEY (master_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_comments_request
        FOREIGN KEY (request_id) REFERENCES requests (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX ix_requests_status ON requests (request_status_id);
CREATE INDEX ix_requests_master ON requests (master_id);
CREATE INDEX ix_requests_client ON requests (client_id);
CREATE INDEX ix_comments_request ON comments (request_id);

-- ---------- Контроль ролей на уровне БД ----------
-- Исполнитель заявки должен быть мастером, заказчик — клиентом.

DELIMITER $$

CREATE TRIGGER trg_requests_check_roles_ins
BEFORE INSERT ON requests
FOR EACH ROW
BEGIN
    IF NEW.master_id IS NOT NULL AND
       (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id
         WHERE u.id = NEW.master_id) <> 'Мастер' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Исполнителем заявки может быть только пользователь с ролью Мастер';
    END IF;
    IF (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id
         WHERE u.id = NEW.client_id) <> 'Заказчик' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Заказчиком заявки может быть только пользователь с ролью Заказчик';
    END IF;
END$$

CREATE TRIGGER trg_requests_check_roles_upd
BEFORE UPDATE ON requests
FOR EACH ROW
BEGIN
    IF NEW.master_id IS NOT NULL AND
       (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id
         WHERE u.id = NEW.master_id) <> 'Мастер' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Исполнителем заявки может быть только пользователь с ролью Мастер';
    END IF;
END$$

DELIMITER ;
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
-- =====================================================================
-- Модуль 2. Шаг 3: представления, запросы и отчёты (MySQL 8.0)
-- Запросы соответствуют п. 2.3 и 2.5 технического задания.
-- =====================================================================

USE byt_service;

-- ---------- Представления ----------

CREATE OR REPLACE VIEW v_requests_full AS
SELECT rq.id                   AS request_id,
       rq.start_date           AS start_date,
       tt.name                 AS home_tech_type,
       tm.name                 AS home_tech_model,
       rq.problem_description  AS problem_description,
       st.name                 AS request_status,
       rq.completion_date      AS completion_date,
       ms.full_name            AS master_name,
       cl.full_name            AS client_name,
       cl.phone                AS client_phone,
       (SELECT GROUP_CONCAT(rp.part_name SEPARATOR '; ')
          FROM request_parts rp
         WHERE rp.request_id = rq.id) AS repair_parts
  FROM requests         rq
  JOIN home_tech_models tm ON tm.id = rq.home_tech_model_id
  JOIN home_tech_types  tt ON tt.id = tm.home_tech_type_id
  JOIN request_statuses st ON st.id = rq.request_status_id
  JOIN users            cl ON cl.id = rq.client_id
  LEFT JOIN users       ms ON ms.id = rq.master_id;

-- Представление для заказчика: без телефона мастера и без служебных полей
CREATE OR REPLACE VIEW v_client_requests AS
SELECT rq.id                  AS request_id,
       rq.client_id           AS client_id,
       rq.start_date          AS start_date,
       tt.name                AS home_tech_type,
       tm.name                AS home_tech_model,
       rq.problem_description AS problem_description,
       st.name                AS request_status,
       rq.completion_date     AS completion_date,
       ms.full_name           AS master_name
  FROM requests         rq
  JOIN home_tech_models tm ON tm.id = rq.home_tech_model_id
  JOIN home_tech_types  tt ON tt.id = tm.home_tech_type_id
  JOIN request_statuses st ON st.id = rq.request_status_id
  LEFT JOIN users       ms ON ms.id = rq.master_id;

-- ---------- Процедура поиска заявок (п. 2.3: по номеру или по параметрам) ----------
-- Любой параметр можно передать как NULL — тогда по нему фильтрации нет.

DROP PROCEDURE IF EXISTS sp_search_requests;

DELIMITER $$

CREATE PROCEDURE sp_search_requests(
    IN p_request_id INT,
    IN p_status     VARCHAR(50),
    IN p_text       VARCHAR(100)
)
BEGIN
    SELECT *
      FROM v_requests_full
     WHERE (p_request_id IS NULL OR request_id = p_request_id)
       AND (p_status IS NULL OR request_status = p_status)
       AND (p_text IS NULL OR CONCAT_WS(' ', home_tech_type, home_tech_model,
                                        problem_description, client_name)
                              LIKE CONCAT('%', p_text, '%'))
     ORDER BY request_id;
END$$

DELIMITER ;

-- ---------- Запросы и отчёты ----------

-- 1. Список всех заявок
SELECT * FROM v_requests_full ORDER BY request_id;

-- 2. Количество выполненных заявок
SELECT COUNT(*) AS completed_requests
  FROM requests rq
  JOIN request_statuses st ON st.id = rq.request_status_id
 WHERE st.name = 'Готова к выдаче';

-- 3. Среднее время выполнения заявки, дней
SELECT ROUND(AVG(DATEDIFF(completion_date, start_date)), 1) AS avg_repair_days
  FROM requests
 WHERE completion_date IS NOT NULL;

-- 4. Статистика по видам техники: всего, выполнено, среднее время
SELECT tt.name AS home_tech_type,
       COUNT(*) AS total_requests,
       SUM(rq.completion_date IS NOT NULL) AS completed_requests,
       ROUND(AVG(DATEDIFF(rq.completion_date, rq.start_date)), 1) AS avg_repair_days
  FROM requests         rq
  JOIN home_tech_models tm ON tm.id = rq.home_tech_model_id
  JOIN home_tech_types  tt ON tt.id = tm.home_tech_type_id
 GROUP BY tt.name
 ORDER BY total_requests DESC, tt.name;

-- 5. Статистика по типам неисправностей (по описанию проблемы)
SELECT problem_description AS fault_type,
       COUNT(*) AS requests_count
  FROM requests
 GROUP BY problem_description
 ORDER BY requests_count DESC, problem_description;

-- 6. Статистика по статусам
SELECT st.name AS request_status,
       COUNT(rq.id) AS requests_count
  FROM request_statuses st
  LEFT JOIN requests rq ON rq.request_status_id = st.id
 GROUP BY st.id, st.name
 ORDER BY st.id;

-- 7. Загрузка мастеров: сколько заявок ведёт каждый мастер
SELECT u.full_name AS master_name,
       COUNT(rq.id) AS requests_count,
       SUM(rq.completion_date IS NOT NULL) AS completed_requests
  FROM users u
  JOIN user_roles ur ON ur.id = u.user_role_id AND ur.name = 'Мастер'
  LEFT JOIN requests rq ON rq.master_id = u.id
 GROUP BY u.id, u.full_name
 ORDER BY requests_count DESC, u.full_name;

-- 8. Заявки без назначенного мастера
SELECT request_id, start_date, home_tech_type, home_tech_model, problem_description
  FROM v_requests_full
 WHERE master_name IS NULL
 ORDER BY request_id;

-- 9. Комментарии мастеров к заявкам
SELECT c.request_id, tm.name AS home_tech_model, u.full_name AS master_name, c.message
  FROM comments c
  JOIN users u ON u.id = c.master_id
  JOIN requests rq ON rq.id = c.request_id
  JOIN home_tech_models tm ON tm.id = rq.home_tech_model_id
 ORDER BY c.request_id, c.id;

-- 10. Поиск: по номеру заявки и по параметрам
CALL sp_search_requests(7, NULL, NULL);
CALL sp_search_requests(NULL, 'Новая заявка', NULL);
CALL sp_search_requests(NULL, NULL, 'Холодильник');
-- =====================================================================
-- Модуль 2. Шаг 4: регистрация пользователей, группы и уровни доступа
--
-- Принцип регистрации: двухуровневый.
--  1) Пользователь приложения (клиент, оператор, мастер, менеджер) регистрируется
--     записью в таблице users: логин, пароль (хранится хеш SHA-256) и роль.
--     После входа приложение даёт ему только функции его роли.
--  2) Приложение подключается к MySQL под служебной учётной записью,
--     соответствующей роли пользователя (svc_*), у которой есть только
--     права этой роли. Так ограничение действует и на стороне СУБД.
--
-- Группы пользователей = роли MySQL: role_admin, role_manager, role_operator,
-- role_master, role_client.
-- =====================================================================

USE byt_service;

DROP ROLE IF EXISTS 'role_admin', 'role_manager', 'role_operator', 'role_master', 'role_client';
CREATE ROLE 'role_admin', 'role_manager', 'role_operator', 'role_master', 'role_client';

-- ---------- Администратор: полный доступ к базе ----------
GRANT ALL PRIVILEGES ON byt_service.* TO 'role_admin';

-- ---------- Менеджер: видит всё, управляет заявками и исполнителями ----------
GRANT SELECT ON byt_service.* TO 'role_manager';
GRANT INSERT, UPDATE ON byt_service.requests TO 'role_manager';
GRANT INSERT, UPDATE ON byt_service.request_parts TO 'role_manager';
GRANT INSERT ON byt_service.comments TO 'role_manager';
GRANT EXECUTE ON PROCEDURE byt_service.sp_search_requests TO 'role_manager';

-- ---------- Оператор: регистрирует и редактирует заявки, регистрирует клиентов ----------
GRANT SELECT ON byt_service.requests         TO 'role_operator';
GRANT SELECT ON byt_service.request_parts    TO 'role_operator';
GRANT SELECT ON byt_service.comments         TO 'role_operator';
GRANT SELECT ON byt_service.request_statuses TO 'role_operator';
GRANT SELECT ON byt_service.home_tech_types  TO 'role_operator';
GRANT SELECT ON byt_service.user_roles       TO 'role_operator';
GRANT SELECT ON byt_service.v_requests_full  TO 'role_operator';
GRANT SELECT, INSERT ON byt_service.home_tech_models TO 'role_operator';
GRANT INSERT, UPDATE (problem_description, request_status_id, master_id, home_tech_model_id)
    ON byt_service.requests TO 'role_operator';
GRANT SELECT (id, full_name, phone, user_role_id) ON byt_service.users TO 'role_operator';
GRANT INSERT ON byt_service.users TO 'role_operator';
GRANT EXECUTE ON PROCEDURE byt_service.sp_search_requests TO 'role_operator';

-- ---------- Мастер: меняет этап ремонта, пишет комментарии и запчасти ----------
GRANT SELECT ON byt_service.requests         TO 'role_master';
GRANT SELECT ON byt_service.request_statuses TO 'role_master';
GRANT SELECT ON byt_service.home_tech_types  TO 'role_master';
GRANT SELECT ON byt_service.home_tech_models TO 'role_master';
GRANT SELECT ON byt_service.v_requests_full  TO 'role_master';
GRANT UPDATE (request_status_id, completion_date) ON byt_service.requests TO 'role_master';
GRANT SELECT, INSERT ON byt_service.comments TO 'role_master';
GRANT SELECT, INSERT, UPDATE ON byt_service.request_parts TO 'role_master';
GRANT SELECT (id, full_name) ON byt_service.users TO 'role_master';

-- ---------- Заказчик: подаёт заявку, видит и правит только описание своих заявок ----------
-- Отбор «только свои заявки» делает приложение по client_id из v_client_requests.
GRANT SELECT ON byt_service.v_client_requests TO 'role_client';
GRANT SELECT ON byt_service.home_tech_types   TO 'role_client';
GRANT SELECT ON byt_service.home_tech_models  TO 'role_client';
GRANT SELECT ON byt_service.request_statuses  TO 'role_client';
GRANT INSERT ON byt_service.requests TO 'role_client';
GRANT UPDATE (problem_description) ON byt_service.requests TO 'role_client';

-- ---------- Служебные учётные записи приложения ----------
DROP USER IF EXISTS 'svc_admin'@'localhost', 'svc_manager'@'localhost',
                    'svc_operator'@'localhost', 'svc_master'@'localhost', 'svc_client'@'localhost';

CREATE USER 'svc_admin'@'localhost'    IDENTIFIED BY 'Adm!n2024_bs';
CREATE USER 'svc_manager'@'localhost'  IDENTIFIED BY 'Mngr!2024_bs';
CREATE USER 'svc_operator'@'localhost' IDENTIFIED BY 'Oper!2024_bs';
CREATE USER 'svc_master'@'localhost'   IDENTIFIED BY 'Mstr!2024_bs';
CREATE USER 'svc_client'@'localhost'   IDENTIFIED BY 'Clnt!2024_bs';

GRANT 'role_admin'    TO 'svc_admin'@'localhost';
GRANT 'role_manager'  TO 'svc_manager'@'localhost';
GRANT 'role_operator' TO 'svc_operator'@'localhost';
GRANT 'role_master'   TO 'svc_master'@'localhost';
GRANT 'role_client'   TO 'svc_client'@'localhost';

SET DEFAULT ROLE 'role_admin'    TO 'svc_admin'@'localhost';
SET DEFAULT ROLE 'role_manager'  TO 'svc_manager'@'localhost';
SET DEFAULT ROLE 'role_operator' TO 'svc_operator'@'localhost';
SET DEFAULT ROLE 'role_master'   TO 'svc_master'@'localhost';
SET DEFAULT ROLE 'role_client'   TO 'svc_client'@'localhost';

-- Проверка выданных прав
SHOW GRANTS FOR 'role_master';
SHOW GRANTS FOR 'role_client';
