package ru.yandex.practicum.filmorate.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryFilmStorage;
import ru.yandex.practicum.filmorate.storage.InMemoryUserStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

public class FilmServiceTest {

    private static final UserStorage USER_STORAGE = new InMemoryUserStorage();
    private static final FilmStorage FILM_STORAGE = new InMemoryFilmStorage();

    private static User createUser(int id) {
        User user = new User();
        user.setName("name");
        user.setBirthday(LocalDate.of(2001, 1, 1));
        user.setEmail("email" + id + "@test.com");
        user.setLogin("login" + id);
        return user;
    }

    private static Film createFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setReleaseDate(LocalDate.of(2010, 1, 1));
        film.setDescription("description");
        film.setDuration(100);
        return film;
    }

    private static Film film;
    private static User user;
    private static Film anotherFilm;
    private static User anotherUser;

    @BeforeAll
    public static void beforeAll() {
        user = createUser(1);
        USER_STORAGE.add(user);
        film = createFilm("first");
        anotherFilm = createFilm("second");
        FILM_STORAGE.add(film);
        FILM_STORAGE.add(anotherFilm);
        anotherUser = createUser(2);
        USER_STORAGE.add(anotherUser);
    }

    private FilmService filmService;

    @BeforeEach
    public void beforeEach() {
        filmService = new FilmService(USER_STORAGE, FILM_STORAGE);
    }

    @Test
    public void addLike() {
        filmService.addLike(film.getId(), user.getId());
        Assertions.assertTrue(filmService.veryPopularFilms(1).contains(film));
    }

    @Test
    public void addLikeOneMoreTime() {
        filmService.addLike(film.getId(), user.getId());
        Assertions.assertDoesNotThrow(() -> filmService.addLike(film.getId(), user.getId()));
    }

    @Test
    public void removeLike() {
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film.getId(), anotherUser.getId());
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());
        Assertions.assertTrue(filmService.veryPopularFilms(1).contains(film));
        filmService.removeLike(film.getId(), user.getId());
        filmService.removeLike(film.getId(), anotherUser.getId());
        Assertions.assertTrue(filmService.veryPopularFilms(1).contains(anotherFilm));
    }

    @Test
    public void removeLikeOneMoreTimeSafety() {
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film.getId(), anotherUser.getId());
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());
        assertThat(filmService.veryPopularFilms(1)).containsOnly(film);
        filmService.removeLike(film.getId(), user.getId());
        Assertions.assertDoesNotThrow(() -> filmService.removeLike(film.getId(), user.getId()));
        filmService.removeLike(film.getId(), anotherUser.getId());
        Assertions.assertDoesNotThrow(() -> filmService.removeLike(film.getId(), anotherUser.getId()));
        assertThat(filmService.veryPopularFilms(1)).containsOnly(anotherFilm);
    }

    @Test
    public void addLikeFromNotExistedUserThrowsException() {
        Assertions.assertThrows(NotFoundException.class, () -> filmService.addLike(film.getId(), Integer.MAX_VALUE));
    }

    @Test
    public void addLikeForNotExistedFilmThrowsException() {
        Assertions.assertThrows(NotFoundException.class, () -> filmService.addLike(Integer.MAX_VALUE, user.getId()));
    }

    @Test
    public void removeLikeFromNotExistedUserThrowsException() {
        Assertions.assertThrows(NotFoundException.class, () -> filmService.removeLike(film.getId(), Integer.MAX_VALUE));
    }

    @Test
    public void removeLikeForNotExistedFilmThrowsException() {
        Assertions.assertThrows(NotFoundException.class, () -> filmService.removeLike(Integer.MAX_VALUE, user.getId()));
    }

    @Test
    public void testPopularFilmOrder() {
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film.getId(), anotherUser.getId());
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());
        assertThat(filmService.veryPopularFilms(1)).containsOnly(film);
        assertThat(filmService.veryPopularFilms(2)).containsExactly(film, anotherFilm);
    }

    @Test
    public void saveLikeInfoAfterChangingUser() {
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film.getId(), anotherUser.getId());
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());
        assertThat(filmService.veryPopularFilms(1)).containsOnly(film);

        anotherUser.setName("new another user name");
        USER_STORAGE.update(anotherUser);
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());

        anotherUser.setName("one more another user name");
        USER_STORAGE.update(anotherUser);
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());

        assertThat(filmService.veryPopularFilms(1)).containsOnly(film);
    }

    @Test
    public void removeLikeInfoAfterChangingFilm() {
        filmService.addLike(film.getId(), user.getId());
        filmService.addLike(film.getId(), anotherUser.getId());
        filmService.addLike(anotherFilm.getId(), anotherUser.getId());
        assertThat(filmService.veryPopularFilms(1)).containsOnly(film);

        film.setDescription("new name of film");
        FILM_STORAGE.update(film);
        filmService.removeLike(film.getId(), user.getId());
        filmService.removeLike(film.getId(), anotherUser.getId());

        assertThat(filmService.veryPopularFilms(1)).containsOnly(anotherFilm);
    }

    @Test
    public void filmWithoutLikesAlsoInRating() {
        filmService.addLike(film.getId(), user.getId());
        assertThat(filmService.veryPopularFilms(10)).containsExactly(film, anotherFilm);
    }
}
