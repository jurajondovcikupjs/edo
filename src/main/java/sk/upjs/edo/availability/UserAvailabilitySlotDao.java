package sk.upjs.edo.availability;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

public interface UserAvailabilitySlotDao {

    UserAvailabilitySlot create(UserAvailabilitySlot slot) throws NotFoundException, BadRequestException;

    UserAvailabilitySlot update(UserAvailabilitySlot slot) throws BadRequestException, NotFoundException;

    UserAvailabilitySlot findById(Long id) throws NotFoundException;

    List<UserAvailabilitySlot> findAll();

    List<UserAvailabilitySlot> findByUserId(Long userId);

    int deleteById(Long id) throws NotFoundException;
}