# Game state

Turn, dungeon, suspend, face-down exile and other state that outlives a resolution; domain events.

## Turns and untapping

### Extra turns do not shift turn order (CR 500.7)
After any number of extra turns, the next normal turn goes to the player after the one who took the last normal turn.
Owner: `GameData.lastNormalTurnPlayerId`, read by `TurnProgressionService.nextPlayerInTurnOrder`.
Why: an extra turn taken by another player would otherwise skip or repeat players.

### An extra turn is one record, and a skipped turn never was a turn (CR 500.7, 500.11)
`GameData.addExtraTurn` puts an `ExtraTurnGrant` (whose turn, and what the effect says about that turn: no untap step, unpreventable damage, no Power-up abilities) in front of `GameData.extraTurns`; the one in progress is `GameData.currentExtraTurn`, `null` in a normal turn (`isExtraTurn()`). The next turn is chosen before the old one's end is recorded: a skipped turn changes only the turn order, a skipped extra turn takes its record and the delayed abilities about it along, and one waiting "skips their next turn" is used up by each turn skipped.
Owner: `TurnProgressionService.chooseNextTurn`; `ExtraTurnGrant`. Tests read the queue with `ExtraTurnFixtures`.
Why: a skipped turn passed for its player's last turn, and for the previous turn day and night look at.

### Players get priority in the combat damage step even when the damage triggers nothing (CR 510.3)
`CombatDamageService` never leaves the step itself: the auto-pass loop does once both players have passed, which it does for them when they have no stop on the step and are not an AI seat with something to play. An AI combat trick asks `AiUtils.combatDamageStillToCome`.
Owner: `TurnProgressionService.handleCombatResult`, `AutoPassService.resolveAutoPass`.
Why: advancing at once ignored a player's stop on the step.

### Added steps and phases are one ordered list of the rest of the turn (CR 500.8, 500.9, 500.10)
An effect that adds a phase inserts it directly after the current phase in `TurnRecords.upcomingPhases`, so the most recently created one comes first whatever kind it is; an additional upkeep step after a phase is a beginning phase with only an upkeep step. When a phase ends or is skipped, the next one is taken from that list; a turn without added phases follows `TurnStep`. An added step goes in the same place, directly after the step it is added in; when the added steps are over the phase goes on after its own step they followed, and leaving the phase early drops them. `UpcomingPhases.inAddedStep` tells an added upkeep from the turn's own. Adding a combat phase renumbers what waits for a later combat phase of the turn, and skipping one drops what waits for it and renumbers the rest (`GameData.skipNextCombatPhase`).
Owner: `GameData.addPhasesAfterThisPhase` / `addPhasesAfterSecondMainPhase`; `UpcomingPhases` (`addAfterThisStep`, `enterNextStep`); `TurnProgressionService.advanceStep`, `skipStepsAndPhases`. Tests use `PhaseFixtures`.
Why: a counter per kind of added phase let one combat use up two of them, or lost the main phase between them.

### Another cleanup step follows one in which players get priority (CR 514.3a)
A cleanup step in which a state-based action is performed or an ability is put on the stack gives players priority; when they have passed, another cleanup step begins, with its own hand-size discard and end of "until end of turn" effects. In any other cleanup step no player gets priority, not even with a stop there (CR 514.3); tests still stop in it with `harness.passUntil(TurnStep.CLEANUP)`.
Owner: `TurnRecords.cleanupStepGivesPriority`, set by `StateBasedActionService` and `AutoPassService`, read by `TurnProgressionService.advanceStep`.
Why: an "until end of turn" effect made in a cleanup step would otherwise last through the next turn.

