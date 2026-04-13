# Vysílačka - Minecraft Bukkit Plugin

Lehký a efektivní plugin pro Minecraft servery (Bukkit/Spigot/Paper) přidávající systém radiokomunikace a specifických chatovacích kanálů. Ideální pro Roleplay servery, záchranné složky, frakce nebo admin team.

## 🚀 Hlavní funkce

- **Systém Zapnout/Vypnout:** Hráči si mohou vysílačku aktivovat a deaktivovat podle potřeby.
- **Automatické spuštění:** Hráčům s oprávněním se vysílačka automaticky zapne ihned po připojení na server.
- **Vlastní komunikační kanály:** Podpora pro různé příkazy definované v configu (dynamické načítání prefixů a oprávnění).
- **Speciální kanály:**
  - `/vpr` - Globální oznámení pro všechny hráče, kteří mají administrátorská/pozorovací práva (`vysilacka.all`).
  - *Skrytá metoda pro Mafia chat (připraveno v kódu).*
- **Historie komunikace (Logging):**
  - Veškeré odeslané zprávy přes vysílačku se ukládají do lokálního souboru `history.yml`.
  - Obsahuje automatické promazávání starých záznamů na základě času (např. smazat zprávy starší než 10 minut), čímž se šetří místo na disku a zachovává přehlednost.

## 📜 Příkazy a Permissions

| Příkaz | Popis | Permission |
| :--- | :--- | :--- |
| `/vyon` | Zapne příjem zpráv z vysílačky. | - |
| `/vyoff` | Vypne příjem zpráv z vysílačky. | - |
| `/vpr <text>` | Rozešle systémové oznámení. | `vysilacka.vpr` a příjemci `vysilacka.all` |
| *Vlastní z configu* | (Např. `/vp` pro Policii) Odešle zprávu do daného kanálu. | Dle `config.yml` |

**Další oprávnění:**
- `vysilacka.zapnout` - Hráči s touto permisí se vysílačka automaticky zapne při vstupu do hry.

## ⚙️ Konfigurace (`config.yml`)

Plugin umožňuje dynamické přidávání dalších kanálů přímo z konfigurace. 

```yaml
# Ukázková konfigurace (příklad struktury z kódu)
history:
  retention_minutes: 10 # Po kolika minutách se zprávy smažou ze souboru history.yml

commands:
  vpr:
    prefix: "[Oznámení]"
  vp: # Vlastní příkaz např. pro policii
    prefix: "&9[Policie]&f"
    permission: "vysilacka.vp"
  vm:
    prefix: "[Mafie]"
