package ru.practicum.shareit.request.mapper;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.practicum.shareit.request.dto.ItemAnswerDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
import ru.practicum.shareit.request.model.ItemRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ItemRequestMapperTest {

    private static final Long ID = 10L;

    private ItemRequest request() {
        ItemRequest request = new ItemRequest();
        request.setId(ID);
        request.setDescription("Нужна дрель");
        request.setCreated(LocalDateTime.of(2026, 12, 8, 10, 0));
        return request;
    }

    @Test
    @DisplayName("toDto переносит id, описание и время создания")
    void shouldMapToDto() {
        ItemRequest request = request();

        ItemRequestDto dto = ItemRequestMapper.toDto(request);

        assertThat(dto.getId()).isEqualTo(ID);
        assertThat(dto.getDescription()).isEqualTo("Нужна дрель");
        assertThat(dto.getCreated()).isEqualTo(request.getCreated());
    }

    @Test
    @DisplayName("toWithAnswersDto переносит поля и список ответов")
    void shouldMapToWithAnswersDto() {
        ItemRequest request = request();
        List<ItemAnswerDto> answers = List.of(
                new ItemAnswerDto(100L, "Дрель", 2L),
                new ItemAnswerDto(101L, "Перфоратор", 3L)
        );

        ItemRequestWithAnswersDto dto = ItemRequestMapper.toWithAnswersDto(request, answers);

        assertThat(dto.getId()).isEqualTo(ID);
        assertThat(dto.getDescription()).isEqualTo("Нужна дрель");
        assertThat(dto.getCreated()).isEqualTo(request.getCreated());
        assertThat(dto.getItems()).isEqualTo(answers);
    }

    @Test
    @DisplayName("toAnswerDto вытаскивает id вещи, название и владельца из строки выборки")
    void shouldMapAnswerFromRow() {
        Object[] row = {100L, "Дрель", 2L};

        ItemAnswerDto answer = ItemRequestMapper.toAnswerDto(row);

        assertThat(answer.getId()).isEqualTo(100L);
        assertThat(answer.getName()).isEqualTo("Дрель");
        assertThat(answer.getOwnerId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("toAnswerDto принимает и BigDecimal/Integer из JDBC")
    void shouldMapAnswerFromRowWithOtherNumberTypes() {
        Object[] row = {java.math.BigDecimal.valueOf(100), "Дрель", Integer.valueOf(2)};

        ItemAnswerDto answer = ItemRequestMapper.toAnswerDto(row);

        assertThat(answer.getId()).isEqualTo(100L);
        assertThat(answer.getOwnerId()).isEqualTo(2L);
    }
}
