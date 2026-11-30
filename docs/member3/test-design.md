# Test Design — Member 3 (Course Capacity & Duplicate Enrollment)

## 1. Scope & Class Under Test
- **Class Under Test:** `registration.CapacityService`
- **Test Class:** `registration.CapacityServiceTest`
- **Responsibilities Covered:**
  1. Checking whether a course has reached its maximum seat capacity (`isFull`).
  2. Checking whether a student is already enrolled in a course (`isAlreadyEnrolled`).
  3. Enrolling a student when capacity is available (`enroll`) and throwing `RegistrationException` on duplicate enrollment.

---

## 2. Test Design Techniques Applied
- **Equivalence Partitioning (EP):**
  - Valid enrollment when available seats remain (`enrolled < capacity`) and student is not yet enrolled.
  - Invalid duplicate enrollment when `studentId` is already present in `course.getEnrolledStudentIds()`.
  - Blocked enrollment when `enrolled == capacity` (course full).
- **Boundary Value Analysis (BVA):**
  - Parameterized boundary checks around capacity limits (`0/2`, `1/2`, `2/2`, `1/1`).

---

## 3. Test Cases Summary

| Test ID | Test Method | Technique | Input Scenario | Expected Outcome |
| :--- | :--- | :--- | :--- | :--- |
| TC-01 | `enroll_whenCapacityAvailable_addsStudentToCourse` | Equivalence Partitioning (Valid) | Course capacity = 2, 0 enrolled, enroll `S001` | Student added, `isAlreadyEnrolled` is `true`, `isFull` is `false` |
| TC-02 | `isFull_atExactCapacity_returnsTrueAndBlocksExtraStudent` | Boundary Value Analysis | Course capacity = 2, enroll `S001`, `S002`, then attempt `S003` | `isFull` is `true` at 2/2; `S003` is not added (size stays 2) |
| TC-03 | `enroll_duplicateStudent_throwsRegistrationException` | Equivalence Partitioning (Invalid) | Course capacity = 3, `S001` already enrolled, enroll `S001` again | Throws `RegistrationException`; enrolled count remains 1 |
| TC-04 | `isFull_boundaryCapacities_matchesExpected` | Parameterized BVA (`@CsvSource`) | `(2,0)->false`, `(2,1)->false`, `(2,2)->true`, `(1,1)->true` | Matches expected boolean capacity state for all boundary pairs |

---

## 4. Execution Results
- **Test Framework:** JUnit 5 (Jupiter)
- **Status:** All unit tests in `CapacityServiceTest` (and full suite 67/67) passed.
- **Evidence:** See `docs/member3/junit-results.png`.