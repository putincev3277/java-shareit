package ru.practicum.shareit.request.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemAnswerDto;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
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
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ItemRequestDto addRequest(Long userId, ItemRequestCreateDto dto) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));

        ItemRequest request = new ItemRequest();
        request.setDescription(dto.getDescription());
        request.setRequestorId(userId);
        request.setCreated(LocalDateTime.now());

        return ItemRequestMapper.toDto(requestRepository.save(request));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemRequestWithAnswersDto> getOwnRequests(Long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));

        List<ItemRequest> requests = requestRepository.findByRequestorIdOrderByCreatedDesc(userId);
        Map<Long, List<ItemAnswerDto>> answersByRequestId = loadAnswers(requests);

        return toWithAnswers(requests, answersByRequestId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemRequestWithAnswersDto> getAllRequests(Long userId, Integer from, Integer size) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));

        if (from == null || size == null || from < 0 || size <= 0) {
            throw new IllegalArgumentException("Параметры пагинации должны быть from >= 0 и size > 0");
        }
        int page = from / size;
        PageRequest pageRequest = PageRequest.of(page, size);

        List<ItemRequest> requests =
                requestRepository.findByRequestorIdNotOrderByCreatedDesc(userId, pageRequest);
        Map<Long, List<ItemAnswerDto>> answersByRequestId = loadAnswers(requests);

        return toWithAnswers(requests, answersByRequestId);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemRequestWithAnswersDto getRequest(Long userId, Long requestId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));

        ItemRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Запрос с ID " + requestId + " не найден"));

        Map<Long, List<ItemAnswerDto>> answersByRequestId = loadAnswers(List.of(request));
        return ItemRequestMapper.toWithAnswersDto(
                request,
                answersByRequestId.getOrDefault(request.getId(), List.of()));
    }

    /**
     * Загружает ответы (вещи) для всех переданных запросов одним обращением к базе
     * и группирует их по идентификатору запроса. Защита от N+1.
     */
    private Map<Long, List<ItemAnswerDto>> loadAnswers(List<ItemRequest> requests) {
        List<Long> requestIds = requests.stream().map(ItemRequest::getId).toList();
        if (requestIds.isEmpty()) {
            return Map.of();
        }
        return itemRepository.findAnswerRowsByRequestIds(requestIds).stream()
                .collect(Collectors.groupingBy(
                        row -> ((Number) row[3]).longValue(),
                        Collectors.mapping(ItemRequestMapper::toAnswerDto, Collectors.toList())));
    }

    private List<ItemRequestWithAnswersDto> toWithAnswers(List<ItemRequest> requests,
                                                          Map<Long, List<ItemAnswerDto>> answersByRequestId) {
        return requests.stream()
                .map(request -> ItemRequestMapper.toWithAnswersDto(
                        request,
                        answersByRequestId.getOrDefault(request.getId(), List.of())))
                .toList();
    }
}
