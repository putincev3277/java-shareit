package ru.practicum.shareit.request.mapper;

import ru.practicum.shareit.request.dto.ItemAnswerDto;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
import ru.practicum.shareit.request.model.ItemRequest;

import java.util.List;

public class ItemRequestMapper {

    public static ItemRequest toItemRequest(ItemRequestCreateDto dto, Long requestorId) {
        ItemRequest request = new ItemRequest();
        request.setDescription(dto.getDescription());
        request.setRequestorId(requestorId);
        return request;
    }

    public static ItemRequestDto toDto(ItemRequest request) {
        return new ItemRequestDto(request.getId(), request.getDescription(), request.getCreated());
    }

    public static ItemRequestWithAnswersDto toWithAnswersDto(ItemRequest request,
                                                             List<ItemAnswerDto> answers) {
        return new ItemRequestWithAnswersDto(
                request.getId(),
                request.getDescription(),
                request.getCreated(),
                answers
        );
    }

    public static ItemAnswerDto toAnswerDto(Object[] row) {
        return new ItemAnswerDto(
                ((Number) row[0]).longValue(),
                (String) row[1],
                ((Number) row[2]).longValue()
        );
    }
}
