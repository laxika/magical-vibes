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

## 73. Resolution-time casts skip graveyard-target choices, and a hand cast completed after one skips cast-finishing work

**Status:** open · **Found:** 2026-12-13, fixing entry 68 (zone casts' graveyard targets): reading
`SpellCastingService.askZoneCastGraveyardTargetsFirst` and the hand path's completion after a graveyard choice

**Failing tests:**
- None yet. Add to a resolution-time cast card test (a "you may cast it without paying its mana cost" effect) with Raise Dead or
  Morbid Plunder: the graveyard targets are chosen. Add to `CommuneWithLavaTest` / `YawgmothsWillTest`: Agadeem's Awakening
  cast with X 3 offers creature cards of mana value 3 or less and returns the chosen ones.

**What the rules require.** CR 601.2c: targets are chosen as the spell is cast, also during another spell's resolution.
Resolution-time casts (`cannotBeMadeAgain`) still skip the graveyard-target choice. The hand path's completion after a graveyard
choice skips some `finishSpellCast` work (check which: cast triggers, cast records). Agadeem's Awakening's zone-cast target tests
cover only X 0. Read from the code, not reproduced.

## 75. The library-top view prices a split card by its first half, and library free casts judge a spell filter on the card

**Status:** open · **Found:** 2026-12-13, fixing entry 71 (exile offers' filters, split-card exile costs): reading
`GameViewProjectionFactory.getPlayableLibraryTopCards` and the library free-cast path (`castableFromLibrary` →
`CAST_WITHOUT_PAYING`)

**Failing tests:**
- None yet. Add to `FutureSightTest`: Fire // Ice on top is playable with only {1}{U} and casting Ice charges {1}{U}. Add a
  library free-cast test with a spell-mana-value filter and a split card or MDFC whose cast half or face passes it.

**What the rules require.** CR 709.3a and 601.3e: only the half or face being cast is evaluated. A whole split card's stored mana
cost is its first half's, and the library-top view prices a split card by it (check that the library-top cast charges the chosen
half, as the exile cast now does). The library free-cast path judges a spell filter against the card, not the face or half (no
card using `ifTheSpellMatchesFilter` reaches it yet). Read from the code, not reproduced.
