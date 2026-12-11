CREATE DATABASE  IF NOT EXISTS `byt_service` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;
USE `byt_service`;
-- MySQL dump 10.13  Distrib 8.0.46, for macos15 (x86_64)
--
-- Host: localhost    Database: byt_service
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `comments`
--

DROP TABLE IF EXISTS `comments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `comments` (
  `id` int NOT NULL,
  `message` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `master_id` int NOT NULL,
  `request_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_comments_master` (`master_id`),
  KEY `ix_comments_request` (`request_id`),
  CONSTRAINT `fk_comments_master` FOREIGN KEY (`master_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_comments_request` FOREIGN KEY (`request_id`) REFERENCES `requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `comments`
--

LOCK TABLES `comments` WRITE;
/*!40000 ALTER TABLE `comments` DISABLE KEYS */;
INSERT INTO `comments` VALUES (1,'Интересная поломка',2,1),(2,'Очень странно, будем разбираться!',3,2),(3,'Скорее всего потребуется мотор обдува!',2,7),(4,'Интересная проблема',2,1),(5,'Очень странно, будем разбираться!',3,6);
/*!40000 ALTER TABLE `comments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `deadline_extensions`
--

DROP TABLE IF EXISTS `deadline_extensions`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `deadline_extensions` (
  `id` int NOT NULL AUTO_INCREMENT,
  `request_id` int NOT NULL,
  `old_date` date NOT NULL,
  `new_date` date NOT NULL,
  `client_agreed` tinyint(1) NOT NULL,
  `extended_by` int NOT NULL,
  `extended_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_extensions_request` (`request_id`),
  KEY `fk_extensions_author` (`extended_by`),
  CONSTRAINT `fk_extensions_author` FOREIGN KEY (`extended_by`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_extensions_request` FOREIGN KEY (`request_id`) REFERENCES `requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `ck_extension_agreed` CHECK ((`client_agreed` = 1)),
  CONSTRAINT `ck_extension_dates` CHECK ((`new_date` > `old_date`))
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `deadline_extensions`
--

LOCK TABLES `deadline_extensions` WRITE;
/*!40000 ALTER TABLE `deadline_extensions` DISABLE KEYS */;
INSERT INTO `deadline_extensions` VALUES (1,1,'2023-06-20','2023-07-10',1,11,'2026-12-03 11:40:08');
/*!40000 ALTER TABLE `deadline_extensions` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `home_tech_models`
--

DROP TABLE IF EXISTS `home_tech_models`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `home_tech_models` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `home_tech_type_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_home_tech_models_name` (`name`),
  KEY `fk_home_tech_models_type` (`home_tech_type_id`),
  CONSTRAINT `fk_home_tech_models_type` FOREIGN KEY (`home_tech_type_id`) REFERENCES `home_tech_types` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `home_tech_models`
--

LOCK TABLES `home_tech_models` WRITE;
/*!40000 ALTER TABLE `home_tech_models` DISABLE KEYS */;
INSERT INTO `home_tech_models` VALUES (1,'Ладомир ТА112 белый',1),(2,'Redmond RT-437 черный',2),(3,'Indesit DS 316 W белый',3),(4,'DEXP WM-F610NTMA/WW белый',4),(5,'Redmond RMC-M95 черный',5),(6,'Ладомир ТА113 чёрный',1),(7,'Indesit DS 314 W серый',3);
/*!40000 ALTER TABLE `home_tech_models` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `home_tech_types`
--

DROP TABLE IF EXISTS `home_tech_types`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `home_tech_types` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_home_tech_types_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `home_tech_types`
--

LOCK TABLES `home_tech_types` WRITE;
/*!40000 ALTER TABLE `home_tech_types` DISABLE KEYS */;
INSERT INTO `home_tech_types` VALUES (5,'Мультиварка'),(4,'Стиральная машина'),(2,'Тостер'),(1,'Фен'),(3,'Холодильник');
/*!40000 ALTER TABLE `home_tech_types` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `request_masters`
--

DROP TABLE IF EXISTS `request_masters`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `request_masters` (
  `id` int NOT NULL AUTO_INCREMENT,
  `request_id` int NOT NULL,
  `master_id` int NOT NULL,
  `attracted_by` int NOT NULL,
  `attracted_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_request_masters` (`request_id`,`master_id`),
  KEY `fk_request_masters_master` (`master_id`),
  KEY `fk_request_masters_author` (`attracted_by`),
  CONSTRAINT `fk_request_masters_author` FOREIGN KEY (`attracted_by`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_request_masters_master` FOREIGN KEY (`master_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_request_masters_request` FOREIGN KEY (`request_id`) REFERENCES `requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `request_masters`
--

LOCK TABLES `request_masters` WRITE;
/*!40000 ALTER TABLE `request_masters` DISABLE KEYS */;
INSERT INTO `request_masters` VALUES (1,2,10,11,'2026-12-03 11:40:08');
/*!40000 ALTER TABLE `request_masters` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `request_parts`
--

DROP TABLE IF EXISTS `request_parts`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `request_parts` (
  `id` int NOT NULL AUTO_INCREMENT,
  `request_id` int NOT NULL,
  `part_name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_request_parts_request` (`request_id`),
  CONSTRAINT `fk_request_parts_request` FOREIGN KEY (`request_id`) REFERENCES `requests` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `request_parts`
--

LOCK TABLES `request_parts` WRITE;
/*!40000 ALTER TABLE `request_parts` DISABLE KEYS */;
INSERT INTO `request_parts` VALUES (1,7,'Мотор обдува морозильной камеры холодильника');
/*!40000 ALTER TABLE `request_parts` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `request_statuses`
--

DROP TABLE IF EXISTS `request_statuses`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `request_statuses` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_request_statuses_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `request_statuses`
--

LOCK TABLES `request_statuses` WRITE;
/*!40000 ALTER TABLE `request_statuses` DISABLE KEYS */;
INSERT INTO `request_statuses` VALUES (2,'В процессе ремонта'),(4,'Готова к выдаче'),(1,'Новая заявка'),(3,'Ожидание запчастей');
/*!40000 ALTER TABLE `request_statuses` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `requests`
--

DROP TABLE IF EXISTS `requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `requests` (
  `id` int NOT NULL,
  `start_date` date NOT NULL,
  `home_tech_model_id` int NOT NULL,
  `problem_description` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `request_status_id` int NOT NULL,
  `completion_date` date DEFAULT NULL,
  `planned_date` date NOT NULL,
  `master_id` int DEFAULT NULL,
  `client_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fk_requests_model` (`home_tech_model_id`),
  KEY `ix_requests_status` (`request_status_id`),
  KEY `ix_requests_master` (`master_id`),
  KEY `ix_requests_client` (`client_id`),
  CONSTRAINT `fk_requests_client` FOREIGN KEY (`client_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_requests_master` FOREIGN KEY (`master_id`) REFERENCES `users` (`id`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_requests_model` FOREIGN KEY (`home_tech_model_id`) REFERENCES `home_tech_models` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_requests_status` FOREIGN KEY (`request_status_id`) REFERENCES `request_statuses` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `ck_requests_dates` CHECK (((`completion_date` is null) or (`completion_date` >= `start_date`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `requests`
--

LOCK TABLES `requests` WRITE;
/*!40000 ALTER TABLE `requests` DISABLE KEYS */;
INSERT INTO `requests` VALUES (1,'2023-06-06',1,'Перестал работать',2,NULL,'2023-07-10',2,7),(2,'2023-05-05',2,'Перестал работать',2,NULL,'2023-05-19',3,7),(3,'2022-07-07',3,'Не морозит одна из камер холодильника',4,'2023-01-01','2022-07-21',2,8),(4,'2023-08-02',4,'Перестали работать многие режимы стирки',1,NULL,'2023-08-16',NULL,8),(5,'2023-08-02',5,'Перестала включаться',1,NULL,'2023-08-16',NULL,9),(6,'2023-08-02',6,'Перестал работать',4,'2023-08-03','2023-08-16',2,7),(7,'2023-07-09',7,'Гудит, но не замораживает',4,'2023-08-03','2023-07-23',2,8);
/*!40000 ALTER TABLE `requests` ENABLE KEYS */;
UNLOCK TABLES;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
/*!50003 CREATE*/ /*!50017 DEFINER=`root`@`localhost`*/ /*!50003 TRIGGER `trg_requests_check_roles_ins` BEFORE INSERT ON `requests` FOR EACH ROW BEGIN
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
END */;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
/*!50003 CREATE*/ /*!50017 DEFINER=`root`@`localhost`*/ /*!50003 TRIGGER `trg_requests_check_roles_upd` BEFORE UPDATE ON `requests` FOR EACH ROW BEGIN
    IF NEW.master_id IS NOT NULL AND
       (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id
         WHERE u.id = NEW.master_id) <> 'Мастер' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Исполнителем заявки может быть только пользователь с ролью Мастер';
    END IF;
END */;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;

