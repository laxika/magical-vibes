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

## 60. Readers of a spell's mana value without its stack entry miss a transformed cast's front-face mana value

**Status:** open · **Found:** 2026-12-13, fixing entry 57 (a back-face spell's mana value): reading callers of
`GameData.spellManaValueOf(Card, int)`

**Failing tests:**
- None yet. Add to a Siege test (Invasion of Alara) or another nonmodal card cast transformed: a "whenever you cast a spell with
  mana value N" trigger, cascade and a mana-value counterspell read the front face's mana value.

**What the rules require.** CR 202.3b and 712.6b: a nonmodal double-faced spell cast transformed has its front face's mana value.
Several readers call `spellManaValueOf(card, x)` without the stack entry (`SpellTriggers.spellManaValue`,
`CascadeEffectHandler`, `CounterSpellEffectHandler`, `GameQueryService`), so for such a spell they would read the back face's
own mana value. Also, an ability's back-face art depends on `Permanent.isTransformed()`, so a clone of a back-face permanent shows
front art, as its battlefield view does. Read from the code, not reproduced.

## 61. Discord's names miss split halves and Adventures, and free filtered offers ignore their filter's face

**Status:** open · **Found:** 2026-12-13, fixing entry 59 (filtered paid offers): reading `DiscordRandomCardCopyEffectHandler`,
`ExileFreeCastSupport` and `ExileReducedCastSupport.resumeCastWithX`

**Failing tests:**
- None yet. Add to `SkywayRobberTest`: a free offer limited to artifacts, instants and sorceries casts only a face the filter
  accepts. Add to `DiscordRandomCardCopyEffectHandlerTest`: a split half's name and an Adventure's name are in the pool and the
  copy is castable only as that half or Adventure.

**What the rules require.** CR 601.3e: a cast limited to certain spells judges the face being cast; CR 709.4a and 716.5: a chosen
name may be a split half's or an Adventure's. Free filtered offers (Skyway Robber; Jeleva's offer stays front-face only) send the
card to `ExileFreeCastSupport` without the filter, which may cast a face the filter rejects; give
`MayPlayExiledCardWithoutPayingManaCostEffect` a `spellFilter` applied in its face selection. Discord: put split halves' and
Adventures' names in `nonlandNamePool`, give the copy an exile play permission filtered by `CardNamedPredicate`, re-check
`exilePlayPermissionAdmits` on the chosen half after the split mode is applied in `playCardFromExileInternalOnce`, and don't exile
a resolved Adventure copy with a play permission (CR 707.10a). `resumeCastWithX` passes
`putOnBottomOfOwnersLibraryInsteadOfGraveyard=false` (no current card reaches it). Read from the code, not reproduced.

## 63. An Adventure can't use a named alternative cost, and a granted-only Adventure is missed by targets and forced-cost requests

**Status:** open · **Found:** 2026-12-13, fixing entry 56 (the granted Adventure choice): reading `PlayCardRequestDispatchService`,
`GameMessageHandler.castFaceOf` and `castsAnotherFaceOrPlots`

**Failing tests:**
- None yet. Add to a "you may pay [cost] rather than pay this spell's mana cost" card test (Fist of Suns, Jodah, Archmage
  Eternal, Dream Halls) with Bonecrusher Giant in hand: Stomp can be cast for the alternative cost.

**What the rules require.** CR 716.3 and 118.9: an Adventure cast is cast as that Adventure, and an alternative cost a static
effect offers may pay for it. The dispatcher refuses `alternativeCostId` together with `adventure`, and
`chooseHandAlternativeCost` judges the creature. Design: the Adventure's view lists its own `alternativeCosts`, the dispatcher
allows both, `chooseHandAlternativeCost` judges the Adventure face, the printed `AlternateHandCast` reads stop applying to
Adventure casts, and the client asks for the cost after the Adventure. Also `GameMessageHandler.castFaceOf` reads the physical
card's Adventure, so a targets request for a granted-only Adventure would fail (Fetch Herbs never targets), and
`castsAnotherFaceOrPlots` ignores a granted-only Adventure. Read from the code, not reproduced.

## 64. A modal double-faced card's {X} front face cast from a zone gets X 0, and zone land plays miss the lands-played record

**Status:** open · **Found:** 2026-12-13, fixing entry 62 (land back faces from exile and the library top): reading
`SpellCastingService.zoneCastModalXValue` and the exile and library-top land play paths

**Failing tests:**
- None yet. Add to an exile or library-top cast card test (Commune with Lava, Future Sight) with Agadeem's Awakening: cast as
  its front face with X 3, it returns creature cards with mana value 3 or less. Add a test that a land played from exile or the
  library top counts for "lands you played this turn" amounts.

**What the rules require.** CR 601.2b: the caster announces X for a spell with {X} in its mana cost. The face choice rides in
xValue for zone casts and `zoneCastModalXValue` returns null for MDFCs, so Agadeem's Awakening or Shatterskull Smashing cast from
exile, the library top or the graveyard always gets X 0. Land plays from exile and the library top bump `landsPlayedThisTurn`
but skip `recordLandPlayedThisTurn`, so `landCardsPlayedThisTurn` (the distinct mana values among spells cast and lands played
this turn) misses them. Read from the code, not reproduced.
