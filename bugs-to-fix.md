# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 66. Acidic Dagger stops the creature it destroys from being regenerated, though its Oracle text doesn't say so

**Found:** 2026-12-22, card review of MIR 291 (Acidic Dagger).

Acidic Dagger says "Whenever target creature deals combat damage to a non-Wall creature this turn, destroy that non-Wall
creature." Nothing in its Oracle text says that the creature can't be regenerated. CR 701.8c says a regeneration effect
replaces a destruction event, and CR 701.19a says a regeneration shield protects the permanent the next time it would be
destroyed this turn, so a damaged creature with a shield must be tapped, healed and removed from combat instead of
dying.

The constructor of AcidicDagger builds the delayed ability's effect as new
DestroyTargetPermanentEffect(Subjects.triggering(), true). The second argument is cannotBeRegenerated, which
DestroyTargetPermanentEffectHandler passes on to the destruction, so the regeneration shield is not applied and the
creature is put into the graveyard.

The likely fix is to use new DestroyTargetPermanentEffect(Subjects.triggering()) in AcidicDagger. The Acidic Dagger row
in agent-docs/ORACLE_TEXT_EFFECT_MAP.md shows the same wrong argument and should be corrected too.

The failing test is in AcidicDaggerTest: "A non-Wall creature the Dagger's ability would destroy can be regenerated".

---

## 76. Adaptive Armorer's "When an Equipment enters this way" ability still triggers while Doorkeeper Thrull stops entering artifacts from causing triggers

**Found:** 2026-12-22, card review of YECL 1 (Adaptive Armorer).

Adaptive Armorer drafts a card onto the battlefield, then says "When an Equipment enters this way, attach it to target
creature you control." That is a reflexive triggered ability whose trigger event is the Equipment entering (CR 603.12).
Doorkeeper Thrull says artifacts and creatures entering don't cause abilities to trigger, and its rulings say the
trigger event doesn't have to specify artifacts or creatures. If an opponent flashes in Doorkeeper Thrull in response to
the Armorer's enters trigger, the draft still puts the Equipment onto the battlefield, but the attach ability must not
trigger. The same applies to Torpor Orb and similar effects when the drafted Equipment enters as a creature, such as
Lion Sash or Cloudsteel Kirin.

The engine makes the attach ability anyway. SpellbookDraftChoiceInteractionHandler.handleAnswer queues the draft's
follow-up whenever the drafted permanent is on the battlefield, and AdaptiveArmorer's follow-up is
QueueReflexiveAbilityEffect.aboutPickedPermanent. QueueReflexiveAbilityEffectHandler.resolve checks for trigger
suppression (entryCausesTriggers) only when the effect's whenEnters subject is set, as Jailbreak does. The
aboutPickedPermanent branch never makes that check, and the QueueReflexiveAbilityEffect constructor rejects combining
whenEnters with aboutPickedPermanent.

The likely fix is to let an ability about a picked permanent be declared as an enters trigger, judge the picked
permanent with areArtifactOrCreatureETBTriggersSuppressed before the ability is made, and use that form in
AdaptiveArmorer. The other users of aboutPickedPermanent, Vivien's Invocation and Masterpiece Vault, should be checked
against their wording at the same time.

Failing test: AdaptiveArmorerTest, "Doorkeeper Thrull flashed in response to the draft trigger stops the attachment
ability from triggering".

---

## 89. A Class's level 2 or level 3 triggered ability does nothing if the Class becomes a copy of a non-Class permanent before the ability resolves

**Found:** 2026-12-22, card review of YSOS 13 (Advanced Floral Invocations).

Advanced Floral Invocations (YSOS 13) has the level 2 ability "Whenever a land you control enters, creature cards in
your graveyard perpetually get +1/+1." Under CR 717.2a a class level bar means that as long as the Class is level N or
greater, it has the abilities in that section. The level therefore decides only whether the Class has the ability when
the event happens. It is not an intervening "if" clause under CR 603.4, and once the ability has triggered it exists on
the stack independently of its source (CR 113.7a). It must resolve whatever the Class has become since.

The card class registers the ability with TriggerOptions.DEFAULT.withInterveningIf(new SourceCounterThreshold(1,
CounterType.LEVEL)). TriggeredAbilityStackService.write wraps the effect in a ConditionalEffect with that condition, and
EffectResolutionService checks it again on resolution. ConditionEvaluationService.sourcePermanent prefers the live
permanent to the snapshot taken when the ability triggered. The SourceCounterThreshold case in
ConditionEvaluationService.isMet reads the class level only if the permanent's current card has an activated ability
with ClassLevelUpEffect, and otherwise counts level counters. If the Class has become a copy of Grizzly Bears, for
example through Cytoshape while Opalescence makes it a creature, that count is 0, the condition fails and the boost is
skipped. A Class that was destroyed or phased out is not affected, because its snapshot is used.

