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
