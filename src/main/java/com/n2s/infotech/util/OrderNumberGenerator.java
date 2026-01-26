package com.n2s.infotech.util;

import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Générateur de numéro de commande unique
 * Format: INF-{timestamp_6_derniers_chiffres}-{orderId_4_chiffres}
 * Exemple: INF-029458-0010
 */
public class OrderNumberGenerator {

    /**
     * Génère un numéro de commande unique
     *
     * @param orderId L'ID de la commande
     * @param createdAt La date de création de la commande
     * @return Le numéro de commande formaté
     */
    public static String generate(Long orderId, OffsetDateTime createdAt) {
        // Convertir OffsetDateTime en timestamp (millisecondes)
        long timestamp = createdAt
                .toInstant()
                .toEpochMilli();

        // Prendre les 6 derniers chiffres du timestamp
        String timestampPart = String.valueOf(timestamp).substring(
                String.valueOf(timestamp).length() - 6
        );

        // Formater l'ID sur 4 chiffres (avec padding de zéros)
        String orderIdPart = String.format("%04d", orderId);

        return String.format("INF-%s-%s", timestampPart, orderIdPart);
    }
}
