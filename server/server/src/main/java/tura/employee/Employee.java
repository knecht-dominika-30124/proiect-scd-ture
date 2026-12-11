package tura.employee;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String name;

    @Column(unique = true)
    private String email;

    /** ex: manager magazin, visual merchandiser, vânzător, casier */
    private String position;

    @Enumerated(EnumType.STRING)
    private Role role;

    /** norma din contract, în ore pe zi: 4, 6, 7 sau 8 */
    private Integer hoursPerDay;
}