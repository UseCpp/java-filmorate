package ru.yandex.practicum.filmorate.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class InMemoryFilmStorage implements FilmStorage {

    private final Map<Integer, Film> films = new HashMap<>();

    @Override
    public Film add(Film film) {
        film.setId(getNextId());
        films.put(film.getId(), film);
        log.info("Добавлен фильм {}", film);
        return film;
    }

    @Override
    public Collection<Film> all() {
        return films.values();
    }

    @Override
    public void remove(Film film) {
        if (film.getId() == null) {
            log.warn("Получен запрос на удаления фильма без id: {}", film);
            throw new NotFoundException("Не указан id для удаления фильма");
        }

        Film oldFilm = films.get(film.getId());
        if (oldFilm == null) {
            log.warn("Получен запрос на удаление фильма с несуществующим id: {}", film.getId());
            throw new NotFoundException("Фильма с id=" + film.getId() + " нет");
        }
        films.remove(film.getId());
    }

    @Override
    public Film update(Film newFilm) {
        if (newFilm.getId() == null) {
            log.warn("Получен запрос на редактирование фильма без id: {}", newFilm);
            throw new NotFoundException("Не указан id для редактируемого фильма");
        }

        Film oldFilm = films.get(newFilm.getId());
        if (oldFilm == null) {
            log.warn("Получен запрос на редактирование фильма с несуществующим id: {}", newFilm.getId());
            throw new NotFoundException("Фильма с id=" + newFilm.getId() + " нет");
        }

        films.put(newFilm.getId(), newFilm);
        log.info("Обновлен фильм {}, новое значение {}", oldFilm, newFilm);
        return newFilm;
    }

    private int getNextId() {
        int currentMaxId = films.keySet()
                .stream()
                .mapToInt(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }
}
