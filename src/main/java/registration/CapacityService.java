package registration;

import java.util.Objects;

public class CapacityService {

    public boolean isFull(Course course) {
        Objects.requireNonNull(course, "Course must not be null");
        return course.getEnrolledStudentIds().size() >= course.getCapacity();
    }

    public boolean isAlreadyEnrolled(Student student, Course course) {
        Objects.requireNonNull(student, "Student must not be null");
        Objects.requireNonNull(course, "Course must not be null");
        return course.getEnrolledStudentIds().contains(student.getId());
    }

    public void enroll(Student student, Course course) {
        Objects.requireNonNull(student, "Student must not be null");
        Objects.requireNonNull(course, "Course must not be null");
        if (isAlreadyEnrolled(student, course)) {
            throw new RegistrationException("Student already enrolled: " + student.getId());
        }
        if (!isFull(course)) {
            course.getEnrolledStudentIds().add(student.getId());
            student.getEnrolledCourses().add(course.getCode());
        }
    }
}