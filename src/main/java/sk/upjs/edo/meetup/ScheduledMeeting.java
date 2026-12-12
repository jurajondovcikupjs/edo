package sk.upjs.edo.meetup;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

public record ScheduledMeeting(
        Long meetup_id,
        Long requester_id,
        Long invitee_id,
        Long requester_availability_slot_id,
        Long invitee_availability_slot_id,
        Long requester_availability_meeting_id,
        Long invitee_availability_meeting_id,
        Integer requester_priority,
        Integer invitee_priority,
        String requester_source,
        String invitee_source,
        LocalDateTime start_time,
        int duration_minutes,
        String status,
        LocalDateTime created_at,
        String requester_username,
        String invitee_username
) {
    public static ScheduledMeeting fromResultSet(ResultSet rs) throws SQLException {
        return new ScheduledMeeting(
                rs.getLong("meetup_id"),
                rs.getLong("requester_id"),
                rs.getLong("invitee_id"),
                nullableLong(rs, "requester_availability_slot_id"),
                nullableLong(rs, "invitee_availability_slot_id"),
                nullableLong(rs, "requester_availability_meeting_id"),
                nullableLong(rs, "invitee_availability_meeting_id"),
                nullableInt(rs, "requester_priority"),
                nullableInt(rs, "invitee_priority"),
                rs.getString("requester_source"),
                rs.getString("invitee_source"),
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getInt("duration_minutes"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getString("requester_username"),
                rs.getString("invitee_username")
        );
    }

    private static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    public LocalDateTime end_time() {
        return start_time.plusMinutes(duration_minutes);
    }
}