# Replacement and damage

Replacement and prevention ordering, death replacements, damage events, losing the game, token-creation replacements.

## Deaths and losses

### Single kill-site for damage (CR 704.5f, 704.5g, 704.5h)
Damage code only records (marked damage, deathtouch flag, counters); never destroy inline from a damage path or duplicate the lethality check.
Owner: `StateBasedActionService` (`performStateBasedActions`).
Why: damage deaths are state-based actions, performed together.

### Single gate for losing the game (CR 104.3)
Every site ending the game on a loss calls `resolveLoss` and finishes only on `LossOutcome.LOSES`; nothing else calls `canPlayerLoseGame` (`LossDispatchRatchetTest`). Win effects use `canPlayerWinGame` and raise no loss.
Owner: `GameOutcomeService` (`resolveLoss`); a new loss replacement is a `LossReplacer` bean.
Why: a hand-rolled check skips loss replacements (Lich's Mirror).

## Ordering replacement and prevention effects

### One ordering service for every modifiable event (CR 616.1)
Damage, land mana, life gain, mills and token creation are `ReplacementEvent`s: the chooser is asked unless one option applies or all are `pure` and every order ends the same; options are re-collected after each application (CR 616.1f), applied keys never return (CR 614.5), self-replacements go first (CR 616.1a).
Owner: `ReplacementOrderService` (`run`).
Why: the affected player picks the order when it matters.

### A new replacement is a rule in a candidate bean
Add it to a `ReplacementCandidateSource` bean under `service/effect/replacement/`, never as a step or a pre-check in a damage or creation path (protection, source and spell shields, "prevent all damage by creatures" are pool rules too); `applicable` and a pure option's `transform` must not touch the game (they run in one query scope), and a rider, consumed shield or prompt makes an option non-`pure`. An option's `key` is unique among the options of one event and is what the answer and the AI's preview (`ReplacementOptionPreview.key`) match; its label is `GameText` naming each object with `FaceDownVisibility.ref` (a damage rule uses `DamageContext.sourceName()` / `ref(permanent)`), never a rendered name, and labels that read the same are numbered per reader by `ChoiceOption.labelsFor`. Dealing the damage (`DamageSupport.finishPlayerDamage` / `finishPermanentDamage`) is not a replacement.
Owner: `ReplacementCandidateSource`; `DamageCandidateSource` for damage.
Why: an effect applied outside the pool is applied in a fixed order, or twice.

### Effects pass the unmodified damage amount
Multipliers and "plus N" bonuses are pool options, one per effect instance (`multiplierRule`, `bonusRule`). Nothing multiplies damage outside the pool (`DamageMultiplierRatchetTest`).
Owner: `DamageSupport`; `DamageModifiers` (`GameQueryService.damageModifiers()`), whose `DamageMultiplier` / `DamageBonus` lists `PermanentDamageModifiers` and `PlayerDamageModifiers` offer; `DamageBonusGrant`. In a unit test over a mocked `GameQueryService`, `ActiveStaticEffectStubs.stub` makes it a mock that changes nothing.
Why: the recipient may apply a multiplier between two bonuses.

### A replacement that makes the permanent leave asks first (CR 616.1f)
A step that destroys or sacrifices instead of dealing damage (Kill-Suit Cultist) declares the departure, whose questions are answered before the step applies.
Owner: `CreatureDamageStep` (`departs`), `DamageSupport` (`askBeforeDamageDeparture`).
Why: the destruction is the modified event; its replacements apply.

### A resolving effect sees the damage and mill it really caused
An effect's damage and mills are journaled; when one prompts, the effect is resolved again and replays what already happened.
Owner: `DamageJournalService`; `GraveyardService` (`resolveMillPlayer`) for mills.
Why: "if it was dealt damage this way" reads the real result.

### A draw is two kinds of event: the instruction, then each draw (CR 121.2, 121.2a, 121.6)
`DrawService.resolveDrawCards` hands a `DrawInstructionEvent` (the number of cards) and then, for each card, a `DrawEvent` to `ReplacementOrderService`. Only effects that refer to the number of cards modify the instruction (Quantum Riddler, Alms Collector: `DrawInstructionReplacements`); every other draw replacement is an option of a `DrawCandidateSource` bean in `service/effect/replacement/draw/`, which only collects options (key, label, what happens instead). A replacement does its thing and marks the event replaced; the drawer is asked whenever two apply (CR 616.1). Dredge alone keeps its own optional graveyard prompt (`GraveyardChoiceDestination.DREDGE`, pick a card or decline). Winning on an empty library (Laboratory Maniac) is an ordinary option while the library is empty.
Owner: `DrawService` (`draw`, `answerReplacementOrder`), `DrawCandidateSource`. A new draw replacement kind joins one of the beans or is a new bean; most are a `DrawReplacementEffect` payload.
Why: applying whichever is found first decides for the player (Shared Fate before Sages of the Anima).

### What already applied to a draw travels in its event (CR 614.5)
`DrawEvent.appliedKeys` holds the keys (`<Family>:<permanent, floating effect or card id>`) of the effects that applied, `declinedKeys` those the player declined; `spentKeys()` is both. A replacement that draws instead calls `DrawService.resolveDrawCards(gameData, playerId, count, draw.spentKeys())`, never a bare draw, so what already applied doesn't apply again and everything else does (a second Chains of Mephistopheles, another doubler, an Alms Collector). A payload entry carries them in `StackEntry.drawReplacementsApplied`, a waiting draw in its `PendingCardDraw`, an open offer or prompt in its effect or interaction (`OfferedDrawReplacementEffect`, `GraveyardChoice.draw`, `DrawFromLibraryPositionChoice.draw`): nothing about the current draw is kept in `GameData`.
Why: a draw can stop for an answer at any point, and then no call stack remembers what applied. Permanent ids, not card ids: token copies can share a card.

### A replaced draw's cards are drawn, but none is "that card" (CR 614.6)
The cards a draw's modified event draws count as drawn by the instruction (its DRAW step, `CardsDrawnThisResolution`); a "that card" reader also requires that the effects applied to the card's draw (`TurnRecords.replacementsAppliedToDraw`) are exactly those of the drawing instruction's own event: none for a spell's or ability's, `drawReplacementsApplied` for a draw replacement payload's. So a payload's "they draw a card and reveal it" (Breathstealer's Crypt) reveals its own card, and the instruction whose draw it replaced has no "that card" (CR 121.6c).
Owner: `DrawService.completeDrawCard`, `DrawCardEffectHandler`.
Why: The Royal Scions' and Ancient Excavation's rulings count replaced draws; Pact Weapon's ruling has no "that card".

