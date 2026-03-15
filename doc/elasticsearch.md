# Elasticsearch ve Spring Boot: Performansın Sınırlarını Zorlayan 5 Kritik Strateji

## Giriş: Neden Standart Veritabanları Arama Konusunda İyi Değil?

Bir e-ticaret platformunda veya milyonlarca satırlık bir veri setinde "ürün açıklaması" gibi serbest metin alanlarında arama yapmaya çalıştığınızda, geleneksel ilişkisel veritabanlarının (RDBMS) nasıl nefessiz kaldığına şahit olmuşsunuzdur. Standart veritabanları; rakamlar, tarihler veya belirli kategoriler üzerinde indeksleme yaparken mükemmel çalışsalar da, yapılandırılmamış (unstructured) devasa metin yığınları söz konusu olduğunda performans darboğazları kaçınılmaz hale gelir.

Günümüzün yüksek ölçekli dünyasında hız artık bir lüks değil, kullanıcıyı sistemde tutmak için en temel zorunluluktur. Bir yazılım mimarı olarak, bu noktada Elasticsearch'ü sadece bir "arama kutusu" aracı olarak değil, modern mikroservis mimarilerinin performans motoru ve paradigmayı değiştiren bir çözüm olarak konumlandırmalıyız. Peki, bu hızı sağlayan temel yapı taşlarını ve Spring Boot ekosistemindeki derin entegrasyonu nasıl yönetmeliyiz?

## Lucene'den Mutfaktaki Yemek Tariflerine: Elasticsearch’ün Doğuşu

Elasticsearch, aslında sıfırdan icat edilmiş bir algoritma değil; yıllardır hayatımızda olan ve full-text search konusunda bir endüstri standardı haline gelen Apache Lucene projesinin üzerine inşa edilmiş, son derece yetenekli bir JSON arayüzüdür. Lucene, kendi başına kullanımı oldukça zor, karmaşık Java SDK'ları ile yönetilen bir kütüphaneydi.

> "Lucene ile çalışmak, sanki sürekli bir doktora tezinde çalışıyormuş gibi hissettiren, oldukça kompleks bir süreçti."

Bu karmaşıklık, Shay Banon'un bir arkadaşının eşi için hazırladığı yemek tariflerini kolayca aranabilir hale getirme isteğiyle kırıldı. Banon, Lucene'in o "doktora tezi" ağırlığındaki yapısına modern, geliştirici dostu bir JSON arayüzü ekleyerek bugün devleşen Elasticsearch’ün temellerini attı. 2011-2012 yıllarında başlayan bu serüven, Lucene mirasını alıp onu yatayda ölçeklenebilen bir dev haline getirdi.

## Elasticsearch Nasıl Çalışır? Inverted Index ve Arama Mantığı

Elasticsearch'ün full-text aramada bu kadar hızlı olmasının ardında **inverted index** (ters indeks) adı verilen veri yapısı yatar. Geleneksel veritabanlarındaki indekslerden farklı çalışır; bu farkı anlamak, sistemin neden milyonlarca dokümanda bile milisaniyeler içinde sonuç döndürebildiğini açıklar.

### Geleneksel İndeks vs Inverted Index

İlişkisel veritabanlarında **forward index** (ileri indeks) kullanılır: Her satır (kayıt) bir anahtar veya ID ile eşleşir ve "bu kayıtta hangi değerler var?" sorusuna cevap verir. Örneğin "içinde 'elma' geçen tüm ürünleri bul" demek için tabloyu satır satır taramanız gerekir; LIKE ile arama yapılsa bile tam tarama (full scan) veya sınırlı bir indeks kullanımı söz konusudur. Metin içinde kelime bazlı arama için bu yapı ölçeklendikçe yavaşlar.

**Inverted index** ise tam tersi bir soruya cevap verir: **"Bu kelime (term) hangi dokümanlarda geçiyor?"** Her benzersiz kelime (term) bir anahtar gibi davranır; karşısında o kelimenin geçtiği doküman ID'leri ve genelde pozisyon bilgisi tutulur. Arama yaparken kelimeye göre doğrudan bu listeye gidilir; tüm dokümanları tek tek okumaya gerek kalmaz.

