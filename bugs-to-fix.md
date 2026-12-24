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

## 679. A commander put into the command zone instead of a hand or library still triggers "returned to hand" abilities

**Found:** 2026-12-24, from reading the code (no test run yet)

CR 903.9b makes this a replacement effect, so the commander is never put into the hand or library. The engine asks after the move:
`GameData.deferCommanderZoneMove` holds the card, while the departure event was already emitted with destination HAND or LIBRARY and its batch
is matched before the owner answers. The later arrival in the command zone (`RulesEventLog.consumeDeparture`) seems to come too late for the
triggers. Check with an ability that watches permanents being returned to a hand. Likely fix: ask in the choose stage of the departure
batch for permanents, and hold the event until the answer for cards from other zones.

---

## 680. "If it would leave the battlefield, exile it instead of putting it anywhere else" doesn't stop a move to the stack or out of the game

**Found:** 2026-12-24, from reading the code (no test run yet)

`PermanentRemovalService.leave` skips the replacement for `Destination.Unplaced` (`stack()`, `outsideGame()`). The effect replaces every
way of leaving but exile (CR 614.6), so an unearthed Spellmorph permanent cast from the battlefield, or one an effect removes from the game,
should be exiled. For the stack that also needs an answer to what happens to the cast. A card a subgame takes from the main game needs its own look.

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

## 682. Curse of Leeches takes and gives one life too few in its own test

**Found:** 2026-12-24, in a card test run of the targeting refactor; it fails at 1220e847821 as well

`CurseOfLeechesTest.enchantedPlayerLosesLifeAndControllerGainsLifeOnUpkeep` expects a life total of 21 and gets 20: the upkeep
ability seems not to resolve, or not to trigger. Not investigated. Check first whether the card or the test is wrong.

---

## 683. AcademicAscentTest expects a scry prompt where surveil 1 asks a yes/no question

**Found:** 2026-12-24, in a card test run of the legality refactor; it fails on main without it as well

"The Jace token's -1 ability surveils 1" expects a `Scry` interaction, but surveil 1 asks a may choice. The test needs updating.

---

## 684. Swiftspear's Teachings gives prowess or haste only until end of turn

**Found:** 2026-12-24, while moving spell grants onto the stack entry. YTDM 14.

"When you cast a creature spell, it gains your choice of prowess or haste." names no duration, so the permanent the
spell becomes keeps the keyword (CR 611.2a, 400.7a). `GrantKeywordsToCastSpellEffect` with no duration is handled by
`GrantKeywordsToCastSpellEffectHandler` as "until end of turn". Likely fix: the card passes `Duration.PERMANENT` and the
handler hands any duration given to `StackEntry.grantKeywordsOnEntry` (which already takes one), with a log line that
names no duration for it. Check the other cards of the effect with a null duration against their text at the same time.
