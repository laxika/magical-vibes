# Battlefield entry

How permanents enter: batches, simultaneous entry, clone and counter entry replacements, entry pauses.

## Simultaneous entry

### Batch members cannot see each other (CR 614.12)
A caller entering several permanents in one event takes `snapshotEnterTappedTypes` once before the loop and passes the members already placed as `simultaneouslyEntered`. Nothing enforces this at build time.
`BattlefieldPlacementService.place` takes the others off the battlefields (`hideSimultaneouslyEntered`) while it prepares a member's entry and applies its replacements: they aren't there yet, for what is judged, chosen and done then. Exiling, shuffling or not paying for a member happens with them back, since they see it.
Owner: `BattlefieldPlacementService`.
Why: a Bramblewood Paragon entering with a Warrior must not give it a counter.

### Battlefield order is restored, not rebuilt (CR 613.7)
Hidden batch members come back in their places, never at the end; what left the battlefield meanwhile (sacrificed as the member entered) stays gone.
Owner: `BattlefieldPlacementService.restoreHiddenBattlefields`.
Why: list order is the timestamp tiebreak, the trigger order and the wire index.

### Choose everything, then move everything (CR 603.6a, 303.4f)
Multi-card puts collect every pick and every as-enters choice before any card leaves its zone, then settle how each member enters (`SettledEntry`: every replacement applied, the order of what changes its counters asked, CR 616.1), then enter as one batch; an answered choice resumes the batch, never one member. Puts from a hand and every graveyard return to the battlefield take this path: return-alls, targeted "return up to N target cards", and chosen-card returns (a `ChooseCardEffect` step, which moves nothing, then `PutCardsOntoBattlefieldEffect`; `GraveyardReturnSupport.returnOwnGraveyardCardsTogether`), its riders carried on each member (next entry). Auras choose among objects already on the battlefield; a return that limits what they may enchant (Retether's "only creatures can be enchanted this way") leaves the choice to the rule among those (`GraveyardReturnRiders.hostRestriction`), while `BattlefieldEntryCard.hosts` is an effect's own choice. What an Aura could enchant, permanents, players or cards in graveyards (Animate Dead), comes from `AuraAttachmentService.enchantableObjects`; ask `hasNothingToEnchant` before a card leaves its zone or is offered (CR 303.4g).
Owner: `BattlefieldEntryBatchSupport`; `ChooseCardEffectHandler.withoutBarredFromEntering`.
Why: each entrant's triggers see the others, and zone indices stay stable while choosing.

### A graveyard return's riders travel with its batch members (CR 611.2e)
Each member carries `BattlefieldEntryCard.returnRiders`: what the return gives it as it enters is applied before its own pre-entry choices, the rest once the batch is on the battlefield, so a paused member still gets them.
Owner: `GraveyardReturnSupport` (`prepareReturnedEntry`, `finishReturnedEntries`), called by `BattlefieldEntryBatchSupport`; another return's riders are its handler's, a `GraveyardReturnRidersHandler` found by the riders' effect class.
Why: a per-card loop let a second paused choice replace the first, and that card never entered.

### Cards exiled "until this leaves" return as one batch (CR 610.3d)
Register the return with `GameData.addExileReturnOnPermanentLeave` once the card is in exile (it binds to that exile stay, CR 400.7), and with `throughLeavesAbility(true)` when the card has a separate "when this leaves the battlefield, return" ability instead of an "until" duration. That ability triggers as the card leaves even with nothing exiled (CR 603.6c). A source that phased out hasn't left (CR 702.26d): check `GameData.findPhasedOutPermanent` too. A caller removing several permanents in one event runs inside a leave batch, which holds the returns until all have left.
Owner: `PermanentRemovalService` (`holdExileReturns`, `releaseExileReturns`), `PendingExileReturn`.
Why: cards returned one by one don't see each other enter.

### Batch members ask their as-enters choices in turn (CR 614.12)
Once a batch is on the battlefield, each member's as-enters choices ("choose a color") are asked one member after another; the rest wait in `GameData.pendingEntryBatchAsEntersIds`, resumed by the input epilogue, and the batch's "one or more enter" event stays open until all are done. A mass graveyard return that places its cards itself hands them to `askAsEntersChoicesInTurn`.
Owner: `BattlefieldEntryBatchSupport.continueAsEntersChoices`, `InputCompletionService`.
Why: a member asked while another's prompt is open would enter without its choice.

### Tokens created together enter as one event (CR 614.12, 603.6a)
Token creations of one effect over several players, or of the steps of one simultaneous event, share a `SimultaneousTokenEntry`: each placement hides every token placed before it, each creation or step of the event starts with the event's earlier tokens taken off the battlefield (`GameData.hideSimultaneousTokenEntryTokens`, put back in place when the event ends), so no choice made meanwhile sees them, and their entry notifications run once all are on the battlefield. A creation that pauses for an answer keeps the event open (paused on the resolving step); creations after the answer join it, and `EffectResolutionService` ends it when the resolution moves to another step or finishes. A creating effect whose creation stops for its player to order the replacements (or make Jinnie Fay's choice; `PermanentControlSupport.awaitsTokenCreationOrder`) waits with `rerunCurrentEffectAfterInteraction`: the answer parks the ordered event in `GameData.orderedTokenCreation` instead of creating it, and the effect, resolved again, resumes at that player, whose `applyCreateToken` creates the parked event, so it goes on with what it does with the tokens (records, counters, attacks, blocks, "created with" links) and with the next player; two players' order prompts never coexist (CR 616.1, 101.4). A handler with work after its creation does this with two calls: `PermanentControlSupport.resumedTokenCreator(gameData)` first (the creator to resume at, or `null`; it clears the rerun flag), and `if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) return;` right after each `applyCreateToken`, before using the ids; work done before the creation is done again on the rerun, so keep it repeatable or skip it for the resumed creator, and keep what it read from the game in the paused state instead of reading it again (CR 608.2h: `CreateTokenThenPutCountersEffectHandler` parks its counter amounts and the tokens made so far in `GameData.pendingTokenCounters`). A handler whose follow-up acts on every player's tokens ("each player creates a token, then puts counters on it") ends the paused event itself (`GameData.endSimultaneousTokenEntryPausedIn(entry)`) after the last creation, so every token is on the battlefield first. A handler that instead puts its follow-up in an inserted next step (`insertEffectsToResolve`, e.g. the linked-token, attacking-token and attached-token handlers) needs neither: the answer adds the tokens to `createdPermanentIds` and the step runs after it. The tokens' entry rules events are held back until it ends (`RulesEventLog.holdTokenEntries`), so they are matched as one batch however many batches closed meanwhile. A creation resolved again after a replacement offer or order adds to its step's `CREATE_TOKEN` outcome instead of replacing it. Notifications take the `GameData` they run in, never a captured one (the event is copied into AI simulations). Create through `applyCreateToken` / `TokenCopySupport`, which join it.
Owner: `GameData.beginSimultaneousTokenEntry`, `GameData.hideSimultaneousTokenEntryTokens`, `CreateTokenEffectHandler`, `EffectResolutionService` (`SimultaneousEventBatch`).
Why: The Pit's Angels and Demons enter at the same time (ruling), so a "one or more tokens enter" ability triggers once.

