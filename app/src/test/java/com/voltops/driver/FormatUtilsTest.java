package com.voltops.driver;

import com.voltops.driver.utils.Constants;
import com.voltops.driver.utils.FormatUtils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FormatUtilsTest {

    @Test
    public void formatDurationMinutes_formatsSubHourAndHours() {
        assertEquals("45 min", FormatUtils.formatDurationMinutes(45));
        assertEquals("1h", FormatUtils.formatDurationMinutes(60));
        assertEquals("1h 25m", FormatUtils.formatDurationMinutes(85));
    }

    @Test
    public void formatDistanceKm_formatsOneDecimal() {
        assertEquals("18.0 km", FormatUtils.formatDistanceKm(18.0));
        assertEquals("12.5 km", FormatUtils.formatDistanceKm(12.5));
    }

    @Test
    public void formatStatusLabel_formatsReadableLabels() {
        assertEquals("In Progress", FormatUtils.formatStatusLabel(Constants.ASSIGNMENT_IN_PROGRESS));
        assertEquals("Charge Suggested", FormatUtils.formatStatusLabel("AVAILABLE_CHARGING_RECOMMENDED"));
        assertEquals("Standby", FormatUtils.formatStatusLabel("NOT_CHARGING"));
    }

    @Test
    public void formatRelativeTime_formatsRecentAndFallback() {
        long now = System.currentTimeMillis();
        assertEquals("Just now", FormatUtils.formatRelativeTime(now - 5_000L));
        assertEquals("10m ago", FormatUtils.formatRelativeTime(now - 10 * 60_000L));
        assertEquals("--", FormatUtils.formatRelativeTime(0L));
    }
}
