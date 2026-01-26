package com.n2s.infotech.controller;

import com.n2s.infotech.dto.OrderDto;
import com.n2s.infotech.dto.UpdateOrderStatusRequest;
import com.n2s.infotech.model.Order;
import com.n2s.infotech.model.SellerProfile;
import com.n2s.infotech.model.User;
import com.n2s.infotech.repository.OrderRepository;
import com.n2s.infotech.repository.SellerProfileRepository;
import com.n2s.infotech.repository.UserRepository;
import com.n2s.infotech.service.EmailService;
import com.n2s.infotech.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Contrôleur pour les commandes des vendeurs
 */
@RestController
@RequestMapping("/api/seller")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
@Slf4j
public class SellerController {

    private final OrderService orderService;
    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final OrderRepository orderRepository;
    private final EmailService emailService;

    private Long getSellerProfileIdFromAuth(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        SellerProfile sellerProfile = sellerProfileRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Seller profile not found"));
        
        return sellerProfile.getId();
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> getSellerOrders(
            @RequestParam(required = false) String search,
            Authentication authentication
    ) {
        Long sellerProfileId = getSellerProfileIdFromAuth(authentication);
        log.info("Fetching orders for seller profile: {} with search: {}", sellerProfileId, search);
        
        List<OrderDto> orders = orderService.getSellerOrders(sellerProfileId, search);
        return ResponseEntity.ok(orders);
    }

    @PutMapping("/orders/{orderId}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            Authentication authentication
    ) {
        try {
            Long sellerProfileId = getSellerProfileIdFromAuth(authentication);
            
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new RuntimeException("Order not found"));
            
            // Vérifier que le vendeur possède au moins un produit dans cette commande
            boolean hasSellersProduct = order.getItems().stream()
                    .anyMatch(item -> item.getListing() != null && 
                            item.getListing().getSeller().getId().equals(sellerProfileId));
            
            if (!hasSellersProduct) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Vous n'êtes pas autorisé à modifier cette commande"));
            }
            
            // Mettre à jour le statut
            OrderDto updatedOrder = orderService.updateOrderStatus(orderId, request.getStatus());
            
            // Envoyer l'email si expédié
            if ("SHIPPED".equals(request.getStatus())) {
                emailService.sendOrderShippedEmail(order);
            }
            
            return ResponseEntity.ok(updatedOrder);
            
        } catch (Exception e) {
            log.error("Error updating order status {}: {}", orderId, e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Erreur lors de la mise à jour du statut"));
        }
    }
}
