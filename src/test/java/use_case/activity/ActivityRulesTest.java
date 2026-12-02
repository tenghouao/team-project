package use_case.activity;

import entity.Activity;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Unit tests for ActivityRules, the validation and overlap rules shared by Use Cases 1, 2, and 4.
 */
public class ActivityRulesTest {

    private static final String DATE = "2026-12-04";

    /**
     * Verifies that a fixed activity from 23:00 to 24:00 (the latest possible slot) is valid.
     */
    @Test
    public void testValidFixedDetailsAtEndOfDayHaveNoErrors() {
        List<String> errors = ActivityRules.validateDetails("Read", Activity.INDOOR, true, 23, 24, 0);

        Assertions.assertTrue(errors.isEmpty());
    }

    /**
     * Verifies the start-hour, end-hour, and end-after-start checks for fixed activities.
     */
    @Test
    public void testInvalidFixedTimesAreReported() {
        Assertions.assertTrue(ActivityRules.validateDetails("Gym", Activity.INDOOR, true, 24, 25, 0)
                .contains("Start time must be between 0:00 and 23:00."));
        Assertions.assertTrue(ActivityRules.validateDetails("Gym", Activity.INDOOR, true, 10, 10, 0)
                .contains("End time must be after the start time."));
        Assertions.assertTrue(ActivityRules.validateDetails("Gym", Activity.INDOOR, true, 10, 25, 0)
                .contains("End time must be no later than 24:00."));
        Assertions.assertTrue(ActivityRules.validateDetails("Gym", Activity.INDOOR, true, -1, 2, 0)
                .contains("Start time must be between 0:00 and 23:00."));
    }

    /**
     * Verifies that a flexible duration must be between 1 and 24 hours, and its start/end are ignored.
     */
    @Test
    public void testFlexibleDurationBounds() {
        Assertions.assertTrue(ActivityRules.validateDetails("Walk", Activity.OUTDOOR_LEISURE, false, 99, -5, 1)
                .isEmpty());
        Assertions.assertTrue(ActivityRules.validateDetails("Walk", Activity.OUTDOOR_LEISURE, false, 0, 0, 24)
                .isEmpty());
        Assertions.assertEquals(1, ActivityRules.validateDetails("Walk", Activity.OUTDOOR_LEISURE, false, 0, 0, 0)
                .size());
        Assertions.assertEquals(1, ActivityRules.validateDetails("Walk", Activity.OUTDOOR_LEISURE, false, 0, 0, 25)
                .size());
    }

    /**
     * Verifies that a blank name and a missing or unknown category are each reported.
     */
    @Test
    public void testMissingNameAndCategoryAreReported() {
        List<String> errors = ActivityRules.validateDetails("   ", null, true, 9, 10, 0);
        List<String> unknownCategory = ActivityRules.validateDetails("Gym", "SPORTS", true, 9, 10, 0);

        Assertions.assertEquals(Arrays.asList("Name is required.", "Please choose a category."), errors);
        Assertions.assertEquals(Collections.singletonList("Please choose a category."), unknownCategory);
    }

    /**
     * Verifies that dates must be present, in YYYY-MM-DD format, and real calendar dates.
     */
    @Test
    public void testValidateDate() {
        Assertions.assertNull(ActivityRules.validateDate(DATE));
        Assertions.assertNull(ActivityRules.validateDate(" 2026-12-04 "));
        Assertions.assertEquals("Date is required.", ActivityRules.validateDate(null));
        Assertions.assertEquals("Date is required.", ActivityRules.validateDate(""));
        Assertions.assertEquals("Date must be in YYYY-MM-DD format.", ActivityRules.validateDate("12/04/2026"));
        Assertions.assertEquals("Date must be in YYYY-MM-DD format.", ActivityRules.validateDate("2026-02-30"));
    }

    /**
     * Verifies duration and day-of-week helpers.
     */
    @Test
    public void testDurationAndDayOfWeekHelpers() {
        Assertions.assertEquals(3, ActivityRules.durationOf(true, 9, 12, 99));
        Assertions.assertEquals(2, ActivityRules.durationOf(false, 9, 12, 2));
        Assertions.assertEquals("monday", ActivityRules.dayOfWeekOf("2026-11-30"));
    }

    /**
     * Verifies that at least one day must be selected and every day name must be valid.
     */
    @Test
    public void testValidateDaysOfWeek() {
        Assertions.assertNull(ActivityRules.validateDaysOfWeek(Arrays.asList("Monday", "FRIDAY", " sunday ")));
        Assertions.assertEquals("Please choose at least one day of the week.",
                ActivityRules.validateDaysOfWeek(null));
        Assertions.assertEquals("Please choose at least one day of the week.",
                ActivityRules.validateDaysOfWeek(Collections.emptyList()));
        Assertions.assertEquals("Unknown day of the week: Funday.",
                ActivityRules.validateDaysOfWeek(Arrays.asList("Monday", "Funday")));
        Assertions.assertEquals("Unknown day of the week: null.",
                ActivityRules.validateDaysOfWeek(Arrays.asList("Monday", null)));
    }

