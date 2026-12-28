# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 675. Tokens whose creating effect names no name are named by their bare subtype on most cards

**Found:** 2026-12-23, while fixing entry 88 (Advent of the Wurm), which was fixed only for that card.

CR 111.4 says that when the spell or ability creating a token doesn't specify its name, the name is the token's subtypes
plus the word "Token". Most card classes pass the bare subtype to CreateTokenEffect ("Zombie", "Treasure"), and
TokenCardFactory.create copies it unchanged. So a token of Advent of the Wurm (Wurm Token) and one of another card (Wurm)
don't have the same name, and an object with every card name shares a name with a token named Zombie, which it shouldn't
(CardNames.isCardName tells tokens apart by the suffix).

The likely fix is for TokenCardFactory to add " Token" when the given name consists only of the token's subtypes and isn't
a name the Oracle text gives. It needs the harness lookups (findPermanent, countPermanents, assertOnBattlefield and the
like) to accept the bare name for a token, about 2000 assertions in the card tests that read the name directly to be
changed, the `"Incubator".equals(tokenName)` check, CreateTokenThenEffectHandler, TokenCreationEvent's order and the log
texts that append "token" to be checked, and a run of the whole card test suite.

---

## 676. A token copy of a permanent with its back face up may have the wrong mana value

**Found:** 2026-12-24, while fixing KindlyAncestorTest (a copy of a disturb spell). Found by reading the code;
there is no test yet.

"If a permanent or spell is a copy of the back face of a nonmodal double-faced object (even if the card representing that
copy is itself a double-faced card), the mana value of the copy is 0" (CR 202.3b, 712.6d). A token made as a copy of a
permanent whose back face is up is a double-faced token with that face up (CR 707.8a), and so is the token a copy of a
spell cast transformed becomes (CR 707.10g). `GameQueryService.getPermanentManaValue` gives both the mana value of the
front face, since `showsOwnNonmodalBackFace` doesn't ask whether the permanent is a copy. The copy on the stack is right:
its mana value is 0.

