package registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Member 5 - Waitlist and promotion tests.
 *
 * Students are put into courses directly through the Course/Student collections
 * (not through CapacityService.enroll), so these tests depend only on WaitlistService
 * (and on WithdrawalService in the one integration test).
 */
class WaitlistServiceTest {

    private WaitlistService service;
    private Course course;      // capacity 2
    private Student ayse;
    private Student mehmet;
    private Student can;
    private Student zeynep;

    @BeforeEach
    void setUp() {
        service = new WaitlistService();
        course = new Course("SWE431", 2);
        ayse = new Student("20231234", "Ayse");
        mehmet = new Student("20235678", "Mehmet");
        can = new Student("20239999", "Can");
        zeynep = new Student("20230001", "Zeynep");
    }

    /** Enrolls the student on both sides: course roster and student record. */
    private static void enrollDirectly(Student student, Course course) {
        course.getEnrolledStudentIds().add(student.getId());
        student.getEnrolledCourses().add(course.getCode());
    }

    private List<String> waitlistIds() {
        return new ArrayList<>(course.getWaitlist());
    }

    // ---------- Valid ----------

    /** Expected: the student goes to the end of the queue; earlier students keep their places. */
    @Test
    void addToWaitlistAppendsToEnd() {
        service.addToWaitlist(ayse, course);
        service.addToWaitlist(mehmet, course);

        assertEquals(List.of(ayse.getId(), mehmet.getId()), waitlistIds());
    }

    /** Expected: the head of the waitlist gets the free seat, is returned, and leaves the waitlist. */
    @Test
    void promoteNextEnrollsHeadOfWaitlist() {
        enrollDirectly(zeynep, course); // 1 of 2: one seat free
        service.addToWaitlist(ayse, course);
        service.addToWaitlist(mehmet, course);

        String promoted = service.promoteNext(course);

        assertEquals(ayse.getId(), promoted);
        assertTrue(course.getEnrolledStudentIds().contains(ayse.getId()));
        assertEquals(List.of(mehmet.getId()), waitlistIds());
        assertEquals(2, course.getEnrolledStudentIds().size());
    }

    /** Expected: first in, first out. Students are promoted in the order they joined. */
    @Test
    void promoteNextFollowsFirstInFirstOutOrder() {
        Course bigCourse = new Course("SWE432", 5);
        service.addToWaitlist(ayse, bigCourse);
        service.addToWaitlist(mehmet, bigCourse);
        service.addToWaitlist(can, bigCourse);

        assertEquals(ayse.getId(), service.promoteNext(bigCourse));
        assertEquals(mehmet.getId(), service.promoteNext(bigCourse));
        assertEquals(can.getId(), service.promoteNext(bigCourse));
        assertTrue(bigCourse.getWaitlist().isEmpty());
    }

    /** Expected: positions are 1-based and move up when a student ahead is promoted. */
    @Test
    void waitlistPositionIsOneBasedAndMovesUp() {
        service.addToWaitlist(ayse, course);
        service.addToWaitlist(mehmet, course);
        service.addToWaitlist(can, course);

        assertEquals(1, service.waitlistPosition(ayse, course));
        assertEquals(2, service.waitlistPosition(mehmet, course));
        assertEquals(3, service.waitlistPosition(can, course));

        service.promoteNext(course); // ayse leaves the waitlist

        assertEquals(1, service.waitlistPosition(mehmet, course));
        assertEquals(2, service.waitlistPosition(can, course));
    }

    // ---------- Invalid ----------

    /** Expected: a student can only be on the waitlist once; the queue is unchanged. */
    @Test
    void addToWaitlistRejectsDuplicate() {
        service.addToWaitlist(ayse, course);

        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.addToWaitlist(ayse, course));

