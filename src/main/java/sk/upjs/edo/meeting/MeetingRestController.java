package sk.upjs.edo.meeting;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.List;

@RestController
public class MeetingRestController {

    private final MeetingDao meetingDao = Factory.INSTANCE.getMeetingDao();

    @GetMapping("/meeting/find-all")
    public List<Meeting> findAll() {
        return meetingDao.findAll();
    }

    @GetMapping("/meeting/find-by-id/{id}")
    public Meeting findById(@PathVariable Long id) throws NotFoundException {
        return meetingDao.findById(id);
    }

    @PostMapping("/meeting/create")
    @ResponseStatus(HttpStatus.CREATED)
    public Meeting create(@RequestBody Meeting meeting) throws NotFoundException, BadRequestException {
        return meetingDao.create(meeting);
    }

    @PutMapping("/meeting/update")
    public Meeting update(@RequestBody Meeting meeting) throws NotFoundException, BadRequestException {
        return meetingDao.update(meeting);
    }

    @PostMapping("/meeting/delete/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable Long id) throws NotFoundException {
        meetingDao.deleteById(id);
    }
}
