package ru.practicum.shareit.user.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void shouldCreateWithNoArgsConstructorAndSetFields() {
        User user = new User();
        user.setId(1L);
        user.setName("Иван");
        user.setEmail("ivan@mail.ru");

        assertEquals(1L, user.getId());
        assertEquals("Иван", user.getName());
        assertEquals("ivan@mail.ru", user.getEmail());
    }

    @Test
    void shouldUpdateFields() {
        User user = new User();
        user.setName("Иван");
        user.setName("Пётр");
        user.setEmail("old@mail.ru");
        user.setEmail("new@mail.ru");

        assertEquals("Пётр", user.getName());
        assertEquals("new@mail.ru", user.getEmail());
    }

    @Test
    void equalsShouldReturnTrueForSameId() {
        User first = new User();
        first.setId(1L);

        User same = new User();
        same.setId(1L);

        assertEquals(first, same);
        assertEquals(first, first);
        assertEquals(first.hashCode(), same.hashCode());
    }

    @Test
    void equalsShouldReturnFalseForDifferentIdOrNullId() {
        User first = new User();
        first.setId(1L);

        User other = new User();
        other.setId(2L);

        User nullId = new User();
        nullId.setName("Без id");

        assertNotEquals(first, other);
        assertNotEquals(first, nullId);
        assertNotEquals(first, null);
        assertNotEquals(first, "строка");
    }

    @Test
    void hashCodeShouldBeZeroForNullId() {
        User user = new User();
        assertEquals(0, user.hashCode());
    }
}
