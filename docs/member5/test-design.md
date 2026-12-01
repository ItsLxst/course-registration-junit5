# Member 5: waitlist and promotion

## Rules

The waitlist is the queue `course.getWaitlist()` (student ids, first in, first out). `WaitlistService`:

- `addToWaitlist(student, course)`: adds the student to the end of the queue.
  - throws `IllegalArgumentException` if the student or the course is null
  - throws `RegistrationException` if the student is already enrolled in the course or already on its waitlist
- `promoteNext(course)`: removes the student at the head of the queue, adds the id to the course roster and the course code to that student's `enrolledCourses`, and returns the id.
  - returns `null` if the waitlist is empty
  - throws `IllegalArgumentException` if the course is null
  - throws `RegistrationException` if the course is full; nobody is promoted and the waitlist is unchanged
- `waitlistPosition(student, course)`: returns the 1-based position (1 = next to be promoted), or `-1` if the student is not on the waitlist.
  - throws `IllegalArgumentException` if the student or the course is null

Interaction with Member 4: `WithdrawalService.withdraw` calls `promoteNext(course)` itself when the waitlist is not empty, so nothing else needs to call `promoteNext` after a withdrawal. `withdraw` must be given the same `WaitlistService` instance that was used for `addToWaitlist` (`new WithdrawalService(waitlistService)`).

### Design decisions

- **Student record on promotion.** `promoteNext` only receives the `Course`, and the waitlist stores ids, so it cannot reach the promoted `Student` object. `addToWaitlist` does receive the `Student`, so `WaitlistService` remembers it there and uses it in `promoteNext` to update `student.getEnrolledCourses()`. The method signature is unchanged, so Member 4's test double (`RecordingWaitlistService`) still works.
- **Limit of that fix.** If an id was put on the waitlist directly (`course.getWaitlist().addLast(id)`) or a different `WaitlistService` instance is used, the student object is unknown: the roster is still updated, but the student's own record is not. Test L15 documents this.
- **Full course.** `promoteNext` on a full course is a broken registration rule, so it throws `RegistrationException` (shared rule) instead of silently doing nothing.
- **Position.** 1-based, and `-1` for "not on the waitlist", because asking is not a rule violation.

## Techniques and why

Equivalence partitioning: each input is split into classes that should behave the same. One test per class is enough.

| Input | Classes |
|---|---|
| Student | null, already enrolled, already on the waitlist, new |
| Course | null, valid |
| Waitlist | empty, 1 student (boundary), several students |
| Course seats | full, one seat free (boundary), more than one free |
| Position query | null input, not on the waitlist, on the waitlist (first, later) |

Boundary value analysis: the waitlist and the roster change by exactly one, so the edges are tested: waitlist 1 → 0 (the last student is promoted), empty waitlist, and roster capacity − 1 → capacity (the last free seat is filled).

State checks: every test checks the state after the call, not only the result. A rejected call must leave the waitlist, the roster and the student record unchanged.

Test isolation: students are enrolled by adding them directly to the course and student collections (`enrollDirectly`), not through `CapacityService.enroll`, so these tests depend only on `WaitlistService`. Only L16 uses `WithdrawalService`, on purpose, to test the two members' code together.

## Tests (`WaitlistServiceTest`)

Setup: course `SWE431` with capacity 2; students Ayse (`20231234`), Mehmet (`20235678`), Can (`20239999`) and Zeynep (`20230001`, used to fill seats).

