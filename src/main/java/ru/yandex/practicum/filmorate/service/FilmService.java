package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.*;

@Service
@RequiredArgsConstructor
public class FilmService {
    private final Map<Film, Set<User>> likesPerFilm = new HashMap<>();
    private final UserStorage userStorage;
    private final FilmStorage filmStorage;

    public void addLike(int filmId, int userId) {
        var film = findFilmById(filmId);
        var user = findUserById(userId);
        likesPerFilm.computeIfAbsent(film, k -> new HashSet<>()).add(user);
    }

    public void removeLike(int filmId, int userId) {
        var film = findFilmById(filmId);
        var user = findUserById(userId);
        Set<User> likes = likesPerFilm.get(film);
        if (likes != null) {
            likes.remove(user);
        }
    }

    /// Возвращает count самых популярных фильмов
    public Collection<Film> veryPopularFilms(int count) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть больше нуля");
        }
        List<Map.Entry<Film, Set<User>>> list = new ArrayList<>(likesPerFilm.entrySet());
        list.sort(
                Comparator.comparingInt((Map.Entry<Film, Set<User>> e) -> e.getValue().size())
                        .reversed()
                        .thenComparing(e -> e.getKey().getName())
        );
        return list.stream().map(Map.Entry::getKey).limit(count).toList();
    }

    /// Вернет фильм с filmId
    ///
    /// @throws NotFoundException если фильма с filmId нет
    private Film findFilmById(int filmId) {
        var filmOpt = filmStorage.findById(filmId);
        if (filmOpt.isEmpty()) {
            throw new NotFoundException("Не найден фильм с ID = " + filmId);
        }
        return filmOpt.get();
    }

    /// Вернет пользователя с userId
    ///
    /// @throws NotFoundException если пользователя с userId нет
    private User findUserById(int userId) {
        var userOpt = userStorage.findById(userId);
        if (userOpt.isEmpty()) {
            throw new NotFoundException("Не найден пользователь с ID = " + userId);
        }
        return userOpt.get();
    }
}
