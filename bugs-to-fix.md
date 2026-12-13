# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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
