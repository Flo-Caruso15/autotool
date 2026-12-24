# AutoTool (Fabric, Minecraft 1.21.11)

## 1. Mod bauen (kostenlos ueber GitHub)
1. Auf github.com ein neues Repository anlegen.
2. ZIP entpacken und den INHALT des Ordners "autotool" hochladen.
3. Pruefen, ob .github/workflows/build.yml im Repository ist (versteckte Ordner fehlen oft).
   Falls nicht: "Add file" > "Create new file", als Namen .github/workflows/build.yml
   eingeben und den Inhalt der Datei hineinkopieren.
4. Reiter "Actions" > "Mod bauen" > nach dem gruenen Haken unten "AutoTool-Mod" herunterladen.

## 2. Installieren
Fabric Loader (0.18.1 oder neuer) fuer 1.21.11 installieren. In den mods-Ordner legen:
die autotool-1.0.0.jar und die Fabric API fuer 1.21.11.

## 3. Einrichten
GUI oeffnen: Taste O (in der Steuerung aenderbar) oder /autotool
1. Commands in On Break, On Inventory Full und On Repair eintragen (mehrere mit ; trennen).
2. Tool in die Haupthand nehmen, GUI oeffnen, "Item in der Hand hinzufuegen" klicken.
3. "Break bei %" und "Freie Slots" (0 = Inventar komplett voll) einstellen.
Leere Felder tun nichts. Solange das GUI offen ist, werden keine Commands gesendet.

## Gut zu wissen
- Geprueft werden Haupthand und Nebenhand (dort repariert Mending).
- "On Repair" kommt nur, nachdem vorher "On Break" erreicht wurde (in derselben Spielsitzung).
- Ein zweites Tool mit gleicher Art und gleichem Namen gilt als dasselbe Tool.
- Nur die normale Minecraft-Haltbarkeit wird erkannt.
