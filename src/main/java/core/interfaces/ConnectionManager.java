package core.interfaces;

import Entities.MessageObject;

/**
 * Interface pour gérer les connexions client selon le principe de responsabilité unique
 */
public interface ConnectionManager {

    /**
     * Établit une connexion avec le serveur
     * @param serverAddress l'adresse du serveur
     * @param port le port du serveur
     * @return true si la connexion est établie, false sinon
     */
    boolean connect(String serverAddress, int port);

    /**
     * Ferme la connexion
     */
    void disconnect();

    /**
     * Vérifie si la connexion est active
     * @return true si la connexion est active
     */
    boolean isConnected();

    /**
     * Envoie un message
     * @param message le message à envoyer
     */
    void sendMessage(MessageObject message);

    /**
     * Lit un message
     * @return le message reçu
     */
    MessageObject receiveMessage();
}
