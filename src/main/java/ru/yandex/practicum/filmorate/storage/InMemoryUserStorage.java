package ru.yandex.practicum.filmorate.storage;

import jakarta.annotation.Nullable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.BadRequestException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class InMemoryUserStorage implements UserStorage {

    private final Map<Integer, User> users = new HashMap<>();

    @Override
    public User add(User user) {
        validateUser(user, null);
        user.setId(getNextId());
        users.put(user.getId(), user);
        log.info("Добавлен пользователь {}", user);
        return user;
    }

    @Override
    public Collection<User> all() {
        return users.values();
    }

    @Override
    public void remove(User user) {
        if (user.getId() == null) {
            log.warn("Получен запрос на удаление пользователя без id: {}", user);
            throw new NotFoundException("Не указан id пользователя");
        }

        User oldUser = users.get(user.getId());
        if (oldUser == null) {
            log.warn("Получен запрос на удаления пользователя с несуществующим id: {}", user.getId());
            throw new NotFoundException("Пользователя с id=" + user.getId() + " нет");
        }

        users.remove(oldUser.getId());
    }

    @Override
    public User update(User newUser) {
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
        users.put(oldUser.getId(), newUser);
        log.info("Обновлен пользователь {}, новое значение {}", oldUser, newUser);
        return newUser;
    }

    @Override
    public boolean contains(User user) {
        return findById(user.getId()).filter(user::equals).isPresent();
    }

    private int getNextId() {
        int currentMaxId = users.keySet()
                .stream()
                .mapToInt(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }

    private void validateUser(User user, @Nullable User oldUser) {
        if (user.getLogin().contains(" ")) {
            log.warn("Указан логин с пробелами для {}", user);
            throw new BadRequestException("Логин не должен содержать пробелы");
        }
        if (isBlank(user.getName())) {
            user.setName(user.getLogin());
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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public Optional<User> findById(Integer id) {
        return Optional.ofNullable(users.get(id));
    }
}
