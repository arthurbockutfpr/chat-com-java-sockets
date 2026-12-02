# Projeto Prático – Chat com Java Sockets

Trabalho da disciplina **Fundamentos de Programação Concorrente** (UTFPR – Campus Toledo, Prof. Alexandre Huff).

Aplicação de chat em Java com **Sockets** e **múltiplas threads**: um servidor centraliza as conexões e replica cada mensagem para todos os participantes (inclusive o emissor), e o cliente é uma janela Swing.

## Estrutura

```
src/chat/
├── Servidor.java         # main(); porta 50123; pool de 5 threads; lista de participantes; "fofoqueiro"
├── Participante.java     # Runnable: mantém a comunicação com um cliente
├── ServicoMensagem.java  # Runnable: percorre a lista e envia a mensagem a cada participante
├── Mensagem.java         # DTO serializável (comando, apelido, texto)
├── Comando.java          # enum ENTRAR, SAIR, TEXTO
├── Cliente.java          # main(); recebe IP e apelido; cuida da rede
├── JanelaChat.java       # janela Swing do cliente
├── ConfiguradorLog.java  # configura o java.util.logging
└── FormatadorLog.java    # formato: 27/04/2021 22:50 FINE (apelido) - Mensagem
dist/
├── Servidor.jar
└── Cliente.jar
build.sh                  # compila e gera os dois JARs
```

## Requisitos

- Java 8 ou superior para executar os JARs (compilados com `--release 8`; desenvolvidos e testados com OpenJDK 21).
- JDK (com `javac` e `jar`) apenas para recompilar com o `build.sh`.

## Como compilar e gerar os JARs

```bash
./build.sh
```

Isso gera `dist/Servidor.jar` e `dist/Cliente.jar`. Os JARs já estão versionados em `dist/`.

## Como executar

1. Inicie o servidor:

   ```bash
   java -jar dist/Servidor.jar
   ```

2. Em outros terminais, inicie quantos clientes quiser, informando o **IP do servidor** e o **apelido**:

   ```bash
   java -jar dist/Cliente.jar localhost ana
   java -jar dist/Cliente.jar localhost bob
   ```

3. Digite a mensagem na área de baixo e clique em **Enviar** (ou pressione Enter). Todas as mensagens aparecem na área de cima, no formato `27/04/2021 22:50 (apelido) - Mensagem`.

4. Ao **fechar a janela**, o cliente envia `##sair##` ao servidor, que encerra a thread do participante e avisa os demais.

## Log

O log usa `java.util.logging.Logger` (sem `System.out.println`), com os níveis:

| Nível    | Uso                                                                  |
|----------|----------------------------------------------------------------------|
| `FINE`   | passos de depuração: conexões, mensagens recebidas e as mensagens distribuídas pelo fofoqueiro |
| `INFO`   | entrada e saída de participantes, início e fim do servidor, pool cheio |
| `SEVERE` | erros: falha de envio, conexão perdida, servidor inacessível         |

O nível padrão é `INFO`. Para ver o log de depuração (inclusive as mensagens do chat no console do servidor), execute com `-Dchat.log=FINE`:

```bash
java -Dchat.log=FINE -jar dist/Servidor.jar
java -Dchat.log=FINE -jar dist/Cliente.jar localhost ana
```

## Decisões de projeto

- **Pool de 5 threads:** cada conexão vira uma tarefa `Participante` enviada ao pool. Como o pool tem tamanho 5, **no máximo 5 participantes são atendidos ao mesmo tempo**; a 6ª conexão espera uma vaga e é atendida assim que alguém sai. O servidor registra no log quando isso acontece, e o cliente conecta em segundo plano para a janela não congelar.
- **Lista de participantes:** `CopyOnWriteArrayList`. A iteração trabalha sobre um instantâneo, então participantes entrando ou saindo durante o envio não causam `ConcurrentModificationException`.
- **Fofoqueiro:** um `SingleThreadExecutor` executa todas as tarefas `ServicoMensagem`, então as mensagens saem em ordem e uma só thread escreve nos sockets.
- **`Participante.enviar()` é `synchronized`:** o `ObjectOutputStream` não é thread-safe. Após cada envio é chamado `reset()` para o stream não acumular referências (vazamento de memória) nem reenviar objetos em cache.
- **Serialização:** sempre o objeto `Mensagem` inteiro, nunca atributos soltos. Cliente e servidor criam o `ObjectOutputStream` antes do `ObjectInputStream`, para não ficarem esperando o cabeçalho um do outro.
- **Encerramento:** o cliente envia `##sair##`, aguarda o envio e fecha o socket; o servidor remove o participante da lista, avisa os demais e encerra a tarefa. Se o cliente cair sem enviar `##sair##` (fim de arquivo ou erro no socket), o servidor também remove o participante. Ao receber Ctrl+C, o servidor fecha o socket e encerra os executores.
- **Escrita no socket pelo cliente:** feita por um executor de uma thread, para nunca bloquear a interface gráfica. A atualização da tela ocorre na thread de eventos do Swing (`invokeLater`).
