package ru.practicum.shareit.request.repository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import ru.practicum.shareit.request.model.ItemRequest;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ItemRequestRepositoryTest {

    @Autowired
    private ItemRequestRepository requestRepository;
    @Autowired
    private UserRepository userRepository;

    private User user(String name, String email) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        return userRepository.save(user);
    }

    private ItemRequest request(User requestor, String description, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setRequestorId(requestor.getId());
        request.setDescription(description);
        request.setCreated(created);
        return requestRepository.save(request);
    }

    @Test
    @DisplayName("findByRequestorIdOrderByCreatedDesc: только свои запросы, новые сверху")
    void shouldReturnOwnRequestsNewestFirst() {
        User alice = user("Alice", "alice-repo@mail.com");
        User bob = user("Bob", "bob-repo@mail.com");

        request(alice, "Старый", LocalDateTime.of(2026, 12, 1, 10, 0));
        request(alice, "Новый", LocalDateTime.of(2026, 12, 5, 10, 0));
        request(bob, "Чужой", LocalDateTime.of(2026, 12, 3, 10, 0));

        List<ItemRequest> own = requestRepository
                .findByRequestorIdOrderByCreatedDesc(alice.getId());

        assertThat(own).hasSize(2)
                .extracting(ItemRequest::getDescription)
                .containsExactly("Новый", "Старый");
    }

    @Test
    @DisplayName("findByRequestorIdNotOrderByCreatedDesc: только чужие, новые сверху, с пагинацией")
    void shouldReturnOthersRequestsNewestFirst() {
        User alice = user("Alice2", "alice2-repo@mail.com");
        User bob = user("Bob2", "bob2-repo@mail.com");

        request(bob, "Чужой старый", LocalDateTime.of(2026, 12, 1, 10, 0));
        request(alice, "Свой", LocalDateTime.of(2026, 12, 6, 10, 0));
        request(bob, "Чужой новый", LocalDateTime.of(2026, 12, 4, 10, 0));

        List<ItemRequest> others = requestRepository
                .findByRequestorIdNotOrderByCreatedDesc(alice.getId(), PageRequest.of(0, 10));

        assertThat(others).hasSize(2)
                .extracting(ItemRequest::getDescription)
                .containsExactly("Чужой новый", "Чужой старый");

        List<ItemRequest> firstPage = requestRepository
                .findByRequestorIdNotOrderByCreatedDesc(alice.getId(), PageRequest.of(0, 1));

        assertThat(firstPage).hasSize(1)
                .extracting(ItemRequest::getDescription)
                .containsExactly("Чужой новый");
    }
}
