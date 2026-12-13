# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 92. A free untargeted graveyard cast paused for an additional cost finishes through the exile path

**Status:** open · **Found:** 2026-12-13, fixing entry 90 (a paid graveyard cast's mana-ability window): reading
`MayCastHandlerService`'s free untargeted graveyard cast and `ExileFreeCastQueueSupport.putPausedCastOnStack`

**Failing tests:**
- None yet. Add a free graveyard cast of an untargeted spell with an additional cost that asks a choice (a sacrifice or discard),
  under a copy-on-cast or after-cast effect: the copy is made and the effect applies after the paused choice.

**What the rules require.** CR 601.2h and 601.2i: once its costs are paid the spell becomes cast with everything that comes with
it. A paid untargeted graveyard cast now goes through `castGraveyardSpellPayingMana`, but a free untargeted one that pauses for
an additional cost still finishes through `putPausedCastOnStack`, which skips the copies and the "if you do" effect of the
direct graveyard path. Also, when a graveyard cast is abandoned after paying and its mana is refunded, triggers that the payment
caused are not undone. Read from the code, not reproduced.

## 93. Other paid casts from exile during a resolution pay before their graveyard targets

**Status:** open · **Found:** 2026-12-13, fixing entry 91 (Chandra, Torch of Defiance's cast pays after its graveyard targets):
reading the other resolution casts from exile

**Failing tests:**
- None yet. Add to a card test of each route below, with a spell that targets graveyard cards: the mana is still unpaid while
  the targets are chosen. Add to `IsochronScepterTest` (or another `CopyImprintedCardAndMayCastCopyHandler` card): a copy paused
  for graveyard targets doesn't run its after-cast effects or life loss before it is cast.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before the total cost is paid. Only the "you may cast it. If
you don't" offers (`ExileResolutionCastSupport`) stop and replay now. `ExileNormalCostCopySupport`, `ExileReducedCastSupport`,
`OutsideGameNormalCostCastSupport`, `CopyImprintedCardAndMayCastCopyHandler` and the `PermanentChoiceSpellHandlerService`
callers still pay first, each with its own refusal cleanup; `CopyImprintedCardAndMayCastCopyHandler` also runs
`resolveAfterSuccessfulCast` and `applyLifeLoss` right after a cast that paused for targets, before it is cast. A cast that pauses
for a counter-type choice (`resumeExileCounterCast`) drops `ExileCastReplay.ifNotCastEffect` and falls back to paying first.

## 94. A madness cast ignores cost increases

**Status:** open · **Found:** 2026-12-13, fixing entry 91: probing Call to the Netherworld cast for madness under Sphere of
Resistance

**Failing tests:**
- None yet. Add to `CallToTheNetherworldTest`: cast for madness under Sphere of Resistance, it costs {1}; with no mana it can't
  be cast.

**What the rules require.** CR 702.35b: a madness cast follows the rules for alternative costs, and CR 118.9d: cost increases
apply to an alternative cost. Call to the Netherworld cast for madness under Sphere of Resistance goes on the stack without
paying {1}. Read from a probe.
