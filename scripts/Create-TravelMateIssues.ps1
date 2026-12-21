[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('\A[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9_.-]+\z')]
    [string] $Repository,

    [switch] $Preview,

    [switch] $UpdateExisting
)

$ErrorActionPreference = 'Stop'

$issueData = @'
[
  {
    "id": "TECH-07",
    "title": "[TECH-07] Plan the three-week delivery",
    "sp": 2,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### Technical Task\n\nPlan the work and assign ownership for the Week 3 presentation.\n\n### Acceptance Criteria\n\n- [ ] Document estimates, implementation order, and dependencies through the presentation.\n- [ ] Give every team member an implementation task and a presentation responsibility.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 1\n- **Priority** Must\n"
  },
  {
    "id": "TECH-01",
    "title": "[TECH-01] Set up the project and sample data",
    "sp": 3,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### Technical Task\n\nPrepare the repository, work board, database, and initial design for the team.\n\n### Acceptance Criteria\n\n- [ ] Initialize the database and load at least one city with sample attractions.\n- [ ] Link requirements to the initial SRS and UML use-case and class models.\n- [ ] Run automated checks when code is pushed and retain results by commit.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 1\n- **Priority** Must\n"
  },
  {
    "id": "US-22",
    "title": "[US-22] Sign in",
    "sp": 3,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a user, I want to sign in so I can access the area for my role.\n\n### Acceptance Criteria\n\n- [ ] Valid traveler credentials open the trip list. Valid administrator credentials open the catalog.\n- [ ] An incorrect password shows a sign-in error and creates no session.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** TECH-01\n"
  },
  {
    "id": "US-23",
    "title": "[US-23] Sign out",
    "sp": 1,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a user, I want to end my session so I can keep my trips private on a shared device.\n\n### Acceptance Criteria\n\n- [ ] Signing out returns the user to the sign-in screen.\n- [ ] Requesting private data with the ended session requires authentication and returns no trip data.\n\n### Planning\n\n- **SP** 1\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-22\n"
  },
  {
    "id": "US-24",
    "title": "[US-24] Keep a valid session across page reloads",
    "sp": 2,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a user, I want to reload the page during a valid session so I can continue my work.\n\n### Acceptance Criteria\n\n- [ ] Reloading during a valid session preserves the account and the current screen.\n- [ ] Accessing private data after session expiry prompts sign-in and preserves saved itineraries.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-22\n"
  },
  {
    "id": "US-04",
    "title": "[US-04] Enforce permissions and protect private trips",
    "sp": 3,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want my trips to be private so I can manage my own plans.\n\n### Acceptance Criteria\n\n- [ ] A traveler can read, update, and reopen their own trip with the saved changes.\n- [ ] The server denies direct requests to read or edit another traveler's trip and preserves its data.\n- [ ] Catalog updates succeed for an administrator and are denied for a traveler.\n- [ ] Requests for private itineraries without a valid session require sign-in and return no private data.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-22\n"
  },
  {
    "id": "US-01",
    "title": "[US-01] Manage destinations and attractions",
    "sp": 5,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs an administrator, I want to manage destinations and attractions so planning data stays current.\n\n### Acceptance Criteria\n\n- [ ] Create an attraction with an interest category, positive duration, and nonnegative fee, and display its updated fee after editing.\n- [ ] Reject a missing interest category, zero duration, and negative fee with field-specific errors.\n- [ ] Exclude a deactivated attraction from new recommendations and keep historical itineraries readable.\n- [ ] Create, rename, and deactivate a city. Exclude inactive cities from new trips and keep existing trips accessible.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-04\n"
  },
  {
    "id": "US-02",
    "title": "[US-02] Manage opening hours and travel legs",
    "sp": 5,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs an administrator, I want to enter opening hours and travel estimates so itineraries use valid times.\n\n### Acceptance Criteria\n\n- [ ] Save and retrieve two separate opening windows and a closed day.\n- [ ] Reject overlapping or reversed windows and negative travel durations.\n- [ ] Use the time for the specified direction. Flag a missing leg and accept a recorded zero-minute leg.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-01\n"
  },
  {
    "id": "US-03",
    "title": "[US-03] Create a trip and enter its requirements",
    "sp": 3,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to enter my trip requirements so planning reflects my time, budget, and interests.\n\n### Acceptance Criteria\n\n- [ ] Save and reopen the destination, dates, daily start points and time windows, interests weighted 1\u20135, and trip budget. Accept a zero budget.\n- [ ] Flag the exact field for a missing start point, reversed dates, invalid daily hours, or weights outside 1\u20135, and retain the remaining inputs.\n- [ ] Offer only departure points configured for the selected city.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-01, US-04\n"
  },
  {
    "id": "US-05",
    "title": "[US-05] Rank attractions and view their details",
    "sp": 3,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want ranked attractions so I can find places that match my interests and budget.\n\n### Acceptance Criteria\n\n- [ ] Rank the lower-cost attraction first when preference scores tie. Show matching interests, visit duration, and cost on each card.\n- [ ] Break ties in score and cost by ascending attraction ID. Repeated runs produce the same order.\n- [ ] When no active attraction is eligible, show an empty state with a reason.\n- [ ] Attraction details show its name, description, matching interests, opening hours, cost, and duration.\n- [ ] Increasing the beach preference moves a beach attraction ahead of a same-price cultural attraction when its preference score becomes higher.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-03\n"
  },
  {
    "id": "US-06",
    "title": "[US-06] Detect itinerary violations",
    "sp": 5,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to see itinerary conflicts so I know what to fix.\n\n### Acceptance Criteria\n\n- [ ] Accept a visit ending exactly at its closing or daily limit and a trip costing exactly its budget.\n- [ ] Flag opening-hour, daily time, and budget violations against the affected visit, day, or trip.\n- [ ] Flag both a repeated attraction and a leg with missing travel data.\n- [ ] If A ends at 10:00, B starts at 10:05, and the leg takes 15 minutes, report a 10-minute shortfall on the A-to-B leg.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** US-02, US-03\n"
  },
  {
    "id": "TECH-08",
    "title": "[TECH-08] Prepare the evaluation fixtures",
    "sp": 2,
    "sprint": "Sprint 1",
    "priority": "Must",
    "body": "### Technical Task\n\nCreate a versioned evaluation dataset that both planners can use.\n\n### Acceptance Criteria\n\n- [ ] Generate 20 distinct scenario IDs. Generating the fixtures twice produces identical inputs.\n- [ ] If a scenario file is missing, report its ID and stop the evaluation.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 1\n- **Priority** Must\n- **Dependencies** TECH-01\n"
  },
  {
    "id": "TECH-02",
    "title": "[TECH-02] Implement the ranking baseline and record TDD",
    "sp": 3,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### Technical Task\n\nBuild the baseline and document the planning design and TDD evidence.\n\n### Acceptance Criteria\n\n- [ ] Process attractions in ranked order, try appending to the end of each day, skip infeasible visits, and use the same checker as TravelMate.\n- [ ] Record red, green, and refactor evidence. Provide the sequence diagram and rationale for the stack, heuristic, and Strategy pattern.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-05, US-06, TECH-08\n"
  },
  {
    "id": "US-07",
    "title": "[US-07] Generate a feasible daily itinerary",
    "sp": 8,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want a feasible itinerary by day so I can plan my visits.\n\n### Acceptance Criteria\n\n- [ ] For departure at 08:00, a 20-minute leg, a 09:00 opening, and a 60-minute visit, schedule 09:00\u201310:00 and show the visit order, fee, 40 minutes of waiting, and zero violations.\n- [ ] When all attractions are closed, show the empty day and block confirmation of the empty itinerary.\n- [ ] If A ends at 10:00 and the leg to B takes 25 minutes, a 30-minute visit at B starts no earlier than 10:25 and ends at 10:55 when scheduled at the earliest time.\n- [ ] In SC-01, the insertion planner schedules B then A, while the append-only baseline schedules only A.\n\n### Planning\n\n- **SP** 8\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-05, US-06\n"
  },
  {
    "id": "US-09",
    "title": "[US-09] Summarize itinerary time and costs",
    "sp": 3,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to review time and costs before I confirm my plan.\n\n### Acceptance Criteria\n\n- [ ] Show visit count and travel, waiting, and visit minutes per day. With fees of 30,000 and 50,000 VND and a budget of 100,000 VND, show 80,000 VND total and 20,000 VND remaining.\n- [ ] If the same itinerary has a 70,000 VND budget, show 10,000 VND over budget and identify the total as attraction fees.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-07\n"
  },
  {
    "id": "US-08",
    "title": "[US-08] Edit a draft itinerary",
    "sp": 5,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to edit my itinerary so I can adjust my plans.\n\n### Acceptance Criteria\n\n- [ ] Add, reorder, remove, and move visits across days. Update the order, legs, and totals of both affected days after a move.\n- [ ] After tightening daily hours or the budget, save and reopen the draft with its visits and new violations intact.\n- [ ] Moving a 60-minute visit to a day with only 20 minutes left flags the destination day. The source day no longer contains the moved visit.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-07, US-09\n"
  },
  {
    "id": "US-29",
    "title": "[US-29] Update trip requirements",
    "sp": 3,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to update dates, times, start points, budget, and interests so my plan reflects my needs.\n\n### Acceptance Criteria\n\n- [ ] After a time or budget change, update recommendations, revalidate the itinerary, and return it to draft if the confirmed plan was edited.\n- [ ] When shortening a trip would remove visits, warn before saving. Cancelling preserves the original dates and visits.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-08\n"
  },
  {
    "id": "US-31",
    "title": "[US-31] Regenerate an itinerary with a preview",
    "sp": 2,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to preview a new plan so I can decide whether to replace my itinerary.\n\n### Acceptance Criteria\n\n- [ ] Regenerate and preview a plan using updated inputs, then replace the stored itinerary and update totals once the traveler confirms.\n- [ ] Cancellation, a generation error, or an empty result preserves the previous itinerary and displays the outcome.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-29\n"
  },
  {
    "id": "US-10",
    "title": "[US-10] Confirm and reopen an itinerary",
    "sp": 2,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to confirm my itinerary so I can reopen my final plan.\n\n### Acceptance Criteria\n\n- [ ] Confirm a nonempty itinerary with zero violations. Reopening it preserves the confirmed state and visits.\n- [ ] An empty itinerary or one with violations remains unconfirmed.\n- [ ] Editing a confirmed visit returns the itinerary to draft and revalidates it.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-08, US-09\n"
  },
  {
    "id": "US-18",
    "title": "[US-18] List and reopen saved trips",
    "sp": 3,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to list my saved trips and reopen the right itinerary.\n\n### Acceptance Criteria\n\n- [ ] List destinations, dates, and statuses. Selecting a trip opens its matching saved data.\n- [ ] A traveler sees only trips they are authorized to access.\n- [ ] An account with no trips sees an empty state and a way to create a trip.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-03, US-10\n"
  },
  {
    "id": "US-13",
    "title": "[US-13] Prefill trip details from Vietnamese text with AI",
    "sp": 5,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### User Story\n\nAs a traveler, I want to describe my trip in Vietnamese so AI can prefill the form.\n\n### Acceptance Criteria\n\n- [ ] A clear budget of 800,000 VND is prefilled. If the traveler changes it to 900,000 VND, save the confirmed value only.\n- [ ] Flag missing or ambiguous fields and leave unknown values blank.\n- [ ] A timeout or malformed AI response preserves existing entries and allows manual input.\n- [ ] A Vietnamese prompt with a city, a date, and an interest prefills those fields correctly and requires review before saving.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-03\n"
  },
  {
    "id": "TECH-09",
    "title": "[TECH-09] Dry-run the comparison and tag the MVP",
    "sp": 2,
    "sprint": "Sprint 2",
    "priority": "Must",
    "body": "### Technical Task\n\nValidate the paired evaluation before the maintenance change CR-01.\n\n### Acceptance Criteria\n\n- [ ] Run both planners across the 20 scenarios and store 40 outputs using the same dataset version and checker.\n- [ ] Flag mismatched dataset versions and exclude the affected pair from aggregate results.\n- [ ] Tag the MVP version used for the pre-maintenance comparison.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 2\n- **Priority** Must\n- **Dependencies** US-07, TECH-02, US-18, US-13, US-31\n"
  },
  {
    "id": "TECH-05",
    "title": "[TECH-05] Implement date-specific attraction closures",
    "sp": 3,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### Technical Task\n\nApply maintenance change CR-01 and record its regression evidence.\n\n### Acceptance Criteria\n\n- [ ] On the date-specific closure, the planner excludes the attraction and flags it in any affected saved itinerary.\n- [ ] Normal opening hours still apply on other dates. Store regression results from before and after the change.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** TECH-09, US-10\n"
  },
  {
    "id": "US-11",
    "title": "[US-11] Compare TravelMate with the ranking baseline",
    "sp": 5,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### User Story\n\nAs an evaluator, I want to rerun both planners so I can verify itinerary quality.\n\n### Acceptance Criteria\n\n- [ ] Run both planners on the same 20 fixed scenarios using identical inputs and the same checker. Report paired outcomes, violations by type, preference coverage, aggregate results, and sample itineraries.\n- [ ] Report visit counts, travel minutes, and empty itineraries explicitly. An empty itinerary has 0% preference coverage.\n- [ ] If a paired result is missing, report the scenario ID and mark the comparison incomplete.\n- [ ] Count each matched interest category once. Two cultural visits cover 50% when culture and beach are the two selected categories.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** TECH-05, TECH-09\n"
  },
  {
    "id": "TECH-03",
    "title": "[TECH-03] Run integration tests and complete the test report",
    "sp": 5,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### Technical Task\n\nRecord integration and regression tests after the maintenance change.\n\n### Acceptance Criteria\n\n- [ ] Run automated coverage for creating, generating, editing, confirming, and reopening an itinerary. Record results for each step.\n- [ ] Test complete, incomplete, ambiguous, and failed AI requests. Link the PR, changes, and post-review regression results.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** TECH-05, US-13, US-18, US-31\n"
  },
  {
    "id": "TECH-04",
    "title": "[TECH-04] Measure itinerary generation performance",
    "sp": 2,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### Technical Task\n\nDefine and measure the planner's performance on the fixed benchmark.\n\n### Acceptance Criteria\n\n- [ ] Record the environment and run 20 measurements using up to 100 attractions and 7 days. At least 19 must complete in 3 seconds or less.\n- [ ] Record a failed result when only 18 of the 20 runs meet the time limit.\n\n### Planning\n\n- **SP** 2\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** TECH-05\n"
  },
  {
    "id": "TECH-10",
    "title": "[TECH-10] Verify installation from the README",
    "sp": 3,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### Technical Task\n\nDocument setup and prove that a reviewer can reproduce the demo and tests.\n\n### Acceptance Criteria\n\n- [ ] From a fresh checkout, follow the README to initialize the database, load sample data, run tests, and reproduce the demo without a map API.\n- [ ] Document how to configure AI. Verify that manual trip planning still works with AI disabled.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** TECH-03\n"
  },
  {
    "id": "TECH-06",
    "title": "[TECH-06] Prepare the demo and submission",
    "sp": 5,
    "sprint": "Sprint 3",
    "priority": "Must",
    "body": "### Technical Task\n\nPrepare the final demo, reports, and evidence for the presentation.\n\n### Acceptance Criteria\n\n- [ ] Deliver the English report and slides plus a live demo or narrated recording.\n- [ ] Trace implementation contributions for every member and disclose AI coding assistance if used.\n- [ ] Verify that the SRS, use-case diagram, class diagram, sequence diagram, and component diagram match the submitted release.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Sprint 3\n- **Priority** Must\n- **Dependencies** US-11, TECH-10, TECH-04\n"
  },
  {
    "id": "US-21",
    "title": "[US-21] Register a traveler account",
    "sp": 3,
    "sprint": "Unscheduled",
    "priority": "Should",
    "body": "### User Story\n\nAs a visitor, I want to create an account so I can save my personal trips.\n\n### Acceptance Criteria\n\n- [ ] Registering with a valid unused email and password creates exactly one Traveler account.\n- [ ] Registering again with the same email shows an error and leaves the original account unchanged.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Unscheduled\n- **Priority** Should\n- **Dependencies** US-22\n"
  }
]
'@
$issues = ConvertFrom-Json -InputObject $issueData

