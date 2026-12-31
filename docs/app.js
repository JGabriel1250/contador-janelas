const DEFAULT_CLINICS = [
  {
    id: "clinica-demo",
    timezone: "America/Sao_Paulo",
    professionals: 1,
    quotaPerProfessional: 3,
    overageCents: 500,
  },
];

const DEFAULT_MESSAGES = [
  {
    id: "m-apos-24h",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "patient",
    sentAt: "2026-03-12T09:05:01-03:00",
  },
  {
    id: "m-borda-24h",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "patient",
    sentAt: "2026-03-11T09:05:00-03:00",
  },
  {
    id: "m-duplicada",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "patient",
    sentAt: "2026-03-20T09:05:00-03:00",
  },
  {
    id: "m-resposta-lembrete",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "patient",
    sentAt: "2026-03-10T09:05:00-03:00",
  },
  {
    id: "m-lembrete-clinica",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "clinic",
    sentAt: "2026-03-10T09:00:00-03:00",
  },
  {
    id: "m-duplicada",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990001",
    from: "patient",
    sentAt: "2026-03-25T09:05:00-03:00",
  },
  {
    id: "m-virada-mes",
    clinicId: "clinica-demo",
    patientPhone: "+5511999990002",
    from: "patient",
    sentAt: "2026-04-01T01:00:00Z",
  },
];

const clinicsInput = document.getElementById("clinics-json");
const messagesInput = document.getElementById("messages-json");
const errorBox = document.getElementById("error-box");
const reportBody = document.getElementById("report-body");

function formatCents(cents) {
  return new Intl.NumberFormat("pt-BR", {
    style: "currency",
    currency: "BRL",
  }).format(cents / 100);
}

function showError(message) {
  errorBox.textContent = message;
  errorBox.hidden = false;
}

function clearError() {
  errorBox.textContent = "";
  errorBox.hidden = true;
}

function parseJsonArray(text, label) {
  let value;
  try {
    value = JSON.parse(text);
  } catch (error) {
    throw new Error(`${label}: JSON inválido (${error.message})`);
  }
  if (!Array.isArray(value)) {
    throw new Error(`${label}: o conteúdo deve ser uma lista JSON.`);
  }
  return value;
}

function validateInputs(clinics, messages) {
  for (const [index, clinic] of clinics.entries()) {
    if (
      !clinic ||
      typeof clinic.id !== "string" ||
      !clinic.id ||
      typeof clinic.timezone !== "string" ||
      !clinic.timezone ||
      !Number.isFinite(clinic.professionals) ||
      !Number.isFinite(clinic.quotaPerProfessional) ||
      !Number.isFinite(clinic.overageCents)
    ) {
      throw new Error(`Clínicas: item ${index + 1} precisa ter id, timezone, professionals, quotaPerProfessional e overageCents válidos.`);
    }
    try {
      new Intl.DateTimeFormat("en-CA", { timeZone: clinic.timezone });
    } catch {
      throw new Error(`Clínicas: fuso horário inválido no item ${index + 1}.`);
    }
  }

  for (const [index, message] of messages.entries()) {
    if (
      !message ||
      typeof message.id !== "string" ||
      typeof message.clinicId !== "string" ||
      typeof message.patientPhone !== "string" ||
      typeof message.from !== "string" ||
      typeof message.sentAt !== "string" ||
      !Number.isFinite(Date.parse(message.sentAt))
    ) {
      throw new Error(`Mensagens: item ${index + 1} precisa ter id, clinicId, patientPhone, from e sentAt ISO 8601 válidos.`);
    }
  }
}

function renderReports(reports) {
  reportBody.replaceChildren();

  if (reports.length === 0) {
    const row = document.createElement("tr");
    const cell = document.createElement("td");
    cell.className = "empty-state";
    cell.colSpan = 6;
    cell.textContent = "Nenhuma janela encontrada para os dados informados.";
    row.append(cell);
    reportBody.append(row);
    return;
  }

  for (const report of reports) {
    const row = document.createElement("tr");
    const values = [
      report.clinicId,
      report.month,
      report.windows,
      report.quota,
      report.overage,
      formatCents(report.overageCents),
    ];
    for (const value of values) {
      const cell = document.createElement("td");
      cell.textContent = String(value);
      row.append(cell);
    }
    reportBody.append(row);
  }
}

function calculate() {
  clearError();
  try {
    const clinics = parseJsonArray(clinicsInput.value, "Clínicas");
    const messages = parseJsonArray(messagesInput.value, "Mensagens");
    validateInputs(clinics, messages);
    renderReports(countWindows(clinics, messages));
  } catch (error) {
    showError(error.message);
  }
}

function resetDefaults() {
  clinicsInput.value = JSON.stringify(DEFAULT_CLINICS, null, 2);
  messagesInput.value = JSON.stringify(DEFAULT_MESSAGES, null, 2);
  calculate();
}

document.getElementById("calculate-button").addEventListener("click", calculate);
document.getElementById("restore-button").addEventListener("click", resetDefaults);

resetDefaults();
