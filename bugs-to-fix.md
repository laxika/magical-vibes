# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 95. An abandoned graveyard cast keeps its cost increase and its payment's per-card grants

**Status:** open · **Found:** 2026-12-13, fixing entry 92 (the free untargeted graveyard cast's finishing path): reading
`ExileFreeCastQueueSupport.abandonGraveyardCast` and `payGraveyardCostIncrease`

**Failing tests:**
- None yet. Add a graveyard cast abandoned after paying with mana that grants something per card (haste on entry, can't be
  countered, snow or Treasure mana spent): a later cast of the same card doesn't keep the grant. Add a free graveyard cast whose
  tax was paid and which is then abandoned: the tax mana is refunded.

**What the rules require.** CR 734.1: an illegal cast is reversed, and nothing it did remains. `abandonGraveyardCast` refunds
the pool and removes the payment's triggers, but leaves the payment's per-card records (`spellsGrantedHasteOnEntry`, the
uncounterable and extra-counter grants, the snow or Treasure mana spent), keyed by the card's id, which carry over to a later
cast of the same card; a free cast's cost increase paid by `payGraveyardCostIncrease` before the sacrifice isn't refunded.
Paid resolution casts that are refused after paying (entry 91) may have the same Tax Taker gap (triggers from an undone payment
stay on the stack). Read from the code.
