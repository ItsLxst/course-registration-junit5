package registration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class CapacityServiceTest {

    @Test
    void enroll_whenCapacityAvailable_addsStudentToCourse() {
        CapacityService service = new CapacityService();
        Course course = new Course("SWE431", 2);
        Student student = new Student("S001", "Alice");

        service.enroll(student, course);

        assertTrue(service.isAlreadyEnrolled(student, course));
        assertEquals(1, course.getEnrolledStudentIds().size());
        assertFalse(service.isFull(course));
    }

    @Test
    void isFull_atExactCapacity_returnsTrueAndBlocksExtraStudent() {
        CapacityService service = new CapacityService();
        Course course = new Course("SWE431", 2);
        Student s1 = new Student("S001", "Alice");
        Student s2 = new Student("S002", "Bob");
        Student s3 = new Student("S003", "Charlie");

        service.enroll(s1, course);
        service.enroll(s2, course);
        assertTrue(service.isFull(course));

        service.enroll(s3, course);

        assertFalse(service.isAlreadyEnrolled(s3, course));
        assertEquals(2, course.getEnrolledStudentIds().size());
    }

    @Test
    void enroll_duplicateStudent_throwsRegistrationException() {
        CapacityService service = new CapacityService();
        Course course = new Course("SWE431", 3);
        Student student = new Student("S001", "Alice");
        service.enroll(student, course);

        assertThrows(RegistrationException.class, () -> service.enroll(student, course));
        assertEquals(1, course.getEnrolledStudentIds().size());
    }

    @ParameterizedTest
    @CsvSource({
        "2, 0, false",
        "2, 1, false",
        "2, 2, true",
        "1, 1, true"
    })
    void isFull_boundaryCapacities_matchesExpected(int capacity, int alreadyEnrolled, boolean expectedFull) {
        CapacityService service = new CapacityService();
        Course course = new Course("SWE431", capacity);
        for (int i = 1; i <= alreadyEnrolled; i++) {
            course.getEnrolledStudentIds().add("S00" + i);
        }

        assertEquals(expectedFull, service.isFull(course));
    }
}