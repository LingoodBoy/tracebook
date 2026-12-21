package tracebook.iam.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import org.springframework.boot.jackson.JsonComponent;

@JsonComponent(type = { LocalDateTime.class, Instant.class })
public class ApiTimeSerializer extends JsonSerializer<TemporalAccessor> {

    private static final DateTimeFormatter FORMAT =
        DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.ofHours(8));

    @Override
    public void serialize(
        TemporalAccessor value,
        JsonGenerator gen,
        SerializerProvider provider
    ) throws IOException {
        if (value instanceof LocalDateTime time) {
            value = time.toInstant(ZoneOffset.UTC);
        }

        gen.writeString(FORMAT.format(value));
    }
}
