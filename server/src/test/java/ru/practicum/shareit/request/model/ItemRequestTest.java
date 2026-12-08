package ru.practicum.shareit.request.model;


import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ItemRequestTest {

    @Test
    void shouldCreateWithNoArgsConstructorAndSetFields() {
        ItemRequest request = new ItemRequest();
        request.setId(1L);
        request.setDescription("нужна дрель");
        request.setRequestorId(5L);
        request.setCreated(LocalDateTime.of(2026, 12, 8, 12, 0));

        assertEquals(1L, request.getId());
        assertEquals("нужна дрель", request.getDescription());
        assertEquals(5L, request.getRequestorId());
        assertEquals(LocalDateTime.of(2026, 12, 8, 12, 0), request.getCreated());
    }

    @Test
    void shouldUpdateFields() {
        ItemRequest request = new ItemRequest();
        request.setDescription("нужна дрель");
        request.setDescription("нужен перфоратор");
        request.setRequestorId(5L);
        request.setRequestorId(7L);
        request.setCreated(LocalDateTime.now());

        assertEquals("нужен перфоратор", request.getDescription());
        assertEquals(7L, request.getRequestorId());
        assertNotNull(request.getCreated());
    }

    @Test
    void equalsShouldReturnTrueForSameId() {
        ItemRequest first = new ItemRequest();
        first.setId(1L);

        ItemRequest same = new ItemRequest();
        same.setId(1L);

        assertEquals(first, same);
        assertEquals(first, first);
        assertEquals(first.hashCode(), same.hashCode());
    }

    @Test
    void equalsShouldReturnFalseForDifferentIdOrNullId() {
        ItemRequest first = new ItemRequest();
        first.setId(1L);

        ItemRequest other = new ItemRequest();
        other.setId(2L);

        ItemRequest nullId = new ItemRequest();
        nullId.setDescription("Без id");

        assertNotEquals(first, other);
        assertNotEquals(first, nullId);
        assertNotEquals(first, null);
        assertNotEquals(first, "строка");
    }

    @Test
    void hashCodeShouldBeZeroForNullId() {
        ItemRequest request = new ItemRequest();
        assertEquals(0, request.hashCode());
    }
}

