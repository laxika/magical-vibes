# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 84. A graveyard cast's tax is asked between its target player and its target cards

**Status:** open · **Found:** 2026-12-13, fixing entry 82 (the base-0 hand offer under a tax): probing Memory's Journey cast by
Torrential Gearhulk under Thalia, Guardian of Thraben

**Failing tests:**
- None yet. Add to `TorrentialGearhulkTest`: Memory's Journey under Thalia chooses its target player and its up to three target
  cards before the "Pay {1}" question.

**What the rules require.** CR 601.2c, 601.2g and 601.2h: all targets are chosen before the total cost is paid. Memory's Journey
cast by Torrential Gearhulk under Thalia asks "Pay {1}" after its target player and before its target cards (the graveyard cast
path). Read from a probe.

## 85. Hand and paid resolution casts pay before their graveyard targets, and some cast gates skip the targets check

**Status:** open · **Found:** 2026-12-13, fixing entry 83 (resolution casts without enough graveyard targets): reading
`SplitCardCastSupport`, `ParadigmCastSupport`, `PermanentChoiceSpellHandlerService` and `GameData.simulationFrameCopy`

**Failing tests:**
- None yet. Add to a split-card or paradigm free-cast test with a graveyard-target half and too few graveyard cards: the cast is
  refused before anything moves. Add to `MorbidPlunderTest`: a hand cast pays its mana only after its graveyard targets are
  chosen (a cast cancelled at the target choice pays nothing).

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid, and a spell without enough legal
targets can't be cast (CR 734.1). `SplitCardCastSupport`, `ParadigmCastSupport` and the `PermanentChoiceSpellHandlerService`
continuations don't run `hasRequiredGraveyardTargets`; most gates check with X 0 and the card's own effects, so X-scaled or modal
requirements pass; `beginResolutionCastGraveyardTargetChoice` still swallows the exception as a fallback. Design for the order:
hand casts stop before payment and replay with their graveyard targets, as zone casts do with `CastStoppedForGraveyardTargets`;
paid resolution casts (Chandra, miracle, madness) park `freeCastEntry` before paying, then pay on completion. Also
`simulationFrameCopy`'s `graveyardTargetOperation` misses fields (`independentTarget*`, `spellXValueOverride`,
`chosenCreatureType`, `totalManaValueCap`, `attackedTargetId`, `chapterName`, the Wake to Slaughter, Scrounge and Dawnbreak
resumes). Read from the code, not reproduced.
