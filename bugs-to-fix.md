# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 103. A declined or unpayable free-cast tax still logs a second "declines" line

**Status:** open · **Found:** 2026-12-13, fixing entry 102 (an abandoned free cast's double log line): reading
`PayFreeCastCostIncreaseHandler` and `MayCastHandlerService`'s decline paths

**Failing tests:**
- None yet. Add to `KariZevsExpertiseTest` (or another free hand offer): declining to pay Thalia, Guardian of Thraben's tax
  after choosing targets logs one line. Add a library-top free cast whose tax can't be paid before targets: one line, and none
  saying the player declined.

**What the rules require.** Nothing in the rules; the log should say once, truthfully, why the spell isn't cast. A player who
declines the payment after choosing targets gets "<player> doesn't pay the cost increase of X." followed by a "declines to
cast…" line, and the library-top early-unpayable path logs "can't be cast: its cost increase can't be paid." followed by
"declines to play X", though the player declined nothing. Read from the code.
