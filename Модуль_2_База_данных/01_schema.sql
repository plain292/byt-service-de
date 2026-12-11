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