### Basit Bir Örnekle Inverted Index

Üç kısa dokümanınız olduğunu düşünün:

| Doc ID | İçerik |
|--------|--------|
| 1 | Elasticsearch hızlı arama yapar |
| 2 | Arama sonuçları anında gelir |
| 3 | Elasticsearch ve Kibana birlikte kullanılır |

Analiz (küçük harfe çevirme, kelime bölme) sonrası oluşan **inverted index** kabaca şöyle görünür:

| Term (kelime)   | Doc ID'ler (ve genelde pozisyon/frekans) |
|-----------------|------------------------------------------|
| elasticsearch   | 1, 3                                      |
| hızlı           | 1                                         |
| arama           | 1, 2                                      |
| yapar           | 1                                         |
| sonuçları       | 2                                         |
| anında          | 2                                         |
| gelir           | 2                                         |
| kibana          | 3                                         |
| birlikte        | 3                                         |
| kullanılır      | 3                                         |

"elasticsearch arama" aradığınızda motor sadece **elasticsearch** ve **arama** satırlarına bakar; 1 ve 2 numaralı dokümanların listelerinin kesişimini (veya birleşimini, sorguya göre) alır. Tüm metni taramak gerekmez; bu da hızın ve ölçeklenebilirliğin temelidir.

### İndeksleme (Indexing) Süreci

Bir doküman Elasticsearch'e yazıldığında şu adımlar özetle işler:

1. **Doküman alınır** — JSON doküman API veya Logstash vb. ile gelir.
2. **Analiz (analysis)** — İlgili alanlar için tanımlı analyzer çalışır: metin token'lara bölünür, küçük harfe çevrilir, isteğe bağlı olarak kök bulma (stemming), stop word çıkarma vb. uygulanır.
3. **Token'lar üretilir** — Örneğin "Elasticsearch hızlı arama" → `elasticsearch`, `hızlı`, `arama`.
4. **Inverted index güncellenir** — Her token için ilgili doküman ID'si (ve gerekiyorsa pozisyon, frekans) indekse eklenir.
5. **Doküman depolanır** — Orijinal JSON, get-by-id ve hit içeriği göstermek için ayrıca saklanır.

Yani indeksleme aşamasında "metin → token'lar → ters indeks" dönüşümü yapılır; arama tarafı da aynı analiz kurallarını kullanarak tutarlı sonuç üretir.

### Arama (Search) Süreci

Kullanıcı bir arama terimi gönderdiğinde:

1. **Sorgu analizi** — Arama cümlesi de (varsayılan olarak) aynı analyzer ile token'lara bölünür; böylece "Arama" ile indeksteki "arama" eşleşir.
2. **Term lookup** — Her sorgu token'ı için inverted index'te ilgili satır bulunur; hangi doküman ID'lerinde geçtiği listelenir.
3. **Birleştirme ve skorlama** — Boolean mantığına (AND/OR) ve sorgu türüne göre doküman listeleri birleştirilir; relevance score (TF-IDF, BM25 vb.) hesaplanır.
4. **Sıralama ve döndürme** — Skora göre sıralanmış doküman ID'leri alınır, orijinal dokümanlar (veya seçilen alanlar) çekilip istemciye döndürülür.

Bu sayede milyonlarca doküman olsa bile, arama "tüm metinleri tara" değil "sadece ilgili term satırlarını oku" mantığıyla yapıldığı için çok hızlıdır.

### Özet: Neden Bu Kadar Hızlı?

- **Forward index:** "Bu kayıtta ne var?" → Arama için kayıt kayıt gezmek gerekir.
- **Inverted index:** "Bu kelime hangi kayıtlarda var?" → Arama, kelime bazlı doğrudan listeye erişimle yapılır.
- **Analiz:** Hem indekslemede hem aramada aynı kurallar uygulanır; kelime çeşitleri (çoğul, farklı yazım) tek bir term'e indirgenebilir.
- **Skorlama:** Sonuçlar sadece "içeriyor mu?" değil, "ne kadar alakalı?" sorusuna göre sıralanır.

