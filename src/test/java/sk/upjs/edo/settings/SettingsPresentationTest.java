package sk.upjs.edo.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}