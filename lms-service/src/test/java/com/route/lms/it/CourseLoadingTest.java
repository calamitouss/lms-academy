package com.route.lms.it;

import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.repository.CourseRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/** Counts the SQL statements of the course details: the N+1 problem, its fix and the cache. */
class CourseLoadingTest extends IntegrationTest {

    @Autowired CourseRepository courses;
    @Autowired TransactionTemplate transaction;
    @Autowired EntityManagerFactory entityManagerFactory;

    private Statistics sql;
    private String omar;
    private long course;

    @BeforeEach
    void createCourse() {
        omar = newInstructor("omar@test.com");
        long basics = newPublishedCourse(omar, "Java", 1, null);
        course = newPublishedCourse(omar, "Spring", 3, basics);
        sql = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        sql.setStatisticsEnabled(true);
        sql.clear();
    }

    @Test
    void simpleLoadingNeedsManyQueriesAndTheEntityGraphNeedsOne() {
        System.out.println(">>> BEFORE: findById");
        CourseDetailsResponse simple = transaction.execute(tx ->
                CourseDetailsResponse.from(courses.findById(course).orElseThrow()));
        assertThat(sql.getPrepareStatementCount()).isEqualTo(5);

        sql.clear();
        System.out.println(">>> AFTER: findWithDetailsById");
        CourseDetailsResponse fixed = transaction.execute(tx ->
                CourseDetailsResponse.from(courses.findWithDetailsById(course).orElseThrow()));
        System.out.println(">>> END");
        assertThat(sql.getPrepareStatementCount()).isEqualTo(1);

        assertThat(fixed).isEqualTo(simple);
        assertThat(fixed.lessons()).extracting("orderIndex").containsExactly(1, 2, 3);
        assertThat(fixed.tags()).containsExactly("java", "spring");
    }

    @Test
    void secondCallComesFromTheCacheUntilTheCourseChanges() {
        System.out.println(">>> FIRST CALL");
        Result first = expect(200, get("/courses/" + course, omar));
        assertThat(sql.getPrepareStatementCount()).isEqualTo(1);

        sql.clear();
        System.out.println(">>> SECOND CALL");
        Result second = expect(200, get("/courses/" + course, omar));
        System.out.println(">>> END");
        assertThat(sql.getPrepareStatementCount()).isZero();
        assertThat(second.body()).isEqualTo(first.body());

        // Each of the four changes removes the old value
        expect(201, addLesson(omar, course, 4));
        assertThat(get("/courses/" + course, omar).body().get("lessons")).hasSize(4);
        expect(200, call(HttpMethod.PUT, "/courses/" + course, omar,
                "{\"title\": \"New title\", \"description\": \"x\", \"level\": \"ADVANCED\"}"));
        assertThat(get("/courses/" + course, omar).body().get("title").asText()).isEqualTo("New title");
        expect(200, call(HttpMethod.PATCH, "/courses/" + course + "/archive", omar, null));
        assertThat(get("/courses/" + course, omar).body().get("status").asText()).isEqualTo("ARCHIVED");
    }
}
