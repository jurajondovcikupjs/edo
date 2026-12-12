package sk.upjs.edo.availability;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import sk.upjs.edo.settings.SettingsPresentation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public final class AvailabilitySlotEditorDialog {

    private AvailabilitySlotEditorDialog() {
    }

    public static Optional<AvailabilityDraft> show(Node owner, String languageCode, AvailabilityDraft existingSlot,
                                                   LocalDate defaultDate, LocalDate windowStart,
                                                   LocalDate windowEnd) {
        LocalDate baseDate = defaultDate == null ? LocalDate.now() : defaultDate;
        LocalDateTime initialStart = existingSlot == null ? baseDate.atTime(9, 0) : existingSlot.getStart();
        LocalDateTime initialEnd = existingSlot == null ? baseDate.atTime(10, 0) : existingSlot.getEnd();
        DatePicker startDate = new DatePicker(initialStart.toLocalDate());
        DatePicker endDate = new DatePicker(initialEnd.toLocalDate());
        TextField startTime = new TextField(initialStart.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        TextField endTime = new TextField(initialEnd.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        Spinner<Integer> priority = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                1, 5, existingSlot == null ? 3 : clampPriority(existingSlot.getPriority())));
        Label validationLabel = new Label();
        validationLabel.getStyleClass().add("status-label");
        validationLabel.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label(SettingsPresentation.text(languageCode, "availability.startDate")), startDate);
        form.addRow(1, new Label(SettingsPresentation.text(languageCode, "availability.startTime")), startTime);
        form.addRow(2, new Label(SettingsPresentation.text(languageCode, "availability.endDate")), endDate);
        form.addRow(3, new Label(SettingsPresentation.text(languageCode, "availability.endTime")), endTime);
        form.addRow(4, new Label(SettingsPresentation.text(languageCode, "availability.priority")), priority);
        GridPane.setColumnSpan(validationLabel, 2);
        form.add(validationLabel, 0, 5);

        Dialog<AvailabilityDraft> dialog = new Dialog<>();
        String titleKey = existingSlot == null ? "availability.addTitle" : "availability.editTitle";
        String actionKey = existingSlot == null ? "availability.add" : "availability.edit";
        dialog.setTitle(SettingsPresentation.text(languageCode, titleKey));
        dialog.setHeaderText(SettingsPresentation.text(languageCode, titleKey));
        Scene ownerScene = owner == null ? null : owner.getScene();
        if (ownerScene != null) {
            if (ownerScene.getWindow() != null) {
                dialog.initOwner(ownerScene.getWindow());
            }
            dialog.getDialogPane().getStyleClass().addAll(ownerScene.getRoot().getStyleClass());
            dialog.getDialogPane().getStylesheets().setAll(ownerScene.getStylesheets());
        }
        ButtonType actionButtonType = new ButtonType(
                SettingsPresentation.text(languageCode, actionKey), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType(
                SettingsPresentation.text(languageCode, "availability.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(actionButtonType, cancelButtonType);
        dialog.getDialogPane().setContent(form);

        AvailabilityDraft[] result = new AvailabilityDraft[1];
        Button actionButton = (Button) dialog.getDialogPane().lookupButton(actionButtonType);
        actionButton.getStyleClass().add("primary");
        ((Button) dialog.getDialogPane().lookupButton(cancelButtonType)).getStyleClass().add("secondary");
        actionButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                LocalDate startDay = startDate.getValue();
                LocalDate endDay = endDate.getValue();
                if (startDay == null || endDay == null) {
                    throw new IllegalArgumentException();
                }
                LocalDateTime start = LocalDateTime.of(startDay, LocalTime.parse(startTime.getText().trim()));
                LocalDateTime end = LocalDateTime.of(endDay, LocalTime.parse(endTime.getText().trim()));
                if (!end.isAfter(start)) {
                    validationLabel.setText(SettingsPresentation.text(languageCode, "availability.invalidSlot"));
                    event.consume();
                    return;
                }
                if (windowStart != null && windowEnd != null
                        && (startDay.isBefore(windowStart) || endDay.isAfter(windowEnd))) {
                    validationLabel.setText(SettingsPresentation.text(languageCode, "availability.customOutsideRange"));
                    event.consume();
                    return;
                }
                result[0] = new AvailabilityDraft(start, end, priority.getValue());
                validationLabel.setText("");
            } catch (DateTimeParseException | IllegalArgumentException e) {
                validationLabel.setText(SettingsPresentation.text(languageCode, "availability.invalidSlotTime"));
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == actionButtonType ? result[0] : null);
        return dialog.showAndWait();
    }

    private static int clampPriority(int priority) {
        return Math.max(1, Math.min(5, priority));
    }
}