### A draw replacement's effects finish before the next draw (CR 121.6b)
A `RegisterNextDrawReplacementEffect` or a static `DrawReplacementEffect` replaces a draw by resolving its effects as a no-stack entry marked `StackEntry.drawReplacement`, nested in whatever resolution is under way; while it is parked for an answer the rest of the draw sequence waits (`DrawService.drawReplacementResolutionPending`), and once it finishes the waiting draws are drawn before the resolution the draws belonged to resumes.
Owner: `PayloadDrawReplacements`, `DrawService` (`drawChoicePending`), `InputCompletionService` (the parked-resolution loop).
Why: a choice in the payload (Words of Wind's, Words of Waste's) must not let the next draw or the outer spell go first.

### "Whenever [a source] deals damage" triggers once per source and damage event (CR 603.2c)
What one source deals by separate instructions of a spell or ability is dealt in separate events, so each triggers with its own amount; the steps of a simultaneous sequence are one event, and all the source deals in it is one total, whoever is dealt it. Damage an Equipment deals through the creature's ability is the Equipment's (CR 120.1).
Owner: `DamageSupport` (`addDamageDealt`, `flushDamageDealt`), `DamageDealtTriggers`.
Why: added up per resolution, an ability that deals damage twice would trigger once.

### A masked creature is turned face up before it deals or is dealt damage
Illusionary Mask's replacement turns a creature cast face down with it face up before it deals damage, combat or noncombat, or is dealt damage; one that can't be turned face up (Karlov Watchdog) deals or takes it face down.
Owner: `CombatDamageService` (combatants), `DamageSupport` (`turnMaskedSourceFaceUp`, the recipient in `finishPermanentDamage`).
Why: the replacement applies to every damage event the creature is part of.

### Combat damage is one event per recipient (CR 510.2)
Each recipient's damage is one `DamageEvent` with a `DamagePortion` per source, run in APNAP order of choosers; a prompt parks the step (`GameData.combatRecords.waitingDamage`), and `TurnProgressionService.resolveAutoPass` deals its damage once the last choice is answered, before any player gets priority (CR 510.3). Prevention, lifelink and "deals combat damage to a player" abilities use the event's own recipient, not the defending player.
Owner: `CombatDamageService` (`processCollectedCombatDamage`).
Why: a step's combat damage is dealt at once; a myriad copy may damage another opponent.