    /**
     * Verifies that day names are lowercased, de-duplicated, and sorted Monday to Sunday.
     */
    @Test
    public void testNormalizeDays() {
        List<String> days = ActivityRules.normalizeDays(Arrays.asList("Friday", " monday ", "FRIDAY"));

        Assertions.assertEquals(Arrays.asList("monday", "friday"), days);
    }

    /**
     * Verifies overlap boundaries: touching ranges do not overlap, partial ranges do,
     * and flexible or excluded activities are ignored.
     */
    @Test
    public void testFindOverlapsBoundaries() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addOneTime(new Activity("gym", "Gym", Activity.INDOOR, true, 9, 2, DATE, null));
        dao.addOneTime(new Activity("read", "Read", Activity.INDOOR, false, 0, 3, DATE, null));
        String day = ActivityRules.dayOfWeekOf(DATE);

        Assertions.assertTrue(ActivityRules.findOverlaps(dao, DATE, day, 11, 1, null).isEmpty());
        Assertions.assertTrue(ActivityRules.findOverlaps(dao, DATE, day, 8, 1, null).isEmpty());
        Assertions.assertEquals(1, ActivityRules.findOverlaps(dao, DATE, day, 10, 1, null).size());
        Assertions.assertEquals(1, ActivityRules.findOverlaps(dao, DATE, day, 7, 5, null).size());
        Assertions.assertTrue(ActivityRules.findOverlaps(dao, DATE, day, 10, 1, "gym").isEmpty());
    }

    /**
     * Verifies that an activity found both on the date and in the routine is only listed once.
     */
    @Test
    public void testFindOverlapsDoesNotListAnActivityTwice() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        Activity yoga = new Activity("yoga", "Yoga", Activity.INDOOR, true, 7, 1, DATE, null);
        dao.addRecurring(yoga, Collections.singletonList(ActivityRules.dayOfWeekOf(DATE)));

        List<Activity> overlaps = ActivityRules.findOverlaps(
                dao, DATE, ActivityRules.dayOfWeekOf(DATE), 7, 1, null);

        Assertions.assertEquals(1, overlaps.size());
        Assertions.assertEquals("This overlaps with: Yoga (7:00-8:00).", ActivityRules.describeOverlaps(overlaps));
    }

    /**
     * Verifies that a recurring time range is checked against other recurring activities and
     * upcoming one-time activities on the same weekdays, but not past or other-day events.
     */
    @Test
    public void testCheckOverlapsOnDaysListsWeeklyAndUpcomingDatedConflicts() {
        LocalDate nextFriday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.FRIDAY));
        LocalDate lastFriday = LocalDate.now().with(TemporalAdjusters.previous(DayOfWeek.FRIDAY));
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 8, 1, "", null),
                Collections.singletonList("friday"));
        dao.addOneTime(new Activity("meet", "Meeting", Activity.INDOOR, true, 8, 2,
                nextFriday.toString(), null));
        dao.addOneTime(new Activity("past", "Past", Activity.INDOOR, true, 8, 1, lastFriday.toString(), null));
        dao.addOneTime(new Activity("sat", "Saturday", Activity.INDOOR, true, 8, 1,
                nextFriday.plusDays(1).toString(), null));
        dao.addOneTime(new Activity("late", "Late", Activity.INDOOR, true, 10, 1, nextFriday.toString(), null));

        String warning = ActivityRules.checkOverlapsOnDays(
                dao, Arrays.asList("monday", "friday"), 8, 1, null);

        Assertions.assertEquals("Every Friday: This overlaps with: Swim (8:00-9:00).\n"
                + nextFriday + " (Friday): This overlaps with: Meeting (8:00-10:00).", warning);
    }

    /**
     * Verifies that no warning is produced when nothing overlaps.
     */
    @Test
    public void testCheckOverlapsOnDaysReturnsNullWhenNothingOverlaps() {
        InMemoryActivityDataAccess dao = new InMemoryActivityDataAccess();
        dao.addRecurring(new Activity("swim", "Swim", Activity.INDOOR, true, 8, 1, "", null),
                Collections.singletonList("friday"));

        Assertions.assertNull(ActivityRules.checkOverlapsOnDays(
                dao, Collections.singletonList("monday"), 8, 1, null));
        Assertions.assertNull(ActivityRules.checkOverlapsOnDays(
                dao, Collections.singletonList("friday"), 8, 1, "swim"));
    }
}