Not settled: a token that entered with its front face up and transformed later could be read either way ("the back face of a
nonmodal double-faced permanent" or "a copy of the back face"), and no ruling was found. The same question decides whether
the token a spell copy becomes counts, as it "is no longer a copy of a spell" (CR 608.3f).

Likely fix: once that is settled, let `showsOwnNonmodalBackFace` say no for a token made as a copy with its back face up,
which needs the permanent to remember that.

---

## 677. Counters some follow-ups, replacements, entries and mana abilities put never ask for the order of their counter replacements

**Found:** 2026-12-23, while fixing entries 114, 121 and 124; narrowed 2026-12-24 after resolving effects, costs and
damage were fixed.

When two replacement effects would change how many counters are put, the controller of the permanent, or the player who
gets the counters, chooses which applies first (CR 616.1). With Pir, Imaginative Rascal and Vorinclex one counter
becomes three or four depending on that choice.

Resolving effects (SimultaneousCounterSupport), costs (CounterPaymentSupport) and the results of damage (DamageSupport,
CombatDamageService) ask. These still apply the replacements in battlefield order without asking:

- counters put by the handler of an answer: CardChoiceHandlerService (a card put onto the battlefield from the hand with
  counters put on it after, two places), LibraryChoiceHandlerService.placeBattlefieldCounter;
- counters put after a card returned to the battlefield: GraveyardReturnSupport (+1/+1 counters after entry, the counters
  of an exiled cost card), FlickerEffectHandler;
- PutCountersEffect with a predicate (PermanentCounterSupport.resolveCounterOnOwnPermanent);
- counters a replacement or prevention effect puts: DamagePreventionReplacementSupport, DamagePreventionService
  (putCountersForDamage, the +1/+1 counters put for prevented damage, giveEachPlayerRadCounters),
  CombatDamageService.replaceCombatDamageWithMill, UntapStepService (counters instead of untapping),
  TurnFaceUpCopyService (counters as it is turned face up);
- mana abilities: GivePoisonCountersManaAbilityEffectHandler, GiveRadCountersManaAbilityEffectHandler and
  PutCountersEffect on a mana ability (ActivatedAbilityExecutionService);
- counters chosen or put as a permanent enters beside BattlefieldPlacementService, which asks (UnleashHandler, RiotHandler,
  SagaChapterService.initializeSaga), and the lore counter of the precombat main phase (StepTriggerService).

Found by reading the code; there is no test yet. The first three groups can call SimultaneousCounterSupport.put with the
parked entry. The replacement and prevention groups and the entries happen inside another event, which has to wait for
the answer: hold the counters until that event is done, as GameData.pendingDamageCounters does, or decide them before it
starts, as the costs do (ActivationRequest.costCounters).

---

## 679. A commander's "returned this way" is recorded before its owner chooses the command zone or the hand

**Found:** 2026-12-24, from reading the code (no test yet); narrowed the same day, when the triggers were fixed.

`ReturnToHandEffectHandler.recordReturned` records what was "returned this way" before the owner of a returned commander chooses
where it goes (CR 903.9b), so a commander kept in the hand isn't counted by the rest of the effect. The log line "is returned to its
owner's hand" is written before that choice too. The card waits in `GameData.heldMoves` until the answer; the record and the log
should be made when it arrives.

---

## 680. A permanent a subgame takes from the main game isn't exiled instead of leaving

**Found:** 2026-12-24, from reading the code (no test yet); narrowed the same day, when moves to the stack and out of the game were fixed.

"If it would leave the battlefield, exile it instead of putting it anywhere else" replaces every way of leaving (CR 614.6), but
`SubgameService.transferAncestors` takes the card after the subgame already has it, so the replacement can't stop it.

---

## 681. Grand Ossuary's counters are targeted as if the dying creature's controller controlled the ability

**Found:** 2026-12-24, while targeting got one check.

"Whenever a creature dies, its controller distributes a number of +1/+1 counters equal to its power among any number of target
creatures they control" is an ability of the plane, so the planar controller controls it, though the dying creature's controller
chooses its targets. Hexproof stops what an *opponent of the permanent's controller* controls (CR 702.11b), so an opposing planar
controller's Ossuary can't target a hexproof creature. The engine judges the targets by the distributing player instead, both
where they are offered (`StackedDividedDamageTriggerService.validTargets` passes `choosingPlayerId`) and on resolution
(`DistributeCountersAmongCreaturesOnDeathEffectHandler`), so such a creature can be chosen.

**Likely fix:** hand `TriggerTargetCollector` the ability's controller beside the choosing player and build the target source from
it; the handler reads the entry's controller. No ruling of the plane speaks of hexproof.

---

## 684. Swiftspear's Teachings gives prowess or haste only until end of turn

**Found:** 2026-12-24, while moving spell grants onto the stack entry. YTDM 14.

"When you cast a creature spell, it gains your choice of prowess or haste." names no duration, so the permanent the
spell becomes keeps the keyword (CR 611.2a, 400.7a). `GrantKeywordsToCastSpellEffect` with no duration is handled by
`GrantKeywordsToCastSpellEffectHandler` as "until end of turn". Likely fix: the card passes `Duration.PERMANENT` and the
handler hands any duration given to `StackEntry.grantKeywordsOnEntry` (which already takes one), with a log line that
names no duration for it. Check the other cards of the effect with a null duration against their text at the same time.

---

## 689. "Prevent the next N damage" shared by several recipients is used in the engine's order, not as the player divides it

**Found:** 2026-12-24, while the prevention shields became `PreventDamageEffect` data (Divine Deflection, Refraction Trap).

CR 615.7: when two or more sources would damage what a "prevent the next N" shield protects at the same time, the protected player (or the permanent's controller) chooses which damage it prevents. For one recipient the engine asks (`DamageDivisionSource`). A shield for "you and/or permanents you control" (`PreventedAmount.Next` with `inTotal`) is one budget for several recipients, and when one combat step or one spell damages several of them, it is used up in the order the engine deals the damage, without asking.

Likely fix: let `DamageDivisionSource` offer the parts of the whole damage event (all recipients the shield covers) and keep each part's share, as it does for one recipient's sources today; the combat step and `DamageSupport.dealAtOnce` both have to ask before the first recipient's damage is dealt.

The redirections of "the next N damage" to you and/or your permanents (`RedirectDamageEffect.next`: Harm's Way, Shining Shoal) have the same gap. The rulings on M10 14 say the player chooses which 2 damage is redirected, and may take 1 from each of two recipients.

---

## 690. A creature that "assigns no combat damage" also has its combat damage prevented

**Found:** 2026-12-24, while reading the combat damage prevention paths (`ExileCardsFromGraveyardEffectHandler`).

An effect that says a creature assigns no combat damage is no prevention. The handler marks the creature both as assigning none and as having its combat damage prevented. Assigning none already covers it; the prevention only matters if something were to undo or read the prevention. Likely fix: drop the prevention half, with a test on the card using it.

---

## 691. Cards discarded together to pay a cost are not ordered when Wheel of Sun and Moon puts them on the bottom of the library

**Found:** 2026-12-24, from reading the code (no test run yet)

The owner arranges cards put into one position of a library at the same time (CR 401.4). A discard by an effect now asks for that order
(`GraveyardService.orderDiscardedAtLibraryBottom`), but `HandCardPaymentSupport.discard` and `discardHand`, which pay costs, don't: the cards
go to the bottom in the order they are processed. Likely fix: collect them with the `discardCard` overload that takes a list, and ask once the
cost is paid; the question comes in the middle of a cast or activation, so that flow has to be able to wait for it.

## 694. A card can't be spliced onto a creature spell that an effect makes an instant

**Found:** 2026-12-24, by reading `SpliceEffect.SpliceHost.appliesTo`.

"Splice onto instant or sorcery" looks for a spell with that type (CR 702.47a). `appliesTo`, `SpellCastingService.resolveAndAppendSpliceEffects` and `CastCosts.spliceCosts` read the host card's own types only, so a creature card with flash that Visitor from Planet Q makes an instant isn't offered splice and refuses it. Likely fix: ask `GameQueryService.cardHasType` for the host's types in all three places. What the spliced text then does on a creature spell already works (Lightning Colt).

---

## 695. A resolution cast's kicker and repeat questions leave out a named hand alternative's mana

**Found:** 2026-12-24, reading the code while the payment of alternative costs became one total (not probed with a card).

`CastAnnouncer.paidPrice` returns no mana for a cast during a resolution that names any alternative cost other than the
mana cost, also when that alternative cost has mana (an emerge, spectacle or prowl cost of the card). `paidMana` is what
the kicker, repeat and X questions add their own mana to when they decide what is affordable, so they can offer a kicker
or a payment the caster can't pay beside that cost. The payment itself is right: it is refused with nothing paid
(CR 601.2h).

**Likely fix:** read the named alternative cost's mana from `CastingCostService.alternativeManaCost`, as the hand cast's
questions already do.

---

## 696. A mana ability without a choice leaves the other players' passes standing

**Found:** 2026-12-24, refactor of the choice endings (R106).

CR 117.4: a step ends, or the top object of the stack resolves, only if all players pass in succession, that is, without
taking any actions in between. Activating a mana ability is an action. The engine: player A passes, B gets priority,
taps a land for mana and then passes; the step ends (or the stack resolves) without A getting priority again.
`ActivatedAbilityExecutionService` even says so in a comment ("mana abilities don't affect priority", under CR 605.3b).
When the mana ability asks for a colour, the answer ends through `InputCompletionService.finish`, which clears the
passes, so the same action is treated in two ways.

**Fix.** Clearing itself has one place: `GameService.act`, after an action whose guard `PRIORITY_OR_MANA_PAYMENT`
needed priority. It wasn't made there because more than the clear has to change:
- `AutoPassService.resolveAutoPass` would ask A again: it stops for an available action and for every step in
  `playerAutoStopSteps`, and doesn't know that A already passed here and only mana was made since.
- a cancelled activation (`AbilityActivationService.revertManaActivations`) never happened, so A's pass has to come
  back; the passes would have to be kept with `revertableManaActivations`.
- the AI's search gets an extra pass node after each mana activation; measure it.

---

## 697. A player whose only creatures are two Orcish Conscripts has no legal attack declaration against Trove of Temptation

**Found:** 2026-12-25, block requirements get one judge (R89); reproduced.

"Attack with at least one creature if able" is a requirement, and requirements are obeyed only as far as the restrictions allow (CR 508.1d).
`CombatAttackService.enforcedOpponentRequirementTargets` asks only whether some creature can attack for free. Against Trove of Temptation (or
Seeker of Slaanesh) with exactly two Orcish Conscripts ("can't attack unless at least two other creatures attack"), `declareAttackers` refuses
[], [0], [1] and [0, 1], so the game is stuck. **Fix.** Ask whether a declaration that disobeys no restriction attacks one of the targets;
best done with the refactor below, which gives the attack search this requirement.

---

## 698. The AI's search knows an opponent's face-down exiled cards

**Found:** 2026-12-24, plan of the AI's casts from other zones (R101); read from the code, not run.

`Determinizer` pools the opponent's hand and library, but their face-down exiled cards (foretold) keep their real identity in every
determinization, so the search plays around a card its player can't see. **Fix.** Pool the face-down exiled cards the AI may not look at.

---

## 699. A player can't promise a gift

**Found:** 2026-12-25, step-by-step casts from hand (R103); seen on Sazacap's Brew (BLB 151).

Promising a gift is an additional cost chosen as the spell is cast (CR 702.174a, 601.2b). The cast session has no step for it and
`CastAnnouncer` reads no gift, so neither a player at the client nor the AI can promise one; only a request that names it up front can (tests).
About 50 cards name a gift. The targets that exist only "if the gift was promised" (`targetWhenGiftPromised`) are no longer asked for when it
wasn't. **Fix.** A gift step (which opponent, or none) before the targets.

---

## 702. The same object can't be the target of two instances of the word "target" unless the card says so in code

**Found:** 2026-12-25, refactor 86 (triggered abilities' targets), at the review of its stage 3. Not caused by it.

**Problem.** CR 115.3: "If the spell or ability uses the word 'target' in multiple places, the same object or player can be
chosen once for each instance of the word 'target' (as long as it fits the targeting criteria)." The engine has the default
the other way round: two target groups of a card, or two target filters of an activated ability, can't share an object
unless the card calls `setAllowSharedTargets(true)` / `withAllowSharedTargets()`. A card whose author didn't think of it
refuses a legal choice, and is removed or can't be cast when the only legal target would have to be chosen twice.

All registered cards and faces were scanned (two or more target groups, no flag), then their Oracle text read: no "another",
"other" or "second" target, and groups whose restrictions one object can meet together.

- **Everyday case:** Vivien, Arkbow Ranger −3 ("Target creature you control deals damage equal to its power to target
  creature or planeswalker"): can't target the same creature twice.
- **Spells, a permanent that is a creature and a planeswalker** ("target creature" and "target player or planeswalker"):
  Lunge, Punish the Enemy, Hungry Flames, Shower of Sparks, Goblin Barrage (kicked), Insult // Injury's Injury, Searing Blaze.
- **Activated abilities, the same:** Chandra, Pyromaster +1; Soul of Shandalar, both abilities.
- **Triggered ability, the same (the only one):** Ravager of the Fells, "target opponent or planeswalker" and "up to one
  target creature that player or that planeswalker's controller controls".
- **Spells, a land creature:** Chandra's Revolution ("target creature", "target land"); Rush of Ice and Roil Spout with
  awaken ("target creature", "target land you control").
- **Spell, any permanent that can be dealt damage:** Jeskai Revelation ("target spell or permanent", "any target").

**Where.** `TargetLegalityService.checkMultiTargetCount` and its callers, `ValidTargetService` (l. 277, 859),
`TriggerTargetLegality.canJoin`, `CastLegality` (l. 1059), `AiTargetSelector`, `AiDecisionEngine` (l. 5354).

**Direction.** Setting the flag on the 15 cards repairs them, each with a test. Turning the default round (shared, and
"another target" declared by the group that says it) would make a new card right without its author thinking of it, but
every card that says "another", "other" or "second" must then declare it. No official ruling on one of these cards says
otherwise; the rulings of Vivien, Jeskai Revelation, Rush of Ice, Hungry Flames and Huntmaster were read.

---

## 704. The total mana value of an ability's targets isn't looked at again as it resolves

**Found:** 2026-12-26, while Saga chapters moved to the ordinary trigger targets (entry 86); read in the code, not measured.

"Gain control of up to two target creatures with total mana value 6 or less" (The Super Hero Civil War, chapter I) limits the targets as they are chosen
(`AggregateManaValueTargetEffect`, `GainControlOfTargetEffect.withinTotalManaValue`). Whether a target is still legal is checked again on resolution (CR 608.2b), but the total is not: if one
target's mana value has grown by then (it became a copy of something bigger), both are still taken. Kairi, the Swirling Sky does look again, and drops only the later targets beyond the limit.
No ruling was found for either card on what happens when the total is exceeded on resolution, so the two should be settled together, with a source.

---

## 705. A spell listed as castable may count one permanent's mana and its convoke or improvise tap

**Found:** 2026-12-26, entry 103's stage 3, by reading the code after main's fix 966e3a8bcb5, which made only the AI skip such casts. There is no test
for a human's listing yet.

`CastingCostService.canPayTotalMana` adds every untapped creature or artifact that could be tapped for convoke or improvise to a mana pool that, for the
listing of what a player may cast, already holds the mana those permanents could make. A permanent can be tapped only once (CR 702.51a, 702.126a). With
five Swamps and Obelisk of Esper, Fen Hauler ({6}{B}, improvise) is offered, and the cast can't be paid once it begins. `CastCostQuestions.totalPayable`
and `convoke`, which work out how many permanents a stopped cast must tap, count the same way. The payment itself is right, so no cast is paid with too
little.

The AI asks `AiCostPlanner.paysOnlyByTappingTwice` (called from `CastCostChoice.tapsTwice`) with `CastingCostService.tapPayment`. When the engine's own
answer counts right, that check and `tapPayment` can go.

Waterbend counts the same way: `CastAnnouncer.waterbendXCap` and `CastCostQuestions.choosingCost` add the mana of every source to the taps of every
untapped artifact and creature (CR 701.67a), so with Living Lands a human casting Crashing Wave is offered an X one too high for each untapped Forest that
could do either. The AI lowers that X itself (`AiCostPlanner.greatestPayableX`), found 2026-12-28 from a fuzz failure.

---

## 706. A convoke or improvise question doesn't count the life K'rrik's controller may pay for black mana

**Found:** 2026-12-26, entry 103's stage 3, by reading the code; there is no test yet, so confirm it with one first.

`CastingCostService.canPayTotalMana` lets a player pay life for black mana (`ManaCost.withBlackManaAsPhyrexian`) together with convoke and improvise.
`CastCostQuestions.convoke` and `totalPayable` price the same spell without it. For a spell that is payable only with that life and with permanents
tapped, `convoke` would find no set that pays and return null, so the player isn't asked for permanents to tap, though the spell was offered.

---

## 707. "That creature's power" of a triggering creature that left is read as the ability triggered, not as it last existed

**Found:** 2026-12-26, refactors entry 97 stage 5b, reading `AmountEvaluationService.triggeringPermanentPower` / `triggeringPermanentToughness` (not reproduced)

**Rule.** CR 608.2h: an effect that needs information from a specific object that is no longer in the zone it was expected to be in uses its last known information, so its
power just before it left the battlefield.

**What the engine does.** Once the triggering permanent has left, both methods return the power or toughness the trigger's matcher recorded on the stack entry as the ability
triggered (`getTriggeringPermanentPowerAtTrigger`, set for enters and attack triggers by `EtbTriggerService`, `AttackTriggers`, `ZoneChangeRequests`) and look at the departed
snapshot's `getLastKnownPower` only when nothing was recorded. A creature that enters as a 3/3, gets -2/-0 in response and then dies still counts as power 3 (Madame Null, Power
Broker: pay 3 life for three counters, or Aradesh, the Founder's "if its power is 4 or greater").

**Likely fix.** Look for the departed snapshot first and fall back to the recorded value; for "dies" triggers both are the same. A failing test per method first.

---

## 708. Hard activates Illusionary Mask for X = 0 without end

**Found:** 2026-12-26, seeded AI games (R103); seen on main f20ff408fd3 and before stage 2 of refactors entry 103.

In seeded game G0002 (`scratch/R103/onegamezero.sh <worktree> 2`) Hard activates Illusionary Mask ({X}: cast a creature card from your hand face down), the
ability resolves with no creature card cast, and its next main-phase decision activates it again: the turn never ends. With X = 0 the ability costs nothing, and
nothing stops the AI from repeating an activation that changed nothing (casts have `wasGivenUp`; abilities have no such memory).

**Direction.** In `HardAiDecisionEngine`'s ability search, don't offer an ability again in a step when its last activation left hand, battlefields and mana as they
were; or at least don't offer an {X} ability whose affordable X is 0.

---

## 711. An AI that chooses the attackers of its opponent's creatures plans with its own

**Found:** 2026-12-27, attack requirements get one judge (refactors entry 113); read from the code, not run.

**Rule.** Master Warcraft: "You choose which creatures attack this turn", so its controller declares the active player's creatures as attackers (ruling 2005-10-01: regardless of whose turn it is).

**What the engine does.** The declaration prompt then goes to the chooser, with indices of the active player's battlefield. `EasyAiDecisionEngine`, `MediumAiDecisionEngine` and `HardAiDecisionEngine`
`.handleAttackers` take `activeDecisionPlayerId` for the attacking player, which is the chooser, and look those indices up on the chooser's own battlefield: they weigh the wrong creatures, or
fail with an index out of bounds when the chooser has fewer permanents. `getMaxAffordableAttackers` and `prepareAttackersForTax` count the chooser's mana for the active player's costs.

**Likely fix.** Take the attacking player from `gameData.activePlayerId` there, and have a chooser who isn't the active player attack with as little as the engine accepts
(`CombatAttackService.requirementObeyingDeclaration` of nothing), since the attack is on itself. A test per AI: it resolves Master Warcraft on its opponent's turn with fewer permanents than they have.

---

## 712. The client locks one choice of required attackers when the restrictions leave several

**Found:** 2026-12-27, attack requirements get one judge (refactors entry 113); read from the code, not run.

**Rule.** CR 508.1d: a declaration is legal when it obeys as many requirements as any that disobeys no restriction does, so of two creatures that attack if able, under Silent Arbiter ("no more than one
creature can attack each combat"), the player may attack with either.

**What the engine does.** `handleDeclareAttackersStep` sends one such choice as `mustAttackIndices`, and `game.component.ts` selects those creatures and doesn't let the player take them back (the
`mustAttackIndices().has(index)` return as an attacker is clicked), so the other choice, which the engine accepts, can't be made.

**Likely fix.** Send as required only the creatures that attack in every accepted declaration (ask the judge again without each creature of the one found), or only preselect them in the client and leave the
verdict to the engine, whose message now names the creature.

---

## 713. Whoever chooses a player's attackers with Master Warcraft has them all attack that player's opponent

**Found:** 2026-12-27, attack requirements get one judge (refactors entry 113); read from the code; what is refused was reproduced.

**Rule.** Ruling 2008-04-01: with a planeswalker on the defending side, the controller of Master Warcraft chooses the complete group of attacking creatures, then the active player chooses for each who
or what it attacks (CR 508.1b).

**What the engine does.** `CombatAttackService.declareAttackers` takes one declaration from the chooser and refuses any target but the defending player ("Only the active player can choose what an attacker
attacks"), and the active player is never asked. So no attack on a planeswalker or battle can be made, and a creature that must attack a planeswalker if able attacks the player instead (the requirement
count takes the defending player for the only target then, so that such a board has an accepted declaration).

**Likely fix.** After the chooser's declaration, ask the active player for each attacker's target when there is more than one, and judge the requirements on the finished declaration.

---

## 714. Two "all damage to you and permanents you control" redirections can each take one recipient's share of the same damage event

**Found:** 2026-12-27, while the redirect shields became `RedirectDamageEffect` data (Saving Grace, Gideon's Sacrifice, Heroic Sacrifice).

A player with two such effects chooses one of them for the damage dealt at once (Saving Grace ruling of 2017-07-14: all of it goes to one chosen creature). The engine runs one replacement event for each recipient and asks for each, so for damage dealt at once to the player and to a permanent of theirs, different creatures can be chosen.

Likely fix: remember the gathering effect chosen in the open damage event (as `GameData.nextDamageShieldsUsedInOpenEvent` does for "the next time") and offer only that one for the event's other recipients.

---

## 715. The AI exiles its whole library with Dance with Calamity

**Found:** 2026-12-27, reviewing the free casts (refactors entry 125); read from the code, and older than that change.

"As many times as you choose, you may exile the top card of your library" asks "Exile the top card of your library?" again and again, and `MayAbilityChoiceAiStrategy` says yes to every such question. So the Easy and Medium AI go on until their library is empty: the total mana value is far over 13, nothing is cast, and they lose with their next draw. How the Hard AI values the question wasn't checked.

**Likely fix.** Let the AI stop once the total mana value of the cards exiled this way is close to the 13 that `AmountComparison` allows (a push-your-luck rule such as: stop at 8 or more), and never answer yes when it would leave the library almost empty.

---

## 716. A simulated game puts its triggered abilities through the live game's engine, which throws in the middle of the event

**Found:** 2026-12-27, while testing the simulated payment of a mana ability that sacrifices a creature. AI search quality; no
rule of the live game is broken.

`GameData.simulationCopy()` copies `rulesEventListener` and `heldTriggerDoor`, which `GameSetupService` binds to the trigger
pipeline of the engine that made the game. Hard's simulator is another Spring context (`HeadlessSimulationContext`) with its own
`GameMutationCoordinator`, so `TriggeredAbilityStackService.triggerOnce` ends in the live `GameLogService.record`, which finds the
copy in no action of its own coordinator and throws `IllegalStateException: Game logs may only be appended inside their game's
mutation scope`. The first ability is on the stack by then; the others never trigger, the rest of the action is lost, and
`GameSimulator` logs the exception at trace. Abilities that watch a permanent enter aren't hit, those that watch one die or be
sacrificed are.

Reproduction: two Blood Artists and a Grizzly Bears of player 1 on the battlefield, Pyroclasm in hand with {1}{R} floating.
Simulated on a copy through `HeadlessSimulationContext.getSimulator()` (begin the cast, pass), one ability is on the stack once
the three creatures have died. With `copy.setRulesEventListener(<the headless context's RulesEventPipeline>::process)` before it,
all six are (CR 603.2, 603.10a: each Blood Artist sees both others and itself die).

**Likely fix:** the simulator binds both to its own pipeline on every copy it is handed (at `MCTSEngine`'s copies, or as
`GameSimulator` begins an action on a game not yet bound). It makes simulated games do more, so measure the search again.

---

## 717. An AI answers "remove X counters" with an X its own target doesn't allow, and stops

**Found:** 2026-12-27, AI games of R82s5 (6 of 6 games on main without R82s5, each with Quillmane Baku in play from the start).

Quillmane Baku: "{1}, {T}, Remove X ki counters from this creature: Return target creature with mana value X or less to its owner's
hand." With one ki counter and only creatures of a greater mana value to choose from, the Hard AI activates the ability at such a
creature. `XValueChoiceAiStrategy` then answers with the greatest X (1), and the engine refuses it: "Target must be a creature with
mana value X or less." Nothing asks the AI again, so in the test games it did nothing more and the game stood still.

**Likely fix:** when the AI picks targets for an activated ability with a counter-removal X, judge them with the greatest X the
counters allow (as is done for an X paid with mana), and don't activate without a target. An AI whose X was refused should also
give the activation up, as it gives up a cast. Dominate and Blue Sun's Twilight have the same target text; not checked.

---

## 719. An AI that casts Guff Rewrites History for free answers its targets illegally, and stops

**Found:** 2026-12-28, AI games of R82s6 (game 29 of 80, the same on main without R82s6).

"For each player, choose target nonenchantment, nonland permanent that player controls" allows one target for each player
(`MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE`). When discover, cascade or another free cast during a resolution asks for the
targets in one list (`MultiPermanentChoiceContext.FreeCastTargetGroup`), `MultiPermanentChoiceAiStrategy` takes as many of the
offered permanents as the maximum allows, here all 15. The engine refuses: "Those targets can't be chosen together"
(`CastTargetSupport`), nothing asks the AI again and the game stands still.

Reproduction: a discover 3 (Geological Appraiser) that finds Guff Rewrites History, with two or more nonland permanents under one
player's control, the caster an AI.

**Likely fix:** the strategy already keeps one graveyard card for each owner under this constraint (`onePerGraveyardIfLimited`); keep
one permanent for each controller the same way, its best choice of them. Better still for every constraint: add the targets one at a
time and leave out each that can't be chosen with those before it.

---

## 720. Discover doesn't count a land exiled last as the discovered card

**Found:** 2026-12-28, review of R82s6 (the same before it).

"If the final card exiled during the process described in rule 701.57a has mana value N or less, it is the 'discovered card'"
(CR 701.57c). When the library runs out without a card to cast, the final card can be a land, whose mana value is 0.
`DiscoverEffectHandler.discoveredManaValue` leaves lands out, so there is no discovered card and Hit the Mother Lode makes no
Treasures, where the rule read literally gives ten. The card's rulings (LCI 153) don't mention the case.

**Likely fix:** drop the land check there, after looking for a newer ruling; the land still goes on the bottom, not to the hand.

---

## 721. What some lands could make isn't counted as mana a player could pay with

**Found:** 2026-12-28, R133 (AI payment plans and restricted mana).

`PotentialManaService.manaOutputs` gives nothing for about 25 cards whose effect says neither colors nor an amount to the
estimator: lands that make what another land could produce (Exotic Orchard and its like, CR 106.7), one mana of a color among
permanents or exiled cards (Mox Amber), devotion, noted mana and mana added to a chosen player; nor does it count what a
replacement adds (Mana Reflection, CR 106.6a says what applies to it). So an AI holding only such sources never casts with them,
and the questions judged by `buildManaWindowPool` (kicker, X, "pay {2}?") aren't asked of a player who could pay (CR 605.3a).
Mana already in the pool pays, so a human who taps first isn't stopped.

**Likely fix:** `effectOutputs`'s default branch asks the effect's handler (`availableManaColors`) for the colors; let the handler
say the amount as well, and have each of these handlers answer it.

---

## 722. An AI ordered to play a card by Word of Command plans sources other than lands

**Found:** 2026-12-28, R133.

Only mana from the controlled player's lands may be spent that way (`buildLandManaPool` judges the engine's side), but
`ManaPaymentPlanner` is given no limit to lands, so an AI's plan may tap a creature or an artifact for it. Reproduction: not
written; read from the code. **Likely fix:** a `Sources.LANDS` for `ManaPaymentPlanner.Payment`, chosen where the payment of a must-cast is answered.

---

## 723. An AI never plans mana from a multicolored source for Experiment Five

**Found:** 2026-12-28, R133.

`PayMulticoloredSourceManaCost` counts units with `ManaSourceTrait.MULTICOLORED`, which `ManaAbilityManaSupport` puts on real
mana and `PotentialManaService.traitsOf` doesn't put on planned mana. **Likely fix:** give both one method for a source's traits.

---

## 724. An AI plans one graveyard card for two mana abilities

**Found:** 2026-12-28, R133 (what is left of bug 718).

The search keeps energy, cards in hand and the counters of one permanent that its uses share, but not cards in a graveyard:
two Rubble Rousers ("{T}, Exile a card from your graveyard: Add {R}") and one card there are both planned (CR 118.3). The second
is refused and the mana made so far stays in the pool. **Likely fix:** a `Shared.GRAVEYARD_CARDS` in `ManaPaymentPlanner.takenBy`.

---

## 725. An AI pays life for mana that its spell's Phyrexian mana already needs

**Found:** 2026-12-28, AI games of R133 with the random AI (seed games of Moltensteel Dragon; main does it as often, about 1 in 60 games).

How many Phyrexian symbols are paid with life is announced before the mana is paid (CR 601.2b). The AI's plan for that payment
(`AiManaManager.paymentOf` of a `ManaDue`) isn't told of that life, so with little life left it may also use a mana ability that
costs life (Treasonous Ogre, a painful land). The engine then refuses the payment ("Cannot pay life for Phyrexian mana", CR 119.4), the
life for the mana is gone and the spell isn't cast. The cause is read from the code, not from a test.

**Likely fix:** `AiCastPayment.floatManaForCastPayment` gives the payment `OtherCosts` with 2 life for each symbol of the request's
`phyrexianLifeCount` (and the life its other costs take), as `AiCostPayment` does for an ability, and `phyrexianLifeSymbols` judges each count with it too.

---

## 726. An AI that pays an attack tax with a land that sacrifices itself attacks with nothing

**Found:** 2026-12-28, AI games of R133 (about 1 in 100 games with Baird or Propaganda and Gemstone Mine; main does it too).

The AI picks its attackers as indexes into its battlefield, then makes the mana for the attack tax and declares them. When a mana
ability takes its source off the battlefield (Gemstone Mine's last counter), the indexes after it are one too high: the engine refuses
the declaration ("Invalid attacker index: 4") and the AI falls back to the least attack, with the lands tapped for nothing. An index that
still exists would name another creature. Seen in the log of a Medium game; no test written.

**Likely fix:** `AiDecisionEngine` keeps the attackers (and what each attacks) by permanent id and looks the indexes up after the tax is paid.

---

## 727. Potential mana doesn't say it would come from a Treasure

**Found:** 2026-12-28, R135 (copies of potential mana pools), seen in a probe test.

`PotentialManaService.traitsOf` marks what a source could make as creature, snow, basic-land or legendary mana, but not as Treasure
mana. Security Rhox's alternative cost ("You may pay {R}{G} rather than pay this spell's mana cost. Spend only mana produced by
Treasures to cast it this way.") is judged with `pool.treasureManaPool()`, which is empty for a potential pool. So a player with
Security Rhox in hand and two untapped Treasures and no other mana isn't shown that they can cast it
(`GameActionAvailabilityService.getPotentialPlayableCardIndices` is empty), and an AI never considers that cast. Once both Treasures
were sacrificed for {R} and {G} the cast works.

**Likely fix:** add `ManaSourceTrait.TREASURE` to `traitsOf` as `ManaAbilityManaSupport.provenanceOf` does. Two things must go with it,
or one Treasure would look like {W}{U}{B}{R}{G}: `ManaPool.copyUnitsWith`, which `treasureManaPool` uses, has to keep the over-counts of
a `VirtualManaPool` for the units it takes (the pool knows them only for creature mana, `creatureManaOvercount`), and
`ManaPaymentPlanner.Sources` needs "Treasures" beside creatures and basic lands, so that an AI plans the payment with them alone.

---

## 728. Land Equilibrium keeps working after it lost its abilities

**Found:** 2026-12-28, R132 (judging entering permanents), by reading the code.

`LandEquilibriumSupport.findPlan` counts the printed `LandEquilibriumEffect` of every opponent's permanent without asking
whether that permanent still has its printed abilities, so one that lost them (Imprisoned in the Moon on it, or animated under
Humility) still makes a player sacrifice a land. The other entry replacements ask `hasLostPrintedAbilities` of their source.

**Likely fix:** count a source only if `!gameQueryService.hasLostPrintedAbilities(gameData, source)`, asked after the effect was
found so that boards without the card pay nothing; test in `LandEquilibriumTest`.

---

## 729. The simulator answers "within a total mana value" and "with different powers" picks with cards the engine refuses

**Found:** 2026-12-28, reading who answers `PendingInteraction.LibraryRevealChoice` (R134s2). From the code, not from a game. AI search
quality; no rule of the live game is broken.

`GameSimulator`'s automatic answer to a `LibraryRevealChoice` picks the first `maxCount` of `validCardIds`. Where the prompt also has a
`totalManaValueBound` (Ao, the Dawn Sky; Michelangelo's Technique) or `requireDistinctPowers` (Rip, Spawn Hunter), those cards can be over
the bound or share a power, and `LibraryChoiceHandlerService.handleLibraryRevealChoice` throws and leaves the prompt open, so the
simulated game stops there.

**Likely fix:** pick as the live AI does: `LibraryRevealChoiceAiStrategy.chooseWithinLimits` keeps to both bounds, so share it.

---

## 730. Manifesting several cards from the top of a library loses one when the first one's entry asks a question

`ManifestTopCardEffectHandler` manifests its cards in a loop (`ManifestService.manifestTopCard`) without waiting for an
answer. When the first card's entry pauses in `BattlefieldPlacementService.place`, the next card's question replaces it
and the first card never enters. `CloakTopCardOfControllerLibraryEffectHandler` and `ManifestService.manifestExiledCards`
loop the same way (read, not reproduced). Cards are manifested one at a time (CR 701.40e).

Reproduction (fails on main f0a536d8da6 too: only one question is asked, one card enters):
- Player 1 controls an untapped Archelos, Lagoon Mystic and Omarthis, Ghostfire Initiate with two +1/+1 counters;
  player 2 controls Authority of the Consuls. Player 1's library: Grizzly Bears, Forest.
- Omarthis dies, its trigger resolves. Answer "Untapped" twice.
- Expected: two manifested creatures, empty library. Actual: the second answer fails with "Not awaiting ListChoiceMade
  input", one manifested creature.

`PutCardsOntoBattlefieldEffect(...).manifested()` already waits (`EnteringInTurn`), so writing the top-card forms as a
put over the top cards of the library would fix it.

---

## 731. Only the first card of a batch is asked for the order of its counter replacements

`BattlefieldPlacementService.beginEntryCounterReplacementOrder` asks nothing when `request.simultaneouslyEntered()` isn't
empty: "a permanent entering simultaneously with others keeps the battlefield order". The controller of each affected
object chooses which effect to apply (CR 616.1), so every card of the batch whose order matters should be asked.

Reproduction (the second card isn't asked on main f0a536d8da6 or since 501e4318ea3; before it the first card was lost too):
- Player 1 controls Renata, Called to the Hunt, Hardened Scales and Corpsejack Menace, with two Brightfield Mustangs in
  the graveyard, and casts Push the Limit.
- One question is asked. Answer "Corpsejack Menace": the first Mustang enters with 3 +1/+1 counters.
- Expected: a second question, for the other Mustang. Actual: none; it enters with 4 counters.

Asking each card needs the entry below solved too: the cards placed before a paused one have already moved in an event
that has closed. Asking every card's order before any of them moves would solve both.

---

## 732. A card exiled instead of entering is in another event than the rest of its batch when the next card's entry pauses

A batch that pauses closes its rules-event batch, so what its earlier cards did is matched before the answer, and the
paused card and those after it move in a second event. "Whenever one or more" abilities then trigger twice (CR 603.2c).
Today it takes a first card that doesn't enter, since a card that has entered stops the next one from being asked.

Reproduction (two triggers on main f0a536d8da6 and on 501e4318ea3):
- Player 1 controls Attuned Hunter, Containment Priest, Thunderous Velocipede, Winding Constrictor and Doubling Season,
  with Brightfield Mustang and Clamorous Ironclad (in this order) in the graveyard, and casts Push the Limit.
- The Mustang is exiled instead, then the Ironclad's counter order is asked. Answer it.
- Expected: one Attuned Hunter trigger. Actual: two.

---

## 733. Hogaak's castability check misreads which creatures can convoke it

**Found:** 2026-12-28, while fixing convoke after delve for a fuzz failure. Found by reading the code; no test written.

`CastLegality.availableConvokeContributions`, read only for a spell mana can't be spent on, gives each creature just the first of its
colors, so a white-black creature may count as white only and Hogaak isn't offered though that creature could pay {B/G} (CR 702.51a).
It also counts a creature that can't become tapped unless it's attacking, which the cast then refuses to tap.

**Likely fix:** use `CastingCostService.convokeColors` and `ConvokePaymentSupport.choose` with an empty pool, as other convoke spells do.

---

## 734. A modal spell whose every mode needs a target is offered when none has one

**Found:** 2026-12-28, while making the cast session the only way a client casts

`CastLegality.targetsAvailable` asks `EffectResolution.needsSpellCastTarget`, which is false for any `ChooseOneEffect`,
so a modal spell counts as castable whatever its modes target (CR 601.2c). Hull Breach with {G}{R} floating and no
artifact or enchantment on the battlefield is marked playable in the hand, and beginning it is refused with an error.
The same listing feeds the AI and the exile, library-top, graveyard and command-zone offers.

Fix: judge the modes as a free cast does (`FreeCastChecks.legalNextModeIndices` non-empty, which
`CastLegality` already asks for the front face of a modal double-faced card through `frontFaceHasLegalTargets`), with
the kicker, entwine, escalate and X the caster could pay. Test it through `PlayLandFromHandMessageTest`'s
offered/accepted pattern.

---

## 735. Six more places take a permanent away without asking which of two replacement effects applies
**Found:** 2026-12-28, checking who can still reach the engine error for a removal nobody was asked about. Each path was run in a
test with Rest in Peace on the battlefield and Wheel of Sun and Moon on the owner of the permanent that leaves ("exile it instead"
against "put it on the bottom of its owner's library instead"); each ended in the `IllegalStateException` of
`DepartureService.onlyOutcome`.

The rule: when two replacement effects would change the same event, the affected object's controller chooses which applies (CR 616.1).
The engine asks before anything leaves. These paths don't ask, so the action fails with an error and, for a resolving ability or a
state-based check, the game can't go on:

- **Umbra armor and "sacrifice this Aura instead"** (Bear Umbra, Harmonious Emergence): `GraveyardService.departAuraForReplacement`
  closes the window for questions and destroys or sacrifices the Aura at once (CR 702.89a). The question about the Aura has to be asked
  with the ones about the creature it protects, in `DepartureService.gather`, once umbra armor is the replacement that applies.
- **Coin flips** (Viashino Sandswimmer, Frenetic Efreet, Planar Chaos, Mogg Assassin, Crooked Scales): the branch's effect is resolved inside
  `FlipCoinWinEffectHandler.dispatch` / `FlipCoinDestroyTargetOrRepeatEffectHandler`, where a step can't stop. Insert the branch's
  effects as steps of the resolution (`StackEntry.insertEffectsToResolve`) instead of calling their handlers.
- **"Destroy each nonland permanent with mana value X"** (Engineered Explosives, Ratchet Bomb, Steel Hellkite):
  `DestroyNonlandPermanentsWithManaValueEqualToChargeCountersEffectHandler` and `...WithManaValueXDealtCombatDamageEffectHandler` are not
  marked `AsksDeathReplacementsFirst` and don't use `DepartureService.departAsStep`. They change nothing before, so either is enough.
- **Dralnu, Lich Lord**: `DamageSupport.applyDralnuReplacement` sacrifices in the middle of dealing damage, from a spell and in combat, when
  every permanent goes and no choice of permanents comes first.
- **"You may pay {3} and sacrifice it. If you do, ..."** (Canoptek Wraith, Preferred Selection): the payment made once the player said yes
  (`MayAbilityHandlerService.handleResolutionTimeMayChoice` -> `UnlessPaysEffectHandler.payParts` -> `ResolutionCostPaymentService.pay`,
  the `SacrificeSelfCost` case) calls `askDeathReplacementsBeforeSacrifice` with the window for questions closed, so it asks nothing. Open
  the window for the answer, as `PermanentChoiceHandlerService.runAskingDeathReplacementsFirst` does for a chosen permanent, and ask before
  the mana part is paid.
- **"If this land would enter, instead sacrifice each other ..., then put it onto the battlefield"** (Sheltered Valley): `SacrificeAllPermanentsAsEntersEffectHandler`
  sacrifices while the land is being placed, both when it is played and when it enters with other cards.

Not tried, same shape by reading: `TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffectHandler` (Speedbrood Stalker) and the
life losses with Lich's Duel Mastery that ask nothing ahead: "if you do, lose N life" when no resolution is parked
(`LifeSupport.loseLifeAsStepOfParkedResolution`), The Doctor's Tomb's loss inside another permanent's departure, a second life payment of one
cast after the last shield, and Phyrexian mana in a graveyard cast's cost. They need the Mastery to be a permanent whose own sacrifice has two
possible replacements.

---

## 736. Karn's Temporal Sundering offers creatures for its "target player"
**Found:** 2026-12-28, closing the plan document of the target predicate work

The spell's first target is a player (CR 601.2c), and its slot carries no filter. `ValidTargetService.isValidPermanentTarget` judges an unfiltered slot by all of
the spell's effects instead of the ones bound to that slot, so "return up to one target nonland permanent" keeps permanents in play there, and an
older default for such slots narrows them to creatures. The client highlights every creature; choosing one is refused.

Fix: judge each slot by its own effects. `Card.getEffectTargetIndex` binds effects to target groups, and `doesPositionAllowPlayerTargets` already asks
it for the players. Then see what else the creature default served.
