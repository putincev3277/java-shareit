package ru.practicum.shareit.request.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithItemsDto;
import ru.practicum.shareit.request.mapper.ItemRequestMapper;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ItemRequestServiceImplTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;
    private static final Long REQUEST_ID = 10L;

    private final ItemRequestMapper mapper = new ItemRequestMapper();

    private ItemRequestRepository requestRepository;
    private UserRepository userRepository;
    private ItemRepository itemRepository;
    private ItemRequestServiceImpl requestService;

    @BeforeEach
    void setUp() {
        requestRepository = org.mockito.Mockito.mock(ItemRequestRepository.class);
        userRepository = org.mockito.Mockito.mock(UserRepository.class);
        itemRepository = org.mockito.Mockito.mock(ItemRepository.class);
        requestService = new ItemRequestServiceImpl(requestRepository, userRepository, itemRepository, mapper);
    }

    @Test
    void shouldCreateRequestWithRequestorAndCreated() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(requestRepository.save(any(ItemRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ItemRequestDto result = requestService.create(USER_ID, "Нужна дрель");

        ArgumentCaptor<ItemRequest> captor = ArgumentCaptor.forClass(ItemRequest.class);
        verify(requestRepository).save(captor.capture());
        ItemRequest saved = captor.getValue();

        assertThat(saved.getRequestor()).isEqualTo(USER_ID);
        assertThat(saved.getDescription()).isEqualTo("Нужна дрель");
        assertThat(saved.getCreated()).isNotNull();
        assertThat(result.getId()).isEqualTo(saved.getId());
        assertThat(result.getDescription()).isEqualTo(saved.getDescription());
    }

    @Test
    void shouldReturn404WhenCreatingRequestForMissingUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> requestService.create(USER_ID, "Нужна дрель"))
                .isInstanceOf(NotFoundException.class);

        verify(requestRepository, never()).save(any(ItemRequest.class));
    }

    @Test
    void shouldReturnOwnRequestsSortedByCreatedDescWithItems() {
        LocalDateTime newer = LocalDateTime.now().minusHours(1);
        LocalDateTime older = LocalDateTime.now().minusHours(2);
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(requestRepository.findByRequestorOrderByCreatedDesc(USER_ID))
                .thenReturn(List.of(request(REQUEST_ID, USER_ID, newer), request(11L, USER_ID, older)));
        when(itemRepository.findByRequestIdIn(List.of(REQUEST_ID, 11L)))
                .thenReturn(List.of(item(1L, user(OTHER_USER_ID, "Boris"), REQUEST_ID)));

        List<ItemRequestWithItemsDto> result = requestService.getUserRequests(USER_ID);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(REQUEST_ID);
        assertThat(result.get(1).getId()).isEqualTo(11L);
        assertThat(result.get(0).getItems()).hasSize(1);
        assertThat(result.get(0).getItems().get(0).getName()).isEqualTo("Item");
        assertThat(result.get(1).getItems()).isEmpty();
    }

    @Test
    void shouldReturn404WhenGettingOwnRequestsForMissingUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> requestService.getUserRequests(USER_ID))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldReturnOtherUsersRequestsWithPagination() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        org.springframework.data.domain.Pageable expected = org.springframework.data.domain.PageRequest.of(
                1, 2, org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "created"));
        when(requestRepository.findByRequestorNot(USER_ID, expected))
                .thenReturn(List.of(request(20L, OTHER_USER_ID, LocalDateTime.now())));

        List<ItemRequestWithItemsDto> result = requestService.getAllRequests(USER_ID, 2, 2);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(20L);
        verify(requestRepository).findByRequestorNot(USER_ID, expected);
    }

    @Test
    void shouldReturn404WhenGettingOtherRequestsForMissingUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> requestService.getAllRequests(USER_ID, 0, 10))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldReturnRequestByIdWithItems() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(requestRepository.findById(REQUEST_ID))
                .thenReturn(Optional.of(request(REQUEST_ID, OTHER_USER_ID, LocalDateTime.now())));
        when(itemRepository.findByRequestId(REQUEST_ID))
                .thenReturn(List.of(item(1L, user(OTHER_USER_ID, "Boris"), REQUEST_ID)));

        ItemRequestWithItemsDto result = requestService.getRequestById(USER_ID, REQUEST_ID);

        assertThat(result.getId()).isEqualTo(REQUEST_ID);
        assertThat(result.getRequestor()).isEqualTo(OTHER_USER_ID);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getOwnerId()).isEqualTo(OTHER_USER_ID);
    }

    @Test
    void shouldReturn404WhenRequestIsMissing() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(requestRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> requestService.getRequestById(USER_ID, 99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldReturn404WhenGettingRequestForMissingUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> requestService.getRequestById(USER_ID, REQUEST_ID))
                .isInstanceOf(NotFoundException.class);
    }

    private User user(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@mail.com");
        return user;
    }

    private ItemRequest request(Long id, Long requestorId, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setId(id);
        request.setRequestor(requestorId);
        request.setDescription("Описание " + id);
        request.setCreated(created);
        return request;
    }

    private Item item(Long id, User owner, Long requestId) {
        Item item = new Item();
        item.setId(id);
        item.setOwner(owner);
        item.setName("Item");
        item.setDescription("Description");
        item.setAvailable(true);
        item.setRequestId(requestId);
        return item;
    }
}
