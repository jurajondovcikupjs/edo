package sk.upjs.edo.availability;

import sk.upjs.edo.users.User;

import java.util.List;

public record GroupAvailabilitySuggestions(
        List<AvailabilityDraft> windows,
        int contributingMemberCount,
        List<User> membersWithoutAvailability
) {
    public GroupAvailabilitySuggestions {
        windows = List.copyOf(windows);
        membersWithoutAvailability = List.copyOf(membersWithoutAvailability);
    }
}