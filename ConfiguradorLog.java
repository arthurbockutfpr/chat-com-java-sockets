package chat;

import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ConfiguradorLog {

    private static final String PROPRIEDADE_NIVEL = "chat.log";
    private static final Level NIVEL_PADRAO = Level.INFO;

    private ConfiguradorLog() {
    }

    public static void configurar() {
        Level nivel = lerNivel();
        Logger raiz = Logger.getLogger("");
        for (Handler handler : raiz.getHandlers()) {
            raiz.removeHandler(handler);
        }
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(nivel);
        console.setFormatter(new FormatadorLog());
        raiz.addHandler(console);
        raiz.setLevel(nivel);
    }

    private static Level lerNivel() {
        try {
            return Level.parse(System.getProperty(PROPRIEDADE_NIVEL, NIVEL_PADRAO.getName()));
        } catch (IllegalArgumentException e) {
            return NIVEL_PADRAO;
        }
    }
}
