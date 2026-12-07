package ru.practicum.shareit.mapper;

import org.springframework.stereotype.Component;
import ru.practicum.shareit.dto.ItemRequestDto;
import ru.practicum.shareit.dto.ItemRequestWithItemsDto;
import ru.practicum.shareit.dto.ItemShortDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.model.ItemRequest;

import java.util.List;

@Component
public class ItemRequestMapper {

    public ItemRequestDto toItemRequestDto(ItemRequest request) {
        return new ItemRequestDto(
                request.getId(),
                request.getDescription(),
                request.getRequestor(),
                request.getCreated()
        );
    }

    public ItemRequestWithItemsDto toItemRequestWithItemsDto(ItemRequest request, List<ItemShortDto> items) {
        return new ItemRequestWithItemsDto(
                request.getId(),
                request.getDescription(),
                request.getRequestor(),
                request.getCreated(),
                items
        );
    }

    public ItemShortDto toItemShortDto(Item item) {
        return new ItemShortDto(item.getId(), item.getName(), item.getOwner().getId());
    }
}
