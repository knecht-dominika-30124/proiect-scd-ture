package tura.schedule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/schedule")
public class ScheduleController {

    @Autowired
    private ScheduleService scheduleService;

    @GetMapping
    public List<Schedule> getAll() {
        return scheduleService.findAll();
    }

    @GetMapping("/{id}")
    public Schedule getById(@PathVariable Integer id) {
        return scheduleService.findById(id);
    }

    /** ex: /schedule/month?date=2027-01-15 → programul pentru ianuarie 2027 */
    @GetMapping("/month")
    public Schedule getByMonth(@RequestParam LocalDate date) {
        return scheduleService.findByMonth(date);
    }

    @PostMapping
    public Schedule create(@RequestBody Schedule schedule) {
        return scheduleService.create(schedule);
    }

    @PutMapping("/{id}/publish")
    public Schedule publish(@PathVariable Integer id) {
        return scheduleService.publish(id);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Integer id) {
        scheduleService.delete(id);
    }
}