if ($Preview -and -not $UpdateExisting) {
    Write-Output "Preview for github.com/$Repository"
    $issues | Select-Object title, sp, sprint, priority | Format-Table -AutoSize
    return
}

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw 'GitHub CLI (gh) is required. Install it and run gh auth login.'
}

$issueEndpoint = "repos/$Repository/issues?state=all&per_page=100"
$existingRows = & gh api --hostname github.com --paginate $issueEndpoint --jq '.[] | select(.pull_request == null) | {number,title,body} | @json'
if ($LASTEXITCODE -ne 0) {
    throw "Could not list issues in github.com/$Repository. Check the repository name and GitHub CLI access."
}

$existingIssues = @{}
foreach ($row in $existingRows) {
    $existing = ConvertFrom-Json -InputObject $row
    if ($existing.title -match '^\[?((?:US|TECH)-[0-9]{2})(?:\]|\s|:|$)') {
        $id = $Matches[1]
        $existingIssues[$id] = @($existingIssues[$id] | Where-Object { $_ }) + @($existing)
    }
}

$plan = foreach ($issue in $issues) {
    $sameId = $existingIssues[$issue.id]
    if (!$sameId) {
        [pscustomobject]@{ Action = 'Create'; Issue = $issue; Number = $null }
        continue
    }

    if ($UpdateExisting -and $sameId.Count -gt 1) {
        throw "Multiple GitHub issues match $($issue.id): $($sameId.number -join ', '). Resolve the duplicate before syncing."
    }

    $existing = $sameId[0]
    $currentBody = ([string]$existing.body).Replace("`r`n", "`n").TrimEnd()
    $action = 'Skip'
    if ($UpdateExisting -and ($existing.title -cne $issue.title -or $currentBody -cne $issue.body.TrimEnd())) {
        $action = 'Update'
    }
    [pscustomobject]@{ Action = $action; Issue = $issue; Number = $existing.number }
}

