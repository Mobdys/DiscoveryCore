# DiscoveryCore

**Aynı sunucu. Aynı dünya. Farklı modlar.** DiscoveryCore, Minecraft Java Edition **26.3** için bir Fabric uyumluluk prototipidir. Sunucu gerçek blok ve eşya kayıtlarını korur. Oyuncunun bilgisayarında bir içerik modu eksikse, adaptörü bulunan içeriğin görseli gösterilebilir. Özel işlevi kullanma kararını sunucu verir.

[İngilizce README](README.md) · [Uyumluluk tablosu](COMPATIBILITY.md) · [Gerçek istemcilerle test sonuçları](docs/RESULTS.md) · [Mimari](ARCHITECTURE.md)

## 0.1.0-alpha.2 kurulumu

**Sunucuya** Java 25, Fabric Loader 0.20.1, Fabric API 0.169.0+26.3, Polymer 0.18.8+26.3 ve DiscoveryCore alpha.2 kurun. Normal oyuncular Minecraft Java Edition 26.3 ile doğrudan bağlanabilir. LAN dünyası açıyorsanız sunucu dosyalarını dünyayı açan kişinin profiline kurun.

Örnek röleyi kullanmak için sunucuya ayrıca Discovery Fixture alpha.2 ekleyin. Oyuncular bakır sargıları ve iki altın kontağı kaynak paketi indirmeden görür. Röleyi çalıştırmak isteyen oyuncu kendi profiline Fabric, Fabric API, Polymer ve Discovery Fixture kurar. Çalıştırma için istemciye DiscoveryCore kurulması gerekmez. Token varsayılan olarak prizmarin kristali görünümündedir.

Önceki sürümden geçerken dünyayı yedekleyin ve sunucuyu kapatıp eski JAR dosyalarını yenileriyle değiştirin. Röleyi yerleştirmek için `/setblock ~ ~ ~2 discovery_fixture:pulse_relay` kullanabilirsiniz. [Polymer sürümü](https://modrinth.com/mod/polymer/version/frFCXC9H)

## Derleme ve test

Windows'ta JDK 25 ile proje klasöründe şu komutları çalıştırın.

```powershell
.\gradlew.bat build
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py
```

Linux ve macOS için derleme komutu `./gradlew build` şeklindedir. JAR dosyaları `core/build/libs` ve `fixture/build/libs` altında oluşur. Oyun içi deney için Minecraft 26.3'ü çalıştırabilen bir grafik ortamı gerekir. İsteğe bağlı doku paketini de sınamak için `python scripts/smoke.py --test-pack` komutunu kullanın. Bu deneyde bir oyuncu paketi kabul etti, diğeri reddetti ve ikisi de aynı rölenin durumunu gördü. [Test kılavuzu](docs/TESTING.md)

Bu sürümün kapsamı örnek blok, eşya ve özel paketle sınırlıdır. Create, Twilight Forest, Ad Astra, Botania, AE2, Origins ve The Aether desteği için gerçek sürüm ve adaptör testleri gerekir. 100 mod ve 100 oyuncu uzun vadeli ölçüm hedefleridir. Özgün kaynak kodları ve görseller Apache-2.0 lisanslıdır. [Yol haritası](ROADMAP.md) · [Lisans](LICENSE)
