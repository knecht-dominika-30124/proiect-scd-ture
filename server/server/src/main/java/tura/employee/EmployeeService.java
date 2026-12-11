package tura.employee;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EmployeeService {

    /** normele permise în contract, în ore pe zi */
    public static final List<Integer> ALLOWED_NORMS = List.of(4, 6, 7, 8);

    @Autowired
    private EmployeeRepository employeeRepository;

    public List<Employee> findAll() {
        return employeeRepository.findAll();
    }

    public Employee findById(Integer id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Angajatul nu există"));
    }

    public Employee create(Employee employee) {
        employee.setId(null);
        validate(employee);
        return employeeRepository.save(employee);
    }

    public Employee update(Integer id, Employee employee) {
        findById(id);
        employee.setId(id);
        validate(employee);
        return employeeRepository.save(employee);
    }

    public void delete(Integer id) {
        findById(id);
        employeeRepository.deleteById(id);
    }

    private void validate(Employee e) {
        if (e.getName() == null || e.getName().isBlank()) {
            throw badRequest("Numele este obligatoriu");
        }
        if (e.getRole() == null) {
            e.setRole(Role.STAFF);
        }
        if (e.getHoursPerDay() == null || !ALLOWED_NORMS.contains(e.getHoursPerDay())) {
            throw badRequest("Norma trebuie să fie de 4, 6, 7 sau 8 ore pe zi");
        }
        if (e.getEmail() != null) {
            boolean taken = (e.getId() == null)
                    ? employeeRepository.existsByEmail(e.getEmail())
                    : employeeRepository.existsByEmailAndIdNot(e.getEmail(), e.getId());
            if (taken) {
                throw badRequest("Emailul " + e.getEmail() + " este deja folosit");
            }
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}