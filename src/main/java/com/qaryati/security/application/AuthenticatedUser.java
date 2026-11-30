/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import org.springframework.security.core.AuthenticatedPrincipal;

import java.util.Set;

/**
 * The security principal of every authenticated request.
 * INTEGRATION CONTRACT: {@code id} is the database id of the user (type Long, same as
 * audit_log.changed_by, created_by, reviewed_by). Other modules must get it from the principal
 * (or CurrentUserProvider), never from a request body.
 */
public record AuthenticatedUser(Long id, String email, Set<String> roles, Set<String> permissions)
        implements AuthenticatedPrincipal {

    @Override
    public String getName() {
        return String.valueOf(id);
    }
}