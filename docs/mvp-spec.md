# pairup — MVP Spec

**Status:** agreed scope, not yet implemented
**Date:** 2026-08-15

## What pairup is

A mobile app for finding a stranger nearby to do a short, everyday thing with — share a
rickshaw fare, split an oversized restaurant portion, walk, go to the gym, or just talk.

The core loop, stripped to its essentials:

> **post an intent → find someone nearby with a compatible intent → meet → prove you met**

Everything else (NID verification, QR/NFC, fare splitting, groups) is layered on later.
The MVP does exactly this loop and nothing else.

### Motivating use cases

- Travelling A → B by rickshaw and wanting to split the fare.
- Wanting to eat at a restaurant where the portion is too large for one person — share the
  food, the cost, and the experience.
- Wanting company for a walk, a gym session, or a conversation.

## Product decisions

| Decision | Choice | Why |
|---|---|---|
| Matching model | Request board: post → others express interest → poster accepts | Works at low density. Swipe or Uber-style dispatch need liquidity we won't have. |
| Time model | Scheduled time windows, not instant dispatch | A window of hours matches at low density; a window of minutes does not. Instant is just a very short window. |
| Identity (MVP) | Name, age, gender (self-declared) + email/password | No phone, no OTP, no NID. Verification comes later behind an interface. |
| Gender restriction | **None platform-wide.** Per-request `pref_gender` instead. | The user decides per situation rather than the platform deciding for everyone. |
| Communication | Canned messages only (no free chat) | Covers "running late" / "I'm here" — the coordination failures that poison trust — with no moderation burden. |
| Pairup size | 1:1 (`capacity` column exists, hard-coded to 1) | Groups (meal shares, gym) come later; the schema is ready. |
| Meeting point | Midpoint snapped to a curated public meetup point | Human-readable landmark without paying for a places API; keeps meetings public. |
| Verification | Single 6-digit code, one direction | B can only type it standing in front of A's screen. Two-way proves nothing extra. |

## Flow

```
A posts a request                          → request: OPEN
B sees it in the feed, taps "I'm interested"  → interest: PENDING, push to A
A accepts                                  → MATCHED (request closes to everyone else)
App computes and shows both a meeting point
(optional) canned messages: "On my way" / "5 min late" / "I'm here" / "Can't make it"
They meet. A's screen shows a 6-digit code. B types it in.
                                           → VERIFIED — pairup complete
```

Symmetric by design: A can equally browse and express interest on B's request. Push
notification is what makes the "someone selected me" direction work.

## Feed rules

Given a searcher with a desired location and time window, a request appears in the feed
only if **all** of the following hold:

1. `status = OPEN` and not expired
2. Within the searcher's radius of their **desired** location — default **3 km**, slider at
   1 / 3 / 5 / 10 km
3. **Time windows overlap** — a hard filter, never shown to the user. A 6–7pm searcher must
   not see a 9–10pm request.
4. Searcher matches the poster's `pref_gender` / `pref_age_min` / `pref_age_max`
5. Poster matches the searcher's own filters (activity, gender, age)

Rules 4 and 5 are enforced **server-side**, not merely applied as display filters.

Requests expire automatically when their time window ends. A stale feed is the fastest way
to lose users.

## Activities (fixed list)

Rickshaw / CNG share · Meal share · Walk · Gym · Study · Just talk

Fixed rather than free-text: filtering actually works, and we learn which activities have
real demand.

## Screens

1. **Signup** — name, age, gender → email, password
2. **Login**
3. **Feed** — nearby requests, filter bar (activity, gender, age, radius)
4. **Create request** — activity, location picker (map, defaults to current), time window,
   preferences
5. **Request detail** — poster, activity, time, distance → "I'm interested"
6. **My requests** — own requests with incoming interests to accept
7. **Match** — meeting point, map, countdown, canned messages, my code / enter their code
8. **Verified** — done state
9. **Profile** — minimal

## Data model

```
users(id, name, age, gender, email, password_hash, created_at)

requests(id, user_id, activity, location geography(Point), location_label,
         window_start, window_end, capacity = 1,
         pref_gender, pref_age_min, pref_age_max,
         status, created_at)                  -- OPEN | MATCHED | EXPIRED | CANCELLED

interests(id, request_id, from_user_id, status, created_at)
                                              -- PENDING | ACCEPTED | DECLINED

matches(id, request_id, user_a, user_b, meet_point, meet_label,
        verify_code, verified_at, status)     -- MATCHED | VERIFIED | NO_SHOW

messages(id, match_id, from_user_id, canned_key, created_at)

reports(id, reporter_id, reported_id, match_id, reason, created_at)

meetup_points(id, name, location geography(Point), area)   -- curated, hand-seeded
```

## Meeting point algorithm

1. Compute the geometric midpoint of the two desired locations.
2. Snap to the nearest entry in `meetup_points` within ~1 km.
3. If nothing is in range, fall back to a map pin with a reverse-geocoded address label.

Seed 50–100 recognizable public spots for the launch area (mosque gates, café fronts,
market entrances, campus buildings, park gates). An afternoon of hand-curation, and it
makes the feature feel good instead of janky.

## Safety (required in v1, not deferred)

Mixed-gender pairing is allowed, so these are not optional:

- Per-request `pref_gender`, enforced server-side
- **Block and report** — a reported user's requests are permanently hidden from the reporter
- Meeting points restricted to public places (falls out of the curated-points design)
- The verification code doubles as the trust primitive: proof a meeting actually happened,
  which is what ratings and reputation hang off later

## Explicitly out of scope for MVP

- NID verification and video liveness — see below
- Free-form chat
- QR / NFC verification (the 6-digit code is functionally identical, ~100× less work)
- Fare splitting or payments
- Group pairups (3+)
- Ratings and reputation

## NID verification — plan for it, don't block on it

Programmatic NID verification against the Election Commission goes through licensed
partners (Porichoy and similar) or a direct EC agreement: registered company, signed
agreement, per-lookup fees, review process. Not obtainable in week one.

Therefore: put identity behind an interface in `commonMain` — `IdentityVerifier`, with an
`EmailPasswordVerifier` implementation now and an `NidVerifier` implementation later. The
signup flow keeps a slot for the verification step that is currently a no-op. When API
access arrives it plugs in without reworking the app.

## Go-to-market: density beats features

The biggest risk is not technical, it is liquidity. A rickshaw share needs someone on the
same route at the same time. With 50 users spread across Dhaka, that request gets zero
responses and the user never returns.

- **Launch hyper-local.** One campus, one office building, one neighbourhood. 200 users in
  Banani beats 5,000 scattered nationwide.
- **Lead with scheduled activities** (gym tomorrow 7am, dinner Friday) — they match at low
  density. Keep rickshaw share in the list because it is the story that sells the app, but
  don't let it define the UX.

## Build phases

1. **Local-only slice** — full Compose UI for the whole flow against a fake in-memory
   repository. No backend. Proves the UX and is demoable immediately.
2. **Backend** — Supabase (Postgres + PostGIS): real `ST_DWithin` radius queries, row-level
   security, plain REST that Ktor Client talks to from `commonMain` with no
   platform-specific SDK. Swap the fake repositories for real ones.
3. **Push + safety** — FCM, block/report.
4. **Trust layer** — NID via a licensed partner, liveness video.
5. **iOS** — once Xcode is installed; `commonMain` should carry the large majority across.

All data access sits behind repository interfaces in `commonMain` so the backend stays
swappable — the same discipline as the existing `expect`/`actual` convention.
