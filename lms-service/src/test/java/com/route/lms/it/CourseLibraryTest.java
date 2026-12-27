package com.route.lms.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.route.lms.common.seed.CourseLibrary;
import com.route.lms.user.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

/** The ready-made courses, and what a visitor without an account sees of them. */
@TestPropertySource(properties = {"app.instructor.email=teacher@test.com", "app.instructor.password=" + IntegrationTest.PASSWORD})
class CourseLibraryTest extends IntegrationTest {

    @Autowired CourseLibrary library;

    @Test
    void addsEveryCourseOnce() throws Exception {
        library.run(null);
        String teacher = login("teacher@test.com");
        assertThat(users.findByEmail("teacher@test.com").orElseThrow().getRole()).isEqualTo(Role.INSTRUCTOR);

        JsonNode courses = expect(200, get("/courses/managed", teacher)).body();
        assertThat(courses).hasSize(4);
        for (JsonNode summary : courses) {
            long id = summary.get("id").asLong();
            JsonNode course = expect(200, get("/courses/" + id, teacher)).body();
            assertThat(course.get("lessons").size()).isGreaterThanOrEqualTo(5);
            JsonNode cohort = expect(200, get("/courses/" + id + "/cohorts", teacher)).body().get(0);
            assertThat(cohort.get("status").asText()).isEqualTo("OPEN");
            JsonNode assignments = expect(200, get("/cohorts/" + cohort.get("id") + "/assignments", teacher)).body();
            assertThat(assignments.size()).isGreaterThanOrEqualTo(2);
            assignments.forEach(a -> assertThat(a.get("dueAt").asText().substring(0, 10))
                    .isBetween(cohort.get("startDate").asText(), cohort.get("endDate").asText()));
        }

        // An instructor changes a course. The next start must not change it back.
        long id = courses.get(0).get("id").asLong();
        long lesson = get("/courses/" + id, teacher).body().get("lessons").get(0).get("id").asLong();
        expect(200, call(HttpMethod.PUT, "/courses/" + id + "/lessons/" + lesson, teacher,
                "{\"title\": \"Mine\", \"content\": \"My text\", \"orderIndex\": 1, \"durationMinutes\": 5}"));
        library.run(null);
        assertThat(get("/courses/managed", teacher).body()).hasSize(4);
        assertThat(get("/courses/" + id, teacher).body().get("lessons").get(0).get("title").asText()).isEqualTo("Mine");
    }

    @Test
    void visitorsSeeTheCoursesButNotTheLessonTexts() throws Exception {
        library.run(null);
        String teacher = login("teacher@test.com");
        long draft = expect(201, post("/courses", teacher,
                "{\"title\": \"Draft\", \"description\": \"x\", \"level\": \"BEGINNER\"}")).id();

        JsonNode list = expect(200, get("/catalog", null)).body();
        assertThat(list).hasSize(4);
        assertThat(list.get(0).get("title").asText()).isEqualTo("Git and GitHub");
        assertThat(list.get(0).get("lessonCount").asInt()).isEqualTo(5);

        JsonNode spring = expect(200, get("/catalog/" + list.get(3).get("id"), null)).body();
        assertThat(spring.get("prerequisiteTitle").asText()).isEqualTo("Java Basics");
        assertThat(spring.get("openClasses")).hasSize(1);
        assertThat(spring.get("lessons").get(0).get("title").asText()).isEqualTo("What is REST?");
        assertThat(spring.get("lessons").get(0).has("content")).isFalse();

        expectError(404, "NOT_FOUND", get("/catalog/" + draft, null));
        expectError(401, "UNAUTHORIZED", get("/courses", null));
    }
}
