package tura.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tura.common.WorkCalendar;
import tura.employee.Employee;
import tura.notification.NotificationService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScheduleService {

    @Autowired
    private ScheduleRepository scheduleRepository;

    @Autowired
    private ShiftAssignmentRepository assignmentRepository;

    @Autowired
    private NotificationService notificationService;

    public List<Schedule> findAll() {
        return scheduleRepository.findAllByOrderByMonthStartDesc();
    }

    public Schedule findById(Integer id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Programul nu există"));
    }

    /** Programul lunii în care se află data primită (orice zi din lună). */
    public Schedule findByMonth(LocalDate anyDay) {
        YearMonth month = YearMonth.from(anyDay);
        return scheduleRepository.findByMonthStart(month.atDay(1))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nu există program pentru " + WorkCalendar.monthName(month)));
    }

    public Schedule create(Schedule schedule) {
        if (schedule.getMonthStart() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lipsește luna");
        }
        YearMonth month = YearMonth.from(schedule.getMonthStart());
        if (scheduleRepository.existsByMonthStart(month.atDay(1))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Există deja un program pentru " + WorkCalendar.monthName(month));
        }
        schedule.setId(null);
        schedule.setMonthStart(month.atDay(1));
        schedule.setStatus(ScheduleStatus.DRAFT);
        return scheduleRepository.save(schedule);
    }

    public void delete(Integer id) {
        findById(id);
        scheduleRepository.deleteById(id);
    }

    /** Publică programul lunii: fiecare angajat primește o notificare cu turele și orele lui. */
    public Schedule publish(Integer id) {
        Schedule schedule = findById(id);
        if (schedule.getStatus() == ScheduleStatus.PUBLISHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Programul este deja publicat");
        }
        schedule.setStatus(ScheduleStatus.PUBLISHED);
        scheduleRepository.save(schedule);

        String monthName = WorkCalendar.monthName(YearMonth.from(schedule.getMonthStart()));

        Map<Employee, List<Shift>> shiftsByEmployee = new HashMap<>();
        for (ShiftAssignment sa : assignmentRepository.findByShiftScheduleId(id)) {
            shiftsByEmployee.computeIfAbsent(sa.getEmployee(), e -> new ArrayList<>()).add(sa.getShift());
        }
        for (Map.Entry<Employee, List<Shift>> entry : shiftsByEmployee.entrySet()) {
            List<Shift> shifts = entry.getValue();
            double hours = shifts.stream().mapToDouble(Shift::getHours).sum();
            notificationService.send(entry.getKey(), "Programul pentru " + monthName
                    + " a fost publicat: ai " + shifts.size() + " ture (" + hours + " ore).");
        }
        return schedule;
    }
}