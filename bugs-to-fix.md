# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 90. A paid graveyard cast pays its alternative cost before its card targets and has no mana-ability window at payment

**Status:** open · **Found:** 2026-12-13, fixing entry 88 (a paid graveyard cast's mana after its card targets): reading
`PermanentChoiceSpellHandlerService.completeGraveyardCast` and `ExileFreeCastQueueSupport.payCostsAfterTargets`

**Failing tests:**
- None yet. Add a graveyard cast for an alternative cost with graveyard-card targets: the alternative cost is paid after the
  targets. Add to `HelmutZemoMastermindTest`: Memory's Journey with an untapped Island and an empty pool can tap it for mana
  after its card targets.

**What the rules require.** CR 601.2c, 601.2g and 601.2h: targets are chosen, then mana abilities may be activated, then the
total cost is paid. `alternativeCostPaymentSupport.pay` in `completeGraveyardCast` still runs before the card targets. A paid
graveyard cast pays only from its pool, now after its card targets, with no mana-ability window then (its only window is the
earlier "may cast" prompt). An additional cost that fails after the mana is paid keeps that mana spent instead of rewinding the
cast. Read from the code.

## 91. A paid cast made during a resolution pays before its graveyard targets

**Status:** open · **Found:** 2026-12-13, fixing entries 85, 87 and 89: reading `SpellCastingService.castExileReplay` and the paid
resolution casts (Chandra, Torch of Defiance; miracle; madness)

**Failing tests:**
- None yet. Add to `ChandraTorchOfDefianceTest`: the exiled card with graveyard-card targets is cast for its mana cost, and the
  pool still holds the mana while its graveyard targets are chosen.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before the total cost is paid. A paid cast made while
something resolves pays first, then asks for its graveyard targets, because `castExileReplay` hardcodes `resolutionCast=false`
and such a cast can't stop and replay. Design: a resolution variant of `ExileCastReplay` that records the parked resolution
(`resolvingEntry` or `pendingEffectResolutionEntry` and its effect index); its completion replays with `resolutionCast=true`
and then resumes the parked resolution through the normal continuation. Read from the code, not reproduced.
