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

## 733. Hogaak's castability check misreads which creatures can convoke it

**Found:** 2026-12-28, while fixing convoke after delve for a fuzz failure. Found by reading the code; no test written.

`CastLegality.availableConvokeContributions`, read only for a spell mana can't be spent on, gives each creature just the first of its
colors, so a white-black creature may count as white only and Hogaak isn't offered though that creature could pay {B/G} (CR 702.51a).
It also counts a creature that can't become tapped unless it's attacking, which the cast then refuses to tap.

**Likely fix:** use `CastingCostService.convokeColors` and `ConvokePaymentSupport.choose` with an empty pool, as other convoke spells do.

---

## 737. A split card in the hand is offered when one half can be paid for and only the other has a target

**Found:** 2026-12-28, while making modal spells need a mode with a legal target to be offered

A split card in a hand is judged as a whole: `CastLegality.castableCosts` accepts any half's cost and
`FreeCastChecks.hasLegalModes` any half's target. Only the half being cast is evaluated (CR 709.3a). Wear // Tear with {W}
floating and an artifact but no enchantment on the battlefield is marked playable, though Tear has no target and Wear costs
{1}{R} (tried through the published game state). From a graveyard, exile or a library's top each half is judged alone.

Fix: list a hand's split card per half there too (`SplitCards.castableHalves`), with `castableCosts` reading only the cost of
the half a candidate is.

---

## 738. A held permanent goes under a library that was shuffled while it waited

**Found:** 2026-12-28, reading the code (not tried in a game)

`LibraryShuffleHelper` turns a held card's library outcomes into "among the others" only when the library is where it was
going anyway (`HeldMove.intended() == LIBRARY`). A card or permanent on its way to a graveyard whose replacement puts it on the
bottom of the library waits for its controller's choice; if the same effect then shuffles that library, the card still goes to
the known bottom, though it would have been shuffled in had it moved at once.

Fix: apply `HeldMove.shuffled()` to every held move of that library's owner, and let `GraveyardService.place` and
`PermanentRemovalService.placeDeparted` put it at random without a second shuffle event.

---

## 739. The AI pays no mana for an activated ability's {X} beyond the least it allows

**Found:** 2026-12-28, reading `AiCostPayment.planAbility` while fixing the X of abilities that remove X counters.

"{X}, {T}: Tap target creature with power X or less" (Entrancing Lyre, `EntrancingLyre`) and every other ability with an
{X} in its mana cost is only ever activated with X 0 (or 1 where "X can't be 0"), so the AI finds no target or no worth
in it and never uses it. An {X} next to X counters to remove is planned with the mana (Chamber Sentry).

**Likely fix:** let `AiCostPayment.xToAnnounce` offer values up to what the AI can pay for such a cost too, the least that
allows the target for a target bounded by X, and `AiCostPayment.greatestX` the greatest payable one for the listing of
targets. It costs the search a plan per value, so measure it (`cpucost`).

---

## 741. A granted "that many plus one counters are put on it instead" ability does nothing to counters put on a permanent

**Found:** 2026-12-28, methods only tests call; run in a test.

A replacement ability works the same whether it is printed or granted (CR 614.1). `GameQueryService.replaceCounters` for counters a
permanent enters with reads the granted abilities of each permanent (`computeStaticBonus(…).grantedEffects()`), but
`collectCounterReplacements`, which every placement on a permanent on the battlefield reads, takes only `staticEffectsIncludingTemporary`.
So Grizzly Bears given Hardened Scales' ability until end of turn gets one +1/+1 counter from Battlegrowth instead of two (tried in a test; with Hardened Scales itself it gets two). I know of no
printed card that grants such an ability, so it may take a copy or text-changing effect to see it.

**Fix.** Read each source's abilities in `collectCounterReplacements` as the entering path does, without counting an ability twice.

---

## 742. The AI can put its whole library onto the battlefield with Primal Surge and lose with its next draw

**Found:** 2026-12-28, from reading only, while fixing the same with Dance with Calamity.

"Put the exiled card onto the battlefield and repeat this process?" is a plain "may" for `MayAbilityChoiceAiStrategy`, which
says yes, so the process goes on until an instant or sorcery is exiled. In a deck with few or none of them that empties the
library, and the AI loses with its next draw unless it wins first. What Hard answers wasn't checked.

