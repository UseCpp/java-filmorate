package ru.yandex.practicum.filmorate.controller;


import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/users")
public class UserController extends BaseController {

    private final Map<Integer, User> users = new HashMap<>();

    @GetMapping
    public Collection<User> allFilms() {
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
        if (isBlank(user.getEmail())) {
            log.warn("Указана пустая почта для {}", user);
            throw new ValidationException("Почта не должна быть пустой");
        }
        if (!user.getEmail().contains("@")) {
            log.warn("Указана почта в неверном формате {} для {}", user.getEmail(), user);
            throw new ValidationException("Почта должна содержать символ @");
        }
        if (isBlank(user.getLogin())) {
            log.warn("Указан пустой логин для {}", user);
            throw new ValidationException("Логин не должен быть пустым");
        }
        if (user.getLogin().contains(" ")) {
            log.warn("Указан логин с пробелами для {}", user);
            throw new ValidationException("Логин не должен содержать пробелы");
        }
        if (user.getBirthday() == null) {
            log.warn("Не указана дата рождения для {}", user);
            throw new ValidationException("Дата рождения должна быть указана");
        }
        LocalDate currentDate = LocalDate.now();
        if (user.getBirthday().isAfter(currentDate)) {
            log.warn("Дата рождения {} позже текущей даты {} для {}", user.getBirthday(), currentDate, user);
            throw new ValidationException("Дота рождения не может быть позже текущей даты");
        }

        if (oldUser == null || !oldUser.getEmail().equals(user.getEmail())) {
            boolean alreadyExistedEmail = users.values()
                    .stream()
                    .map(User::getEmail)
                    .anyMatch(email -> email.equals(user.getEmail()));

            if (alreadyExistedEmail) {
                log.warn("Получен запрос с почтой {}, которая уже есть в системе", user.getEmail());
                throw new ValidationException("Пользователь с email=" + user.getEmail() + " уже зарегестрирован");
            }
        }
    }

    @PutMapping
    public User updateUser(@Valid @RequestBody User newUser) {
        User oldUser = users.get(newUser.getId());
        if (oldUser == null) {
            log.warn("Получен запрос на редактирование пользователя с несуществующим id: {}", newUser.getId());
            throw new ValidationException("Пользователя с id=" + newUser.getId() + " нет");
        }
        validateUser(newUser, oldUser);
        if (isBlank(newUser.getName())) {
            newUser.setName(newUser.getLogin());
        }
        users.put(oldUser.getId(), newUser);
        return newUser;
    }
}
