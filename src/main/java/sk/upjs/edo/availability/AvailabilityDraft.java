package sk.upjs.edo.availability;

import java.time.LocalDateTime;

public class AvailabilityDraft {

    private LocalDateTime start;
    private LocalDateTime end;
    private int priority; // 1..5

    public AvailabilityDraft(LocalDateTime start, LocalDateTime end, int priority) {
        this.start = start;
        this.end = end;
        this.priority = priority;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public void setStart(LocalDateTime start) {
        this.start = start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public void setEnd(LocalDateTime end) {
        this.end = end;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }
}
