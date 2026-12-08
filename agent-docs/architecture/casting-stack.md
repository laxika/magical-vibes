# Casting and the stack

Casting paths, costs, stack object identity and visibility, spell copies, what a stack entry retains.

## Casting paths

### One wire-to-engine cast dispatch
`PlayCardRequest` becomes `GameService` cast calls in one class only, shared by backend and AI.
Owner: `PlayCardRequestDispatchService`.
Why: a second copy of the dispatch drops fields, and with them cost payments.

### One cast path, several source zones (CR 601.2a, 400.3, 110.2)
Cast and land-play code reads its card through `GameData.castingSourceCards`, never `playerHands`. A spell from another player's hand or library carries `StackEntry.ownerIdOverride`; a permanent entering that way is tracked as non-owner-controlled.
Owner: `SpellCastingService` (`playFromHandOf`), `StackResolutionService.keepWithNonOwnerController`.
Why: the card goes to its owner's zones while the permanent stays with its controller.

### Every cast asks the shared "can't" checks (CR 101.2, 601.3, 608.2g)
A casting path asks `isSpellCastingAllowed` (suspend: `isPlayerPreventedFromCasting`); a cast during a resolution asks `canCastDuringResolution(gameData, player, card)` before anything moves (`mayBeginCastDuringResolution` for a whole card offered before a land play or a split half is chosen; `SplitCardCastSupport` judges each half; a scry offers a Scrycast cast only for the cards it allows, `PendingInteraction.Scry.scrycastCardIndices`, which the answer, the prompt and both AIs read). A resolution cast from exile also asks the zone restrictions for the face cast (`ExileFreeCastQueueSupport.castableFromExile`). A "can't cast spells" restriction is never a type set.
Owner: `CastingPermissionService`.
Why: resolution casts skipped Rule of Law, Grand Abolisher and Teferi, Time Raveler; each flow refused alone ends as its decline does.

### A library-top permission covers its own library
An own-library permission never authorizes another library's top card; a request naming a library (`libraryOwnerId`) must name an open one.
Owner: `CastingPermissionService` (`findLibraryTopOwners`, `resolveLibraryTopOwner`).
Why: Future Sight must not play an opponent's card.

### Library-top Adventure and face-down casts (CR 716.3a, 716.3d)
Permissions, timing, targets and cost use the characteristics the spell is cast with; the physical card goes on the stack.
Owner: `SpellCastingService.playCardFromLibraryTop`.
Why: Johann, Apprentice Sorcerer allows a creature card's Adventure; no free alternative replaces a face-down cost.

### An effect's cast judges only the face cast (CR 716.3a, 712.8b, 712.8c, 709.3a)
A resolution cast of an adventurer, modal double-faced or split card offers the faces or halves the effect allows, each judged by its own characteristics, zone restrictions and prohibitions included; with two, the caster chooses. The library flow carries them as `LibrarySearchParams.offeredFaces`, the free-cast queue as `ExileFreeCastQueueSupport.offerFaces`.
Why: a card's other face (or both halves' total) must not decide whether the spell may be cast.

### Mutate keeps the permanent (CR 702.140b, 702.140c, 731.2b, 731.3)
A legal merge keeps the `Permanent` object and fires mutate, not entry, triggers; an illegal target resolves as a creature spell; one permanent departs, every component moves.
Owner: `MutationSupport`, `Permanent.mutatedComponentCards`.
Why: a re-created permanent loses counters, attachments and combat state.

## Costs

### Validate everything before paying anything (CR 601.2b, 601.2h)
Every cast path validates all additional costs before the first payment and rejects a cost it cannot carry; no check follows a `pay*` call. A new `CostEffect` is classified in `HANDLED_SPELL_COST_TYPES` or `CostEffectClassificationTest`.
Owner: `AdditionalSpellCostService`, `SpellCastingService`.
Why: payments are not rewound, so a late throw leaks what was paid.

### Cost sacrifices ask first and leave together (CR 616.1, 603.10a)
Permanents chosen for sacrifice costs stay on the battlefield until every cost choice is made; their death-replacement questions are asked before anything is paid, then they leave as one batch.
Owner: `ActivatedAbilityExecutionService.completeActivationAfterCosts`, `AbilityActivationService.sacrificeChosenCostPermanents`, `SpellCastingService.askCastCostSacrificesFirst`.
Why: a mid-payment question cannot be undone; separate sacrifices miss each other's dies triggers.

