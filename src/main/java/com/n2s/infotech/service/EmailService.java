package com.n2s.infotech.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.n2s.infotech.dto.ShippingAddressDto;
import com.n2s.infotech.model.Order;
import com.n2s.infotech.model.OrderItem;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Service d'envoi d'emails
 * Le HTML est genere cote frontend et envoye au backend pour envoi SMTP
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final ObjectMapper objectMapper;

    @Value("${app.mail.from}")
    private String fromEmail;

    /**
     * Envoie un email HTML de maniere asynchrone
     *
     * @param to Destinataire
     * @param subject Sujet de l'email
     * @param htmlContent Contenu HTML (genere par le frontend)
     */
    @Async
    public void sendEmail(String to, String subject, String htmlContent) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // true = HTML

            mailSender.send(message);
            log.info("✅ Email envoye avec succes a: {}", to);

        } catch (MessagingException e) {
            log.error("❌ Erreur lors de l'envoi de l'email a: {}", to, e);
            throw new RuntimeException("Echec de l'envoi de l'email", e);
        }
    }

    /**
     * Envoie un email au client pour l'informer de l'expédition de sa commande
     */
    @Async
    public void sendOrderShippedEmail(Order order) {
        try {
            String buyerEmail = order.getBuyer().getEmail();
            String buyerName = order.getBuyer().getDisplayName() != null 
                ? order.getBuyer().getDisplayName() 
                : "Client";
            
            String subject = "📦 Votre commande " + order.getOrderNumber() + " a été expédiée !";
            
            String htmlContent = buildShippedEmailHtml(order, buyerName);
            
            sendEmail(buyerEmail, subject, htmlContent);
            
            log.info("Email d'expédition envoyé à {} pour la commande {}", 
                    buyerEmail, order.getOrderNumber());
                    
        } catch (Exception e) {
            log.error("Erreur lors de l'envoi de l'email d'expédition: {}", e.getMessage());
        }
    }

    private String buildShippedEmailHtml(Order order, String buyerName) {
        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family: Arial, sans-serif; color: #333;'>");
        html.append("<div style='max-width: 600px; margin: 0 auto; padding: 20px;'>");
        
        html.append("<h1 style='color: #6366f1;'>📦 Votre commande a été expédiée !</h1>");
        html.append("<p>Bonjour ").append(buyerName).append(",</p>");
        html.append("<p>Bonne nouvelle ! Votre commande a été expédiée par le vendeur.</p>");
        
        html.append("<div style='background: #f3f4f6; padding: 15px; border-radius: 8px; margin: 20px 0;'>");
        html.append("<p style='margin: 0; font-size: 14px; color: #6b7280;'>Numéro de commande</p>");
        html.append("<p style='margin: 5px 0 0 0; font-size: 18px; font-weight: bold; color: #1f2937;'>");
        html.append(order.getOrderNumber()).append("</p>");
        html.append("</div>");
        
        if ("home".equals(order.getDeliveryMethod()) && order.getShippingAddress() != null) {
            try {
                ShippingAddressDto address = objectMapper.readValue(
                    order.getShippingAddress(), ShippingAddressDto.class);
                
                html.append("<h3>📍 Adresse de livraison</h3>");
                html.append("<p style='line-height: 1.6;'>");
                html.append(address.getFirstName()).append(" ").append(address.getLastName()).append("<br>");
                html.append(address.getStreet()).append("<br>");
                html.append(address.getPostalCode()).append(" ").append(address.getCity()).append("<br>");
                html.append(address.getCountry());
                html.append("</p>");
                html.append("<p style='color: #6b7280; font-size: 14px;'>");
                html.append("Vous recevrez votre commande dans les prochains jours.");
                html.append("</p>");
            } catch (Exception e) {
                log.error("Erreur parsing shipping address", e);
            }
        } else {
            html.append("<h3>📍 Retrait en magasin</h3>");
            html.append("<p>Votre commande est prête à être retirée à notre magasin.</p>");
        }
        
        html.append("<h3>📋 Détails de votre commande</h3>");
        html.append("<table style='width: 100%; border-collapse: collapse;'>");
        
        for (OrderItem item : order.getItems()) {
            html.append("<tr style='border-bottom: 1px solid #e5e7eb;'>");
            html.append("<td style='padding: 10px 0;'>");
            html.append("<strong>").append(item.getListing().getProduct().getTitle()).append("</strong><br>");
            html.append("<span style='color: #6b7280; font-size: 14px;'>Quantité : ");
            html.append(item.getQuantity()).append("</span>");
            html.append("</td>");
            html.append("<td style='text-align: right; padding: 10px 0;'>");
            html.append(String.format("%.2f €", item.getPrice()));
            html.append("</td>");
            html.append("</tr>");
        }
        
        html.append("<tr style='font-weight: bold; font-size: 16px;'>");
        html.append("<td style='padding: 15px 0;'>Total</td>");
        html.append("<td style='text-align: right; padding: 15px 0; color: #6366f1;'>");
        html.append(String.format("%.2f €", order.getTotal()));
        html.append("</td>");
        html.append("</tr>");
        html.append("</table>");
        
        html.append("<p style='margin-top: 30px; color: #9ca3af; font-size: 12px; text-align: center;'>");
        html.append("Merci d'avoir commandé sur InfoTech Electronics.<br>");
        html.append("Si vous avez des questions, contactez-nous.");
        html.append("</p>");
        
        html.append("</div></body></html>");
        
        return html.toString();
    }
}


