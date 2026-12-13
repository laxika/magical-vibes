# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 50. An order answer finishes a paused creation outside its handler

**Status:** open · **Found:** 2026-12-13, fixing entry 46 (a paused each-player creation's events): reading
`ChoiceHandlerService.finishReplacementEvent` and `CreateTokenEffectHandler`

**Failing tests:**
- None known: no real card pairs a non-CreateToken token handler with a `CREATE_TOKEN` reader. Add one if a card appears.

**What the rules require.** CR 608.2c: a spell's later text reads the outcome of its earlier steps. The replacement-order answer
finishes the ordered creation in `ChoiceHandlerService.finishReplacementEvent` and adds its tokens to `CREATE_TOKEN` whatever
the paused step's effect was; checking the effect there by type breaks on wrapped `CreateTokenEffect`s, so the creation should
finish through the paused handler with a rerun, as the each-player creation now does. Other pauses inside a creation (an
as-enters choice, an attack-target choice) still let the each-player loop go on to the next player (CR 101.4). The
permanent-leave batch of a simultaneous step that pauses after removing permanents still splits, with no real card known.
Read from the code, not reproduced.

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

## 68. A spell with graveyard-card targets cast from exile, the library top or the graveyard never chooses its targets

**Status:** open · **Found:** 2026-12-13, fixing entry 64 (an MDFC front face's X on zone casts): probing Agadeem's Awakening
cast from exile, the library top and the graveyard

**Failing tests:**
- None yet. Add to `CommuneWithLavaTest`, `FutureSightTest` and `AgadeemsAwakeningTest` (Yawgmoth's Will): Agadeem's Awakening
  cast with X 3 asks for its graveyard targets and returns them.

**What the rules require.** CR 601.2c: the caster chooses a spell's targets as it is cast. Cast from a zone, Agadeem's Awakening
is never asked for its graveyard targets and resolves returning nothing; supplying targetIds is rejected ("Must choose 0
targets" from exile and the graveyard; "can't be cast with several targets from the library" from the library top). The hand
path's graveyard-target choice is missing from the zone paths, probably for every graveyard-card-target spell. Reproduced by
probe.

## 70. The client's permanent-choice alternative costs skip kicker and targets, and a forced no-payment cast asks for X

**Status:** open · **Found:** 2026-12-13, fixing entry 69 (prompts skipped after an alternative cost): reading
`targeting-choice.service.ts` (`confirmAlternateCost`, `confirmAdditionalSacrifice`, `confirmAlternateCostGraveyardCards`, the
forced no-payment branch of `choosePayAlternateCost`)

**Failing tests:**
- None yet. Add to `targeting-choice.service.spec.ts`: a targeted spell cast for a sacrifice alternative cost asks for its target
  before sending; an {X} spell cast by a forced alternative cost without X sends X 0 without asking.

**What the rules require.** CR 601.2b and 601.2c: kicker, buyback and targets are announced with any alternative cost; CR 107.3b:
an {X} spell cast paying neither its mana cost nor an alternative cost with X must have X 0. `confirmAlternateCost` (sacrifice,
tap or return permanents), `confirmAdditionalSacrifice` and `confirmAlternateCostGraveyardCards` (collect evidence) skip kicker and
buyback, and the first two send without targets. The forced no-payment branch asks for X from the card's mana cost (the server's
answer decides whether that X is used; check it). After a cancel the client keeps some pending fields
(`pendingAlternateExileHandIndex`, `pendingKicked`). Read from the code, not reproduced.

## 71. Some exile cast offers drop their filter, and the exile view prices a split card by its combined cost

**Status:** open · **Found:** 2026-12-13, fixing entry 67 (split halves under filters): reading
`CastCardEffectHandler.offerCastFromExile`, `CastCardsWithoutPayingManaCostEffectHandler` and
`GameViewProjectionFactory.getPlayableExileCards`

**Failing tests:**
- None yet. Add to the test of a card whose `CastCardEffect` has a filter and offers its cast from exile: a card the filter
  rejects isn't castable. Add a view test: a split card in exile with a play permission is playable when only one half is
  affordable.

**What the rules require.** CR 601.3e and 709.3a: a cast limited to certain spells judges the half or face being cast, and only
the chosen half is evaluated. `CastCardEffectHandler.offerCastFromExile` doesn't pass the effect's `filter` to the exile offer,
and `CastCardsWithoutPayingManaCostEffectHandler` drops `spellFilter` on its exile offers in mixed graveyard/exile rounds. The
exile view still checks a split card's combined cost, not each half's. Read from the code, not reproduced.
