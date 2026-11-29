/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.integration.geocoding;

/**
 *
 * @author zaina
 */
/** Provider-independent result. The rest of the app never sees provider-specific JSON. */
public record GeoLocation(String displayName, double latitude, double longitude, String provider) {
}