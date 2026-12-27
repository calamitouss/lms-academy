package com.route.lms.common.seed;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.entity.LatePolicy;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.config.AppProperties;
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
import com.route.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

// adds the courses in resources/courses, titles that already exist are skipped
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseLibrary implements ApplicationRunner {

    static final List<String> FILES = List.of("java-basics", "sql-fundamentals", "git-and-github", "spring-boot");

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final CohortRepository cohortRepository;
    private final AssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final TagService tagService;
    private final UserService userService;
    private final ObjectMapper objectMapper;
    private final AppProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        User instructor = findOrCreateInstructor();
        if (instructor == null) {
            return;
        }
        for (String file : FILES) {
            CourseFile course = read(file);
            if (!courseRepository.existsByTitle(course.title())) {
                add(course, instructor);
                log.info("Added the course {}", course.title());
            }
        }
    }

    private User findOrCreateInstructor() {
        AppProperties.Instructor account = properties.instructor();
        if (!StringUtils.hasText(account.email())) {
            return null;
        }
        User user = userRepository.findByEmail(UserService.normalizeEmail(account.email())).orElse(null);
        if (user == null && StringUtils.hasText(account.password())) {
            return userService.create(account.name(), account.email(), account.password(), null, Role.INSTRUCTOR);
        }
        if (user == null || user.getRole() != Role.INSTRUCTOR) {
            log.warn("No courses added. INSTRUCTOR_EMAIL must be an instructor, or a new email with INSTRUCTOR_PASSWORD.");
            return null;
        }
        return user;
    }

    CourseFile read(String file) throws IOException {
        try (InputStream in = new ClassPathResource("courses/" + file + ".yml").getInputStream()) {
            return objectMapper.convertValue(new Yaml().load(in), CourseFile.class);
        }
    }

    private void add(CourseFile file, User instructor) {
        LocalDateTime now = LocalDateTime.now(clock);
        Course course = courseRepository.save(Course.builder()
                .title(file.title())
                .description(file.description())
                .level(file.level())
                .status(CourseStatus.PUBLISHED)
                .instructor(instructor)
                .prerequisite(file.prerequisite() == null ? null
                        : courseRepository.findByTitle(file.prerequisite()).orElseThrow())
                .tags(tagService.findOrCreate(file.tags()))
                .createdAt(now)
                .updatedAt(now)
                .build());

        int order = 1;
        for (LessonFile lesson : file.lessons()) {
            lessonRepository.save(Lesson.builder().course(course).orderIndex(order++).title(lesson.title())
                    .content(lesson.content()).durationMinutes(lesson.minutes()).build());
        }

        ClassFile first = file.firstClass();
        LocalDate start = LocalDate.now(clock).plusWeeks(first.startsInWeeks());
        Cohort cohort = cohortRepository.save(Cohort.builder().course(course).name(first.name())
                .startDate(start).endDate(start.plusWeeks(first.weeks())).capacity(first.capacity())
                .status(CohortStatus.OPEN).build());
        for (AssignmentFile task : first.assignments()) {
            assignmentRepository.save(Assignment.builder()
                    .cohort(cohort)
                    .title(task.title())
                    .description(task.description())
                    .maxScore(task.maxScore())
                    .dueAt(start.plusWeeks(task.week()).atTime(LocalTime.of(20, 0)))
                    .latePolicy(task.penaltyPercent() == null ? LatePolicy.REJECT_LATE : LatePolicy.FIXED_PENALTY)
                    .penaltyPercent(task.penaltyPercent())
                    .build());
        }
    }


    record CourseFile(String title, CourseLevel level, String description, String prerequisite, List<String> tags,
                      List<LessonFile> lessons, @JsonProperty("class") ClassFile firstClass) {
    }

    record LessonFile(String title, int minutes, String content) {
    }

    // weeks after the day the course is added
    record ClassFile(String name, int startsInWeeks, int weeks, int capacity, List<AssignmentFile> assignments) {
    }

    record AssignmentFile(String title, int week, int maxScore, Integer penaltyPercent, String description) {
    }
}