### Tokens make their as-enters choices before any of them enters (CR 614.12a)
A creation prepares its tokens (counters and "tapped" are instructions, set before placement, never `tap()` after it: an "enters untapped" replacement applies over them) and has `BattlefieldEntryBatchSupport.settleTokenEntry` settle each one. When that returns `null` the creation stops: its `PendingTokenEntry` sits in the entry batch and goes on once every token is answered, through `rerunCurrentEffectAfterInteraction` and `GameData.answeredTokenEntry` for a creating effect that waits (`waitForTokenCreationOrder` covers these choices too), else at once. Copy choices are still asked token by token as they are placed, unsettled, and choices made after placement in turn (`processEntries`).
Owner: `BattlefieldEntryBatchSupport`, `PermanentControlSupport.createTokens`, `TokenCopySupport.placeTokenCopies`.
Why: each token's question replaced the one before it, and those tokens never entered.

### Each-player choices are simultaneous (CR 101.4)
Every player chooses in APNAP order before any card moves; picks are only recorded (the resolving entry's `PlayersAsked`, `stagedHandExiles`, a choose step's `StepKind.CHOOSE`) and applied as one batch.
Owner: `DiscardEffectHandler`, `PlayerInteractionSupport.discardChosenCards`, `ChooseCardEffect` + `PutCardsOntoBattlefieldEffect` over `cardsThisWay(CHOOSE)`.
Why: an early mover would leak information and split one event's triggers.

