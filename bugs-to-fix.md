# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 49. An Adventure cast's client button, harness route, target check and modal X lag the main route

**Status:** open · **Found:** 2026-12-13, fixing entry 40 (an Adventure cast's announced choices): reading
`PlayCardRequestDispatchService`, `GameTestHarness` and the client's alternate-cost prompt

**Failing tests:**
- None yet. Add a `targeting-choice.service.spec.ts` case: a hand adventurer card's cast prompt offers the Adventure. Add to
  `PlayCardRequestDispatchServiceTest`: an Adventure cast with a modal X is accepted, and an opponent-chosen target check reads
  the Adventure face.

**What the rules require.** CR 716.3: an adventurer card may be cast normally or as its Adventure, and CR 601.2b: every choice is
announced while casting. The client's alternate-cost prompt seems to have no Adventure button for a hand adventurer card even
though the view describes the Adventure, and it can't force a Fist of Suns-style cost at all; `harness.castAdventure` and
`playAdventureCard` still use the old `playAdventureCardInternal`, so card tests cover a route clients no longer take; the
opponent-chosen target check reads the hand card's front face for an Adventure cast; and dispatch refuses `modalXValue` on
Adventure casts though the route can now carry it. Read from the code, not reproduced.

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

## 53. A modal double-faced card's back face is misread by the library-top free-cast mark and a few client prompts

**Status:** open · **Found:** 2026-12-13, fixing entry 48 (client front-face prompts): reading `GameViewProjectionFactory`
and `targeting-choice.service.ts`

**Failing tests:**
- None yet. Add to a library-top cast card test: a free cast offered to an MDFC's back face only is marked on the top card's
  view. Add `targeting-choice.service.spec.ts` cases: a back face's modal X and repeatable or additional-cost prompts read
  the back face.

**What the rules require.** CR 712.8c: only the face being cast is evaluated. The library-top view calls `withFreeCastOffer`
only when the front face has a zero-cost alternative, so a free cast offered to the back face alone may never be marked;
`modalXCost` falls back to the card's own cost when the chosen option has no `withManaCost`, reading the front face for a back
face (`backFace.manaCost` is now in the view); and the repeatable-cost and additional-cost alternative prompts still read the
front face. Read from the code, not reproduced.

## 54. Discord's names miss split halves and Adventures, and resolution-time paid casts can't cast a back face

**Status:** open · **Found:** 2026-12-13, fixing entry 52 (paid exile casts of a back face): reading
`DiscordRandomCardCopyEffectHandler`, `ExileReducedCastSupport`, `ExileResolutionCastSupport` and
`OutsideGameNormalCostCastSupport`

**Failing tests:**
- None yet. Add to `DiscordRandomCardCopyEffectHandlerTest`: a split half's name and an Adventure's name are in the pool, and a
  copy cast by such a name is castable only as that half or Adventure. Add a resolution-time paid cast test: an MDFC may be
  cast as its nonland back face. Add an exile view test: a card whose back face alone is affordable is marked playable.

**What the rules require.** CR 709.4a and 716.5: a chosen card name may be one half of a split card or an Adventure's name, and
CR 709.3a and 712.8c: only the half or face being cast is evaluated. Discord's play permission judges the whole split card
before the half is chosen, so a name filter would pass the other half; the filter must be re-checked on the chosen half after
the mode is applied in `playCardFromExileInternalOnce`. The exile cast refuses any copy as an Adventure, and a transforming
card's back face can't be cast from a copy, so those names would give an uncastable copy. The paid casts made while an effect
resolves offer an Adventure face but no MDFC face. It is unchecked whether the exile view marks a card playable when only its
back face is affordable. Read from the code, not reproduced.

## 55. A back-face permanent spell may show the front face's image, and contextless payment readers miss it

**Status:** open · **Found:** 2026-12-13, fixing entry 44 (a back-face permanent spell's identity): reading
`SpellCastingService` and the "spent to cast" readers in `AmountEvaluationService` and `ConditionEvaluationService`

**Failing tests:**
- None yet. Add a stack view test: The Incredible Hulk cast from Bruce Banner's back face shows the back face's image on the
  stack. Add a card test: an enters condition read without a source permanent (a disturb or back-face permanent) sees the mana
  spent to cast it.

**What the rules require.** CR 712.6e and 712.8c: a modal double-faced spell has only the characteristics of the face that's up.
The back-face permanent spell's stack card is now a runtime copy that keeps the front face's set code and collector number, so
the client may show the front image while the spell is on the stack (the instant back-face path already works this way). The
"spent to cast" readers translate to the physical card's id only when the context has a source permanent, so a reader without
one may still miss the payment on a disturb or back-face permanent. Read from the code, not reproduced.
