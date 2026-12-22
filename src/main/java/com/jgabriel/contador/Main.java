package com.jgabriel.contador;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.jgabriel.contador.model.Clinic;
import com.jgabriel.contador.model.Message;
import com.jgabriel.contador.model.WindowReport;
import com.jgabriel.contador.service.WindowCounterService;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {

        if (args.length < 2) {
            System.out.println("Uso: java Main <clinics.json> <messages.json>");
            return;
        }

        // Registra JavaTimeModule para o Jackson saber ler/escrever OffsetDateTime
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.enable(SerializationFeature.INDENT_OUTPUT);

        List<Clinic> clinics = mapper.readValue(
                new File(args[0]),
                new TypeReference<List<Clinic>>() {}
        );

        List<Message> messages = mapper.readValue(
                new File(args[1]),
                new TypeReference<List<Message>>() {}
        );

        WindowCounterService service = new WindowCounterService();

        long inicio = System.currentTimeMillis();
        List<WindowReport> reports = service.countWindows(clinics, messages);
        long tempoMs = System.currentTimeMillis() - inicio;

        System.err.println("Processadas " + messages.size() + " mensagens em " + tempoMs + " ms");

        String jsonOutput = mapper.writeValueAsString(reports);
        System.out.println(jsonOutput);
    }
}
