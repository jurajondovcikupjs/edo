package sk.upjs.edo.settings;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsPresentationTest {

    @Test
    void translatesLabelsAndThemeOptions() {
        assertEquals("Settings", SettingsPresentation.text("en", "settings.title"));
        assertEquals("Dunkel", SettingsPresentation.themeLabel("dark", "de"));
    }

    @Test
    void mapsLocalizedOptionsBackToStoredCodes() {
        assertEquals("dark", SettingsPresentation.themeCode("Tmavá", "sk"));
        assertEquals("green", SettingsPresentation.accentCode("Green", "en"));
    }

    @Test
    void fallsBackToSupportedPresentationValues() {
        assertEquals("theme-light", SettingsPresentation.themeStyleClass("unknown"));
        assertEquals("accent-blue", SettingsPresentation.accentStyleClass("unknown"));
        assertEquals("Domov", SettingsPresentation.text("unknown", "home.title"));
    }

    @Test
    void resolvesSystemThemeToConcreteAppearance() {
        assertEquals("dark", SettingsPresentation.resolveAppliedThemeCode("dark"));
        assertEquals("light", SettingsPresentation.resolveAppliedThemeCode("light"));

        String resolved = SettingsPresentation.resolveAppliedThemeCode("system");
        assertTrue("light".equals(resolved) || "dark".equals(resolved));
        assertEquals("theme-" + resolved, SettingsPresentation.themeStyleClass("system"));
    }

    @Test
    void selectsSupportedSystemLanguagesAndFallsBackToSlovak() {
        assertEquals("sk", SettingsPresentation.defaultLanguageCode(Locale.forLanguageTag("sk-SK")));
        assertEquals("en", SettingsPresentation.defaultLanguageCode(Locale.forLanguageTag("en-US")));
        assertEquals("de", SettingsPresentation.defaultLanguageCode(Locale.forLanguageTag("de-DE")));
        assertEquals("cs", SettingsPresentation.defaultLanguageCode(Locale.forLanguageTag("cs-CZ")));
        assertEquals("sk", SettingsPresentation.defaultLanguageCode(Locale.forLanguageTag("fr-FR")));
        assertEquals("sk", SettingsPresentation.defaultLanguageCode(null));
    }

    @Test
    void translatesGroupAvailabilitySearchForEverySupportedLanguage() {
        assertEquals("Nájsť spoločný čas", SettingsPresentation.text("sk", "availability.matchingHeading"));
        assertEquals("Najít společný čas", SettingsPresentation.text("cs", "availability.matchingHeading"));
        assertEquals("Find common availability", SettingsPresentation.text("en", "availability.matchingHeading"));
        assertEquals("Gemeinsame Verfügbarkeit finden",
                SettingsPresentation.text("de", "availability.matchingHeading"));
        for (String language : new String[]{"sk", "cs", "en", "de"}) {
            assertTrue(SettingsPresentation.text(language, "availability.matchingHeading").length() > 0);
            assertTrue(SettingsPresentation.text(language, "availability.omittedMembers")
                    .formatted("@member").contains("@member"));
            assertTrue(SettingsPresentation.text(language, "availability.contributingMembers")
                    .formatted(2, 3).contains("2"));
        }
    }

    @Test
    void translatesHomeCalendarMeetupLoadWarningForEverySupportedLanguage() {
        for (String language : new String[]{"sk", "cs", "en", "de"}) {
            String warning = SettingsPresentation.text(language, "home.calendarMeetingsLoadFailed");
            assertTrue(warning.contains("slot") || warning.contains("Slot"));
            assertTrue(SettingsPresentation.text(language, "home.groupAvailability")
                    .formatted("EDO Test Group").contains("EDO Test Group"));
            assertTrue(SettingsPresentation.text(language, "home.groupSlotsLoadFailed").length() > 0);
        }
    }
}