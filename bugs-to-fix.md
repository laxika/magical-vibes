# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 97. Garth One-Eye's and Pyromancy 101's copy casts still pay before their graveyard targets

**Status:** open · **Found:** 2026-12-13, fixing entry 93 (paid resolution casts choose graveyard targets first): reading
`ExileNormalCostCopySupport`

**Failing tests:**
- None yet. Only if a real card reaches it: a copy cast by `ExileNormalCostCopySupport` with graveyard-card targets keeps its
  mana unpaid while the targets are chosen.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before the total cost is paid. `ExileNormalCostCopySupport`
is the only caller left on the old `playCardFromExileAsResolutionCast` overloads, and it still pays first. Its users are Garth
One-Eye's six fixed cards (Regrowth targets a single card through the normal target path) and Pyromancy 101's teach, so no
known card reaches the graveyard-target choice. Move it onto the `ResolutionCastFollowUp` overload anyway, so every resolution
cast takes one path. Read from the code.

## 98. An abandoned graveyard cast keeps its life payments, and some refunds and tax notices are missed

**Status:** open · **Found:** 2026-12-13, fixing entry 95 (an abandoned graveyard cast's leftover grants): reading
`ExileFreeCastQueueSupport.abandonGraveyardCast`, `PermanentChoiceSpellHandlerService.completeGraveyardCast` and
`payFreeCastCostIncreases`

**Failing tests:**
- None yet. Add a graveyard cast abandoned after paying Phyrexian mana with life, or a life cost: the life comes back. Add one
  that consumed a "may spend mana as though it were mana of any type" permission: the permission is still there afterwards.
  Add a graveyard cast whose alternative cost turns out unpayable after its tax was paid: the tax mana comes back.

**What the rules require.** CR 734.1: an illegal cast is reversed. Read from the code: an abandoned cast doesn't give back
Phyrexian life, life costs, or a consumed any-type permission (`spellsPaidUsingPendingAnyManaTypeThisTurn`); the
`AlternativeCostPaymentSupport` UNPAYABLE branch in `completeGraveyardCast` returns the card without refunding a cost increase
already paid by `askAfterTargets`. Also, unverified: `payFreeCastCostIncreases` never calls `notifyTaxPayment`, so a free cast's
paid Thalia tax doesn't trigger Tax Taker (MB2; it is missing from the Scryfall feed, so check its text before fixing). And in a
Finale of Promise cast of Bone Splinters the log reads "Finale of Promise — no card can be cast this way." before the cast
starts (misleading text).
