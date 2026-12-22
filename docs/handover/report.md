# TravelMate · Sprint 3 engineering report

TravelMate helps a traveler assemble a visit plan within daily time windows and an admission budget. The demo uses Đà Nẵng, a preset starting point and directional travel times. It does not require a map service. Travelers review AI suggestions before saving. Catalog administrators cannot open another user's private itinerary.

## A closure after confirmation

A museum that usually opens on Wednesdays closes on 2 June 2027. A new plan must avoid the museum that day. An existing plan must preserve the visit and warn its owner. TravelMate stores the closure separately and applies it when reading the plan. Removing the closure restores the original schedule. The [integration tests](../verification-sprint-3.md) cover access control, saved plans and the return to regular hours.

## Paired evaluation

The baseline appends each attraction in rank order to the first feasible day. TravelMate also considers insertion positions. Both use the same ranked inputs and constraint checker. We averaged coverage across all 20 scenarios, counting an empty plan as zero coverage. Each method produced 19 feasible plans and one empty plan. Neither recorded a constraint violation.

| Measure | Baseline | TravelMate |
| --- | ---: | ---: |
| Mean preference coverage | 62.5% | 70.8% |
| Visits | 90 | 98 |
| Travel minutes | 1,350 | 1,455 |

TravelMate visited eight more places and used 105 more travel minutes across the set. In SC-01, visiting B before A covered both interests while the baseline visited only A. In SC-20, all locations were closed. Zero violations alone would obscure that failure. The [paired results](../evidence/comparison.md) were identical before and after maintenance. Separate [closure cases](../evidence/closures.json) exercise the new rule.

## Performance and release limits

All 20 local generation requests for 100 attractions over seven days finished within three seconds. The slowest took 322 ms. The [measurements](../evidence/performance.json) exclude three warm-up requests. They describe one machine and sequential traffic.

The delivery candidate passed 99 backend, 38 frontend and 21 evaluation tests. The team still needs to review the change, repeat tests on the release commit, verify a clean installation and rehearse the demo. [Handover notes](demo.md) identify the outstanding evidence.
