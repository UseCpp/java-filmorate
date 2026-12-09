package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.BadRequestException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/films")
public class FilmController extends BaseController {
    private static final LocalDate RELEASE_DATE_BARRIER = LocalDate.of(1895, Month.DECEMBER, 28);

    private final Map<Integer, Film> films = new HashMap<>();

    @GetMapping
    public Collection<Film> allFilms() {
        return films.values();
    }

    @PostMapping
    public Film addFilm(@Valid @RequestBody Film film) {
        validateFilm(film);
        film.setId(getNextId(films));
        films.put(film.getId(), film);
        log.info("Добавлен фильм {}", film);
        return film;
    }

    private void validateFilm(Film film) {
        if (film.getReleaseDate().isBefore(RELEASE_DATE_BARRIER)) {
            log.warn("Указанная дата {} раньше {} для фильма {}", film.getReleaseDate(), RELEASE_DATE_BARRIER, film);
            throw new BadRequestException("Дата выхода фильма не раньше " + RELEASE_DATE_BARRIER);
        }
    }

    @PutMapping
    public Film updateFilm(@Valid @RequestBody Film newFilm) {
        if (newFilm.getId() == null) {
            log.warn("Получен запрос на редактирование фильма без id: {}", newFilm);
            throw new NotFoundException("Не указан id для редактируемого фильма");
        }
        Film oldFilm = films.get(newFilm.getId());
        if (oldFilm == null) {
            log.warn("Получен запрос на редактирование фильма с несуществующим id: {}", newFilm.getId());
            throw new NotFoundException("Фильма с id=" + newFilm.getId() + " нет");
        }
        validateFilm(newFilm);
        films.put(newFilm.getId(), newFilm);
        log.info("Обновлен фильм {}, новое значение {}", oldFilm, newFilm);
        return newFilm;
    }
}
