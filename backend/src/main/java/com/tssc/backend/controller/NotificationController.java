package com.tssc.backend.controller;

import com.tssc.backend.dto.request.DeviceTokenRequest;
import com.tssc.backend.dto.response.DeviceTokenResponse;
import com.tssc.backend.dto.response.NotificationResponse;
import com.tssc.backend.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService s) {
        service = s;
    }

    private String user(HttpServletRequest r) {
        return (String) r.getAttribute("userId");
    }

    @GetMapping
    public List<NotificationResponse> list(HttpServletRequest r) {
        return service.list(user(r));
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(HttpServletRequest r, @PathVariable String id) {
        service.markRead(user(r), id);
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceTokenResponse addDevice(HttpServletRequest r, @Valid @RequestBody DeviceTokenRequest req) {
        return service.addDevice(user(r), req.token(), req.platform());
    }

    @DeleteMapping("/devices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDevice(HttpServletRequest r, @PathVariable String id) {
        service.removeDevice(user(r), id);
    }
}
