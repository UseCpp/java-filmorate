package ru.yandex.practicum.filmorate.controller;


import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.BadRequestException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/users")
public class UserController extends BaseController {

    private final Map<Integer, User> users = new HashMap<>();

    @GetMapping
    public Collection<User> allUsers() {
        return users.values();
    }

    @PostMapping
    public User addUser(@Valid @RequestBody User user) {
        validateUser(user, null);
        if (isBlank(user.getName())) {
            user.setName(user.getLogin());
        }
        user.setId(getNextId(users));
        users.put(user.getId(), user);
        log.info("Добавлен пользователь {}", user);
        return user;
    }

    private void validateUser(User user, @Nullable User oldUser) {
        if (user.getLogin().contains(" ")) {
            log.warn("Указан логин с пробелами для {}", user);
            throw new BadRequestException("Логин не должен содержать пробелы");
        }

        if (oldUser == null || !oldUser.getEmail().equals(user.getEmail())) {
            boolean alreadyExistedEmail = users.values()
                    .stream()
                    .map(User::getEmail)
                    .anyMatch(email -> email.equals(user.getEmail()));

            if (alreadyExistedEmail) {
                log.warn("Получен запрос с почтой {}, которая уже есть в системе", user.getEmail());
                throw new BadRequestException("Пользователь с email=" + user.getEmail() + " уже зарегестрирован");
            }
        }
    }

    @PutMapping
    public User updateUser(@Valid @RequestBody User newUser) {
        if (newUser.getId() == null) {
            log.warn("Получен запрос на редактирование пользователя без id: {}", newUser);
            throw new NotFoundException("Не указан id пользователя");
        }
        User oldUser = users.get(newUser.getId());
        if (oldUser == null) {
            log.warn("Получен запрос на редактирование пользователя с несуществующим id: {}", newUser.getId());
            throw new NotFoundException("Пользователя с id=" + newUser.getId() + " нет");
        }
        validateUser(newUser, oldUser);
        if (isBlank(newUser.getName())) {
            newUser.setName(newUser.getLogin());
        }
        users.put(oldUser.getId(), newUser);
        log.info("Обновлен пользователь {}, новое значение {}", oldUser, newUser);
        return newUser;
    }
}
