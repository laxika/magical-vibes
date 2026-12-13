# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 51. An alternative-cost hand or graveyard cast pays before its targets are chosen

**Status:** open · **Found:** 2026-12-13, fixing entries 41 and 47: reading `MayCastHandlerService` and
`PermanentChoiceSpellHandlerService`

**Failing tests:**
- None reachable today: every such cast now refuses before paying when no legal target exists, and a synchronous target
  prompt can't see a target become illegal after payment. Add tests with the reorder (payment and its triggers happen after the
  target is chosen).

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid. Miracle, madness, suspend, the
"pay {N} rather than its mana cost" tax and Anrakyr's hand and graveyard casts pay mana or life before the target prompt. Plan:
put a payment record (mana cost, X, generic tax, life, convoke creatures and contributions) on `HandCastSpellTarget`,
`CounterDistribution`, the exact-N graveyard targeting and `GraveyardCastSpellTarget`; stop paying at the call sites (miracle
`payWithAdditionalGenericCost`, the X answer, madness `applyLifePayment`, `completeMadnessConvokeChoice` taps, suspend
`paySpellManaCost`, Anrakyr's `payArtifactLifeCastManaTaxes`/`applyLifePayment`, the {N} tax); pay in `completeHandCast`,
`completeHandCastDistribution` and `completeGraveyardCast` after `askAfterTargets`; give Lich's Duel Mastery's
`askCastLifeCostFirst` a replay that resumes target completion; move the convoke tap triggers into completion.

## 76. Other token handlers lose their own work when a creation pauses for a replacement order

**Status:** open · **Found:** 2026-12-13, fixing entry 50 (an order answer finishing a paused creation): reading the token
handlers other than `CreateTokenEffectHandler` and `EachPlayerCreatesTokenEffectHandler`

**Failing tests:**
- None yet. Add to `OutlawStitcherTest` (or Oversimplify) with Parallel Lives and Queen Allenal (two token replacements, so an
  order prompt): after the order answer the tokens get their counters.

**What the rules require.** CR 608.2c: the spell's instructions are followed in order, with later text acting on the tokens the
earlier text created. When a creation pauses for a replacement-order prompt, the answer creates the tokens outside the handler,
so `CreateTokenThenPutCountersEffect` (Outlaw Stitcher, Oversimplify) never places its counters, and the Hofri and Timothar
linked-token handlers, `CreateXTokenWithXCounters`, Animal Friend and Saproling Burst lose their follow-up work. Each needs the
wait-and-resume `CreateTokenEffectHandler` now uses (`awaitsTokenCreationOrder`, `orderedTokenCreation`). Also
`EachPlayerCreatesTokenEffect` duplicates `CreateTokenEffect.forController(eachPlayer())` without simultaneous entry, so one
player's tokens enter before the next player's: fold it onto the general effect. Read from the code, not reproduced.

## 77. A split card cast from the graveyard keeps the whole card's characteristics, and split costs elsewhere judge the whole card

**Status:** open · **Found:** 2026-12-13, fixing entry 75 (split pricing on the library top and in the graveyard): reading the
graveyard cast path, `getCastCostModifier(card)` and Bolas's Citadel's life payment

**Failing tests:**
- None yet. Add to `YawgmothsWillTest`: Fire // Ice cast as Ice from the graveyard is named "Ice" on the stack with Ice's colour
  and mana value. Add an aftermath test (Yawgmoth's Will can cast an aftermath card's first half from the graveyard? check the
  rules). Add to `BolassCitadelTest`: casting Ice from the top pays life equal to Ice's mana value.

**What the rules require.** CR 709.3b: on the stack only the cast half's characteristics exist. A split card cast from the
graveyard goes on the stack with the whole card's characteristics ("Fire // Ice", combined colours and mana value), because
the graveyard path unwraps the mode on a throwaway copy. From the graveyard Yawgmoth's Will treats an aftermath card only as
its flashback half (CR 702.127a: verify which half may be cast from a graveyard). Cost modifiers and Bolas's Citadel's "life
equal to its mana value" on the library top judge the whole split card (`getCastCostModifier(card)`, `manaValueOf(card)`).
Read from the code, not reproduced.

## 78. A hand cast completed after a graveyard choice skips stack-entry stamping, and resolution casts pause in the wrong order

**Status:** open · **Found:** 2026-12-13, fixing entry 73 (resolution casts' graveyard targets): reading
`GraveyardChoiceHandlerService`'s hand completion and `ExileFreeCastQueueSupport.beginSacrificeCostIfNeeded`

**Failing tests:**
- None yet. Add to a convoke or overload card test with a graveyard-card target, or to `MorbidPlunderTest` with an alternative
  cost: the completed spell keeps its convoke creatures / alternative-cost flag. Add to a free-cast test: a graveyard-target spell
  with no legal targets can't be cast during resolution.

**What the rules require.** CR 601.2c and 601.2f-h: targets are chosen, then the total cost is determined and paid; a spell
without legal targets can't be cast. The hand completion after a graveyard choice skips the stamping the hand path does before
`finishSpellCast` (behold, alternate-cost or prowl flags, overload, convoke creatures, chosen object, the instant/sorcery
return-to-hand binding, modal mode count). A paid resolution cast asks for graveyard targets after paying its mana, and not at all
with a behold+sacrifice pair or a discard additional cost; free casts ask cost increases before the targets; and when no legal
graveyard target exists a resolution cast goes on without targets. Read from the code, not reproduced.
