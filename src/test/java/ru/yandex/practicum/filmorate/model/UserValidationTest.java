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

class UserValidationTest {

    private static Validator validator;

    @BeforeAll
    static void beforeAll() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    void validUserHasNoViolations() {
        assertThat(violations(validUser())).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "mail.ru", "mail@", "@mail.ru", "mail"})
    void invalidEmailIsRejected(String email) {
        User user = validUser();
        user.setEmail(email);
        assertThat(violatedFields(user)).contains("email");
    }

    @ParameterizedTest
    @ValueSource(strings = {"mail@mail.ru", "user@sub.domain.com", "user+tag@mail.ru"})
    void validEmail(String email) {
        User user = validUser();
        user.setEmail(email);
        assertThat(violations(user)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t", "lo gin"})
    void invalidLogin(String login) {
        User user = validUser();
        user.setLogin(login);
        assertThat(violatedFields(user)).contains("login");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t", "Name"})
    void differentNames(String name) {
        User user = validUser();
        user.setName(name);
        assertThat(violations(user)).isEmpty();
    }

    @Test
    void futureBirthdayIsInvalid() {
        User user = validUser();
        user.setBirthday(LocalDate.now().plusDays(1));
        assertThat(violatedFields(user)).contains("birthday");
    }

    @Test
    void todayBirthdayIsInvalid() {
        User user = validUser();
        user.setBirthday(LocalDate.now());
        assertThat(violatedFields(user)).contains("birthday");
    }

    @Test
    void yesterdayBirthdayIsValid() {
        User user = validUser();
        user.setBirthday(LocalDate.now().minusDays(1));
        assertThat(violations(user)).isEmpty();
    }

    @Test
    void nullBirthdayIsInvalid() {
        User user = validUser();
        user.setBirthday(null);
        assertThat(violatedFields(user)).contains("birthday");
    }

    private User validUser() {
        User user = new User();
        user.setEmail("mail@mail.ru");
        user.setLogin("login");
        user.setName("Name");
        user.setBirthday(LocalDate.of(2000, 8, 20));
        return user;
    }

    private Set<ConstraintViolation<User>> violations(User user) {
        return validator.validate(user);
    }

    private Set<String> violatedFields(User user) {
        return violations(user).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
