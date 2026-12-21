package com.jgabriel.contador.model;

public record WindowReport(String clinicId, String month, long windows, long quota, long overage, long overageCents) {
}