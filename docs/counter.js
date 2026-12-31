const WINDOW_DURATION_MS = 24 * 60 * 60 * 1000;

function indexClinics(clinics) {
  const clinicMap = new Map();
  for (const clinic of clinics) {
    clinicMap.set(clinic.id, clinic);
  }
  return clinicMap;
}

function prepareMessages(messages) {
  const sortedMessages = [...messages].sort(
    (left, right) => Date.parse(left.sentAt) - Date.parse(right.sentAt),
  );
  const seenIds = new Set();
  const validMessages = [];

  for (const message of sortedMessages) {
    if (seenIds.has(message.id)) {
      continue;
    }
    seenIds.add(message.id);
    if (message.from === "patient") {
      validMessages.push(message);
    }
  }

  return validMessages;
}

function resolveMonth(instant, timezone) {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: timezone,
    year: "numeric",
    month: "2-digit",
  }).formatToParts(new Date(instant));
  const year = parts.find((part) => part.type === "year").value;
  const month = parts.find((part) => part.type === "month").value;
  return `${year}-${month}`;
}

function countWindowsByClinicAndMonth(messages, clinicMap) {
  const lastPatientMessage = new Map();
  const windowsCount = new Map();

  for (const message of messages) {
    const clinic = clinicMap.get(message.clinicId);
    if (!clinic) {
      continue;
    }

    const conversationKey = `${message.clinicId}|${message.patientPhone}`;
    const currentInstant = Date.parse(message.sentAt);
    const previousInstant = lastPatientMessage.get(conversationKey);
    const isNewWindow =
      previousInstant === undefined ||
      currentInstant - previousInstant > WINDOW_DURATION_MS;

    lastPatientMessage.set(conversationKey, currentInstant);

    if (isNewWindow) {
      const reportKey = `${message.clinicId}|${resolveMonth(currentInstant, clinic.timezone)}`;
      windowsCount.set(reportKey, (windowsCount.get(reportKey) || 0) + 1);
    }
  }

  return windowsCount;
}

function buildReports(windowsCount, clinicMap) {
  const reports = [];

  for (const [reportKey, windows] of windowsCount) {
    const separatorIndex = reportKey.indexOf("|");
    const clinicId = reportKey.slice(0, separatorIndex);
    const month = reportKey.slice(separatorIndex + 1);
    const clinic = clinicMap.get(clinicId);
    const quota = clinic.professionals * clinic.quotaPerProfessional;
    const overage = Math.max(0, windows - quota);

    reports.push({
      clinicId,
      month,
      windows,
      quota,
      overage,
      overageCents: overage * clinic.overageCents,
    });
  }

  reports.sort((left, right) =>
    left.clinicId < right.clinicId
      ? -1
      : left.clinicId > right.clinicId
        ? 1
        : left.month < right.month
          ? -1
          : left.month > right.month
            ? 1
            : 0,
  );
  return reports;
}

function countWindows(clinics, messages) {
  const clinicMap = indexClinics(clinics);
  const validMessages = prepareMessages(messages);
  const windowsCount = countWindowsByClinicAndMonth(validMessages, clinicMap);
  return buildReports(windowsCount, clinicMap);
}
