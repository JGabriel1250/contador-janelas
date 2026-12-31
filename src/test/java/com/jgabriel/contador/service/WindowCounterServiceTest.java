package com.jgabriel.contador.service;

import com.jgabriel.contador.model.Clinic;
import com.jgabriel.contador.model.Message;
import com.jgabriel.contador.model.WindowReport;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WindowCounterServiceTest {

    private final WindowCounterService service = new WindowCounterService();

    @Test
    void deveAbrirApenasUmaJanelaEmExatamente24Horas() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        List<Message> messages = List.of(
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T10:00:00-03:00")),
                new Message("m2", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-11T10:00:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals(1L, reports.get(0).windows());
    }

    @Test
    void deveAbrirNovaJanelaAposMaisDe24Horas() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        List<Message> messages = List.of(
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T10:00:00-03:00")),
                new Message("m2", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-11T10:00:01-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals(2L, reports.get(0).windows());
    }

    @Test
    void deveIgnorarMensagensDuplicadasEMensagensDaClinica() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        List<Message> messages = List.of(
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T10:00:00-03:00")),
                // Mesmo ID deve ser ignorado pela deduplicação
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-15T10:00:00-03:00")),
                // Mensagem enviada pela clínica não abre janela
                new Message("m2", "c1", "+5579999990001", "clinic",
                        OffsetDateTime.parse("2026-03-20T10:00:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals(1L, reports.get(0).windows());
    }

    @Test
    void deveContarNoMesCertoUsandoOFusoDaClinica() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        // Em UTC já é 01/04 às 02:00, mas no fuso da clínica ainda é 31/03 às 23:00
        List<Message> messages = List.of(
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-31T23:00:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals("2026-03", reports.get(0).month());
        assertEquals(1L, reports.get(0).windows());
    }

    @Test
    void deveCalcularCotaExcedenteECustoEmCentavos() {
        // Cota = 1 profissional * 2 = 2 janelas; 3 abertas geram 1 excedente (50 centavos)
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 2, 50);

        List<Message> messages = List.of(
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-01T10:00:00-03:00")),
                new Message("m2", "c1", "+5579999990002", "patient",
                        OffsetDateTime.parse("2026-03-01T10:00:00-03:00")),
                new Message("m3", "c1", "+5579999990003", "patient",
                        OffsetDateTime.parse("2026-03-01T10:00:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        WindowReport report = reports.get(0);
        assertEquals(3L, report.windows());
        assertEquals(2L, report.quota());
        assertEquals(1L, report.overage());
        assertEquals(50L, report.overageCents());
    }

    @Test
    void deveAbrirJanelaQuandoPacienteRespondeLembreteDaClinica() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        List<Message> messages = List.of(
                // Lembrete enviado pela clínica não abre janela sozinho
                new Message("m1", "c1", "+5579999990001", "clinic",
                        OffsetDateTime.parse("2026-03-10T09:00:00-03:00")),
                // Resposta do paciente abre 1 janela
                new Message("m2", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T09:05:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals(1L, reports.get(0).windows());
    }

    @Test
    void deveCalcularCorretamenteMensagensForaDeOrdem() {
        Clinic clinic = new Clinic("c1", "America/Sao_Paulo", 1, 10, 50);

        // Chegam fora de ordem: m3 (dia 12), m1 (dia 10 às 10:00), m2 (dia 10 às 15:00)
        // Ordenadas: m1 abre a janela 1, m2 está dentro das 24h, m3 abre a janela 2
        List<Message> messages = List.of(
                new Message("m3", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-12T10:00:00-03:00")),
                new Message("m1", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T10:00:00-03:00")),
                new Message("m2", "c1", "+5579999990001", "patient",
                        OffsetDateTime.parse("2026-03-10T15:00:00-03:00"))
        );

        List<WindowReport> reports = service.countWindows(List.of(clinic), messages);

        assertEquals(1, reports.size());
        assertEquals(2L, reports.get(0).windows());
    }
}