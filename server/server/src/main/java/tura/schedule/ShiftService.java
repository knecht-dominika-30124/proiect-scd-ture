package tura.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tura.common.WorkCalendar;

import java.time.LocalDate;
import java.util.List;

@Service
public class ShiftService {

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private ScheduleService scheduleService;

    public List<Shift> findBySchedule(Integer scheduleId) {
        scheduleService.findById(scheduleId);
        return shiftRepository.findByScheduleIdOrderByDateAscStartTimeAsc(scheduleId);
    }

    public List<Shift> findBetween(LocalDate from, LocalDate to) {
        return shiftRepository.findByDateBetweenOrderByDateAscStartTimeAsc(from, to);
    }

    public Shift findById(Integer id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tura nu există"));
    }

    public Shift create(Shift shift) {
        shift.setId(null);
        validate(shift);
        return shiftRepository.save(shift);
    }

    public Shift update(Integer id, Shift shift) {
        findById(id);
        shift.setId(id);
        validate(shift);
        return shiftRepository.save(shift);
    }

    public void delete(Integer id) {
        findById(id);
        shiftRepository.deleteById(id);
    }

    private void validate(Shift shift) {
        // 1. programul trebuie să existe
        if (shift.getSchedule() == null || shift.getSchedule().getId() == null) {
            throw badRequest("Lipsește programul");
        }
        Schedule schedule = scheduleService.findById(shift.getSchedule().getId());
        shift.setSchedule(schedule);

        // 2. data și orele sunt obligatorii
        if (shift.getDate() == null || shift.getStartTime() == null || shift.getEndTime() == null) {
            throw badRequest("Completați data, ora de început și ora de final");
        }

        // 3. tura trebuie să fie în luna programului
        LocalDate first = schedule.getMonthStart();
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        if (shift.getDate().isBefore(first) || shift.getDate().isAfter(last)) {
            throw badRequest("Data trebuie să fie între " + first + " și " + last);
        }

        // 4. ora de final după ora de început
        if (!shift.getEndTime().isAfter(shift.getStartTime())) {
            throw badRequest("Ora de final trebuie să fie după ora de început");
        }

        // 5. în programul magazinului
        if (shift.getStartTime().isBefore(WorkCalendar.STORE_OPENS)
                || shift.getEndTime().isAfter(WorkCalendar.STORE_CLOSES)) {
            throw badRequest("Tura trebuie să fie în programul magazinului ("
                    + WorkCalendar.STORE_OPENS + "–" + WorkCalendar.STORE_CLOSES + ")");
        }

        // 6. măcar o persoană pe tură
        if (shift.getRequiredStaff() == null || shift.getRequiredStaff() < 1) {
            shift.setRequiredStaff(1);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}