### Combat damage has its results through the same code as noncombat damage (CR 120.3)
Never give combat damage a result of its own in `CombatDamageService`: it only gathers what its events' replacement and prevention effects left (`CombatDamageState.finishedEvents`), joins what one recipient is dealt, redirected damage included, and hands it to `DamageSupport.dealCombatDamage`. That returns one `DamageDealtEvent` per source and recipient, the only thing the step's triggers, commander damage, monarch and initiative read. `endCombatDamageEvent` then puts the counters, takes the life, gains the lifelink and proliferates; while it waits for a player the step stays parked with `CombatDamageState.damageDealt`, and no state-based action is checked and nothing triggers. A result only combat damage has (toxic) asks `DamageEvent.combat()`.
Owner: `DamageSupport` (`finishPermanentDamage`, `finishPlayerDamage`, `dealCombatDamage`, `endCombatDamageEvent`), `CombatDamageService` (`finishCombatDamageStep`, `dealStepDamage`).
Why: a rule about what damage does then holds for both kinds.

### A "prevent damage" is data a matcher judges
Every prevention, static or resolved, is one `PreventDamageEffect`: a `DamageMatch` (which damage), a `PreventedAmount` (how much of it) and a `PreventionRider` (what else it does). Never add an effect class, a pool rule, a flag on `GameData` or a `GameQueryService` query for another combination of recipients, sources and combat/noncombat; add a field to `DamageMatch` only when no `PermanentSubject`, `PlayerSubject` or source filter can say it.
Owner: `PreventDamageEffectHandler` (floats a resolved one with what it named written in), `DamageModifications` (finds the effects in force), `DamageMatcher` (judges the match as the damage would be dealt, CR 615.1), `DamagePreventionRules` (their options).
Why: every such ability then works for players, permanents, combat, noncombat damage and last-known sources alike.

### A redirection is the same data with a destination
"Is dealt to [Y] instead" is one `RedirectDamageEffect`: the `DamageMatch` and `PreventedAmount` of a prevention and where the damage goes. Never write it as a prevention that deals damage: the source stays the source and combat damage stays combat damage (CR 614.9). One about all the damage a recipient is dealt is one option for the whole event; one about a source, or whose destination is the source's controller, is an option per source.
Owner: `RedirectDamageEffectHandler` (floats a resolved one), `DamageRedirectionRules` (their options), `DamageSupport.redirect` and `CombatDamageService.redirect` (deal what they moved), `DamagePreventionService.isRedirectDestination`.
Why: a redirection and a prevention that name the same damage must agree on what it is.

### A prevention is an option of its own only when it can matter which applies
All that prevent everything and do nothing else are one option. One that prevents a part, is used up, or has a rider is an option per effect; of floating ones that are equal in every way (`Applicable.interchangeableWith`) only the oldest is offered, so two activations of one card ask nothing.
Owner: `DamagePreventionRules`.
Why: `ReplacementOrderService` asks whenever several options that aren't pure are left.

### Which source's damage a limited shield takes is chosen (CR 615.7)
When a whole-event prevention or redirection takes only part of several sources' damage, the event stays `undivided` until its chooser divided that amount, one source at a time, before anything else applies. Redirected damage is dealt once it is divided, all of it together.
Owner: `DamageEvent` (`withPrevented`, `withRedirectionToDivide`), `DamageDivisionSource`.
Why: it decides lifelink, deathtouch and each source's damage triggers.

### A prevention that also does something else applies to unpreventable damage (CR 615.12)
"Prevent that damage and [put that many counters]" acts on all the damage and prevents only the preventable part: give its rider `countingUnpreventable()`. "For each 1 damage prevented this way" is a plain prevention.
Owner: `PreventionRider` (`evenIfNotPrevented`), `DamagePreventionRules`, `DamageCandidateSource` (`wholeView`).
Why: one combat event can mix both kinds of damage.

### A "next time that source would deal damage" shield prevents one instance (CR 615.8)
Each `onlyNextTime()` prevention is an option of its own. All damage a source deals in one damage event or combat damage step is one instance, so a used one keeps applying until that ends. What a prevention does for the damage it prevented is its `PreventionRider`, done once for the event (CR 615.5), per recipient or per source only when the text says so.
Owner: `DamagePreventionRules`, `PreventionRiders`.
Why: Awe Strike's life gain is one event, whatever the creature damaged.