The likely fix is to register the level as an event condition, TriggerOptions.DEFAULT.withEventCondition(...), which is
checked only as the ability triggers. Ranger Class, Fighter Class and Monk Class already do this. The same
withInterveningIf pattern with SourceCounterThreshold on level counters is used by Cool but Rude, Stormchaser's Talent,
Sorcerer Class, Barbarian Class, Builder's Talent, Bard Class, Bandit's Talent, Warlock Class, Wizard Class, Alchemist's
Talent and Advanced Reconstruction, and those should be changed too. Party Dude, Leader's Talent and Scavenger's Talent
use withInterveningIf with SourceClassLevelAtLeast. That condition reads the retained level directly, so it does not
fail in this case, but it would be more accurate as an event condition as well.

The failing test is AdvancedFloralInvocationsTest, "Level two boost still resolves if the Class became a copy of another
creature after it triggered".

---

## 96. Suspend's last-counter cast ability doesn't trigger at all while an opponent's Teferi holds the owner to sorcery timing

**Found:** 2026-12-22, card review of PLC 32 (Aeon Chronicler).

Suspend's third ability triggers whenever the last time counter is removed from the exiled card, and its only condition
is that the card is exiled (CR 702.62a). An ability triggers automatically when its trigger event happens (CR 603.2) and
is then put on the stack (CR 603.3). Teferi, Mage of Zhalfir restricts when opponents can cast spells. According to its
rulings, the owner of a suspended card can't cast it as the suspend ability resolves, but nothing stops the ability from
triggering. If Teferi leaves the battlefield while the ability is on the stack, the owner may cast the card as it
resolves.

RemoveTimeCounterFromExiledCardEffectHandler.queueCastTrigger returns early when suspendHaste is true and
GameQueryService.isHeldToSorceryTiming is true for the owner, so the ability is never put on the stack. Nobody can
respond to it, and the card stays exiled for good even if Teferi leaves right afterwards. For Aeon Chronicler only the
draw ability is put on the stack instead of both abilities. Every suspend card goes through the same method.

The likely fix is to remove that early return from queueCastTrigger.
CastExiledCardWithoutPayingManaCostEffectHandler.resolve already makes the same isHeldToSorceryTiming check as the
ability resolves, so the cast stays prohibited while Teferi is still there.
TeferiMageOfZhalfirTest.opponentCannotCastSuspendedSpellWhenLastCounterIsRemoved asserts after one resolution that no
stack entry comes from the suspended card. It will need to resolve the cast ability before making that assertion.

The failing test is in AeonChroniclerTest: "Suspend's cast trigger still goes on the stack under an opponent's Teferi
and works if Teferi leaves first".

---

## 113. "You may pay {E}{E}" is still offered to a player who doesn't have enough energy on cards that build the payment from MayEffect and a negative EnergyCountersEffect

**Found:** 2026-12-22, card review of AER 51 (Aether Poisoner).

Aether Poisoner (AER 51) reads "Whenever this creature attacks, you may pay {E}{E}. If you do, create a 1/1 colorless
Servo artifact creature token." A player can't pay a cost without the resources to pay it fully (CR 118.3), and while an
effect is applied a player can't choose an illegal or impossible option (CR 608.2d). With fewer than two energy counters
the controller can't choose to pay, so no choice should be offered.

The card wraps ConditionalEffect(ControllerEnergyAtLeast(2), SequenceEffect.of(EnergyCountersEffect(-2),
CreateTokenEffect)) in a MayEffect. MayEffectHandler.resolve withholds the choice for many impossible actions, such as
discards, sacrifices, counter removals and library searches, but has no check for energy. It therefore asks the player
whatever their energy total is. The energy condition is only read after the player accepts, and then nothing happens.
The final game state is the same as after declining, but the player is asked to make an impossible payment.

The same MayEffect construction with a ControllerEnergyAtLeast condition should be checked on the other cards that use
that condition with a ConditionalEffect, among them Aether Chaser, Aether Swooper, Aether Herder, Aether Inspector,
Aetherstorm Roc, Aetherstream Leopard, Voltaic Brawler and the Thriving creatures.

The likely fix is to build the payment as UnlessPaysEffect.youMayPay(new PayEnergyCost(2), CreateTokenEffect), the form
the PayEnergyEffect Javadoc prescribes. UnlessPaysEffectHandler already drops a payer who has no way to pay before it
asks. Tests of the other cards that answer the prompt without enough energy will need to expect no prompt.

The failing tests are in AetherPoisonerTest: "A player without energy isn't offered the payment and gets no Servo" and
"A player with a single energy counter isn't offered the payment and keeps the counter".

---

## 178. Al Bhed Salvagers triggers twice for its own death when it is an artifact as it dies

**Found:** 2026-12-22, card review of FIN 88 (Al Bhed Salvagers).

Al Bhed Salvagers says "Whenever this creature or another creature or artifact you control dies, target opponent loses 1
life and you gain 1 life." This is one ability, and CR 603.2c says that an ability triggers only once each time its
trigger event occurs. If Al Bhed Salvagers has become an artifact, for example because Silverskin Armor (MBS 132) is
attached to it, its death must still cause one trigger.

The AlBhedSalvagers constructor writes the ability as two addTrigger calls: Triggers.creatureDies with a nonartifact
filter and ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL, and Triggers.dies(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL).
The nonartifact filter is meant to keep the two from overlapping, but TriggerMatcher.relatesToItself skips the filter
for the source's own death when ObjectRelation.thisAlwaysMatches() is true, which it is for THIS_OR_ANOTHER_YOU_CONTROL.
The first ability therefore always matches the source's own death. The second one includes the source too and matches
because its last-known card is an artifact. Two abilities go on the stack, the opponent loses 2 life and the controller
gains 2 life.

