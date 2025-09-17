package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class SocketClientPart2 {

    private static Socket socket;
    private static BufferedReader in;
    private static PrintWriter out;

    private static final int HTTP_PORT = 8080;
    private static final String SERVER_ADDRESS = "localhost";

    private static final int MAX_ATTEMPTS = 50;
    private static final int RETRY_DELAY_MS = 1000;

    public static void main(String[] args) throws Exception {
        Scanner input = new Scanner(System.in);

        connectSocket();

        while (socket.isConnected() || connectSocket()) {
            System.out.print("Enter a message to send to the server (or 'exit' to quit): ");
            String message = input.nextLine();
            if (!isSocketAlive()) {
                connectSocket();
            }

            if (message.equalsIgnoreCase("exit")) {
                break;
            }
            out.println(message);
            String response = in.readLine();
            System.out.println("Server replied: " + response);
        }

        // Close resources
        in.close();
        out.close();
        socket.close();
    }


    private static boolean connectSocket() throws InterruptedException {
        int attempts = 0;
        socket = null;
        while (socket == null) {
            try {
                socket = new Socket(SERVER_ADDRESS, HTTP_PORT);
                createStreams();
                System.out.println("Connected to server ✔");
                return true;
            } catch (Exception e) {
                attempts++;
                if (attempts >= MAX_ATTEMPTS) {
                    System.err.println("Error: Unable to connect to server after " + MAX_ATTEMPTS + " attempts.");
                    e.printStackTrace();
                    return false;
                }
            } finally {
                if (socket == null) {
                    System.out.println("Retrying connection in " + (RETRY_DELAY_MS / 1000) + " seconds... (Attempt " + attempts + " of " + MAX_ATTEMPTS + ")");
                    Thread.sleep(RETRY_DELAY_MS);
                }
            }
        }
        return false;
    }

    private static void createStreams() throws IOException {
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);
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
}
