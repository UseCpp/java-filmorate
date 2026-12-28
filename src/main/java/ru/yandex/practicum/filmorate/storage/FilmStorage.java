package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Film;

import java.util.Optional;

public interface FilmStorage extends AbstractStorage<Film> {
    Optional<Film> findById(Integer id);
}
