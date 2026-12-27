package ru.yandex.practicum.filmorate.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.InMemoryUserStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class UserServiceTest {

    private static final UserStorage USER_STORAGE = new InMemoryUserStorage();
    private static final int USER_COUNT = 10;

    private static User createUser(int id) {
        User user = new User();
        user.setName("name_" + id);
        user.setBirthday(LocalDate.of(2001, 1, 1));
        user.setEmail("email" + id + "@test.com");
        user.setLogin("login" + id);
        return user;
    }

    private static final List<User> USERS = new ArrayList<>();

    private static User NOT_ADDED_USER;

    @BeforeAll
    public static void beforeAll() {
        for (int i = 0; i < USER_COUNT; i++) {
            User user = createUser(i);
            USER_STORAGE.add(user);
            USERS.add(user);
        }
        NOT_ADDED_USER = createUser(Integer.MAX_VALUE);
        NOT_ADDED_USER.setId(Integer.MAX_VALUE);
    }

    private UserService userService;

    @BeforeEach
    public void beforeEach() {
        userService = new UserService(USER_STORAGE);
    }


    @Test
    public void correctAddOneFriend() {
        User user1 = USERS.getFirst();
        User user2 = USERS.getLast();
        userService.addFriend(user1.getId(), user2.getId());

        Assertions.assertTrue(userService.friendsOf(user1.getId()).contains(user2));
        Assertions.assertTrue(userService.friendsOf(user2.getId()).contains(user1));
    }

    @Test
    public void correctAddTwoFriends() {
        User user1 = USERS.get(1);
        User user2 = USERS.get(2);
        User user3 = USERS.get(3);

        userService.addFriend(user1.getId(), user2.getId());
        userService.addFriend(user3.getId(), user1.getId());
        assertThat(userService.friendsOf(user1.getId())).containsAll(List.of(user2, user3));
        Assertions.assertTrue(userService.friendsOf(user2.getId()).contains(user1));
        Assertions.assertTrue(userService.friendsOf(user3.getId()).contains(user1));
    }

    @Test
    public void addNotExistedUserAsFriendThrowsException() {
        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.addFriend(USERS.getFirst().getId(), NOT_ADDED_USER.getId())
        );
    }

    @Test
    public void addFriendForNotExistedUserThrowsException() {
        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.addFriend(NOT_ADDED_USER.getId(), USERS.getFirst().getId())
        );
    }

    @Test
    public void addOneselfAsFriendThrowsException() {
        int id = USERS.getFirst().getId();
        Assertions.assertThrows(ValidationException.class, () -> userService.addFriend(id, id));
    }

    @Test
    public void removeFriend() {
        User user1 = USERS.getFirst();
        User user2 = USERS.getLast();
        userService.addFriend(user1.getId(), user2.getId());
        userService.removeFriend(user1.getId(), user2.getId());
    }

    @Test
    public void removeNotFriendNotDangerous() {
        User user1 = USERS.getFirst();
        User user2 = USERS.getLast();
        userService.removeFriend(user1.getId(), user2.getId());
    }

    @Test
    public void removeFriendOneMoreTimeNotDangerous() {
        User user1 = USERS.getFirst();
        User user2 = USERS.getLast();
        userService.addFriend(user1.getId(), user2.getId());
        userService.removeFriend(user1.getId(), user2.getId());
        userService.removeFriend(user1.getId(), user2.getId());
    }

    @Test
    public void removeOneselfFromFriendsThrowsException() {
        int id = USERS.getFirst().getId();
        Assertions.assertThrows(ValidationException.class, () -> userService.removeFriend(id, id));
    }

    @Test
    public void removeNotExistedUserAsFriendThrowsException() {
        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.removeFriend(USERS.getFirst().getId(), NOT_ADDED_USER.getId())
        );
    }

    @Test
    public void removeFriendForNotExistedUserThrowsException() {
        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.removeFriend(NOT_ADDED_USER.getId(), USERS.getFirst().getId())
        );
    }

    @Test
    public void noCommonFriendsForUserWithoutFriends() {
        User first = USERS.getFirst();
        User last = USERS.getLast();
        List<User> friends = new ArrayList<>();
        for (User user : USERS) {
            if (user != first && user != last) {
                userService.addFriend(first.getId(), user.getId());
                friends.add(user);
            }
        }
        assertThat(userService.friendsOf(first.getId())).containsAll(friends);
        Assertions.assertEquals(0, userService.commonFriends(first.getId(), last.getId()).size());
    }

    @Test
    public void partOfFriendsAreCommon() {
        User first = USERS.getFirst();
        User last = USERS.getLast();
        User friendOfFirst = USERS.get(1);
        User friendOfLast = USERS.get(USERS.size() - 2);
        userService.addFriend(first.getId(), friendOfFirst.getId());
        userService.addFriend(last.getId(), friendOfLast.getId());
        User commonFriend = USERS.get(2);
        userService.addFriend(first.getId(), commonFriend.getId());
        userService.addFriend(last.getId(), commonFriend.getId());
        Assertions.assertNotSame(friendOfFirst, friendOfLast);
        Assertions.assertNotSame(friendOfFirst, commonFriend);
        Assertions.assertNotSame(friendOfLast, commonFriend);
        assertThat(userService.commonFriends(first.getId(), last.getId())).containsOnly(commonFriend);
    }

    @Test
    public void findCommonFriendForUnknownUserThrowsException() {
        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.commonFriends(NOT_ADDED_USER.getId(), USERS.getFirst().getId())
        );

        Assertions.assertThrows(
                NotFoundException.class,
                () -> userService.commonFriends(USERS.getFirst().getId(), NOT_ADDED_USER.getId())
        );
    }

    @Test
    public void findOneselfCommonFriendsThrowsException() {
        int id = USERS.getFirst().getId();
        Assertions.assertThrows(ValidationException.class, () -> userService.removeFriend(id, id));
    }
}
