# Entry 16 re-triage R1: per-card compositions

The detail behind `refactors-to-do.md` entry 16's "Fold-ready after the step-model re-triage (R1, 2026-11-29)" section and
the ledger rows with step `entry 16 R1` in `scripts/effect-audit-ledger.csv`: for each of the 102 re-triaged records, its
cards, their Oracle text, the composition per card, the gaps, and how the composition differs from today's handler.
Line numbers are as of 2026-11-29 (`286bf2acb31`) and drift; check the code before relying on one.
Delete a batch's section once its family is folded, and this file with the last one.

## Entry 16 re-triage, batch A (discard fusions)

CR checked with `get_rule`: 118.12 (a "[do X]. If you do" or "you may [do X]. If you do" action is a cost paid on resolution, mandatory or not), 118.12a ("unless" = "may [other]. If they don't"), 118.3 (a cost can't be paid in part), 101.4, 603.12, 608.2h.

### Gaps a fold run needs (shared)

- **G1** `DiscardHandEffectHandler.resolve` (line 54) never calls `entry.recordStep(StepKind.DISCARD, StepOutcome.NONE)`. `GameData.addToDiscardStep` (around GameData.java:6976) only adds to a DISCARD step that is already open, so `AmountThisWay(DISCARD)` and `cardsThisWay(DISCARD)` after `DiscardHandEffect` read 0 or nothing today. Worse, if an earlier DISCARD step is open, the hand's cards get added to that one. Fix: call `recordStep` at the top of `resolve`, for both branches.
- **G2** `DiscardAnyNumberEffect` / `DiscardAnyNumberEffectHandler` has no `CardPredicate filter` and no up-to `max`, and never records DISCARD. The XValueChoice rerun happens before anything changes, and the discard prompt that follows adds to the step through `GameData.discarded`, so it is a valid earlier step once it calls `recordStep(DISCARD, NONE)` (lines 40 and 60). Add `filter` (use the `resolveDiscardCards(…, validIndices)` path) and `max` (cap the XValueChoice).
- **G3** `DrawCardEffect.isTargetRelative` (line 125) does not list `DamageDealtToTargetPlayerThisTurn` (Knollspine Dragon).
- **G4** The `AmountThisWay` compact constructor (line 117) rejects `Stat.POWER` over `StepKind.DISCARD`. Allow it and evaluate it over `cardsThisWay(DISCARD)` with effective card power (Cragganwick Cremator).
- **G5** `AmountEvaluationService.conditionContext` (line 1475) builds the triggering card only from `triggeringCardId`. It should fall back to `entry.getDiscardedCardSnapshot()` the way `ConditionContext.forStackEntry` (line 622) does (Stormscale Anarch).
- **Missing parts, not small gaps:** a "you may repeat this process any number of times" loop (Kindle the Carnage), and a condition that reads the last-known subtypes of a land returned as a cost (Wonderscape Sage).

### DiscardAndDrawCardEffect — fold-ready
**Users:** about 70. Most are `MayEffect(new DiscardAndDrawCardEffect([1, n]))`: "you may discard a card. If you do, draw n". Odd ones:
- Thrilling Discovery STX 243: you may discard **two**, draw three.
- Gallia of the Endless Dance THB 217: discard at random.
- Mandatory "Discard a card. If you do, draw": Shadow of the Goblin SPM 87, Akoum Flameseeker OGW 101, Flush Out (TDM 124 back face).
- `thenDraw`: Vault 21, The Spear of Leonidas ACR 38, The Ruinous Wrecking Crew MSH 224, Nahiri the Unforgiving ONE 211.
- Farid, Enterprising Salvager BRC 13 mode: "Discard a card, then draw a card", but it is built with the if-you-do constructor.
- Highway Robbery OTJ 129: "You may discard a card or sacrifice a land. If you do, draw two cards."
- Engine use: `LearnEffectHandler:68`.

**Composition:**
```java
// you may discard N. If you do, draw M (a cost per CR 118.12; can't be paid in part, CR 118.3)
UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null, N), new DrawCardEffect(M))
UnlessPaysEffect.youMayPay(new DiscardRandomCardCost(1), new DrawCardEffect(2))           // Gallia
// Discard a card. If you do, draw M (mandatory)
new DiscardEffect(1, Subjects.you()), new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD), new DrawCardEffect(M))
// Discard N, then draw N (also Farid)
SequenceEffect.of(new DiscardEffect(N, Subjects.you()), new DrawCardEffect(N))
// Highway Robbery
UnlessPaysEffect.youMayPay(AnyOfCost.of(new DiscardCardTypeCost(null, null),
        new SacrificePermanentCost(new PermanentIsLandPredicate(), "a land")), new DrawCardEffect(2))
```
- Tibalt, Wicked Tormentor: `.ifPaid(youMayPay(...))`.
- Learn keeps `MayEffect(SequenceEffect.of(DiscardEffect, ConditionalEffect(HappenedThisWay(DISCARD), Draw)), prompt, LESSON_SEARCH)`, because it has an else branch. Then the `MayEffectHandler:93` special case can go.

**Steps checked:** `DiscardEffect` records DISCARD as it begins (DiscardEffectHandler:109), and its prompts add to the step. `youMayPay` skips the question when the payer can't pay (`couldPossiblyPay`), which replaces the empty-hand special case. Furyblade Vampire already uses the MayEffect plus HappenedThisWay shape.

**Differences from today:**
- Farid draws with an empty hand. This is correct per its Oracle text; today it doesn't draw.
- Thrilling Discovery: same as today. With one card in hand it can't pay. A `MayEffect` with `DiscardEffect(2)` would wrongly let the player discard one, so use `youMayPay` for it.
- Mandatory "discard. If you do": `DiscardEffectHandler.readByLaterIfTheyDo` treats the discard as paid as a cost. That is correct per CR 118.12 (Library of Leng ruling: costs aren't effects).

### DiscardAnyNumberThenEffect — fold-ready (G2)
**Users:**
- The Elder Dragon War DMU 121, chapter II: "Discard any number of cards, then draw that many cards."
- Miasma Demon DSK 109: "you may discard any number of cards. When you do, up to that many target creatures each get -2/-2."
- Loamcrafter Faun WOC 19: "you may discard one or more land cards. When you do, return up to that many target nonland permanent cards…"
- Borborygmos and Fblthp MOM 219: "draw a card, then you may discard any number of land cards. When you discard one or more cards this way, … deals twice that much damage to target creature."

**Composition:**
```java
new DiscardAnyNumberEffect(filter),
new ConditionalEffect(new HappenedThisWay(StepKind.DISCARD),
        QueueReflexiveAbilityEffect.withEventValue(thenEffect, new AmountThisWay(StepKind.DISCARD)))
// Elder Dragon War: new DiscardAnyNumberEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))
```
- `thenEffect` keeps reading `EventValue`. `QueueReflexiveAbilityEffectHandler` sets the record's event value and carries the step results, then `putMade`. That is the same route the `DiscardFollowUp` then-effect takes, and targets are still chosen as the reflexive ability goes on the stack (CR 603.12).
- Miasma Demon's `targetX` group and Loamcrafter Faun's graveyard target sit under ConditionalEffect → QueueReflexive. Confirm this with the existing card tests.
- The `MayEffect` wrappers are redundant, because "any number" includes 0.

### DiscardCardAndPutCounterOnSourceEffect — fold-ready
Scarlet Spider, Kaine SPM 143: "you may discard a card. If you do, put a +1/+1 counter on him."
`UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))`

### DiscardCardAndUntapSelfEffect — fold-ready
Elaborate Firecannon XLN 237: "you may discard a card. If you do, untap this."
`UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new UntapPermanentsEffect(Subjects.source()))`

### DiscardCardsAndPutCountersOnSourceEffect — fold-ready (G2)
**Users:**
- Nantuko Cultivator TOR 133: "you may discard any number of land cards. Put that many +1/+1 counters … and draw that many cards."
- Mind Maggots EXO 66: "discard any number of creature cards. For each card discarded this way, put two +1/+1 counters…"

**Composition:**
```java
new DiscardAnyNumberEffect(new CardTypePredicate(CardType.LAND)),
PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new AmountThisWay(StepKind.DISCARD)),
new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))
// Mind Maggots: creature filter; onSelf(PLUS_ONE_PLUS_ONE, new Scaled(new AmountThisWay(StepKind.DISCARD), 2))
```

### DiscardHandThenDrawAndReturnArtifactOrCreatureCardsEffect — fold-ready (G1)
Queen Kayla bin-Kroog BRO 218. The rulings say you choose up to one card at each mana value, then they enter simultaneously, and a discarded card that was exiled instead can still be found in exile.
```java
new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)),
ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.DISCARD), each(1), each(2), each(3)), // artifact-or-creature AND MV min/max n
new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
```
- `cardsThisWay(DISCARD)` looks in the graveyard, then in exile (SubjectResolutionService:833), which matches the second ruling.
- Gruesome Menagerie uses the same shape.

### DiscardOwnHandThenDrawAndThenEffect — fold-ready
Ambergris's specialized faces (HBG 12): "you may discard your hand and draw two cards. If you do / When you do, …". The riders read `CardsDiscardedOrCycledThisTurn`, not a step.
```java
new MayEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(2), rider), prompt)        // white, red
new MayEffect(SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(2),
        new QueueReflexiveAbilityEffect(rider)), prompt)                                                // black, green
```
Today a non-empty hand goes through a discard prompt for the whole hand. The composition has no prompt and the same outcome.

### DiscardOwnHandThenDrawEffect — fold-ready (G3; G1 only if AmountThisWay is used)
**Users:** 22 cards, for example Bedlam Reveler, Anje's Ravager, Pyretic Charge OTC 29, Knollspine Dragon SHM 98, Ogre Head Helm, Rix Maadi Reveler, Narset, Jackdaw, and Astonishing Spider-Man.

**Composition:** `SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(amount))`, inside the card's existing `MayEffect` / `ConditionalEffect`.
- The draw amount is evaluated after the discard, as it is today (608.2h). Spider-Man's "for each card you've discarded this turn" counts the hand.
- Pyretic Charge ("For each card discarded this way, creatures you control get +1/+0"): `BoostEffect.creaturesYouControl(new AmountThisWay(DISCARD), new Fixed(0))` once G1 is in. Its `EventValue` still works today, because `DiscardHandEffect(you())` sets it.
- Knollspine Dragon needs G3, so that `DrawCardEffect` declares the opponent target.

### DiscardOwnHandThenDrawEqualToTargetPlayerHandSizeEffect — fold-ready
Borrowed Knowledge SOS 178, mode 1. Mode 2 is the "that many" fold below.
`new DiscardHandEffect(), new DrawCardEffect(new CardsInHand(CountScope.TARGET_PLAYER))`. `DrawCardEffect` declares the player target for this amount, and the option keeps its opponent filter.

### DiscardOwnHandThenDrawThatManyAndDealDamageEffect — fold-ready (G1)
Balin, Loremaster HOB 87: "you may discard your hand. Draw X cards, where X is the number of cards discarded this way. If you have an enduring story, Balin deals X damage to each opponent."
```java
new MayEffect(new DiscardHandEffect(), prompt),
new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)),
new ConditionalEffect(new ControllerHasEnduringStory(),
        DealDamageEffect.to(Subjects.eachOpponent(), new AmountThisWay(StepKind.DISCARD)))
```
If the player declines, X reads 0. The draw is not a DISCARD step, so it doesn't hide the discard result.

### DiscardOwnHandThenDrawThatManyEffect — fold-ready (G1)
**Users:** Tolarian Winds, Soratami Seer, Shattered Perception, Fateful Showdown, Decaying Time Loop, Forgotten Creation, Book Devourer, Borrowed Knowledge mode 2, Heartwarming Redemption, and Chandra, Flamecaller (the last two draw "that many plus one").

**Composition:** `new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))`. For "plus one", use `new Sum(new AmountThisWay(DISCARD), new Fixed(1))`, which replaces Chandra's extra `DrawCardEffect(1)`. Without G1 this draws 0.

### DiscardOwnHandThenEachOpponentSacrificesCreaturePerCardEffect — fold-ready (G1)
Malfegor CON 117: "discard your hand. Each opponent sacrifices a creature of their choice for each card discarded this way."
```java
new DiscardHandEffect(),
new SacrificePermanentsEffect(new AmountThisWay(StepKind.DISCARD),
        new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate())), Subjects.eachOpponent())
```
Keep the AllOf wrapper. A bare creature predicate takes the single-sacrifice branch at SacrificePermanentsEffectHandler:62. The count is read before the sacrifice step begins (handler comment, CR 608.2c).

### DiscardRandomCardDealDamageEffect — fold-ready (G5)
Stormscale Anarch DIS 74: "{2}{R}, Discard a card at random: deals 2 damage to any target. If the discarded card was multicolored, deals 4 instead." The discard here is a **cost**, so this isn't a discard fusion.
`new DiscardRandomCardCost(), DealDamageEffect.toAnyTarget(new FixedIfCondition(new TriggeringCardMatches(new CardIsMulticoloredPredicate()), 4, 2))`.
- Without G5 the condition never sees the cost's discarded card.
- `ImprintedCardMatches` (the Lands Edge / Moria Scavenger shape) is not an option, because `DiscardRandomCardCost` can't imprint.

### DiscardRandomCardDealDiscardedPowerToTargetPlayerOrPlaneswalkerEffect — fold-ready (G4)
Cragganwick Cremator SHM 87: "discard a card at random. If you discard a creature card this way, deals damage equal to that card's power to target player or planeswalker."
```java
new DiscardEffect(1, Subjects.you(), true),
new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD, new CardTypePredicate(CardType.CREATURE)),
        DealDamageEffect.toTargetPlayerOrPlaneswalker(new AmountThisWay(StepKind.DISCARD, AmountThisWay.Stat.POWER)))
```
The card-level `target(...)` stays, so the target is still chosen on trigger. Random discards record through `GameData.discarded`.

### DiscardRandomCardThenMassDamageEffect — blocked-other
Kindle the Carnage DIS 66. Per the ruling, you decide whether to repeat after each iteration. One iteration composes: `DiscardEffect(1, you(), true)` + `ConditionalEffect(HappenedThisWay(DISCARD), DealDamageEffect.toEachCreature(new LastDiscardedCardManaValue()))`. What's missing is a "you may repeat this process any number of times" step that re-asks after each iteration and stops on an empty hand. `RepeatEffect` only takes a fixed count, and the handler today re-inserts a `MayEffect` of itself. Trade Secrets (`TradeSecretsRepeatEffect`) has the same repeat-on-choice shape.

### DiscardThenReturnFromGraveyardToHandEffect — fold-ready
Recall 6ED 92: "Discard X cards, then return a card from your graveyard to your hand for each card discarded this way."
```java
new DiscardEffect(new XValue(), Subjects.you()),
new ChooseCardEffect(Subjects.cardsInYourGraveyard(null), "cards", false, new AmountThisWay(StepKind.DISCARD), false, List.of()),
new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
new ExileSpellEffect()
```
This differs from today, and the composition is the correct one. The ruling says you choose all the returned cards, then put them into your hand at the same time, and the just-discarded cards may be chosen. Today the handler queues one-at-a-time graveyard picks.

### DiscardTwoUnlessCardPredicateEffect / DiscardTwoUnlessCardTypeEffect / DiscardTwoUnlessCreatureEffect — fold-ready
**Users:**
- Predicate: Steamcore Scholar MKM 71, Arm-Mounted Anchor LCC 67.
- Card type: Thirst for Meaning THB 74, Tezzeret, Betrayer of Flesh, Practical Research STX 212.
- Creature: Winternight Stories, Thirst for Identity, Teferi, Akosa of Zhalfir, Mystic Meditation.
- Oracle text: "… Then discard two cards unless you discard [a matching card]."

**Composition:** `UnlessPaysEffect.unlessYouPay(new DiscardCardTypeCost(filter, label), new DiscardEffect(2, Subjects.you()))` (CR 118.12a).
- With no matching card in hand, `couldPossiblyPay` is false, so the player isn't asked and discards two, as today.
- Thirst for Meaning ruling: the two-card branch may include matching cards. Plain `DiscardEffect(2)` allows that.
- The ransom is paid as a cost and the two-card discard is an effect, which is correct for Library of Leng.

### DiscardUnlessReturnedLandHadNonbasicLandTypeEffect — blocked-other
Wonderscape Sage M3C 49: "Draw a card. Then discard a card unless that land had a nonbasic land type." The rulings say to use the land's last-known subtypes. This "unless" is a condition, not a payment. The discard is plain `DiscardEffect(1, you())`. What's missing is a Condition over the cost-returned permanent's last-known card (`sourcePermanentSnapshot.getChosenCard()`, set by `ReturnMultiplePermanentsToHandCost(…, true)`) together with a "has a nonbasic land type" predicate. Only this one card needs it.

### DiscardUpToThenDrawThatManyEffect — fold-ready (G2 with max)
**Users:** 17.
- Up to 2: Tersa Lightshatter, Sokka, Obsessive Astronomer, Kinetic Augur, Joshua, Greasewrench Goblin, Fable of the Mirror-Breaker, Daretti, Cathartic Pyre.
- Up to 3: Jaya Ballard.
- Any number: Chance, Illuminate History, Cavalier of Flame.
- Any number, draw that many plus one: Into the Night, Colossus of the Blood Age, Celes, Brass's Tunnel-Grinder.

**Composition:** `new DiscardAnyNumberEffect(max)`, then `new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))`. For "plus one", use `new Sum(new AmountThisWay(DISCARD), new Fixed(1))`; with 0 discarded it draws 1, as today.

### EachOpponentDiscardsOrControllerDrawsEffect / EachOpponentDiscardsOrControllerGainsLifeEffect — fold-ready
**Users:**
- Aclazotz, Deepest Betrayal LCI 88: "each opponent discards a card. For each opponent who can't, you draw a card."
- Cruel Grimnarch ONE 88: the same, "you gain 4 life".

**Composition:**
```java
new DiscardEffect(1, Subjects.eachOpponent()),
new DrawCardEffect(new PlayerCount(Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD))))
// Grimnarch: new GainLifeEffect(new Scaled(new PlayerCount(...same...), 4))
```
- `DiscardEffectHandler.resolveEachPlayer` has players choose in APNAP order, then discard at once (CR 101.4). It reruns before anything changes and records the step on its first run.
- A player who had cards but whose discard was prevented didn't discard, so they count as "can't", which is right.
- The handwritten handlers' `orderedOpponents` goes away.

## Entry 16 re-triage, batch B (discard fusions)

The old verdict (2026-11-19, step 4e) said "a discard prompt plus another instruction". Since cleanup step 7, a discard
is a valid earlier step:

- `DiscardEffectHandler` opens DISCARD with `recordStep(DISCARD, NONE)` unless `eachPlayerRummage.active`.
- `GameData.discarded` then adds each card through `addToDiscardStep` (GameData.java l.6977-6983), also from prompt answers.
- A discard by several players reruns itself before anything moves (deferred discards, CR 101.4). A single player's
  discard prompt adds to the step as it is answered.
- `DiscardCardsEffect` records DISCARD and never prompts.
- `ChooseCardEffect` records CHOOSE at the end of its own reruns, and reads the previous CHOOSE until then.

So the stated cause is gone for all 23. Each verdict below rests on the specific parts each card needs.

### Shared gaps (engine changes a fold run needs)

- **G1** `DiscardHandEffectHandler.resolve` (l.54-64) never opens the DISCARD step, and `addToDiscardStep` adds only to
  an open one, so "discard your hand, then draw that many" reads 0 today (confirmed). Fix: call
  `entry.recordStep(StepKind.DISCARD, StepOutcome.NONE)` at the top of `resolve`.
- **G2** No per-player DISCARD amount. Today:
  - `addToDiscardStep` records `ofObjects(card, player)` with no `amountByPlayer`;
  - `AmountThisWay` rejects `yours` on DISCARD (its `perPlayer` set at l.123-125);
  - the evaluator's per-player branch (AmountEvaluationService l.1238-1243) lacks DISCARD.

  Fix: record `amountByPlayer {player: 1}` per discarded card, and add DISCARD to both sets. Then
  `new AmountThisWay(DISCARD).controlledByYou()` is "that many" for each player.
- **G3** (Windfall) A factory for "the greatest number of cards a player discarded this way": the max over the DISCARD
  outcome's `amountByPlayer`. Needs G2.
- **G4** (Kefka) `CardTypesAmongCardsDiscardedThisResolution` (evaluator l.618) reads the fused handler's
  `eachPlayerDiscardsOneThenDrawsForEachCardType` state. Re-point it at the DISCARD outcome's `objectIds`, each card
  wherever it went.
- **G5** (Fanatic) `DiscardEffectHandler.readsWhetherDiscarded` (l.97-103) doesn't check `happened.player()`. A later
  `HappenedThisWay.toAPlayer(DISCARD, SELF)` therefore marks every player's discard as paid as a cost
  (`discardPaidAsCost`), so Library of Leng would be skipped for the opponents too. Fix: require
  `happened.player() == null`. The CR 118.12 reading of "if you discarded a card this way" for the controller's own
  discard is a separate question.
- **G6** (Gerrard's Verdict) `AmountThisWay` rejects a `cardFilter` on DISCARD (l.134-136), but the evaluator's
  `cardFilter` branch (l.1213-1224) already counts outcome `objectIds` by filter. Fix: allow DISCARD and add a
  `discardedCards(CardPredicate)` factory.

---

### EachOpponentDiscardsOrLosesLifeEffect → fold-ready
**Users:** Entropic Battlecruiser (EOE 99), attack trigger.

**Oracle:** "Whenever this Spacecraft attacks, each opponent discards a card. Each opponent who can't loses 3 life."

**Composition:**
```java
SequenceEffect.of(new DiscardEffect(1, Subjects.eachOpponent()),
        new LoseLifeEffect(3, Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD))))
```
The same shape as Kroxa's `discardThenLoseLife`.

**Compared with today:** the handler discards for one opponent at a time, each before the next one chooses. The
composition has everyone choose, then discard at once (CR 101.4), and matches the parallel Liliana ruling. With an
empty hand or a prevented discard, the opponent didn't discard, so they lose 3 life: the same as today.

**Gaps:** none.

### EachOpponentDiscardsThenControllerDrawsEffect → fold-ready
**Users:** Syphon Mind (ONS 175, HOP 42).

**Oracle:** "Each other player discards a card. You draw a card for each card discarded this way."

**Composition:**
```java
addSpellEffect(new DiscardEffect(1, Subjects.eachOpponent()));
addSpellEffect(new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)));
```

**Compared with today:** the handler prompts one opponent after another, each discarding before the next one chooses
(its own `TargetOpponentsDiscardThenDrawState`). The composition is CR 101.4-correct.

**Gaps:** none.

### EachOpponentDiscardsTwoUnlessNonlandEffect → fold-ready
**Users:** Bandit's Talent (BLB 83), enters trigger.

**Oracle:** "each opponent discards two cards unless they discard a nonland card."

**Composition:**
```java
UnlessPaysEffect.eachUnless(Subjects.eachOpponent(),
        new DiscardCardTypeCost(new CardNotPredicate(new CardTypePredicate(CardType.LAND)), "a nonland card"),
        players -> new DiscardEffect(2, players))
```

**How it plays:** an opponent with no nonland card isn't asked (`couldPossiblyPay`, CR 608.2d) and discards two. The
ruling says they may still discard two nonland cards. CR 118.12a: "unless" is a cost paid as it resolves.

**What it removes:** the `EachOpponentDiscardsTwoUnlessNonlandState` and the mayfx `EachOpponentDiscardsTwoUnlessNonlandHandler`.

**Multiplayer note:** with three or more players, `eachUnless` has each payer pay as they answer rather than together.
That is multiplayer-only (`required-by-multiplayer.md`). The canonical constructor with `paidTogether=true` accepts
`DiscardCardTypeCost`, but whether it works together with `perPayer` was not verified.

### EachPlayerDiscardsAnyNumberThenDrawsThatManyEffect → blocked-player-loop
**Users:** Flux (POR 55, WTH 39).

**Oracle:** "Each player discards any number of cards, then draws that many cards. Draw a card."

**Rulings:** each player chooses how many cards to discard, and 0 is allowed.

**What's missing:** a step where every player, in APNAP order, picks any number of their own hand cards, and then
all of them are discarded at once (CR 101.4).
- `DiscardAnyNumberEffect` is controller-only and has no `PlayerSubject`.
- `ChooseCardEffect` has one chooser, and `fromEachOwner` is still that one player choosing.
- Two chained `ChooseCardEffect`s would overwrite CHOOSE.
- The draw also needs G2: `DrawCardEffect.eachEvaluatedFor(AmountThisWay(DISCARD).controlledByYou(), eachPlayer())`.

**Today:** the handler is right (everyone chooses, discards together, then draws their own count).

### EachPlayerDiscardsCreatureOrLosesLifeEffect → fold-ready
**Users:** Strongarm Tactics (ONS 173).

**Oracle:** "Each player discards a card. Then each player who didn't discard a creature card this way loses 4 life."

**Composition:**
```java
addSpellEffect(new DiscardEffect(1, Subjects.eachPlayer()));
addSpellEffect(new LoseLifeEffect(4, Subjects.except(Subjects.eachPlayer(),
        Subjects.playersThisWay(StepKind.DISCARD, new CardTypePredicate(CardType.CREATURE)))));
```
This also deletes the bespoke `PlayersLoseLifeEffect` insertion.

**Compared with today:** same behavior.

**Gaps:** none.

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

### EachPlayerDiscardsHandThenCreatesTokensEffect → fold-ready (G1, G2)
**Users:** Awaken the Erstwhile (RNA 61).

**Oracle:** "Each player discards all the cards in their hand, then creates that many 2/2 black Zombie creature tokens."

**Ruling:** each player creates as many as they discarded.

**Composition:**
```java
addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
addSpellEffect(CreateTokenEffect.blackZombie(1)
        .withAmount(new AmountThisWay(StepKind.DISCARD).controlledByYou())
        .forController(Subjects.eachPlayer()));
```
`CreateTokenEffectHandler` evaluates the amount for each creator (`withControllerId`, l.128).

**Compared with today:** the handler has each player discard and then create, one player at a time. Oracle says
"discards ..., then creates", so the composition is right.

### EachPlayerDiscardsHandThenDrawsGreatestDiscardedEffect → fold-ready (G1, G2, G3)
**Users:** Windfall (USG 111, BRB 99), Whispering Madness (GTC 207, C16 229), Jace's Archivist (M12 59, C13 48; the
ability's effect list).

**Oracle:** "Each player discards their hand, then draws cards equal to the greatest number of cards a player discarded
this way."

**Composition:**
```java
new DiscardHandEffect(Subjects.eachPlayer()),
new DrawCardEffect(AmountThisWay.greatestDiscardedByAPlayer() /* G3 */, Subjects.eachPlayer())
```
One amount, evaluated once. Whispering Madness keeps its `MayEffect(CipherEncodeEffect)` after it.

**Compared with today:** same behavior.

### EachPlayerDiscardsHandThenDrawsThatManyEffect → fold-ready (G1, G2)
**Users:** Dark Deal (FRF 66, SLD 873); Incendiary Command (LRW 179, C13 113), mode 4.

**Oracle:**
- Dark Deal: "Each player discards all the cards in their hand, then draws that many cards minus one."
- Incendiary Command: "... then draws that many cards."

**Dark Deal ruling:** a player who had 0 or 1 cards draws none.

**Dark Deal:**
```java
addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
addSpellEffect(DrawCardEffect.eachEvaluatedFor(new Max(new Fixed(0),
        new Sum(new AmountThisWay(StepKind.DISCARD).controlledByYou(), new Fixed(-1))), Subjects.eachPlayer()));
```

**Incendiary Command mode:**
```java
SequenceEffect.of(new DiscardHandEffect(Subjects.eachPlayer()),
        DrawCardEffect.eachEvaluatedFor(new AmountThisWay(StepKind.DISCARD).controlledByYou(), Subjects.eachPlayer()))
```

**Side effect:** `DiscardHandEffect` also honours "can't cause discard" (`canEffectCauseDiscard`) and
EnterBattlefieldOnDiscard, as today's handler does through `discardHand`.

### EachPlayerDiscardsOneThenControllerDrawsIfDiscardedEffect → fold-ready (G5)
**Users:** Fanatic of the Harrowing (DSK 96), enters trigger.

**Oracle:** "each player discards a card. If you discarded a card this way, draw a card."

**Composition:**
```java
SequenceEffect.of(new DiscardEffect(1, Subjects.eachPlayer()),
        new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.DISCARD, PlayerRelation.SELF), new DrawCardEffect(1)))
```

**Compared with today:** same behavior, apart from G5's paid-as-cost marking.

### EachPlayerDiscardsOneThenDrawsForEachCardTypeEffect → fold-ready (G4)
**Users:** Kefka, Court Mage (FIN 231, 322), enters and attack triggers.

**Oracle:** "each player discards a card. Then you draw a card for each card type among cards discarded this way."

**Ruling:** lists the card types; kindred and battle count.

**Composition:**
```java
SequenceEffect.of(new DiscardEffect(1, Subjects.eachPlayer()),
        new DrawCardEffect(new CardTypesAmongCardsDiscardedThisResolution() /* re-pointed, G4 */))
```
A clearer name for the re-pointed amount would be `CardTypesAmongCards(cardsThisWay(DISCARD))`.

**Compared with today:** the handler counts only cards still in the graveyard (`isInGraveyard`). A card that was
discarded but went elsewhere (madness exile, Library of Leng) was still discarded this way, so the composition is
right.

### EachPlayerDiscardsOrLosesLifeEffect → fold-ready
**Users:** Liliana, Waker of the Dead (M21 108, 282), +1.

**Oracle:** "Each player discards a card. Each opponent who can't loses 3 life."

**Ruling:** the active player chooses first, then each other player in turn order; all chosen cards are discarded at
the same time; then opponents who couldn't discard lose 3 life.

**Composition:**
```java
List.of(new DiscardEffect(1, Subjects.eachPlayer()),
        new LoseLifeEffect(3, Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD))))
```

**Compared with today:** an opponent who holds cards but whose discard is prevented (`isDiscardPrevented`) loses no
life today. They "can't" discard, so the composition is right.

### OpponentDiscardsAnyNumberThenDrawsThatManyEffect → fold-ready
**Users:** Fervent Mastery (STX 101).

**Oracle:** "If the {2}{R}{R} cost was paid, an opponent discards any number of cards, then draws that many cards."

**Composition:**
```java
new ConditionalEffect(new CastForAlternateCost(), SequenceEffect.of(
        ChoosePlayerEffect.opponent(),
        ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.playersThisWay(StepKind.CHOOSE), null),
                new Fixed(Integer.MAX_VALUE) /* or a hand-size amount */, "any number of cards to discard")
                .by(Subjects.playersThisWay(StepKind.CHOOSE)),
        new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
        new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.playersThisWay(StepKind.DISCARD))))
```

**Why the chained CHOOSE reads work:** `ChooseCardEffectHandler` reads the earlier CHOOSE (the chosen opponent) until
it records, at the end of its reruns (l.104-120). The draw reads DISCARD's player.

**Compared with today:** the handler uses `getOpponentId` (multiplayer-wrong). Also, a cosmetic `anyNumber` factory on
`ChooseCardEffect` would be nicer.

**Gaps:** none.

### TargetPlayerDiscardsAndDestroysCreaturesOfChosenTypeEffect → fold-ready
**Users:** Tsabo's Decree (INV 129). It has no rulings.

**Oracle:** "Choose a creature type. Target player reveals their hand and discards all creature cards of that type.
Then destroy all creatures of that type that player controls. They can't be regenerated."

**Composition** (`tp = Subjects.targetPlayerDeclaredElsewhere()`; the card's `target(...)` filter declares it):
```java
.addSpellEffect(new ChooseCreatureTypeAtResolutionEffect())
.addSpellEffect(RevealCardsFromHandEffect.hand(tp))
.addSpellEffect(new DiscardCardsEffect(Subjects.cardsInHands(tp, new CardAllOfPredicate(List.of(
        new CardTypePredicate(CardType.CREATURE), new CardHasTypeChosenThisResolutionPredicate())))))
.addSpellEffect(new DestroyTargetPermanentEffect(Subjects.controlledBy(tp, new PermanentAllOfPredicate(List.of(
        new PermanentIsCreaturePredicate(), new PermanentHasTypeChosenThisResolutionPredicate()))), true))
```

**Compared with today:**
- Same behavior.
- The changeling rule improves: `CardHasTypeChosenThisResolutionPredicate` handles it explicitly (CR 702.73a).
- Library of Leng now applies through `discardCards`.

**AI:** the AI marker `BoardWipeEffect.sweepsBoard` is lost. Check how the AI scores a subject destroy.

**Gaps:** none.

### TargetPlayerDiscardsAnyNumberThenDrawsThatManyEffect → fold-ready
**Users:** Steal the Show (SOS 130), mode 1.

**Oracle:** "Target player discards any number of cards, then draws that many cards."

**Composition** (mode effects, with the mode's player filter):
```java
SequenceEffect.of(
        ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.targetPlayer(), null),
                new CardsInHand(CountScope.TARGET_PLAYER), "any number of cards to discard")
                .by(Subjects.targetPlayerDeclaredElsewhere()),
        new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
        new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere()))
```

**Why it works:** the chooser sees only their own hand (CR 402.3; `ChooseCardEffectHandler` filters hidden candidates
to the chooser). Mind Spike is the precedent for "choose, then `DiscardCardsEffect(cardsThisWay(CHOOSE))`".

**Gaps:** none.

### TargetPlayerDiscardsHandThenDrawsThatManyEffect → fold-ready (G1)
**Users:**
- Collective Defiance (EMN 123, INR 149), mode 1;
- Shocker (TMP 204) and Barbed Shocker (TSP 144), deals-damage-to-player trigger;
- Sycorax Commander (WHO 161, 445), villainous-choice option.

**Oracle:**
- Most: "[that | target] player discards all the cards in their hand, then draws that many cards."
- Sycorax: "... then draws that many cards minus one."

**Composition:**
- Defiance and the Shockers:
  `SequenceEffect.of(new DiscardHandEffect(Subjects.targetPlayer()), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere()))`.
  The Shockers keep today's player-target shape.
- Sycorax option (the entry carries the facing player): `List.of(new DiscardHandEffect(Subjects.targetPlayerDeclaredElsewhere()), new DrawCardEffect(new Max(new Fixed(0), new Sum(new AmountThisWay(StepKind.DISCARD), new Fixed(-1))), Subjects.targetPlayerDeclaredElsewhere()))`.
  The engine inserts the option's effects as steps of the same entry (`insertEffectsToResolve`). Confirm this in the
  villainous-choice handler during the fold.

**Compared with today:**
- Today's handler ignores `canEffectCauseDiscard` (Tamiyo, Collector of Tales) and EnterBattlefieldOnDiscard;
  `DiscardHandEffect` honours both, so the composition is right.
- The composition starts a DISCARD step for each facing player, so each draw reads only its own player.

**Check during the fold:** in a multi-mode cast, the mode's target slot has to bind to the second effect. Keeping both
in one `SequenceEffect` keeps one slot.

### TargetPlayerDiscardsHandThenSeeksEffect → fold-ready (G1)
**Users:** Chaos Balor (HBG 49), mode 1.

**Oracle:** "Target player discards all the cards in their hand, then seeks that many nonland cards."

**Composition** (mode list, with the mode's player filter):
```java
List.of(new DiscardHandEffect(Subjects.targetPlayer()),
        new SeekLibraryEffect(new AmountThisWay(StepKind.DISCARD), nonland, LibrarySearchDestination.HAND)
                .by(Subjects.targetPlayerDeclaredElsewhere()))
```

**Compared with today:** the handler moves random cards by hand-written code. It emits no seek event and no SEEK step,
so "whenever you seek" abilities miss it. The composition fixes that.

### TargetPlayerDiscardsReturnSelfIfCardTypeEffect → fold-ready
**Users:** Psychic Miasma (SOM 76).

**Oracle:** "Target player discards a card. If a land card is discarded this way, return Psychic Miasma to its owner's
hand."

**Composition:**
```java
addSpellEffect(new DiscardEffect(1, Subjects.targetPlayer()));
addSpellEffect(new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD, new CardTypePredicate(CardType.LAND)),
        ReturnToHandEffect.selfSpell()));
```

**Why it works:**
- `selfSpell` fetches the card back from the graveyard when a prompt earlier in the resolution already disposed of the
  spell (`ReturnToHandEffectHandler.resolveSelfSpell` Javadoc).
- A filtered condition is not read as "paid as cost".

**What it removes:** `PendingReturnToHandOnDiscardType` and its StackResolutionService / CardChoiceHandlerService
branches.

**Gaps:** none.

### TargetPlayerDiscardsThenControllerDrawsShortfallEffect → fold-ready
**Users:** Skull Raid (KHM 111).

**Oracle:** "Target opponent discards two cards. If fewer than two cards were discarded this way, you draw cards equal
to the difference."

**Composition:**
```java
target(opponent filter).addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()))
        .addSpellEffect(new DrawCardEffect(new Max(new Fixed(0),
                new Sum(new Fixed(2), new Scaled(new AmountThisWay(StepKind.DISCARD), -1)))));
```
Your Own Face Mocks You uses the same Max/Sum/Scaled(-1) shape.

**Compared with today:** the same, including a prevented discard: 2 - 0 = 2.

**Gaps:** none.

### TargetPlayerDiscardsThenDrawsThatManyEffect → fold-ready
**Users:** Forget (HML 26, 6ED 70).

**Oracle:** "Target player discards two cards, then draws as many cards as they discarded this way."

**Composition:**
```java
addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
addSpellEffect(new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere()));
```

**Compared with today:** the handler fixes the draw count at min(2, hand) before discarding. The composition counts
the cards really discarded (a prevented discard draws 0), which is right per Oracle.

**Gaps:** none.

### TargetPlayerDiscardsThenGainLifeForEachCardTypeEffect → fold-ready (G6)
**Users:** Gerrard's Verdict (APC 102, DMR 190).

**Oracle:** "Target player discards two cards. You gain 3 life for each land card discarded this way."

**Composition:**
```java
addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
addSpellEffect(new GainLifeEffect(new Scaled(AmountThisWay.discardedCards(new CardTypePredicate(CardType.LAND)), 3)));
```
`AmountThisWay.discardedCards` is the new G6 factory.

**What it removes:** `PendingGainLifeOnDiscardType`.

### TargetPlayerDiscardsThenPutsLandOntoBattlefieldEffect → fold-ready
**Users:** Mind Roots (SOS 203). It has no rulings.

**Oracle:** "Target player discards two cards. Put up to one land card discarded this way onto the battlefield tapped
under your control."

**Composition:**
```java
addSpellEffect(new DiscardEffect(2, Subjects.targetPlayer()));
addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.DISCARD, new CardTypePredicate(CardType.LAND)), 1,
        "a land card discarded this way"));
addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE), true, Subjects.you(), null));
```

**What it removes:** `DiscardFollowUp.chooseDiscardedLandForBattlefield`.

**Gaps:** none.

### TargetPlayerDiscardsUpToThenDrawsThatManyEffect → fold-ready
**Users:** Mishra's Command (BRO 141), mode 1. It has no rulings.

**Oracle:** "Choose target player. They may discard up to X cards. Then they draw a card for each card discarded this
way."

**Composition** (mode effects, with the mode's player filter):
```java
SequenceEffect.of(
        ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.targetPlayer(), null), new XValue(), "up to X cards to discard")
                .by(Subjects.targetPlayerDeclaredElsewhere()),
        new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
        new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.targetPlayerDeclaredElsewhere()))
```

**Compared with today:** the same, except a prevented discard now draws 0 instead of the chosen count. That is right.

**Gaps:** none.

## Entry 16 re-triage, batch C: sacrifice fusions

Result: 17 fold-ready, 1 dead, 0 blocked.

### Why none of them is blocked any more

The sacrifice primitive `SacrificePermanentsEffect` is a valid earlier step:

- `SacrificePermanentsEffectHandler.resolve` calls `entry.beginSacrificeStep()` before anything changes.
- Every sacrifice path ends in `DestructionSupport.sacrificeTogether`, which calls `recordOnSacrificeStep`. That method adds the `DepartureResult`s to `resolvingEntry`, or to `pendingEffectResolutionEntry` while a prompt is open. The paths are: the auto path, the `SacrificeCreature` single prompt (`PermanentChoiceBattlefieldHandlerService.handleSacrificeCreature`) and the multi-player `ForcedSacrifice` queue (`MultiPermanentChoiceHandlerService.handleForcedSacrifice`, which sacrifices everything together after the last chooser).
- Each prompt completion ends with `sbaProcessMayAbilitiesThenAutoPass*`, which resumes the parked entry at its next effect. No `rerunCurrentEffectAfterInteraction` and no bespoke continuation.

The readers:

- `ResolutionResults.departed` builds the outcome. It counts only results with `sacrificed()` and records their last-known controllers.
- `AmountThisWay` with POWER, TOUGHNESS or MANA_VALUE adds up the raw last-known values and clamps the total to 0 or more unless `keepingNegative()` (`AmountEvaluationService` around line 1290).
- `HappenedThisWay.toA` judges the departure snapshot (`ConditionEvaluationService.lastKnownPermanent`).
- `playersThisWay(SACRIFICE)` returns the controllers who sacrificed.

The fused handlers mostly copy all of this by hand. Several of them count the permanents that were chosen instead of the ones actually sacrificed.

"Each [player] who can't [sacrifice] does Y" is always written as `except(<the players>, playersThisWay(SACRIFICE))`. Because the sacrifice is mandatory, "didn't" equals "couldn't". That covers a player Sigarda protects, a player whose creature can't be sacrificed, and a token protected from a triggered ability.

---

### EachOpponentSacrificesCreatureCreateTokensEffect: fold-ready
- **Card:** Syphon Flesh (CMD 103). "Each other player sacrifices a creature of their choice. You create a 2/2 black Zombie creature token for each creature sacrificed this way."
- **Composition:**
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachOpponent()));
addSpellEffect(new CreateTokenEffect("Zombie", 2, 2, CardColor.BLACK, List.of(CardSubtype.ZOMBIE), Set.of(), Set.of())
        .withAmount(new AmountThisWay(StepKind.SACRIFICE)));
```
- **Behavior difference:** the fused handler creates `permanentIds.size()` tokens, which counts every chosen permanent. The composition counts the real sacrifices, which is what the Oracle text says. "Each other player" equals `eachOpponent()` without teams.

### EachOpponentSacrificesCreatureOrVehicleOrDiscardsEffect: fold-ready
- **Card:** Momentum Breaker (DFT 97). ETB: "each opponent sacrifices a creature or Vehicle of their choice. Each opponent who can't discards a card."
- **Composition:**
```java
addTrigger(Triggers.enters(ObjectRelation.THIS),
        new SacrificePermanentsEffect(1, new PermanentAnyOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                new PermanentHasSubtypePredicate(CardSubtype.VEHICLE))), Subjects.eachOpponent()),
        new DiscardEffect(1, Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.SACRIFICE))));
```
- **Behavior difference:** the fused handler uses `getOpponentId`, so it handles a single opponent only. `DiscardEffectHandler` sets `discardCausedByOpponent`.

### EachOpponentSacrificesNontokenCreatureConjuresDuplicatesEffect: fold-ready
- **Card:** Replicating Terror (YDSK 10). "Each opponent sacrifices a nontoken creature. For each creature sacrificed this way, conjure a duplicate of it into your graveyard."
- **Composition:**
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
        new PermanentNotPredicate(new PermanentIsTokenPredicate()))), Subjects.eachOpponent()));
addSpellEffect(ConjureCardsEffect.duplicateOf(Subjects.departedThisWay(StepKind.SACRIFICE), ConjureDestination.intoGraveyard()));
```
- **Behavior difference:** the fused handler duplicates every chosen creature, including one that stayed. It copies the printed card; `duplicateOf` copies the copiable values the permanent last had (CR 707.2). The composition is the correct one.

### EachOpponentSacrificesPermanentCreateTokensEffect: fold-ready
- **Card:** Visions of Ruin (MIC 36). "Each opponent sacrifices an artifact. For each artifact sacrificed this way, you create a Treasure token." Flashback stays as it is.
- **Composition:**
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsArtifactPredicate(), Subjects.eachOpponent()));
addSpellEffect(CreateTokenEffect.ofTreasureToken(new AmountThisWay(StepKind.SACRIFICE)));
```
- **Behavior difference:** the same chosen-versus-sacrificed miscount as Syphon Flesh.

### EachPlayerSacrificesCreatureCreateTokenEqualToTotalPowerEffect: fold-ready
- **Card:** Reign of the Pit (VMA 138). "Each player sacrifices a creature of their choice. Create an X/X black Demon creature token with flying, where X is the total power of the creatures sacrificed this way."
- **Composition:**
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()));
DynamicAmount x = AmountThisWay.sacrificedPower().keepingNegative();
addSpellEffect(new CreateTokenEffect(CardType.CREATURE, new Fixed(1), "Demon", x, x, CardColor.BLACK, ...
        List.of(CardSubtype.DEMON), Set.of(Keyword.FLYING), ...));   // the DynamicAmount-P/T constructor
```
- **Rulings:** use the last-known powers, negative ones included (3/3, 5/5, 0/4 and -2/2 give 6/6). The evaluator adds up the raw values. With `keepingNegative`, a negative total stays negative when it sets the P/T, as CR 107.1b allows for a value that is set.
- **Behavior difference:** none of substance. The fused handler reads the power before the sacrifice and assumes everything chosen was sacrificed.

