package ru.practicum.shareit.booking.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingRequestDto;
import ru.practicum.shareit.booking.dto.BookingState;
import ru.practicum.shareit.booking.model.Booking;
import ru.practicum.shareit.booking.model.BookingStatus;
import ru.practicum.shareit.booking.repository.BookingRepository;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.exception.WrongStateException;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.item.repository.ItemRepository;
import ru.practicum.shareit.user.model.User;
import ru.practicum.shareit.user.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class BookingServiceImplIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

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
        bookingRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("createBooking: валидное бронирование сохраняется; свои вещи и недоступные вещи — отказ")
    void shouldCreateBookingAndRejectInvalidOnes() {
        BookingRequestDto dto = request(LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2));

        BookingDto created = bookingService.createBooking(booker.getId(), dto);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getItem().getId()).isEqualTo(item.getId());
        assertThat(created.getBooker().getId()).isEqualTo(booker.getId());

        // владелец бронирует свою вещь
        assertThatThrownBy(() -> bookingService.createBooking(owner.getId(), dto))
                .isInstanceOf(NotFoundException.class);

        // вещь недоступна
        item.setAvailable(false);
        itemRepository.save(item);
        assertThatThrownBy(() -> bookingService.createBooking(booker.getId(), dto))
                .isInstanceOf(WrongStateException.class);
    }

    @Test
    @DisplayName("approveOrReject: WAITING → APPROVED; повторное изменение — ошибка; не владелец — 403")
    void shouldApproveOnceAndProtectOwnership() {
        Booking booking = bookingRepository.save(booking(BookingStatus.WAITING,
                LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        BookingDto approved = bookingService.approveOrReject(booking.getId(), true, owner.getId());
        assertThat(approved.getStatus()).isEqualTo(BookingStatus.APPROVED);

        // повторное изменение уже изменённого
        assertThatThrownBy(() -> bookingService.approveOrReject(booking.getId(), false, owner.getId()))
                .isInstanceOf(WrongStateException.class);

        // не владелец вещи
        Booking other = bookingRepository.save(booking(BookingStatus.WAITING,
                LocalDateTime.now().plusHours(3), LocalDateTime.now().plusHours(4)));
        assertThatThrownBy(() -> bookingService.approveOrReject(other.getId(), true, booker.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("getBookingsByUser: CURRENT, PAST и FUTURE корректно делят бронирования на живой БД")
    void shouldSplitBookingsByStates() {
        bookingRepository.save(booking(BookingStatus.APPROVED,
                LocalDateTime.now().minusHours(2), LocalDateTime.now().plusHours(1)));  // current
        Booking past = bookingRepository.save(booking(BookingStatus.APPROVED,
                LocalDateTime.now().minusHours(4), LocalDateTime.now().minusHours(1))); // past
        Booking future = bookingRepository.save(booking(BookingStatus.WAITING,
                LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));   // future

        List<BookingDto> current = bookingService.getBookingsByUser(booker.getId(), BookingState.CURRENT);
        List<BookingDto> pastDtos = bookingService.getBookingsByUser(booker.getId(), BookingState.PAST);
        List<BookingDto> futureDtos = bookingService.getBookingsByUser(booker.getId(), BookingState.FUTURE);

        assertThat(current).hasSize(1);
        assertThat(pastDtos).extracting(BookingDto::getId).containsExactly(past.getId());
        assertThat(futureDtos).extracting(BookingDto::getId).containsExactly(future.getId());
    }

    @Test
    @DisplayName("getBookingsByOwner: только бронирования своих вещей; без вещей — 404")
    void shouldReturnOnlyOwnItemsBookings() {
        Booking own = bookingRepository.save(booking(BookingStatus.WAITING,
                LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        User stranger = userRepository.save(user("Stranger"));
        Item strangersItem = itemRepository.save(item(stranger, "Чужая дрель"));
        Booking strangersBooking = bookingRepository.save(bookingOn(strangersItem, BookingStatus.WAITING,
                LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2)));

        User nobody = userRepository.save(user("Nobody")); // ни одной вещи

        List<BookingDto> ownerResult = bookingService.getBookingsByOwner(owner.getId(), BookingState.ALL);
        assertThat(ownerResult).extracting(BookingDto::getId).containsExactly(own.getId());

        // у stranger есть своя вещь — он видит только её бронирование
        List<BookingDto> strangerResult = bookingService.getBookingsByOwner(stranger.getId(), BookingState.ALL);
        assertThat(strangerResult).extracting(BookingDto::getId).containsExactly(strangersBooking.getId());

        // пользователь без вещей — 404
        assertThatThrownBy(() -> bookingService.getBookingsByOwner(nobody.getId(), BookingState.ALL))
                .isInstanceOf(NotFoundException.class);
    }


    private User user(String name) {
        User user = new User();
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@mail.com");
        return user;
    }

    private Item item() {
        return item(owner, "Дрель");
    }

    private Item item(User itemOwner, String name) {
        Item item = new Item();
        item.setOwner(itemOwner);
        item.setName(name);
        item.setDescription("Description");
        item.setAvailable(true);
        return item;
    }

    private BookingRequestDto request(LocalDateTime start, LocalDateTime end) {
        BookingRequestDto dto = new BookingRequestDto();
        dto.setItemId(item.getId());
        dto.setStart(start);
        dto.setEnd(end);
        return dto;
    }

    private Booking booking(BookingStatus status, LocalDateTime start, LocalDateTime end) {
        return bookingOn(item, status, start, end);
    }

    private Booking bookingOn(Item targetItem, BookingStatus status,
                              LocalDateTime start, LocalDateTime end) {
        Booking booking = new Booking();
        booking.setItem(targetItem);
        booking.setBooker(booker);
        booking.setStart(start);
        booking.setEnd(end);
        booking.setStatus(status);
        return booking;
    }
}
