package ru.yandex.practicum.filmorate.controller;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import ru.yandex.practicum.filmorate.exception.ValidationException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class UserControllerTest extends ControllerTestBase {

    private static final String VALID_EMAIL = "email@email.com";
    private static final String VALID_LOGIN = "login";
    private static final String VALID_NAME = "Name";
    private static final LocalDate VALID_BIRTHDAY = LocalDate.of(2000, 1, 20);
    private static final String VALID_BIRTHDAY_STRING = VALID_BIRTHDAY.toString();

    private Map<String, Object> validUserPayload() {
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("email", VALID_EMAIL);
        user.put("login", VALID_LOGIN);
        user.put("name", VALID_NAME);
        user.put("birthday", VALID_BIRTHDAY_STRING);
        return user;
    }

    @Autowired
    private MockMvc mockMvc;


    @Test
    void getAllUsersReturnsEmptyList() throws Exception {
        returnCorrectAllUsers().andExpect(jsonPath("$").isArray())
                               .andExpect(jsonPath("$").isEmpty());
    }

    private ResultActions returnCorrectAllUsers() throws Exception {
        return mockMvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    void createUserReturnsUserWithGeneratedId() throws Exception {
        insertValidUser().andExpect(jsonPath("$.id").value(1))
                         .andExpect(jsonPath("$.email").value(VALID_EMAIL))
                         .andExpect(jsonPath("$.login").value(VALID_LOGIN))
                         .andExpect(jsonPath("$.name").value(VALID_NAME))
                         .andExpect(jsonPath("$.birthday").value(VALID_BIRTHDAY_STRING));
    }

    /// Добавляет правильно заполненного пользователя.
    /// Возвращает объект для проверок
    private ResultActions insertValidUser() throws Exception {
        return insertCorrectPayload(validUserPayload(), Method.POST);
    }


    @Test
    void createdUsersAreReturnedByGetAll() throws Exception {
        insertValidUser();
        Map<String, Object> secondUser = validUserPayload();
        secondUser.put("email", "second@mail.ru");
        secondUser.put("login", "second");
        insertPayload(secondUser, status().isOk(), Method.POST).andExpect(jsonPath("$.id").value(2));
        returnCorrectAllUsers().andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void createUserWithoutNameUsesLoginAsName() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.remove("name");
        insertCorrectPayload(payload, Method.POST).andExpect(jsonPath("$.name").value(VALID_LOGIN));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void createUserWithBlankNameUsesLoginAsName(String name) throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("name", name);
        insertCorrectPayload(payload, Method.POST).andExpect(jsonPath("$.name").value(VALID_LOGIN));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "lo gin"})
    void createUserWithBadLoginReturnsBadRequest(String login) throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("login", login);
        insertBadPayload(payload, Method.POST);
    }

    @Test
    void createUserWithoutLoginReturnsBadRequest() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.remove("login");
        insertPayload(payload, status().isBadRequest(), Method.POST);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "mail.ru", "mail@", "@mail.ru", "mail"})
    void createUserWithInvalidEmailReturnsBadRequest(String email) throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("email", email);
        insertBadPayload(payload, Method.POST);
    }

    @Test
    void createUserWithoutEmailReturnsBadRequest() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.remove("email");
        insertBadPayload(payload, Method.POST);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{", "{ \"login\": "})
    void createUserWithBadBodyReturnsBadRequest(String body) throws Exception {
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createUserWithFutureBirthdayReturnsBadRequest() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("birthday", LocalDate.now().plusDays(1).toString());
        insertBadPayload(payload, Method.POST);
    }

    @Test
    void createUserWithTodayBirthdayReturnsBadRequest() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("birthday", LocalDate.now().toString());
        insertBadPayload(payload, Method.POST);
    }

    @Test
    void createUserWithYesterdayBirthdayIsAccepted() throws Exception {
        Map<String, Object> payload = validUserPayload();
        String yesterday = LocalDate.now().minusDays(1).toString();
        payload.put("birthday", yesterday);
        insertCorrectPayload(payload, Method.POST).andExpect(jsonPath("$.birthday").value(yesterday));
    }

    @Test
    void updateUserWithSameEmailIsAccepted() throws Exception {
        insertValidUser();
        String updatedName = "Updated Name";
        Map<String, Object> payload = validUserPayload();
        payload.put("id", 1);
        payload.put("name", updatedName);

        insertCorrectPayload(payload, Method.PUT)
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value(updatedName))
                .andExpect(jsonPath("$.email").value(VALID_EMAIL));
    }

    @Test
    void updateUserWithExistedEmailReturnsBadRequest() throws Exception {
        insertValidUser();
        Map<String, Object> secondUser = validUserPayload();
        secondUser.put("email", "second@mail.ru");
        insertCorrectPayload(secondUser, Method.POST);

        secondUser.put("id", 2);
        secondUser.put("email", VALID_EMAIL);
        assertThatThrownBy(() -> insertBadPayload(secondUser, Method.PUT))
                .isInstanceOf(ServletException.class)
                .hasCauseInstanceOf(ValidationException.class);
    }

    @Test
    void updateUserWithoutNameUsesLoginAsName() throws Exception {
        insertValidUser();

        Map<String, Object> payload = validUserPayload();
        payload.put("id", 1);
        payload.remove("name");

        insertCorrectPayload(payload, Method.PUT)
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value(VALID_LOGIN));
    }

    @Test
    void updateUserWithLoginContainingSpaceReturnsBadRequest() throws Exception {
        insertValidUser();

        Map<String, Object> payload = validUserPayload();
        payload.put("id", 1);
        payload.put("login", "lo gin");

        insertBadPayload(payload, Method.PUT);
    }

    @Test
    void updateUnknownUserThrowsValidationException() {
        Map<String, Object> payload = validUserPayload();
        payload.put("id", 1);

        assertThatThrownBy(() -> insertPayload(payload, status().isOk(), Method.PUT))
                .isInstanceOf(ServletException.class)
                .hasCauseInstanceOf(ValidationException.class);
    }

    @Test
    void addUserWithBlankNameStoresLoginAsName() throws Exception {
        Map<String, Object> payload = validUserPayload();
        payload.put("name", "      ");
        insertPayload(payload, status().isOk(), Method.POST).andExpect(jsonPath("$.name").value(VALID_LOGIN));
    }
}
