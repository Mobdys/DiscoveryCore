# DiscoveryCore

**Aynı sunucu. Aynı dünya. Farklı modlar.** DiscoveryCore, Minecraft Java Edition **26.3** için bir Fabric uyumluluk prototipidir. Sunucu gerçek blok ve eşya kayıtlarını korur. Oyuncunun bilgisayarında bir içerik modu eksikse, adaptörü bulunan içeriğin görseli gösterilebilir. Özel işlevi kullanma kararını sunucu verir.

[İngilizce README](README.md) · [Uyumluluk tablosu](COMPATIBILITY.md) · [Gerçek istemcilerle test sonuçları](docs/RESULTS.md) · [Mimari](ARCHITECTURE.md)

## Kurulum

Sunucuda ve istemcilerde Java **25**, Fabric Loader **0.20.1** ve Fabric API **0.169.0+26.3** kullanın. Aşağıdaki ek JAR dosyalarını ilgili kurulumun `mods` klasörüne koyun.

| Kurulum | Gerekli ek modlar |
| --- | --- |
| Test rölesini barındıran sunucu | DiscoveryCore, Discovery Fixture, Polymer 0.18.8+26.3 |
| Röleyi görecek oyuncu | DiscoveryCore |
| Röleyi çalıştıracak oyuncu | DiscoveryCore, Discovery Fixture, Polymer 0.18.8+26.3 |

Sunucu yöneticisi `/setblock ~ ~ ~2 discovery_fixture:pulse_relay` ile röleyi yerleştirebilir ve `/give @a discovery_fixture:relay_token` ile örnek eşyayı dağıtabilir. Oyuncular röleye boş elle sağ tıklar. Uyumlu istemci röleyi çalıştırdığında diğer oyuncu da durum değişikliğini görebilir. Eksik modu ve bağımlılıklarını sonradan yükleyen oyuncu, oyunu yeniden başlatıp bağlandığında sunucu yeni bir profil oluşturur. [Adım adım örnek](docs/ADAPTERS.md) · [Polymer sürümü](https://modrinth.com/mod/polymer/version/frFCXC9H)

## Derleme ve test

Windows'ta JDK 25 ile proje klasöründe şu komutları çalıştırın.

```powershell
.\gradlew.bat build
python -m unittest discover -s tools -p "test_*.py"
python scripts/smoke.py
```

Linux ve macOS için derleme komutu `./gradlew build` şeklindedir. JAR dosyaları `core/build/libs` ve `fixture/build/libs` altında oluşur. Oyun içi deney için Minecraft 26.3'ü çalıştırabilen bir grafik ortamı gerekir. İsteğe bağlı doku paketini de sınamak için `python scripts/smoke.py --test-pack` komutunu kullanın. Bu deneyde bir oyuncu paketi kabul etti, diğeri reddetti ve ikisi de aynı rölenin durumunu gördü. [Test kılavuzu](docs/TESTING.md)

Bu sürümün kapsamı örnek blok, eşya ve özel paketle sınırlıdır. Create, Twilight Forest, Ad Astra, Botania, AE2, Origins ve The Aether desteği için gerçek sürüm ve adaptör testleri gerekir. 100 mod ve 100 oyuncu uzun vadeli ölçüm hedefleridir. Özgün kaynak kodları ve görseller Apache-2.0 lisanslıdır. [Yol haritası](ROADMAP.md) · [Lisans](LICENSE)
