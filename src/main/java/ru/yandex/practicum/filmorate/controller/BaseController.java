package ru.yandex.practicum.filmorate.controller;

import java.util.Map;

public abstract class BaseController {

    /// Метод для генерации нового ID по коллекции, где ID - ключ
    /// Вернет 0, если коллекция пустая
    public int getNextId(Map<Integer, ?> collection) {
        int currentMaxId = collection.keySet()
                .stream()
                .mapToInt(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }

    /// Вернет true, если значение null или пустая строка
    public boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
