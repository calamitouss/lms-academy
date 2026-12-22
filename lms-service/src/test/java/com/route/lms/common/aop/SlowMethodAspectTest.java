package com.route.lms.common.aop;

import com.route.lms.TestSettings;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class SlowMethodAspectTest {

    private final SlowMethodAspect aspect = new SlowMethodAspect(TestSettings.defaults());

    @Test
    void logsOnlyMethodsSlowerThan500Ms(CapturedOutput output) throws Throwable {
        aspect.measure(call("fastMethod()", 0));
        aspect.measure(call("slowMethod()", 600));

        assertThat(output).contains("Slow method slowMethod() took").doesNotContain("fastMethod");
    }

    private static ProceedingJoinPoint call(String name, long millis) throws Throwable {
        Signature signature = mock(Signature.class);
        when(signature.toShortString()).thenReturn(name);
        ProceedingJoinPoint call = mock(ProceedingJoinPoint.class);
        when(call.getSignature()).thenReturn(signature);
        when(call.proceed()).thenAnswer(x -> {
            Thread.sleep(millis);
            return null;
        });
        return call;
    }
}
