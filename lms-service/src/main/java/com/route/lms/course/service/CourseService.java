package com.route.lms.course.service;

import com.route.lms.common.config.CacheConfig;
import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.CourseFilters;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final UserRepository userRepository;
    private final TagService tagService;
    private final CourseCacheService courseCache;
    private final Clock clock;

    @Transactional
    public CourseDetailsResponse create(CourseRequest request, AuthUser user) {
        if (courseRepository.existsByTitle(request.title())) {
            throw titleExists();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Course course = courseRepository.save(Course.builder()
                .title(request.title())
                .description(request.description())
                .level(request.level())
                .status(CourseStatus.DRAFT)
                .instructor(chooseInstructor(request, user))
                .prerequisite(findPrerequisite(request.prerequisiteId(), null))
                .tags(tagService.findOrCreate(request.tags()))
                .createdAt(now)
                .updatedAt(now)
                .build());
        return CourseDetailsResponse.from(course);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseDetailsResponse update(Long id, CourseRequest request, AuthUser user) {
        Course course = findManagedBy(id, user);
        requireNotArchived(course);
        if (courseRepository.existsByTitleAndIdNot(request.title(), id)) {
            throw titleExists();
        }
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setLevel(request.level());
        course.setPrerequisite(findPrerequisite(request.prerequisiteId(), id));
        course.setTags(tagService.findOrCreate(request.tags()));
        course.setUpdatedAt(LocalDateTime.now(clock));
        return CourseDetailsResponse.from(course);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public LessonResponse addLesson(Long id, LessonRequest request, AuthUser user) {
        Course course = findManagedBy(id, user);
        requireNotArchived(course);
        if (lessonRepository.existsByCourseIdAndOrderIndex(id, request.orderIndex())) {
            throw duplicateOrder(request.orderIndex());
        }
        course.setUpdatedAt(LocalDateTime.now(clock));
        return LessonResponse.from(lessonRepository.save(Lesson.builder()
                .course(course)
                .title(request.title())
                .content(request.content())
                .orderIndex(request.orderIndex())
                .durationMinutes(request.durationMinutes())
                .build()));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public LessonResponse updateLesson(Long id, Long lessonId, LessonRequest request, AuthUser user) {
        Course course = findManagedBy(id, user);
        requireNotArchived(course);
        Lesson lesson = lessonRepository.findByIdAndCourseId(lessonId, id)
                .orElseThrow(() -> BusinessException.notFound("Lesson", lessonId));
        if (!lesson.getOrderIndex().equals(request.orderIndex())
                && lessonRepository.existsByCourseIdAndOrderIndex(id, request.orderIndex())) {
            throw duplicateOrder(request.orderIndex());
        }
        lesson.setTitle(request.title());
        lesson.setContent(request.content());
        lesson.setOrderIndex(request.orderIndex());
        lesson.setDurationMinutes(request.durationMinutes());
        course.setUpdatedAt(LocalDateTime.now(clock));
        return LessonResponse.from(lesson);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseDetailsResponse publish(Long id, AuthUser user) {
        Course course = findManagedBy(id, user);
        requireStatus(course, CourseStatus.DRAFT, "Only a DRAFT course can be published");
        if (lessonRepository.countByCourseId(id) == 0) {
            throw new BusinessException(ErrorCode.COURSE_HAS_NO_LESSONS, "Add at least one lesson before publishing");
        }
        return changeStatus(course, CourseStatus.PUBLISHED);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseDetailsResponse archive(Long id, AuthUser user) {
        Course course = findManagedBy(id, user);
        requireStatus(course, CourseStatus.PUBLISHED, "Only a PUBLISHED course can be archived");
        return changeStatus(course, CourseStatus.ARCHIVED);
    }

    public CourseDetailsResponse getDetails(Long id, AuthUser user) {
        CourseDetailsResponse course = courseCache.load(id);
        boolean manager = user.isAdmin() || course.instructorId().equals(user.id());
        if (course.status() != CourseStatus.PUBLISHED && !manager) {
            throw BusinessException.notFound("Course", id);
        }
        return course;
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseSummaryResponse> search(String q, CourseLevel level, String tag,
                                                      int page, int size, String sort) {
        Specification<Course> filter = CourseFilters.published();
        if (q != null && !q.isBlank()) {
            filter = filter.and(CourseFilters.titleContains(q));
        }
        if (level != null) {
            filter = filter.and(CourseFilters.hasLevel(level));
        }
        if (tag != null && !tag.isBlank()) {
            filter = filter.and(CourseFilters.hasTag(tag));
        }
        // the id keeps the order the same on every page
        Sort order = sort.equals("title")
                ? Sort.by("title", "id")
                : Sort.by(Sort.Direction.DESC, "createdAt", "id");
        return PageResponse.of(courseRepository.findAll(filter, PageRequest.of(page, size, order)),
                CourseSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public List<CourseSummaryResponse> listManaged(AuthUser user) {
        List<Course> courses = user.isAdmin()
                ? courseRepository.findAllByOrderByCreatedAtDesc()
                : courseRepository.findByInstructorIdOrderByCreatedAtDesc(user.id());
        return courses.stream().map(CourseSummaryResponse::from).toList();
    }

    private Course findManagedBy(Long id, AuthUser user) {
        Course course = courseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Course", id));
        if (!user.isAdmin() && !course.isTaughtBy(user.id())) {
            throw BusinessException.forbidden("Only the instructor of this course can change it");
        }
        return course;
    }

    private User chooseInstructor(CourseRequest request, AuthUser user) {
        if (!user.isAdmin()) {
            return userRepository.getReferenceById(user.id());
        }
        if (request.instructorId() == null) {
            throw BusinessException.invalidField("instructorId", "an admin must choose the instructor of the course");
        }
        return userRepository.findById(request.instructorId())
                .filter(u -> u.getRole() == Role.INSTRUCTOR)
                .orElseThrow(() -> BusinessException.invalidField("instructorId", "must be an existing instructor"));
    }

    // no circles: A needs B and B needs A
    private Course findPrerequisite(Long prerequisiteId, Long courseId) {
        if (prerequisiteId == null) {
            return null;
        }
        Course prerequisite = courseRepository.findById(prerequisiteId)
                .orElseThrow(() -> BusinessException.invalidField("prerequisiteId", "must be an existing course"));
        for (Course c = prerequisite; c != null; c = c.getPrerequisite()) {
            if (c.getId().equals(courseId)) {
                throw BusinessException.invalidField("prerequisiteId", "a course cannot require itself");
            }
        }
        return prerequisite;
    }

    private CourseDetailsResponse changeStatus(Course course, CourseStatus status) {
        course.setStatus(status);
        course.setUpdatedAt(LocalDateTime.now(clock));
        return CourseDetailsResponse.from(course);
    }

    private static void requireStatus(Course course, CourseStatus expected, String message) {
        if (course.getStatus() != expected) {
            throw new BusinessException(ErrorCode.INVALID_COURSE_STATE, message);
        }
    }

    private static void requireNotArchived(Course course) {
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new BusinessException(ErrorCode.COURSE_ARCHIVED, "An archived course cannot be changed");
        }
    }

    private static BusinessException duplicateOrder(Integer orderIndex) {
        return new BusinessException(ErrorCode.DUPLICATE_ORDER_INDEX,
                "This course already has a lesson with orderIndex " + orderIndex);
    }

    private static BusinessException titleExists() {
        return new BusinessException(ErrorCode.COURSE_TITLE_EXISTS, "Another course already has this title");
    }
}
