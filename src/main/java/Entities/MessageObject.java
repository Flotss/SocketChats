package Entities;

import java.io.Serializable;

/**
 * Objet représentant un message échangé entre client et serveur
 */
public record MessageObject(String message, String userName, MessageType messageType) implements Serializable {
}
