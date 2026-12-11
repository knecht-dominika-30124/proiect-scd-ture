package tura.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tura.availability.Availability;
import tura.availability.AvailabilityRepository;
import tura.common.WorkCalendar;
import tura.employee.Employee;
import tura.employee.EmployeeRepository;
import tura.schedule.*;
import tura.timeoff.TimeOffRepository;
import tura.timeoff.TimeOffRequest;
import tura.timeoff.TimeOffStatus;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

@Component
public class ChatContextBuilder {

    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private AvailabilityRepository availabilityRepository;
    @Autowired private ScheduleRepository scheduleRepository;
    @Autowired private ShiftRepository shiftRepository;
    @Autowired private ShiftAssignmentRepository assignmentRepository;
    @Autowired private ShiftAssignmentService assignmentService;
    @Autowired private TimeOffRepository timeOffRepository;

    /** Contextul pentru AI: luna datei primite + detaliile săptămânii ei. */
    public String build(LocalDate anyDay) {
        YearMonth month = YearMonth.from(anyDay);
        String monthName = WorkCalendar.monthName(month);
        LocalDate monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        StringBuilder sb = new StringBuilder();

        sb.append("PROGRAMUL MAGAZINULUI: în fiecare zi, ").append(WorkCalendar.STORE_OPENS)
                .append("–").append(WorkCalendar.STORE_CLOSES).append(".\n");
        sb.append("LUNA: ").append(monthName).append(", ").append(WorkCalendar.workingDays(month))
                .append(" zile lucrătoare.\n\n");

        // 1. angajații: ore în lună față de normă + preferințele din săptămână
        sb.append("ANGAJAȚI (ore programate în ").append(monthName).append(" / norma lunară):\n");
        for (Employee e : employeeRepository.findAll()) {
            ShiftAssignmentService.MonthSummary summary = assignmentService.monthSummary(e.getId(), anyDay);
            sb.append("- ").append(e.getName()).append(" (").append(e.getPosition())
                    .append(", ").append(e.getHoursPerDay()).append("h/zi): ")
                    .append(summary.hours()).append("h / ").append(summary.target()).append("h")
                    .append(". Preferințe în săptămâna ").append(monday).append(" – ").append(sunday).append(": ");
            List<Availability> prefs =
                    availabilityRepository.findByEmployeeIdAndDateBetweenOrderByDate(e.getId(), monday, sunday);
            if (prefs.isEmpty()) {
                sb.append("poate lucra oricând");
            }
            for (Availability a : prefs) {
                sb.append(describe(a)).append("; ");
            }
            sb.append("\n");
        }

        // 2. concediile
        sb.append("\nCONCEDII APROBATE ÎN ").append(monthName.toUpperCase()).append(":\n");
        for (TimeOffRequest t : timeOffRepository.findByStatusOrderByStartDateAsc(TimeOffStatus.APPROVED)) {
            if (!t.getEndDate().isBefore(month.atDay(1)) && !t.getStartDate().isAfter(month.atEndOfMonth())) {
                sb.append("- ").append(t.getEmployee().getName()).append(": ")
                        .append(t.getStartDate()).append(" – ").append(t.getEndDate()).append("\n");
            }
        }
        sb.append("\nCERERI DE CONCEDIU ÎN AȘTEPTARE (de aprobat):\n");
        for (TimeOffRequest t : timeOffRepository.findByStatusOrderByStartDateAsc(TimeOffStatus.PENDING)) {
            sb.append("- ").append(t.getEmployee().getName()).append(": ")
                    .append(t.getStartDate()).append(" – ").append(t.getEndDate())
                    .append(t.getReason() != null ? " (" + t.getReason() + ")" : "").append("\n");
        }

        // 3. programul lunii și turele din săptămână
        Optional<Schedule> schedule = scheduleRepository.findByMonthStart(month.atDay(1));
        if (schedule.isEmpty()) {
            sb.append("\nPROGRAM: nu există încă un program pentru ").append(monthName).append(".\n");
            return sb.toString();
        }
        sb.append("\nPROGRAMUL PENTRU ").append(monthName.toUpperCase())
                .append(" (status: ").append(schedule.get().getStatus()).append("). Turele din săptămâna ")
                .append(monday).append(" – ").append(sunday).append(":\n");
        for (Shift s : shiftRepository.findByDateBetweenOrderByDateAscStartTimeAsc(monday, sunday)) {
            List<String> names = assignmentRepository.findByShiftId(s.getId()).stream()
                    .map(sa -> sa.getEmployee().getName())
                    .toList();
            sb.append("- ").append(dayRo(s.getDate().getDayOfWeek())).append(" ").append(s.getDate())
                    .append(", ").append(s.getStartTime()).append("–").append(s.getEndTime())
                    .append(": ").append(names.size()).append("/").append(s.getRequiredStaff()).append(" oameni");
            if (!names.isEmpty()) {
                sb.append(" (").append(String.join(", ", names)).append(")");
            }
            int missing = s.getRequiredStaff() - names.size();
            if (missing > 0) {
                List<String> candidates = assignmentService.findAvailableForShift(s.getId()).stream()
                        .map(Employee::getName)
                        .toList();
                sb.append(" → LIPSESC ").append(missing)
                        .append(". Pot fi puși (respectă toate regulile): ")
                        .append(candidates.isEmpty() ? "nimeni" : String.join(", ", candidates));
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String describe(Availability a) {
        String day = dayRo(a.getDate().getDayOfWeek()) + " " + a.getDate();
        if (!a.isAvailable()) {
            return day + ": zi liberă";
        }
        String text = day + ": doar";
        if (a.getFromTime() != null) text += " de la " + a.getFromTime();
        if (a.getToTime() != null) text += " până la " + a.getToTime();
        return text;
    }

    private String dayRo(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "luni";
            case TUESDAY -> "marți";
            case WEDNESDAY -> "miercuri";
            case THURSDAY -> "joi";
            case FRIDAY -> "vineri";
            case SATURDAY -> "sâmbătă";
            case SUNDAY -> "duminică";
        };
    }
}