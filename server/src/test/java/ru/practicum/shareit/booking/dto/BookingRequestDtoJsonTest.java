package ru.practicum.shareit.booking.dto;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class BookingRequestDtoJsonTest {

    @Autowired
    private JacksonTester<BookingRequestDto> json;

    @Test
    void shouldSerializeBookingRequestFields() throws Exception {
        BookingRequestDto dto = new BookingRequestDto(
                5L, LocalDateTime.of(2026, 12, 8, 12, 30, 45), LocalDateTime.of(2026, 12, 8, 14, 30, 45));

        JsonContent<BookingRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.itemId").isEqualTo(5);
        assertThat(result).extractingJsonPathStringValue("$.start").isEqualTo("2026-12-08T12:30:45");
        assertThat(result).extractingJsonPathStringValue("$.end").isEqualTo("2026-12-08T14:30:45");
    }

    @Test
    void shouldDeserializeBookingRequestFields() throws Exception {
        String content = "{\"itemId\": 5, \"start\": \"2026-12-08T12:30:45\", \"end\": \"2026-12-08T14:30:45\"}";

        BookingRequestDto dto = json.parseObject(content);

        assertThat(dto.getItemId()).isEqualTo(5L);
        assertThat(dto.getStart()).isEqualTo(LocalDateTime.of(2026, 12, 8, 12, 30, 45));
        assertThat(dto.getEnd()).isEqualTo(LocalDateTime.of(2026, 12, 8, 14, 30, 45));
    }
}