Elasticsearch, Lucene'in bu inverted index ve analiz altyapısını dağıtık shard'lar üzerinde kullanır; bir sonraki bölümde verinin bu indekslerin nasıl parçalara (shard) bölünüp dağıtıldığını inceleyeceğiz.

## "Justin Bieber Problemi" ve Sharding Sanatı

Veri setiniz tek bir sunucunun sınırlarını aştığında karşınıza iki seçenek çıkar: Ya daha pahalı bir sunucu alırsınız (Vertical Scaling) ya da veriyi parçalara ayırıp birden fazla makineye dağıtırsınız (Horizontal Partitioning). Elasticsearch, doğası gereği yatayda ölçeklenmek üzere tasarlanmıştır.

Bu dağıtım sürecinde Sharding (parçalama) kavramı hayati bir rol oynar. Elasticsearch, veriyi hangi düğüme (node) yazacağını belirlerken bir Hash Function kullanır ve bunu düğüm sayısına göre Modulo (%) işlemine tabi tutar. Ancak burada bir mimarın dikkat etmesi gereken en büyük risk Hot Shard (sıcak şard) problemidir.

Instagram'ın ilk yıllarında karşılaşılan "Justin Bieber Problemi" buna en iyi örnektir: Standart bir kullanıcının yarattığı yük ile milyonlarca takipçisi olan bir ünlünün verisine olan talep aynı değildir. Eğer veriyi dengeli dağıtamazsanız, o ünlünün verisinin bulunduğu sunucu aşırı yükten çökerken diğerleri boşta kalabilir. Bu nedenle sistemde Writes (yazma) operasyonları Primary Shard'lara yönlendirilirken, Reads (okuma) operasyonları yüksek erişilebilirlik için Replicas (kopyalar) üzerinden yürütülmelidir. Performansın altın kuralı olarak, her bir şard boyutunun 20-40 GB aralığında tutulması sistem sağlığı ve hızlı recovery için kritiktir.

### Shard Kavramı Nedir?

Elasticsearch'te **shard**, verinin yatayda ölçeklenmesi için kullanılan temel birimdir. Büyük veri setlerini birden fazla düğüm (node) arasında dağıtmak üzere veriyi parçalara ayırır. Her shard, Lucene indeksinin bir parçasıdır ve bağımsız olarak yönetilir. Shard'lar iki türde olur:
- **Primary Shard**: Ana shard, veri yazma işlemleri burada yapılır.
- **Replica Shard**: Yedek shard, okuma işlemlerini hızlandırır ve yüksek erişilebilirlik sağlar.

### Bir Veri Sadece Bir Shard'ın İçinde Mi Tutuluyor?

Evet, bir doküman (veri) genellikle tek bir **primary shard**'ın içinde tutulur. Ancak, her primary shard'ın birden fazla **replica**'sı olabilir. Bu sayede veri kaybı önlenir ve okuma performansı artar. Veri, hash fonksiyonu ile hangi primary shard'a gideceğine karar verilir.

### Veri Yazma ve Okuma Süreci Nasıl İlerliyor?

- **Yazma (Write) Süreci**:
  1. İstek, koordinatör düğümüne gelir.
  2. Veri, hash fonksiyonu ile ilgili primary shard'a yönlendirilir.
  3. Primary shard'a yazılır ve replica'lara kopyalanır (eğer replica varsa).
  4. Yazma onayı (acknowledge) alınır; bu, veri güvenliği için önemlidir.

- **Okuma (Read) Süreci**:
  1. İstek, koordinatör düğümüne gelir.
  2. Veri, primary veya replica shard'lardan (çoğu durumda replica'lardan, yük dengelemesi için) okunur.
  3. Sonuçlar birleştirilir ve kullanıcıya döndürülür.

