package ru.practicum.shareit.request.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
import ru.practicum.shareit.request.mapper.ItemRequestMapper;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.request.service.ItemRequestServiceImpl;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemRequestServiceImplTest {

    @Mock
    private ItemRequestRepository requestRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ItemRequestServiceImpl service;

    @Captor
    private ArgumentCaptor<ItemRequest> requestCaptor;

    @Test
    void addRequestShouldSaveWithRequestorAndCreated() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));
        when(requestRepository.save(any(ItemRequest.class))).thenAnswer(inv -> {
            ItemRequest r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        service.addRequest(1L, new ItemRequestCreateDto("Нужна дрель"));

        verify(requestRepository).save(requestCaptor.capture());
        ItemRequest saved = requestCaptor.getValue();
        assertEquals(1L, saved.getRequestorId());
        assertEquals("Нужна дрель", saved.getDescription());
        assertEquals(LocalDateTime.now().withNano(0), saved.getCreated().withNano(0));
    }

    @Test
    void addRequestShouldThrowWhenUserUnknown() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.addRequest(99L, new ItemRequestCreateDto("Нужна дрель")));
        verify(requestRepository, never()).save(any());
    }

    @Test
    void getOwnRequestsShouldGroupAnswersByRequest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));

        ItemRequest newer = request(20L);
        ItemRequest older = request(15L);
        when(requestRepository.findByRequestorIdOrderByCreatedDesc(1L))
                .thenReturn(List.of(newer, older));

        // строки выборки: [itemId, name, ownerId, requestId]
        when(itemRepository.findAnswerRowsByRequestIds(anyCollection())).thenReturn(List.of(
                new Object[]{100L, "Дрель-1", 2L, 20L},
                new Object[]{101L, "Дрель-2", 3L, 20L},
                new Object[]{102L, "Перфоратор", 4L, 15L}
        ));

        List<ItemRequestWithAnswersDto> result = service.getOwnRequests(1L);

        assertEquals(2, result.size());
        assertEquals(20L, result.get(0).getId());
        assertEquals(15L, result.get(1).getId());
        assertEquals(2, result.get(0).getItems().size());
        assertEquals(100L, result.get(0).getItems().get(0).getId());
        assertEquals(1, result.get(1).getItems().size());
        assertEquals(102L, result.get(1).getItems().get(0).getId());
    }

    @Test
    void getAllRequestsShouldUsePaginationAndExcludeOwn() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));
        when(requestRepository.findByRequestorIdNotOrderByCreatedDesc(any(), any()))
                .thenReturn(List.of());

        List<ItemRequestWithAnswersDto> result = service.getAllRequests(1L, 0, 10);

        assertEquals(0, result.size());
        verify(requestRepository).findByRequestorIdNotOrderByCreatedDesc(any(), any());
    }


    @Test
    void getAllRequestsShouldRejectInvalidPagination() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));

        assertThrows(IllegalArgumentException.class, () -> service.getAllRequests(1L, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> service.getAllRequests(1L, 0, 0));
    }

    @Test
    void getRequestShouldThrowWhenRequestUnknown() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));
        when(requestRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getRequest(1L, 77L));
    }

    private static ItemRequest request(long id) {
        ItemRequest r = new ItemRequest();
        r.setId(id);
        r.setDescription("Запрос " + id);
        r.setRequestorId(1L);
        r.setCreated(LocalDateTime.now().minusDays(id % 2));
        return r;
    }
}
