package com.jgabriel.contador.service;

import com.jgabriel.contador.model.Clinic;
import com.jgabriel.contador.model.Message;
import com.jgabriel.contador.model.WindowReport;

import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WindowCounterService {

    public List<WindowReport> countWindows(List<Clinic> clinics, List<Message> messages) {

        Map<String, Clinic> clinicMap = new HashMap<>();
        for (Clinic clinic : clinics) {
            clinicMap.put(clinic.id(), clinic);
        }

        // Cria uma cópia para não alterar a lista original e ordena pelo instante exato (UTC)
        List<Message> sortedMessages = new ArrayList<>(messages);
        sortedMessages.sort(Comparator.comparing(m -> m.sentAt().toInstant()));

        Set<String> seenIds = new HashSet<>();

        // Guarda o instante da última mensagem do paciente por conversa (clinicId|patientPhone)
        Map<String, Instant> lastPatientMessage = new HashMap<>();

        // Conta quantas janelas foram abertas por clínica e mês (clinicId|YYYY-MM)
        Map<String, Long> windowsCount = new HashMap<>();

        Duration twentyFourHours = Duration.ofHours(24);

        for (Message msg : sortedMessages) {
            // Ignora mensagens duplicadas (mesmo ID)
            if (!seenIds.add(msg.id())) {
                continue;
            }

            // Mensagens da clínica (ex.: lembretes) não abrem janela
            if (!"patient".equals(msg.from())) {
                continue;
            }

            Clinic clinic = clinicMap.get(msg.clinicId());
            if (clinic == null) {
                continue;
            }

            String conversationKey = msg.clinicId() + "|" + msg.patientPhone();
            Instant currentInstant = msg.sentAt().toInstant();
            Instant previousInstant = lastPatientMessage.get(conversationKey);

            // Abre nova janela se for a 1.ª mensagem ou passou-se mais de 24h da última do paciente
            boolean isNewWindow = previousInstant == null
                    || Duration.between(previousInstant, currentInstant).compareTo(twentyFourHours) > 0;

            // Sempre atualiza a última mensagem do paciente (mesmo sem abrir nova janela)
            lastPatientMessage.put(conversationKey, currentInstant);

            if (isNewWindow) {
                // Converte para o fuso da clínica antes de descobrir o mês (evita erro na virada às 23h do dia 31)
                ZoneId zoneId = ZoneId.of(clinic.timezone());
                YearMonth month = YearMonth.from(currentInstant.atZone(zoneId));
                String reportKey = msg.clinicId() + "|" + month;

                windowsCount.put(reportKey, windowsCount.getOrDefault(reportKey, 0L) + 1);
            }
        }

        // Montar e retornar a List<WindowReport> com cota, excedente e custo em centavos
        List<WindowReport> reports = new ArrayList<>();

        for (Map.Entry<String, Long> entry: windowsCount.entrySet()) {
            // Separa a chave "clinicId|YYYY-MM" (o \\ escapa o | porque split usa regex)
            String[] parts = entry.getKey().split("\\|");
            String clinicId = parts[0];
            String month = parts[1];

            Clinic clinic = clinicMap.get(clinicId);
            long windows = entry.getValue();
            long quota = (long) clinic.professionals() * clinic.quotaPerProfessional();
            long overage = Math.max(0L, windows - quota);
            long overageCents = overage * clinic.overageCents();

            reports.add(new WindowReport(clinicId, month, windows, quota, overage, overageCents));
        }

        // Ordena o relatório por clínica e mês para saída previsível (ótimo para testes e JSON)
        reports.sort(Comparator.comparing(WindowReport::clinicId).thenComparing(WindowReport::month));

        return reports;
    }
}