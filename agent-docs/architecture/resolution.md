# Resolution and interaction

The effect system, parked resolutions, prompts, the resolution scratchpad.

## Effect system

### Adding a new effect
1. A record implementing `CardEffect` in `magical-vibes-domain/.../model/effect/`.
2. A `@Component` declaring `handledEffect()`: `NormalEffectHandlerBean` in `service/effect/normalfx/` (stack), `StaticEffectHandlerBean` in `staticfx/` (static, `LAYER_SYSTEM.md`), `MayEffectHandlerBean` in `mayfx/` (own "you may" flow).
3. If it targets: override `targetSpec()`; a `@ValidatesTarget` method under `service/validate/` only for what the spec cannot express (`EFFECTS_INDEX.md`; a triggered ability's targets: `TRIGGERED_ABILITY_TARGETS.md`).
4. If the AI scores its family: its capability interface (`RemovalEffect`, ...; `EFFECTS_QUICK_REFERENCE.md`).

### A handler finds its permanents, players and cards through the subject resolver
Who an effect acts on is a `PermanentSubject` / `PlayerSubject` / `CardSubject`; a handler resolves it with `SubjectResolutionService`, never with its own lookup of the source, target, attached or triggering permanent, of a player, or of a card an earlier step moved.
Owner: `SubjectResolutionService` (`SUBJECTS_REFERENCE.md`).
Why: private lookups drifted apart (enchanted creature, "its controller") and gave different answers for the same words.

### Effects are dispatched by class
An effect's handling is registered once, keyed by `effect.getClass()` (one handler per record of an interface-typed effect); no concrete-effect `instanceof` outside `service/effect/**` and `service/validate/**`.
Owner: `EffectHandlerRegistry`, `MayEffectHandlerRegistry`, `CardEffect`.
Why: no build check catches a branch the registries don't know.

### A "you may" answer chooses no target (CR 603.5, 603.3d, 608.2b)
A triggered ability's targets, its optional effect's included, are chosen by the stack door (`TriggeredAbilityStackService`) as it goes on the stack; the answer only pays costs and resumes the resolution.
Owner: `MayAbilityHandlerService.handleResolutionTimeMayChoice`.
Why: targets are fixed on the stack; an ability with none resolves without one.

### A cost an effect asks for as it resolves is paid through one service (CR 118.12, 118.3)
"[Do X] unless [P pays]" / "P may pay; if they do": ask the payer unless `ResolutionCostPaymentService.couldPossiblyPay` proves they can't (no mana source at all and a short pool, `canPayLife`, each cost kind's resources; CR 118.3, 608.2d), let them activate mana abilities, a Spirit Guide's in hand too, while asked (CR 605.3a), and pay with `pay` through the shared actions (tax-paid event, discard, sacrifice, counters, poison, damage, exile, waterbend taps), any player as payer; an X chosen while paying (`PayXManaCost`, CR 107.3f) is one number, paid with that X and made the ability's X, its life asking death replacements first (CR 616.1) and the answer completed again; the one permanent a sacrifice could take is taken unasked (CR 608.2d) unless it has a death replacement question; a hand-rolled pool payment uses `payManaFromPool` with the asking effect's controller as the taxing player. A new ransom kind is a case there.
Owner: `ResolutionCostPaymentService`.
Why: hand-rolled payments forgot the tax-paid event (Tax Taker), judged life by "can the life total change" (CR 119.8) and countered on a paid cost's shortfall (CR 118.12).

### An "unless" payer's choice is kept on the resolving entry (CR 118.12, 101.4)
Every player the payer subject names is asked in APNAP order, every one even after another paid; the answers, the players left and an all-of ransom's parts still to pay are the waiting entry's progress (`UnlessAnswer`, read with `StackEntry.unlessAnswer(index)`), and `UnlessPaysEffectHandler.nextStep` picks the branch once nobody is left, the players who chose to pay then the entry's accepted players (the branch for those who didn't, `UnlessPaysEffect.eachUnless`).
A ransom that can be paid in more than one way ("unless they sacrifice a permanent or discard a card") is one list of the ways that player could pay plus not paying; with one way left it is a yes/no question.
Owner: `UnlessPaysEffectHandler`, `UnlessAnswer`, `ChoiceContext.RansomChoice`.
Why: a global flag could be taken by another question answered during the payment's own choice.

