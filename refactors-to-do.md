# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 16. Effect cleanup leftovers: blocked records and step-10 parts

**Status:** open · **Found:** 2026-11-26, closing the effect cleanup (step 11)

The effect cleanup's plan and queues were deleted when it closed (2026-11-26). Their last versions:
`git show 3b0d60d42d4:effect-cleanup-refactor.md` (plan, Standing knowledge, the owner's decisions, step 10's Findings) and
`git show 3b0d60d42d4:effect-cleanup-queues.md` (fold queue, defect queue). What the cleanup built for card and engine authors is in
`agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict and
`python3 -I scripts/effect-inventory.py` the inventory.

**Problem.** 112 effect records whose latest ledger verdict is `blocked-*` still fuse a verb with one subject or two instructions,
each waiting for a missing part (re-triage R1 found 92 more whose block was gone; fold runs F1 to F5 folded all of them,
ledger steps `entry 16 F1` to `entry 16 F5`); and 13 step-10 lines stay on their own records. The retired effect merge
plan's sibling merges are all done (the last, `TapCreatureCost`, ledger step `entry 16 M16`). One line each: the class or
card, what it needs, why. The blocked lines are the ledger note, condensed; read the full note in the ledger before starting one.

**Why it matters.** Each is a record a new card can't reuse and a handler that copies rules knowledge the shared pieces already
have. The owner decided (2026-12-05) that one-card lines fold too: fewer effect types pays off on its own, so a cause with a
single record is worth a general option on a shared verb, subject, predicate, amount or condition (never one named after the card).

**Proposed direction.** Take one cause at a time: build the missing step, subject or loop, fold every record waiting for it
(update its ledger row), and lower `EffectCountRatchetTest`'s baselines; a one-card line folds onto a general option too.
Multiplayer-only lines (right with two players) go to `required-by-multiplayer.md`. `entry-16-retriage.md` has the per-card detail of the
re-triaged records that stayed blocked.

**Prompt to start it:**

```
Do refactors-to-do.md entry 16 for the cause "<cause>": build the part its lines need and fold the records waiting for it onto
the existing verbs and subjects. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first; read each record and handler to the end and its ledger note in
scripts/effect-audit-ledger.csv. Check Oracle text with get_card and rulings with get_rulings, verify CR numbers with get_rule.
Rewrite the cards, delete the records and handlers, add a ledger row per class, update agent-docs, lower EffectCountRatchetTest.
Run the test classes of every card that used a deleted class (scripts/effect-inventory.py --tests-for). Don't commit.
```

#### Step-10 parts left on their records (one line each: class or card, what it needs, why)

- `ReturnSourceCardFromGraveyardToBattlefieldEffect` (Runeblade Raiser's perpetual loss of the ability, Bail Out's returned permanent as the dealer; P14 re-check): still two one-card components. Bail Out's is the only "return it to the battlefield … It deals" in the card data, and `dealtBy(returnedThisResolution())` would deal nothing when the card doesn't return, where the handler keeps the creature as it last existed as the dealer (CR 608.2h); Runeblade Raiser's loss of a printed triggered ability (`GameData.perpetuallyRemovedTriggeredAbilities`) is one card's: Racketeer Boss and Pass the Torch lose a perpetually granted ability through `RemovePerpetualTriggeredAbilityEffect`, which reads "this object" and removes grants only. Fold onto `PutCardsOntoBattlefieldEffect(sourceObjectCard())` once a second card needs either.
- Roalesk, Prime Specimen (`PayXManaConjureRandomCreatureWithManaValueAndCloakEffect`): P14 re-check: its inner parts are one card's: `ConjureRandomCreatureWithManaValueEffect` conjures onto the battlefield only (no into-hand form), no step cloaks a card from a hand (`CloakTopCardOfControllerLibraryEffect`, `ExileFaceDownPileEffect.thenCloak` and `LookAtTopCardsEffect`'s cloak take library or exiled cards), and no grant over the cloaked permanent lasts `WHILE_FACE_DOWN`; the X payment would be `UnlessPaysEffect.youMayPayX`. Its Oracle conjures into the hand and then cloaks; the handler puts the card straight onto the battlefield cloaked (a defect to fix with the fold).
- Decoy Gambit (`ReturnTargetCreaturesUnlessControllersDrawEffect`; P14 re-check): `UnlessPaysEffect.forEach` takes no target objects and pays each answer as it is given, where the ruling draws every chosen card after the last choice and then returns the creatures together; one draw per payer who chose it; and its can't-draw question (its line in Other below).
- Stench of Evil (`DamageEachDestroyedPermanentControllerUnlessPaysEffect` + `DestroyAllPermanentsEffect`'s per-destroyed rider; P12 re-check): `UnlessPaysEffect.forEach` asks only about objects on the battlefield (it skips one that left), so it can't ask about `departedThisWay(DESTROY)`; its unpaid objects' `CHOOSE` step keeps no controller per object, and no amount counts "the unpaid lands that player controlled" for `DealDamageEffect.eachEvaluatedFor` (the damage summed per player, dealt after every answer as the handler does now). Three new parts for this one card.
- Whirlwind Denial (`CounterOpponentsSpellsAndAbilitiesUnlessPaysEffect`): stays its own record (owner's decision U2: APNAP choices, then one counter); its payment is on `ResolutionCostPaymentService`.
- The cost pairs beside `MayEffect` (one cost per verb with a subject, CR 118.12's "if you do" being the choice to pay); P4 folded `PutTypedCounterOnSourceCost` and the P/T-shaped counter cost into `PutCounterOnSourceCost(CounterType)`, `ReturnCreatureToHandCost` into `ReturnPermanentToHandCost`, `ExileCreatureCost` into `ExilePermanentCost` (which gained the spell path); P4b folded `SacrificeCreatureCost` into `SacrificePermanentCost.creature()` / `anotherCreature()` with tracking withers. The counts went one verb at a time as an amount form of the verb's cost, extracted by form into its own `ExtractedCosts` slot the way `SacrificePermanentCost`'s one and several are (P15 did the return verb: `ReturnAnyNumberOfPermanentsToHandCost` is `ReturnPermanentToHandCost.anyNumberYouControl`, and the counters' all form, below; P16 the sacrifice verb: `SacrificePermanentCost`'s `Form`, any number or up to N, X, all and half rounded up, each in its own `ExtractedCosts` slot or activation handler, `exactCount()` guarding the fixed-count consumers). P17 the graveyard-exile counts: `ExileCardsFromGraveyardCost` (was `ExileNCardsFromGraveyardCost`) with a `Form`, X, any number or up to N with a per-card reduction, all, and a single-graveyard component, each on its old payment path, `exactFromYourGraveyard()` guarding the fixed-count consumers (no request-field merge was needed: a spell's forms already share `exileGraveyardCardIndices`, and `exileXGraveyardCardIndices` / `exileAnyGraveyardCardIds` are activation internals, not wire fields). P18 the one card: `ExileCardFromGraveyardCost` (54) is the exact form with count 1 (`one`, `oneOf`, a subtype or second type as a predicate, `fromSingleGraveyard(1, …)` for "from a graveyard"), its riders a `OneCardRider` and an imprint component; a battlefield ability keeps the one-card prompt, a graveyard ability and a spell pay it on the exact-count path, and `PlayCardRequest.exileGraveyardCardIndex` is retired (Stalwart Valkyrie's alternative cost reads the cast's one graveyard index). Left: exile from a graveyard: stay: `ExileTopCardOfGraveyardCost` (6, no choice: it reads graveyard order, a `GraveyardOrderReader` marker that turns on the CR 404.3 arrangement for the whole game, so it can't be a form of a cost every graveyard-exile card carries) and `ExileCardsCost(CardSubject)` (1, the cards a subject names, not a count from a graveyard). P19 the hand exile: `ExileAnyNumberOfCardsFromHandCost` (5, the March cycle) is `ExileCardFromHandCost.anyNumber` (a `Form`, ANY_NUMBER with a per-card generic reduction, on its old spell path and `ExtractedCosts` slot); `HandCardCost.exactCount()` lets the activation, planar and echo paths refuse it when the ability or echo is built (none of their sites had to take it), and a spell refuses the exact count. Stays: `ExileCardsFromHandCastingCost`, the pitch part of an alternative cost (CR 118.9: Force of Will, the Shoals), a `CastingCost` beside `LifeCastingCost` and `SacrificePermanentsCost`, not an effect record. P20 kept the source as its own cost per verb (no fold): `SacrificeSelfCost` (1,255 card files), `ExileSelfCost` (85), `ExileSelfFromGraveyardCost` (98 and `Card`'s graveyard-keyword builders) and `ReturnSelfToHandCost` (15) name one fixed object, the ability's source, with no choice at payment, the way `PutCounterOnSourceCost`, `RemoveCounterFromSourceCost` and `PutSelfOnBottomOfOwnersLibraryCost` do; the surviving per-verb costs are payer-chosen, and every consumer of theirs (116 `SacrificePermanentCost` sites, 38 `ReturnPermanentToHandCost`, 11 `ExilePermanentCost`, 181 `ExileCardsFromGraveyardCost`: `consumedPermanentFilter`, the `ExtractedCosts` slots and prompts, the spell's additional-cost path, a ransom's candidates, the AI's cheapest-permanent valuation) would have to refuse a source form, for no shared payment code (the source and the chosen permanents already depart as one batch, `costSacrificePermanents`). Their rules are the source's own: a resolution sacrifice of a source that left can't be paid (CR 118.12's Standstill example), its power is kept as last known (signed for Lena), and the graveyard ability's exile-this-card cost keys the stack entry's exile version; `ExileCardsCost(CardSubject)` is resolution-only, so it isn't a home either. The class-keyed `SacrificeSelfCost` checks are 8 (activation 4, resolution payment 2, ransom 2), the rest read `CostEffect` facets. The granter's `SacrificeSourceEquipmentCost` (4) and `ExileSourceEquipmentCost` (1) stay beside `TapGrantingEquipmentCost` and `UnattachSourceEquipmentCost`: their object is the granting Equipment, not the source (the activator must control it, CR 701.21a and Blazing Torch's rulings, and it is the damage source). Stay (one card or rule each): `SacrificeCreaturesWithTotalPowerCost`, `SacrificeDistinctNamePermanentsCost`, `SacrificePermanentsSequenceCost`, `ExileArtifactsWithTotalManaValueCost`, `ExileInstantOrSorcerySpellCost` (a spell), `ExileTopCardOfLibraryCost`, `ReturnCardFromGraveyardToHandCost` (a graveyard card, not a permanent), `PutCounterOnOpponentCreatureCost` (cumulative upkeep: a creature chosen per counter) beside `PutCounterOnControlledCreatureCost`.
- Rescuer Sphinx, Mariposa Military Base (the last of May's 11, set aside by run 25's verdict, not an owner's decision): as-enters replacements, each with its line under Costs below. Channel folded in entry 16 C101 (`GrantStaticEffectToPlayerEffect.untilEndOfTurn(new MayPayLifeForColorlessManaEffect())`), and so did `PayLifeOrPayManaCost` (Redirect Lightning, the Defiler units: `AnyOfCost.lifeOrMana`, paid together as `AdditionalSpellCostService.LifeOrManaCost` units).
- Boost: the `StaticBoostEffect` family (a static ability's boost over a set that isn't locked in, re-read at every layered pass, CR 611.3a, with its per-creature amount forms) is no resolving `BoostEffect`. P9 folded the while-tapped record (`BoostEffect` / `GrantKeywordEffect` with `WHILE_SOURCE_REMAINS_TAPPED`, `DurationClock.begins`), the chosen-type records and Hand of Vecna's (`ChoosePermanentsEffect` + `BoostEffect.of(thisWay(CHOOSE))`). The poison-counter record folded in entry 16 C91 (`PoisonCounters(CountScope)` read per creature).
- Damage: P11 folded the each-creature-to-itself record (`DealDamageEffect.eachToItself`, now one damage event), Grim Contest and The Great Aerie (two group bites with `SourceToughness` in `SequenceEffect.simultaneous`), Dizzying Gaze and Pain for All (`dealtBy(lastAttachedCreature())`), Legolas's Quick Reflexes (`SequenceEffect.upToOneTarget(toTargetCreature(SourcePower))`) and Swooping Pteranodon (`to(triggering(), 3).dealtBy(target())`). Incite Rebellion folded in entry 16 C91 (`CountScope.SOURCE_CONTROLLER`: `SequenceEffect.simultaneous` of `eachEvaluatedFor(PermanentCount(creature, CONTROLLER), eachPlayer())` and `eachEvaluatedFor(PermanentCount(creature, SOURCE_CONTROLLER), allCreatures())`). Left, one card each: Mage Slayer (`EquippedCreatureDealsPowerToAttackedTargetEffect`: no `DealDamageEffect` recipient is "the player or planeswalker it's attacking" and `DealDamageToAttackedTargetEffect` takes no dealer); Aura Barbs (`EachEnchantmentDealsDamageToControllerThenEachAuraToEnchantedCreatureEffect`: its first wave is `to(controllerOf(enchantments), 2).dealtBy(enchantments)`, the second needs a per-dealer recipient, "the creature it's attached to"); Spinning Wheel Kick folded in entry 16 C80 (`DealDamageEffect.bite(0, 1)`: the bite's recipient group is every target of that group).
- Destroy and exile: P12 folded Seeds of Innocence (`DestroyTargetPermanentEffect.all(artifact, true)` + `GainLifeEffect(AmountThisWay(DESTROY, MANA_VALUE).includingUnremoved().controlledByYou(), eachPlayer())`, each player's amount evaluated for them, one life gain each; an indestructible match now records its mana value). Left: `DestroyAllPermanentsEffect` (Stench of Evil only, `(filter, thenEffect)`; see its line above); `ExileAllPermanentsEffect` (five one-card riders: `ExileTargetPermanentEffect`'s `SourceLink` takes only a target or triggering subject, so a set exile can't be tracked with the source (Day of the Dragons, Laezel's Acrobatics, Dimensional Breach); Dimensional Breach's "at the beginning of each player's upkeep, for as long as any remain exiled" return has no step (`RegisterDelayedStepTriggerEffect` triggers once, the next time); Divine Purge's perpetual changes and owner's play permission and Heartless Conscription's controller's any-mana play permission are no verbs over `cardsThisWay(EXILE)`); `DestroyTargetPermanentThenEffect` is gone (entry 16 C73 and C74 split its last 14 cards onto the destroy step and plain riders); `ExileChosenPermanentsEffect` (8 cards: the linked ones need that same `SourceLink` on a `thisWay(CHOOSE)` subject (Wormfang Turtle and Newt `withSource`, which `ExileTargetPermanentEffect(thisWay(CHOOSE)).withSource()` expresses since entry 16 C76's Wormfang Crab, Yannik `untilSourceLeaves`, CR 610.3); the five unlinked ones, Fugitive of the Judoon's two choices among them, not re-checked in P12).
- Conjure: P13 folded Thendar (`ConjureCardsEffect.named(..., ontoBattlefieldTapped()).conjuredBy(controllerOf(triggering()))`) and the three battlefield duplicates (`ConjureCardsEffect.duplicateOf(subject, ontoBattlefield())`, Three Tree Battalion's 1/1 as `PerpetuallySetSourceBasePowerToughnessEffect(1, 1, createdThisResolution())`). Left: `ConjureCardOntoBattlefieldEffect` (engine-built option of `DraftFromSpellbookEffect`'s named-options draft: `ConjureCardsEffect` has no drafted-not-conjured form, Brood Astronomer, and no entering counters, Volatile Orbit's eight charge counters). C100 folded Archival Whorl's gift (`ConjureCardsEffect.named(..., ontoBattlefield()).conjuredBy(giftOpponent())`).
- Reveal heads (the Reveal records of three or more cards; audited in P7, which folded the mass sacrifice, mass regeneration, Mirrorform and five reveal heads; P8 folded the reveal-until-count, choose-to-discard and chosen-type heads and the 15 stack users of the any-number hand reveal): `RevealAnyNumberOfCardsFromHandEffect` (2, Metalworker and Sacellum Godspeaker, no handler: a mana ability resolves at once off the stack in `ActivatedAbilityExecutionService`, so there are no step records for `AmountThisWay(REVEAL)` to read; folds once mana abilities run steps).
- Kept on purpose (checked in step 10, no work): `CreaturesCantAttackControllerUnlessPredicateEffect` (whom a creature may attack, also floated), `MakeAllCreaturesUnblockableEffect` (a rule, not a locked set, CR 611.2c), `MustBlockTargetCreatureEffect`, `GoadCreaturesUntilNextTurnEffect` (covers later creatures), `GoadEquippedCreatureEffect` (static), `ExileCardsEffect.eventValueFilter` (7 card files); checked in P7: `RevealSubtypeOrEntersTappedEffect` (an as-enters replacement read by battlefield entry, 21 lands, as its counters twin), `RevealDrawnCardsEffect` (a static read by `DrawService` as each card is drawn), the reveal costs `RevealCardFromHandCost`, `RevealXCardsFromHandCost`, `RevealChosenPlayerCost` (paid before the ability is on the stack, not steps). Checked in P10: `RemoveAllCountersFromTargetPermanentEffect` (every counter kind at once, from permanents and players, a player-or-permanent target; `RemoveCountersEffect` is one kind over permanents only), `RemoveAllCountersAsEntersForCountersEffect` (an as-enters replacement asked before entry, CR 614.1c). Checked in P11: `DealDividedDamageEffect` (the division is announced as it is cast, CR 601.2d, not an amount read at resolution), the fight records (`FightTargetsEffect`, `FightEffect`, `EachFightsADifferentOneEffect`: fight is its own keyword action with its fought events, neither creature dealing damage if either is gone, no longer a creature or an illegal target, CR 701.14b; not a dealer rider on `DealDamageEffect`). Checked in C2: `DrawUpToNCardsEffect` (the drawer's choice of how many to draw, which an effect allowing one draw a turn restricts, CR 121.2b; its recipient is a `PlayerSubject` now), Grist, the Hunger Tide's `BecomeCreatureOutsideBattlefieldEffect` (one card's own ability that functions everywhere but the battlefield, CR 113.6c, read through `SelfOutsideBattlefieldCreatureEffect` by `GameQueryService` and `DeckValidationService`).

#### Blocked records by cause (112)

#### The first half prompts mid-step (blocked-step-model) (4)

The fused record's first half pauses mid-step for a prompt, so it can't be an earlier step; unblocked by moving the handler onto the step model (`leave-battlefield-redesign.md` step 14). C9 (2026-12-02) gave `CastCardEffect` the free cast of a card still revealed in a library (`of(revealedThisWay(p)).withoutPayingItsManaCost()`, one `LibrarySearch` `CAST_WITHOUT_PAYING` choice, the resolution resuming with the next step) and folded the reveal-until, Treasure Keeper and Mirrored Depths records onto it; C17 (2026-12-02) made the cast a recorded step (`StepKind.CAST`: a `CastCardEffect` step begins it as nothing and every spell cast while the entry resolves or waits mid-resolution adds to it, `SpellEvents`; "if you don't cast it" is `NotCondition(HappenedThisWay.cast())`) and folded Yennett, Talent of the Telepath ("up to two" as a second offer, CR 608.2g), Chaos Wand, Dazzling Sphinx, Gríma (onto `ExileCardsFromTopUntilEffect` + `CastCardEffect` over `cardsThisWay(EXILE)`) and Spellshift (Strago and Relm's record stays, unique: its cast creature spell's haste and end-step sacrifice have no `CastCardEffect` rider); C29 (2026-12-03) made the keyword actions recorded steps (`StepKind.BEHOLD`, `COLLECT_EVIDENCE`, `FORAGE`; `HappenedThisWay.beheld()` / `collectedEvidence()` / `foraged()`) and moved their "if you do" / "when you do" riders off `BeholdEffect`, `CollectEvidenceEffect` and `ForageEffect` onto following steps (and Lamplight Phoenix's record onto `CollectEvidenceEffect.otherThanThisCard()` + an exile and return); C30 (2026-12-03) made `LookAtTopCardsEffect` a CHOOSE step (begun as nothing, the cards it puts into a hand recorded unasked or as its pick is answered; its no-card and selected-card riders are `ConditionalEffect(NotCondition(HappenedThisWay(CHOOSE)))` / `HappenedThisWay.toACard(CHOOSE, filter)` steps; its battlefield, top-of-library and graveyard picks record nothing chosen yet) and gave it exile forms recording the EXILE step (face up, or face down with the exiler's look, CR 406.3), folding the may-exile-and-play record and Florian onto `AllowPlayCardsFromExileEffect` over `cardsThisWay(EXILE)`, The Dragon-Kami Reborn onto `PutCounterOnExiledCardsEffect`, and kinship onto a look, a reveal offer (`TopCardOfLibraryMatchesPredicate` judging a source-relative predicate) and a `HappenedThisWay(REVEAL)` payload; C38 (2026-12-03) folded Cut a Deal onto `DrawCardEffect(1, eachOpponent())` + `DrawCardEffect(PlayerCount(playersThisWay(DRAW)), you())` (C37's draw step run again after a replacement's answer); C63 (2026-12-04) moved amass onto steps (the token, a CHOOSE step that is "the amassed Army", the counters and the subtype; `AmassGoblinsEffect.by(player)`) and folded the graveyard instant-or-sorcery cast onto `CastCardEffect.of(targetCard(...))` (`copyingEach`, `offeringEach`); C64 (2026-12-04) gave `CastCardEffect` a play form (`play(cards)`: the first card named in a library, a land played as the caster's land play only on their turn with a land play left, CR 305.2a, 305.3, a nonland card cast as the free library cast) and folded Djinn of Wishes, Leaf-Crowned Elder and Quicksilver Sea onto it (Djinn's "if you don't, exile it" an exile step over `revealedThisWay()`), and Swindler's Scheme's engine-built offer onto a `CastCardEffect` step; what is still missing below: a paid (not free) cast from a library.

- `CastTopCardFromLibraryForManaEffect`: no card (engine-built): the paid-cast continuation of `RevealTopCardMayCastForManaOrPutLandOntoBattlefieldEffect` (Jadzi), after its resolution-time mana payment; goes with that record.
- `ExileAnyNumberOfOwnGraveyardCardsWithFourCardTypesThenPutPermanentOntoBattlefieldEffect`: Winter. C67 folded its sibling (Specter of Mortality) onto `ChooseCardEffect.upTo(cardsInYourGraveyard(f), MAX)` + `ExileCardsEffect.cards(cardsThisWay(CHOOSE))`; the rest exists too (`ChooseCardEffect.oneOf(cardsThisWay(EXILE, permanent card))` + `PutCardsOntoBattlefieldEffect(cardsThisWay(CHOOSE)).withCounters(FINALITY, 1)` in a `ConditionalEffect(HappenedThisWay.exiled())`). Left: "with four or more card types among them" is a constraint on the chosen set as a whole that `ChooseCardEffect` has no form of (one only Winter would set); its record still re-asks by `rerunCurrentEffectAfterInteraction`.
- `ExileSelfAndSaddledCreatureEffect`: saddler choice then flicker; Fortune, Loyal Steed.
- `RevealTopCardMayCastForManaOrPutLandOntoBattlefieldEffect` (Jadzi): "you may cast it by paying {1} rather than paying its mana cost": `CastCardEffect` casts a library card only for free (C9); no alternative-cost form of the library cast. C64 left it: the free library cast (`LibraryChoiceHandlerService` CAST_WITHOUT_PAYING, `FreeCastCostIncreaseSupport`, `PayFreeCastCostIncreaseEffect`'s paused casts) charges a total cost of {0} plus increases less reductions, and a `{1}` alternative cost (CR 118.9, 601.2f) needs that base threaded through every one of its pauses (targets, modes, split halves, cost-increase questions); the land half is `PutCardsOntoBattlefieldEffect` over `revealedThisWay(land)` (not a land play, Jadzi's ruling). The record's own path also defects: it asks for {1} before the cast as an "unless" payment, then puts the spell on the stack without charging its cost increases (Thalia, Guardian of Thraben).

#### Each player chooses, then all act (blocked-player-loop) (15)

Each player chooses in its own continuation; unblocked by a generic "each player chooses, then all act" loop (CR 101.4, 608.2e).
Built so far: `ChoosePermanentsEffect.eachChoosesOne` ("each [player] chooses a [permanent] they control") and, entry 16 C11,
`.eachChoosesOneOf` ("each player chooses a creature [you don't control]", among all the candidates) with
`.startingWith(FirstChooser.YOU / NEXT_OPPONENT)` and `.eachMayChooseNone()`: one choice of one permanent per player, one CHOOSE
step, then any verb over `thisWay(CHOOSE)`; entry 16 C12, several of their own each (`.eachChooses(players, n, ...)`,
`.eachChoosesUpTo`, `.eachChoosesAnyNumber`, `.withTotalPowerAtMost(n)`) and "the rest" as a verb over `except(set, thisWay(CHOOSE))`
(`SacrificeSelfEffect` sacrifices such a set, each by its controller), `ExileTargetPermanentUntilSourceLeavesEffect.chosen()`; entry 16 C13,
`ChooseCardEffect.eachChooses(players)` (each player chooses among their own cards of a hand or graveyard, APNAP, one CHOOSE
step, then `DiscardCardsEffect` / `PutCardsIntoHandEffect` / `PutCardsIntoLibraryEffect` / `PutCardsOntoBattlefieldEffect` /
`ExileCardsEffect.cards` / `RevealCardsFromHandEffect` over `cardsThisWay(CHOOSE)` or `except(cards, cardsThisWay(CHOOSE))`); `EachPlayerMayEffect` ("each player may [X]", then X once over `acceptedPlayers()`);
`UnlessPaysEffect.eachUnless` / `forEach`; `SacrificePermanentsEffect` with `countPerSacrificingPlayer`; entry 16 C14, an amount read
per player or among them for those verbs and the CHOOSE step: `LeastAmongPlayers` ("the player who controls the fewest", `.aboveLeast`
for a player's excess over it) as `eachChooses`' count, `Divided.roundedUp`, `DiscardEffect.eachEvaluatedFor` / `.matching` for
each player (Balance, Pox, the down-to-count sacrifices, Gutmorn); entry 16 C15, "each player may" offers folded onto `EachPlayerMayEffect`
(deciders such as `opponentsOf(triggeringPlayer())` or `matching(eachPlayer(), PlayerCanBeMadeToDiscardPredicate)`, "each who doesn't"
over `except(players, acceptedPlayers())`, "for each who did" `PlayerCount(acceptedPlayers())`), "X or Y" offers onto
`UnlessPaysEffect.eachUnless` (an `AnyOfCost` ransom), and Enslaved Horror onto `ChooseCardEffect.eachChooses`; entry 16 C16,
"each player chooses a creature type / a color" as `ChooseCreatureTypeAtResolutionEffect.each(players)` /
`ChooseColorAtResolutionEffect.each(players)` (answers kept on the entry by chooser), the verb filtered by "a type chosen this way"
or by the chooser's own answer (`PermanentHasChosenSpellColorPredicate.chosenByItsController()`; Harsh Mercy, Patriarch's Bidding,
Selective Obliteration); entry 16 C24, "each player may discard a card" as `ChooseCardEffect.upTo(cardsInHands(eachPlayer(), null), 1, ...)
.eachChooses(eachPlayer())` + `DiscardCardsEffect(cardsThisWay(CHOOSE))`, "each player who discarded a card this way" / "who doesn't" as
`playersThisWay(DISCARD)` / `except(eachPlayer(), playersThisWay(DISCARD))` (Mog, Moogle Warrior; Borderland Explorer; The Death of Gwen
Stacy; Tomb of Annihilation's "unless they discard" onto `eachUnless` + `DiscardCardTypeCost`); entry 16 C33, one of their own for each
quality as `ChoosePermanentsEffect.eachChoosesOneOfEach` / `.eachChoosesUpToOneOfEach` with `Each.ofSubtypes(...)` (a permanent with
several qualities offered again for each, or not with `.offeringEachOnce()`: Global Ruin, Planar Overlay, Stick Together); entry 16 C34,
the CHOOSE step keeps who chose what (`StepOutcome.choices`; `thisWay(CHOOSE)` still each once), a counter per choice as
`AmountThisWay.timesChosen()` (Eye of Doom), and damage to each opponent by the power of the creature they exiled as
`DealDamageEffect.eachEvaluatedFor(AmountThisWay.exiledPower().controlledByYou(), eachOpponent())` after the exile (Ol Rin's Searing
Light); entry 16 C35, "each [players] chooses one of [options]" as `ChooseOptionEffect.each(players, options...)` (`.startingWithYou()`;
its own CHOOSE_OPTION step) and its acts over `playersWhoChose(option)` / `PlayerCount(playersWhoChose(option))` (The Pit, Master
of Ceremonies, Seize the Spotlight); entry 16 C47, "each player chooses a nonland permanent they don't control" as
`ChoosePermanentsEffect.eachChoosesOneTheyDontControl` (`EachChoice.among`: own, all, or not their own), "that hasn't been chosen this
way" as `.offeringEachOnce()` on a choice among all, and "starting with the next opponent, each opponent chooses a different card from
among them" as `ChooseCardEffect.eachChoosesADifferentOne(players).startingWith(FirstChooser.NEXT_OPPONENT)` (Fortunate Few, Manifold
Insights, Rejoin the Fight); entry 16 C48, "each player gains control of / creates a token copy of the creature they chose" as the
verb's player `Subjects.itsChooser()` over `thisWay(CHOOSE)` (`GainControlOfTargetEffect.gainedBy`, one control change for all;
`CreateTokenCopyOfTargetPermanentEffect.forController`; Order of Succession, Caught in a Parallel Universe, their direction in
required-by-multiplayer.md entry 16); entry 16 C110, "any player may exile N cards from their graveyard" / "each player may ante" as
`EachPlayerMayEffect` over `matching(eachPlayer(), PlayerHasCardsInZoneAtLeastPredicate(zone, n))` (Carrion Rats, Carrion Wurm, Rebirth),
"its controller may exile it" over `controllerOf(allTargets())` then `ConditionalEffect(AmountAtLeast(...), ...)` (Disorienting Choice), and
"each opponent blights 1" as `eachChoosesOne` among creatures matching `PermanentCanHaveCountersPredicate` + `PutCountersEffect...placedByEachController()`
(High Perfect Morcant). What the rest still need, by shape (each line names its card):
(a) each chooses one permanent, then a verb the CHOOSE step can't carry yet: a coin flip per player choosing who sacrifices
(Goblin Assassin), a copy over the choices: the controller's own choice for each opponent copied with the chosen set's total power and
toughness as a colorless Eldrazi (Benthic Anomaly: a total over a set, a copy verb; its two choices fit `keptApart()`, C39), an ordered first-and-second
choice copied by each chooser with counters on the token they created (Human-Time Lord Meta-Crisis: each chooser's own copy is
C48's `forController(itsChooser())`; left: the order of the two and "the token they created");
(b) each keeps some of their own, then the rest [verb], where the keep or the verb is still missing: a lasting grant over the chosen
whose "you" is the spell's controller (Promise of Loyalty), piles separated by
each opponent (Make an Example), and a keep-or-search split by land count (Natural Balance);
(c) a per-player amount or filter on a sacrifice or discard: none left (entry 16 C14 built it);
(d) each chooses cards of their own, then all move together, where `ChooseCardEffect.eachChooses` doesn't reach yet: a required
one-of-each choice that may choose a card again for another quality (Noxious Vapors), and an exile of chosen hand cards with riders
(the hand-exile riders; a target player as the chooser is `cardsIn...(targetPlayer(), ...)` + `.by(targetPlayerDeclaredElsewhere())`,
entry 16 C25);
(e) each chooses a quality, then a further choice of their own before the next player starts (Grave Sifter: type, then cards), or a
quality neither the C16 type and color choices nor C35's options cover, then an act per answer: a card name per player with a
per-player reveal whose hit or miss depends on that player's own name (Conundrum Sphinx);
(f) an offer per player of a "may" whose answers are acted on together, where a part is still missing: a sacrifice cost filtered
by the permanent sacrificed this way (Braids), a reflexive trigger for each
card drawn this way (Explosion of Riches).

- `EachOpponentChoosesCreatureCreateTokenCopyWithTotalPowerToughnessEffect`: Benthic Anomaly: the controller makes each choice (`oneForEach(eachOpponent(), ...)` fits); left: a total power / toughness amount over the chosen set (`thisWay(CHOOSE_APART)` after a `keptApart()` first choice, entry 16 C39, names it), and a copy verb over `thisWay(CHOOSE)` that makes it a colorless Eldrazi creature (step 10 copy verb).
- `EachOpponentMaySacrificeMatchingPermanentOrLoseLifeAndControllerDrawsEffect`: Braids: `eachUnless(eachOpponent(), SacrificePermanentCost(shares a card type with it), p -> lose 2 + DrawCardEffect(PlayerCount(p))).payingTogether()` after the may-sacrifice fits once a sacrifice cost can filter by the permanent sacrificed this way: the resolution-time cost reads `PermanentSharesCardTypeWithSourcePermanentPredicate` against the entry's source snapshot (Braids), not its sacrificed one.
- `EachOpponentRevealsHandAndExilesCreatureCardEffect`: Valki, re-checked in entry 16 C97: `RevealCardsFromHandEffect.hand(eachOpponent())` + `ChooseCardEffect.exactly(cardsThisWay(REVEAL, creature), 1).fromEachOwner()` fit, and its copy ability already reads `exiledWithSourceUnlinked`; left: "exile ... until Valki leaves the battlefield" over hand cards: `ExileCardsEffect.cards` / `cardsWithSource` has no until-the-source-leaves return (only the graveyard scope's `ownAllMatchingUntilSourceLeaves`, `PendingExileReturn.toGraveyard`), so the hand return (`PendingExileReturn(card, owner, false, true)`, as the revealed-hand choice path does for Kitesail Freebooter) is missing; its engine-built `ChooseCreatureCardFromTargetHandForValkiEffect` and `PendingValkiHandExileChoice` (`CardChoiceHandlerService`) go with the fold.
- `EachPlayerChoosesCreaturePutsVowCounterThenSacrificesRestEffect`: Promise of Loyalty: `eachChoosesOne(eachPlayer(), creatures)` + `PutCountersEffect(VOW, thisWay(CHOOSE))` + `SacrificeSelfEffect(except(allCreatures(), thisWay(CHOOSE)), eachPlayer())` fit (C12); "each of those creatures can't attack you or planeswalkers you control for as long as it has a vow counter on it" needs a lasting grant over `thisWay(CHOOSE)` bound to that counter whose "you" is the spell's controller (`GrantStaticEffectToTargetEffect` is target-only, and a granted static reads the creature's controller).
- `EachPlayerChoosesOneCardOfEachColorThenDiscardsRestEffect`: Noxious Vapors: `RevealCardsFromHandEffect.hand(eachPlayer())` + `ChooseCardEffect.oneOfEach(...).eachChooses(eachPlayer())` + a discard over the rest fit, but a card of several colors may be chosen for each of its colors (Cataclysm's ruling, by analogy) while every color present must be chosen: the required `oneOfEach` never offers a chosen card again and `upToOneOfEach` lets a color go unchosen.
- `EachPlayerChoosesOneOrTwoCreaturesCreatesTokenCopyEffect`: Human-Time Lord Meta-Crisis: `StepOutcome.choices` keeps who chose what (C34) but not first from second; each chooser copying their own choice is `CreateTokenCopyOfTargetPermanentEffect.forController(itsChooser())` (C48); left: an ordered one-or-two choice (which is copied, which one's power counts) and counters on "the token they created" (a CREATE_TOKEN step read per chooser by `PutCountersEffect`).
- `EachPlayerExilesPermanentsOrCardsFromHandEffect`: each player picks among their permanents and hand, then all exiled (Nicol Bolas, Dragon-God; Descent into Madness); re-checked in entry 16 C95: no choice step spans permanents and cards (`ChoosePermanentsEffect` offers permanents, `ChooseCardEffect` cards) and no exile step takes both at once.
- `EachPlayerMayPutCountersOnCreatureAndRestrictAttacksEffect`: Orzhov Advokist, Agitator Ant. Re-checked in entry 16 C110: the choice fits `ChoosePermanentsEffect.eachChoosesOne(eachPlayer(), creatures + PermanentCanHaveCountersPredicate(+1/+1)).eachMayChooseNone()` + `PutCountersEffect(thisWay(CHOOSE), +1/+1, 2).placedByEachController()`, and Agitator Ant's "goad each creature that had counters put on it this way" is `GoadTargetCreatureUntilNextTurnEffect.of(thisWay(PUT_COUNTERS), UNTIL_YOUR_NEXT_TURN)`; left: Advokist's "creatures that player controls can't attack you or planeswalkers you control until your next turn" for each player who put counters, which no grant expresses (`CreaturesCantAttackControllerUnlessPredicateEffect.restrictedAttackerId` is one fixed player, and a player-scoped grant over `playersThisWay(PUT_COUNTERS)` would need it bound per player); both cards fold together. Defect meanwhile: the handler puts each player's counters before the next player chooses (both rulings: all choose, then the counters are put at once, CR 101.4).
- `EachPlayerNameCardRevealTopEffect`: every player names, then all reveal (Conundrum Sphinx); a miss also goes to the bottom, not the graveyard.
- `EachPlayerPaysAnyLifeForTokensEffect`: rounds of payments repeat until nobody pays, then each gets tokens (Plague of Vermin).
- `EachPlayerReturnsCreaturesOfChosenTypeFromGraveyardToHandEffect`: Grave Sifter: each player in APNAP order must choose a type and then which of their cards of it to return before the next player chooses (CR 101.4), then all return together; `ChooseCreatureTypeAtResolutionEffect.each` + `ChooseCardEffect.eachChooses` would ask every type first, then every card choice, and the handler does the same today (order defect): needs the two choices interleaved per player.
- `ExplosionOfRichesEffect`: Explosion of Riches: 'draw a card, then each other player may draw a card' fits (`DrawCardEffect(1)` + `EachPlayerMayEffect.of(eachOpponent(), prompt, players -> DrawCardEffect(1, players))`; C37's DRAW step names the cards); left: 'whenever a card is drawn this way' is one reflexive triggered ability per card drawn, each with its own target opponent chosen at random, which no step queues. Re-checked in entry 16 C93: also needs an opponent-only random target for a made ability with no card target group, and a DRAW count that isn't stale when no opponent draws (`EachPlayerMayEffect` skips its payload then, so a later `AmountThisWay(DRAW)` reads the controller's draw again; the per-card queue can go inside the payload).
- `MakeAnExampleEffect`: all opponents separate (APNAP), then the controller chooses every pile, then one sacrifice batch (CR 608.2e); PendingMakeAnExample carries the separations and chosen creatures.
- `NaturalBalanceEffect`: Natural Balance: land counts read once, then each player with six or more lands chooses five and sacrifices the rest and each with four or fewer may search for up to five minus that many basic lands, in APNAP order through BasicLandSearchQueueSupport and the ….
- `ShuffleTargetPermanentsThenEachControllerMayCastEffect`: Guff Rewrites History: each player who controlled a shuffled permanent may cast the nonland card they exiled for free: a resolution cast offered to several players in turn, which no step does.

#### A subject or step result that does not exist yet (8)

Entry 16 C18 (2026-12-02) made `otherPermanentsSharing` / `otherCreaturesSharing` read a named permanent that left the battlefield as it last existed (CR 608.2h) and judge their filter on the others only, and folded Spreading Plague, Eye of Singularity and Dual Nature onto it (over `triggering()`) and Feint onto `blockersOf` + `PreventDamageEffect.allCombatBy`. Entry 16 C19 (2026-12-02) built `DeclareTargetEffect` (a step that only declares a target, for one only a relative subject reads), `blockedBy(blockers, filter)` and `attachedTo(attachments, filter)` (the host as it is, else as the departed attachment last had it), and folded Trial, Unforge, Glamer Spinners and Dream Fighter (`allOf(source(), triggering())`). Entry 16 C70 (2026-12-04) built the fight verb `FightEffect(fighter, opponent, …)` over `FightSupport` (the source, entering, enchanted and returned-permanent fight records folded onto it; a reflexive ability now carries the permanents its maker returned) and folded Severance Priest and Skyclave Apparition onto `CreateTokenEffect.forController(ownersOf(exiledWithSource()))`. The clusters left, by missing part: Spellweaver Volute's card in a graveyard an Aura enchants and the Animate Dead family's never-attached Aura (no permanent subject reads either); a trigger event's combat opponents (Godsend), a blocker subject for `MustBlockSourceEffect` (Crashing Boars); a copier subject (the two until-end-of-turn copy heads); a token-attach primitive over `createdThisResolution()`; and one-card subjects (the rest). Entry 16 C71 (2026-12-04) gave `CopyImprintedCardAndMayCastCopyEffect` `castBy(PlayerSubject)` and `castingIfAble()`, folding Eye of the Storm here and `ExileGraveyardInstantsOrSorceriesAndCastCopiesEffect` (Spelltwine, Mysterious Stranger, Arcane Proxy, Bloodthirsty Adversary) from Costs. Entry 16 C72 (2026-12-04) built `AmountThisWay.discardedManaValue()` and folded the two "then" carriers: `DiscardCardThenEffect`'s last 25 cards onto `DiscardEffect` + `ConditionalEffect(HappenedThisWay…, QueueReflexiveAbilityEffect[.withEventValue])` (CR 603.12) and `PutCardToBattlefieldThenEffect`'s 8 onto `ChooseCardEffect` over `cardsInYourHand` + `PutCardsOntoBattlefieldEffect` + `returnedThisResolution()`. Entry 16 C73 (2026-12-04) built `HappenedThisWay.died(kind[, filter])` ("if that creature dies this way", CR 700.4: a permanent the destroy or sacrifice step removed went to a graveyard, a token included, judged as it last existed) and made a single-target destroy step record its departure (so `AmountThisWay(DESTROY, POWER / TOUGHNESS / DIED)` read it), folding Kalitas, Bloodchief of Ghet and the dies-this-way `DestroyTargetPermanentThenEffect` cards (Cinder Cloud, Kaervek's Purge, Tuktuk Scrapper, Werewolf Ransacker). Entry 16 C74 (2026-12-04) gave `ManifestDreadEffect` a player subject (`by(players)`, `forController()` = `by(you())`), made `CreateTokenCopyOfCardEffect` honour its options' `forController(players)` and `CountScope.TARGET_PLAYER` read a removed target's last-known controller (CR 608.2h), and split the last 10 `DestroyTargetPermanentThenEffect` cards (Unwanted Remake, Dwarven Confluencer, Roiling Terrain, Impose Hierarchy, Parting Thoughts, Faller's Faithful, Feast of Worms, Public Execution, Break the Spell, Engulfing Slagwurm) and Infinite Authority's delayed destroy onto `DestroyTargetPermanentEffect` and plain steps; the record, its handler and `ResolveRiderForPlayerEffect` are deleted. Entry 16 C76 (2026-12-04) re-triaged every blocked line and folded the records today's parts already express: Turbocharged Escape (`ChoosePermanentsEffect` + `PerpetuallyGrantCardCharacteristicsEffect.to(cardsOf(thisWay(CHOOSE)))`), Wormfang Crab (`ChoosePlayerEffect.opponent()` + `ChoosePermanentsEffect.chosenBy(playersThisWay(CHOOSE))` + `ExileTargetPermanentEffect(thisWay(CHOOSE)).withSource()`), Cinderheart Giant (`ChoosePermanentsEffect.atRandom`), Cerebral Eruption (a reveal step, `toEach(...).andTo(player)` over `AmountThisWay.revealedManaValue()` and `ReturnToHandEffect.selfSpell()` behind `HappenedThisWay.toACard(REVEAL, land)`) and Aspiring Champion (reveal until, put, shuffle, `HappenedThisWay.toA(RETURN, Demon)` and `dealtBy(returnedThisResolution())`), with Mirror of Life Trapping and Prototype X-8 from the parameter section and Soldevi Heretic (`EachPlayerMayEffect` over the new `Subjects.targetPlayerDeclaredElsewhere(group)`) from Other. Entry 16 C80 (2026-12-04) gave `CardSubject.TargetGraveyardCards` the activation path (Bow of Nylea) and the trigger path (a target group of graveyard cards is the trigger's graveyard target, The Moonbase), built `AmountThisWay.permanentsDealtDamage(filter)` (Shellshock), and folded Spinning Wheel Kick onto the bite and Soul of Shandalar, Chandra, Pyromaster and Ravager of the Fells onto two group damage steps. Entry 16 C90 (2026-12-05) re-triaged every blocked line and folded the records today's parts express: Trial of Agony (Retribution's choose-among-the-targets shape, from the step-model section), Luminate Primordial (`GainLifeEffect` over `AmountThisWay.exiledPower().controlledByYou()` for each player), Ajani, Outland Chaperone's −8 (a LOOK step with a life-total count, a card choice, a put and a shuffle), Dovescape (`CounterSpellEffect.triggeringSpell()` + a token step for the triggering player), and Aura Graft and Simic Guildmage (`ChoosePermanentsEffect.thatCanHost` + the attach verb, target restriction `PermanentIsAuraAttachedToPermanentPredicate`); a control Aura that changes control now moves its enchanted creature at once (`CreatureControlService.recomputeControls`). Entry 16 C96 (2026-12-05) built conditions that name a subject, `PermanentMatches(PermanentSubject, PermanentPredicate)` and `PlayerMatches(PlayerSubject, PlayerPredicate)` (resolved through the entry the condition is judged for, `ConditionContext.resolvingEntry`; a granted activated ability's entry now records its granter), gave the top-card conditions a `PlayerSubject` owner (`LibraryOwner` deleted) and the most-hand / most-lands / most-life player predicates a strict form, and folded Heliod's Punishment from here and Battle Angels of Tyr from Other. Entry 16 C98 (2026-12-05) folded Dubious Challenge onto a LOOK step, two card choices (the second by the target opponent), an exile, a shuffle and two puts, deleting `PendingDubiousChallengeChoice` and its `LibraryChoiceHandlerService` paths. Entry 16 C104 (2026-12-05) built `Subjects.triggeringAttackers(filter)`, `Subjects.pairedWith(permanent)`, `Subjects.topCardsOfGraveyard(owners, count)`, `MustBlockSourceEffect.blockedBy(blockers)`, `ExileTokensCreatedWithSourceEffect.allOthers()` a `targetSpell()` reading of `CardSharesCardTypeWithPermanentsPredicate` and `CardSharesColorWithPermanentsPredicate`, and folded Chatzuk, Mighty Guitarist, Joint Assault, Counterlash, Crashing Boars, Faerie Artisans, Phyrexian Grimoire and Kasmina, Enigma Sage. Entry 16 C105 (2026-12-05) built `CardHasGreatestManaValueAmongCardsPredicate` (bound by `bindCardSubjects`, which hand, library and command-zone subjects now apply to their filters), `PerpetuallyBecomeCreatureEffect.to(cards)`, `Subjects.beheld()` (the behold cost's permanent card or hand card in its hand stay), `Subjects.combatOpponentsOf(creatures)` (what a creature blocked or was blocked by this combat) and a resolving spell's own card as `sourceObjectCard()`, and folded Fuel Tank Feaster, Wildgrove Summoner, Plunderer's Prize, Territorial Strike and Godsend. Entry 16 C112 (2026-12-07) folded the Animate Dead family onto `SacrificeSelfEffect` over `controlledBy(eachPlayer(), PermanentIsChosenPermanentPredicate(PUT_ONTO_BATTLEFIELD))` (the predicate now reads a departed source as it last existed) and Reality Acid over `attachedTo(source(), any)`, gave `CopyImprintedCardAndMayCastCopyEffect` `payingInsteadOfManaCost(manaCost)` (CR 118.9) and folded `CopyCardsExiledWithSourceAndMayCastCopiesEffect` (Wizard's Spellbook, Blue Mage's Cane, Panoptic Mirror and Signature Spells over a `ChooseCardEffect`, Zethi over `exiledCards(you(), CardHasCounterInExilePredicate(KICK))`; `PendingInteraction.ExiledSpellCopyChoice` went with it), and deleted the dead `PutChosenCardFromHandOntoBattlefieldEffect`.

- `ChoosePlayerOnEnterEffect`: read by AsEntersInteractionService only, with a two-player count the opponent sibling lacks; a candidate subject needs the opponent readers unified first. Re-checked in entry 16 C112: an as-enters record with no resolution step, and no shared replacement expresses "choose a player" (`ChooseOpponentOnEnterEffect` offers opponents only, `TwoPlayerChoiceOnEnterEffect` is a separate path); left until the as-enters player choices are one record.
- `ConjureCardIntoGraveyardThenDoubleAndShuffleEffect`: fixed in place under the owner's 'it' decision (CR 400.7, 400.7e): the dying Slime is the card in its graveyard stay (sourceObjectCard), doubled and shuffled only while still there; each card's own P/T doubled (CR 701.10b; a Clone's 0/0 card gains nothing).
- `CopyDrawnInstantOrSorceryAndMayCastCopyEffect`: God-Eternal Kefnet (re-checked in entry 16 C71): the copy's {2} reduction would be a survivor option only Kefnet sets (no other card copies with a reduction), and the copy is created in and cast from the hand (ruling; CR 707.12) where the survivor parks and casts from exile. Re-checked in entry 16 C112: still so; `payingInsteadOfManaCost` is a replacing cost, not a {2} reduction, and the survivor parks every copy in exile.
- `CopyEnchantedInstantAndMayCastCopyEffect`: Spellweaver Volute (re-checked in entry 16 C71): needs a card subject for the card an Aura enchants as the Aura last existed (ruling), a copy created in and cast from the graveyard (ruling. Re-checked in entry 16 C112: still no card subject for the card in a graveyard an Aura enchants.
- `EachPlayerShufflesOwnedCreaturesIntoLibraryThenRevealsCreatureEffect`: the shuffle step takes no permanent filter and records no nontoken per player for "each player who shuffled a nontoken creature this way"; one card (Collision of Realms). Re-checked in entry 16 C112: still so (a shuffle-into-library step over `ownedBy(eachPlayer(), creature)` recording nontokens per player, then a per-player reveal-until and one simultaneous put).
- `GrantControllerLibraryTopPermissionForTargetPlayerUntilEndOfTurnEffect`: its floating copy must keep the target player (a player subject bound at resolution, CR 611.2c; no PlayerSubject variant holds a fixed player) and 'spend mana as though it were mana of any color to cast spells this way', which only it sets. Re-checked in entry 16 C112: `Subjects.player(UUID)` holds a fixed player now; left: the library-top play permission names no library owner (`AllowCastFromTopOfLibraryEffect` / `PlayLandsFromTopOfLibraryEffect` are the controller's own, the part `AllowPlayFromAnyLibraryTopEffect` also waits on) and the any-color spending.
- `MayCastExiledCreatureCardsWithHatchingCountersEffect`: its hatching cards are exiled face down and the owner may look at them (NEO ruling); exiledCards' filter judges a face-down card without characteristics (CR 406.3a), so 'creature card with a hatching counter' needs a card subject over face-down cards the …. Re-checked in entry 16 C112: still so; `exiledCards(you(), CardHasCounterInExilePredicate(HATCHING) ∧ creature)` would match no face-down card.
- `PlayersLoseLifeEffect`: engine-internal step with players and amounts fixed; not a subject. Re-checked in entry 16 C112: still an engine-internal step (nine engine makers, no card).

#### A parameter only one card would set (21)

Each needs a part only this card would set. Since the owner's decision of 2026-12-05 these fold too, onto a general option on a shared verb, subject, predicate, amount or condition named in rules terms (entry 16 C99 folded Victimize, Zabaz, Jon Irenicus, Curse of Surveillance and Lich; C102 folded Caldera Breaker onto `ExileCardsEffect.cardsWithSource(cardsInYourLibrary(filter))` and a reflexive ability, Stalwart Realmwarden onto `ReduceCastCostForNextMatchingSpellEffect.castBy(player).costingMore()`, Hydroponics Architect onto `PerpetuallyGrantCardCharacteristicsEffect.withSupertypes` and Song of Seasons onto `SeekLibraryEffect.oneCardEach`; C111 folded Lord of the Nazgûl onto `ProtectionFromPermanentsMatchingEffect(PermanentIsRingBearerPredicate)`, Extract Power onto `ExileTopCardMayPlayThisTurnEffect(1, true).fromLibraryOf(eachPlayer()).exiledFaceDown().until(PERMANENT)`, Cloudstone Curio onto `PermanentSharesCardTypeWithTriggeringPermanentPredicate.permanentType()` and Spikeshell Harrier onto the new `ChangeSpeedEffect` with `PlayerHasGreatestSpeedPredicate`).

- `AllowPlayFromAnyLibraryTopEffect`: a library-owner PlayerSubject on AllowCastFromTopOfLibraryEffect / PlayLandsFromTopOfLibraryEffect would be set by this card alone (eachPlayer(), read from a face-up plane) while Xanathar's record stays; folds with it. Re-checked in entry 16 C102: a static with no resolution step, and no shared static expresses another player's library (`AllowCastFromTopOfLibraryEffect` / `PlayLandsFromTopOfLibraryEffect` are the controller's own); it stays until the library-owner option is built for both. Re-checked in entry 16 C111: still so (`AllowCastFromTopOfLibraryEffect` / `PlayLandsFromTopOfLibraryEffect` name no library owner).
- `AttachSourceAuraToRandomOpponentEffect`: left (Maddening Hex): ChoosePlayerAtRandomEffect(except(eachOpponent(), enchantedPlayer())) has no filter for the opponents the Aura could enchant, which the handler narrows to; a player filter with one user. Re-checked in entry 16 C99: also no verb attaches the source Aura to a player (`AttachTargetToSourcePermanentEffect` and the Equipment verbs take permanents); two parts.
- `BecomeTargetPermanentCopyOfTriggeringSpellUntilEndOfTurnEffect`: The Myriad Pools copies the triggering permanent spell (its copiable values on the stack, a face-down spell's included, else its card); no CardSubject names a spell on the stack and it is the one user; the copier half (.by(target())) exists now. Re-checked in entry 16 C102: `BecomeCopyOfSubjectEffect.of(cardsOf(triggeringSpell())).by(target())` would copy nothing once the spell left the stack (`CardsOf` names a spell only while it is there; `cardsToDuplicate(TriggeringSpell)` likewise), where the copy uses the spell's last known information (CR 608.2h); that reader is the missing part.
- `BoostSelfOrPutCounterIfExactlyThreeColorsEffect`: Paragon of Modernity: the ConditionalReplacementEffect shape fits, but no Condition reads the colours of mana spent to activate (ConditionContext carries only the Treasure flag, ColorsSpentToCast reads casts). Re-checked in entry 16 C99: also no Condition compares an amount (`ColorsSpentToCast` is an amount read for casts), so it needs an activation-colors amount and an amount comparison. Re-checked in entry 16 C111: still no activation-colors amount (`TreasureManaSpentToActivate` is the only activation amount).
- `ChooseNumberForCreatedPermanentEffect`: the token copy records no CREATE_TOKEN for "if it's a Saga": it can pause mid-step (Esix, one of several triggering) and end in a continuation; one card (Esper Terra).
- `DamageEachDestroyedPermanentControllerUnlessPaysEffect`: left: the objects departed (destroyed this way, last-known controller) and the unpaid damage is summed per player: a departed-object loop and a per-player amount for this one card (Stench of Evil).
- `EarthbendTargetLandThenFightEffect`: Earth Rumble: the reflexive 'up to one target creature you control fights target creature an opponent controls' needs two target groups (one optional) declared for an ability a resolution makes (re-checked in entry 16 C93: no step-result read is missing; the made ability's effect has one target spec).
- `EnchantedPlayerCantActivateNonManaNonLoyaltyAbilitiesEffect`: Overwhelming Splendor: needs a static form of the player restriction (PlayerRestriction with a PlayerSubject judged as checked, enchantedPlayer() here) and an activating kind that excepts loyalty abilities. Re-checked in entry 16 C111: still so; `PlayerRestrictionEffect` is the floating (resolved) form only ("a static ability's restriction is a different record") and `PlayerRestriction.Kind.ACTIVATE_NON_MANA_ABILITIES` includes loyalty abilities.
- `GainControlOfTargetCreatureOfChosenPlayerEffect`: Preacher: GainControlOfTargetEffect.opponentChosenTarget exists only for a spell's cast-time choice; an activated ability's opponent-chosen target (the two target groups, TargetLegalityService's player-index check) needs that path on activation first; one card.
- `GrizzledHuntmasterEffect`: re-checked in entry 16 C76: `Subjects.cardsOutsideTheGame(you(), creature)` names the outside-the-game choice now; re-checked in entry 16 C95: `IntuitionEffect.andGraveyard()` searches a library with one other zone in one choice now, but not a hand; left: 'search your hand and library for any number of cards with the same name' would be that search over a hand (an `andHand()` zone) with the exiled card's name as its filter, and 'a duplicate for each card exiled from your hand this way' counts only the hand's share of the exile (no `AmountThisWay` reads the zone an exiled card came from); one card. Re-checked in entry 16 C111: `IntuitionEffect` still has only `andGraveyard()`.
- `LandsOfChosenTypeBecomeChosenBasicTypeUntilEndOfTurnEffect`: Vision Charm's first pick is any land type (nonbasic ones too) and the set is the lands of that type; the survivor has no land-type choice step or chosen-land-type predicate, and only this card would set them. Re-checked in entry 16 C111: still so; the handler opens a land-type prompt chained into a basic-land-type prompt (`beginLandsOfTypeBecomeBasicTypeChoice`), a two-prompt choice step to build first.
- `LookAtTopCardsHandTopBottomEffect`: three-way: folding Expressive Iteration's HandBottomExileChoice into HandTopBottomChoice changes the client prompt (handBottomExile and handTopBottom are separate frontend flows); an effect-level fold alone would add a destination only one card sets.
- `NihiloorEnterEffect`: Nihiloor: for each opponent, tap up to one untapped creature you control, and one reflexive ability per creature tapped this way, each naming that opponent and that creature. Its engine-built per-opponent step `NihiloorTapAndStealEffect` (ledger `unique`, entry 16 C2) goes with it.
- `PerpetuallyBoostTriggeringCardByPowerEffect`: fixed in place under the owner's 'it' decision (CR 400.7): the triggering spell's card through Subjects.cardsOf(Subjects.triggeringSpell()), so a countered spell is not boosted (Rothga).
- `PerpetuallyGainKeywordsOfTriggeringCreatureEffect`: fixed in place under the owner's 'it' decision (CR 400.7): the source permanent's own card through SubjectResolutionService.sourceObjectCard, nothing once the Pupa left the battlefield.
- `PutOpponentOwnedExiledCardIntoGraveyardAndGainLifeEffect`: the head offers face-down cards one by one where this chooses a pile: that rule moves to the head first; one card (Ruin Processor).
- `PutTargetExiledCardOwnedByDamagedPlayerOnBottomOfOwnersLibraryAndGainLifeEffect`: targetExiledCard exists; left: an owner that is the damaged player, bound as the target is chosen; one card (Time Reaper). Re-checked in entry 16 C102: no card predicate names a card's owner (an owned-by-triggering-player filter on `targetExiledCard`), and the put-on-bottom verb over an exiled target card would be checked as well. Re-checked in entry 16 C111: still no card predicate names an owner.
- `PutTimeCountersOnTargetExiledCardWithSuspendEffect`: targetExiledCard exists; left: a put-into-exile-from-your-graveyard-this-turn qualifier; one card (Soovril). Re-checked in entry 16 C102: also no card predicate reads 'put into exile from your graveyard this turn' (only `GameData.cardsExiledFromGraveyardThisTurn`, read by its validator), and the time-counter-and-suspend verb over a target exiled card is to be chosen among the several exiled-card counter verbs.
- `RevealUntilTwoNonlandCardsWithManaValueAndCastOneEffect`: the exile-until step stops at one match, and the pick is the cast-one-put-other search destination; one card (Invasion of Alara).
- `SacrificeArtifactThenDealDividedDamageEffect`: Kuldotha Flamefiend: StackedDividedDamageTriggerService announces the division by this class (zero targets allowed); a divided step behind a sacrifice gate needs that service to read through MayEffect/SequenceEffect/ConditionalEffect, an ….
- `SuspectChosenOtherCreatureEffect`: Frantic Scapegoat: 'if you do, this creature is no longer suspected' needs a verb that removes the suspected designation, which only this card has. Re-checked in entry 16 C99: `UnsuspectEffect(source())` exists now; left: `SuspectEffect` records no step for "if you do" (a creature that can't become suspected must not clear it; today an already suspected one does), and the choice among the triggering creatures you control inside the may.

#### Costs, "unless" and payments (8)

C20 built a ransom read from the object a "for each [object] … unless" asks about (`PayManaCost.ofObjectAskedAbout()`, the
object's mana cost as it is asked) and had `SacrificeSelfEffect` sacrifice a chosen set by each controller, folding Tariff. C49
built a choice paid for (`ChoosePermanentsEffect.payingForEach` / `eachChoosesWhichToPayFor`, `AmountThisWay.notPaidFor()`),
folding Fade Away, Killing Wave and Feather. C50 gave `CantAttackOrBlockUnlessPaysEffect` a non-mana cost object paid at declaration
by `CombatCostPaymentService`, folding Hollow Warrior and Floodtide Serpent. C51 paid the sacrifice attack costs the same way
(`paying(SacrificePermanentCost …, ATTACK)`, `creaturesPaying` for a cost another permanent imposes), deleting
`CantAttackUnlessSacrificeEffect`, `CreaturesCantAttackUnlessSacrificeEffect` and `AttackSacrificeCostService`. C101 folded Redirect Lightning's
"pay 5 life or pay {2}" and the Defilers' life-or-mana units onto `AnyOfCost.lifeOrMana` and Channel onto
`GrantStaticEffectToPlayerEffect`, and found `LandDropCost` has nothing left to fold (the cost itself, the ransom of
`youMayPay` since U3b2). C106 folded five one-card lines onto general options: Chitinous Crawler's "you may play it" onto
`CastCardEffect.play(exiledAsCost())` (an exiled card), Sword of the Ages onto `Subjects.sacrificedAsCost()`, Veko onto
`PerpetuallySetSourceBasePowerToughnessEffect.toCards` beside the existing perpetual verbs, Karlach's blue face onto
`CardIsAmongCardsPredicate` in a free-cast grant, Absorb Energy onto `CardSharesCardTypeWithPermanentsPredicate(targetSpell())`.
C107 folded five more: Allure of the Unknown onto `castBy(itsChooser())` (a card choice another player made now keeps its
chooser), The Foretold Soldier onto `ExileTargetPermanentEffect.faceDown()` + `BecomeForetoldEffect.withItsOwnForetellCost`
(foretold for its owner, CR 702.143d), Academy Loremaster onto `GrantStaticEffectToPlayerEffect` (a cost modifier floated on a
player is that player's), Jötun Grunt's cost onto `PutCardsFromGraveyardOnBottomOfLibraryCost.fromSingleGraveyard`, and
Transmute Artifact onto a search, `CardManaValueAtMostAmountPredicate` conditions and an `UnlessPaysEffect`.
Left: the as-enters choices (Mariposa Military Base, Rescuer Sphinx) and the alternative-cost choices (Dream Halls, Amazing
Spider-Man); the rest are one card each, each with its C107 re-check.

- `EmblemGrantsFlashbackEffect`: not folded: Jaya's emblem as CastSpellsFromGraveyardEffect(instant or sorcery) needs an exile-instead option no other user of that record sets (guard rail), and emblem graveyard permissions are not read by …. Re-checked in entry 16 C107: `CastingPermissionService.findFilteredGraveyardPermission` reads no emblem's `CastSpellsFromGraveyardPermission`, and the emblem path is special-cased in `SpellCastingService` (`isFlashbackGrantedOnlyByEmblem`): a casting-path change, not a one-card fold.
- `GainControlOfTargetUntilRansomEffect`: Squidnapper: the ransom ability names the player control was taken from and the source id, known only at resolution; a static GrantActivatedAbilityEffect can't name them until PayRansomEffect and the activation check read the grant source; one card. Re-checked in entry 16 C107: still so (`GrantActivatedAbilityEffect` binds no granting player or source for `PayRansomEffect`).
- `MayHaveThisLandEnterTappedForRadCountersEffect`: Mariposa Military Base (C101 re-check; set aside by run 25's verdict, not an owner's decision): an as-enters replacement (CR 614.1d), "you may have this land enter tapped. If you do, you get two rad counters", with no resolution step; no shared as-enters replacement expresses "you may have it enter tapped; if you do, [effect]" (`MayPayLifeOrEntersTappedEffect` is "pay life or it enters tapped"), so it stays until one does.
- `MayReturnPermanentToHandAndEnterWithCountersEffect`: Rescuer Sphinx (C101 re-check; set aside by run 25's verdict, not an owner's decision): an as-enters replacement (CR 614.1c) asked after entry today; no shared as-enters replacement returns a chosen permanent for entry counters (`SacrificePermanentsAsEntersForCountersEffect` sacrifices any number). Entry 39 moves the choice before entry (`PreEntryChoiceSupport`); fold it after that.
- `ProtectionRacketEffect`: Protection Racket: repeat a process for each opponent in turn order (reveal the top card, that opponent may pay life equal to its mana value, exile it, else into your hand): no for-each-player repeat over a step sequence; one card. Re-checked in entry 16 C107: the one-opponent pass composes (`RevealTopCardOfLibraryEffect` + `UnlessPaysEffect` over `eachOpponent()`), but a fold without the repeat would regress the handler's multiplayer turn-order loop; it waits for a for-each-player step repeat.
- `ReturnTargetSpellOrNonlandPermanentToHandAndPerpetuallyIncreaseCastCostEffect`: the cost step and cardsThisWay(RETURN) exist now; left: the spell-or-nonland-permanent return records no step and its sibling has another target form (Nightclub Bouncer, Talion). Re-checked in entry 16 C106: the spell-or-permanent returns are three sibling records (`ReturnTargetSpellOrCreatureToHandEffect`, Unsubstantiate; `ReturnTargetSpellOrPermanentToHandEffect`, Venser) to unify into one RETURN-recording verb first. Re-checked in entry 16 C107: Nightclub Bouncer alone would be `ReturnToHandEffect.target()` + `PerpetuallyChangeCastCostEffect(cardsThisWay(RETURN), 2)`, but Talion's spell return (`BounceSupport.returnSpellToOwnerHand`) records no RETURN step, so the record stays until the spell-or-permanent return verb does.
- `SharedColorDiscardAlternativeCostEffect`: Dream Halls' discard is a non-mana alternative cost with a choice the cast request carries (sharedColorDiscardHandCardIndex: PlayCardRequest, SpellCastingService, GameActionAvailabilityService, the projection, AiDecisionEngine, the frontend).
- `WebSlingingEffect`: Amazing Spider-Man's text is a keyword grant (each legendary coloured spell you cast has web-slinging {G}{W}{U}, CR 702.188a), not a plain alternative cost: a cast using it is a web-slinging cast (Scarlet Spider's WebSlingingReturnedCreatureManaValue reads ….

#### A delayed trigger shape (5)

A one-shot "at end of combat / at the beginning of the next end step / cleanup step, [do X to it]" about the source, the
attached or the triggering permanent (or a set found as it resolves) is `RegisterDelayedStepTriggerEffect.aboutSourceAtNext` /
`aboutAtNext` (C7 folded ten records onto it). A player found as it registers is bound to it with `.ofThatPlayer(subject)` and
named `triggeringPlayer()` by its effects; "draw a card at the beginning of the next turn's upkeep" is `atNextTurnsUpkeep` (C8).
C21 added `aboutConjured` (the conjured cards) and `aboutPutIntoHand` (the cards a RETURN step put into a hand;
`PutCardsIntoHandEffect` now records one), each card in its stay, and folded Scalesoul Gnome, Spellchain Scatter, Kardum and
Goblin Crash Pilot (whose reflexive damage reads the delayed entry's sacrifice). C66 folded Power Pack
(`ExileCardsEffect.oneTargetFromControllerGraveyard(filter).chosenAtRandom()`, then `aboutExiled` over a free `CastCardEffect`
that exiles the spell instead). What is left needs another part: one about what a put step put from the command zone, or the
engine-built `PendingExileReturns` payload. C42 made the engine-built delayed moves
(`DelayedPermanentActions`: unearth, warp, blitz, tokens exiled or sacrificed at end step or end of combat, ...) ordinary
delayed abilities about their permanents whose effect is the verb over `Subjects.triggeringAll()`. C43 to C45 did the
`PendingExileReturns` payload: every scheduled exile return is a `PendingExileReturns.returnAtNext` / `exiledNow` ability
whose effects are the put verbs over `cardsThisWay(EXILE)`; "tapped and attacking" is
`PutCardsOntoBattlefieldEffect.enteringTappedAndAttacking()` (CR 508.4) and Vanish into Memory's discard
`DiscardEffect(AmountThisWay.returnedToughness(), you())`. C46 cleaned up after them: Senu's "put it onto the battlefield
attacking" is `PutCardsOntoBattlefieldEffect(sourceCard()).enteringAttacking()`, Vanish into Memory is `ExileTargetPermanentEffect`
+ `DrawCardEffect(AmountThisWay.exiledPower(), you())` + `RegisterDelayedStepTriggerEffect.aboutExiled(your upkeep, put,
discard)`, and `StepTriggerService`'s scheduled-return path and the `PendingExileReturn` fields only it read are gone.
`PendingExileReturn` now carries only the until-leaves and until-monarch returns (`PermanentRemovalService`); its
counter, haste, additional-card and attach-to-primary fields are set by no producer any more but are still read there. C108 folded Medomai's Prophecy
(`RegisterDelayedControllerSpellCastTriggerEffect.forTheFirstTimeThisTurn()`, the chosen name fixed as the ability is made) and
Necropotence (`aboutExiled` over `PutCardsIntoHandEffect`, the AI reading the pair as a draw through
`AiUtils.withDrawsDelayedFromOwnLibrary`).

- `CreateTokenAndLinkToSourceEffect`: the token step records CREATE_TOKEN, but the source link and the per-token delayed triggers have no step over createdThisResolution(). Re-checked in entry 16 C108: still open; five cards (Stangg, Tetravus, Splintering Wind, Mysterio, Mechtitan Core), the paired leaves-the-battlefield sacrifice and `ExileTetraviteTokensToPutCountersOnSelfEffect` read `sourceCreatedTokens` and the CREATOR link, so it needs a link step over `createdThisResolution()` and per-token `RegisterDelayedEventTriggerEffect` abouts: a larger change than this batch.
- `DealDamageToDamageSourceCreatureOrSpellControllerEffect`: Tephraderm: DamageTrigger's damageSourceFilter is judged only by a delayed ability's collector and has no spell-source form, so the card's two abilities (a creature source, a spell source) can't be two dealtDamage() triggers yet. Re-checked in entry 16 C108: still open; `DamageTriggers` judges `damageSourceFilter` only for delayed abilities about the damaged creature, so the non-delayed collector needs the filter plus a spell-source form (not a delayed shape).
- `PutCommanderFromCommandZoneOntoBattlefieldEffect`: the command-zone subject exists; left: a delayed ability about what the put step put and a return-to-command-zone effect; one card (Hellkite Courser). Re-checked in entry 16 C108: still open; the choice among several commanders is its own `PendingInteraction.CommanderBattlefieldChoice`, and the end-step return is the engine-built `RETURN_TO_COMMAND_ZONE_AT_END_STEP` action: needs a command-zone put verb with a choice and a return-to-command-zone step.
- `PutLesserManaValueCreatureFromHandOrCommandZoneAndReturnAuraEffect`: re-checked in entry 16 C95: the choice over a hand and the command zone needs a card subject naming both (`ChooseCardEffect` takes one zone's subject; no union subject), and the delayed return attached to what the put step put is the 'delayed ability about a command-zone put' part; one card (Next of Kin). Re-checked in entry 16 C108: unchanged.
- `RegisterDrawCardsAtNextUpkeepEffect`: Lodestone Bauble only (C8 moved the other 57 cards to `atNextTurnsUpkeep` + `ofThatPlayer`): `ofThatPlayer(ownersOf(targetGraveyardCards(...)))` names the targets' owner, but with zero targets its ruling still has a player chosen (the handler takes the controller), and no player subject falls back to another when the first names none; a player choice with zero graveyard targets would make it honest. Re-checked in entry 16 C108: unchanged; needs a player choice when no card is targeted (a new prompt), so skipped.

#### Next-draw replacement payloads (DrawService) (2)

Entry 16 C5 built the payload runner: `RegisterNextDrawReplacementEffect.of(effects…)` / `.forDrawer(subject, effects…)`, a one-shot
"the next time [you / they] would draw a card this turn, [effects] instead" whose effects `DrawService` resolves as a no-stack entry
(`StackEntry.drawReplacement`, the drawer as `triggeringPlayer()`), the rest of a draw sequence waiting for it (CR 121.6b). C6 built
its static sibling: `DrawReplacementEffect.mayInstead(effects…)` / `.instead(effects…)` / `(PlayerRelation drawers, optional,
effects)`, "if [drawers] would draw a card, [you may] [effects] instead", a condition as a `ConditionalEffect` around it, offered
to the drawer as it would apply and resolved by the same runner (Archmage Ascension, Obstinate Familiar, Island Sanctuary). C28 gave
the runner its memory: the payload entry carries the replacements that already applied to (or were declined for) the draw it
replaced (`StackEntry.drawReplacementsApplied`), so a draw in the payload is a draw of the modified event that none of them applies
to again while every other one does (CR 614.5); it bound the activation's X (`bound(card, target, x)`), added
`Subjects.topOf(cards)` and `DrawReplacementEffect.exceptFirstDrawInEachDrawStep()`, and folded Mangara's Tome, Parallel
Thoughts, Chains of Mephistopheles / Magus of the Chains and Aladdin's Lamp. C109 keyed the unreplaced drawn cards to the event
their instruction is part of (`GameData.unreplacedDrawnCards`), so a payload's own draw has its "that card" and the replaced
instruction none (CR 121.6c); made a static replacement compete with a draw doubler for the drawer's choice (CR 616.1); and folded
Abundance (`mayInstead(ChooseOneAtResolutionEffect(...))`), Breathstealer's Crypt (an "instead" after all: draw, reveal
`cardsThisWay(DRAW)`, pay-or-discard) and Zur's Weirding (reveal, `UnlessPaysEffect` over the other players, `ifPaid`
`PutExiledCardsIntoOwnersGraveyardEffect(cardsThisWay(REVEAL))`). What is left needs a step the payload can't yet be composed of.

- `SharedFateDrawReplacementEffect`: Shared Fate: fits `DrawReplacementEffect` with ANY drawers once a step exiles the top card of a chosen opponent's library face down tracked per exiler ('cards they exiled with Shared Fate', each exiler's own look and play permission); still run inline by DrawService (C109 re-check: still missing; `ExileTopCardOfOwnLibraryEffect.exiledFaceDown()` exiles from the own library and tracks no exiler).
- `UnpredictableCycloneDrawReplacementEffect`: Unpredictable Cyclone: fits `DrawReplacementEffect.instead(…)` only with a condition on the draw's cause (a cycling ability of another nonland card, the cycled card's types read by the payload's exile-until), which no `Condition` or payload subject sees; still run inline by DrawService (C109 re-check: still missing).

#### Other (each note names the missing part) (49)

Grouped by the missing part (entry 16 C22, 2026-12-03). C22 folded the 11 records whose part exists now: Oath of Scholars and Oath of Druids (`DeclareTargetEffect` + `activePlayer()` steps), Uro and Kroxa (`NotCondition(SourceWasCastWithEscape)`), Crazed Armodon and Rocket Launcher (`aboutSourceAtNext`), Cryptic Pursuit (`ExileCardsEffect.cards(triggeringCards(filter))` + `untilEndOfYourNextTurn`), Screaming Nemesis (`playersDealtDamageThisResolution()`), Chaos Balor (a subject on the perpetual boost), Prowl (`withSource()` + `playableByOwner()`), Holographic Double (`ConjureCardsEffect.duplicateOf(cardsThisWay(CHOOSE))`), and deleted two dead flows (Echo Chamber's and Extract Brain's old records). C23 folded the two mass gain-control records onto `GainControlOfTargetEffect` over a set (one simultaneous control change; riders over `thisWay(GAIN_CONTROL)`). C38 folded the Cataclysm family (Cataclysm, Cataclysmic Gearhulk, Liliana, Dreadhorde General: `ChoosePermanentsEffect.eachChoosesOneOfEach` with `Each.ofCardTypes`; Tragic Arrogance and Mythos of Snapdax's {B}{R} mode: the new `.oneOfEachForEach`, you choosing for each player; then `SacrificeSelfEffect` over the rest) and Lukka, Coppercoat Outcast (`ExileTopCardOfOwnLibraryEffect` + `AllowPlayCardsFromExileEffect.whileExiled(cardsThisWay(EXILE, creature)).mayOnlyCast().playableOnlyIf(ControlsPermanent(Lukka planeswalker))`, C31's cast-only permission refuses only land cards, so it no longer forbids casting an adventurer as its Adventure; the exile Adventure cast itself is missing-features entry 85). C25 folded the graveyard-choice siblings (a target, active or each graveyard's card returned, exiled or put onto the battlefield) onto `ChooseCardEffect` (`.by(targetPlayerDeclaredElsewhere())` / `.by(activePlayer())` / `.fromEachOwner()`, `upTo` 1 for "may") + `PutCardsIntoHandEffect` / `ExileCardsEffect.cards` / `PutCardsOntoBattlefieldEffect` (new `.exiledIfItLeaves()`), riders over `HappenedThisWay` ("if they don't" is `NotCondition(HappenedThisWay.exiled())`). C39 built `ChoosePermanentsEffect.keptApart()` (its choice also recorded as `StepKind.CHOOSE_APART`, which a second CHOOSE step of the resolution doesn't replace) and `.thatCanHostOneOf`, and folded Risky Move, Gilgamesh, Master-at-Arms and Lynde, Cheerful Tormentor (from "A subject or step result") onto them. C41 made the token-copy step copy a permanent this resolution exiled, destroyed or returned from its departure snapshot (CR 608.2h, 707.2) and gave it a copy exception measured as it resolves (`withPowerToughness(DynamicAmount, DynamicAmount)`), and folded Nemesis Trap, Dedicated Dollmaker, Kaya, Intangible Slayer, Supplant Form, Saw in Half and Hofri Ghostforge (a linked copy: `CreateTokenLinkedToCardsExiledThisWayEffect(copy)`) onto the verb then the copy. C61 unified three sibling pairs: the heist records onto `HeistTargetLibraryEffect` (one `HeistCardChoice` prompt and completion; `LibrarySearchDestination.HEIST` deleted), the turn-face-down records onto `TurnFaceDownEffect` over a `PermanentSubject` (Ixidron's as-enters turn shares its primitive; a copy keeps applying, CR 708.10, save Vesuvan Shapeshifter's), and Rat King, Verminister and Echoing Return onto `DeclareTargetEffect` + `PutCardsOntoBattlefieldEffect` / `PutCardsIntoHandEffect` over `Subjects.cardsInYourGraveyardSharingNameWith(targetCard(...))`. C62 folded four records that act on a player found through a permanent onto existing verbs over player subjects: the block damage onto `DealDamageEffect.to(controllerOf(triggering()), …)`, the Aura damage onto `to(controllerOf(attached()), …)` / `to(controllerOf(triggering()), …)` (`.byTriggeringPermanent()` for Smoke Blessing), Thieving Amalgam onto `LoseLifeEffect(ownerOf(triggering()))` + `GainLifeEffect`, and the target/that-player/owner losses onto `ControllerLosesGameEffect` (`targetPlayer()`, `triggeringPlayer()`, `ownerOf(triggering())`). C93 gave `QueueReflexiveAbilityEffect` `actedBy(effect, PermanentSubject)` (the permanent an earlier step named is the reflexive ability's source, CR 608.2h) and `aboutPlayer(effect, PlayerSubject)` (the player an earlier step named is its triggering player, which its target filter reads), and folded Strax, Sontaran Nurse (`ChoosePlayerAtRandomEffect` + `aboutPlayer(..., playersThisWay(CHOOSE))`) from here and Thorin, Mountain-king (the attach verb + `HappenedThisWay(ATTACH)` + `actedBy(..., target(0))`) from the parameter section. C97 re-triaged every blocked line and folded five records today's parts express: Peer Pressure from here (`PlayerMatches(you(), PlayerControlsMostCreaturesPredicate.strictly(creature of the chosen type))` around `GainControlOfTargetEffect` over the set), Hold for Ransom from Costs (`SacrificeSelfEffect(granter(), controllerOf(granter()))` + `DrawCardEffect(1, controllerOf(granter()))`), and Declaration in Stone (`AmountThisWay(EXILE).matching(nontoken)`), The Day of the Doctor (`AllowPlayCardsFromExileEffect.whileSourceRemains`) and Heirloom Blade (`CardSharesCreatureTypeWithPermanentsPredicate(triggering())`) from the parameter section. C113 folded Celestine Cave Witch onto `CreateTokenAttachedToTargetEffect.attachedToPlayer(token, defendingPlayer())` (the token step's player host; the deferred attach step takes a player host too), Oko, Lorwyn Liege onto `GrantAllCreatureTypesToOwnCreaturesEffect(target()).permanently()` (a duration on the type grant, CR 611.2a; the sibling line goes with it), Callidus Assassin and Argivian Welcome onto `DestroyTargetPermanentEffect` (`SequenceEffect.upToOneTarget` for the copied trigger; the trigger target decline now reads `hasOptionalTarget()`), and Heart of Bogardan onto `SequenceEffect.simultaneous(toTargetPlayerOrPlaneswalker(x), toCreaturesOfTargetedPlayer(x))` (its unpaid trigger is a reflexive ability with a target now; the cumulative-upkeep snapshot fixes any damage amount). C114 folded Giant Inheritance's up-to-one Role (not listed here) onto `SequenceEffect.upToOneTarget(new CreateTokenAttachedToTargetEffect(...))`, Krenko's Buzzcrusher onto the new `ChoosePermanentsEffect.upToOneForEach` + `DestroyTargetPermanentEffect(thisWay(CHOOSE))` + `EachPlayerSearchesLibraryEffect.maySearch(playersThisWay(DESTROY), …).oneSearchForEach()`, Turnabout onto a six-option `ChooseOneAtResolutionEffect` of `TapPermanentsEffect` / `UntapPermanentsEffect` over `controlledBy(targetPlayerDeclaredElsewhere(), type)` (a choice whose options declare no target no longer keeps a spell with only illegal targets resolving, CR 608.2b), and Oona onto `ChooseColorAtResolutionEffect` + `ExileTopCardOfOwnLibraryEffect.of(targetPlayer(), X)` + the token `.withAmount(AmountThisWay.exiledCards(CardHasChosenSpellColorPredicate))`. C115 gave `CastCardsWithoutPayingManaCostEffect` per-spell limits judged by the face or half cast (`ofSpellsMatching(filter)`, `eachWithManaValueAtMost(amount)`, CR 709.3a, 716.3a; a limit below zero offers nothing) and `ConjureDestination.intoExileFaceDown()`, and folded Epic Experiment (`ExileTopCardOfOwnLibraryEffect.of(you(), X)` + the cast-now step + `PutExiledCardsIntoOwnersGraveyardEffect(cardsThisWay(EXILE))`), Rashmi and Ragavan (exile + Treasure + `AllowPlayCardsFromExileEffect.thisTurn(...).mayOnlyCast()` + `upTo(1, ...).eachWithManaValueAtMost(artifacts - 1)`) and Darigaaz, Shivan Champion (`atRandomFrom(13 printings, intoExileFaceDown()).withAbilities(the exile upkeep ability)` + `PutCounterOnExiledCardsEffect(cardsThisWay(CONJURE), EGG, 3)`).

##### A player recipient or host for a verb that takes permanents (1)

C32 folded the controller preventions onto `PreventDamageToRecipientsEffect.toYou()`, Lymph Sliver's absorb onto its
`to(...).preventing(1)`, the controller protection choices onto `GrantProtectionChoiceUntilEndOfTurnEffect`'s `players`
recipient and the transformed returns onto `ReturnSourceTransformedFromGraveyardAttachedToTargetEffect` (player or permanent host).

- `PreventAllDamageToAttachedCreatureEffect`: Caduceus grants the equipped creature the quoted ability, so a later ability removal on the creature ends it; `PreventDamageToRecipientsEffect` is read only as its holder's own static ability, not as one granted to the recipient through `GrantEffectEffect`. Re-checked in entry 16 C113: unchanged (a static with no shared static that expresses it).

##### Sibling records on two paths: unify the path, riders or payload first (5)

- `ReturnDyingCreatureToBattlefieldEffect`: the same card by two paths: attach and steal tracking here, exile origin and a control effect there: one path first. Re-checked in entry 16 C113: unchanged.
- `MustBlockTargetCreatureEffect`: two positional targets (blocker and blocked); MustBlockSourceEffect is also its floating payload: merge in step 10. Re-checked in entry 16 C113: unchanged (no verb floats a payload on one target that names another target).
- `ChooseOpponentOnEnterEffect`: four entry paths read it (auto-choice of a sole opponent, the chooser it records, the put-onto-battlefield support, cleanup hand size); ChoosePlayerOnEnterEffect is read by one. Re-checked in entry 16 C113: unchanged (an as-enters record no shared replacement expresses).
- `LookAtTopCardsHandBottomExileEffect`: as LookAtTopCardsHandTopBottomEffect: the prompt fold needs client work (game.component's handBottomExile flow). Re-checked in entry 16 C113: unchanged (new client prompt work).
- `GoadCreaturesUntilNextTurnEffect`: a floating rule over a predicate evaluated continuously, also requirement-only (Kardur); not the locked goad designation of the target head: step 10. Re-checked in entry 16 C113: unchanged.

##### Engine-built records and floating payloads (they go with their maker) (5)

- `CreaturesMustAttackTargetPlayerUntilNextTurnEffect`: no card: the floating requirement payload two handlers make and AttackLegalityService reads. Re-checked in entry 16 C113: unchanged.
- `EachPlayerTakesDamageUnlessPaysEffect`: left with Stench of Evil's record, its only builder. Re-checked in entry 16 C113: unchanged.
- `OpponentMayReturnExiledCardOrDrawEffect`: Distant Memories' payload; waits with DistantMemoriesEffect for an any-opponent-in-turn may (that line moved to required-by-multiplayer.md 13 in entry 16 C99, which folds both). Re-checked in entry 16 C113: unchanged.
- `PlayerCantCastSpellsAndAttackWithCreaturesEffect`: the floated payload of TargetOpponentChoosesPlayerForRestrictionEffect (Choose Your Champion), read by CastingPermissionService and AttackLegalityService; it goes with that record. Re-checked in entry 16 C113: unchanged.
- `ReboundCastFromExileEffect`: built at runtime by its handler's reboundAbility, called by StackResolutionService. Re-checked in entry 16 C113: unchanged.

##### Last-known information of a departed object, or a card as a source (3)

- `DestroyTargetNonblackCreatureAndGainControlOfAttachedEquipmentEffect`: 'all Equipment that was attached to it' after the destroy (Murderous Spoils): attachmentsOf reads live hosts only and the departure records only attachment counts, not which Equipment was attached; gaining control first would change who controls the Equipment's dies triggers. Re-checked in entry 16 C113: unchanged (`DepartedAttachments` reaches a dies trigger's entry, not a destroy step's `DepartureResult`).
- `ManaEchoesEffect`: re-checked in entry 16 C113: the count exists now (`AwardManaEffect(COLORLESS, PermanentSubjectCount(controlledBy(you(), creature + PermanentSharesCreatureTypeWithTriggeringPermanentPredicate)))`, which counts the entering creature itself, its ruling), but that predicate reads only the triggering permanent's snapshot, which an enters trigger doesn't record when the creature leaves before it resolves; its last-known card (`StackEntry.triggeringPermanentLastKnownCard`, changed types baked in) isn't in `FilterContext`, so the bounce case (its LKI types, CR 608.2h) would count nothing.
- `ExileTargetCreatureCardFromGraveyardDealPowerDamageToSourceEffect`: the exiled card is the damage source: no damage step whose source is a card (Selfless Exorcist); C69 made a target permanent an earlier step removed a dealer, not a card. Re-checked in entry 16 C113: unchanged.

##### Another target group, a per-object amount, or a target count from the event (2)

- `ExileTargetCreatureCardFromGraveyardPutPowerCountersEffect`: the any-graveyard target path reads every target of the entry: no target-group component for the fused spell (Flesh // Blood). Re-checked in entry 16 C114: the counters' amount exists (`AmountThisWay.exiledPower()`, the card as it was in the graveyard), but the target exile step still can't take the mode's graveyard slot: `ExileCardsEffect`'s any-graveyard scope exiles from every target of the entry (logging a fizzle for each creature target) and `ExileCardsEffect.cards(Subjects.targetCard(...))` declares no target, so a fused mode can't bind it.
- `ExileOpponentsGraveyardsAndCreateArtifactTokenCopyEffect`: Espers to Magicite: re-checked in entry 16 C93: the reflexive ability carries the EXILE step's cards and a triggered ability can target exiled cards, but no card target filter reads the made entry's carried `cardsThisWay(EXILE)` as its target is chosen (`TriggerTargetCollector` judges filters without the entry); that predicate and its collector context are left. Re-checked in entry 16 C115: unchanged (`TriggerTargetCollector` judges an exiled-card target through `TargetValidationContext`, which carries no step results of the made entry).

##### Cast and play permissions, and cast-now options (2)

- `CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect`: Invoke Calamity casts from a hand and a graveyard under one total mana-value cap with an exile-instead replacement; the cast-now queue (ExileFreeCastQueueSupport) casts only from exile, and the hand and graveyard free casts are two other flows …. Its engine-built per-selection router `CastInvokeCalamityChosenSpellEffect` (ledger `unique`, entry 16 C2) goes with it. Re-checked in entry 16 C115: `CastCardsWithoutPayingManaCostEffect` offers graveyard and exile cards one round at a time (a total limit only on one spell) and no hand cards, so the two-spell total cap over hand and graveyard is still missing.
- `RevealCardsChooseOneToCastEffect`: the target chooses which cards are looked at, then a free cast from that hand, which no step does (Extract Brain). Re-checked in entry 16 C115: unchanged.

##### Choices: a quality found as it resolves, a secret or declinable choice (4)

- `GuidedPassageEffect`: ChooseCardEffect.oneOfEach asks category by category, so a land creature taken as the creature can leave the land choice empty, where today's one prompt validates the whole set (GuidedPassageTest's land-creature cases). Re-checked in entry 16 C115: unchanged (`ChooseCardEffect.oneOfEach` still asks one quality at a time).
- `ChooseNameAndNumberRevealLibraryDamageEffect`: no "exactly the chosen number" condition between a count and the entry's number and no reveal of a whole library; two classes with Scrying Glass's reveal (Mindblaze). Re-checked in entry 16 C114: `ChooseNumberAtResolutionEffect` and `CardHasNameChosenThisResolutionPredicate` exist; left: a condition that a count equals the chosen number (`AmountAtLeast` is at-least only) and a whole-library reveal.
- `ErestorOfTheCouncilEffect`: reads the triggering vote (StackEntry.getTriggeringVotingResult, the 'players finish voting' event), not a VOTE step of its own entry. Re-checked in entry 16 C114: unchanged (no player subject for "each opponent who voted for a choice you voted for" over the triggering vote).
- `ChooseCardFromGraveyardAndConjureDuplicateIntoHandEffect`: Nashi, Illusion Gadgeteer: the conjure step exists now (`ConjureCardsEffect.duplicateOf(cardsThisWay(CHOOSE), intoHand())`, as Holographic Double, C22); left: the choice is secret ('secretly choose'), where ChooseCardEffect names a graveyard card in the log, and a nonland duplicate perpetually gains flash. Re-checked in entry 16 C115: unchanged; the conjure log names a duplicate of a graveyard card, so the secret choice needs both steps to hide it.

##### Loops, repeats and simultaneous steps (3)

Entry 16 C59 gave `RepeatEffect` a `Loop`: `addingUp(times, kind, effect)` (the repetitions' steps of that kind add up to one, `StackEntry.beginAddingUp`), `forEachTarget(effect)` ("for each of them": one repetition per target in turn order, each bound as `target()`) and `youMayRepeat(effect, prompt, offeredWhile)` (asked after each repetition). Valgavoth's Onslaught and Kindle the Carnage folded onto it, and The Grand Evolution composes (Mill, `ChooseCardEffect.upTo(cardsThisWay(MILL, creature), 2)`, `PutCardsOntoBattlefieldEffect(CHOOSE)`). Entry 16 C60 split the reveal record behind Erratic Explosion, Calibrated Blast and Kaboom! onto `RevealCardsFromTopUntilEffect(nonland)`, the damage over `AmountThisWay.revealedManaValue()` (Calibrated Blast's as a `HappenedThisWay.toACard(REVEAL, nonland)` reflexive ability) and `PutCardsIntoLibraryEffect.onBottom` / `onBottomInRandomOrder(revealedThisWay())`, Kaboom!'s three in `RepeatEffect.forEachTarget(SequenceEffect.of(...))`. Entry 16 C86 made the steps of one simultaneous event (`SequenceEffect.simultaneous`, `Card.addSimultaneousEffects`) one rules-event batch as well as one damage event (`EffectResolutionService.SimultaneousEventBatch`), and folded Avatar Destiny (`MillEffect(EventValue)`, `ChooseCardEffect.upTo(cardsThisWay(MILL, creature), 1)`, then `SequenceEffect.simultaneous(PutCardsIntoHandEffect(sourceCard()), PutCardsOntoBattlefieldEffect(CHOOSE))`: Ark of Hunger triggers once). Entry 16 C87 let a permanent-leave batch join an open simultaneous event's batch (`RulesEventLog.beginJoinableBatch`, `GameData.beginSimultaneousEventBatch`) with its CR 603.10a snapshots held until that batch is matched (`GameData.holdLeaveSnapshots`), and folded Sphere of Annihilation (`SequenceEffect.simultaneous(ExileCardsEffect.cards(cardsInGraveyards(...)), ExileTargetPermanentEffect.all(source or creature/planeswalker with mana value at most the void counters))`: Ketramose triggers once).

- `HuntedByTheFamilyEffect`: Hunted by The Family: `RepeatEffect.forEachTarget` binds each creature as `target()` (C59), but a villainous choice faced by a named player (`villainousChoiceFacedBy` → `facedBy`) rebinds the entry's target to the facing player, which eight cards read as `targetPlayerDeclaredElsewhere()`, so the options' "that creature" can't read `target()`; missing: a facing-player subject (or a `facedBy` that keeps the target) with those cards moved onto it. Re-checked in entry 16 C114: unchanged (`TargetPlayerChoosesOneEffect.facedBy` still rebinds the target).
- `PackHuntEffect`: Master of the Wild Hunt: 'tap all untapped Wolves you control; each Wolf tapped this way deals damage equal to its power to target creature; that creature deals its power divided as its controller chooses among them': the `TAP` step exists now; left: the divided return damage is a division prompt no damage step takes (PackHuntDamageAssignment); its Javadoc still says the damage back is divided evenly. Re-checked in entry 16 C115: unchanged.
- `ReturnTargetCreaturesUnlessControllersDrawEffect`: C49's `ChoosePermanentsEffect.eachChoosesWhichToPayFor` (each chooses, then each pays once after the last answer) takes only a mana or life ransom (`PaidFor`), not `SourceControllerDrawsCost`; left: objects are targets, one draw per payer who chose it, all draws before the returns (its ruling; SourceControllerDrawsCost paid together draws once, Development's), and whether an opponent may choose 'you draw' when the caster can't draw isn't settled …. Re-checked in entry 16 C115: unchanged.

##### Perpetual and conjure verbs (4)

Entry 16 C58 folded Melt Through, Boareskyr Tollkeeper and Seething Skitter-Priest onto `PerpetuallyGrantAbilitiesEffect` (a static ability over `cardsOf(targetDeclaredElsewhere())` or `cardsThisWay(CHOOSE)`, the dies trigger over `cardsOf(creaturesYouControl())` and `cardsInYourHand(creature)`); the entry path reads a perpetually granted `EntersTappedEffect` as it reads a printed one, and `GameData.perpetualEnterTappedCardIds` is gone (Divine Purge grants the static ability).

- `GrantOffspringToWhiteCreatureCardInHandEffect`: Cottontail Caretaker: offspring is a `KickerEffect` plus a kicked enters trigger that the cast path (about 37 `KickerEffect` readers) reads off the card; a perpetual offspring grant over `cardsThisWay(CHOOSE)` needs the cast path, in every zone, to read a perpetually granted additional cost (today the choice replaces the hand card with a runtime copy). Re-checked in entry 16 C115: unchanged.
- `ConjureDuplicateOfTargetExiledCardIntoHandEffect`: left. Each face folds onto ConjureCardsEffect.duplicateOf(targetCardExiledWithSource(filter), intoHand()) + the perpetual steps over cardsThisWay(CONJURE), but not at a clean point: (1) the specialize trigger is one made ability whose steps would each need …. Re-checked in entry 16 C115: unchanged.
- `ConjureDuplicateOfSourceCardIntoHandEffect`: `ConjureCardsEffect.duplicateOf(sourceCard(), intoHand())` exists now (a CardSubject duplicate, C21); left: Enduring Friendship conjures it without the keyword its own trigger perpetually removes (removedKeywords), and Solitary Study's Room conjures the catalog printing as a fallback. Re-checked in entry 16 C115: Enduring Friendship's own trigger never fires (it reads `Keyword.DOUBLE`; the card's double team is `DOUBLE_TEAM`, whose trigger `CombatAttackService` builds with `ConjureCardToHandEffect.withoutKeyword`), so only Solitary Study uses it; left: its duplicate is made from the catalog printing (a class instance), where `ConjureCardsEffect.duplicateOf(source())` duplicates the Room permanent's card.
- `EachPlayerDiscardsHandThenConjuresFromAdjacentPlayerLibraryEffect`: not a step-model block (the conjure never reads the discard): DiscardHandEffect(eachPlayer()) is fine, but no ConjureCardsEffect form conjures duplicates of N random cards from the library of the player to each conjurer's right with the perpetual any-mana-type ability; one card (Juggle the Performance) Re-checked in entry 16 C115: unchanged.

##### Copy effects (2)

Entry 16 C56 folded `CopyTriggeringSpellOrAbilityEffect` and `CopyTargetSpellOrAbilityEffect` (Return the Favor) into `CopySpellOrAbilityEffect` over `triggeringSpell()` / `targetSpell()`, whose handler's `copy` copies a stack object of any kind (a spell through `CopyControllerCastSpellEffectHandler`, an ability through `CopyControllerActivatedAbilityEffectHandler.copy`), and moved every copy's decision fields into `CopySupport.createCopyStackEntry`. Left, not blocked: `CopySpellEffect` (its own spell path: token-with-haste, color, legendary and target-controller options) and `CopyTargetActivatedOrTriggeredAbilityEffect` (dynamic copy count, "can't be copied" marker) could become `CopySpellOrAbilityEffect.target(filter)` options over the same `copy`. Entry 16 C57 folded every "becomes a copy" record onto `BecomeCopyOfSubjectEffect` (Cryptoplasm, Protean Thaumaturge, Artisan of Forms and Vesuvan Doppelganger as a `MayEffect` around `of(target()).keepingThisAbility()`; the until-end-of-turn heads with `CopyExceptions`, which gained `keepingColor()` and `notLegendary()`; Deepfathom Echo over `ChoosePermanentsEffect` with no kept choice; Shapeshifter's Marrow over `RevealTopCardOfLibraryEffect` + `cardsThisWay(REVEAL, creature)`).

- `EnchantedCreatureIsCopyOfChosenCreatureEffect`: Metamorphic Alteration's 'enchanted creature is a copy of the chosen creature' is a static ability kept by AuraCopyService while attached, not a resolution. Re-checked in entry 16 C115: unchanged (a static Aura copy, no resolution step).
- `ChooseCreatureOnEnterEffect`: kept with EnchantedCreatureIsCopyOfChosenCreatureEffect (same static Aura path); its choice now drops a creature that can't be chosen (CR 608.2d). Re-checked in entry 16 C115: unchanged.

##### Library, graveyard and exile step options (8)

- `ExileAllButBottomCardsOfEachLibraryFaceDownEffect`: the library exile has no face-down option and evaluates one count for every player, not each library size less six (Doomsday Excruciator).
- `FatesealEffect`: ScryEffect lets the controller arrange only a targeted library (decisionMaker is read for targetPlayer() only, and an untargeted library is arranged by its owner), and its untargeted no-trigger log is clash's.
- `PhyrexianPortalEffect`: RevealTopCardsAndSeparateEffect reveals the cards and keeps at most one pile face down; Phyrexian Portal's opponent only looks, and both piles are face down: an option only it would set.
- `LookAtTopCardsMayRevealMatchingToHandThenMayPutOntoBattlefieldEffect`: Break Out, re-checked in entry 16 C90: a LOOK step (`lookingAt(6, you())`), `ChooseCardEffect.upTo(cardsThisWay(LOOK, creature), 1)`, a may put of a mana value 2 or less choice with haste, `PutCardsIntoHandEffect(cardsThisWay(CHOOSE))` for one still in the library and `PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(LOOK))` fit; left: 'you may reveal a creature card from among them' reveals the chosen card while it is still in the library, and no reveal step names the cards a subject gives outside a hand (`RevealCardsFromHandEffect` shows hand cards only).
- `ExileMatchingCardsFromTargetPlayerHandEffect`: a filter on ExileTargetPlayerHandEffect would be set only by Thought Distortion (guard rail).
- `ExileTargetGraveyardCardsAndSeparateIntoPilesEffect`: no separate-into-piles step over cardsThisWay(EXILE).
- `GraveEndeavorEffect`: left: 'return ... with a number of +1/+1 counters equal to that result' enters with the counters through ReturnCardFromGraveyardEffect's int plusOneCounterCount (carried by its choice prompt); a DynamicAmount count there would be set by it alone.
- `ReturnedPermanentReturnsTargetPermanentCardFromGraveyardEffect`: the made ability's source is now the spell (no source permanent; CR 603.7d), not the returned permanent. Still blocked for fold run 6c's reasons (Torpor Orb judged on the card, the mana-value bound). Jailbreak.

##### A one-card option, predicate, amount, condition or primitive (10)

- `AnimateControlledEnchantmentsEffect`: its 'as long as you control five or more enchantments' threshold would be an option only Starfield of Nyx sets; the reuse path, ConditionalEffect(ControlsPermanentCount(5, enchantment), survivor), needs that condition board-stable (ConditionBoardStability is ….
- `AwardManaOfColorsInGraveyardEffect`: Corrupted Grafstone's colours of graveyard cards would be a ManaSpendRestriction value only it sets, and the survivor's land-replacement amount ignores CR 106.5 (no colour, no mana).
- `AwardManaOfSourceCardColorsEffect`: Wrath of Sod's manabond grant: the survivor's SOURCE_PERMANENT_COLORS (Katilda) has no potential-mana model of the source's current colours (the record's estimate facets and availableManaColors), and its land-replacement amount is 1 for a colourless source ….
- `BoostEquippedCreatureOfEnchantedEquipmentEffect`: Rune of Might, Rune of Speed: the Rune gives the Equipment the static ability (Oracle: it has Equipped creature gets ...), which ability loss removes (EnchantedEquipmentGrantSupport).
- `DiscardUnlessReturnedLandHadNonbasicLandTypeEffect`: Wonderscape Sage (re-checked in entry 16 C96): the condition would be `NotCondition(PermanentMatches(paidAsCost(), …))` + `DiscardEffect(1, you())`; left: `paidAsCost()` doesn't name the permanent a return-to-hand cost returned (its last-known card with its land types is kept only on the source snapshot's chosenCard, `withReturnedCardTracked`) and no predicate means 'has a nonbasic land type'; one card.
- `DoubleCombatDamageToCreaturesThisTurnEffect`: left: 'if a creature would deal combat damage to a creature' is every controller's creatures as sources and creature recipients only, a source set and a scope no source doubler has (each set by Blind Fury alone).
- `DoubleDamageFromTargetPermanentThisTurnEffect`: left: Overblaze's doubling is a resolved spell's effect on the permanent, not an ability it gains (a layer-6 grant of DoubleDamageFromCreaturesEffect(source()) would end under Humility).
- `MultiplyCombatDamageFromTargetCreatureToOpponentsUntilNextTurnEffect`: left: 'one of your opponents' is the opponents of the ability's controller (the float's controller), not the creature's controller's; DoubleDamageFromCreaturesEffect would need a multiplier and a caster's-opponents recipient scope, each set by it alone.
- `ProtectionFromNonSubtypeCreaturesEffect`: the survivor judges battlefield permanents only, while 'protection from non-Spirit creatures' (Harbinger of Spring, Spare from Evil) also covers creature spells and cards on the stack (the record's card path, changeling read).
- `RedirectChosenColorSpellDamageToControllerEffect`: Harsh Judgment: re-checked in entry 16 C77: `SourceKeyedRedirectShield.spellFilter` now keys a shield by a spell quality (Aegis of Honor: `RedirectNextDamageFromChosenSourceToSelfEffect.nextSpell`), and `CardAllOfPredicate(instantOrSorcery(), CardHasSourceChosenColorPredicate)` would name its spells, but that shield is a floating one-shot or this-turn effect; Harsh Judgment's redirection is a static ability of the permanent (as long as it's on the battlefield, losing it with its abilities), which `applicableSourceKeyedRedirects` doesn't read; one card.

---

## 17. Waiting on the owner (effect cleanup)

**Status:** open · **Found:** 2026-11-26, closing the effect cleanup (step 11)

The effect cleanup's plan and queues were deleted when it closed (2026-11-26). Their last versions:
`git show 3b0d60d42d4:effect-cleanup-refactor.md` (plan, Standing knowledge, the owner's decisions, step 10's Findings) and
`git show 3b0d60d42d4:effect-cleanup-queues.md` (fold queue, defect queue). What the cleanup built for card and engine authors is in
`agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict and
`python3 -I scripts/effect-inventory.py` the inventory.