The likely fix is a single addTrigger call with Triggers.dies(Triggers.ARTIFACT_OR_CREATURE,
ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL). It matches each dying permanent once and still matches the source whatever
its card types are.

The failing test is in AlBhedSalvagersTest: "Al Bhed Salvagers dying while it is an artifact triggers only once".

---

## 187. Alandra, Sky Dreamer doesn't get her own boost when an opponent gains control of her before the ability resolves

**Found:** 2026-12-22, card review of MKC 94 (Alandra, Sky Dreamer).

Alandra, Sky Dreamer (MKC 94) says "Whenever you draw your fifth card each turn, Alandra and Drakes you control each get
+X/+X until end of turn, where X is the number of cards in your hand." CR 201.5 says that text referring to the object
it's on by name means just that particular object. "You control" describes the Drakes, so Alandra herself should get the
boost whoever controls her as the ability resolves. CR 603.3a keeps the ability under the control of the player who
controlled Alandra when it triggered, so that player's hand and Drakes are still the ones used. No official ruling
covers this exact case, so this rests on reading "you control" as applying to the Drakes only.

The AlandraSkyDreamer constructor uses BoostEffect.creaturesYouControl with a PermanentAnyOfPredicate of
PermanentIsSourcePermanentPredicate and the Drake subtype. That factory narrows Subjects.creaturesYouControl(), so the
source is only considered while it is on the battlefield of the ability's controller. If an opponent resolves Ray of
Command on Alandra in response, BoostEffectHandler.resolve finds only the original controller's Drakes, and Alandra
stays 2/4.

The likely fix is to give the boost the subject Subjects.allOf(Subjects.source(), ...) with the Drakes you control as
the second part. SubjectResolutionService already resolves that as a union without duplicates, so Alandra is still
boosted only once while she is also a Drake. BoostEffect needs a factory that takes such a combined subject and reads
the amounts once from the source. Other cards that boost themselves by name together with a group they control through
PermanentIsSourcePermanentPredicate should be checked for the same problem.

The failing test is in AlandraSkyDreamerTest: "Alandra still gets the boost if an opponent gains control of her before
the ability resolves".

---

## 190. A mandatory choice of a card exiled with a permanent can be answered with no card, leaving the card in exile

**Found:** 2026-12-22, card review of MB2 289 (Alberix, the Trade Planet).

Alberix, the Trade Planet (MB2 289) says "Discard a card. If you do, put two of Alberix's resources into its owner's
hand." Once a card has been discarded, the return is not optional. The controller follows the instructions as written
(CR 608.2c), and only chooses which resources are returned. With at least two resources in exile, two must go to their
owner's hand.

The engine lets the controller choose nothing. When several cards qualify,
PutCardExiledWithSourceIntoHandEffectHandler.resolve opens a PendingInteraction.LibraryRevealChoice through the
constructor that has no minCount argument, which sets the minimum to zero.
LibraryChoiceHandlerService.handleLibraryRevealChoice checks the answer only against that minimum and the maximum of
one, so it accepts an empty list. handleReturnExiledWithSourceCard then moves no card and resolution continues. Alberix
resolves the effect twice, so its controller can decline both returns. When only one card qualifies it is moved without
a choice, so that case is correct.

Other cards using the same effect, such as Bane Alley Broker and Gustha's Scepter, have the same problem.
ReturnCardExiledWithSourceToBattlefieldEffectHandler.resolve opens its choice with the same constructor, so once
Purgatory's payment is made, its return can also be declined. Where a card says "you may", that decision is made by a
separate wrapper before the choice opens, so the card choice itself should still be mandatory.

The likely fix is to pass a minCount of one when both handlers create the LibraryRevealChoice. handleLibraryRevealChoice
then rejects an empty answer and leaves the prompt open.

The failing test is AlberixTheTradePlanetTest, "After discarding, the controller can't decline to put resources into
their owner's hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 240. Aluren's flash permission lets a creature spell be cast at instant speed while its mana cost or another alternative cost is paid

**Found:** 2026-12-22, card review of TMP 213 (Aluren).

Aluren says "Any player may cast creature spells with mana value 3 or less without paying their mana costs and as though
they had flash." This is one permission. Its ruling says a player can't cast a creature as though it had flash via
Aluren and still pay the mana cost, and another says Aluren can't be used when casting a creature by another alternate
means such as morph. Casting a spell without paying its mana cost is an alternative cost (CR 118.9), and only one
alternative cost can be applied to a spell (CR 118.9a). A player who pays the mana cost or a different alternative cost
is therefore not using Aluren's permission and needs normal timing.

