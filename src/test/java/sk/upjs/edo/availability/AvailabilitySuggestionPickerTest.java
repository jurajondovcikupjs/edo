package sk.upjs.edo.availability;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AvailabilitySuggestionPickerTest {

    @Test
    void hidesAddedSuggestionAndRestoresItWhenItsDraftIsRemoved() {
        AvailabilitySuggestionPicker picker = new AvailabilitySuggestionPicker();
        AvailabilityDraft suggestion = draft(9, 10);
        AvailabilityDraft anotherSuggestion = draft(11, 12);
        AvailabilityDraft selectedDraft = draft(9, 10);
        picker.setSuggestions(List.of(suggestion, anotherSuggestion));

        picker.markAdded(selectedDraft, suggestion);
        assertEquals(List.of(anotherSuggestion), picker.availableFor(List.of(selectedDraft)));

        picker.removeDraft(selectedDraft);
        assertEquals(List.of(suggestion, anotherSuggestion), picker.availableFor(List.of()));
    }

    @Test
    void hidesMatchingManualDraftAndKeepsSuggestionHiddenAfterItsDraftIsEdited() {
        AvailabilitySuggestionPicker picker = new AvailabilitySuggestionPicker();
        AvailabilityDraft suggestion = draft(9, 10);
        AvailabilityDraft manualDraft = draft(9, 10);
        picker.setSuggestions(List.of(suggestion));

        assertEquals(List.of(), picker.availableFor(List.of(manualDraft)));

        AvailabilityDraft selectedDraft = draft(9, 10);
        picker.markAdded(selectedDraft, suggestion);
        selectedDraft.setStart(at(10));
        assertEquals(List.of(), picker.availableFor(List.of(selectedDraft)));
    }

    private static AvailabilityDraft draft(int startHour, int endHour) {
        return new AvailabilityDraft(at(startHour), at(endHour), 3);
    }

    private static LocalDateTime at(int hour) {
        return LocalDateTime.of(2026, 12, 14, hour, 0);
    }
}