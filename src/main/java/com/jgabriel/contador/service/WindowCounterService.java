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

    private static final Duration WINDOW_DURATION = Duration.ofHours(24);

    public List<WindowReport> countWindows(List<Clinic> clinics, List<Message> messages) {
        Map<String, Clinic> clinicMap = indexClinics(clinics);
        List<Message> validMessages = prepareMessages(messages);
        Map<String, Long> windowsCount = countWindowsByClinicAndMonth(validMessages, clinicMap);
        return buildReports(windowsCount, clinicMap);
    }

    private Map<String, Clinic> indexClinics(List<Clinic> clinics) {
        Map<String, Clinic> clinicMap = new HashMap<>();
        for (Clinic clinic : clinics) {
            clinicMap.put(clinic.id(), clinic);
        }
        return clinicMap;
    }

    private List<Message> prepareMessages(List<Message> messages) {
        // Cria uma cópia para não alterar a lista original e ordena pelo instante exato (UTC)
        List<Message> sortedMessages = new ArrayList<>(messages);
        sortedMessages.sort(Comparator.comparing(m -> m.sentAt().toInstant()));

        Set<String> seenIds = new HashSet<>();
        List<Message> validMessages = new ArrayList<>();

        for (Message msg : sortedMessages) {
            // Ignora mensagens duplicadas (mesmo ID) e mensagens enviadas pela clínica
            if (!seenIds.add(msg.id()) || !"patient".equals(msg.from())) {
                continue;
            }
            validMessages.add(msg);
        }

        return validMessages;
    }

    private Map<String, Long> countWindowsByClinicAndMonth(
            List<Message> messages,
            Map<String, Clinic> clinicMap) {

        Map<String, Instant> lastPatientMessage = new HashMap<>();
        Map<String, Long> windowsCount = new HashMap<>();

        for (Message msg : messages) {
            Clinic clinic = clinicMap.get(msg.clinicId());
            if (clinic == null) {
                continue;
            }

            String conversationKey = msg.clinicId() + "|" + msg.patientPhone();
            Instant currentInstant = msg.sentAt().toInstant();
            Instant previousInstant = lastPatientMessage.get(conversationKey);

            boolean isNewWindow = previousInstant == null
                    || Duration.between(previousInstant, currentInstant).compareTo(WINDOW_DURATION) > 0;

            lastPatientMessage.put(conversationKey, currentInstant);

            if (isNewWindow) {
                String reportKey = msg.clinicId() + "|" + resolveMonth(currentInstant, clinic.timezone());
                windowsCount.put(reportKey, windowsCount.getOrDefault(reportKey, 0L) + 1);
            }
        }

        return windowsCount;
    }

    private YearMonth resolveMonth(Instant instant, String timezone) {
        return YearMonth.from(instant.atZone(ZoneId.of(timezone)));
    }

    private List<WindowReport> buildReports(
            Map<String, Long> windowsCount,
            Map<String, Clinic> clinicMap) {

        List<WindowReport> reports = new ArrayList<>();

        for (Map.Entry<String, Long> entry : windowsCount.entrySet()) {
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

        reports.sort(Comparator.comparing(WindowReport::clinicId).thenComparing(WindowReport::month));
        return reports;
    }
}