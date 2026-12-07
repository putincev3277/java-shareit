package ru.practicum.shareit.service;

import ru.practicum.shareit.dto.ItemRequestDto;
import ru.practicum.shareit.dto.ItemRequestWithItemsDto;

import java.util.List;

public interface ItemRequestService {
    ItemRequestDto create(long userId, String description);

    List<ItemRequestWithItemsDto> getUserRequests(long userId);

    List<ItemRequestWithItemsDto> getAllRequests(long userId, int from, int size);

    ItemRequestWithItemsDto getRequestById(long userId, long requestId);
}
