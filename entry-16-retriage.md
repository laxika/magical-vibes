# Entry 16 re-triage R1: per-card compositions

Re-triage R1 (ledger step `entry 16 R1` in `scripts/effect-audit-ledger.csv`) re-read 102 records; fold runs F1 to F5
folded every one it found composable. What is left here are the notes on the re-triaged records that stayed blocked: their
cards, Oracle text, the composition each would have, the missing part and how it would differ from today's handler. Each
belongs to its cause in `refactors-to-do.md` entry 16; read it when a run takes that cause.
Line numbers are as of 2026-11-29 (`286bf2acb31`) and drift; check the code before relying on one.
Delete a record's subsection once it is folded, and this file with the last one.

## Entry 16 re-triage, batch A (discard fusions; F3 folded the rest, the blocked ones remain)

CR checked with `get_rule`: 118.12 (a "[do X]. If you do" or "you may [do X]. If you do" action is a cost paid on resolution, mandatory or not), 118.12a ("unless" = "may [other]. If they don't"), 118.3 (a cost can't be paid in part), 101.4, 603.12, 608.2h.

### DiscardUnlessReturnedLandHadNonbasicLandTypeEffect — blocked-other
Wonderscape Sage M3C 49: "Draw a card. Then discard a card unless that land had a nonbasic land type." The rulings say to use the land's last-known subtypes. This "unless" is a condition, not a payment. The discard is plain `DiscardEffect(1, you())`. What's missing is a Condition over the cost-returned permanent's last-known card (`sourcePermanentSnapshot.getChosenCard()`, set by `ReturnPermanentToHandCost.withReturnedCardTracked()`) together with a "has a nonbasic land type" predicate. Only this one card needs it. Entry 16 C96 built `PermanentMatches(PermanentSubject, PermanentPredicate)`, which judges a departed permanent as it last existed; what is still missing is `paidAsCost()` naming the permanent a return-to-hand cost returned, with its land types as it last existed on the battlefield (Omo's everything counter, a copied Urza's Cave: the rulings), and the predicate.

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

- **G4. Target-only player declaration**: built as `DeclareTargetEffect` (entry 16 C19); Oath of Scholars and Oath of Druids folded onto it in C22.
- **G5. Simultaneous zone-change sequence**: built in entry 16 C86 (`SequenceEffect.simultaneous` steps are one rules-event
  batch); Avatar Destiny folded onto it.