The engine models the permission with two static effects, an AlternativeCostForSpellsEffect and a
GrantFlashToCardTypeEffect whose alternativeCostOnly flag is true. CastingPermissionService.hasFlashGrantForCard honours
that flag only when includeAlternativeCostFlash is false, and only canCastFaceDownWithTiming, the morph route, passes
false. Every other timing check, including CastLegality.check and SpellCastingService.canCastWithTimingFromSource,
passes true and never looks at the cost the cast pays. With Aluren on the battlefield, a player can name the mana cost
of Canyon Wildcat during the declare attackers step, pay {1}{R} and cast it. Krakilin can be cast then with X equal to 1
for {1}{G}{G}: the free cast is taken only when X is 0, so the mana cost is paid but the flash permission still applies.
A creature cast for its own alternative cost, such as evoke, goes through the same timing check. This was found by
reading the code; the tests have not been run.

The likely fix is to have the timing checks of an actual cast count an alternativeCostOnly grant only when the cast
takes that source's free cast: no announced mana cost, no other alternative cost chosen and X equal to 0. The
availability checks, which run before a cost is announced, can stay permissive as they are now, and the cast's cost
question should not offer the mana cost when the free cast is the only source of the timing.

The failing tests are in AlurenTest: "Aluren's flash permission can't be used while paying the creature's mana cost" and
"An X creature can't be cast during combat with a nonzero X paid for with mana".

---

## 243. A permanent returned by craft isn't treated as entering from exile, so Don't Blink and Bad Wolf Bay don't affect it

