package sk.upjs.edo.settings;

import javafx.scene.Scene;

import java.util.HashMap;
import java.util.Map;

public final class SettingsPresentation {

    private static final Map<String, Map<String, String>> TEXT = Map.of(
            "sk", translations(
                    "home.title", "Domov", "home.welcome", "Vitajte, %s", "home.settings", "Nastavenia",
                    "home.notLoggedIn", "Používateľ nie je prihlásený.",
                    "home.settingsOpenFailed", "Nepodarilo sa otvoriť nastavenia",
                    "home.backFailed", "Nepodarilo sa vrátiť na domovskú obrazovku.",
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
                    "accent.blue", "Modrá", "accent.green", "Zelená", "accent.red", "Červená",
                    "accent.purple", "Fialová"),
            "en", translations(
                    "home.title", "Home", "home.welcome", "Welcome, %s", "home.settings", "Settings",
                    "home.notLoggedIn", "No user is signed in.",
                    "home.settingsOpenFailed", "Could not open settings",
                    "home.backFailed", "Could not return to the home screen.",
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
                    "accent.blue", "Blue", "accent.green", "Green", "accent.red", "Red",
                    "accent.purple", "Purple"),
            "de", translations(
                    "home.title", "Startseite", "home.welcome", "Willkommen, %s", "home.settings", "Einstellungen",
                    "home.notLoggedIn", "Es ist kein Benutzer angemeldet.",
                    "home.settingsOpenFailed", "Einstellungen konnten nicht geöffnet werden",
                    "home.backFailed", "Die Startseite konnte nicht geöffnet werden.",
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
                    "accent.blue", "Blau", "accent.green", "Grün", "accent.red", "Rot",
                    "accent.purple", "Lila"),
            "cs", translations(
                    "home.title", "Domů", "home.welcome", "Vítejte, %s", "home.settings", "Nastavení",
                    "home.notLoggedIn", "Není přihlášen žádný uživatel.",
                    "home.settingsOpenFailed", "Nastavení se nepodařilo otevřít",
                    "home.backFailed", "Nepodařilo se vrátit na domovskou obrazovku.",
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
        return switch (normalizeTheme(themeCode)) {
            case "dark" -> "theme-dark";
            case "system" -> "theme-system";
            default -> "theme-light";
        };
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