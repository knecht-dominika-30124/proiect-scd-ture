package tura.common;

import tura.employee.Employee;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Set;

/** Reguli de calendar: programul magazinului, sărbătorile și norma lunară. */
public final class WorkCalendar {

    private WorkCalendar() {
    }

    /** programul magazinului: L–D */
    public static final LocalTime STORE_OPENS = LocalTime.of(10, 0);
    public static final LocalTime STORE_CLOSES = LocalTime.of(22, 0);

    /**
     * Sărbătorile legale cu dată fixă (lună, zi).
     * Paștele și Rusaliile se mută în fiecare an, așa că nu sunt incluse aici.
     */
    private static final Set<MonthDay> FIXED_HOLIDAYS = Set.of(
            MonthDay.of(1, 1), MonthDay.of(1, 2),    // Anul Nou
            MonthDay.of(1, 6), MonthDay.of(1, 7),    // Boboteaza, Sf. Ioan
            MonthDay.of(1, 24),                      // Unirea Principatelor
            MonthDay.of(5, 1),                       // Ziua Muncii
            MonthDay.of(6, 1),                       // Ziua Copilului
            MonthDay.of(8, 15),                      // Adormirea Maicii Domnului
            MonthDay.of(11, 30), MonthDay.of(12, 1), // Sf. Andrei, Ziua Națională
            MonthDay.of(12, 25), MonthDay.of(12, 26) // Crăciunul
    );

    public static boolean isHoliday(LocalDate date) {
        return FIXED_HOLIDAYS.contains(MonthDay.from(date));
    }

    /** zilele lucrătoare ale lunii: luni–vineri, fără sărbători */
    public static int workingDays(YearMonth month) {
        int count = 0;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            DayOfWeek dow = date.getDayOfWeek();
            boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
            if (!weekend && !isHoliday(date)) {
                count++;
            }
        }
        return count;
    }

    /** norma lunară = ore pe zi din contract × zile lucrătoare */
    public static int monthlyTarget(Employee employee, YearMonth month) {
        int hoursPerDay = employee.getHoursPerDay() == null ? 8 : employee.getHoursPerDay();
        return hoursPerDay * workingDays(month);
    }

    /** ex: "ianuarie 2027" */
    public static String monthName(YearMonth month) {
        return month.getMonth().getDisplayName(TextStyle.FULL, Locale.of("ro", "RO")) + " " + month.getYear();
    }
}