### EachPlayerSacrificesCreatureOrPlaneswalkerThenMayReturnAnotherPermanentEffect: fold-ready
- **Card:** Deadly Brew (STX 176). "Each player sacrifices a creature or planeswalker of their choice. If you sacrificed a permanent this way, you may return another permanent card from your graveyard to your hand."
- **Composition:**
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAnyOfPredicate(List.of(new PermanentIsCreaturePredicate(),
        new PermanentIsPlaneswalkerPredicate())), Subjects.eachPlayer()));
addSpellEffect(new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.SACRIFICE, PlayerRelation.SELF), SequenceEffect.of(
        ChooseCardEffect.upTo(Subjects.except(Subjects.cardsInGraveyards(Subjects.you(), new CardIsPermanentPredicate()),
                Subjects.cardsThisWay(StepKind.SACRIFICE)), 1, "another permanent card"),
        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))));
```
- **Rulings:** the card is chosen after the sacrifices. You can't return the card you sacrificed; `except(..., cardsThisWay(SACRIFICE))` handles that. `ChooseCardEffect` re-resolves itself, so it is a valid earlier step.

### EachPlayerSacrificesPermanentOrDiscardsEffect: fold-ready
- **Card:** Plaguecrafter (GRN 82). ETB: "each player sacrifices a creature or planeswalker of their choice. Each player who can't discards a card."
- **Composition:**
```java
addTrigger(Triggers.enters(ObjectRelation.THIS),
        new SacrificePermanentsEffect(1, creatureOrPlaneswalker, Subjects.eachPlayer()),
        new DiscardEffect(1, Subjects.except(Subjects.eachPlayer(), Subjects.playersThisWay(StepKind.SACRIFICE))));