Bu süreç, "Justin Bieber Problemi" gibi dengesiz yüklenmeleri önlemek için shard boyutunun 20-40 GB arasında tutulmasını gerektirir. Daha fazla detay için Elasticsearch dokümantasyonuna bakabilirsiniz.

### Bir Sistemde Birden Fazla Shard Olabilir mi?

Evet, bir Elasticsearch indeksinde birden fazla shard olabilir. Bu, verinin yatayda ölçeklenmesi için gereklidir ve indeks oluşturulurken shard sayısı belirlenir (varsayılan olarak 1 primary shard, ancak daha fazla eklenebilir).

### Veri Okurken Doğru Shard'a Nasıl Gidiyoruz?

Veri okurken doğru shard'a ulaşmak için:
- Dokümanın ID'si (veya routing anahtarı) bir hash fonksiyonu ile işlenir.
- Bu hash değeri, toplam shard sayısına göre modulo (%) işlemiyle hangi shard'a gideceğini belirler.
- Okuma isteği koordinatör düğümüne gelir ve ilgili primary veya replica shard'dan veri çekilir (çoğu durumda replica'lardan, yük dengelemesi için). Bu süreç otomatik ve şeffaftır.

## CQRS: Yazma ve Okuma Operasyonlarını Neden Ayırmalısınız?

Yüksek trafikli sistemlerde, karmaşık aramaları ve yoğun veri yazma işlemlerini aynı veritabanı üzerinden yapmak mimari bir intihardır. Command Query Responsibility Segregation (CQRS) deseni, yazma (Command) ve okuma (Query) sorumluluklarını birbirinden ayırarak bu sorunu çözer.

Bu yapıda veriler, ana kaynak (Golden Source) olarak PostgreSQL gibi ACID uyumlu bir veritabanına yazılır; ancak tüm full-text search ve kompleks filtreleme operasyonları Elasticsearch üzerinden yürütülür. Bu Independent Scaling (bağımsız ölçekleme) yaklaşımının verimliliği aşağıdaki tabloda açıkça görülmektedir:

| Özellik              | PostgreSQL    | Elasticsearch | Performans Artışı     |
|----------------------|---------------|---------------|-----------------------|
| Full-Text Search     | 150ms         | 15ms          | 10 Kat Daha Hızlı     |
| Kompleks Filtreleme  | Düşük / Orta  | Çok Yüksek    | 12 Kat Daha Hızlı     |

Bu mimaride Eventually Consistent (nihai tutarlılık) ilkesi geçerlidir. Yazma sırasında performans odaklı "Fire and Forget" yerine, veri güvenliği için "Replica Acknowledge" (yazma onayı) mekanizmalarını tercih edebilirsiniz. Verinin ana kaynaktan Elasticsearch'e yansıması için geçen milisaniyeler, sistemin genel performans kazanımı yanında kabul edilebilir bir maliyettir.

Örneğin write işlemlerini PostgreSQL'e yönlendirirken, read işlemlerini Elasticsearch'e yönlendirmek, özellikle büyük veri setlerinde arama performansını dramatik şekilde artırır. Bu ayrım, sisteminizin ölçeklenebilirliğini ve kullanıcı deneyimini önemli ölçüde iyileştirir.
bu durumda postgresql'e veri yazarken, aynı zamanda veriyi Elasticsearch üzerinde de sync yapmamız lazım.

## Elasticsearch Query Types:
| Query Type     | Purpose                  | Example Use Case            |
|----------------|--------------------------|-----------------------------|
| Match Query    | Full-text search         | Product name search         |
| Term Query     | Exact match              | Filter by category          |
| Range Query    | Numeric/date range       | Price filter                |
| Bool Query     | Combine multiple queries | Complex search with filters |
| Fuzzy Query    | Approximate match        | Search with typos           |
| Wildcard Query | Pattern matching         | Search with wildcards       |

## Text Analysis ve Relevance

### Text Analysis Nedir?

Elasticsearch'te **Text Analysis**, metin verilerinin arama için nasıl işlendiğini tanımlar. Metin, indeksleme sırasında analiz edilir ve arama sırasında aynı analiz uygulanır. Bu, tutarlı sonuçlar sağlar.

