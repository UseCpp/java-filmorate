package ru.yandex.practicum.filmorate.controller;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.ResultActions;
import ru.yandex.practicum.filmorate.exception.ValidationException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FilmController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class FilmControllerTest extends ControllerTestBase {

    private static final String FILMS = "/films";
    private static final LocalDate RELEASE_DATE_BARRIER = LocalDate.of(1895, 12, 28);

    private static final int VALID_DURATION = 100;
    private static final String VALID_DESCRIPTION = "Description";
    private static final String VALID_NAME = "Name";
    private static final LocalDate VALID_RELEASE_DATE = LocalDate.of(2000, 1, 20);
    private static final String VALID_RELEASE_DATE_STRING = VALID_RELEASE_DATE.toString();

    private Map<String, Object> validFilmPayload() {
        Map<String, Object> film = new LinkedHashMap<>();
        film.put("name", VALID_NAME);
        film.put("description", VALID_DESCRIPTION);
        film.put("releaseDate", VALID_RELEASE_DATE_STRING);
        film.put("duration", VALID_DURATION);
        return film;
    }

    @Test
    void getAllFilmsReturnsEmptyList() throws Exception {
        returnCorrectAllFilms().andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    private ResultActions returnCorrectAllFilms() throws Exception {
        return mockMvc.perform(get(FILMS)).andExpect(status().isOk());
    }

    @Test
    void createFilmReturnsFilmWithGeneratedId() throws Exception {
        insertValidFilm().andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value(VALID_NAME))
                .andExpect(jsonPath("$.duration").value(VALID_DURATION))
                .andExpect(jsonPath("$.description").value(VALID_DESCRIPTION))
                .andExpect(jsonPath("$.releaseDate").value(VALID_RELEASE_DATE_STRING));
    }

    /// Добавляет правильно заполненный фильм.
    /// Возвращает объект для проверок
    private ResultActions insertValidFilm() throws Exception {
        return insertCorrectPayload(validFilmPayload(), Method.POST, FILMS);
    }

    @Test
    void createdFilmsAreReturnedByGetAll() throws Exception {
        insertValidFilm();
        Map<String, Object> secondUser = validFilmPayload();
        secondUser.put("name", "Another");
        insertCorrectPayload(secondUser, Method.POST, FILMS).andExpect(jsonPath("$.id").value(2));
        returnCorrectAllFilms().andExpect(jsonPath("$.length()").value(2));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void createFilmWithBadNameReturnsException(String name) throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("name", name);
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @Test
    void createFilmWithoutNameReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.remove("name");
        insertBadPayload(payload, Method.POST, FILMS);
    }

    private void assertRequestException(Map<String, Object> payload, Method method) {
        assertThatThrownBy(() -> insertBadPayload(payload, method, FILMS))
                .isInstanceOf(ServletException.class)
                .hasCauseInstanceOf(ValidationException.class);
    }

    @Test
    void createFilmWithoutDescriptionIsValid() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.remove("description");
        insertCorrectPayload(payload, Method.POST, FILMS);
    }

    @Test
    void createFilmWithLongDescriptionReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("description", "a".repeat(201));
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @Test
    void createFilmWithBoundaryLengthDescriptionIsValid() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        String newDescription = "a".repeat(200);
        payload.put("description", newDescription);
        insertCorrectPayload(payload, Method.POST, FILMS).andExpect(jsonPath("$.description").value(newDescription));
    }

    @Test
    void createFilmWithoutReleaseDateReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.remove("releaseDate");
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @Test
    void createFilmWithSuspiciousReleaseDateReturnsException() {
        Map<String, Object> payload = validFilmPayload();
        payload.put("releaseDate", RELEASE_DATE_BARRIER.minusDays(1));
        assertRequestException(payload, Method.POST);
    }

    @Test
    void createFilmWithBarrierReleaseDateIsCorrect() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("releaseDate", RELEASE_DATE_BARRIER);
        insertCorrectPayload(payload, Method.POST, FILMS).andExpect(jsonPath("$.releaseDate").value(RELEASE_DATE_BARRIER.toString()));
    }

    @Test
    void createFilmWithoutDurationReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.remove("duration");
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -100, 0})
    void createFilmWithBadDurationReturnsException(Integer duration) throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("duration", duration);
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100, Integer.MAX_VALUE})
    void createFilmWithGoodDuration(Integer duration) throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("duration", duration);
        insertCorrectPayload(payload, Method.POST, FILMS).andExpect(jsonPath("$.duration").value(duration));
    }

    @Test
    void updateUnknownFilmReturnsException() {
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        assertRequestException(payload, Method.PUT);
    }

    @Test
    void updateFilmWithoutName() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.remove("name");
        insertBadPayload(payload, Method.PUT, FILMS);
    }

    @Test
    void removeDescriptionIsValid() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.remove("description");
        insertCorrectPayload(payload, Method.PUT, FILMS).andExpect(jsonPath("$.description").isEmpty());
    }

    @Test
    void updateInvalidDescriptionReturnsException() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("description", "a".repeat(201));
        insertBadPayload(payload, Method.PUT, FILMS);
    }

    @Test
    void updateLimitDescriptionIsValid() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        String description = "a".repeat(200);
        payload.put("description", description);
        insertCorrectPayload(payload, Method.PUT, FILMS).andExpect(jsonPath("$.description").value(description));
    }

    @Test
    void removeReleaseDateReturnsException() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.remove("releaseDate");
        insertBadPayload(payload, Method.PUT, FILMS);
    }

    @Test
    void updateSuspiciousReleaseDateReturnsException() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("releaseDate", RELEASE_DATE_BARRIER.minusDays(1));
        assertRequestException(payload, Method.PUT);
    }

    @Test
    void updateBarrierReleaseDateIsValid() throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("releaseDate", RELEASE_DATE_BARRIER);
        insertCorrectPayload(payload, Method.PUT, FILMS).andExpect(jsonPath("$.releaseDate").value(RELEASE_DATE_BARRIER.toString()));
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -100, 0})
    void updateFilmWithBadDurationReturnsException(Integer duration) throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("duration", duration);
        insertBadPayload(payload, Method.POST, FILMS);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100, Integer.MAX_VALUE})
    void updateFilmWithGoodDuration(Integer duration) throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("duration", duration);
        insertCorrectPayload(payload, Method.POST, FILMS).andExpect(jsonPath("$.duration").value(duration));
    }
}
