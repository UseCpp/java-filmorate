package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.ValidationException;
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
    public Film addFilm(@RequestBody Film film) {
        validateFilm(film);
        film.setId(getNextId(films));
        films.put(film.getId(), film);
        return film;
    }

    private void validateFilm(Film film) {
        if (isBlank(film.getName())) {
            log.warn("Указана фильм без названия {}", film);
            throw new ValidationException("Название не должно быть пустым!");
        }
        if (film.getDescription() != null && film.getDescription().length() > 200) {
            log.warn("Указано слишком длинное описание фильма {}", film);
            throw new ValidationException("Описание фильма должно быть не больше 200 символов!");
        }
        if (film.getReleaseDate().isBefore(RELEASE_DATE_BARRIER)) {
            log.warn("Указанная дата {} раньше {} для фильма {}", film.getReleaseDate(), RELEASE_DATE_BARRIER, film);
            throw new ValidationException("Дата выхода фильма не раньше " + RELEASE_DATE_BARRIER);
        }
        if (film.getDuration() <= 0) {
            log.warn("Неверная продолжительность {} для {}", film.getDuration(), film);
            throw new ValidationException("Продолжительность фильма должна быть больше нуля!");
        }
    }

    @PutMapping
    public Film updateFilm(@Valid  @RequestBody Film newFilm) {
        Film oldFilm = films.get(newFilm.getId());
        if (oldFilm == null) {
            log.warn("Получен запрос на редактирование фильма с несуществующим id: {}", newFilm.getId());
            throw new ValidationException("Фильма с id=" + newFilm.getId() + " нет");
        }
        validateFilm(newFilm);
        films.put(newFilm.getId(), newFilm);
        return newFilm;
    }
}