- **Tokenizer**: Metni kelimelere böler (örneğin, "saatler" → "saat").
- **Analyzer**: Tokenizer + filtreler (örneğin, küçük harfe çevirme, stop words çıkarma).
- **Örnek**: Türkçe için "standard" analyzer yerine özel analyzer kullanılır.

### Relevance (Alaka Skoru) Nasıl Çalışır?

Elasticsearch, arama sonuçlarını **relevance score** ile sıralar. Bu skor, TF-IDF (Term Frequency-Inverse Document Frequency) gibi algoritmalarla hesaplanır:
- **TF(Term Frequency)**: Kelimenin dokümanda sıklığı.
- **IDF(Inverse Document Frequency)**: Kelimenin tüm indekslerde nadirliği.
- **Boosting**: Alanlara ağırlık ekleme (örneğin, başlık daha önemli).

Örnek: "elma" aramasında, başlıkta geçen dokümanlar daha yüksek skor alır. Skoru özelleştirmek için custom scoring kullanabilirsiniz.




## Her Şeye Rağmen: Elasticsearch Ne Zaman Kullanılmamalı?

Bir mimar olarak Elasticsearch'ün her derde deva olmadığını bilmek zorundasınız. Sisteminizi şu kısıtlar doğrultusunda tasarlamalısınız:

* **ACID Transaction Gereksinimi**: Para transferi gibi mutlak kesinlik gerektiren finansal operasyonlar için Elasticsearch asla birincil kaynak olmamalıdır.
* **Karmaşık JOIN İşlemleri**: İlişkisel yapılar yerine verinin mümkün olduğunca Denormalizasyon (düzleştirilmiş) prensibiyle tutulması gerekir.
* **Relevance Score (Alaka Skoru)**: Elasticsearch kesin matematiksel sonuçlar yerine "en yakın" sonuçları bir skorla sunar. Örneğin, 0.2 gibi düşük bir alaka skoruyla sonuçları genişletebilir veya yüksek skorlarla daraltabilirsiniz.
* **Cluster Health (Küme Sağlığı)**: Sistemin durumunu her an Green/Yellow/Red sağlık kontrolleriyle izlemelisiniz. Ayrıca, X-Pack gibi ücretli eklentilerin sağladığı ek güvenlik ve izleme özelliklerini maliyet-performans ekseninde değerlendirmelisiniz.

## Spring Boot ile Hızlı Başlangıç: Data-Elasticsearch Projesi

Spring Boot ekosistemi, spring-boot-starter-data-elasticsearch kütüphanesi ile Elasticsearch entegrasyonunu muazzam bir Abstraksiyon Katmanı arkasına gizler. ElasticsearchRepository arayüzü sayesinde, JPA/Hibernate benzeri bir deneyimle metod isimleri üzerinden (Named Queries) sorgular yazabilir veya ElasticsearchOperations ile düşük seviyeli kompleks sorgular atabilirsiniz.

Özellikle Türkçe gibi eklemeli dillerde arama kalitesini artırmak için Analyzer ve Tokenizer kullanımı hayati önem taşır. Doğru analiz yapıları kurgulandığında, sistem "saatler" kelimesini "saat" köküne indirgeyebilir veya "kapı" örneğinde olduğu gibi doğru token'lara bölerek kullanıcının ne demek istediğini tam olarak anlayabilir.

## Sonuç: Geleceğe Bakış ve Kritik Soru

Elasticsearch sadece bir arama motoru değil; Kibana ile birleştiğinde gerçek zamanlı verileri görselleştiren, anomali tespiti yapan ve iş zekası sunan devasa bir analiz platformudur. Doğru Failover Mekizması ve CQRS gibi mimari desenlerle birleştiğinde, uygulamanızın performans sınırlarını yeniden tanımlar.

Sisteminizde verileriniz büyüdükçe veritabanınız sizi yavaşlatıyor mu, yoksa siz de yükü Elasticsearch ile dağıtmaya hazır mısınız?