### Each "doesn't untap during its next untap step" is its own effect; an exert-style one belongs to the player who chose it (CR 701.43a, 701.43b)
Every resolution (exert, Vorinclex's lock, "it doesn't untap during its controller's next two untap steps") is its own floating effect on the permanent, used up by each untap step it applies to; two waiting for the same step both end in it, and a longer one outlasts a shorter one. An exert-style one applies only in the untap step of the player who chose it and ends with that step even if another player controls the permanent.
Owner: `DoesntUntapDuringNextUntapStepsEffect`; `GameData.skipNextUntapSteps`, `useNextUntapStepSkips`, `endNextUntapStepSkipsOf`; `UntapStepService.expireControllerStepUntapRestrictions`.
Why: merged into one count, an exert ending with its step would end a longer lock too, and a creature that changed controllers would stay tapped through the wrong player's untap step, or forever.

### A "doesn't untap during its controller's untap step" lock affects only that untap step (CR 502.3)
A resolved lock that lasts for as long as its source remains on the battlefield, remains tapped or is controlled (Somnophore, Rust Tick, Kill Switch, Dungeon Geists) is a floating `DoesntUntapEffect` on the permanent, ended by the duration clock; it keeps the permanent tapped only as its controller untaps, so another untap effect still untaps it. Locks are judged as the step begins, so an untap that ends one doesn't free a permanent untapped after it in the same step.
Owner: `UntapPreventionSupport.hasSourceLinkedUntapLock` / `hasActiveSelfDoesntUntap`; `UntapStepService`.
Why: "can't become untapped" is a different, stronger restriction (Blossombind).

### "This turn" is read from the turn's rules events, and every turn's records begin in one place
A fact about what happened this turn is a query over `GameData.turnHistory()` (the immutable `TurnHistory` of drained batches stamped with this turn, plus the pending ones), with characteristics from the snapshot the event carries (a departure's last-known information, an attacker or damage source as it acted, a spell as it became cast), never the live or printed card. A card id stands for the object only while the card's latest move is the one the fact is about (CR 400.7). A new turn or game (CR 728.1) begins its records only through `GameData.beginTurnRecords` / `beginGameRecords`; under sequential phases each player's part ends at their cleanup step (`GameData.endTurnHistoryOf`), and the turn that ends is kept whole (`GameData.recordTurnEnded`). "Last turn", "during their last turn" and "since your last turn" are the same queries over the histories `GameData.pastTurns` keeps: `lastTurn()` is the turn before this one, `lastTurnOf(player)` that player's own, which are different turns. Counters put by anything that isn't a placement effect (a cost, a damage replacement) are announced with `PermanentCounterSupport.announceCountersPut`. A `Permanent` keeps no such facts either (whether it attacked or blocked this turn or this combat, regenerated, was targeted or crewed): ask the history by its id, which also answers for a last-known copy and starts fresh for a permanent that left and came back. A limit of "once each turn" (loyalty abilities, CR 606.3) counts over `GameData.wholeTurnHistory()`; what lasts "until end of turn" (saddled, `CrewHistory.isSaddled`) ends at the recorded cleanup (CR 514.2). An occurrence needs its event emitted on every path that performs it; a reader on a hot path (the layered pass, draw restrictions, land-play and cost checks) reads a cached `TurnHistory.Fold`, and the layered pass fingerprints the history (`GameData.turnHistoryFingerprint`).
Owner: `TurnHistory`, `GameData.beginTurnRecords`; one query class per area in `model/rules`: `SacrificeHistory`, `DepartureHistory`, `ZoneMoveHistory`, `EntryHistory`, `CastHistory`, `StackHistory`, `ActivationHistory`, `AttackHistory`, `BlockHistory`, `DamageHistory` (over `DamageRecord`), `LibraryHistory`, `LifeHistory`, `CounterHistory`, `CrewHistory`, `TargetHistory`, `KeywordActionHistory`, `PermanentStatusHistory`, `AbilityResolutionHistory`, `CombatHistory` ("this combat": since the latest combat phase began, nothing once it ended), `StepHistory` (which steps and phases have begun: a skipped one never did, CR 500.11); `PastTurns` for the turns that ended. Tests seed earlier occurrences with the `*HistoryFixtures` in the engine test fixtures (or `GameData.recordEarlierThisTurn`), an ended turn with `LastTurnFixtures`, never by writing state.
A card outside the battlefield or a spell can have more types than its card prints (Grist, Encroaching Mycosynth): ask `GameQueryService.cardHasType`/`getCardTypes`/`cardTypesAmong`, never `card.hasType`, except for land, instant and sorcery, which no effect grants.
An earlier cast is judged as it was cast (`SpellEvent.AsCast` types, subtypes, colors): `PredicateEvaluationService.matchesCast` over `GameData.getCastsThisTurn`, or `SpellEvent.Cast.wasOfType`.
Why: a field per question missed occurrences its writers never saw, and per-site clears let a restarted game inherit the old turn's records. Per-turn state that is not a game occurrence (once-per-turn guards, permission slots used, what was true as the turn began) is a field of `GameData.turnRecords`, which each turn replaces whole, a limit keyed by the permanent so that one that left and came back starts fresh (CR 400.7); what belongs to one combat phase (damage divisions, which damage steps are done, once-each-combat guards) is a field of `GameData.combatRecords`, which each combat phase replaces whole.

## Dungeons

### Venturing follows the arrows (CR 309.5)
The venture marker moves only to a room the current room points to, and the player chooses where the dungeon branches; a room's effect keeps its printed duration (Fungi Cavern's lasts until your next turn).
Owner: `VentureIntoDungeonEffectHandler`.
Why: a wrong room or a shortened duration changes what the dungeon does.

### A dungeon is completed when its last room ability leaves the stack (CR 309.6)
A bottom-room ability completes the dungeon however it leaves the stack — resolved, countered or removed for an illegal target — unless another room ability of that dungeon is still on the stack.
Owner: `ActionEvents.completeDungeonRoomIfReady`.
Why: a countered bottom-room ability would otherwise leave the player stuck in a dungeon that can never be completed.

## Characteristics

### Text changes rewrite printed subtypes before type-changing effects (CR 612.2)
A text change replacing a basic land type or creature type word rewrites the object's own printed subtype in layer 3, before any layer 4 effect.
Owner: `LayerSystemService.applyTextChangesToPrintedSubtypes`.
Why: later type-setting effects must overwrite the rewritten type, not be overwritten by it.

### An Aura's own protection grant does not make it illegal
Attachment legality is checked in a fresh layer pass that leaves out only that Aura's protection grant; other protection still counts, and the cached board is not touched.
Owner: `ProtectionRules.hasProtectionFromAuraIgnoringGrantsOf` (`GameQueryService.protectionRules()`); `LayerSystemService.beginPassWithoutProtectionFrom`.
Why: an Aura granting protection from its own colour would otherwise fall off the creature it enchants.

### "If you cast it" compares the recorded caster
A permanent records who cast the spell it resolved from, apart from who controls it; `WasCast(true)` compares that player with the ability's controller, `WasCast()` accepts any caster. "If you cast it" is always `WasCast(true)`; `CastFromZone(Zone.HAND)` and `CastDuringMainPhase` compare the caster too, for a resolving spell as well.
Owner: `Permanent.castControllerId`; `ConditionEvaluationService` (`WasCast`).
Why: a permanent that entered under another player's control, or changed controllers, must not count as cast by its new controller.

### The color chosen for a commander before the game belongs to that card (CR 903.4b)
"If ~ is your commander, choose a color before the game begins. ~ is the chosen color." (`Card.choosesColorAsCommander`, read from the text, so the card class adds nothing) is chosen with the deck (`DeckEntryInfo.chosenColor`, `DeckDefinition.commanderColors`) and kept in `GameData.commanderColorChoices` by card id, in every zone. `colorsOf` applies it only while the object's copiable values have the ability; a copy has no chosen color (CR 707.6). Read a commander's color identity with `GameData.colorIdentityOf`, never `card.getColorIdentity()`.
Owner: `GameData.colorsInPlaceOfPrinted`, `colorIdentityOf`; `GameSetupService`, `SubgameService`.
Why: a color set on the card itself would be copied by every copy of it.

### A card's owner and a permanent's owner are read differently (CR 108.3, 110.2)
`GameData.ownerOf(card)` is the owner `GameSetupService` stamped on the card, or an in-game ownership change. A card built by hand in a test has none, so it is null there; never stamp one later, since a card that was in play is frozen and `setOwnerId` throws.
A spell's owner is `StackEntry.getOwnerId()`: `ownerIdOverride` when it is cast from another player's zone or its control changed, else the card's owner, else the controller. A permanent that enters under a player who isn't its owner has its owner in `GameData.stolenCreatures`, by permanent id, with a control effect that keeps it there.
In a test, check a stolen card's owner by what it decides (whose graveyard it goes to), not by `ownerOf(card)`.
Owner: `GameData.ownerOf`, `keepUnderNonOwnersControl`, `defaultControllerOf`; `ResolvedPermanentSpellEntrySupport.keepWithNonOwnerController`; `PermanentRemovalService.resolvePermanentOwner`.
Why: a free cast from hand stamped an owner on a frozen card, which threw and left the resolving spell parked.

### The owner of a permanent that left is remembered
A permanent's owner is recorded under its permanent id as it leaves and kept for the turn, like its last controller; "its owner" of a departed permanent never comes from its card, which a token lacks and a copy may not name.
Owner: `TurnRecords.departedPermanentOwnerIds`; `PermanentRemovalService`, `SubjectResolutionService.ownerOf`.
Why: the owner of a stolen token that had left was read as its last controller.

### +1/+1 counter placements are remembered per placing player
Each placement is recorded under the player who put the counters and stays recorded if the counters are removed; it is part of the turn history, so the layer fingerprint and simulation copies see it.
Owner: `CounterHistory` (over `CounterChangeEvent.Kind.PUT`, emitted by `PermanentCounterSupport` and every cost or replacement that puts counters).
Why: "a permanent you put a +1/+1 counter on this turn" must not match another player's placements or go stale in the layer cache.

## Exile

### Face-down exile: look and play permissions are separate and bound to a player
Each is granted to the player named by the exiling resolution and does not follow the source's controller; a looked-at card is shown only to that viewer, also when it cannot be cast or its source has left, and leaving exile clears the permission. Who may look is one answer, `FaceDownVisibility.exileViewers` (granted looks, plus the exiler of a card unless the exiling ability gave nobody a look, recorded as it is exiled: `ExiledCardEntry.exiledWithoutLook`): the view, prompts, logs and casting ask `FaceDownVisibility.mayLookAtExiledCard`, never `GameData.mayLookAtExiledCard` (granted looks only).
Owner: floating `ExileLookPermissionEffect` / `ExilePlayPermissionEffect` on the card (`GameData.grantExileLookPermission`, `exilePlayPermission`); `FaceDownVisibility.exileViewers`; `GameViewProjectionFactory` (`GameStateMessage.lookedAtExileCards`).
Why: hidden information must reach exactly the players the card text names, and the same players in every place it is shown.

### A source that lets its controller look adds viewers as it changes control
For a source such as Bane Alley Broker, each player who gains control of it becomes a viewer of the cards exiled with it and remains one until the card leaves exile, also after the source is gone.
Owner: one floating `ExileLookPermissionEffect` per viewer on the card, added by `CreatureControlService`.
Why: a player who has looked at a face-down card keeps that knowledge.

### Counters on exiled cards live in one store (CR 122.1, 400.7)
Every kind, suspend's time counters included, is `GameData.exiledCardCounters` (card id → kind → count), read and written only through its accessors; a card that leaves exile is a new object and its entry is forgotten.
Owner: `GameData.exiledCardCounters` and its accessors; `PutCounterOnExiledCardsEffect`, `RemoveCountersFromExiledCardsEffect`, `CardHasCounterInExilePredicate`.
Why: one store per kind forgot some kinds as cards left exile and missed some in simulation copies.

### A card is suspended by one rule (CR 702.62b)
In exile, face up, with suspend and a time counter: a card suspended from a hand and a spell exiled with time counters that gained suspend alike; only Alaundo the Seer's exile of a card without suspend is marked as having none. Every time-counter reader, upkeep trigger and removal asks it.
Owner: `GameData.isSuspended`, `exiledCardHasSuspend`; `RemoveTimeCounterFromExiledCardEffectHandler.removeTimeCounter`.
Why: separate stores for exiled spells missed their removal events, their "if suspended" abilities and the counts of suspended cards.

## Domain events

### Events observe state; they never own it
`GameData` is authoritative and not event-sourced; facts are recorded under the game monitor inside a coordinator-owned action and dispatched after it is released, and subscribers never mutate game state.
Owner: `GameMutationCoordinator`. Contract, outer boundaries and build invariants: `agent-docs/DOMAIN_EVENTS.md`.
Why: a subscriber that writes state, or a fact sent outside an action, breaks ordering and thread safety.

### Hidden information is private unless an audience says otherwise
A fact with no audience is internal-only, simulation batches reach no subscriber, and only `GameMessageTransport` and `GameSessionTransportAdapter` may depend on `SessionManager`.
Owner: `GameEventDispatcher`, `GameEventProjectionSubscriber`; see `agent-docs/DOMAIN_EVENTS.md`.
Why: a leaked hand or library card, or a simulated action sent to a client, cannot be taken back.

## Unverified

The code contradicts this paragraph: `StaticOrbUntap` is only ever created with an empty `excludedIds`, and its Javadoc says one choice must satisfy every binding cap, so there are no "subsequent choices". Original text:

Overlapping untap caps collect each applicable filter before untapping. StaticOrbUntap retains the remaining restrictions and permanent IDs excluded by earlier choices; subsequent choices operate on the still-permitted candidates. The untap action executes once after every binding cap has been satisfied, preserving unrelated permanents' normal untaps.
