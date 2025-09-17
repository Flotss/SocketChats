package core.providers;

import Entities.MessageObject;
import Entities.MessageType;
import core.interfaces.MessageProvider;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Provider pour les messages de type HubMessage - diffusion à tous les clients
 */
public class HubMessageProvider implements MessageProvider {

    private static final String SERVER_USERNAME = "Server";
    private static final List<ObjectOutputStream> connectedClients =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<MessageObject> messageHistory =
            Collections.synchronizedList(new ArrayList<>());

    @Override
    public void handleMessage(MessageObject message, ObjectOutputStream clientOutput, ObjectInputStream clientInput) {
        // Stocker le message dans l'historique
        synchronized (messageHistory) {
            messageHistory.add(message);
        }

        // Diffuser le message à tous les clients connectés (sauf l'expéditeur)
        synchronized (connectedClients) {
            for (ObjectOutputStream client : connectedClients) {
                if (client != clientOutput) { // Ne pas renvoyer à l'expéditeur
                    try {
                        client.writeObject(message);
                        client.flush();
                    } catch (IOException e) {
                        System.err.println("Error broadcasting message to client: " + e.getMessage());
                        // Retirer le client défaillant
                        connectedClients.remove(client);
                    }
                }
            }
        }

        System.out.println("Hub message broadcasted from: " + message.userName());
    }

    @Override
    public void handleClientConnection(MessageObject authMessage, ObjectOutputStream clientOutput) {
        try {
            // Ajouter le client à la liste des clients Hub
            connectedClients.add(clientOutput);

            // Envoyer le message de bienvenue
            String welcomeMessage = "Welcome " + authMessage.userName() + "! You are in Hub mode.";
            MessageObject welcome = new MessageObject(welcomeMessage, SERVER_USERNAME, MessageType.HubMessage);
            clientOutput.writeObject(welcome);

            // Envoyer l'historique des messages
            sendMessageHistory(clientOutput);

            clientOutput.flush();

            System.out.println("Hub client connected: " + authMessage.userName() +
                    " (Total hub clients: " + connectedClients.size() + ")");
        } catch (IOException e) {
            System.err.println("Error handling hub client connection: " + e.getMessage());
            connectedClients.remove(clientOutput);
        }
    }

    @Override
    public void handleClientDisconnection(ObjectOutputStream clientOutput) {
        connectedClients.remove(clientOutput);
        System.out.println("Hub client disconnected (Remaining: " + connectedClients.size() + ")");
    }

    @Override
    public MessageType getSupportedMessageType() {
        return MessageType.HubMessage;
    }

    /**
     * Envoie l'historique des messages au client nouvellement connecté
     */
    private void sendMessageHistory(ObjectOutputStream clientOutput) throws IOException {
        MessageObject historyHeader = new MessageObject(
                "--- Message History ---", SERVER_USERNAME, MessageType.HubMessage);
        clientOutput.writeObject(historyHeader);

        synchronized (messageHistory) {
            for (MessageObject message : messageHistory) {
                clientOutput.writeObject(message);
            }
        }

        if (messageHistory.isEmpty()) {
            MessageObject noHistory = new MessageObject(
                    "No previous messages.", SERVER_USERNAME, MessageType.HubMessage);
            clientOutput.writeObject(noHistory);
        }
    }
}