--
-- Table structure for table `user_roles`
--

DROP TABLE IF EXISTS `user_roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_roles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_roles_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_roles`
--

LOCK TABLES `user_roles` WRITE;
/*!40000 ALTER TABLE `user_roles` DISABLE KEYS */;
INSERT INTO `user_roles` VALUES (4,'Заказчик'),(2,'Мастер'),(1,'Менеджер'),(5,'Менеджер по качеству'),(3,'Оператор');
/*!40000 ALTER TABLE `user_roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` int NOT NULL,
  `full_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `login` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` char(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_role_id` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_login` (`login`),
  KEY `fk_users_role` (`user_role_id`),
  CONSTRAINT `fk_users_role` FOREIGN KEY (`user_role_id`) REFERENCES `user_roles` (`id`) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Трубин Никита Юрьевич','89210563128','kasoo','4813494d137e1631bba301d5acab6e7bb7aa74ce1185d456565ef51d737677b2',1),(2,'Мурашов Андрей Юрьевич','89535078985','murashov123','65e84be33532fb784c48129675f9eff3a682b27168c0ea744b2cf58ee02337c5',2),(3,'Степанов Андрей Викторович','89210673849','test1','1b4f0e9851971998e732078544c96b36c3d01cedf7caa332359d6f1d83567014',2),(4,'Перина Анастасия Денисовна','89990563748','perinaAD','fe909c1125c35845f3ed7885795f18468a30051a2c9d9118381140f56f446cc1',3),(5,'Мажитова Ксения Сергеевна','89994563847','krutiha1234567','c775e7b757ede630cd0aa1113bd102661ab38829ca52a6422ab782862f268646',3),(6,'Семенова Ясмина Марковна','89994563847','login1','e6c3da5b206634d7f3f3586d747ffdb36b5c675757b380c6a5fe5c570c714349',2),(7,'Баранова Эмилия Марковна','89994563841','login2','1ba3d16e9881959f8c9a9762854f72c6e6321cdd44358a10a4e939033117eab9',4),(8,'Егорова Алиса Платоновна','89994563842','login3','3acb59306ef6e660cf832d1d34c4fba3d88d616f0bb5c2a9e0f82d18ef6fc167',4),(9,'Титов Максим Иванович','89994563843','login4','a417b5dc3d06d15d91c6687e27fc1705ebc56b3b2d813abe03066e5643fe4e74',4),(10,'Иванов Марк Максимович','89994563844','login5','0eeac8171768d0cdef3a20fee6db4362d019c91e10662a6b55186336e1a42778',2),(11,'Громова Елена Сергеевна','89990001122','quality','acef2c15bcd349db900dffece73e1256e881c4416fc1f2d3a494640183490d9a',5);
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Temporary view structure for view `v_client_requests`
--

DROP TABLE IF EXISTS `v_client_requests`;
/*!50001 DROP VIEW IF EXISTS `v_client_requests`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `v_client_requests` AS SELECT 
 1 AS `request_id`,
 1 AS `client_id`,
 1 AS `start_date`,
 1 AS `home_tech_type`,
 1 AS `home_tech_model`,
 1 AS `problem_description`,
 1 AS `request_status`,
 1 AS `completion_date`,
 1 AS `master_name`*/;
