# Member 2: enrollment eligibility and prerequisites

## Rules

`EligibilityService.isEligible(student, course)` returns `true` only if all of these hold:

- the student and the course are not null
- the student has not already completed the course
- the student has completed every prerequisite of the course

Invalid input (null) returns `false`. The Javadoc describes `isEligible` as a decision method based on "invalid input, prerequisites and already-completed courses", so invalid input is one condition of the decision, not an exception.

## Enrollment decision table

The decision covers the whole enrollment: first eligibility (`EligibilityService.isEligible`), then the registration rules (`CapacityService.enroll`).

| Condition / action | R1 | R2 | R3 | R4 | R5 | R6 |
|---|---|---|---|---|---|---|
| Student or course is null | Y | N | N | N | N | N |
| Course already completed | - | Y | N | N | N | N |
| All prerequisites completed (or none required) | - | - | N | Y | Y | Y |
| Student already enrolled in the course | - | - | - | Y | N | N |
| Course is full | - | - | - | - | Y | N |
| **Eligible** | false | false | false | true | true | true |
| **Enrollment result** | not allowed | not allowed | not allowed | `RegistrationException` | not enrolled, no exception | student enrolled |

"-" means the condition is not evaluated, because an earlier condition already decides the result.

R1 to R3 and the eligibility part of R4 to R6 are tested in `EligibilityServiceTest` (Member 2). The enrollment results are tested in `CapacityServiceTest` (Member 3): R4 by `enroll_duplicateStudent_throwsRegistrationException`, R5 by `isFull_atExactCapacity_returnsTrueAndBlocksExtraStudent`, R6 by `enroll_whenCapacityAvailable_addsStudentToCourse`.

## Tests (`EligibilityServiceTest`)

| ID | Test method | Type | Rule | Input | Expected | Justification |
|---|---|---|---|---|---|---|
| E1 | `eligibleWhenAllPrerequisitesCompleted` | Valid | R4-R6 | SWE201 needs SWE101; student completed SWE101 | true | All conditions are satisfied. |
| E2 | `notEligibleWhenPrerequisiteMissing` | Invalid | R3 | SWE201 needs SWE101; student completed nothing | false; `missingPrerequisites` contains SWE101 | A missing prerequisite blocks enrollment, and the missing set names exactly which one. |
| E3 | `eligibleWhenCourseHasNoPrerequisites` | Boundary (0 prerequisites) | R4-R6 | Course without prerequisites; student completed nothing | true | An empty prerequisite set is trivially satisfied. |
| E4 | `notEligibleWhenStudentIsNull` | Invalid | R1 | `isEligible(null, course)` | false | Invalid input is a decision condition and gives false. |
| E5 | `notEligibleWhenCourseAlreadyCompleted` | Invalid | R2 | Student already completed SWE201; apply for SWE201 (no prerequisites) | false | Without the "already completed" check the result would be true, so this test isolates that check. |
| E6 | `eligibilityDependsOnCompletedCourse` | Parameterized | R3, R4-R6 | SWE201 needs SWE101; student completed `SWE101` / `SWE102` / `swe101` | true / false / false | `SWE102` is a wrong course. `swe101` is a case boundary: course codes are case-sensitive. |
| E7 | `notEligibleWhenCourseIsNull` | Invalid | R1 | `isEligible(student, null)` | false | The null check covers both parameters, so the course side needs its own test. |

**Totals:** 6 `@Test` methods + 1 parameterized test (3 rows) = 9 test invocations.

**Parameterized test:** E6 (`@CsvSource`).

## Control-flow graph and basis paths: `isEligible`

![CFG](cfg-isEligible.png)

Nodes N = 7 (6 statements/decisions + exit), edges E = 9, so V(G) = E - N + 2 = 9 - 7 + 2 = 4. There are 3 decisions, and 3 + 1 = 4 matches. `student == null` and `course == null` are separate nodes because `||` short-circuits.

| Path | Nodes | Situation | Feasible | Test |
|---|---|---|---|---|
| P1 | 1-3-exit | student is null | Yes | `notEligibleWhenStudentIsNull` |
| P2 | 1-2-3-exit | student given, course is null | Yes | `notEligibleWhenCourseIsNull` |
| P3 | 1-2-4-5-exit | course already completed | Yes | `notEligibleWhenCourseAlreadyCompleted` |
| P4 | 1-2-4-6-exit | all checks pass, result from `hasPrerequisites` | Yes | `eligibleWhenAllPrerequisitesCompleted` |

Each path uses at least one edge that no earlier path used, so the four paths are independent. All four are feasible, and together they cover all 9 edges.

## Evidence

- `junit-results.png`: JUnit run of the whole suite
- `coverage.png`: JaCoCo coverage of `EligibilityService`
- `cfg-isEligible.png`: control-flow graph of `isEligible`