**Found:** 2026-12-22, card review of LCC 10 (Altar of the Wretched // Wretched Bonemass).

A craft ability returns the exiled card to the battlefield (CR 702.167a), so the crafted permanent enters from exile.
Don't Blink (WHO 40) says "Until end of turn, if one or more creatures would enter from exile or after being cast from
exile, their owners shuffle them into their libraries instead." This is a replacement effect (CR 614.1a), and the
permanent is judged as it would exist on the battlefield (CR 614.12). Wretched Bonemass would enter as a creature, so if
Don't Blink resolves while the craft ability of Altar of the Wretched (LCC 10) is on the stack, the card must be
shuffled into its owner's library.

The engine puts Wretched Bonemass onto the battlefield. ExileAndReturnTransformedService.returnTransformedFromExile
creates the new Permanent without calling setEnteredFromExile(true) and without setting its entered-from zone.
BattlefieldPlacementService.applyShuffleCreatureEnteringFromExile reads exactly those two values, finds neither, and
doesn't apply. BattlefieldPlacementService.keepCardThatCantEnterFromExile reads the same values, so Bad Wolf Bay's
"cards can't enter from exile this turn" doesn't stop crafted permanents either. Every craft card is affected. The
exile-and-return method in the same class does set the flag.

The likely fix is to call newPerm.setEnteredFromExile(true) in returnTransformedFromExile when the permanent is created,
before the optional card type choice, so that both ways of completing the return have it.

The failing test is in AltarOfTheWretchedTest: "Don't Blink shuffles the crafted Bonemass into its owner's library as it
would enter from exile". It was not run during the review; the defect was confirmed by reading the code.

---

## 320. A discarded card with madness granted by Falkenrath Gorger isn't seen as having madness, so Anje Falkenrath doesn't untap

**Found:** 2026-12-22, card review of SLD 1874 (Anje Falkenrath).

Anje Falkenrath (SLD 1874, C19 37) says "Whenever you discard a card, if it has madness, untap Anje Falkenrath."
Falkenrath Gorger says "Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost
is equal to its mana cost." A Vampire creature card its owner discards while controlling Gorger therefore has madness,
both in hand and in the exile zone the discard puts it into, and Anje must untap.

The engine exiles the card for madness, but Anje's ability never triggers. The card's trigger is filtered with
CardKeywordPredicate(Keyword.MADNESS), which LibraryTriggers.discardedCardMatches evaluates through
PredicateEvaluationService.matchesCardPredicate. The CardKeywordPredicate branch there checks the card's own keywords,
the perpetual keyword maps, and special cases for granted convoke and flash. It has no case for madness. Gorger's grant
is a GrantMadnessEqualToManaCostEffect that only GameQueryService.findGrantedMadnessCost reads, and the only caller of
that method is GraveyardService.discardCardFor.

The likely fix is to have the CardKeywordPredicate branch treat Keyword.MADNESS as granted when
GameQueryService.findGrantedMadnessCost finds a grant for the card and its owner, as it already does for convoke. Anje's
"if it has madness" is also an intervening "if" clause (CR 603.4), checked again as the ability resolves, while the
trigger filter is judged only when the card is discarded. With printed madness this makes no difference, but once
granted madness is recognized, the ability should do nothing if Gorger has left the battlefield before it resolves,
because Gorger's rulings say the card then no longer has madness. The fix should therefore also add that second check.

The failing test is AnjeFalkenrathTest, "Discarding a Vampire card given madness by Falkenrath Gorger untaps Anje
Falkenrath". It was not run during the review; the defect was confirmed by reading the code.

---

## 322. Annie Joins Up doesn't double the dies ability of a legendary creature that leaves the battlefield at the same time as it

**Found:** 2026-12-22, card review of OTJ 191 (Annie Joins Up).

Annie Joins Up says "If a triggered ability of a legendary creature you control triggers, that ability triggers an
additional time." Leaves-the-battlefield abilities look back in time, using the existence of abilities and the
appearance of objects immediately prior to the event (CR 603.10, 603.10a), and the number of times an ability triggers
is determined as it triggers (CR 603.2d). When Planar Cleansing destroys Annie Joins Up and Kokusho, the Evening Star
together, Kokusho's dies ability must therefore trigger twice. Teysa Karlov's official rulings state the same for a
creature dying at the same time as Teysa.

The engine makes it trigger only once. GameQueryService.countAdditionalTriggeredAbilityTriggers collects its static
sources from the battlefields and, when a creature is dying, adds only the permanents in
GameData.simultaneousDyingCreatures. PermanentRemovalService.performSimultaneousRemovals and DepartureService.publish
put a permanent in that map only if it was a creature, and the zone changes are matched against triggers after the whole
batch has left. Annie Joins Up is an enchantment, so it is in neither place and its AdditionalTriggeredAbilityEffect
isn't counted. Any other noncreature permanent with this effect goes through the same code.

The likely fix is to read GameData.simultaneousDyingPermanents and simultaneousDyingPermanentControllers there instead
of the creature-only maps, keeping the check that skips permanents still on the battlefield. The sibling methods
countAdditionalCreatureDeathTriggeredAbilityTriggers and countAdditionalCreatureDeathTriggeredAbilityTriggersForEmblem
also read the creature-only map and should be checked for noncreature sources at the same time.

The failing test is in AnnieJoinsUpTest: "Annie Joins Up doubles the dies trigger of a legendary creature destroyed at
the same time as it". It was not run during the review; the defect was confirmed by reading the code.

---

## 350. A creature with several instances of training triggers only once when it attacks

**Found:** 2026-12-22, card review of VOW 185 (Apprentice Sharpshooter).

Training means "Whenever this creature and at least one other creature with power greater than this creature's power
attack, put a +1/+1 counter on this creature" (CR 702.149a), and if a creature has multiple instances of training, each
triggers separately (CR 702.149b). Apprentice Sharpshooter (VOW 185) has training printed on it, and Warrior's Resolve
(FIC 465) says "Creatures you control have training." With both on the battlefield, Apprentice Sharpshooter attacking
alongside a creature with greater power must trigger twice and get two +1/+1 counters.

Instead only one ability goes on the stack and the creature gets one counter. The training loop in
CombatAttackService.finishAttackerDeclaration only asks GameQueryService.hasKeyword whether the attacker has
Keyword.TRAINING and then calls putKeywordAttackAbility once. The battle cry, dethrone and double team loops in the same
method repeat that call for each instance reported by GameQueryService.triggerKeywordInstances. Training instances
aren't counted either: Keyword.TRAINING is missing from TRIGGER_INSTANCE_KEYWORDS in CharacteristicState, so
triggerKeywordInstances would report one for it. Every creature with more than one instance of training is affected,
including a token made by Torens, Fist of the Angels while its controller has Elder Arthur Maxson, and any creature
under two copies of Warrior's Resolve.

The likely fix is to add Keyword.TRAINING to CharacteristicState.TRIGGER_INSTANCE_KEYWORDS and to have the training loop
put the ability on the stack once for each instance returned by GameQueryService.triggerKeywordInstances, as the
dethrone loop does.

The failing test is ApprenticeSharpshooterTest, "Printed training and training granted by Warrior's Resolve trigger
separately". It was not run during the review; the defect was confirmed by reading the code.

---

## 373. A creature whose own ability says it doesn't untap during your next untap step is treated as exerted, so "whenever you exert a creature" abilities trigger

**Found:** 2026-12-22, card review of M12 5 (Arbalest Elite).

Arbalest Elite (M12 5) says "{2}{W}, {T}: This creature deals 3 damage to target attacking or blocking creature. This
creature doesn't untap during your next untap step." It never tells its controller to exert it. Exerting is a keyword
action in which a player chooses to have a permanent not untap during their next untap step (CR 701.43a); an effect that
simply keeps the creature tapped is not that action. With Trueheart Twins ("Whenever you exert a creature, creatures you
control get +1/+0 until end of turn") on the battlefield, resolving the Elite's ability must not trigger the Twins.

The engine can't tell the two apart. Arbalest Elite uses new SkipNextUntapEffect(Subjects.source(), 1, false, false,
true), where controllerStepOnly correctly ties the restriction to the ability controller's next untap step.
SkipNextUntapEffect.exert() builds exactly the same record. SkipNextUntapEffectHandler.resolve treats every source
subject with controllerStepOnly as an exertion and calls ActionEvents.exerted, and because
SkipNextUntapEffect.exertsAsItAttacks() tests the same two fields it also calls ActionEvents.exertedAsItAttacks. The
Twins therefore trigger and the creature is recorded in the turn history as exerted. Homarid Warrior, Deep Spawn,
Spectral Bears, Spectral Force and Reveka, Wizard Savant build the same effect and share the cause.

The likely fix is to make exertion explicit on SkipNextUntapEffect, for example with a separate flag set only by
exert(), and have exertsAsItAttacks() and the handler's exert events read that flag instead of controllerStepOnly. The
untap restriction itself should stay as it is.

The failing test is ArbalestEliteTest, "The ability doesn't exert the Elite, so it doesn't trigger "whenever you exert a
creature"".

---

## 437. A daybound or nightbound permanent that phases in on the wrong face for the current day or night doesn't transform

**Found:** 2026-12-22, card review of MID 211 (Arlinn, the Pack's Hope // Arlinn, the Moon's Fury).

Any time a player controls a permanent that is front face up with daybound and it's night, that player transforms it,
and any time a player controls a permanent that is back face up with nightbound and it's day, that player transforms it.
This happens immediately (CR 702.145c, 702.145f). A phased-out permanent is treated as though it does not exist (CR
702.26b), so it doesn't transform while it is phased out, but it must do so as soon as it phases in. For example,
Arlinn, the Moon's Fury (MID 211) becomes a creature at night and is phased out with Slip Out the Back. It becomes day
during the opponent's untap step and is still day when Arlinn phases in. Arlinn must transform into Arlinn, the Pack's
Hope.

The engine leaves it on its nightbound face. DayNightService.transformDayNightPermanents runs only when the designation
changes and visits only playerBattlefields, while phased-out permanents are kept in phasedOutPermanents.
PhasingService.phaseIn puts the permanent back on the battlefield without checking its face against the current
designation, and UntapStepService then calls DayNightService.checkAtUntap, which does nothing when the designation stays
the same. The permanent stays on the wrong face until the designation changes again. Every daybound and nightbound card
is affected.

The likely fix is a DayNightService method that transforms every permanent on the wrong face for the current
designation, called by PhasingService after all simultaneous phasing in and out is done and before the day or night
check of the untap step.

The failing test is in ArlinnThePacksHopeTest: "Arlinn transforms on phasing in if it became day while phased out". It
was not run during the review; the defect was confirmed by reading the code.

---

## 523. A Commander deck can't designate two commanders, so partner abilities such as Atreus, Impulsive Son's "Partner—Father & son" do nothing

**Found:** 2026-12-22, card review of SLD 2212 (Atreus, Impulsive Son).

Atreus, Impulsive Son (SLD 2212) and Kratos, Stoic Father (SLD 2213) both have "Partner—Father & son (You can have two
commanders if both have this ability.)". CR 702.124i says partner—[text] lets a player designate two legendary cards as
their commander if each has the same partner—[text] ability. CR 702.124b says the deck then has exactly 100 cards
including both commanders, and both begin the game in the command zone. CR 702.124a lists the other partner abilities,
which allow two commanders in the same way under their own requirements.

