# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 88. A paid graveyard cast pays its mana before its card targets, and a paused graveyard cast's record can go stale

**Status:** open · **Found:** 2026-12-13, fixing entry 86 (the paused graveyard cast's finishing path): reading
`PermanentChoiceSpellHandlerService.completeGraveyardCast` and `GameData.pausedGraveyardCasts`

**Failing tests:**
- None yet. Add to `HelmutZemoMastermindTest`: Memory's Journey cast for its mana cost keeps the mana in the pool while its card
  targets are chosen.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid. A paid graveyard cast (Helmut Zemo,
Mastermind casting Memory's Journey) pays its mana in `completeGraveyardCast` before the card-target choice; the candidates and
the outcome don't change, only the pool is already spent during the choice. Also: a paused additional-cost choice abandoned
without reaching the stack leaves its `pausedGraveyardCasts` record (it matters only if the same card id later reaches
`putPausedCastOnStack` from a graveyard), and a declined deferred tax on a queued copy (QueueCast origin) leaves the copy in
exile, as the targeted branch already does (a copy that isn't cast ceases to exist, CR 707.10a — verify). Read from the code.
