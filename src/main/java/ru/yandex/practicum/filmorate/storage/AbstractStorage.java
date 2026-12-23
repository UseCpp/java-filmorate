package ru.yandex.practicum.filmorate.storage;

import java.util.Collection;

public interface AbstractStorage<T> {
    T add(T object);

    Collection<T> all();

    void remove(T object);

    T update(T newObject);

    boolean contains(T object);
}
