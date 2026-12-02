package chat;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Participante implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Participante.class.getName());
    private static final String APELIDO_SERVIDOR = "Servidor";

    private final Socket socket;
    private final List<Participante> participantes;
    private final ExecutorService fofoqueiro;
    private volatile String apelido = "?";
    private ObjectOutputStream saida;

    public Participante(Socket socket, List<Participante> participantes, ExecutorService fofoqueiro) {
        this.socket = socket;
        this.participantes = participantes;
        this.fofoqueiro = fofoqueiro;
    }

    @Override
    public void run() {
        LOGGER.log(Level.FINE, "Atendendo {0} na thread {1}",
                new Object[] {socket.getRemoteSocketAddress(), Thread.currentThread().getName()});
        try (Socket conexao = socket) {
            saida = new ObjectOutputStream(conexao.getOutputStream());
            saida.flush();
            ObjectInputStream entrada = new ObjectInputStream(conexao.getInputStream());

            boolean ativo = true;
            while (ativo) {
                Mensagem mensagem = (Mensagem) entrada.readObject();
                LOGGER.log(Level.FINE, "Recebido: {0}", mensagem);
                ativo = tratar(mensagem);
            }
        } catch (EOFException | SocketException e) {
            LOGGER.log(Level.INFO, "Conexão de {0} encerrada sem ##sair##", apelido);
        } catch (IOException | ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "Erro na comunicação com " + apelido, e);
        } finally {
            remover();
        }
    }

    private boolean tratar(Mensagem mensagem) {
        switch (mensagem.getComando()) {
            case ENTRAR:
                apelido = mensagem.getApelido();
                participantes.add(this);
                LOGGER.log(Level.INFO, "{0} entrou no chat ({1} participante(s))",
                        new Object[] {apelido, participantes.size()});
                avisar(apelido + " entrou no chat");
                return true;
            case TEXTO:
                fofoqueiro.execute(new ServicoMensagem(mensagem, participantes));
                return true;
            case SAIR:
                LOGGER.log(Level.FINE, "{0} pediu para sair", apelido);
                return false;
            default:
                return true;
        }
    }

    private void remover() {
        if (participantes.remove(this)) {
            LOGGER.log(Level.INFO, "{0} saiu do chat ({1} participante(s))",
                    new Object[] {apelido, participantes.size()});
            avisar(apelido + " saiu do chat");
        }
    }

    private void avisar(String texto) {
        Mensagem aviso = new Mensagem(Comando.TEXTO, APELIDO_SERVIDOR, texto);
        fofoqueiro.execute(new ServicoMensagem(aviso, participantes));
    }

    public synchronized void enviar(Mensagem mensagem) throws IOException {
        saida.writeObject(mensagem);
        saida.flush();
        saida.reset();
    }

    public String getApelido() {
        return apelido;
    }
}
