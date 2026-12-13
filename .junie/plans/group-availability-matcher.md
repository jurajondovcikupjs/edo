---
sessionId: session-261201-151758-zcnh
---

# Requirements

### Overview & Goals
Let a group member find time windows that overlap across the personal availability submitted by group members, then choose a suggested window and save it as the group’s availability.

### Functional Requirements
- In the existing group scheduling flow, let the user choose a date window and minimum meeting duration.
- Calculate chronological common windows that are at least the requested duration long.
- Use only members with personal availability overlapping the selected window; clearly identify members omitted for having no matching availability. Do not show suggestions if fewer than two members contribute availability.
- Let the user select a suggested window, review/edit it in the existing availability editor, and save it as group-owned availability.
- Preserve the existing behavior for manually adding, editing, removing, and confirming group availability.

### Scope
- In scope: matching group-member personal availability and suggesting common windows.
- Out of scope: automatically creating a scheduled meetup, changing the group membership workflow, REST endpoints, or database migrations.

# Technical Design

### Current Implementation
`FriendsController.scheduleForGroup()` opens `AvailabilitySlots.fxml` and calls `AvailabilitySlotsController.setUser(group, user)`. The editor already has a date range, editable `AvailabilityDraft` windows, and confirmation logic that saves slots for the group account while attributing the acting member as creator. `GroupDao` currently lists groups for a member but cannot list members for a group; `UserAvailabilitySlotDao.findByUserId()` provides personal slots. `Factory` centralizes DAO and service construction, and `SettingsPresentation` owns translations.

### Key Decisions
- Put matching in a dedicated `GroupAvailabilityService`, separate from JavaFX and persistence, for straightforward unit testing.
- Get all group member identities from `GroupDao`; load their existing slots through `UserAvailabilitySlotDao` and perform interval calculations in memory rather than adding a schema or complex SQL intersection.
- Treat a common result as the maximal shared interval, provided it is at least the requested duration. Show omitted members and participant coverage; require at least two contributors so one person’s availability is not presented as group availability.
- Reuse the current group editor for reviewing and saving a selected result. This creates group availability only; it does not book a meetup.

### Proposed Changes
Add a group-member query to `GroupDao`/`MysqlGroupDao`. Implement the service to validate the date range and duration, clip each contributing member’s slots to the requested range, merge overlapping or adjacent intervals per member, intersect those intervals across contributors, filter by minimum duration, and return sorted results plus members with no availability in range. Expose the service through `Factory`.

Extend the existing group availability editor with a duration input, a common-time search action, result selection, and a visible warning listing omitted members. Selecting a result adds it as an editable `AvailabilityDraft`; the current confirm flow persists it under the group and keeps the acting member as creator. Add all new visible strings through `SettingsPresentation` for the supported languages.

### Data Models / Contracts
- `GroupDao.findMembersByGroupId(Long groupId)`: returns the group’s member `User` records for display and matching.
- `GroupAvailabilityService.findCommonAvailability(Long groupId, LocalDateTime windowStart, LocalDateTime windowEnd, int minimumDurationMinutes)`: returns common windows, contributing-member count, and members with no availability in the chosen window.
- A result record (for example, `GroupAvailabilitySuggestions`) carries `List<AvailabilityDraft>`, `int contributingMemberCount`, and `List<User> membersWithoutAvailability`.

### Components & Files
- Modify `src/main/java/sk/upjs/edo/users/GroupDao.java` and `MysqlGroupDao.java` for group-member lookup.
- Add `src/main/java/sk/upjs/edo/availability/GroupAvailabilityService.java` and a suggestions result type; wire them in `src/main/java/sk/upjs/edo/Factory.java`.
- Modify `src/main/java/sk/upjs/edo/availability/AvailabilitySlotsController.java` and `src/main/resources/sk/upjs/edo/AvailabilitySlots.fxml` for search, warnings, and selection.
- Modify `src/main/java/sk/upjs/edo/settings/SettingsPresentation.java` for localized UI labels and messages.
- Extend `src/test/java/sk/upjs/edo/users/MysqlGroupDaoTest.java` and add focused matcher tests under `src/test/java/sk/upjs/edo/availability/`.

