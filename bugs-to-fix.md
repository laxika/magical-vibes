# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 1. A library free cast of a "target opponent" spell offers its caster as a target

**Status:** open · **Found:** 2026-12-09, doing missing-features-to-do.md entry 83: the target prompt of Blood Tribute cast
free by Djinn of Wishes (`BloodTributeTest$FreeCast`) listed its caster's id among the valid targets

**Failing tests:**
- None yet. Add to `BloodTributeTest$FreeCast`: choosing its caster as the target of a Djinn of Wishes cast is refused, and the
  prompt offers only the opponent.

**What the rules require.** CR 601.2c: the caster chooses a legal target for each target the spell requires; "target opponent"
can't be its controller. `LibraryChoiceHandlerService.computeCastWithoutPayingTargets` builds the `LibraryCastSpellTarget`
candidates; the player candidates don't seem to apply the spell's player filter. Sure of the prompt, not of the cause.

## 2. A cast from exile pays its costs before it checks its targets

**Status:** open · **Found:** 2026-12-10, doing missing-features-to-do.md entry 83: a kicked Falling Timber cast from exile
with one target sacrificed its land, then was refused for having too few targets

**Failing tests:**
- None yet. Add to `FallingTimberTest$KickedFromExile` (or any exile-castable targeted spell): an unkicked Falling Timber cast
  from exile with a play permission and two targets is refused, and its mana stays in the pool.

**What the rules require.** CR 601.2h: a cast either completes or leaves the game state untouched; the engine's invariant is
"validate everything before paying anything" (agent-docs/architecture/casting-stack.md). In
`SpellCastingService.playCardFromExileInternalOnce` the target checks (`validateMultiSpellTargets`, `validateSpellTargeting`,
`validateSpellTargetOnStack`) run after the mana payment, `payExileCounterCost` and `payAdditionalCosts`, so a refused target
keeps whatever was paid. A kicked cast whose kicker adds targets is now checked before payment; every other cast isn't.

## 3. The free-cast queue doesn't offer Collective Defiance's opponent mode after its creature mode

**Status:** open · **Found:** 2026-12-10, doing missing-features-to-do.md entry 83: Collective Defiance cast by Bloodbraid
Elf's cascade, with Grizzly Bears on the opponent's side, offered "deals 3 damage to target opponent or planeswalker" on its
first mode prompt but not after "deals 4 damage to target creature" was chosen; the discard mode was still offered

**Failing tests:**
- None yet. Add to `CollectiveDefianceTest`: cast by cascade with a Mountain to pay escalate, choosing the creature mode then
  the opponent mode deals 4 to the creature and 3 to the opponent.

**What the rules require.** CR 700.2a and 601.2c: the caster may choose any modes whose targets can all be chosen; the
creature and the opponent are each legal for their own mode. `ExileFreeCastQueueSupport.legalNextModeIndices` asks
`isLegalModalSelection`, whose `exileCastTargetSupport.hasLegalTargetSet` refuses the pair. Sure of the prompt, not of the
cause.

## 4. A spell cast through Nathan Drake, Treasure Hunter's attack trigger goes to the bottom of its owner's library

**Status:** open · **Found:** 2026-12-10, doing missing-features-to-do.md entry 85: a Divination cast through Nathan Drake's
attack trigger resolved and was then the bottom card of its owner's library, not in the graveyard (a probe test, since removed)

