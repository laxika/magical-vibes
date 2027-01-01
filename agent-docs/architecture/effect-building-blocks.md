# Effect building blocks

What the effect cleanup (2026-11-20 to 2026-11-26) established for anyone writing a card's effects or an effect's
handler: the rules every handler keeps, how subjects resolve, durations, and the shared pieces to reuse before adding a
record. Each record's factories and Oracle wording are also in `EFFECTS_INDEX.md` and `ORACLE_TEXT_EFFECT_MAP.md`; the
subject variants are in `SUBJECTS_REFERENCE.md`; how fused Oracle text becomes steps is in
`CARD_IMPLEMENTATION_PLAYBOOK.md` ("Composing fused text from steps").

A run tag ("run U1", "D25", "fold run 12b", "U3b'") names the section of the cleanup plan that built the piece, with its
premises, tests and rulings. The plan is in git: `git show 3b0d60d42d4:effect-cleanup-refactor.md` (step 10 and defect
runs D24 to D26), `git show ef0278a44e:effect-cleanup-refactor.md` (step 9 run 41 to step 10 run U3b') and
`git show 6728593a9a:effect-cleanup-refactor.md` (before 2026-11-23); grep it for the tag's heading.

## The form of a record

A record with many components has one constructor, the canonical one, which cards don't call: a factory names each common form
(`DealDamageEffect.toAnyTarget(2)`, `CreateTokenEffect.creature(...)`) and a method adds each further part of the wording
(`.tappedAndAttacking()`). Components that belong together are a record of their own, which every effect with that wording shares:
`TokenProfile` (what a token is), `TokenInstructions` (how tokens enter and what happens to them later), `CopyExceptions` ("except
..." of a copy). A new wording is a new method, never a further constructor. Short constructors are for records of a few components.

## Subjects and the one resolver

Three sealed interfaces of small records in `model/effect`, built through one factory class, `Subjects`; they compose
(`controllerOf(triggering())`). `agent-docs/SUBJECTS_REFERENCE.md` has one line per variant: the wording it stands for, whether it
targets, whether a static ability may use it.

- `PermanentSubject`: `source()`, `target([group])`, `attached()`, `triggering()`, `controlledBy(players, filter)` and its named
  sets, `allOf(...)`, `except(...)`, `otherPermanentsSharing(...)`, `targetSpell()`, and the step-result variants
  (`thisWay(kind)`, `createdThisResolution()`, `createdByEffectThisResolution()`, `returnedThisResolution()`,
  `returnedThisResolutionOrSource()`, `exiledThisResolution()`).
- `PlayerSubject`: `you()`, `targetPlayer([group])`, `targetPlayerDeclaredElsewhere([group])`, `eachPlayer()`, `eachOpponent()`,
  `opponentsOf(...)`, `controllerOf(p)`, `ownerOf(p)`, the event players (`triggeringPlayer()`, `activePlayer()`, `defendingPlayer()`,
  `enchantedPlayer()`, `chosenPlayer()`), `playersThisWay(kind)`, `playersDealtDamageThisResolution()`, and gift's
  `giftOpponent()` (the opponent a gift goes to: "gift a card" is `DrawCardEffect(1, giftOpponent())`, a token gift
  `token.forController(giftOpponent())`, a permanent's gift trigger `TriggerOptions.GIFT`). An instant or sorcery whose target
  only its `target(filter)` group declares, read by its steps through `targetPlayerDeclaredElsewhere()` /
  `targetDeclaredElsewhere()` (Intuition, Early Harvest), still requires that target to be cast
  (`EffectResolution.requiresTargetOnlyThroughTargetGroup`, CR 601.2c): no `DeclareTargetEffect` is needed for it.
- `CardSubject`: cards outside the battlefield. `cardsThisWay(kind[, filter])`, `targetCard(filter, scope)` and
  `upToOneTargetCard(filter, scope)` (a target group of one graveyard card, which the effect naming it declares, also in a multi-target
  or fused spell: Flesh // Blood's Flesh is `ExileCardsEffect.cards(targetCard(...))` +
  `PutCountersEffect(target(creatureGroup), +1/+1, AmountThisWay.exiledPower())`; a `PutCountersEffect` over `target(group)`
  reads only that group), `triggeringCards(filter)`, `sourceCard()`, `exiledWithSource()`, `exiledCards(...)`, `cardsInYourHand(filter)` and the other zone
  sets, `revealedThisWay()`, `cardsThisWay(LOOK)` / `cardsThisWay(PUT_INTO_LIBRARY)` (a card still in the library a step looked at it
  in or put it into). It names a card only in the zone stay it is expected in: a card that moved is a new object (CR 400.7);
  the rest of the effect can find a card it moved to a public zone (CR 400.7j). A static characteristic grant reaches past the
  battlefield with `cardsOutsideTheBattlefield(owners, spellControllers, filter)` or `cardsInYourLibrary(filter)` as its `cards`
  (`GrantColorEffect`, `GrantCardTypeEffect`, `GrantSubtypeEffect`, `GrantSupertypeEffect`), read by `GameQueryService`'s card readers
  through the source's text changes.

`SubjectResolutionService` (engine, `service/effect/`) is the only code that turns a subject into permanents, players or cards. Its
entry points: a resolving effect `(GameData, StackEntry, CardEffect, subject)`; a static ability `(GameData, source Permanent,
subject)`, which rejects a subject with `needsStackEntry()`. Its rules:

1. **Only a target variant declares a target.** An effect derives `targetSpec()` from its subject, so declaration and resolution
   cannot disagree. Targets are chosen as the object goes on the stack (CR 115.1). As it resolves, an illegal target is not affected
   and a part that needs information about it does nothing (CR 608.2b). A subject that is not a target never makes anything fizzle.
   A subject relative to a target (`blockersOf` / `blockedBy` / `attachmentsOf` / `attachedTo` / `controllerOf` over `target()`)
   only reads it; when no step of the ability acts on the target itself, a `DeclareTargetEffect` step declares it (entry 16 C19).
   A target no step reads at all, kept only for its restriction ("chooses target player who controls more creatures than they do"
   of an Oath whose steps act on `activePlayer()`), is declared the same way (entry 16 C22).
2. **A reference reads current information, else last-known information** (CR 608.2h). "Its controller" of a creature that died is
   the controller it last had.
3. **Nothing is done to an object that left** (CR 608.2h, CR 609.3); a permanent that left and came back is a new object (CR 400.7).
4. **A set is determined once.** A one-shot effect finds its set when applied (CR 608.2h) and a continuous effect made by a
   resolution keeps it (CR 611.2c); a static ability's set is re-evaluated by the layered pass (`agent-docs/LAYER_SYSTEM.md`).
5. **Several players act in APNAP order**: choices in APNAP order, then the action at once (CR 101.4, CR 608.2e). A verb whose handler
   can't choose-then-act for several players does not accept `eachPlayer()` / `eachOpponent()`. Several choices one player makes
   before the next player makes theirs ("each player chooses a creature type and returns cards of that type") are
   `RepeatEffect.forEachPlayer` over the choice steps, the action after the loop.

`source()` is strict: it never falls back to the entry's target.

A condition names a subject the same way (entry 16 C96): `PermanentMatches(PermanentSubject, PermanentPredicate)` ("then if it
has no task counters on it" over `granter()`, Heliod's Punishment) and `PlayerMatches(PlayerSubject, PlayerPredicate)` ("if that
player has more cards in hand than each other player" over `triggeringPlayer()` with `PlayerHasMostCardsInHandPredicate.strictly()`,
Battle Angels of Tyr); the top-card conditions `TopCardOfLibraryType` / `TopCardOfLibraryMatchesPredicate` take the library's owner
as a `PlayerSubject`. `ConditionEvaluationService` resolves the subject through `ConditionContext.resolvingEntry()` (set by
`forStackEntry`) as that entry's effects would, a departed permanent as it last existed (CR 608.2h); with no entry only a subject
that reads none, for the condition's source; `you()` is always the condition's controller. A granted activated ability's entry
records its granting permanent, so an unbound `granter()` names it in an effect's "if" too.

"If [an amount] is at least / at most / exactly / more than / less than [N or another amount]" is `AmountComparison` over any
`DynamicAmount`, with `atLeast` / `atMost` / `exactly` / `greaterThan` factories: "if that library contains exactly the chosen number
of cards with the chosen name" is `AmountComparison.exactly(AmountThisWay.revealedCards(...), new XValue())`, the X being the number a
`ChooseNumberAtResolutionEffect` stored (Mindblaze). It is judged wherever a condition is (static "as long as", intervening "if",
activation, casting, resolution): `AmountContext.forCondition` reads the amounts with the condition's controller, source, target, X
and event value, plus the resolving entry's own facts when there is one. An amount that reads only such facts (mana spent, what a step
did) is 0 without an entry.

An amount about another instance of "target" than the effect's own wraps in `OfTargetGroup(group, amount)`: "-1/-1 for each Zombie
that player controls" over group 0's player (Dark Salvation), "that permanent's mana value" of a target an earlier step destroyed
(Orim's Thunder, `TargetManaValue` as it last existed, CR 608.2h); an illegal target there gives no information (CR 608.2b). A
trigger's "up to that many target …" is a declared `targetUpTo(new EventValue(), filter, cap)` group, its count read from the
ability's record as it goes on the stack (CR 603.3d), a graveyard group too (Cephalid Constable, Froghemoth; entry 16 C52).

## Durations

A lasting change made by a resolution is a floating effect with a `Duration` (`model/effect/Duration`: a start, an end event or an
"as long as" condition; its named constants are the durations cards write), ended by `DurationClock`; a delayed
triggered ability is a `TemporaryGlobalTriggeredAbility`. Never a `Permanent` or `GameData` field with a cleanup reset
(`ARCHITECTURE.md`). Records that differed only in duration fold onto one record with a `Duration` component
(`RegisterGlobalTriggeredAbilityEffect`, `GrantStaticEffectToPlayerEffect`, `PlayerRestrictionEffect`,
`ExileTopCardMayPlayThisTurnEffect.until(...)`).

A duration measured from another object or player than its effect's source and controller carries an anchor
(`Duration.Anchor`, entry 16 C92): `.tracking(permanentSubject)` follows that permanent in place of the source ("for as
long as that creature remains tapped" = `WHILE_SOURCE_REMAINS_TAPPED.tracking(target())`, Zygon Infiltrator; "for as long
as that Aura is attached to it" = `WHILE_REMAINS_ATTACHED.tracking(triggering())`, Eriette), `.measuredFrom(playerSubject)`
reads that player's control, turns and casts in place of the controller's ("it's goaded for as long as they control it" =
`WHILE_SOURCE_CONTROLLED.measuredFrom(controllerOf(source()))`, Vislor Turlough, the goader staying you). The verb locks
the subjects as it resolves (`SubjectResolutionService.lockDuration`; `null` when they name nothing: the duration never
starts) and begins only if the duration holds then (`DurationClock.beginsAnchored`, CR 611.2b); the clock reads the locked
ids. Verbs that take one: `BecomeCopyOfSubjectEffect`, `GainControlOfTargetEffect`, `GoadTargetCreatureUntilNextTurnEffect`;
another verb needs the same lock-and-begin step before it accepts an anchored duration.

## Conventions

**Face-down and hidden information** (CR 406.3, 400.2, 708.2, 708.4, 708.5):

- `FaceDownVisibility` is the one rule for whether a spell, ability or permanent gives away a face-down card. Name an object
  in text with its references: `ref(gameData, permanent | entry | card)`, `exiledRef` (a card exiled face down, CR 406.3),
  `descriptionRef(entry)`; `maySee` / `maySeeOnStack` / `mayLookAtExiledCard` answer the yes/no questions. Every prompt, log
  line, option label and text that names a source or permanent uses one, never `getCard().getName()`: a log line puts it in
  with `GameLog.Builder.ref` / `.text(GameText)` (or a `GameText` source, as `LifeSupport`'s life and player-counter methods
  take), so the controller's log names their face-down permanent; text every player reads that is stored as a `String`
  (stack descriptions, a floating effect's label, server `log.info`) is `ref(...).renderPublic()`. The board names a
  floating effect's face-down source to the players who may look at it by the effect's `sourcePermanentId`
  (`FaceDownVisibility.effectSource`); an effect with none reads as its label to everybody. There is no `String` name
  API for a hidden object.
- Name an object in text with `FaceDownVisibility.ref`; only `FaceDownVisibility` and the renderers (`GameText`,
  `GameLog.Builder`) call `Permanent.displayName(card)` (a nameless card's description; the card keeps no name for rules
  that compare names, CR 201.2a), and only `FaceDownVisibility` constructs a `GameText.ObjectRef`
  (`ObjectRef.visible` names an object everybody may look at). `PlayerTextArchTest` enforces both.
- A copy of a permanent reads `PermanentCopierService.cardToCopy` (face-down copiable values while face down: a nameless 2/2,
  CR 707.2, 708.2a); a copy of a spell `CopySupport.createCopyCard(StackEntry)` (a face-down spell's copy is a nameless 2/2); token
  copies read copiable values.
- An effect that cares about a spell's characteristics judges `CastingPermissionService.spellAsEffectsSeeIt(entry)` (a spell cast
  face down has only its face-down characteristics).
- A card's or spell's colours, in any zone, are `GameQueryService.getEffectiveCardColors(gameData, card)`, never
  `card.getColors()`: Painter's Servant, Celestial Dawn and spell colour changes apply off the battlefield (CR 613.1e);
  only copiable values (a copy, a token copy, CR 707.2) read the printed colours. A spell on the stack is
  `GameQueryService.getEffectiveSpellColors(gameData, entry)`, which adds the colours it gained on the stack (Wickerwing Effigy).
- A face-down permanent's mana value is 0 and it has none of its card's abilities or perpetual changes (CR 708.2a): read the
  permanent, not its card. The reads: `GameQueryService.getPermanentManaValue` (a sacrificed permanent's snapshot too),
  `getEffectiveName` (null while face down unless an effect sets a name, CR 612.8) to show; to compare names, `namesOf` /
  `permanentHasName` with `CardNames.share` / `allDifferent` (never `getName()` equality: split halves, no name, all card names); `hasEffectiveCardType`, `StaticAbilitiesInForce` for a static ability;
  a spell being cast face down has no subtypes or abilities (`CostModificationContext.castFaceDown`).
- Turning a permanent on the battlefield face down goes through `TurnFaceDownEffectHandler.turnFaceDown` (the
  `TurnFaceDownEffect` verb over a `PermanentSubject`, and Ixidron's as-enters turn): a face-down, double-faced or meld
  permanent is left alone (CR 708.2b, 712.13, 713.7), and a copy effect keeps applying under the face-down status
  (CR 708.10) save Vesuvan Shapeshifter's, whose copy lasts until it is turned face down (entry 16 C61).
- An ability borrower reads a permanent's activated abilities through one method,
  `GainActivatedAbilitiesOfOwnCreaturesSelfEffectHandler.effectiveActivatedAbilities` (none of the card's while face down or after
  losing them; only its mana abilities under Blood Sun); a graveyard borrower asks `graveyardCardsHaveLostAllAbilities` first; a static
  replacement source asks `hasLostPrintedAbilities`, not only the floating `losesAllAbilitiesByEffect` (CR 613.1f).
- A hand choice is shown to its chooser alone and its log names no card; a prompt over exiled cards masks a face-down card from a
  player who may not look at it, under its hidden id (`FaceDownVisibility.exiledCardIdShownTo`); a name prompt offers only the catalog's names and names of cards the chooser can know, a
  permanent judged by its own cards' types, not a copy's (CR 201.4a; `PlayerInputService.cardNamesOfferedTo`, checked by
  `CardNameContinuation.isCardNameAllowed`); the AI answers from what it can know.
- **The public log says only what the card's text makes public** (owner's decision 2026-11-23; CR 400.2). The game log is one list every
  player gets (`GameLogService` emits to all players; `GameLogEntry` has no audience), so nothing is logged for one player: the owner's
  hand shows the card. A conjure of a card the text names may name it; a random pick (a random spellbook card, a random library card,
  a sought card) and a drafted or chosen spellbook card going into a hand are "a card" (`GameLog.conjuresIntoHand`), and so is a
  duplicate of a hidden card (a library or hand card, a drawn card); a duplicate of a public card may be named. A perpetual change to
  cards in a hand or library is one line per hand or library with no name and no count, logged also when no card there matches
  (`PerpetualChangeLog`); a choice among hidden cards is one line counting no more than the instruction does (`ChooseCardEffectHandler`);
  a card chosen by `ChooseCardEffect` while it is in a hand is logged without its name, and one chosen `.secretly()` ("secretly choose a card
  in your graveyard") is never named, nor is its duplicate (`ConjureCardsEffect.secretDuplicateOf`). A perpetual change over a filtered
  step result (`cardsThisWay(CONJURE, nonland)`) logs the hand or library line of the step's cards whether or not they match. A hand count is public (CR 402.3), so "conjures
  7 cards" is fine. Lines name players, never "you".

**Rules every handler keeps:**

- A card that left a zone and came back is a new object (CR 400.7): returns, delayed returns and "that card" check the card's stay
  (CR 603.7c). Card subjects do this; a handler with its own lookup must too.
- Permanents one instruction moves leave or enter as one event (CR 603.10a, 608.2e); several players choose in APNAP order, then act:
  collect the choices in the choice context, then act once (leave batch or departure batch). The same holds for control
  (`CreatureControlService.applyControlEffects`, one `ControlGrant` per permanent, or `exchangeControl`; never a loop of
  `applyControlEffect`, CR 603.10d) and for attaching (judge every pair, then `EquipSupport.attachTogether`). Composed,
  `ChoosePermanentsEffect.eachChoosesOne` (each picks one they control, one CHOOSE step) or `.eachChoosesOneOf`
  (each among all the candidates; `.startingWith(...)` for "starting with you / the next opponent", `.eachMayChooseNone()`;
  `.eachChoosesOneTheyDontControl` among those another player controls, `.offeringEachOnce()` for "that hasn't been chosen this
  way": Fortunate Few, entry 16 C47), or several of
  their own each (`.eachChooses(players, n, ...)`, `n` a `DynamicAmount` such as `LeastAmongPlayers(...)` for Balance's "as many as the
  player with the fewest", `.eachChoosesUpTo`, `.eachChoosesAnyNumber`, `.eachChoosesBetween(players, least, most, ...)` ("one or two creatures", each chooser's picks kept in the order made: "the first creature they chose" `nthChosenByEach(1)`, "the power of the second creature they chose" `NthChosenPower(2)`), `.withTotalPowerAtMost(n)`, `.andCardsInTheirHand()` ("permanents they control and/or cards from
  their hand": each also offered their own hand, hidden from the others, CR 402.3, 101.4a; the CHOOSE step holds both, the hand
  cards also as cards in that hand, so the exile is `SequenceEffect.simultaneous(new ExileTargetPermanentEffect(thisWay(CHOOSE)),
  ExileCardsEffect.cards(cardsThisWay(CHOOSE)))`, one event: Descent into Madness, Nicol Bolas, Dragon-God, entry 47 10); paid for: `.eachChoosesWhichToPayFor(players, objects,
  ransom, label)` and `.payingForEach(ransom)`, a plain mana cost or life, each chooser offered only what they could pay for, then each
  paying once for all theirs, `AmountThisWay.notPaidFor()` the unpaid ones each was asked about: Killing Wave, Fade Away, Feather, entry 16
  C49), or one of their own for each quality (`.eachChoosesOneOfEach` /
  `.eachChoosesUpToOneOfEach` with `Each.ofSubtypes(...)` / `Each.ofCardTypes(...)`, `.offeringEachOnce()`: Global Ruin, Planar Overlay, Stick
  Together, Cataclysm; `.inFullOrNotAtAll()`, a cost paid in full or not at all, CR 118.12, 118.3: Fugitive of the Judoon, entry 16 C122; `.asManyAsPossible()`, a different permanent for as many of them as possible, CR 609.3: Release; among all permanents `.oneOfEach`: Sundering Titan; "for each player, you choose ... that player controls" `.oneOfEachForEach`: Tragic Arrogance), then the verb over
  `thisWay(CHOOSE)` (the step keeps who chose what, `StepOutcome.choices`: a counter per choice, a permanent two chose
  getting two, each put by its chooser, is `PutCountersEffect(thisWay(CHOOSE), kind).placedByEachChooser()`, Eye of Doom; "damage to each opponent equal to the power of the creature
  they exiled" `DealDamageEffect.eachEvaluatedFor(AmountThisWay.exiledPower().controlledByYou(), eachOpponent())` after
  the exile, Ol Rin's Searing Light; "each player gains control of / creates a token copy of the creature they chose", each
  object to its own chooser, is the verb's player as `itsChooser()`: `GainControlOfTargetEffect...gainedBy(itsChooser())`, one
  control change for all, and `CreateTokenCopyOfTargetPermanentEffect...forController(itsChooser())` (over `thisWay(CHOOSE)` or
  `nthChosenByEach(n)`): Order of Succession, Caught in a Parallel Universe, Human-Time Lord Meta-Crisis, entry 16 C48), or "the rest" over `except(set, thisWay(CHOOSE))` (`SacrificeSelfEffect` sacrifices such a set, each by its controller), and `EachPlayerMayEffect` (each says yes or no, then X once over `acceptedPlayers()`; "each who doesn't" a later step over
  `except(players, acceptedPlayers())`, "for each who did" `PlayerCount(acceptedPlayers())`; only those who could do X as deciders,
  `matching(eachPlayer(), new PlayerCanBeMadeToDiscardPredicate())` or `new PlayerHasCardsInZoneAtLeastPredicate(GRAVEYARD, n)`, CR 608.2d; Carrion Rats, Rebirth, and Disorienting Choice's "its controller may exile it" over `controllerOf(allTargets())`, entry 16 C110). The candidates of a choice whose chosen permanents then get counters are narrowed by `PermanentCanHaveCountersPredicate(kind)` ("each opponent blights 1", High Perfect Morcant, with `PutCountersEffect...placedByEachController()`). An "X or Y" offer to each opponent whose "who didn't"
  get the rest is `UnlessPaysEffect.eachUnless` with the offer as the ransom (`AnyOfCost` for "discard a card or sacrifice a permanent").
  An amount per player ("a third of the cards in their hand, round up", "their excess over the fewest") is the verb's per-player
  amount: `DiscardEffect.eachEvaluatedFor`, `SacrificePermanentsEffect`'s `countPerSacrificingPlayer`, with `Divided.roundedUp` /
  `LeastAmongPlayers.aboveLeast` over a `CountScope.CONTROLLER` count, every amount read before anyone chooses. "Each player
  chooses a creature type / a color" is `ChooseSubtypeAtResolutionEffect.each(players)` / `ChooseColorAtResolutionEffect.each(players)`
  (answers kept on the entry by chooser), then the verb filtered by "a type chosen this way" (`PermanentHasTypeChosenThisResolutionPredicate`,
  `CardHasTypeChosenThisResolutionPredicate`) or by the chooser's own answer (`PermanentHasChosenSpellColorPredicate.chosenByItsController()`). "Each opponent chooses money, friends, or secrets" / "fame
  or fortune", "each player creates their choice of [token] or [token]" is `ChooseOptionEffect.each(players, options...)`
  (`.startingWithYou()` for "starting with you"; its own CHOOSE_OPTION step), then each act over `playersWhoChose(option)`
  ("that player") or `PlayerCount(playersWhoChose(option))` ("for each player who chose"): Master of Ceremonies, Seize the
  Spotlight, The Pit (its creations over the choosers are one `SequenceEffect.simultaneous`, so all the tokens enter
  together). A cost sacrificing several permanents leaves as one batch (`SpellCastingService.paySacrificeCostTogether`); so do
  the permanents a handler moves (`DepartureBatch.moving(permanents, Destination)`), each judged as all were before any left (CR 608.2h).
- A choice with one possible answer is made unasked; a permanent that can't be chosen is neither offered, counted nor drawn at random
  (CR 608.2d): a caller drops it where it builds its candidates (`GameQueryService.cantBeChosen` / `choosablePermanentIds`) before it
  counts or auto-picks, and the shared prompts drop it again as a backstop; cost validators, playable hints and the shared target
  legality (next to shroud, CR 601.2c) refuse it too. A choice a game rule makes (legend rule, an Aura's host
  under CR 303.4f, an attack target under CR 508.4, an order, a pile separation) uses the `beginRule…` prompts, which don't. A `MayEffect` whose leading step can do nothing isn't asked (a `source()` counter step whose source is gone or can't have the
  counters, a `controllerOf(...)` sacrifice its chooser can't make, a search its searcher can't make, an attachment choice with nothing it could be attached to; CR 608.2d), nor a "you may mill
  N" with fewer than N cards in the controller's library (CR 701.17b); gone with no else effect, a source counter `MayEffect` still
  asks (Kresh).
- What a put step moves enters through the entry batch: as-enters, copy and Aura host choices are asked (`handleCreatureEnteredBattlefield`),
  and a card that can't enter stays where it is (CR 101.2, 303.4f, 303.4g); an instant or sorcery card is never put onto the
  battlefield face up (CR 400.4a).
- A ward or ransom decline counters through `CounterSupport.counterSpell(gameData, counterControllerId, description, target)`, so
  Guile's replacement, flashback's exile and the countered events apply.
- Protection is checked at targeting for every target of a spell or ability, benign or harmful (CR 702.16b). A target spec stays
  `harmful` for a harmful verb's `target()`; a non-target subject declares no target.
- Every spell cast is asked through `CastingPermissionService`: `checkSpellProhibitions` / `isSpellCastingAllowed` (spell limits, type
  and name restrictions, Ethersworn Canonist, split second, legendary instants and sorceries; it asks
  `isPlayerPreventedFromCasting`, the one player-level check) on every casting path and by every availability list, and
  `canCastDuringResolution(gameData, player, card)` / `mayBeginCastDuringResolution` (a land is played, not cast; a split card is
  judged half by half, CR 709.3a) before any cast during a resolution (CR 601.3, 608.2g). Refused, the flow ends as a decline does.
  `canCastDuringResolution(gameData, player, face, zone)` adds the zone restriction (a card cast only from a graveyard,
  Soulless Jailer, Drannith Magistrate; a copy in exile judged by `GameData.exileCastZone`) and the card's own "cast only
  during" restriction for the face cast (CR 707.12, 712.8c, 716.3a). Every cast an effect makes while it resolves runs through
  the cast session (`CastSessionService`), which asks its face, modes, X, costs and targets as steps and pays its total cost,
  cost increases included, as a hand cast does (CR 601.2b-h); a flow's "can it be cast" check asks
  `CastPayability.payableWithManaAbilities`, and its target candidates come from `CastTargetSupport`.
- "Until [source] leaves the battlefield" is `UNTIL_SOURCE_LEAVES`, and a control effect with it (or "until you lose control")
  holds while its source is phased out (`DurationClock.holds`; CR 702.26d); a resolution's "for as long as that Aura is attached"
  is `WHILE_REMAINS_ATTACHED` (CR 702.26f).
- A prevention prevents in the damage pools so the affected player orders it (CR 616.1), and every prevention sends the
  damage-prevented event.
- A library search begins at `LibrarySearchSupport.beginSearch` (a later part of one search: `continueSearch`, CR 701.23h; a "may
  search" asks `maySearch` before), which checks prevention, records it once and fixes Aven Mindcensor's top N (kept on the resolving `StackEntry` for the later
  parts); it then ends with `endSearch` or presents with the `BegunSearch` send. Finding nothing is still a search (CR 701.23a).
  What a search can find, and which cards together, is its `SearchLimits`; the first offer, each later one and an Opposition
  Agent's player all ask `LibrarySearchSupport.stillFindable`.
- A search only selects (`LibrarySelectionService`): the found
  cards stay in the library until the last pick, are recorded once as the SEARCH step, and the steps
  `SearchLibraryEffect.followingSteps()` adds as the search begins (a put step, then the shuffle) move them together. One
  search for several cards goes through its `SearchPart`s (`LibrarySearchParams.laterParts`, `LibrarySearchSupport.atNextPart`):
  a part skips what the parts before it found, and one SEARCH step names what all of them found.
- A look at the top cards of a library is no search (CR 701.23a): it records LOOK (REVEAL when every player sees the cards) and
  its choice CHOOSE, and what applies to searching doesn't apply. The cards stay in the library until a step moves them. A plain
  one is `LookAtTopCardsEffect` (a hideaway one `HideawayEffect`), which adds its steps as it resolves (`followingSteps()`); one
  with something of its own writes them: `LookAtTopCardsOfTargetLibraryEffect.lookingAt(n, player)` (`.by(player)`: another player
  looks), a `ChooseCardEffect` over `cardsThisWay(LOOK[, filter])`, what happens to `cardsThisWay(CHOOSE)`, and what happens to
  "the rest", `theRest(LOOK)`: the looked-at cards but the chosen ones that are still where they were seen, so it is right whether
  the chosen cards have moved or not. `PutCardsIntoLibraryEffect...arrangedBy(player)` has another player than the owner order them,
  `.asTheyWerePicked()` keeps the order of the picks.
- How such a choice is asked is `ChooseCardEffect.pickingInSearchWindow(prompts...)`: through `PendingInteraction.LibrarySearch`,
  the window of a search, with `LibrarySearchParams.choosing(...)`, which only answers the step (`onlyChooses()`). One prompt for each
  quality or each card in turn; `{owner}` in it is the name of the cards' owner and `{x}` the value of X. "A creature card and/or a
  land card" that has to be one at least is `.choosingAtLeastOne()`.
- `ChooseCardEffect.pickingInWholeList(one, several)` asks for several cards at once in a list of every looked-at or revealed card,
  through `PendingInteraction.LibraryRevealChoice` (`{max}` in the prompt is how many may be chosen). The prompt only asks too; what
  bounds the picks is the choice's (`withDifferentPowers()`, a total mana value, `payingLifeForEach(n)`, which pays for each as it is
  answered). When no choice is left the prompt is skipped and the player is shown the cards instead, if they would otherwise not
  learn what is put into their hand or face down onto the battlefield.
- A look that puts cards onto the battlefield has `PutCardsOntoBattlefieldEffect` over `cardsThisWay(CHOOSE)` as its next step, so they
  leave the library as they enter, as one batch, and one that couldn't enter is one of the rest. `.entering(how)` changes that put,
  `.beforeTheRest(steps...)` adds what the text does before "put the rest ..."; `PutCardsOntoBattlefieldEffect.oneOf(cards[, how])` is
  the same choice and put for cards in a public zone ("a creature card exiled with this").
- A choice one ability makes for its linked ability to read ("the chosen creature", "the creature put onto the battlefield with
  this") is `Permanent.setLinkedChoice` / `getLinkedChoice`, kept per `LinkedChoice` pair and `LinkedScope` (copy effect, gain
  link), so a pair never reads another pair's choice, a copy only its own (CR 607.1, 707.7) and a gained ability only its gain's
  (CR 607.5, 607.5a). A resolving reader or writer passes `entry.getGainLink()`; a gainer stamps what it hands out with
  `withGainLink(LinkedScope.gainLink(id))`. A new pair gets a `LinkedChoice` constant.
- "The chosen color / name / type / card type / number / parity / player / mode" (and the as-enters modes, each player's
  mode, the written digits) is kept per `LinkedScope` too, in a `ScopedChoices` (`Permanent.choicesFor(gainLink)`,
  `updateChoices`); `getChosen...` / `setChosen...` are the own abilities' scope. A reader or writer passes
  `entry.getGainLink()` / `ability.getGainLink()` / `FilterContext.gainLink()` / `ConditionContext.gainLink()` (the
  stack door and trigger judges stamp the ability's) / `TargetValidationContext.gainLink()` (an effect's declared
  target, as activated, offered, collected for a trigger and rechecked), or the gain-aware overloads of
  `matchesStackEntryPredicate`, `matchesPlayerPredicate`, `checkSpellTargetOnStack`, `matchesCardPredicate` and
  `matchesCardPredicateForAbility`; an ability's target filters (graveyard card targets too:
  `checkMultiTargetGraveyardAbility` takes the ability's link) and an event collector's watcher filters take the
  reading ability's link, and a collector judges a watcher filter with the watcher as its source (so "of the chosen
  type" and "another creature" have one), so a copied or gained ability whose choice wasn't made for it reads none (a
  `null` number, not 0) and does nothing (CR 607.5a). An ability's memory of its own earlier choices (`chosenModeLabels`, `chosenMode`) and
  cost scratchpads (`chosenCard`) are not linked choices.
- An exile with a source records the copy effect of the ability that made it (`ExiledCardEntry.copyScopeId`, set by `GameData`'s
  exile funnel from the resolving entry's card, CR 113.7a). A linked "cards exiled with this" reader reads
  `GameData.getCardsExiledWith(sourceId, readingCard)`, `getExiledWithEntries` or `ExiledCardEntry.exiledWith`, the reading card
  being the entry's at resolution and the permanent's for a static or mana ability; `getCardsExiledByPermanent` is for an
  "until ... leaves" return (CR 610.3) or the zone's view. An ability a copy keeps through "has this ability" keeps its link
  (CR 607.1a): its `TargetExiledCard` carries a `LinkedCopyScope`. An "as this enters" exile uses `ExileService.exileCardWithEntering`.
  A cast or land play from exile passes the card's `ExiledCardEntry` to its event, which carries the scope for "a card exiled with
  this" triggers. Derive an `ExiledCardEntry` with its `with...` methods, never by re-listing its components.
- A declined `MayEffect` runs no step and records nothing: an "if you do" after it would read an older step of that kind.
- A new damage, discard or sacrifice primitive calls `recordStep(kind, NONE)` first: central hooks add results to the latest step of
  that kind.
- AI value readers (`SpellEvaluator`) don't look inside a `ConditionalEffect`; a survivor that keeps a capability interface keeps the
  AI's view.
- A fold that merges engine-side stores (several `GameData` maps into one keyed store) is in scope (orchestrator's reading, 2026-11-23).
- Perpetual changes live in the perpetual stores keyed by the physical card id (`PerpetuallyGrantCardCharacteristicsEffectHandler.grant`,
  `grantPerpetualKeywords`, `setPerpetualColors`, `setPerpetualManaCost`, `grantPerpetualSupertypes`, …), off copiable values
  (CR 707.2). A card's colours, supertypes, mana cost and mana value are read through `GameData.colorsOf`, `supertypesOf`,
  `manaCostOf` and `manaValueOf` (a permanent's: `GameQueryService.getPermanentManaValue`), never off the `Card`
  (`PerpetualCharacteristicReadArchTest`); a card predicate is judged with the `GameData`.
- A record that reads a graveyard's order ("the top card of your graveyard", "the top creature card", "the bottom card")
  implements `GraveyardOrderReader` (`graveyardOrderType()` for a "top [type] card" reader), and one that makes a card picked from
  every implemented card implements `CatalogCardGenerator`; a card a record makes from listed printings names them with
  `SpellbookCard`. `GraveyardArrangementService` offers the arrangement of cards put into a graveyard together (CR 404.3) only in
  a game where such a reader can appear, and finds them by these.
- Records kept apart on purpose (the cleanup checked each; don't fold them): the `StaticBoostEffect` family (a static ability's
  boost is never locked in, CR 611.3a); `CreaturesCantAttackControllerUnlessPredicateEffect`, `MakeAllCreaturesUnblockableEffect`
  (rules, not locked sets, CR 611.2c) and `GoadEquippedCreatureEffect` (static);
  `RevealSubtypeOrEntersTappedEffect` and `RemoveAllCountersAsEntersForCountersEffect` (as-enters replacements, CR 614.1c);
  `RevealDrawnCardsEffect` (read by `DrawService` as each card is drawn); the reveal costs (`RevealCardFromHandCost`,
  `RevealXCardsFromHandCost`, `RevealChosenPlayerCost`); `RemoveAllCountersFromTargetPermanentEffect` (every kind, from permanents
  and players); `DealDividedDamageEffect` (announced as it is cast or its ability is put on the stack, CR 601.2d, also behind a "you may
  [cost]. If you do": Kuldotha Flamefiend); the fight records (`FightTargetsEffect`,
  `FightEffect`, `EachFightsADifferentOneEffect`: fight is its own keyword action, CR 701.14b); `DrawUpToNCardsEffect` (the drawer
  chooses how many, CR 121.2b); Grist's `BecomeCreatureOutsideBattlefieldEffect`; the one-rule costs `ExileTopCardOfGraveyardCost`,
  `ExileCardsCost(CardSubject)`, `SacrificeCreaturesWithTotalPowerCost`,
  `SacrificeDistinctNamePermanentsCost`, `SacrificePermanentsSequenceCost`, `ExileArtifactsWithTotalManaValueCost`,
  `ExileInstantOrSorcerySpellCost`, `ExileTopCardOfLibraryCost`, `ReturnCardFromGraveyardToHandCost` and
  `PutCounterOnOpponentCreatureCost`; the engine-internal `PlayersLoseLifeEffect`; and three records fixed in place under the
  owner's "it" decision (`ConjureCardIntoGraveyardThenDoubleAndShuffleEffect`, `PerpetuallyBoostTriggeringCardByPowerEffect`,
  `PerpetuallyGainKeywordsOfTriggeringCreatureEffect`). The records still waiting for a part are refactors-to-do.md entries 47,
  54 and 55.

## Shared pieces (reuse before adding)

**The verb records** (each run's Findings in git have the detail):

- `PutCountersEffect` (run Counters): `onSelf(kind[, int | DynamicAmount])`, `onSelfCountingTargetPlayer(kind, amount)`,
  `onSelfWithTargetPermanent(kind)`, `placedByEachController()`, `placedByEachChooser()`, over any subject (`createdThisResolution()`, `returnedThisResolution()`,
  `thisWay(kind)`). One placement: counter events, the CR 616.1 order, PUT_COUNTERS, the source snapshot refreshed; the mana-ability
  path places it inline. A source-relative amount after a token or return step is noted first (`NoteAmountEffect`). Run C2: the
  mass forms `onEachYouControl` / `onEach` / `onEachTargetPlayerControls` (any set subject); a set's amount once against the source
  unless `.evaluatedForEach()` (CR 608.2h), which after `placedByEachController()` / `placedByEachChooser()` also works it out for
  the player putting the counters, on any non-target subject ("on the token they created equal to the power of the second creature
  they chose": `NthChosenPower(2)`, Human-Time Lord Meta-Crisis); one resolution's placements one batch: one Hero / loyalty event (CR 603.2c), across an order prompt.
  "Choose a creature type. Put a counter on each creature you control of that type" is `ChooseSubtypeAtResolutionEffect` +
  `onEachYouControl` filtered by `PermanentHasTypeChosenThisResolutionPredicate` (Littjara, entry 16 P10).
- `RemoveCountersEffect` (run Remove counters): `fromSelf(kind, int | DynamicAmount)`, `fromSelfCountingTargetPlayer(kind, amount)`,
  `fromTarget()` (any one kind), `fromTarget(kind, int | DynamicAmount[, targetPredicate])`, `fromTarget(kind, targetPredicate)`,
  `new RemoveCountersEffect(subject, kind[, int])`. One removal path (`PermanentCounterSupport.removeCounterFromPermanent`): vanishing's
  last time counter (CR 702.63a), oil, the controller's LAST_REMOVED event per permanent (CR 603.2c), the REMOVED report
  (`GameData.reportCountersRemoved`), a Siege's defeat after its last
  defense counter (CR 310.12b), REMOVE_COUNTERS recorded after the kind is chosen (`ANY`, from the source, a target or the one
  permanent an earlier step chose: `thisWay(CHOOSE)` after `ChoosePermanentsEffect.exactly(1, ..)`, "remove a counter from a creature you control"). "Remove all counters from it" is
  `PermanentCounterSupport.removeAllCounters`. Run C1: "remove all [kind] counters" is the `all` component, `allFromSelf(kind)`,
  `allFrom(subject, kind)` (`triggering()`, `allCreatures()` / `allLands()` / `allPermanents()`), `allFromTarget(kind, predicate)`; never
  refused for want of counters by a may or a mode; "that many" is `AmountThisWay(REMOVE_COUNTERS)`.
  "Remove all [kind] counters from it and destroy it. That creature deals N damage to its controller" (Bomb Squad) is `allFrom(triggering(), kind)` +
  `DestroyTargetPermanentEffect(triggering())` + `DealDamageEffect.to(controllerOf(triggering()), N).byTriggeringPermanent()` (entry 16 P10).
  The as-enters removals are `RemoveAllCountersAsEntersForCountersEffect` (`fromAllPermanents` / `fromAnyNumberOf`), an entry replacement.
- `DealDamageEffect` (run Damage): one source deals N damage to one recipient. A `Recipient` kind (any target, creature, creature or
  planeswalker, player or planeswalker, permanent) fixes `targetSpec()`; factories `toAnyTarget`, `toAnyTargetInGroup`,
  `toAnyOtherTarget`, `toEventObject`, `toAnyTargetOfAnOpponentsChoice`, `toAnyTargetChosenAtRandom`, `toTargetCreature`,
  `to(PermanentSubject, amount)`, `toTargetCreatureOrPlaneswalker`, `toTargetPlayerOrPlaneswalker`, `toTargetOpponentOrPlaneswalker`,
  `toTargetPermanent`; riders `byTriggeringPermanent()`, `unpreventable()`, `unpreventableWhen(c)`, `unpreventableAndUnredirectableWhen(c)`,
  `cantBeRegenerated()`, `withUnconditionalRegenerationPrevention()`, `exilingDamagedCreaturesThatWouldDie()`, `exilingIfItWouldDie()`,
  `exilingPermanentsDealtDamage()`, `recordingDamageDealt()`, `withDamage(a)`. Run Damage P: the player kinds `to(PlayerSubject, int |
  DynamicAmount)`, `eachEvaluatedFor(amount, players)` (each amount fixed first, CR 608.2h), `toPlayerOrTheirPlaneswalker`, rider
  `byEventDamageSource()`; `subject` is null for them. "The player or planeswalker it's attacking" is
  `toPlayerOrPlaneswalkerAttackedBy(attacker, amount)` (entry 16 C122; `source()`, `triggering()` or `triggeringOrSource()` the
  attacker, not a target: read from it as it is, nothing once removed from combat, CR 506.4, else as it last existed, CR 608.2h;
  `.byTriggeringPermanent()` for "it deals", Mage Slayer). Run Damage M1: the set kinds `toEach(PermanentSubject set, n)` (found once, CR
  608.2h; `toEachCreatureOfTargetedPlayer`, `toEachControlledByTargetedPlayer`, `toCreaturesOfTargetedPlayer`) and `toEachTarget`
  (`toEachTargetCreature`, `toEachTargetCreatureOrPlaneswalker`), one damage event, no AI one-target view. Run Damage M2: the mass factories
  `toEachCreature(n[, filter])`, `toEachCreatureAndPlaneswalker(n[, filter])` (the filter narrows both) over `controlledBy(eachPlayer(), …)`,
  `eachEvaluatedFor(amount, set)` (per permanent, the permanent the amount's source), riders `andTo(PlayerSubject)` (players in the set's
  event), `exilingDamagedCreaturesThatWouldDie()` / `exilingPermanentsDealtDamage()` / `cantBeRegenerated()` on a set; `sweepsBoard()` for
  an all-player set (`BoardWipeEffect`). Run Damage R: the rider `dealtBy(PermanentSubject dealers)` (each dealer deals its own
  damage through `entryDealtByPermanent`, amount per dealer, recipients found once; a target dealer nothing once gone, CR 608.2b, unless an earlier step of the resolution removed it: then as it last existed, CR 608.2h, `ResolutionResults.removedThisResolution`; Goblin Tinkerer), its card form `dealtBy(CardSubject)` (each card outside the battlefield a
  non-target subject names deals its own damage as it is there, CR 400.7j, its owner the damage's controller, CR 108.4a, the
  amount `SourceCardPower`; Selfless Exorcist), factories
  `bite([g, g'[, n]])`, `toTargetOfGroup`, `toTargetPermanentOfGroup`, `targetCreatureToItself(n)`, `toEachOther(dealer, set, amount)`;
  entry 16 P11: `eachToItself(set, amount)` (each dealer of a non-target set to itself only, at once; entry 16 C124
  `eachToAttachedCreature(set, amount)`: each to the creature it is attached to), a target dealer to the
  triggering permanent (`to(triggering(), n).dealtBy(target())`), and "each deals damage equal to its toughness to the other" as
  `SequenceEffect.simultaneous` of two group bites with `SourceToughness` (one damage event). The set rider
  `dividedAsChosenBy(PlayerSubject chooser)` ("that creature deals damage equal to its power divided as its controller chooses
  among any number of those Wolves", `toEach(thisWay(TAP), SourcePower).dealtBy(target())`, Master of the Wild Hunt): the
  chooser divides as it resolves (CR 608.2d), asked about each permanent in turn through `XValueChoice.forResolutionDivision`
  (the answers kept as the entry's `DivisionAsked`, the step run again before it changes anything), the last
  getting the rest, one damage event; one dealer only. Run X: the
  rider `excessToControllerInstead()` / `excessToControllerInsteadIfDealerHasTrample()` (one target creature; excess worked out before the
  damage, dealt to the controller in the same event, the event value; CR 120.4a); `excessDealtToCreatures()` makes the event value the
  excess dealt to the creatures the damage reached, redirects included, not the target's ("if excess damage was dealt to a creature this
  way"). Every kind: one permanent-damage path (D24), DEAL_DAMAGE
  begun, one excess tracker (CR 120.4a, 120.10; the dealer's deathtouch), the win check. The creature kinds loop over the effect's
  targets; the any-target kind can't (Magma Burst kicked: its unbound part would hit the kicked target too).
- `DamageSupport.entryDealtByTriggeringPermanent` is the one "it deals" carrier: a departed dealer is its departure snapshot first (its
  keywords as it left, a static grant's included), then the trigger-time snapshot; an entry that names no triggering permanent is dealt
  by its source. Its damage result is added to the resolving entry's DEAL_DAMAGE step. `DamageSupport.dealerAsItIsOrWas` /
  `dealerControllerId` / `entryDealtByPermanent`: a permanent deals damage as itself, live or last known (CR 120.1, 608.2h).
  `PermanentRemovalService` refreshes the resolving entry's source snapshot as the source leaves, and last known information keeps
  lifelink, deathtouch, infect and wither (CR 608.2h).
- `DestroyTargetPermanentEffect` (run K): wipes are set subjects, `all(filter[, cantRegen])`, `allTargetPlayerControls`, `sparing`,
  `sparingPermanentsCreatedThisResolution`, `readingTarget` (component `referencedTarget`), each-target `eachTarget([cantRegen])` /
  `eachTargetMatching(filter)` over `allTargets([filter])` (a resolution-time filter); a set's filter bound as it applies (CR 608.2h);
  `sweepsBoard()` / `setFilter()`; every batch records DESTROY departures, kept per kind (`ResolutionResults.departures(kind)`,
  `departureOf(id)`). `ExileTargetPermanentEffect.all(filter)` (run K2): a set exile is one occurrence (CR 603.2c).
- `SacrificeSelfEffect` over a set (entry 16 P7): `(controlledBy(players, filter), sacrificers)` is "each player sacrifices all [filter]
  they control" / "each [filter] permanent is sacrificed by its controller": every permanent of the set whose controller is a sacrificer,
  sacrificed by that controller, all as one event (CR 701.21a, 101.4) and one SACRIFICE step. A departure batch of several permanents is
  one sacrifice event per player (`DepartureService` keeps `simultaneousSacrificeDepth` up while it departs), so "whenever you sacrifice
  one or more permanents" fires once. `RegenerateEffect.each(subject)` (P7): a plain shield on each permanent of a set (CR 701.19a).
- Putting from a hand: "you may put a [filter] card from your hand onto the battlefield" is `PutCardsOntoBattlefieldEffect.fromYourHand(
  filter, "a creature card"[, put -> ...])` (`.upToFromYourHand(max, ...)`, `.anyNumberFromYourHand(...)`; "from your hand or graveyard"
  `.fromYourHandOrGraveyard(...)`), "each player may ..." `.fromHandsOf(players, ...)`: a `ChooseCardEffect` step (declining it is
  the "may") and a put over `cardsThisWay(CHOOSE)`; the choice moves nothing, and offers its own chooser no card that couldn't enter (CR 608.2d; one player choosing what another puts there may choose any). Players choose in turn order and the cards enter at once
  (CR 101.4), each put by its chooser. Every rider is a later step over `returnedThisResolution()` or a `ConditionalEffect(
  HappenedThisWay.returned(), ...)`, which does nothing for a card that never entered. `.pickingInHand()` picks in the hand itself, one
  card after another; without it a hand choice is a card list.
- Hand reveals of a player's choice (entry 16 P8): "reveal any number of [filter] cards in your hand" is `ChooseCardEffect.upTo(
  cardsInYourHand(filter), Integer.MAX_VALUE, ...)` + `RevealCardsFromHandEffect.cards(you(), cardsThisWay(CHOOSE))`, its count
  `new AmountThisWay(StepKind.REVEAL)`; "target player reveals X cards from their hand. You choose one of them. That player discards that
  card" is `ChooseCardEffect.exactly(cardsInHands(p, null), X, ...).by(p)` + the reveal + `ChooseCardEffect.oneOf(revealedThisWay(), ...)`
  + `DiscardCardsEffect(cardsThisWay(CHOOSE))`. A mana ability takes the same steps (Metalworker, Sacellum Godspeaker): it resolves
  them off the stack (see resolution.md).
- Reveals of a choice among looked-at cards (entry 16 C117): "look at the top six cards ... you may reveal a creature card from among
  them" is `lookingAt(6, you())` + `ChooseCardEffect.upTo(cardsThisWay(LOOK, creature), 1, ...).revealing()`: the chosen cards are
  revealed to every player and recorded as `REVEAL` too, and stay where they are for the following steps (Break Out).
  `theRest(LOOK)` is then what the last step moves; a card chosen for the battlefield has to be one that can enter (CR 608.2d), which
  the choice reads off the step that puts it there.
- Piles of exiled cards (entry 16 C117): `SeparateIntoPilesEffect.cards` takes cards in a graveyard or in exile, so "exile up to five
  target cards ... An opponent separates those cards into two piles" is `ExileCardsEffect.cards(targetGraveyardCards(...))` +
  `ChoosePlayerEffect.opponent()` + `.cards(cardsThisWay(EXILE), you(), label).separatedBy(playersThisWay(CHOOSE))`, then the verbs over
  `cardsThisWay(CHOOSE)` and `except(cardsThisWay(EXILE), cardsThisWay(CHOOSE))` (Boneyard Parley, Split the Spoils).
- Piles each player makes of their own (entry 47 5): `SeparateIntoPilesEffect.eachSeparatesTheirOwn(controlledBy(players, filter),
  chooser, label)`: every player separates in APNAP order before `chooser` chooses any pile, one pile of each (CR 608.2e); "each
  opponent sacrifices the creatures in their chosen pile" is `SacrificeSelfEffect(thisWay(CHOOSE), eachOpponent())` (Make an Example).
- Hand exiles (entry 16 C65): "target player exiles N cards from their hand" is `ChooseCardEffect.exactly(cardsInHands(p, null), N,
  ...).by(p)` + `ExileCardsEffect.cards(cardsThisWay(CHOOSE))` (the hand is hidden, so only the chooser sees it, CR 402.3);
  "reveals ... You choose one of them and exile it" puts `RevealCardsFromHandEffect` + `ChooseCardEffect.oneOf(revealedThisWay(), ...)`
  before it, "if it's an instant or sorcery card, exile it" is `.cards(revealedThisWay(filter))`. The CARDS exile takes a hand card and
  counts it as exiled from a hand; its riders are steps or forms: `cardsWithSource` ("exiled with this"), `cardsUntilSourceLeaves`
  ("exile ... until [this] leaves the battlefield": each card returns to its owner's hand or graveyard when the source leaves, nothing
  moves if it already left, CR 610.3, 610.3b; Valki, entry 16 C120), `.exiledFaceDown()` (who may
  look is what the source says, CR 406.3), `AllowPlayCardsFromExileEffect.whileExiled` / `whileYouControlSource` (`withAnyManaType`,
  `withoutPayingManaCost`, `mayOnlyCast`) over `cardsThisWay(EXILE)`, a return as `RegisterDelayedStepTriggerEffect.aboutExiled(...,
  PutCardsIntoHandEffect(cardsThisWay(EXILE))).onlyIfAnyStillExiled()` ("if you haven't cast it": a cast card has left exile, CR 400.7),
  a return every upkeep "for as long as any of those cards remain exiled" as that trigger's `.forAsLongAsAnyRemainExiled()` (CR 603.7b),
  and a leaves-the-battlefield return as that trigger with `PutCardsIntoHandEffect(exiledWithSource())`.
  `ChooseCardTypeAtResolutionEffect.oneOf(types)` offers only those card types ("choose creature or land").
- `PutCardsOntoBattlefieldEffect` (run R2): "return this card / it to the battlefield" over `sourceObjectCard()` (a copy returns its
  copying card), "that card" over `triggeringCards()`; `withCounters(kind, DynamicAmount)` worked out once before any card moves (CR 608.2h); `withEntryCounter(kind, n, ifEntersAs)` for "an additional
  +1/+1 counter if it enters as a creature" or several kinds, `enteringTappedIf(LAND)` for "if a land enters this way, it enters tapped",
  `enteringAttacking()` / `enteringTappedAndAttacking()` for "attacking" / "tapped and attacking" (its controller chooses
  what it attacks as it enters, CR 508.4; Senu's "put it onto the battlefield attacking" over `sourceCard()`), and
  `.attacking(AttackTargetRestriction)` when the effect says what it attacks ("tapped and attacking that player or a planeswalker
  they control": `AttackTargetRestriction.playerOrTheirPlaneswalkers(defendingPlayer())`, the player worked out as the step applies,
  its `Side` set on the permanent (`setEntryAttackSide`) for its as-enters attack choice; Zara, Renegade Recruiter, entry 16 C81). A token created
  "tapped and attacking that player" is `CreateTokenEffect.attacking(player)` (Combat Calligrapher, Soaring Lightbringer), its
  `Side` kept by the creation event (`TokenCreationEvent.attackSide`) for each token's as-enters attack choice;
  a later step names the returned permanent with `returnedThisResolution()` and reads its toughness on the battlefield with
  `AmountThisWay.returnedToughness()` ("if you do, discard cards equal to that creature's toughness"), its mana value with
  `AmountThisWay.returnedManaValue()` (as the permanent is, face down 0).
- `DrawCardEffect` (run D): `eachEvaluatedFor(amount, players)` reads each drawing player's own number, all fixed before the first draw
  (CR 608.2h), APNAP (CR 101.4). The AI asks `AiUtils.drawRecipients(draw)` / `drawsForController(effect)` who draws (controller,
  opponents, each player, a target, other); only the controller's draw is its card advantage, an opponents' draw a cost.
  AI readers see a draw or a removal through the `ConditionalEffect` around it (`AiUtils.unconditional`, used by `drawOf` and
  the removal checks): "if ..., draw a card" (Black Panther) and "exile target ... if ..." (Prismatic Ending) need no fused record.
  Its DRAW step lists every card drawn (a replacement's draws too, `AmountThisWay(DRAW)`); "draw a card and reveal it ... that
  card" is `cardsThisWay(DRAW)`, only the cards of draws no replacement changed (CR 121.6c), then ordinary steps over it:
  `RevealCardsFromHandEffect.cards(you(), cardsThisWay(DRAW))`, `revealedManaValue()`, `DiscardCardsEffect(revealedThisWay(nonland))`
  (Pact Weapon, Jace, Mirror Mage, Sindbad; entry 16 C37). A draw step that waits for an answer (an optional replacement, a
  dredge) puts `RecordDrawnCardsEffect` with its drawers' snapshots next in the entry, which records the cards once drawn; also when a wrapper runs the draw.
- `BoostEffect` (run Boost B1): "[permanent] gets +X/+Y [and gains K] [for a duration]", a layer-7c floating effect per permanent
  (CR 613.4c, 611.2a). Factories `self`, `of(subject, …[, keywords])` (amounts read the boosted permanent, `AmountsRead.BOOSTED`),
  `target`, `targetInGroup`, `withCastTimeXValue`, `targetPermanent` (creature or Vehicle, harmful spec), `each(subject, …)` (only creatures,
  the set found once, CR 611.2c) (amounts read the source, `AmountsRead.SOURCE`, CR 608.2h). B2's mass forms `creaturesYouControl`,
  `allCreatures`, `creaturesTargetPlayerControls` (`[, filter]`, a `controlledBy` subject; `isMassBoost()`: one summary log line, left out of
  the AI's pump timing, the trigger label and text changes) and `each(triggeringAttackers(), …)`. The static self bonus is `self` in the
  `STATIC` slot. `CreatureBoostEffect.targetedBoost(effect)` is the AI's targeted shape (a `BoostEffect` only with a target subject).
  "For as long as this remains tapped" is the `WHILE_SOURCE_REMAINS_TAPPED` duration on `target` / `allCreatures` (a keyword it "has"
  is `GrantKeywordEffect` with the same duration); it does nothing if the source untapped before it resolved (`DurationClock.begins`,
  CR 611.2b). "All creatures get -X/-X" (toughness lowered, every player's creatures) is a board wipe for the AI (`sweepsBoard`).
  "Creatures of the creature type of your choice get" is `ChooseSubtypeAtResolutionEffect` + the set form filtered by
  `PermanentHasTypeChosenThisResolutionPredicate` (entry 16 P9). `perBoosted(subject, p, t[, keywords])`
  (`AmountsRead.EACH_BOOSTED`, entry 16 C84) boosts each creature a non-target subject names (a set or an `allOf`),
  the amounts read once for each with it as their source (CR 608.2h): Haunted One's "it and other creatures you control
  that share a creature type with it each get +2/+0 and gain undying", Jurin's "each creature you control attacking a player
  gets +1/+0 for each creature that player controls" (`PermanentCount(creature, DEFENDING_PLAYER)` read against an attacker
  other than the entry's source reads the player that attacker attacks).
  Amounts read off the permanent they are read against (entry 16 C91): `SourceCharacteristicCount` (its colors, creature
  types, mana symbols of a color, bushido) and `CountScope.SOURCE_CONTROLLER` (its controller: `PoisonCounters(SOURCE_CONTROLLER)`,
  `PermanentCount(creature, SOURCE_CONTROLLER)`), with `perBoosted`, `DealDamageEffect.eachEvaluatedFor(amount, set)` or a
  static `DynamicStaticBoostEffect(..., amountsFromTarget = true)`: Phyresis Outbreak, Incite Rebellion, Knight of New Alara,
  Diligent Zookeeper, Light from Within, Takeno.
- `UnlessPaysEffect(PlayerSubject payer, CostEffect ransom, CardEffect ifNotPaid, CardEffect ifPaid)` (runs U1 to U3b'): "[X] unless [P]
  pays [cost]" (CR 118.12a) and "[P] may pay. If they do" (`ifNotPaid` null). Counter factories `counterUnlessPays(int | String |
  DynamicAmount)`, `counterUnlessPays(mana, life)`, `counterUnlessPaysX()`, `counterUnlessPaysLife(int | DynamicAmount)`,
  `counterUnlessDiscards()` / `(filter, label)`, `counterUnlessDiscardsAtRandom()`, `counterUnlessDiscardsHand()`,
  `counterUnlessDiscardsOrPays(n)`, `counterUnlessSacrifices(filter, description)` / `(count, filter, description)`,
  `counterThatSpellUnlessYouSacrifice(filter, description)`, `counterUnlessBlights(n)`, `counterUnlessCollectsEvidence(n)`,
  `counterUnlessExilesGraveyard()`, `counterUnlessGetsPoisonCounters(n)`, `counterUnlessTakesDamage(n)`, `counterUnlessWaterbends(n)`,
  `changeTargetUnlessPays(n)`, `.exilingIfCountered()`, `counteredSpell()`, `retargets()`; "may pay" factories `youMayPay(mana, ifYouDo)`,
  `youMayPay(mana, life, ifYouDo)`, `youMayPayLife(int | DynamicAmount, ifYouDo)`, `unlessYouPay(mana, effect)`,
  `unlessYouPayLife(life, effect)`, `mayPay(payer, mana, ifTheyDo)`, `unlessPays(payer, mana, effect)`, `unlessPaysLife(payer, life,
  effect)`, `.ifPaid(effect)`, `.ifNotPaid(effect)`, `.withPrompt` (else the ransom's "Pay {1}?"). Rules: the payer is asked even when
  the inner effect can do nothing; a counter whose spell already left the stack asks nothing; a paid ransom never takes `ifNotPaid`
  (CR 118.12); the question is asked unless `couldPossiblyPay` proves no payment is possible; a paid answer takes a "do this only once
  each turn" action and a taken one makes the payment impossible (CR 603.2h); an intervening "if" is a `ConditionalEffect` around the
  record (CR 603.4). Payers: `you()`, `controllerOf(target())` (CR 608.2h), `triggeringPlayer()`, `defendingPlayer()`, `activePlayer()`,
  `chosenPlayer()`, `targetPlayerDeclaredElsewhere()`, and any several-player subject. `.payingTogether()` (run U3c): each answer only
  chooses (`ResolutionCostPaymentService.choose`, a pick made unasked when only that many could be chosen, `completePick`), the choices on
  `UnlessAnswer.choices`, and after the last answer `paymentMadeTogether` / `payTogether` splices one departure, discard, tap, damage or draw step
  before the branch (CR 101.4, 608.2e); for sacrifice, discard, tap, damage and draw ransoms and an `AnyOfCost` of sacrifices and
  discards (`UnlessAnswer.Choice.alternative` is the way chosen; the sacrifices are made before the discards). What an earlier choice
  promises is never offered again. `.repeated(times)` on an `eachUnless` asks each payer that many times in a row first; the branch is
  then one `RepeatEffect.ForAccepted` step for each time somebody didn't pay for (`UnlessPaysEffectHandler.branch`). `unlessPays(payer, CostEffect, effect)`; a life
  ransom is read for each payer (`alternatives(…, payerId)`). How it runs: the payers are `players(payer)`
  (APNAP, CR 101.4), named once; a player who left the game or has no way at all to pay is dropped, every other one asked, even after
  another paid. The state is the entry's `UnlessAnswer(effectIndex, remainingPayers, anyPaid, alternatives, payingPlayerId, partsToPay)`
  (a kind of `EntryProgress`: `StackEntry.unlessAnswer(effectIndex)` / `setProgress` / `endProgress(effectIndex)`), not `resolvedMayAccepted`; `UnlessPaysEffectHandler.nextStep` (called by
  `EffectResolutionService` before the handler) returns ASK, PAID, NOT_PAID (the branch, once, after the last answer), NOTHING (the
  spell left) or PAYING (an all-of part asks); `answer` (from `MayAbilityHandlerService.handleResolutionTimeMayChoice`) pays and is
  idempotent for a Lich's Duel Mastery re-ask; an `AnyOfCost` the payer could pay in one way is that way's yes/no
  question, in more ways one list (`ChoiceContext.RansomChoice`: the payable ways in Oracle order, then not paying, named by what it brings, "Lose 3 life"), answered through `RansomChoiceContinuation`; a chosen way that can't be paid after all leaves the others to choose from (CR 118.3);
  `anotherPlayerAlreadyPaid` is the AI's read (`AiDecisionEngine.anyPlayerManaPaymentAlreadyMade`). The chosen branch is put next
  (`spliceSequenceSteps`) and resolved through the loop, so a wrapper in it is judged as at the top level; `Card.bindEffectToTargetGroup`
  binds both branches. U6: `forEach(objects, payer, ransom, unpaid -> X)` is "for each [object], [X to it] unless [P] pays": one question per object (`controllerOf(objects)` / `ownerOf(objects)` read for that object, else every player the payer names), in the payers' APNAP order, objects gone before their turn skipped, those an earlier step removed (`departedThisWay(DESTROY)`) asked about as they last existed, of their last controller (CR 608.2h, Stench of Evil); after the last answer the unpaid objects are the entry's CHOOSE step (its `amountByPlayer` each player's unpaid count, `AmountThisWay.notPaidFor()`) and X resolves once over `thisWay(CHOOSE)` (CR 608.2c, 101.4); `UnlessAnswer.remainingObjects` / `unpaidObjectIds`; X can be `dealer -> PreventDamageEffect.dealtBy(dealer).combatOnly()` (Heroism) or a grant over `blockersOf(unpaid, filter)` (Tidal Flats, entry 16 P14). The objects may be the spells and abilities on the stack (`spellsAndAbilitiesControlledBy(eachOpponent())`, X a `CounterSpellEffect` over the unpaid ones, countered together: Whirlwind Denial). The objects may be targets (`forEach(target(), controllerOf(target()), ...)`, harmful) and `.payingTogether()` makes every chosen payment after the last answer, before X, a draw ransom once per object paid for (`UnlessAnswer.Choice.forObjectId`, `UnlessAnswer.paymentCount`); a `SourceControllerDrawsCost` isn't offered past a "can't draw" limit, the draws already chosen counted (CR 608.2d, 121.3): Decoy Gambit, entry 47 9. U6b: `forEachCard(cards, payer, ransom, unpaid -> X)` is the same over revealed cards (every player the payer names asked about each card, a card that left its zone skipped, CR 400.7; the unpaid ones the CHOOSE step where they are, `cardsThisWay(CHOOSE)`); a `DiscardCardTypeCost` ransom can be `.payingTogether()` (nothing picked at the answer; after the last one a `DiscardEffect` over `acceptedPlayers()` has each payer pick in APNAP order and discards at once, CR 101.4, 101.4a); `perPayer()` (set by `eachUnless`) keeps the AI from reading another payer's payment as paying for it. The hard AI scores it as value(`ifPaid`) − value(`ifNotPaid`) for the payer (`SpellEvaluator`), a branch making the payer lose life or take damage (named by the payer's own subject) on the ransom's life scale, an any-of ransom priced by the alternative asked, a list answered with the way worth most (U3b1). Card tests answer an any-of ransom with `BaseCardTest.payUnlessAlternative(payer, action)` (U3b1). U3b2: `eachUnless(payers, ransom, players -> X(players))` is "each of them [does X] unless they pay": every payer chooses, then X happens to those who didn't, together (CR 101.4), `UnlessAnswer.paidPlayerIds` being the entry's accepted players at the branch; a payer `targetPlayer()` declares the target when no branch does (harmful); ransoms `ReturnPermanentToHandCost.youControl` / `.anyPlayers`, `PutCardFromHandOnTopOfLibraryCost`, `LandDropCost`, `SacrificeCreaturesWithTotalPowerCost`, `PayManaCost.perAmount(symbols, amount)`; amount `PlayerCount(PlayerSubject)`. Engine-built
  "you may pay" steps insert an `UnlessPaysEffect`. A static one whose `ifPaid` is an `EnterWithCountersEffect` is "as this
  enters, you may [cost]. If you do, it enters with [counters]", asked by `PreEntryChoiceSupport` before the permanent enters
  (CR 614.12a), its counters instructed with its entry; for now the controller's `ReturnPermanentToHandCost` (Rescuer Sphinx). U4a: `PayManaCost.forSourceManaCost()` is "its mana cost" (the source live, else as it
  last existed, {X} as 0; face down or none is unpayable and not asked, CR 708.2, 118.6); a sacrifice description may carry its
  determiner ("another creature", "that permanent"); "unless that player sacrifices it" of a target is
  `SacrificePermanentCost(PermanentIsTargetCardPredicate)` (Star Athlete; Enchanter's Bane, whose target deals the damage:
  `.dealtBy(Subjects.target())`, a harmful permanent target the card's filter narrows); "do X. If you can't, Y" is `SacrificePermanentsEffect` + `ConditionalEffect(NotCondition(sacrificed()), Y)`, "each [player] who can't
  Y" Y over `except(<the players>, playersThisWay(SACRIFICE))` (Plaguecrafter, Skull Storm), and fading's "remove a fade counter. If
  you can't, sacrifice it" `RemoveCountersEffect.fromSelf(FADE, 1)` + `ConditionalEffect(NotCondition(removedCounters()), SacrificeSelfEffect)`
  (CR 702.32a). U4b
  ransoms (each a service case): `PayEnergyCost` (any amount, read as it resolves; `SourcePermanentManaValue` is "its mana value"),
  `ExileTopCardOfGraveyardCost`, `RemoveCounterFromSourceCost` of one kind, `RemoveCounterFromControlledPermanentCost` (one pick per
  counter, `ChoiceContext.ResolutionCostCounterRemoval`), `PutCardsFromGraveyardOnBottomOfLibraryCost(n)`, `ReturnCardFromGraveyardToHandCost`,
  `MillControllerCost`, `PutCounterOnSourceCost` (put by the payer), `ReturnPermanentToHandCost.youControl(count, filter, words)`; a
  Phyrexian symbol is paid with its colour or 2 life (CR 107.4f); mandatory "pay {E}{E}. If you can't" is `PayEnergyEffect` +
  `ConditionalEffect(NotCondition(new HappenedThisWay(PAY_ENERGY)), …)`. U4d: the cumulative upkeep ransoms `FlipCoinsCost` (in the answer's Krark's Thumb window), `OpponentCreatesTokensCost`, `PutCounterOnOpponentCreatureCost` (a pick per counter), `DrawCardsCost`, `ExileTopCardOfLibraryCost`, `PutCardsFromGraveyardOnBottomOfLibraryCost.fromSingleGraveyard` (a graveyard per payment), `OpponentGainsLifeCost`, `GainControlOfPermanentsCost` (a different permanent per counter); `CumulativeUpkeepEffectHandler` puts `UnlessPaysEffect(you(), cost x age counters, sacrifice, paid)` next (`spliceSequenceSteps`), a mana ransom keeping `forCumulativeUpkeep` through the answer; every mana ransom payment records PAY_MANA by type (`StepOutcome.manaByColor`, `AmountThisWay.manaPaid(ManaColor...)`). U4c: `PayEchoCost` (echo, `KeywordTriggers.echo`) is read by
  `UnlessPaysEffectHandler.alternatives` as the cost it names and paid through that cost's case; an `AlternativeEchoCostEffect` makes it
  `AnyOfCost({0}, echo cost)`; "when its echo cost is paid" is `ifPaid` = `QueueReflexiveAbilityEffect` (a trigger on the stack).
- `ResolutionCostPaymentService` (`service/effect/cost`, D25): a cost a resolving effect asks any player for (CR 118.12, 118.12a). A new
  ransom kind needs only its `CostHandler`: `pay` asks the handler's `question` (unasked when no more can be chosen than it takes),
  judges the answer with its `check`, asks the death replacements of what it says is `sacrificed`, and pays; a case here is for a
  payment that isn't one choice of objects (mana, an X, counters or opponents picked one by one). `couldPossiblyPay(gd, payerId, cost, sourceCard)` (takes the resolving entry) answers "no" only when it
  is certain (owner's rule): life alone that `canPayLife` refuses (CR 119.4, 119.8); mana the pool can't pay ({B} as life under K'rrik
  included) **and** no mana source at all (`hasManaSource`: a permanent with an intrinsic or an activated mana ability, printed or
  granted, tapped or not; another player's "any player may activate" mana ability; an owned card in hand, graveyard, exile or the
  command zone with a mana ability that works there; Channel's or the foreign-land permission); every other cost `canPay`; `AnyOfCost`
  any alternative; `AllOfCost` per owner's decision U3b'-1. `canPay(gd, payerId, CostEffect, sourceCard)` (CR 118.3: pool plus makeable
  mana) keeps the battlefield estimate for its other callers. `pay(gd, payer, CostEffect, Payment(sourceCard, sourceControllerId,
  answering))` returns `PAID`, `NOT_PAID` or `ASKING` (a discard / sacrifice / tap prompt or Lich's Duel Mastery's death replacements
  finishes it); `Payment` carries the resolving `entry`. Cases: `PayManaCost` (already read: no reduction, increase or source cost;
  `announcedX`, `lifeAmount`; `PayManaCost.x()`, `PayManaCost.ofTriggeringSpell()`: live spell, else its snapshot, face-down or no mana
  cost unpayable, CR 708.2, 118.6; `PayManaCost.ofObjectAskedAbout()`, a `forEach` only: the mana cost of the object asked
  about, {X} as 0, read through `UnlessPaysEffectHandler.alternatives(…, payerId, objectId)`, entry 16 C20 Tariff), fixed `PayLifeCost`, `DiscardCardTypeCost`, `DiscardRandomCardCost`, `DiscardHandCost`,
  `SacrificePermanentCost` (candidates judged from the entry's source, `excludeSource`; a lone candidate is sacrificed unasked unless it has
  a death replacement question, `PermanentRemovalService.hasDeathReplacementQuestion`, and recorded on the entry,
  `DestructionSupport.recordSacrificedOn`), `SacrificePermanentCost.of(n, …)` (exactly N,
  death replacements first, CR 616.1), `SacrificeSelfCost`, blight (`PutCounterOnControlledCreatureCost.blight`, CR 701.68), plain
  `CollectEvidenceCost` (CR 701.59), `ExileCardsFromGraveyardCost` (exact count or `all()`), `ExileCardsCost`, `GetPoisonCountersCost`,
  `DamageFromSourceCost` (dealt by `Payment.entry`, CR 608.2h), fixed `WaterbendCost` (CR 701.67a; its mana is a tax),
  `TapMultiplePermanentsCost` (`TapMultiplePermanentsCostHandler`; `withDescription` names the kind in its text), `SourceControllerDrawsCost`, `AnyOfCost`, `AllOfCost`. A sacrifice
  offers only what the payer could sacrifice for that entry (U3c): none while an opponent's effect can't make them sacrifice (Sigarda,
  `canEffectCauseSacrifice`), never a permanent that can't be sacrificed or chosen, nor one the effect can't make its controller sacrifice (A Good Thing;
  a creature token under The Master, Multiplied): `GameQueryService.cantBeChosenToSacrifice` for the resolving effect,
  `isProtectedFromSacrificeBy` for a given entry; its filter context names the entry's target's card, so "another" than the target (`PermanentIsTargetCardPredicate`, Torment of Venom) is judged (U3b1). `DiscardHandCost` pays through `DiscardHandEffectHandler` (U3b1). Discards and sacrifices go through the shared
  prompts, opponent-caused when the payer isn't the source's controller; one context pair, `PermanentChoiceContext.ResolutionCostPayment`
  / `MultiPermanentChoiceContext.ResolutionCostPayment`, completed by `completePermanentChoice` / `completeMultiPermanentChoice`. Mana
  raises `ActionEvents.taxPaid` for the mana spent when the payer isn't `sourceControllerId`; `payManaFromPool` is the hand-rolled pool
  payment, with the asking effect's controller as the taxing player (Tariff, Winter's Chill, Fade Away, Tidal Flats, Heroism, Power Leak,
  the per-creature untap of Magnetic Mountain); a life payment answering a prompt asks a Lich's Duel Mastery sacrifice's death
  replacements first (`Payment.replay`: the X chosen while paying is completed again through an `InteractionAnswerReplay`); static `canPayLife(GameQueryService, gd, player, amount)` is the one resolution-time life check (CR 119.4, 119.8). A mana
  ability that works from the hand may be activated while a may-pay mana prompt is open (`GameService.activateHandAbility`,
  `ActivationSources.handAbilityAt`, CR 605.3a).
- Ransom cost types (`model/effect`): `AnyOfCost(List<CostEffect>)` / `AnyOfCost.of(a, b[, c])` (at least two alternatives, none nested;
  payable while any is, CR 118.3; run U7a: also an additional cast cost, `addCastingCost(AnyOfCost.of(...))` of standalone cast costs,
  the side the request announces (`CastCosts.announcedSides`; two: refused; none: mana, else life,
  `AdditionalSpellCostService.chosenAlternative`) checked and paid in its place, CR 601.2b, 601.2h; every cast is asked among the payable ones by the cast session
  (`CastStep.COST_WAY`); option text is
  `alternativeLabel`; AI facets read the first alternative;
  run U7b: a `PayManaCost` alternative is paid as part of the total cost (`AdditionalCosts.mana`, CR 601.2f);
  `AdditionalCosts.Part.chosenFrom` keeps the any-of; exile casts take a sacrifice through
  the payment keyed to its side; run U7c: `ForageCost()` (CR 701.61a), "forage or pay {B}" an any-of; entry 16 C101: a
  life-or-mana any-of, `AnyOfCost.lifeOrMana(life, mana)` (Redirect Lightning), is paid with the life-or-mana costs a
  `PayLifeToReduceColoredCastCostEffect` adds (the Defilers), each paying its
  life when the request announces its life side by an empty keyed payment, else its mana); `AllOfCost(List<CostEffect> parts)` / `AllOfCost.of(...)` (all or none, CR 601.2h, 118.3; at most one
  mana part, no nesting); `ExileCardsFromGraveyardCost.all()` (always payable); `GetPoisonCountersCost(int)`; `DamageFromSourceCost(DynamicAmount)`
  (paid even if prevented, CR 118.12; every "unless [P] has [this] deal N damage to them" since U5, `new DamageFromSourceCost(new SourcePower())` for "equal to his power"; `DamageFromSourceCost.of(int)`); `ExileCardsCost(CardSubject)` (the entry's EXILE
  step); `SourceControllerDrawsCost(int)` (U3c: "has you draw a card", the payer chooses and the source's controller draws; paid together
  it draws once for the round, Development's rulings); `DiscardCardTypeCost(null, null, n)` of several cards (Phantasmagorian).
- `PayXManaCost(manaCost[, maximumX])` (run U8): an X chosen while paying (CR 107.3f), `UnlessPaysEffect.youMayPayX`; controller only, asked while X = 1 might be paid, one `XValueChoice` (0 = not paying, re-asked while the pool falls short), paid as `ResolutionCostPaymentService.paidWith(cost, x)`, the X set on the entry (branch and reflexive ability read `XValue`). A life ransom records PAY_LIFE (`AmountThisWay.lifePaid()`).
- `SubjectResolutionService.apnapOpponents(gd, controllerId)` (U3c): the opponents in
  APNAP order, a new mutable list.
- `EachPlayerPaysAnyManaEffect(startingWithYou, PlayerSubject payers, Resource)` / `.byYou(Resource)` (`lifeExactly` went in U3c): Resource `MANA`, `X_MANA`, `ENERGY`, `LIFE`, "pay any amount" at resolution; records PAY_MANA / PAY_ENERGY / PAY_LIFE,
  read by `AmountThisWay.manaPaid()` / `energyPaid()` / `lifePaid()`.
- Static combat taxes: `CantAttackOrBlockUnlessPaysEffect(amount, cost, Side, attackerFilter, creatures)` / `.attacking(amount)` / `.blocking(amount,
  attackerFilter)` (unfiltered block cost once per blocker, filtered per matching attacker; CR 508.1h, 509.1d), `.paying(CostEffect, Side)` for a
  non-mana cost (`TapMultiplePermanentsCost`, `ReturnPermanentToHandCost`, `SacrificePermanentCost`) paid at declaration by `CombatCostPaymentService`,
  `.creaturesPaying(creatures, cost, Side)` for one a permanent imposes on every matching creature; `RequirePaymentToAttackEffect`
  / `RequirePaymentToBlockEffect` floated on players, `AmountsFixedWhenFloatedEffect.withAmountsFixed` (CR 608.2h), judged for the attacked
  player or planeswalker's controller (CR 506.2a, 508.5), `.includingAttacksOnBattles()`; `CombatTaxes`
  (`GameQueryService.combatTaxes()`) sums what attacking and blocking cost, for combat and the AI.
- Other costs: `PayLifeCost(DynamicAmount)` / `PayLifeCost.x()`, `PayEnergyCost(DynamicAmount)` / `.x()`, `fixedAmount()`
  (CR 601.2f, 602.2b); `AmountEvaluationService.evaluateCost` / `isUnpayableCost` (CR 903.4f); `GameQueryService.canPayLifeForCosts`
  (CR 119.8); `PutCounterOnControlledCreatureCost.blight(n)` / `.blightX()` (CR 701.68a, 701.68b); `EscalateCost` (`escalate`, `entwine`;
  CR 702.120a, 702.42a); `SacrificePermanentCost`'s count forms (`anyNumber` / `upTo`, `x`, `all`, `halfRoundedUp`: CR 107.3a, 118.3); `ExileCardFromHandCost.anyNumber` (a spell's optional hand exile with a per-card generic reduction, CR 601.2f; exact counts are activation costs); `ActivatedAbility.withMaximumXValue`; the source's own costs (`SacrificeSelfCost`, `ExileSelfCost`, `ReturnSelfToHandCost`, `ExileSelfFromGraveyardCost`) and the granting Equipment's (`SacrificeSourceEquipmentCost`, `ExileSourceEquipmentCost`) name a fixed object and stay apart from the payer-chosen per-verb costs (entry 16 P20); `PayZeroRatherThanAbilityCostEffect`
  (CR 118.9, 602.2b); `ModifyKeywordCostEffect`, `ModifyCostForTargetingEffect` (the one target-dependent modifier a permanent gives: spells and abilities that target [X], read by one `CastingCostService` reader for casting, activation and the preview), `ModifyOwnCastCostForTargetingEffect` (a spell's own "costs {N} less / more to cast if it targets [X]" over a cross-kind `TargetPredicate`), `ReduceActivatedAbilityCostEffect`
  (`ActivatedAbilityKind`), `IncreaseSpellCostEffect(predicate, n, PlayerSubject)` (floated on a player by `GrantStaticEffectToPlayerEffect`, a modifier is that player's: "spells they cast this turn cost {2} more" is SELF over `triggeringPlayer()`, Academy Loremaster), `ReduceCastCostForNextMatchingSpellEffect`
  (`.castBy(PlayerSubject)`: another player's next spell, measured from them; `.costingMore()`: an increase, CR 601.2f),
  `ReduceActivationCostEffect` / `IncreaseActivationCostEffect` (any `DynamicAmount`), `CostModificationScope.names(controller, player)`.

**Steps, choices and readers:**

- `ChooseCardEffect` (`oneOf`, `upTo`, `exactly` (a number or a `DynamicAmount`), `oneOfEach`, `atRandom`, `fromEachOwner()`, a chooser `.by(...)`,
  `.secretly()` ("secretly choose": the log names no chosen card, entry 54 6a; Nashi),
  `eachChooses(players)`: each of those players, in APNAP order, makes the choice among their own cards of the subject (hand,
  graveyard), all of it one CHOOSE step, so the next verb acts on all at once, CR 101.4; entry 16 C13; `eachChoosesADifferentOne(players)`:
  each among all the cards of a public or revealed zone, a card an earlier chooser chose no longer offered, `.startingWith(FirstChooser.
  NEXT_OPPONENT)` for "starting with the next opponent in turn order", Manifold Insights, Rejoin the Fight, entry 16 C47;
  `.withCardTypesAmongThemAtLeast(n)`: "any number of cards from your graveyard with four or more card types among them", an
  `upTo` answer short of n card types is asked again and nothing is asked when all the cards offered have fewer, Winter, entry 16
  C121; `oneOfEach` offers a card chosen for one quality again for the next, one card standing for each of its qualities as
  Cataclysm's ruling has it, so no quality some card has is left empty: Noxious Vapors' "chooses one card of each color", entry 16
  C123, Guided Passage, entry 55 2b) records CHOOSE over cards;
  "target player [verb]s a card from their graveyard" is `cardsInGraveyards(targetPlayer(), filter)` (it declares the target) with
  `.by(targetPlayerDeclaredElsewhere())`, "that player may ..." `upTo` 1, and "if they don't" `NotCondition(HappenedThisWay.exiled())`
  after the verb (Gravestorm, Web of Inertia; entry 16 C25);
  `ChoosePermanentsEffect` (`exactly`, `upTo`, `anyNumber`, `atRandom`, `chosenBy(player)`, `oneForEach`, `upToOneForEach`, `eachChoosesOne`, `eachChoosesOneOf` / `eachChoosesOneTheyDontControl` (`startingWith`, `eachMayChooseNone`, `offeringEachOnce`, `secretly`, `breakingTies` for "the one with the greatest …; if tied, that player chooses one"), `eachChooses` / `eachChoosesUpTo` / `eachChoosesAnyNumber` (`countedForEachChooser`: the number is counted for each player, "half the creatures they control"), `eachChoosesOneOfEach` / `eachChoosesUpToOneOfEach` (`offeringEachOnce`), `withTotalPowerAtMost`, `payingForEach` / `eachChoosesWhichToPayFor`, `forEachVote`, `toSacrifice()`, `toExile()`
  (only candidates the chooser could sacrifice, CR 608.2d, 701.21a; a `MayEffect` it leads isn't asked when none could be,
  `ChoosePermanentsEffectHandler.couldSacrificeAny`), `toBeSacrificedBy(player)` (another player chooses which of their
  permanents `player` sacrifices, "a land of an opponent's choice"), `upToOneForEachHost` (one choice per host, each candidate for one host only, each `StepOutcome.Choice` naming its
  host as `forId`, read by the attach verb's `eachChosenToItsHost()`: Reckless Crew, entry 16 C89), `upToOneOfThemForEach` (the
  controller's choice of up to one of the candidates for each player in APNAP order, a candidate for one player only, each
  `StepOutcome.Choice` naming its player as `forId`: "for each opponent, tap up to one untapped creature you control", Nihiloor),
  `thatCanBeAttachedTo` / `thatCanHost` / `thatCanHostOneOf` (a host an attachment is already on stays a
  candidate, CR 701.3b; "another permanent" is `except(candidates, targetDeclaredElsewhere())`, Glamer Spinners; "sacrifice it and
  attach this Aura to a creature you control" is the sacrifice step + `thatCanHost(aura)` + the attach verb, Breath of Fury, Nettlevine
  Blight, entry 16 C88),
  `keptApart()` (also records CHOOSE_APART, which the next CHOOSE step doesn't replace: two choices of one resolution read
  together, `thisWay(CHOOSE_APART)` the first and `thisWay(CHOOSE)` / `playersThisWay(CHOOSE)` the second; Risky Move,
  Lynde, Gilgamesh; entry 16 C39),
  `thatTheTriggeringSpellCouldTarget()`) over permanents; `ChoosePlayerEffect` (`opponent()`, `chosenBy(player)`) /
  `ChoosePlayerAtRandomEffect` (`playersThisWay(CHOOSE)`; `.thatCanHost(attachments)`: only the players they could be attached
  to, "attach this Aura to another one of your opponents chosen at random" + the attach verb's `toPlayer`, Maddening Hex); in a bespoke handler or completion, "an opponent" after an exile or reveal is
  `ChosenOpponentSupport.chooseThen` (a `ChosenOpponentFollowUp` record and its `ChosenOpponentContinuation`; CR 608.2d); `ChooseCardNameAtResolutionEffect` + `CardHasNameChosenThisResolutionPredicate` (`.by(chooser)` in a `forEachPlayer` run: "each player chooses a card name", every name kept by its chooser in the `NAME` step after the loop, `byItsOwner()` "the name they chose", Conundrum Sphinx);
  `ChooseDamageSourceEffect.any()` / `.youControl()` (CR 609.7a candidates); `ChooseOneAtRandomEffect`; `ChooseOneEffect.anOpponentChooses`
  (announced before priority, CR 700.2e; targets after the mode, CR 601.2c; `Subjects.modeChooser()`); `ChoosePermanentOnEnterEffect`;
  `SecretlyChooseNumberEffect` (several players each secretly choose a number, revealed together, CHOOSE_NUMBER;
  `AmountThisWay.numberYouChose()` / `highestNumberChosen()`, `Subjects.playersWithGreatest(kind)` / `playersWithLeast(kind)`);
  `ChooseOptionEffect` (each of several players chooses one of some options, CHOOSE_OPTION, `Subjects.playersWhoChose(option)`;
  `.counterKindOn(permanents)`: "choose a kind of counter on [permanents]", the options found as it resolves, "a counter of that
  kind" `CounterType.CHOSEN`); `ChooseCardEffect.Each.when(condition)`: a quality the game names as the step resolves ("for each
  card type among noncreature spells you've cast this turn", "for each of those colors").
- Step kinds beyond Design's list, each with its readers: TAP (`TapPermanentsEffect`), GOAD (`GoadTargetCreatureUntilNextTurnEffect.of`),
  UNATTACH (`UnattachEquipmentFromTargetPermanentsEffect`: what the Equipment came off, Akiri, Fearless Voyager),
  TURN_FACE_UP (`TurnSourceFaceUpEffect` over any `PermanentSubject`; "if you can't" is `NotCondition(HappenedThisWay.turnedFaceUp())`,
  Etrata, Deadly Fugitive; "return it face down, then turn it face up" names `returnedThisResolution()`, Yarus; entry 16 C82),
  SUSPECT (`SuspectEffect`, never prompting; one already suspected can't become suspected again and isn't counted, CR 701.60d:
  "you may suspect one of the other creatures. If you do, this creature is no longer suspected" is
  `MayEffect(SequenceEffect.of(ChoosePermanentsEffect.exactly(1, triggeringAll(), ..), SuspectEffect(thisWay(CHOOSE)),
  ConditionalEffect(HappenedThisWay.suspected(), UnsuspectEffect(source()))))`, Frantic Scapegoat, entry 54),
  SEARCH (`HappenedThisWay.searched()`, `toACard(SEARCH, filter)` (its amounts bound as judged: "if that card's mana value is less than or equal to the sacrificed artifact's" is `CardStatAmountPredicate.manaValueAtMost(sacrificedManaValue())`, Transmute Artifact), `AmountThisWay.searchedManaValue()`, `Subjects.foundThisWay()`), SEEK
  (`SeekLibraryEffect`), CONJURE (`ConjureCardsEffect`, the drafts; `toACard(CONJURE, filter)` judges a card conjured into a hand, library, graveyard or exile as it is there, "if it has mana value 3 or less, you may put it onto the battlefield", Viconia, Disciple of Rebirth), VOTE (`VoteEffect`, `VoteResult`, `VotesFor`, `VotesReceived`,
  `Subjects.mostVoted()` / `votedFor()` / `mostVotedCards()` / `playersWithNoVotes()`), BID (`BidLifeEffect`), ATTACH, FLIP
  (`FlipUntilLoseEffect`; a coin for each object or player, `.forEach` / `.headsOrTailsForEach` / `.eachFlips`, is one set flipped
  first and keeps each flip with what it was for, `StepOutcome.flips`, read by `Subjects.flippedFor(heads)` / `playersFlippedFor(heads)`:
  Fighting Chance, Rakdos the Showstopper, Mutalith Vortex Beast, Goblin Assassin; entry 16 C36), CAST (a `CastCardEffect` step records nothing as it begins and every spell cast while the entry resolves or
  waits mid-resolution adds to it, `SpellEvents`; "if you don't cast it" is `NotCondition(HappenedThisWay.cast())`, entry 16 C17), BEHOLD / COLLECT_EVIDENCE / FORAGE (the
  keyword actions `BeholdEffect`, `CollectEvidenceEffect`, `ForageEffect` record as their choice is answered, nothing when the player
  can't act; "you may [act]. If you do / When you do" is `MayEffect(action)` then `ConditionalEffect(HappenedThisWay.beheld() /
  collectedEvidence() / foraged(), rider)`, a "when you do" rider a `QueueReflexiveAbilityEffect`; evidence 0 counts; entry 16 C29), the
  look-and-choose `LookAtTopCardsEffect` (a CHOOSE step begun as nothing, the chosen cards recorded unasked or as its
  pick is answered: "if you didn't put a card into your hand this way" is `NotCondition(new HappenedThisWay(StepKind.CHOOSE))`, "if
  it's legendary" `HappenedThisWay.toACard(CHOOSE, filter)`; its exile forms an EXILE step for `AllowPlayCardsFromExileEffect` or
  `PutCounterOnExiledCardsEffect` over `cardsThisWay(EXILE)`; entry 16 C30), LOOK (`LookAtTopCardsOfTargetLibraryEffect.lookingAt`: the
  looked-at cards, still in their libraries and seen only by the looker, CR 701.20e; "you may put that card on the bottom of that
  player's library" is `ConditionalEffect(new HappenedThisWay(LOOK), MayEffect(PutCardsIntoLibraryEffect.onBottom(cardsThisWay(LOOK))))`,
  the log naming no card; Jace, the Mind Sculptor, Coral Fighters, Precognition), PUT_INTO_LIBRARY's `cardsThisWay` (a card
  `PutCardsIntoLibraryEffect` put into a library, while it is still there: "then they put it onto the battlefield" is
  `PutCardsOntoBattlefieldEffect(cardsThisWay(PUT_INTO_LIBRARY))`, The Grand Tour; entry 16 C85), PAY_ENERGY, PAY_LIFE, and MANIFEST (`PutCardsOntoBattlefieldEffect` `manifested()` or `cloaked()`, so manifest dread and the top-card forms too). `ProliferateEffect`
  is a PUT_COUNTERS step; `HappenedThisWay.toAPlayer(kind, PlayerRelation)`; "if two cards that share a card type are discarded
  this way" / "share all their card types were milled this way" is `HappenedThisWay.twoSharing(kind, SharedTypes.A_CARD_TYPE /
  ALL_CARD_TYPES)` over the step's cards (Rowdy Crew, Demonic Covenant; entry 16 C77); `AmountThisWay.milledManaValue()` (CR 701.17c),
  `chosenManaValue()`, `chosenToughness()`, `chosenPermanentsPower(CHOOSE | CHOOSE_APART)` (a permanent choice's permanents as
  they are now, negative kept; entry 47 12) (any card-recording step, MILL / CHOOSE / SEARCH / DISCARD / PUT_INTO_LIBRARY, reads
  POWER, TOUGHNESS and MANA_VALUE; a card put into a library from a graveyard as it was there, `putIntoLibraryPower()`, Dead
  Reckoning), `.greatest()` ("the greatest mana value among the milled cards", `greatestMilledManaValue()`, Heretic's Punishment;
  entry 16 C78), `revealedCards(filter)`, `revealedManaValue()`, `permanentsDealtDamage(filter)` ("for each creature dealt
  damage this way": the permanents a DEAL_DAMAGE step dealt damage to, Shellshock; entry 16 C80). A power, toughness or mana value compared with an amount
  ("toughness less than the exploited creature's toughness", "power less than the number of Islands you control") is
  `PermanentStatAmountPredicate`, bound once by its reader (`AmountEvaluationService.bindAmounts`; entry 16 C78).
- Amass (`AmassGoblinsEffect`, `.by(player)` for "its controller amasses") resolves as steps: the Army token, a CHOOSE
  step of one Army creature, the counters and the subtype; "the amassed Army" is `thisWay(CHOOSE)` after it (CR 701.47c,
  entry 16 C63).
- MILL finds each milled card in the public zone it went to, exile under a replacement included (CR 701.17c): "for each creature
  card milled this way" is `AmountThisWay.milledCards(filter)`, "put into a [your] graveyard this way" `milledIntoGraveyard(filter)`
  (`Stat.IN_GRAVEYARD`, only those now in a graveyard), and the cards themselves `cardsThisWay(MILL, filter)`, narrowed to those in a
  graveyard by `Subjects.inAGraveyard(...)`. `MillEffect` over several players mills them as one event (CR 101.4).
- DISCARD is counted per player (`StepOutcome.amountByPlayer`): `DiscardHandEffect` and `DiscardAnyNumberEffect` (`upTo(n)`,
  `matching(filter, label)`, `by(player)` / `upTo(amount, player)` for one other discarding player; its number is chosen by a rerun
  before any change) are earlier steps; "then draws that many" for each
  player is `AmountThisWay.discardedByYou()` under `DrawCardEffect.eachEvaluatedFor` / `CreateTokenEffect.forController(eachPlayer())`,
  "the greatest number of cards a player discarded this way" `AmountThisWay.greatestDiscardedByAPlayer()` (`Stat.MOST_BY_A_PLAYER`),
  "for each land card discarded this way" `AmountThisWay.discardedCards(filter)`, "that card's power" `AmountThisWay.discardedPower()`, "that card's mana value" `AmountThisWay.discardedManaValue()`,
  "for each card type among cards discarded this way" `CardTypesAmongCardsDiscardedThisWay` (each card wherever it went). Only an
  unfiltered `HappenedThisWay(DISCARD)` after a discard ("if you do") makes it a cost (CR 118.12); one filtered by card or player
  (`toAPlayer(DISCARD, SELF)`) leaves it an effect. "You may discard N. If you do" is `UnlessPaysEffect.youMayPay` with a discard
  cost (CR 118.3: no partial payment), never `MayEffect` + `DiscardEffect`. An amount's condition (`FixedIfCondition`) sees the card
  discarded or exiled as the cost as its triggering card, as `ConditionContext.forStackEntry` does.
- `NoteAmountEffect` (NOTE, `AmountThisWay.noted()`); `QueueReflexiveAbilityEffect` for "when you do" (CR 603.12),
  `.withEventValue(effect, amount)` fixes the reflexive ability's X, `.aboutDeclaredTarget(effect, TargetSpec)` makes the carrying
  ability declare the target and the reflexive one target nothing ("that permanent" is `Subjects.triggering()`: Behemoth of
  Vault 0), `.aboutPlayer(effect, PlayerSubject)` makes the player an earlier step named its triggering player ("another target creature
  that player controls" after `ChoosePlayerAtRandomEffect`, Strax), found as it is made; `.eachAbout(effect, PermanentSubject)`
  makes one ability per permanent the subject names (`thisWay(TAP)`), each one's own step, about its permanent (triggering
  permanent, as it is or last existed) and the player the CHOOSE step chose it for (triggering player): Nihiloor's rulings.
  A permanent that acts ("that creature deals damage equal to its power", Thorin) is the triggering permanent too, with
  `DealDamageEffect.byTriggeringPermanent()` (CR 608.2h): the ability's source stays its maker (CR 113.7).
  `.whenEnters(effect, PermanentSubject, eventValue)` is "when that permanent enters" about a permanent an earlier step put onto
  the battlefield (`returnedThisResolution()`): its source stays the resolving entry's (a spell's, CR 603.7d) and it is made only
  when that entry causes abilities to trigger, judged on the permanent as it exists (Torpor Orb, Hushbringer, Doorkeeper Thrull;
  Elesh Norn, Mother of Machines for an ability with a source permanent). Jailbreak: `AmountThisWay.returnedManaValue()` as event
  value, read by `CardManaValueAtMostEventValuePredicate`.
  Several target groups of a reflexive ability, some "up to one", are the card's own `target(...)` groups bound to the reflexive
  effect with `.bindEffect(effect)` (not to the carrying spell effect, so a spell doesn't choose them as it is cast): the made
  ability walks them group by group as it goes on the stack (CR 603.3d). Earth Rumble: `target(landYouControl()).addSpellEffect(
  earthbend)`, `addSpellEffect(new QueueReflexiveAbilityEffect(fight))`, `target(creatureYouControl(), 0, 1).bindEffect(fight)`,
  `target(creatureAnOpponentControls()).bindEffect(fight)` with `fight = new FightTargetsEffect(1, 2)`; a reflexive target among the
  cards an earlier step moved ("when you do, choose up to one target creature card exiled this way") is the effect's own
  `Subjects.targetExiledCard(filter)` with `CardThisWayPredicate(EXILE)` in the filter, judged against the step results the
  made ability carries as it goes on the stack and as it resolves: Espers to Magicite is `ExileCardsEffect(ALL_OPPONENTS)` +
  `ConditionalEffect(HappenedThisWay(EXILE), QueueReflexiveAbilityEffect.of(CreateTokenCopyOfCardEffect.of(
  targetExiledCard(creature + CardThisWayPredicate(EXILE)), artifact copy .except(onlyA(ARTIFACT))), true))`; `RepeatEffect(n, effect)` (`addingUp(n, kind, effect)`: the repetitions' steps add up to one; `forEachTarget(effect)`: "for each of them", each target `target()` in turn order, for every unbound step of its repetition, spliced-in ones too (a villainous choice faced by `controllerOf(target())`, its options on `target()` and "that player" `facingPlayer()`: Hunted by The Family); `youMayRepeat(effect, prompt, offeredWhile)`: asked after each repetition; `forEachPlayer(players, effect)`: "each player [does A and B]" with each player doing all of it before the next starts, one run per player in turn order from the active player, that player `triggeringPlayer()` in their run, each run reading only the steps before the loop and its own, and after the last run each step kind the runs recorded added up for the steps after it (Grave Sifter, Protection Racket; a name each player chose, Conundrum Sphinx; a cast each player is offered, Guff Rewrites History); `untilNoOne(kind, effect)`: "repeat this process until no one [does it]", again after each repetition whose `kind` step happened, the repetitions' steps added up (Plague of Vermin)); `SeparateIntoPilesEffect`;
  `TemptingOfferEffect.of` / `.offeredOnlyTo` (all decide, then act; CR 608.2d); `EachPlayerMayEffect.of` ("each player may", CR 101.4); `IntuitionEffect` (`.andGraveyard()`: one search over the library and graveyard, found cards revealed where they are, CR 701.20b); `RollTwoDiceChooseOneEffect` and
  `DiceRollService.rollDice` (CR 706.6).
- `EffectResolutionService.resolveNestedInCurrentResolution(gameData, nested)`: steps resolved inside whatever is resolving, without the
  stack; if they stop for an answer they resume first.

**Subjects and their resolution:**

- Permanent subjects beyond Design's list: `allTargets()`, `targetDeclaredElsewhere()`, `departedThisWay(kind)` (duplicated as last
  known), `paidAsCost()` (spell tap costs too; copies carry them, CR 707.10), `convokedThisSpell()`, `lastAttachedCreature()`
  (only where a ruling says so; plain `attached()` names nothing once the source left, CR 608.2h, 704.5m), `attachmentsOf(...)`,
  `blockersOf(blocked, filter)` ("creatures you control blocking that creature", entry 16 P14), `blockedBy(blockers, filter)`
  ("creatures blocked by target creature"; with `blockersOf` under `allOf`, "blocking or blocked by"), `attachedTo(attachments,
  filter)` ("the creature it was attached to", the attachment read as it last existed once it left; entry 16 C19),
  `triggeringAll()`, `granter()`, `flippedFor(heads)` (the permanents a flip for each object came up heads or tails for, entry 16 C36).
- Player subjects: `ownersOf(CardSubject)`, `acceptedPlayers()`, `playersWhoChose(option)`, `playersWithGreatest(kind)` / `playersWithLeast(kind)`, `playersFlippedFor(heads)`, `targetPlayerChosenAtRandom()`, `playersThisWay(kind, CardPredicate |
  PermanentPredicate)`, `matching(players, PlayerPredicate)`, `votedForAChoiceYouVotedFor(players)` / `votedForAChoiceYouDidNotVoteFor(players)` (over the
  ability's triggering vote, "whenever players finish voting": Erestor of the Council), `player(UUID)` (engine-built steps about a player an earlier part of
  the resolution fixed, entry 16 C2).
- Card subjects: `cardsOf(PermanentSubject)` and `sourceObjectCard()` (perpetual verbs; the same object only, CR 400.7;
  `cardsOf(target())` declares the target, for `PerpetuallyGrantCardCharacteristicsEffect` only),
  `triggeringCardsInHand()`, `triggeringCardsAsTheyLastExisted(filter)`, `cardsYouOwn(filter)`, `ownedBy(cards, owners)`,
  `topmostCardInYourLibrary(filter)`, `cardsInLibraries(players, filter)` (only for `ChooseCardEffect.atRandom`), `cardsOutsideTheGame`,
  `exiledWithSourceMatching(filter)` (a face-down card matches nothing, CR 406.3a), `exiledCardsAsYouSeeThem(players, filter)`
  (a face-down card the controller may look at judged by its face, CR 406.3; others still without characteristics; Dragon-Kami's Egg), `exiledWithSourceBy(link, filter)` (CR 607.2a,
  607.5), `exiledWithSourceUnlinked(filter)`, `exiledAsCost()`, `targetGraveyardCards(filter, scope, n)` (non-target; the card's target
  group declares them: a spell's cast path and an activated ability's activation path read the subject, a trigger's
  target group of graveyard cards is its graveyard target, The Moonbase; an activated ability declares them with
  `List.of(new GraveyardCardPredicateTargetFilter(filter, scope))`, min 0, max n, Bow of Nylea; entry 16 C80; `xTargetCardsFromTargetPlayersGraveyard(filter)`:
  exactly X in the graveyard of the player another step's `targetPlayer()` targets, asked by the cast path, Suffer the Past's
  `ExileCardsEffect.cards(...)` + life over `AmountThisWay(EXILE)`, entry 16 C82), `cardsInGraveyards(players, filter)`; `sourceCard()` in exile is checked against its exile stay.
- `SubjectResolutionService` helpers: `namesPlayer` (judges `controllerOf(attached())`, `ownerOf(source())`, `controllerOf(source())`,
  `activePlayer()`, `except(...)`), `namedCards` (static card subjects), `namesExiledCard`, `cardsToDuplicate` (last known, CR 608.2h),
  `spellOnStack`, `damageSourceIds`, `cardTypes` / `creatureTypes` (live or last known), `bindChosenValues` (chosen type, card type,
  player, parity, spell colour into a rule's filter as it registers, CR 608.2h, 611.2c), `bindResolutionFilter`, `bindPermanentSubjects`,
  `lastingRule`, `setFilterMatches`; `AmountEvaluationService.bindAmounts` / `bindTriggeringSpellManaValue` /
  `bindTriggeringSpellCardTypes`; `StaticEffectSupport.namesOnBattlefieldOf`.
- Targets: `TargetSpec.chosenAtRandom` / `atRandom()` (fires "becomes the target" and crime, CR 601.2c, 603.3d, 700.13);
  `StackEntry.targetsForGroup` (an activated ability's groups are positional); `ValidTargetService.permanentIdsSpellCouldTarget`.

**Movers, library, casting:**

- Movers over card subjects: `PutCardsOntoBattlefieldEffect` (`underControlOf`, `manifested()`, `cloaked()` (CR 701.58a, from any zone, from a library one at a time, CR 701.58e;
  entry 54 1a), `attachedTo(host)`, face down, entering
  effects, `exiledIfItLeaves()` for "it gains 'if it would leave the battlefield, exile it instead'", entry 16 C25), `PutCardsIntoHandEffect`, `PutCardsIntoLibraryEffect` (`shuffledIn`, `alwaysShuffling`, `onBottomInRandomOrder`; each library
  shuffled once, CR 701.24c, 701.24d), `ShuffleTargetPermanentIntoLibraryEffect.of(subject)` (over `ownedBy(players, filter)` every one of
  those players shuffles, CR 701.24d; "each player who shuffled a nontoken creature into their library this way" is
  `ownersOf(cardsThisWay(SHUFFLE_INTO_LIBRARY))`, a token's card reaching none, entry 47 8: Collision of Realms), `ReturnToHandEffect.chosen(...)`,
  `ExileCardFromHandEffect`, `ExileCardsWithSameNameEffect`, `ExileCardAtRandomEffect` / 
  `ExileCardsFromTopUntilEffect` (`.withSource()`, CR 607.2a), `ExileTargetPermanentEffect` (`.withSource([link])`,
  `.imprintedOnSource()`, `.faceDown()`), `ExileCardsEffect.cards(...)` (`.imprintingOnSource()`),
  `ExileTargetSpellEffect` (`.triggeringSpellWithSource()`), `ExileTopCardOfOwnLibraryEffect.exiledFaceDown()` (`.exiledBy(p)`, `.lookedAtByExiler()`), `RevealCardsFromTopUntilEffect`,
  `RevealCardsFromHandEffect`, `RevealTopCardOfLibraryEffect` (shown to every player, CR 701.20a; `.wholeLibrary(p)` reveals all of it, the cards staying where they are, CR 701.20b), `DiscardCardsEffect`,
  `DiscardEffect.matching` / `.eachEvaluatedFor`, `DiscardHandEffectHandler.discardHand` (the one discard-hand primitive),
  `PutCardsOntoBattlefieldEffect` (of cards in a graveyard; records `returnedThisResolution()`).
- Planar deck (entry 16 C4): `RevealCardsFromTopUntilEffect.ofPlanarDeck(planeCard, n)` / `.topOfPlanarDeck(n)` record the planar
  deck's cards as REVEAL, still in it (command zone, CR 901.4; `SubjectResolutionService` locates them there); then
  `ChooseCardEffect`, `PutCardsIntoLibraryEffect` (back into the planar deck), `PlaneswalkEffect.to` / `.toWithoutDeparting` and
  `ChaosEnsuesEffect.on` (CR 311.7) over `revealedThisWay([filter])`. `agent-docs/PLANECHASE.md` has the rest.
- Library: `SearchLibraryEffect` (`KEEP_IN_LIBRARY`, `EXILE_IMPRINT`, `REVEAL_ONLY`, `.withTotalManaValueAtMost`, `.sharingLandType`; one search in several parts: `.withOthersTo`,
  `.withFirstTo`, `.andFor`, `sameNameAsEach`, `.inLibraryAndGraveyard()`), `SearchTargetLibraryEffect` (`sameNameAsEach`),
  `SearchLibraryEffect` with several `searchedBy` players (`mayChooseToSearch()`, `oneForEach()`), `SearchLibraryEffect.andOrIn`,
  `PlayerCanSearchTheirLibraryPredicate` / `LibrarySearchRestrictions.find`; `SeekLibraryEffect`
  (`.fromAmongTop(n)`, `.by(seeker)`), `SeekCardsToHandEffect.alsoSought`; `SurveilEffect` (records the cards kept on top as PUT_INTO_LIBRARY as its choice
  is answered: "for each card you put on top of your library" is `AmountThisWay(PUT_INTO_LIBRARY)`), `ScryEffect` (the library's owner
  arranges it by default, `LibraryDecisionMaker.CONTROLLER` gives it to the controller; `ScryEffect.fateseal(n, opponent)` is "fateseal N",
  CR 701.29a: after `ChoosePlayerEffect.opponent()` over `playersThisWay(CHOOSE)`, the controller arranges that opponent's library, no
  scry triggers; Spin into Myth, Mesmeric Sliver), `LookAtTopCardMayRevealMatchingToHandEffect`,
  `LookAtTopCardMayPutMatchingOntoBattlefieldEffect`, `LookAtTopCardsOfTargetLibraryEffect.lookingAt`,
  `LookAtTopCardsDistributeEffect.oneEach(destinations...)` (one looked-at card into each destination in one prompt, the first
  destinations taking a short library's cards; an `EXILE` destination an EXILE step: Telling Time, Moment of Truth, Expressive Iteration).
- Casting now: `CastCardsWithoutPayingManaCostEffect` (`anyNumber`, `upTo`, `withTotalManaValueAtMost`; one ordered choice, CR 608.2g;
  one spell from among cards looked at or revealed in a library chosen in the search window and cast from there,
  `.askedInSearchWindow(prompt)` the same for a card exiled from one, `SearchWindowCastSupport`;
  one spell from among one offered card asked as a may instead, cast through the same queue: rebound's delayed ability is
  `upTo(1, cardsThisWay(EXILE))` over the spell's card bound to its exile stay, `DelayedExiledCardReturns.rebound`, CR 702.88a;
  with graveyard or hand cards among those named, one spell at a time over graveyard, hand and exile in one choice group, a total
  limit checked as each is cast against what the spells already cast left, the split half judged as cast, CR 709.3a; a face over X
  never offered, an Adventure alone fitting cast as it, CR 716.3a: Ryan Sinclair; `ofSpellsMatching` and `eachWithManaValueAtMost`
  limit each spell by the face or half cast: Epic Experiment; `.exilingInsteadOfGraveyard()` for a graveyard or hand cast, CR
  614.1a; "from your graveyard and/or hand" is `Subjects.allOf(cardsInYourGraveyard(f), cardsInYourHand(f))`: Invoke Calamity;
  a card in another player's hand is cast from that hand by the controller: "target opponent chooses X cards from their hand.
  Look at those cards. You may cast a spell from among them" is `ChooseCardEffect.exactly(cardsInHands(targetPlayer(), null), X,
  ...).by(targetPlayerDeclaredElsewhere())` + `RevealCardsFromHandEffect.cards(..., cardsThisWay(CHOOSE)).seenOnlyBy(you())` +
  `upTo(1, cardsThisWay(CHOOSE))`: Extract Brain),
  `CastCardEffect.of(CardSubject[, filter])` (the filter judges the card; `.ifTheSpellMatchesFilter()`: it judges the face or split
  half a card named in exile is cast as, "if the spell's mana value is …", Solstice Revelations; `.ifCast`; `.copyingEach(n)`: each spell cast from a graveyard this way copied
  once every cast is made, Finale of Promise; `.offeringEach()`: each named card its own "may", Diluvian Primordial;
  "cast target instant or sorcery card from a graveyard" is `.of(targetCard(instantOrSorcery(), scope))`, entry 16 C63; free, a card in exile too, or one still revealed in a library, cast from
  there with the resolution resuming after it, CR 701.20b, 608.2g: `RevealCardsFromTopUntilEffect` + `.of(revealedThisWay(p))` +
  `PutCardsIntoLibraryEffect.onBottomInRandomOrder(revealedThisWay())`, entry 16 C9; `.play(cards)`, entry 16 C64: "you may play that
  card", a land in a library played as the caster's land play only on their turn with a land play left (CR 305.2a, 305.3), Djinn of
  Wishes = `RevealTopCardOfLibraryEffect` + `.play(revealedThisWay()).withoutPayingItsManaCost()` +
  `ExileCardsEffect.cards(revealedThisWay())`; `.castBy`; "each player may cast the nonland card they exiled" (entry 47 6) is
  `RepeatEffect.forEachPlayer(ownersOf(cards), .of(ownedBy(cards, triggeringPlayer())).castBy(triggeringPlayer()))`, each player
  offered their own card in turn order from the active player (CR 101.4), each spell cast on top of the last (CR 608.2g), after
  every player's exile; "each player who controlled one of those permanents" after a shuffle is
  `controllerOf(departedThisWay(SHUFFLE_INTO_LIBRARY))` (Guff Rewrites History); entry 16 C66: `.exilingInsteadOfGraveyard()` on a free cast of a card
  in exile (CR 614.1a, Storm of Memories, Power Pack) and `.payingLifeEqualToManaValue()`, a card in exile cast now for life rather
  than its mana cost (CR 118.9, 119.4, Bismuth Mindrender); `.byPayingRatherThanManaCost(n)`: a card still revealed in a library, in
  exile, in a graveyard or in a hand cast for {n} rather than its mana cost, its cost changes applied (CR 118.9, 601.2f), Jadzi = `RevealTopCardOfLibraryEffect` +
  `.of(revealedThisWay(nonland)).byPayingRatherThanManaCost(1)` + `PutCardsOntoBattlefieldEffect(revealedThisWay(land))`; `.ifNotCast(X)`, entry 16 C10: "you may
  cast it. If you don't, X" over an exiled card, offered for its mana cost (CR 601.2h, 608.2g), X put next when nothing was cast, a
  land, a decline, no legal target or an unpaid cost: `ExileTopCardOfOwnLibraryEffect.of(p)` + `.of(cardsThisWay(EXILE)).ifNotCast(X)`,
  Chandra, Torch of Defiance and Vaan, Street Thief; `ExileResolutionCastSupport` answers it, the caster announcing face, modes, kicker, X and targets as `CastSessionService` asks; entry 16 C17: any cast records CAST,
  so "if you don't cast it" after a library cast is `ConditionalEffect(NotCondition(HappenedThisWay.cast()), X)`, Yennett; "up to two
  … from among them" is a second offer, in a `ConditionalEffect` for spell mastery, the caster choosing the order, CR 608.2g, Talent of the
  Telepath, whose rest go to the graveyard by `PutCardsIntoGraveyardEffect(revealedThisWay())`), `CastCardWithoutPayingManaCostIfAbleEffect`,
  `MayCastAnySpellFromHandWithoutPayingManaCostEffect` (`anyNumber`, `upTo`, `orElse`),
  `CopyImprintedCardAndMayCastCopyEffect.of(cards)` (`.castingUpTo`, `.castingAnyNumber`, `.castingIfAble`, `.castBy`, `.costingLess`; a copy
  created in and cast from its card's zone, CR 707.12). "You may cast any number of spells from
  among them" is `CastCardsWithoutPayingManaCostEffect` over the cards, usually cardsThisWay(EXILE) after an exile step (`.playingLandsToo()`, CR 305.2,
  305.3): it casts them in rounds, each the same effect put next in the resolution, so its progress is on the resolving entry. An
  adventurer card whose Adventure alone fits is cast as it, one whose faces both fit as the face its caster chooses (CR 716.3,
  716.3a); a modal double-faced card only as the faces that fit, its back face counting its own mana value (CR 712.8c).

**Permissions, restrictions and grants:**

- `AllowPlayCardsFromExileEffect` over a `CardSubject` (`thisTurn`, `untilEndOfYourNextTurn`, `whileExiled`, `whileYouControlSource`, `whileSourceRemains`,
  `untilYourNextEndStep`, `untilYourNextTurn`, `alsoCardsExiledLaterThisTurn()` (CR 611.2c); `playableByOwner()` (the owner's
  clock), `playableByEachOwnerOnYourClock()` (the owner holds it, the duration counts your turns: Rocco, Memory Vessel, entry 16
  C31), `mayOnlyCast()` (no land card, save to cast its Adventure), `playableOnlyIf`, `withAnyManaType` / `withManaAsThoughAnyColor`, `withoutPayingManaCost`,
  `exilingInsteadOfGraveyard`, `withPlayLimit(n)` for "you may play one of those cards": the granted permissions are one
  quota group, a play through another permission using none; `alsoFromGraveyard()` for "mill a card. You may play that card this turn" and, with `mayOnlyCast()`, for "until end of turn,
  you may cast a spell from among those cards" of milled cards, a card found in a graveyard getting a this-turn cast permission
  sharing the quota, CR 701.17c: Locke's Mug, entry 16 C81). "Those cards" of two exiles ("exile it. If you do, exile the top
  card of your library", Flameskull) is one EXILE result: `RepeatEffect.addingUp(new Fixed(1), EXILE, SequenceEffect.of(...))`; `ExileTopCardMayPlayThisTurnEffect` (`fromLibraryOf`, `until`, `playableBy`, `choosingOne`, `upTo`,
  `mayOnlyCast`); `PlayFromAmongExiledCardsEffect`; `AllowCastFromTopOfLibraryEffect` (CR 118.9), `AllowCastMatchingCardsFromGraveyardThisTurnEffect`,
  `AllowCastTargetCardFromGraveyardThisTurnEffect` (CR 716.3); `SpendAnyManaTypeToCastEffect`, `SpendManaAsAnyColorEffect`,
  `SpendManaAsAnyColorForActivatedAbilitiesEffect`.
- `PlayerRestrictionEffect(players, PlayerRestriction, duration)` (`PlayerRestriction.castingSpells()`, `castingNoncreatureSpells()`,
  `castingSpellsMatching`, `playingCardsFrom`, `activatingAbilities()` / `activatingAbilitiesOf(types…)`, `activatingNonManaAbilities()`,
  `activatingNonManaNonLoyaltyAbilities()`), stored in
  `GameData.restrictionsOnPlayer`; static locks `PlayersCantCastSpellsFromZonesEffect`, `OpponentsCantCastOrActivateDuringYourTurnEffect`,
  `OpponentsCantCastSpellsMatchingPredicateEffect`, `CantSearchLibrariesEffect`, `PlayersCantPayLifeEffect`; readers
  `GameQueryService.isPlayerRestricted`, `findRestriction`, `checkAbilityLock`, `checkNonManaAbilityLock`, `isHeldToSorceryTiming`;
  a static lock over `enchantedPlayer()` (`OpponentsCantCastOrActivateDuringYourTurnEffect.activating`) follows its Aura; conditions `StackIsEmpty`,
  `TargetPlayerCouldCastSorcery` (CR 307.5), `TargetPlayerMatches(PlayerPredicate)`.
- `GrantStaticEffectToPlayerEffect` (`untilEndOfTurn`, `untilYourNextTurn`, `untilPlaneswalk`, `PERMANENT`, `WHILE_SOURCE_REMAINS`:
  nothing begins if the source left, CR 611.2b): a resolution's "until …, you [rule]" floats the rule's static record on the player, its
  reader asking for the floating copy beside the battlefield (`hasFloatingEffectOnPlayer`). Several rules are several grants; a floated
  `GrantEscapeToGraveyardCardsEffect` reaches only the matching cards in that player's graveyard as it begins (CR 611.2c; run PO). Floated rules include the damage doublers and
  plus-N, `SkipDrawStepEffect`, `PlayWithHandsRevealedEffect`, `MayPayLifeForColorlessManaEffect` (Channel, entry 16 C101), `ProtectionFromPlayersEffect`, `IgnoreOpponentHexproofEffect`,
  `PlayerHasProtectionEffect`, `EnterPermanentsOfTypesTappedEffect`, `ReplaceDamageAboveThresholdEffect`, the library-top permissions
  (`CastingPermissionService.libraryTopGrants`). A floated `PlayersFixedWhenFloatedEffect` (the library-top permissions'
  `fromLibrariesOf(owners)`) has each player subject that reads the entry fixed to `Subjects.player(id)` as it begins: "you may play
  the top card of their library" over a target opponent (Xanathar); `SubjectResolutionService.namesPlayer` judges `player(id)` and
  `allOf` of them.
- Next-spell riders: `GrantFlashToNextMatchingSpellEffect`, `GrantFreeCastForNextMatchingSpellEffect`, `EmpowerNextCreatureSpellThisTurnEffect`,
  `GrantAbilityToNextSpellThisTurnEffect`, judged by `DurationClock.waitsForSpell`.
- Perpetual verbs over card subjects, each with one store keyed by the physical card id: `PerpetuallyGrantAbilitiesEffect`
  (`PerpetualChanges.abilities`; a graveyard ability with `AbilityZones.GRAVEYARD`, never seeded onto a permanent), `PerpetuallyChangeCastCostEffect`
  / `PerpetualCardCastCostSupport`, `PerpetuallyBoostCardEffect.toCards`, `PerpetuallyGrantAlternateCastEffect` (`PerpetualChanges.alternateCasts`),
  `PerpetuallyGrantAnyColorManaToCastEffect`, `PerpetuallyGrantOffspringEffect` (a kicker read through `GameData.kickerOf`, or a
  one-payment `RepeatableAdditionalManaCost` once the card has one), `GameData.grantPerpetualKeywords`; `GrantGraveyardAbilityToCardsEffect` (`PerCard`, scavenge
  included), `GrantSupertypeEffect` (`(T, attached())` for "enchanted permanent is"). "It perpetually loses this ability" is
  `RemovePerpetualTriggeredAbilityEffect` (a grant of the source object; `printedAbilityOf(cards, …)` a printed one, written to
  `PerpetualChanges.lostTriggeredEffects`, which `TriggerIndex` reads). "This card perpetually gets" is
  `PerpetuallyBoostCardEffect.toThisCard(…)` or `.toCards(sourceObjectCard(), …)`, a layer-7c modifier in every zone (run PO). "This creature
  perpetually gains [keyword]" is `PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(sourceObjectCard(), …)`, "this card perpetually
  gains "[static ability]"" `PerpetuallyGrantAbilitiesEffect(sourceObjectCard(), List.of(StaticAbility.of(…)))` (the entry path
  reads a granted `EntersTappedEffect` or `EnterWithCountersEffect` off the physical card as it reads a printed one); a handler with a
  permanent in hand writes its physical card's store (`grantPerpetualAbility`, `PerpetuallyBecomeCreatureEffectHandler.become`), never a
  runtime copy that a copy would copy (CR 707.2).

**Damage, prevention, redirection:**

- Player damage is `DealDamageEffect.to(PlayerSubject, …)` (run Damage P; Typhoon's "equal to the number of [X] that player controls" is
  `eachEvaluatedFor(PermanentCount(filter, CONTROLLER), eachOpponent())`); another permanent dealing damage is the rider
  `DealDamageEffect.dealtBy(dealers)` (`bite`, `targetCreatureToItself`, `toEachOther`; run Damage R; "it deals" after "return it"
  `dealtBy(returnedThisResolutionOrSource())`, the returned permanent else the source as it last existed); fight is `FightEffect.fightsTarget(fighter)` (`FightSupport.fight`; fighter `source()`, `triggeringOrSource()`, `attachedCreature()`, `returnedThisResolution()`);
  "each of them fights a different one of those" is `EachFightsADifferentOneEffect(fighters, opponents)` (the controller pairs
  them, every fight at once through `FightSupport.fightTogether`: Ezuri's Predation).
- `PreventDamageEffect` (static, or of a spell or ability: `to(...)`, `toYou()`, `toYouAnd(...)`, `toEveryone()`, `fromSpells()`,
  `fromInstantAndSorcerySpells()`, `fromSourcesOfChosenColor()`, `from(filter)`, `by(sources)`, `dealtBy(sources)`, `byChosenSource()`
  after `ChooseDamageSourceEffect`, `preventing(amount)`, `preventingNext(amount)` for each recipient, `preventingNextInTotal(amount)`,
  `onlyNextTime()`, `lasting(duration)`). "If damage is prevented this way" is `andThen(...)`: effects read `EventValue` (the amount), or a
  `PreventionRider` (`of` once for the event, `forEachRecipient` / `forEachSource` with `Subjects.triggering()` / `triggeringPlayer()`,
  `countingUnpreventable()` for "prevent that damage and", CR 615.12, `atNextEndStep()`, `ifFrom(filter)`, `mayDo(...)`). "Instead" is no
  prevention: `DamagePutsCountersInsteadEffect`, `DamageRemovesCountersInsteadEffect`. Doubling: `DoubleNextDamageEffect`. Off:
  `DamageCantBePreventedEffect` (`GameQueryService.isDamagePreventable`).
- Redirects ("... is dealt to [Y] instead", CR 614.9): `RedirectDamageEffect`, static or of a spell or ability: the destination
  `to(permanent)`, `to(player)`, `toAnyTarget()`, `toItsController()`, then the damage as for a prevention (`dealtTo(...)`, `by(dealers)`,
  `byChosenSource()`, `fromInstantAndSorcerySpells()`, `fromSpells(filter)`, `combatOnly()`), then how much (`next(n)` in total,
  `onlyNextTime()`, else all) and `lasting(duration)`. "Prevent that damage. [Source] deals that much damage to [Y]" is a
  `PreventDamageEffect` with a rider: that damage has another source. Redirections a player may use, or that always go to the permanent
  itself, are `RedirectPlayerDamageToSelfEffect` and `RedirectAllCreatureDamageToControllerEffect`. "A source of your choice" is
  `ChooseDamageSourceEffect` then the verb reading `thisWay(CHOOSE)`: `RedirectDamageEffect` and `PreventDamageEffect`
  (`byChosenSource()`, or `andPrevent(...)` on the choice), `DoubleNextDamageEffect`, `EyeForAnEyeEffect`.
- Multipliers and plus-N: `DoubleDamageFromCreaturesEffect.fromSourcesYouControl` / `.onlyDoubling(DamageScope)`,
  `DoubleDamageToOpponentsAndTheirPermanentsEffect`, `DoubleControllerDamageEffect`,
  `AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect`, read by `DamageModifiers.getAdditionalDamageBonuses` (one option per
  instance); `GameQueryService.asDamageSourcePredicate` (Ghostly Flame, CR 609.7b). A resolved "[sources] deal double / triple
  [combat] damage to [recipients]" is `MultiplyDamageFromSourcesEffect` (`doubling`, `multiplying`, `.combatDamageOnly()`,
  `.onlyTo(players, permanents)`, `.untilYourNextTurn()`): a floating rule, never an ability grant (CR 611.2c), fixed on each target
  for `target()` sources, judged as the damage is dealt for a `controlledBy` set, "you" its controller (Overblaze, Blind Fury, Jeska).

**Counters:**

- `AddOnePlusOneCountersEffect` (every static counter-placement replacement; a placement naming no placer is put by the affected
  controller; CR 614.12; `CounterCause` says whether an effect, a cost, combat damage or a turn-based action puts them, for
  `.byAnEffect()`, CR 614.16) judged by `CounterReplacements.placementReplacementApplies` / `placementAffects`
  (`GameQueryService.counterReplacements()`); `GameQueryService.entersWithCardType`
  (CR 614.12); `ControlledPermanentsEnterWithAdditionalCountersByAmountEffect.ofEnteringPermanent`.
- Moves and removals among several: `MoveCounterFromSourceToTargetCreatureEffect` (`move`, `all`, `anyNumber`; CR 122.5 per kind;
  `PermanentCounterSupport.moveCounters`), `RemoveUpToCountersFromAllPermanentsEffect` (`anyNumber`, `exactly`, `matchingTarget`,
  `orFromPlayers`; one how-many prompt, `ChoiceContext.MoveCountersAmountChoice`), `RemoveAllCountersFromTargetPermanentEffect`
  (`fromPlayers`, `fromPermanentsAndPlayers`), `RemoveCountersFromExiledCardsEffect`, `PutCounterOnExiledCardsEffect` (any subject, a
  `targetExiledCard` one too; `timeCountersGainingSuspend(cards, n)`: "if it doesn't have suspend, it gains suspend", Soovril),
  `DoubleCountersOnTargetPermanentEffect`,
  `AddAnotherCounterOfChosenTypeToTargetEffect`, `AdjustChosenCounterOnTargetEffect`.
- Stores: `GameData.exiledCardCounters` (every kind but time is forgotten as the card leaves exile; `GameData.isSuspended`, CR 702.62b),
  `PlayerCounterType` + `GameData.playerCounterCount` / `removePlayerCounters`; `CantGetCountersEffect`, `CantHaveCountersEffect`.
- Giving a player counters: an effect that resolves calls
  `SimultaneousCounterSupport.put` (`putOn` for one kind on one permanent, `putOnThen` when a keyword action such as evolve
  happens only if any were put), which also lets the affected player order the replacements: the counters may be put only with
  the answer, so nothing after the call in the handler may read them. An effect that goes on with the counters put calls
  `putThenGoOn` and does the rest in `GoesOnAfterCounters.goOnAfterCounters`, a following step (`AfterCountersPutEffect`) that
  has how many each permanent and player really got; one that asks a player for each of several placements puts each with
  `putOnBeforeNextChoice` (`AfterPlannedCounters.NextCounterChoice`, resumed by `CounterChoiceContinuation.askNext`); one that
  repeats itself, or whose later instruction only needs the counters to be there, inserts that as a step
  (`StackEntry.insertEffectsToResolve`). A cost that puts player counters asks
  `CounterReplacements.playerCantGetCounters` and `replacePlayerCounters(gameData, player, kind, amount, placer)`. "You get" is put by
  the effect's controller, proliferate's by the proliferating player, a ransom's by its payer (CR 118.12a).

**Copies, tokens, conjures:**

- `BecomeCopyOfSubjectEffect` (`of(target())`, card targets, `.by(copier)`, `.lasting(...)`, `.except(CopyExceptions)`: copiable-value
  exceptions, CR 707.9a, 707.9b, 707.9c (`keepingColor()`), 707.9d, 205.1a, 205.3d, `notLegendary()`; entry 16 C57 folded every
  become-a-copy record onto it, the optional ones as a `MayEffect` around it); `PermanentCopierService.copiableCard` / `lastKnownCopiableCard` (a departed
  permanent's copiable values from its departure snapshot, CR 707.2, 608.2h); `of(cardsOf(triggeringSpell()))` copies "that spell" as it
  is or last was on the stack (`SubjectResolutionService.cardsToDuplicate`, CR 608.2h); `CopyCreatureCardInGraveyardOnEnterEffect`.
- `CreateTokenCopyOfTargetPermanentEffect` (`forController(PlayerSubject)`, CR 111.2; `of(departedThisWay(kind))`; `sourceCopy()`
  for the effect's own source, as it last existed or as the source card). What differs from the copied values is its
  `CopyExceptions` (CR 707.9), what happens to the tokens its `TokenInstructions`, which `CreateTokenEffect` shares; see
  `EFFECTS_INDEX.md`. (`withBasePowerToughness(DynamicAmount, DynamicAmount)`
  measured as it resolves, Saw in Half; `.alsoACreatureOfTypes(...)` / `.alsoColorless()` "it's a colorless Eldrazi creature",
  its other types and subtypes gone (CR 205.1a) and abilities defining what it sets not copied (CR 707.9d), Benthic Anomaly
  with `AmountThisWay.chosenPermanentsPower(CHOOSE_APART)`, entry 47 12; a permanent this resolution exiled, destroyed or returned is copied from its
  departure snapshot as it last existed, so "exile/return target X. Create a token that's a copy of it" is the verb then
  the copy on the same target, entry 16 C41; a linked copy is `CreateTokenLinkedToCardsExiledThisWayEffect(copy)`, Hofri),
  `CreateTokenCopyOfCardEffect.of` (its options' `forController(players)` names who creates a copy of a fixed card too:
  "its controller creates a Mana Confluence token", entry 16 C74), `AddTokenCreationEffect` and `TokenCreationReplacementSupport.withEventModifiers` (CR 506.3);
  `CreateTokenEffect` investigate N times is N events (CR 701.16a).
  `CreateTokenCopyOfTargetPermanentEffectHandler.replaceFirstTokenCreation(gd, entry, amount)` (run T1): the Esix / Mirrormind Crown /
  Moonlit Meditation offer for a token copy, parked and answered on the re-run (target and source copies). The substitutes keep the
  replaced creation's instructions, not its copy exceptions: `SubstituteTokenInstructions` (built from
  `CreateTokenCopyOfTargetPermanentEffect.instructionsOnly()`, plus a named attack target and a follow-up) through
  `replaceFirstTokenCreation(gd, entry, amount, creatorId, instructions)` and `TokenCopySupport.createSubstituteTokenCopies`.
- `CopyTriggeringSpellEffect` (`copiedBy`, `mayBeCopiedBy`, `targetingEach`), `CopySpellOrAbilityEffect` (`target()` / `target(filter)` /
  `triggering()`, `withCopies`, `copiedBy`, `withoutNewTargetChoice`, the copied spell's colour / token / haste / supertype exceptions),
  `CopyControllerActivatedAbilityEffectHandler.copy` (the one ability copier), `RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn`.
- `ConjureCardsEffect` + `ConjureDestination` (`atRandomFrom`, `duplicatesOfRandomLibraryCards(PlayerDirection seat, dest)` ("a duplicate of each of [N, `.times(n)`] random cards from the library of the player to their right": different cards, as many as the library has, CR 609.3; the library is read for each conjurer, `null` seat for the conjurer's own; Juggle the Performance), `atRandomWithEachManaValueUpTo(type, highest, dest)` (one such pick for each mana value from 1; Ornate Imitations), `atRandomWithManaValue(type, manaValue, dest)` (a random implemented card
  of that type and mana value, entry 54 1a; "that creature gains haste. Exile it at the beginning of the next end step"
  is `GrantKeywordEffect(HASTE, createdThisResolution(), PERMANENT)` + `ScheduleCreatedPermanentsEffect(EXILE_AT_END_STEP)`
  after it: Cosmic Sovereign), `duplicateOf`, `secretDuplicateOf` (of a secret choice, into a hand or library, named in no
  line; entry 54 6a), `named`, `eachOf(printings)`, `of(List<EachOf.Printing>)`,
  `intoHand()`, `intoLibrary()`, `ontoBattlefield()` / `ontoBattlefieldTapped()`, `.into(players)`, `.conjuredBy(players)` (`controllerOf(triggering())`: Thendar), `.times`,
  `.withCounters(counter, n)` (onto the battlefield with counters, an `EnteringAs` given as each enters, CR 122.6; Volatile Orbit) and `.drafted()`
  (drafted, not conjured: no conjured card, no conjure event, and a drafted card into a hidden zone is not named in the log; Brood Astronomer, Eumidian Lifeseed into hand, entry 54 6e), both entry 54 3c, the step `DraftFromSpellbookEffect`'s named options
  build for the chosen card; run J:
  onto the battlefield one entry batch from `OUTSIDE_GAME`, one conjure event, CONJURE + `createdThisResolution()` as each enters);
  `duplicateOf(subject, ontoBattlefield())` with "the duplicate perpetually has base power and toughness N/M" as
  `PerpetuallySetSourceBasePowerToughnessEffect(n, m, createdThisResolution())` (P13); `DraftCardFromSpellbookEffect` (`.times(n)`).
  A duplicate of a card chosen from outside the game (`ChooseCardEffect` over `cardsOutsideTheGame`, unrevealed) is logged
  as "a card" like one of a hand card (entry 54 5c: Grizzled Huntmaster, `ExileCardFromHandEffect.upToOne` +
  `ExileCardsWithSameNameEffect.anyNumber(cardsThisWay(EXILE)).searching(you(), HAND, LIBRARY)` + that choice +
  `duplicateOf(cardsThisWay(CHOOSE), intoHand()).times(Sum(exiledFromHand(), Fixed(1)))`).

**Delayed and global triggers:**

- `RegisterDelayedStepTriggerEffect` (`atNext`, `atNextTurnsUpkeep` ("draw a card at the beginning of the next turn's
  upkeep"), `atNextMainPhase`, `aboutSourceAtNext`, `aboutCardAtNext` (`.alsoAboutPutOntoBattlefield()`: about what the last
  put step put as well, "return this card attached to that creature", Next of Kin), `aboutAtNext(step, Subjects.target(), effects…)` (the
  registering object declares the harmful target), `aboutCreated`, `aboutPutOntoBattlefield`, `aboutPutIntoHand` (the cards
  a RETURN step put into a hand, `PutCardsIntoHandEffect` included, each in its hand stay), `aboutConjured` (the conjured
  cards)); `.ofThatPlayer(subject)` binds a
  player found as it registers to the delayed ability, which its effects name as `triggeringPlayer()` ("its controller may
  draw ...": `controllerOf(targetSpell())`; `targetPlayer()` declares the target) and a `CHOSEN_PLAYER` step waits for; `RegisterDelayedEventTriggerEffect` (`aboutWhenSourceLeaves` / `aboutWhenSourceLeavesThisTurn` about every permanent named, `whenLeaves` / `whenLeavesThisTurn` / `whenDies` with an intervening "if" one about each, ...);
  `RegisterGlobalTriggeredAbilityEffect` with a `Duration`, `.nextThisTurn(ability)` (used up once, CR 603.7b),
  `.untilEndOfYourNextTurn(ability)` and `.untilEndOfNextTurnOf(player, ability)` (watches that player, ends with their next turn);
  `ScheduleCreatedPermanentsEffect`, `SacrificeCreatedPermanentsAtEndStepEffect`; `AiUtils.withEffectsDelayedAboutTheTarget`;
  `AiUtils.withDrawsDelayedFromOwnLibrary` (the AI reads "exile the top card of your library ... put that card into your hand
  at the beginning of your next end step", Necropotence, as a draw). `RegisterDelayedControllerSpellCastTriggerEffect`
  `.forTheFirstTimeThisTurn()` ("when you cast a spell with the chosen name for the first time this turn", Medomai's Prophecy;
  "the chosen name" is fixed as the ability is made).
- "The next time [you / they] would draw a card this turn, [effects] instead": `RegisterNextDrawReplacementEffect.of(effects…)` /
  `.forDrawer(triggeringPlayer(), effects…)` (entry 16 C5, CR 614.1a). `DrawService` resolves the effects as a no-stack entry in place
  of the draw (`StackEntry.drawReplacement`; the drawer is `triggeringPlayer()`), the rest of a draw sequence waiting until they finish
  (CR 121.6b); the drawer chooses among several (CR 616.1). Any verb composes: Words of Worship, Wilding, War, Waste, Wind, Ring of
  Ma'rûf, Urabrask, Heretic Praetor, Mangara's Tome (`PutCardsIntoHandEffect(Subjects.topOf(Subjects.exiledWithSource()))`),
  Aladdin's Lamp (`bound(card, target, x)` binds the X paid, `LookAtTopCardsEffect.putOneOnTopRestOnBottomRandom(new XValue())`
  + `DrawCardEffect`). A draw among the effects is a draw of the modified event: the replacements that already applied to the
  replaced draw (`StackEntry.drawReplacementsApplied`) don't apply to it again, every other one does (CR 614.5).
- Static "if [you / a player] would draw a card, [you may] [effects] instead": `DrawReplacementEffect.mayInstead(effects…)` /
  `.instead(effects…)`, resolved by the same no-stack path for each such draw; a condition is a `ConditionalEffect`
  around it; an optional one is offered to the drawer as it would apply; no effects skips the draw;
  `.instead(PlayerRelation.ANY, effects…)` for every player's draws, `.exceptFirstDrawInEachDrawStep()`. Archmage Ascension, Obstinate
  Familiar, Island Sanctuary, Parallel Thoughts, Chains of Mephistopheles (its "they draw a card" is replaced by a second Chains,
  not by itself), Abundance (`mayInstead(ChooseOneAtResolutionEffect(Land / Nonland: reveal-until + "that card" to hand + the rest
  on the bottom))`), Zur's Weirding (reveal the top card + `UnlessPaysEffect.unlessPaysLife(except(eachPlayer(), triggeringPlayer()),
  2, draw).ifPaid(PutCardsIntoGraveyardEffect(cardsThisWay(REVEAL)))`), Breathstealer's Crypt (draw +
  `RevealCardsFromHandEffect.cards(triggeringPlayer(), cardsThisWay(DRAW))` + a pay-or-discard on a revealed creature). A payload's
  draw instruction is its own: its unreplaced card is its "that card", not the replaced instruction's (CR 121.6c), so with two
  Crypts only the one whose draw wasn't replaced reveals. Shared Fate: `ChoosePlayerEffect` over the drawer's opponents with a library
  card `.chosenBy(triggeringPlayer())` + `ExileTopCardOfOwnLibraryEffect.linkedToSource(playersThisWay(CHOOSE)).exiledFaceDown()
  .exiledBy(triggeringPlayer()).lookedAtByExiler()` (the drawer is each card's exiler and may look at it while it stays exiled,
  CR 406.3); identical replacements of one controller are one option unless their effects are `tiedToItsSource()` (two Shared Fates
  track different cards, CR 607.2b). One competes with a draw doubler (Thought Reflection), a look-at-the-top replacement (Tomorrow)
  or, on an empty library, a win-instead one (Laboratory Maniac) like with any other replacement: the drawer chooses which applies
  first (CR 616.1). `.ofDrawsCausedByCycling(cycledCard)` is a condition on the draw's cause: only a draw of the drawer's own
  cycling ability of a card matching `cycledCard` (CR 702.29a; `CardIsSelfPredicate` is the replacement's source card, "another"),
  the payload naming the cycled card as `triggeringCards()`. Unpredictable Cyclone: `ExileCardsFromTopUntilEffect` with
  `CardSharesCardTypeWithCardsPredicate(triggeringCards())`, a free `CastCardEffect` of that card, the rest
  `PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(EXILE))`.

**Combat, types, colours, protection, mana:**

- Combat: `MustBlockEachCombatEffect`, `MustBeBlockedIfAbleEffect`, `MustAttackEffect` (`attacking`), `CantAttackEffect`,
  `CantBlockEffect`, floated by `ApplyRuleToPermanentEffect` (named creatures) or `GrantStaticEffectToPlayerEffect` (a set), `CantAttackOrBlockAloneEffect`,
  `CantAttackCardOwnerEffect`, `CreaturesCantAttackControllerUntilNextTurnEffect` (`.creatures(...)` /
  `.creaturesWhileTheyHave(creatures, players, planeswalkers, kind)`: a ban on each named creature, "for as long as it has a vow
  counter on it" ending for good once it has none, CR 611.2b; Promise of Loyalty, entry 47 11), `OnlyMatchingCreaturesCanAttackThisCombatEffect`,
  `MakeTargetAttackingCreatureBlockedEffect` (CR 509.1h), `CanBlockCreaturesWithShadowEffect`, `CantBeBlockedIfDefenderControlsMatchingPermanentEffect.whileDefendingPlayer`
  (CR 508.5, 509.1b), `AttachedPermanentRestrictionEffect`, `ExploreEffect` (CR 701.44d). Run S: `CantAttackOrBlockUnlessEffect.attack` / `block` /
  `attackOrBlock(condition, text)` (CR 508.1c, 509.1b), `CreaturesCantAttackUnlessPredicateEffect.youControl(exemption)`, `EnchantedPermanentCantActivateAbilitiesEffect.includingManaAbilities()` (CR 602.5).
  Run U: `MakeCreatureUnblockableEffect` over one permanent subject (`()` target, `self([Duration])`, `of(subject[, Duration])`,
  `targetPermanent(filter)`, `.byCreaturesYourOpponentsControl()`; a set refused, CR 611.2c), a floating rule for every duration (CR 613.11).
  Any other "it [rule] this turn" about one permanent: `ApplyRuleToPermanentEffect` (the static effect itself floats bare on it,
  CR 611.2a, and its reader asks for floats; `FloatedRuleReaderTest`); a permanent's static rule about a set ("lethal damage dealt to creatures you control …", "Spiders you control can't be
  blocked by …", unquoted): a STATIC `GrantNonAbilityEffectEffect` over the set and its filter; a quoted ability or keyword they "have" is a
  `GrantEffectEffect`. Neither is lost when the affected permanent loses all abilities (CR 613.1f).
  Run G: `GoadTargetCreatureUntilNextTurnEffect.eachCreature(filter)` / `creaturesControlledBy(player)` / `creaturesTargetPlayerControls()` (a
  `controlledBy(targetPlayer(), …)` subject declares the harmful player target; the set found once, CR 608.2h; CR 701.15d).
  A resolution's "until your next turn, [creatures] attack each combat if able [and attack a player other than you if able]" is
  not goad and not a locked set: `GrantStaticEffectToPlayerEffect.untilYourNextTurn(new MustAttackEffect(set)[.attackingAPlayerOtherThanYouIfAble()])`,
  a rule over the set (CR 611.2c; The Akroan War, Kardur, Maximum Carnage). A continuous "is goaded" over a set or the host is
  `GoadEquippedCreatureEffect` (`()`, `matching(filter)`, CR 701.15b).
- Types, colours, names: `SetCardTypesEffect`, `LoseAllLandTypesEffect`, `GrantSubtypeEffect.chosenSubtype` (CR 305.7),
  `GrantBasicLandTypeToTargetEffect.of` (CR 611.2c; "choose a land type and a basic land type, each land of the first chosen type
  becomes the second" is `ChooseSubtypeAtResolutionEffect.landType()`, any land type, nonbasic too (CR 205.3i; `.nonbasicLandType()`
  offers only the nonbasic ones), then `.of` over
  `narrowed(allLands(), new PermanentHasTypeChosenThisResolutionPredicate())` with the type chosen and replacing, CR 305.7: Vision Charm,
  entry 54), `LosesAllAbilitiesEffect.exceptManaAbilities`, `AnimateNoncreatureArtifactsEffect`
  (CR 613.6; a count threshold is a `ConditionalEffect(Conditions.controlsAtLeast(...), ...)` around it, judged in layer 4), `SetBasePowerToughnessEffect` / `SetBasePowerToughnessToAmountEffect` (keep negative toughness: `SourceToughness(true)`,
  CR 107.1b), `BecomeColorsEffect` (every resolving "becomes [colors]": fixed, chosen, colorless, in addition, spells),
  `GrantColorEffect.chosenColor`, `SetNameEffect`, `GrantStaticEffectToPermanentsEffect` (every resolving change of card types,
  subtypes and supertypes: `GrantSubtypeEffect.adds` / `.becomes`, CR 205.1a; the set is fixed, CR 611.2c; "perpetually becomes" is
  `PerpetuallyGrantCardCharacteristicsEffect.to(cardsOf(target()))`).
- Protection and hexproof: `ProtectionFromColorsEffect.ColorSet` + `ProtectionRules.protectionColors`, `ProtectionFromManaValueEffect`,
  `ProtectionFromMulticoloredEffect`, `ProtectionFromPermanentsMatchingEffect` (a quality of only types also covers spells and cards
  off the battlefield, CR 702.16a), `PlayerHasProtectionEffect` +
  `ProtectionRules.playerProtectionFrom` (CR 702.16k), `GrantControllerAndPermanentsHexproofFromColorsEffect`, `IgnoreOpponentHexproofEffect`; what they do to targeting is `TargetabilityService` alone.
- Mana: `ReplaceLandManaWithColorEffect` (`GameQueryService.landManaColorReplacements`), `AddManaOfTypeProducedByTappedPermanentEffect`,
  `AwardPersistentManaEffect`, `AwardAnyColorManaEffect(DynamicAmount)`, `AwardManaToActivePlayerEffect.to`, `ArtifactManaSpentToCast`.
- Players and turns: `SkipDrawStepEffect(SkipStepOrPhaseKind, PlayerSubject)`, `SkipDrawsEffect`, `SetControllerMaximumHandSizeEffect`,
  `AdditionalUpkeepStepEffect`, `ControllerLosesGameEffect` over several players (CR 104.4a, 104.1), `LossReplacer` (CR 616.1),
  `GrantControllerKeywordEffect`, `IgnoreLegendRuleEffect`; player predicates `PlayerHasMostLifePredicate`,
  `PlayerHasLeastLifePredicate`, `PlayerLifeExactlyPredicate`, `PlayerControlsMostCreaturesPredicate`, `PlayerWithoutMaxSpeedPredicate`
  (CR 702.179e), `PlayerHasGreatestSpeedPredicate` (CR 702.179f); speed verb `ChangeSpeedEffect.increase` / `.reduce` (CR 702.179c).
