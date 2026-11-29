# Member 4: course withdrawal

## Rules

`WithdrawalService.withdraw(student, course)`:

- removes the student from the course roster (`course.getEnrolledStudentIds()`) and the course from the student's own record (`student.getEnrolledCourses()`)
- if the course's waitlist is not empty, calls `WaitlistService.promoteNext(course)` so the freed seat goes to the next student
- throws `RegistrationException` if the student is not enrolled; a student who is only on the waitlist is not enrolled
- throws `IllegalArgumentException` if the student or the course is null, the same shared rule as `Validator`

`promoteNext` is only called when the waitlist is not empty. Because of this, the withdrawal tests with an empty waitlist do not depend on Member 5's code.

## Techniques and why

Equivalence partitioning: each input is split into classes that should behave the same. One test per class is enough.

| Input | Classes |
|---|---|
| Student | null, not enrolled, only on the waitlist, enrolled |
| Course | null, valid |
| Enrolled students | 1 (lower boundary), between, equal to capacity (full, upper boundary) |
| Waitlist | empty, not empty |
| Withdrawals by the same student | first, repeated |

Boundary value analysis: the roster size changes by exactly one, so the two edges are tested: the last student leaving (1 → 0) and a student leaving a full course (capacity → capacity − 1).

State checks: every test checks the state after the call, not only the result. A rejected withdrawal must leave the roster and the waitlist unchanged.

Test isolation: students are enrolled by adding them directly to the course and student collections (`enrollDirectly`), not through `CapacityService.enroll`, so these tests depend only on `WithdrawalService`. The waitlist tests use a test double, `RecordingWaitlistService`, which only records calls to `promoteNext`.

## Tests (`WithdrawalServiceTest`)

Setup: course `SWE431` with capacity 3; students Ayse (`20231234`), Mehmet (`20235678`) and, in W7, Can (`20239999`).

| ID | Test method | Type | Input | Expected | Justification |
|---|---|---|---|---|---|
| W1 | `withdrawRemovesStudentFromCourse` | Valid | Ayse and Mehmet enrolled; withdraw Ayse | Ayse removed, Mehmet still enrolled, roster size 1 | Only the withdrawing student's seat is freed; other students are not affected. |
| W2 | `withdrawThrowsWhenStudentNotEnrolled` | Invalid, exception | Only Mehmet enrolled; withdraw Ayse | `RegistrationException` whose message contains Ayse's ID; roster unchanged | This is the rule in the Javadoc. A rejected withdrawal must not change any state. |
| W3 | `secondWithdrawalOfSameStudentThrows` | Invalid, repeated action | Ayse enrolled; withdraw Ayse twice | First call succeeds, second throws `RegistrationException`; roster empty | After the first call the student is no longer enrolled, so the same action must now be rejected. |
| W4 | `waitlistedStudentCannotWithdraw` | Invalid, exception | Mehmet enrolled; Ayse only on the waitlist; withdraw Ayse | `RegistrationException`; Ayse still first on the waitlist (size 1); roster size 1 | Being on the waitlist is not being enrolled, and `withdraw` must not change the waitlist (Member 5's area). |
| W5 | `withdrawRejectsNullInput` | Invalid, exception | Ayse enrolled; `withdraw(null, course)` and `withdraw(ayse, null)` | `IllegalArgumentException` for both; Ayse still enrolled | Null input is rejected before any state changes. Both parameters are checked. |
| W6 | `withdrawingLastStudentLeavesCourseEmpty` | Boundary (1 → 0) | Only Ayse enrolled; withdraw Ayse | Roster empty; capacity still 3 | Lower boundary: the last student can leave and the course stays valid. |
| W7 | `withdrawFromFullCourseFreesExactlyOneSeat` | Boundary (full → capacity − 1) | 3 of 3 enrolled (checked first); withdraw Mehmet | Roster size 2; Mehmet removed | Upper boundary: leaving a full course frees exactly one seat. |
| W8 | `withdrawPromotesNextStudentWhenWaitlistNotEmpty` | Valid, waitlist | Ayse enrolled; Mehmet on the waitlist; test double | `promoteNext` called exactly once, with this course | A freed seat must be offered to the waitlist. |
| W9 | `withdrawDoesNotPromoteWhenWaitlistEmpty` | Valid, waitlist | Ayse enrolled; empty waitlist; test double | `promoteNext` not called | There is nobody to promote. |
| W10 | `regression_withdrawAlsoUpdatesStudentRecord` | Regression | Ayse enrolled in `SWE431` and `SWE432`; withdraw Ayse from `SWE431` | `SWE431` removed from Ayse's record; `SWE432` still there | Guards against the defect below, and checks that other enrollments are not affected. |

**Exception assertions:** W2, W3, W4 and W5 use `assertThrows`.

## Control-flow graph and basis paths: `withdraw`

![CFG](cfg-withdraw.png)

Nodes N = 9 (8 statements/decisions + exit), edges E = 12, so V(G) = E - N + 2 = 12 - 9 + 2 = 5. There are 4 decisions (nodes 1, 2, 4, 7), and 4 + 1 = 5 matches. `student == null` and `course == null` are separate nodes because `||` short-circuits.

| Path | Nodes | Situation | Feasible | Test |
|---|---|---|---|---|
| P1 | 1-3-exit | student is null | Yes | `withdrawRejectsNullInput`, call `withdraw(null, course)` |
| P2 | 1-2-3-exit | student given, course is null | Yes | `withdrawRejectsNullInput`, call `withdraw(ayse, null)` |
| P3 | 1-2-4-5-exit | student not enrolled | Yes | `withdrawThrowsWhenStudentNotEnrolled` |
| P4 | 1-2-4-6-7-exit | enrolled, waitlist empty | Yes | `withdrawDoesNotPromoteWhenWaitlistEmpty` |
| P5 | 1-2-4-6-7-8-exit | enrolled, waitlist not empty | Yes | `withdrawPromotesNextStudentWhenWaitlistNotEmpty` |

Each path uses at least one edge that no earlier path used, so the five paths are independent. All five are feasible, and together they cover all 12 edges. The other tests run the same paths with different data (W3 and W4 follow P3; W1, W6, W7 and W10 follow P4).

## Regression test: student record not updated (`regression_withdrawAlsoUpdatesStudentRecord`)

The defect: `withdraw()` removed the student from the course roster but did not remove the course from the student's own `enrolledCourses`. After a withdrawal, the course said the student had left, while the student record still listed the course.

With the line `student.getEnrolledCourses().remove(course.getCode());` commented out, the regression test fails (9 passed, 1 failed, `Expected: false, Actual: true`, because `SWE431` is still in Ayse's record). After the line is restored, all 10 tests pass. The test stays in the suite so the bug can't come back.

Evidence: `regression-before-fix.png` and `regression-after-fix.png` in this folder.

## Evidence

- `junit-results.png`: JUnit run of `WithdrawalServiceTest`
- `coverage.png`: coverage of `WithdrawalService` from `WithdrawalServiceTest`: 100% methods (3/3), 100% lines (15/15), 100% branches (8/8)
- `cfg-withdraw.png`: control-flow graph of `withdraw`
- `regression-before-fix.png`, `regression-after-fix.png`: regression test with the defect and after the fix

## Totals

10 test invocations (10 `@Test` methods): 1 valid removal, 4 invalid input or state, 2 boundary, 2 waitlist interaction, 1 regression.
