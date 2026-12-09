package ru.practicum.shareit.request.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemAnswerDto;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestWithAnswersDto;
import ru.practicum.shareit.request.service.ItemRequestService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ItemRequestController.class)
class ItemRequestControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private ItemRequestService service;

    @Test
    @DisplayName("POST /requests: 201 и тело созданного запроса")
    void postShouldCreateRequest() throws Exception {
        ItemRequestDto created = new ItemRequestDto(
                10L, "Нужна дрель", LocalDateTime.of(2026, 12, 8, 10, 0));
        when(service.addRequest(1L, new ItemRequestCreateDto("Нужна дрель")))
                .thenReturn(created);

        mvc.perform(post("/requests")
                        .header(USER_HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ItemRequestCreateDto("Нужна дрель"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.description").value("Нужна дрель"));

        verify(service).addRequest(eq(1L), eq(new ItemRequestCreateDto("Нужна дрель")));
    }

    @Test
    @DisplayName("POST /requests с пустым описанием: 400")
    void postShouldRejectBlankDescription() throws Exception {
        mvc.perform(post("/requests")
                        .header(USER_HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ItemRequestCreateDto("   "))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST /requests без заголовка пользователя: 400")
    void postShouldRequireUserHeader() throws Exception {
        mvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ItemRequestCreateDto("Нужна дрель"))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("POST /requests для несуществующего пользователя: 404")
    void postShouldThrow404WhenUserUnknown() throws Exception {
        when(service.addRequest(99L, new ItemRequestCreateDto("Нужна дрель")))
                .thenThrow(new NotFoundException("Пользователь 99 не найден"));

        mvc.perform(post("/requests")
                        .header(USER_HEADER, "99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(new ItemRequestCreateDto("Нужна дрель"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /requests: свои запросы, новые сверху")
    void getOwnShouldReturnNewestFirst() throws Exception {
        when(service.getOwnRequests(1L)).thenReturn(List.of(
                withItems(20L, 2), withItems(15L, 1)
        ));

        mvc.perform(get("/requests").header(USER_HEADER, "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].items", hasSize(2)))
                .andExpect(jsonPath("$[1].id").value(15))
                .andExpect(jsonPath("$[1].items", hasSize(1)));

        verify(service).getOwnRequests(1L);
    }

    @Test
    @DisplayName("GET /requests/all: параметры пагинации уходят в сервис")
    void getAllShouldUsePagination() throws Exception {
        when(service.getAllRequests(1L, 10, 5)).thenReturn(List.of());

        mvc.perform(get("/requests/all")
                        .header(USER_HEADER, "1")
                        .param("from", "10")
                        .param("size", "5"))
                .andExpect(status().isOk());

        verify(service).getAllRequests(1L, 10, 5);
    }

    @Test
    @DisplayName("GET /requests/all: кривая пагинация — 400")
    void getAllShouldRejectInvalidPagination() throws Exception {
        when(service.getAllRequests(1L, -1, 10))
                .thenThrow(new IllegalArgumentException("Параметры пагинации должны быть from >= 0 и size > 0"));

        mvc.perform(get("/requests/all").header(USER_HEADER, "1").param("from", "-1").param("size", "10"))
                .andExpect(status().isBadRequest());
    }


    @Test
    @DisplayName("GET /requests/{id}: 200 с ответами")
    void getByIdShouldReturnRequest() throws Exception {
        when(service.getRequest(1L, 20L)).thenReturn(withItems(20L, 2));

        mvc.perform(get("/requests/20").header(USER_HEADER, "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    @DisplayName("GET /requests/{id}: несуществующий запрос — 404")
    void getByIdShouldThrow404WhenUnknown() throws Exception {
        when(service.getRequest(1L, 77L)).thenThrow(new NotFoundException("Запрос 77 не найден"));

        mvc.perform(get("/requests/77").header(USER_HEADER, "1"))
                .andExpect(status().isNotFound());
    }

    private static ItemRequestWithAnswersDto withItems(long id, int itemsCount) {
        List<ItemAnswerDto> items = new ArrayList<>();
        for (long i = 0; i < itemsCount; i++) {
            items.add(new ItemAnswerDto(100L + i, "Вещь " + i, 2L + i));
        }
        return new ItemRequestWithAnswersDto(
                id,
                "Запрос " + id,
                LocalDateTime.of(2026, 12, 1, 12, 0),
                items);
    }
}