if ($Preview) {
    Write-Output "Sync preview for github.com/$Repository"
    $plan | Select-Object Action, Number, @{Name='Title'; Expression={$_.Issue.title}} | Format-Table -AutoSize
    return
}

$bodyFile = [System.IO.Path]::GetTempFileName()
$utf8 = [System.Text.UTF8Encoding]::new($false)
$created = 0
$updated = 0
$skipped = 0

try {
    foreach ($item in $plan) {
        $issue = $item.Issue
        if ($item.Action -eq 'Skip') {
            Write-Output "Skipped $($issue.id) (#$($item.Number))"
            $skipped++
            continue
        }

        [System.IO.File]::WriteAllText($bodyFile, $issue.body, $utf8)
        if ($item.Action -eq 'Update') {
            $url = & gh issue edit $item.Number --repo "github.com/$Repository" --title $issue.title --body-file $bodyFile
            if ($LASTEXITCODE -ne 0) {
                throw "Update stopped at $($issue.id) (#$($item.Number)). Confirm the error, then rerun to resume."
            }
            Write-Output "Updated $($issue.id) $url"
            $updated++
            continue
        }

        $url = & gh issue create --repo "github.com/$Repository" --title $issue.title --body-file $bodyFile
        if ($LASTEXITCODE -ne 0) {
            throw "Creation stopped at $($issue.id). Confirm the error, then rerun to resume."
        }

        Write-Output "Created $($issue.id) $url"
        $created++
    }
} finally {
    [System.IO.File]::Delete($bodyFile)
}

Write-Output "Created $created issue(s). Updated $updated issue(s). Skipped $skipped existing issue(s)."
