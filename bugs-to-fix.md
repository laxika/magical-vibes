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

## 65. A disturb spell's cast event reads its front face, and a copy of a transformed spell keeps the front face's mana value

**Status:** open · **Found:** 2026-12-13, fixing entry 60 (stack-entry-less mana value readers): reading the disturb cast path,
the `StackEntry` copy constructor and `SpellTriggers`' copied-spell reader

**Failing tests:**
- None yet. Add to a disturb card test (Beloved Beggar): casting it with disturb doesn't trigger a "whenever you cast a creature
  spell" ability, and does trigger a "whenever you cast a white spell" or enchantment-spell one if the back face matches. Add a
  copy test: a copy of a Siege cast transformed has mana value 0.

**What the rules require.** CR 702.146a and 712.6b: a spell cast with disturb is cast transformed and has only its back face's
characteristics; CR 202.3b: a copy of a nonmodal back face has mana value 0. In a disturb cast `entry.card` is the front card, so
the cast event and the trigger card filters read the front face's types and colours. The `StackEntry` copy constructor keeps
`castTransformed` (and maybe the physical card), so `spellManaValueOf(copy)` may give the front face's value; the copied-spell
trigger reader in `SpellTriggers` stays card-based. `SpellCastingService.computeManaRestrictionFlags` reads the card before the
entry exists. Read from the code, not reproduced.

## 66. The client skips Phyrexian, kicker and buyback prompts after "Pay Mana" on a card with an alternative cost, and Adventure free casts lack their offer

**Status:** open · **Found:** 2026-12-13, fixing entry 63 (Adventure alternative costs): reading `targeting-choice.service.ts`
(`choosePayMana`), `GameViewProjectionFactory.handAdventureView` and `ValidTargetsRequest`

**Failing tests:**
- None yet. Add to `targeting-choice.service.spec.ts`: a hand card with kicker and a named alternative cost (Dream Halls in play)
  asks for kicker after "Pay Mana". Add a view test: an Adventure whose cast is free (Omniscience) carries `freeCastOffered`.

**What the rules require.** CR 601.2b: the caster announces optional additional costs (kicker, buyback) and how Phyrexian mana is
paid whatever cost is chosen. `choosePayMana` skips those prompts for a non-Adventure card that has an alternative cost (the
Adventure path is fixed). Adventure views never get `withFreeCastOffer`, so the client's free-cast question on an Adventure reads
`freeCastOffered` as undefined. `ValidTargetsRequest` has no `grantedAdventure`, so a targets request for a second granted
Adventure reads the printed one (Fetch Herbs has no targets). An `adventure` + `alternateCost` request without a named id
dispatches with `forceAlternateCost=false`. Read from the code, not reproduced.
