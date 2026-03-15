# Kibana Nedir?

**Kibana**, Elastic Stack (ELK) içinde Elasticsearch'teki verileri görüntülemek, aramak ve analiz etmek için kullanılan web tabanlı bir **görselleştirme ve keşif** aracıdır. Loglar, metrikler ve diğer indeksler için dashboard'lar, grafikler ve sorgu arayüzü sunar.

---

## Temel Kavramlar

- **Index:** Elasticsearch'te verilerin tutulduğu mantıksal birim; log projede `spring-elk-demo-YYYY.MM.dd` formatında.
- **Index pattern:** Birden fazla index'i tek isimle sorgulamak için kullanılan kalıp (örn. `spring-elk-demo-*`).
- **Discover:** Log ve event'leri zaman bazlı listeleyip arama ve filtre yapılan ekran.
- **Dashboard:** Grafik, tablo ve metin bileşenlerinin bir araya geldiği özelleştirilebilir sayfa.

---

## Bu Projede Kibana

### Docker ile Çalışma

`docker-compose.yml` içinde Kibana servisi:

- **Image:** `docker.elastic.co/kibana/kibana:8.13.0`
- **Bağlantı:** `ELASTICSEARCH_HOSTS=http://elasticsearch:9200` — Elasticsearch ile aynı Docker ağında konuşur.
- **Port:** `5601:5601` — tarayıcıdan **http://localhost:5601** ile erişilir.

Elasticsearch ayağa kalktıktan sonra Kibana başlar; ilk açılışta birkaç saniye sürebilir.

---

## İlk Adımlar

### 1. Index pattern oluşturma

- Sol menüden **Stack Management** (veya **Management**) → **Index Patterns** (veya **Data Views**).
- **Create index pattern** / **Create data view**:
  - **Name:** Örn. `Spring ELK Logs`
  - **Index pattern:** `spring-elk-demo-*` (tarihli tüm log index'lerini kapsar)
  - **Timestamp field:** `@timestamp` seçilir.
- Kaydedince bu pattern ile Discover ve dashboard'larda log index'leri kullanılabilir.

### 2. Logları görüntüleme (Discover)

- Sol menüden **Discover** seçilir.
- Üstten ilgili **index pattern** (data view) seçilir: `spring-elk-demo-*`.
- Zaman aralığı (sağ üst) ayarlanır; örn. "Last 15 minutes" veya "Last 7 days".
- Ortada log event'leri liste halinde gelir; her satırda `@timestamp`, `message`, `logLevel`, `loggerName`, `service_name`, `mdc` vb. alanlar görünür.
- Bir alana tıklayıp "+" / "Add filter" ile filtre eklenebilir; arama kutusuna serbest metin veya KQL (Kibana Query Language) yazılabilir.

### 3. Arama ve filtreleme

- **Kullanım örnekleri:**
  - `logLevel: ERROR` — sadece hata logları.
  - `message: "Order not found"` — mesajında bu ifade geçenler.
  - `service_name: "elk-spring-boot-demo"` — bu servisten gelen loglar.
  - `mdc.traceId: "..."` — belirli bir trace'e ait loglar.

Böylece logların nereden geldiği, hangi seviyede olduğu ve ne zaman üretildiği Kibana üzerinden takip edilir.

---

## Kibana'nın Diğer Özellikleri

| Özellik | Açıklama |
|---------|----------|
| **Discover** | Log/event listesi, arama, filtre, zaman aralığı. |
| **Visualize / Lens** | Grafik, pasta, histogram oluşturma; metrikler ve aggregations. |
| **Dashboard** | Birden fazla görseli tek sayfada toplama. |
| **Dev Tools** | Elasticsearch REST API ile sorgu yazma (GET/POST). |
| **Stack Management** | Index, index pattern, kullanıcı ve ayar yönetimi. |

Log analizi için önce **Discover** ve **index pattern** yeterlidir; ileride özet grafikler için **Visualize** ve **Dashboard** kullanılabilir.

---

## Projede Görülebilecek Alanlar

Logstash'e gelen JSON loglar Elasticsearch'e olduğu gibi (artı `service_name`) yazıldığı için Kibana'da örneğin şu alanlar görünür:

- **@timestamp** — log zamanı
- **message** — log mesajı
- **logLevel** — INFO, WARN, ERROR, DEBUG
- **loggerName** — örn. `com.egin.demo.LogDemoController`
- **threadName** — thread adı
- **service_name** — `elk-spring-boot-demo` (Logstash filter'dan)
- **mdc** — traceId, orderId vb. (varsa)

Bu alanlara göre filtre ve aggregation ile hata oranı, en çok log üreten logger gibi basit istatistikler de çıkarılabilir.

---

## Özet

- Kibana, Elasticsearch'teki verileri (bu projede **logları**) görüntülemek ve analiz etmek için kullanılır.
- Bu projede **http://localhost:5601** adresinden açılır; index pattern olarak `spring-elk-demo-*` tanımlanıp **Discover** ile loglar incelenir.
- Zaman aralığı, serbest metin arama ve alan bazlı filtrelerle log akışı rahatça takip edilir.
