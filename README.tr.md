# DiscoveryCore

**Aynı sunucu. Aynı dünya. Farklı modlar.** DiscoveryCore, Minecraft Java Edition **26.4** (tarihsel `v0.1.0-alpha.2` sürümü **26.3** içindir) için bir Fabric uyumluluk prototipidir. Sunucu gerçek blok ve eşya kayıtlarını korur. Oyuncunun bilgisayarında bir içerik modu eksikse, adaptörü bulunan içeriğin görseli gösterilebilir. Özel işlevi kullanma kararını sunucu verir.

[İngilizce README](README.md) · [Uyumluluk tablosu](COMPATIBILITY.md) · [Gerçek istemcilerle test sonuçları](docs/RESULTS.md) · [Mimari](ARCHITECTURE.md) · [Yol haritası](ROADMAP.md)

## 0.2.0-alpha.1 kurulumu (Minecraft 26.4 ön-sürümü)

> **Ön-sürüm bağımlılık notu:** Minecraft `26.4`, Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4` ve Loom `1.19.7` kararlı sürümlerdir. `2026-12-09` itibarıyla Polymer'ın en güncel sürümü **`0.19.0+26.4-rc-1`** (RC) olduğundan `0.2.0-alpha.1`, kararlı Polymer `+26.4` çıkıp doğrulanana kadar kararlı 26.4 yayını olarak ilan edilmez. Yayımlanmış 26.3 sürümü için `v0.1.0-alpha.2` etiketine bakın.

**Sunucuya** Java 25, Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Polymer `0.19.0+26.4-rc-1` (veya çıkacak kararlı `+26.4`) ve DiscoveryCore `0.2.0-alpha.1` kurun. Sunucudaki senkronize kayıtların tamamı adaptörlü olduğunda oyuncular modsuz resmî Minecraft Java Edition 26.4 istemcisiyle doğrudan bağlanabilir.

- Örnek röle için sunucuya `discovery-fixture-0.2.0-alpha.1.jar` ekleyin.
- Gerçek 26.4 üçüncü taraf modları için ayrı adaptör JAR'larını (`discovery-adapter-plush-teddy`, `discovery-adapter-nether-ores`) ilgili hedef modlarla birlikte sunucuya ekleyin.
- Adaptörlü üçüncü taraf modları kullanmak isteyen uyumlu oyuncular kendi istemcilerine Fabric Loader, Fabric API, hedef mod ve ilgili adaptör JAR'ını (gömülü `discovery_wire` içerir) kurabilir; bu adaptörler için istemcide DiscoveryCore veya Polymer gerekmez.
- 26.4 denemelerini mevcut 26.3 sunucusunu yerinde yükseltmeden ayrı bir klasör, port ve yeni/yedeklenmiş dünyada yapın.

Yöneticiler `/discoverycore audit` ile vanilla giriş hazırlığını ve eksik senkronize kayıtları, `/discoverycore catalog` ile mod sınıflandırmasını görebilir.

## Derleme ve doğrulama

```powershell
.\gradlew.bat build :smoke:prepareSmoke
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py --prepared --test-pack
```

Linux ve macOS'ta `./gradlew` kullanılır. JAR çıktıları `core/build/libs`, `fixture/build/libs`, `adapters/plush-teddy/build/libs` ve `adapters/nether-ores/build/libs` altında oluşur. Oyun içi test için Minecraft 26.4 çalıştırabilen grafik ortamı gerekir. [Test kılavuzu](docs/TESTING.md)

## Desteklenen kapsam

- **Çekirdek (`core` + `wire`):** Nonce korumalı play el sıkışması, isteğe bağlı Fabric Mod Protocol duyurusu, sınırlı LRU profil önbelleği (`ProfileCache`), Fabric Registry Sync'i kapatmadan çalışan `RegistryAudit` (`CONFIGURATION` teşhisi + `/discoverycore audit`), kütüphaneleri içerik modundan ayıran `ModCatalog` ve ortak adaptör API'si (`DiscoveryCoreApi`).
- **Örnek adaptör (`fixture`):** Kaynak paketsiz 8 parçalı vanilla `BlockDisplay` rölesi, eşya projeksiyonu, özel kanal ve `[104, 0]` doku paketi derleyicisi.
- **Harici gerçek 26.4 mod adaptörleri (`adapters/*`):** Ayrı 26.4 sunucusunda `plush_teddy` (`1.0.0-26.4-Fabric`) ve `nether_ores_reborn` (`1.2.1-26.4-Fabric`) için adaptörsüz red kontrolü, vanilla giriş ve 3B/blok görseli, uyumlu istemci yerleşimi, vanilla güvenli reddi ve dünya/oyuncu kayıt dosyalarında orijinal kimliklerin korunması doğrulandı.

Özgün kod ve görseller Apache-2.0 lisanslıdır. [Lisans](LICENSE) · [Üçüncü taraf bildirimleri](THIRD_PARTY_NOTICES.md)
