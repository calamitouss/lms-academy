package com.route.lms.it;

import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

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
    void peopleCanChangeTheirOwnProfile() {
        String omar = newInstructor("omar@test.com");
        long course = newPublishedCourse(omar, "Java", 1, null);
        get("/courses/" + course, omar);    // now the course is in the cache, with the old name

        String body = "{\"fullName\": \"Omar New\", \"phone\": \"01112345678\", \"email\": \"x@test.com\", \"role\": \"ADMIN\"}";
        Result saved = expect(200, call(HttpMethod.PUT, "/users/me", omar, body));
        assertThat(saved.body().get("fullName").asText()).isEqualTo("Omar New");
        assertThat(saved.body().get("email").asText()).as("the email cannot change").isEqualTo("omar@test.com");
        assertThat(saved.body().get("role").asText()).as("nor the role").isEqualTo("INSTRUCTOR");
        assertThat(get("/users/me", omar).body()).isEqualTo(saved.body());
        assertThat(get("/courses/" + course, omar).body().get("instructorName").asText()).isEqualTo("Omar New");

        expect(200, call(HttpMethod.PUT, "/users/me", omar, "{\"fullName\": \"Omar New\"}"));
        assertThat(get("/users/me", omar).body().get("phone").isNull()).isTrue();
        expectError(400, "VALIDATION_FAILED", call(HttpMethod.PUT, "/users/me", omar, "{\"fullName\": \"Om\"}"));
        expectError(400, "VALIDATION_FAILED",
                call(HttpMethod.PUT, "/users/me", omar, "{\"fullName\": \"Omar\", \"phone\": \"123\"}"));
        expectError(401, "UNAUTHORIZED", call(HttpMethod.PUT, "/users/me", null, body));
    }

    @Test
    void changingThePasswordLogsOutOtherDevices() {
        String mona = newStudent("Mona Adel", "mona@test.com");
        String oldLogin = "{\"email\": \"mona@test.com\", \"password\": \"" + PASSWORD + "\"}";
        String otherDevice = "{\"refreshToken\": \""
                + post("/auth/login", null, oldLogin).body().get("refreshToken").asText() + "\"}";
        String body = "{\"currentPassword\": \"" + PASSWORD + "\", \"newPassword\": \"NewSecret456\"}";

        expectError(400, "WRONG_PASSWORD",
                call(HttpMethod.PUT, "/auth/password", mona, body.replace(PASSWORD, "Wrong12345")));
        expectError(400, "VALIDATION_FAILED",
                call(HttpMethod.PUT, "/auth/password", mona, body.replace("NewSecret456", "short1")));
        expectError(401, "UNAUTHORIZED", call(HttpMethod.PUT, "/auth/password", null, body));
        expect(200, post("/auth/refresh", null, otherDevice));      // nothing has changed yet

        var tokens = expect(200, call(HttpMethod.PUT, "/auth/password", mona, body)).body();
        expectError(401, "INVALID_REFRESH_TOKEN", post("/auth/refresh", null, otherDevice));
        expect(200, post("/auth/refresh", null, "{\"refreshToken\": \"" + tokens.get("refreshToken").asText() + "\"}"));
        expect(200, get("/users/me", tokens.get("accessToken").asText()));
        expectError(401, "INVALID_CREDENTIALS", post("/auth/login", null, oldLogin));
        expect(200, post("/auth/login", null, oldLogin.replace(PASSWORD, "NewSecret456")));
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
    void managedCoursesIncludeDrafts() {
        String omar = newInstructor("omar@test.com");
        String sara = newInstructor("sara@test.com");
        String mona = newStudent("Mona Adel", "mona@test.com");
        String admin = login("admin@test.com");
        newPublishedCourse(omar, "Java", 1, null);
        expect(201, post("/courses", sara, "{\"title\": \"Draft\", \"description\": \"x\", \"level\": \"BEGINNER\"}"));

        Result hers = expect(200, get("/courses/managed", sara));
        assertThat(hers.body()).hasSize(1);
        assertThat(hers.body().get(0).get("status").asText()).isEqualTo("DRAFT");
        assertThat(expect(200, get("/courses/managed", admin)).body()).hasSize(2);
        expectError(403, "FORBIDDEN", get("/courses/managed", mona));

        assertThat(expect(200, get("/admin/instructors", admin)).body()).hasSize(2);
        expectError(403, "FORBIDDEN", get("/admin/instructors", omar));
    }

    @Test
    void lessonsCanBeCorrected() {
        String omar = newInstructor("omar@test.com");
        long java = newPublishedCourse(omar, "Java", 2, null);
        long other = newPublishedCourse(omar, "Spring", 1, null);
        long lesson = get("/courses/" + java, omar).body().get("lessons").get(0).get("id").asLong();
        String path = "/courses/" + java + "/lessons/" + lesson;
        String body = "{\"title\": \"Better\", \"content\": \"New\", \"orderIndex\": 1, \"durationMinutes\": 5}";

        expect(200, call(HttpMethod.PUT, path, omar, body));
        assertThat(get("/courses/" + java, omar).body().get("lessons").get(0).get("title").asText()).isEqualTo("Better");
        expectError(409, "DUPLICATE_ORDER_INDEX",
                call(HttpMethod.PUT, path, omar, body.replace("\"orderIndex\": 1", "\"orderIndex\": 2")));
        expectError(404, "NOT_FOUND", call(HttpMethod.PUT, "/courses/" + other + "/lessons/" + lesson, omar, body));
        expectError(403, "FORBIDDEN", call(HttpMethod.PUT, path, newInstructor("sara@test.com"), body));
        expect(200, patch(java, "archive", omar));
        expectError(409, "COURSE_ARCHIVED", call(HttpMethod.PUT, path, omar, body));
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

        expectError(403, "FORBIDDEN", call(HttpMethod.DELETE, "/enrollments/" + seat, ali, null));
        expect(204, call(HttpMethod.DELETE, "/enrollments/" + seat, mona, null));
        expect(201, post("/cohorts/" + cohort + "/enrollments", ali, null));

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
    void assignmentsCanChangeUntilTheFirstAnswer() {
        String omar = newInstructor("omar@test.com");
        long cohort = newCohort(newPublishedCourse(omar, "Java", 1, null), 5);
        String mona = newStudent("Mona Adel", "mona@test.com");
        expect(201, post("/cohorts/" + cohort + "/enrollments", mona, null));
        expect(200, changeStatus(cohort, "IN_PROGRESS"));
        String body = """
                {"title": "Task", "description": "x", "maxScore": 10, "dueAt": "2099-01-01T00:00:00",
                 "latePolicy": "FIXED_PENALTY", "penaltyPercent": 20}""";
        String path = "/assignments/" + expect(201, post("/cohorts/" + cohort + "/assignments", omar, body)).id();
        String better = body.replace("Task", "Better").replace("FIXED_PENALTY", "REJECT_LATE");

        expectError(403, "FORBIDDEN", call(HttpMethod.PUT, path, newInstructor("sara@test.com"), better));
        expectError(403, "FORBIDDEN", call(HttpMethod.DELETE, path, mona, null));
        Result changed = expect(200, call(HttpMethod.PUT, path, omar, better));
        assertThat(changed.body().get("title").asText()).isEqualTo("Better");
        assertThat(changed.body().get("penaltyPercent").isNull()).isTrue();

        expect(201, post(path + "/submissions", mona, "{\"content\": \"x\"}"));
        expectError(409, "ASSIGNMENT_HAS_ANSWERS", call(HttpMethod.PUT, path, omar, body));
        expectError(409, "ASSIGNMENT_HAS_ANSWERS", call(HttpMethod.DELETE, path, omar, null));

        String other = "/assignments/" + expect(201, post("/cohorts/" + cohort + "/assignments", omar, body)).id();
        expect(204, call(HttpMethod.DELETE, other, omar, null));
        expectError(404, "NOT_FOUND", call(HttpMethod.DELETE, other, omar, null));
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

    @Test
    void badInputIsRefused() {
        for (String name : List.of("<script>alert(1)</script>", "Mona\\nAdel", "https://evil.com", "12345", "...")) {
            expectError(400, "VALIDATION_FAILED", post("/auth/register", null, userJson(name, "x@test.com")));
        }
        expect(201, post("/auth/register", null, userJson("منى عادل", "arabic@test.com")));
        expect(201, post("/auth/register", null, userJson("O'Neil-Smith Jr.", "neil@test.com")));
        expectError(400, "VALIDATION_FAILED", post("/auth/register", null, userJson("Mona Adel", "a@b")));

        String omar = newInstructor("omar@test.com");
        String huge = "x".repeat(60_000);
        expectError(400, "VALIDATION_FAILED", post("/auth/login", null,
                "{\"email\": \"omar@test.com\", \"password\": \"" + huge + "\"}"));
        expectError(400, "VALIDATION_FAILED", post("/courses", omar,
                "{\"title\": \"Java\", \"description\": \"" + huge + "\", \"level\": \"BEGINNER\"}"));
        expectError(400, "VALIDATION_FAILED", get("/courses?page=2147483647&size=50", omar));

        long course = newPublishedCourse(omar, "Java", 1, null);
        long cohort = newCohort(course, 5);
        expectError(400, "VALIDATION_FAILED", post("/cohorts/" + cohort + "/assignments", omar, """
                {"title": "Task", "description": "x", "maxScore": 10, "dueAt": "2020-01-01T00:00:00",
                 "latePolicy": "REJECT_LATE"}"""));
        expectError(400, "VALIDATION_FAILED", post("/admin/cohorts", login("admin@test.com"), """
                {"courseId": %d, "name": "Old", "startDate": "2020-01-01", "endDate": "2020-02-01", "capacity": 5}"""
                .formatted(course)));
    }

    @Test
    void onlyOneStudentGetsTheLastSeat() {
        String omar = newInstructor("omar@test.com");
        long cohort = newCohort(newPublishedCourse(omar, "Java", 1, null), 1);
        List<String> students = IntStream.range(0, 6).mapToObj(i -> newStudent("Student", "s" + i + "@test.com")).toList();

        List<Integer> statuses = new CopyOnWriteArrayList<>();
        try (var threads = Executors.newFixedThreadPool(6)) {
            students.forEach(student -> threads.submit(() ->
                    statuses.add(post("/cohorts/" + cohort + "/enrollments", student, null).status())));
        }
        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409, 409, 409);
        assertThat(count("enrollments")).isEqualTo(1);
    }

    private Integer count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private Result patch(long course, String action, String token) {
        return call(HttpMethod.PATCH, "/courses/" + course + "/" + action, token, null);
    }
}
