package ru.practicum.shareit.item.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.CommentRepository;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ItemServiceImplIntegrationTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CommentRepository commentRepository;

    private User owner;
    private User booker;
    private Item item;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(user("Owner"));
        booker = userRepository.save(user("Booker"));
        item = itemRepository.save(item());
    }

    @AfterEach
    void cleanUp() {
        commentRepository.deleteAll();
        bookingRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("getOwnerItemsWithBookingDates: на живой БД собираются last/next booking и комментарии")
    void shouldFillBookingsAndCommentsForOwnerItems() {
        // прошедшее APPROVED — кандидат в lastBooking
        Booking last = bookingRepository.save(booking(BookingStatus.APPROVED,
                LocalDateTime.now().minusHours(2), LocalDateTime.now().minusHours(1)));
        // будущее APPROVED — кандидат в nextBooking
        Booking next = bookingRepository.save(booking(BookingStatus.APPROVED,
                LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));
        // прошедшее REJECTED — не должно попасть в lastBooking
        bookingRepository.save(booking(BookingStatus.REJECTED,
                LocalDateTime.now().minusHours(4), LocalDateTime.now().minusHours(3)));
        commentRepository.save(comment());

        List<ItemDto> result = itemService.getOwnerItemsWithBookingDates(owner.getId());

        assertThat(result).hasSize(1);

        ItemDto dto = result.get(0);
        assertThat(dto.getId()).isEqualTo(item.getId());

        assertThat(dto.getLastBooking()).isNotNull();
        assertThat(dto.getLastBooking().getId()).isEqualTo(last.getId());

        assertThat(dto.getNextBooking()).isNotNull();
        assertThat(dto.getNextBooking().getId()).isEqualTo(next.getId());

        assertThat(dto.getComments()).hasSize(1);
        assertThat(dto.getComments().get(0).getText()).isEqualTo("Text");
    }

    @Test
    @DisplayName("getOwnerItemsWithBookingDates: у вещи без бронирований last/next остаются null")
    void shouldLeaveBookingsNullWhenItemHasNone() {
        List<ItemDto> result = itemService.getOwnerItemsWithBookingDates(owner.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLastBooking()).isNull();
        assertThat(result.get(0).getNextBooking()).isNull();
        assertThat(result.get(0).getComments()).isEmpty();
    }

    private User user(String name) {
        User user = new User();
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@mail.com");
        return user;
    }

    private Item item() {
        Item item = new Item();
        item.setOwner(owner);
        item.setName("Item");
        item.setDescription("Description");
        item.setAvailable(true);
        return item;
    }

    private Booking booking(BookingStatus status, LocalDateTime start, LocalDateTime end) {
        Booking booking = new Booking();
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(status);
        return booking;
    }

    private Comment comment() {
        Comment comment = new Comment();
        comment.setItem(item);
        comment.setAuthor(booker);
        comment.setText("Text");
        comment.setCreated(LocalDateTime.now().minusMinutes(5));
        return comment;
    }
}
