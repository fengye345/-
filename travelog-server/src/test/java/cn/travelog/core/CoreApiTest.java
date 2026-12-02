package cn.travelog.core;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(CoreTestConfig.class)
class CoreApiTest {
    @LocalServerPort int port;
    @Autowired TestRestTemplate rest;

    private String base() { return "http://127.0.0.1:" + port + "/api/v2"; }

    @SuppressWarnings("unchecked")
    private Map<String, Object> body(ResponseEntity<Map> response) {
        return (Map<String, Object>) response.getBody();
    }

    private String login() {
        String phone = "139" + String.format("%08d", ThreadLocalRandom.current().nextInt(100000000));
        ResponseEntity<Map> response = rest.postForEntity(base() + "/auth/login",
                Map.of("phone", phone, "code", "123456"), Map.class);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> data = (Map<String, Object>) body(response).get("data");
        return (String) data.get("token");
    }

    private HttpHeaders auth(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Session-Token", token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Test
    @SuppressWarnings("unchecked")
    void newAccountIsEmptyAndCoreFlowWorks() {
        String token = login();

        ResponseEntity<Map> boxes = rest.exchange(base() + "/memory-boxes", HttpMethod.GET,
                new HttpEntity<>(auth(token)), Map.class);
        assertThat((List<?>) body(boxes).get("data")).isEmpty();

        ResponseEntity<Map> created = rest.exchange(base() + "/memory-boxes", HttpMethod.POST,
                new HttpEntity<>(Map.of("cityAdcode", "330100", "title", "杭州周末"), auth(token)), Map.class);
        assertThat(created.getStatusCode().value()).isEqualTo(200);
        Map<String, Object> box = (Map<String, Object>) body(created).get("data");
        String boxId = (String) box.get("id");
        assertThat(boxId).isNotBlank();

        ResponseEntity<Map> shared = rest.exchange(base() + "/memory-boxes/" + boxId + "/share-links",
                HttpMethod.POST, new HttpEntity<>(Map.of("ttlHours", 24), auth(token)), Map.class);
        assertThat(shared.getStatusCode().value()).isEqualTo(200);
        assertThat((String) ((Map<String, Object>) body(shared).get("data")).get("token")).isNotBlank();

        ResponseEntity<Map> answer = rest.exchange(base() + "/ai/chat", HttpMethod.POST,
                new HttpEntity<>(Map.of("cityAdcode", "330100", "question", "西湖怎么玩"), auth(token)), Map.class);
        Map<String, Object> ai = (Map<String, Object>) body(answer).get("data");
        assertThat(ai.get("noAnswer")).isEqualTo(false);
        assertThat((List<?>) ai.get("citations")).isNotEmpty();

        ResponseEntity<Map> manual = rest.exchange(base() + "/locations/manual", HttpMethod.POST,
                new HttpEntity<>(Map.of("cityAdcode", "330100"), auth(token)), Map.class);
        assertThat(manual.getStatusCode().value()).isEqualTo(200);
        assertThat(((Map<String, Object>) body(manual).get("data")).get("lit")).isEqualTo(true);
    }
}
