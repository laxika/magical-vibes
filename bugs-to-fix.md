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

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (the Dream Halls cost choice): reading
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

## 8. A modal double-faced card cast as its back face is judged by its front face's granted alternative costs

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (the granted web-slinging cast): reading
`SpellCastingService.playCardInternalImpl`

**Failing tests:**
- None yet. Add a card test: with Amazing Spider-Man out, a modal double-faced card whose back face is a legendary coloured
  spell and whose front face isn't (or the other way round) is offered the granted web-slinging only for the legendary coloured
  face; likewise a blitz or prowl grant whose filter matches only one face.

**What the rules require.** CR 712.8b: the player chooses which face of a modal double-faced card they cast before it goes on
the stack, and only that face's characteristics count for whether it can be cast that way (the cards' rulings). The cast path
asks `GameQueryService.handAlternativeCosts` about the hand card (`handEarly.get(cardIndex)`), its front face, even when the
request casts the back face, so a permanent's grant (prowl, blitz, evoke, freerunning, discard, web-slinging) is judged by the
front face's types, colours and supertypes, and the view and the playability preview do the same. The deleted inferred
web-slinging route picked the back face for its grant; the named route doesn't yet. Pass the cast face to
`chooseHandAlternativeCost` (and list each face's costs in the view).

## 9. A spell cast for a hand alternative cost skips its "for each target beyond the first" cost

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (the granted web-slinging cast): reading
`SpellCastingService.payAlternateCastingCost`

**Failing tests:**
- None yet. Add a card test: Fireball (or Comet Storm, Strength of the Tajuru) cast with two targets for a hand alternative
  cost (a perpetual "rather than pay this spell's mana cost", or a printed one on a test card) pays the extra {1} per target.

**What the rules require.** CR 601.2f and 118.9d: the total cost is the alternative cost plus all additional costs and cost
increases, so "this spell costs {1} more to cast for each target beyond the first" applies to an alternative cost too. A hand
alternative cost (printed, perpetual, or granted: prowl, blitz, evoke, freerunning, web-slinging) is paid through
`payAlternateCastingCost` / `computeAlternateCastingManaPayment`, which take the targeting tax and escalate's mana but not
`perTargetCost` / `perTargetManaCost` (`Card.getAdditionalCostPerExtraTarget`, `getAdditionalManaCostPerExtraTarget`); the
granted discard and collect-evidence routes do pay them. No card with a per-target cost has a hand alternative cost today, so
it shows only through a granted one; the deleted inferred web-slinging route paid it.

## 11. Zinnia's granted offspring is read only from a hand, and only on a card without a kicker

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (Cottontail Caretaker's perpetually
granted offspring): reading `HandCastCardCharacteristicsService.effectiveCard`

**Failing tests:**
- None yet. Add to `ZinniaValleysVoiceTest`: a creature with printed offspring (Pawpatch Recruit) cast with both offspring
  costs paid makes two 1/1 copies; a creature card cast from the top of a library (Vizier of the Menagerie) can pay Zinnia's
  offspring.

**What the rules require.** CR 702.175b: a spell with several instances of offspring pays each separately, and each triggers on
its own payment. Zinnia, Valley's Voice gives creature spells offspring {2} wherever they are cast from. The engine
materializes the grant on the hand cast's runtime copy only (`HandCastCardCharacteristicsService.effectiveCard`), and skips it
when the card already has a kicker (`gameData.kickerOf(effective) != null`), so a creature with printed or perpetually granted
offspring gets no second instance, and a creature cast from exile, a graveyard or a library gets none. The perpetual offspring's
`RepeatableAdditionalManaCost` route (`PerpetuallyGrantOffspringEffectHandler.grant`) is the model for the second instance.

## 12. A resolution cast from a graveyard never offers a modal double-faced card's back face

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (Invoke Calamity's free casts from a hand
and a graveyard): reading `MayCastHandlerService.handleCastCardFromGraveyardChoice`

**Failing tests:**
- None yet. Add to `InvokeCalamityTest`: Flamescroll Celebrant in the graveyard is offered and cast as Revel in Silence.

**What the rules require.** CR 712.8b: a player casting a modal double-faced card chooses which face they cast, and only that
face is evaluated to see whether it can be cast (CR 712.8c). Invoke Calamity's ruling says it may cast the back face of a modal
double-faced card. A hand cast offers the back face (`HandFreeCastOfferSupport`), but the graveyard cast flow casts only the card
as it is in the graveyard (`CastCardEffect` has adventure support, `allowAdventure`, and nothing for a back face), so
`CastCardsWithoutPayingManaCostEffect` judges a graveyard card by its front face and never offers a creature card whose back face
is an instant or sorcery.

## 13. A graveyard cast that fails after it is accepted uses up one of "up to N" spells

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (Invoke Calamity's free casts from a hand
and a graveyard): reading `MayCastHandlerService.handleCastCardFromGraveyardChoice`

**Failing tests:**
- None yet. Add to `InvokeCalamityTest`: with Giant Growth (no creature on the battlefield), Shock and Opt in the graveyard,
  accepting Giant Growth, then casting Shock, still offers Opt.

**What the rules require.** CR 601.2: a cast whose requirements can't be met is illegal and the game returns to the moment before
it was proposed, so the player hasn't cast a spell. An accepted graveyard offer of `CastCardEffect` withdraws its choice group
and queues the next round (`nextOffers`) before its cast is checked, so a cast that then fails (no legal target, an unpayable
additional cost) leaves the next round one spell short. The hand flow queues the next round only once the cast begins, and keeps
the round's other offers when it fails.

## 14. A split card cast from a hand without paying its mana cost pays its cost increases twice

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (the generic base of a paid exile, graveyard
and hand cast): reading `MayCastHandlerService.handleMayCastFromHandWithoutPaying`

**Failing tests:**
- None yet. Add to `PaidResolutionCastTest` (or a free hand-cast test): with Thalia, Guardian of Thraben on the battlefield,
  a `CastCardsWithoutPayingManaCostEffect.upTo(1, cardsInYourHand(null))` sorcery casting Wear // Tear's Tear for free costs
  {1}, not {2} (a scratch run left the pool 2 short instead of 1).

**What the rules require.** CR 118.9d and 601.2f: cost increases are added once to the alternative cost, here {0}. A free hand
offer of a split card first pays the increases on a `{0}` copy of the whole card (the `taxPayment` block) and then
`SplitCardCastSupport` pays the chosen half's increases again as the half is cast (CR 709.3a), so every increase is paid twice.
The `taxPayment` block should be skipped for a split card, as it already is for one cast for generic mana.

## 15. "The power of the card" off the battlefield ignores perpetual changes

**Status:** open · **Found:** 2026-12-12, folding Selfless Exorcist (ledger step `entry 50 3`): reading
`AmountEvaluationService.sourceCardPower`

**Failing tests:**
- None yet. Add to `SelflessExorcistTest`: a creature card in a graveyard whose power was perpetually raised (e.g. by a
  `perpetualCardPowerToughnessModifiers` boost) deals damage equal to its boosted power when Selfless Exorcist exiles it.

**What the rules require.** A card's power off the battlefield is its current power, and a perpetual change is part of the card
in every zone. `sourceCardPower` (used by `SourceCardPower` when it isn't reading an exiled cost card) returns only a
characteristic-defining power or the printed power; it ignores `perpetualCardBasePowerToughness` and
`perpetualCardPowerToughnessModifiers`, which `GameQueryService.getEffectiveCardPower` includes. The exiled-cost branch beside it
already reads `getEffectiveCardPower`. Scavenge-style and Exorcist-style "its power" amounts read the printed power instead.

## 16. A triggering spell that left the stack is read as it was when the ability triggered

**Status:** open · **Found:** 2026-12-12, folding The Myriad Pools (ledger step `entry 50 5`): reading
`CopySupport.triggeringSpell`

**Failing tests:**
- None yet. Add to `TheEverflowingWellTest`: cast a permanent spell so The Myriad Pools triggers, then in response make that spell
  a copy of another card (`TargetSpellBecomesCopyOfCardEffect`) and counter it; the target permanent becomes a copy of the
  spell as it was when countered, not as it was when cast.

**What the rules require.** CR 608.2h: once the spell has left the stack, the effect uses its last known information, the spell as
it last existed there. `CopySupport.triggeringSpell` falls back to `StackEntry.getTriggeringSpellSnapshot()`, a snapshot taken when
the ability triggered, so a change to the spell between the trigger and its leaving the stack is missed. Every reader of the
triggering spell (copy, target and characteristic reads) shares the fallback. Sure of the code path, not yet reproduced.

## 17. An overloaded spell with a target group is refused as needing a target

**Status:** open · **Found:** 2026-12-12, doing the former missing-features-to-do.md entry 106 (Bail Out part): Bail Out's two
overload tests and Dynacharge's four overload tests fail on main with `IllegalStateException: Spell requires a target`
(`SpellCastingService`, the cast-time target check)

**Failing tests:**
- `BailOutTest`: "Overload grants the death trigger to each creature you control", "Overload does not protect creatures
  entering after resolution".
- `DynachargeTest`: its four overload tests.

**What the rules require.** CR 702.96b: a spell cast for its overload cost requires no targets, and CR 601.2c casts it as though
it didn't require them. A card that declares its single target through a `target(...)` group is still treated as requiring that
target when overloaded. Suspected cause: `EffectResolution.requiresTargetOnlyThroughTargetGroup` (added in 855e1971c70) sees the
card's target group without checking that the spell was cast overloaded. Sure of the failure, not of the cause.

## 18. "Whenever a red creature or spell deals damage" triggers on damage from a red card's ability in another zone

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 107 (part C, Tephraderm): a probe test with
Justice on the battlefield and Gempalm Incinerator cycled (its cycling trigger dealing 1 damage to a creature) put Justice's
ability on the stack, and it dealt 1 damage to Gempalm Incinerator's controller

**Failing tests:**
- None checked in; the probe was a throwaway test in `JusticeTest`'s module.

**What the rules require.** A spell is a card on the stack (CR 112.1), and the source of a triggered or activated ability is
the object that generated it (CR 113.7): Gempalm Incinerator's cycling trigger deals its damage from a card in the graveyard,
which is neither a creature nor a spell, so Justice ("whenever a red creature or spell deals damage") must not trigger.
`DamageTrigger.spellFilter` is "the source when it isn't a permanent" (a spell, or a card dealing damage from another zone),
which is right for "a source" (Circle of Affliction, Tamanoa, The Red Terror) but too wide for "a spell" (Justice, and
possibly Essence Sliver's "a Sliver"). Suspected fix: give the "spell" readers the spell-only judgment the dealt-damage
trigger's `withDamageSourceSpellFilter` uses (the damage's stack object is a spell, not an ability). Sure of the failure, not of
the fix's reach.

## 19. Orca, Siege Demon's "any number of targets" division must have at least one target

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 107 (part D, Kuldotha Flamefiend): reading
the other divided triggers `StackedDividedDamageTriggerService` announces

**Failing tests:**
- None checked in; read from the card and the service, not run.

**What the rules require.** "Divided as you choose among any number of targets" may have zero targets (CR 115.6; Kuldotha
Flamefiend's ruling for the same wording: "You may choose zero targets"). Orca, Siege Demon's death trigger is a
`DealDividedDamageEffect` with `etbAssignments` and no target restriction but without `allowsZeroTargetsWithPositiveTotal`,
so `StackedDividedDamageTriggerService` requires at least one target and its controller must deal the damage to something.
Suspected fix: set `allowsZeroTargetsWithPositiveTotal` on the card's effect (the service already reads it), and check the
other "any number of targets" triggers it announces (`maxTargets` 0) for the same gap.

## 20. Lodestone Bauble's player with no card targeted is chosen as the ability resolves

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 109 (part 3, Lodestone Bauble): its zero-target
player choice is a `ChoosePlayerEffect` step, asked as the ability resolves

**Failing tests:**
- None checked in; `LodestoneBaubleTest` "With no card targeted the controller still chooses a player, who draws at the next
  upkeep" asserts today's timing (the prompt after both players pass).

**What the rules require.** "Up to four target basic land cards from a player's graveyard": "a player" is chosen with the
targets, and its ruling says that with zero targets "you still choose a player", so it is a choice made as the ability is
activated (CR 601.2c, 602.2b), not one its effect offers as it resolves (CR 608.2d). Choosing at resolution lets the
controller pick after seeing the responses, and the opponents respond without knowing who will draw. With one card or more
targeted the player is their owner, fixed at activation, so only the zero-target case differs. Suspected fix: an activation-time
player choice for an ability whose graveyard targets are "from a player's graveyard" when none is targeted (a prompt during
activation, before costs, kept on the stack entry for `playersThisWay(CHOOSE)` to read), with its client and AI answers. Sure of
the ruling, reasonably sure of the timing; no ruling says when.

## 21. A static or next-draw replacement applies before several older draw replacements without asking

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 109 (part 4, Shared Fate): folded onto
`DrawReplacementEffect`, Shared Fate keeps the competitors it had as an inline exile replacement, but neither it nor any other
static or next-draw replacement competes with the replacements `DrawService.resolveCurrentDrawCardInEvent` tries after it

**Failing tests:**
- None yet. Add to `SharedFateTest`: with Sages of the Anima under player 1 and Shared Fate under player 2, player 1's draw
  asks player 1 which replacement applies, and nothing is exiled or revealed before the answer.

**What the rules require.** CR 616.1: when two or more replacement effects would modify one draw, the drawing player chooses
which applies. `DrawService` applies the first static `DrawReplacementEffect` or `RegisterNextDrawReplacementEffect` as soon as
it is found, so it never competes with Forbidden Crypt, Sages of the Anima, Enduring Renewal, a study counter (Pursuit of
Knowledge), Uba Mask, Notion Thief / Hullbreacher, a first-non-draw-step replacement, Plagiarize or Blood Scrivener; only a
draw doubler, a skip, a look-at-the-top replacement, the exile-style ones and an empty library's win-instead one are offered
against it. The same gap was there for Shared Fate's inline path. Suspected fix: collect every replacement that applies to the
draw into one option list before applying any (the way `beginDrawReplacementSourceChoice` already takes mixed sources), and
answer each kind in `resolveChosenDrawReplacementSource`. Sure of the rule; the list of kinds is from reading the method.
