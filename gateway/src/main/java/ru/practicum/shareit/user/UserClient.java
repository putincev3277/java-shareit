// gateway/src/main/java/ru/practicum/shareit/user/UserClient.java
package ru.practicum.shareit.user;

import org.springframework.lang.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.shareit.client.BaseClient;

import java.util.Map;

@Service
public class UserClient extends BaseClient {
    private static final String API_PREFIX = "/users";

    public UserClient(@Value("${shareit-server.url}") String serverUrl, RestTemplateBuilder builder) {
        super(builder
                .uriTemplateHandler(new DefaultUriBuilderFactory(serverUrl + API_PREFIX))
                .requestFactory(() -> new HttpComponentsClientHttpRequestFactory())
                .build());
    }

    public ResponseEntity<Object> findAll(@Nullable String nameFragment) {
        Map<String, Object> parameters = nameFragment != null
                ? Map.of("nameFragment", nameFragment)
                : null;
        return get("", null, parameters);
    }


    public ResponseEntity<Object> findById(long id) {
        return get("/" + id);
    }

    public <T> ResponseEntity<Object> create(T dto) {
        return post("", dto);
    }

    public <T> ResponseEntity<Object> update(long id, T dto) {
        return patch("/" + id, dto);
    }

    public ResponseEntity<Object> delete(long id) {
        return delete("/" + id);
    }
}
