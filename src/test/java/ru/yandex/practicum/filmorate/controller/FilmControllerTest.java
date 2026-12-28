package ru.yandex.practicum.filmorate.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.ResultActions;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.InMemoryFilmStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryUserStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FilmController.class)
@Import({InMemoryFilmStorage.class, FilmService.class, UserService.class, InMemoryUserStorage.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class FilmControllerTest extends ControllerTestBase {

    @Autowired
    private UserStorage userStorage;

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
    void createFilmWithSuspiciousReleaseDateReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("releaseDate", RELEASE_DATE_BARRIER.minusDays(1));
        insertBadPayload(payload, Method.POST, FILMS);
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
    void updateUnknownFilmReturnsException() throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        updateNotFoundPayload(payload, Method.PUT, FILMS);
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
        insertBadPayload(payload, Method.PUT, FILMS);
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
        insertBadPayload(payload, Method.PUT, FILMS);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100, Integer.MAX_VALUE})
    void updateFilmWithGoodDuration(Integer duration) throws Exception {
        insertValidFilm();
        Map<String, Object> payload = validFilmPayload();
        payload.put("id", 1);
        payload.put("duration", duration);
        insertCorrectPayload(payload, Method.PUT, FILMS).andExpect(jsonPath("$.duration").value(duration));
    }

    private int insertFilm(String name) throws Exception {
        Map<String, Object> payload = validFilmPayload();
        payload.put("name", name);
        String response = insertCorrectPayload(payload, Method.POST, FILMS)
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asInt();
    }

    private User createUser(String email, String login) {
        User user = new User();
        user.setEmail(email);
        user.setLogin(login);
        user.setName(login);
        user.setBirthday(LocalDate.of(2000, 1, 20));
        userStorage.add(user);
        return user;
    }

    private void addLike(int filmId, int userId) throws Exception {
        mockMvc.perform(put(FILMS + "/" + filmId + "/like/" + userId))
                .andExpect(status().isOk());
    }

    @Test
    void findFilmByIdReturnsFilm() throws Exception {
        int filmId = insertFilm(VALID_NAME);

        mockMvc.perform(get(FILMS + "/" + filmId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(filmId))
                .andExpect(jsonPath("$.name").value(VALID_NAME))
                .andExpect(jsonPath("$.description").value(VALID_DESCRIPTION))
                .andExpect(jsonPath("$.releaseDate").value(VALID_RELEASE_DATE_STRING))
                .andExpect(jsonPath("$.duration").value(VALID_DURATION));
    }

    @Test
    void findUnknownFilmByIdReturnsNotFound() throws Exception {
        mockMvc.perform(get(FILMS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Не найден фильм с ID = 999"));
    }

    @Test
    void addLikeMakesFilmPopular() throws Exception {
        int filmId = insertFilm(VALID_NAME);
        int userId = createUser("user@mail.com", "user").getId();

        addLike(filmId, userId);

        mockMvc.perform(get(FILMS + "/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(filmId));
    }

    @Test
    void addSameLikeSeveralTimesIsIdempotent() throws Exception {
        int firstFilmId = insertFilm("First");
        int secondFilmId = insertFilm("Second");
        int userId = createUser("user@mail.com", "user").getId();
        int anotherUserID = createUser("another@mail.com", "another_user").getId();

        addLike(firstFilmId, userId);
        addLike(firstFilmId, anotherUserID);

        mockMvc.perform(get(FILMS + "/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(firstFilmId));

        addLike(secondFilmId, userId);
        addLike(secondFilmId, userId);
        addLike(secondFilmId, userId);

        mockMvc.perform(get(FILMS + "/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(firstFilmId))
                .andExpect(jsonPath("$[1].id").value(secondFilmId));
    }

    @Test
    void addLikeToUnknownFilmReturnsNotFound() throws Exception {
        int userId = createUser("user@mail.com", "user").getId();

        mockMvc.perform(put(FILMS + "/999/like/" + userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void addLikeFromUnknownUserReturnsNotFound() throws Exception {
        int filmId = insertFilm(VALID_NAME);

        mockMvc.perform(put(FILMS + "/" + filmId + "/like/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void removeLikeChangesPopularityOrder() throws Exception {
        int firstFilmId = insertFilm("First");
        int secondFilmId = insertFilm("Second");
        int firstUserId = createUser("first@mail.com", "first").getId();
        int secondUserId = createUser("second@mail.com", "second").getId();

        addLike(firstFilmId, firstUserId);
        addLike(firstFilmId, secondUserId);
        addLike(secondFilmId, firstUserId);

        mockMvc.perform(get(FILMS + "/popular").param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(firstFilmId));

        mockMvc.perform(delete(FILMS + "/" + firstFilmId + "/like/" + secondUserId))
                .andExpect(status().isOk());

        mockMvc.perform(delete(FILMS + "/" + firstFilmId + "/like/" + firstUserId))
                .andExpect(status().isOk());

        mockMvc.perform(get(FILMS + "/popular").param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(secondFilmId));
    }

    @Test
    void removeNotExistingLikeIsOk() throws Exception {
        int filmId = insertFilm(VALID_NAME);
        int userId = createUser("user@mail.com", "user").getId();

        mockMvc.perform(delete(FILMS + "/" + filmId + "/like/" + userId))
                .andExpect(status().isOk());
    }

    @Test
    void removeLikeFromUnknownFilmReturnsNotFound() throws Exception {
        int userId = createUser("user@mail.com", "user").getId();

        mockMvc.perform(delete(FILMS + "/999/like/" + userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void removeLikeFromUnknownUserReturnsNotFound() throws Exception {
        int filmId = insertFilm(VALID_NAME);

        mockMvc.perform(delete(FILMS + "/" + filmId + "/like/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void popularFilmsReturnsTopByLikesLimitedByCount() throws Exception {
        int firstFilmId = insertFilm("First");
        int secondFilmId = insertFilm("Second");
        int thirdFilmId = insertFilm("Third");
        int firstUserId = createUser("first@mail.com", "first").getId();
        int secondUserId = createUser("second@mail.com", "second").getId();
        int thirdUserId = createUser("third@mail.com", "third").getId();

        addLike(firstFilmId, firstUserId);
        addLike(secondFilmId, firstUserId);
        addLike(secondFilmId, secondUserId);
        addLike(secondFilmId, thirdUserId);
        addLike(thirdFilmId, firstUserId);
        addLike(thirdFilmId, secondUserId);

        mockMvc.perform(get(FILMS + "/popular").param("count", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(secondFilmId))
                .andExpect(jsonPath("$[1].id").value(thirdFilmId));

        mockMvc.perform(get(FILMS + "/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].id").value(firstFilmId));
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0})
    void popularFilmsWithNonPositiveCountReturnsBadRequest(int count) throws Exception {
        mockMvc.perform(get(FILMS + "/popular").param("count", String.valueOf(count)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Параметр count должен быть больше нуля"));
    }
}