```
- **Rulings:** the chosen permanents are sacrificed together. Then each player who couldn't sacrifice chooses a card in APNAP order, and the chosen cards are discarded together. `DiscardEffectHandler`'s path for a subject naming several players does exactly this. With one player it discards directly.
- **Cleanup:** `GameData.plaguecrafter` (`PlaguecrafterState`) and `DiscardFollowUp.plaguecrafter` can go.

### EachPlayerSacrificesPermanentOrLosesLifeEffect: fold-ready (two shapes)
- **Card:** Skull Storm (C18 18). "Each opponent sacrifices a creature of their choice. Each opponent who can't loses half their life, rounded up."
```java
addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachOpponent()));
addSpellEffect(LoseLifeEffect.eachTheirOwn(new HalfControllerLifeRoundedUp(),
        Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.SACRIFICE))));
```
  The ruling says the half is read as each copy resolves, which this does. `eachTheirOwn` evaluates "you" as each losing player.
- **Card:** Bellowing Mauler (NCC 33). "At the beginning of your end step, each player loses 4 life unless they sacrifice a nontoken creature of their choice." No rulings.
```java
addTrigger(Triggers.endStep(ActivePlayer.YOU), UnlessPaysEffect.eachUnless(Subjects.eachPlayer(),
        new SacrificePermanentCost(nontokenCreature, "nontoken creature", false),
        players -> new LoseLifeEffect(4, players)).payingTogether());
