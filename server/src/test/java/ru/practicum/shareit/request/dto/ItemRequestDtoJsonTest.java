package ru.practicum.shareit.request.dto;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ItemRequestDtoJsonTest {

    @Autowired
    private JacksonTester<ItemRequestDto> json;

    @Test
    void shouldSerializeCreatedWithIsoFormat() throws Exception {
        ItemRequestDto dto = new ItemRequestDto(
                1L, "Нужна дрель", LocalDateTime.of(2026, 12, 8, 12, 30, 45));

        JsonContent<ItemRequestDto> result = json.write(dto);

        assertThat(result).extractingJsonPathNumberValue("$.id").isEqualTo(1);
        assertThat(result).extractingJsonPathStringValue("$.description").isEqualTo("Нужна дрель");
        assertThat(result).extractingJsonPathStringValue("$.created")
                .isEqualTo("2026-12-08T12:30:45");
    }

    @Test
    void shouldDeserializeCreatedFromIsoString() throws Exception {
        String content = "{\"id\": 1, \"description\": \"Нужна дрель\", \"created\": \"2026-12-08T12:30:45\"}";

        ItemRequestDto dto = json.parseObject(content);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getDescription()).isEqualTo("Нужна дрель");
        assertThat(dto.getCreated()).isEqualTo(LocalDateTime.of(2026, 12, 8, 12, 30, 45));
    }
}
