package registration;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Member 5 - Waitlist and promotion.
 *
 * <p>The waitlist itself lives in {@link Course#getWaitlist()} as a queue of student ids
 * (first in, first out). Because {@link #promoteNext(Course)} only receives the course, it
 * cannot reach the promoted {@link Student} object to update that student's enrolled courses.
 * To fix this, {@link #addToWaitlist(Student, Course)} remembers the Student object, and
 * {@code promoteNext} uses it to update both sides of the enrollment.
 *
 * <p>Use one shared WaitlistService instance for the whole system (for example
 * {@code new WithdrawalService(waitlistService)}); a second instance does not know the students
 * that the first one waitlisted.
 */
public class WaitlistService {

    /** Students that were waitlisted through this service, keyed by "courseCode:studentId". */
    private final Map<String, Student> waitlistedStudents = new HashMap<>();

    private static String key(String courseCode, String studentId) {
        return courseCode + ":" + studentId;
    }

    /**
     * Adds the student to the end of the waitlist (duplicates are not allowed).
     *
     * @throws IllegalArgumentException if student or course is null
     * @throws RegistrationException if the student is already enrolled in the course
     *         or is already on its waitlist
     */
    public void addToWaitlist(Student student, Course course) {
        if (student == null || course == null) {
            throw new IllegalArgumentException("Student and course must not be null");
        }
        if (course.getEnrolledStudentIds().contains(student.getId())) {
            throw new RegistrationException(
                    "Student " + student.getId() + " is already enrolled in " + course.getCode());
        }
        if (course.getWaitlist().contains(student.getId())) {
            throw new RegistrationException(
                    "Student " + student.getId() + " is already on the waitlist of " + course.getCode());
        }

        course.getWaitlist().addLast(student.getId());
        waitlistedStudents.put(key(course.getCode(), student.getId()), student);
    }

    /**
     * Enrolls the student at the head of the waitlist and returns that student's id.
     * Returns null if the waitlist is empty.
     *
     * <p>The id is added to the course roster, and (when the student was waitlisted through this
     * service) the course code is added to the student's own enrolled courses.
     *
     * @throws IllegalArgumentException if course is null
     * @throws RegistrationException if the course is full; the waitlist is left unchanged
     */
    public String promoteNext(Course course) {
        if (course == null) {
            throw new IllegalArgumentException("Course must not be null");
        }
        if (course.getWaitlist().isEmpty()) {
            return null;
        }
        if (course.getEnrolledStudentIds().size() >= course.getCapacity()) {
            throw new RegistrationException("Course " + course.getCode() + " is full, cannot promote");
        }

        String studentId = course.getWaitlist().pollFirst();
        course.getEnrolledStudentIds().add(studentId);

        Student student = waitlistedStudents.remove(key(course.getCode(), studentId));
        if (student != null) {
            student.getEnrolledCourses().add(course.getCode());
        }
        return studentId;
    }

    /**
     * Returns the 1-based position of the student on the course waitlist (1 = next to be promoted),
     * or -1 if the student is not on the waitlist.
     *
     * @throws IllegalArgumentException if student or course is null
     */
    public int waitlistPosition(Student student, Course course) {
        if (student == null || course == null) {
            throw new IllegalArgumentException("Student and course must not be null");
        }
        int position = 1;
        Iterator<String> it = course.getWaitlist().iterator();
        while (it.hasNext()) {
            if (it.next().equals(student.getId())) {
                return position;
            }
            position++;
        }
        return -1;
    }
}
