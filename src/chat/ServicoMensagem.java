package chat;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ServicoMensagem implements Runnable {

    private static final Logger LOGGER = Logger.getLogger(ServicoMensagem.class.getName());

    private final Mensagem mensagem;
    private final List<Participante> participantes;

    public ServicoMensagem(Mensagem mensagem, List<Participante> participantes) {
        this.mensagem = mensagem;
        this.participantes = participantes;
    }

    @Override
    public void run() {
        LOGGER.log(Level.FINE, "({0}) - {1}", new Object[] {mensagem.getApelido(), mensagem.getTexto()});
        for (Participante participante : participantes) {
            try {
                participante.enviar(mensagem);
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Falha ao enviar para " + participante.getApelido()
                        + "; removendo da lista", e);
                participantes.remove(participante);
            }
        }
    }
}
