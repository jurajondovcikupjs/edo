package sk.upjs.edo.settings;

import javafx.scene.Scene;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public final class SettingsPresentation {

    private static final Map<String, Map<String, String>> TEXT = Map.of(
            "sk", translations(
                    "home.title", "Domov", "home.welcome", "Vitajte, %s", "home.settings", "Nastavenia",
                    "login.title", "Prihlásenie", "login.tab", "Prihlásenie",
                    "login.heading", "Prihlásenie", "login.emailLabel", "E-mail:",
                    "login.emailPrompt", "Zadajte e-mail", "login.passwordLabel", "Heslo:",
                    "login.passwordPrompt", "Zadajte heslo", "login.submit", "Prihlásiť sa",
                    "login.invalidCredentials", "Nesprávny e-mail alebo heslo.",
                    "login.databaseFailed", "Nepodarilo sa pripojiť k databáze.",
                    "login.homeOpenFailed", "Nepodarilo sa otvoriť domovskú obrazovku.",
                    "register.tab", "Vytvoriť účet", "register.heading", "Vytvorenie účtu",
                    "register.nameLabel", "Meno:", "register.namePrompt", "Zadajte vaše meno",
                    "register.usernameLabel", "Používateľské meno:",
                    "register.usernamePrompt", "3–30 písmen, číslic alebo _",
                    "register.emailLabel", "E-mail:", "register.emailPrompt", "napr. jana@example.com",
                    "register.passwordLabel", "Heslo:", "register.passwordPrompt", "Aspoň 8 znakov",
                    "register.confirmPasswordLabel", "Potvrdenie hesla:",
                    "register.confirmPasswordPrompt", "Zopakujte heslo", "register.submit", "Vytvoriť účet",
                    "register.requiredFields", "Všetky polia sú povinné.",
                    "register.passwordMismatch", "Heslá sa nezhodujú.",
                    "register.success", "Registrácia úspešná!",
                    "register.failed", "Registrácia zlyhala. Skontrolujte údaje a skúste znova.",
                    "auth.logout", "Odhlásiť sa",
                    "auth.logoutFailed", "Nepodarilo sa odhlásiť.",
                    "home.notLoggedIn", "Používateľ nie je prihlásený.",
                    "home.settingsOpenFailed", "Nepodarilo sa otvoriť nastavenia",
                    "home.backFailed", "Nepodarilo sa vrátiť na domovskú obrazovku.",
                    "home.availability", "Dostupnosť",
                    "home.friends", "Priatelia",
                    "home.meetingsButton", "Stretnutia",
                    "groups.createButton", "Vytvoriť skupinu", "groups.heading", "Vaše skupiny",
                    "groups.tag", "skupina", "groups.namePrompt", "Názov skupiny",
                    "groups.usernamePrompt", "Používateľské meno skupiny",
                    "groups.nameLabel", "Názov skupiny:", "groups.usernameLabel", "Používateľské meno:",
                    "groups.membersLabel", "Pridať priateľov do skupiny:",
                    "groups.noFriendsToAdd", "Najprv pridajte priateľov, ktorých chcete zaradiť do skupiny.",
                    "groups.createTitle", "Vytvoriť skupinu", "groups.created", "Skupina bola vytvorená.",
                    "groups.createFailed", "Skupinu sa nepodarilo vytvoriť.",
                    "groups.none", "Zatiaľ nemáte vytvorené žiadne skupiny.",
                    "groups.loadFailed", "Skupiny sa nepodarilo načítať.",
                    "groups.scheduleButton", "Naplánovať", "groups.scheduleTitle", "Dostupnosť skupiny: %s",
                    "groups.scheduleFailed", "Dostupnosť skupiny sa nepodarilo otvoriť.",
                    "groups.manageMembers", "Spravovať členov", "groups.manageMembersTitle", "Členovia skupiny: %s",
                    "groups.membersHeading", "Členovia skupiny", "groups.addMembersHeading", "Pridať priateľov",
                    "groups.addMember", "Pridať", "groups.removeMember", "Odstrániť",
                    "groups.noMembers", "Skupina nemá žiadnych členov.",
                    "groups.noFriendsAvailable", "Nemáte priateľov, ktorých možno pridať.",
                    "groups.memberAdded", "Člen bol pridaný do skupiny.",
                    "groups.memberRemoved", "Člen bol odstránený zo skupiny.",
                    "groups.memberActionFailed", "Členstvo v skupine sa nepodarilo upraviť.",
                    "groups.deleteButton", "Odstrániť skupinu", "groups.deleteTitle", "Odstrániť skupinu",
                    "groups.deleteConfirm", "Naozaj chcete odstrániť skupinu %s? Odstráni sa aj jej dostupnosť.",
                    "groups.deleted", "Skupina bola odstránená.",
                    "groups.deleteFailed", "Skupinu sa nepodarilo odstrániť.",
                    "groups.removeMemberConfirm", "Odstrániť @%s zo skupiny? Ak je posledným členom, odstráni sa aj skupina a jej dostupnosť.",
                    "groups.close", "Zavrieť",
                    "availability.groupTitle", "Dostupnosť skupiny: %s",
                    "home.noSlots", "Žiadne dostupné sloty. Importujte .ics súbor.",
                    "home.slotsHeader", "Vaša dostupnosť a skupinové časy:",
                    "home.slotsLoadFailed", "Nepodarilo sa načítať sloty.",
                    "home.calendarMeetingsLoadFailed", "Stretnutia sa nepodarilo načítať; dostupné sloty sa zobrazujú.",
                    "home.groupAvailability", "Dostupnosť skupiny: %s",
                    "home.groupSlotsLoadFailed", "Dostupnosť skupín sa nepodarilo načítať; osobné sloty sa zobrazujú.",
                    "home.removeSlot", "Odstrániť slot",
                    "home.selectSlotToRemove", "Vyberte slot na odstránenie.",
                    "home.removeSlotFailed", "Nepodarilo sa odstrániť slot.",
                    "home.updateSlotFailed", "Slot sa nepodarilo upraviť.",
                    "home.exportCalendar", "Exportovať kalendár .ics",
                    "home.exportCalendarEmpty", "V kalendári nie sú žiadne udalosti na export.",
                    "home.exportCalendarSuccess", "Exportovaných udalostí kalendára: %d.",
                    "home.exportCalendarFailed", "Kalendár sa nepodarilo exportovať.",
                    "home.personalAvailability", "Osobná dostupnosť · závažnosť %d",
                    "friends.title", "Priatelia", "friends.searchPrompt", "Vyhľadajte používateľské meno",
                    "friends.yourUsername", "Vaše používateľské meno: %s",
                    "friends.searchButton", "Hľadať", "friends.listHeading", "Vaši priatelia",
                    "friends.resultsHeading", "Výsledky vyhľadávania", "friends.addButton", "Pridať",
                    "friends.searchHint", "Zadajte používateľské meno a zobrazia sa výsledky vyhľadávania.",
                    "friends.backToSearch", "Späť k vyhľadávaniu",
                    "friends.availabilityTitle", "Dostupné sloty používateľa %s",
                    "friends.noAvailableSlots", "Žiadne dostupné sloty.",
                    "friends.slotsLoadFailed", "Dostupné sloty sa nepodarilo načítať.",
                    "friends.meetButton", "Navrhnúť stretnutie",
                    "meetups.title", "Stretnutia", "meetups.noMeetings", "Nemáte žiadne čakajúce ani potvrdené stretnutia.",
                    "meetups.incoming", "Žiadosť o stretnutie od @%s · %s · %d min",
                    "meetups.outgoing", "Žiadosť o stretnutie pre @%s · %s · %d min",
                    "meetups.confirmed", "Stretnutie s @%s · %s · %d min",
                    "meetups.calendarLabel", "Stretnutie s @%s",
                    "meetups.accept", "Prijať", "meetups.decline", "Odmietnuť", "meetups.cancel", "Zrušiť",
                    "meetups.loadFailed", "Stretnutia sa nepodarilo načítať.",
                    "meetups.actionFailed", "Stretnutie sa nepodarilo aktualizovať.",
                    "meetups.requestTitle", "Navrhnúť stretnutie",
                    "meetups.send", "Odoslať žiadosť",
                    "meetups.requestHint", "Vyberte čas stretnutia; druhá osoba bude musieť žiadosť potvrdiť.",
                    "meetups.startDate", "Dátum", "meetups.startTime", "Čas začiatku",
                    "meetups.duration", "Trvanie (minúty)", "meetups.noOverlap", "Vy a tento priateľ nemáte spoločný voľný čas.",
                    "meetups.invalidTime", "Zadajte platný budúci čas a trvanie od 1 do 1440 minút.",
                    "meetups.sent", "Žiadosť o stretnutie bola odoslaná.",
                    "friends.noFriends", "Zatiaľ nemáte pridaných priateľov.",
                    "friends.noResults", "Nenašli sa žiadni používatelia.",
                    "friends.searchRequired", "Zadajte používateľské meno na vyhľadanie.",
                    "friends.searchFailed", "Používateľov sa nepodarilo vyhľadať.",
                    "friends.loadFailed", "Priateľov sa nepodarilo načítať.",
                    "friends.added", "Používateľ bol pridaný medzi priateľov.",
                    "friends.alreadyAdded", "Tento používateľ už je medzi priateľmi.",
                    "friends.addFailed", "Používateľa sa nepodarilo pridať medzi priateľov.",
                    "friends.removeButton", "Odstrániť priateľa", "friends.removeTitle", "Odstrániť priateľa",
                    "friends.removeConfirm", "Naozaj chcete odstrániť @%s zo svojich priateľov?",
                    "friends.removed", "Priateľ bol odstránený.",
                    "friends.removeFailed", "Priateľa sa nepodarilo odstrániť.",
                    "friends.invalidUser", "Nie je prihlásený používateľ.",
                    "friends.openFailed", "Okno priateľov sa nepodarilo otvoriť.",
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
                    "availability.matchingHeading", "Nájsť spoločný čas",
                    "availability.minimumDuration", "Minimálne trvanie (minúty)",
                    "availability.findCommon", "Nájsť spoločné časy",
                    "availability.suggestionPrompt", "Vyberte navrhnutý čas",
                    "availability.addSuggestion", "Pridať vybraný čas",
                    "availability.contributingMembers", "Dostupnosť zadalo %d z %d členov.",
                    "availability.omittedMembers", "Bez dostupnosti v tomto okne: %s",
                    "availability.commonWindowsFound", "Nájdených spoločných okien: %d.",
                    "availability.notEnoughContributors", "Aspoň dvaja členovia musia mať dostupnosť v zvolenom okne.",
                    "availability.noCommonWindows", "Nenašli sa spoločné okná s požadovaným trvaním.",
                    "availability.invalidDuration", "Zadajte kladné trvanie v minútach.",
                    "availability.invalidWindow", "Vyberte platný rozsah dátumov.",
                    "availability.chooseSuggestion", "Najprv vyberte navrhnuté okno.",
                    "availability.suggestionAdded", "Navrhnuté okno bolo pridané do dostupnosti.",
                    "availability.savedGroupSlotsHeading", "Uložená dostupnosť skupiny",
                    "availability.savedGroupSlotFormat", "%s – %s · závažnosť %d",
                    "availability.savedGroupSlotsEmpty", "Skupina zatiaľ nemá uloženú dostupnosť.",
                    "availability.savedGroupSlotUpdatePriority", "Upraviť prioritu",
                    "availability.savedGroupSlotRemove", "Odstrániť uložený čas",
                    "availability.savedGroupSlotRemoveConfirm", "Naozaj chcete odstrániť vybraný voľný čas skupiny?",
                    "availability.savedGroupSlotSelect", "Najprv vyberte uložený voľný čas skupiny.",
                    "availability.savedGroupSlotUpdated", "Priorita voľného času skupiny bola upravená.",
                    "availability.savedGroupSlotRemoved", "Voľný čas skupiny bol odstránený.",
                    "availability.savedGroupSlotFailed", "Voľný čas skupiny sa nepodarilo upraviť.",
                    "availability.commonSearchFailed", "Spoločnú dostupnosť sa nepodarilo vypočítať.",
                    "availability.import", "Importovať .ics",
                    "availability.export", "Exportovať .ics",
                    "availability.exported", "Exportovaných slotov: %d.",
                    "availability.exportFailed", "Nepodarilo sa exportovať .ics",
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
                    "accent.blue", "Modrá", "accent.green", "Zelená", "accent.red", "Červená",
                    "accent.purple", "Fialová"),
            "en", translations(
                    "home.title", "Home", "home.welcome", "Welcome, %s", "home.settings", "Settings",
                    "login.title", "Sign in", "login.tab", "Sign in", "login.heading", "Sign in",
                    "login.emailLabel", "Email:", "login.emailPrompt", "Enter your email",
                    "login.passwordLabel", "Password:", "login.passwordPrompt", "Enter your password",
                    "login.submit", "Sign in",
                    "login.invalidCredentials", "Incorrect email or password.",
                    "login.databaseFailed", "Could not connect to the database.",
                    "login.homeOpenFailed", "Could not open the home screen.",
                    "register.tab", "Create account", "register.heading", "Create an account",
                    "register.nameLabel", "Name:", "register.namePrompt", "Enter your name",
                    "register.usernameLabel", "Username:",
                    "register.usernamePrompt", "3–30 letters, digits, or _",
                    "register.emailLabel", "Email:", "register.emailPrompt", "e.g. alex@example.com",
                    "register.passwordLabel", "Password:", "register.passwordPrompt", "At least 8 characters",
                    "register.confirmPasswordLabel", "Confirm password:",
                    "register.confirmPasswordPrompt", "Enter your password again", "register.submit", "Create account",
                    "register.requiredFields", "All fields are required.",
                    "register.passwordMismatch", "Passwords do not match.",
                    "register.success", "Registration successful!",
                    "register.failed", "Registration failed. Check your details and try again.",
                    "auth.logout", "Log out",
                    "auth.logoutFailed", "Could not log out.",
                    "home.notLoggedIn", "No user is signed in.",
                    "home.settingsOpenFailed", "Could not open settings",
                    "home.backFailed", "Could not return to the home screen.",
                    "home.availability", "Availability",
                    "home.friends", "Friends",
                    "home.meetingsButton", "Meetings",
                    "groups.createButton", "Create group", "groups.heading", "Your groups",
                    "groups.tag", "group", "groups.namePrompt", "Group name",
                    "groups.usernamePrompt", "Group username", "groups.nameLabel", "Group name:",
                    "groups.usernameLabel", "Group username:", "groups.membersLabel", "Add friends to the group:",
                    "groups.noFriendsToAdd", "Add friends before selecting group members.",
                    "groups.createTitle", "Create group", "groups.created", "Group created.",
                    "groups.createFailed", "Could not create the group.",
                    "groups.none", "You have not created any groups yet.",
                    "groups.loadFailed", "Could not load groups.",
                    "groups.scheduleButton", "Schedule", "groups.scheduleTitle", "Group availability: %s",
                    "groups.scheduleFailed", "Could not open group availability.",
                    "groups.manageMembers", "Manage members", "groups.manageMembersTitle", "Group members: %s",
                    "groups.membersHeading", "Group members", "groups.addMembersHeading", "Add friends",
                    "groups.addMember", "Add", "groups.removeMember", "Remove",
                    "groups.noMembers", "This group has no members.",
                    "groups.noFriendsAvailable", "You have no friends available to add.",
                    "groups.memberAdded", "Member added to the group.",
                    "groups.memberRemoved", "Member removed from the group.",
                    "groups.memberActionFailed", "Could not update group membership.",
                    "groups.deleteButton", "Delete group", "groups.deleteTitle", "Delete group",
                    "groups.deleteConfirm", "Delete group %s? Its availability will also be deleted.",
                    "groups.deleted", "Group deleted.", "groups.deleteFailed", "Could not delete the group.",
                    "groups.removeMemberConfirm", "Remove @%s from the group? If they are the last member, the group and its availability will be deleted.",
                    "groups.close", "Close",
                    "availability.groupTitle", "Group availability: %s",
                    "home.noSlots", "No availability slots. Import an .ics file.",
                    "home.slotsHeader", "Your availability and group times:",
                    "home.slotsLoadFailed", "Could not load slots.",
                    "home.calendarMeetingsLoadFailed", "Could not load meetings; availability slots are still shown.",
                    "home.groupAvailability", "Group: %s",
                    "home.groupSlotsLoadFailed", "Could not load group availability; your personal slots are still shown.",
                    "home.removeSlot", "Remove slot",
                    "home.selectSlotToRemove", "Select a slot to remove.",
                    "home.removeSlotFailed", "Could not remove the slot.",
                    "home.updateSlotFailed", "Could not update the slot.",
                    "home.exportCalendar", "Export calendar .ics",
                    "home.exportCalendarEmpty", "There are no calendar events to export.",
                    "home.exportCalendarSuccess", "Exported %d calendar events.",
                    "home.exportCalendarFailed", "Could not export the calendar.",
                    "home.personalAvailability", "Personal availability · priority %d",
                    "friends.title", "Friends", "friends.searchPrompt", "Search usernames",
                    "friends.yourUsername", "Your username: %s",
                    "friends.searchButton", "Search", "friends.listHeading", "Your friends",
                    "friends.resultsHeading", "Search results", "friends.addButton", "Add",
                    "friends.searchHint", "Enter a username above to see search results.",
                    "friends.backToSearch", "Back to search",
                    "friends.availabilityTitle", "Available slots for %s",
                    "friends.noAvailableSlots", "No available slots.",
                    "friends.slotsLoadFailed", "Could not load available slots.",
                    "friends.meetButton", "Request a meetup",
                    "meetups.title", "Meetings", "meetups.noMeetings", "You have no pending or confirmed meetings.",
                    "meetups.incoming", "Meeting request from @%s · %s · %d min",
                    "meetups.outgoing", "Meeting request to @%s · %s · %d min",
                    "meetups.confirmed", "Meeting with @%s · %s · %d min",
                    "meetups.calendarLabel", "Meeting with @%s",
                    "meetups.accept", "Accept", "meetups.decline", "Decline", "meetups.cancel", "Cancel",
                    "meetups.loadFailed", "Could not load meetings.",
                    "meetups.actionFailed", "Could not update the meeting.",
                    "meetups.requestTitle", "Request a meetup",
                    "meetups.send", "Send request",
                    "meetups.requestHint", "Choose a meeting time; the other person will need to confirm the request.",
                    "meetups.startDate", "Date", "meetups.startTime", "Start time",
                    "meetups.duration", "Duration (minutes)",
                    "meetups.noOverlap", "You and this friend have no shared available time.",
                    "meetups.invalidTime", "Enter a valid future time and a duration between 1 and 1440 minutes.",
                    "meetups.sent", "Meeting request sent.",
                    "friends.noFriends", "You have not added any friends yet.",
                    "friends.noResults", "No users found.",
                    "friends.searchRequired", "Enter a username to search.",
                    "friends.searchFailed", "Could not search users.",
                    "friends.loadFailed", "Could not load friends.",
                    "friends.added", "User added as a friend.",
                    "friends.alreadyAdded", "This user is already a friend.",
                    "friends.addFailed", "Could not add this user as a friend.",
                    "friends.removeButton", "Remove friend", "friends.removeTitle", "Remove friend",
                    "friends.removeConfirm", "Remove @%s from your friends?",
                    "friends.removed", "Friend removed.",
                    "friends.removeFailed", "Could not remove the friend.",
                    "friends.invalidUser", "No user is signed in.",
                    "friends.openFailed", "Could not open the friends window.",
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
                    "availability.matchingHeading", "Find common availability",
                    "availability.minimumDuration", "Minimum duration (minutes)",
                    "availability.findCommon", "Find common times",
                    "availability.suggestionPrompt", "Select a suggested time",
                    "availability.addSuggestion", "Add selected time",
                    "availability.contributingMembers", "%d of %d members provided availability.",
                    "availability.omittedMembers", "No availability in this window: %s",
                    "availability.commonWindowsFound", "Common windows found: %d.",
                    "availability.notEnoughContributors", "At least two members need availability in the selected window.",
                    "availability.noCommonWindows", "No common windows meet the requested duration.",
                    "availability.invalidDuration", "Enter a positive duration in minutes.",
                    "availability.invalidWindow", "Select a valid date range.",
                    "availability.chooseSuggestion", "Select a suggested window first.",
                    "availability.suggestionAdded", "Suggested window added to availability.",
                    "availability.savedGroupSlotsHeading", "Saved group availability",
                    "availability.savedGroupSlotFormat", "%s – %s · severity %d",
                    "availability.savedGroupSlotsEmpty", "This group has no saved availability yet.",
                    "availability.savedGroupSlotUpdatePriority", "Update priority",
                    "availability.savedGroupSlotRemove", "Remove saved slot",
                    "availability.savedGroupSlotRemoveConfirm", "Delete the selected group availability slot?",
                    "availability.savedGroupSlotSelect", "Select a saved group availability slot first.",
                    "availability.savedGroupSlotUpdated", "Group availability priority updated.",
                    "availability.savedGroupSlotRemoved", "Group availability slot deleted.",
                    "availability.savedGroupSlotFailed", "Could not update group availability.",
                    "availability.commonSearchFailed", "Could not calculate common availability.",
                    "availability.import", "Import .ics",
                    "availability.export", "Export .ics",
                    "availability.exported", "Exported %d availability slots.",
                    "availability.exportFailed", "Could not export .ics",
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
                    "login.title", "Anmelden", "login.tab", "Anmelden", "login.heading", "Anmelden",
                    "login.emailLabel", "E-Mail:", "login.emailPrompt", "E-Mail-Adresse eingeben",
                    "login.passwordLabel", "Passwort:", "login.passwordPrompt", "Passwort eingeben",
                    "login.submit", "Anmelden",
                    "login.invalidCredentials", "E-Mail-Adresse oder Passwort ist falsch.",
                    "login.databaseFailed", "Verbindung zur Datenbank fehlgeschlagen.",
                    "login.homeOpenFailed", "Startseite konnte nicht geöffnet werden.",
                    "register.tab", "Konto erstellen", "register.heading", "Konto erstellen",
                    "register.nameLabel", "Name:", "register.namePrompt", "Namen eingeben",
                    "register.usernameLabel", "Benutzername:",
                    "register.usernamePrompt", "3–30 Buchstaben, Ziffern oder _",
                    "register.emailLabel", "E-Mail:", "register.emailPrompt", "z. B. alex@example.com",
                    "register.passwordLabel", "Passwort:", "register.passwordPrompt", "Mindestens 8 Zeichen",
                    "register.confirmPasswordLabel", "Passwort bestätigen:",
                    "register.confirmPasswordPrompt", "Passwort erneut eingeben", "register.submit", "Konto erstellen",
                    "register.requiredFields", "Alle Felder sind erforderlich.",
                    "register.passwordMismatch", "Die Passwörter stimmen nicht überein.",
                    "register.success", "Registrierung erfolgreich!",
                    "register.failed", "Registrierung fehlgeschlagen. Prüfen Sie Ihre Angaben und versuchen Sie es erneut.",
                    "auth.logout", "Abmelden",
                    "auth.logoutFailed", "Abmelden fehlgeschlagen.",
                    "home.notLoggedIn", "Es ist kein Benutzer angemeldet.",
                    "home.settingsOpenFailed", "Einstellungen konnten nicht geöffnet werden",
                    "home.backFailed", "Die Startseite konnte nicht geöffnet werden.",
                    "home.availability", "Verfügbarkeit",
                    "home.friends", "Freunde",
                    "home.meetingsButton", "Treffen",
                    "groups.createButton", "Gruppe erstellen", "groups.heading", "Ihre Gruppen",
                    "groups.tag", "Gruppe", "groups.namePrompt", "Gruppenname",
                    "groups.usernamePrompt", "Gruppen-Benutzername", "groups.nameLabel", "Gruppenname:",
                    "groups.usernameLabel", "Gruppen-Benutzername:",
                    "groups.membersLabel", "Freunde zur Gruppe hinzufügen:",
                    "groups.noFriendsToAdd", "Fügen Sie Freunde hinzu, bevor Sie Gruppenmitglieder auswählen.",
                    "groups.createTitle", "Gruppe erstellen", "groups.created", "Gruppe erstellt.",
                    "groups.createFailed", "Gruppe konnte nicht erstellt werden.",
                    "groups.none", "Sie haben noch keine Gruppen erstellt.",
                    "groups.loadFailed", "Gruppen konnten nicht geladen werden.",
                    "groups.scheduleButton", "Planen", "groups.scheduleTitle", "Gruppenverfügbarkeit: %s",
                    "groups.scheduleFailed", "Gruppenverfügbarkeit konnte nicht geöffnet werden.",
                    "groups.manageMembers", "Mitglieder verwalten", "groups.manageMembersTitle", "Gruppenmitglieder: %s",
                    "groups.membersHeading", "Gruppenmitglieder", "groups.addMembersHeading", "Freunde hinzufügen",
                    "groups.addMember", "Hinzufügen", "groups.removeMember", "Entfernen",
                    "groups.noMembers", "Diese Gruppe hat keine Mitglieder.",
                    "groups.noFriendsAvailable", "Sie haben keine Freunde, die hinzugefügt werden können.",
                    "groups.memberAdded", "Mitglied zur Gruppe hinzugefügt.",
                    "groups.memberRemoved", "Mitglied aus der Gruppe entfernt.",
                    "groups.memberActionFailed", "Gruppenmitgliedschaft konnte nicht geändert werden.",
                    "groups.deleteButton", "Gruppe löschen", "groups.deleteTitle", "Gruppe löschen",
                    "groups.deleteConfirm", "Gruppe %s löschen? Ihre Verfügbarkeit wird ebenfalls gelöscht.",
                    "groups.deleted", "Gruppe gelöscht.", "groups.deleteFailed", "Gruppe konnte nicht gelöscht werden.",
                    "groups.removeMemberConfirm", "@%s aus der Gruppe entfernen? Wenn die Person das letzte Mitglied ist, werden auch die Gruppe und ihre Verfügbarkeit gelöscht.",
                    "groups.close", "Schließen",
                    "availability.groupTitle", "Gruppenverfügbarkeit: %s",
                    "home.noSlots", "Keine verfügbaren Slots. Importieren Sie eine .ics-Datei.",
                    "home.slotsHeader", "Ihre Verfügbarkeit und Gruppentermine:",
                    "home.slotsLoadFailed", "Slots konnten nicht geladen werden.",
                    "home.calendarMeetingsLoadFailed", "Treffen konnten nicht geladen werden; verfügbare Slots werden weiterhin angezeigt.",
                    "home.groupAvailability", "Gruppe: %s",
                    "home.groupSlotsLoadFailed", "Gruppenverfügbarkeit konnte nicht geladen werden; persönliche Slots werden weiterhin angezeigt.",
                    "home.removeSlot", "Slot entfernen",
                    "home.selectSlotToRemove", "Wählen Sie einen Slot zum Entfernen aus.",
                    "home.removeSlotFailed", "Slot konnte nicht entfernt werden.",
                    "home.updateSlotFailed", "Slot konnte nicht aktualisiert werden.",
                    "home.exportCalendar", "Kalender .ics exportieren",
                    "home.exportCalendarEmpty", "Es gibt keine Kalendereinträge zum Exportieren.",
                    "home.exportCalendarSuccess", "%d Kalendereinträge exportiert.",
                    "home.exportCalendarFailed", "Kalender konnte nicht exportiert werden.",
                    "home.personalAvailability", "Persönliche Verfügbarkeit · Priorität %d",
                    "friends.title", "Freunde", "friends.searchPrompt", "Benutzernamen suchen",
                    "friends.yourUsername", "Ihr Benutzername: %s",
                    "friends.searchButton", "Suchen", "friends.listHeading", "Ihre Freunde",
                    "friends.resultsHeading", "Suchergebnisse", "friends.addButton", "Hinzufügen",
                    "friends.searchHint", "Geben Sie oben einen Benutzernamen ein, um Suchergebnisse zu sehen.",
                    "friends.backToSearch", "Zurück zur Suche",
                    "friends.availabilityTitle", "Verfügbare Zeitfenster für %s",
                    "friends.noAvailableSlots", "Keine verfügbaren Zeitfenster.",
                    "friends.slotsLoadFailed", "Verfügbare Zeitfenster konnten nicht geladen werden.",
                    "friends.meetButton", "Treffen vorschlagen",
                    "meetups.title", "Treffen", "meetups.noMeetings", "Sie haben keine offenen oder bestätigten Treffen.",
                    "meetups.incoming", "Treffenanfrage von @%s · %s · %d Min.",
                    "meetups.outgoing", "Treffenanfrage an @%s · %s · %d Min.",
                    "meetups.confirmed", "Treffen mit @%s · %s · %d Min.",
                    "meetups.calendarLabel", "Treffen mit @%s",
                    "meetups.accept", "Annehmen", "meetups.decline", "Ablehnen", "meetups.cancel", "Absagen",
                    "meetups.loadFailed", "Treffen konnten nicht geladen werden.",
                    "meetups.actionFailed", "Treffen konnte nicht aktualisiert werden.",
                    "meetups.requestTitle", "Treffen vorschlagen",
                    "meetups.send", "Anfrage senden",
                    "meetups.requestHint", "Wählen Sie einen Treffzeitpunkt; die andere Person muss die Anfrage bestätigen.",
                    "meetups.startDate", "Datum", "meetups.startTime", "Beginn",
                    "meetups.duration", "Dauer (Minuten)",
                    "meetups.noOverlap", "Sie und dieser Freund haben keine gemeinsame freie Zeit.",
                    "meetups.invalidTime", "Geben Sie eine gültige zukünftige Zeit und eine Dauer zwischen 1 und 1440 Minuten ein.",
                    "meetups.sent", "Treffenanfrage gesendet.",
                    "friends.noFriends", "Sie haben noch keine Freunde hinzugefügt.",
                    "friends.noResults", "Keine Benutzer gefunden.",
                    "friends.searchRequired", "Geben Sie einen Benutzernamen ein.",
                    "friends.searchFailed", "Benutzer konnten nicht gesucht werden.",
                    "friends.loadFailed", "Freunde konnten nicht geladen werden.",
                    "friends.added", "Benutzer als Freund hinzugefügt.",
                    "friends.alreadyAdded", "Dieser Benutzer ist bereits ein Freund.",
                    "friends.addFailed", "Benutzer konnte nicht als Freund hinzugefügt werden.",
                    "friends.removeButton", "Freund entfernen", "friends.removeTitle", "Freund entfernen",
                    "friends.removeConfirm", "@%s aus Ihrer Freundesliste entfernen?",
                    "friends.removed", "Freund entfernt.",
                    "friends.removeFailed", "Freund konnte nicht entfernt werden.",
                    "friends.invalidUser", "Es ist kein Benutzer angemeldet.",
                    "friends.openFailed", "Freundesfenster konnte nicht geöffnet werden.",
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
                    "availability.matchingHeading", "Gemeinsame Verfügbarkeit finden",
                    "availability.minimumDuration", "Mindestdauer (Minuten)",
                    "availability.findCommon", "Gemeinsame Zeiten suchen",
                    "availability.suggestionPrompt", "Vorgeschlagene Zeit auswählen",
                    "availability.addSuggestion", "Ausgewählte Zeit hinzufügen",
                    "availability.contributingMembers", "%d von %d Mitgliedern haben Verfügbarkeit angegeben.",
                    "availability.omittedMembers", "Keine Verfügbarkeit in diesem Zeitraum: %s",
                    "availability.commonWindowsFound", "Gemeinsame Zeitfenster gefunden: %d.",
                    "availability.notEnoughContributors", "Mindestens zwei Mitglieder benötigen Verfügbarkeit im ausgewählten Zeitraum.",
                    "availability.noCommonWindows", "Keine gemeinsamen Zeitfenster erfüllen die gewünschte Dauer.",
                    "availability.invalidDuration", "Geben Sie eine positive Dauer in Minuten ein.",
                    "availability.invalidWindow", "Wählen Sie einen gültigen Datumsbereich.",
                    "availability.chooseSuggestion", "Wählen Sie zuerst ein vorgeschlagenes Zeitfenster.",
                    "availability.suggestionAdded", "Vorgeschlagenes Zeitfenster zur Verfügbarkeit hinzugefügt.",
                    "availability.savedGroupSlotsHeading", "Gespeicherte Gruppenverfügbarkeit",
                    "availability.savedGroupSlotFormat", "%s – %s · Priorität %d",
                    "availability.savedGroupSlotsEmpty", "Diese Gruppe hat noch keine Verfügbarkeit gespeichert.",
                    "availability.savedGroupSlotUpdatePriority", "Priorität ändern",
                    "availability.savedGroupSlotRemove", "Gespeicherten Slot entfernen",
                    "availability.savedGroupSlotRemoveConfirm", "Den ausgewählten Gruppen-Zeitslot löschen?",
                    "availability.savedGroupSlotSelect", "Wählen Sie zuerst einen gespeicherten Gruppen-Zeitslot aus.",
                    "availability.savedGroupSlotUpdated", "Priorität der Gruppenverfügbarkeit geändert.",
                    "availability.savedGroupSlotRemoved", "Gruppen-Zeitslot gelöscht.",
                    "availability.savedGroupSlotFailed", "Gruppenverfügbarkeit konnte nicht geändert werden.",
                    "availability.commonSearchFailed", "Gemeinsame Verfügbarkeit konnte nicht berechnet werden.",
                    "availability.import", ".ics importieren",
                    "availability.export", ".ics exportieren",
                    "availability.exported", "%d Verfügbarkeitszeiträume exportiert.",
                    "availability.exportFailed", ".ics-Datei konnte nicht exportiert werden",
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
                    "login.title", "Přihlášení", "login.tab", "Přihlášení", "login.heading", "Přihlášení",
                    "login.emailLabel", "E-mail:", "login.emailPrompt", "Zadejte e-mail",
                    "login.passwordLabel", "Heslo:", "login.passwordPrompt", "Zadejte heslo",
                    "login.submit", "Přihlásit se",
                    "login.invalidCredentials", "Nesprávný e-mail nebo heslo.",
                    "login.databaseFailed", "Nepodařilo se připojit k databázi.",
                    "login.homeOpenFailed", "Nepodařilo se otevřít domovskou obrazovku.",
                    "register.tab", "Vytvořit účet", "register.heading", "Vytvoření účtu",
                    "register.nameLabel", "Jméno:", "register.namePrompt", "Zadejte své jméno",
                    "register.usernameLabel", "Uživatelské jméno:",
                    "register.usernamePrompt", "3–30 písmen, číslic nebo _",
                    "register.emailLabel", "E-mail:", "register.emailPrompt", "např. alex@example.com",
                    "register.passwordLabel", "Heslo:", "register.passwordPrompt", "Alespoň 8 znaků",
                    "register.confirmPasswordLabel", "Potvrzení hesla:",
                    "register.confirmPasswordPrompt", "Zadejte heslo znovu", "register.submit", "Vytvořit účet",
                    "register.requiredFields", "Všechna pole jsou povinná.",
                    "register.passwordMismatch", "Hesla se neshodují.",
                    "register.success", "Registrace byla úspěšná!",
                    "register.failed", "Registrace se nezdařila. Zkontrolujte údaje a zkuste to znovu.",
                    "auth.logout", "Odhlásit se",
                    "auth.logoutFailed", "Odhlášení se nezdařilo.",
                    "home.notLoggedIn", "Není přihlášen žádný uživatel.",
                    "home.settingsOpenFailed", "Nastavení se nepodařilo otevřít",
                    "home.backFailed", "Nepodařilo se vrátit na domovskou obrazovku.",
                    "home.availability", "Dostupnost",
                    "home.friends", "Přátelé",
                    "home.meetingsButton", "Schůzky",
                    "groups.createButton", "Vytvořit skupinu", "groups.heading", "Vaše skupiny",
                    "groups.tag", "skupina", "groups.namePrompt", "Název skupiny",
                    "groups.usernamePrompt", "Uživatelské jméno skupiny",
                    "groups.nameLabel", "Název skupiny:", "groups.usernameLabel", "Uživatelské jméno:",
                    "groups.membersLabel", "Přidat přátele do skupiny:",
                    "groups.noFriendsToAdd", "Nejprve přidejte přátele, které chcete zařadit do skupiny.",
                    "groups.createTitle", "Vytvořit skupinu", "groups.created", "Skupina byla vytvořena.",
                    "groups.createFailed", "Skupinu se nepodařilo vytvořit.",
                    "groups.none", "Zatím nemáte vytvořené žádné skupiny.",
                    "groups.loadFailed", "Skupiny se nepodařilo načíst.",
                    "groups.scheduleButton", "Naplánovat", "groups.scheduleTitle", "Dostupnost skupiny: %s",
                    "groups.scheduleFailed", "Dostupnost skupiny se nepodařilo otevřít.",
                    "groups.manageMembers", "Spravovat členy", "groups.manageMembersTitle", "Členové skupiny: %s",
                    "groups.membersHeading", "Členové skupiny", "groups.addMembersHeading", "Přidat přátele",
                    "groups.addMember", "Přidat", "groups.removeMember", "Odebrat",
                    "groups.noMembers", "Skupina nemá žádné členy.",
                    "groups.noFriendsAvailable", "Nemáte žádné přátele, které lze přidat.",
                    "groups.memberAdded", "Člen byl přidán do skupiny.",
                    "groups.memberRemoved", "Člen byl odebrán ze skupiny.",
                    "groups.memberActionFailed", "Členství ve skupině se nepodařilo upravit.",
                    "groups.deleteButton", "Odstranit skupinu", "groups.deleteTitle", "Odstranit skupinu",
                    "groups.deleteConfirm", "Opravdu chcete odstranit skupinu %s? Odstraní se také její dostupnost.",
                    "groups.deleted", "Skupina byla odstraněna.",
                    "groups.deleteFailed", "Skupinu se nepodařilo odstranit.",
                    "groups.removeMemberConfirm", "Odebrat @%s ze skupiny? Pokud je posledním členem, odstraní se také skupina a její dostupnost.",
                    "groups.close", "Zavřít",
                    "availability.groupTitle", "Dostupnost skupiny: %s",
                    "home.noSlots", "Žádné dostupné sloty. Importujte soubor .ics.",
                    "home.slotsHeader", "Vaše dostupnost a skupinové časy:",
                    "home.slotsLoadFailed", "Sloty se nepodařilo načíst.",
                    "home.calendarMeetingsLoadFailed", "Schůzky se nepodařilo načíst; dostupné sloty se zobrazují.",
                    "home.groupAvailability", "Skupina: %s",
                    "home.groupSlotsLoadFailed", "Dostupnost skupin se nepodařilo načíst; osobní sloty se zobrazují.",
                    "home.removeSlot", "Odebrat slot",
                    "home.selectSlotToRemove", "Vyberte slot k odebrání.",
                    "home.removeSlotFailed", "Slot se nepodařilo odebrat.",
                    "home.updateSlotFailed", "Slot se nepodařilo upravit.",
                    "home.exportCalendar", "Exportovat kalendář .ics",
                    "home.exportCalendarEmpty", "V kalendáři nejsou žádné události k exportu.",
                    "home.exportCalendarSuccess", "Exportováno událostí kalendáře: %d.",
                    "home.exportCalendarFailed", "Kalendář se nepodařilo exportovat.",
                    "home.personalAvailability", "Osobní dostupnost · priorita %d",
                    "friends.title", "Přátelé", "friends.searchPrompt", "Vyhledejte uživatelské jméno",
                    "friends.yourUsername", "Vaše uživatelské jméno: %s",
                    "friends.searchButton", "Hledat", "friends.listHeading", "Vaši přátelé",
                    "friends.resultsHeading", "Výsledky hledání", "friends.addButton", "Přidat",
                    "friends.searchHint", "Zadejte uživatelské jméno a zobrazí se výsledky hledání.",
                    "friends.backToSearch", "Zpět k hledání",
                    "friends.availabilityTitle", "Dostupné termíny uživatele %s",
                    "friends.noAvailableSlots", "Žádné dostupné termíny.",
                    "friends.slotsLoadFailed", "Dostupné termíny se nepodařilo načíst.",
                    "friends.meetButton", "Navrhnout schůzku",
                    "meetups.title", "Schůzky", "meetups.noMeetings", "Nemáte žádné čekající ani potvrzené schůzky.",
                    "meetups.incoming", "Žádost o schůzku od @%s · %s · %d min",
                    "meetups.outgoing", "Žádost o schůzku pro @%s · %s · %d min",
                    "meetups.confirmed", "Schůzka s @%s · %s · %d min",
                    "meetups.calendarLabel", "Schůzka s @%s",
                    "meetups.accept", "Přijmout", "meetups.decline", "Odmítnout", "meetups.cancel", "Zrušit",
                    "meetups.loadFailed", "Schůzky se nepodařilo načíst.",
                    "meetups.actionFailed", "Schůzku se nepodařilo aktualizovat.",
                    "meetups.requestTitle", "Navrhnout schůzku",
                    "meetups.send", "Odeslat žádost",
                    "meetups.requestHint", "Vyberte čas schůzky; druhá osoba bude muset žádost potvrdit.",
                    "meetups.startDate", "Datum", "meetups.startTime", "Čas začátku",
                    "meetups.duration", "Délka (minuty)",
                    "meetups.noOverlap", "Vy a tento přítel nemáte společný volný čas.",
                    "meetups.invalidTime", "Zadejte platný budoucí čas a délku od 1 do 1440 minut.",
                    "meetups.sent", "Žádost o schůzku byla odeslána.",
                    "friends.noFriends", "Zatím nemáte přidané žádné přátele.",
                    "friends.noResults", "Nebyli nalezeni žádní uživatelé.",
                    "friends.searchRequired", "Zadejte uživatelské jméno k vyhledání.",
                    "friends.searchFailed", "Uživatele se nepodařilo vyhledat.",
                    "friends.loadFailed", "Přátele se nepodařilo načíst.",
                    "friends.added", "Uživatel byl přidán mezi přátele.",
                    "friends.alreadyAdded", "Tento uživatel už je mezi přáteli.",
                    "friends.addFailed", "Uživatele se nepodařilo přidat mezi přátele.",
                    "friends.removeButton", "Odebrat přítele", "friends.removeTitle", "Odebrat přítele",
                    "friends.removeConfirm", "Opravdu chcete odebrat @%s ze svých přátel?",
                    "friends.removed", "Přítel byl odebrán.",
                    "friends.removeFailed", "Přítele se nepodařilo odebrat.",
                    "friends.invalidUser", "Není přihlášen žádný uživatel.",
                    "friends.openFailed", "Okno přátel se nepodařilo otevřít.",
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
                    "availability.matchingHeading", "Najít společný čas",
                    "availability.minimumDuration", "Minimální délka (minuty)",
                    "availability.findCommon", "Najít společné časy",
                    "availability.suggestionPrompt", "Vyberte navržený čas",
                    "availability.addSuggestion", "Přidat vybraný čas",
                    "availability.contributingMembers", "Dostupnost zadalo %d z %d členů.",
                    "availability.omittedMembers", "Bez dostupnosti v tomto okně: %s",
                    "availability.commonWindowsFound", "Nalezená společná okna: %d.",
                    "availability.notEnoughContributors", "Alespoň dva členové musí mít dostupnost ve zvoleném okně.",
                    "availability.noCommonWindows", "Nenašla se společná okna s požadovanou délkou.",
                    "availability.invalidDuration", "Zadejte kladnou délku v minutách.",
                    "availability.invalidWindow", "Vyberte platný rozsah dat.",
                    "availability.chooseSuggestion", "Nejprve vyberte navržené okno.",
                    "availability.suggestionAdded", "Navržené okno bylo přidáno do dostupnosti.",
                    "availability.savedGroupSlotsHeading", "Uložená dostupnost skupiny",
                    "availability.savedGroupSlotFormat", "%s – %s · priorita %d",
                    "availability.savedGroupSlotsEmpty", "Skupina zatím nemá uloženou dostupnost.",
                    "availability.savedGroupSlotUpdatePriority", "Upravit prioritu",
                    "availability.savedGroupSlotRemove", "Odebrat uložený čas",
                    "availability.savedGroupSlotRemoveConfirm", "Opravdu chcete odstranit vybraný volný čas skupiny?",
                    "availability.savedGroupSlotSelect", "Nejprve vyberte uložený volný čas skupiny.",
                    "availability.savedGroupSlotUpdated", "Priorita volného času skupiny byla upravena.",
                    "availability.savedGroupSlotRemoved", "Volný čas skupiny byl odstraněn.",
                    "availability.savedGroupSlotFailed", "Volný čas skupiny se nepodařilo upravit.",
                    "availability.commonSearchFailed", "Společnou dostupnost se nepodařilo vypočítat.",
                    "availability.title", "Dostupnost",
                    "availability.hint", "Importujte kalendář .ics (obsazené události). Volné časové úseky se vypočítají ve zvoleném rozsahu a můžete je upravit.",
                    "availability.import", "Importovat .ics",
                    "availability.export", "Exportovat .ics",
                    "availability.exported", "Exportováno časových úseků: %d.",
                    "availability.exportFailed", "Nepodařilo se exportovat .ics",
                    "availability.add", "Přidat časový úsek",
                    "availability.remove", "Odebrat",
                    "availability.confirm", "Potvrdit",
                    "availability.cancel", "Zrušit",
                    "availability.start", "Začátek",
                    "availability.end", "Konec",
                    "availability.priority", "Priorita (1–5)",
                    "availability.windowRequired", "Vyberte začátek a konec rozsahu.",
                    "availability.noFreeSlots", "Ve zvoleném rozsahu nebyly nalezeny žádné volné časové úseky.",
                    "availability.parsed", "Načteno %d obsazených událostí, vytvořeno %d volných časových úseků.",
                    "availability.parseFailed", "Nepodařilo se načíst soubor .ics.",
                    "availability.noSlots", "Přidejte alespoň jeden časový úsek.",
                    "availability.invalidSlot", "Každý časový úsek musí mít platný začátek a konec.",
                    "availability.saveFailed", "Nepodařilo se uložit časové úseky.",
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

    static Set<String> translationKeys(String languageCode) {
        return TEXT.getOrDefault(languageCode, TEXT.get("sk")).keySet();
    }

    public static String systemLanguageCode() {
        return defaultLanguageCode(Locale.getDefault());
    }

    public static String defaultLanguageCode(Locale locale) {
        String languageCode = locale == null ? "" : locale.getLanguage().toLowerCase(Locale.ROOT);
        return switch (languageCode) {
            case "sk", "en", "de", "cs" -> languageCode;
            default -> "sk";
        };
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
            if (translations.putIfAbsent(values[i], values[i + 1]) != null) {
                throw new IllegalArgumentException("Duplicate translation key: " + values[i]);
            }
        }
        return Map.copyOf(translations);
    }
}