### A chosen "discard N cards" discards its picks together (CR 404.3, 603.2c)
Each pick of one discard choice (Mind Rot) leaves the hand, hidden, into `GameData.stagedDiscards`; after the last pick (or a decline) the picks are discarded in one rules event batch.
Owner: `CardChoiceHandlerService` (`handleDiscardCardChosen`, `discardChosenCards`).
Why: a card discarded per pick is its own batch, so the owner couldn't arrange the cards and "one or more" abilities would trigger per card.

### A card that can't enter stays in the zone it comes from (CR 614.17, 701.40f)
`BattlefieldPlacementService.place` asks every `CardsCantEnterBattlefieldFromZonesEffect` first and puts a barred card back, so make the permanent with its origin (`new Permanent(card, Zone.LIBRARY)`). It is only the last guard: a handler asks `GameQueryService.isCardBlockedFromEnteringFromZone` (`isManifestBlockedFromZone` face down) before the card leaves its zone, leaves barred cards out of the choices it offers (CR 608.2d), and names "the rest" without the barred card. Land plays ask `LandPlayLegality.cantEnterFrom`.
Owner: `BattlefieldPlacementService`, `GameQueryService`, `LandPlayLegality`.
Why: one missed check put a creature onto the battlefield through Grafdigger's Cage.

### An instant or sorcery card enters only face down (CR 400.4a, 708.3)
A put or return that isn't face down asks `GameQueryService.cantEnterFaceUp` before the card leaves its zone (the entry batch and `GraveyardReturnSupport` do): it stays there.
Owner: `GameQueryService`, `BattlefieldEntryBatchSupport`, `GraveyardReturnSupport`.
Why: a manifested instant that died or was exiled would come back as a permanent.

### One graveyard-leave event per instruction
Cards chosen one player or one card after another are only recorded by their `ChooseCardEffect` step; `PutCardsIntoHandEffect` / `PutCardsOntoBattlefieldEffect` then takes all of them out in one leave batch.
Owner: `ChooseCardEffectHandler`, `PutCardsIntoHandEffectHandler`, `BattlefieldEntryBatchSupport`.
Why: "one or more cards leave your graveyard" triggers once (Grave Sifter).

## Entry replacements and pauses

### Placement alone fires no enters ability (CR 603.6a)
Code that puts a nontoken card onto the battlefield calls `enterBattlefield` (place, then its entry), or `processEntry`/`processEntries` for permanents already placed; never `putPermanentOntoBattlefield` alone. It picks landfall or the general path by type, goes on under the player who controls the permanent by then, and does nothing when the entry was paused or replaced. Saga lore counters start there too, once (`Permanent.sagaEntryBegun`).
Owner: `BattlefieldEntryService`, `BattlefieldEntryBatchSupport.processEntries`, `EtbTriggerService`.
Why: some thirty handlers placed a card and forgot landfall, constellation or its own enters ability.

### A paused entry carries its whole request (CR 614.12a)
An entry cost (Lotus Vale, Mox Diamond, land casualty) keeps the `BattlefieldEntryRequest` and ends through `completeEntryCost`/`completeLandCasualty`; a "choose a number / basic land type / odd or even" asked first keeps `ChoiceContext.EntryAfterChoice`; a returned card waiting for a choice joins its return step as it enters (`StackEntry.awaitReturnedEntry`). An "or it enters tapped" land (`EntersTappedUnlessEffect`) is asked once it is placed and its entry abilities wait for the answer (`processAnsweredLandEntry`); declining with an "enters untapped" effect in play asks which applies last (`enterAfterDeclining`, CR 616.1).
Owner: `BattlefieldPlacementService`, `EnterChoiceContinuation.continueEntry`, `EtbTriggerService`.
Why: each rebuilt the entry from the permanent alone and lost its zone, kicker, targets or triggers.

