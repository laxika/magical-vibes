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

## 56. A granted Adventure is chosen by heuristic, and some Adventure casts lack the client option or modal X

**Status:** open · **Found:** 2026-12-13, fixing entry 49 (Adventure route leftovers): reading `SpellCastingService`,
`GameActionAvailabilityService` and `targeting-choice.service.ts`

**Failing tests:**
- None yet. Add to `StartingTownNpcTest`: Beanstalk Giant may be cast with the granted Adventure even when its printed
  Adventure is castable, and is marked playable when only the granted one is. Add spec cases: a commander and a revealed
  opponent's hand card (Sen Triplets) offer the Adventure; an Adventure with "[A] or [B]" costs shows both.

**What the rules require.** CR 716.3: the player chooses to cast the card normally or as an Adventure, and CR 601.2b: the choice
is announced. The granted Adventure (Starting Town NPC) is used only when the printed one can't be cast, not chosen by the
player, and `getPlayableCardIndices` doesn't mark a card castable only through it; the client offers no Adventure for a
commander or a revealed opponent's hand; an Adventure's view has no alternative-cost choices; and graveyard Adventure casts
can't carry a modal X. Read from the code, not reproduced.

## 57. A modal double-faced card's back-face spell reads its front face's mana value

**Status:** open · **Found:** 2026-12-13, fixing entry 55 (a back-face spell's stack view): reading `GameData.spellManaValueOf`
and `ConditionContext.forStackEntry`

**Failing tests:**
- None yet. Add to `BruceBannerTest`: The Incredible Hulk cast from the back face has mana value 6 on the stack (a "mana value 4
  or greater" cast trigger or a counterspell that checks mana value). Add a stack view test: an ability from a back-face-up
  permanent shows the back face's art.

**What the rules require.** CR 202.3b gives a back face the front face's mana value only for nonmodal double-faced cards, and
CR 712.6e: a modal double-faced spell has only the characteristics of the face that's up. `GameData.spellManaValueOf` gives any
`castTransformed` spell its physical card's mana value, and modal back faces cast from hand, graveyard or exile also set
`castTransformed`, so The Incredible Hulk would read as mana value 1. Also, stack entries of abilities from a back-face-up
permanent still show the front art, and `ConditionContext.forStackEntry` passes only the source's last-known snapshot as
`sourcePermanent` (no card known to read mana spent through it). Read from the code, not reproduced.
