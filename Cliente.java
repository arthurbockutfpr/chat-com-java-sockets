package chat;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Cliente {

    private static final Logger LOGGER = Logger.getLogger(Cliente.class.getName());
    private static final int PORTA_SERVIDOR = 50123;
    private static final int ESPERA_ENCERRAMENTO_SEGUNDOS = 2;

    private final String ip;
    private final String apelido;
    private final ExecutorService envio = Executors.newSingleThreadExecutor();
    private volatile Socket socket;
    private ObjectOutputStream saida;
    private ObjectInputStream entrada;
    private volatile boolean encerrando;

    public Cliente(String ip, String apelido) {
        this.ip = ip;
        this.apelido = apelido;
    }

    public void conectar(Consumer<Mensagem> aoReceber) throws IOException {
        LOGGER.log(Level.FINE, "Conectando a {0}:{1}", new Object[] {ip, PORTA_SERVIDOR});
        socket = new Socket(ip, PORTA_SERVIDOR);
        saida = new ObjectOutputStream(socket.getOutputStream());
        saida.flush();
        entrada = new ObjectInputStream(socket.getInputStream());
        LOGGER.log(Level.INFO, "Conectado ao servidor {0} como {1}", new Object[] {ip, apelido});

        enviar(new Mensagem(Comando.ENTRAR, apelido, ""));
        Thread receptor = new Thread(() -> receber(aoReceber), "Receptor");
        receptor.setDaemon(true);
        receptor.start();
    }

    public void enviarTexto(String texto) {
        enviar(new Mensagem(Comando.TEXTO, apelido, texto));
    }

    private void enviar(Mensagem mensagem) {
        envio.execute(() -> {
            try {
                saida.writeObject(mensagem);
                saida.flush();
                saida.reset();
                LOGGER.log(Level.FINE, "Enviado: {0}", mensagem);
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Falha ao enviar mensagem", e);
            }
        });
    }

    private void receber(Consumer<Mensagem> aoReceber) {
        try {
            while (true) {
                Mensagem mensagem = (Mensagem) entrada.readObject();
                LOGGER.log(Level.FINE, "Recebido: {0}", mensagem);
                aoReceber.accept(mensagem);
            }
        } catch (EOFException | SocketException e) {
            if (!encerrando) {
                LOGGER.log(Level.SEVERE, "Conexão com o servidor perdida", e);
                aoReceber.accept(new Mensagem(Comando.TEXTO, "Sistema", "Conexão com o servidor perdida"));
            } else {
                LOGGER.fine("Thread receptora encerrada");
            }
        } catch (IOException | ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "Erro ao receber mensagem", e);
        }
    }

    public void sair() {
        encerrando = true;
        if (saida == null) { // ainda conectando: apenas aborta
            envio.shutdownNow();
            fecharSocket();
            return;
        }
        enviar(new Mensagem(Comando.SAIR, apelido, Mensagem.TEXTO_SAIR));
        envio.shutdown();
        try {
            envio.awaitTermination(ESPERA_ENCERRAMENTO_SEGUNDOS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        fecharSocket();
        LOGGER.info("Cliente encerrado");
    }

    private void fecharSocket() {
        try {
            if (socket != null) {
                socket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Erro ao fechar a conexão", e);
        }
    }

    public boolean estaEncerrando() {
        return encerrando;
    }

    public static void main(String[] args) {
        ConfiguradorLog.configurar();
        if (args.length < 2) {
            LOGGER.severe("Uso: java -jar Cliente.jar <ip-do-servidor> <apelido>");
            return;
        }
        Cliente cliente = new Cliente(args[0], args[1]);
        SwingUtilities.invokeLater(() -> {
            JanelaChat janela = new JanelaChat(cliente, args[1]);
            janela.setVisible(true);
            janela.exibir(new Mensagem(Comando.TEXTO, "Sistema", "Conectando ao servidor " + args[0] + "..."));
            conectarEmSegundoPlano(cliente, janela, args[0]);
        });
    }

    private static void conectarEmSegundoPlano(Cliente cliente, JanelaChat janela, String ip) {
        Thread conexao = new Thread(() -> {
            try {
                cliente.conectar(janela::exibir);
            } catch (IOException e) {
                if (!cliente.estaEncerrando()) {
                    LOGGER.log(Level.SEVERE, "Não foi possível conectar ao servidor", e);
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(janela, "Não foi possível conectar ao servidor " + ip,
                                "Erro", JOptionPane.ERROR_MESSAGE);
                        janela.dispose();
                    });
                }
            }
        }, "Conexao");
        conexao.setDaemon(true);
        conexao.start();
    }
}