### Every entry is offered its copy choice once (CR 614.1c)
An entry reaching `BattlefieldPlacementService.place` unasked pauses for its "enter as a copy" choice and resumes the same request; `Permanent.copyEntryResolved` prevents a second ask. One choice is open at a time, others queue in `GameData.pendingEntryCopyChoices`, and a copy picks only permanents present when it began. A permanent spell has no choice of its own before placement: the paused request carries its spell (cast flags, mana spent, X, target), also through the host choice of a copied Aura (`InteractionState.pendingAuraEntryRequest`).
Owner: `CloneService` (`beginEntryCopyChoice`, `beginNextQueuedEntryCopyChoice`), `CloneOperationState`.
Why: a Clone put onto the battlefield by a search still copies, but never a permanent entering with it.

### Unchosen looked-at cards wait for the copy choice
The step that puts "the rest" away follows the put (Collected Company), and the resolution goes on only once no copy choice is open or queued; until then the rest, and the cards about to enter, are in the library.
Owner: `LookAtTopCardsEffect.followingSteps`, `BattlefieldEntryBatchSupport`.
Why: the copy choice is made as the card enters, before the rest moves.

### Every member's entry is settled before any member moves (CR 614.12, 616.1)
`BattlefieldPlacementService.settle` applies everything that modifies how a permanent enters while its card is still in its zone and returns the request with a `SettledEntry` (enters, is exiled or shuffled away instead, stays out), or `null` while it asks; `place` settles an entry that isn't yet and then moves it. A batch settles its members in APNAP order of who each enters under, waits in `pendingBattlefieldEntryBatch` (`settling` names the card asked about, every member is `ready`) and moves them all in one rules-event batch, so a "one or more" ability triggers once (CR 603.2c). A replacement that discards or mills as a member enters leaves the batch's cards alone: the discard and the mill skip `PreEntryChoiceSupport.cardIdsEnteringTogether` as they pick their cards, and the cards stay in their zones (CR 614.13a, 614.13b). Cards that enter one at a time wait in the resolving entry's `EnteringInTurn` progress, and the put is resolved again for them. A handler's own loop over `putPermanentOntoBattlefield(..., simultaneouslyEntered)` can't wait: use the batch.
Owner: `BattlefieldPlacementService.settle`, `BattlefieldEntryBatchSupport.settle`.
Why: only the first member's order was asked, and one that was exiled instead left in an event of its own.

