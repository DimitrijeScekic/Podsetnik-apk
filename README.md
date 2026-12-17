# Podsetnik – Android aplikacija sa widgetom preko celog ekrana

## Šta aplikacija radi

**Widget (na početnom ekranu)**
- Lista zadataka preko celog ekrana. Veličinu podesiš tako što držiš prst na widgetu i povučeš ivice do kraja ekrana.
- **Dupli dodir** na neki zadatak ili na naslov otvara **mod za uređivanje**.
- Mikrofon u gornjem desnom uglu odmah pokreće glasovni unos.
- Važni zadaci imaju crvenu traku i zastavicu, obavljeni su precrtani, a zadaci sa alarmom prikazuju vreme alarma.

**Mod za uređivanje** (izgleda kao widget, prozirno preko pozadinske slike)
U prvom redu su ikonice:

| Ikonica | Funkcija |
|---|---|
| ＋ | novi zadatak (tekst + oznaka „Važno“) |
| 🎤 | glasovni unos |
| ⏰ | alarm za izabrani zadatak: jednokratni, svaki dan ili svake godine (ili ukloni alarm) |
| 🗑 | briše izabrani zadatak; ako ništa nije izabrano: „Obriši obavljene“ ili „Obriši sve“ |
| ☰ / ⚑ | sortiranje: po redosledu unosa ↔ po važnosti |
| 👁 | prikaži ili sakrij obavljene zadatke |
| ⚙ | izgled: veličina teksta, providnost widgeta, boja, naizmenične nijanse redova i razlika nijansi |
| ✓ | zatvori mod za uređivanje |

Pokreti na redovima:
- **dodir** = izaberi red (za alarm/brisanje), **ponovni dodir** = izmeni tekst
- **držanje prsta 2 sekunde** = red se precrta (obavljeno); ponovo 2 s = vraća se. Dok držiš prst, red se puni zelenom trakom.
- **prevlačenje udesno** = brisanje (dugme „Vrati“ ti omogućava da poništiš brisanje)
- **zastavica** desno u redu = uključi ili isključi oznaku važnosti

**Ikonica „Glasovni unos“** (crvena, sa mikrofonom)
Aplikacija instalira i drugu ikonicu. Prevuci je iz liste aplikacija na ekran po želji. Kad je dodirneš, odmah počinje snimanje, govor se pretvara u tekst (srpski, automatski u latinici) i dodaje se kao novi red u widgetu.
Ako rečenicu počneš rečju **„važno“** ili **„hitno“**, zadatak automatski dobija crvenu zastavicu.

**Alarmi** zvone kao obaveštenje sa zvukom alarma i dugmetom „Obavljeno“. Ostaju zakazani i posle restarta telefona.

## Kako da dobiješ APK

### Varijanta A – preko GitHub-a, bez instaliranja bilo čega
1. Napravi besplatan nalog na github.com i novi repozitorijum (npr. `podsetnik`).
2. Ubaci sve fajlove iz ovog foldera: na stranici repozitorijuma izaberi „Add file → Upload files“ i prevuci sve fajlove i foldere, uključujući `.github` i `gradle`.
3. Otvori karticu **Actions** i sačekaj da se izgradnja „Izgradi APK“ završi zelenom kvačicom (oko 3–5 minuta).
4. Klikni na tu izgradnju, pa dole pod **Artifacts** preuzmi `Podsetnik-APK`. U zip fajlu je `app-debug.apk`.

### Varijanta B – Android Studio
1. Instaliraj Android Studio, pa izaberi **Open** i otvori ovaj folder.
2. Sačekaj da se projekat učita (Gradle sync).
3. **Build → Build App Bundle(s) / APK(s) → Build APK(s)**. Ili poveži telefon kablom i pritisni ▶ Run.

## Instalacija na telefon
1. Prebaci `app-debug.apk` na telefon i otvori ga.
2. Dozvoli „Instaliranje nepoznatih aplikacija“ kada telefon to zatraži.
3. Drži prst na praznom delu početnog ekrana → **Vidžeti** → **Podsetnik** → prevuci ga na ekran i raširi preko celog ekrana.
4. Pri prvom alarmu dozvoli obaveštenja.

Za glasovni unos telefon mora da ima Google aplikaciju (na većini Android telefona je već instalirana). Za srpski jezik je obično potrebna internet veza.

Potreban je Android 8.0 ili noviji.
