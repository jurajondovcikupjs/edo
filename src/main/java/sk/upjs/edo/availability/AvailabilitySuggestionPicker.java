package sk.upjs.edo.availability;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class AvailabilitySuggestionPicker {

    private List<AvailabilityDraft> suggestions = List.of();
    private final Map<AvailabilityDraft, AvailabilityDraft> suggestionByDraft = new IdentityHashMap<>();

    void setSuggestions(List<AvailabilityDraft> suggestions) {
        this.suggestions = suggestions == null ? List.of() : List.copyOf(suggestions);
    }

    void markAdded(AvailabilityDraft draft, AvailabilityDraft suggestion) {
        suggestionByDraft.put(draft, suggestion);
    }

    void removeDraft(AvailabilityDraft draft) {
        suggestionByDraft.remove(draft);
    }

    List<AvailabilityDraft> availableFor(List<AvailabilityDraft> drafts) {
        return suggestions.stream()
                .filter(suggestion -> drafts.stream().noneMatch(draft -> sameWindow(
                        suggestion, suggestionByDraft.getOrDefault(draft, draft))))
                .toList();
    }

    private static boolean sameWindow(AvailabilityDraft first, AvailabilityDraft second) {
        return Objects.equals(first.getStart(), second.getStart()) && Objects.equals(first.getEnd(), second.getEnd());
    }
}