The engine has room for only one commander when a deck is built and a game is set up. DeckDefinition has a single
commander component, and SaveDeckRequest carries a single commander entry. DeckValidationService.validate requires
exactly 99 main-deck cards plus that one commander and checks color identity against it alone. GameSetupService puts
only that card into the command zone and designates only it. Keyword.PARTNER is mapped from the card data, but neither
deck validation nor game setup reads it. A player therefore can't pair Atreus with Kratos, and a deck led by Atreus
rejects Kratos as outside its color identity because Kratos is also white. Once a game is running, GameData can already
hold several commanders for a player.

The likely fix is to let DeckDefinition, the save request and the stored deck hold up to two commanders.
DeckValidationService.validate should then require 98 other cards when there are two, check that the pair satisfies a
shared partner ability (for partner—[text], the same text on both cards) and use their combined color identity.
GameSetupService should put both into the command zone and designate both. The Partner keyword alone doesn't tell the
variants apart, so the check needs the variant's text from the card.

No failing test was added, because the current deck model has no way to express a second commander and such a test could
not compile. AtreusImpulsiveSonTest should get one together with the fix.

---

## 527. A creature tapped by Aurelia's Fury or Dread Wight doesn't trigger "becomes tapped" abilities.

**Found:** 2026-12-22, card review of LCI 4 (Attentive Sunscribe).

Attentive Sunscribe (LCI 4) says "Whenever this creature becomes tapped, scry 1." CR 603.2e says that such an ability
triggers when the status of a permanent already on the battlefield changes from untapped to tapped. Aurelia's Fury (GTC
144) says "Tap each creature dealt damage this way", so an untapped Sunscribe that it deals 1 damage to becomes tapped
and its controller must scry 1.

The engine taps the creature but nothing triggers. DealDividedDamageEffectHandler, in its loop over the damage
assignments, calls targetPermanent.tap() directly when tapDamagedCreatures is set and only writes a log line. It never
emits TapEvent.BecameTapped, which is the event TapTriggers reads for becomes-tapped abilities.
PutCounterOnCombatOpponentAtEndOfCombatEffectHandler.resolve has the same defect: with alsoTap set, as Dread Wight (ICE
122) uses it, it calls combatOpponent.tap() without the event. Every becomes-tapped ability is missed in both cases,
whether it is the creature's own, an Aura's or another permanent's.

The likely fix is to tap through TapUntapSupport in both handlers, naming the effect's controller as the tapping player.
TapUntapSupport emits TapEvent.BecameTapped only when the permanent was untapped before, so an already tapped creature
still triggers nothing.

The failing test is AttentiveSunscribeTest, "Sunscribe scries when Aurelia's Fury damages and taps it". The Dread Wight
case was found by reading the code and has no test yet.

---

## 535. A player choosing a source of damage can't choose an emblem or another face-up object in the command zone

**Found:** 2026-12-22, card review of SOM 138 (Auriok Replica).