### Redirected damage runs through the new recipient's pool (CR 614.9)
Source-side and global effects already applied, and every redirection effect that already moved the damage, stay spent (CR 614.5); the new recipient's own effects still apply. A fought or bitten permanent's damage sent to a player is dealt through that permanent's own entry (CR 120.1).
Owner: `RedirectedDamageRules` (`staysSpent`), `DamageEvent` (`redirectedTo`, `dealtThrough`).
Why: a doubler must not apply twice, and two redirections that send damage to each other would never end.

### Replaced land mana is final
A color chosen after a land's replacements applied is marked `withReplacementsApplied()`.
Owner: `LandManaReplacementService`.
Why: False Dawn's color change must not apply twice.

## Token creation

### Token creation is one ordered event (CR 616.1)
The creating player orders count, addition, kind and Jinnie Fay replacements; create through `applyCreateToken` or `TokenCopySupport`, never multiply a count yourself. Tokens of an ordered event are marked `Permanent.tokenKindReplacementsApplied` so entering doesn't replace them again (CR 614.5).
Owner: `PermanentControlSupport` (`applyCreateToken`), `TokenCopySupport`.
Why: a doubler applied after an addition doubles the added tokens too.

### The replacements are those of the player the tokens are created under
A change of who creates them (Crafty Cutpurse) applies first, and that would-be controller orders them; a change of who they enter under (Gather Specimens) applies after the creation's replacements, so it never decides whose doublers, additions or kind replacements apply.
Owner: `GameQueryService` (`resolveTokenCreationController`, `tokenCreationReplacements`), the `replacement/token` candidate sources, `ReplacementOrderService` (the chooser).
Why: the Crafty Cutpurse and Chatterfang rulings.

### Applicability is judged against the event as it stands (CR 616.1f)
A replacement that didn't apply becomes an option once another adds a token it applies to; added blueprints share constants so equal outcomes need no prompt.
Owner: `TokenAdditionReplacements`, `TokenCreationReplacements`, `TokenCreationReplacementSupport`.
Why: Worldwalker Helm adds a Map once the event creates an artifact token.

### First-token-creation replacements are offered where a token copy is created
Every token-copy creation offers its creating player's Esix, Mirrormind Crown or Moonlit Meditation first, parks the built event and finishes it on the answer; creations the effect goes on to make wait behind it. Substitutes are created on the resolving entry without a second offer.
Owner: `TokenCopySupport` (`answerFirstCreationReplacement`), `EsixTokenReplacementSupport` (`parkCreation`).
Why: re-running the creating effect would repeat what it did before creating (an exile, a destruction, a random pick).

### Replaced and added tokens keep the creating effect's instructions
In a token-copy event, substitutes and added tokens get the effect's riders, attack target and per-card instructions, but not the copy exception or copy rider.
Owner: `TokenCopySupport` (`createCopiesAfterReplacementOrder`), `TokenCopyBatch`.
Why: they aren't copies, but "those tokens gain haste" applies (rulings).

### Tokens a replacement added stay marked as added
An addition's tokens are `TokenGroup.added` groups, and stay added when a kind or Jinnie Fay replacement replaces them; their ids are recorded on the resolving entry, which `createdByEffectThisResolution()` leaves out.
Owner: `TokenCreationEvent.TokenGroup`, `PermanentControlSupport`, `TokenCopySupport`, `StackEntry.recordAddedByReplacement`.
Why: "attach this to it" (CR 702.92a) names the effect's own token, never Chatterfang's Squirrel.

### Follow-ups on created tokens run after the creation finishes
Pass the follow-up as `TokenCopyBatch.afterEntry` or splice it as the next step (`AttachCreatedTokensToHostsEffect`, `LinkCreatedTokensToExiledCardsEffect` read the entry's created permanents; a card's later steps read them as `createdThisResolution()`), and look permanents up through the game given.
Owner: `TokenCopySupport` (`createTokenCopiesThen`), `StackEntry` (`insertEffectsToResolve`).
Why: a creation may pause; the follow-up must see every token once.

