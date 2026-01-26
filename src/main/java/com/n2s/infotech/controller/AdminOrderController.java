package com.n2s.infotech.controller;

import com.n2s.infotech.dto.OrderDto;
import com.n2s.infotech.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Contrôleur pour la gestion des commandes par les admins
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Slf4j
public class AdminOrderController {

    private final OrderService orderService;

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> getAllOrders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status
    ) {
        log.info("Admin fetching orders with search: {} and status: {}", search, status);
        
        List<OrderDto> orders = orderService.getAllOrdersWithFilters(search, status);
        return ResponseEntity.ok(orders);
    }
}
