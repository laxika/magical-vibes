# Entry 16 re-triage R1: per-card compositions

The detail behind `refactors-to-do.md` entry 16's "Fold-ready after the step-model re-triage (R1, 2026-11-29)" section and
the ledger rows with step `entry 16 R1` in `scripts/effect-audit-ledger.csv`: for each of the 102 re-triaged records, its
cards, their Oracle text, the composition per card, the gaps, and how the composition differs from today's handler.
Line numbers are as of 2026-11-29 (`286bf2acb31`) and drift; check the code before relying on one.
Delete a batch's section once its family is folded, and this file with the last one.

## Entry 16 re-triage, batch A (discard fusions; F3 folded the rest, the blocked ones remain)

CR checked with `get_rule`: 118.12 (a "[do X]. If you do" or "you may [do X]. If you do" action is a cost paid on resolution, mandatory or not), 118.12a ("unless" = "may [other]. If they don't"), 118.3 (a cost can't be paid in part), 101.4, 603.12, 608.2h.

### DiscardRandomCardThenMassDamageEffect — blocked-other
Kindle the Carnage DIS 66. Per the ruling, you decide whether to repeat after each iteration. One iteration composes: `DiscardEffect(1, you(), true)` + `ConditionalEffect(HappenedThisWay(DISCARD), DealDamageEffect.toEachCreature(new LastDiscardedCardManaValue()))`. What's missing is a "you may repeat this process any number of times" step that re-asks after each iteration and stops on an empty hand. `RepeatEffect` only takes a fixed count, and the handler today re-inserts a `MayEffect` of itself. Trade Secrets (`TradeSecretsRepeatEffect`) has the same repeat-on-choice shape.

### DiscardUnlessReturnedLandHadNonbasicLandTypeEffect — blocked-other
Wonderscape Sage M3C 49: "Draw a card. Then discard a card unless that land had a nonbasic land type." The rulings say to use the land's last-known subtypes. This "unless" is a condition, not a payment. The discard is plain `DiscardEffect(1, you())`. What's missing is a Condition over the cost-returned permanent's last-known card (`sourcePermanentSnapshot.getChosenCard()`, set by `ReturnMultiplePermanentsToHandCost(…, true)`) together with a "has a nonbasic land type" predicate. Only this one card needs it.

## Entry 16 re-triage, batch B (discard fusions; F3 folded the rest, the blocked ones remain)

The old verdict (2026-11-19, step 4e) said "a discard prompt plus another instruction". Since cleanup step 7, a discard
is a valid earlier step:

- `DiscardEffectHandler` opens DISCARD with `recordStep(DISCARD, NONE)` unless `eachPlayerRummage.active`.
- `GameData.discarded` then adds each card through `addToDiscardStep` (GameData.java l.6977-6983), also from prompt answers.
- A discard by several players reruns itself before anything moves (deferred discards, CR 101.4). A single player's
  discard prompt adds to the step as it is answered.
- `DiscardCardsEffect` records DISCARD and never prompts.
- `ChooseCardEffect` records CHOOSE at the end of its own reruns, and reads the previous CHOOSE until then.

So the stated cause is gone for all 23. Each verdict below rests on the specific parts each card needs.

### EachPlayerDiscardsAnyNumberThenDrawsThatManyEffect → blocked-player-loop
**Users:** Flux (POR 55, WTH 39).

**Oracle:** "Each player discards any number of cards, then draws that many cards. Draw a card."

**Rulings:** each player chooses how many cards to discard, and 0 is allowed.

**What's missing:** a step where every player, in APNAP order, picks any number of their own hand cards, and then
all of them are discarded at once (CR 101.4).
- `DiscardAnyNumberEffect` is controller-only and has no `PlayerSubject`.
- `ChooseCardEffect` has one chooser, and `fromEachOwner` is still that one player choosing.
- Two chained `ChooseCardEffect`s would overwrite CHOOSE.
- The draw is `DrawCardEffect.eachEvaluatedFor(AmountThisWay.discardedByYou(), eachPlayer())` (the per-player DISCARD count, built by fold run F2).

**Today:** the handler is right (everyone chooses, discards together, then draws their own count).

### EachPlayerDiscardsHandThenConjuresFromAdjacentPlayerLibraryEffect → blocked-other
**Users:** Juggle the Performance (YMKM 25).

**Oracle:** "Each player discards their hand, then conjures a duplicate of each of seven random cards from the library
of the player to their right into their hand. The duplicates perpetually gain 'Mana of any type can be spent to cast
this spell.'"

**Why it isn't a step-model block:** the conjure never reads the discard, so `DiscardHandEffect(eachPlayer())` works as
the first step.

**What's missing:** a `ConjureCardsEffect` form with three parts:
- duplicates of N random cards from a per-conjurer adjacent player's library (`PlayerDirection`);
- `conjuredBy(eachPlayer())`;
- the perpetual any-mana-type grant (today `perpetualAnyColorManaForCastCardIds`).

Only this card would use that subject. If it isn't worth building, re-file the class as `unique`.

## Entry 16 re-triage, batch D (mill fusions + two discard-hand; F4 folded the mill fusions, the blocked ones remain)

Common finding: `MillEffectHandler` never prompts and records `MILL` with the milled cards and owners at the end of
`resolve` (`MillEffectHandler.java:91`, `recordStep(StepKind.MILL, StepOutcome.ofObjects(...))`), the cards found in
the public zone they went to (graveyard, or exile under Leyline/Rest in Peace; CR 701.17c "an effect that refers to a
milled card can find that card in the zone it moved to ... public zone"). So mill is a valid earlier step, and the
old `blocked-step-model` reason does not apply to any of these. Several fused handlers are themselves the
mid-step pausers (Frogantua, Eivor, Grand Evolution: `rerunCurrentEffectAfterInteraction` after milling), and
composing removes that. Readers already in use on cards: `cardsThisWay(MILL, filter)` (Wastful Harvest, Town Greeter, Your Mistake Is My Triumph),
`HappenedThisWay.toACard(MILL, f)` (Sparring Dummy, Shadow Kin), `HappenedThisWay.atLeast(MILL, n)` + `QueueReflexiveAbilityEffect`
(Yathan Roadwatcher, The Last Ronin), `AmountThisWay.milledManaValue()`.

### Gaps (engine changes a fold run needs)

- **G4. Target-only player declaration** (Oath of Scholars): no record declares a player target without acting on it.
- **G5. Simultaneous zone-change sequence** (Avatar Destiny): `SequenceEffect.simultaneous` batches only damage; a hand
  return and a battlefield return from a graveyard can't be one graveyard-leave event.

### ActivePlayerDiscardsHandThenDrawsEffect: blocked-other

- Users: Oath of Scholars (EXO 42).
- Oracle: "At the beginning of each player's upkeep, that player chooses target player who has more cards in hand than
  they do and is their opponent. The first player may discard their hand and draw three cards."
- Not a step-model problem: the draw is a fixed 3 and reads no step. The composition would be
  `new MayEffect(SequenceEffect.of(new DiscardHandEffect(Subjects.activePlayer()), new DrawCardEffect(3, Subjects.activePlayer())), "...", null, MayChoicePlayer.ACTIVE_PLAYER)`,
  but then nothing declares the player target. The record's `targetSpec` exists only for that (its Javadoc says so),
  and the rulings make the target matter: "the ability doesn't resolve if it's no longer true at that time" (CR 608.2b).
- Missing: G4 (a no-op target-declaring step or a TargetSpec on the trigger). The sibling Oaths (Ghouls, Druids)
  carry bespoke ActivePlayer records for the same reason.
- Difference once composed: `DiscardHandEffect` runs the "can't be caused to discard" check (Tamiyo) and the
  discard-to-battlefield replacements; the fused handler skips both. Oracle favours the composition.

### MillControllerAndPutMilledCreaturesOntoBattlefieldEffect: blocked-other (G5)

- Users: The Grand Evolution (MOM 213 back face), Avatar Destiny (TLA 165).
- Grand Evolution I: "Mill ten cards. Put up to two creature cards from among the milled cards onto the battlefield." This
  composes now: `SequenceEffect.of(new MillEffect(10, you()), ChooseCardEffect.upTo(cardsThisWay(MILL, creature), 2, ...), new PutCardsOntoBattlefieldEffect(cardsThisWay(CHOOSE)).underControlOf(you()))`.
- Avatar Destiny: "When enchanted creature dies, mill cards equal to its power. Return this card to its owner's hand and up
  to one creature card milled this way to the battlefield under your control." This would be
  `MillEffect(EventValue)`, then `ChooseCardEffect.upTo(...,1)`, then `PutCardsIntoHandEffect(sourceCard())` and
  `PutCardsOntoBattlefieldEffect(CHOOSE)`. Today the two returns are one graveyard-leave batch
  (`beginGraveyardLeaveBatch`, handler l.89), so Ark of Hunger ("one or more cards leave", ruling: "trigger only once")
  sees one event. Two steps would make two. Blocked until G5 exists, or split the class: Grand Evolution folds now and
  the fused record stays only for Avatar Destiny.

## Entry 16 re-triage, batch E (mill, counter, put-into-library, surveil, tap; F4 folded the mill fusions)

These are the pieces checked in code. `MillEffectHandler` never prompts and records MILL (graveyard plus replacement-exile cards, `MillEffectHandler.java:91`). `PutCountersEffect` records PUT_COUNTERS. `RemoveCountersEffect` records REMOVE_COUNTERS; with ANY it records NONE first, then a mode choice, then the kind-specific removal records. `TapPermanentsEffect` records TAP, opening with NONE, and doesn't count a permanent that was already tapped. `ChoosePermanentsEffect` and `ChooseCardEffect` record CHOOSE. The stated causes ("has no StepKind", "not an earlier step") are gone for all 19 classes. The 3 still blocked are each missing a condition or a delayed-trigger shape.

---

### MillTwoThenSacrificeSelfIfMilledCardsShareAllTypesEffect — blocked-other
- Users: Demonic Covenant (DSC 19).
- Oracle: "At the beginning of your end step, create a 5/5 black Demon creature token with flying, then mill two cards. If two cards that share all their card types were milled this way, sacrifice this enchantment."
- Would be:
  ```java
  SequenceEffect.of(demonToken, new MillEffect(2, Subjects.you()),
          new ConditionalEffect(<missing>, new SacrificeSelfEffect()))
  ```
- Missing: a `Condition` over the MILL step's cards saying "two recorded cards have exactly the same set of card types". The ruling: exact same combination; supertypes and subtypes don't count. `HappenedThisWay` can't compare pairs. The mill half is a valid step. The condition would be for one card only, so this is borderline `unique`.

### PutCounterAndWatchTargetCreatureDeathEffect — blocked-other
- Users: Xira, the Golden Sting (DMC 48).
- Oracle: "Whenever Xira attacks, put an egg counter on another target creature without an egg counter on it. When that creature dies, if it has an egg counter on it, draw a card and create a 1/1 black Insect creature token with flying."
- Would be: `PutCountersEffect` on the target (EGG, 1), plus a delayed ability about the target: when it dies, if it had an egg counter (by last-known information), draw and make an Insect.
- Missing: a delayed "when that creature dies" about a target with no "this turn" limit. `ResolveEffectOnTargetDeathThisTurnEffect` (which has an `ifCondition` intervening-if) is this-turn only. `RegisterDelayedEventTriggerEffect` has no dies event (only SOURCE_LEAVES*, PERMANENT_LEAVES, …). Either addition, an untimed form or a `PERMANENT_DIES` event, would unblock it.
- Diff: the fused handler registers the trigger only if the counter was placed. By the Oracle text the delayed trigger is always created, and the intervening-if decides.

### PutCounterOnSelfThenCastTargetInstantOrSorceryFromGraveyardEffect — fold-ready
- Users: Wishing Well (BLB 81).
- Oracle: "{T}: Put a coin counter on this artifact. When you do, you may cast target instant or sorcery card with mana value equal to the number of coin counters on this artifact from your graveyard without paying its mana cost. If that spell would be put into your graveyard, exile it instead. Activate only as a sorcery."
- Composition:
  ```java
  List.of(PutCountersEffect.onSelf(CounterType.COIN),
          new ConditionalEffect(new HappenedThisWay(StepKind.PUT_COUNTERS), new QueueReflexiveAbilityEffect(
                  new CastTargetInstantOrSorceryFromGraveyardEffect(GraveyardSearchScope.CONTROLLERS_GRAVEYARD, true, true,
                          new CardManaValueEqualsSourceCountersPredicate(CounterType.COIN)))))
  ```
  This is the Dimension X Pizzasaur shape. The reflexive ability chooses its graveyard target as it goes on the stack (CR 603.12). `PutCountersEffect` refreshes the source snapshot, which the reflexive record copies.

### PutCounterOnSelfThenDrawAndLoseLifePerCounterEffect — fold-ready
- Users: Savanti Romero, Time's Exile (TMT 72).
- Oracle: "At the beginning of combat on your turn, put a +1/+1 counter on Savanti Romero. Then you draw X cards and lose X life, where X is the number of counters on Savanti Romero."
- Composition:
  ```java
  SequenceEffect.of(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
          new DrawCardEffect(new TotalCountersOnSource()),
          new LoseLifeEffect(new TotalCountersOnSource(), Subjects.you()))
  ```
  The draw and life-loss handlers both fall back to the source snapshot, as the fused handler does.
- Note: `NoteAmountEffect` + `noted()` would fix X exactly once, but `NoteAmountEffectHandler` has no snapshot fallback: its source is null once the source has left, so it reads 0. That is a small gap only if a run prefers Note.

### PutCounterOnSelfThenDrawPerCounterEffect — fold-ready
- Users: Mind Unbound (M12 68).
- Oracle: "At the beginning of your upkeep, put a lore counter on this enchantment, then draw a card for each lore counter on this enchantment."
- Composition:
  ```java
  SequenceEffect.of(PutCountersEffect.onSelf(CounterType.LORE), new DrawCardEffect(new CountersOnSource(CounterType.LORE)))
  ```
- The record's Javadoc reason ("separate effects would become separate stack entries") is stale.

### PutCounterOnTargetCreatureAndCreateTokenIfSharesManaColorEffect — blocked-other
- Users: C.A.M.P. (PIP 129).
- Oracle: "Whenever fortified land is tapped for mana, put a +1/+1 counter on target creature you control. If that creature shares a color with the mana that land produced, create a Junk token."
- Would be: `PutCountersEffect` on the target + `ConditionalEffect(<missing>, junkToken())`.
- Missing: a `Condition` for "the target shares a color with the mana the triggering tap produced", reading `StackEntry.getProducedManaColors()`. No condition reads it today. One card.

### PutTargetPermanentIntoLibraryNFromTopThenEffect — fold-ready (generic wrapper; drop it)
- Users: Oust (ROE 40), the only user, so the wrapper can be dropped. `ThenEffectRecipient` stays for the Destroy, Exile and Return wrappers.
- Oracle: "Put target creature into its owner's library second from the top. Its controller gains 3 life."
- Composition:
  ```java
  target(TargetFilters.creature())
          .addSpellEffect(new PutTargetPermanentIntoLibraryNFromTopEffect(1))
          .addSpellEffect(new GainLifeEffect(3, Subjects.controllerOf(Subjects.target())));
  ```
- `ControllerOf` resolves the departed permanent's controller from `departedPermanentControllerIds`, which is filled by `processRemovalCleanup` on the tuck and on its exile replacement. Word of Blasting uses the same shape. No step result is needed, so the missing PUT_INTO_LIBRARY recording in `PutTargetPermanentIntoLibraryNFromTopEffectHandler` doesn't matter here.

### RemoveCounterFromControlledCreatureThenDrawEffect — fold-ready
- Users: Mister Hyde, Monster Within (MSH 176), mode 2. There are no rulings.
- Oracle: "Remove a counter from a creature you control. If you do, draw a card."
- Composition (the option's effect):
  ```java
  SequenceEffect.of(
          ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), new PermanentAllOfPredicate(List.of(
                  new PermanentIsCreaturePredicate(), new PermanentHasCountersPredicate(CounterType.ANY)))),
                  "a creature you control with a counter on it"),
          new RemoveCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.ANY, 1),
          new ConditionalEffect(HappenedThisWay.removedCounters(), new DrawCardEffect()))
  ```
  The ANY path records NONE first, then the chosen kind's removal records. Garnet and Chandra use `RemoveCountersEffect(thisWay(CHOOSE), ..)`. ANY skips SILVER, as the fused handler does.

### RemoveCounterFromTwoCreaturesThenEffect — fold-ready (generic wrapper; drop it)
- Users: Dyadrine, Synthesis Amalgam (EOE 216), the only user.
- Oracle: "Whenever you attack, you may remove a +1/+1 counter from each of two creatures you control. If you do, draw a card and create a 2/2 colorless Robot artifact creature token."
- Composition:
  ```java
  PermanentPredicate withCounter = new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
          new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)));
  new MayEffect(new ConditionalEffect(new ControlsPermanentCount(2, withCounter), SequenceEffect.of(
          ChoosePermanentsEffect.exactly(2, Subjects.controlledBy(Subjects.you(), withCounter), "two creatures you control"),
          new RemoveCountersEffect(Subjects.thisWay(StepKind.CHOOSE), CounterType.PLUS_ONE_PLUS_ONE, 1),
          new ConditionalEffect(HappenedThisWay.atLeast(StepKind.REMOVE_COUNTERS, 2),
                  SequenceEffect.of(new DrawCardEffect(1), robotToken())))), prompt)
  ```
  The `ControlsPermanentCount` guard keeps today's "nothing with fewer than two". Without it, `exactly(2)` takes a lone candidate unasked and removes one counter for nothing.
- Diff: the fused handler uses `setCounterCount` directly. `RemoveCountersEffect` goes through the shared removal path (its events and report), which is more correct.

### SurveilThenEffect — fold-ready (generic wrapper; one user needs a gap fixed)
- The wrapper's handler only splices `SurveilEffect(n)` + `then`, or + `QueueReflexiveAbilityEffect(then)`, into the entry. Writing those steps directly is the same thing. Surveil already pauses at the end of its step (the Scry or may answer), and the epilogue then resumes the next step.
- Users that fold as is:
  - Sword of Once and Future (MOM 265): `SurveilEffect(2)` + its `CastCardFromGraveyardEffect(...)`.
  - Kaito, Bane of Nightmares (DSK 220): `SurveilEffect(2)` + `DrawCardEffect(new OpponentsWhoLostLifeThisTurn())`.
  - Dream Eater (GRN 38): `SurveilEffect(4)` + `new QueueReflexiveAbilityEffect(MayEffect(ReturnToHandEffect.target(..)))`. The ruling says the reflexive ability triggers even with fewer than four cards in the library.
  - Discovery (GRN 223): `SurveilEffect(2)` + `DrawCardEffect(1)`.
  - Deeproot Wayfinder (MOM 184): `SurveilEffect(1)` + its `MayEffect(ReturnCardFromGraveyardEffect..)`.
  - Concoct (GRN 222): `SequenceEffect.of(SurveilEffect(3), ReturnCardFromGraveyardEffect..)` inside the mode.
  - Charnel Serenade (MKC 26): `SurveilEffect(3)` + its return.
  - Audacious Knuckleblade (YTDM 18): `SurveilEffect(2)` + `UntapPermanentsEffect(source())`.
- Can't yet: Starving Revenant (LCI 123). Oracle: "When this creature enters, surveil 2. Then for each card you put on top of your library, you draw a card and you lose 3 life." Its `EventValue` is set only by `ScryInteractionHandler.setDirectSurveilEventValue` (line 238, called at 151), which looks for a direct `SurveilThenEffect` on the pending entry.
- Gap: surveil should record a step result for the cards kept on top. PUT_INTO_LIBRARY fits: cards put on top of a library, their owner. Record it on the Scry completion; the surveil-1 may path and the empty-library path record 0. Then:
  ```java
  SurveilEffect(2), DrawCardEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY)),
  LoseLifeEffect(new Scaled(new AmountThisWay(StepKind.PUT_INTO_LIBRARY), 3), Subjects.you())
  ```
  After that, remove `setDirectSurveilEventValue`.

### TapSourceThenEffect — fold-ready (generic wrapper; drop it for both users)
- Users: The Fire Nation Drill (TLA 98): "you may tap it. When you do, destroy target creature with power 4 or less." Spider-Man, To the Rescue (MSH 228): "you may tap him. When you do, another target nonattacking creature you control gains indestructible until end of turn."
- Composition:
  ```java
  new MayEffect(SequenceEffect.of(new TapPermanentsEffect(Subjects.source()),
          new ConditionalEffect(new HappenedThisWay(StepKind.TAP), new QueueReflexiveAbilityEffect(payload))), prompt)
  ```
- `QueueReflexiveAbilityEffect.targetSpec()` is NONE (its target is chosen by the reflexive ability), so the trigger declares no target, as `TapSourceThenEffect.targetSpec()` does today. TAP records nothing tapped when the source was already tapped or is gone, which matches the fused handler's "only if newly tapped".

### TapTargetThenEffect — fold-ready (generic wrapper; drop it)
- Users: Spirit Flare (TOR 15), the only user.
- Oracle: "Tap target untapped creature you control. If you do, it deals damage equal to its power to target attacking or blocking creature an opponent controls."
- Composition:
  ```java
  target(firstFilter).addSpellEffect(new TapPermanentsEffect(Subjects.target()));
  target(secondFilter).addSpellEffect(new ConditionalEffect(new HappenedThisWay(StepKind.TAP), DealDamageEffect.bite()));
  ```
  This follows the Wolf Strike layout. If the creature was tapped before resolution, nothing is tapped this way and no damage is dealt, which matches both the Oracle text and today's handler.