| ID | Test method | Type | Input | Expected | Justification |
|---|---|---|---|---|---|
| L1 | `addToWaitlistAppendsToEnd` | Valid | Add Ayse, then Mehmet | Queue is [Ayse, Mehmet] | New students join at the end; order is the whole point of a waitlist. |
| L2 | `promoteNextEnrollsHeadOfWaitlist` | Valid | Zeynep enrolled (1 of 2); waitlist [Ayse, Mehmet]; promote | Returns Ayse's id; Ayse on the roster; queue is [Mehmet]; roster size 2 | The head gets the seat, leaves the queue, and the next student stays waiting. |
| L3 | `promoteNextFollowsFirstInFirstOutOrder` | Valid | Course with capacity 5; waitlist [Ayse, Mehmet, Can]; promote three times | Ids returned in order Ayse, Mehmet, Can; waitlist empty | First in, first out over several promotions, not only the first. |
| L4 | `waitlistPositionIsOneBasedAndMovesUp` | Valid | Waitlist [Ayse, Mehmet, Can]; positions; promote; positions again | 1, 2, 3; then Mehmet 1, Can 2 | Positions are 1-based and move up when someone ahead leaves. |
| L5 | `addToWaitlistRejectsDuplicate` | Invalid, exception | Ayse on the waitlist; add Ayse again | `RegistrationException` whose message contains Ayse's ID; queue unchanged | Duplicates are not allowed (Javadoc). A rejected call must not change state. |
| L6 | `addToWaitlistRejectsAlreadyEnrolledStudent` | Invalid, exception | Ayse enrolled; add Ayse | `RegistrationException`; waitlist empty | An enrolled student already has a seat. |
| L7 | `addToWaitlistRejectsNullInput` | Invalid, exception | `addToWaitlist(null, course)` and `addToWaitlist(ayse, null)` | `IllegalArgumentException` for both; waitlist empty | Shared rule: null input throws `IllegalArgumentException`. Both parameters are checked. |
| L8 | `promoteNextRejectsNullCourse` | Invalid, exception | `promoteNext(null)` | `IllegalArgumentException` | Same shared rule. |
| L9 | `promoteNextOnFullCourseThrowsAndKeepsWaitlist` | Invalid, exception | Course full (2 of 2); Ayse on the waitlist; promote | `RegistrationException`; waitlist still [Ayse]; roster size 2; Ayse's record unchanged | No free seat means no promotion, and the student must not lose their place. |
| L10 | `waitlistPositionRejectsNullInput` | Invalid, exception | `waitlistPosition(null, course)` and `waitlistPosition(ayse, null)` | `IllegalArgumentException` for both | Same shared rule. |
| L11 | `promoteNextOnEmptyWaitlistReturnsNull` | Boundary (empty) | Zeynep enrolled; empty waitlist; promote | Returns `null`; roster size 1 | Contract in the Javadoc; nothing changes. |
| L12 | `promotingLastWaitlistedStudentEmptiesWaitlist` | Boundary (1 → 0) | Waitlist [Ayse]; promote | Returns Ayse's id; waitlist empty; Ayse's position is -1 | Lower boundary: the last student leaves the queue. |
| L13 | `promoteNextFillsLastFreeSeat` | Boundary (capacity − 1 → capacity) | 1 of 2 enrolled; waitlist [Ayse]; promote | Roster size equals capacity | Upper boundary: the last free seat can be filled, the course becomes exactly full. |
| L14 | `waitlistPositionIsMinusOneWhenNotWaitlisted` | Boundary (not found) | Empty waitlist; then waitlist [Mehmet]; query Ayse (not waitlisted) and Zeynep (enrolled) | -1 each time | "Not on the waitlist" has one answer, whether the queue is empty, has others, or the student is enrolled. |
| L15 | `promoteNextWorksForIdAddedDirectlyToWaitlist` | Boundary (student object unknown) | Ayse's id added with `course.getWaitlist().addLast(...)`; promote | Returns the id; id on the roster; waitlist empty; no exception | Documents the limit of the fix: the roster is still correct when the service has no `Student` object. |
| L16 | `withdrawPromotesWaitlistedStudentEndToEnd` | Integration (with Member 4) | Full course (Ayse, Mehmet); Can waitlisted through the shared service; `withdraw(ayse)` | Ayse gone; Can on the roster and `SWE431` in Can's record; waitlist empty; roster size equals capacity | `withdraw` already calls `promoteNext`; checks the two members' code work together and the course stays full. |
| L17 | `regression_promoteNextAlsoUpdatesStudentRecord` | Regression | Zeynep enrolled; Ayse waitlisted; promote | `SWE431` in Ayse's `enrolledCourses` (exactly 1 entry) | Guards against the defect below. |

**Exception assertions:** L5 to L10 use `assertThrows`.

## Control-flow graph and basis paths: `promoteNext`

Decisions: `course == null` (1), `waitlist.isEmpty()` (2), `size >= capacity` (3), `student != null` (4). V(G) = decisions + 1 = 4 + 1 = 5, so five independent paths.

| Path | Situation | Feasible | Test |
|---|---|---|---|
| P1 | course is null | Yes | L8 |
| P2 | waitlist empty | Yes | L11 |
| P3 | waitlist not empty, course full | Yes | L9 |
| P4 | promoted, student object unknown | Yes | L15 |
| P5 | promoted, student object known | Yes | L2 (also L3, L12, L13, L16, L17) |

Each path uses at least one edge that no earlier path used, so the five paths are independent. All five are feasible. The same method for the other two methods:

| Method | Decisions | V(G) | Paths and tests |
|---|---|---|---|
| `addToWaitlist` | student null, course null (`\|\|` short-circuits), already enrolled, already on waitlist | 5 | student null and course null: L7; enrolled: L6; duplicate: L5; added: L1 |
| `waitlistPosition` | student null, course null, loop has next, id equals | 5 | null inputs: L10; empty queue: L14; not found after the loop: L14; found: L4 |

## Regression test: student record not updated on promotion (`regression_promoteNextAlsoUpdatesStudentRecord`)

The defect: `promoteNext()` put the promoted student on the course roster but did not add the course to the student's own `enrolledCourses`. `promoteNext` only receives the `Course`, so the first version had no way to reach the student. After a promotion, the course said the student was enrolled, while the student record did not list the course.

The fix: `addToWaitlist` stores the `Student` object, and `promoteNext` uses it to run `student.getEnrolledCourses().add(course.getCode());`. With that line removed, the regression test (and L16) fail; with the line in place they pass. The test stays in the suite so the bug can't come back.

## Evidence (to capture from `mvn clean test`)

- `junit-results.png`: JUnit run of `WaitlistServiceTest` (17 tests)
- `coverage.png`: coverage of `WaitlistService` from `WaitlistServiceTest` (`target/site/jacoco/index.html`)
- `cfg-promoteNext.png`: control-flow graph of `promoteNext`
- `regression-before-fix.png`, `regression-after-fix.png`: regression test with the line removed, and after it is restored

## Totals

17 test invocations (17 `@Test` methods): 4 valid, 6 invalid input or state, 5 boundary, 1 integration with Member 4, 1 regression.
