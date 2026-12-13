# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 83. A resolution cast with no legal graveyard targets is still cast, and graveyard targets come after payment

**Status:** open · **Found:** 2026-12-13, fixing entry 78 (hand-cast stamping after a graveyard choice): probing Epic Experiment
and reading `beginResolutionCastGraveyardTargetChoice` and the hand path

**Failing tests:**
- `EpicExperimentTest` (to add): Epic Experiment with X 3 exiles Death's Duet while one creature card is in the graveyard (it
  needs more targets than exist): Death's Duet isn't cast and stays exiled.

**What the rules require.** CR 601.2c and 734.1: a spell without enough legal targets can't be cast, and an illegal cast is
reversed. `beginResolutionCastGraveyardTargetChoice` catches the "not enough targets" exception and the cast goes on with no
targets; the check runs after the routes commit (on Chandra's exile path the mana is paid and the card moved). Needs a
side-effect-free "graveyard targets available" check used like `hasLegalModeOrTarget` on every route (about 25
`beginSacrificeCostIfNeeded` callers). Hand casts and paid resolution casts pay their costs before the graveyard-target choice
(CR 601.2c before 601.2h). Casts via Omniscience and Fist of Suns aren't flagged `isAlternateCost` though they are alternative
costs (CR 118.9). `graveyardTargetOperation.physicalCard` and `castWithAdventure` may be missing from `simulationFrameCopy`.
Reproduced by probe (Epic Experiment); the rest read from the code.

## 84. A graveyard cast's tax is asked between its target player and its target cards

**Status:** open · **Found:** 2026-12-13, fixing entry 82 (the base-0 hand offer under a tax): probing Memory's Journey cast by
Torrential Gearhulk under Thalia, Guardian of Thraben

**Failing tests:**
- None yet. Add to `TorrentialGearhulkTest`: Memory's Journey under Thalia chooses its target player and its up to three target
  cards before the "Pay {1}" question.

**What the rules require.** CR 601.2c, 601.2g and 601.2h: all targets are chosen before the total cost is paid. Memory's Journey
cast by Torrential Gearhulk under Thalia asks "Pay {1}" after its target player and before its target cards (the graveyard cast
path). Read from a probe.
