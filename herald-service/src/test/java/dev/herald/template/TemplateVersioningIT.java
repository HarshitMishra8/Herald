package dev.herald.template;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;

import dev.herald.support.IntegrationTest;

class TemplateVersioningIT extends IntegrationTest {

    private static final String BASE = "/v1/templates/welcome/SMS";

    private Map<?, ?> publish(String body, boolean activate) {
        var res = http.postForEntity(BASE + "/versions", Map.of("body", body, "activate", activate), Map.class);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return res.getBody();
    }

    private String preview(String query) {
        return (String) http.postForObject(BASE + "/preview" + query, Map.of("name", "Asha"), Map.class).get("body");
    }

    @Test
    void newVersionsDoNotGoLiveUntilActivated() {
        var v1 = publish("Hi {{name}}", true);
        var v2 = publish("Hello {{name}}, welcome aboard", false);

        assertThat(v1.get("version")).isEqualTo(1);
        assertThat(v2.get("version")).isEqualTo(2);
        assertThat(preview("")).isEqualTo("Hi Asha");
        assertThat(preview("?version=2")).isEqualTo("Hello Asha, welcome aboard");

        http.postForEntity(BASE + "/versions/2/activate", null, Map.class);
        assertThat(preview("")).isEqualTo("Hello Asha, welcome aboard");

        // rollback
        http.postForEntity(BASE + "/versions/1/activate", null, Map.class);
        assertThat(preview("")).isEqualTo("Hi Asha");

        List<Map<String, Object>> all = http.exchange(
                RequestEntity.get("/v1/templates/welcome").build(),
                new ParameterizedTypeReference<List<Map<String, Object>>>() { }).getBody();
        assertThat(all).extracting(t -> t.get("active")).containsExactly(true, false);
    }

    @Test
    void brokenTemplateIsRejected() {
        var res = http.postForEntity(BASE + "/versions", Map.of("body", "{{#each items}}oops", "activate", true),
                Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.sql("select count(*) from templates").query(Integer.class).single()).isZero();
    }

    @Test
    void activatingUnknownVersionIs404() {
        publish("Hi", true);

        var res = http.exchange(BASE + "/versions/9/activate", HttpMethod.POST, null, Map.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
