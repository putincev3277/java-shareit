package ru.practicum.shareit.request.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.request.dto.ItemAnswerDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.request.repository.ItemRequestRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ItemRequestServiceImplIntegrationTest {

    @Autowired
    private ItemRequestService requestService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRequestRepository requestRepository;

    @Autowired
    private ItemRepository itemRepository;

    private User requestor;
    private User other;

    @BeforeEach
    void setUp() {
        requestor = userRepository.save(user("Requestor"));
        other = userRepository.save(user("Other"));
    }

    @AfterEach
    void cleanUp() {
        itemRepository.deleteAll();
        requestRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("getOwnRequests: свои запросы, новые → старые, с ответами из БД")
    void shouldReturnOwnRequestsNewestFirstWithAnswers() {
        ItemRequest old = savedRequest(requestor, "Нужна дрель", LocalDateTime.now().minusHours(2));
        ItemRequest recent = savedRequest(requestor, "Нужен перфоратор", LocalDateTime.now().minusHours(1));

        itemRepository.save(item(other, "Дрель Bosch", old));
        itemRepository.save(item(other, "Дрель Makita", old));

        List<ItemRequestWithAnswersDto> result = requestService.getOwnRequests(requestor.getId());

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(recent.getId());
        assertThat(result.get(1).getId()).isEqualTo(old.getId());

        assertThat(result.get(1).getItems()).hasSize(2);
        assertThat(result.get(1).getItems())
                .extracting(ItemAnswerDto::getName)
                .containsExactlyInAnyOrder("Дрель Bosch", "Дрель Makita");
        assertThat(result.get(1).getItems())
                .allSatisfy(answer -> assertThat(answer.getOwnerId()).isEqualTo(other.getId()));

        assertThat(result.get(0).getItems()).isEmpty();
    }

    @Test
    @DisplayName("getAllRequests: только чужие запросы, новые → старые, с пагинацией")
    void shouldReturnOnlyOtherUsersRequestsPaginated() {
        savedRequest(requestor, "Мой запрос", LocalDateTime.now());
        ItemRequest oldest = savedRequest(other, "Чужой 1", LocalDateTime.now().minusHours(2));
        ItemRequest newest = savedRequest(other, "Чужой 2", LocalDateTime.now().minusHours(1));

        List<ItemRequestWithAnswersDto> result =
                requestService.getAllRequests(requestor.getId(), 0, 10);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ItemRequestWithAnswersDto::getId)
                .containsExactly(newest.getId(), oldest.getId());

        assertThatThrownBy(() -> requestService.getAllRequests(requestor.getId(), 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("getRequest: один запрос с ответами; несуществующий — 404")
    void shouldReturnSingleRequestWithAnswersAnd404ForMissing() {
        ItemRequest request = savedRequest(requestor, "Нужна дрель", LocalDateTime.now().minusHours(1));
        itemRepository.save(item(other, "Дрель Bosch", request));

        ItemRequestWithAnswersDto result = requestService.getRequest(other.getId(), request.getId());

        assertThat(result.getId()).isEqualTo(request.getId());
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getName()).isEqualTo("Дрель Bosch");

        assertThatThrownBy(() -> requestService.getRequest(other.getId(), 999L))
                .isInstanceOf(NotFoundException.class);
    }

    private User user(String name) {
        User user = new User();
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@mail.com");
        return user;
    }

    private ItemRequest savedRequest(User requestor, String description, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setDescription(description);
        request.setRequestorId(requestor.getId());
        request.setCreated(created);
        return requestRepository.save(request);
    }

    private Item item(User owner, String name, ItemRequest request) {
        Item item = new Item();
        item.setOwner(owner);
        item.setName(name);
        item.setDescription("Description");
        item.setAvailable(true);
        item.setRequestId(request.getId());
        return item;
    }
}