```
  This follows the Acererak pattern. A player with nothing to sacrifice isn't asked and isn't an accepted player, so they lose 4.
- **Cleanup:** the `EachPlayerSacrificeOrLoseLifeState` and the special case for it in `handleSacrificeCreature` can go.

### EachTargetPlayerLosesLifeAndSacrificesCreatureEffect: fold-ready
- **Card:** Priest of Forgotten Gods (RNA 83). "Any number of target players each lose 2 life and sacrifice a creature of their choice. You add {B}{B} and draw a card."
```java
List.of(new SacrificePermanentsSequenceCost(...),
        new LoseLifeEffect(2, Subjects.targetPlayer()),
        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayerDeclaredElsewhere()),
        new AwardManaEffect(ManaColor.BLACK, 2), new DrawCardEffect())
```
- **Card:** Will of the Abzan (TDC 31), mode 1. "Any number of target opponents each sacrifice a creature with the greatest power among creatures that player controls and lose 3 life."
```java
List.of(new SacrificePermanentsEffect(1, greatestPowerCreature, Subjects.targetPlayer()),
        new LoseLifeEffect(3, Subjects.targetPlayerDeclaredElsewhere()))
```
- **How the targets resolve:** `targetPlayer()` reads every target, because `targetsForEffect` returns all target ids for group -1 (as Riverchurn Monument and Jace, Memory Adept do). With several players, `SacrificePermanentsEffect` has them choose in APNAP order and then sacrifices together (CR 101.4).
- **Rulings:** a player who can't sacrifice still loses life (Priest), which the composition does. The order follows the text (CR 608.2c), the same as the fused `sacrificeBeforeLifeLoss` flag.

### RemoveCounterOrSacrificeSelfEffect: fold-ready
- **Cards with fading:** Woodripper, Tangle Wire, Skyshroud Ridgeback, Skyshroud Behemoth, Saproling Burst, Rusting Golem, Rejuvenation Chamber, Phyrexian Prowler, Parallax Wave, Parallax Tide, Parallax Nexus, Parallax Dementia, Jolting Merfolk, Defender en-Vec, Cloudskate, Blastoderm, Ancient Hydra (all NEM). CR 702.32a: "remove a fade counter from this permanent. If you can't, sacrifice the permanent."
```java
addTrigger(Triggers.upkeep(ActivePlayer.YOU),
        RemoveCountersEffect.fromSelf(CounterType.FADE, 1),
        new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), new SacrificeSelfEffect()));
