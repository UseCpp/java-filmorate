package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FilmService {
    private final Map<Integer, Set<Integer>> likesPerFilmId = new HashMap<>();
    private final UserStorage userStorage;
    private final FilmStorage filmStorage;

    public void addLike(int filmId, int userId) {
        existsFilm(filmId);
        existsUser(userId);
        likesPerFilmId.computeIfAbsent(filmId, k -> new HashSet<>()).add(userId);
    }

    public void removeLike(int filmId, int userId) {
        existsFilm(filmId);
        existsUser(userId);
        Set<Integer> likes = likesPerFilmId.get(filmId);
        if (likes != null) {
            likes.remove(userId);
        }
    }

    /// Возвращает count самых популярных фильмов
    public Collection<Film> veryPopularFilms(int count) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть больше нуля");
        }

        Map<Film, Integer> likesCountPerFilm = filmStorage.all().stream()
                .collect(Collectors.toMap(
                        film -> film,
                        film -> likesPerFilmId.getOrDefault(film.getId(), Collections.emptySet()).size()
                ));

        List<Map.Entry<Film, Integer>> list = new ArrayList<>(likesCountPerFilm.entrySet());
        list.sort(
                Comparator.comparingInt((Map.Entry<Film, Integer> e) -> e.getValue())
                        .reversed()
                        .thenComparing(e -> e.getKey().getName())
        );
        return list.stream().map(Map.Entry::getKey).limit(count).toList();
    }

    /// @throws NotFoundException если фильма с filmId нет
    private void existsFilm(int filmId) {
        filmStorage.findById(filmId)
                .orElseThrow(() -> new NotFoundException("Не найден фильм с ID = " + filmId));
    }

    /// @throws NotFoundException если пользователя с userId нет
    private void existsUser(int userId) {
        userStorage.findById(userId)
                .orElseThrow(() -> new NotFoundException("Не найден пользователь с ID = " + userId));
    }
}
