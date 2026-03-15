# Logstash Nedir?

**Logstash**, Elastic Stack (ELK) içinde veri toplama, dönüştürme ve hedefe iletme işlerini yapan açık kaynak bir **veri işleme pipeline**'ıdır. Loglar, metrikler ve diğer event'leri farklı kaynaklardan alıp filtreleyerek Elasticsearch veya başka hedeflere gönderir.

---

## Temel Kavramlar

- **Pipeline:** Verinin baştan sona işlendiği süreç; Input → Filter → Output.
- **Event:** Pipeline'dan geçen tek bir veri birimi (örneğin bir log satırı). Event'ler JSON benzeri yapıda alanlar içerir.
- **Input:** Verinin nereden geldiği (dosya, TCP, Kafka, Beats vb.).
- **Filter:** Veriyi dönüştürme, zenginleştirme, temizleme (parse, mutate, grok vb.).
- **Output:** İşlenen verinin nereye yazılacağı (Elasticsearch, dosya, Kafka vb.).

---

## Pipeline Yapısı

Logstash konfigürasyonu üç ana bloktan oluşur:

```
input { ... }   → Veri girişi
filter { ... }  → İsteğe bağlı dönüşüm ve filtreleme
output { ... }  → Veri çıkışı
```

Her event önce bir **input** ile alınır, sonra sırayla **filter**'lardan geçer, en son **output** ile bir veya birden fazla hedefe gönderilir.

---

## Bu Projede Logstash

Projede kullanılan pipeline dosyası: **`logstash/pipeline/logstash.conf`**

### Input

```ruby
input {
  tcp {
    port => 5000
    codec => json
  }
}
```

- **tcp:** 5000 portunu dinler; Spring Boot uygulaması `LogstashTcpSocketAppender` ile bu porta JSON log gönderir.
- **codec => json:** Gelen ham veri JSON olarak parse edilir; alanlar event içinde kullanılabilir hale gelir.

Yani loglar **uygulama → TCP 5000 → Logstash** akışıyla gelir.

### Filter

```ruby
filter {
  mutate {
    add_field => { "service_name" => "elk-spring-boot-demo" }
  }
}
```

- **mutate:** Event üzerinde alan ekleme, silme, yeniden adlandırma vb. yapar.
- **add_field:** Her event'e `service_name => "elk-spring-boot-demo"` alanı eklenir; Kibana'da hangi uygulamadan geldiği kolayca filtrelenebilir.

İleride grok ile log mesajını parse etmek, tarih alanlarını normalize etmek veya hassas veriyi maskelemek için aynı `filter` bloğuna ek plugin'ler eklenebilir.

### Output

```ruby
output {
  elasticsearch {
    hosts => [ "http://elasticsearch:9200" ]
    index => "spring-elk-demo-%{+YYYY.MM.dd}"
  }

  stdout {
    codec => rubydebug
  }
}
```

- **elasticsearch:** Event'ler Elasticsearch'e yazılır.
  - **hosts:** Docker ağındaki `elasticsearch` servisi, port 9200.
  - **index:** Günlük index adı; örn. `spring-elk-demo-2025.03.15`. Tarih event'teki `@timestamp` ile formatlanır.
- **stdout (rubydebug):** Aynı event'ler Logstash konsoluna da basılır; debug ve test için kullanışlıdır.

---

## Docker ile Çalıştırma

`docker-compose.yml` içinde Logstash servisi şöyle tanımlı:

- **Image:** `docker.elastic.co/logstash/logstash:8.13.0`
- **Volume:** `./logstash/pipeline` → konteyner içinde `/usr/share/logstash/pipeline` ile eşlenir; bu yüzden `logstash.conf` değişiklikleri host'tan yapılır.
- **Port:** `5000:5000` — uygulama `localhost:5000` üzerinden Logstash'e bağlanır.
- **Bağımlılık:** Elasticsearch ayağa kalktıktan sonra Logstash başlar.

Komut: `docker compose up -d` ile tüm stack (Elasticsearch, Kibana, Logstash) ayağa kalkar.

---

## Sık Kullanılan Filter Plugin'leri

| Plugin   | Amaç |
|----------|------|
| **grok** | Serbest metin loglarını alanlara böler (regex tabanlı). |
| **mutate** | Alan ekleme, silme, tip dönüşümü, rename. |
| **date** | Tarih alanını parse edip `@timestamp` yapmak. |
| **json** | Mesaj içindeki JSON'u event alanlarına açar. |
| **drop** | Koşula uyan event'leri pipeline'dan çıkarır. |

Bu projede loglar zaten JSON geldiği için sadece `mutate` ile ek alan eklenmektedir; ileride metin tabanlı loglar eklerseniz `grok` veya `json` filter'ları eklenebilir.

---

## Özet

- Logstash, ELK'da **veri toplama ve dönüştürme** katmanıdır.
- Bu projede: **TCP 5000** ile JSON log alır, **service_name** ekler, **Elasticsearch**'e günlük index'e yazar; isteğe bağlı **stdout** ile konsola da basar.
- Konfigürasyon `logstash/pipeline/logstash.conf` dosyasında; değişiklik sonrası Logstash konteynerini yeniden başlatmak gerekir.