```
  `RemoveCountersEffectHandler` records REMOVE_COUNTERS on every path where the kind is fixed, even when nothing was removed or the source is gone (lines 60-81). It never prompts.
- **Card:** Cocoon (CHR 59). "remove a pupa counter from this Aura. If you can't, sacrifice it, put a +1/+1 counter on enchanted creature, and that creature gains flying."
```java
RemoveCountersEffect.fromSelf(CounterType.PUPA, 1),
new ConditionalEffect(new NotCondition(HappenedThisWay.removedCounters()), SequenceEffect.of(
        new SacrificeSelfEffect(),
        new PutCountersEffect(Subjects.attachedCreature(), CounterType.PLUS_ONE_PLUS_ONE, 1),
        new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature(), Duration.PERMANENT)))
```
  Check this with a test. After the Aura is sacrificed, `SubjectResolutionService.attachedId` falls back to the entry's source snapshot (`permanentAttachment(snapshot)`). The fused handler instead saves `enchantedId` before the sacrifice and swaps the entry's target.
- **Behavior difference:** the fused handler calls `setCounterCount` itself. The composition goes through the shared removal path (oil, LAST_REMOVED and REMOVED events), which is more correct.

### TargetPlayerSacrificesAttackingCreatureThenCreateTokensEqualToToughnessEffect: fold-ready
- **Card:** Entrapment Maneuver (PIP 160 and reprints). "Target player sacrifices an attacking creature of their choice. You create X 1/1 white Soldier creature tokens, where X is that creature's toughness."
```java
target(...).addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
        new PermanentIsCreaturePredicate(), new PermanentIsAttackingPredicate())), Subjects.targetPlayer()));