### A hand cast names the alternative cost it pays (CR 601.2b, 118.9a)
A hand card's alternative costs (printed, perpetual, granted by a permanent) are one list of ids that the view, the AI and the cast path read; a request names one (`alternativeCostId`, announced by `GameService.castForAlternativeCost`), and an unprinted one pays none of the printed one's parts and sets none of its "if its [keyword] cost was paid" facts.
Owner: `GameQueryService.handAlternativeCosts`, `SpellCastingService.chooseHandAlternativeCost`, `StackEntry.isAlternateCost` (`grantedAlternativeCost`).
Why: the engine picked by affordability, so some costs a card had could never be chosen.

### "Mana of any type" pays {C}; "as though any color" doesn't (CR 118.14, 107.4c)
A permission to spend mana on a spell carries its wording as `AnyManaSpending`; payment pays every symbol as generic for `ANY_TYPE` and converts only colored symbols for `AS_THOUGH_ANY_COLOR`; castability readers ask `ManaCost.canPayWithSpending`.
Owner: `CastingPermissionService.anyManaSpending`, `SpellCastingService` (non-hand, exile and graveyard payments).
Why: one boolean served both wordings, so one of them was always wrong on a {C} cost.

### Activation cost reductions apply to the total cost (CR 601.2f, 118.9d)
An equip or activation reduction lowers the activation cost with its increases (Suppression Field), and a {0} paid rather than the cost (Bruenor Battlehammer) still takes both.
Owner: `AbilityActivationService.getActivatedAbilityAdditionalGenericCost`.
Why: a reduction capped at the printed generic cost left a tax unreduced.

### Sacrificed-to-activate excludes mana abilities
`StackEntry.sacrificedCardIds` holds the chosen permanents, the source and the granting Equipment only.
Owner: `ActivatedAbilityExecutionService`.
Why: Ashnod the Uncaring's ruling: a Treasure sacrificed for mana doesn't count.

### A resolution cast pays its additional costs after its targets (CR 601.2f, 601.2h)
A cast made while something resolves that builds its own stack entry asks `preparedCastCostsPayable` before the card leaves its zone, then pays through `beginSacrificeCostIfNeeded`; a cost that path can't take refuses the cast.
Owner: `ExileFreeCastQueueSupport`.
Why: a cast "without paying its mana cost" still pays its mandatory additional costs; hand-rolled casts skipped them.

### A queued exile cast waits for its discard
The spell stays off the stack (`DiscardFollowUp.pendingSpellCast`) until its mandatory discard is paid.
Owner: `CardChoiceHandlerService`.
Why: no spell sits on the stack with an unpaid cost.

## Stack objects

### Stack object identity
A spell is its card id, a face-down spell and each ability an id of their own (`getTargetableId()`): players see and target only that id; an engine record holding a face-down spell's card id finds it with `isIdentifiedBy`. Duplicate a real trigger with `copyForNewStackObject()`.
Owner: `StackEntry`.
Why: two abilities of one source are separately targetable; a card id seen before names the face-down spell (CR 708.5).

### A resolving instant, sorcery or ability stays on the stack (CR 608.2n, 608.2g)
It leaves only as the final part of its resolution (`handleSpellDisposition`, also on a resumed parked resolution); a permanent spell leaves as it begins. A handler that scans the stack for "other" or "each" spells and abilities skips its own entry.
Owner: `StackResolutionService.resolveTopOfStack`, `GameData.removeResolvingSpellFromStack`.
Why: a spell cast during the resolution (cascade into Stifle) can target the resolving object, and stack reads ("unless a spell or ability is on the stack") see it.