## Coin flips (Krark's Thumb)

### A marked handler changes nothing before its flip
`ChoosesCoinFlipResultsFirst` handlers flip before any change; `ChoosesCoinFlipResultsAtCheckpoints` handlers call `checkpoint` after each change; a pure condition wrapper is `ResolvesWrappedEffectFirst`. A real d20 roll closes the window.
Owner: `CoinFlipService`, `EffectResolutionService`, `D20RollService.rollEach`.
Why: a contested flip reruns the handler; an earlier change or roll would happen twice.

### Flips outside a resolving handler have their own route
A prompt completion that flips first runs in `answerChoosingResultsFirst`; an "as this enters" flip (CR 614.1c) uses `flipAsPermanentEnters` and is asked before the enter abilities.
Owner: `CoinFlipService`, `FlipCoinOnEnterEffectHandler`.
Why: elsewhere (unmarked handlers, dispatched payloads, another prompt pending, `FlipCoinsCost`) heads is kept unasked.

## Parked resolutions and prompts

### A completion handler ends through the epilogue
A handler answering an interaction ends via an `InputCompletionService` epilogue, never a direct `resolveAutoPass` or `resolveEffectsFrom`. An answer that changed the game ends with `finish`, which finds out itself what is left: queued prompts and events, the next "you may", the parked resolution, then state-based actions (only once nothing is left of the resolution, CR 704.3, 704.4), triggered abilities' choices, and priority with the old passes cleared (CR 117.4). So a handler checks no state-based actions and begins no other queued trigger choice before ending. It reads only `GameData`, so an AI simulation copied mid-choice ends the same way. An answer that puts mana into a pool ends with `finishAddingMana` (`Epilogue.MANA_ADDED`): the same, but the auto-pass doesn't pass for the player who then has priority, who may be about to spend it (CR 117.3c).
Owner: `InputCompletionService` (`InputHandlerEpilogueRatchetTest`, `BaseCardTest`).
Why: else `GameData.pendingEffectResolutionEntry` stays parked: remaining effects are dropped, no player can lose.

### The effect that asked goes on first only through ICS.finishAskingEffect
Every answer goes through `finish`, which asks the queued work and "you may"s before it resumes the parked resolution. Two answers are themselves half of the effect that asked, so that effect goes on first, then `finish`: an effect's "you may" (`resolvedMayAccepted` is read by the next effect that resolves) and the Ring-bearer. They call `finishAskingEffect`; a continuation that does so returns `Epilogue.NONE`.
Owner: `InputCompletionService` (`InputHandlerEpilogueRatchetTest`: no `resolveEffectsFrom(` in any service outside it and `EffectResolutionService`; a finished subgame resumes through `ICS.resumeResolution`).
Why: what an answer's own event queued belongs to that instruction and comes before the next one (CR 608.2c).