addSpellEffect(CreateTokenEffect.whiteSoldier(AmountThisWay.sacrificedToughness()));
```

### TargetPlayerSacrificesCreatureOrControllerCreatesTokenEffect: dead
- No card builds it. Wasitora only imports it. The record, its handler and (if no other user) `PermanentChoiceContext.EachOpponentCreatesTokenUnlessSacrificesCreature`, with its dispatch in `PermanentChoiceBattlefieldHandlerService`, can be deleted.

### TargetPlayerSacrificesCreatureOrCreatesTokenEffect: fold-ready
- **Card:** Wasitora, Nekoru Queen (SLD 2253, 2X2 293, C17 49). "Whenever Wasitora deals combat damage to a player, that player sacrifices a creature of their choice. If the player can't, you create a 3/3 black, red, and green Cat Dragon creature token with flying."
```java
addTrigger(Triggers.dealsCombatDamageToPlayer(),
        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.triggeringPlayer()),
        new ConditionalEffect(new NotCondition(HappenedThisWay.sacrificed()), catDragon));
```
  This is the documented "if you can't" pattern. The trigger declares no target, which the record's Javadoc confirms.

### TargetPlayerSacrificesCreatureThenCreateTokensIfSubtypeEffect: fold-ready
- **Card:** Warren Weirding (MOR 82, MMA 104). "Target player sacrifices a creature of their choice. If a Goblin is sacrificed this way, that player creates two 1/1 black Goblin Rogue creature tokens, and those tokens gain haste until end of turn."
```java
target(...).addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayer()));
addSpellEffect(new ConditionalEffect(HappenedThisWay.toA(StepKind.SACRIFICE, new PermanentHasSubtypePredicate(CardSubtype.GOBLIN)),
        goblinRogues.forController(Subjects.targetPlayerDeclaredElsewhere())));
```
  `toA` judges the departure snapshot, which keeps its layered subtypes, so a changeling counts.

### TargetPlayerSacrificesCreatureThenCreateTokensIfToughnessAtLeastEffect: fold-ready
- **Card:** The Wilds (MOC 71). "Whenever chaos ensues, target player sacrifices a creature of their choice. If they do, you create a Food token. You create two Food tokens instead if the sacrificed creature's toughness was 4 or greater."
```java
.addTrigger(Triggers.chaosEnsues(),
        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayer()),
        new ConditionalEffect(HappenedThisWay.sacrificed(), food.withAmount(new Min(List.of(new Fixed(2),
                new Max(List.of(new Fixed(1), new Sum(List.of(AmountThisWay.sacrificedToughness(), new Fixed(-2))))))))))
```
  This reads the step's exact last-known toughness. I avoided `toA(SACRIFICE, PermanentToughnessAtLeastPredicate(4))` because it runs `getEffectiveToughness` again on an off-battlefield snapshot, and anthem bonuses would no longer apply. Optional gap: a condition comparing a `DynamicAmount` to N would read better than the Min/Max/Sum arithmetic.

### TargetPlayerSacrificesCreatureThenDrawsPowerEffect: fold-ready
- **Card:** Twisted Justice (RAV 237). "Target player sacrifices a creature of their choice. You draw cards equal to that creature's power."
```java
target(...).addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.targetPlayer()));
addSpellEffect(new DrawCardEffect(AmountThisWay.sacrificedPower(), Subjects.you()));
```
  This is the same shape as Tribute to Hunger.

### TargetPlayerSacrificesNontokenCreatureThenConjuresDuplicateEffect: fold-ready
- **Card:** Grave Choice (HBG 43). "Target opponent sacrifices a nontoken creature. If that creature had mana value 2 or less, conjure a duplicate of it into your hand. That duplicate perpetually gains 'You may spend mana as though it were mana of any color to cast this spell.'"
```java
target(opponent).addSpellEffect(new SacrificePermanentsEffect(1, nontokenCreature, Subjects.targetPlayer()));
addSpellEffect(new ConditionalEffect(HappenedThisWay.toA(StepKind.SACRIFICE, new PermanentMaxManaValuePredicate(2)),
        ConjureCardsEffect.duplicateOf(Subjects.departedThisWay(StepKind.SACRIFICE), ConjureDestination.intoHand())));
addSpellEffect(new PerpetuallyGrantAnyColorManaToCastEffect(Subjects.cardsThisWay(StepKind.CONJURE)));
```
- **Card:** Soul Servitude (YNEO 16). "Target player sacrifices a nontoken creature. When they do, you may discard a card. If you do, conjure a duplicate of the sacrificed creature into your hand. It perpetually gains ..."
```java
target(anyPlayer).addSpellEffect(new SacrificePermanentsEffect(1, nontokenCreature, Subjects.targetPlayer()));
addSpellEffect(new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(new MayEffect(
        SequenceEffect.of(new DiscardEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.discarded(), ConjureCardsEffect.duplicateOf(
                        Subjects.departedThisWay(StepKind.SACRIFICE), ConjureDestination.intoHand())),
                new PerpetuallyGrantAnyColorManaToCastEffect(Subjects.cardsThisWay(StepKind.CONJURE))),
        "Discard a card to conjure a duplicate of the sacrificed creature?"))));
```
  `QueueReflexiveAbilityEffectHandler` line 70 calls `carryResolutionResultsFrom`, so the reflexive ability reads `departedThisWay(SACRIFICE)` (CR 603.12 handling as documented on `StackEntry`).
- **Behavior difference:** the fused handler copies the printed card. `duplicateOf` uses last-known copiable values, and a face-down permanent becomes a nameless 2/2 (CR 708.2a).

### TargetPlayerSacrificesPermanentThenDealsManaValueDamageEffect: fold-ready
- **Card:** Hit // Run (DIS 152), Hit half. "Target player sacrifices an artifact or creature of their choice. Hit deals damage to that player equal to that permanent's mana value."
```java
new ChooseOneEffect.ChooseOneOption("Hit — ...", List.of(
        new SacrificePermanentsEffect(1, artifactOrCreature, Subjects.targetPlayer()),
        DealDamageEffect.to(Subjects.targetPlayerDeclaredElsewhere(), AmountThisWay.sacrificedManaValue())),
        anyPlayer).withManaCost("{1}{B}{R}")
