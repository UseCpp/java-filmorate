package ru.yandex.practicum.filmorate.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class FilmValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    void validFilmHasNoViolations() {
        assertThat(violations(validFilm())).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "\n"})
    void blankNameIsInvalid(String name) {
        Film film = validFilm();
        film.setName(name);

        assertThat(violatedFields(film)).contains("name");
    }

    @Test
    void descriptionOfExactly200CharactersIsValid() {
        Film film = validFilm();
        film.setDescription("a".repeat(200));

        assertThat(violations(film)).isEmpty();
    }

    @Test
    void descriptionOf201CharactersIsInvalid() {
        Film film = validFilm();
        film.setDescription("a".repeat(201));

        assertThat(violatedFields(film)).contains("description");
    }

    @Test
    void nullDescriptionIsValid() {
        Film film = validFilm();
        film.setDescription(null);

        assertThat(violations(film)).isEmpty();
    }

    @Test
    void nullReleaseDateIsInvalid() {
        Film film = validFilm();
        film.setReleaseDate(null);

        assertThat(violatedFields(film)).contains("releaseDate");
    }

    @Test
    void boundaryReleaseDateIsValid() {
        Film film = validFilm();
        film.setReleaseDate(LocalDate.of(1895, 12, 28));

        assertThat(violations(film)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void nonPositiveDurationIsInvalid(int duration) {
        Film film = validFilm();
        film.setDuration(duration);

        assertThat(violatedFields(film)).contains("duration");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, Integer.MAX_VALUE})
    void positiveDurationIsValid(int duration) {
        Film film = validFilm();
        film.setDuration(duration);

        assertThat(violations(film)).isEmpty();
    }

    private Film validFilm() {
        Film film = new Film();
        film.setName("Фильм");
        film.setDescription("Описание фильма");
        film.setReleaseDate(LocalDate.of(1967, 3, 25));
        film.setDuration(100);
        return film;
    }

    private Set<ConstraintViolation<Film>> violations(Film film) {
        return validator.validate(film);
    }

    private Set<String> violatedFields(Film film) {
        return violations(film).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
