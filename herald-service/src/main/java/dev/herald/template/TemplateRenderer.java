package dev.herald.template;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Currency;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.github.jknack.handlebars.EscapingStrategy;
import com.github.jknack.handlebars.Handlebars;
import com.github.jknack.handlebars.Helper;

import dev.herald.common.Channel;

/**
 * Handlebars rendering. Email bodies are HTML so values get HTML-escaped;
 * push, SMS and in-app are plain text and must not be (an SMS that says
 * "Tom &amp; Jerry" is a bug).
 */
@Component
public class TemplateRenderer {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH);

    private final Handlebars html;
    private final Handlebars plain;
    private final Map<String, com.github.jknack.handlebars.Template> compiled = new ConcurrentHashMap<>();

    public TemplateRenderer() {
        this.html = withHelpers(new Handlebars());
        this.plain = withHelpers(new Handlebars().with(EscapingStrategy.NOOP));
    }

    public RenderedMessage render(Template t, Map<String, Object> context) {
        Handlebars engine = engineFor(t.channel());
        try {
            String subject = t.subject() == null ? null
                    : compiled(engine, t.id() + ":s", t.subject()).apply(context);
            String body = compiled(engine, t.id() + ":b", t.body()).apply(context);
            return new RenderedMessage(subject, body, t.version());
        } catch (IOException | RuntimeException e) {
            throw new TemplateException("rendering %s/%s v%d failed: %s"
                    .formatted(t.key(), t.channel(), t.version(), e.getMessage()), e);
        }
    }

    /** Compile without caching, to reject broken templates at publish time. */
    public void validate(Channel channel, String subject, String body) {
        Handlebars engine = engineFor(channel);
        try {
            if (subject != null) {
                engine.compileInline(subject);
            }
            engine.compileInline(body);
        } catch (IOException | RuntimeException e) {
            throw new TemplateException("template does not compile: " + e.getMessage(), e);
        }
    }

    private com.github.jknack.handlebars.Template compiled(Handlebars engine, String cacheKey, String source) {
        // versions are immutable, so the id is a safe cache key forever
        return compiled.computeIfAbsent(cacheKey, k -> {
            try {
                return engine.compileInline(source);
            } catch (IOException e) {
                throw new TemplateException("template does not compile", e);
            }
        });
    }

    private Handlebars engineFor(Channel channel) {
        return channel == Channel.EMAIL ? html : plain;
    }

    private static Handlebars withHelpers(Handlebars hb) {
        // {{money amount currency}} -> ₹1,250.50
        hb.registerHelper("money", (Helper<Object>) (amount, options) -> {
            if (amount == null) {
                return "";
            }
            String code = options.param(0, "INR");
            NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"));
            nf.setCurrency(Currency.getInstance(code));
            return nf.format(new BigDecimal(amount.toString()));
        });
        // {{datetime occurredAt "Asia/Kolkata"}}
        hb.registerHelper("datetime", (Helper<Object>) (value, options) -> {
            if (value == null) {
                return "";
            }
            String zone = options.param(0, "UTC");
            return DATE_TIME.format(Instant.parse(value.toString()).atZone(ZoneId.of(zone)));
        });
        // {{mask accountNumber}} -> ••••4821
        hb.registerHelper("mask", (Helper<Object>) (value, options) -> {
            if (value == null) {
                return "";
            }
            String s = value.toString();
            return s.length() <= 4 ? s : "••••" + s.substring(s.length() - 4);
        });
        return hb;
    }
}
