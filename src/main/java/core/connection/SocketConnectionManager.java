package core.connection;

import Entities.MessageObject;
import core.interfaces.ConnectionManager;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Implémentation du gestionnaire de connexions pour les sockets
 */
public class SocketConnectionManager implements ConnectionManager {

    private Socket socket;
    private ObjectInputStream inputStream;
    private ObjectOutputStream outputStream;
    private final int maxRetryAttempts;
    private final int retryDelayMs;

    public SocketConnectionManager(int maxRetryAttempts, int retryDelayMs) {
        this.maxRetryAttempts = maxRetryAttempts;
        this.retryDelayMs = retryDelayMs;
    }

    public SocketConnectionManager() {
        this(50, 1000); // valeurs par défaut
    }

    @Override
    public boolean connect(String serverAddress, int port) {
        int attempts = 0;
        while (attempts < maxRetryAttempts) {
            try {
                socket = new Socket(serverAddress, port);
                createStreams();
                System.out.println("Connected to server ✔");
                return true;
            } catch (Exception e) {
                attempts++;
                System.out.println("Retrying connection in " + (retryDelayMs / 1000)
                        + " seconds... (Attempt " + attempts + " of " + maxRetryAttempts + ")");
                try {
                    Thread.sleep(retryDelayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        System.err.println("Error: Unable to connect to server after " + maxRetryAttempts + " attempts.");
        return false;
    }

    @Override
    public void disconnect() {
        try {
            if (inputStream != null) inputStream.close();
        } catch (Exception ignored) {
        }

        try {
            if (outputStream != null) outputStream.close();
        } catch (Exception ignored) {
        }

        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean isConnected() {
        try {
            if (socket == null || socket.isClosed()) return false;
            socket.sendUrgentData(0xFF);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public void sendMessage(MessageObject message) {
        try {
            if (outputStream != null) {
                outputStream.writeObject(message);
                outputStream.flush();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to send message", e);
        }
    }

    @Override
    public MessageObject receiveMessage() {
        try {
            if (inputStream != null) {
                return (MessageObject) inputStream.readObject();
            }
            return null;
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("Failed to receive message", e);
        }
    }

    private void createStreams() throws IOException {
        outputStream = new ObjectOutputStream(socket.getOutputStream());
        outputStream.flush();
        inputStream = new ObjectInputStream(socket.getInputStream());
    }

}
