[CmdletBinding()]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('\A[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9_.-]+\z')]
    [string] $Repository,

    [switch] $Preview
)

$ErrorActionPreference = 'Stop'

$issueData = @'
[
  {
    "id": "US-01",
    "title": "[US-01] Manage destinations and attractions",
    "sp": 5,
    "sprint": "Week 1",
    "body": "### User Story\n\nAs an administrator, I want to manage destinations and attractions so planning data stays current.\n\n### Acceptance Criteria\n\n- [ ] Create, edit, and deactivate destinations and attractions.\n- [ ] An attraction has interest tags, a positive duration, and a nonnegative cost.\n- [ ] Inactive attractions are excluded from new suggestions. Saved itineraries remain readable.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 1\n"
  },
  {
    "id": "US-02",
    "title": "[US-02] Manage opening hours and travel-time estimates",
    "sp": 5,
    "sprint": "Week 1",
    "body": "### User Story\n\nAs an administrator, I want to enter opening hours and travel estimates so itineraries use valid times.\n\n### Acceptance Criteria\n\n- [ ] A day can be closed or have multiple opening windows.\n- [ ] Reject overlapping or reversed windows and negative travel times.\n- [ ] Distinguish a missing estimate from a zero-minute leg.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 1\n"
  },
  {
    "id": "US-03",
    "title": "[US-03] Enter trip requirements",
    "sp": 3,
    "sprint": "Week 1",
    "body": "### User Story\n\nAs a traveler, I want to enter my trip requirements so planning reflects my time, budget, and interests.\n\n### Acceptance Criteria\n\n- [ ] Save and reopen dates, daily start points, and time windows.\n- [ ] Save interests with weights from 1 to 5 and a trip budget.\n- [ ] Accept a zero budget. Flag the field with missing or invalid data.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 1\n"
  },
  {
    "id": "US-04",
    "title": "[US-04] Restrict access to trips and catalog changes",
    "sp": 3,
    "sprint": "Week 1",
    "body": "### User Story\n\nAs a traveler, I want my trips to be private so other users cannot view or edit them.\n\n### Acceptance Criteria\n\n- [ ] Only authorized users can read or edit a trip.\n- [ ] Only administrators can edit the catalog.\n- [ ] The server rejects unauthorized direct requests.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 1\n"
  },
  {
    "id": "US-05",
    "title": "[US-05] Rank attraction recommendations",
    "sp": 3,
    "sprint": "Week 1",
    "body": "### User Story\n\nAs a traveler, I want ranked attractions so I can find places that match my interests and budget.\n\n### Acceptance Criteria\n\n- [ ] Rank attractions by preference match and cost.\n- [ ] Show matched interests, visit duration, and cost for each result.\n- [ ] Identical input gives the same order, including ties. Show an empty state when needed.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 1\n"
  },
  {
    "id": "US-06",
    "title": "[US-06] Detect and explain itinerary conflicts",
    "sp": 5,
    "sprint": "Week 2",
    "body": "### User Story\n\nAs a traveler, I want to see itinerary conflicts so I know what to fix.\n\n### Acceptance Criteria\n\n- [ ] Flag opening-hour, daily time, budget, duplicate-visit, and missing-leg conflicts.\n- [ ] Identify the affected visit, day, or trip.\n- [ ] Accept visits ending at closing time and costs equal to the budget.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 2\n"
  },
  {
    "id": "US-07",
    "title": "[US-07] Generate a feasible daily itinerary",
    "sp": 8,
    "sprint": "Week 2",
    "body": "### User Story\n\nAs a traveler, I want a daily itinerary so I have a feasible plan for my visits.\n\n### Acceptance Criteria\n\n- [ ] Show visit order, start and end times, and cost.\n- [ ] Include the first leg, travel between attractions, and waiting time.\n- [ ] A plan marked feasible has zero constraint violations.\n- [ ] Show empty days or a clear state when no visits can be scheduled.\n\n### Planning\n\n- **SP** 8\n- **Sprint** Week 2\n"
  },
  {
    "id": "US-08",
    "title": "[US-08] Edit visits and revalidate the itinerary",
    "sp": 5,
    "sprint": "Week 2",
    "body": "### User Story\n\nAs a traveler, I want to edit my itinerary so I can adjust my plans.\n\n### Acceptance Criteria\n\n- [ ] Add, remove, reorder, or move visits between days.\n- [ ] Recalculate both affected days after a move. Recheck time or budget changes.\n- [ ] A draft with conflicts can be saved and reopened.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 2\n"
  },
  {
    "id": "US-09",
    "title": "[US-09] View daily time and cost summaries",
    "sp": 3,
    "sprint": "Week 2",
    "body": "### User Story\n\nAs a traveler, I want time and cost summaries so I can review the plan before confirming it.\n\n### Acceptance Criteria\n\n- [ ] Daily summaries show visits, travel, waiting, and visit time.\n- [ ] The trip cost equals the sum of daily costs.\n- [ ] Show the remaining budget or overrun and specify which costs are included.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 2\n"
  },
  {
    "id": "US-10",
    "title": "[US-10] Confirm and reopen an itinerary",
    "sp": 3,
    "sprint": "Week 3",
    "body": "### User Story\n\nAs a traveler, I want to confirm my itinerary so I can reopen my final plan.\n\n### Acceptance Criteria\n\n- [ ] Confirm only a plan with at least one visit and zero violations.\n- [ ] A confirmed plan can be reopened.\n- [ ] Editing a confirmed plan returns it to draft.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 3\n"
  },
  {
    "id": "US-11",
    "title": "[US-11] Evaluate the planner against the ranking baseline",
    "sp": 5,
    "sprint": "Week 3",
    "body": "### User Story\n\nAs an evaluator, I want to rerun the comparison so I can verify itinerary quality.\n\n### Acceptance Criteria\n\n- [ ] Both methods use the same inputs and checker on at least 20 scenarios.\n- [ ] Record violations by type and preference coverage for every scenario.\n- [ ] Include aggregate results and sample plans in the report.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 3\n"
  },
  {
    "id": "US-12",
    "title": "[US-12] Run the application and tests from the README",
    "sp": 3,
    "sprint": "Week 3",
    "body": "### User Story\n\nAs a reviewer, I want to run the demo from the README so I can verify the submission.\n\n### Acceptance Criteria\n\n- [ ] A fresh checkout can initialize the database, seed it, run the app, and execute tests.\n- [ ] The README explains AI configuration.\n- [ ] The sample planning flow works without a map API.\n\n### Planning\n\n- **SP** 3\n- **Sprint** Week 3\n"
  },
  {
    "id": "US-13",
    "title": "[US-13] Prefill trip details from a Vietnamese description with AI",
    "sp": 5,
    "sprint": "Week 2",
    "body": "### User Story\n\nAs a traveler, I want to describe my trip in Vietnamese so AI can prefill the form.\n\n### Acceptance Criteria\n\n- [ ] AI extracts explicit values, such as converting \u201c800 ngh\u00ecn\u201d to 800,000 VND.\n- [ ] Missing or ambiguous values stay blank and are flagged.\n- [ ] The traveler reviews, edits, and confirms suggestions before saving.\n- [ ] A timeout or invalid response preserves existing input and allows manual entry.\n\n### Planning\n\n- **SP** 5\n- **Sprint** Week 2\n"
  }
]
'@
$issues = ConvertFrom-Json -InputObject $issueData

