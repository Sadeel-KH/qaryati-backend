/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.api;

import com.qaryati.security.domain.AccountStatus;
import com.qaryati.security.domain.AppUser;

import java.time.LocalDateTime;
import java.util.Set;

public record UserResponse(Long id, String email, AccountStatus status, Set<String> roles,
                           LocalDateTime createdAt) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getStatus(),
                user.roleNames(), user.getCreatedAt());
    }
}