Auriok Replica says "Prevent all damage a source of your choice would deal to you this turn." CR 609.7a lists what may
be chosen when an effect requires a player to choose a source of damage, and the list includes a face-up object in the
command zone. An emblem is such an object (CR 114.1), and its abilities function there (CR 114.4). With an opponent's
Chandra, Torch of Defiance emblem in the command zone ("Whenever you cast a spell, this emblem deals 5 damage to any
target"), Auriok Replica's controller must be able to choose the emblem before it triggers and have all its damage to
them prevented for the turn.

The engine never offers the emblem. DamageSourceChoiceSupport.candidates collects permanents, the resolving ability's
own source, spells and ability sources on the stack, objects the stack refers to, and the sources that waiting shields
name. It never looks at GameData.emblems or at any other face-up object in the command zone. An emblem only becomes
choosable while one of its own triggered abilities is on the stack, through the isCardSourcedAbility branch.
DamageSourceChoiceSupport.sourceCard has the same gap, so DamageSourceShieldContinuation would reject the emblem as a
source that no longer exists even if it were offered. Every chosen-source prevention or redirection effect that uses
this class is affected, not only Auriok Replica.

The likely fix is to add the source card id of each emblem in GameData.emblems to the candidates when it matches the
source filter, along with the other face-up command zone objects (face-up planar objects and commanders), and to make
sourceCard and controllerOf find them. An emblem's triggered ability is already identified by its source card's id in
the stack branch, so a shield that holds that id should match the damage. The choice sent to the client must also be
able to show an object that isn't a permanent.

The failing test is AuriokReplicaTest, "An emblem in the command zone can be chosen and its damage is prevented". It was
not run during the review; the defect was confirmed by reading the code.

---

## 548. A nightbound permanent that can't transform still transforms to its front face as it becomes day

**Found:** 2026-12-22, card review of MB2 273 (Avacyn's Collar, the Symbol of Her Church).

Avacyn's Collar, the Symbol of Her Church (MB2 273) says "Equipped creature can't attack, block, or transform, and its
activated abilities can't be activated." Nightbound instructs a player to transform the permanent as it becomes day (CR
702.145e, 702.145f), but an effect that says something can't happen takes precedence over one that directs it to happen
(CR 101.2). A Tavern Smasher, the nightbound back face of Tavern Ruffian (MID 163), equipped with the Collar must
therefore stay on its back face as it becomes day.

The engine transforms it anyway. DayNightService.transformDayNightPermanents calls
AnimationSupport.transformToFrontFaceForDayNight for each nightbound permanent, and neither that method nor the private
AnimationSupport.transformToFrontFace it delegates to asks GameQueryService.isTransformPrevented. The opposite direction
is correct, because the private AnimationSupport.transformToBackFace makes that check itself. The other callers of
transformToFrontFace, which are TransformSelfEffectHandler, TransformToFrontFaceEffectHandler and
TransformAllEffectHandler, check it before calling, so only the change from night to day is affected. Every effect built
on PreventTransformEffect has the same defect, including Bound by Moonsilver and Immerwolf.

The likely fix is to make the private AnimationSupport.transformToFrontFace return false when
GameQueryService.isTransformPrevented is true, as transformToBackFace does.

Failing test: AvacynsCollarTheSymbolOfHerChurchTest, "An equipped nightbound creature doesn't transform as it becomes
day". It was not run during the review; the defect was confirmed by reading the code.

---

## 604. Backdraft adds up the damage of both spells when the same sorcery card was cast twice in one turn

**Found:** 2026-12-23, card review of LEG 132 (Backdraft).

Backdraft (LEG 132) deals damage equal to half the damage dealt by one of the sorcery spells the chosen player cast this
turn. A card that is cast, goes to the graveyard and is cast again with flashback is a new object each time it changes
zones (CR 400.7), so the two casts are two different sorcery spells. If a player casts Firebolt for 2 damage and then
flashes it back for 2 more, Backdraft must use one of those spells and deal 1 damage.

The engine deals 2. ResolvingEntryChoiceContinuation.apply collects the chosen player's sorceries as card ids and calls
distinct(), so the two casts become a single option and the controller isn't asked to choose.
AmountEvaluationService.damageDealtByTargetPlayerSorceryThisTurn then sums every damage record whose source id is that
card id. DamageRecord.Source stores only the card id for a spell, so the damage of both casts is added together before
it is halved. The same happens when a sorcery card is returned to hand and cast again in the same turn.

The likely fix is to give each cast its own identity, record it on the stack entry, the cast event and the damage
record's source, and have Backdraft's choice and amount use that identity instead of the card id.

The failing test is BackdraftTest, "Counts only one of the two spells when the same sorcery card was cast again with
flashback". It has not been run yet; the defect was confirmed by reading the code.

---

## 605. Backdraft counts no damage from a sorcery that was cast as a copy of a card

**Found:** 2026-12-23, card review of LEG 132 (Backdraft).

Backdraft (LEG 132) uses the damage dealt by a sorcery spell the chosen player cast this turn. When an effect tells a
player to cast a copy of a card, as Mizzix's Mastery does, that copy is really cast and is a spell like any other (CR
707.12). This differs from a copy of a spell put onto the stack, which isn't cast (CR 707.10). If a player casts a copy
of Flame Rift through Mizzix's Mastery and it deals 4 damage to each of two players, Backdraft can use that spell and
must deal 4 damage.

