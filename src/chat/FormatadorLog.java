package chat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.Formatter;
import java.util.logging.LogRecord;

/**
 * Formata o log como: 27/04/2021 22:50 FINE (apelido) - Mensagem
 */
public class FormatadorLog extends Formatter {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public String format(LogRecord registro) {
        LocalDateTime dataHora = LocalDateTime.ofInstant(Instant.ofEpochMilli(registro.getMillis()), ZoneId.systemDefault());
        StringBuilder linha = new StringBuilder();
        linha.append(DATA_HORA.format(dataHora))
                .append(' ').append(registro.getLevel().getName())
                .append(' ').append(formatMessage(registro))
                .append(System.lineSeparator());
        if (registro.getThrown() != null) {
            linha.append("    causa: ").append(registro.getThrown()).append(System.lineSeparator());
        }
        return linha.toString();
    }
}
