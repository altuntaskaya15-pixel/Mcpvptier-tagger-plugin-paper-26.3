# McpvpTiers (Paper plugin)

mcpvp.com tier'larini PlaceholderAPI placeholder'lari olarak sunar. Her oyuncu menuden hangi kitin tier'inin gosterilecegini secer.

## Derleme
GitHub'a yukle -> Actions -> Build -> Run workflow -> Artifacts'tan jar'i indir.
Ya da bilgisayarda: `gradle build` (JDK 21+). Jar: `build/libs/`.
`gradle.properties` icindeki `paperVersion` degerini sunucunun Paper surumune gore degistir.

## Kurulum
`plugins/` klasorune PlaceholderAPI ile birlikte at.

## Komutlar
- `/mcpvptier` : kit secme menusu
- `/mcpvptier set <kit|highest>`
- `/mcpvptier check <oyuncu>` : (admin) siteden okunan kitleri gosterir, parser'i test etmek icin
- `/mcpvptier reload` : (admin)

## Placeholder'lar
| Placeholder | Ornek |
|---|---|
| `%mcpvp_tag%` | renkli `⚔ HT3` (secilen kit) |
| `%mcpvp_tag_plain%` | renksiz `⚔ HT3` |
| `%mcpvp_tier%` | `HT3` |
| `%mcpvp_tier_colored%` | renkli `HT3` |
| `%mcpvp_icon%` | `⚔` |
| `%mcpvp_kit%` | `Sword` |
| `%mcpvp_highest%` / `%mcpvp_highest_tag%` | en yuksek tier |
| `%mcpvp_sword%`, `%mcpvp_pot%`, ... | belirli kitin tier'i |
| `%mcpvp_sword_tag%` | belirli kitin simge + tier'i |

Tier'lar buyuk harfle: ST6 LT6 MT6 HT6 LT5 MT5 HT5 LT4 MT4 HT4 LT3 MT3 HT3 LT2 MT2 HT2 LT1 MT1 HT1.
Tier yoksa placeholder bos doner (`config.yml > placeholders.unranked`).

## Isim etiketi (kafa ustu / F5 / tab)
Oyuncunun adinin onunde secili kitin tier'i gosterilir: `[esya ikonu] HT3 OyuncuAdi`.
- `config.yml > nametag` bolumunden acilip kapatilir.
- `icon-mode: sprite` esya dokusunu (kilic, kristal vb.) kullanir, Minecraft **1.21.9+ istemci ve sunucu** ister. Eski surumler icin `text` yap.
- Ikon bos/bozuk gorunurse `atlas` degerini `minecraft:blocks` yapip dene ya da `icon-mode: text` kullan.
- Teknik olarak scoreboard team prefix'i kullanir. Zaten baska bir team'de olan oyuncuya dokunmaz; TAB gibi eklentiler isim etiketini yonetiyorsa `enabled: false` yap.

## Notlar
- Tier verisi mcpvp.com profil sayfasindan (`api.url`) okunur; site yapisi degisirse `TierParser.java` guncellenmeli.
- Ilk kurulumdan sonra `debug: true` yapip `/mcpvptier check <oyuncu>` ile verinin dogru okundugunu dene.
- Simgeler Minecraft'in varsayilan fontundaki yazi karakterleridir; `config.yml > kits > icon` ile degistirilebilir.
- Tab listesi / isim etiketi icin placeholder'i TAB, LuckPerms prefix, nametag eklentin vb. icinde kullan.