```
- **Behavior difference:** the fused handler uses `getCard().getManaValue()`, the printed value. The step uses `getPermanentManaValue`, which gives 0 for a face-down permanent, and that is the correct one. Zero damage deals nothing. The fused record declared a harmful target while `SacrificePermanentsEffect` declares a benign one; the card's `PlayerPredicateTargetFilter` keeps the target legal either way, but check the AI's targeting.

## Entry 16 re-triage, batch D (mill fusions + two discard-hand)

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

- **G1. Count of matching milled cards.** `AmountThisWay` constructor (`AmountThisWay.java:133-135`) throws for
  `kind == MILL && stat == AMOUNT && cardFilter != null`; the evaluator's `cardFilter` branch
  (`AmountEvaluationService.amountThisWay`, ~l.1214) already counts 1 per matching card. Relax the check and add
  `AmountThisWay.milledCards(CardPredicate)`. Needed by Song of Blood, Necron Monolith, Gorging Vulture, Dune Chanter,
  Liliana's Indignation.
- **G1b. "Put into your graveyard this way".** Song of Blood and Liliana's Indignation count only cards put into the
  graveyard; `milledCards` reads cards anywhere (`findCardById`), so a Leyline-exiled creature would count. Needs a
  graveyard-only flavour (e.g. a flag that keeps cards found in a graveyard). Today: Indignation's fused handler counts
  exiled ones too (wrong); Song of Blood's uses `resolveMillPlayer` (graveyard only, right).
- **G2. DISCARD step of `DiscardHandEffect`.** `DiscardHandEffectHandler.resolve` (l.54) never calls
  `entry.recordStep(StepKind.DISCARD, StepOutcome.NONE)`; `GameData.addToDiscardStep` (l.6977) adds only to an open
  DISCARD step, so `AmountThisWay(DISCARD)` reads 0. Add the `recordStep` at the top of `resolve` (both branches).
  Confirmed.
- **G3. Split-card half in `CardMaxManaValueXPredicate`.** `PredicateEvaluationService` (~l.1177) compares
  `card.getManaValue()` (combined for a split card) with X; the fused Summons handler uses
  `getSmallestSpellManaValue()`. CR 709.3a: "Only the chosen half is evaluated to see if it can be cast." Needed so
  Fire // Ice is offered with X = 2.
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

### DefendingPlayerDiscardsHandThenDrawsThatManyEffect: fold-ready (G2)

- Users: Robber Fly (MMQ 209). Oracle: "Whenever this creature becomes blocked, defending player discards all the cards
  in their hand, then draws that many cards."
- `addTrigger(Triggers.becomesBlocked(), SequenceEffect.of(new DiscardHandEffect(Subjects.defendingPlayer()), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD), Subjects.defendingPlayer())));`
- `Subjects.defendingPlayer()` resolves from `getDefendingPlayerId()` or the attacked target (`SubjectResolutionService` l.2560), as the fused handler does.
- Differences: the composition opens and closes one discard event (the fused handler omits `begin/finishDiscardEvent`,
  so "one or more cards discarded" watchers see nothing), and it respects Tamiyo (discard 0, draw 0) and
  discard-to-battlefield cards (still discarded, still counted). Composition correct.

### MillActivePlayerAndCreateTokensByManaValueEffect: fold-ready

- Users: Infernal Genesis (PCY 68). Oracle: "...that player mills a card. Then they create X 1/1 black Minion creature
  tokens, where X is the milled card's mana value." Ruling: a land creates no tokens.
- `SequenceEffect.of(new MillEffect(1, Subjects.activePlayer()), new CreateTokenEffect("Minion", 1, 1, CardColor.BLACK, List.of(CardSubtype.MINION), Set.of(), Set.of()).withAmount(AmountThisWay.milledManaValue()).forController(Subjects.activePlayer()))`
- Same as today, a Leyline-exiled card included (CR 701.17c).

### MillAndRegisterDelayedAttackerBoostEffect: fold-ready (G1, G1b)

- Users: Song of Blood (VIS 94). Oracle: "Mill four cards. Whenever a creature attacks this turn, it gets +1/+0 until end
  of turn for each creature card put into your graveyard this way." Ruling: a creature attacking twice gets it each time.
- `addSpellEffect(new MillEffect(4, Subjects.you())); addSpellEffect(new NoteAmountEffect(AmountThisWay.milledCards(creature)/*graveyard-only*/)); addSpellEffect(new RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(Triggers.creatureAttacks(), BoostEffect.target(AmountThisWay.noted(), new Fixed(0)))));`
- `RegisterGlobalTriggeredAbilityEffectHandler` l.57 applies `keepingNotedAmount`, so the number is fixed at resolution (CR 603.7a style).

### MillAndTransformIfTypesEffect: fold-ready

- Users: Aberrant Researcher (SOI 49, INR 52/454). Oracle: "...mill a card. If an instant or sorcery card was milled this
  way, transform this creature." Ruling: it transforms even if a replacement sent the card elsewhere.
- `SequenceEffect.of(new MillEffect(1, Subjects.you()), new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, new CardAnyOfPredicate(List.of(new CardTypePredicate(INSTANT), new CardTypePredicate(SORCERY)))), new TransformSelfEffect()))`
- The MILL record holds a card exiled instead (public zone). Into a hidden zone it is not recorded; the fused handler
  (`resolveMillPlayerAndReturnAllMilledCards`) would count that one. That is a far edge case.

### MillControllerAndCreateTokensByMilledCardTypeEffect: fold-ready

- Users: Old Rutstein (VOW 244, DBL 511), ETB and upkeep. Oracle: three "If a [land | creature | noncreature, nonland]
  card is milled this way, create ..." sentences.
- `SequenceEffect.of(new MillEffect(1, you()), new ConditionalEffect(toACard(MILL, land), CreateTokenEffect.ofTreasureToken(1)), new ConditionalEffect(toACard(MILL, creature), insect), new ConditionalEffect(toACard(MILL, new CardAllOfPredicate(List.of(new CardNotPredicate(creature), new CardNotPredicate(land)))), CreateTokenEffect.ofBloodToken(1)))`
- CREATE_TOKEN steps don't replace MILL, so each condition reads the same mill. Same as today (the handler inserted the same three effects).

### MillControllerAndCreateTokensForMilledCreaturesEffect: fold-ready (G1)

- Users: Necron Monolith (40K 161). Oracle: "...mill three cards. For each creature card milled this way, create a 2/2
  black Necron Warrior artifact creature token."
- `SequenceEffect.of(new MillEffect(3, you()), warriorToken.withAmount(AmountThisWay.milledCards(new CardTypePredicate(CREATURE))))`

### MillControllerAndMayCastMilledSpellEffect: fold-ready (G3)

- Users: Summons of Saruman (LTC 70/150/480). Oracle: "Amass Orcs X. Mill X cards. You may cast an instant or sorcery
  spell with mana value X or less from among them without paying its mana cost." Rulings: cast during resolution; X of
  the cast spell is 0.
- `addSpellEffect(new AmassGoblinsEffect(new XValue(), ORC)); addSpellEffect(new MillEffect(new XValue(), you())); addSpellEffect(CastCardFromGraveyardEffect.of(Subjects.cardsThisWay(StepKind.MILL, new CardAllOfPredicate(List.of(instantOrSorcery, new CardMaxManaValueXPredicate())))).withoutPayingItsManaCost());`
- `cardMatches` passes the entry's X (`SubjectResolutionService` l.1238). `offerNamedCards` puts several offers in one choice
  group, so only one can be cast.
- Differences: today each eligible card gets its own `PendingMayAbility`, so the player can cast several. Oracle says one,
  so the composition is correct. With G3 left unfixed, split cards would regress.

### MillControllerAndMayPlayFromGraveyardThisTurnEffect: fold-ready

- Users: Ark of Hunger (SOS 173/344), Tablet of Discovery (SOS 132). Oracle: "Mill a card. You may play that card this
  turn." Ark ruling: "If more than one card is milled ... (Bruvac) you may play any of the milled cards that turn."
- `SequenceEffect.of(new MillEffect(1, you()), AllowCastTargetCardFromGraveyardThisTurnEffect.of(Subjects.cardsThisWay(StepKind.MILL), false))`.
  The handler grants `GraveyardCardPlayGrant`, which covers lands, the same grant as today.
- Differences: today only `deck.getFirst()` gets the grant, which contradicts the ruling. The composition grants every
  milled card. Neither version grants a card that Leyline exiled; CR 701.17c would let "that card" be found in exile.
  That is a small leftover, the same as today.

### MillControllerAndMayPutMilledLandsOntoBattlefieldEffect: fold-ready

- Users: Rampant Frogantua (M3C 66/118). Oracle: "...you may mill that many cards. Put any number of land cards from
  among them onto the battlefield tapped."
- `addTrigger(dealsCombatDamageToPlayer(), SequenceEffect.of(new MayEffect(new MillEffect(new EventValue(), you()), "Mill that many cards?"), ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL, land), Integer.MAX_VALUE, "land cards milled this way"), new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).enteringTapped().underControlOf(you())))`
- Today the handler mills and then reruns itself after the prompt, the forbidden shape. The composition also finds lands
  in exile (CR 701.17c); today only graveyard lands are offered.

### MillControllerAndMayPutMilledSagaAndLandOntoBattlefieldEffect: fold-ready

- Users: Eivor, Wolf-Kissed (ACR 54). Oracle: "...you mill that many cards. You may put a Saga card and/or a land card
  from among them onto the battlefield."
- `SequenceEffect.of(new MillEffect(new EventValue(), you()), ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.MILL), new Each(new CardSubtypePredicate(SAGA), "a Saga card"), new Each(land, "a land card")), new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).underControlOf(you()))`
- Removes the bespoke `milledSagaAndLandReturn` rerun state. Both choices enter together, as today.

### MillControllerAndPutMilledCardOntoBattlefieldEffect: fold-ready

- Users: Fetch Quest (WOE 164 adventure), Mole Module (TMC 40).
- Fetch Quest: "Mill seven cards. Then put a creature, enchantment, or land card from among the milled cards onto the battlefield."
  `SequenceEffect.of(new MillEffect(7, you()), ChooseCardEffect.oneOf(Subjects.cardsThisWay(MILL, creatureEnchantmentOrLand), "..."), new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(CHOOSE)).underControlOf(you()))`
- Mole Module: "...mill four cards. You may put a permanent card from among them onto the battlefield."
  `MillEffect(4, you())`, `ChooseCardEffect.upTo(cardsThisWay(MILL, new CardIsPermanentPredicate()), 1, ...)`, same put.

### MillControllerAndPutMilledCreatureOntoBattlefieldEffect: fold-ready

- Users: Bind to Life (prepare spell of Vastlands Scavenger, SOS 166). Oracle: "Mill seven cards. Then put a creature card
  from among them onto the battlefield."
- `SequenceEffect.of(new MillEffect(7, you()), ChooseCardEffect.oneOf(cardsThisWay(MILL, creature), "a creature card milled this way"), new PutCardsOntoBattlefieldEffect(cardsThisWay(CHOOSE)).underControlOf(you()))`.
  Same as today, exiled ones included.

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

### MillControllerAndTemporarilyReanimateMilledCreaturesEffect: fold-ready

- Users: Random Encounter (FIN 150). Oracle: "Shuffle your library, then mill four cards. Put each creature card milled this
  way onto the battlefield. They gain haste. At the beginning of the next end step, return those creatures to their
  owner's hand."
- `addSpellEffect(new ShuffleLibraryEffect(false)); addSpellEffect(new MillEffect(4, you())); addSpellEffect(new PutCardsOntoBattlefieldEffect(cardsThisWay(MILL, creature)).underControlOf(you())); addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.thisWay(StepKind.RETURN), Duration.UNTIL_END_OF_TURN)); addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY), new ReturnToHandEffect(Subjects.triggeringAll())));`
- PutCardsOntoBattlefield records RETURN with the permanents (StepKind Javadoc). The delayed ability binds them (CR 603.7c).
  The composition also reanimates exiled milled creatures (CR 701.17c); today only graveyard ones.

### MillControllerThenIfConditionEffect: fold-ready

- Users: Sigil of Myrkul (HBG 168). Oracle: "...mill a card. When you do, if there are four or more creature cards in your
  graveyard, put a +1/+1 counter on target creature you control and it gains deathtouch until end of turn." Ruling: the
  target is chosen for the reflexive ability.
- `SequenceEffect.of(new MillEffect(1, you()), new ConditionalEffect(new HappenedThisWay(StepKind.MILL), new ConditionalEffect(threshold, new QueueReflexiveAbilityEffect(new ConditionalEffect(threshold, counterAndDeathtouch)))))`.
  The outer threshold check matches the trigger timing of an intervening if, and the inner one rechecks on resolution,
  as today.

### MillControllerThenIfMilledEffect: fold-ready (G1, G1b for three cards)

- Users and compositions (all `MillEffect(n, Subjects.you())` first):
  - Saprazzan Breaker (MMQ 98) "If a land card was milled this way, this creature can't be blocked this turn":
    `ConditionalEffect(toACard(MILL, land), MakeCreatureUnblockableEffect.self())`.
  - Renegade Reaper (KHM 386) "If at least one Angel card is milled this way, you gain 4 life": `toACard(MILL, Angel)` + `GainLifeEffect(4)`.
  - Loafing Giant (INV 153): `toACard(MILL, land)` + `PreventDamageEffect.allCombatBySelf()`.
  - Liliana, Untouched by Death (M19 106) +1: `toACard(MILL, Zombie)` + `SequenceEffect.of(LoseLife 2 each opponent, GainLife 2)`.
  - Lorehold Excavation (STX 200) "...you gain 1 life. Otherwise, ... 1 damage to each opponent": two conditionals,
    `toACard(MILL, land)` and `new NotCondition(toACard(MILL, land))`. An empty library goes to "otherwise", as today.
  - Wick's Patrol (BLB 121) "mill three cards. When you do, target creature ... -X/-X". Ruling: two or fewer cards milled
    means no reflexive trigger. Use `ConditionalEffect(HappenedThisWay.atLeast(MILL, 3), new QueueReflexiveAbilityEffect(BoostEffect.target(...)))`,
    the Yathan Roadwatcher shape.
  - Gorging Vulture (M20 102) / Dune Chanter (OTC 31) "gain 1 life for each creature / land card milled this way":
    `GainLifeEffect(AmountThisWay.milledCards(f))`, needs G1.
  - Liliana's Indignation (SOI 120) "loses 2 life for each creature card put into your graveyard this way":
    `LoseLifeEffect(new Scaled(milledCards(creature, graveyard-only), 2), targetPlayer())`, needs G1 + G1b. Today it
    counts Leyline-exiled creatures, which is wrong.

### MillEachOpponentAndPutMilledCreaturesFaceDownAsCybermenEffect: fold-ready

- Users: The Cyber-Controller (WHO 119/405/724/996). Oracle: "...each opponent mills X cards. Put all creature cards milled
  this way onto the battlefield face down under your control. They're 2/2 Cyberman artifact creatures."
- `SequenceEffect.of(new MillEffect(new XValue(), Subjects.eachOpponent()), new PutCardsOntoBattlefieldEffect(cardsThisWay(MILL, creature)).underControlOf(you()).faceDown(2, 2, Set.of(ARTIFACT, CREATURE), Set.of(CYBERMAN)))`
- Differences: `MillEffect` mills all opponents as one event (CR 101.4), where today they mill one after another. Exiled
  milled creatures are included (CR 701.17c). Should be checked during the fold: the stolen-creature tracking that the
  fused handler does by hand (`trackStolenCreature`) must be what `PutCardsOntoBattlefieldEffect` does for
  another owner's card.

### MillEachOpponentThenIfMilledEffect: fold-ready

- Users: Saruman of Many Colors (HOC 35/75). Oracle: "...each opponent mills two cards. When one or more cards are milled this
  way, exile target ... card with equal or lesser mana value than that spell ... Copy ... You may cast the copy ..."
- `SequenceEffect.of(new MillEffect(2, Subjects.eachOpponent()), new ConditionalEffect(new HappenedThisWay(StepKind.MILL), new QueueReflexiveAbilityEffect(SequenceEffect.of(ExileGraveyardCardsEffect.oneTargetFromOpponentGraveyard(...), CopyImprintedCardAndMayCastCopyEffect.of(cardsThisWay(EXILE))))))`
- `MillEffect` doesn't touch the event value, so `CardManaValueAtMostEventValuePredicate` still reads the spell's mana value.
  The opponents mill as one event (CR 101.4).

## Entry 16 re-triage, batch E (mill, counter, put-into-library, surveil, tap)

These are the pieces checked in code. `MillEffectHandler` never prompts and records MILL (graveyard plus replacement-exile cards, `MillEffectHandler.java:91`). `PutCountersEffect` records PUT_COUNTERS. `RemoveCountersEffect` records REMOVE_COUNTERS; with ANY it records NONE first, then a mode choice, then the kind-specific removal records. `TapPermanentsEffect` records TAP, opening with NONE, and doesn't count a permanent that was already tapped. `ChoosePermanentsEffect` and `ChooseCardEffect` record CHOOSE. The stated causes ("has no StepKind", "not an earlier step") are gone for all 19 classes. The 3 still blocked are each missing a condition or a delayed-trigger shape.

---

### MillEachPlayerAndCreateTokensForMilledCreaturesEffect — fold-ready (gap)
- Users: Dread Summons (C15 20; NCC 249, MIC 113, DRC 90, CMA 56).
- Oracle: "Each player mills X cards. For each creature card put into a graveyard this way, you create a tapped 2/2 black Zombie creature token."
- Composition:
  ```java
  addSpellEffect(new MillEffect(new XValue(), Subjects.eachPlayer()));
  addSpellEffect(tappedZombie.withAmount(AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE))));
  ```
- Gap: there is no amount for "number of milled cards matching a filter". The `AmountThisWay` compact constructor (`AmountThisWay.java:134`) allows a cardFilter on MILL only with MANA_VALUE. The evaluator (`AmountEvaluationService.java:1214`) already counts filtered ids generically, but it uses `findCardById` (any zone). The fix: allow MILL+AMOUNT+cardFilter, add a factory, and count only cards now in a graveyard. The ruling says a creature card that a replacement sent elsewhere doesn't count.
- Diff vs today: the fused handler mills player by player, so it creates one mill event per player. `MillEffect(eachPlayer())` mills everyone at once, as one event, which is correct.

### MillEachPlayerAndExileUpToTwoCreaturesCreateTokenWithTotalPowerEffect — fold-ready (gaps)
- Users: Stitcher Geralf (C14 17; CMM 121/496, MIC 104).
- Oracle: "{2}{U}, {T}: Each player mills three cards. Exile up to two creature cards put into graveyards this way. Create an X/X blue Zombie creature token, where X is the total power of the cards exiled this way."
- Composition (ability effects):
  ```java
  new MillEffect(3, Subjects.eachPlayer()),
  ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)), 2,
          "up to two creature cards put into graveyards this way"),
  ExileGraveyardCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
  new CreateTokenEffect(<Zombie, blue>, power AmountThisWay.exiledPower(), toughness AmountThisWay.exiledPower())
  ```
  This follows the Wrenn and Realmbreaker pattern (`ChooseCardEffect.upTo(cardsThisWay(MILL, ..))`). `ChooseCardEffect` re-resolves itself per answer and records CHOOSE.
- Gap 1: `cardsThisWay(MILL)` also names milled cards that a replacement exiled (`SubjectResolutionService.cardsThisWay`, around line 833). The choice could therefore offer them, and `ExileGraveyardCardsEffect` then skips them (it exiles from the graveyard only, line 117). The ruling says those cards aren't there to be exiled and X is 0. Add a graveyard-only form of the MILL card subject.
- Gap 2: `AmountThisWay.exiledPower()` reads a graveyard-exiled card's power as recorded in the graveyard. The fused handler reads it in exile. CR 608.2h: "uses the current information of that object if it's in the public zone it was expected to be in", and the effect just moved it to exile. So the in-exile reading is correct. This only differs for characteristic-defining power (Mortivore).
- Diff: the fused handler mills sequentially; `MillEffect` mills as one event, which is correct.

### MillTargetPlayerAndBoostSelfByManaValueEffect — fold-ready
- Users: Mindshrieker (ISD 67).
- Oracle: "{2}: Target player mills a card. This creature gets +X/+X until end of turn, where X is the milled card's mana value."
- Composition:
  ```java
  List.of(new MillEffect(1, Subjects.targetPlayer()),
          BoostEffect.self(AmountThisWay.milledManaValue(), AmountThisWay.milledManaValue()))
  ```
  O-Kagachi already uses `BoostEffect.self(AmountThisWay..)`.
- Diff: the fused handler totals every milled card, including ones moved to a hidden zone. `milledManaValue` counts only public-zone cards (CR 701.17c), which is correct. It also logs a +0/+0 boost where the fused handler skips it; that is harmless.

### MillTargetPlayerAndDrawIfTypeMilledEffect — fold-ready
- Users: Anowon, the Ruin Thief (SLD 1568).
- Oracle: "...that player mills a card for each 1 damage dealt to them. If the player mills at least one creature card this way, you draw a card."
- Composition:
  ```java
  SequenceEffect.of(new MillEffect(new EventValue(), Subjects.targetPlayer()),
          new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)),
                  new DrawCardEffect()))
  ```
  This keeps the trigger's player as today.
- Diff: the target spec goes from harmful to benign (an AI hint only). For a target player, `MillEffect` evaluates the amount per milling player, and it still reads the entry's EventValue.

### MillTargetPlayerAndDrawPerTypeMilledEffect — fold-ready (gap)
- Users: Coerced Confession (GTC 217), Patient Rebuilding (M19 67).
- Oracle: "Target player mills four cards. You draw a card for each creature card put into their graveyard this way." / "...target opponent mills three cards, then you draw a card for each land card put into their graveyard this way."
- Composition:
  ```java
  new MillEffect(4, Subjects.targetPlayer()) + new DrawCardEffect(AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE)))
  new MillEffect(3, Subjects.targetPlayer()) + new DrawCardEffect(AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.LAND)))
  ```
- Gap: the same graveyard-only "count milled cards matching a filter" amount as Dread Summons. Today's fused handler counts graveyard cards only (`resolveMillPlayer`), which is right.

### MillTargetPlayerAndMayCastMilledSpellEffect — fold-ready (gap)
- Users: Jace's Mindseeker (M14 61).
- Oracle: "When this creature enters, target opponent mills five cards. You may cast an instant or sorcery spell from among them without paying its mana cost."
- Composition:
  ```java
  SequenceEffect.of(new MillEffect(5, Subjects.targetPlayer()),
          CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.MILL, CardPredicateUtils.instantOrSorcery())))
  ```
- Rulings: "from among them" means the five milled cards. If a replacement put them in exile instead (Rest in Peace), you can cast one from exile. `cardsThisWay(MILL)` finds both zones. The graveyard path offers each card with a "may" in one choice group of 1; the exile path uses the capstone choice.
- Gap: `CastCardsWithoutPayingManaCostEffectHandler.java:70` throws `IllegalStateException` when the named cards are split between graveyard and exile. That happens when a replacement applies to only some of them. The fused handler handles a mixed split; the handler needs a mixed path, or one round over both zones.

### MillTargetPlayerAndMayCastSpellFromGraveyardEffect — fold-ready
- Users: Sorcerous Squall (LTC 504).
- Oracle: "Target opponent mills nine cards, then you may cast an instant or sorcery spell from that player's graveyard without paying its mana cost. If that spell would be put into a graveyard, exile it instead."
- Composition:
  ```java
  addSpellEffect(new MillEffect(9, Subjects.targetPlayer()));
  addSpellEffect(CastCardFromGraveyardEffect.of(Subjects.cardsInGraveyards(Subjects.targetPlayerDeclaredElsewhere(),
          CardPredicateUtils.instantOrSorcery())).withoutPayingItsManaCost().exilingInsteadOfGraveyard());
  ```
  This uses the card's existing opponent target filter. The cards are offered as one choice group; accepting one withdraws the rest. Today's fused handler behaves the same way.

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
