package tura.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tura.employee.Employee;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/assignment")
public class ShiftAssignmentController {

    @Autowired
    private ShiftAssignmentService assignmentService;

    public record AssignRequest(Integer shiftId, Integer employeeId) {}

    @GetMapping("/shift/{shiftId}")
    public List<ShiftAssignment> getByShift(@PathVariable Integer shiftId) {
        return assignmentService.findByShift(shiftId);
    }

    @GetMapping("/schedule/{scheduleId}")
    public List<ShiftAssignment> getBySchedule(@PathVariable Integer scheduleId) {
        return assignmentService.findBySchedule(scheduleId);
    }

    @GetMapping("/shift/{shiftId}/available")
    public List<Employee> getAvailableForShift(@PathVariable Integer shiftId) {
        return assignmentService.findAvailableForShift(shiftId);
    }

    /** ex: /assignment/employee/3/month?date=2027-01-01 */
    @GetMapping("/employee/{employeeId}/month")
    public ShiftAssignmentService.MonthSummary getMonth(@PathVariable Integer employeeId,
                                                        @RequestParam LocalDate date) {
        return assignmentService.monthSummary(employeeId, date);
    }

    /** ex: /assignment/month-summary?date=2027-01-01 → orele tuturor față de normă */
    @GetMapping("/month-summary")
    public List<ShiftAssignmentService.MonthSummary> getMonthSummary(@RequestParam LocalDate date) {
        return assignmentService.monthSummaryAll(date);
    }

    @GetMapping("/employee/{employeeId}/shifts")
    public List<Shift> getPublishedShifts(@PathVariable Integer employeeId,
                                          @RequestParam LocalDate from,
                                          @RequestParam LocalDate to) {
        return assignmentService.publishedShiftsForEmployee(employeeId, from, to);
    }

    @PostMapping
    public ShiftAssignment assign(@RequestBody AssignRequest request) {
        return assignmentService.assign(request.shiftId(), request.employeeId());
    }

    @DeleteMapping("/{id}")
    public void unassign(@PathVariable Integer id) {
        assignmentService.unassign(id);
    }
}