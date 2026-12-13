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

## 96. An X madness cast is gated on the pool alone, and madness and miracle offers show the base cost

**Status:** open · **Found:** 2026-12-13, fixing entry 94 (madness casts ignored cost changes): reading
`MayCastHandlerService.beginAlternateCastXChoice` and the AI's may-cast handling

**Failing tests:**
- None yet. Add an X madness spell test: with the coloured mana available only from untapped lands (empty pool), the madness
  cast can still be made, and under Sphere of Resistance its cost is one more. Add an AI test: under Thalia, Guardian of
  Thraben, the AI accepting a madness or miracle offer taps enough for the taxed cost (or declines).

**What the rules require.** CR 601.2f and 601.2g: the total cost includes cost changes, and mana abilities may be activated
before paying it. The X madness path checks `cost.canPay(pool, 0)` before the X prompt, without the cost change and without
untapped sources, so the coloured part must already be in the pool. Madness and miracle offers show the base cost ("{0}"); the
AI (`AiDecisionEngine` ~579, `HardAiDecisionEngine` ~3354) taps only for that cost, so under a tax it accepts with too little
mana and the card goes to the graveyard (AI play, not engine rules). Read from the code.
