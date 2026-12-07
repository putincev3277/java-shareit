package ru.practicum.shareit.request.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithItemsDto;
import ru.practicum.shareit.request.dto.ItemShortDto;
import ru.practicum.shareit.request.mapper.ItemRequestMapper;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ItemRequestServiceImpl implements ItemRequestService {

    private final ItemRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final ItemRequestMapper mapper;

    @Transactional
    @Override
    public ItemRequestDto create(long userId, String description) {
        checkUserExists(userId);
        ItemRequest request = new ItemRequest(
                null,
                userId,
                description,
                LocalDateTime.now()
        );
        return mapper.toItemRequestDto(requestRepository.save(request));
    }

    @Transactional(readOnly = true)
    @Override
    public List<ItemRequestWithItemsDto> getUserRequests(long userId) {
        checkUserExists(userId);
        List<ItemRequest> requests = requestRepository.findByRequestorOrderByCreatedDesc(userId);
        return mapWithItems(requests);
    }

    @Transactional(readOnly = true)
    @Override
    public List<ItemRequestWithItemsDto> getAllRequests(long userId, int from, int size) {
        checkUserExists(userId);
        PageRequest page = PageRequest.of(from / size, size, Sort.by(Sort.Direction.DESC, "created"));
        List<ItemRequest> requests = requestRepository.findByRequestorNot(userId, page);
        return mapWithItems(requests);
    }

    @Transactional(readOnly = true)
    @Override
    public ItemRequestWithItemsDto getRequestById(long userId, long requestId) {
        checkUserExists(userId);
        ItemRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Запрос с id = " + requestId + " не найден"));
        List<ItemShortDto> items = itemRepository.findByRequestId(requestId).stream()
                .map(mapper::toItemShortDto)
                .collect(Collectors.toList());
        return mapper.toItemRequestWithItemsDto(request, items);
    }

    private List<ItemRequestWithItemsDto> mapWithItems(List<ItemRequest> requests) {
        List<Long> requestIds = requests.stream()
                .map(ItemRequest::getId)
                .collect(Collectors.toList());
        Map<Long, List<ItemShortDto>> itemsByRequest = itemRepository.findByRequestIdIn(requestIds).stream()
                .collect(Collectors.groupingBy(Item::getRequestId,
                        Collectors.mapping(mapper::toItemShortDto, Collectors.toList())));
        return requests.stream()
                .map(request -> mapper.toItemRequestWithItemsDto(
                        request,
                        itemsByRequest.getOrDefault(request.getId(), List.of())))
                .collect(Collectors.toList());
    }

    private void checkUserExists(long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("Пользователь с id = " + userId + " не найден");
        }
    }
}
