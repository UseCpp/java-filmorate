package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.BadRequestException;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.*;

@Service
@RequiredArgsConstructor
public class UserService {
    private final Map<Integer, Set<Integer>> friendshipRelations = new HashMap<>();

    private final UserStorage userStorage;

    public Collection<User> friendsOf(int userId) {
        exists(userId);
        return convertToUserCollection(friendshipRelations.getOrDefault(userId, Collections.emptySet()));
    }

    public void addFriend(int userId, int friendId) {
        if (userId == friendId) {
            throw new BadRequestException("Нельзя добавлять самого себя в друзья.");
        }
        exists(userId);
        exists(friendId);

        friendshipRelations.computeIfAbsent(userId, k -> new HashSet<>()).add(friendId);
        friendshipRelations.computeIfAbsent(friendId, k -> new HashSet<>()).add(userId);
    }

    public void removeFriend(int userId, int friendId) {
        if (userId == friendId) {
            throw new BadRequestException("Нельзя удалять самого себя из друзей.");
        }
        exists(userId);
        exists(friendId);
        Set<Integer> friendsOfUser = friendshipRelations.get(userId);
        if (friendsOfUser != null) {
            friendsOfUser.remove(friendId);
        }

        Set<Integer> friendsOfFriend = friendshipRelations.get(friendId);
        if (friendsOfFriend != null) {
            friendsOfFriend.remove(userId);
        }
    }

    public Collection<User> commonFriends(int firstId, int secondId) {
        if (firstId == secondId) {
            throw new BadRequestException("Нельзя искать у самого себя общих друзей.");
        }
        exists(firstId);
        exists(secondId);

        var firstUserFriends = friendshipRelations.getOrDefault(firstId, Collections.emptySet());
        var secondUserFriends = friendshipRelations.getOrDefault(secondId, Collections.emptySet());
        Set<Integer> mutualFriends = new HashSet<>(firstUserFriends);
        mutualFriends.retainAll(secondUserFriends);
        return convertToUserCollection(mutualFriends);
    }

    private Collection<User> convertToUserCollection(Set<Integer> idSet) {
        return idSet.stream()
                .map(userStorage::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    /// Проверяет, что пользоваетель с id существует
    ///
    /// @throws NotFoundException если пользователь отсутствует
    private void exists(int id) {
        userStorage.findById(id).orElseThrow(() -> new NotFoundException("Нет пользователя с id = " + id));
    }
}