SET character_set_client = @saved_cs_client;

--
-- Temporary view structure for view `v_requests_full`
--

DROP TABLE IF EXISTS `v_requests_full`;
/*!50001 DROP VIEW IF EXISTS `v_requests_full`*/;
SET @saved_cs_client     = @@character_set_client;
/*!50503 SET character_set_client = utf8mb4 */;
/*!50001 CREATE VIEW `v_requests_full` AS SELECT 
 1 AS `request_id`,
 1 AS `start_date`,
 1 AS `home_tech_type`,
 1 AS `home_tech_model`,
 1 AS `problem_description`,
 1 AS `request_status`,
 1 AS `completion_date`,
 1 AS `master_name`,
 1 AS `client_name`,
 1 AS `client_phone`,
 1 AS `repair_parts`*/;
SET character_set_client = @saved_cs_client;

--
-- Dumping routines for database 'byt_service'
--
/*!50003 DROP PROCEDURE IF EXISTS `sp_attract_master` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` PROCEDURE `sp_attract_master`(IN p_request_id INT, IN p_master_id INT, IN p_manager_id INT)
BEGIN
    IF (SELECT r.name FROM users u JOIN user_roles r ON r.id = u.user_role_id WHERE u.id = p_master_id) <> 'Мастер' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Привлечь можно только пользователя с ролью Мастер';
    END IF;
    INSERT INTO request_masters (request_id, master_id, attracted_by)
    VALUES (p_request_id, p_master_id, p_manager_id);
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP PROCEDURE IF EXISTS `sp_extend_deadline` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` PROCEDURE `sp_extend_deadline`(IN p_request_id INT, IN p_new_date DATE,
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
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;
/*!50003 DROP PROCEDURE IF EXISTS `sp_search_requests` */;
/*!50003 SET @saved_cs_client      = @@character_set_client */ ;
/*!50003 SET @saved_cs_results     = @@character_set_results */ ;
/*!50003 SET @saved_col_connection = @@collation_connection */ ;
/*!50003 SET character_set_client  = utf8mb4 */ ;
/*!50003 SET character_set_results = utf8mb4 */ ;
/*!50003 SET collation_connection  = utf8mb4_0900_ai_ci */ ;
/*!50003 SET @saved_sql_mode       = @@sql_mode */ ;
/*!50003 SET sql_mode              = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION' */ ;
DELIMITER ;;
CREATE DEFINER=`root`@`localhost` PROCEDURE `sp_search_requests`(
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
END ;;
DELIMITER ;
/*!50003 SET sql_mode              = @saved_sql_mode */ ;
/*!50003 SET character_set_client  = @saved_cs_client */ ;
/*!50003 SET character_set_results = @saved_cs_results */ ;
/*!50003 SET collation_connection  = @saved_col_connection */ ;

--
-- Final view structure for view `v_client_requests`
--

/*!50001 DROP VIEW IF EXISTS `v_client_requests`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 DEFINER=`root`@`localhost` SQL SECURITY DEFINER */
/*!50001 VIEW `v_client_requests` AS select `rq`.`id` AS `request_id`,`rq`.`client_id` AS `client_id`,`rq`.`start_date` AS `start_date`,`tt`.`name` AS `home_tech_type`,`tm`.`name` AS `home_tech_model`,`rq`.`problem_description` AS `problem_description`,`st`.`name` AS `request_status`,`rq`.`completion_date` AS `completion_date`,`ms`.`full_name` AS `master_name` from ((((`requests` `rq` join `home_tech_models` `tm` on((`tm`.`id` = `rq`.`home_tech_model_id`))) join `home_tech_types` `tt` on((`tt`.`id` = `tm`.`home_tech_type_id`))) join `request_statuses` `st` on((`st`.`id` = `rq`.`request_status_id`))) left join `users` `ms` on((`ms`.`id` = `rq`.`master_id`))) */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;

--
-- Final view structure for view `v_requests_full`
--

/*!50001 DROP VIEW IF EXISTS `v_requests_full`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_0900_ai_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 DEFINER=`root`@`localhost` SQL SECURITY DEFINER */
/*!50001 VIEW `v_requests_full` AS select `rq`.`id` AS `request_id`,`rq`.`start_date` AS `start_date`,`tt`.`name` AS `home_tech_type`,`tm`.`name` AS `home_tech_model`,`rq`.`problem_description` AS `problem_description`,`st`.`name` AS `request_status`,`rq`.`completion_date` AS `completion_date`,`ms`.`full_name` AS `master_name`,`cl`.`full_name` AS `client_name`,`cl`.`phone` AS `client_phone`,(select group_concat(`rp`.`part_name` separator '; ') from `request_parts` `rp` where (`rp`.`request_id` = `rq`.`id`)) AS `repair_parts` from (((((`requests` `rq` join `home_tech_models` `tm` on((`tm`.`id` = `rq`.`home_tech_model_id`))) join `home_tech_types` `tt` on((`tt`.`id` = `tm`.`home_tech_type_id`))) join `request_statuses` `st` on((`st`.`id` = `rq`.`request_status_id`))) join `users` `cl` on((`cl`.`id` = `rq`.`client_id`))) left join `users` `ms` on((`ms`.`id` = `rq`.`master_id`))) */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-03 11:41:08