### Architecture Diagram
```mermaid
graph LR
FC[FriendsController] --> AC[AvailabilitySlotsController]
AC --> S[GroupAvailabilityService]
S --> G[GroupDao]
S --> A[UserAvailabilitySlotDao]
S --> R[Common windows and omissions]
R --> AC
AC -->|selected editable draft| M[MeetingDao and slot DAO]
M --> DB[MySQL]
```

### Risks
- A saved availability slot is evidence of availability only for its recorded interval; results must be clipped to the selected window and must not imply that members without slots are free.
- The current model uses `LocalDateTime`; matching should retain the project’s existing local-time semantics rather than introducing time-zone conversion.

# Testing

### Validation Approach
- Unit-test the matching service independently from JavaFX and MySQL.
- Extend MySQL-backed group DAO coverage for retrieving all members, including the creator and selected friends.
- Verify the existing editor saves a selected suggestion with the group account as slot owner and the signed-in member as creator.

### Key Scenarios
- Multiple members with overlapping windows produce sorted shared intervals; overlaps and adjacency within one member’s slots are normalized before intersection.
- Partial overlaps are clipped to the selected date range, and intervals shorter than the requested duration are omitted.
- Members without slots in the selected window are reported, not silently treated as available; fewer than two contributing members yields no suggestions.
- Invalid windows/durations and no common windows produce a clear no-results or validation state without affecting saved availability.

# Delivery Steps

### ✓ Step 1: Add group member lookup and common-window service
The availability layer can return validated common windows and identify group members without availability.

- Extend `GroupDao` and `MysqlGroupDao` with a query returning members of a group.
- Add `GroupAvailabilityService` and its result type; resolve members and retrieve their saved slots through the existing DAOs.
- Normalize and clip each member’s intervals, intersect them, apply the minimum-duration filter, and report omitted members.
- Wire the service in `Factory` and test interval edge cases plus member lookup using the existing JUnit and MySQL DAO patterns.

### ✓ Step 2: Add common-time search and candidate review to group scheduling
Group scheduling exposes a localized search for common windows and lets a member choose a suggestion.

- Extend `AvailabilitySlots.fxml` and `AvailabilitySlotsController` with a duration input, search action, candidate display, and omitted-member warning.
- Use the existing date-range controls and call the new service only for group scheduling.
- Require at least two contributing members, show no-results and invalid-input states, and add translations through `SettingsPresentation`.
- Verify candidate ordering, warning visibility, and that personal scheduling behavior remains unchanged.

### ✓ Step 3: Save the selected window through the existing group editor
A selected common window becomes an editable group availability draft and persists through the existing confirmation flow.

- Populate the editor with the selected common interval while preserving its edit/remove and manual-add actions.
- Confirm the slot is stored for the group account and attributed to the acting member, without creating a scheduled meetup.
- Add or extend integration coverage for selected-window persistence and rerun the available Maven test suite.

### ✓ Step 4: Add group and friendship management
Users can remove mutual friendships, manage group membership, and delete groups with creator-only authorization.

- Persist the group creator on group accounts; update the schema and migration data for this not-yet-deployed project.
- Add DAO operations and UI actions for removing mutual friendships and letting current group members add/remove their existing friends.
- Allow groups to have one remaining member; automatically delete the group and its owned availability if its final member is removed.
- Allow only the creator to explicitly delete a group; remove its memberships and group-owned availability safely after confirmation.
- Localize all new UI text and cover authorization, persistence, and cleanup with tests.

### ✓ Step 5: Manage saved group availability and suggestion choices
Members can remove or adjust saved group availability, and a picked suggestion cannot be added twice.

- Allow group members to select and remove saved group availability and update its priority/severity without changing personal availability.
- After a suggested window is added to the draft selection, remove it from the suggestion picker; keep unrelated suggestions available.
- Preserve group ownership and creator attribution, add translations, and cover persistence and picker behavior with tests.