-- =====================================================================
-- Модуль 3. Роль «Менеджер по качеству» (Прил. 3 к ТЗ)
-- Возможности: привлекать мастера к ремонту; продлевать срок заявки
-- с согласованием клиента.
-- =====================================================================
USE byt_service;
SET SQL_SAFE_UPDATES = 0;

-- 1. Новая роль пользователя и новый пользователь
INSERT INTO user_roles (name) VALUES ('Менеджер по качеству');

INSERT INTO users (id, full_name, phone, login, password_hash, user_role_id)
SELECT 11, 'Громова Елена Сергеевна', '89990001122', 'quality', SHA2('quality', 256), id
  FROM user_roles WHERE name = 'Менеджер по качеству';

-- 2. Плановый срок заявки
ALTER TABLE requests ADD COLUMN planned_date DATE NULL AFTER completion_date;
UPDATE requests SET planned_date = DATE_ADD(start_date, INTERVAL 14 DAY);
ALTER TABLE requests MODIFY planned_date DATE NOT NULL;

-- 3. Дополнительные мастера заявки («привлечь мастера»)
CREATE TABLE request_masters (
    id          INT NOT NULL AUTO_INCREMENT,
    request_id  INT NOT NULL,
    master_id   INT NOT NULL,
    attracted_by INT NOT NULL,
    attracted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_request_masters (request_id, master_id),
    CONSTRAINT fk_request_masters_request FOREIGN KEY (request_id) REFERENCES requests (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_request_masters_master FOREIGN KEY (master_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_request_masters_author FOREIGN KEY (attracted_by) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 4. Продление срока: фиксируется согласие клиента
CREATE TABLE deadline_extensions (
    id           INT NOT NULL AUTO_INCREMENT,
    request_id   INT NOT NULL,
    old_date     DATE NOT NULL,
    new_date     DATE NOT NULL,
    client_agreed TINYINT(1) NOT NULL,
    extended_by  INT NOT NULL,
    extended_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT ck_extension_dates CHECK (new_date > old_date),
    CONSTRAINT ck_extension_agreed CHECK (client_agreed = 1),
    CONSTRAINT fk_extensions_request FOREIGN KEY (request_id) REFERENCES requests (id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_extensions_author FOREIGN KEY (extended_by) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE RESTRICT
);

-- 5. Процедуры функций менеджера по качеству
DROP PROCEDURE IF EXISTS sp_attract_master;
DROP PROCEDURE IF EXISTS sp_extend_deadline;

DELIMITER $$

CREATE PROCEDURE sp_attract_master(IN p_request_id INT, IN p_master_id INT, IN p_manager_id INT)
BEGIN
    IF (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id WHERE u.id = p_master_id) <> 'Мастер' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Привлечь можно только пользователя с ролью Мастер';
    END IF;
    INSERT INTO request_masters (request_id, master_id, attracted_by)
    VALUES (p_request_id, p_master_id, p_manager_id);
END$$

CREATE PROCEDURE sp_extend_deadline(IN p_request_id INT, IN p_new_date DATE,
                                    IN p_client_agreed TINYINT, IN p_manager_id INT)
BEGIN
    DECLARE v_old DATE;
    IF p_client_agreed <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Срок можно продлить только с согласия клиента';
    END IF;
    SELECT planned_date INTO v_old FROM requests WHERE id = p_request_id;
    INSERT INTO deadline_extensions (request_id, old_date, new_date, client_agreed, extended_by)
    VALUES (p_request_id, v_old, p_new_date, p_client_agreed, p_manager_id);
    UPDATE requests SET planned_date = p_new_date WHERE id = p_request_id;
END$$

DELIMITER ;

-- 6. Права роли и служебная учётная запись
CREATE ROLE IF NOT EXISTS 'role_quality';
GRANT SELECT ON byt_service.* TO 'role_quality';
GRANT INSERT ON byt_service.comments TO 'role_quality';
GRANT INSERT ON byt_service.request_masters TO 'role_quality';
GRANT INSERT ON byt_service.deadline_extensions TO 'role_quality';
GRANT UPDATE (planned_date) ON byt_service.requests TO 'role_quality';
GRANT EXECUTE ON PROCEDURE byt_service.sp_attract_master TO 'role_quality';
GRANT EXECUTE ON PROCEDURE byt_service.sp_extend_deadline TO 'role_quality';
GRANT EXECUTE ON PROCEDURE byt_service.sp_search_requests TO 'role_quality';

DROP USER IF EXISTS 'svc_quality'@'localhost';
CREATE USER 'svc_quality'@'localhost' IDENTIFIED BY 'Qlty!2024_bs';
GRANT 'role_quality' TO 'svc_quality'@'localhost';
SET DEFAULT ROLE 'role_quality' TO 'svc_quality'@'localhost';

-- 7. Проверка работы функций (выполнять вручную в Workbench; в Docker не запускается,
--    чтобы начальные данные остались такими же, как в файлах задания)
-- CALL sp_attract_master(2, 10, 11);
-- CALL sp_extend_deadline(1, '2023-07-10', 1, 11);
-- SELECT rm.request_id, u.full_name AS attracted_master FROM request_masters rm JOIN users u ON u.id = rm.master_id;
-- SELECT request_id, old_date, new_date, client_agreed FROM deadline_extensions;
