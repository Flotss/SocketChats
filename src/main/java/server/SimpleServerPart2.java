package server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SimpleServerPart2 {

    private static final int SERVER_PORT = 8080;

    public static void main(String[] args) throws Exception {
        ServerSocket ss = createServerSocket(SERVER_PORT);
        System.out.println("Server listening on port " + SERVER_PORT + "...");
        List<Socket> clients = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        try {
            while (true) {
                Socket s = waitForClient(ss);
                clients.add(s);
                BufferedReader in = createReader(s);
                PrintWriter out = createWriter(s);
                Thread newThread =  new Thread(() -> {
                    try {
                        processClientMessages(in, out);
                    } catch (Exception e) {
                        System.out.println("Client disconnected.");
                    }finally {
                        clients.remove(s);
                        System.out.println("Clients connected: " + clients.size());
                    }
                });
                newThread.start();
                threads.add(newThread);
                System.out.println("Clients connected: " + clients.size());
            }
        } finally {
            closeResources(clients, ss, threads);
        }
    }

    private static void processClientMessages(BufferedReader in, PrintWriter out) throws IOException {
        String inputLine;
        while (true) {
            inputLine = in.readLine();
            if (inputLine == null) {
                System.out.println("Client disconnected (socket closed).");
                break;
            }
            if (inputLine.equalsIgnoreCase("exit")) {
                System.out.println("Client requested disconnection.");
                break;
            }
            if (inputLine.trim().isEmpty()) {
                continue;
            }
            System.out.println("Server received: " + inputLine);
            out.println("Server response: " + inputLine.toUpperCase());
        }
    }

    private static void closeResources(List<Socket> clients, ServerSocket ss, List<Thread> threads) {
        try {
            if (clients != null) {
                for (Socket socket : clients) {
                    if (socket != null && !socket.isClosed()) socket.close();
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
                    if (thread != null && thread.isAlive()) thread.join();
                }
            }
        } catch (Exception e) {
            System.err.println("Error waiting for threads to finish: " + e.getMessage());
        }
    }

    private static ServerSocket createServerSocket(int port) throws Exception {
        return new ServerSocket(port);
    }

    private static Socket waitForClient(ServerSocket serverSocket) throws Exception {
        return serverSocket.accept();
    }

    private static BufferedReader createReader(Socket socket) throws Exception {
        return new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    private static PrintWriter createWriter(Socket socket) throws Exception {
        return new PrintWriter(socket.getOutputStream(), true);
    }
}
