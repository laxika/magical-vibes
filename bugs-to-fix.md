# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 87. Hand and paid resolution casts pay before choosing their graveyard targets

**Status:** open · **Found:** 2026-12-13, fixing entry 85 (graveyard-target gates and order): reading `SpellCastingService`'s
hand-path graveyard-choice branches and `castExileReplay`

**Failing tests:**
- None yet. Add to `MorbidPlunderTest`: the pool still holds its mana while the multi-graveyard choice is open (the cost is paid
  after the targets). Add to the hand-cast `exactTargets` path (Death's Duet) with a delve or graveyard-exile cost: the candidates
  are the graveyard as it was before costs.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid. The hand path's graveyard-choice
branches run after payment and differ from `beginZoneCastGraveyardTargetChoice` (gift/kicker min/max, bargain-restricted
candidates, chosen type, one-of-each, independent targets, the Soul Manipulation counter, shuffle pairs). Design: extract the
branch section into a method that only describes or begins the choice from values announced before payment; call it before
convoke/improvise validation when `castStart` is unchanged and no targets are announced, storing a `SpellCastReplay` in
`graveyardTargetOperation.zoneCastReplay` and throwing `CastStoppedForGraveyardTargets`; `playCardInternal` puts the card back;
`completeZoneCastAfterGraveyardTargets` replays with the targets in a scoped `GameData` field (like `announcedAlternativeCostId`);
after payment the same branch answers the choice at once so `handCastCompletion` stamping stays. The hand `exactTargets` branch
passes `null` for the graveyard before costs, so a delve or graveyard-exile cost paid first can shrink its candidates. Paid
resolution casts (Chandra, miracle, madness) also pay first; `castExileReplay` hardcodes `resolutionCast=false`, so parking them
before payment needs a mid-resolution replay that resumes the parked effect. Read from the code, not reproduced.
