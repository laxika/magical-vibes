# Entry 16 re-triage R1: per-card compositions

Re-triage R1 (ledger step `entry 16 R1` in `scripts/effect-audit-ledger.csv`) re-read 102 records; fold runs F1 to F5
folded every one it found composable. What is left here are the notes on the re-triaged records that stayed blocked: their
cards, Oracle text, the composition each would have, the missing part and how it would differ from today's handler. Each
belongs to its cause in `refactors-to-do.md` entry 16; read it when a run takes that cause.
Line numbers are as of 2026-11-29 (`286bf2acb31`) and drift; check the code before relying on one.
Delete a record's subsection once it is folded, and this file with the last one.

## Entry 16 re-triage, batch A (discard fusions; F3 folded the rest, the blocked ones remain)

CR checked with `get_rule`: 118.12 (a "[do X]. If you do" or "you may [do X]. If you do" action is a cost paid on resolution, mandatory or not), 118.12a ("unless" = "may [other]. If they don't"), 118.3 (a cost can't be paid in part), 101.4, 603.12, 608.2h.

### DiscardRandomCardThenMassDamageEffect — blocked-other
Kindle the Carnage DIS 66. Per the ruling, you decide whether to repeat after each iteration. One iteration composes: `DiscardEffect(1, you(), true)` + `ConditionalEffect(HappenedThisWay(DISCARD), DealDamageEffect.toEachCreature(new LastDiscardedCardManaValue()))`. What's missing is a "you may repeat this process any number of times" step that re-asks after each iteration and stops on an empty hand. `RepeatEffect` only takes a fixed count, and the handler today re-inserts a `MayEffect` of itself. Trade Secrets (`TradeSecretsRepeatEffect`) has the same repeat-on-choice shape.

### DiscardUnlessReturnedLandHadNonbasicLandTypeEffect — blocked-other
Wonderscape Sage M3C 49: "Draw a card. Then discard a card unless that land had a nonbasic land type." The rulings say to use the land's last-known subtypes. This "unless" is a condition, not a payment. The discard is plain `DiscardEffect(1, you())`. What's missing is a Condition over the cost-returned permanent's last-known card (`sourcePermanentSnapshot.getChosenCard()`, set by `ReturnPermanentToHandCost.withReturnedCardTracked()`) together with a "has a nonbasic land type" predicate. Only this one card needs it.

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

## Entry 16 re-triage, batch E (mill, counter, put-into-library, surveil, tap; F4 and F5 folded the rest, the blocked ones remain)

These are the pieces checked in code. `MillEffectHandler` never prompts and records MILL (graveyard plus replacement-exile cards, `MillEffectHandler.java:91`). `PutCountersEffect` records PUT_COUNTERS. `RemoveCountersEffect` records REMOVE_COUNTERS; with ANY it records NONE first, then a mode choice, then the kind-specific removal records. `TapPermanentsEffect` records TAP, opening with NONE, and doesn't count a permanent that was already tapped. `ChoosePermanentsEffect` and `ChooseCardEffect` record CHOOSE. The stated causes ("has no StepKind", "not an earlier step") are gone for all 19 classes; F4 and F5 folded 16. The 3 still blocked are each missing a condition or a delayed-trigger shape.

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

### PutCounterOnTargetCreatureAndCreateTokenIfSharesManaColorEffect — blocked-other
- Users: C.A.M.P. (PIP 129).
- Oracle: "Whenever fortified land is tapped for mana, put a +1/+1 counter on target creature you control. If that creature shares a color with the mana that land produced, create a Junk token."
- Would be: `PutCountersEffect` on the target + `ConditionalEffect(<missing>, junkToken())`.
- Missing: a `Condition` for "the target shares a color with the mana the triggering tap produced", reading `StackEntry.getProducedManaColors()`. No condition reads it today. One card.
