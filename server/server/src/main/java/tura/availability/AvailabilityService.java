package tura.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tura.availability.Availability;
import tura.availability.AvailabilityRepository;
import tura.common.WorkCalendar;
import tura.employee.Employee;
import tura.employee.EmployeeRepository;
import tura.employee.EmployeeService;
import tura.timeoff.TimeOffRepository;
import tura.timeoff.TimeOffStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

@Service
public class ShiftAssignmentService {

    /** limita legală de ore pe săptămână (inclusiv ore suplimentare) */
    public static final int MAX_HOURS_PER_WEEK = 48;

    @Autowired private ShiftAssignmentRepository assignmentRepository;
    @Autowired private ShiftService shiftService;
    @Autowired private EmployeeService employeeService;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private AvailabilityRepository availabilityRepository;
    @Autowired private TimeOffRepository timeOffRepository;

    /** Orele unui angajat într-o lună, comparate cu norma lui. */
    public record MonthSummary(Integer employeeId, String employee, String position, Integer hoursPerDay,
                               LocalDate monthStart, double hours, int target, List<Shift> shifts) {}

    // ---------- citire ----------

    public List<ShiftAssignment> findByShift(Integer shiftId) {
        shiftService.findById(shiftId);
        return assignmentRepository.findByShiftId(shiftId);
    }

    public List<ShiftAssignment> findBySchedule(Integer scheduleId) {
        return assignmentRepository.findByShiftScheduleId(scheduleId);
    }

    /** Cine poate fi pus în tură: preferințe (custom query) + toate celelalte reguli. */
    public List<Employee> findAvailableForShift(Integer shiftId) {
        Shift shift = shiftService.findById(shiftId);
        return availabilityRepository.findAvailableFor(shift.getDate(), shift.getStartTime(), shift.getEndTime())
                .stream()
                .filter(e -> problemFor(e, shift) == null)
                .toList();
    }

    public MonthSummary monthSummary(Integer employeeId, LocalDate anyDay) {
        return monthSummary(employeeService.findById(employeeId), YearMonth.from(anyDay));
    }

    /** Rezumatul lunii pentru toți angajații (pentru pagina managerului). */
    public List<MonthSummary> monthSummaryAll(LocalDate anyDay) {
        YearMonth month = YearMonth.from(anyDay);
        return employeeRepository.findAll().stream()
                .map(e -> monthSummary(e, month))
                .toList();
    }

    /** Turele publicate ale unui angajat într-o perioadă (calendarul angajatului, aplicația mobilă). */
    public List<Shift> publishedShiftsForEmployee(Integer employeeId, LocalDate from, LocalDate to) {
        employeeService.findById(employeeId);
        return assignmentRepository
                .findForEmployeeBetweenWithStatus(employeeId, from, to, ScheduleStatus.PUBLISHED)
                .stream()
                .map(ShiftAssignment::getShift)
                .toList();
    }

    // ---------- modificări ----------

    public ShiftAssignment assign(Integer shiftId, Integer employeeId) {
        Shift shift = shiftService.findById(shiftId);
        Employee employee = employeeService.findById(employeeId);

        long alreadyAssigned = assignmentRepository.countByShiftId(shiftId);
        if (alreadyAssigned >= shift.getRequiredStaff()) {
            throw badRequest("Tura este deja completă (" + alreadyAssigned + "/" + shift.getRequiredStaff() + ")");
        }

        String problem = problemFor(employee, shift);
        if (problem != null) {
            throw badRequest(employee.getName() + " nu poate fi pus(ă) în această tură: " + problem);
        }

        ShiftAssignment assignment = new ShiftAssignment();
        assignment.setShift(shift);
        assignment.setEmployee(employee);
        return assignmentRepository.save(assignment);
    }

    public void unassign(Integer assignmentId) {
        if (!assignmentRepository.existsById(assignmentId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Alocarea nu există");
        }
        assignmentRepository.deleteById(assignmentId);
    }

    // ---------- regulile ----------

    /**
     * TOATE regulile pentru un angajat și o tură, într-un singur loc.
     * Întoarce null dacă angajatul poate fi pus în tură, altfel motivul.
     */
    public String problemFor(Employee employee, Shift shift) {
        LocalDate date = shift.getDate();

        // 1. nu de două ori în aceeași tură
        if (assignmentRepository.existsByShiftIdAndEmployeeId(shift.getId(), employee.getId())) {
            return "este deja în această tură";
        }

        // 2. preferința din ziua respectivă
        String preference = checkPreference(employee, shift);
        if (preference != null) {
            return preference;
        }

        // 3. concediu aprobat
        if (timeOffRepository.hasTimeOffOn(employee.getId(), date, TimeOffStatus.APPROVED)) {
            return "are concediu aprobat pe " + date;
        }

        // 4. o singură tură pe zi
        List<Shift> sameDay = shiftsBetween(employee.getId(), date, date);
        if (!sameDay.isEmpty()) {
            Shift other = sameDay.get(0);
            return "lucrează deja pe " + date + " (" + other.getStartTime() + "–" + other.getEndTime() + ")";
        }

        // 5. norma lunară
        MonthSummary month = monthSummary(employee, YearMonth.from(date));
        double monthTotal = month.hours() + shift.getHours();
        if (monthTotal > month.target()) {
            return "ar ajunge la " + monthTotal + "h, peste norma lunară de " + month.target() + "h";
        }

        // 6. maxim 48 de ore pe săptămână
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        double weekTotal = shiftsBetween(employee.getId(), monday, monday.plusDays(6)).stream()
                .mapToDouble(Shift::getHours).sum() + shift.getHours();
        if (weekTotal > MAX_HOURS_PER_WEEK) {
            return "ar ajunge la " + weekTotal + "h în săptămâna aceasta (maxim " + MAX_HOURS_PER_WEEK + "h)";
        }

        return null;
    }

    private String checkPreference(Employee employee, Shift shift) {
        Optional<Availability> preference =
                availabilityRepository.findByEmployeeIdAndDate(employee.getId(), shift.getDate());
        if (preference.isEmpty()) {
            return null; // nicio preferință = poate lucra oricând
        }
        Availability p = preference.get();
        if (!p.isAvailable()) {
            return "și-a cerut zi liberă pe " + shift.getDate();
        }
        if (p.getFromTime() != null && p.getFromTime().isAfter(shift.getStartTime())) {
            return "pe " + shift.getDate() + " poate lucra doar de la " + p.getFromTime();
        }
        if (p.getToTime() != null && p.getToTime().isBefore(shift.getEndTime())) {
            return "pe " + shift.getDate() + " poate lucra doar până la " + p.getToTime();
        }
        return null;
    }

    // ---------- ajutătoare ----------

    private MonthSummary monthSummary(Employee employee, YearMonth month) {
        List<Shift> shifts = shiftsBetween(employee.getId(), month.atDay(1), month.atEndOfMonth());
        double hours = shifts.stream().mapToDouble(Shift::getHours).sum();
        return new MonthSummary(employee.getId(), employee.getName(), employee.getPosition(),
                employee.getHoursPerDay(), month.atDay(1), hours,
                WorkCalendar.monthlyTarget(employee, month), shifts);
    }

    private List<Shift> shiftsBetween(Integer employeeId, LocalDate from, LocalDate to) {
        return assignmentRepository.findForEmployeeBetween(employeeId, from, to).stream()
                .map(ShiftAssignment::getShift)
                .toList();
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}