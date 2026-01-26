package com.n2s.infotech.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.n2s.infotech.dto.CreateOrderRequest;
import com.n2s.infotech.dto.OrderDto;
import com.n2s.infotech.dto.OrderItemRequestDto;
import com.n2s.infotech.model.Listing;
import com.n2s.infotech.model.Order;
import com.n2s.infotech.model.OrderItem;
import com.n2s.infotech.model.User;
import com.n2s.infotech.repository.CartItemRepository;
import com.n2s.infotech.repository.ListingRepository;
import com.n2s.infotech.repository.OrderRepository;
import com.n2s.infotech.repository.UserRepository;
import com.n2s.infotech.util.OrderNumberGenerator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service pour gérer les commandes
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final CartItemRepository cartItemRepository;
    private final StripeService stripeService;
    private final ObjectMapper objectMapper;

    /**
     * Crée une nouvelle commande
     */
    @Transactional
    public OrderDto createOrder(CreateOrderRequest request) {
        User buyer = userRepository.findById(request.getBuyerId())
                .orElseThrow(() -> new RuntimeException("Buyer not found"));

        // Vérifier que le paiement a réussi si paymentIntentId est fourni
        if (request.getPaymentIntentId() != null && !request.getPaymentIntentId().isEmpty()) {
            boolean paymentSuccess = stripeService.verifyPaymentSuccess(request.getPaymentIntentId());
            if (!paymentSuccess) {
                throw new RuntimeException("Le paiement n'a pas été confirmé");
            }
        }

        Order order = Order.builder()
                .buyer(buyer)
                .status("CREATED")
                .paymentIntentId(request.getPaymentIntentId())
                .paymentStatus(request.getPaymentIntentId() != null ? "succeeded" : "pending")
                .deliveryMethod(request.getDeliveryMethod())
                .shippingCost(request.getShippingCost() != null ? BigDecimal.valueOf(request.getShippingCost()) : BigDecimal.ZERO)
                .build();

        // Ajouter l'adresse de livraison si fournie
        if (request.getShippingAddress() != null) {
            try {
                String addressJson = objectMapper.writeValueAsString(request.getShippingAddress());
                order.setShippingAddress(addressJson);
            } catch (JsonProcessingException e) {
                log.error("Erreur lors de la sérialisation de l'adresse", e);
            }
        }

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequestDto itemRequest : request.getItems()) {
            Listing listing = listingRepository.findById(itemRequest.getListingId())
                    .orElseThrow(() -> new RuntimeException("Listing not found: " + itemRequest.getListingId()));

            // Vérifier la disponibilité
            if (!listing.getActive() || listing.getQuantity() < itemRequest.getQuantity()) {
                throw new RuntimeException("Insufficient stock for listing: " + listing.getId());
            }

            // Créer l'item de commande
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .listing(listing)
                    .quantity(itemRequest.getQuantity())
                    .price(listing.getPrice())
                    .build();
            items.add(orderItem);

            // Calculer le total
            total = total.add(listing.getPrice().multiply(BigDecimal.valueOf(itemRequest.getQuantity())));

            // Réduire le stock
            listing.setQuantity(listing.getQuantity() - itemRequest.getQuantity());
            if (listing.getQuantity() == 0) {
                listing.setActive(false);
            }
            listingRepository.save(listing);
        }

        order.setItems(items);
        order.setTotal(total);
        
        // Mettre à jour le statut si le paiement est confirmé
        if ("succeeded".equals(order.getPaymentStatus())) {
            order.setStatus("PAID");
        }
        
        // Sauvegarder d'abord pour obtenir l'ID
        order = orderRepository.save(order);
        
        // Générer et assigner le numéro de commande
        String orderNumber = OrderNumberGenerator.generate(order.getId(), order.getCreatedAt());
        order.setOrderNumber(orderNumber);
        
        // Sauvegarder à nouveau avec le numéro
        order = orderRepository.save(order);
        
        log.info("Commande créée - ID: {}, Numéro: {}, Buyer: {}",
                order.getId(), order.getOrderNumber(), buyer.getEmail());

        // Vider le panier après la commande
        cartItemRepository.deleteByUserId(buyer.getId());

        return convertToDto(order);
    }

    /**
     * Récupère toutes les commandes d'un utilisateur
     */
    public List<OrderDto> getUserOrders(Long userId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(userId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Récupère une commande par son ID
     */
    public OrderDto getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        return convertToDto(order);
    }

    /**
     * Récupère une commande par son numéro
     */
    public OrderDto getOrderByNumber(String orderNumber) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new RuntimeException("Order not found with number: " + orderNumber));
        return convertToDto(order);
    }

    /**
     * Met à jour le statut d'une commande
     */
    public OrderDto updateOrderStatus(Long orderId, String status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        order.setStatus(status);
        order = orderRepository.save(order);

        return convertToDto(order);
    }

    /**
     * Recherche les commandes d'un vendeur avec filtre optionnel
     */
    public List<OrderDto> getSellerOrders(Long sellerId, String search) {
        return orderRepository.findBySellerIdAndOptionalSearch(sellerId, search).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Recherche admin avec filtres
     */
    public List<OrderDto> getAllOrdersWithFilters(String search, String status) {
        return orderRepository.findWithFilters(search, status).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * Convertit une Order en DTO
     */
    private OrderDto convertToDto(Order order) {
        return OrderDto.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .buyerId(order.getBuyer().getId())
                .createdAt(order.getCreatedAt())
                .total(order.getTotal())
                .status(order.getStatus())
                .deliveryMethod(order.getDeliveryMethod())
                .shippingCost(order.getShippingCost())
                .shippingAddress(order.getShippingAddress())
                .items(order.getItems().stream().map(item ->
                        OrderDto.OrderItemDto.builder()
                                .id(item.getId())
                                .listingId(item.getListing().getId())
                                .productTitle(item.getListing().getProduct().getTitle())
                                .quantity(item.getQuantity())
                                .price(item.getPrice())
                                .build()
                ).collect(Collectors.toList()))
                .build();
    }
}

