package sk.upjs.edo.settings;

import javafx.scene.Scene;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public final class SettingsPresentation {

    private static final Map<String, Map<String, String>> TEXT = Map.of(
            "sk", translations(
                    "home.title", "Domov", "home.welcome", "Vitajte, %s", "home.settings", "Nastavenia",
                    "home.notLoggedIn", "Používateľ nie je prihlásený.",
                    "home.settingsOpenFailed", "Nepodarilo sa otvoriť nastavenia",
                    "home.backFailed", "Nepodarilo sa vrátiť na domovskú obrazovku.",
                    "home.availability", "Dostupnosť",
                    "home.noSlots", "Žiadne dostupné sloty. Importujte .ics súbor.",
                    "home.slotsHeader", "Vaše dostupné sloty:",
                    "home.slotsLoadFailed", "Nepodarilo sa načítať sloty.",
                    "home.removeSlot", "Odstrániť slot",
                    "home.selectSlotToRemove", "Vyberte slot na odstránenie.",
                    "home.removeSlotFailed", "Nepodarilo sa odstrániť slot.",
                    "settings.title", "Nastavenia", "settings.language", "Jazyk aplikácie:",
                    "settings.theme", "Vzhľad a téma:", "settings.accent", "Farba zvýraznenia:",
                    "settings.accentHint", "Vyberte farbu zvýraznenia", "settings.notifications", "Notifikácie:",
                    "settings.notificationsEnabled", "Povoliť systémové notifikácie", "settings.back", "Späť",
                    "settings.save", "Uložiť", "settings.saved", "Nastavenia boli uložené.",
                    "settings.saveFailed", "Nastavenia sa nepodarilo uložiť. Skúste to znova.",
                    "settings.noUser", "Nastavenia nemožno použiť bez prihláseného používateľa.",
                    "settings.loadFailed", "Nastavenia sa nepodarilo načítať.",
                    "settings.defaultsFailed", "Predvolené nastavenia sa nepodarilo vytvoriť.",
                    "theme.light", "Svetlá", "theme.dark", "Tmavá", "theme.system", "Systémová",
                    "availability.title", "Dostupnosť",
                    "availability.hint", "Importujte .ics kalendár (obsadené termíny). Voľné sloty sa dopočítajú v zvolenom okne a môžete ich upraviť.",
                    "availability.import", "Importovať .ics",
                    "availability.add", "Pridať slot",
                    "availability.remove", "Odstrániť",
                    "availability.confirm", "Potvrdiť",
                    "availability.cancel", "Zrušiť",
                    "availability.start", "Začiatok",
                    "availability.end", "Koniec",
                    "availability.priority", "Závažnosť (1-5)",
                    "availability.windowRequired", "Vyberte začiatok a koniec okna.",
                    "availability.noFreeSlots", "V zvolenom okne sa nenašli voľné sloty.",
                    "availability.parsed", "Načítaných %d obsadených udalostí, vygenerovaných %d voľných slotov.",
                    "availability.parseFailed", "Nepodarilo sa načítať .ics",
                    "availability.noSlots", "Pridajte aspoň jeden slot.",
                    "availability.invalidSlot", "Každý slot musí mať platný začiatok a koniec.",
                    "availability.saveFailed", "Nepodarilo sa uložiť sloty",
                    "availability.edit", "Upraviť", "availability.editTitle", "Upraviť slot",
                    "availability.addTitle", "Pridať vlastný slot",
                    "availability.startDate", "Dátum začiatku", "availability.startTime", "Čas začiatku",
                    "availability.endDate", "Dátum konca", "availability.endTime", "Čas konca",
                    "availability.noSlotsDay", "Bez voľných slotov",
                    "availability.customOutsideRange", "Vlastný slot musí byť v zvolenom rozsahu dátumov.",
                    "availability.invalidSlotTime", "Zadajte platné časy vo formáte HH:mm.",
                    "availability.title", "Dostupnost",
                    "availability.hint", "Importujte .ics kalendář (obsazené termíny). Volné sloty se spočítají ve zvoleném okně a můžete je upravit.",
                    "availability.import", "Importovat .ics",
                    "availability.add", "Přidat slot",
                    "availability.remove", "Odebrat",
                    "availability.confirm", "Potvrdit",
                    "availability.cancel", "Zrušit",
                    "availability.start", "Začátek",
                    "availability.end", "Konec",
                    "availability.priority", "Závažnost (1-5)",
                    "availability.windowRequired", "Vyberte začátek a konec okna.",
                    "availability.noFreeSlots", "Ve zvoleném okně nebyly nalezeny volné sloty.",
                    "availability.parsed", "Načteno %d obsazených událostí, vygenerováno %d volných slotů.",
                    "availability.parseFailed", "Nepodařilo se načíst .ics",
                    "availability.noSlots", "Přidejte alespoň jeden slot.",
                    "availability.invalidSlot", "Každý slot musí mít platný začátek a konec.",
                    "availability.saveFailed", "Nepodařilo se uložit sloty",
                    "accent.blue", "Modrá", "accent.green", "Zelená", "accent.red", "Červená",
                    "accent.purple", "Fialová"),
            "en", translations(
                    "home.title", "Home", "home.welcome", "Welcome, %s", "home.settings", "Settings",
                    "home.notLoggedIn", "No user is signed in.",
                    "home.settingsOpenFailed", "Could not open settings",
                    "home.backFailed", "Could not return to the home screen.",
                    "home.availability", "Availability",
                    "home.noSlots", "No availability slots. Import an .ics file.",
                    "home.slotsHeader", "Your available slots:",
                    "home.slotsLoadFailed", "Could not load slots.",
                    "home.removeSlot", "Remove slot",
                    "home.selectSlotToRemove", "Select a slot to remove.",
                    "home.removeSlotFailed", "Could not remove the slot.",
                    "settings.title", "Settings", "settings.language", "Application language:",
                    "settings.theme", "Appearance and theme:", "settings.accent", "Accent color:",
                    "settings.accentHint", "Choose an accent color", "settings.notifications", "Notifications:",
                    "settings.notificationsEnabled", "Enable system notifications", "settings.back", "Back",
                    "settings.save", "Save", "settings.saved", "Settings saved.",
                    "settings.saveFailed", "Could not save settings. Please try again.",
                    "settings.noUser", "Settings cannot be used without a signed-in user.",
                    "settings.loadFailed", "Could not load settings.",
                    "settings.defaultsFailed", "Could not create default settings.",
                    "theme.light", "Light", "theme.dark", "Dark", "theme.system", "System",
                    "availability.title", "Availability",
                    "availability.hint", "Import an .ics calendar (busy events). Free slots are computed for the selected window and you can edit them.",
                    "availability.import", "Import .ics",
                    "availability.add", "Add slot",
                    "availability.remove", "Remove",
                    "availability.confirm", "Confirm",
                    "availability.cancel", "Cancel",
                    "availability.start", "Start",
                    "availability.end", "End",
                    "availability.priority", "Severity (1-5)",
                    "availability.windowRequired", "Select a window start and end.",
                    "availability.noFreeSlots", "No free slots found in the selected window.",
                    "availability.parsed", "Loaded %d busy events, generated %d free slots.",
                    "availability.parseFailed", "Could not read the .ics file",
                    "availability.noSlots", "Add at least one slot.",
                    "availability.invalidSlot", "Each slot must have a valid start and end.",
                    "availability.saveFailed", "Could not save slots",
                    "availability.edit", "Edit", "availability.editTitle", "Edit slot",
                    "availability.addTitle", "Add a custom slot",
                    "availability.startDate", "Start date", "availability.startTime", "Start time",
                    "availability.endDate", "End date", "availability.endTime", "End time",
                    "availability.noSlotsDay", "No free slots",
                    "availability.customOutsideRange", "The custom slot must be within the selected date range.",
                    "availability.invalidSlotTime", "Enter valid times in HH:mm format.",
                    "accent.blue", "Blue", "accent.green", "Green", "accent.red", "Red",
                    "accent.purple", "Purple"),
            "de", translations(
                    "home.title", "Startseite", "home.welcome", "Willkommen, %s", "home.settings", "Einstellungen",
                    "home.notLoggedIn", "Es ist kein Benutzer angemeldet.",
                    "home.settingsOpenFailed", "Einstellungen konnten nicht geöffnet werden",
                    "home.backFailed", "Die Startseite konnte nicht geöffnet werden.",
                    "home.availability", "Verfügbarkeit",
                    "home.noSlots", "Keine verfügbaren Slots. Importieren Sie eine .ics-Datei.",
                    "home.slotsHeader", "Ihre verfügbaren Slots:",
                    "home.slotsLoadFailed", "Slots konnten nicht geladen werden.",
                    "home.removeSlot", "Slot entfernen",
                    "home.selectSlotToRemove", "Wählen Sie einen Slot zum Entfernen aus.",
                    "home.removeSlotFailed", "Slot konnte nicht entfernt werden.",
                    "settings.title", "Einstellungen", "settings.language", "Anwendungssprache:",
                    "settings.theme", "Darstellung und Thema:", "settings.accent", "Akzentfarbe:",
                    "settings.accentHint", "Akzentfarbe auswählen", "settings.notifications", "Benachrichtigungen:",
                    "settings.notificationsEnabled", "Systembenachrichtigungen aktivieren", "settings.back", "Zurück",
                    "settings.save", "Speichern", "settings.saved", "Einstellungen gespeichert.",
                    "settings.saveFailed", "Einstellungen konnten nicht gespeichert werden. Bitte erneut versuchen.",
                    "settings.noUser", "Ohne angemeldeten Benutzer können Einstellungen nicht verwendet werden.",
                    "settings.loadFailed", "Einstellungen konnten nicht geladen werden.",
                    "settings.defaultsFailed", "Standardeinstellungen konnten nicht erstellt werden.",
                    "theme.light", "Hell", "theme.dark", "Dunkel", "theme.system", "System",
                    "availability.title", "Verfügbarkeit",
                    "availability.hint", "Importieren Sie einen .ics-Kalender (belegte Termine). Freie Slots werden im gewählten Fenster berechnet und können bearbeitet werden.",
                    "availability.import", ".ics importieren",
                    "availability.add", "Slot hinzufügen",
                    "availability.remove", "Entfernen",
                    "availability.confirm", "Bestätigen",
                    "availability.cancel", "Abbrechen",
                    "availability.start", "Beginn",
                    "availability.end", "Ende",
                    "availability.priority", "Priorität (1-5)",
                    "availability.windowRequired", "Wählen Sie Start und Ende des Fensters.",
                    "availability.noFreeSlots", "Im gewählten Fenster wurden keine freien Slots gefunden.",
                    "availability.parsed", "%d belegte Termine geladen, %d freie Slots erzeugt.",
                    "availability.parseFailed", ".ics-Datei konnte nicht gelesen werden",
                    "availability.noSlots", "Fügen Sie mindestens einen Slot hinzu.",
                    "availability.invalidSlot", "Jeder Slot muss einen gültigen Beginn und ein gültiges Ende haben.",
                    "availability.saveFailed", "Slots konnten nicht gespeichert werden",
                    "availability.edit", "Bearbeiten", "availability.editTitle", "Slot bearbeiten",
                    "availability.addTitle", "Benutzerdefinierten Slot hinzufügen",
                    "availability.startDate", "Startdatum", "availability.startTime", "Startzeit",
                    "availability.endDate", "Enddatum", "availability.endTime", "Endzeit",
                    "availability.noSlotsDay", "Keine freien Slots",
                    "availability.customOutsideRange", "Der benutzerdefinierte Slot muss im ausgewählten Zeitraum liegen.",
                    "availability.invalidSlotTime", "Geben Sie gültige Zeiten im Format HH:mm ein.",
                    "accent.blue", "Blau", "accent.green", "Grün", "accent.red", "Rot",
                    "accent.purple", "Lila"),
            "cs", translations(
                    "home.title", "Domů", "home.welcome", "Vítejte, %s", "home.settings", "Nastavení",
                    "home.notLoggedIn", "Není přihlášen žádný uživatel.",
                    "home.settingsOpenFailed", "Nastavení se nepodařilo otevřít",
                    "home.backFailed", "Nepodařilo se vrátit na domovskou obrazovku.",
                    "home.availability", "Dostupnost",
                    "home.noSlots", "Žádné dostupné sloty. Importujte soubor .ics.",
                    "home.slotsHeader", "Vaše dostupné sloty:",
                    "home.slotsLoadFailed", "Sloty se nepodařilo načíst.",
                    "home.removeSlot", "Odebrat slot",
                    "home.selectSlotToRemove", "Vyberte slot k odebrání.",
                    "home.removeSlotFailed", "Slot se nepodařilo odebrat.",
                    "settings.title", "Nastavení", "settings.language", "Jazyk aplikace:",
                    "settings.theme", "Vzhled a motiv:", "settings.accent", "Barva zvýraznění:",
                    "settings.accentHint", "Vyberte barvu zvýraznění", "settings.notifications", "Oznámení:",
                    "settings.notificationsEnabled", "Povolit systémová oznámení", "settings.back", "Zpět",
                    "settings.save", "Uložit", "settings.saved", "Nastavení bylo uloženo.",
                    "settings.saveFailed", "Nastavení se nepodařilo uložit. Zkuste to znovu.",
                    "settings.noUser", "Nastavení nelze použít bez přihlášeného uživatele.",
                    "settings.loadFailed", "Nastavení se nepodařilo načíst.",
                    "settings.defaultsFailed", "Nepodařilo se vytvořit výchozí nastavení.",
                    "theme.light", "Světlý", "theme.dark", "Tmavý", "theme.system", "Systémový",
                    "availability.edit", "Upravit", "availability.editTitle", "Upravit slot",
                    "availability.addTitle", "Přidat vlastní slot",
                    "availability.startDate", "Datum začátku", "availability.startTime", "Čas začátku",
                    "availability.endDate", "Datum konce", "availability.endTime", "Čas konce",
                    "availability.noSlotsDay", "Žádné volné sloty",
                    "availability.customOutsideRange", "Vlastní slot musí být v zvoleném rozsahu dat.",
                    "availability.invalidSlotTime", "Zadejte platné časy ve formátu HH:mm.",
                    "accent.blue", "Modrá", "accent.green", "Zelená", "accent.red", "Červená",
                    "accent.purple", "Fialová")
    );

    private SettingsPresentation() {
    }

    public static String text(String languageCode, String key) {
        Map<String, String> language = languageCode == null
                ? TEXT.get("sk")
                : TEXT.getOrDefault(languageCode, TEXT.get("sk"));
        return language.getOrDefault(key, TEXT.get("sk").getOrDefault(key, key));
    }

    public static String languageName(String languageCode) {
        return switch (languageCode == null ? "" : languageCode) {
            case "en" -> "English";
            case "de" -> "Deutsch";
            case "cs" -> "Čeština";
            default -> "Slovenčina";
        };
    }

    public static String languageCode(String languageName) {
        return switch (languageName == null ? "" : languageName) {
            case "English" -> "en";
            case "Deutsch" -> "de";
            case "Čeština" -> "cs";
            default -> "sk";
        };
    }

    public static String themeLabel(String themeCode, String languageCode) {
        return text(languageCode, "theme." + normalizeTheme(themeCode));
    }

    public static String themeCode(String themeLabel, String languageCode) {
        for (String code : new String[]{"light", "dark", "system"}) {
            if (themeLabel(code, languageCode).equals(themeLabel)) {
                return code;
            }
        }
        return "light";
    }

    public static String accentLabel(String accentCode, String languageCode) {
        return text(languageCode, "accent." + normalizeAccent(accentCode));
    }

    public static String accentCode(String accentLabel, String languageCode) {
        for (String code : new String[]{"blue", "green", "red", "purple"}) {
            if (accentLabel(code, languageCode).equals(accentLabel)) {
                return code;
            }
        }
        return "blue";
    }

    public static String themeStyleClass(String themeCode) {
        return "theme-" + resolveAppliedThemeCode(themeCode);
    }

    public static String resolveAppliedThemeCode(String themeCode) {
        return switch (normalizeTheme(themeCode)) {
            case "dark" -> "dark";
            case "system" -> detectSystemDark() ? "dark" : "light";
            default -> "light";
        };
    }

    static boolean detectSystemDark() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return detectWindowsDark();
        }
        if (os.contains("linux")) {
            return detectLinuxDark();
        }
        return false;
    }

    private static boolean detectWindowsDark() {
        String output = runCommand("reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                "/v", "AppsUseLightTheme");
        if (output == null) {
            return false;
        }
        String lower = output.toLowerCase(Locale.ROOT);
        if (lower.contains("appsuselighttheme")) {
            return lower.trim().matches("(?s).*0x0+\\s*$");
        }
        return false;
    }

    private static boolean detectLinuxDark() {
        String scheme = runCommand("gsettings", "get",
                "org.gnome.desktop.interface", "color-scheme");
        if (scheme != null) {
            String lower = scheme.toLowerCase(Locale.ROOT);
            if (lower.contains("prefer-dark")) {
                return true;
            }
            if (lower.contains("prefer-light")) {
                return false;
            }
            // "default"/"no-preference" - fall back to GTK theme name.
        }

        String gtkTheme = runCommand("gsettings", "get",
                "org.gnome.desktop.interface", "gtk-theme");
        if (gtkTheme != null && gtkTheme.toLowerCase(Locale.ROOT).contains("dark")) {
            return true;
        }

        String env = System.getenv("GTK_THEME");
        return env != null && env.toLowerCase(Locale.ROOT).contains("dark");
    }

    private static String runCommand(String... command) {
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();
            boolean finished = process.waitFor(2, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0) {
                return null;
            }
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            return false ? "" : null;
        }
    }

    public static String accentStyleClass(String accentCode) {
        return "accent-" + normalizeAccent(accentCode);
    }

    public static void apply(Scene scene, Settings settings) {
        if (scene == null || settings == null) {
            return;
        }

        var styleClasses = scene.getRoot().getStyleClass();
        styleClasses.removeIf(styleClass -> styleClass.startsWith("theme-") || styleClass.startsWith("accent-"));
        styleClasses.add(themeStyleClass(settings.theme_mode_id()));
        styleClasses.add(accentStyleClass(settings.accent_color_id()));

        var stylesheet = SettingsPresentation.class.getResource("/sk/upjs/edo/app.css");
        if (stylesheet != null && !scene.getStylesheets().contains(stylesheet.toExternalForm())) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
    }

    private static String normalizeTheme(String themeCode) {
        return switch (themeCode == null ? "" : themeCode) {
            case "dark" -> "dark";
            case "system" -> "system";
            default -> "light";
        };
    }

    private static String normalizeAccent(String accentCode) {
        return switch (accentCode == null ? "" : accentCode) {
            case "green", "red", "purple" -> accentCode;
            default -> "blue";
        };
    }

    private static Map<String, String> translations(String... values) {
        Map<String, String> translations = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            translations.put(values[i], values[i + 1]);
        }
        return Map.copyOf(translations);
    }
}