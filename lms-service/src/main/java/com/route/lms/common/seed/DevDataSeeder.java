package com.route.lms.common.seed;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.course.service.TagService;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Sample data for the dev profile only. Every sample account has the password "Password123". */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder {

    static final String PASSWORD = "Password123";

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final CohortRepository cohortRepository;
    private final TagService tagService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;
    private final Clock clock;

    @PostConstruct
    void seed() {
        if (userRepository.count() > 0) {
            log.info("Sample data skipped: the database already has users");
            return;
        }
        // @Transactional does not work on a @PostConstruct method, so the transaction is started by hand
        transaction.executeWithoutResult(status -> insertAll());
        log.info("Sample data created. The sample accounts are listed in the README.");
    }

    private void insertAll() {
        String hash = passwordEncoder.encode(PASSWORD);
        user("Admin User", "admin@route.com", hash, Role.ADMIN);
        User omar = user("Omar Hany", "omar@route.com", hash, Role.INSTRUCTOR);
        User sara = user("Sara Nabil", "sara@route.com", hash, Role.INSTRUCTOR);
        List.of("Mona Adel", "Ali Samir", "Nour Tarek", "Youssef Magdy", "Hana Fathy")
                .forEach(name -> user(name, name.split(" ")[0].toLowerCase() + "@student.com", hash, Role.STUDENT));

        Course java = course("Java Basics", "The Java language from zero.", CourseLevel.BEGINNER, omar, null,
                List.of("java"));
        lesson(java, 1, "Variables", "A variable is a named box that stores a value. "
                + "In Java every variable has a type, for example int age = 20;");
        lesson(java, 2, "Conditions", "An if statement runs code only when a condition is true. "
                + "Use else for the other case.");
        lesson(java, 3, "Loops", "A for loop repeats code a known number of times. "
                + "A while loop repeats while a condition is true.");

        Course sql = course("SQL Fundamentals", "Ask questions to a relational database.", CourseLevel.BEGINNER, sara,
                null, List.of("database", "sql"));
        lesson(sql, 1, "SELECT", "SELECT reads rows from a table. WHERE keeps only the rows that match a condition.");
        lesson(sql, 2, "JOIN", "JOIN combines rows of two tables using a related column, usually a foreign key.");
        lesson(sql, 3, "GROUP BY", "GROUP BY puts rows into groups. HAVING filters the groups after counting.");

        Course spring = course("Spring Boot", "Build REST APIs with Spring Boot.", CourseLevel.INTERMEDIATE, omar,
                java, List.of("java", "spring"));
        lesson(spring, 1, "What is REST?", "REST is a style for web APIs. "
                + "GET reads data, POST creates it, PUT replaces it and DELETE removes it.");
        lesson(spring, 2, "Dependency injection", "Spring creates the objects (beans) and passes them to the "
                + "constructors of the classes that need them.");
        lesson(spring, 3, "Transactions", "@Transactional makes a method all-or-nothing: "
                + "if it throws an exception, every database change is rolled back.");

        LocalDate start = LocalDate.now(clock).plusWeeks(2);
        cohortRepository.save(Cohort.builder().course(java).name("Java Basics - first cohort")
                .startDate(start).endDate(start.plusMonths(2)).capacity(30).status(CohortStatus.OPEN).build());
    }

    private User user(String name, String email, String hash, Role role) {
        return userRepository.save(User.builder().fullName(name).email(email).password(hash)
                .phone("01012345678").role(role).createdAt(LocalDateTime.now(clock)).build());
    }

    private Course course(String title, String description, CourseLevel level, User instructor, Course prerequisite,
                          List<String> tags) {
        LocalDateTime now = LocalDateTime.now(clock);
        return courseRepository.save(Course.builder().title(title).description(description).level(level)
                .status(CourseStatus.PUBLISHED).instructor(instructor).prerequisite(prerequisite)
                .tags(tagService.findOrCreate(tags)).createdAt(now).updatedAt(now).build());
    }

    private void lesson(Course course, int order, String title, String content) {
        lessonRepository.save(Lesson.builder().course(course).orderIndex(order).title(title).content(content)
                .durationMinutes(30).build());
    }
}