### A face-down card's identity never leaves for other players (CR 708.2, 708.5)
`getCard()` of a spell or permanent stays the real card: text for a player never uses its `getName()` but names it with a `FaceDownVisibility` reference (`ref` for a permanent, a stack entry's source or a card, `descriptionRef`, `exiledRef`), and a copy is made by `CopySupport.createCopyCard(StackEntry)`. Nothing a player is sent carries the card's id while it is hidden from them: a face-down spell goes by its stack id, a face-down permanent by the permanent's id (views and cues), and a card exiled face down by its `ExiledCardEntry.hiddenId` (prompts; answers mapped back in `GameService.handleInteractionAnswer`).
Owner: `FaceDownVisibility`; applied by `GameViewProjectionFactory` (stack views) and `GameLogService.append` (fixes who may read each card segment as the line is written; `appendRevealing` for a reveal), rendered per player by `GameLogViewFactory`.
Why: the card's name, its printing, or an id seen while it was public tells an opponent what it is (CR 400.7).

### The log names no card of a hand or library the text doesn't make public (CR 400.2, 406.3)
The log is one list every player reads: a random, drafted, sought or chosen card going into a hand or library is "a card" (`GameLog.conjuresIntoHand`), a card exiled face down, or going from there to a hand, is unnamed (`GameLog.cardThenUnlessHidden`, its `hidden` overload once the card has moved), a perpetual change to cards there is one line with no name or count (`PerpetualChangeLog`), and lines name players, not "you". A card of a hand a `REVEAL` step revealed is named (`ChooseCardEffectHandler`).
Owner: `GameLogService` (no per-player entries); the logging handler.
Why: a log line is the only place other players would learn the card.

### A player's prompt names the face-down objects that player may look at (CR 708.5, 708.6)
Text only one player reads (their prompt, option labels, error) names a face-down spell or permanent they control, or control the controller of: build it as `GameText` with a `FaceDownVisibility.ref(...)` reference (who may look is fixed as it is built) and render it for the reader at the edge (`InteractionPromptProjectionRegistry.project(..., recipientId)`, `GameActionException` in `GameMessageHandler`, `GameViewProjectionFactory` for per-viewer state such as `DelayedTriggerPaymentView`). A log card segment (`GameLogSegment.CardSegment`), a may-question (`PendingMayAbility.description`) and every `PendingInteraction` prompt or name that can name such an object (begun with the `GameText` overloads of `PlayerInputService`'s `begin…Choice`) are such text too; a prompt naming only a spell being cast or the source of a printed ability may stay a `String`. A list option is a `ChoiceOption`, a stable key (id, index, enum name; never a name) with a `GameText` label: the answer is the label its sender was shown, mapped back to the key for that sender by `ChoiceOption.keyForAnswer` in `GameService`, and a log line of the choice logs the label, never the chooser's string. A test reads a prompt and its options as its player does with `harness.promptText(player)` / `harness.optionLabels(player)`. Events, a permanent view's `card` and any other text several players read that is stored as a `String` use `FaceDownVisibility.ref(...).renderPublic()`; a log line keeps the reference (`GameLog.Builder.ref`). A permanent is seen by its current controller, not its owner.
Owner: `FaceDownVisibility` (the only maker of references), `GameText`, `ChoiceOption`; a replacement-order option is answered by its `ReplacementOption.key` and its `GameText` label is rendered for the recipient (`ReplacementOrderService.prompt`).
Why: a player must be able to tell their own face-down objects apart.

### A player's board carries the cards of the face-down permanents that player may look at (CR 708.5, 708.6)
`PermanentView.card` of a face-down permanent is its face-down view for everybody. Only in the copy sent to a player who may look at it does `hiddenCard` carry its card, under the permanent's id. That player is its controller or the controller of that controller (`FaceDownVisibility.maySee`), or a player a look-at-opposing-face-down-creatures effect lets look. The client shows `hiddenCard` only in the hover and long-press preview. Id-only permanent prompts need nothing more, because the client draws their choices from this board.
Owner: `GameViewProjectionFactory.collectFaceDownPermanentReveals`, for both the game state and the reconnect snapshot (`getJoinGame`).
Why: two face-down 2/2s look the same, so without the card their controller can't tell them apart.

### A face-down spell is judged by its face-down characteristics (CR 708.2, 708.4)
Anything judging a spell on the stack by color, type, subtype, name, mana value, power or text reads `CastingPermissionService.spellAsEffectsSeeIt(entry)`; both stack-entry predicate matchers do, and `getSpellManaValue()` is 0.
Owner: `CastingPermissionService.spellAsEffectsSeeIt`.
Why: the real characteristics are wrong, and which spells can be targeted gives the card away.

### A copy of a face-down permanent copies only its face-down characteristics (CR 707.2, 708.2)
A token or permanent copying one, live or as it last existed, copies `PermanentCopierService.cardToCopy`/`lastKnownCardToCopy`: a face-up nameless card with the status's types and P/T, ward {2} when disguised or cloaked, no printing.
Owner: `PermanentCopierService.faceDownCopiableCard`.
Why: the hidden card's name, abilities or printing would reach the copy and every player who sees it.

### Effect labels of a face-down source name no card (CR 708.5)
A floating effect labelled with the resolving entry's card while that entry's source is a face-down permanent is relabelled as it is added, whichever handler built it.
Owner: `GameData.addFloatingEffect`.
Why: the label reaches every player through modifier lines and prompts.

### Spell and ability copies choose targets before entering the stack (CR 707.10c)
A spell or ability copy with a retarget prompt waits in `GameData.stagedCopies`; copy and becomes-the-target triggers fire only when it is committed with its final targets.
Owner: `CopySupport` (`addCopyToStack`, `commitDecidedStagedCopies`).
Why: ward sees only the final targets.

### Copies made together are all on the stack before anything they trigger (CR 603.3)
An effect making several copies wraps them in `GameData.inCopyBatch`; while a batch is open or a copy is staged, the stack door holds new triggers unchosen in `triggersHeldForCopies` and `endCopyBatch` puts them on above the last copy.
Owner: `GameData` (`holdsTriggersForCopies`, `endCopyBatch`), `TriggeredAbilityStackService.put`.
Why: no player receives priority between the copies, so no trigger may land between them.

### New targets for a target-group spell are judged per position (CR 115.7d, 115.7a, 115.3)
A changed target is judged at its own position; the list only by the constraints between positions, and only once something changed. Each step carries the targets its sequence started with (`startTargets` on `PsychicBattleRetargetEffect`, `PermanentChoiceContext.PsychicBattleRetarget` and `SpellRetarget`); pass `null` only when the step starts the sequence. A pairwise constraint (shared or different types, names, mana values, toughness, controllers, or each later target against the first) is held only in pairs with a changed target, so unchanged targets may stay beside each other even when they already clash; quotas, totals and "for each opponent" coverage are judged on the whole list (`MultiSpellTargetLegality.allowsChanged`). A target must change when an earlier change took it or broke a constraint only its change can meet. "Change the targets" changes every target or none (`collectAllChangeAlternatives`). A copy's card keeps the constraint (`Card.copyTargetingFrom`, CR 707.2).
Owner: `PsychicBattleSupport` (`GroupRetarget`), `TargetLegalityService.multiSpellTargetLegality`.
Why: whole-list validation refused every change beside an illegal unchanged target, and without the start a player could stop after a change that broke a constraint.

### Copies one effect puts on the stack at once are ordered by their controller
"Copy it for each other creature it could target" stacks its copies in the order their controller chooses, through the trigger-order prompt (`ChoiceContext.TriggerOrder`).
Owner: `CopyTriggeringSpellEffectHandler` (`copyOntoEachPermanent`).
Why: the Precursor Golem and Ink-Treader Nephilim rulings.

### A copy of a card is cast from its card's zone (CR 707.12)
A copy parked in exile for its cast records the zone it was created in (`GameData.castCopyCreationZones`); the cast event, the copy's `sourceZone`, zone restrictions and cost changes read it (`GameData.exileCastZone`). A copy of a card in another player's hand records none.
Owner: the copy-and-cast handlers, `SpellEvents.cast`, `ExileFreeCastQueueSupport.castableFromExile`.
Why: Kefnet's copy is cast from the hand and Spellweaver Volute's from a graveyard, and "cast from" triggers read that.

## What a stack entry retains

### The source's last-known information (CR 608.2h)
`sourcePermanentSnapshot` is refreshed as the source leaves, with its attachments, combat state and damage history.
Owner: `StackEntry`, `PermanentRemovalService`.
Why: an ability of a sacrificed source still reads them.

### Cast-time snapshots belong to one cast (CR 400.7)
The mana-spent, colour, converge and splice snapshots kept by card id are forgotten as a new cast of that card begins, so a spell returned to hand unresolved and cast again reads only its new cast.
Owner: `GameData.forgetEarlierCastSnapshots`, called by each `SpellCastingService` cast path.
Why: the Treasure and artifact maps merge, so Kalain read both casts' Treasure mana.

### Per-resolution facts live on the entry
Removed permanents' controllers, cards milled as a cost, the mana-payment player and the power-cost revealed card are stored on the entry and copied with it. Connive and Channel Harm choices continue the same resolution.
Owner: `StackEntry`.
Why: a later choice or copy must not read another activation's state or add a stack object.

## Unverified

Explicit graveyard targets are retained on the spell entry before paying delve costs.