**Likely fix:** decline once the library is about to run out (`PushYourLuck` keeps ten cards for the bounded form), unless
what is on the battlefield by then wins this turn.

---

## 743. Effects that place several cards in a loop of their own can't wait for one card's entry choice

**Found:** 2026-12-28, reading the callers of `putPermanentOntoBattlefield(..., simultaneouslyEntered)`; not reproduced in a game.

CR 614.12a, 616.1: every choice about how a permanent enters is made before it enters, by its controller, for each of the permanents that enter
together. The entry batch (`BattlefieldEntryBatchSupport.begin`) and token creations do that; these still place their cards one after the other and go
on while a question is open: `LivingDeathEffectHandler`, `ExileFaceDownPileEffectHandler`, `StrongholdGambitEffectHandler`,
`PutImprintedCreatureOntoBattlefieldEffectHandler`, `PutTopCardsOfDamagedPlayerLibraryFaceDownAsCybermenEffectHandler`,
`RevealUntilCountMatchingCardsForDestroyedPermanentControllersEffectHandler`, `SeekLibraryEffectHandler`, `DistributeFoundLandsContinuation`,
`ExileAndReturnTransformedService`, `FlickerEffectHandler`, `MulliganService` (Karn's restart).

For these, read from the code: the order of what changes the counters (Hardened Scales and Corpsejack Menace) is asked for the first card only, and a
second card's "tapped or untapped" question (Archelos and Authority of the Consuls) replaces the first one's, so the first card would never enter.

**Likely fix:** hand the cards to `BattlefieldEntryBatchSupport.begin`; then the guard in `BattlefieldPlacementService.place` that doesn't ask when
`simultaneouslyEntered` isn't empty can go. The flicker, the transformed return and the restart have work of their own after each card.

---

## 744. As-enters choices of a batch are asked in the batch's order, not in turn order

**Found:** 2026-12-28, reading `BattlefieldEntryBatchSupport.askNativeChoices` and `continueChoices`; not reproduced in a game.

CR 616.1, 101.4: when several players choose at the same time, they do so in APNAP order. Choices like an Aura's host, riot, devour or tapped/untapped
are asked member by member in the order the batch lists its cards. Only the counter replacement order, asked as the entries are settled, follows turn
order. **Likely fix:** sort the members by `SubjectResolutionService.apnapOrder` for the asking and keep the batch's order for the entering.

---

## 745. Ashiok's exile instead of a life payment takes a card that is entering from the library

**Found:** 2026-12-28, reading `LifeSupport` (the `hasLifePaymentReplacement` branch); not reproduced in a game.

CR 614.13b, whose example is this very card: with Ashiok, Wicked Manipulator, life paid as a land enters from the library ("you may pay 2 life",
Breeding Pool) exiles the next cards and ignores the land that is entering. The branch exiles with `deck.removeFirst()`, so whenever the entering card is
still in the library as the choice is made (a batch does keep it there) that card is exiled. Whether playing a single land from the top of the library
is affected too was not checked. **Likely fix:** skip `PreEntryChoiceSupport.cardIdsEnteringTogether` there, as the discard of a hand and the mill do; the
check that the library has enough cards may have to leave them out as well.

---

## 746. K'rrik and life limits are missing from plot and Room-unlock costs

**Found:** 2026-12-29, refactors entry 138, stage 0 (read in the code, not run)

K'rrik, Son of Yawgmoth ("for each {B} in a cost, you may pay 2 life rather than pay that mana") applies to every cost, so to the
special actions too. Turning a permanent face up now reads it (it didn't: tested in `KrrikSonOfYawgmothTest`), but the plot costs
(`CastingCostService.handPlotCost`, `libraryTopPlotCost`) and Room-unlock costs (`getRoomUnlockCost`) never turn {B} into a symbol
payable with life. Besides, both plots (`SpellCastingService`, the two `plotCost.canPay` checks) take life for a Phyrexian symbol as
always payable, so a player with 1 life, or one who can't lose life (CR 119.4, 119.8), isn't refused; and `libraryTopPlotCost`
picks its cost with `withinPayableLife`, which an Angel of Jubilation limits though plotting is a special action.

**Likely fix:** as in `GameService.turnFaceUpManaCost`: `withBlackManaAsPhyrexian()` when `canPayBlackManaWithLife`, then judge
`withinPayableLifeForSpecialAction` instead of the cost itself. Failing test first.

---

## 747. A manifested card is offered its morph cost though the non-mana part can't be paid

**Found:** 2026-12-29, refactors entry 138, stage 0 (read in the code, not run)

`GameService.canPayTurnFaceUpManaCost` judges only the mana of a morph cost. A manifested Zombie Cutthroat of a player with 4 life and
{3}{B}{B} is asked "Mana cost" or "Morph cost", and the second answer is refused. Nothing wrong is ever paid.

**Likely fix:** let the morph option also need `CostHandler.canPay` of each of `Card.getMorphNonManaCosts`.

---

## 748. "Put up to X +1/+0 counters" of four Clockwork creatures ignores effects that change how many counters are put

**Found:** 2026-12-29, refactors entry 158 (read in the code, not run)

`PutCappedCountersOnSourceEffectHandler` (Clockwork Avian, Clockwork Beast, Clockwork Steed, Clockwork Swarm) sets the new number of counters itself with
`Permanent.setCounterCount` and only announces them, so replacement effects such as Doubling Season's never apply to them (CR 614.1a). Other
effects put counters through `PermanentCounterSupport`.

**Likely fix:** put them through `PermanentCounterSupport.placeCounterOnPermanent`. "This ability can't cause the total number of +1/+0 counters on this creature
to be greater than" the cap holds for the replaced number too, so cap it after the replacements. Failing test with Doubling Season first.

---

## 749. An activated ability with "target spell or permanent" never offers the player a spell

**Found:** 2026-12-29, refactors entry 155 (read in the code, not played)

**Cards:** Blind Seer, Eight-and-a-Half-Tails (second ability); any other activated ability whose target may be both.

**Problem.** `ActivatedAbility.isSpellOnlyTarget` is false for such an ability, so the client gets
`needsSpellTarget = false` and enters permanent targeting, and `ValidTargetService.computeValidTargetsForAbility` returns only permanents and
players. A stack entry can be clicked only in spell targeting, so a human can't choose a spell (and with no permanent the targeting is
cancelled). The server accepts a spell's id. Spells with the same wording are fine: their cast asks for the target as a choice that lists
stack entries.

**Likely fix:** Return the legal stack ids beside the permanents and let the client click a stack entry whose id is in the valid targets.

---

## 751. A cast that splices never asks which replacement effect applies to the permanents it sacrifices

**Found:** 2026-12-29, reading `SpellCastingService.askCastCostSacrificesFirst` while testing the splice costs (a debug run confirmed the ids reach it and no question follows).

CR 616.1: when several replacement effects apply to a permanent leaving, its controller chooses one. A cast asks that before anything is paid and is then made again, but only while nothing has been logged since it began (`CastStartState.logSize`). `resolveAndAppendSpliceEffects` logs "X splices Y onto Z" as the choices are worked out, before that check, so a cast that splices is never asked, whichever cost makes the sacrifice.

Likely fix: log the spliced cards once the cast is past the questions (where the alternative cost is logged). Test: splice a card onto a spell with casualty or a kicker sacrifice and sacrifice a Gravebane Zombie while the opponent controls Kalitas, Traitor of Ghet.

---

## 752. A card exiled with Dawnhand Dissident is offered without the counters its cast must remove

**Found:** 2026-12-29, moving the cast costs of exile permissions to their cost handlers (a probe on the engine confirmed it).

Dawnhand Dissident lets its controller cast creature cards exiled with it "by removing three counters from among
creatures you control in addition to paying their other costs". With no counter on any creature, `CastLegality.exileCasts`
still offers such a card when its mana can be paid (the hint, and the AI's candidates); the cast is then refused. A cost
that can't be paid can't be chosen (CR 118.3). Casts from a graveyard and from the top of a library are judged right.

Likely fix: in the exile branch of `CastLegality`, when the source's permission is the only one that covers the card, ask
`optionCosts.canPayAll` with `castCosts.permissionCostRecords` of the `CastSource.Exile`, as
`graveyardPermissionCostsPayable` does. `ExileCastRules.check` shows when the counters aren't owed (a direct play permission).

---

## 754. Share the Spoils exiles another card when another effect casts a card exiled with it

**Found:** 2026-12-30, while making a cast an effect makes from exile use no other permission (entry 139)

**Rule.** "During each player's turn, that player may play a land or cast a spell from among cards exiled with this
enchantment, and [...]. When they do, exile the top card of their library." "When they do" is a play made through that
permission. A spell another effect has cast as it resolves (CR 608.2g) isn't one.

**What the engine does.** The card's triggers ask `exiledWithThis()`, which any cast or land play of a card exiled with it
matches, so the top card is exiled then too. (For Voltaic Visionary and other cards that say "a card exiled with this" that
is right.) Seen by reading the stack in a test that casts such a card with `castDuringResolution`.

**Likely fix.** A form of the trigger that also asks for the permission: the cast event would have to carry which permission
it used, as the exile rules know it (`ExileCastRules.Use`).

---

## 755. A cast's costs don't agree on which objects its other costs leave free

**Found:** entry 138 stage 5, `CastCostQuestions.candidates`. For an additional, kicker or buyback cost the question still offers an object the cast already names for another cost; the cast is then refused as a whole. For a permission's or an alternative cost every named object is left out, even where tapping a permanent for one cost and sacrificing it for the other is legal.

**What happens:** the first offers an answer that can't be paid, the second hides a legal one. Rule 601.2h (costs are paid in any order), 118.3 (a tapped permanent can't be tapped).

**Likely fix:** leave out what `ChosenPermanentsCostHandler.permanentUse` and `CostHandler.cardsTaken` say two costs can't share, for every part alike.

---

## 756. A face-down creature that lost its morph to Blood Moon or Blood Sun can still be turned face up

**Found:** 2026-12-30, by reading, while moving the cast grants (not reproduced).

Ashaya, Soul of the Wild makes a face-down nontoken creature you control a Forest land. With Blood Moon it is a Mountain and loses the abilities
its rules text gives it (CR 305.7); with Blood Sun it loses all abilities except mana abilities. Either way it wouldn't have a morph cost if it
were face up, so it can't be turned face up for it (CR 702.37e). `TurnFaceUpService` refuses only a permanent that loses all abilities
(`losesAllAbilitiesByEffect`, `StaticBonus.losesAllAbilities`), which is neither of these. `BattlefieldCastRules` (spellmorph) asks
`GameQueryService.hasLostAllAbilities`, which knows Blood Moon's case but not Blood Sun's. **Fix.** Ask both through one question of
`GameQueryService` that covers all three ways to lose printed abilities as `hasLostPrintedAbilities` does, without its "face down" answer; test with
Ashaya, each of the two and a morph creature.

---

## 757. Mana an assisting player pays counts as mana the caster spent for expend

**Found:** 2026-12-30, while folding the mana spent on a spell (refactor 141). Proven with a throwaway test on 6201fcda26b:
All-Star Kicker cast for {R}{R} and kicked by player 2's {3} makes player 1's Bark-Knuckle Boxer indestructible.

A player expends N by the mana "that player spent this turn to cast spells" (CR 700.14). `CastHistory.manaSpentToCast` sums
`SpellEvent.AsCast.manaSpent` of the casts a player made, which includes what another player paid through assist
(CR 702.132a; All-Star Kicker's kicker). So All-Star Kicker kicked with three mana of an opponent makes its caster expend
4 (Bark-Knuckle Boxer) with two mana of their own, and the assisting player's three are never counted for them.
The spell's own total is right: "mana was spent to cast it" asks for any player's mana.

---

## 758. The riders of mana an assisting player pays don't apply to the spell

**Found:** 2026-12-30, by reading, while folding the mana spent on a spell (refactor 141). Not proven with a test.

`SpellEvents.applyManaRiders` takes the rider mana kept for the spell from the caster's pool only. Mana with an effect on
the spell it is spent on (CR 106.6) that the assisting player pays (`SpellCastingService.playAssisted`) stays in
`ManaPool.spentSpellRiderMana` of that player's pool and its effect is lost. Only All-Star Kicker has assist now.

---

## 759. Zndrsplt's Judgment: friends create their tokens, and foes return their creatures, one player after another

**Found:** 2026-12-30, planning refactor entry 144 (read, not run)

**The rule.** Ruling of 2018-06-08: the friends choose in turn order, "then each of those players create a token at the same time. ...
Repeat this process for foes, who choose a creature one at a time and then return them all to their owners' hands at the same time."
CR 608.2e says the same: the choices for an action are made in APNAP order, then the action is processed simultaneously.

**What the engine does.** `ZndrsplatsJudgmentEffectHandler.finish` puts one `ZndrsplatsJudgmentActionEffect` for each player into the
resolution, and `performFriendActions` resolves one for each friend, so with two friends or two foes (you and your opponent) the tokens
enter, and the creatures leave, one after another: a "whenever another creature leaves the battlefield" ability of the first creature
doesn't see the second one leave with it.

**Likely fix.** One token creation for all friends' choices and one return for all foes' choices, over the chosen set.

---

## 760. Lich's Mastery exiles what was chosen one object at a time

**Found:** 2026-12-30, planning refactor entry 144 (read, not run)

**The rule.** "For each 1 life you lost, exile a permanent you control or a card from your hand or graveyard." CR 608.2f: an action taken
on several objects is in most cases processed simultaneously.

**What the engine does.** `ExileForEachLifeLostEffectHandler.exile` exiles the graveyard and hand cards one by one and then each permanent
with its own `removePermanentToExile`, so the permanents don't see each other leave. Look for a ruling before changing it.

**Likely fix.** One `DepartureBatch` for the permanents, together with the cards.

---

## 761. An entering permanent's static abilities act on others while it is only being judged

**Found:** 2026-12-31, refactor 143.

CR 614.12: to see which replacement effects apply to an entering permanent, look at it as it would exist on the
battlefield, with its own static abilities "that would apply to it" and the continuous effects that already exist. It
isn't there yet, so its abilities do nothing to other permanents.

`LayerSystemService.beginPassWithEnteringPermanent` adds it to the slots of the pass, and in layers 3 to 6 it is a source
for every slot: with March of the Machines entering, Mind Stone is a creature inside that pass. In layers 7a and 7c
`PermanentFinisher` already limits it to itself. It shows only when something asks about another permanent
within the pass, for example a count of creatures in a condition of "enters with counters".

Likely fix: in `scopeTargets`, `addIfNamed` and the handler harvest, let an instance whose source is the entering slot
name only that slot. `LayeredBoardCacheTest.anEnteringPermanentsPassAnswersBoardWideQuestionsItself` expects the present
behavior to show that the scope's memo isn't used; it needs another way to show it.

---

## 762. A creature card that perpetually becomes only an artifact keeps the creature types it perpetually gained

**Found:** 2026-12-31, while putting the perpetual changes into one value (refactor 141); by reading, not proven by a test.

`PerpetuallySetTargetCreatureCardTypeEffectHandler` (Reezug, the Bonecobbler) marks the card's printed creature types as replaced (`PerpetualChanges.creatureTypesReplaced`), but leaves the creature types it perpetually gained before (`PerpetualChanges.subtypes`). They apply after the printed ones are dropped, so a card that perpetually became a Zombie and is then only an artifact is still a Zombie. An object that loses a card type loses the subtypes of that type (CR 205.1a). `PerpetualChanges.loseCreatureTypes()` drops both; what a creature type gained later should do needs a look first.

---

## 763. Case of the Uneaten Feast lets creature cards be cast that reached the graveyard after its ability resolved

**Found:** 2027-01-01, moving the card tests' end step helpers to the harness

MKM 10: "Solved — Sacrifice this Case: Creature cards in your graveyard gain 'You may cast this card from your graveyard' until end of turn." The cards gain an
ability, so which cards have it is fixed when the ability resolves (CR 611.2c), and a card put there later is not among them. The card uses
`AllowCastMatchingCardsFromGraveyardThisTurnEffect`, a permission of the player that covers every matching card for the rest of the turn. That is right for cards that
say "you may cast ... from your graveyard this turn", not for this one.

`CaseOfTheUneatenFeastTest.creatureEnteringGraveyardAfterResolutionDoesNotGainCastingAbility` is meant to prove the right behaviour, but passes only because its
private `resolveEndStepTriggers` runs on into the other player's turn, where the cast is refused anyway. With `advanceToEndStepAndResolve()` (the trigger resolves and
the game stays in the end step) it fails. Its class keeps the private helper until this is fixed.

**Likely fix:** grant the permission to each creature card in the graveyard as it resolves (a floating effect on the card, like `GraveyardCardCastPermission`), then use
`advanceToEndStepAndResolve()` in the test. Check the other users of the effect for the same wording.

---

## 764. A card that goes "second from the top or on the bottom" moves before its owner chooses

**Found:** 2027-01-01, while implementing entry 154 (read from the code, not tested)

CR 608.2d: the owner announces the choice while the effect is applied, before the permanent moves. `PutTargetPermanentIntoLibraryNFromTopOrBottomEffectHandler`
(19 card files name its effect) first puts the permanent into the library and then asks with `ChoiceContext.LibraryEndChoice`. A face-down permanent is so
revealed (CR 708.9) before its owner chooses, and nobody is asked when a replacement sends it elsewhere. The two cards of a melded permanent are not arranged
by their owner when they go to the same end (CR 401.4). Hinder (`CounterSpellEffectHandler.counterOntoChosenLibraryEnd`) also asks after the card has moved.
Likely fix: as the top-or-bottom cards now do, ask with `ObjectLibraryEndChoice` and let `PutOnLibraryEndsEffect` move the permanent, with a position for the upper end.

---

## 765. Replacements of counters don't apply to the Clockwork creatures' "put up to X counters"

**Found:** 2027-01-01, while implementing entry 154 (read from the code, not tested)

`CappedCounterAmountContinuation` (before: the handler of `PutCappedCountersOnSourceEffect`) adds the chosen number to the permanent directly, so Doubling Season
and the like don't change it (CR 614.1a, 616.1). Going through `SimultaneousCounterSupport` alone would be wrong too: the ability "can't cause the total number
of +1/+0 counters to be greater than" its cap, so the result after the replacements needs the cap. Cards: Clockwork Beast, Avian, Steed, Swarm.

---

## 767. A copier that copies twice before it enters keeps the counters of the first copy

**Found:** 2027-01-01, reading `CloneService` for CopyPermanentOnEnterEffect.

CR 707.9e: when another copy effect applies to the object after one whose exception is an additional effect (counters it
enters with), that exception's effect doesn't happen. Altered Ego (+1/+1 counters, X) that copies an uncopied Clone and then copies a creature has
no such counters (the rule's own example).
`CloneService` leaves the counters of the first application on the entry (`enterWithCounters`). Read only, not shown by a
test. Likely fix: collect the entry's counters per application and drop those of an application that a later one replaces.

---

## 768. A token copy of Vizier of Many Faces counts as embalmed

**Found:** 2027-01-01, `CopyPermanentOnEnterEffect.When.EMBALMED`.

"Except if this creature was embalmed, the token has no mana cost, it's white, and it's a Zombie in addition to its
other types." `EMBALMED` asks whether the entering permanent is a token, so a token copy of Vizier made another way gets
the exception too. Likely fix: the embalm ability marks the token it makes, and the condition asks for that mark.

---

## 769. A flickered permanent that may enter as a copy loses what the flicker adds

**Found:** 2027-01-01, `FlickerEffectHandler.placeAfterImmediateExile`.

When the returning card has an "enter as a copy" choice, the method returns `() -> {}` in place of the step that adds the
return counters or the bonus, so for example Hallowed Respite's +1/+1 counter isn't put on it, whether or not it copies.
Read only, not shown by a test. Likely fix: run that step once the copy choice is answered.

---

## 770. The Eleventh Hour's Prisoner Zero keeps the copied creature's noncreature subtypes

**Found:** 2027-01-01, while the copy exceptions of token copies got one form.

Ruling (2023-10-13): "The token will still have any card types it normally has, such as creature or artifact, but it will
lose any non-Alien subtypes it has, such as Human or Vehicle." The engine replaces only the creature types
(`CopyExceptions.alsoOfCreatureTypes`), which is right for Croaking Counterpart, so a copied Vehicle or Equipment creature
keeps that subtype.

**Likely fix:** an exception for "these subtypes and no others" in `CopyExceptions`, read by
`TokenCopySupport.setCopiedTypes`; `TheEleventhHour` uses it. Test with an Equipment creature such as Rabbit Battery.

---

## 771. Grub, Notorious Auntie's token is sacrificed by a delayed trigger instead of its own ability

**Found:** 2027-01-01, same place.

Oracle text (ECL 105, back face): "create a tapped and attacking token that's a copy of the blighted creature, except it has
'At the beginning of the end step, sacrifice this token.'" The ability is part of the token's copiable values (CR 707.9a): a
copy of the token has it too, losing all abilities stops it, and the token's controller controls it. The card uses
`.sacrificedAtNextEndStep()`, a delayed trigger of the creating ability.

**Likely fix:** `.except(CopyExceptions.withAbilities(new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), new
SacrificeSelfEffect())))`, as Chandra, Flameshaper does.
