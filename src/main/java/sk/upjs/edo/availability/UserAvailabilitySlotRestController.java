package sk.upjs.edo.availability;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

@RestController
public class UserAvailabilitySlotRestController {

    private final UserAvailabilitySlotDao slotDao = Factory.INSTANCE.getUserAvailabilitySlotDao();

    @GetMapping("/availability-slots/find-all")
    public List<UserAvailabilitySlot> findAll() {
        return slotDao.findAll();
    }

    @GetMapping("/availability-slots/find-by-id/{id}")
    public UserAvailabilitySlot findById(@PathVariable Long id) throws NotFoundException {
        return slotDao.findById(id);
    }

    @PostMapping("/availability-slots/create")
    @ResponseStatus(HttpStatus.CREATED)
    public UserAvailabilitySlot create(@RequestBody UserAvailabilitySlot slot)
            throws NotFoundException, BadRequestException {
        validateSlot(slot);
        return slotDao.create(slot);
    }

    @PutMapping("/availability-slots/update")
    public UserAvailabilitySlot update(@RequestBody UserAvailabilitySlot slot)
            throws NotFoundException, BadRequestException {
        validateSlot(slot);
        return slotDao.update(slot);
    }

    @PostMapping("/availability-slots/delete/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) throws NotFoundException {
        slotDao.deleteById(id);
    }

    private void validateSlot(UserAvailabilitySlot slot) throws BadRequestException {
        if (slot == null) {
            throw new BadRequestException("Availability slot cannot be null");
        }
        if (slot.user_id() == null || slot.meeting_id() == null
                || slot.start_time() == null || slot.end_time() == null || slot.source() == null) {
            throw new BadRequestException("Availability slot is missing a required field");
        }
        if (!slot.source().equals("manual") && !slot.source().equals("ics_import")) {
            throw new BadRequestException("Availability slot source must be 'manual' or 'ics_import'");
        }
    }
}