**Failing tests:**
- None yet. Add to `NathanDrakeTreasureHunterTest`: a Divination cast from the attack trigger is in its owner's graveyard after
  it resolves; a targeted spell whose cast fails after its target is chosen (its mana can't be paid) stays in exile.

**What the rules require.** CR 608.2n: as the final part of an instant or sorcery spell's resolution, it is put into its
owner's graveyard; Nathan Drake's "You may cast a spell from among those cards" changes nothing about that. Its cast goes
`ImprovisationCapstoneCastChoiceInteractionHandler` (the only `payManaCost` user) →
`ExileReducedCastSupport.castFromExileWithNormalCostDuringResolution`, which passes `true` as
`putOnBottomOfOwnersLibraryInsteadOfGraveyard`; the same flag stands in for `resolutionCast` in the `ExileCastSpellTarget` it
builds, so it can't simply be turned off. From reading the code only: on a targeted cast, `handleExileCastSpellTarget`'s
`resolutionCast` branch then removes a real card from exile when the cast throws ("can't be cast and ceases to exist"), where
the card should stay exiled.

## 5. A land card's resolved Adventure is logged as exiled "with permission to cast its creature face"

**Status:** open · **Found:** 2026-12-10, doing missing-features-to-do.md entry 90: after Zanarkand, Ancient Metropolis's
Adventure (Lasting Fayth) cast by Vaan, Street Thief resolved, the log read "Zanarkand, Ancient Metropolis is exiled with
permission to cast its creature face"

**Failing tests:**
- None yet. Add to `VaanStreetThiefTest` (the land Adventure case): the log line for the resolved Lasting Fayth doesn't say
  "cast its creature face". A creature card's Adventure (Bonecrusher Giant) may keep a "cast" line.

**What the rules require.** CR 716.3d: the resolved Adventure is exiled and "that player may play it", so a land card's is
played as a land, not cast. The permission `StackResolutionService` grants (`ExilePlayPermissionEffect...withNotAsAdventure`)
is already right; only its log line is wrong. It always says "cast its creature face", which also misnames an
enchantment, artifact or land card with an Adventure. Word it from the card's types, or "may play it".

## 6. Each player's token copy enters one player after another, not at the same time

**Status:** open · **Found:** 2026-12-11, doing missing-features-to-do.md entry 103: with Human-Time Lord Meta-Crisis's
encounter, player 1 copying Thalia, Heretic Cathar and player 2 copying Grizzly Bears, player 2's Bears token entered tapped
(a probe test, since removed)

**Failing tests:**
- None yet. Add to `HumanTimeLordMetaCrisisTest` (and `CaughtInAParallelUniverseTest`): when one player copies Thalia, Heretic
  Cathar, the other player's token copy enters untapped.

**What the rules require.** CR 101.4: each player chooses in APNAP order, "then the actions happen simultaneously", so every
player's token is created at once. CR 614.12: a replacement effect that modifies how a permanent enters comes from continuous
effects that already exist (Orb of Dreams doesn't affect itself), so a token entering alongside Thalia's copy isn't tapped by
it. `CreateTokenCopyOfTargetPermanentEffect...forController(itsChooser())` creates each chooser's copies as that player's own
token creation (so each player orders their own replacements, CR 616.1), but the first player's token is on the battlefield
before the next player's enters. Both Human-Time Lord Meta-Crisis and Caught in a Parallel Universe read this path; the deleted
bespoke Meta-Crisis handler did the same.

## 7. A cast request with an alternative-cost discard drops its other cost choices

**Status:** open · **Found:** 2026-12-11, doing missing-features-to-do.md entry 104 (the Dream Halls cost choice): reading
`PlayCardRequestDispatchService.dispatch`

**Failing tests:**
- None yet. Add to `PlayCardRequestDispatchServiceTest`: a request carrying `alternativeCostDiscardHandCardIndex` and
  `payLifeForAdditionalCost` (or a behold choice, `chosenCreatureType`, `waterbendPaid`, `chosenAdditionalCostObjectId`) casts
  with that choice; then a Dream Halls card test of a spell with an "[A] or [B]" additional cost cast for the discard.

**What the rules require.** CR 601.2b: the player announces the alternative cost and every additional cost they pay, and
CR 118.9d: an alternative cost doesn't replace additional costs (Dream Halls' ruling: it doesn't pay buyback or other
additional costs, nor stop you paying them). The dispatch sends a request with `alternativeCostDiscardHandCardIndex` (Dream
Halls' discard, or a printed discard alternative such as Foil's from the client) to a `GameService.playCard` overload that has
no behold, chosen creature type, waterbend, "pay life instead" or chosen-object parameters, so those announced choices are
dropped and the cast is refused or pays the other way. Carry the field on the main `playCard` route (or announce it the way
`castForAlternativeCost` announces the alternative cost) instead of the separate branch.
