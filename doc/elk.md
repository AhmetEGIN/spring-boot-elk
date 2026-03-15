# ELK Projesi — Log Akışı Dokümantasyonu

Bu doküman, Spring Boot uygulamasından üretilen logların konsola, dosyaya, Logstash'e ve nihayetinde Elasticsearch ile Kibana'ya kadar tam akışını açıklar.

---

## 1. Log Üretimi (Uygulama Katmanı)

Spring Boot uygulaması çalışırken loglar **SLF4J + Logback** ile üretilir:

- **LogDemoController** ve diğer sınıflar `LoggerFactory.getLogger(...)` ile logger alır.
- `log.info()`, `log.warn()`, `log.debug()`, `log.error()` çağrıları ile log mesajları oluşturulur.
- İsteğe bağlı olarak **MDC** (Mapped Diagnostic Context) ile `traceId`, `orderId` gibi alanlar eklenir; bu alanlar tüm log çıktısına yansır.

**Örnek:** `/api/orders/123` isteği geldiğinde "Order request received" gibi bir `INFO` logu üretilir.

---

## 2. Logback İşlemesi (`logback-spring.xml`)

Her log olayı **Logback** tarafından yakalanır ve yapılandırmaya göre işlenir:

- **Encoder:** `LoggingEventCompositeJsonEncoder` ile her log tek bir **JSON** dokümana dönüştürülür.
- **Alanlar:** `@timestamp`, `loggerName`, `threadName`, `logLevel`, `message`, `arguments`, `stackTrace`, `mdc`, `context` vb.

Aynı log olayı **üç farklı appender**'a gönderilir (paralel, kopya kopya):

| Appender       | Hedef                      | Açıklama |
|----------------|----------------------------|----------|
| **JSON_CONSOLE** | Konsol (stdout)            | JSON formatında loglar terminalde görünür. |
| **LOGSTASH**     | TCP `localhost:5000`       | JSON loglar Logstash'e gönderilir; ELK zincirine girer. |
| **FILE**         | `logs/elk-application.log` | JSON loglar dosyaya yazılır; günlük rotate, 7 gün saklama. |

**Root logger** varsayılan `INFO` seviyesindedir; `com.egin.demo` paketi için `DEBUG` açıktır.

---

## 3. Logstash — Giriş (Input)

- **Logstash** konteyneri `5000` portunu dinler.
- Spring Boot, `LogstashTcpSocketAppender` ile bu porta **JSON** satırlar gönderir.
- **Input:** `tcp { port => 5000, codec => json }` → gelen veri JSON olarak parse edilir, Logstash event'ine dönüşür.

---

## 4. Logstash — Filtre (Filter)

- **Filter** bloğunda ek alan eklenir:
  - `mutate { add_field => { "service_name" => "elk-spring-boot-demo" } }`
- Her event'e `service_name` alanı eklenir; log yapısı aynı kalır, sadece zenginleşir.

---

## 5. Logstash — Çıkış (Output) → Elasticsearch

- **Output** kısmında:
  - **elasticsearch:** Event'ler `http://elasticsearch:9200` adresine yazılır.
    - **Index adı:** `spring-elk-demo-%{+YYYY.MM.dd}` (örn. `spring-elk-demo-2025.03.15`)
  - **stdout (rubydebug):** Aynı event'ler Logstash konsoluna da basılır (isteğe bağlı debug).

---

## 6. Elasticsearch

- Logstash her log event'ini ilgili günün index'ine **bir doküman** olarak yazar.
- Dokümanlar `@timestamp`, `message`, `logLevel`, `loggerName`, `mdc`, `service_name` vb. alanlarla saklanır.
- Full-text ve alan bazlı arama yapılabilir.

---

## 7. Kibana

- **Kibana** Elasticsearch'e bağlıdır (`ELASTICSEARCH_HOSTS=http://elasticsearch:9200`).
- Kullanıcı Kibana arayüzünde:
  - **Index pattern** (örn. `spring-elk-demo-*`) oluşturur veya seçer,
  - **Discover** ekranında logları görüntüler, filtreler ve analiz eder.

---

## Akış Özeti (Şematik)

```
┌─────────────────────────────────────────────────────────────────┐
│  Spring Boot Uygulaması (LogDemoController vb.)                  │
│  Logger → log.info(), log.warn(), log.debug(), log.error()      │
└────────────────────────────┬────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│  Logback (logback-spring.xml)                                    │
│  JSON Encoder → @timestamp, message, logLevel, mdc, ...         │
└────────────────────────────┬────────────────────────────────────┘
                              │
              ┌───────────────┼───────────────┐
              ▼               ▼               ▼
     ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐
     │  Konsol     │  │  TCP :5000  │  │  logs/elk-          │
     │  (stdout)   │  │  (LOGSTASH) │  │  application.log    │
     └─────────────┘  └──────┬──────┘  └─────────────────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │  Logstash       │
                    │  input  → filter → output
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │  Elasticsearch  │
                    │  Index: spring-elk-demo-YYYY.MM.dd
                    └────────┬────────┘
                             │
                             ▼
                    ┌─────────────────┐
                    │  Kibana         │
                    │  Görüntüleme / arama / analiz
                    └─────────────────┘
```

---

## Kullanılan Dosya ve Portlar

| Bileşen        | Dosya / Adres                    | Rol |
|----------------|-----------------------------------|-----|
| Log yapılandırma | `src/main/resources/logback-spring.xml` | Log formatı ve hedefleri |
| Logstash pipeline | `logstash/pipeline/logstash.conf`       | Input, filter, output |
| Altyapı        | `docker-compose.yml`              | Elasticsearch, Logstash, Kibana |
| Elasticsearch  | `http://localhost:9200`           | Log depolama |
| Kibana         | `http://localhost:5601`           | Log görüntüleme |
| Logstash TCP   | `localhost:5000`                  | Uygulama → Logstash bağlantısı |

Bu akış sayesinde uygulama logları hem yerel dosyada hem de ELK yığınında merkezi olarak toplanır ve Kibana üzerinden sorgulanabilir.
