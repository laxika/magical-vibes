# Casting and the stack

Casting paths, costs, stack object identity and visibility, spell copies, what a stack entry retains.

## Casting paths

### One cast request (CR 601.2b, 601.2c)
A cast's card, X, targets and every announced choice travel as one immutable `CastRequest` (builder with named defaults; `toBuilder` for a changed copy) into `playCard`, `playFlashbackSpell`, `playCardFromExile` and `playCardFromLibraryTop`; a stopped hand cast's `GameData.SpellCastReplay` wraps it. A new cast-time choice is one component, never an overload. X defaults to 0 (a null X is 0), so a check reads the X the cast pays. Null lists are empty, save `damageAssignments` (null: none supplied); `waterbendPaid` null derives from the `ADDITIONAL_COST_SACRIFICE` payment's permanents (`paysWaterbend`).
Owner: `CastRequest`, `SpellCastingService.playCard`.
Why: positional overload chains misorder same-typed arguments and need an edit at every caller per new choice.

### One payment per cost (CR 601.2b)
The objects a cast names for its costs are one list of `CostPayment` (permanents, hand cards, graveyard cards) keyed by `CostId`, at most one per id, in `CastRequest`, `CastCostChoices` and the wire `PlayCardRequest`; read with `payment(id)`. A new cost kind is a new `CostId` declaring the slots it takes and whether one object or any number (`CostId.Takes`), never a field; `CostPayment` refuses a payment that doesn't fit. An empty payment is dropped, save `CastRequest`'s `GRAVEYARD_EXILE` (exiles none vs names none) and a wire `ALTERNATIVE_COST` (plot, warp).
Owner: `CostPayment`, `CostId`; `PlayCardRequestDispatchService` maps the wire ids onto each route's costs.
Why: a field per cost kind cost a component, a wire field, a mapping and a reader each; an unchecked payment let a one-object cost read none of several objects and pay nothing.

### One wire-to-engine cast dispatch
`PlayCardRequest` becomes `GameService` cast calls in one class only, shared by backend and AI, building one `CastRequest` per cast. A hand cast that promises a gift, pays casualty or pays a warp cost rides the main `playCard` call with every other announced cost choice (CR 601.2b); plotting is a special action with no costs to announce (CR 116.2k), and a face-down morph spell has no text, so none of its card's additional costs apply (CR 708.2).
Owner: `PlayCardRequestDispatchService`.
Why: a second copy of the dispatch drops fields, and with them cost payments.

### One cast path, several source zones (CR 601.2a, 400.3, 110.2)
Cast and land-play code reads its card through `GameData.castingSourceCards`, never `playerHands`. A spell from another player's hand or library carries `StackEntry.ownerIdOverride`; a permanent entering that way is tracked as non-owner-controlled. Neither was cast from "your hand" (`StackEntry.wasCastFrom`, `Permanent.wasCastFrom`).
Owner: `SpellCastingService` (`playFromHandOf`), `MayCastHandlerService.keepOwnerOfForeignHandCard` (a resolution cast from another hand), `ResolvedPermanentSpellEntrySupport.applyCastContext`.
Why: the card goes to its owner's zones while the permanent stays with its controller.

### Every cast asks the shared "can't" checks (CR 101.2, 601.3, 608.2g)
A casting path asks `isSpellCastingAllowed` (suspend: `isPlayerPreventedFromCasting`); a cast during a resolution asks `canCastDuringResolution(gameData, player, card)` before anything moves (`mayBeginCastDuringResolution` for a whole card offered before a land play or a split half is chosen; `SplitCardCastSupport` judges each half; a scry offers a Scrycast cast only for the cards it allows, `PendingInteraction.Scry.scrycastCardIndices`, which the answer, the prompt and both AIs read). A resolution cast from exile also asks the zone restrictions for the face cast (`ExileFreeCastQueueSupport.castableFromExile`). A "can't cast spells" restriction is never a type set.
Owner: `CastingPermissionService`.
Why: resolution casts skipped Rule of Law, Grand Abolisher and Teferi, Time Raveler; each flow refused alone ends as its decline does.

### A library-top permission covers only the libraries it names
Each permission opens the libraries its `libraryOwners` names (your own by default; `fromLibrariesOf(owners)` otherwise, judged per
grant in `matchesTopLibraryPermission`), and its riders (additional costs, life instead of mana, any-colour spending) apply only to
cards on those libraries; a request naming a library (`libraryOwnerId`) must name an open one.
Owner: `CastingPermissionService` (`libraryTopGrants`, `findLibraryTopOwners`, `resolveLibraryTopOwner`).
Why: Future Sight must not play an opponent's card.

