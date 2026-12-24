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
Multipliers and "plus N" bonuses are pool options, one per effect instance (`multiplierRule`, `bonusRule`); `applyDamageMultiplier` is only a prediction (`DamageMultiplierRatchetTest`).
Owner: `DamageSupport`; `GameQueryService.DamageMultiplier` / `DamageBonus` lists; `DamageBonusGrant`.
Why: the recipient may apply a multiplier between two bonuses.

### A replacement that makes the permanent leave asks first (CR 616.1f)
A step that destroys or sacrifices instead of dealing damage (Kill-Suit Cultist) declares the departure, whose questions are answered before the step applies.
Owner: `CreatureDamageStep` (`departs`), `DamageSupport` (`askBeforeDamageDeparture`).
Why: the destruction is the modified event; its replacements apply.

### A resolving effect sees the damage and mill it really caused
An effect's damage and mills are journaled; when one prompts, the effect is resolved again and replays what already happened.
Owner: `DamageJournalService`; `GraveyardService` (`resolveMillPlayer`) for mills.
Why: "if it was dealt damage this way" reads the real result.

### A replaced draw's cards are drawn, but none is "that card" (CR 614.6)
The cards a draw's modified event draws count as drawn by the instruction (its DRAW step, `CardsDrawnThisResolution`); a "that card" reader also requires the card in `GameData.unreplacedDrawnCards`, which only a draw no replacement changed writes, keyed to the event the drawing instruction is part of (none for a spell's or ability's; a draw replacement payload's `drawReplacementsApplied` for the payload's own draw instruction, which `DrawService` performs one event deep). So a payload's "they draw a card and reveal it" (Breathstealer's Crypt) reveals its own card, and the instruction whose draw it replaced has no "that card" (CR 121.6c).
Owner: `DrawService` (`drawEventDepth`, kept past a draw choice by `PendingCardDraw.endOfModifiedEvent`; the plain-draw fallthrough), `DrawCardEffectHandler`.
Why: The Royal Scions' and Ancient Excavation's rulings count replaced draws; Pact Weapon's ruling has no "that card".

### A draw's replacements are chosen among all at once (CR 616.1)
Every replacement that would modify a draw (static and next-draw ones, skips, exile-style, look-at-the-top, doublers, Forbidden Crypt, Out of the Tombs' empty-library return, Notion Thief, Plagiarize, Blood Scrivener, each card that could dredge, ...) is one option of a single choice the drawing player makes before any applies; with only one it applies unasked, except that dredge alone keeps its own optional graveyard prompt (`GraveyardChoiceDestination.DREDGE`, pick a card or decline). The draw a chosen one makes instead (Notion Thief's, Enduring Renewal's "otherwise, draw a card") goes through the ones that still apply (CR 616.1f), the applied one excluded (CR 614.5). A replacement that makes several draws of one (a doubler, Blood Scrivener, Bard's first draw) makes one instruction of that many cards: `resolveDrawCards(gameData, playerId, count, applyingToCurrentDraw(...))`, never a direct `performDrawCard`, so an Alms Collector sees it (CR 616.2) and every other doubler applies to each of its draws.
Owner: `DrawService` (`collectDrawReplacementOptions`, `resolveChosenDrawReplacementSource`; a new draw replacement kind needs both).
Why: applying whichever is found first decides for the player (Shared Fate before Sages of the Anima).

### What changes the number of cards applies to the whole draw instruction first (CR 121.2a)
Quantum Riddler and Alms Collector are applied by `DrawService.resolveDrawCards` before any draw of the instruction is considered, in the order the drawer chooses when more than one applies (`ChoiceContext.DrawReplacementSourceChoice.instruction`), each once for the event: the set of sources already applied goes on into the draws they make.
Owner: `DrawService` (`resolveDrawCards`, `applyQuantumRiddler`, `resolveOpponentDrawTwoOrMoreReplacement`).

### A draw replacement applied once stays applied past a draw choice (CR 614.5)
A Notion Thief already applied to a draw is remembered for the player it made draw (`GameData.pendingDrawExtraRedirectsApplied`) while an optional replacement of that draw is answered, and forgotten as that player's next draw begins.
Owner: `DrawService` (`drawAsRedirectedExtraDraw`, `resolveDrawCardInternal`).
Why: a paused chain resumes without the call stack that held what was applied.

### A draw replacement's effects finish before the next draw (CR 121.6b)
A `RegisterNextDrawReplacementEffect` or a static `DrawReplacementEffect` replaces a draw by resolving its effects as a no-stack entry marked `StackEntry.drawReplacement`, nested in whatever resolution is under way; while it is parked for an answer the rest of the draw sequence waits (`DrawService.drawReplacementResolutionPending`), and once it finishes the waiting draws are drawn before the resolution the draws belonged to resumes.
Owner: `DrawService` (`resolveDrawReplacementEffects`, `drawChoicePending`), `InputCompletionService` (the parked-resolution loop).
Why: a choice in the payload (Words of Wind's, Words of Waste's) must not let the next draw or the outer spell go first.

### A draw a replacement's effects make isn't replaced again by what already applied (CR 614.5)
The payload entry carries the cards whose replacements already applied to, or were declined for, the draw it replaced, its own included (`StackEntry.drawReplacementsApplied`). A draw the payload makes reads them from the resolving entry, keeps them on a waiting `PendingCardDraw`, and holds them for that draw in `GameData.drawReplacementsAppliedToCurrentDraw`, where `drawReplacementDeclined` skips them (a doubler, Blood Scrivener, Quantum Riddler or Alms Collector is recorded there by its permanent's id, since token copies can share a card's); every other replacement still applies (a second Chains of Mephistopheles, another Aladdin's Lamp), and the draw isn't an unreplaced one.
Owner: `DrawService` (`resolveDrawReplacementEffects`, `resolveDrawCardInternal`, `replacementsAppliedByResolvingPayload`).
Why: the payload can park for an answer (Chains' discard, Lamp's look), so the draw it makes later has no call stack that remembers what applied.

### "Whenever a source deals damage" triggers once per source and damage event (CR 603.2c)
What one source deals by separate instructions of a spell or ability is dealt in separate events, so each triggers with its own amount; the steps of a simultaneous sequence are one event.
Owner: `DamageSupport.accumulateSourceDamageForReflection` (`damageEventKey`), `PendingSourceDamage`.
Why: added up per resolution, an ability that deals damage twice would trigger once.

### "Whenever enchanted creature deals damage" triggers once per damage event (CR 603.2c)
All the noncombat damage a permanent deals in one damage event is one occurrence for its Auras, whoever is dealt it: add it to `GameData.pendingDamageDealtByPermanents` where the damage is dealt, once per recipient whatever its types. It is matched as `DamageDealtEvent.DealtByCreature` as the event ends, like lifelink. Damage an Equipment deals through the creature's ability is the Equipment's (CR 120.1).
Owner: `DamageSupport` (`addDamageDealtByPermanent`, `flushDamageDealtByPermanents`, `dealingPermanent`), `CombatDamageTriggers` (`dealt`) for a combat damage step.
Why: the ability names no recipient, so the total is "that much".

### A masked creature is turned face up before it deals or is dealt damage
Illusionary Mask's replacement turns a creature cast face down with it face up before it deals damage, combat or noncombat, or is dealt damage; one that can't be turned face up (Karlov Watchdog) deals or takes it face down.
Owner: `CombatDamageService` (combatants), `DamageSupport` (`turnMaskedSourceFaceUp`, the recipient in `finishPermanentDamage`).
Why: the replacement applies to every damage event the creature is part of.

### Combat damage is one event per recipient (CR 510.2)
Each recipient's damage is one `DamageEvent` with a `DamagePortion` per source, run in APNAP order of choosers; a prompt parks the step (`GameData.pendingCombatDamageState`), and `TurnProgressionService.resolveAutoPass` deals its damage once the last choice is answered, before any player gets priority (CR 510.3). Prevention, lifelink and "deals combat damage to a player" abilities use the event's own recipient, not the defending player.
Owner: `CombatDamageService` (`processCollectedCombatDamage`).
Why: a step's combat damage is dealt at once; a myriad copy may damage another opponent.

### Combat damage has its results through the same code as noncombat damage (CR 120.3)
Never give combat damage a result of its own in `CombatDamageService`: it only gathers what its events' replacement and prevention effects left (`CombatDamageState.finishedEvents`), joins what one recipient is dealt, redirected damage included, and hands it to `DamageSupport.dealCombatDamage`. That returns one `DamageDealtEvent` per source and recipient, the only thing the step's triggers, commander damage, monarch and initiative read. `endCombatDamageEvent` then puts the counters, takes the life, gains the lifelink and proliferates; while it waits for a player the step stays parked with `CombatDamageState.damageDealt`, and no state-based action is checked and nothing triggers. A result only combat damage has (toxic) asks `DamageEvent.combat()`.
Owner: `DamageSupport` (`finishPermanentDamage`, `finishPlayerDamage`, `dealCombatDamage`, `endCombatDamageEvent`), `CombatDamageService` (`finishCombatDamageStep`, `dealStepDamage`).
Why: a rule about what damage does then holds for both kinds.

### A "prevent damage" is data a matcher judges
Every prevention, static or resolved, is one `PreventDamageEffect`: a `DamageMatch` (which damage), a `PreventedAmount` (how much of it) and a `PreventionRider` (what else it does). Never add an effect class, a pool rule, a flag on `GameData` or a `GameQueryService` query for another combination of recipients, sources and combat/noncombat; add a field to `DamageMatch` only when no `PermanentSubject`, `PlayerSubject` or source filter can say it.
Owner: `PreventDamageEffectHandler` (floats a resolved one with what it named written in), `DamagePreventions` (finds the effects in force), `DamageMatcher` (judges the match as the damage would be dealt, CR 615.1), `DamagePreventionRules` (their options).
Why: every such ability then works for players, permanents, combat, noncombat damage and last-known sources alike.

### A prevention is an option of its own only when it can matter which applies
All that prevent everything and do nothing else are one option. One that prevents a part, is used up, or has a rider is an option per effect; of floating ones that are equal in every way (`Applicable.interchangeableWith`) only the oldest is offered, so two activations of one card ask nothing.
Owner: `DamagePreventionRules`.
Why: `ReplacementOrderService` asks whenever several options that aren't pure are left.

### Which source's damage a limited shield prevents is chosen (CR 615.7)
When a whole-event prevention prevents only part of several sources' damage, the event stays `undivided` until its chooser divided the prevented amount, one source at a time, before anything else applies.
Owner: `DamageEvent` (`withPrevented`), `PreventionDivisionSource`.
Why: it decides lifelink, deathtouch and each source's damage triggers.

### A prevention that also does something else applies to unpreventable damage (CR 615.12)
"Prevent that damage and [put that many counters]" acts on all the damage and prevents only the preventable part: give its rule the `WHOLE_INCLUDING_UNPREVENTABLE` scope (a creature step: `PermanentDamagePreventions.STEPS_INCLUDING_UNPREVENTABLE`) and read `DamageEvent.preventableAmount()`. "For each 1 damage prevented this way" is a plain prevention.
Owner: `DamageCandidateSource` (`wholeView`), `DamagePreventionService` (`buildCreatureDamageSteps`).
Why: one combat event can mix both kinds of damage.

### A "next time that source would deal damage" shield prevents one instance (CR 615.8)
Each `SourceNextDamageToAnyTargetShield` is an option of its own. All damage a source deals in one damage event or combat damage step is one instance, so a used shield keeps applying until that ends (`GameData.nextDamageShieldsUsedInOpenEvent`). What a prevention does for the damage it prevented (life gain, tokens, damage back) is recorded with `preventedWith` and done once for the event's total (CR 615.5), never per recipient.
Owner: `DamagePreventionService` (`nextDamageShields`, `preventedWith`), `DamageSupport` (`applyPreventionRiders`).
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

### A card that isn't a permanent moves through the same registry, and is held when it has a question (CR 616.1)
`GraveyardService.addCardToGraveyard` (any card) and `putSpellIntoGraveyard` (a spell leaving the stack, resolving or not) ask `ZoneMoveReplacementService.outcomes`. One outcome is applied at once. With several the card waits outside every zone (`GameData.heldMoves`) and the call returns `false`, which is right whatever the answer: the graveyard is never among a card's several outcomes. Before the next step of the resolution, a state-based check, a draw or anybody's priority, `HeldMoveService.askNext` asks the choosers in APNAP order; after the last answer the cards arrive in one batch, each with the cause it left with (`RulesEventLog.awaitArrival`). One answer can settle the alike cards after it too, and the owner orders those that go to the bottom of a library together (CR 401.4). A later step's "milled this way" or "discarded this way" therefore reads each card where it really went. What a spell brings along (flashback, rebound, a `SpellExileReplacement` a trigger gave it, its exile and bottom-of-library flags) is listed by `SpellMoveReplacements`. Omen, Adventure and a spell's own move instruction come before all of this (CR 614.15).
A commander that would go to a hand or library is held too (CR 903.9b), whatever moves it: the hand, library and command-zone lists hold it as it is added (`GameData.holdCommander`), and its owner's outcomes are that zone and the command zone. A batch a held permanent left in is matched for triggers only once it has arrived, with the look-back snapshots of what left with it (`GameData.matchArrivedDepartures`, CR 603.10a), so nothing sees a commander "returned to a hand" that went to the command zone.
Owner: `HeldMoveService`, `GraveyardService.place`.
Why: a card moves from too many places to stop each of them for an answer. Code that gathers every card in the game (restart, subgame, simulation copy) must gather held ones too.

### Departures are batches, asked before anything leaves
What becomes of each member (`MoveOutcome`) is settled in the choose stage; performing the batch only carries it out. Whatever the zone, a permanent leaves through a `DepartureBatch` whose `DepartureIntent`s name a `Destination`, by `depart` / `departNow`; `removePermanentTo…` is a batch of one that can't stop for an answer. Anything done per permanent (its log, a delayed return) goes into `Hooks.afterEach`, which says where it really went; questions are answered in APNAP order while every member is on the battlefield. A removal needing an answer where its caller can't be stopped and rerun is an engine error (`LegacyDepartureFallback`), never a late prompt.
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

### Simultaneous damage is combined before it is dealt
One event's damage is held and dealt as one event per recipient, one total per source; a handler gets the unmodified amount back for held damage.
Owner: `DamageSupport` (`endOpenDamageEvent`).
Why: a prevention applies once, and no step sees what another dealt.

### The counters damage results in are put together, once ordered (CR 120.4c, 616.1)
The -1/-1 and poison counters of a damage event are held and put as it ends: one player's sources put one placement on each permanent or player, so a replacement applies to all of it once (Vizier of Remedies' ruling), and the affected player orders the replacements where that matters. Noncombat: `GameData.pendingDamageCounters`, put by `endOpenDamageEvent` before the lifelink gains. Combat: the same list, put by `endCombatDamageEvent` once all of the step's damage is dealt; the parked step goes on with the answer (`AfterPlannedCounters.CombatDamage`), before any state-based action. Combat damage isn't an effect (`CounterCause.COMBAT_DAMAGE`).
Owner: `DamageSupport` (`holdDamageCounters`, `putDamageCounters`, `endCombatDamageEvent`).

### Damage several sources deal one recipient at once is one event for it (CR 603.2c, 615.13)
An effect's several dealers deal through `dealAtOnce`, which gathers their damage and deals it as a simultaneous event's is: one `DamageEvent` per recipient with a `DamagePortion` per source (`DamageEvent.together`), so a shield counter is used once. One sentence that deals damage to two recipients ("2 damage to any target and 3 damage to you") is a `SequenceEffect.simultaneous`, `addSimultaneousSpellEffects` or `addSimultaneousTrigger`, never two effects in a row. A rule about the source stays per source, or `wholeInCombat` when only combat has judged the sources already. Each portion gets its own source's results; the recipient's "is dealt damage" abilities see one `Part.RECIPIENT` event (the total, the summed excess, CR 120.10), each source's abilities its own `Part.SOURCE` event. A handler reads what was dealt after `dealAtOnce` returns.
Owner: `DamageSupport` (`dealAtOnce`, `dealTogether`, `finishDamage`), `DamageTriggers` (`toPermanent`, `toPlayer`).
Why: "whenever this is dealt damage" triggers once (the Boros Reckoner ruling), as in the combat damage step.

### Lifelink gains life once per source per damage event (CR 702.15b)
Apply lifelink through `checkDamageLinks`, never `LifeSupport.applyGainLife` directly.
Owner: `DamageSupport` (`checkLifelink`, `flushLifelinkGains`).
Why: "whenever you gain life" fires once.
