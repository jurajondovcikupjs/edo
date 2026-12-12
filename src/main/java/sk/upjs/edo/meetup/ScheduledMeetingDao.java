package sk.upjs.edo.meetup;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduledMeetingDao {

    ScheduledMeeting request(long requesterId, long inviteeId, Long requesterSlotId, Long inviteeSlotId,
                             LocalDateTime startTime, int durationMinutes)
            throws BadRequestException, NotFoundException;

    ScheduledMeeting request(long requesterId, long inviteeId, LocalDateTime startTime, int durationMinutes)
            throws BadRequestException, NotFoundException;

    List<ScheduledMeeting> findForUser(long userId);

    ScheduledMeeting accept(long meetupId, long userId) throws BadRequestException, NotFoundException;

    ScheduledMeeting decline(long meetupId, long userId) throws BadRequestException, NotFoundException;

    ScheduledMeeting cancel(long meetupId, long userId) throws BadRequestException, NotFoundException;
}