The engine deals 0. The cast copy is recorded in the turn's cast history, so ResolvingEntryChoiceContinuation offers it
as one of the player's sorceries. SpellCastingService.stampExileCast marks its stack entry as both a copy and a cast
copy, but the method in DamageRecords that builds a damage record's source fills spellCopy from StackEntry.isCopy()
alone. AmountEvaluationService.damageDealtByTargetPlayerSorceryThisTurn excludes every record with spellCopy set, so the
cast copy's damage is left out. Entry 338 describes the same missing distinction in ConditionContext, but this is
separate code and fixing that entry doesn't correct it.

The likely fix is to exclude only copies that weren't cast, by passing entry.isCopy() && !entry.isCastCopy() as
spellCopy in DamageRecords after checking the other readers of that field, or by recording the cast copy flag on the
source and reading it in the amount.

The failing test is BackdraftTest, "Counts the damage dealt by a copy of a sorcery card that the chosen player cast". It
has not been run yet; the defect was confirmed by reading the code.

---

## 654. A creature affected by both an attached toughness assignment effect, such as Bark of Doran's, and Narod, the Beige Flower always assigns combat damage equal to its mana value

**Found:** 2026-12-23, card review of ECL 6 (Bark of Doran).

Bark of Doran (ECL 6) says "As long as equipped creature's toughness is greater than its power, it assigns combat damage
equal to its toughness rather than its power." Narod, the Beige Flower (MB2 360) says "Each creature assigns combat
damage equal to its mana value rather than its power." The official ruling on Narod (2024-11-08) says that if multiple
effects attempt to modify how a creature assigns combat damage, that creature's controller chooses which effect applies.
A Grizzly Bears equipped with Bark of Doran is 2/3 with mana value 2, so while Narod is on the battlefield its
controller may have it assign 3 damage.

The engine assigns 2 damage without asking. GameQueryService.hasCompetingCombatDamageAssignmentEffects compares the mana
value effect only with toughness effects whose subject is the creature itself, every creature or the creatures its
controller controls. It doesn't look for an AssignCombatDamageWithToughnessEffect on an attached Equipment or Aura, so
CombatDamageService.askCombatDamageAssignmentModes never opens the choice. GameQueryService.getEffectiveCombatDamage
then returns the mana value before it reaches the checks for attached effects. Other cards with an attached toughness
effect that go through the same checks, such as Solid Footing, are affected in the same way.

The likely fix is to include attached effects in hasCompetingCombatDamageAssignmentEffects, using the same conditions as
getEffectiveCombatDamage: an effect with alwaysUseToughness always counts, and any other attached effect counts only
while the creature's toughness is greater than its power. The existing choice and the stored TOUGHNESS mode then handle
the rest.

The failing test is BarkOfDoranTest, "Controller may choose toughness when a mana value assignment effect also applies".
It has not been run yet; the failure is expected from reading the code.

---

## 662. Barrensteppe Siege's Mardu trigger does nothing if the Siege becomes a copy of another permanent before the ability resolves

**Found:** 2026-12-23, card review of TDM 171 (Barrensteppe Siege).

Barrensteppe Siege (TDM 171) says "Mardu — At the beginning of your end step, if a creature died under your control this
turn, each opponent sacrifices a creature of their choice." Under CR 614.12c an anchor word means that the permanent has
the ability as long as that word was chosen as it entered. The choice therefore decides only whether the Siege has the
ability when the end step begins. The intervening "if" that CR 603.4 checks again on resolution is only "if a creature
died under your control this turn". Once the ability has triggered, it exists on the stack independently of its source
(CR 113.7a), so it must resolve whatever the Siege has become since.

The BarrensteppeSiege constructor registers the ability with TriggerOptions.DEFAULT.withInterveningIf(new
AllOf(List.of(new SourceHasChosenMode("Mardu"), new CreatureDiedUnderYourControlThisTurn()))). The chosen mode is
therefore checked again as the ability resolves. ConditionEvaluationService.sourcePermanent prefers the live permanent
to its last known information, and the SourceHasChosenMode case reads the modes through Permanent.choicesFor, which
looks them up under the copy scope of the permanent's current card. PermanentCopierService.applyCloneCopy gives the copy
a new copy scope, so after Mirrorform turns the Siege into a copy of a creature the lookup finds no mode. The condition
fails and no opponent sacrifices anything. A Siege that has left the battlefield is not affected, because its last known
information is used.

The likely fix is to register the mode as an event condition and keep only the death check as the intervening "if":
TriggerOptions.DEFAULT.withEventCondition(new SourceHasChosenMode("Mardu")).withInterveningIf(new
CreatureDiedUnderYourControlThisTurn()). The Siege's own Abzan ability and the triggered abilities of the other cards
that use SourceHasChosenMode already use an event condition for the mode, apart from Ainok Guide, which has its own
entry. This is similar to the entry about the level 2 and level 3 abilities of Classes, but it concerns a different
condition and card.

The failing test is BarrensteppeSiegeTest, "Mardu trigger still resolves if the Siege became a copy of another permanent
after it triggered".

---
