# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 86. A paused graveyard cast finishes through the exile path, and paid graveyard casts pay before their card targets

**Status:** open · **Found:** 2026-12-13, fixing entry 84 (a graveyard cast's tax before its card targets): reading
`ExileFreeCastQueueSupport.putPausedCastOnStack`, `PermanentChoiceSpellHandlerService.completeGraveyardCast` and
`putPreparedSpellOnStack`

**Failing tests:**
- None yet. Add to a graveyard free-cast test whose spell is copied on cast (a copy-on-cast effect) or restricts later spells,
  with graveyard-card targets: the copy is made and the restriction applies after the paused choice. Add a paid graveyard cast
  with a tier or alternative cost and graveyard-card targets: the cost is paid after the targets.

**What the rules require.** CR 601.2c, 601.2h and 601.2i: targets are chosen before costs are paid, and the spell then becomes
cast with everything that comes with it. A graveyard cast paused for its card targets finishes through `putPausedCastOnStack`,
built for exile casts, which skips the direct graveyard path's copy (`copySupport.copyGraveyardCastSpell`), after-cast effect,
cast-with-adventure characteristics, `restrictAdditionalSpellsThisTurn`, the targets log and `checkBecomesTargetOfSpellTriggers`,
and calls `castNextFromQueue`. A paid graveyard cast's tier cost and alternative-cost payment are paid before its card targets;
the exile queue's `putPreparedSpellOnStack` may ask the cost increase before the card targets (untested). Read from the code.