        assertTrue(ex.getMessage().contains(ayse.getId()));
        assertEquals(List.of(ayse.getId()), waitlistIds());
    }

    /** Expected: an enrolled student does not need a waitlist spot; rejected, waitlist unchanged. */
    @Test
    void addToWaitlistRejectsAlreadyEnrolledStudent() {
        enrollDirectly(ayse, course);

        assertThrows(RegistrationException.class, () -> service.addToWaitlist(ayse, course));

        assertTrue(course.getWaitlist().isEmpty());
    }

    /** Expected: null input is a programming error -> IllegalArgumentException, state unchanged. */
    @Test
    void addToWaitlistRejectsNullInput() {
        assertThrows(IllegalArgumentException.class, () -> service.addToWaitlist(null, course));
        assertThrows(IllegalArgumentException.class, () -> service.addToWaitlist(ayse, null));

        assertTrue(course.getWaitlist().isEmpty());
    }

    /** Expected: null course -> IllegalArgumentException. */
    @Test
    void promoteNextRejectsNullCourse() {
        assertThrows(IllegalArgumentException.class, () -> service.promoteNext(null));
    }

    /** Expected: no free seat -> RegistrationException; nobody is promoted and the waitlist is untouched. */
    @Test
    void promoteNextOnFullCourseThrowsAndKeepsWaitlist() {
        enrollDirectly(zeynep, course);
        enrollDirectly(mehmet, course); // 2 of 2: full
        service.addToWaitlist(ayse, course);

        assertThrows(RegistrationException.class, () -> service.promoteNext(course));

        assertEquals(List.of(ayse.getId()), waitlistIds());
        assertEquals(2, course.getEnrolledStudentIds().size());
        assertFalse(ayse.getEnrolledCourses().contains(course.getCode()));
    }

    /** Expected: null input -> IllegalArgumentException for both parameters. */
    @Test
    void waitlistPositionRejectsNullInput() {
        assertThrows(IllegalArgumentException.class, () -> service.waitlistPosition(null, course));
        assertThrows(IllegalArgumentException.class, () -> service.waitlistPosition(ayse, null));
    }

    // ---------- Boundary ----------

    /** Boundary: empty waitlist -> returns null, nothing changes. */
    @Test
    void promoteNextOnEmptyWaitlistReturnsNull() {
        enrollDirectly(zeynep, course);

        assertNull(service.promoteNext(course));

        assertEquals(1, course.getEnrolledStudentIds().size());
        assertTrue(course.getWaitlist().isEmpty());
    }

    /** Boundary 1 -> 0: promoting the only waitlisted student leaves an empty waitlist. */
    @Test
    void promotingLastWaitlistedStudentEmptiesWaitlist() {
        service.addToWaitlist(ayse, course);

        assertEquals(ayse.getId(), service.promoteNext(course));

        assertTrue(course.getWaitlist().isEmpty());
        assertEquals(-1, service.waitlistPosition(ayse, course));
    }

    /** Boundary capacity-1 -> capacity: the last free seat can be filled, making the course exactly full. */
    @Test
    void promoteNextFillsLastFreeSeat() {
        enrollDirectly(zeynep, course); // capacity - 1
        service.addToWaitlist(ayse, course);

        service.promoteNext(course);

        assertEquals(course.getCapacity(), course.getEnrolledStudentIds().size());
    }

    /** Boundary: a student who is not on the waitlist (waitlist empty or student enrolled) has position -1. */
    @Test
    void waitlistPositionIsMinusOneWhenNotWaitlisted() {
        enrollDirectly(zeynep, course);
        assertEquals(-1, service.waitlistPosition(ayse, course));   // empty waitlist

        service.addToWaitlist(mehmet, course);
        assertEquals(-1, service.waitlistPosition(ayse, course));   // waitlist has someone else
        assertEquals(-1, service.waitlistPosition(zeynep, course)); // enrolled, not waitlisted
    }

    /** Boundary: an id placed on the waitlist directly (no Student object known) is still enrolled on the roster. */
    @Test
    void promoteNextWorksForIdAddedDirectlyToWaitlist() {
        course.getWaitlist().addLast(ayse.getId());

        assertEquals(ayse.getId(), service.promoteNext(course));

        assertTrue(course.getEnrolledStudentIds().contains(ayse.getId()));
        assertTrue(course.getWaitlist().isEmpty());
    }

    // ---------- Integration with Member 4 (withdrawal) ----------

    /**
     * Expected: withdrawing from a full course with a waitlist hands the seat to the head of the waitlist,
     * on both sides, and the course stays full. withdraw already calls promoteNext, so nothing else is called.
     */
    @Test
    void withdrawPromotesWaitlistedStudentEndToEnd() {
        WithdrawalService withdrawal = new WithdrawalService(service); // same WaitlistService instance
        enrollDirectly(ayse, course);
        enrollDirectly(mehmet, course); // full
        service.addToWaitlist(can, course);

        withdrawal.withdraw(ayse, course);

        assertFalse(course.getEnrolledStudentIds().contains(ayse.getId()));
        assertTrue(course.getEnrolledStudentIds().contains(can.getId()));
        assertTrue(can.getEnrolledCourses().contains(course.getCode()));
        assertTrue(course.getWaitlist().isEmpty());
        assertEquals(course.getCapacity(), course.getEnrolledStudentIds().size());
    }

    // ---------- Regression ----------

    /**
     * Regression test.
     * Defect: promoteNext() added the promoted student to the course roster but did not add the course
     * to the student's own enrolledCourses (promoteNext only receives the Course), so the two records
     * disagreed after a promotion. With the defect present this test fails; after the fix it passes.
     */
    @Test
    void regression_promoteNextAlsoUpdatesStudentRecord() {
        enrollDirectly(zeynep, course);
        service.addToWaitlist(ayse, course);

        service.promoteNext(course);

        assertTrue(ayse.getEnrolledCourses().contains("SWE431"));
        assertEquals(1, ayse.getEnrolledCourses().size());
    }
}