### A choice answer is validated, cleared, applied and ended in one place
A list, permanent, multi-permanent, yes/no (`YesNoPick`), hand card (`HandCardPick`), offered cards (`CardPick`, for any choice of cards that isn't a position in a hand) or contextual card order (`LibraryReorder` with a `CardOrderContext`) answer goes through `ChoiceContinuationRegistry` (decider, shape, `validate`, clear, `apply`, `ICS.end`); a new context gets a `ChoiceContinuation` that names its `Epilogue`, not a branch in the handler chains.
Owner: `ChoiceContinuationRegistry`; options declared on the records (`acceptsUnlistedKey`, `disabledOptionsAreIllegal`, `selectionCount`). Every `ChoiceContext` record has exactly one list continuation and every `PermanentChoiceContext` record but the queue-only ones exactly one permanent continuation, every `MultiPermanentChoiceContext` record exactly one multi-permanent continuation, and so for `YesNoContext`, `CardChoiceContext` and `CardOrderContext` (`ChoiceContinuationCoverageArchTest`); a killing continuation declares `killsBeforeChangingAnything` and the registry asks death replacements first (CR 616.1) and stores a `ContinuationReplay`; a vote answer is held for an additional-vote offer by the registry, before the clear. An effect that asks its controller for cards needs no record or context of its own: it begins a `PendingInteraction.CardPick` with `new CardChoiceContext.ForEffect(effect)` and its handler implements `ChosenCardsEffectHandlerBean.completeCards(...)`, which gets the resolving entry, the effect and the chosen cards in the order chosen. Cards that may not be chosen together (two of the same name) are refused by its `validate`, which leaves the prompt open. Several choices in a row, or a choice asked outside a resolving step, take a `CardChoiceContext` with its state and a `CardChoiceContinuation`.
Why: a check after the clear leaves the game awaiting nothing; per-branch copies of the checks drift.

### A prompt for permanents only asks; a following step acts
"Choose permanents, then do this to them" is a `ChoosePermanentsEffect`, which records the chosen ones as the entry's `CHOOSE` step, and the general verb over `thisWay(CHOOSE)`. Don't add a context record that names what happens to the answer.
Owner: `ChoosePermanentsEffectHandler`. These records still act on their answer, each for a reason of its own:
- `ForcedSacrifice` (Dralnu, Lich Lord): asked inside a damage replacement, where no step can follow.
- `ChampionCreature` (CR 702.72a), `SoulbondChoosePartner` (CR 702.95a), `CipherEncode` (CR 702.99a), `MeldPartnerChoice` (CR 701.42a): the act is the keyword's own and has no other user.
- `InventoryManagementAttachment`, `InventoryManagementAttachmentSelection`: each chosen attachment gets a host of its own.
- `ReturnAurasAndAttachEquipmentToTargetCreature`: Auras and Equipment captured as a creature died, chosen in two linked passes.
- `CulturalExchange`: the second choice must be as many as the first.
- `FightPairing`: pairs are chosen, not a set.
- `PutPermanentsOnTopOfOwnersLibraries`: an order is chosen, not a set. `PutAttackingCreaturesOnLibrary`: each owner decides top or bottom for each creature.
- `KathrilKeywordCounterChoice`: one choice for each kind of counter, with progress between them.
- `CyclopeanTombUpkeepLandChoice`: reads the lands this one source put counters on.
- `EquipoisePhaseOut`: one round for each kind of permanent.
- `JuxtaposeTieBreak`: breaks a tie inside an exchange, twice.
- `ZndrsplatsJudgmentCreatureChoice`: friends and foes choose for different acts.
- `ExileForEachLifeLost` (Lich's Mastery): one choice over the battlefield, a hand and a graveyard.
- `WinnowingChoice`: what is spared shares no creature type with the one chosen for its controller.
- `Teach`, `RedHerringExchange`: an act only that card has.
- `CreateTokenCopyOfOneOfTriggeringPermanents` (Twilight Diviner): a creature that has left can still be copied as it last existed (CR 608.2h), and `ChoosePermanentsEffect` offers only what is on the battlefield.
Why: a copy of a verb behind a prompt drifts from it in its replacements, its triggers and how it goes on.

### Each time a villainous choice is faced is a step of its own (CR 701.55c, 701.55d)
`TargetPlayerChoosesOneEffect` becomes one step for each player who faces it and, as a player reaches theirs, one for each time they face it (a replacement that repeats it applies then); the option chosen is spliced in before the next one, so it reads its own steps' results and sees what the one before did.
Owner: `TargetPlayerChoosesOneEffectHandler`, `GameQueryService.countAdditionalVillainousChoices`.
Why: the steps still to come are the progress, so nothing has to be kept or reset between the choices.

### A nested resolution that stops for an answer goes on first
Steps resolved inside another resolution without the stack (an "as this Equipment becomes attached" choice and copy) go through `EffectResolutionService.resolveNestedInCurrentResolution`: stopped for an answer, they resume first, then the outer resolution with its next effect.
Owner: `EffectResolutionService`, `GameData.parkedOuterResolutions`.
Why: the outer resolution's park would replace the nested one's and drop its later steps.

### A follow-up resolved from an answer goes inside the parked resolution (CR 608.2n)
A completion handler that resolves a carrier entry of its own ("if you do", an after-cast effect, an as-enters exchange) while the spell or ability that asked is parked uses `resolveNestedInParkedResolution` (or `resolveNestedInCurrentResolution` when it may also run mid-resolution), never plain `resolveEffects`.
Owner: `EffectResolutionService`; callers such as `CastSessionService`'s after-cast effect (`resolveAfterSuccessfulCast`), `ExchangeTextBoxesAsEntersHandler`.
Why: a plain resolution clears `GameData.pendingEffectResolutionEntry` as it ends, so the parked spell or ability never finishes and stays on the stack.

### A mana ability's prompt nests under the payment prompt (CR 605.3a)
A mana ability activated inside a payment prompt runs within `InteractionState.openNestedPromptWindow()`; the payment prompt then returns under its decision id with no SBA, parked resolution or auto-pass in between.
Owner: `GameService.activateDuringManaPayment`, `InteractionHandlerRegistry.resumeSuspended`.
Why: the game is still inside that decision.

### A mana ability with a step resolves it at once, off the stack (CR 605.3b)
From its first `ChooseColorAtResolutionEffect`, `ChooseCardEffect` or `RevealCardsFromHandEffect`, a mana ability resolves the rest through `resolveNestedInCurrentResolution` on an entry marked `StackEntry.manaAbility` (its `AwardManaEffect` multiplied and tagged as mana-ability mana, triggers held); an answer it waits for finishes it in `InputCompletionService` before a payment prompt it was activated under returns, a "you may" it makes is asked before that prompt too, and it doesn't wait on a "you may" queued before it began. The parked resolution's own "you may" and re-run flags are set aside on `GameData.ParkedResolution` until it finishes.
Owner: `ActivatedAbilityExecutionService.resolveThroughSteps`, `InputCompletionService.finishParkedManaAbility`, `EffectResolutionService.resolveNestedInParkedResolution`.
Why: its later steps read its step records (`AmountThisWay(REVEAL)`), and its mana must be there before the payment is asked again (CR 605.3a).

### A payment question is bounded by every mana ability the payer could activate (CR 605.3a)
Whether to ask for a mid-resolution or mid-cast mana payment, and its most X or count, is judged against `PotentialManaService.buildManaWindowPool`, which adds sacrifice-for-mana abilities and mana abilities paid with mana (a Signet, a filter land) to the tap sources, an ability that adds X mana for an X its cost gives it (Springjack Pasture) with the most X, each as often as its counters, life and permanents last (`AbilityActivationService.mostXOfCosts`; the plain pool counts X as 0); the prompt is listed in `GameService.isMayCostManaPayment`.
Why: the plain virtual pool counts only `{T}` mana abilities, so a payer whose mana is Blood Pet or Ashnod's Altar was never asked.

### "An opponent" named mid-flow is chosen when its instruction is applied (CR 608.2d)
A handler or completion that reaches "an opponent ..." after it has exiled, searched, revealed or asked something calls `ChosenOpponentSupport.chooseThen` with a `ChosenOpponentFollowUp` record of what it has done; with two or more opponents the controller is asked then (`PermanentChoiceContext.ChooseOpponentThen`) and the record's `ChosenOpponentContinuation` bean goes on with the answer; with one, nothing is asked (`askThen` asks among the opponents the instruction can act on). A follow-up whose `secret()` is true is not logged ("secretly choose an opponent"); a continuation that has nothing more to ask returns `Epilogue.FINISH` from `epilogue()`. With one opponent the resolution is not parked yet, so a flow that needs the resolving `StackEntry` handles that case before it asks (`ExileSelfAndReturnUnderOpponentControlEffectHandler`). An instruction that changes nothing first uses `ChoosePlayerEffectHandler.opponentToBeChosenFirst`, a composed spell `ChoosePlayerEffect.opponent()`; never the first other seat or `getOpponentId`.
Owner: `ChosenOpponentSupport`; the records of `ChosenOpponentFollowUp` list its flows.
Why: the controller chooses the opponent as the spell resolves (the Abstract Performance and Verdant Mastery rulings), knowing what was exiled or revealed.

### "May search" is asked before the search (CR 701.23a, 701.23b)
A player who may search is asked whether to search (`PendingInteraction.MaySearchLibraryChoice`, or a `MayEffect` around the search) before anything is shown; declining the pick after a yes is finding nothing, which still searches and shuffles.
Owner: `MaySearchLibraryChoiceInteractionHandler`: a yes puts the search, `chosen()`, next in the parked resolution.
Why: one decline can't say both "didn't search" (no shuffle, Boldwyr Heavyweights ruling) and "found nothing".

### An "and/or" search chooses its zones first (CR 701.23a, 701.23h)
A search of the library "and/or" another zone asks whether the library is searched (`PendingInteraction.MaySearchLibraryChoice`) before any card is shown; a searched library counts and shuffles whatever is found. An "and" search asks nothing and searches the library once.
Owner: `SearchLibraryEffectHandler` (`andOrIn(...)`, `inLibraryAndGraveyard()`), `MaySearchLibraryChoiceInteractionHandler`.
Why: reading the zones from the pick made a pick of nothing a library search and a graveyard pick none (the Dark Supplicant rulings).

### Refining a begun prompt is presentation-only
`InteractionState.replaceActiveInteraction` keeps the decision id and never changes what is decided or the legal answers: a colour greyed by `ManaChoiceNarrowingService` stays answerable. (A `ManaPaymentIntent` also holds the tap's non-mana triggers until the spell or ability is on the stack.)
Owner: `InteractionState`, `ManaPaymentIntent`.
Why: reconnect replay and answer matching break otherwise.

### How far a resolution has come is never kept on `GameData`
First choice: write the process as ordinary steps (`RepeatEffect`, `UnlessPaysEffect`, `ChooseCardEffect` and what they record), so the steps left are the progress. Else it is a kind of the sealed `EntryProgress` on the entry (`StackEntry.setProgress` / `endProgress(index)`); an entry has one open at a time, and beginning or ending another effect's throws.
Owner: `StackEntry`, `EntryProgress`; `ResolutionProgressArchTest` fails for a new holder on `GameData` that isn't named there with its reason.
Why: a holder there outlived a resolution that was cut off, and a nested resolution of the same kind overwrote it.

### Players an effect asks one after another are the entry's progress (CR 101.4)
An effect that asks several players before anything happens keeps who is left and what the others answered in `StackEntry.progress` as an immutable `PlayersAsked`, read by its own place in the entry (`playersAsked(index)`). While it is there the effect is resolved again after each answer; no `rerunCurrentEffectAfterInteraction`. The answering side only calls `GameData.answerPlayersAsked`. The effect drops players who left (`among`), and clears the slot and a stale rerun flag before it acts. Cards are only named (`DiscardFollowUp.naming`, shared with ransoms paid together) and then discarded at once. Numbers (`PlayersAsked.Number`) chosen in secret (`SecretlyChooseNumberEffect`) are neither logged nor shown before the last player answered. A payment of any amount is made in the run its answer starts, then `carriedOut`, or its player is asked again (`again`); a bidding keeps the standing bid as its one answer and each bidder goes to the end of `remaining`. A clash keeps each revealed card its player puts on the bottom (`Cards`, none for the top) and moves them together (CR 701.30c). A player asked two things in a row (discard or sacrifice, then which) answers once, after the second. A total one player divides among objects as the effect resolves (CR 608.2d), asked one object at a time, is kept the same way as a `DivisionAsked`: the effect takes the shares so far (`StackEntry.takeDivision(index)`) and keeps them again with the next object it asks about. Cards one player picks from a list are kept as a `CardPicks` (the place in the entry, which of its choices is open, the picks so far, the answer): the effect asks with `CardPicks.asking`, the answering side calls `GameData.answerCardPicks`, and the effect, resolved again, takes the answer (`StackEntry.takeCardPicks(index)`) and does its own work with it. A question whose answer needs nothing of the asking effect carries what it is for in its context instead (`CardChoiceContext.ResolutionCostPayment`, `ExileForDamage`).
Owner: `PlayersAsked`, `DivisionAsked`, `CardPicks`, `EnteringInTurn` (cards an effect puts onto the battlefield one at a time), `EffectResolutionService`, `CardChoiceHandlerService.nameCard`, `EachDiscardsOrSacrificesEffectHandler`.
Why: acting at each answer lets a later player see what an earlier one did, and splits one event's triggers.

## Resolution scratchpad

### Later steps read what happened from the scratchpad (CR 608.2c)
Every step of a `StepKind` records its `StepOutcome` (`StackEntry.recordStep`; a removal step's `DepartureResult`s) even when nothing happened; "if you do", "that many" and "those creatures" read it there (`HappenedThisWay`, `AmountThisWay`, `thisWay` / `playersThisWay`), never earlier state.
Owner: `ResolutionResults`, `StepKind`, `StackEntry`.
Why: a step that didn't happen must not count, and an older step of the same kind must not be read.

### A chosen value is the answer of a step of its own, kept on the entry (CR 608.2d)
"Choose a color / number / card type / creature type / odd or even" is a step (`Choose…AtResolutionEffect`) that only asks; `ChosenSpellValueContinuation` writes the answer on the parked entry (`StackEntry.chosenColors` and `chosenSubtypes` by chooser, `chosenParity`, `chosenCardType`, X) and the next step reads it. Several choosers get a step each, in turn order (CR 101.4). Whatever outlasts the resolution (a floating effect, delayed ability, emblem) gets the value written in when it is created (`SubjectResolutionService.bindChosenValues`, `FloatedRuleFixingService`).
A handler that picks one of several effects puts it next in the entry (`spliceSequenceSteps`) and never calls its handler: a question in the first of its steps must be answered before the second.
A handler that asks does so as its last action; the answer either does all that is left (`CappedCounterAmountContinuation`) or makes it the next step (`ResolvingEntryChoiceContinuation`, `ObjectLibraryEndContinuation`), and nothing moves before the last of several owners has answered (CR 101.4).
Owner: the `Choose…AtResolutionEffectHandler`s, `ChosenSpellValueContinuation`, `StackEntry`.
Why: an answer on `GameData` was read by whichever resolution looked first, and an effect that asked had to run again from its start.

### A run for each player reads only its own steps (CR 101.4)
`RepeatEffect.forEachPlayer` runs its steps once per player, that player bound as "that player"; each run begins from the scratchpad the steps before the loop left, and after the last run each step kind the runs recorded is their outcomes added up.
Owner: `StackEntry.beginPlayerRuns` / `beginPlayerRun` / `endPlayerRuns`, `ResolutionResults.afterRuns`, `RepeatEffectHandler`.
Why: player 1's CHOOSE or REVEAL must not be read as player 2's, while a step after the loop acts on all of them at once.

### Only a step that finishes before the next one starts may be read
An earlier step is a handler that never prompts, pauses by resolving itself again before it changes anything, or pauses at the end of its step with its result recorded by then (list: `StepKind` Javadoc's handlers); a handler that pauses mid-step by `rerunCurrentEffectAfterInteraction` or a bespoke continuation is not.
Owner: `EffectResolutionService`, the recording handlers.
Why: a later step would run before the earlier one finished, or read half its result.

### A delayed ability about a step reads that step (CR 603.7c)
"Return those cards at the next end step" / "when this leaves" after a step is `RegisterDelayedStepTriggerEffect` / `RegisterDelayedEventTriggerEffect`: its entry carries the step's outcome (`DelayedReferents.stepResults`), each card bound to its stay (`MovedCard.entryVersion`), and the number the resolution noted (`NoteAmountEffect`, `keepingNotedAmount`; CR 608.2h); "that creature" of one about another permanent than its event's is its triggering permanent (`DelayedReferents.triggeringPermanentId`).
Owner: the two registering handlers, `EventAbilitySupport.DelayedRecord`, `StackEntry.readStepResults`, `SubjectResolutionService`.
Why: a bespoke exile-and-register handler forgot the stay and returned a card that had left and come back (CR 400.7).

### A resolution pauses only at the end of a step, and what waits is data
A handler never waits inside itself for an answer, and no thread blocks on one: what is left to do is state on `GameData` or the entry, copied for simulations. A removed permanent is never put back to restore an earlier state; replay a snapshot, as the entry batch does.
Owner: `EffectResolutionService`, `StepDepartureSupport`.
Why: the simulator copies a game at an open prompt and answers it on each copy, and the order of the permanents on a battlefield matters.

### A removal step asks before anything leaves (CR 616.1)
A step removes through `DepartureService.departAsStep`; on `Pending` the handler returns and is not run again, so what follows goes through `StepDepartureSupport`. `DestructionSupport.tryDestroyAndLog` / `sacrificeAndLog` never end a step. A step departure leaves an Aura it unattached on the battlefield until the next state-based check (CR 704.5m), so a later step of the resolution can attach it elsewhere.
Owner: `DepartureService`, `StepDepartureSupport`.
Why: replacements are chosen with everything still on the battlefield; nothing is done twice.

### A removal after a change is its own step
A handler or completion that already changed the game inserts the removal as a step (`departAsStepAt`, `departAfterChoice`), unless it is the handler's last action (`destroy` / `depart`).
Owner: `StepDepartureSupport`.
Why: earlier changes and random picks are never redone.

### "Cards exiled this way" come from the entry
Follow-ups read `StackEntry.resolutionExiledCardIds`, not source-linked exile records; a free cast keeps its `sourceZone` in its mode and target contexts until it is on the stack.
Owner: `StackEntry`, `ChoiceContext.LibraryCastModeChoice`.
Why: earlier uses of the source must not be included.

### Chaotic Transformation replaces one permanent at a time
Controllers and card types are recorded before the simultaneous exile; each replacement is its own step.
Owner: `ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffectHandler`.
Why: one reveal finishes before the next.

## Sequential phases (Runed Terror)

### "This turn" state ends at its creator's cleanup step (CR 514.2)
An "until end of turn" effect is a floating effect with `Duration.UNTIL_END_OF_TURN`; the duration clock ends it at the cleanup step of the player who was active as it began. A "this turn" delayed triggered ability notes that player too (`GameData.addDelayedAbility`, the only way to register one; `endsAtThisCleanup`), and what happened "this turn" ends with that player's turn history (`GameData.endTurnHistoryOf`).
Owner: `DurationClock`, `GameData`, `TurnCleanupService`.
Why: a "this turn" record that doesn't know its active player ends at another player's cleanup step.

### Each player's phase is an entry of its own (CR 500.8, 500.11)
When a phase ends or is skipped while Runed Terror's effect is active, `TurnRecords.upcomingPhases` is given one entry per player for that phase and each later one of the turn, and the player of the entry taken next becomes the active player. An added phase carries its player and stays directly after that player's own phase; "after the second main phase" means that player's. When the effect ends, the other players' entries are dropped. Combat phases are renumbered both times (`GameData.changeUpcomingPhases`).
Owner: `TurnProgressionService.enterNextPhase`, `GameData.takePhasesSequentially` / `stopTakingPhasesSequentially`, `UpcomingPhases`.
Why: a fixed order beside the list ignored skipped phases and gave added ones to the wrong player.

### "First" and "second" phases are counted for the player whose phase it is
The turn is that of the player taking the phase, so "first combat phase", "second main phase" and "before attackers are declared" ask `GameData.isFirstCombatPhase`, `isSecondMainPhase` and `isBeforeFirstCombats`. `combatPhasesThisTurn` runs on over all players and only says which combat phase a waiting effect belongs to.
Owner: `GameData.countCombatPhase` / `countMainPhase` / `reachCombatStep`.
Why: read as the running number, the player who comes second has no first combat phase.

### A partly used shield keeps its place
Using part of a shield ("prevent the next 3 damage") replaces its floating effect with a reduced copy through `GameData.reduceShield` (`replaceFloatingEffect`), keeping its place and timestamp; several "can't go below" floors (`DamageLifeFloorEffect` floated on a player) are separate floating effects and the strongest applies.
Owner: `GameData`, `GameQueryService`.
Why: a shield that moved last would be offered in the wrong order; a weaker floor must not outlive or override the stronger one.

## Unverified

- Ruling text not confirmed: "(Runed Terror ruling, CR 514.2)" and "the Runed Terror ruling that an "each of your turns" permission resets after that player's ending phase".
