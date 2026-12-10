package sk.upjs.edo.settings;

import org.junit.jupiter.api.Test;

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
}