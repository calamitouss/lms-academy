package com.route.lms.progress.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressCalculatorTest {

    @ParameterizedTest
    @CsvSource({"0,0,0", "0,3,0", "1,3,33", "2,3,67", "3,3,100"})
    void roundsToWholePercent(long completed, long total, int expected) {
        assertThat(ProgressCalculator.percent(completed, total)).isEqualTo(expected);
    }
}