### Library-top Adventure, MDFC back-face and face-down casts (CR 716.3a, 716.3d, 712.8b, 712.8c)
Permissions, timing, targets and cost use the characteristics the spell is cast with; the physical card goes on the stack. An MDFC's nonland back face is named with X = 1, as from exile; the library-top view (`GameViewProjectionFactory.getPlayableLibraryTopCards`) and a filtered permission's top-card reveal (`CastingPermissionService.canCastFromTopOfLibraryAsOtherFace`) count a card when either face may be cast. A land back face, named the same way, is played as a land from the library top or exile (`CastingPermissionService.modalBackLandCharacteristics`, CR 712.9); both views count it. Since xValue names the face, a face with {X} takes its X from `CastCostChoices.modalXValue` on the exile, library-top and graveyard routes, as a hand cast takes `modalXValue` (`SpellCastingService.zoneCastModalXValue`). Every land play, from any zone, goes through `GameData.recordLandPlayedThisTurn`, so the lands-played amounts (Friarball) see it.
Owner: `SpellCastingService.playCardFromLibraryTop`.
Why: Johann, Apprentice Sorcerer allows a creature card's Adventure; no free alternative replaces a face-down cost; Future Sight casts Sword of the Realms when Halvar, God of Battle is unaffordable.

### Any exile permission may cast an Adventure, save the Adventure's own (CR 716.3d, 601.3e, 305.9)
An exile cast names the Adventure (`castAsAdventure`, the request's `adventure`); a permission's spell filter judges that face, and the one an Adventure gives as it exiles itself (`ExilePlayPermissionEffect.notAsAdventure`) never casts it. A "you may cast" permission on a land card with an Adventure casts only nonland spells.
Owner: `CastingPermissionService.exilePlayPermissionAdmits`, `castOnlySpellFilter`; `ExileReducedCastSupport` and `ExileResolutionCastSupport` ("if you don't") for paid resolution casts.
Why: Ragavan on a FIN town casts its Adventure without playing the land; Lukka's ruling casts a creature card's Adventure.

### A hand Adventure cast takes the main cast route (CR 716.3, 716.3a, 601.2b)
A hand or command-zone cast of an adventurer card as its Adventure is `playCard` with a `CastRequest` naming `adventure` (`GameService.playAdventureCard` and the harness's `castAdventure` included), so it keeps every other announced choice, modal X too; only the Adventure's characteristics are read, its opponent-chosen targets included. The hand view carries the Adventure as `CardView.adventure` (under the card's id), the client offers it in the alternative-cost prompt, and its targets request names `ValidTargetsRequest.adventure`. The Adventure spell on the stack is its own object: a spell targets it by its stack id, not the physical card's. Commander and revealed-opponent-hand (Sen Triplets) views carry the printed Adventure too. A creature card in hand granted an Adventure (Starting Town NPC) shows it as `adventure` when it has none of its own; one with its own has two, the granted one as `CardView.grantedAdventure`, and the caster names it with `PlayCardRequest.grantedAdventure` (`GameService.castAsGrantedAdventure`, `GameData.announcedGrantedAdventure`, the harness's `castGrantedAdventure`); an unnamed Adventure cast is the printed one, and the card is playable when either is castable. An Adventure cast from hand may pay an alternative cost (CR 118.9): each Adventure view lists the Adventure's own `alternativeCosts`, judged by the Adventure alone (CR 716.3a), the request names one with `adventure` (`alternativeCostId`), the cast path reads the Adventure face for it and never the creature's printed `AlternateHandCast`, and the client asks for the cost after the Adventure is chosen. A granted-only Adventure's targets request (`ValidTargetService.adventureCastFace`) and a forced unnamed alternative cost (`SpellCastingService.castsAnotherFaceOrPlots`) see the granted Adventure too.
Owner: `SpellCastingService.playCard`, `PlayCardRequestDispatchService`, `GameViewProjectionFactory.createHandCardView`, `GameMessageHandler.handleValidTargetsRequest`, `HandCastCardCharacteristicsService`.

### Paid resolution casts choose an MDFC's back face like an Adventure (CR 712.8b, 712.8c)
`CastingPermissionService.otherFaceSpellCharacteristics` is a card's Adventure or nonland MDFC back face; the paid resolution casts (`ExileReducedCastSupport`, `ExileResolutionCastSupport`, and `OutsideGameNormalCostCastSupport` for a back face alone an instant or sorcery) judge it by its own characteristics, ask which face when both may be cast, and name the back face with `castAsModalBackFace` on `SpellCastingService.playCardFromExileAsResolutionCast`, whose xValue stays the spell's X. The exile view marks a card playable when either face may be cast. A paid offer for a kind of spell (Chiss-Goria's artifact spell, Kylox's Voltstrider's instant or sorcery) carries it as `MayCastExiledCardWithNormalCostEffect.spellFilter`: the offer reaches a card by either face or split half the filter admits and `ExileReducedCastSupport` casts or offers only such a face or half (CR 601.3e, 709.3a; halves via `SplitCardCastSupport.modesMatching` into `beginFromExile`'s `allowedModes`). A face chosen before X rides the X prompt in `MayCastExiledCardWithCostReductionEffect.castAsOtherFace` (with the cast's library-bottom disposition), so `resumeCastWithX` doesn't ask again. A free offer for a kind of spell (Skyway Robber's artifact, instant, or sorcery spell) carries it as `MayPlayExiledCardWithoutPayingManaCostEffect.spellFilter` (`castingOnly`): `ExileFreeCastSupport.castAsAdmittedSpell` casts or offers only a face or split half it admits, and `castWithManaValueLimit`'s card types judge halves the same way; `ExileFreeCastSupport.admitsSomeSpell` is whether any face or half is admitted. Kaho's "spell with mana value X" is bound into that spell filter as X resolves (`MayCastCardExiledWithSourceEffectHandler`), so a split card is judged by its halves, not its combined mana value. An offer for a kind of *card* (Jeleva's "instant or sorcery card") judges the card as it is in exile, its front face (CR 716.4), and carries no spell filter.
Why: Chandra, Torch of Defiance on Halvar, God of Battle casts Sword of the Realms.

### An effect's cast judges only the face cast (CR 716.3a, 712.8b, 712.8c, 709.3a)
A resolution cast of an adventurer, modal double-faced or split card offers the faces or halves the effect allows, each judged by its own characteristics, zone restrictions and prohibitions included; with two, the caster chooses. The library flow carries them as `LibrarySearchParams.offeredFaces`, the free-cast queue as `ExileFreeCastQueueSupport.offerFaces`, a free cast from a hand as `HandFreeCastOfferSupport.offers`.
An exile play permission's `spellFilter` judges the face cast in `playCardFromExileInternalOnce`, a split card's chosen half alone: Discord, Lord of Disharmony's copy named for a split half or an Adventure (CR 709.4a, 716.5) is the whole card with a `CardNamedPredicate` permission, castable only as that spell (the Adventure kept by `CopySupport.createCopyCardWithAdventure`). The exile view lists a card held only by such a permission when the permission admits it or one of its halves (`CastingPermissionService.exilePlayPermissionAdmitsSomeSpell`), so a copy named for an Adventure shows only as the Adventure. The exile and library-top views judge a split card by each half alone (`GameViewProjectionFactory.playableFacesOrHalves` over `SplitCardCastSupport.castableHalves`, CR 709.3a), and so does the graveyard view (`GameActionAvailabilityService.getPlayableFlashbackIndices`, aftermath cards excepted), so it is playable when one half is affordable; `playCardFromExileInternalOnce`, `playCardFromLibraryTopOnce` and the graveyard cast judge their casting restrictions (`isSpellCastingAllowed` and the X-reading ones), timing and a filtered graveyard permission's X checks by the chosen half (CR 709.3a), and price and pay that half alone (CR 709.3b): its mana cost, cost modifiers and a mana-value life alternative (Bolas's Citadel) judge `selectedSplitModeCharacteristics`, and the graveyard cast puts that half's copy on the stack, as the hand and exile paths do.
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
Permanents chosen for sacrifice costs stay on the battlefield until every cost choice is made; their death-replacement questions are asked before anything is paid, then they leave as one batch. A hand cast's convoke, improvise and conspire sources are tapped as they are validated but only become tapped as an event, and record their conspire copies, once the cast is past that question (`SpellCastingService.CastAssistanceTaps`); a cast that stops or fails before then untaps them.
Owner: `ActivatedAbilityExecutionService.completeActivationAfterCosts`, `AbilityActivationService.sacrificeChosenCostPermanents`, `SpellCastingService.askCastCostSacrificesFirst`.
Why: a mid-payment question cannot be undone; separate sacrifices miss each other's dies triggers.

### Graveyard targets are chosen before costs (CR 601.2c, 601.2h)
A spell whose graveyard targets the server's choice asks for asks for them before anything is paid: a cast from hand or the command zone stops before convoke (`askHandCastGraveyardTargetsFirst`, through `handCastGraveyardTargets`, which the cast asks again after paying when it couldn't stop), a cast from exile, a library's top or a graveyard once it is validated (`askZoneCastGraveyardTargetsFirst`). The stopped cast waits in `graveyardTargetOperation.zoneCastReplay` with its card back where it was; the answer makes it again: a hand cast with the spell the answer put together (`GameData.ChosenGraveyardTargets`, carried as `SpellCastReplay.graveyardTargets` and `GameData.announcedHandCastGraveyardTargets`), so a delve, discard or graveyard-exile cost paid afterwards can't change the candidates, and a cost it can't pay reverses the cast after the choice. A paid cast from exile, of a copy in exile or from outside the game made during a resolution (`playCardFromExileAsResolutionCast` with a `GameData.ResolutionCastFollowUp`: Chandra, Torch of Defiance's "if you don't" offer, `ExileReducedCastSupport`, `OutsideGameNormalCostCastSupport`, `CopyImprintedCardAndMayCastCopyHandler`'s and `ExileNormalCostCopySupport`'s copies (Garth One-Eye, teach) and the `PermanentChoiceSpellHandlerService` exile-cast targets) stops the same way, returning false: its `ExileCastReplay.resolutionFollowUp` makes the answer go through `ExileResolutionCastSupport.completeCastAfterGraveyardTargets`, which replays it as a resolution cast, then runs the follow-up's "if you do" riders (after-cast effect, life loss) or, when the replay is refused, its "if you don't" or the undo (a copy ceases to exist, an outside-game card stays there, an exiled card loses its cost change), and resumes that resolution once. A caller runs its riders itself only when the cast returned true. Miracle and madness pay once their targets are chosen (`AlternativeCostPaymentSupport`); the free-cast queue asks once the spell is prepared, before its costs (`beginResolutionCastGraveyardTargetChoice`); `playCardFromExileAsResolutionCast` has no overload without a follow-up.
Owner: `SpellCastingService`, `GraveyardChoiceHandlerService.handleMultipleCardsChosen`.
Why: a choice made after payment can't see the graveyard as it was when targets are chosen.

### A hand cast names the alternative cost it pays (CR 601.2b, 118.9a)
A hand card's alternative costs (printed, perpetual, bestow, granted by a permanent: prowl, blitz, evoke, freerunning, a discard such as Dream Halls', web-slinging such as Amazing Spider-Man's, collect evidence, an effect's warp, and each permanent's "rather than pay the mana cost" under the id `permanent-<its id>`: Jodah's mana, Kentaro's {X}, Tannuk's warp, Demon of Fate's Design's life, Nissa's energy; and a "next spell" permission's life) are one list of ids that the view (`AlternativeCostView`, with its energy, evidence and bestow target), the AI and the cast path read. A cast pays only the one it names (`alternativeCostId`, announced by `GameService.castForAlternativeCost`): nothing it carries implies a granted one, a cast from hand or the command zone that names none never falls back to a permanent's cost when its mana cost can't be paid (`SpellCastingService.computeSpellManaPaymentInternal`; other zones still do), and a forced cast that names none pays the only one there is and is refused when there are several. An unprinted one pays none of the printed one's parts and sets none of its "if its [keyword] cost was paid" facts. A keyword's own fact reads both: a cast paying a granted web-slinging is a web-slinging cast (`CastUsingWebSlinging`, CR 702.188a). The card an alternative cost discards travels in the request's `alternativeCostDiscardHandCardIndex`, the permanents it returns in `alternateCostSacrificePermanentIds`, and the evidence it collects in `exileGraveyardCardIndices`, whichever cost it is. A permanent's or "next spell" permission's cost is paid by the spell's mana payment (`CastingCostService.namedAlternativeCostSelection`), and naming it turns off the free casts that would apply by themselves; the AI taps for a permanent's mana cost when its sources can pay that but not the card's own (`AiDecisionEngine.permanentAlternativeManaCostToPlan`) and names it. A cast forced onto its alternative cost (`alternateCost`) takes the main `playCard` route with `forceAlternateCost`, so it keeps every other choice it announces (kicker, "[A] or [B]" additional costs, gift, casualty, convoke, Phyrexian payments; CR 601.2b, 118.9d); with no alternative cost named, that route casts an adventurer or Omen card's other face or plots a plot card instead, unless the request already names the Adventure (`adventure`), whose own alternative cost it then pays (CR 118.9). A cast that stops for an opponent's choice of its target holds a `GameData.SpellCastReplay` of itself in its `PermanentChoiceContext` and resumes through it, with every announced choice, the alternative cost it named and the zone it was cast from. A modal double-faced card's costs are those of the face being cast (CR 712.8c): the cast path and a discard's colors read that face, under the card's id, and the view lists each castable face's, each tagged with the faces it is offered for (`AlternativeCostView.faces`), so the client asks for the face before the cost (`CardView.modalDoubleFaced`), from hand, the command zone, exile and the top of a library alike, and reads the back face's own mana cost, Phyrexian mana, kicker and buyback from `CardView.backFace`. A free cast a permanent, an emblem or an effect grants (Omniscience, As Foretold) applies by itself; a cast from hand, the command zone, exile or the top of a library declines it by naming `HandAlternativeCost.MANA_COST_ID`, which turns off every alternative cost the engine would apply by itself (`GameData.castAnnouncesManaCost`, read by `CastingCostService.findFreeCastSource` and `findAffordableAlternativeCostSelection`). Views mark the cards that offer one with `CardView.freeCastOffered` (an adventurer card's `adventure` view by the Adventure alone, CR 716.3a), a modal double-faced card's faces in `freeCastOfferedFaces`, and the client asks which the player pays.
Owner: `GameQueryService.handAlternativeCosts`, `SpellCastingService.chooseHandAlternativeCost`, `CastingCostService.namedAlternativeCostSelection`, `StackEntry.isAlternateCost` (`grantedAlternativeCost`).
Why: the engine picked by affordability and by what the request carried, so some costs a card had could never be chosen (Fist of Suns' for a card with a printed one and a payable mana cost).

### A graveyard cast names the permission it uses (CR 601.2b, 118.9a)
The ways a graveyard card can be cast (its flashback, a grant, a permission of a permanent, plane, emblem or effect) are one list of kind ids that the view and the cast path read; a request names one (`castPermissionId`, announced by `GameService.castThroughGraveyardPermission`), which turns off every other way and the stand-in guesses; one that names none falls back through them in list order.
Owner: `CastingPermissionService.graveyardCastPermissions`, `SpellCastingService.playFlashbackSpellFromLocationOnce`, `GraveyardCastPermission`.
Why: the engine picked for the caster, so a payable printed flashback hid the other permissions.

### An emblem's graveyard-cast permission is read like a permanent's (CR 114.4)
An emblem's `CastSpellsFromGraveyardPermission` is found with those of permanents, planes and effects, so it is the `filtered-permission` kind: cast for the mana cost with normal timing, not flashback, and not lost when graveyard cards lose their abilities.
Owner: `CastingPermissionService.findFilteredGraveyardPermission`.
Why: read as granted flashback, an emblem's cast needed its own branch and took flashback's cost changes.

### "Mana of any type" pays {C}; "as though any color" doesn't (CR 118.14, 107.4c)
A permission to spend mana on a spell carries its wording as `AnyManaSpending`; payment pays every symbol as generic for `ANY_TYPE` and converts only colored symbols for `AS_THOUGH_ANY_COLOR`; castability readers ask `ManaCost.canPayWithSpending`.
Owner: `CastingPermissionService.anyManaSpending`, `SpellCastingService` (non-hand, exile and graveyard payments).
Why: one boolean served both wordings, so one of them was always wrong on a {C} cost.

### Activation cost reductions apply to the total cost (CR 601.2f, 118.9d)
An equip or activation reduction lowers the activation cost with its increases (Suppression Field), and a {0} paid rather than the cost (Bruenor Battlehammer) still takes both.
Owner: `AbilityActivationService.getActivatedAbilityAdditionalGenericCost`.
Why: a reduction capped at the printed generic cost left a tax unreduced.

### An alternative cost pays one total with its cost changes (CR 601.2f, 118.9d)
Every cast is priced from the cost it pays (its mana cost, an alternative cost's mana, {0} for a free cast or a cost without mana): every cast cost change of the spell, with or without mana in the cost, those naming one kind of alternative cost (dash, blitz) included, plus the changes priced outside the modifiers (the chosen targets' taxes and reductions, additional costs' reductions, emerge), then a minimum total (Trinisphere) judged against that cost (`CostModificationContext.paidManaCost`). A free cast's escalate takes only the reduction its paid increases left. The playability preview and the AI read the same totals.
Owner: `CastingCostService.getTotalCostChange`, `alternativeManaCostChange`, `handAlternativeCostWithoutManaIncrease`, the selections' `additionalCostFor`; `CastingCostService.getTargetingSpellCostModifier` (the cast's `targetingTax`), `GameActionAvailabilityService.canPayHandAlternativeCostWithTargetingReduction`, `AiDecisionEngine.shouldUseAlternateHandCast`.
Why: paying the pieces separately skipped some changes (Killian on Baleful Mastery, Kopala, Thalia on Fireblast, Captain Eberhart on Daze and evoke) and charged others twice beside escalate; Trinisphere judged every cast by the printed mana cost, before the targets' taxes.

### A resolution cast "by paying {N}" is the free cast with a base (CR 118.9, 601.2f)
A card cast for generic mana rather than its mana cost from a library, exile, a graveyard or a hand goes through every pause of that zone's free cast (faces, modes, split halves, targets, the cost question), its total that mana plus its increases less its reductions; the offer and the paused cast carry it (`PausedCast.baseGenericCost`).
Owner: `FreeCastCostIncreaseSupport`, `LibraryChoiceHandlerService`, `ExileFreeCastSupport`, `MayCastHandlerService`, `SplitCardCastSupport` (`SplitCardCast.baseGenericCost`).
Why: a separate "pay {1}, then cast" path skipped cost increases (Jadzi under Thalia).

### Mana of an object's colours is the same set everywhere (CR 106.5)
An `AwardAnyColorManaEffect` whose restriction `readsObjectColors()` (imprinted, exiled-with, source-permanent or graveyard-card colours) offers, estimates and reports the colours `AnyColorManaChoiceSupport.objectColors` returns; an empty set makes no mana, under a land-mana replacement too.
Owner: `AnyColorManaChoiceSupport`, read by `PotentialManaService.manaOptionsFor`, `ManaSourceColorSupport`, `LandManaTypeSupport`, `ActivatedAbilityExecutionService.calculateTotalManaProduction`.
Why: per-card records kept their own estimates, and a colourless manabonded land still made Contamination's {B}.

### Sacrificed-to-activate excludes mana abilities
`StackEntry.sacrificedCardIds` holds the chosen permanents, the source and the granting Equipment only.
Owner: `ActivatedAbilityExecutionService`.
Why: Ashnod the Uncaring's ruling: a Treasure sacrificed for mana doesn't count.

### A resolution cast announces its costs before its targets and pays them after (CR 601.2b, 601.2c, 601.2h)
Its kicker and the way it pays an "[A] or [B]" cost are asked before its targets and folded into the effects its target prompt carries (`announcedEffects`); a modal or split spell asks them after its mode or half, the answer completing that choice again (`PayFreeCastCostIncreaseEffect.AfterModes`), except a kicker its mode count depends on and an optional cost that chooses every mode, which only the queue offers, before its modes (`asksKickerBeforeModes`, `asksOptionalCostBeforeModes`). A kicker with {X} has its X announced first (`FreeCastKickerXChoice`, kept in `GameData.freeCastKickerXValues`). The queue pays a spree or tiered cost as the mana its chosen modes ask for (`pricedModeCosts`), asking for mode mana the pool can't pay (`MayPayModeManaForFreeCastEffect`); an untargeted copy's "if you do" waits for the queue to cast it (`GameData.freeCastCopyRiders`). `beginSacrificeCostIfNeeded` first asks for the graveyard cards a spell targets through the server's graveyard choice (`SpellCastingService.beginResolutionCastGraveyardTargetChoice`, the prepared entry waiting in `graveyardTargetOperation.freeCastEntry`; a resolution cast from exile asks the same way; a spell that couldn't choose as many as it must target is refused before anything moves or is paid, through `SpellCastingService.hasRequiredGraveyardTargets` in each route's gate: the queue's `hasLegalModeOrTarget`/`castPreparedSpell`, `LibraryChoiceHandlerService.freeCastRefusal`, `MayCastHandlerService.resolutionCastProhibited`, `ExileFreeCastSupport` and `askZoneCastGraveyardTargetsFirst`), then pays its costs one after another, after `preparedCastCostsPayable` let it begin; revealed cards a ripple cast puts on the bottom wait for it (`GameData.freeCastRevealedCardsToBottom`). A kicker that adds targets is offered only when the kicked targets exist (`FreeCastTargetSupport.kickedTargetsExist`); a graveyard cast that pays its mana cost pays the kicker's mana with it, spent as its permission lets it (`kickerPayableWithManaCost(..., AnyManaSpending)`). A kicked or cost-announcing imprinted copy is cast by the queue, which keeps its kicker.
Owner: `FreeCastCostAnnouncementSupport`, `ExileFreeCastQueueSupport`.
Why: a cast "without paying its mana cost" still pays its additional costs, and a kicked spell must get the targets its kicker adds.

### A resolution's alternative-cost cast pays after its targets (CR 601.2c, 601.2h)
Miracle, madness (convoke taps included), a suspend cost and life equal to its mana value are checked as the cast begins, recorded (`AlternativeCostPayment`, `GameData.alternativeCostPaymentsAfterTargets`) and paid by the target choice's completion, a Lich's Duel Mastery question asked there (`GameData.AlternativeCostAfterTargetsReplay`); an untargeted spell pays as it goes on the stack, an abandoned cast pays nothing. A targeted free cast's cost increases and a targeted hand offer's {N} or cost increases wait the same way, even when the pool could pay at once: `FreeCastCostIncreaseSupport.payOrDefer` leaves them (`GameData.freeCastCostIncreasesAfterTargets`) for `askAfterTargets`, which pays from the pool or asks the mana-ability question after the targets. A spell with nothing to pay yet is deferred too when its targets could add a tax (`CastingCostService.mayIncreaseSpellCostForTargets`: Icefall Regent, a `ModifyCostForTargetingEffect` increase, its own surcharge); `askAfterTargets`/`askAfterGraveyardTargets` take the chosen targets, carried on `PayFreeCastCostIncreaseEffect.AfterTargets`/`AfterGraveyardTargets.targetIds()`, so the total, the question and Tax Taker's report include their taxes (`SpellCastingService.payFreeCastCostIncreases` with targets), and a total not payable even with mana abilities answers the cast flow as declined without asking (`PayFreeCastCostIncreaseHandler.abandonUnpayable`), logging one line that the card isn't cast: the flow's own "can't be cast" line where it has one (it says where the card goes), else its own, passing `uncastReported` so a flow that would log "declines to cast/play" (hand offer, graveyard cast or play, library top) leaves that line out. An exile cast without paying its mana cost (Mind's Desire) or for life pays its targets' taxes as it is cast (`payFreeExileCastCostIncrease`). A graveyard cast whose spell also targets graveyard cards (Memory's Journey) chooses those first: its target choice's completion begins `SpellCastingService.beginResolutionCastGraveyardTargetChoice` (which never offers the card being cast), and `ExileFreeCastQueueSupport.completeCastAfterGraveyardTargets` asks the deferred payment through `askAfterGraveyardTargets` (`PayFreeCastCostIncreaseEffect.AfterGraveyardTargets`). The card may still be in its graveyard meanwhile, so `FreeCastTargetSupport` never offers the card being cast as its own target (CR 115.5). A graveyard cast that pauses after its other targets (for those cards or an additional cost), or an untargeted free one (`MayCastHandlerService`) that pauses for an additional cost, is remembered in `GameData.pausedGraveyardCasts`, so `putPausedCastOnStack` finishes it through `ExileFreeCastQueueSupport.finishGraveyardCast`, the direct path's ending (copies, "if you do", target triggers), not the exile queue's. The mana a graveyard cast is cast for (its mana cost, a tier or kicker; `PausedGraveyardCast.manaUnpaid`) is paid by `ExileFreeCastQueueSupport.payCostsAfterTargets` after those cards are chosen and before its additional costs (CR 601.2c, 601.2h), targeted or not (an untargeted paying cast goes through `castGraveyardSpellPayingMana`); mana the pool doesn't cover but the caster's sources could (its black mana paid with life under K'rrik, or any type under North Star) is asked for first (`FreeCastCostIncreaseSupport.askGraveyardCastMana`, a `PayFreeCastCostIncreaseEffect.GraveyardCastMana` question with the whole mana cost, tax included, as its `manaCost`, the mana-ability window of CR 601.2g), answered through `resumeGraveyardCastAfterManaDecision`. A graveyard cast that can't pay its mana or an additional cost there, or whose mana question is declined, goes back to its graveyard through `abandonGraveyardCast`, which also drops its `pausedGraveyardCasts` record and gives back the mana it paid (`PausedGraveyardCast.poolBeforeMana`, CR 734.1), a free cast's cost increases too (recorded with their triggers by `ExileFreeCastQueueSupport.recordCostIncreasePaid` from a `beforePayment` snapshot wherever they are paid; one paid as its target choice is answered rides a `pausedGraveyardCasts` record into `PermanentChoiceSpellHandlerService`'s completion), gives back the life its mana payment cost (`PausedGraveyardCast.lifePaid`: Phyrexian mana, K'rrik's black mana), takes off the stack the abilities that payment triggered (`PausedGraveyardCast.manaPaymentTriggers`, a tax paid to Tax Taker; `SpellCastingService.payFreeCastCostIncreases` reports a free cast's tax as a cast paying its mana cost does, as do an exile cast without paying its mana cost or for life and a hand alternative cost, with mana (dash, evoke, blitz, bestow, a face-down cast) or without, those with their targeting taxes; a bestowed spell is judged as the Aura spell it is, CR 702.103b, and a face-down one, Illusionary Mask's included, by its face-down characteristics, CR 708.4, as `CastingCostService`'s face-down modifiers and `canPayBestowCost` judge them) and forgets what the payment granted the card (`GameData.forgetUndoneCast`: haste, riot, "can't be countered", entry counters, mana-spent snapshots, its use of a North Star permission, which stays for a later spell), so a later cast of it doesn't keep it: a mana ability activated in the window can make an additional cost unpayable (Ashnod's Altar sacrificing the only creature Bone Splinters could). A queued exile spell whose graveyard card targets are chosen as it is cast (`SpellCastingService.choosesGraveyardTargetsAsCast`, Decompose) defers its cost increases with `payOrDefer` and pays them after those targets. A queued card whose deferred payment is declined after those targets is skipped as `QueueEntryCast`'s is (a copy ceases to exist, CR 707.10a).
Owner: `AlternativeCostPaymentSupport`, `FreeCastCostIncreaseSupport`, read by `MayCastHandlerService`, `PermanentChoiceSpellHandlerService`, `GraveyardChoiceHandlerService`.
Why: the casts paid before their target prompts, so mana and life were gone while a target was chosen.

### A free cast chooses every target and mode (CR 601.2c, 700.2)
An instant or sorcery that takes more than one target, cast from any zone during a resolution, is asked group by group, a group whose count may vary as one pick of min..max, and completes its flow's own target choice with the list and each group's size (`StackEntry.targetGroupSizes`); its modes are chosen one at a time with the queue's counts and legality (`ExileFreeCastQueueSupport.modeCount`, `legalNextModeIndices`).
Owner: `FreeCastTargetSupport`, `PermanentChoiceSpellHandlerService.completeFreeCastTargets`; the mode choices of `MayCastHandlerService` and `LibraryChoiceHandlerService`.
Why: the flows asked one target, or every slot up to the most, and one mode, so "one or two targets", a kicker's extra target and a kicked "choose any number" were lost.

### Graveyard, exile and library-top casts announce their costs like a hand cast (CR 601.2b)
The request's cost payments a hand cast uses, its `kicked` and its `repeatedAdditionalCosts` become `CastCostChoices`; the exile and library-top casts pick an "[A] or [B]" alternative from them (`CostSelection.of`) and validate a kicker before paying it, its mana inside the total cost or beside a foretell, waterbend or life alternative cost, its {X} the cast's X (`validateAnnouncedKicker`, `validateAlternativeCostKickerMana`), the targets a kicked target group adds coming in the request's `targetIds`. Their card views, and those of the acting player's commanders (`GameViewProjectionFactory.commanderView`), carry the same `additionalCostAlternatives`.
A graveyard cast (flashback, a graveyard cast permission) reads the same `CastCostChoices`: a kicker and a repeatable cost's payments (multikicker, offspring) are additional costs, so their mana joins whichever cost it pays (CR 118.9d, 601.2f) through `payFlashbackOrGraveyardCastCost`'s added mana, the kicker's other costs are paid after it, and every stack entry it makes, a deferred graveyard-targeting one too (`GraveyardTargetOperationState.kicked`, `repeatedAdditionalCosts`), records both. Outside the hand the kicker's and the repeated payments' objects have payments of their own (`CostId.KICKER`, `CostId.REPEATED_COST`); a kicker falls back to the shared payments (`kickerCostObjects()`) only where the route's own costs name none, and a hand cast naming them is refused. Graveyard indices are the ones after the spell leaves the graveyard. All is validated first, including that no object pays twice (`validateRepeatedPaymentObjects`, `validateGraveyardOptionalCostObjects`); the cards are resolved to `NamedCostCards` and paid by identity after every index-based route payment, which their removal would shift. A graveyard Adventure cast takes the same choices for its Adventure's kicker and repeatable cost (CR 716.3b). The card view's `repeatableCostOptions` (`CardViewFactory.repeatableCostOptions`, perpetual ones added by `withPerpetualCharacteristics`, with the cards each payment exiles or discards) and `kickerObjects` are what the client asks to pay and name from any zone.
Owner: `PlayCardRequestDispatchService`, `SpellCastingService`, `GameViewProjectionFactory`, `CardViewFactory`.
Why: one set of payments, one reading of them, whichever zone the spell is cast from.

### A perpetually granted offspring is read off the card in every zone (CR 702.175a, 702.175b)
Every kicker reader asks `GameData.kickerOf(card)`: the card's own `KickerEffect`, else the first one in its perpetual store, so a granted offspring is offered, validated and paid wherever the card is cast from, and shown as the card view's `kickerCost`. A granted `KickerEffect` doesn't count as kicking (`countsAsKicker` false, CR 702.33d). A later instance, or one on a card that has a kicker, is a one-payment `RepeatableAdditionalManaCost` that `AdditionalSpellCostService.extractAndRemove(gameData, ...)` adds from the perpetual store, paid from any zone as the cast's `repeatedAdditionalCosts`.
Owner: `GameData`, `PerpetuallyGrantOffspringEffectHandler`, `AdditionalSpellCostService`.
Why: the grant used to be a runtime copy of the hand card, which a spell copy copied (CR 707.2) and no other zone's cast path read.

### A statically granted offspring is an instance of its own in every zone (CR 702.175b, 400.7b)
`GrantOffspringToCreatureSpellsEffect` (Zinnia) is never a kicker: `AdditionalSpellCostService.extractAndRemove(gameData, ...)` adds a one-payment `RepeatableAdditionalManaCost` per granting ability after the card's own and perpetual ones (`grantedOffspringCosts`), and `SpellEvents.cast` gives the spell `grantedOffspringEntryAbilities` as persistent-on-entry abilities, each with intervening-if `RepeatedAdditionalCostPaid(cost, instance)` numbered after the card's own and perpetual single-payment options of that mana (`RepeatableAdditionalManaCost.singlePaymentOptionCount`).
Owner: `AdditionalSpellCostService`, `SpellEvents`.
Why: the grant used to be a kicker on the hand cast's runtime copy, so a card with a kicker got no second instance and no other zone offered it.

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

### The log names no card of a hand or library the text doesn't make public (CR 400.2, 406.3)
The log is one list every player reads: a random, drafted, sought or chosen card going into a hand or library is "a card" (`GameLog.conjuresIntoHand`), a card exiled face down, or going from there to a hand, is unnamed (`GameLog.cardThenUnlessHidden`, its `hidden` overload once the card has moved), a perpetual change to cards there is one line with no name or count (`PerpetualChangeLog`), and lines name players, not "you". A card of a hand a `REVEAL` step revealed is named (`ChooseCardEffectHandler`).
Owner: `GameLogService` (no per-player entries); the logging handler.
Why: a log line is the only place other players would learn the card.

### Text that can name an object is `GameText`, rendered for its reader at the edge (CR 708.5, 708.6)
A prompt, option label, error, log line or may-question that can name a card, spell or permanent is `GameText`, never a `String` with a name in it: it names the object with a reference from `FaceDownVisibility` (`ref`, `exiledRef`, `descriptionRef`; nothing else makes one, and none reads `getCard().getName()`), which fixes who may look at it as the text is built. It is rendered only where it leaves the engine, for the player who reads it (`InteractionPromptProjectionRegistry.project`, `GameMessageHandler`, `GameLogViewFactory`, `GameViewProjectionFactory`, which also renders the board's effect sources), or with `renderPublic()` where every player reads a stored `String`. An option is a `ChoiceOption` answered by its key. A hidden card's id never leaves either: a face-down spell goes by its stack id, a face-down permanent by its permanent id, a card exiled face down by its `ExiledCardEntry.hiddenId`. `PlayerTextArchTest` guards the `PendingInteraction` text, `Permanent.displayName` and who constructs an `ObjectRef`; tests read a prompt with `harness.promptText(player)` / `harness.optionLabels(player)`.
Owner: `GameText`, `FaceDownVisibility`.
Why: a player must tell their own face-down objects apart, and nobody else may learn them (CR 400.7).

### A player's board names the face-down sources that player may look at (CR 708.5, 708.6, 724.4)
A permanent's modifier lines and granted abilities keep their sources as `GameText` (`ModifierLine.source`, `GrantedEffectAttribution`, `Emblem.source`); the board is built once with them rendered for everybody, and a permanent whose text names a face-down source is rendered again for each viewer.
Owner: `GameViewProjectionFactory.applyPrivateBoardText`, for the game state and the reconnect snapshot.
Why: two face-down 2/2s' effects on one creature read alike unless their controller is told which is which.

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

### Effect labels of a face-down source name no card; the board names it to who may look (CR 708.5, 708.6)
A floating effect labelled with the resolving entry's card while that entry's source is a face-down permanent is relabelled as it is added, whichever handler built it. Its board text and replacement prompts read it through `FaceDownVisibility.effectSource`: the label, with the name to the players who may look at its `sourcePermanentId` while that is face down.
Owner: `GameData.addFloatingEffect`, `FaceDownVisibility.effectSource`.
Why: the label is a `String` every player may read; the controller must still tell their face-down sources apart.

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
A copy parked in exile for its cast records the zone it was created in (`GameData.castCopyCreationZones`): its card's zone, or the zone a card that left was last in. The cast event, the copy's `sourceZone`, zone restrictions and cost changes read it (`GameData.exileCastZone`). A copy of a card in another player's hand records none.
Owner: `CopyImprintedCardAndMayCastCopyEffectHandler` (`recordCreationZone`), `SpellEvents.cast`, `ExileFreeCastQueueSupport.castableFromExile`.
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
