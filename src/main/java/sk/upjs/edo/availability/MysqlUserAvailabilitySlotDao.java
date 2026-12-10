package sk.upjs.edo.availability;

import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;

public class MysqlUserAvailabilitySlotDao implements UserAvailabilitySlotDao {

    private final JdbcOperations jdbcOperations;
    private final RowMapper<UserAvailabilitySlot> rowMapper =
            (rs, rowNum) -> UserAvailabilitySlot.fromResultSet(rs, "");

    public MysqlUserAvailabilitySlotDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public UserAvailabilitySlot create(UserAvailabilitySlot slot) throws NotFoundException, BadRequestException {
        if (slot == null) {
            throw new BadRequestException("Availability slot cannot be null");
        }

        if (slot.slot_id() != null && !slot.slot_id().equals(0L)) {
            throw new BadRequestException("Created availability slot cannot have slot_id");
        }

        var query = """
                INSERT INTO user_availability_slots
                 (user_id, meeting_id, start_time, end_time, priority, source)
                 VALUES
                 (?,?,?,?,?,?)
               """;

        var keyHolder = new GeneratedKeyHolder();
        this.jdbcOperations.update(conn -> {
            var ps = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, slot.user_id());
            ps.setLong(2, slot.meeting_id());
            ps.setTimestamp(3, Timestamp.valueOf(slot.start_time()));
            ps.setTimestamp(4, Timestamp.valueOf(slot.end_time()));
            ps.setInt(5, slot.priority());
            ps.setString(6, slot.source());
            return ps;
        }, keyHolder);

        Long newSlotId = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return this.findById(newSlotId);
    }

    @Override
    public UserAvailabilitySlot update(UserAvailabilitySlot slot) throws BadRequestException, NotFoundException {
        if (slot == null) {
            throw new BadRequestException("Updated availability slot cannot be null");
        }

        if (slot.slot_id() == null || slot.slot_id().equals(0L)) {
            throw new BadRequestException("Updated availability slot must have a slot_id");
        }

        var query = """
                UPDATE user_availability_slots
                 SET user_id = ?,
                     meeting_id = ?,
                     start_time = ?,
                     end_time = ?,
                     priority = ?,
                     source = ?
                 WHERE slot_id = ?
                """;
        this.jdbcOperations.update(
                query,
                slot.user_id(),
                slot.meeting_id(),
                Timestamp.valueOf(slot.start_time()),
                Timestamp.valueOf(slot.end_time()),
                slot.priority(),
                slot.source(),
                slot.slot_id()
        );

        return this.findById(slot.slot_id());
    }

    @Override
    public UserAvailabilitySlot findById(Long id) throws NotFoundException {
        var query = """
                SELECT slot_id, user_id, meeting_id, start_time, end_time, priority, source
                 FROM user_availability_slots
                 WHERE slot_id = ?
               """;
        try {
            return this.jdbcOperations.queryForObject(query, rowMapper, id);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException("Availability slot with id " + id + " not found");
        }
    }

    @Override
    public List<UserAvailabilitySlot> findAll() {
        var query = """
                SELECT slot_id, user_id, meeting_id, start_time, end_time, priority, source
                 FROM user_availability_slots
               """;
        return this.jdbcOperations.query(query, rowMapper);
    }

    @Override
    public List<UserAvailabilitySlot> findByUserId(Long userId) {
        var query = """
                SELECT slot_id, user_id, meeting_id, start_time, end_time, priority, source
                 FROM user_availability_slots
                 WHERE user_id = ?
                 ORDER BY start_time
               """;
        return this.jdbcOperations.query(query, rowMapper, userId);
    }

    @Override
    public int deleteById(Long id) throws NotFoundException {
        var query = """
                DELETE FROM user_availability_slots
                 WHERE slot_id = ?
               """;
        int rowsAffected = this.jdbcOperations.update(query, id);
        if (rowsAffected == 0) {
            throw new NotFoundException("Availability slot with id " + id + " not found");
        }
        return rowsAffected;
    }
}