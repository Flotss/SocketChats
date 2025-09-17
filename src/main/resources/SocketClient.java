package client;

import Entities.MessageObject;
import Entities.MessageType;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;
import java.util.UUID;

public class SocketClient {

    private static Socket socket;
    private static ObjectInputStream in;
    private static ObjectOutputStream out;

    private static final int HTTP_PORT = 8080;
    private static final String SERVER_ADDRESS = "localhost";

    private static final int MAX_ATTEMPTS = 50;
    private static final int RETRY_DELAY_MS = 1000;

    private static MessageType messageType = MessageType.Chat;
    private static String userName;

    public static void main(String[] args) throws Exception {
        Scanner input = new Scanner(System.in);

        userName = "User-" + UUID.randomUUID().toString().substring(0, 5);
        System.out.println("Write the type of message you want to send (Chat/HubMessage): ");
        String typeInput = input.nextLine();
        if (typeInput.equalsIgnoreCase("Chat")) {
            messageType = MessageType.Chat;
        } else if (typeInput.equalsIgnoreCase("HubMessage")) {
            messageType = MessageType.HubMessage;
        } else {
            System.out.println("Invalid message type. Defaulting to Chat.");
        }

        if (!connectSocket()) {
            System.err.println("Cannot connect to server. Exiting.");
            return;
        }

        // Auth
        MessageObject authObject = createMessageObject("");
        out.writeObject(authObject);
        out.flush();
        MessageObject authResponse = (MessageObject) in.readObject();
        System.out.println("Server: " + authResponse.message());

        // Thread de lecture
        Thread reader = new Thread(() -> {
            while (true) {
                try {
                    MessageObject response = (MessageObject) in.readObject();

                    var console = System.console();
                    if (console != null) {
                        console.printf("\033[1A"); // remonte d'une ligne
                        console.printf("\033[2K"); // efface la ligne
                    }

                    System.out.println(response.userName() + ": " + response.message());

                    if (console != null) {
                        System.out.print("Enter a message to send to the server (or 'exit' to quit): ");
                    }
                } catch (EOFException eof) {
                    System.out.println("Server closed the connection.");
                    break;
                } catch (IOException e) {
                    System.out.println("Disconnected: " + e.getMessage());
                    break;
                } catch (ClassNotFoundException e) {
                    throw new RuntimeException(e);
                }
            }
        }, "server-reader");
        reader.setDaemon(true);
        reader.start();

        System.out.print("At any time, enter a message to send to the server (or 'exit' to quit): ");
        while (true) {
            String message = input.nextLine();

            if (message.equalsIgnoreCase("exit")) {
                break;
            }

            if (!isSocketAlive()) {
                System.out.println("Connection lost. Reconnecting...");
                if (!connectSocket()) {
                    System.err.println("Unable to reconnect. Exiting.");
                    break;
                }
                // ré-auth simple si le serveur l'exige (ici on renvoie un objet vide avec le type)
                MessageObject reAuth = createMessageObject("");
                out.writeObject(reAuth);
                out.flush();
            }

            out.writeObject(createMessageObject(message));
            out.flush();
        }

        // Close resources
        try { in.close(); } catch (Exception ignored) {}
        try { out.close(); } catch (Exception ignored) {}
        try { socket.close(); } catch (Exception ignored) {}
    }

    private static boolean connectSocket() throws InterruptedException {
        int attempts = 0;
        while (attempts < MAX_ATTEMPTS) {
            try {
                socket = new Socket(SERVER_ADDRESS, HTTP_PORT);
                createStreams(); // IMPORTANT : out avant in
                System.out.println("Connected to server ✔");
                return true;
            } catch (Exception e) {
                attempts++;
                System.out.println("Retrying connection in " + (RETRY_DELAY_MS / 1000)
                        + " seconds... (Attempt " + attempts + " of " + MAX_ATTEMPTS + ")");
                Thread.sleep(RETRY_DELAY_MS);
            }
        }
        System.err.println("Error: Unable to connect to server after " + MAX_ATTEMPTS + " attempts.");
        return false;
    }

    private static void createStreams() throws IOException {
        // IMPORTANT : même ordre que le serveur -> ObjectOutputStream PUIS ObjectInputStream
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    private static boolean isSocketAlive() {
        try {
            if (socket == null || socket.isClosed()) return false;
            socket.sendUrgentData(0xFF);
            return true;
        } catch (IOException se) {
            return false;
        }
    }

    private static MessageObject createMessageObject(String message) {
        return new MessageObject(message, userName, messageType);
    }
}
