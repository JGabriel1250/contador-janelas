package com.jgabriel.contador.model;

public record WindowReport(String clinicLd, String month, long windows, long quota, long overage, long overageCents) {
}
