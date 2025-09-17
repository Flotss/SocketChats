package server;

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

public class SimpleServer {

    private static final int SERVER_PORT = 8080;
    private static final List<ObjectOutputStream> clientOutputHub =
            Collections.synchronizedList(new ArrayList<>());
    private static final List<MessageObject> messageHistory =
            Collections.synchronizedList(new ArrayList<>());
    private static final String SERVER_USERNAME = "Server";

    public static void main(String[] args) throws Exception {
        ServerSocket ss = createServerSocket();
        System.out.println("Server listening on port " + SERVER_PORT + "...");
        // liste des clients = synchronized pour éviter les accès concurrents (ajout/suppression)
        final List<Socket> clients = Collections.synchronizedList(new ArrayList<>());
        final List<Thread> threads = new ArrayList<>();
        try {
            while (true) {
                Socket s = waitForClient(ss);
                clients.add(s);

                // IMPORTANT : créer ObjectOutputStream avant ObjectInputStream (même ordre que côté client)
                ObjectOutputStream out = createWriter(s);
                out.flush(); // pousse l'en-tête d'objets
                ObjectInputStream in = createReader(s);

                MessageObject auth = (MessageObject) in.readObject();
                System.out.println("Client connected: " + auth.userName()
                        + " with message type " + auth.messageType());

                out.writeObject(createMessageObject(
                        "Welcome " + auth.userName() + "!", SERVER_USERNAME));
                out.flush();

                if (auth.messageType() == Entities.MessageType.HubMessage) {
                    for (MessageObject messageObject : getAllMessage()) {
                        out.writeObject(messageObject);
                    }
                    out.flush();
                    clientOutputHub.add(out);
                }

                Thread newThread = new Thread(() -> {
                    try {
                        processClientMessages(in, out);
                    } catch (EOFException eof) {
                        System.out.println("Client disconnected (EOF).");
                    } catch (IOException | ClassNotFoundException e) {
                        System.out.println("Client disconnected: " + e.getMessage());
                    } finally {
                        try {
                            s.close();
                        } catch (IOException ignored) {}
                        clients.remove(s);
                        if (auth.messageType() == Entities.MessageType.HubMessage) {
                            clientOutputHub.remove(out);
                        }
                        System.out.println("Clients connected: " + clients.size());
                    }
                }, "client-handler-" + s.getPort());
                newThread.start();
                threads.add(newThread);
                System.out.println("Clients connected: " + clients.size());
            }
        } finally {
            closeResources(clients, ss, threads);
        }
    }

    private static void processClientMessages(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        while (true) {
            MessageObject objectInput = (MessageObject) in.readObject();
            if (objectInput == null) {
                System.out.println("Client disconnected (socket closed).");
                break;
            }

            String message = objectInput.message();
            if (message == null) message = "";
            if (message.equalsIgnoreCase("exit")) {
                System.out.println("Client requested disconnection.");
                break;
            }
            if (message.trim().isEmpty()) {
                continue;
            }
            System.out.println("Server received: " + message + " from "
                    + objectInput.userName() + " as " + objectInput.messageType());

            if (objectInput.messageType() == Entities.MessageType.HubMessage) {
                // stocker dans l'historique
                synchronized (messageHistory) {
                    messageHistory.add(objectInput);
                }
                // diffuser aux autres hubs
                synchronized (clientOutputHub) {
                    for (ObjectOutputStream clientOut : clientOutputHub) {
                        if (clientOut != out) { // ne pas renvoyer à l’émetteur
                            try {
                                clientOut.writeObject(objectInput);
                                clientOut.flush();
                            } catch (IOException e) {
                                System.err.println("Error sending message to a client: " + e.getMessage());
                            }
                        }
                    }
                }
            } else if (objectInput.messageType() == Entities.MessageType.Chat) {
                out.writeObject(createMessageObject(objectInput.message(), SERVER_USERNAME));
                out.flush();
            }
        }
    }

    // Retourne une copie snapshot de l'historique + un message d’entête
    private static List<MessageObject> getAllMessage() {
        List<MessageObject> copy;
        synchronized (messageHistory) {
            copy = new ArrayList<>(messageHistory);
        }
        copy.add(0, createMessageObject("Here is the message history:", SERVER_USERNAME));
        return copy;
    }

    private static void closeResources(List<Socket> clients, ServerSocket ss, List<Thread> threads) {
        try {
            if (clients != null) {
                synchronized (clients) {
                    for (Socket socket : clients) {
                        if (socket != null && !socket.isClosed()) socket.close();
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error closing client sockets: " + e.getMessage());
        }

        try {
            if (ss != null && !ss.isClosed()) ss.close();
        } catch (Exception e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }

        try {
            if (threads != null) {
                for (Thread thread : threads) {
                    if (thread != null && thread.isAlive()) thread.join(200);
                }
            }
        } catch (Exception e) {
            System.err.println("Error waiting for threads to finish: " + e.getMessage());
        }
    }

    private static ServerSocket createServerSocket() throws Exception {
        return new ServerSocket(SimpleServer.SERVER_PORT);
    }

    private static Socket waitForClient(ServerSocket serverSocket) throws Exception {
        return serverSocket.accept();
    }

    private static ObjectInputStream createReader(Socket socket) throws Exception {
        return new ObjectInputStream(socket.getInputStream());
    }

    private static ObjectOutputStream createWriter(Socket socket) throws Exception {
        return new ObjectOutputStream(socket.getOutputStream());
    }

    private static MessageObject createMessageObject(String message, String userName) {
        // On marque les messages du serveur comme "Chat" (évite les null)
        return new MessageObject(message, userName, Entities.MessageType.Chat);
    }
}
