package chat;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

public class JanelaChat extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final transient Cliente cliente;
    private final JTextArea areaMensagens = new JTextArea(10, 40);
    private final JTextArea areaEntrada = new JTextArea(3, 30);

    public JanelaChat(Cliente cliente, String apelido) {
        super("Chat - " + apelido);
        this.cliente = cliente;
        montarInterface();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                cliente.sair();
                dispose();
            }
        });
    }

    private void montarInterface() {
        areaMensagens.setEditable(false);
        areaMensagens.setLineWrap(true);
        areaMensagens.setWrapStyleWord(true);
        areaEntrada.setLineWrap(true);
        areaEntrada.setWrapStyleWord(true);

        JButton botaoEnviar = new JButton("Enviar");
        AbstractAction acaoEnviar = new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent evento) {
                enviarTexto();
            }
        };
        botaoEnviar.addActionListener(acaoEnviar);

        areaEntrada.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "enviar");
        areaEntrada.getActionMap().put("enviar", acaoEnviar);

        JPanel painelEntrada = new JPanel(new BorderLayout(5, 5));
        painelEntrada.add(new JScrollPane(areaEntrada), BorderLayout.CENTER);
        painelEntrada.add(botaoEnviar, BorderLayout.EAST);

        setLayout(new BorderLayout(5, 5));
        add(new JScrollPane(areaMensagens), BorderLayout.CENTER);
        add(painelEntrada, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(480, 360));
        pack();
        setLocationRelativeTo(null);
    }

    private void enviarTexto() {
        String texto = areaEntrada.getText().trim();
        if (!texto.isEmpty()) {
            cliente.enviarTexto(texto);
            areaEntrada.setText("");
        }
    }

    public void exibir(Mensagem mensagem) {
        String linha = DATA_HORA.format(LocalDateTime.now())
                + " (" + mensagem.getApelido() + ") - " + mensagem.getTexto() + System.lineSeparator();
        SwingUtilities.invokeLater(() -> {
            areaMensagens.append(linha);
            areaMensagens.setCaretPosition(areaMensagens.getDocument().getLength());
        });
    }
}
