package core.providers;

import Entities.MessageObject;
import Entities.MessageType;
import core.interfaces.MessageProvider;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Provider pour les messages de type Chat - communication directe avec le serveur
 */
public class ChatMessageProvider implements MessageProvider {

    private static final String SERVER_USERNAME = "Server";

    @Override
    public void handleMessage(MessageObject message, ObjectOutputStream clientOutput, ObjectInputStream clientInput) {
        try {
            // Pour les messages Chat, on renvoie simplement un écho au client
            String response = "Echo: " + message.message();
            MessageObject responseMessage = new MessageObject(response, SERVER_USERNAME, MessageType.Chat);

            clientOutput.writeObject(responseMessage);
            clientOutput.flush();

            System.out.println("Chat message processed for user: " + message.userName());
        } catch (IOException e) {
            System.err.println("Error handling chat message: " + e.getMessage());
        }
    }

    @Override
    public void handleClientConnection(MessageObject authMessage, ObjectOutputStream clientOutput) {
        try {
            String welcomeMessage = "Welcome " + authMessage.userName() + "! You are in Chat mode.";
            MessageObject welcome = new MessageObject(welcomeMessage, SERVER_USERNAME, MessageType.Chat);

            clientOutput.writeObject(welcome);
            clientOutput.flush();

            System.out.println("Chat client connected: " + authMessage.userName());
        } catch (IOException e) {
            System.err.println("Error handling chat client connection: " + e.getMessage());
        }
    }

    @Override
    public void handleClientDisconnection(ObjectOutputStream clientOutput) {
        System.out.println("Chat client disconnected");
    }

    @Override
    public MessageType getSupportedMessageType() {
        return MessageType.Chat;
    }
}