### Attack targets are chosen after the replacements (CR 508.4)
Once the event is final, each token made attacking is set `enterAttacking(true)` with its target or `entryAttackSide` (myriad: its opponent's) and what it attacks is chosen with its as-enters choices, before any token enters.
Owner: `PermanentControlSupport.prepareToken`, `TokenCopySupport`, `PreEntryChoiceSupport`.
Why: doubled and added tokens each get a choice and enter together.

## Death replacements and departures

### What replaces a zone change is one list (CR 616.1)
"… instead" of a graveyard, or of leaving the battlefield, is a `MoveReplacement` a source in `service/effect/replacement/move` lists for a `ZoneMoveEvent`: the moving object's own, permanents', lasting ones. A source only names the new destination and the `MoveRider`s; a new effect is one entry there, and nothing else decides where the object goes. `outcomes` orders every distinct end: card-keeping first, then plain exile, then exiles with riders (the AI takes the first). One is applied; several are one `ZoneMoveChoice` of the object's controller, or owner when it has none.
Owner: `ZoneMoveReplacementService` (`outcomes`), `PermanentRemovalService.placeDeparted` (carries one out for a permanent).
Why: a fixed pipeline order must not override the choice, and a question is asked only when the order can change the result.

### A card or permanent whose mover can't stop to ask is held until its controller has chosen (CR 616.1)
`GraveyardService.addCardToGraveyard` (any card) and `putSpellIntoGraveyard` (a spell leaving the stack, resolving or not) ask `ZoneMoveReplacementService.outcomes`. One outcome is applied at once. With several the card waits outside every zone (`GameData.heldMoves`) and the call returns `false`, which is right whatever the answer: the graveyard is never among a card's several outcomes. Before the next step of the resolution, a state-based check, a draw or anybody's priority, `HeldMoveService.askNext` asks the choosers in APNAP order; after the last answer the cards arrive in one batch, each with the cause it left with (`RulesEventLog.awaitArrival`). One answer can settle the alike cards after it too, and the owner orders those that go to the bottom of a library together (CR 401.4). A permanent leaves the battlefield at once and is held the same way (`HeldMove.Departed`, `PermanentRemovalService.arrive`); until it arrives its departure names a zone it can go to, never the graveyard. A destruction several effects would replace is held with its permanent on the battlefield (`GameData.heldDestructions`), since each of them keeps it there. A later step's "milled this way" or "discarded this way" therefore reads each card where it really went. What a spell brings along (flashback, rebound, a `SpellExileReplacement` a trigger gave it, its exile and bottom-of-library flags) is listed by `SpellMoveReplacements`. Omen, Adventure and a spell's own move instruction come before all of this (CR 614.15).
A commander that would go to a hand or library is held too (CR 903.9b), whatever moves it: the hand, library and command-zone lists hold it as it is added (`GameData.holdCommander`), and its owner's outcomes are that zone and the command zone. A batch a held permanent left in is matched for triggers only once it has arrived, with the look-back snapshots of what left with it (`GameData.matchArrivedDepartures`, CR 603.10a), so nothing sees a commander "returned to a hand" that went to the command zone.
Owner: `HeldMoveService`, `GraveyardService.place`, `DepartureService.continueHeldDestructions`.
Why: a card moves from too many places to stop each of them for an answer. Code that gathers every card in the game (restart, subgame, simulation copy) must gather held ones too.

### Departures are batches, asked before anything leaves
What becomes of each member (`MoveOutcome`) is settled in the choose stage; performing the batch only carries it out. Whatever the zone, a permanent leaves through a `DepartureBatch` whose `DepartureIntent`s name a `Destination`, by `depart` / `departNow`; `removePermanentTo…` is a batch of one that can't stop for an answer. Anything done per permanent (its log, a delayed return) goes into `Hooks.afterEach`, which says where it really went; questions are answered in APNAP order while every member is on the battlefield. Prefer asking first: a handler that reads where a permanent went, or does more with it, marks itself `AsksDeathReplacementsFirst`. Where the caller can't be stopped and rerun, the permanent is held (entry above) and the caller goes on.
Owner: `DepartureService`.
Why: permanents of one event leave together, each with its chosen replacement.

### State-based deaths of one check are one batch (CR 704.3)
It waits in `GameData.pendingDepartureBatch` while a question is open; Auras whose graveyard move has a question are left for it (CR 704.5m).
Owner: `StateBasedActionService`, `PermanentRemovalService` (`aurasLeftForStateBasedDepartures`).
Why: a replacement whose source dies in the same batch still applies.

### Only handlers that change nothing before their first removal may rerun
`AsksDeathReplacementsFirst` marks them; a question stops the handler and it is resolved again with the answers. Any removal closes the window; a re-entrant handler asks before clearing its progress.
Owner: `AsksDeathReplacementsFirst`, `EffectResolutionService`.
Why: a rerun repeats every change made before the question.

### Choice completions and costs that kill ask first too (CR 601.2h)
An answer that changes nothing before it removes is completed again from a stored replay (a second removal gets its own window); casts, activations, attack and block costs ask before any cost is paid.
Owner: `PermanentChoiceHandlerService` (`runAskingDeathReplacementsFirst`), `DepartureService` (`askBeforePayment`).
Why: a payment or completion can't stop halfway.

### A sacrifice replacing life loss is asked before any life changes (CR 119.4, 119.5, 120.3a)
Loss, payment, a lowered total and damage to a player all ask Lich's Duel Mastery's sacrifice first: compute every loss, then `applyLifeLosses` / `askBeforeLifeTotalsChange`, or insert the loss as its own step.
Owner: `LifeSupport`; `DepartureService` (`askBeforeEvent`) outside a window.
Why: the first life total that changes closes the rerun window.

## Damage events of a resolution

### Each effect is its own damage event unless declared simultaneous
`SequenceEffect.simultaneous`, `Card.addSimultaneousSpellEffects` and `addSimultaneousTrigger` share one event; a card dealing damage at the same time must use them (`EFFECTS_QUICK_REFERENCE.md`).
Owner: `StackEntry` (`damageEventAt`), `DamageSupport` (`beginDamageEvent`).
Why: it decides how often preventions and triggers apply.

### A handler's damage is all dealt at once; damage dealt later is a step of its own
Damage dealt at different times in one instruction ("repeat this process", Mana Clash) needs a step for each time: the handler adds the damage and the next round with `insertEffectsToResolve`. Damage dealt "for each" of something is one amount, never a loop of small ones. Each prevention effect's own damage (CR 615.5) is an event of its own.
Owner: `DamageSupport` (`flushDamageDealt`), `PreventionRiders` (`applyPending`).
Why: "is dealt damage" abilities see everything one event deals as dealt at once (CR 603.2c).

### Simultaneous damage is combined before it is dealt
One event's damage is held and dealt as one event per recipient, one total per source; a handler gets the unmodified amount back for held damage.
Owner: `DamageSupport` (`endOpenDamageEvent`).
Why: a prevention applies once, and no step sees what another dealt.

### The counters damage results in are put together, once ordered (CR 120.4c, 616.1)
The -1/-1 and poison counters of a damage event are held and put as it ends: one player's sources put one placement on each permanent or player, so a replacement applies to all of it once (Vizier of Remedies' ruling), and the affected player orders the replacements where that matters. Noncombat: `GameData.pendingDamageCounters`, put by `endOpenDamageEvent` before the lifelink gains. Combat: the same list, put by `endCombatDamageEvent` once all of the step's damage is dealt; the parked step goes on with the answer (`AfterPlannedCounters.CombatDamage`), before any state-based action. Combat damage isn't an effect (`CounterCause.COMBAT_DAMAGE`).
Owner: `DamageSupport` (`holdDamageCounters`, `putDamageCounters`, `endCombatDamageEvent`).

