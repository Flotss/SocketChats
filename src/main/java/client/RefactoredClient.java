package client;

import Entities.MessageObject;
import Entities.MessageType;
import core.connection.SocketConnectionManager;
import core.interfaces.ConnectionManager;

import java.util.Scanner;
import java.util.UUID;

/**
 * Client refactorisé utilisant le gestionnaire de connexions
 * Respecte le principe de responsabilité unique
 */
public class RefactoredClient {

    private static final int SERVER_PORT = 8080;
    private static final String SERVER_ADDRESS = "localhost";

    private final ConnectionManager connectionManager;
    private final String userName;
    private final MessageType messageType;
    private volatile boolean isRunning = true;

    public RefactoredClient(MessageType messageType) {
        this.connectionManager = new SocketConnectionManager();
        this.userName = "User-" + UUID.randomUUID().toString().substring(0, 5);
        this.messageType = messageType;
    }

    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);

        System.out.println("Choose message type (Chat/HubMessage): ");
        String typeInput = input.nextLine();

        MessageType selectedType = MessageType.Chat; // par défaut
        if (typeInput.equalsIgnoreCase("HubMessage")) {
            selectedType = MessageType.HubMessage;
        }

        RefactoredClient client = new RefactoredClient(selectedType);
        client.start();
    }

    public void start() {
        if (!connectToServer()) {
            System.err.println("Cannot connect to server. Exiting.");
            return;
        }

        try {
            // Authentification
            authenticateWithServer();

            // Démarrer le thread de lecture des messages du serveur
            startMessageReader();

            // Boucle principale pour l'envoi de messages
            handleUserInput();

        } catch (Exception e) {
            System.err.println("Client error: " + e.getMessage());
        } finally {
            shutdown();
        }
    }

    private boolean connectToServer() {
        System.out.println("Connecting to server...");
        return connectionManager.connect(SERVER_ADDRESS, SERVER_PORT);
    }

    private void authenticateWithServer() {
        try {
            MessageObject authMessage = new MessageObject("", userName, messageType);
            connectionManager.sendMessage(authMessage);

            MessageObject authResponse = connectionManager.receiveMessage();
            System.out.println("Server: " + authResponse.message());
        } catch (Exception e) {
            throw new RuntimeException("Authentication failed", e);
        }
    }

    private void startMessageReader() {
        Thread reader = new Thread(() -> {
            while (isRunning && connectionManager.isConnected()) {
                try {
                    MessageObject response = connectionManager.receiveMessage();
                    if (response != null) {
                        displayMessage(response);
                    }
                } catch (Exception e) {
                    if (isRunning) {
                        System.out.println("Disconnected: " + e.getMessage());
                        isRunning = false;
                    }
                    break;
                }
            }
        }, "message-reader");

        reader.setDaemon(true);
        reader.start();
    }

    private void displayMessage(MessageObject message) {
        // Nettoyer l'affichage (optionnel pour les consoles qui le supportent)
        var console = System.console();
        if (console != null) {
            console.printf("\033[1A"); // remonte d'une ligne
            console.printf("\033[2K"); // efface la ligne
        }

        System.out.println(message.userName() + ": " + message.message());

        if (console != null) {
            System.out.print("Enter a message (or 'exit' to quit): ");
        }
    }

    private void handleUserInput() {
        Scanner input = new Scanner(System.in);
        System.out.print("Enter a message (or 'exit' to quit): ");

        while (isRunning) {
            String message = input.nextLine();

            if (message.equalsIgnoreCase("exit")) {
                isRunning = false;
                break;
            }

            if (message.trim().isEmpty()) {
                continue;
            }

            try {
                // Vérifier la connexion et reconnecter si nécessaire
                if (!connectionManager.isConnected()) {
                    System.out.println("Connection lost. Reconnecting...");
                    if (!reconnectToServer()) {
                        System.err.println("Unable to reconnect. Exiting.");
                        break;
                    }
                }

                // Envoyer le message
                MessageObject messageObj = new MessageObject(message, userName, messageType);
                connectionManager.sendMessage(messageObj);

            } catch (Exception e) {
                System.err.println("Error sending message: " + e.getMessage());
                break;
            }
        }
    }

    private boolean reconnectToServer() {
        try {
            connectionManager.disconnect();
            if (connectionManager.connect(SERVER_ADDRESS, SERVER_PORT)) {
                authenticateWithServer();
                return true;
            }
        } catch (Exception e) {
            System.err.println("Reconnection failed: " + e.getMessage());
        }
        return false;
    }

    public void shutdown() {
        isRunning = false;
        connectionManager.disconnect();
        System.out.println("Client disconnected.");
    }
}