50 items: every open question of the owner's and every orchestrator decision logged for the owner to review (the date is
the run's). An answer that changes play becomes a new entry here (template at the bottom); one that confirms a decision just removes
its line.

The full text of each item is in the cleanup plan's last version, `git show 3b0d60d42d4:effect-cleanup-refactor.md`: the open
questions under "The owner's open questions", the decisions under "The owner's decisions" (grep the run name), the T1 question in
"Step 10, run T1"; the defect lines in `git show 3b0d60d42d4:effect-cleanup-queues.md`.

#### Open questions

- 2026-11-25, face-down board views (`missing-features-to-do.md` entry 81): a player can't tell their own face-down permanents apart on the board or in id-only prompts; needs a per-viewer permanent view and client work.
- 2026-11-25, "if you do" after a replaced draw (defect run D14, line 17): a draw replaced by drawing more (Alhammarret's Archive) records no cards, so `HappenedThisWay.drew()` and `AmountThisWay(DRAW)` read nothing; `EachOpponentDrawsCardEffect` waited for it (folded onto `DrawCardEffect` in entry 16 S6). Answered by rulings in DR-1 (2026-11-27): The Royal Scions ("If replacement effects cause you to draw five or more cards ... still triggers") and Ancient Excavation ("The number of cards that you actually drew") count a replacement's draws, so the DRAW step and `CardsDrawnThisResolution` now record them; Pact Weapon's ruling keeps "that card" for a draw no replacement changed. Nothing left to decide unless the owner disagrees.
- 2026-11-27, TK-1 (entry 18, lines S16 and L5): Asinine Antics and Twisted Sewer-Witch create one Role "attached to" each creature; when a replacement creates fewer Roles than creatures (the caster's Halving Season), which creatures get them? The engine spreads the Roles over the creatures in battlefield order (`AttachCreatedTokensToHostsEffectHandler`: Role i goes to creature i × creatures / Roles); neither CR 616.1 nor the Asinine Antics rulings say whether the creating player chooses.
- 2026-11-27, DR-1 (entry 18, line E6): "draw N cards, then discard one of them" (Casting of Bones, Krovikan Sorcerer, Soldevi Sage: `DiscardEffect`'s `onlyCardsDrawnThisResolution`) and `MayCastAnySpellFromHandWithoutPayingManaCostEffect.drawnCardsOnly` now offer every card the instruction drew, a replacement's draws included (a doubled draw used to offer none). That follows the count rulings (The Royal Scions, Ancient Excavation) and CR 614.6; only the singular "that card" readers (Pact Weapon, Jace, Mirror Mage) leave a replaced draw out (Pact Weapon's ruling). Is "them" right that way?
- 2026-11-27, PL-1 (entry 18, line S5): Gilded Ambusher "deals damage to them equal to the total mana value of the cards exiled
  this way": each opponent is dealt the total of their own two exiled cards (as now), or every opponent the total of all the cards
  exiled for every opponent? There is no ruling; the two readings differ only with two or more opponents.
- 2026-11-28, MC-2g (N93 in `git show 283841a860d:rules-fixes.md`): a masked creature (Illusionary Mask) that bites or fights
  is turned face up before it deals the damage (its Oracle text: "instead it's turned face up and ... deals damage"), but the
  amount is the power read as the effect began, the face-down 2/2's (a fight reads both powers before either deals damage).
  Should "damage equal to its power" be its face-up power instead? Neither the card's rulings nor CR 614 says whether the
  replacement changes an amount already fixed.
- 2026-11-28, O60 (entry 18): is mana an opponent contributes to a join forces spell or to Mana-Charged Dragon
  ("each player may pay any amount of mana": Minds Aglow, Shared Trauma, Collective Voyage, Alliance of Arms;
  `EachPlayerPaysAnyManaEffectHandler`) a tax for Tax Taker? Its reminder text counts each time "a spell you control or an
  ability of a permanent you control causes an opponent to pay extra mana". Today it isn't: the payment raises no tax-paid
  event. Reflect's payment (Mirrored Lotus) is, as rules-fixes run PY-1 decided.

#### Orchestrator decisions for the owner to review

- 2026-11-25, U3c Q1: the four "counter it" punisher cards (Brain Gorgers, Dash Hopes, Phantasmagorian, Temporal Extortion) use the plain loop, paid as each player chooses and countered after the last answer (CR 603.3).
- 2026-11-25, U3c Q3: Development's draw is the new `SourceControllerDrawsCost`.
- 2026-11-25, U3c Q4: the hard AI subtracts an estimate of a non-mana ransom and never pays life or damage at or above its life total.
- 2026-11-25, U3c Q5: the sacrifice-candidate guards (Sigarda, "can't be sacrificed", The Master's tokens) fixed in U3c, U2's ward included.
- 2026-11-25, U3b Q3: Spelltithe Enforcer asks only the opponent who cast the spell ("that player").
- 2026-11-25, U3b Q1, Q2, Q6, Q7: the per-payer branch and the Lurking Spinecrawler, Read the Runes and The Dalek Emperor fixes in U3b2; Decoy Gambit in U6; the `XOrY…Cost` fold in U7.
- 2026-11-26, U4 Q1: U4 split into U4a to U4d, the record and its handlers deleted at the end of U4d.
- 2026-11-26, U4 Q2: mandatory "do X. If you can't, Y" forms are steps plus a conditional, not `UnlessPaysEffect` (CR 118.12).
- 2026-11-26, U4 Q3: "that player" with no "target" (Tomb Blade, Pillar Tombs of Aku) is the event's player, not a declared target (CR 115.1).
- 2026-11-26, U4 Q4: Satya pays the token's mana value read as the delayed ability resolves, last-known once the token left (CR 608.2h), the payer still asked.
- 2026-11-26, U4 Q5: Fraying Line's exile is one event (CR 608.2c, 603.10a).
- 2026-11-26, U4 Q6: the hard AI keeps scoring a source-sacrifice branch as nothing (parity; a defect line asks for the source's value).
- 2026-11-26, U4 Q7: Balduvian Fallen moved in U4d; Flash in U4b, reduced by the full {2}.
- 2026-11-26, U4 Q8: "any player may pay" asks every player even after one paid (Icy Prison, Nakaya Shade, Rhystic Circle, Rhystic Shield; CR 101.4), an upkeep mana payer with no mana source isn't asked.
- 2026-11-26, U7 Q1, Q2: the client is unchanged: free-cast options keep today's order (discard first for Bone Shards, Demand Answers, Minion Missile) and "P pays {m} for C." stays where it is logged.
- 2026-11-26, U7 Q4: the mana alternative of an any-of cast cost is paid with the total cost (CR 601.2f).
- 2026-11-26, U7 Q6: the any-of chooser after targets is a defect line.
- 2026-11-26, U7 Q7: U7 split into U7a, U7b, U7c; the engine's free-cast chooser and the exile and library-top request fields in scope.
- 2026-11-26, Boost Q1: the survivor is `BoostEffect` (handler `BoostEffectHandler`), every call site on factories.
- 2026-11-26, Boost Q2: an explicit `AmountsRead {SOURCE, BOOSTED}` set by the factory.
- 2026-11-26, Boost Q3: a target or set boost refreshes the boosted creature's waiting abilities' snapshots too (CR 608.2h).
- 2026-11-26, Boost Q4: today's log lines kept.
- 2026-11-26, Boost Q5: `CreatureBoostEffect.targetedBoost` by `declaresTarget()`, AI only.
- 2026-11-26, Boost Q6 to Q8: parity, one defect line each.
- 2026-11-26, Boost Q9: split into B1 and B2.
- 2026-11-26, Damage P to R Q1: the player kinds leave `subject` null, so a misuse fails loudly.
- 2026-11-26, Damage P to R Q2: Curse of Thirst is `eachEvaluatedFor(PermanentCount(...), triggeringPlayer())`, pinned first.
- 2026-11-26, Damage P to R Q3: the player handler's prevention checks moved into the pools in defect run D26, failing-first (CR 616.1).
- 2026-11-26, Damage P to R Q4: Typhoon's record absorbed in P.
- 2026-11-26, Damage P to R Q5: the excess redirect waited for R (done in run X).
- 2026-11-26, Damage P to R Q6: Aegis of Honor's redirect before the player pool was a defect line (fixed in D26); the one-damage-event-per-effect rule is cited by no CR number.
- 2026-11-26, rest of step 10 Q1: run S's survivor is `CantAttackOrBlockUnlessEffect` with `attack` / `block` / `attackOrBlock`.
- 2026-11-26, rest of step 10 Q2: run D fixes every player's amount before anyone draws (CR 608.2h).
- 2026-11-26, rest of step 10 Q3: run D's AI own-draw rule (only the controller's draw is its card advantage).
- 2026-11-26, rest of step 10 Q4: R2's "this card" is `sourceObjectCard()` (the owner's "it" decision).
- 2026-11-26, rest of step 10 Q5: run T checked Esix's and Mirrormind Crown's rulings and kept the open case (the T1 question above).
- 2026-11-26, rest of step 10 Q6: `MakeAllCreaturesUnblockableEffect` stays out (CR 611.2c, Venser's ruling); `ExileCardsEffect.eventValueFilter` stays; the survivor's log line wins.
- 2026-11-26, gated runs Q2 (U8): an X chosen while paying is made the entry's X (CR 107.3f).
- 2026-11-26, gated runs Q3 (U8): X = 0 declines, as before (no card observes the CR 118.12 difference).
- 2026-11-26, gated runs Q4 (U8): the strict question rule for "pay X" (asked unless the payer certainly can't pay X = 1); a rare extra prompt.
- 2026-11-26, gated runs Q5 (R2): Bogardan Phoenix's counter is put after it enters (its Oracle), not "enters with".
- 2026-11-26, gated runs Q6: the only player-facing changes beyond the rules are the survivors' log lines and U8's prompt text ("Pay {X}{R}?").

---

## 19. A seeded random source for each game

**Status:** open · **Found:** 2026-11-25, the effect cleanup (entry 17's open question, entry 18 line O21); the owner said yes
2026-11-28

**Problem.** The engine has no game-owned random source. About 170 call sites draw their own randomness:
`Collections.shuffle` with no `Random` argument (about 94: library shuffles in `LibraryShuffleHelper`, "in a random order" puts to
the bottom, seek and conjure handlers), `ThreadLocalRandom.current()` (about 78: coin flips in `CoinFlipService`, dice in
`DiceRollService`, `D20RollService` and `PlanarDieRoller`, random discards, random targets and random graveyard picks in the effect
handlers, `TriggeredAbilityStackService`, `PlayerInteractionSupport`), and private `new Random()` fields in `GameSetupService`,
`MulliganService`, `GameTimeoutService` and the webservice's `DraftService`. The AI's `MCTSEngine` and `Determinizer` already take
a seed, but only for their own simulations.

**Why it matters.** A test can't fix a random pick: a random discard, a coin flip, a die roll, a random target or the order of a
shuffle can only be asserted by its set of possible outcomes, or worked around by giving the effect a single candidate. The
harness's opening hand is random too (7 cards from a shuffled deck), so hand assertions on its cards flake. A game can't be
replayed from its seed to reproduce a reported bug.

**Proposed direction.** One random source per game, held on `GameData` (or a `GameRandom` bean keyed by game) and seeded at game
creation; every site above draws from it (`Collections.shuffle(list, random)`, `random.nextInt(...)`). The seed is logged with the
game so a game can be replayed. `GameTestHarness` gets a way to set the seed, and a way to force the next outcomes (the next coin
flip, die roll or random pick) for tests that need a specific result. Deep copies for the AI keep a copy of the source, so a
simulation doesn't advance the real game's sequence. An architecture test bans `ThreadLocalRandom`, `Math.random`, `new Random()`
and the one-argument `Collections.shuffle` in the engine's main sources outside the game random source.

**Prompt to start it:**

```
Do refactors-to-do.md entry 19: give each game one seeded random source and route every random draw through it. Read AGENTS.md
and agent-docs/ARCHITECTURE.md first (thread safety, GameData deep copies for the AI). Inventory every ThreadLocalRandom,
Math.random, new Random() and one-argument Collections.shuffle in the engine, AI, webservice and card modules' main sources, then
propose where the source lives (GameData or a per-game bean), how it is seeded and logged, how AI deep copies treat it, and the
GameTestHarness API (set the seed; force the next coin flip, die roll or random pick). Show me the design before changing the
call sites. Then move the call sites in batches by service, add an architecture test that bans the old calls, and add tests that
a fixed seed gives the same shuffle and that a forced outcome is used. Run only the touched test classes by FQCN. Don't commit.
```

---

## 38. A resolving permanent spell whose entry pauses skips its after-entry bookkeeping

**Status:** open · **Found:** 2026-11-30, doing entry 36 (devour and the as-enters sacrifices asked before entry)

**Problem.** `StackResolutionService` puts a resolving permanent spell onto the battlefield and then, only if the
permanent is already there (`findPermanentById(...) == null` returns early), does the rest of its entry: the
non-owner control tracking (`keepWithNonOwnerController`), suspend haste, dash's return, escape's exiled-card link,
sneak attack state, warp's exile, beheld returns, the evoke / prowl / madness / spectacle flags, the "enters the
battlefield" log, the carried sacrificed card and gift on its entry triggers. An entry paused by a choice made before
it enters (CR 614.12a: riot, unleash, amplify, as-enters discards, life loss, positioning, and now devour, the
as-enters sacrifices, counter removals and graveyard/exile moves in `PreEntryChoiceSupport`) resumes through
`place` + `handleCreatureEnteredBattlefield` and never runs those steps.

**Why it matters.** A riot or devour creature cast with dash isn't returned at end of turn; an evoked or
escaped one loses its flag; casting an opponent's devour creature doesn't track it as stolen; the resolution logs no
entry.

**Proposed direction.** Move the after-entry steps into one continuation keyed on the spell's `StackEntry` that the
placement runs when the request's `sourceStackEntry` permanent finishes entering (directly or after a pause), so every
resumption gets them once.

**Prompt to start it:**

```
Do refactors-to-do.md entry 38: run a resolving permanent spell's after-entry bookkeeping (StackResolutionService's
steps after putResolvedPermanentOntoBattlefield) also when its entry paused for a pre-entry choice and resumed. Read
AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md and casting-stack.md. Start with
failing card tests: a riot creature cast with dash returns to hand at end step, and a devour creature that devoured
logs its entry. Run only the touched test classes by FQCN. Don't commit.
```

---

## 39. Post-entry as-enters counter choices still put their counters as separate events

**Status:** open · **Found:** 2026-11-30, doing entry 36

**Problem.** Some as-enters choices are still asked after the permanent is on the battlefield and put their counters
there, apart from the placement's one entry event: `ChooseCounterTypeOnEnterEffect` (escape's "with your choice of"
counters; `AsEntersInteractionService` → `applyAsEntersChosenCounterType`, one placement per counter), tribute
(`TributeHandler`), `MayReturnPermanentToHandAndEnterWithCountersEffect` and the subtype-dependent counters of
`BattlefieldPlacementService.applyDeferredEnterWithCounters`.

**Why it matters.** Each is its own counter event, so Hardened Scales adds again and another source's entry counter
(Grumgully, the Generous) is a separate event; the choice is also made after the permanent entered rather than before
(CR 614.12a).

**Proposed direction.** Ask them in `PreEntryChoiceSupport` before the permanent enters, as entry 36 did for devour and
the graveyard exiles (`ChoiceContext.AsEntersCounterTypeChoice.beforeEntry` already instructs the entering permanent),
and instruct the counters with `Permanent.enterWithCounters`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 39: ask the remaining post-entry counter choices (ChooseCounterTypeOnEnterEffect, tribute,
MayReturnPermanentToHandAndEnterWithCountersEffect, subtype-dependent entry counters) before the permanent enters via
PreEntryChoiceSupport and instruct their counters. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
agent-docs/architecture/entry.md. Start with failing Hardened Scales + Grumgully, the Generous card tests for a tribute
creature whose opponent pays tribute. Run only the touched test classes by FQCN. Don't commit.
```

---

## 40. A graveyard return's "put N counters on it" is put as an entry counter

**Status:** open · **Found:** 2026-11-30, doing entry 36 (graveyard return riders instructed before entry)

**Problem.** `ReturnCardFromGraveyardEffect` can't tell "returns with / enters with N counters" (an entry counter,
CR 614.1c, 122.6) from "Return it. Put N counters on it" (a separate event after the return). `GraveyardReturnSupport`
instructs the +1/+1 rider before entry (`instructReturnCounters`) for both, so Miraculous Recovery (VIS 13, "Put a
+1/+1 counter on it"), Defy Death (AVR 16), Fearsome Awakening (FRF 69), Kardur's Vicious Return chapter III
(KHM 217), Okiba Salvage (NEO 118, when its condition already holds) and Call a Surprise Witness (MKM 6, flying
counter) put their counters as part of the entry event. Soul Exchange's +2/+2 counter is already a separate event.

**Why it matters.** Miraculous Recovery returning a non-Human creature under Grumgully, the Generous and Hardened
Scales should give four counters (entry 1 + 1, then put 1 + 1); the engine gives three. Entry triggers also see the
counters too early.

**Proposed direction.** Split the "put" wording out of the record: the "put" cards resolve a `PutCountersEffect` on the
returned permanent as a step after the return (compose with `SequenceEffect`), and only "returns/enters with" riders stay
on `ReturnCardFromGraveyardEffect` and are instructed before entry.

**Prompt to start it:**

```
Do refactors-to-do.md entry 40: make the graveyard returns worded "Return ... Put N counters on it" put their counters
as a separate event after the return instead of instructing them as entry counters. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md. Check each card's Oracle text with the Scryfall
MCP. Start with a failing card test: Miraculous Recovery returning a non-Human creature under Grumgully, the Generous
and Hardened Scales gives four +1/+1 counters. Run only the touched test classes by FQCN. Don't commit.
```

---

## 41. A few cost validators and hints still count permanents that can't be chosen

**Status:** open · **Found:** 2026-11-30, entry 24's caller sweep

**Problem.** Entry 24 made the prompt callers, the activation cost handlers, the resolution cost payments and the shared
candidate helpers drop a permanent that can't be chosen (`GameQueryService.cantBeChosen` / `choosablePermanentIds`) before
they count, auto-pick or prompt. These still count it:
- `AdditionalSpellCostService`: the `BeholdAndExileCost` and `BeholdCost` cases of `satisfiableWithoutManaCost`, both
  `validateBeholdCost` methods, `validateTapAnyNumberOfPermanentsCost`, `validateSingleTapCost`, `validateTeamworkCost`.
- The waterbend "playable" hints: `GameActionAvailabilityService.canPayWaterbendCost`,
  `GameViewProjectionFactory.canPayWaterbendFromExile` (the cast itself now agrees with the cost).
- Convoke, ordinary and madness (`MayCastHandlerService` `madnessConvokeCandidates`): a lone Glimpse opens a
  decline-only prompt instead of the cannot-pay branch.
- `PackHuntEffectHandler` (Master of the Wild Hunt, "divided as its controller chooses among"): the `tappedHunters.size() == 1`
  shortcut counts unfiltered.
- `CreateTokenCopyOfTargetPermanentEffectHandler`, target subject: with no targets and the filtered group down to one, it
  falls back to `targetIds()`, not the group.
- Target choices: valid-target computation (`ValidTargetService`, `TargetLegalityService`, `TriggerTargetCollector`,
  `ExileCastTargetSupport`) doesn't ask `cantBeChosen`; several callers filter the result themselves.

**Why it matters.** Only Glimpse, the Unthinkable (a playtest card, with shroud) has the ability, so targets are moot and
the rest only shows with Glimpse paying one of these costs. The next permanent that can't be chosen would hit them.

**Proposed direction.** Filter at each helper, as entry 24 did for the cost handlers; for targets, one check next to shroud
in the shared target legality.

**Prompt to start it:**

```
Do refactors-to-do.md entry 41: make the remaining cost validators, playable hints, convoke, Pack Hunt, Tariff and the
token-copy target fallback drop permanents that can't be chosen (GameQueryService.cantBeChosen / choosablePermanentIds),
and decide whether target legality should ask it too. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Pin each with a
Glimpse, the Unthinkable (playtest) test in GlimpseTheUnthinkablePlaytestTest. Run only the touched test classes by FQCN.
Don't commit.
```

## 42. Linked abilities gained from another object read the gainer's own choices

**Status:** open · **Found:** 2026-11-30, refactors entry 20 (linked choices keyed by pair and copy scope)

**Problem.** `Permanent.getLinkedChoice` keys a choice by its `LinkedChoice` pair and `Card.copyScopeId`, which separates a
copy's abilities from the object's earlier ones (CR 707.7) but not abilities the object gained from another object. A gained
"the chosen creature" ability reads the gainer's own choice of that pair. Read from the code, not yet pinned by a test:
Scheming Fence that chose Dauntless Bodyguard gains "Sacrifice this: the chosen creature gains indestructible", and
`ActivatedAbilityExecutionService` bakes the Fence's own `CHOSEN_PERMANENT` (the Bodyguard) into it.

**Why it matters.** CR 607.5a: a gained ability whose linked ability wasn't gained with it, or for which no choice was made,
refers to an undefined choice and does nothing. CR 607.5: a pair gained by one effect is linked only to each other (Quicksilver
Elemental gaining Sisters of Stone Death's abilities). The gainers today use the `GainActivatedAbilitiesOf…` and
`GainActivatedAbilitiesOfExiledCardsEffect` (with `.andTriggered`) records (Scheming Fence, Myr Welder, Experiment Kraj, Mairsil, Dark
Impostor, …).

**Proposed direction.** Put the grant into the key: an ability gained from another object reads and records its choices under
the granting effect (its grant source and the object it was copied from) instead of the gainer's printed scope, so a lone
gained reader finds nothing (CR 607.5a) and a pair gained together finds only its own choice (CR 607.5).

**Prompt to start it:**

```
Do refactors-to-do.md entry 42: abilities an object gains from another object must not read the gainer's own linked
choices (CR 607.5, 607.5a). Read AGENTS.md, agent-docs/ARCHITECTURE.md and the "linked choice" rule in
agent-docs/architecture/effect-building-blocks.md first; verify CR numbers with get_rule. Start with a failing test (Scheming
Fence that chose Dauntless Bodyguard sacrifices itself with the gained ability: no creature gains indestructible), then
propose how a gained ability's choices are keyed and show me before changing the gainers. Run only the touched test classes
by FQCN. Don't commit.
```

---

## 43. Some alternative costs are still picked from the request's payment, not named

**Status:** open · **Found:** 2026-11-30, doing entry 37 (a hand cast names which of a card's alternative costs it pays)

**Problem.** A hand cast names one of the costs `GameQueryService.handAlternativeCosts` lists (printed, perpetual, the
prowl, blitz, evoke and freerunning a permanent grants). Every other alternative route is still inferred in
`SpellCastingService.playCardInternalImpl` from what the request carries, what the card has or what can be paid: bestow
(`usingBestowCost`), web-slinging, Dream Halls' shared-color discard, collect evidence, a granted warp, and a
permanent's "rather than pay the mana cost" (an ordinary cast falls back to it when the mana cost can't be paid; a
forced cast reaches it only for a card with no printed alternative cost, `choosingBattlefieldAlternativeCost`). A forced
cast that names nothing also still falls back by affordability (`chooseHandAlternativeCost`), for requests from tests
and the AI.

**Why it matters.** CR 601.2b and 118.9a: the player picks the one alternative cost. A card with a printed alternative
cost whose mana cost can be paid can't be cast through Fist of Suns' or Jodah's cost, and a card with both a listed cost
and one of these routes gets whichever the payload implies.

**Proposed direction.** List these routes in `handAlternativeCosts` too (each with its own id and the payment the client
collects), so the cast pays only the named one; then make the AI name its pick and drop the affordability fallback.

**Prompt to start it:**

```
Do refactors-to-do.md entry 43: add bestow, web-slinging, shared-color discard, collect evidence, granted warp and
battlefield "rather than pay the mana cost" routes to GameQueryService.handAlternativeCosts so a hand cast names them,
and drop the unnamed fallback in SpellCastingService.chooseHandAlternativeCost. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then casting-stack.md. Verify CR 601.2b and 118.9a with get_rule. Start with a failing
card test: a card with a printed alternative cost and an affordable mana cost cast through Fist of Suns'
{W}{U}{B}{R}{G}. Show me how each route's payment appears in AlternativeCostView before changing the client. Run only
the touched test classes by FQCN. Don't commit.
```

---

## 44. Non-mana alternative costs other than exiling from hand skip cost increases

**Status:** open · **Found:** 2026-12-01, fixing a fuzz failure (Pyrokinesis under Defense Grid on an opponent's turn)

**Problem.** `SpellCastingService` charges a spell's cost increases on an alternative cost without a mana part only when
that cost exiles cards from hand (`ExileCardsFromHandCastingCost`) or has no parts at all. Any other non-mana alternative
cost (return a permanent like Daze, Gush; sacrifice, tap, pay life, discard or reveal without exiling) returns early from
`computeAlternateCastingManaPayment` (`!altCast.costs().isEmpty()`), and the validation pass and
`CastingCostService.canPayAlternateHandCast` likewise check the increase only for the exile and empty-cost cases.

**Why it matters.** CR 118.9d and 601.2f: cost increases apply to whatever alternative cost is paid. Daze cast by
returning an Island under Thalia, Guardian of Thraben or on an opponent's turn under Defense Grid should cost {1} or {3}
more; today it costs nothing.

**Proposed direction.** Charge (and check) `getCastCostModifier` from the pool once for every alternative cost without a
`ManaCastingCost`, replacing the exile-only branches, so the validation pass, the payment and the playability query share
one rule.

**Prompt to start it:**

```
Do refactors-to-do.md entry 44: make every alternative cost without a mana part pay the spell's cost increases
(CR 118.9d, 601.2f — verify with get_rule) in SpellCastingService's alternate-cast validation and payment and in
CastingCostService.canPayAlternateHandCast. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then casting-stack.md.
Start with failing card tests: Daze cast by returning an Island on an opponent's turn under Defense Grid needs {3}.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 45. Out-of-battlefield characteristic grants miss text changes, noncreature subtypes and static-time colours

**Status:** open · **Found:** 2026-12-02, refactors entry 16 C3 (characteristic grants' reach past the battlefield)

**Problem.** Entry 16 C3 gave `GrantColor/CardType/Subtype/SupertypeEffect` a `CardSubject cards` scope, read one card at
a time by `GameQueryService.cardHasType`, `cardHasSupertype`, `cardHasSubtype` and `getEffectiveCardColors`. Three gaps
were left as they were:
- A text change on the source (Mind Bend on Celestial Dawn) changes its battlefield half only; the grant to cards
  outside the battlefield still reads the printed colour or type.
- `GameQueryService.getCardSubtypes` doesn't list a granted noncreature subtype (a Desert grant), although
  `cardHasSubtype` sees it.
- While static abilities are being evaluated, a battlefield card's colour falls back to its own colours instead of
  including the global colour grants.

**Why it matters.** Each gives a wrong answer for a card whose characteristics depend on these grants: a Mind Bent
Celestial Dawn still makes cards in hand white instead of the new colour; a subtype list shown or counted from
`getCardSubtypes` misses the Desert; a static that reads a permanent's colour during layer evaluation can miss a grant.

**Proposed direction.** Route the `cards` scope's grant through the source's text-changed values, make `getCardSubtypes`
use the same reader as `cardHasSubtype`, and give the static-time colour read the global grants in timestamp order.

**Prompt to start it:**

```
Do refactors-to-do.md entry 45: close the three gaps entry 16 C3 left in the out-of-battlefield characteristic grants
(text changes on the granting source, getCardSubtypes missing granted noncreature subtypes, static-time colour reads
missing global grants). Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the layer-system topic file. Verify
every CR number with get_rule before citing it. Start with failing card tests (Mind Bend on Celestial Dawn with a card
in hand; a Desert grant listed by getCardSubtypes). Run only the touched test classes by FQCN. Don't commit.
```

---

## 46. Rhystic Cave activated while paying a resolving spell's cost loses or re-asks that payment

**Status:** open · **Found:** 2026-12-04, refactors entry 16 R4 (audit of plain nested `resolveEffects` calls)

**Problem.** `ActivatedAbilityExecutionService` resolves a mana ability with `ChooseColorAtResolutionEffect` (Rhystic
Cave) through a plain `EffectResolutionService.resolveEffects`. Activated while a resolution is parked for a mana
payment (Force Spike's "unless its controller pays {1}", CR 605.3a), the cave's entry stops for its colour choice and
takes the parked Force Spike's place as `pendingEffectResolutionEntry`, so Force Spike stays on the stack. Switching to
`resolveNestedInCurrentResolution` keeps Force Spike parked behind the cave, but shows a second defect: only the cave's
first prompt nests under the payment prompt (`InteractionState.openNestedPromptWindow` is closed by then). Once the colour
is chosen, `InputCompletionService.resumeSuspendedInteraction` puts Force Spike's payment question back before the cave's
"unless any player pays {1}" questions, and that first answer is spent before the cave's mana exists. Force Spike asks again
after the cave finishes.

**Why it matters.** A mana ability resolves at once (CR 605.3b), so all of its own questions come before the player
answers the payment again. Today the payment is lost; with the nested call alone it is asked twice, out of order.

**Proposed direction.** Resolve the cave nested in the parked resolution, and let a nested resolution begun inside a
nested-prompt window keep the window open, or be resumed before the suspended interaction, until it finishes.

**Prompt to start it:**

```
Do refactors-to-do.md entry 46: make Rhystic Cave activated during a mid-resolution mana payment (Force Spike's
"unless pays {1}") finish all of its own prompts before the payment question returns, and keep the paying spell parked.
Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the resolution topic file. Verify every CR number with get_rule
before citing it. Start with a failing RhysticCaveTest case: Force Spike targets Llanowar Elves, player1 taps Rhystic
Cave at the payment prompt, chooses green, both players decline the cave's payment, player1 pays {1}; the stack must
then hold only Llanowar Elves. Run only the touched test classes by FQCN. Don't commit.
```

---

<!--
Template — copy everything between the lines, give it the next number, and append above.

## N. <Short title>

**Status:** open · **Found:** YYYY-MM-DD, <context in which it was spotted>

**Problem.** <What's wrong / duplicated / fragile, with concrete file and method names.>

**Why it matters.** <Bugs it caused or could cause; concrete examples.>

**Proposed direction.** <Target design, kept short.>

**Prompt to start it:**

```
<A self-contained prompt that can be pasted to kick off the refactor.>
```
-->
