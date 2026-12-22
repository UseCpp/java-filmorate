package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.exception.BadRequestException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.FilmStorage;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collection;

@Slf4j
@RestController
@RequestMapping("/films")
@RequiredArgsConstructor
public class FilmController extends BaseController {
    private static final LocalDate RELEASE_DATE_BARRIER = LocalDate.of(1895, Month.DECEMBER, 28);

    private final FilmStorage filmStorage;

    @GetMapping
    public Collection<Film> allFilms() {
        return filmStorage.all();
    }

    @PostMapping
    public Film addFilm(@Valid @RequestBody Film film) {
        return filmStorage.add(validateFilm(film));
    }

    private Film validateFilm(Film film) {
        if (film.getReleaseDate().isBefore(RELEASE_DATE_BARRIER)) {
            log.warn("Указанная дата {} раньше {} для фильма {}", film.getReleaseDate(), RELEASE_DATE_BARRIER, film);
            throw new BadRequestException("Дата выхода фильма не раньше " + RELEASE_DATE_BARRIER);
        }
        return film;
    }

    @PutMapping
    public Film updateFilm(@Valid @RequestBody Film newFilm) {
        return filmStorage.update(validateFilm(newFilm));
    }
}
