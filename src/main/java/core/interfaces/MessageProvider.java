package core.interfaces;

import Entities.MessageObject;
import Entities.MessageType;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Interface pour les providers de messages selon le principe Open/Closed
 */
public interface MessageProvider {

    /**
     * Traite un message reçu
     * @param message le message à traiter
     * @param clientOutput le flux de sortie du client
     * @param clientInput le flux d'entrée du client
     */
    void handleMessage(MessageObject message, ObjectOutputStream clientOutput, ObjectInputStream clientInput);

    /**
     * Gère la connexion initiale d'un client
     * @param authMessage le message d'authentification
     * @param clientOutput le flux de sortie du client
     */
    void handleClientConnection(MessageObject authMessage, ObjectOutputStream clientOutput);

    /**
     * Gère la déconnexion d'un client
     * @param clientOutput le flux de sortie du client
     */
    void handleClientDisconnection(ObjectOutputStream clientOutput);

    /**
     * Retourne le type de message supporté par ce provider
     */
    MessageType getSupportedMessageType();
}
