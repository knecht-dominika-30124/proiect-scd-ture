package tura.schedule;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Programul unei luni. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Schedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** prima zi a lunii, ex: 2027-01-01 */
    @Column(nullable = false, unique = true)
    private LocalDate monthStart;

    @Enumerated(EnumType.STRING)
    private ScheduleStatus status;
}