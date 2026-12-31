# Contador de Janelas de Conversa

Solução para o desafio técnico de estágio em **Software Engineer** da **Analu**.

O projeto é uma aplicação CLI em **Java** que recebe listas de clínicas e mensagens em JSON (possivelmente fora de ordem e com duplicatas), aplica as regras de negócio de abertura de janelas de conversa de 24h por fuso horário da clínica e gera um relatório mensal com cota, excedente e valor em centavos.

## Demo interativa

Acesse a [demonstração no GitHub Pages](https://jgabriel1250.github.io/contador-janelas/). Ela é uma página estática em HTML, CSS e JavaScript (na pasta `docs/`) que espelha a lógica do `WindowCounterService.java` para testar as regras de borda diretamente no navegador, sem precisar subir um servidor Java.

## Por que Java (e não TypeScript)?

A stack preferida da Analu é TypeScript, mas escolhi **Java 25** por ser a linguagem que estou estudando com mais profundidade no momento (incluindo POO, `Collections` e `java.time`). Isso me permitiu focar nas regras de negócio, nos casos de borda e na organização do código com mais segurança.

## O que foi feito

- **Modelagem (`record`):** `Clinic`, `Message` e `WindowReport`.
- **Regras de negócio (`WindowCounterService`):**
  - O método `countWindows` foi refatorado e modularizado em métodos privados de responsabilidade única (`indexClinics`, `prepareMessages`, `countWindowsByClinicAndMonth`, `resolveMonth` e `buildReports`) para facilitar a leitura e a manutenção.
  - Ordenação cronológica real das mensagens via `Instant`, mesmo quando chegam fora de ordem ou com fusos diferentes.
  - Descarte de mensagens duplicadas pelo `id` usando `Set<String>` (`HashSet`).
  - Ignora mensagens enviadas pela clínica (`from != "patient"`) na abertura de janela.
  - Abertura de nova janela na primeira mensagem do paciente ou quando o intervalo desde a **última mensagem do paciente** naquela conversa é **estritamente maior que 24h** (`> 24h`).
  - Conversão do instante para o fuso da clínica (`ZoneId`) usando `YearMonth` para contabilizar a janela no mês correto (inclusive em viradas às 23h do dia 31).
  - Cálculo de cota (`professionals * quotaPerProfessional`), janelas excedentes (com `Math.max(0L, ...)`) e custo em **centavos inteiros** (`long`) para evitar erros de ponto flutuante.
- **Testes unitários (`WindowCounterServiceTest` com JUnit 5):**
  - Primeira mensagem do paciente
  - Intervalo de 23h59 e 24h01 (e borda exata de 24h)
  - Resposta do paciente a um lembrete da clínica
  - Janela aberta às 23h do dia 31 no fuso da clínica
  - Mensagens chegando fora de ordem
  - Mensagem duplicada (mesmo `id`)
  - Cálculo de excedente e valor em centavos
- **CLI (`Main.java`):**
  - Recebe os caminhos dos arquivos JSON via argumentos de linha de comando.
  - Utiliza **Jackson** (`jackson-databind` + `jackson-datatype-jsr310`) para ler/escrever `OffsetDateTime`.
  - Mede o tempo de processamento em memória e imprime no `System.err`, mantendo o JSON puro no `System.out`.
- **Gerador de carga (`DataGenerator.java`):**
  - Gera dados fictícios (50 clínicas e 100.000 mensagens) com seed fixa (`Random(42)`), mistura de fusos, mensagens de clínica/paciente e ~5% de IDs duplicados.
  - Os arquivos `data/*_large.json` são ignorados no `.gitignore`.

## Como rodar

### Pré-requisitos
- Java 25 (ou compatível)
- Maven

### 1. Rodar os testes
```bash
mvn test
```

### 2. Compilar o projeto
```bash
mvn compile
```

### 3. Gerar dados de volume (opcional)
Execute a classe `com.jgabriel.contador.generator.DataGenerator` (pela IDE ou via Maven) para criar `data/clinics_large.json` e `data/messages_large.json`.

### 4. Executar a CLI
```bash
mvn exec:java -Dexec.mainClass="com.jgabriel.contador.Main" -Dexec.args="data/clinics.json data/messages.json"
```
*(Ou execute `Main` diretamente pela IDE passando os dois arquivos como argumentos.)*

**Exemplo de saída:**
```json
[
  {
    "clinicId": "c1",
    "month": "2027-03",
    "windows": 312,
    "quota": 300,
    "overage": 12,
    "overageCents": 600
  }
]
```

No teste local com **100.000 mensagens** e **50 clínicas**, o processamento em memória (`countWindows`) levou cerca de **554 ms** (Java 25).

## Estrutura do projeto

```text
docs/
├── index.html        # Estrutura da demo interativa (GitHub Pages)
├── style.css         # Estilos da página
├── counter.js        # Lógica espelhada do WindowCounterService
└── app.js            # Dados de exemplo e manipulação do DOM
src/
├── main/java/com/jgabriel/contador/
│   ├── Main.java                       # Entrada CLI e serialização JSON
│   ├── model/
│   │   ├── Clinic.java
│   │   ├── Message.java
│   │   └── WindowReport.java
│   ├── service/
│   │   └── WindowCounterService.java   # Regra de contagem e cálculo
│   └── generator/
│       └── DataGenerator.java          # Gerador de carga fictícia
└── test/java/com/jgabriel/contador/service/
    └── WindowCounterServiceTest.java   # Testes unitários (JUnit 5)
```

## O que ficou de fora (e por quê)

Optei por priorizar todos os entregáveis obrigatórios bem feitos, testados e explicados:

- **Retomada de conversa (bônus):** exigiria rastrear a última mensagem geral (paciente ou clínica) e o estado de atendimento (robô vs. humano).
- **Processamento em streaming (bônus):** com 100.000 mensagens, a leitura com Jackson e o processamento em memória foram rápidos o suficiente. Para volumes na casa de milhões ou arquivos maiores que a RAM disponível, o ideal seria usar `JsonParser` em streaming do Jackson.
- **Mudança de profissionais no meio do mês (bônus):** não foi modelado histórico de alterações de plano/profissionais.
- **Versão incremental (hard core):** exigiria uma arquitetura orientada a eventos (API ou fila) com persistência externa (ex.: PostgreSQL/Redis) para guardar IDs processados, último instante por conversa e contadores mensais sem reprocessar o histórico.

## Dificuldades, pesquisas e uso de IA

Este foi um desafio importante para tirar da teoria alguns conceitos que eu ainda tinha pouca prática:

- **Datas e fusos horários (`java.time`):** precisei pesquisar e entender bem a diferença entre `OffsetDateTime`, `Instant`, `ZoneId` e `YearMonth` para não errar na ordenação nem na virada de mês às 23h.
- **Collections e lambdas na prática:** revisitei bastante o uso de `Set`, `Map` e `Comparator.comparing(...)` para deduplicar IDs, guardar o estado de cada conversa e ordenar sem alterar a lista original.
- **Testes automatizados (JUnit 5) e Jackson:** foi uma das minhas primeiras vezes estruturando testes unitários cobrindo casos de borda e configurando o Jackson com `JavaTimeModule` e `TypeReference`.
- **Uso de IA:** usei IA como apoio para destravar sintaxe, estruturar os testes e montar o gerador de dados, mas revisei cada classe e fiz sessões de perguntas e respostas sobre o próprio código para garantir que consigo explicar cada decisão e trecho implementado.