### Damage several sources deal one recipient at once is one event for it (CR 603.2c, 615.13)
An effect's several dealers deal through `dealAtOnce`, which gathers their damage and deals it as a simultaneous event's is: one `DamageEvent` per recipient with a `DamagePortion` per source (`DamageEvent.together`), so a shield counter is used once. One sentence that deals damage to two recipients ("2 damage to any target and 3 damage to you") is a `SequenceEffect.simultaneous`, `addSimultaneousSpellEffects` or `addSimultaneousTrigger`, never two effects in a row. A rule about the source stays per source, or `wholeInCombat` when only combat has judged the sources already. Each portion gets its own source's results; the damage abilities see every hit of the damage event together (`DamageDealtEvent.DealtTogether`, matched as the event ends). A handler reads what was dealt after `dealAtOnce` returns.
Owner: `DamageSupport` (`dealAtOnce`, `dealTogether`, `finishDamage`), `DamageDealtTriggers`.
Why: "whenever this is dealt damage" triggers once (the Boros Reckoner ruling), as in the combat damage step.

### Lifelink gains life once per source per damage event (CR 702.15b)
Apply lifelink through `checkDamageLinks`, never `LifeSupport.applyGainLife` directly.
Owner: `DamageSupport` (`checkLifelink`, `flushLifelinkGains`).
Why: "whenever you gain life" fires once.