### As-enters choices pause the request (CR 614.12a)
The controller it enters under (Gather Specimens, CR 616.1b) is settled first and makes them all. Riot, unleash, amplify (which can't reveal a card entering with it unless its text says so, CR 702.38a), as-enters discards, a card name (or two) or card type, a creature-type choice that shapes its entry counters, devour, as-enters sacrifices, counter removals, graveyard/exile moves, "you may have it enter tapped", "you may return [permanents]. If you do, it enters with [counters]", "enters (or escapes) with your choice of [counters]", "you may reveal a [subtype] card. If you do, it enters with [counters]", tribute and a read ahead number (`ChoiceContext.ReadAheadChoice`, which `SagaChapterService.initializeSaga` then reads) (`PreEntryChoiceSupport`), then positioning, are answered before physical placement; a paused land goes on with its land entry abilities; the paused `BattlefieldEntryRequest` resumes with its spell metadata, and a counter answer instructs the permanent (`enterWithCounters`). Only permanents already on the battlefield can be chosen.
Owner: `BattlefieldPlacementService.place`, `PreEntryChoiceSupport`, `CreaturePositioningSupport`.
Why: the permanent enters with its counters, haste and slot already set, as one counter event.

### What a permanent entering attacking attacks is a pre-entry choice (CR 508.4)
Before placement call `Permanent.enterAttacking(true)`, with `setAttackTarget` when the effect specifies the target and `setEntryAttackSide` when it narrows the choice. Its controller chooses as it enters, or it enters without attacking (CR 506.3a, 506.3b, 508.4a). Tokens created together choose in turn before any of them enters.
Owner: `PreEntryChoiceSupport`, `EnteringAttackTargets`, `BattlefieldEntryBatchSupport`.
Why: set after placement, attacking came too late for "enters attacking" abilities, and a target that was gone stayed set.

### An entering permanent is judged with its own abilities, but nothing counts it (CR 614.12)
Which effects apply to it depends on the characteristics it would have on the battlefield, its own static abilities included. What those and every other effect look at (devotion, metalcraft, "for each") is the battlefield without it; once it is there, it counts itself, for the abilities that trigger on its entering too. Ask `GameQueryService.withEnteringPermanent` (`entersAsCreature`, `entersWithCardType`); never put it on a battlefield to ask.
Owner: `GameQueryService.withEnteringPermanent`, `LayerSystemService.beginPassWithEnteringPermanent`.
Why: Containment Priest exiled a God that only its own mana symbol made a creature, against the Gods' rulings.

### A permanent entering without its abilities makes no as-enters choice (CR 614.12)
Before placement an own as-enters effect is read only when `hasLostPrintedAbilitiesAsEntering` is false for the player it enters under (Humility, Alpine Moon); after it, when `hasLostPrintedAbilities` is. That covers its copy choice, names, types, colors, payments and reveals. Find the effect first, then ask: the check runs a layered pass.
Owner: `BattlefieldPlacementService.entersWithPrintedAbilities`, `CloneService`, `PreEntryChoiceSupport`, `StackResolutionService.asEntersChoice`, `AsEntersInteractionService`, `EtbTriggerService.processLandETBEffects`.
Why: a Clone under Humility was offered its copy and a land under Alpine Moon its life payment.

### A permanent spell's after-entry steps run as its permanent enters (CR 614.12a)
What a resolving permanent spell hands its permanent (non-owner control, suspend haste, dash, escape links, sneak attack, warp, behold, evoke/prowl/madness/spectacle) runs inside placement for the request's `sourceStackEntry`; a paused entry resumes through `finishResumedEntry` (log, entry abilities, gift and sacrificed card on the triggers), never its own `place` + `handleCreatureEnteredBattlefield`. A land played from another player's zone is recorded as its owner's there too (`keepPlayedLand`).
Owner: `ResolvedPermanentSpellEntrySupport`, `BattlefieldPlacementService.completePlacement`.
Why: steps left in stack resolution were skipped when riot or devour paused the entry (a dashed riot creature stayed).

### One as-enters player choice (CR 614.1c)
"Choose a player / an opponent / two players" is one `ChoosePlayerOnEnterEffect`: a forced choice is made unasked as the permanent is placed, the rest asked before its entry abilities; the chosen players are the permanent's `chosenPlayerIds`. Every entry path reads it through the support; none checks the record itself.
Owner: `AsEntersPlayerChoiceSupport`, `AsEntersInteractionService.beginPlayerChoiceAsEnters`.
Why: separate opponent and player paths diverged on auto-choice, storage and secrecy.

### One as-enters permanent choice, for Auras too (CR 614.1c)
"Choose another creature you control / a permanent you don't control / a creature" is one `ChoosePermanentOnEnterEffect`, asked for a creature from its entry and for a noncreature permanent (an Aura included) from stack resolution, before the entry abilities, among permanents already on the battlefield. An Aura's `AsThisBecomesAttachedEffect` applies once that choice is made, with the enchanted permanent as triggering permanent (Metamorphic Alteration's copy).
Owner: `AsEntersInteractionService.beginPermanentChoiceAsEnters`, `AttachmentTriggers.auraEnteredAttached`.
Why: Metamorphic Alteration had its own choice record, choice path and copy service.

### "Return it and it's a [type]" applies as it enters (CR 611.2e)
A return that says the permanent "is" or "has" a characteristic sets it before the permanent enters (pre-entry `battlefieldEffectGrants`, a keyword without a duration included, `withEntryAnimation`), so enter-tapped replacements and enter triggers see it; "becomes" and "gains" (`grantKeywords`) apply after it is on the battlefield. While a choice about how it enters is open, the rest of the return waits as the entry's next step (`FinishGraveyardReturnEffect`).
Owner: `GraveyardReturnSupport`, `ReturnTargetCardsFromGraveyardToBattlefieldEffectHandler`.
Why: Brilliance Unleashed's returned Sol Ring enters as a creature (False Floor taps it); Tune Up's Vehicle does not.

