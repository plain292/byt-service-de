package bytservice.backend;

import java.time.LocalDate;

/** Проверка корректности вводимых данных. Возвращает текст ошибки или null, если данные верны. */
public class RequestValidator {
    public static final int MAX_TEXT_LENGTH = 500;

    public static String validateRequest(String techType, String techModel, String problem) {
        if (techType == null || techType.isBlank()) {
            return "Укажите вид бытовой техники.";
        }
        if (techModel == null || techModel.isBlank()) {
            return "Укажите модель бытовой техники.";
        }
        if (problem == null || problem.isBlank()) {
            return "Опишите проблему.";
        }
        if (problem.length() > MAX_TEXT_LENGTH) {
            return "Описание проблемы не должно быть длиннее " + MAX_TEXT_LENGTH + " символов.";
        }
        return null;
    }

    public static String validatePhone(String phone) {
        if (phone == null || !phone.matches("\\d{11}")) {
            return "Телефон должен состоять из 11 цифр, например 89991234567.";
        }
        return null;
    }

    public static String validateNewDeadline(LocalDate currentDeadline, LocalDate newDeadline) {
        if (newDeadline == null) {
            return "Введите дату в формате ГГГГ-ММ-ДД.";
        }
        if (!newDeadline.isAfter(currentDeadline)) {
            return "Новый срок должен быть позже текущего (" + currentDeadline + ").";
        }
        return null;
    }
}
