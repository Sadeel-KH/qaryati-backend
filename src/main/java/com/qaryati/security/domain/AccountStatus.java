/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.domain;

public enum AccountStatus {
    ACTIVE,
    DISABLED,   // switched off by an administrator
    LOCKED      // locked (e.g. suspicious activity); can be reactivated by an administrator
}