### Placement records who owns, who put and where from
A permanent placed under a player who doesn't own it gets its ownership record and layer 2 control effect as it is placed, whatever put it there (Gather Specimens and Crafty Cutpurse included); no handler adds its own. An uncast permanent from a graveyard gets that graveyard's owner (CR 400.3), so build it with `new Permanent(card, Zone.GRAVEYARD)`. A return "under its owner's control" names the player who put it (`Permanent.putOntoBattlefieldBy`, `BattlefieldEntryCard.putBy`), a card whose "exile until" duration ended the controller of the ability that exiled it (`PendingExileReturn.returnedBy`, CR 610.3); otherwise the player it enters under did.
Owner: `BattlefieldPlacementService.completePlacement`, `GameData.keepUnderNonOwnersControl`.
Why: a creature Gather Specimens took went back or died to the wrong player, and Arboria blamed the owner for an opponent's flicker.

### A keyword a permanent can't have is not given as it enters (CR 113.11)
Riot's haste and `EnterWithAbilityEffect` keywords leave out what it can't have as it enters, so nothing appears when the restriction ends.
Owner: `BattlefieldPlacementService.grantKeywordOnEntry`, `GainableAbilities.keywordsAsEntering`.
Why: the grant was stored and showed up later.

### Entry-time effects travel with the request
Reanimation with counters passes `EnterWithCountersEffect` in the `BattlefieldEntryRequest`; echo registration and a static `ChooseOpponentGainsControlOfSourceEffect` (choosing the entering controller) run during placement.
Owner: `BattlefieldPlacementService`.
Why: counters and controller are set before entry triggers are collected.

### A permanent's entry counters are one event (CR 614.1c, 122.6)
Every source of counters a permanent enters with adds to the placement's `EntryCounters`, put on it by `putEntryCounters` once per counter kind, starting loyalty and defense included; a new source never replaces or places counters itself. A return, token or entry replacement instructs the permanent (`Permanent.enterWithCounters`), a spell's grant goes on its `StackEntry`, never a card-id map: `enteringCounters` for a grant a copy of the spell doesn't have (mana riders, "that spell's creature enters with ..."), `additionalEnterCounters` for a paid cost a copy keeps (Chorus of the Conclave, CR 707.10). Amounts and the graveyard abilities behind them are read with the graveyards as before the event, the cards entering from them still there (`withEnteringCardsStillInGraveyards`). Counters another player puts as it enters (tribute, CR 702.104a) are instructed with `enterWithCountersPutBy` and put as that player's own group, so placer-sensitive replacements and "you put counters" triggers see that player.
Owner: `BattlefieldPlacementService.putEntryCounters`.
Why: Hardened Scales adds one counter however many sources there are, and a countered or copied spell doesn't carry the grant.

### Legend rule is a state-based action (CR 704.5j)
`performStateBasedActions` checks every player and defers while another interaction is open; do not add `checkLegendRule` calls to entry paths.
Owner: `StateBasedActionService`, `LegendRuleService`.
Why: token copies and control changes are caught without each path remembering.

## Card state across zones

### Perpetual base power and toughness (CR 613.4b)
`GameData.perpetualCardBasePowerToughness` is keyed by physical card with the effect's timestamp and applies in every zone.
Owner: `LayerSystemService`, `GameQueryService`.
Why: the setter follows the card and orders correctly against other layer 7b effects.

### Stale transform instructions are rejected
`Permanent.transformationSequence` changes with every face change; an ability whose source snapshot holds another value does not transform it. A delayed ability compares with the value as it was created (`DelayedReferents.madeNowBy`, stamped as `StackEntry.sourceTransformationsAsCreated`), as does a reflexive one (CR 701.27g).
Owner: `StackEntry.sourceTransformedSince`, read by the transform handlers. A new handler creating delayed abilities that may transform their source calls `madeNowBy`.
Why: two triggers from one face must not flip the permanent twice.

## Unverified

Zimone's Experiment puts its unchosen cards on the bottom before its lands enter, as its Oracle text orders. When a spell resumes after that entry, its returned-permanent reference uses the copied characteristics, with last-known characteristics retained if the permanent leaves before the continuation.

face-down puts pass a prepared face-down permanent, which skips Aura, Siege and naming choices and gets face-down entry triggers. `PutCardsOntoBattlefieldEffect` enters its cards as one batch, but cards manifested or cloaked from a library enter one at a time, one batch each (CR 701.40e, 701.58e); whether a face-down card can enter is judged by the types it has face down (CR 614.17d, `isFaceDownEntryBlockedFromZone`), and one that can't enter stays where it was.

Fabricate uses `MayEffect` with counters on the source and token creation as its alternative, chosen during resolution.
