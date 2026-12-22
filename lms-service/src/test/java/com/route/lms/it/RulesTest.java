package com.route.lms.it;

import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/** Business rules that need the real database. */
class RulesTest extends IntegrationTest {

    @Test
    void authentication() {
        expect(201, post("/auth/register", null, userJson("Mona Adel", "Mona@Test.com")));
        expectError(409, "EMAIL_ALREADY_EXISTS", post("/auth/register", null, userJson("Mona Adel", "mona@test.com")));

        Result wrongPassword = post("/auth/login", null, "{\"email\": \"mona@test.com\", \"password\": \"wrong\"}");
        Result wrongEmail = post("/auth/login", null, "{\"email\": \"nobody@test.com\", \"password\": \"wrong\"}");
        expectError(401, "INVALID_CREDENTIALS", wrongPassword);
        expectError(401, "INVALID_CREDENTIALS", wrongEmail);
        assertThat(wrongPassword.body().get("message")).isEqualTo(wrongEmail.body().get("message"));

        var tokens = post("/auth/login", null,
                "{\"email\": \"mona@test.com\", \"password\": \"" + PASSWORD + "\"}").body();
        String refresh = "{\"refreshToken\": \"" + tokens.get("refreshToken").asText() + "\"}";
        String access = expect(200, post("/auth/refresh", null, refresh)).body().get("accessToken").asText();
        Result me = expect(200, get("/users/me", access));
        assertThat(me.body().get("role").asText()).isEqualTo("STUDENT");
        assertThat(me.body().has("password")).isFalse();
        expectError(403, "FORBIDDEN", post("/admin/users", access, userJson("Evil Me", "evil@test.com")));

        expect(204, post("/auth/logout", access, refresh));
        expectError(401, "INVALID_REFRESH_TOKEN", post("/auth/refresh", null, refresh));
        expectError(401, "INVALID_REFRESH_TOKEN", post("/auth/refresh", null, "{\"refreshToken\": \"unknown\"}"));
    }

    @Test
    void expiredRefreshTokenIsRefused() {
        newStudent("Mona Adel", "mona@test.com");
        String token = post("/auth/login", null, "{\"email\": \"mona@test.com\", \"password\": \"" + PASSWORD + "\"}")
                .body().get("refreshToken").asText();
        jdbc.update("UPDATE refresh_tokens SET expires_at = expires_at - INTERVAL '8' DAY");
        expectError(401, "INVALID_REFRESH_TOKEN", post("/auth/refresh", null, "{\"refreshToken\": \"" + token + "\"}"));
    }

    @Test
    void courseLifecycle() {
        String omar = newInstructor("omar@test.com");
        String sara = newInstructor("sara@test.com");
        String mona = newStudent("Mona Adel", "mona@test.com");
        String body = "{\"title\": \"Java\", \"description\": \"x\", \"level\": \"BEGINNER\", \"tags\": [\"java\"]}";
        long id = expect(201, post("/courses", omar, body)).id();

        expectError(409, "COURSE_TITLE_EXISTS", post("/courses", omar, body));
        expectError(400, "VALIDATION_FAILED", post("/courses", login("admin@test.com"), body.replace("Java", "Other")));
        expectError(404, "NOT_FOUND", get("/courses/" + id, mona));             // drafts are hidden
        expectError(409, "COURSE_HAS_NO_LESSONS", patch(id, "publish", omar));
        expectError(403, "FORBIDDEN", addLesson(sara, id, 1));                  // not her course
        expect(201, addLesson(omar, id, 1));
        expectError(409, "DUPLICATE_ORDER_INDEX", addLesson(omar, id, 1));
        expectError(409, "INVALID_COURSE_STATE", patch(id, "archive", omar));
        expect(200, patch(id, "publish", omar));
        expect(200, get("/courses/" + id, mona));
        expectError(409, "INVALID_COURSE_STATE", patch(id, "publish", omar));
        expectError(400, "VALIDATION_FAILED", call(HttpMethod.PUT, "/courses/" + id, omar,
                body.replace("}", ", \"prerequisiteId\": " + id + "}")));       // requires itself
        expect(200, patch(id, "archive", omar));
        expectError(409, "COURSE_ARCHIVED", call(HttpMethod.PUT, "/courses/" + id, omar, body));
    }

    @Test
    void courseSearch() {
        String omar = newInstructor("omar@test.com");
        newPublishedCourse(omar, "Spring Boot", 1, null);
        newPublishedCourse(omar, "Advanced SPRING", 1, null);
        newPublishedCourse(omar, "100% Java", 1, null);
        expect(201, post("/courses", omar, "{\"title\": \"Spring draft\", \"description\": \"x\", \"level\": \"BEGINNER\"}"));

        Result page = expect(200, get("/courses?q=spring&sort=title&size=1", omar));
        assertThat(page.body().get("items")).hasSize(1);
        assertThat(page.body().get("items").get(0).get("title").asText()).isEqualTo("Advanced SPRING");
        assertThat(page.body().get("totalItems").asInt()).isEqualTo(2);
        assertThat(page.body().get("totalPages").asInt()).isEqualTo(2);
        assertThat(get("/courses?q=%25", omar).body().get("totalItems").asInt()).as("%% is a normal character").isEqualTo(1);
        assertThat(get("/courses?tag=JAVA&level=BEGINNER", omar).body().get("totalItems").asInt()).isEqualTo(3);
        assertThat(get("/courses?tag=python", omar).body().get("totalItems").asInt()).isZero();
        assertThat(get("/courses", omar).body().get("items").get(0).get("title").asText()).isEqualTo("100% Java");
        expectError(400, "VALIDATION_FAILED", get("/courses?sort=price", omar));
        expectError(400, "MALFORMED_REQUEST", get("/courses?level=EXPERT", omar));
    }

