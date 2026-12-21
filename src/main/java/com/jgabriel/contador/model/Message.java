package com.jgabriel.contador.model;

import java.time.OffsetDateTime;

public record Message(String id, String clinicId, String patientPhone, String from, OffsetDateTime sentAt) {
}
