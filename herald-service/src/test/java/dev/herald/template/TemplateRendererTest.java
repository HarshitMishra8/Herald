package dev.herald.template;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.Test;

import dev.herald.common.Channel;

class TemplateRendererTest {

    private final TemplateRenderer renderer = new TemplateRenderer();

    private static Template template(long id, Channel channel, String subject, String body) {
        return new Template(id, "test", channel, 3, subject, body, true, "me", Instant.now());
    }

    @Test
    void escapesHtmlInEmailOnly() {
        var data = Map.<String, Object>of("merchant", "Tom & Jerry <Cafe>");

        var email = renderer.render(template(1, Channel.EMAIL, "Paid {{merchant}}", "<p>{{merchant}}</p>"), data);
        var sms = renderer.render(template(2, Channel.SMS, null, "Paid {{merchant}}"), data);

        assertThat(email.body()).isEqualTo("<p>Tom &amp; Jerry &lt;Cafe&gt;</p>");
        assertThat(sms.body()).isEqualTo("Paid Tom & Jerry <Cafe>");
        assertThat(sms.subject()).isNull();
        assertThat(email.templateVersion()).isEqualTo(3);
    }

    @Test
    void moneyHelperFormatsIndianGrouping() {
        var out = renderer.render(template(3, Channel.PUSH, null, "{{money amount currency}}"),
                Map.of("amount", "125000.5", "currency", "INR"));

        assertThat(out.body()).isEqualTo("₹1,25,000.50");
    }

    @Test
    void maskHelperKeepsLastFourDigits() {
        var out = renderer.render(template(4, Channel.SMS, null, "A/c {{mask account}}"),
                Map.of("account", "50100234564821"));

        assertThat(out.body()).isEqualTo("A/c ••••4821");
    }

    @Test
    void datetimeHelperUsesGivenZone() {
        var out = renderer.render(template(5, Channel.SMS, null, "{{datetime at \"Asia/Kolkata\"}}"),
                Map.of("at", "2026-03-01T18:30:00Z"));

        assertThat(out.body()).isEqualTo("2 Mar 2026, 12:00 AM");
    }

    @Test
    void missingValuesRenderEmpty() {
        var out = renderer.render(template(6, Channel.SMS, null, "Hi {{name}}!"), Map.of());

        assertThat(out.body()).isEqualTo("Hi !");
    }

    @Test
    void rejectsTemplatesThatDontCompile() {
        assertThatThrownBy(() -> renderer.validate(Channel.EMAIL, "ok", "{{#if x}}never closed"))
                .isInstanceOf(TemplateException.class);
    }
}
