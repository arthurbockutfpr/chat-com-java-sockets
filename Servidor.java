package chat;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Servidor {

    private static final Logger LOGGER = Logger.getLogger(Servidor.class.getName());
    private static final int PORTA = 50123;
    private static final int TAMANHO_POOL = 5;

    private final List<Participante> participantes = new CopyOnWriteArrayList<>();
    private final ThreadPoolExecutor pool = (ThreadPoolExecutor) Executors.newFixedThreadPool(TAMANHO_POOL);
    private final ExecutorService fofoqueiro = Executors.newSingleThreadExecutor();
    private ServerSocket serverSocket;
    private volatile boolean encerrando;

    public void iniciar() {
        Runtime.getRuntime().addShutdownHook(new Thread(this::encerrar, "Encerramento"));
        try {
            serverSocket = new ServerSocket(PORTA);
            LOGGER.log(Level.INFO, "Servidor aguardando conexões na porta {0}", String.valueOf(PORTA));
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                LOGGER.log(Level.FINE, "Nova conexão de {0}", socket.getRemoteSocketAddress());
                if (pool.getActiveCount() >= TAMANHO_POOL) {
                    LOGGER.log(Level.INFO, "Pool cheio ({0} threads): {1} aguardará uma vaga",
                            new Object[] {String.valueOf(TAMANHO_POOL), socket.getRemoteSocketAddress()});
                }
                pool.execute(new Participante(socket, participantes, fofoqueiro));
            }
        } catch (IOException e) {
            if (!encerrando) {
                LOGGER.log(Level.SEVERE, "Erro no servidor", e);
            }
        }
    }

    private void encerrar() {
        encerrando = true;
        LOGGER.info("Encerrando o servidor...");
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Erro ao fechar o socket do servidor", e);
        }
        pool.shutdownNow();
        fofoqueiro.shutdownNow();
    }

    public static void main(String[] args) {
        ConfiguradorLog.configurar();
        new Servidor().iniciar();
    }
}
