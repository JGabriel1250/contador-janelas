package com.jgabriel.contador.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jgabriel.contador.model.Clinic;
import com.jgabriel.contador.model.Message;

import java.io.File;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class DataGenerator {
    static void main(String[] args) throws IOException {

        int clinicCount = 50;
        int totalMessages = 1_000_000;

        Random random = new Random(42);
        List<Clinic> clinics = new ArrayList<>();
        String[] timezones = {"America/Sao_Paulo", "America/Manaus", "America/Fortaleza"};

        for (int i = 1; i <= clinicCount; i++) {
            String tz = timezones[random.nextInt(timezones.length)];
            int professionals = 1 + random.nextInt(5);
            clinics.add(new Clinic("c" + i, tz, professionals, 20, 50));
        }

        List<Message> messages = new ArrayList<>(totalMessages);
        OffsetDateTime baseDate = OffsetDateTime.of(2026, 3, 1, 0, 0, 0, 0, ZoneOffset.UTC);

        for (int i = 1; i <= totalMessages; i++) {
            String clinicId = "c" + (1 + random.nextInt(clinicCount));
            String phone = "+55799999" + String.format("%05d", random.nextInt(20_000));
            String from = random.nextDouble() < 0.8 ? "patient" : "clinic";

            // Gera datas espalhadas em 60 dias (fora de ordem de propósito)
            long randomSeconds = random.nextInt(60 * 24 * 60 * 60);
            OffsetDateTime sentAt = baseDate.plusSeconds(randomSeconds);

            // Cerca de 5% de IDs duplicados para exercitar o HashSet
            String id = (i > 100 && random.nextDouble() < 0.05)
                    ? "m" + (1 + random.nextInt(i - 1))
                    : "m" + i;

            messages.add(new Message(id, clinicId, phone, from, sentAt));
        }

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());

        mapper.writeValue(new File("data/clinics_large.json"), clinics);
        mapper.writeValue(new File("data/messages_large.json"), messages);

        System.out.println("Gerados: " + clinicCount + " clínicas e " + totalMessages + " mensagens.");
    }
}
