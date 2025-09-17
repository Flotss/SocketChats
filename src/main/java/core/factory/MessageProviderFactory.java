package core.factory;

import Entities.MessageType;
import core.interfaces.MessageProvider;
import core.providers.ChatMessageProvider;
import core.providers.HubMessageProvider;

import java.util.HashMap;
import java.util.Map;

/**
 * Factory pour créer les providers de messages selon le principe Open/Closed
 * Facilite l'ajout de nouveaux types de messages sans modifier le code existant
 */
public class MessageProviderFactory {

    private static final Map<MessageType, MessageProvider> providers = new HashMap<>();

    static {
        // Initialisation des providers disponibles
        registerProvider(new ChatMessageProvider());
        registerProvider(new HubMessageProvider());
    }

    /**
     * Enregistre un nouveau provider
     * @param provider le provider à enregistrer
     */
    public static void registerProvider(MessageProvider provider) {
        providers.put(provider.getSupportedMessageType(), provider);
    }

    /**
     * Récupère le provider pour un type de message donné
     * @param messageType le type de message
     * @return le provider correspondant
     * @throws IllegalArgumentException si aucun provider n'est trouvé
     */
    public static MessageProvider getProvider(MessageType messageType) {
        MessageProvider provider = providers.get(messageType);
        if (provider == null) {
            throw new IllegalArgumentException("No provider found for message type: " + messageType);
        }
        return provider;
    }

    /**
     * Vérifie si un provider existe pour un type de message
     * @param messageType le type de message
     * @return true si un provider existe
     */
    public static boolean hasProvider(MessageType messageType) {
        return providers.containsKey(messageType);
    }
}
