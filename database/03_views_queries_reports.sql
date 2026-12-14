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