    @Test
    void enrollment() {
        String omar = newInstructor("omar@test.com");
        long java = newPublishedCourse(omar, "Java", 1, null);
        long spring = newPublishedCourse(omar, "Spring", 1, java);
        long cohort = newCohort(java, 1);
        String mona = newStudent("Mona Adel", "mona@test.com");
        String ali = newStudent("Ali Samir", "ali@test.com");

        long seat = expect(201, post("/cohorts/" + cohort + "/enrollments", mona, null)).id();
        expectError(409, "ALREADY_ENROLLED", post("/cohorts/" + cohort + "/enrollments", mona, null));
        expectError(409, "COHORT_FULL", post("/cohorts/" + cohort + "/enrollments", ali, null));
        expectError(422, "PREREQUISITE_NOT_MET",
                post("/cohorts/" + newCohort(spring, 5) + "/enrollments", mona, null));
        expectError(403, "FORBIDDEN", post("/cohorts/" + cohort + "/enrollments", omar, null));

        // Withdrawing frees the seat
        expectError(403, "FORBIDDEN", call(HttpMethod.DELETE, "/enrollments/" + seat, ali, null));
        expect(204, call(HttpMethod.DELETE, "/enrollments/" + seat, mona, null));
        expect(201, post("/cohorts/" + cohort + "/enrollments", ali, null));

        // The roster is for the admin and the instructor of the course
        String roster = "/admin/cohorts/" + cohort + "/enrollments";
        assertThat(expect(200, get(roster, omar)).body().get("totalItems").asInt()).isEqualTo(2);
        expect(200, get(roster, login("admin@test.com")));
        expectError(403, "FORBIDDEN", get(roster, newInstructor("sara@test.com")));
        expectError(403, "FORBIDDEN", get(roster, ali));

        expectError(409, "INVALID_STATUS_TRANSITION", changeStatus(cohort, "COMPLETED"));
        expect(200, changeStatus(cohort, "CANCELLED"));
        expectError(409, "INVALID_STATUS_TRANSITION", changeStatus(cohort, "OPEN"));
        expectError(409, "COHORT_NOT_OPEN", post("/cohorts/" + cohort + "/enrollments", mona, null));
    }

    @Test
    void askLimitsAndAssistantDown() {
        String omar = newInstructor("omar@test.com");
        long course = newPublishedCourse(omar, "Java", 1, null);
        String mona = newStudent("Mona Adel", "mona@test.com");
        long lesson = get("/courses/" + course, mona).body().get("lessons").get(0).get("id").asLong();
        String ask = "/lessons/" + lesson + "/ask";
        String question = "{\"question\": \"Why?\"}";
        expectError(403, "NOT_ENROLLED", post(ask, mona, question));
        expect(201, post("/cohorts/" + newCohort(course, 5) + "/enrollments", mona, null));

        when(assistantClient.answerQuestion(any(), any(), any()))
                .thenThrow(new BusinessException(ErrorCode.ASSISTANT_UNAVAILABLE, "down"));
        for (int i = 0; i < 10; i++) {
            expectError(503, "ASSISTANT_UNAVAILABLE", post(ask, mona, question));
        }
        expectError(429, "RATE_LIMIT_EXCEEDED", post(ask, mona, question));
        expect(200, get("/courses/" + course, mona));   // the rest of the LMS still works
    }

    @Test
    void closingACohortIsAllOrNothing() {
        String omar = newInstructor("omar@test.com");
        long cohort = newCohort(newPublishedCourse(omar, "Java", 1, null), 5);
        String mona = newStudent("Mona Adel", "mona@test.com");
        String ali = newStudent("Ali Samir", "ali@test.com");
        expect(201, post("/cohorts/" + cohort + "/enrollments", mona, null));
        expect(201, post("/cohorts/" + cohort + "/enrollments", ali, null));
        expect(200, changeStatus(cohort, "IN_PROGRESS"));
        long assignment = expect(201, post("/cohorts/" + cohort + "/assignments", omar, """
                {"title": "Task", "description": "x", "maxScore": 10, "dueAt": "2099-01-01T00:00:00",
                 "latePolicy": "REJECT_LATE"}""")).id();
        for (String student : new String[]{mona, ali}) {
            long id = expect(201, post("/assignments/" + assignment + "/submissions", student, "{\"content\": \"x\"}")).id();
            expect(200, call(HttpMethod.PUT, "/submissions/" + id + "/grade", omar, "{\"score\": 10, \"feedback\": \"ok\"}"));
        }

        // The first certificate is written, the second one fails
        AtomicInteger calls = new AtomicInteger();
        doAnswer(call -> {
            if (calls.incrementAndGet() == 2) {
                throw new IllegalStateException("simulated failure");
            }
            return call.callRealMethod();
        }).when(certificateService).issue(any());

        expectError(500, "INTERNAL_ERROR", post("/admin/cohorts/" + cohort + "/close", login("admin@test.com"), null));

        assertThat(calls).hasValue(2);
        assertThat(count("certificates")).isZero();
        assertThat(count("enrollments WHERE status = 'ACTIVE' AND final_grade IS NULL")).isEqualTo(2);
        assertThat(count("cohorts WHERE status = 'IN_PROGRESS'")).isEqualTo(1);
    }

    private Integer count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private Result patch(long course, String action, String token) {
        return call(HttpMethod.PATCH, "/courses/" + course + "/" + action, token, null);
    }
}