if ($Preview) {
    Write-Output "Preview for github.com/$Repository"
    $issues | Select-Object title, sp, sprint | Format-Table -AutoSize
    return
}

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw 'GitHub CLI (gh) is required. Install it and run gh auth login.'
}

$issueEndpoint = "repos/$Repository/issues?state=all&per_page=100"
$existingTitles = & gh api --hostname github.com --paginate $issueEndpoint --jq '.[] | select(.pull_request == null) | .title'
if ($LASTEXITCODE -ne 0) {
    throw "Could not list issues in github.com/$Repository. Check the repository name and GitHub CLI access."
}

$existingIds = @{}
foreach ($title in $existingTitles) {
    if ($title -match '^\[?(US-[0-9]{2})(?:\]|\s|:|$)') {
        $existingIds[$Matches[1]] = $true
    }
}

$bodyFile = [System.IO.Path]::GetTempFileName()
$utf8 = [System.Text.UTF8Encoding]::new($false)
$created = 0
$skipped = 0

try {
    foreach ($issue in $issues) {
        if ($existingIds.ContainsKey($issue.id)) {
            Write-Output "Skipped $($issue.id) (already exists)"
            $skipped++
            continue
        }

        [System.IO.File]::WriteAllText($bodyFile, $issue.body, $utf8)
        $url = & gh issue create --repo "github.com/$Repository" --title $issue.title --body-file $bodyFile
        if ($LASTEXITCODE -ne 0) {
            throw "Creation stopped at $($issue.id). Confirm the error, then rerun to resume."
        }

        $existingIds[$issue.id] = $true
        Write-Output "Created $($issue.id) $url"
        $created++
    }
} finally {
    [System.IO.File]::Delete($bodyFile)
}

Write-Output "Created $created issue(s). Skipped $skipped existing issue(s)."
