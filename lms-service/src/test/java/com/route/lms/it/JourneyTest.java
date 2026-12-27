package com.route.lms.it;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** The full story: register, enroll, learn, submit, grade, close the cohort and verify the certificate. */
@ExtendWith(OutputCaptureExtension.class)
class JourneyTest extends IntegrationTest {

    @Test
    void fromRegistrationToCertificate(CapturedOutput log) {
        String admin = login("admin@test.com");
        String omar = newInstructor("omar@test.com");
        long course = newPublishedCourse(omar, "Spring Boot", 2, null);
        long cohort = newCohort(course, 30);

        // Register and enroll
        String mona = newStudent("Mona Adel", "mona@test.com");
        String ali = newStudent("Ali Samir", "ali@test.com");
        long enrollment = expect(201, post("/cohorts/" + cohort + "/enrollments", mona, null)).id();
        expect(201, post("/cohorts/" + cohort + "/enrollments", ali, null));
        assertThat(log).contains("Welcome Mona Adel! You joined Feb 2027");

        // Complete the lessons
        var lessons = expect(200, get("/courses/" + course, mona)).body().get("lessons");
        String complete = "/enrollments/" + enrollment + "/lessons/%d/complete";
        long first = lessons.get(0).get("id").asLong();
        long second = lessons.get(1).get("id").asLong();
        expectError(409, "COHORT_NOT_IN_PROGRESS", post(complete.formatted(first), mona, null));
        expect(200, changeStatus(cohort, "IN_PROGRESS"));
        Result once = expect(200, post(complete.formatted(first), mona, null));
        Result twice = expect(200, post(complete.formatted(first), mona, null));
        assertThat(twice.body()).as("completing twice gives the same record").isEqualTo(once.body());
        assertThat(once.body().get("progressPercent").asInt()).isEqualTo(50);
        expectError(403, "FORBIDDEN", post(complete.formatted(second), ali, null));
        var oneDone = get("/enrollments/me", mona).body().get(0);
        assertThat(oneDone.get("courseId").asLong()).isEqualTo(course);
        assertThat(oneDone.get("completedLessonIds").toString()).isEqualTo("[" + first + "]");
        assertThat(get("/enrollments/me", ali).body().get(0).get("completedLessonIds")).isEmpty();
        expect(200, post(complete.formatted(second), mona, null));
        assertThat(get("/enrollments/me", mona).body().get(0).get("progressPercent").asInt()).isEqualTo(100);

        when(assistantClient.answerQuestion(any(), any(), eq("What is REST?"))).thenReturn("A style for web APIs");
        Result answer = expect(200, post("/lessons/" + first + "/ask", mona, "{\"question\": \"What is REST?\"}"));
        assertThat(answer.body().get("answer").asText()).isEqualTo("A style for web APIs");

        // One open, one late with a 10% penalty, one closed
        String assignments = "/cohorts/" + cohort + "/assignments";
        long open = expect(201, post(assignments, omar, assignment("2099-01-01T00:00:00", 50, "REJECT_LATE", null))).id();
        long overdue = expect(201, post(assignments, omar, assignment("2099-01-01T00:00:00", 100, "FIXED_PENALTY", 10))).id();
        long closed = expect(201, post(assignments, omar, assignment("2099-01-01T00:00:00", 1, "REJECT_LATE", null))).id();
        jdbc.update("UPDATE assignments SET due_at = DATE '2020-01-01' WHERE id IN (?, ?)", overdue, closed);
        expectError(400, "VALIDATION_FAILED", post(assignments, omar,
                assignment("2099-01-01T00:00:00", 100, "FIXED_PENALTY", null)));
        expectError(403, "FORBIDDEN", post(assignments, admin, assignment("2099-01-01T00:00:00", 50, "REJECT_LATE", null)));

        String work = "{\"content\": \"https://github.com/mona/api\"}";
        long monaOpen = expect(201, post("/assignments/" + open + "/submissions", mona, work)).id();
        Result monaLate = expect(201, post("/assignments/" + overdue + "/submissions", mona, work));
        assertThat(monaLate.body().get("late").asBoolean()).isTrue();
        expectError(422, "DEADLINE_PASSED", post("/assignments/" + closed + "/submissions", mona, work));
        expectError(409, "ALREADY_SUBMITTED", post("/assignments/" + open + "/submissions", mona, work));

        // Students never see the AI draft
        when(assistantClient.draftFeedback(any(), anyInt(), any())).thenReturn("Strengths: ...");
        assertThat(expect(200, post("/assignments/" + open + "/ai-feedback", omar, null)).body().toString())
                .isEqualTo("{\"total\":1,\"succeeded\":1,\"failed\":0}");
        assertThat(get("/submissions/" + monaOpen, omar).body().get("aiFeedbackDraft").asText()).isEqualTo("Strengths: ...");
        assertThat(get("/submissions/" + monaOpen, mona).body().has("aiFeedbackDraft")).isFalse();

        String myWork = "/cohorts/" + cohort + "/submissions/me";
        var mine = expect(200, get(myWork, mona)).body();
        assertThat(mine).hasSize(2);
        assertThat(mine.toString()).doesNotContain("aiFeedbackDraft");
        assertThat(expect(200, get(myWork, ali)).body()).isEmpty();
        expectError(403, "FORBIDDEN", get(myWork, omar));

        expectError(404, "NOT_FOUND", get("/submissions/" + monaOpen, ali));
        expectError(404, "NOT_FOUND", get("/submissions/999999999", ali));

        // 80 of 100 minus 10% = 72
        expectError(400, "VALIDATION_FAILED", grade(monaOpen, omar, "51"));
        expectError(403, "FORBIDDEN", grade(monaOpen, mona, "50"));
        expect(200, grade(monaOpen, omar, "45"));
        assertThat(expect(200, grade(monaLate.id(), omar, "80")).body().get("finalScore").asDouble()).isEqualTo(72.0);

        // Close: (45 + 72 + 0) / 151 x 100 = 77.48
        assertThat(get("/cohorts/" + cohort + "/leaderboard", mona).body()).isEmpty();
        expectError(403, "FORBIDDEN", post("/admin/cohorts/" + cohort + "/close", omar, null));
        Result close = expect(200, post("/admin/cohorts/" + cohort + "/close", admin, null));
        assertThat(close.body().get("passed").asInt()).isEqualTo(1);
        assertThat(close.body().get("failed").asInt()).isEqualTo(1);
        expectError(409, "COHORT_NOT_IN_PROGRESS", post("/admin/cohorts/" + cohort + "/close", admin, null));
        expectError(409, "COHORT_COMPLETED", call(HttpMethod.DELETE, "/enrollments/" + enrollment, mona, null));
        expectError(409, "COHORT_COMPLETED", grade(monaOpen, omar, "50"));

        var all = expect(200, get("/admin/cohorts", admin)).body();
        assertThat(all).anySatisfy(row -> {
            assertThat(row.get("id").asLong()).isEqualTo(cohort);
            assertThat(row.get("status").asText()).isEqualTo("COMPLETED");
        });
        expectError(403, "FORBIDDEN", get("/admin/cohorts", omar));

        // Certificate
        String code = get("/enrollments/me", mona).body().get(0).get("certificateCode").asText();
        assertThat(code).matches("[A-Z0-9]{8}");
        assertThat(log).contains("Certificate " + code + " issued to Mona Adel for Spring Boot");
        Result certificate = expect(200, get("/certificates/verify/" + code, null));
        assertThat(certificate.body().get("studentName").asText()).isEqualTo("Mona Adel");
        assertThat(certificate.body().get("courseTitle").asText()).isEqualTo("Spring Boot");
        assertThat(certificate.body().get("finalGrade").asDouble()).isEqualTo(77.48);
        expectError(404, "NOT_FOUND", get("/certificates/verify/NOTACODE", null));

        // Leaderboard and report
        var leaderboard = get("/cohorts/" + cohort + "/leaderboard", ali).body();
        assertThat(leaderboard.get(0).get("studentName").asText()).isEqualTo("Mona Adel");
        assertThat(leaderboard.get(1).get("finalGrade").asDouble()).isZero();
        var report = expect(200, get("/admin/reports/cohorts?minEnrollments=2", admin)).body();
        assertThat(report).hasSize(1);
        assertThat(report.get(0).get("enrolledCount").asInt()).isEqualTo(2);
        assertThat(report.get(0).get("passedCount").asInt()).isEqualTo(1);
        assertThat(report.get(0).get("averageFinalGrade").asDouble()).isEqualTo(38.74);
        assertThat(get("/admin/reports/cohorts?minEnrollments=3", admin).body()).isEmpty();
        expectError(403, "FORBIDDEN", get("/admin/reports/cohorts", omar));
        assertThat(log).doesNotContain(PASSWORD);
    }

    private Result grade(long submission, String token, String score) {
        return call(HttpMethod.PUT, "/submissions/" + submission + "/grade", token,
                "{\"score\": " + score + ", \"feedback\": \"Good\"}");
    }

    private static String assignment(String dueAt, int maxScore, String policy, Integer penalty) {
        return """
                {"title": "Build an API", "description": "With Spring", "maxScore": %d, "dueAt": "%s",
                 "latePolicy": "%s", "penaltyPercent": %s}""".formatted(maxScore, dueAt, policy, penalty);
    }
}
