package ru.practicum.shareit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;


import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationFlowTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";
    private static final Path SERVER_JAR =
            Path.of("..", "server", "target", "shareit-server-0.0.1-SNAPSHOT.jar");

    private static Process serverProcess;
    private static int serverPort = -1;


    @LocalServerPort
    private int gatewayPort;

    @Autowired
    private ObjectMapper objectMapper;

    private final RestTemplate http = new RestTemplate(new HttpComponentsClientHttpRequestFactory());
    ;

    @DynamicPropertySource
    static void serverUrl(DynamicPropertyRegistry registry) {
        startServer();
        registry.add("shareit-server.url", () -> "http://localhost:" + serverPort);
    }


    @AfterAll
    static void stopServer() {
        closeServer();
    }

    @Test
    void shouldPassFullBookingFlowThroughGateway() {
        long ownerId = createUser("Owner", uniqueEmail("owner"));
        long bookerId = createUser("Booker", uniqueEmail("booker"));
        long itemId = createItem(ownerId);
        long bookingId = createBooking(bookerId, itemId);

        approve(ownerId, bookingId);

        JsonNode forOwner = get("/items/" + itemId, ownerId);
        assertThat(forOwner.path("nextBooking").path("id").asLong()).isEqualTo(bookingId);

        JsonNode forBooker = get("/items/" + itemId, bookerId);
        assertThat(forBooker.path("nextBooking").isNull()
                || forBooker.path("nextBooking").isMissingNode()).isTrue();

        // комментарий до завершённого бронирования сервер не примет
        ResponseEntity<String> denied =
                post("/items/" + itemId + "/comment", bookerId, Map.of("text", "Too early"));
        assertThat(denied.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void shouldSurviveServerRestart() {
        closeServer();
        startServer();

        ResponseEntity<String> created = post("/users", null,
                Map.of("name", "After Restart", "email", uniqueEmail("after-restart")));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void shouldPassFullItemRequestFlowThroughGateway() {
        long requestorId = createUser("Requestor", uniqueEmail("requestor"));
        long otherId = createUser("Other", uniqueEmail("other"));

        ResponseEntity<String> created =
                post("/requests", requestorId, Map.of("description", "Нужна дрель"));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long requestId = read(created.getBody()).path("id").asLong();

        // свои запросы видит только автор
        JsonNode own = get("/requests", requestorId);
        assertThat(own).hasSize(1);
        assertThat(own.get(0).path("id").asLong()).isEqualTo(requestId);

        // чужие запросы видны в /requests/all, своих у other нет
        assertThat(get("/requests", otherId)).isEmpty();
        JsonNode all = get("/requests/all", otherId);
        assertThat(all).hasSize(1);
        assertThat(all.get(0).path("id").asLong()).isEqualTo(requestId);

        // получение по id
        JsonNode byId = get("/requests/" + requestId, otherId);
        assertThat(byId.path("id").asLong()).isEqualTo(requestId);

        // несуществующий запрос — 404
        ResponseEntity<String> notFound =
                exchange(HttpMethod.GET, "/requests/999999", requestorId, null);
        assertThat(notFound.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // несуществующий пользователь — 404
        ResponseEntity<String> unknownUser =
                post("/requests", 999_999L, Map.of("description", "Что-нибудь"));
        assertThat(unknownUser.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // пустое описание — 400 (валидация на gateway)
        ResponseEntity<String> blank =
                post("/requests", requestorId, Map.of("description", "  "));
        assertThat(blank.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // кривая пагинация — 400 (валидация на gateway)
        ResponseEntity<String> badPage =
                exchange(HttpMethod.GET, "/requests/all?from=-1&size=10", otherId, null);
        assertThat(badPage.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }



    private static void startServer() {
        if (serverProcess != null && serverProcess.isAlive()) {
            return;
        }
        try {
            if (serverPort < 0) {
                serverPort = freePort();
            }
            Path logFile = Path.of("target", "server-it.log");
            serverProcess = new ProcessBuilder(
                    "java", "-jar", SERVER_JAR.toString(),
                    "--server.port=" + serverPort,
                    "--spring.datasource.driver-class-name=org.h2.Driver",
                    "--spring.datasource.url=jdbc:h2:mem:gateway_it_" + System.nanoTime()
                            + ";DB_CLOSE_DELAY=-1",
                    "--spring.datasource.username=sa",
                    "--spring.datasource.password="
            ).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.to(logFile.toFile()))
                    .start();
            waitUntilHealthy();
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось запустить сервер из " + SERVER_JAR, e);
        }
    }


    private static void closeServer() {
        if (serverProcess != null && serverProcess.isAlive()) {
            serverProcess.destroy();
            try {
                if (!serverProcess.waitFor(10, TimeUnit.SECONDS)) {
                    serverProcess.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        serverProcess = null;
    }

    private static void waitUntilHealthy() {
        long deadline = System.currentTimeMillis() + 60_000;
        while (System.currentTimeMillis() < deadline) {
            if (!serverProcess.isAlive()) {
                throw new IllegalStateException("Сервер упал при старте");
            }
            if (isUp()) {
                return;
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        throw new IllegalStateException("Сервер не поднялся за 60 секунд");
    }

    private static boolean isUp() {
        try {
            HttpURLConnection connection = (HttpURLConnection) URI
                    .create("http://localhost:" + serverPort + "/actuator/health")
                    .toURL().openConnection();
            connection.setConnectTimeout(500);
            connection.setReadTimeout(500);
            int code = connection.getResponseCode();
            connection.disconnect();
            return code == HttpStatus.OK.value();
        } catch (IOException e) {
            return false;
        }
    }

    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private long createUser(String name, String email) {
        ResponseEntity<String> resp = post("/users", null, Map.of("name", name, "email", email));
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return read(resp.getBody()).path("id").asLong();
    }

    private long createItem(long ownerId) {
        ResponseEntity<String> resp = post("/items", ownerId, Map.of(
                "name", "Drill", "description", "Good drill", "available", true));
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        return read(resp.getBody()).path("id").asLong();
    }

    private long createBooking(long bookerId, long itemId) {
        ResponseEntity<String> resp = post("/bookings", bookerId, Map.of(
                "itemId", itemId,
                "start", LocalDateTime.now().plusDays(1).toString(),
                "end", LocalDateTime.now().plusDays(2).toString()));
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        return read(resp.getBody()).path("id").asLong();
    }

    private void approve(long ownerId, long bookingId) {
        ResponseEntity<String> resp = exchange(HttpMethod.PATCH,
                "/bookings/" + bookingId + "?approved=true", ownerId, null);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
    }

    private JsonNode get(String path, long userId) {
        ResponseEntity<String> resp = exchange(HttpMethod.GET, path, userId, null);
        assertThat(resp.getStatusCode().is2xxSuccessful()).isTrue();
        return read(resp.getBody());
    }

    private ResponseEntity<String> post(String path, Long userId, Object body) {
        return exchange(HttpMethod.POST, path, userId, body);
    }

    private ResponseEntity<String> exchange(HttpMethod method, String path, Long userId, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (userId != null) {
            headers.set(USER_HEADER, String.valueOf(userId));
        }
        try {
            return http.exchange(url(path), method,
                    new HttpEntity<>(body == null ? null : toJson(body), headers), String.class);
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode())
                    .headers(e.getResponseHeaders())
                    .body(e.getResponseBodyAsString());
        }
    }

    private String url(String path) {
        return "http://localhost:" + gatewayPort + path;
    }

    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode read(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String uniqueEmail(String label) {
        return "it-" + label + "-" + System.nanoTime() + "@mail.com";
    }
}
