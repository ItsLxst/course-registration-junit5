# Contribution record

Group 6, SWE431 Software Testing and Validation.

| Member | Name | Area | Main class | Test class | Tests |
|---|---|---|---|---|---|
| 1 | Yasser Aji | Student ID and course code validation | `Validator` | `ValidatorTest`, `ValidatorRegressionTest` | 41 |
| 2 | Göknil Bilge | Enrollment eligibility and prerequisites | `EligibilityService` | `EligibilityServiceTest` | 9 |
| 3 | Deo Gratias | Course capacity and duplicate enrollment | `CapacityService` | `CapacityServiceTest` | 7 |
| 4 | Furkan Kındığılı | Course withdrawal | `WithdrawalService` | `WithdrawalServiceTest` | 10 |
| 5 | Mohammad Alnajjar | Waitlist and promotion | `WaitlistService` | `WaitlistServiceTest` | 17 |

Total: 84 JUnit test invocations, all passing. Each member wrote the code and the tests of their own area, and documented them in `docs/memberN/`.

## What each member did

- **Member 1:** implemented `Validator`; equivalence partitioning and boundary tests with parameterized tests and exception assertions; control-flow graph and basis paths of `isValidCourseCode`; regression test for defect D-01 (non-ASCII digits); wrote the README with the run instructions (member names and group number were added later by Member 2).
- **Member 2:** set up the GitHub repository and the project skeleton (`pom.xml`, domain classes, empty service classes); implemented `EligibilityService`; valid, invalid and boundary tests including a parameterized test; the group's enrollment decision table; control-flow graph and basis paths of `isEligible`; prepared the final submission package (contribution record, coverage report folder).
- **Member 3:** implemented `CapacityService`; capacity boundary tests, duplicate enrollment exception test and a parameterized capacity test.
- **Member 4:** implemented `WithdrawalService`; valid, invalid, boundary and waitlist-interaction tests using a test double; control-flow graph and basis paths of `withdraw`; regression test for the student record defect.
- **Member 5:** implemented `WaitlistService`; FIFO, boundary and exception tests; integration test with `WithdrawalService`; control-flow graph and basis paths of `promoteNext`; regression test for the student record defect.

## Where the required techniques are

| Requirement | Location |
|---|---|
| Parameterized test | `ValidatorTest.studentIdFormat` (Member 1), `EligibilityServiceTest.eligibilityDependsOnCompletedCourse` (Member 2), `CapacityServiceTest.isFull_boundaryCapacities_matchesExpected` (Member 3) |
| Exception assertion | `ValidatorTest.missingStudentIdThrows` (Member 1), `CapacityServiceTest.enroll_duplicateStudent_throwsRegistrationException` (Member 3), `WithdrawalServiceTest.withdrawThrowsWhenStudentNotEnrolled` (Member 4), `WaitlistServiceTest.addToWaitlistRejectsDuplicate` (Member 5) |
| Enrollment decision table | `docs/member2/test-design.md` (Member 2) |
| Control-flow graph and basis paths | `docs/member1/` (Member 1), `docs/member2/` (Member 2), `docs/member4/` (Member 4), `docs/member5/` (Member 5) |
| Regression test | `ValidatorRegressionTest` (Member 1), `WithdrawalServiceTest.regression_withdrawAlsoUpdatesStudentRecord` (Member 4), `WaitlistServiceTest.regression_promoteNextAlsoUpdatesStudentRecord` (Member 5) |