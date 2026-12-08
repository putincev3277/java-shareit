package ru.practicum.shareit.request.service;

import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;

import java.util.List;

public interface ItemRequestService {

    ItemRequestDto addRequest(Long userId, ItemRequestCreateDto dto);

    List<ItemRequestWithAnswersDto> getOwnRequests(Long userId);

    List<ItemRequestWithAnswersDto> getAllRequests(Long userId, Integer from, Integer size);

    ItemRequestWithAnswersDto getRequest(Long userId, Long requestId);
}
