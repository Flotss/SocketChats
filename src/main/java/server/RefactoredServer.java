package server;

import core.factory.MessageProviderFactory;
import core.interfaces.MessageProvider;
import Entities.MessageObject;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Serveur refactorisé utilisant les providers pour respecter les principes SOLID
 */
public class RefactoredServer {

    private static final int SERVER_PORT = 8080;
    private final List<Socket> clients = Collections.synchronizedList(new ArrayList<>());
    private final List<Thread> clientThreads = new ArrayList<>();
    private ServerSocket serverSocket;

    public static void main(String[] args) {
        RefactoredServer server = new RefactoredServer();
        try {
            server.start();
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            server.shutdown();
        }
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(SERVER_PORT);
        System.out.println("Refactored Server listening on port " + SERVER_PORT + "...");

        try {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                handleNewClient(clientSocket);
            }
        } finally {
            shutdown();
        }
    }

    private void handleNewClient(Socket clientSocket) {
        clients.add(clientSocket);

        Thread clientThread = new Thread(() -> {
            ObjectOutputStream out = null;
            ObjectInputStream in = null;
            MessageProvider provider = null;

            try {
                // Créer les streams (ordre important : out avant in)
                out = new ObjectOutputStream(clientSocket.getOutputStream());
                out.flush();
                in = new ObjectInputStream(clientSocket.getInputStream());

                // Authentification
                MessageObject authMessage = (MessageObject) in.readObject();
                System.out.println("Client connected: " + authMessage.userName()
                                 + " with message type " + authMessage.messageType());

                // Récupérer le provider approprié
                provider = MessageProviderFactory.getProvider(authMessage.messageType());
                provider.handleClientConnection(authMessage, out);

                // Traiter les messages du client
                processClientMessages(in, out, provider);

            } catch (EOFException eof) {
                System.out.println("Client disconnected (EOF).");
            } catch (IOException | ClassNotFoundException e) {
                System.out.println("Client disconnected: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.err.println("Unsupported message type: " + e.getMessage());
            } finally {
                // Nettoyage
                if (provider != null && out != null) {
                    provider.handleClientDisconnection(out);
                }
                closeClientResources(clientSocket, in, out);
                clients.remove(clientSocket);
                System.out.println("Clients connected: " + clients.size());
            }
        }, "client-handler-" + clientSocket.getPort());

        clientThread.start();
        clientThreads.add(clientThread);
        System.out.println("Clients connected: " + clients.size());
    }

    private void processClientMessages(ObjectInputStream in, ObjectOutputStream out, MessageProvider provider)
            throws IOException, ClassNotFoundException {
        while (true) {
            MessageObject message = (MessageObject) in.readObject();

            if (message == null) {
                System.out.println("Client disconnected (socket closed).");
                break;
            }

            String messageContent = message.message();
            if (messageContent == null) messageContent = "";

            if (messageContent.equalsIgnoreCase("exit")) {
                System.out.println("Client requested disconnection.");
                break;
            }

            if (messageContent.trim().isEmpty()) {
                continue;
            }

            System.out.println("Server received: " + messageContent + " from "
                             + message.userName() + " as " + message.messageType());

            // Déléguer le traitement au provider approprié
            provider.handleMessage(message, out, in);
        }
    }

    private void closeClientResources(Socket clientSocket, ObjectInputStream in, ObjectOutputStream out) {
        try {
            if (in != null) in.close();
        } catch (Exception ignored) {}

        try {
            if (out != null) out.close();
        } catch (Exception ignored) {}

        try {
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (Exception ignored) {}
    }

    public void shutdown() {
        try {
            // Fermer tous les clients
            synchronized (clients) {
                for (Socket client : clients) {
                    if (client != null && !client.isClosed()) {
                        client.close();
                    }
                }
            }

            // Arrêter le serveur
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            // Attendre la fin des threads clients
            for (Thread thread : clientThreads) {
                if (thread != null && thread.isAlive()) {
                    try {
                        thread.join(200);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Error during server shutdown: " + e.getMessage());
        }
    }
}
