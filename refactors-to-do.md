# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 1. Unify library-search bookkeeping behind one choke point

**Status:** open · **Found:** 2026-10-10, while fixing the Druid of the Emerald Grove hang

**Problem.** `LibrarySearchTriggerHelper.recordSearchAndQueueTriggers` (records the search in
`playersWhoSearchedLibraryThisTurn` and queues "whenever ... searches a library" triggers) is
called from ~37 sites across ~24 engine files. The class Javadoc claims a "unified library-search
choke point", but there isn't one: the shared `LibrarySearchSupport` flow handles the normal case,
while many handlers have early exits (empty library, no matching cards, search prevented, "up to
X" with X = 0) and bespoke per-card handlers (Intuition, Transmute, Emergent Ultimatum, Turtles
Forever, ...) that must each remember to record the search, fire triggers, and shuffle.

**Why it matters.**
- Missed bookkeeping on any exit path silently breaks search-trigger cards and "searched this
  turn" conditions. Concrete example: `SearchLibraryForUpToTwoBasicLandsThenRollD20EffectHandler`'s
  no-match branch logged "Library is shuffled" but never recorded the search, fired triggers, or
  shuffled (and its stale-index insert caused an infinite loop).
- Double-firing is possible if a handler calls the helper and then also enters the shared flow.
- The shuffle that accompanies a search is coupled just as loosely.

**Proposed direction.** One entry point (e.g. in `LibrarySearchSupport`) that owns the whole
search lifecycle and always performs record + triggers + shuffle regardless of outcome (cards
found, none found, empty library, X = 0). Handlers supply only the candidate filter and what to
do with the chosen cards; no handler returns before reaching it. Prevention ("can't search")
is handled in the same place. `recordSearchAndQueueTriggers` becomes private to that service.

**Prompt to start it:**

```
Refactor library-search bookkeeping into a single choke point (see refactors-to-do.md, entry 1).
Today LibrarySearchTriggerHelper.recordSearchAndQueueTriggers is called from ~37 sites; many
search handlers have early exits (empty library, no matches, search prevented, X = 0) or are
bespoke per-card handlers that each have to remember to record the search, queue search
triggers, and shuffle.

1. Inventory every caller of recordSearchAndQueueTriggers and every LibraryShuffleHelper.shuffleLibrary
   call tied to a search; classify each path (normal choice, no match, empty library, prevented,
   bespoke card handler). Also find search handlers that never call it (missed-trigger bugs) and
   paths that could call it twice (double-trigger bugs). Write the inventory to a scratchpad file.
2. Design one entry point in LibrarySearchSupport that owns the lifecycle (prevention check,
   record + triggers, shuffle) for every outcome, and route all handlers through it. Make the
   helper method private/internal afterwards. Read agent-docs/ARCHITECTURE.md first.
3. Rules accuracy first: verify via the rules MCP how searching a library, failing to find, and
   shuffling work before citing any CR number; check official rulings for cards like Aven
   Mindcensor, Stranglehold, Ob Nixilis Unshackled, Archive Trap, and "up to X" with X = 0.
4. Add or extend tests for every outcome path (found / none found / empty library / prevented /
   X = 0) including opponent-search triggers, and list every engine file changed.
Do not run the full test suite; ask me to run it. Don't commit until I say so.
```

---

## 3. Small cleanups left by the D-card test fixes

**Status:** open · **Found:** 2026-10-10

- Discord, Lord of Disharmony's copy ability is now queued in `SpellCastingService`; the old
  collector path for it is dead code — remove it.
- Driftgloom Coyote added a narrow last-known-power special case in
  `EffectResolutionService.isConditionMet`; replace it with a general last-known-information
  aware `TargetPermanentMatches` evaluation.
- `SourceBecomesSubtypeUntilEndOfTurnEffect` Javadoc still says it sets
  `transientCreatureTypeOverride` (it uses a floating `GrantSubtype`).
- Soulbond code cites "CR 702.94" in several files (CreatureControlService, SoulbondSupport,
  ConditionEvaluationService); soulbond is 702.95 — re-verify and fix.
- About 12 cards create Mutagen tokens with `List.of()` subtypes instead of `CardSubtype.MUTAGEN`.
- `TurnCleanupService` still reads raw card STATIC effects in several places, so permanents that
  lost their abilities are still honoured there.

**Prompt to start it:**

```
Do the small cleanups in refactors-to-do.md, entry 3. Verify every CR number with the rules MCP
before writing it. Run only the affected card test classes (ask me for anything broader).
Don't commit until I say so.
```

---

## 4. Delayed step abilities judge `lastsWhile` only as a step begins

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** A `TemporaryGlobalTriggeredAbility` made with `atEveryStep(...)` and a `lastsWhile` condition
(`CardsStillInZone`, `SourceRemainsTapped`; Ertai's Meddling) is checked only in
`RulesEventPipeline.putStepAbility`, when its step begins. Between steps the ability stays in
`GameData.temporaryGlobalTriggeredAbilities` after its condition stopped holding.

**Why it matters.** Nothing triggers it in between today, but any reader that lists delayed abilities (a "has a
boon"-style count, a view, a non-step family matching it) sees an ability that has already ended.

**Proposed direction.** End it where the state changes, as `DurationClock` does for `Duration.AsLongAs` (the card
leaving its zone, CR 400.7; the source untapping), or have the clock own `lastsWhile` too.

**Prompt to start it:**

```
Do refactors-to-do.md entry 4: make a TemporaryGlobalTriggeredAbility's lastsWhile end the ability as its
condition stops holding (card leaves the zone, source untaps or leaves), not only when RulesEventPipeline.putStepAbility
judges it as a step begins. Read agent-docs/ARCHITECTURE.md and agent-docs/architecture/triggers.md (grep
"lastsWhile"). Add tests (Ertai's Meddling's card leaving exile mid-turn). Verify CR numbers with the rules MCP.
Don't commit until I say so.
```

---

## 5. State-based actions poll for counter removal

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** `StateBasedActionService` emits `CounterChangeEvent.ofPlayer(Kind.REMOVED, null, 0)` on every
state-based-action check (CR 704.3), whether or not a counter was removed, so the counter-removal matchers poll.

**Why it matters.** Every check builds a rules event batch and runs matchers for nothing; an ability that triggers on
"a counter is removed" can't tell which removal it saw.

**Proposed direction.** Emit one `CounterChangeEvent` per removal where the counter is removed (the counter
choke point in `PermanentCounterSupport` and the player counter paths), and drop the polling emission.

**Prompt to start it:**

```
Do refactors-to-do.md entry 5: replace the CounterChangeEvent(REMOVED) that StateBasedActionService emits on every
check with events emitted where counters are actually removed. Grep every counter-removal path first and list them;
check the counter-removal triggered abilities' tests before and after (the trigger ledger, MV_TRIGGER_LEDGER, shows
the difference). Read agent-docs/architecture/triggers.md (grep "CounterChangeEvent"). Don't commit until I say so.
```

---

## 6. The tap matcher writes turn history while matching

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** `TapTriggers` records `GameData.creatureTapCountsThisTurn` (in its tapped-permanent matcher) and
`playersWhoTappedLandForManaThisTurn` (`landTapped`) while it matches abilities, not where the tap happens.

**Why it matters.** Matching should only read (CR 603.2): history written by a matcher is skipped on a path that
doesn't reach it and depends on matcher order; "first time this turn" reads can see a count that includes the event
being matched.

**Proposed direction.** Record both at the `TapEvent` emission point (`TapUntapSupport` / the mana-tap path) before
the batch is matched; the matcher only reads them.

**Prompt to start it:**

```
Do refactors-to-do.md entry 6: move the creatureTapCountsThisTurn and playersWhoTappedLandForManaThisTurn writes out
of TapTriggers into the places that emit TapEvent, keeping the moment each is visible to "first time this turn" and
Desolation-style readers. Run the tap-trigger card tests (Desolation, Manabarbs, Don't Move, the "becomes tapped for the
first time" cards) before and after. Don't commit until I say so.
```

---

## 7. `PermanentRemovalServiceTest`'s mocks no longer reflect the engine

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** `PermanentRemovalServiceTest` (application module) mocks `DurationClock`, so the clock's `sourceLeft` /
`affectedLeft` work as a permanent leaves never runs, and its wiring leaves `layerSystemServiceProvider` null, so its
cases (the `ResolveDelayedPermanentAction` ones too) fail on HEAD.

**Why it matters.** The service test neither passes nor guards the departure behaviour; the card tests are the only
coverage.

**Proposed direction.** Rewire it with a real `DurationClock` and a provider for `LayerSystemService` (or turn the
cases that need them into harness tests), and delete the cases that only assert mock calls.

**Prompt to start it:**

```
Do refactors-to-do.md entry 7: make PermanentRemovalServiceTest pass. Run it alone first and list the failures. Give it
a real DurationClock and a LayerSystemService provider, or move the cases that depend on them to BaseCardTest-style
harness tests; stub withQueryScope to run its supplier. Don't run the full suite. Don't commit until I say so.
```

---

## 8. `scripts/duration-inventory.py` misses some duration fields

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** Its `EFFECT` field regex doesn't match names containing `WhileSource`, `TurnsRemaining` or `Revealed`, and
its docstring still counts `EffectDuration` constants (the enum is gone; `Duration` replaced it).

**Why it matters.** A new field holding a duration under such a name would be counted as neither effect nor history.

**Proposed direction.** Add the three to `EFFECT` and drop `EffectDuration` from the docstring and the constant count.

**Prompt to start it:**

```
Do refactors-to-do.md entry 8: extend scripts/duration-inventory.py's EFFECT regex with WhileSource, TurnsRemaining and
Revealed, remove its EffectDuration references, and run python3 -I scripts/duration-inventory.py --list FILE to check no
new field is flagged. Don't commit until I say so.
```

---

## 9. Pile-separation restrictions have no source name

**Status:** done 2026-11-24 (effect cleanup step 9, fold run 14b): the restrictions are now `CantAttackThisTurnEffect` and `CantBlockThisTurnEffect` steps after `SeparateIntoPilesEffect`, named by their stack entry's source · **Found:** 2026-11-19, closing the durations refactor

**Problem.** Fight or Flight's and Stand or Fall's "until end of turn" pile restrictions are floating effects recorded
with an empty source card name, because `PendingPileSeparation` carries no source card.

**Why it matters.** The game log, the views and the trigger ledger show the effect with no source.

**Proposed direction.** Add the source card (or its name) to `PendingPileSeparation` and pass it to the floating effect.

**Prompt to start it:**

```
Do refactors-to-do.md entry 9: give PendingPileSeparation its source card so the pile restrictions Fight or Flight and
Stand or Fall create name their source. Copy the new field for simulations (GameDataDeepCopyTest). Run both cards'
tests. Don't commit until I say so.
```

---

## 10. Two architecture tests fail on HEAD

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** `GameMutationBoundaryRatchetTest` (engine) flags `GameService.completeTurnFaceUpAfterCostSacrificeAnswers`,
and `CardImmutabilityArchTest` (application) fails with "failed to check any classes".

**Why it matters.** Both guard invariants in `agent-docs/ARCHITECTURE.md`; while red they guard nothing.

**Proposed direction.** Route the flagged mutation through the boundary the ratchet expects (or lower its allowlist if
the count is right); fix `CardImmutabilityArchTest`'s class import so it scans the card classes again.

**Prompt to start it:**

```
Do refactors-to-do.md entry 10: run GameMutationBoundaryRatchetTest and CardImmutabilityArchTest alone, fix the
GameService.completeTurnFaceUpAfterCostSacrificeAnswers mutation boundary and the arch test's class import so both pass.
Don't commit until I say so.
```

---

## 11. `SpellFilter.firstThisGame` is read by one matcher only

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** `firstThisGame` (Chancellor of the Annex's "their first spell of the game") is judged only by the generic
cast matcher (`SpellTriggers`, against `SpellEvent.Cast.firstSpellOfGame`); the other readers of a `SpellFilter` ignore it.

**Why it matters.** A future ability using it through another family (copy, delayed or granted readers) would trigger on
every spell.

**Proposed direction.** Judge it with the filter's other fields in the one place every family calls, or reject it in
the factories of families that don't support it.

**Prompt to start it:**

```
Do refactors-to-do.md entry 11: list every reader of SpellFilter and make firstThisGame judged wherever the filter is
(or rejected where it can't be). Add a test for each family that can carry it. Don't commit until I say so.
```

---

## 12. Kjeldoran Royal Guard: two redirects have no test

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** With two activated Kjeldoran Royal Guards, both redirects are offered to the affected player (CR 616.1),
but no card test covers it.

**Why it matters.** The behaviour came with the shields becoming floating effects and nothing guards it.

**Proposed direction.** Add a `KjeldoranRoyalGuardTest` case: two Guards activated, the player chooses which redirect
applies.

**Prompt to start it:**

```
Do refactors-to-do.md entry 12: add a KjeldoranRoyalGuardTest case with two activated Guards and unblocked attackers,
asserting both redirects are offered (CR 616.1, verify with get_rule) and the chosen Guard takes the damage. Don't commit
until I say so.
```

---

## 13. `EndOfTurnStateField`'s Javadoc names removed stores

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Problem.** The enum's Javadoc still describes Stolen Uniform's control-loss entries as a game-wide `LIST` (they are
delayed abilities now, ended by `GameData.endControlLossDelayedAbilitiesOfThisTurn`), and its "a new until-end-of-turn
field of `Permanent` needs a constant here" invites a field where a floating effect belongs.

**Why it matters.** It is the documented "how to add one" for the cleanup step (`agent-docs/architecture/resolution.md`
points at it); a new effect must be a floating effect instead.

**Proposed direction.** Rewrite the Javadoc to the constants that remain (turn history and per-turn bookkeeping) and say
that an effect a resolution makes is a floating effect with a `Duration`, never a new field here.

**Prompt to start it:**

```
Do refactors-to-do.md entry 13: rewrite EndOfTurnStateField's Javadoc to the constants it has now; check every name it
mentions exists. Javadoc only. Don't commit until I say so.
```

---

## 15. Two "enters with an additional counter" grants take different paths

**Status:** open · **Found:** 2026-11-19, Triggering-class audit

**Problem.** `GrantAdditionalPlusOnePlusOneCountersToTriggeringCreatureSpellEffect` (Yuna, Patchplate Resolute,
Benalish Knight-Counselor, Boreal Outrider, Gluttonous Hellkite, Torgal) stores into
`GameData.spellAdditionalEnterCounters` / `spellAdditionalEnterCounterAmounts`, applied by
`BattlefieldPlacementService.applySpellAdditionalEnterCounters` inside `applyEnterWithCounters` with one
`doublePlusOnePlusOneCounters` pass, cleared on recast by `GameData.recordSpellCast`, and never calling
`firePlusOnePlusOneCountersPutOnAnotherCreatureTriggers`. `GrantAdditionalCounterToTriggeringCreatureSpellEffect`
(Tenacious Pup, March Toward Perfection, Loch Larent, Jade Orb of Dragonkind, Chocobo Camp, Champions of Tyr, Arcane
Archery, `SpecializeKlementEffectHandler`) stores into `GameData.spellEntryCounters` (shared with graveyard/exile cast
permissions in `SpellCastingService`), applied by `applySpellEntryCounters` → `applyEntryCounters`, which does fire that
trigger; it is cleared only by `StackResolutionService.disposeFizzledPermanentSpell` and end-of-turn cleanup.

**Why it matters.** The six +1/+1 cards don't fire "whenever one or more +1/+1 counters are put on another creature"
triggers (CR 122.6 counts counters a permanent enters with). A countered card recast the same turn may keep a stale
`spellEntryCounters` grant. Counters from several sources are applied in separate replacement passes, though all the
counters a permanent enters with are one event (CR 614.1c), so e.g. Hardened Scales should apply once (check its
rulings).

**Proposed direction.** One path: `spellEntryCounters` / `applyEntryCounters` taught the `countedOnEntry` amounts, cleared
when the spell is countered or recast, and all entry counters of a permanent replaced as one event. Merge the two effects
if nothing else differs.

**Prompt to start it:**

```
Do refactors-to-do.md entry 15: route GrantAdditionalPlusOnePlusOneCountersToTriggeringCreatureSpellEffect and
GrantAdditionalCounterToTriggeringCreatureSpellEffect through one entry-counter path in BattlefieldPlacementService
(spellEntryCounters/applyEntryCounters with countedOnEntry amounts), clear grants when the spell is countered or recast,
and apply all counters a permanent enters with as one replacement event. Read AGENTS.md and agent-docs/ARCHITECTURE.md
first; verify CR numbers with get_rule and Hardened Scales' rulings with get_rulings. Add tests: the +1/+1-counters-put-
on-another-creature trigger for the six +1/+1 cards, a countered-then-recast card keeping no stale grant, and Hardened
Scales with two entry-counter sources. Run only touched test classes by FQCN. Don't commit until I say so.
```

---

## 16. Effect cleanup leftovers: blocked records and step-10 parts

**Status:** open · **Found:** 2026-11-26, closing the effect cleanup (step 11)

The effect cleanup's plan and queues were deleted when it closed (2026-11-26). Their last versions:
`git show 3b0d60d42d4:effect-cleanup-refactor.md` (plan, Standing knowledge, the owner's decisions, step 10's Findings) and
`git show 3b0d60d42d4:effect-cleanup-queues.md` (fold queue, defect queue). What the cleanup built for card and engine authors is in
`agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict and
`python3 -I scripts/effect-inventory.py` the inventory.

**Problem.** 694 effect records whose latest ledger verdict is `blocked-*` still fuse a verb with one subject or two instructions,
each waiting for a missing part; and 28 step-10 leftovers stay on their own records. One line each: the class or card, what
it needs, why. The blocked lines are the ledger note, condensed; read the full note in the ledger before starting one.

**Why it matters.** Each is a record a new card can't reuse and a handler that copies rules knowledge the shared pieces already
have; three or more blocked by the same cause are worth building the missing part for.

**Proposed direction.** Take one cause at a time: build the missing step, subject or loop, fold every record waiting for it
(update its ledger row), and lower `EffectCountRatchetTest`'s baselines.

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

- **The T merge**: `CreateTokenCopyOfSourceEffect` (+ the one-card `CreateTokenCopyOfSourceForEachOtherPlayerEffect`, `CreateTokenCopyOfSourceForTargetPlayerEffect`) into `CreateTokenCopyOfTargetPermanentEffect`: needs a card-or-permanent source subject with its fallbacks, five components each set by one to a few cards, and the attack-target choice; more than the subject, so step 10 skipped it. Its tapped-and-attacking copies wait on the owner (below).
- `ReturnSourceCardFromGraveyardToBattlefieldEffect` (Runeblade Raiser's perpetual loss of the ability, Bail Out's returned permanent as the dealer): two one-card components; fold onto `PutCardsOntoBattlefieldEffect(sourceObjectCard())` once a second card needs either.
- Roalesk, Prime Specimen (`PayXManaConjureRandomCreatureWithManaValueAndCloakEffect`): its inner part (a random creature by mana value, cloaked, a face-down-only grant) is one card's; it could take `UnlessPaysEffect.youMayPayX`. Its Oracle conjures into the hand and then cloaks; the handler puts the card straight onto the battlefield cloaked (defect below).
- Decoy Gambit (`ReturnTargetCreaturesUnlessControllersDrawEffect`): target objects with a draw per payer before the returns; and its can't-draw question (owner, below).
- Stench of Evil (`DamageEachDestroyedPermanentControllerUnlessPaysEffect` + `DestroyAllPermanentsEffect`'s per-destroyed rider): departed objects, damage summed per player.
- Heroism (`PreventCombatDamageFromAttackingCreaturesUnlessPaysEffect`): needs combat-damage prevention over a subject.
- Tidal Flats (`GrantKeywordToBlockingCreaturesUnlessAttackerPaysEffect`): needs a "creatures blocking that creature" subject.
- Tariff (`EachPlayerSacrificesGreatestManaValueCreatureUnlessPaysEffect`): needs a ransom read from the object (its mana cost).
- Whirlwind Denial (`CounterOpponentsSpellsAndAbilitiesUnlessPaysEffect`): stays its own record (owner's decision U2: APNAP choices, then one counter); its payment is on `ResolutionCostPaymentService`.
- Fade Away, Killing Wave (`EachCreatureControllerSacrificesPermanentUnlessPaysEffect`, `KillingWaveEffect`): stay (a chosen subset paid as one event, their rulings).
- Enchanter's Bane, Star Athlete (`TargetPermanentControllerMaySacrificeOrDamageEffect`): an "unless" whose damage is dealt by the target; fold onto `UnlessPaysEffect` with a `DamageFromSourceCost` dealt by another permanent.
- Unnatural Hunger (`SacrificeOtherCreatureOrDamageEffect`): a sacrifice ransom; the record's other cards are "if you can't" steps already.
- `ReturnMultiplePermanentsToHandCost` (26 activation-cost cards): fold into `ReturnPermanentToHandCost.youControl(count, filter, words)` with the activation-cost path.
- The cost pairs beside `MayEffect` (`Sacrifice…Cost`, `Exile…Cost`, `Return…ToHandCost`, `PutCounterOn…Cost`): one cost per verb with a subject, CR 118.12's "if you do" being the choice to pay.
- `PayLifeOrPayManaCost` (Redirect Lightning, the Defiler units): stays beside `AnyOfCost` (orchestrator's decision U7 Q5).
- Rescuer Sphinx, Mariposa Military Base, Channel (the last of May's 11): unique (as-enters choices; Channel is a timed special action).
- The subtype-grant pair `GrantSubtypeToTargetCreatureEffect` / `TargetCreatureBecomesSubtypeUntilEndOfTurnEffect`: needs an `overriding` component, Goatnapper's perpetual half and a per-mode AI polarity.
- Choose-one for a target, `ChooseOneForTargetCreatureEffect` / `ChooseOneForTargetPermanentEffect`: folding needs the per-mode AI polarity and keeps the permanent form's no-target prompt.
- `RegisterGlobalTriggeredAbilityUntilEndOfNextTurnEffect` (Season of the Bold, Nuka-Nuke Launcher): its watched player is a permanent target's controller or the defending player, which `RegisterGlobalTriggeredAbilityEffect` can't take (three new parts for two cards).
- Boost: the `StaticBoostEffect` family (per-creature amounts, a layered set), the while-tapped record, the chosen-type and Hand of Vecna records (a choice at resolution); `BoostOpponentCreaturesByPoisonCountersEffect` and `BoostOwnCreaturesAttackingPlayersByDefendingPlayerCreatureCountEffect` fold onto `BoostEffect.each` once its `BOOSTED` amounts read per permanent of a set.
- Counters: `RemoveAllCountersFromTargetPermanentEffect` (every kind and player counters: its own verb), `RemoveAllCountersAsCostEffect` (a cost), Bomb Squad's fused record, the as-enters removals (Thief of Blood, Sin), `PutCounterOnEachControlledPermanentOfChosenSubtypeEffect` (a choice at resolution, one card): stay.
- Damage: `DealDamageToEachPlayerAndTheirCreaturesEqualToControlledCreatureCountEffect` (an amount per recipient's controller), `DiscardRandomCardThenMassDamageEffect` (its own repeat loop), `EachCreatureDealsPowerDamageToItselfEffect`, the one-card dealer records (Mage Slayer, Aura Barbs, Grim Contest, Spinning Wheel Kick, the target-land, enchanted-creature and up-to-one-source records), `DealDividedDamageEffect` (divided at cast, CR 601.2d), fight (CR 701.14b): stay out of `DealDamageEffect` until a second user of each part.
- Draw: `EachOpponentDrawsCardEffect` (Struggle for Project Purity counts a replaced draw's extra cards: right, the replaced-draw question was settled in DR-1 by The Royal Scions' and Ancient Excavation's rulings; the move is unblocked), `EachOtherPlayerDrawsCardEffect` (the gift files: the owner's gift opponent).
- Destroy and exile: `DestroyAllPermanentsEffect` (Seeds of Innocence's and Stench of Evil's per-destroyed riders), `ExileAllPermanentsEffect` (five one-card riders: source tracking, the upkeep return, perpetual changes, play permissions), `DestroyTargetPermanentThenEffect`, `ExileChosenPermanentsEffect`.
- Conjure: `ConjureCardOntoBattlefieldEffect` (the `Supplier` draft path), `ConjureCardOntoBattlefieldForTriggeringPermanentControllerEffect` (one card), `ConjureCardToOpponentBattlefieldEffect` (gift), `ConjureDuplicateOntoBattlefieldEffect` (three cards).
- Other: `SacrificeEachMatchingPermanentEffect` (7 cards), `RegenerateAllOwnCreaturesEffect` (6), the reveal heads, Mirrorform's copier set (`EachControlledPermanentBecomesCopyOfTargetNonAuraPermanentEffect`): not audited for a fold yet.
- Kept on purpose (checked in step 10, no work): `CreaturesCantAttackControllerUnlessPredicateEffect` (whom a creature may attack, also floated), `MakeAllCreaturesUnblockableEffect` (a rule, not a locked set, CR 611.2c), `MustBlockTargetCreatureEffect`, `GoadCreaturesUntilNextTurnEffect` (covers later creatures), `GoadEquippedCreatureEffect` (static), `ExileGraveyardCardsEffect.eventValueFilter` (7 card files).
- `MayCastDiscardedCardWithoutPayingManaCostEffect(CardSubject)` and `CastCardFromGraveyardEffect.of(CardSubject)` are two graveyard free-cast offers over a card subject: a step-10 merge. Sure.
- `AllPermanentsGainChosenColorEffect` (Painter's Servant) and `ControlledNonlandPermanentsAreColorEffect` (Celestial Dawn) are `GrantColorEffect` parameters now; `BecomeColorlessUntilEndOfTurnEffect`, `SetTargetColorEffect`'s colorless branch, `SetChosenColorUntilEndOfTurnEffect` and `GrantColorUntilEndOfTurnEffect` overlap `BecomeChosenColorsUntilEndOfTurnEffect`: step-10 merges. Sure.
- Confiscation Coup and Behemoth of Vault 0 keep their pay-energy records: Coup is now `UnlessPaysEffect.youMayPay(new PayEnergyCost(new TargetManaValue()), new GainControlOfTargetEffect(Duration.PERMANENT))` (a fold run; mind the AI's control-stealing view); Behemoth's reflexive "that permanent" is a rules defect, entry 18.
- Transcantation (`TargetSpellBecomesCopyOfCardEffectHandler`) queues its own new-targets offer; fold it onto `MayEffect(ChooseNewTargetsForTargetSpellEffect…)` (CR 115.7d). Sure.
- Demonic Hordes' `OpponentChoosesPermanentToSacrificeEffect` and Infernal Denizen's `OpponentMayGainControlOfCreatureYouControlEffect` were `blocked-other` on the old forced-cost fallback list; both are now ordinary steps of their resolution (U4a), so their folds (`ChoosePlayerEffect` + `ChoosePermanentsEffect.chosenBy(playersThisWay(CHOOSE))` + the verb) are open for a fold run. Sure of the code.
- Eye for an Eye, Harm's Way, Jade Monolith, Shaman en-Kor, General's Regalia, Nova Pentacle: their chosen-source handlers now ask `DamageSourceChoiceSupport.choosable` (rules-fixes DM-3); fold them onto `ChooseDamageSourceEffect` plus a step that reads the choice.

#### Blocked records by cause (681)

#### The first half prompts mid-step (blocked-step-model) (127)

The fused record's first half pauses mid-step for a prompt, so it can't be an earlier step; unblocked by moving the handler onto the step model (`leave-battlefield-redesign.md` step 14).

- `ActivePlayerDiscardsHandThenDrawsEffect`: fused: discard hand then draw (that many); subject siblings of TargetPlayer/EachPlayerDiscardsHandThenDrawsThatManyEffect; step 8.
- `BeholdEffect`: behold prompts and records nothing; no BEHOLD step kind.
- `CastTargetInstantOrSorceryFromGraveyardEffect`: its rider follows a cast prompt; no CAST step kind.
- `CastTopCardFromLibraryForManaEffect`: no card (engine-built): the paid-cast continuation of run 13's blocked-step-model RevealTopCardMayCastForManaOrPutLandOntoBattlefieldEffect, after its resolution-time mana payment; goes with that record.
- `CollectEvidenceEffect`: collect evidence prompts and records nothing; no step kind for it.
- `CompleteAmassGoblinsEffect`: no card (engine-built by AmassGoblinsEffectHandler and Azog's DestroyTargetCreatureThenAmassGoblinsEffectHandler): the bespoke continuation of an amass whose token creation paused for a replacement choice.
- `ConjureDuplicateOfCardIntoHandEffect`: Vona no longer uses it; the payload of TargetPlayerSacrificesNontokenCreatureThenConjuresDuplicateEffect's handler alone (blocked-step-model: Grave Choice, Soul Servitude); goes with that record.
- `DealDamageToOneOfTwoTargetCreaturesThenOtherCantBlockEffect`: the targets' controller picks which creature is dealt damage at a choice prompt first; Trial of Agony.
- `DefendingPlayerDiscardsHandThenDrawsThatManyEffect`: fused: discard hand then draw (that many); subject siblings of TargetPlayer/EachPlayerDiscardsHandThenDrawsThatManyEffect; step 8.
- `DiscardAndDrawCardEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardAnyNumberThenEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardCardAndPutCounterOnSourceEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardCardAndUntapSelfEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardCardsAndPutCountersOnSourceEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardHandThenDrawAndReturnArtifactOrCreatureCardsEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenDrawAndThenEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenDrawEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenDrawEqualToTargetPlayerHandSizeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenDrawThatManyAndDealDamageEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenDrawThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardOwnHandThenEachOpponentSacrificesCreaturePerCardEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardRandomCardDealDamageEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardRandomCardDealDiscardedPowerToTargetPlayerOrPlaneswalkerEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardRandomCardThenMassDamageEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardThenReturnFromGraveyardToHandEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardTwoUnlessCardPredicateEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardTwoUnlessCardTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardTwoUnlessCreatureEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardUnlessReturnedLandHadNonbasicLandTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DiscardUpToThenDrawThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `DrawCardRevealDiscardUnlessLandEffect`: DiscardCardsEffect and the hand reveal exist; left: it draws by rerunning itself and needs the unreplaced draw's card (CR 121.6c), as Pact Weapon and Jace do.
- `EachOpponentDiscardsOrControllerDrawsEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachOpponentDiscardsOrControllerGainsLifeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachOpponentDiscardsOrLosesLifeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachOpponentDiscardsThenControllerDrawsEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachOpponentDiscardsTwoUnlessNonlandEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachOpponentDrawsThenControllerDrawsEffect`: the draw step records before a replaced draw's question is answered, and this counts who drew across those pauses by rerunning itself (Cut a Deal).
- `EachOpponentSacrificesCreatureCreateTokensEffect`: fused: sacrifice then tokens per sacrificed; step 7/8.
- `EachOpponentSacrificesCreatureOrVehicleOrDiscardsEffect`: fused: sacrifice or discard; step 8.
- `EachOpponentSacrificesNontokenCreatureConjuresDuplicatesEffect`: fused: sacrifice then conjure duplicates; step 7/8.
- `EachOpponentSacrificesPermanentCreateTokensEffect`: fused: sacrifice then tokens; step 7/8.
- `EachPlayerDiscardsAnyNumberThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsCreatureOrLosesLifeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsHandThenConjuresFromAdjacentPlayerLibraryEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsHandThenCreatesTokensEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsHandThenDrawsGreatestDiscardedEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsHandThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsOneThenControllerDrawsIfDiscardedEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsOneThenDrawsForEachCardTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerDiscardsOrLosesLifeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `EachPlayerSacrificesCreatureCreateTokenEqualToTotalPowerEffect`: fused: sacrifice then act on what was sacrificed; step 7/8.
- `EachPlayerSacrificesCreatureOrPlaneswalkerThenMayReturnAnotherPermanentEffect`: fused: sacrifice then return; step 8.
- `EachPlayerSacrificesPermanentOrDiscardsEffect`: fused: sacrifice or another instruction; step 8.
- `EachPlayerSacrificesPermanentOrLosesLifeEffect`: fused: sacrifice or another instruction; step 8.
- `EachTargetPlayerLosesLifeAndSacrificesCreatureEffect`: fused: life loss and sacrifice; step 8.
- `ExileAnyNumberOfOwnGraveyardCardsWithFourCardTypesThenPutPermanentOntoBattlefieldEffect`: multi-graveyard choice by rerunCurrentEffectAfterInteraction, as ExileNCardsFromGraveyardThenEffect; moving handlers onto the step model is outside this plan (Winter).
- `ExileOneFromTopCardsFaceDownWithHatchingCounterEffect`: look-and-choose through a LibrarySearch destination that exiles mid-step (step 8 closing summary); outside this plan (The Dragon-Kami Reborn).
- `ExileSelfAndSaddledCreatureEffect`: saddler choice then flicker; Fortune, Loyal Steed.
- `ForageEffect`: forage chooses exile-three or sacrifice-a-Food and records nothing; no step kind for it.
- `GrantSubtypeToChosenPermanentEffect`: no card uses it any more; the amass-Goblins continuation (CompleteAmassGoblinsEffectHandler, itself blocked-step-model) still inserts it after its bespoke Army choice, which records no CHOOSE step; goes with that continuation.
- `KinshipEffect`: its payload follows a look-and-reveal prompt; no REVEAL step kind.
- `LookAtTopCardsEffect`: its no-card / selected-card riders run inside the look-and-choose continuation; no LOOK step kind.
- `LookAtTopCardsMayExileOneAndPlayThisTurnEffect`: the look-and-choose continuation; no LOOK step kind.
- `MillActivePlayerAndCreateTokensByManaValueEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillAndRegisterDelayedAttackerBoostEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillAndTransformIfTypesEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndCreateTokensByMilledCardTypeEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndCreateTokensForMilledCreaturesEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndMayCastMilledSpellEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndMayPlayFromGraveyardThisTurnEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndMayPutMilledLandsOntoBattlefieldEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndMayPutMilledSagaAndLandOntoBattlefieldEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndPutMilledCardOntoBattlefieldEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndPutMilledCreatureOntoBattlefieldEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndPutMilledCreaturesOntoBattlefieldEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerAndTemporarilyReanimateMilledCreaturesEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillControllerThenIfConditionEffect`: fused: mill then a conditional instruction; step 8.
- `MillControllerThenIfMilledEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillEachOpponentAndPutMilledCreaturesFaceDownAsCybermenEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillEachOpponentThenIfMilledEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillEachPlayerAndCreateTokensForMilledCreaturesEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillEachPlayerAndExileUpToTwoCreaturesCreateTokenWithTotalPowerEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillTargetPlayerAndBoostSelfByManaValueEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillTargetPlayerAndDrawIfTypeMilledEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillTargetPlayerAndDrawPerTypeMilledEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillTargetPlayerAndMayCastMilledSpellEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `MillTargetPlayerAndMayCastSpellFromGraveyardEffect`: fused: mill then another instruction; step 8.
- `MillTwoThenSacrificeSelfIfMilledCardsShareAllTypesEffect`: fused: mill then act on the cards milled this way; step 7/8.
- `OpponentDiscardsAnyNumberThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `PutCounterAndWatchTargetCreatureDeathEffect`: fused counter plus death watch (step 8).
- `PutCounterOnSelfThenCastTargetInstantOrSorceryFromGraveyardEffect`: fused (step 8).
- `PutCounterOnSelfThenDrawAndLoseLifePerCounterEffect`: fused (step 8).
- `PutCounterOnSelfThenDrawPerCounterEffect`: fused (step 8).
- `PutCounterOnTargetCreatureAndCreateTokenIfSharesManaColorEffect`: fused (step 8).
- `PutTargetPermanentIntoLibraryNFromTopThenEffect`: put-into-library is not an earlier-step primitive and has no StepKind; ThenEffectRecipient stays for it.
- `RemoveCounterFromControlledCreatureThenDrawEffect`: fused (step 8).
- `RemoveCounterFromTwoCreaturesThenEffect`: fused (step 8).
- `RemoveCounterOrSacrificeSelfEffect`: fused removal or sacrifice then effects (step 8).
- `RevealMatchingCardsFromTargetHandAndKeepEffect`: the hand reveal and choice steps exist; left: its two cards' riders read the chosen card through the RevealedMatchingHandCardChoice continuation, and the exiling one needs an exile step over a hand card.
- `RevealTopCardIfOddMayCastFreeElseDrawEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan (Yennett).
- `RevealTopCardMayCastForManaOrPutLandOntoBattlefieldEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan; cast for {1} (Jadzi).
- `RevealTopCardOfTargetPlayerMayCastFreeEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan (Mirrored Depths).
- `RevealTopCardsOfTargetPlayerAndCastInstantOrSorceryEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan (Talent of the Telepath).
- `RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect`: it exiles, so the exile-until step is its first half; left: the search pick's cast-without-paying continuation with haste, sacrifice and the rest's fate, which parks mid-step (four cards).
- `RevealTopCardsOfTargetSpellControllerUntilInstantOrSorceryAndCastEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan (Spellshift).
- `RevealUntilNonlandCardWithManaValueAndCastEffect`: the free cast of a revealed library card exists only as continuations that park mid-step and also move the rest (top-card may-play, search pick, revealed dump): moving them onto the step model is outside this plan (Treasure Keeper).
- `SurveilThenEffect`: surveil is not on step 7's earlier-step list (it already splices SurveilEffect + continuation; add surveil to the list to split).
- `TapSourceThenEffect`: first half (tap) is not on step 7's earlier-step list and has no StepKind.
- `TapTargetThenEffect`: first half (tap) is not on step 7's earlier-step list and has no StepKind.
- `TargetPlayerDiscardsAndDestroysCreaturesOfChosenTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsAnyNumberThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsHandThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsHandThenSeeksEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsReturnSelfIfCardTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsThenControllerDrawsShortfallEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsThenGainLifeForEachCardTypeEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsThenPutsLandOntoBattlefieldEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerDiscardsUpToThenDrawsThatManyEffect`: fused: a discard prompt plus another instruction (then / or / unless / and); step 8.
- `TargetPlayerSacrificesAttackingCreatureThenCreateTokensEqualToToughnessEffect`: fused: sacrifice then tokens; step 7/8.
- `TargetPlayerSacrificesCreatureOrControllerCreatesTokenEffect`: fused: sacrifice or another instruction; step 8.
- `TargetPlayerSacrificesCreatureOrCreatesTokenEffect`: fused: sacrifice or another instruction; step 8.
- `TargetPlayerSacrificesCreatureThenCreateTokensIfSubtypeEffect`: fused: sacrifice then act on the sacrificed creature; step 7/8.
- `TargetPlayerSacrificesCreatureThenCreateTokensIfToughnessAtLeastEffect`: fused: sacrifice then act on the sacrificed creature; step 7/8.
- `TargetPlayerSacrificesCreatureThenDrawsPowerEffect`: fused: sacrifice then draw its power; step 7/8.
- `TargetPlayerSacrificesNontokenCreatureThenConjuresDuplicateEffect`: fused: sacrifice then conjure; step 7/8.
- `TargetPlayerSacrificesPermanentThenDealsManaValueDamageEffect`: fused: sacrifice then damage by its mana value; step 7/8.

#### Each player chooses, then all act (blocked-player-loop) (83)

Each player chooses in its own continuation; unblocked by a generic "each player chooses, then all act" loop (CR 101.4, 608.2e).
rules-fixes PL-1 built two such pieces: `ChoosePermanentsEffect.eachChoosesOne` ("each [player] chooses a [permanent] they
control", one CHOOSE step, then any verb over `thisWay(CHOOSE)`) and `EachPlayerMayEffect` ("each player may [X]", then X once
over `acceptedPlayers()`).

- `AnyPlayerMayExileCardFromGraveyardAndAssignNoCombatDamageEffect`: each player is offered the exile in turn.
- `DestroyAllCreaturesExceptChosenTypesEffect`: Harsh Mercy: each player chooses a creature type in APNAP order, then one wipe; ChooseCreatureTypeAtResolutionEffect has the controller as its only chooser and keeps one type.
- `DisorientingChoiceEffect`: controllers now decide in APNAP order and the chosen permanents are exiled together after the last answer (ruling, CR 101.4); the handler keeps its own loop.
- `EachOpponentBlightsEffect`: each opponent chooses and puts its counters before the next chooses (High Perfect Morcant); BlightEffect now takes one player, not each(...).
- `EachOpponentChoosesCreatureCardFromControllerGraveyardToBattlefieldEffect`: each opponent in turn chooses from the controller's graveyard into one held batch (Rejoin the Fight).
- `EachOpponentChoosesCreatureCardFromTheirGraveyardToBattlefieldEffect`: the graveyard-return queue: each opponent chooses, then one batch enters (Dredge the Mire).
- `EachOpponentChoosesCreatureCreateTokenCopyWithTotalPowerToughnessEffect`: a choice per opponent, then one of the chosen is copied with their totals (Benthic Anomaly).
- `EachOpponentChoosesCreatureToExileWithSourceEffect`: chosen creatures accumulate in the choice context and are exiled together in one leave batch after the last opponent chooses (CR 101.4).
- `EachOpponentChoosesCreatureToTapAndGoadEffect`: each opponent chooses, then each is tapped and goaded (Fell Beast's Shriek).
- `EachOpponentChoosesCreatureYouGainControlEffect`: each opponent chooses, then control of all is gained (Riches).
- `EachOpponentChoosesGreatestManaValueCreatureToReturnToHandEffect`: each opponent breaks their tie, then one bounce batch (Summon: Valefor).
- `EachOpponentChoosesGreatestPowerCreatureToDestroyEffect`: the controller breaks each opponent's tie in turn, then one destroy batch (Highcliff Felidar).
- `EachOpponentChoosesGreatestPowerCreatureToExileThenDealsPowerDamageEffect`: choices accumulate by opponent and the creatures are exiled together, powers read just before (ruling, CR 101.4).
- `EachOpponentChoosesMasterOfCeremoniesEffect`: each opponent chooses, then the rewards are counted over the choices (Master of Ceremonies).
- `EachOpponentMayDiscardOrSacrificePermanentEffect`: one discard-or-sacrifice-or-damage offer per opponent through queued mays (Zoyowa, Osseous Sticktwister).
- `EachOpponentMayInvestigateEffect`: one may per opponent, counted for the controller's investigations (Wernog).
- `EachOpponentMaySacrificeMatchingPermanentOrLoseLifeAndControllerDrawsEffect`: one sacrifice-or-lose-and-draw offer per opponent through queued mays (Braids).
- `EachOpponentMaySacrificeNontokenCreatureOrLoseLifeEffect`: one sacrifice-or-lose-life offer per opponent through queued mays (Fandaniel).
- `EachOpponentMaySearchLibraryForCreatureToBattlefieldEffect`: each opponent is asked before seeing the library and may search and find nothing, then the next; the search queue only knows a searcher by a card taken (CR 701.23a; Boldwyr Heavyweights).
- `EachOpponentOfTriggeringPlayerMayDrawCardEffect`: asks each opponent its own may choice; its MayEffect now wraps DrawCardEffect(targetPlayerDeclaredElsewhere()).
- `EachOpponentRevealsHandAndExilesCreatureCardEffect`: inserts one revealed-hand choice per opponent (Valki).
- `EachOtherPlayerMayReturnCardsFromGraveyardToBattlefieldEffect`: one optional choice per other player on the graveyard-return queue (Enslaved Horror).
- `EachPlayerChoosesColorThenExileOtherPermanentsEffect`: each player chooses a color, then one exile by each controller's color (Selective Obliteration).
- `EachPlayerChoosesCreaturePutsVowCounterThenSacrificesRestEffect`: each player keeps one, then the counters and one sacrifice batch (Promise of Loyalty).
- `EachPlayerChoosesCreaturesWithTotalPowerAtMostThenSacrificeRestEffect`: each player chooses, then all sacrifice together.
- `EachPlayerChoosesCreatureToDestroyEffect`: each player chooses any creature, then one destroy batch (The Horus Heresy).
- `EachPlayerChoosesCreatureToLeftThenCreatesMenaceCopyEffect`: each player chooses from the player to their left, then the copies (Caught in a Parallel Universe).
- `EachPlayerChoosesDifferentOpponentPermanentThenDestroyRestEffect`: each player keeps a different one, then the rest are destroyed (Fortunate Few).
- `EachPlayerChoosesLandOfEachBasicTypeThenReturnToHandEffect`: a choice per type and player, then all return (Planar Overlay).
- `EachPlayerChoosesLandOfEachBasicTypeThenSacrificeRestEffect`: a choice per type and player, then the rest are sacrificed (Global Ruin).
- `EachPlayerChoosesLandsThenDestroyRestEffect`: each player keeps lands, then every other permanent is destroyed together (Urza's Sylex).
- `EachPlayerChoosesLandsThenSacrificeRestEffect`: each player keeps six lands, then all sacrifice the rest together (Planetary Annihilation).
- `EachPlayerChoosesNonlandPermanentAndPutCounterEffect`: each player chooses among all nonland permanents, then all the counters (Eye of Doom).
- `EachPlayerChoosesNonlandPermanentThenReturnRestEffect`: each player keeps one, then the rest return (Consuming Tide).
- `EachPlayerChoosesOneCardOfEachColorThenDiscardsRestEffect`: a choice per color and player from revealed hands, then the discards (Noxious Vapors).
- `EachPlayerChoosesOneOrTwoCreaturesCreatesTokenCopyEffect`: each player chooses one or two, then each copies and counts (Human-Time Lord Meta-Crisis).
- `EachPlayerChoosesOpponentPermanentToDestroyEffect`: each player chooses, then one destroy batch (Sadistic Shell Game, Druid of Purification).
- `EachPlayerChoosesOpponentPermanentToExileEffect`: each player chooses up to one, then all exiled (The Legend of Yangchen).
- `EachPlayerChoosesOwnPermanentsToExileUntilSourceLeavesEffect`: each player chooses, then all exiled until the source leaves (Foreboding Steamboat).
- `EachPlayerChoosesPartyThenSacrificesRestEffect`: a party choice per role and player, then one sacrifice batch (Stick Together).
- `EachPlayerChoosesPermanentsThenPhaseOutRestEffect`: each player from the controller on keeps permanents, then the rest phase out together (Disciple of Caelus Nin).
- `EachPlayerChoosesTokenEffect`: each player chooses a token, then all are created (The Pit).
- `EachPlayerDiscardsDownToFewestEffect`: per-player amount in its own APNAP loop; DiscardEffect evaluates one amount.
- `EachPlayerDiscardsFractionOfHandRoundedDownEffect`: per-player amount in its own APNAP loop; DiscardEffect evaluates one amount.
- `EachPlayerDiscardsFractionOfHandRoundedUpEffect`: per-player amount in its own APNAP loop; DiscardEffect evaluates one amount.
- `EachPlayerDiscardsNonlandCardEffect`: card filter on each player's chosen discard in its own loop; DiscardEffect has no discard filter.
- `EachPlayerExilesCardFromGraveyardThenEffect`: each player chooses in its own rerun loop, all exiled together, then one reflexive ability counts the nonlands (Augusta).
- `EachPlayerExilesPermanentsOrCardsFromHandEffect`: each player picks among their permanents and hand, then all exiled (Nicol Bolas, Dragon-God; Descent into Madness).
- `EachPlayerFlipsCoinAndTailsSacrificesCreatureEffect`: each tails player chooses, then all sacrifice together (Goblin Assassin).
- `EachPlayerKeepsCardsShufflesRestIntoLibraryEffect`: each player keeps cards through KeepCardsInHandSupport's queue (Worldpurge).
- `EachPlayerMayDiscardHandThenDrawEffect`: each player chooses, then the accepted players act.
- `EachPlayerMayDiscardOneThenApplyEffectsEffect`: each may discard, the discards deferred to one event (Mog, Moogle Warrior).
- `EachPlayerMayDiscardOrLoseLifeEffect`: its own choose-then-act loop with deferred discards; takes each opponent once the opponents record moves onto it.
- `EachPlayerMayDiscardThenSearchBasicLandToHandEffect`: each may discard, the discards deferred, then who did may search (Borderland Explorer).
- `EachPlayerMayDiscardUpToThenTakeDamageEffect`: each chooses how many and which, discarded together, then damage (Mind Bomb).
- `EachPlayerMayExileGraveyardCardsThenLoseLifeEffect`: each chooses from their graveyard, all exiled together, then the losses (Grave Consequences).
- `EachPlayerMayPutCountersOnCreatureAndRestrictAttacksEffect`: each player chooses in APNAP order, then a per-player restriction.
- `EachPlayerMayPutLandFromHandThenOpponentsDrawEffect`: each player chooses secretly, then the lands enter together.
- `EachPlayerMayPutLandsFromHandToBattlefieldEffect`: each player chooses lands through PutLandsFromHandSupport's queue, which enter together (The Great Aurora).
- `EachPlayerMayReturnCardFromGraveyardToHandEffect`: one may per player, each with its own choice (Minamo).
- `EachPlayerMayShuffleZonesIntoLibraryAndDrawEffect`: each player chooses, then the accepted players act.
- `EachPlayerNameCardRevealTopEffect`: every player names, then all reveal (Conundrum Sphinx); a miss also goes to the bottom, not the graveyard.
- `EachPlayerPaysAnyLifeForTokensEffect`: rounds of payments repeat until nobody pays, then each gets tokens (Plague of Vermin).
- `EachPlayerPutsCardFromHandOnTopOfLibraryEffect`: each player chooses a card in APNAP order through its own loop; the survivor asks one player.
- `EachPlayerReturnsCardsFromGraveyardToHandEffect`: the graveyard-return queue: each player chooses, then all return together (Ill-Gotten Gains).
- `EachPlayerReturnsCreaturesOfChosenTypeFromGraveyardEffect`: each player chooses a type, then every chosen type returns (Patriarch's Bidding).
- `EachPlayerReturnsCreaturesOfChosenTypeFromGraveyardToHandEffect`: each player chooses a type, then the graveyard-return queue (Grave Sifter).
- `EachPlayerReturnsCreatureToHandEffect`: each player chooses, then all return as one event (Curfew).
- `EachPlayerRevealsAnyNumberOfCardsFromHandThenCreatesTokensEffect`: each player reveals any number in turn, then tokens for each count (Kamahl's Summons).
- `EachPlayerSacrificesDownToCountEffect`: per-player amount (all but N); own each-player loop.
- `EachPlayerSacrificesDownToFewestEffect`: per-player amount (down to the fewest); own each-player loop.
- `EachPlayerSacrificesFractionRoundedDownEffect`: per-player amount (a fraction of what they control); own each-player loop.
- `EachPlayerSacrificesFractionRoundedUpEffect`: per-player amount (a fraction of what they control); own each-player loop.
- `ExplosionOfRichesEffect`: Explosion of Riches: 'each other player may draw a card' is each asked in turn, then all draw (CR 101.4); no MayEffect over several players.
- `MakeAnExampleEffect`: all opponents separate (APNAP), then the controller chooses every pile, then one sacrifice batch (CR 608.2e); PendingMakeAnExample carries the separations and chosen creatures.
- `ManifoldInsightsEffect`: Manifold Insights: reveal the top ten, then starting with the next opponent in turn order each opponent chooses a different nonland card from among them, the chosen into your hand and the rest on the bottom in a random order: ChooseCardEffect takes one ….
- `MorphicTideEffect`: Morphic Tide, Glimpse of Tomorrow: each player's shuffle of the permanents they own and the reveal of that many (a per-player count); the type batches and the bottom are steps since rules-fixes EB-1.
- `NaturalBalanceEffect`: Natural Balance: land counts read once, then each player with six or more lands chooses five and sacrifices the rest and each with four or fewer may search for up to five minus that many basic lands, in APNAP order through BasicLandSearchQueueSupport and the ….
- `OrderOfSuccessionEffect`: Order of Succession: starting with you, each player in turn chooses a creature controlled by the next player in the chosen direction, then each gains control of the creature they chose: one choice per player over a different player's creatures before anyone ….
- `RebirthAnteEffect`: Rebirth: each player may ante the top card of their library, then each who did has 20 life: AnteTopCardEffect(eachPlayer()) + a set-life step over the players who anted once the choose-then-act loop exists.
- `SeizeTheSpotlightEffect`: Seize the Spotlight: each opponent chooses fame or fortune in APNAP order, then you steal a creature per fame player and draw plus Treasure per fortune player: the choose-then-act loop (its own, correct).
- `ShuffleTargetPermanentsThenEachControllerMayCastEffect`: Guff Rewrites History: each player who controlled a shuffled permanent may cast the nonland card they exiled for free: a resolution cast offered to several players in turn, which no step does.
- `TargetPlayerExilesFromHandEffect`: each has its own per-player choose-then-exile loop and riders (play permission, return on leave, face down).

#### A subject or step result that does not exist yet (73)

- `ActivePlayerReturnsCardFromGraveyardToHandEffect`: declares the player target the trigger restricts, but the recorded active player returns: no subject for that player, and another return path (Oath of Ghouls).
- `AnimateChosenOwnPermanentEffect`: Turbocharged Escape's 'it perpetually becomes an artifact creature' needs a card subject naming a chosen permanent's card (cardsThisWay(CHOOSE) names chosen cards only); one user, no ledger row waits for that subject.
- `AttachAllAurasToAnotherPermanentEffect`: left (Glamer Spinners): folded as choose + attach over attachmentsOf(target(), Aura), no effect declares its 'target permanent' (attachmentsOf / controllerOf(target()) don't); needs a target-declaring step or subject.
- `AttachCurseToOpponentAndDrawEffect`: left (Lynde): two CHOOSE steps in one resolution (a Curse attached to you, then an opponent); the step results keep one outcome per kind, so the attach can't read both; the 'if you do' would be HappenedThisWay(ATTACH).
- `AttachTargetAuraToAnotherPermanentWithSameControllerEffect`: left (Simic Guildmage): no subject names 'the permanent target Aura is attached to' (its controller picks the candidates), and its target validator is keyed to the record.
- `BecomeCopyOfTargetCreatureUntilEndOfTurnEffect`: the until-end-of-turn copy head: only the source becomes the copy; the target-to-target sibling needs a subject for the copier and removed supertypes (step 10 copy verb).
- `BecomeCopyOfTargetPermanentUntilEndOfTurnEffect`: two targets (copier and copied) and removed supertypes; the head has neither a copier subject nor that rider (step 10 copy verb).
- `BoostCreaturesInAttackingBandsEffect`: Chatzuk, Mighty Guitarist (MB2 playtest, class Oracle): the band is triggeringAttackers() still attacking in a band, but '+1/+1 for each creature in that band' counts a subject: subjects inside DynamicAmount are outside this plan.
- `BoostOpponentCreaturesByPoisonCountersEffect`: needs amounts read against each boosted creature (its controller's poison counters); BoostTargetCreatureEffect reads amounts against the source and choosing the amount source per subject is step 10's boost merge (5i hand-off).
- `BoostPairedCreatureOfTargetEffect`: target plus its soulbond partner: needs a paired-with subject (Joint Assault, one card).
- `ChoosePlayerOnEnterEffect`: read by AsEntersInteractionService only, with a two-player count the opponent sibling lacks; a candidate subject needs the opponent readers unified first.
- `ConjureCardIntoGraveyardThenDoubleAndShuffleEffect`: fixed in place under the owner's 'it' decision (CR 400.7, 400.7e): the dying Slime is the card in its graveyard stay (sourceObjectCard), doubled and shuffled only while still there; each card's own P/T doubled (CR 701.10b; a Clone's 0/0 card gains nothing).
- `CopyCardsExiledWithSourceAndMayCastCopiesEffect`: the subject exists (exiledWithSource()); left: the copy step CopyImprintedCardAndMayCastCopyEffect has no paid cast (normal, {1}, {3}) and a head of five cards needs it.
- `CopyDrawnInstantOrSorceryAndMayCastCopyEffect`: God-Eternal Kefnet: the copy's {2} reduction would be a survivor option only Kefnet sets (no other card copies with a reduction), and the copy is created in and cast from the hand (ruling; CR 707.12) where the survivor parks and casts from exile.
- `CopyEnchantedInstantAndMayCastCopyEffect`: Spellweaver Volute: needs a card subject for the card an Aura enchants as the Aura last existed (ruling), a copy created in and cast from the graveyard (ruling.
- `CounterlashEffect`: MayCastAnySpellFromHandWithoutPayingManaCostEffect needs a 'shares a card type with the target spell' filter read after the spell left the stack (it is countered first.
- `CreateTokenCopyOfSourceEffect`: a defect run, no merge; the copies are offered Esix's and Mirrormind Crown's first-token-creation replacement through CreateTokenCopyOfTargetPermanentEffectHandler.replaceFirstTokenCreation (CR 701.7a.
- `CreateTokenForImprintedCardOwnerEffect`: no player subject for the owner of the source's linked exiled card; two classes with the per-owner sibling (Severance Priest).
- `CreateTokensAndAttachEquipmentEffect`: the token step records CREATE_TOKEN, but 'attach an Equipment you control to it / each' has no primitive over createdThisResolution() (AttachOneOfControlledEquipment* are blocked on a picked subject).
- `CreateTokensForExiledCardsWithSourceEffect`: no player subject for the owners of the cards exiled with the source; a token per owner sized by that owner's cards (Skyclave Apparition).
- `DealDamageToRandomOpponentCreatureEffect`: a random pick is a choice, not a subject (as DealDamageToRandomOpponentEffect).
- `DealDamageToTargetCreaturesThenCreateTokensEffect`: needs a DynamicAmount counting the permanents a step result names (one token per creature dealt damage) and a multi-target-group damage primitive; Shellshock.
- `DefendingPlayerChoosesCreatureToBlockEffect`: Crashing Boars: ChoosePermanentsEffect.exactly(1, controlledBy(defendingPlayer(), untapped creature)).chosenBy(defendingPlayer()) fits, but MustBlockSourceEffect names its blocker only as its target (no blocker PermanentSubject.
- `DestroyGrantingPermanentIfNoCountersEffect`: Heliod's Punishment: 'then if it has no task counters on it' is a condition over the granting Aura, and Conditions take no subject (not in this plan); the grant's activation binding would also have to reach into a ConditionalEffect.
- `DestroyOtherCreaturesSharingColorWithEnteringCreatureEffect`: otherCreaturesSharing(triggering(), COLOR) with cannotBeRegenerated, once the subject reads a gone named permanent's last-known colors (Spreading Plague).
- `DestroyOtherPermanentsWithEnteringNameEffect`: otherPermanentsSharing(triggering(), NAME, any) with cannotBeRegenerated would express it, but the subject names nothing once the entering permanent left and the record reads its last-known name (Eye of Singularity).
- `DestroyTargetCreatureThenAmassGoblinsEffect`: amass by 'that creature's controller' is a bespoke continuation (CompleteAmassGoblinsEffect) with no player subject (Azog).
- `DestroyTargetCreatureThenCreateTokenEqualToPowerToughnessEffect`: 'if that creature dies this way' (Kalitas): no DIED step result (DESTROY also counts a destruction a replacement exiled).
- `DestroyTargetEquipmentAndDamageAttachedCreatureEffect`: 'the creature it was attached to' after the destroy (Unforge): no subject reads a departed target's attachedTo.
- `DestroyTargetPermanentThenEffect`: 75 of 89 cards split (runs 2-3); 14 left: manifest dread / token copy / exile-top riders with no player subject (Unwanted Remake, Dwarven Confluencer, Transforming Flourish), dies-this-way (Cinder Cloud, Kaervek's Purge, Tuktuk Scrapper), dealt-damage LKI ….
- `DestroyTargetPermanentThenPerpetuallyBoostEffect`: the hidden-zone logging decision (2026-11-23) settles its log, but Territorial Strike still waits on a part: the boost goes to the beheld object (StackEntry.beholdCardId, a permanent or a card in hand), which no subject names and which only this handler ….
- `DiscardCardThenEffect`: 41 of its 70 cards split (the same-resolution 'if you do' / 'then' ones: DiscardEffect[.matching] + ConditionalEffect(HappenedThisWay.discarded() | toACard(DISCARD, kind))).
- `DubiousChallengeEffect`: left. No step looks at the top N cards of a library and exiles up to M matching cards from among them, the rest staying in the library, recording EXILE: LookAtTopCardsEffect has no stay-in-library rest and records no EXILE.
- `EachControlledPermanentBecomesCopyOfTargetNonAuraPermanentEffect`: a set of copiers: the copier subject of the copy verb, which step 10 decides with the human sign-off (Mirrorform).
- `EachPlayerShufflesOwnedCreaturesIntoLibraryThenRevealsCreatureEffect`: the shuffle step takes no permanent filter and records no nontoken per player for "each player who shuffled a nontoken creature this way"; one card (Collision of Realms).
- `EnchantedCreatureFightsTargetCreatureEffect`: goes through FightSupport, the source sibling does not: one path, then a fighter subject.
- `ExileOneOfCombatOpponentsAndTrackWithSourceEffect`: ExileChosenPermanentsEffect chooses among permanents you control; no subject names the creatures that blocked or were blocked by the trigger's creature; one card (Godsend).
- `ExileTargetCardFromGraveyardWithDiscoveryCounterMayPlayThisTurnEffect`: the permission is one play among every card with a discovery counter: no subject for those and no permission group on the step (Lara Croft).
- `ExileTokensWithSameNameAsLeavingCreatureEffect`: no subject for tokens sharing a departed permanent's last-known name: otherPermanentsSharing needs it present (Dual Nature).
- `ExileTrackedTokensAndCreateTokenCopyOfTargetPermanentEffect`: no subject for tokens created with the source, which except(..., createdThisResolution()) would narrow; one card (Faerie Artisans).
- `EyeOfTheStormExileAndCopyEffect`: Eye of the Storm: 'that player copies ... may cast' casts for the triggering spell's caster, a caster subject on CopyImprintedCardAndMayCastCopyEffect only Eye would set, and 'exile it' is a non-target exile of the triggering spell with the source ….
- `FlipCoinForEachBlockingCreatureEffect`: not folded onto FlipCoinWinEffect + forEach: (1) whether 'for each blocking creature, flip a coin' is one set of flips (Edgar, King of Figaro's ruling) is unsettled and the three per-object records disagree (Rakdos flips at once, this and Mutalith one by ….
- `FlipCoinForEachMatchingPermanentDestroyOnLossEffect`: not folded: Rakdos's coins are one set of flips and the tails creatures are destroyed together (rulings); a FlipCoinWinEffect forEach would need the flip-event grouping decided (Edgar's ruling, see Fighting Chance's row) and a per-object FLIP step result ….
- `FlipCoinForEachOpponentEffect`: not folded: same flip-grouping question as Fighting Chance and Rakdos (Edgar's ruling), and 'that player' of each lost flip needs a per-flip player binding (today the handler swaps the entry's target for triggeringPlayer()).
- `GainActivatedAndTriggeredAbilitiesOfExiledCardsEffect`: a 'triggered abilities too' option on GainActivatedAbilitiesOfExiledCardsEffect would have Idris as its only user, since Koh (its other candidate) stays; fold both when a last-chosen card subject has a second user.
- `GrantControllerCreatureSpellsCantBeCounteredThisTurnEffect`: differs in spell filter, not subject: a CardPredicate would be one card's parameter; settle with the static can't-be-countered step-9 rows.
- `GrantControllerLibraryTopPermissionForTargetPlayerUntilEndOfTurnEffect`: its floating copy must keep the target player (a player subject bound at resolution, CR 611.2c; no PlayerSubject variant holds a fixed player) and 'spend mana as though it were mana of any color to cast spells this way', which only it sets.
- `GrantControllerSpellsCantBeCounteredThisTurnEffect`: differs in spell filter, not subject: a CardPredicate would be one card's parameter; settle with the static can't-be-countered step-9 rows.
- `GrantKeywordToBlockingCreaturesUnlessAttackerPaysEffect`: left: no subject or predicate for 'creatures you control blocking that creature' over a set; one card (Tidal Flats).
- `MayCastExiledCreatureCardsWithHatchingCountersEffect`: its hatching cards are exiled face down and the owner may look at them (NEO ruling); exiledCards' filter judges a face-down card without characteristics (CR 406.3a), so 'creature card with a hatching counter' needs a card subject over face-down cards the ….
- `OpponentChoosesOneOfTopTwoGraveyardCardsEffect`: Phyrexian Grimoire: no 'top two cards of your graveyard' card subject (TopOfGraveyard names one card; a count would be set by this card alone) and its harmful target opponent only chooses.
- `OpponentChoosesPermanentToExileUntilSourceLeavesEffect`: Wormfang Crab: ChoosePlayerEffect.opponent() + ChoosePermanentsEffect.exactly(1, controlledBy(you(), other)).chosenBy(playersThisWay(CHOOSE)) fits, but no exile step links a chosen (non-target) permanent to its source for ReturnAllCardsExiledWithSourceEffect: ….
- `PerpetuallyMakeMatchingHandAndLibraryCardsCreatureEffect`: the handler now records the changes in the perpetual stores (types and Treefolk through PerpetuallyGrantCardCharacteristicsEffectHandler.grant, base P/T, keywords) instead of exchanging cards, so a copy copies the printed Forest (CR 707.2).
- `PerpetualReduceRandomGreatestManaValueCreatureCardCostEffect`: Fuel Tank Feaster: 'a random creature card with the greatest mana value among creature cards in your hand' has no card predicate for the greatest mana value among the cards a subject names; one user.
- `PhaseOutSelfAndCombatOpponentEffect`: source and combat opponent (Dream Fighter): folds into PhaseOutEffect(allOf(source(), ...)) once the block trigger records the opponent as a subject can read it; not checked here.
- `PlayerChoosesUpToPermanentsThenSacrificesRestEffect`: Archfiend of Depravity: no verb sacrifices the set a subject names (SacrificeSelfEffect takes one permanent, SacrificeEachMatchingPermanentEffect a filter that reads no step result), so except(controlledBy(that player, creature), thisWay(CHOOSE)) has no ….
- `PlayersLoseLifeEffect`: engine-internal step with players and amounts fixed; not a subject.
- `PreventCombatDamageFromAttackingCreaturesUnlessPaysEffect`: left: forEach fits but PreventDamageEffect takes scopes, not subjects ('prevent all combat damage that would be dealt by that creature this turn' over thisWay(CHOOSE)); AssignNoCombatDamageEffect differs (unpreventable damage); a one-card subject (Heroism).
- `PutCardToBattlefieldThenEffect`: the hand subject and the put step's RETURN exist; left: eight cards whose then-effects read the chosen card's id through the carrier entry, and attacking entry, which the put step lacks.
- `PutChosenCardFromHandOntoBattlefieldEffect`: payload of the spellbook and conjure follow-ups: their chosen object is no step result a CardSubject reads; two cards.
- `RedirectTargetCreatureNextDamageFromChosenSourceToControllerEffect`: recipient is a player here and a permanent in its sibling: no subject names both.
- `RedirectTargetCreatureNextDamageFromChosenSourceToSelfEffect`: recipient is a player here and a permanent in its sibling: no subject names both.
- `ReturnCreaturesBlockingOrBlockedByTargetEffect`: no subject or predicate names what blocks or is blocked by the target; one card (Trial).
- `ReturnedPermanentFightsTargetCreatureEffect`: left: 'it fights' needs the returned permanent as the reflexive's fighter; no fight verb takes a fighter subject and QueueReflexiveAbilityEffect has no about-returned form (aboutPickedPermanent can't be reused: 7 handlers read picks).
- `ReturnTargetPermanentToHandThenEffect`: 11 of 12 cards split (runs 2-3); left: Ashiok (TargetPlayerExilesFromHandEffect has no subject).
- `RevealTopCardDealManaValueDamageEffect`: one damage event to a player and each creature they control: the mass damage takes no player subject; one card (Cerebral Eruption).
- `RevealUntilCreatureToBattlefieldRestToLibraryThenDemonPowerDamageEffect`: damage dealt by the returned permanent to each opponent has no subject; one card (Aspiring Champion).
- `SacrificeEnchantedCreatureOnLeaveEffect`: reads the departed Aura's chosenPermanentId when it never attached (Animate Dead family); no subject reads it.
- `SearchLibraryForInstantOrSorcerySharingSourceColorAndMayCastEffect`: Kasmina needs a colour-sharing card predicate over a permanent subject; it would have one user (CardSharesColorWithControlledPermanentPredicate's Circadian Struggle-style users are unbound and static-context); fold when a second card needs it.
- `SearchTargetPermanentControllerLibraryForSameNameToBattlefieldEffect`: Mimeofacture searches the library of the target permanent's controller; SearchTargetLibraryEffect searches only the target player's library, and a library-owner subject would be set by this card alone (guard rail).
- `SeekLibraryToBattlefieldAndPerpetuallyIncreaseSpellCostIfSoughtCardBelowXEffect`: its seek is now SeekLibraryEffect's (Fixed(1), filter, BATTLEFIELD, X bound) through SeekLibraryEffectHandler, so the card passes through the hand (Grafdigger's Cage no longer stops it) and enters with its enter abilities.
- `TapAndPreventCombatDamageByTargetAndBlockersEffect`: Feint: needs a creatures-blocking-[subject] PermanentSubject and a prevent-all-combat-damage-dealt-by-[subject]-this-turn record.
- `TurnSourceFaceUpOrExileAndMayCastEffect`: Etrata, Deadly Fugitive (granted ability): 'If you can't [turn it face up], exile it, then you may cast it' needs a turn-face-up step result (no StepKind records one) and the one turn-face-up path (this calls GameService's, Showstopping Surprise ….

#### A parameter only one card would set (66)

Folding would add a component only this card sets (the guard rail "never add a parameter only one card sets"); fold when a second user appears.

- `AddOnePlusOneCountersToModularAbilityEffect`: Zabaz, the Glimmerwasp: a placement-source condition (only counters a modular triggered ability puts) threaded through the counter-placement paths for this one card.
- `AjaniUltimateEffect`: LookAtTopXCardsPermanentsToBattlefieldRestToGraveyardEffect ties "reveals" (public log and prompt) to its bottom-random rest (Gishath); Ajani, Outland Chaperone only looks and shuffles; a look-vs-reveal option would be set by this card alone.
- `AllowPlayFromAnyLibraryTopEffect`: a library-owner PlayerSubject on AllowCastFromTopOfLibraryEffect / PlayLandsFromTopOfLibraryEffect would be set by this card alone (eachPlayer(), read from a face-up plane) while Xanathar's record stays; folds with it.
- `AttachSourceAuraToRandomOpponentEffect`: left (Maddening Hex): ChoosePlayerAtRandomEffect(except(eachOpponent(), enchantedPlayer())) has no filter for the opponents the Aura could enchant, which the handler narrows to; a player filter with one user.
- `AttachTargetEquipmentsToTargetCreatureThenEffect`: left (Thorin): the reflexive 'that creature deals damage equal to its power' is sourced at the host and fires only on a real attach; the attach verb's continuation is sourced at the entry's source and also counts an Equipment already attached.
- `BecomeCopyOfTargetCreatureWhileTargetTappedEffect`: Zygon Infiltrator: the copy itself is BecomeCopyOfSubjectEffect.of(target()), but its duration ('for as long as that creature remains tapped') is anchored on the copied target (beginCopy with the target as the duration's source).
- `BecomeTargetPermanentCopyOfTriggeringSpellUntilEndOfTurnEffect`: The Myriad Pools copies the triggering permanent spell (its copiable values on the stack, a face-down spell's included, else its card); no CardSubject names a spell on the stack and it is the one user; the copier half (.by(target())) exists now.
- `BoostByBushidoEffect`: a bushido-value amount of the amount source would be read only by Takeno (guard rail: no one-card parameter).
- `BoostSelfOrPutCounterIfExactlyThreeColorsEffect`: Paragon of Modernity: the ConditionalReplacementEffect shape fits, but no Condition reads the colours of mana spent to activate (ConditionContext carries only the Treasure flag, ColorsSpentToCast reads casts).
- `ChooseCardFromTargetHandToBattlefieldEffect`: Treacherous Urge split onto the steps and the targeted form went; left: Zara puts the card attacking, with a choice of whom (CR 508.4), and PutCardsOntoBattlefieldEffect has no entering attacking; one card.
- `ChooseNumberForCreatedPermanentEffect`: the token copy records no CREATE_TOKEN for "if it's a Saga": it can pause mid-step (Esix, one of several triggering) and end in a continuation; one card (Esper Terra).
- `CounterTriggeringSpellAndCreateTokensEffect`: CounterSpellEffect counters only the entry's target; this counters the triggering spell with the caster baked as the target; one card (Dovescape).
- `DamagedPlayerMayDrawAndCantAttackControllerUntilNextTurnEffect`: Willie Lumpkin's attack ban lasts 'during their next turn', measured from the attacking player; CreaturesCantAttackControllerUntilNextTurnEffect's durations are measured from the resolving controller, so the fold needs a duration only this card sets.
- `DamageEachDestroyedPermanentControllerUnlessPaysEffect`: left: the objects departed (destroyed this way, last-known controller) and the unpaid damage is summed per player: a departed-object loop and a per-player amount for this one card (Stench of Evil).
- `DrawAndRandomDiscardWithSharedTypeCountersEffect`: Rowdy Crew (the draw is already DrawCardEffect(3)): DiscardEffect(2, you(), random) + PutCountersOnSourceEffect would split it, but 'if two cards that share a card type are discarded this way' is a DISCARD-step read only this card makes.
- `DrawIfLibraryLargerElseMillOpponentsEffect`: needs an 'otherwise' branch judged once on ConditionalEffect (the draw changes the library sizes, so a second NotCondition step judges them again: 6 vs 5 draws, then 5 vs 5 also mills; Oracle: 'Otherwise, each opponent mills five').
- `EachTargetPlayerDrawsCardsEqualToAttachedCountEffect`: no amount counts the permanents attached to the triggering player (only DealDamageToPlayersEffect reads that count, by its own component); one card (Curse of Surveillance).
- `EarthbendTargetLandThenFightEffect`: Earth Rumble: the reflexive 'up to one target creature you control fights target creature an opponent controls' needs two target groups (one optional) declared for an ability a resolution makes.
- `EnchantedPlayerCantActivateNonManaNonLoyaltyAbilitiesEffect`: Overwhelming Splendor: needs a static form of the player restriction (PlayerRestriction with a PlayerSubject judged as checked, enchantedPlayer() here) and an activating kind that excepts loyalty abilities.
- `ExileAllMatchingCardsFromLibraryWithSourceThenEffect`: no step exiles every matching card of a library; one card waits for it (Caldera Breaker).
- `ExileTargetCreatureAndSameNameControlledByItsControllerThenInvestigateEffect`: the same-name set exists (othersItsControllerControlsSharing); the exile step records no token flag for "each nontoken creature exiled this way" (a token-topped merged permanent leaves cards); one card (Declaration in Stone).
- `ExileTargetCreatureDrawPowerReturnAtControllerUpkeepDiscardToughnessEffect`: the discard reads the toughness of the returned permanent (ruling): no amount over what a RETURN step returned; one card (Vanish into Memory).
- `ExileTargetNonlandCardFromGraveyardAndSearchSameNameEffect`: the same-name cause is built for exiles; this searches to a hand: SearchLibraryEffect has no "any number of cards with that name" (its remaining count is the amount given, so the prompt would miscount) and no card filter over the exiled card.
- `ExileTargetNonlandPermanentAndCardWithSourceEffect`: both targets are chosen as card ids by the battlefield-or-graveyard choice, which the permanent and graveyard exile steps don't read; one card (The Spot).
- `ExileTopCardOfEachLibraryAndGrantLesserManaValueFreePlayEffect`: no predicate comparing to one card of the exile step, the controller's (Triple Triad).
- `ExileTopCardOfEachLibraryFaceDownAndGrantFreePlayPermissionEffect`: a face-down, free permission over each library: the face-down library primitive has no free-cast rider, which only this card would set (Extract Power).
- `ExileTriggeringCreatureUntilSourceLeavesAndReturnOthersEffect`: run 11's stay premise was false (the link ends as the card leaves exile, tested); left: ExileTargetPermanentEffect(triggering()) can't link what it exiles to the source, one card.
- `ExileUntilCardPredicateMayPlayWhileSourceControlledEffect`: the random bottom step exists (PutCardsIntoLibraryEffect); left: AllowPlayCardsFromExileEffect has no while-the-source-remains binding; one card (The Day of the Doctor).
- `GainControlOfTargetAuraEffect`: Aura Graft: 'attach it to another permanent it can enchant' is an option only Aura Graft would set on the attach records (same-type and same-controller moves, which also differ in chooser and protection checks); one card.
- `GainControlOfTargetCreatureOfChosenPlayerEffect`: Preacher: GainControlOfTargetEffect.opponentChosenTarget exists only for a spell's cast-time choice; an activated ability's opponent-chosen target (the two target groups, TargetLegalityService's player-index check) needs that path on activation first; one card.
- `GoadSourceCreatureWhileControllerControlsItEffect`: Vislor Turlough's "goaded for as long as they control it": the duration follows the new controller's control of the source while the goader stays you; no Duration says that (SOURCE_CONTROLLED is the creator's), and one card only.
- `GrizzledHuntmasterEffect`: 'choose a creature card you own from outside the game' has no CardSubject (beginOutsideGameCardChoice's one user is this handler).
- `HeadGamesEffect`: Head Games: the split (PutCardsIntoLibraryEffect.onTop(cardsInHands(targetPlayer())) recording PUT_INTO_LIBRARY before its order prompt + SearchTargetLibraryEffect(AmountThisWay(PUT_INTO_LIBRARY), null, HAND, false)) needs an unrevealed HAND destination: ….
- `IncreaseCastCostForNextMatchingSpellEffect`: left: Stalwart Realmwarden's 'the next noncreature spell target opponent casts' needs a player float that ends on that player's matching cast (a new Duration read by DurationClock on the cast event); only this card would set it.
- `LandsOfChosenTypeBecomeChosenBasicTypeUntilEndOfTurnEffect`: Vision Charm's first pick is any land type (nonbasic ones too) and the set is the lands of that type; the survivor has no land-type choice step or chosen-land-type predicate, and only this card would set them.
- `LookAtTopCardsHandTopBottomEffect`: three-way: folding Expressive Iteration's HandBottomExileChoice into HandTopBottomChoice changes the client prompt (handBottomExile and handTopBottom are separate frontend flows); an effect-level fold alone would add a destination only one card sets.
- `MillControllerAndDealDamageByHighestManaValueEffect`: Heretic's Punishment: "the greatest mana value among the milled cards" is a maximum AmountThisWay has no stat for; the only user in the queue (Ill-Timed Explosion's GreatestDiscardedCardManaValue reads a discard follow-up, not a step), so a GREATEST stat ….
- `MirrorOfFateEffect`: Mirror of Fate: ChooseCardEffect.upTo(exiledCards(you(), filter), 7) + ExileControllerLibraryEffect() + PutCardsIntoLibraryEffect.onTop(cardsThisWay(CHOOSE)) would fold it, but 'face-up exiled cards you own' has no filter: InExile's filter sees a face-down ….
- `NihiloorEnterEffect`: Nihiloor: for each opponent, tap up to one untapped creature you control, and one reflexive ability per creature tapped this way, each naming that opponent and that creature.
- `PerpetuallyBoostTriggeringCardByPowerEffect`: fixed in place under the owner's 'it' decision (CR 400.7): the triggering spell's card through Subjects.cardsOf(Subjects.triggeringSpell()), so a countered spell is not boosted (Rothga).
- `PerpetuallyGainKeywordsOfTriggeringCreatureEffect`: fixed in place under the owner's 'it' decision (CR 400.7): the source permanent's own card through SubjectResolutionService.sourceObjectCard, nothing once the Pupa left the battlefield.
- `PerpetuallySetRandomLandInLibraryAsBasicIslandEffect`: Hydroponics Architect: no perpetual supertype store (basic) on PerpetuallyGrantCardCharacteristicsEffect; one user. It writes printed values into a runtime copy.
- `ProtectionFromRingBearersEffect`: no Ring-bearer PermanentPredicate (only the SourceIsRingBearer condition), one user; wait for the ring batch's Ring-store merge, then fold as ProtectionFromPermanentsMatchingEffect(a Ring-bearer predicate).
- `PutOpponentOwnedExiledCardIntoGraveyardAndGainLifeEffect`: the head offers face-down cards one by one where this chooses a pile: that rule moves to the head first; one card (Ruin Processor).
- `PutTargetCardsFromGraveyardOnBottomOfLibraryEffect`: targetCard names one target, this has up to four; one card (Bow of Nylea). Prerequisite: the activation path (`AbilityActivationService`'s `TargetedGraveyardCardsEffect` keying) needs the `targetGraveyardCards` branch the cast path got in fold run 50c (moved from entry 18 by TR-3).
- `PutTargetCreatureCardFromGraveyardOnTopAndDealPowerDamageEffect`: PutCardsIntoLibraryEffect takes a targetCard; left: no amount of the moved card's power as it was in the graveyard; one card (Dead Reckoning).
- `PutTargetExiledCardOwnedByDamagedPlayerOnBottomOfOwnersLibraryAndGainLifeEffect`: targetExiledCard exists; left: an owner that is the damaged player, bound as the target is chosen; one card (Time Reaper).
- `PutTargetPlayerHandOnLibraryThenSearchThatManyToHandEffect`: SearchLibraryEffect has no exact count from a step for another player's library and hand; one card (Jester's Mask).
- `PutTimeCountersOnTargetExiledCardWithSuspendEffect`: targetExiledCard exists; left: a put-into-exile-from-your-graveyard-this-turn qualifier; one card (Soovril).
- `RegisterGlobalTriggeredAbilityUntilEndOfNextTurnEffect`: left out of the Duration fold: its watched player is a permanent target's controller or the attacked player (Nuka-Nuke Launcher's defending player), which the 52-card survivor can't take (RulesEventPipeline makes the watched player the triggered entry's ….
- `ReturnDyingCreatureToOwnerBattlefieldFaceDownThenTurnFaceUpEffect`: the face-down entry exists; left: the entry step records no permanent for a turn-face-up step to name; one card (Yarus).
- `ReturnOpponentCreaturesFromGraveyardAsFoodEffect`: no CardSubject for the cards put into graveyards from the battlefield this turn; one card (Supper for Spiders).
- `ReturnOpponentsCreaturesWithToughnessLessThanSacrificedEffect`: no predicate compares toughness with an amount (the exploited creature's); one card (Profaner of the Dead).
- `ReturnOtherCreatureCardsWithTotalPowerFromGraveyardToBattlefieldEffect`: a resolution choice capped by the event power; the chosen-return head caps mana value only; one card (Moorland Rescuer).
- `ReturnPermanentSharingTypeWithEnteringPermanentToHandEffect`: no shared permanent type quality, and the entered permanent is read as it last existed once it left; one card (Cloudstone Curio).
- `ReturnTargetCreatureCardsFromGraveyardToBattlefieldFaceDownAsCybermenEffect`: the face-down entry exists; left: targetCard names one target and the put step declares none; one card (The Moonbase). Prerequisite: the same `targetGraveyardCards` branch on the activation and trigger paths as Bow of Nylea (moved from entry 18 by TR-3).
- `ReturnTargetPermanentToHandAndReduceControllerSpeedEffect`: no reduce-speed step; one card (Spikeshell Harrier).
- `RevealHandChooseCreatureGainLifeDiscardEffect`: "that creature card's toughness" of a chosen card: no amount reads the CHOOSE step's cards; one card (Talara's Bane).
- `RevealUntilCreatureSharingTypeWithDyingCreatureToHandEffect`: no card predicate "shares a creature type with the triggering permanent" as it last was; one card (Heirloom Blade).
- `RevealUntilTwoNonlandCardsWithManaValueAndCastOneEffect`: the exile-until step stops at one match, and the pick is the cast-one-put-other search destination; one card (Invasion of Alara).
- `SacrificeArtifactThenDealDividedDamageEffect`: Kuldotha Flamefiend: StackedDividedDamageTriggerService announces the division by this class (zero targets allowed); a divided step behind a sacrifice gate needs that service to read through MayEffect/SequenceEffect/ConditionalEffect, an ….
- `SacrificePermanentsOrLoseGameEffect`: Lich: "sacrifice that many ... If you can't" needs HappenedThisWay.atLeast with a DynamicAmount minimum (EventValue); the condition takes an int, one user.
- `SacrificeTriggeringPermanentThenConjureDuplicateEffect`: Prototype X-8: the duplicate goes onto the battlefield (ConjureDuplicateOntoBattlefieldEffect, not the CONJURE step) and 'perpetually becomes a Robot artifact' needs a perpetual card-type grant over a created permanent ….
- `SeekThreeLandsThenChooseEffect`: Song of Seasons: 'seek a Mountain card, a Forest card, and a non-Mountain, non-Forest land card' is one seek of three filters (one SEEK step); a one-card-per-filter option on SeekLibraryEffect would have this card only (Bounty of the Deep is not implemented).
- `SuspectChosenOtherCreatureEffect`: Frantic Scapegoat: 'if you do, this creature is no longer suspected' needs a verb that removes the suspected designation, which only this card has.
- `TargetCreatureDealsPowerDamageToEachTargetEffect`: Spinning Wheel Kick; the bite would need every recipient of its group, and the AI scores this record as creature damage (canDamageCreatures, TargetPower) where the bite's group form is not; one card.

#### Costs, "unless" and payments (50)

- `AllowPlayExiledCostCardThisTurnEffect`: Primordial Mist moved to AllowPlayCardsFromExileEffect.thisTurn(exiledAsCost()) and the this-turn mode deleted; Chitinous Crawler's undurationed 'you may play it' (CR 608.2g, a land too) needs a normal-cost play-now offer over a card subject.
- `AllureOfTheUnknownEffect`: 'That opponent may cast the exiled card without paying its mana cost' needs a cast-now step cast by another player (MayCastDiscardedCardWithoutPayingManaCostEffect offers only the controller.
- `BoostOwnCreaturesByManaSymbolEffect`: a chroma amount of the amount source's own mana cost would be read only by Light from Within.
- `CantAttackOrBlockUnlessTapEffect`: a non-mana combat cost (tap an untapped creature not declared this combat) through CombatTapCostEffect / CombatTapCostService and the AI; one user, a payment mechanic the mana survivor lacks; step 10's cost-combinator merge.
- `CantAttackUnlessReturnToHandEffect`: a non-mana attack cost (return N matching permanents) picked and paid by AttackReturnToHandCostService at declaration; the mana survivor has no payment path for it and only this card would set a return cost.
- `CopySpellForEachOtherCreatureWithManaEffect`: Feather, Radiant Arbiter, cost-shape: 'pay {2} for each of those creatures' is paid from the pool inside the record's own choice completion (mana abilities may be activated while it asks, PY-2).
- `EachCreatureControllerSacrificesPermanentUnlessPaysEffect`: left: each player chooses which of their creatures to pay for in one choice and sacrifices that many permanents together (rulings); not one yes/no per object.
- `EachPlayerSacrificesGreatestManaValueCreatureUnlessPaysEffect`: left: the object is chosen per player (ties) and the ransom is that creature's mana cost: a ransom read from the object, one card (Tariff).
- `EmblemGrantsFlashbackEffect`: not folded: Jaya's emblem as CastSpellsFromGraveyardEffect(instant or sorcery) needs an exile-instead option no other user of that record sets (guard rail), and emblem graveyard permissions are not read by ….
- `ExileCreatureCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `ExileGraveyardInstantsOrSorceriesAndCastCopiesEffect`: 'cast the copy if able' with the order choice (Spelltwine) and the random single copy (Mysterious Stranger) are one card each on CopyImprintedCardAndMayCastCopyEffect; Bloodthirsty Adversary's X targets ride a pay-any-number reflexive.
- `ExileSacrificedCardsFromGraveyardEffect`: no card subject for the cards a cost sacrificed (Sword of the Ages).
- `ExileSelfAndBecomeForetoldEffect`: BecomeForetoldEffect exists now; folding it would take three parameters only this card sets (a face-down permanent exile, the owner as the foretelling player, the card's own foretell cost); one card (The Foretold Soldier).
- `ExileSelfCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `ExileTopCardMayCastOrDealDamageEffect`: no cast-now step that pays the cost and records whether it was cast (Chandra, Torch of Defiance; as Vaan).
- `ExileTopCardOfDamagedPlayerLibraryMayCastOrCreateTreasureEffect`: no cast-now step that pays the cost and records whether it was cast (Vaan; as Chandra, Torch of Defiance).
- `GainControlOfTargetUntilRansomEffect`: Squidnapper: the ransom ability names the player control was taken from and the source id, known only at resolution; a static GrantActivatedAbilityEffect can't name them until PayRansomEffect and the activation check read the grant source; one card.
- `IncreaseSpellCostForTargetPlayerUntilEndOfTurnEffect`: left: Academy Loremaster's tax floats with the drawing player as its controller; as a GrantStaticEffectToPlayerEffect over that player the float's controller is Loremaster's controller, and the cost collector judges a floated modifier's scope against the ….
- `KillingWaveEffect`: left: each player chooses which creatures to pay X life for, the life paid and the creatures sacrificed at once (rulings): one life payment event, not one per object.
- `LandDropCost`: Boulder Jockey (playtest, judged from its class): the {D} land-drop additional cost; a cost head for step 10's cost-combinator merge with May's MayPayLandDropEffect (owner's list).
- `MayHaveThisLandEnterTappedForRadCountersEffect`: Mariposa Military Base: owner's decision 2026-11-23 (run 25): one of May's 11 cost combinators, step 10's cost-combinator merge; cost-shape.
- `MayPayLifeForColorlessManaUntilEndOfTurnEffect`: Channel: owner's decision 2026-11-23 (run 25): listed with May's 11 for step 10 (a timed special action, read by AbilityActivationService); cost-shape.
- `MayReturnPermanentToHandAndEnterWithCountersEffect`: Rescuer Sphinx: owner's decision 2026-11-23 (run 25): one of May's 11 cost combinators (an as-enters return), step 10; cost-shape.
- `OpponentChoosesPermanentToSacrificeEffect`: Demonic Hordes, cost-shape: the sacrifice is a ForcedCostOrElseEffect fallback run through DestructionSupport.resolveForcedCostElseEffects' per-class list on a carrier entry, where a ChoosePlayerEffect + ChoosePermanentsEffect.chosenBy(playersThisWay(CHOOSE)) ….
- `OpponentGainsControlOfSourceCreatureEffect`: "an opponent" is a choice at resolution (CR 608.2d) with no subject; the handler takes the first opponent by seat (right for two players) and DestructionSupport calls it as a forced-cost fallback.
- `OpponentMayGainControlOfCreatureYouControlEffect`: Infernal Denizen, cost-shape: a ForcedCostOrElseEffect fallback (DestructionSupport's per-class list returns once its may prompt starts).
- `PayLifeOrPayManaCost`: Redirect Lightning: a choice between two costs (5 life or {2}) as an additional cost, with payment units for waived base costs.
- `PerpetuallyReduceCostForHandCardsSharingTargetSpellEffect`: Absorb Energy: 'that spell' is the target spell, read also when it can't be countered (CR 608.2h); CardSharesCardTypeWithCardsPredicate binds a CardSubject and cardsThisWay(COUNTER_SPELL) names nothing when the counter fails.
- `ProtectionRacketEffect`: Protection Racket: repeat a process for each opponent in turn order (reveal the top card, that opponent may pay life equal to its mana value, exile it, else into your hand): no for-each-player repeat over a step sequence; one card.
- `PutCardsFromGraveyardOnBottomOfLibraryCost`: a payment: activation and forced-cost paths of its own; cost merges are step 10's.
- `PutCounterOnSourceCost`: an activation payment with a P/T counter shape; its name sibling is a cumulative-upkeep choice; counter costs merge in step 10.
- `PutSelfOnBottomOfOwnersLibraryCost`: a payment consuming the source; cost merges are step 10's.
- `ReduceAuraCastCostForTargetingAttachedPermanentEffect`: left with targets-x (Strong Back): read in computeTargetBasedCostReduction's attached branch; waits for the target-cost reader redesign (see ReduceOpponentCostForTargetingControlledPermanentEffect).
- `ReduceEquipCostForTargetingAttachedPermanentEffect`: left with targets-x (Strong Back's equip half): an attached() option on ReduceActivatedAbilityCostForTargetingSourceEffect would have one user; with the spell-side targets-[X] record after the target-cost reader redesign.
- `ReduceOpponentCostForTargetingControlledPermanentEffect`: left with targets-x: the target-dependent reductions are read by separate ad-hoc readers (CastingCostService.getTargetingSpellCostModifier, computeTargetBasedCostReduction with first-category-wins early returns, one GameActionAvailabilityService playability ….
- `ReduceOwnCastCostIfTargetingEnchantedPlayerEffect`: left with targets-x (Infectious Curse): read in computeTargetBasedCostReduction's enchanted-player branch and its own instant/sorcery-only playability preview.
- `ReduceOwnCastCostIfTargetingGraveyardCardEffect`: left with targets-x (No One Left Behind): a graveyard-card target kind on ReduceOwnCastCostIfTargetingPermanentEffect is read by a different branch of computeTargetBasedCostReduction; waits for the target-cost reader redesign.
- `ReduceTargetedCostEffect`: left with targets-x (High Troller, spells and activated abilities): read by getTargetingSpellCostModifier and the activated-ability reducers; waits for the target-cost reader redesign (see ReduceOpponentCostForTargetingControlledPermanentEffect).
- `ReturnCreatureToHandCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `ReturnMultiplePermanentsToHandCost`: its 14 ransom cards moved to ReturnPermanentToHandCost.youControl(count, filter, description); left: 26 activation-cost cards, which need the activation-cost path to read ReturnPermanentToHandCost.count.
- `ReturnSelfToHandCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `ReturnTargetCreatureCardToHandAndPerpetuallyModifyEffect`: Veko's 'becomes a Spirit' replaces the creature types (CR 205.1a) through PerpetuallyGrantCardCharacteristicsEffect.becomingCreatureTypes; base P/T and the alternative cost go to the perpetual stores, the card is no longer exchanged (CR 707.2); one card.
- `ReturnTargetSpellOrNonlandPermanentToHandAndPerpetuallyIncreaseCastCostEffect`: the cost step and cardsThisWay(RETURN) exist now; left: the spell-or-nonland-permanent return records no step and its sibling has another target form (Nightclub Bouncer, Talion).
- `SacrificeCreatureCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `SacrificeGrantingPermanentAndControllerDrawsEffect`: a granted activated ability binds no granter() at activation, and controllerOf(granter()) has no last-known controller once it is sacrificed; Hold for Ransom.
- `SacrificeSelfCost`: a payment: the self cost is paid automatically by the ability, the creature cost is a chosen spell or ability cost; merge with the cost heads in step 10.
- `SeekInstantOrSorceryAndMayCastFreeEffect`: Karlach's blue face: 'until end of turn, you may cast that card without paying its mana cost' needs GrantFreeCastForNextMatchingSpellEffect bound to cardsThisWay(SEEK) (a card-subject binder in its handler) that only this card would set.
- `SharedColorDiscardAlternativeCostEffect`: Dream Halls' discard is a non-mana alternative cost with a choice the cast request carries (sharedColorDiscardHandCardIndex: PlayCardRequest, SpellCastingService, GameActionAvailabilityService, the projection, AiDecisionEngine, the frontend).
- `TransmuteArtifactSearchEffect`: cost-shape; would be SearchLibraryEffect(artifact, REVEAL_ONLY) + PutCardsOntoBattlefieldEffect(cardsThisWay(SEARCH, mana value <= the sacrificed artifact's)) + MayPayManaEffect.dynamic(difference) over the rest, but no card filter compares a mana value to ….
- `WebSlingingEffect`: Amazing Spider-Man's text is a keyword grant (each legendary coloured spell you cast has web-slinging {G}{W}{U}, CR 702.188a), not a plain alternative cost: a cast using it is a web-slinging cast (Scarlet Spider's WebSlingingReturnedCreatureManaValue reads ….

#### A delayed trigger shape (25)

Unblocked by putting the old delayed mechanisms onto `RegisterDelayedStepTriggerEffect` / `RegisterDelayedEventTriggerEffect`.

- `ChosenNameSpellCastTriggerEffect`: the triage's RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(CardHasSourceChosenNamePredicate) reads the Saga's chosen name at cast time and finds none once Medomai's Prophecy left.
- `ConjureDuplicateOfTriggeringCardIntoHandEffect`: the card axis: copies the triggering card's runtime card with a delayed discard, unlike the printing lookup of its sibling.
- `CreateTokenAndLinkToSourceEffect`: the token step records CREATE_TOKEN, but the source link and the per-token delayed triggers have no step over createdThisResolution().
- `DealDamageToDamageSourceCreatureOrSpellControllerEffect`: Tephraderm: DamageTrigger's damageSourceFilter is judged only by a delayed ability's collector and has no spell-source form, so the card's two abilities (a creature source, a spell source) can't be two dealtDamage() triggers yet.
- `ExileRandomInstantOrSorceryFromGraveyardAndCastNextUpkeepEffect`: 'target card chosen at random' plus a next-upkeep cast delayed trigger bound to the exiled card (Power Pack).
- `ExileSelfAtEndStepEffect`: delayed (DelayedPermanentActions) and has the legacy source-to-targetId fallback; no target sibling on the same mechanism (as 5a's DestroySelfAtEndStepEffect).
- `NecropotenceSetAsideTopCardEffect`: Necropotence: the steps exist (ExileTopCardOfOwnLibraryEffect.of(you()).exiledFaceDown() + RegisterDelayedStepTriggerEffect.aboutCardAtNext(your end step, cardsThisWay(EXILE), PutCardsIntoHandEffect)), but neither is a CardDrawingEffect, which ….
- `PhaseOutAttackingCreatureAtEndOfCombatEffect`: delayed end-of-combat phase-out via TemporaryGlobalTriggeredAbility (payload now PhaseOutEffect(named(id))); waits for the delayed-mechanism unification.
- `PutAllCardsExiledWithSourceIntoOwnersHandsAndDiscardAtNextTurnEndStepEffect`: no discard over a CardSubject for a delayed ability about cards put into a hand; one card (Kardum).
- `PutCommanderFromCommandZoneOntoBattlefieldEffect`: the command-zone subject exists; left: a delayed ability about what the put step put and a return-to-command-zone effect; one card (Hellkite Courser).
- `PutLesserManaValueCreatureFromHandOrCommandZoneAndReturnAuraEffect`: one choice over two zones and a delayed return attached to what the put step put; one card (Next of Kin).
- `PutMinusOneCounterOnSourceAtEndOfCombatEffect`: an end-of-combat delayed ability about the source: waits for the delayed-mechanism unification noted in 5a, a redesign outside this plan.
- `PutSelfOnTopOfLibraryAtEndOfCombatEffect`: an end-of-combat DelayedPermanentAction: waits for the delayed-mechanism unification noted in 5a, a redesign outside this plan.
- `RegisterDrawCardsAtNextEndStepEffect`: registers a delayed draw; EndStepDrawRecipient is you()/triggeringPlayer(), convert with the delayed-trigger work.
- `RegisterDrawCardsAtNextUpkeepEffect`: registers a delayed draw; UpkeepDrawRecipient needs controllerOf(targetSpell()) and ownerOf(targetCards()).
- `ResolveDelayedPermanentActionEffect`: no card (engine-built payload of DelayedPermanentActions' delayed sacrifice, destroy and exile): goes with the delayed-mechanism unification onto RegisterDelayed* (5a's blocked rows).
- `ResolvePendingExileReturnEffect`: no card (engine-built payload of PendingExileReturns, the exile-until returns; its exile-entry version is the stay check): goes with the delayed-mechanism unification onto RegisterDelayed*.
- `ReturnCombatOpponentToHandAtEndOfCombatEffect`: schedules a TemporaryGlobalTriggeredAbility with a baked ReturnToHandEffect.target(), not DelayedPermanentActions; fold after the delayed-mechanism unification noted in 5a.
- `ReturnEnchantedCreatureAndSelfToHandAtEndOfCombatEffect`: one delayed trigger returning Aura and host simultaneously (TemporaryGlobalTriggeredAbility); scheduling each through DelayedPermanentActions would split the event.
- `SacrificeAtEndOfCombatEffect`: delayed end-of-combat ability with a damage rider.
- `SacrificeCreatedPermanentsAtNextTurnEndStepEffect`: Kav Landseeker's 'at the beginning of the end step on your next turn, sacrifice that token' (its ruling: every token the replacement adds too) needs a sacrifice over a set of created permanents in a delayed ability waiting for a later turn: ….
- `SacrificeOwnCreaturesAtEndStepEffect`: captures a set into one DelayedPermanentActions trigger; its siblings schedule one TemporaryGlobalTriggeredAbility each (5j): one scheduling path first.
- `SacrificeSelfAtEndStepEffect`: delayed: TemporaryGlobalTriggeredAbility, not DelayedPermanentActions (see 5a).
- `SacrificeSelfAtNextCleanupEffect`: delayed cleanup-step sacrifice.
- `SacrificeTargetPermanentThenDealPowerDamageToAnyTargetEffect`: the delayed trigger's 'that Vehicle' rides as the entry's targetId; SacrificeSelfEffect's target() would declare a target; Goblin Crash Pilot.

#### Next-draw replacement payloads (DrawService) (24)

The payload is read inline by `DrawService`; unblocked by a "this draw was replaced" record there.

- `AbundanceDrawReplacementEffect`: Abundance: an optional static draw replacement (land or nonland, reveal until, rest on the bottom) whose payload DrawService runs inline; a payload-carrying draw replacement is run 32's DrawService replacement-pass redesign.
- `ArchmageAscensionDrawReplacementEffect`: Archmage Ascension: an optional draw replacement (search for any card) active at six quest counters, whose payload DrawService runs inline (DrawReplacementKind.ARCHMAGE_ASCENSION).
- `BreathstealersCryptDrawReplacementEffect`: Breathstealer's Crypt: every player's draw is followed by a reveal and a pay-3-life-or-discard for a creature, run inline by DrawService and BreathstealersCryptDrawReplacementHandler.
- `ChainsOfMephistophelesDrawReplacementEffect`: Chains of Mephistopheles, Magus of the Chains: a draw replacement (discard then draw, else mill) on every draw but the first of a draw step, run inline by DrawService with its per-player application count; run 32's DrawService replacement-pass redesign.
- `DrawPerSourceCounterThenDamageEffect`: 'the number of cards they drew this way' is AmountThisWay(DRAW), but DrawCardEffectHandler records no cards when a draw is replaced by more draws (Alhammarret's Archive), so the damage would be 0 where the old cardsDrawnThisTurn count deals it. Unblocked by DR-1: the DRAW step now records a replacement's draws.
- `EachOpponentDrawsCardEffect`: 4 card files moved to DrawCardEffect(1, eachOpponent()); Struggle for Project Purity stays: its "for each card drawn this way" counts a replacement's extra cards here, the survivor records none for a replaced draw (the owner's replaced-draw question, D14 ….
- `EachPlayerReturnsPermanentToHandEffect`: record unused but its handler's beginReplacement/completeChoice serve Words of Wind via DrawService, MultiPermanentChoiceHandlerService.
- `IslandSanctuaryEffect`: Island Sanctuary: a draw-step 'instead you may skip that draw. If you do, [payload]' marker dispatched by DrawReplacementKind in MayMiscHandlerService (the payload: a floated CreaturesCantAttackControllerUnlessPredicateEffect, flying or islandwalk, ….
- `ObstinateFamiliarDrawReplacementEffect`: Obstinate Familiar: 'if you would draw a card, you may skip that draw instead', a MaySkipDrawReplacementEffect marker dispatched by DrawReplacementKind in MayMiscHandlerService.
- `ParallelThoughtsDrawReplacementEffect`: Parallel Thoughts: 'you may instead put the top card of the face-down pile exiled with it into your hand' as a MaySkipDrawReplacementEffect marker dispatched by DrawReplacementKind (DrawService.resolveDrawFromExiledPile).
- `RegisterNextDrawCreateBearReplacementEffect`: next-draw replacement payload read by DrawService (Words of Wilding); same DrawService redesign as Mangara's Tome's row.
- `RegisterNextDrawDamageReplacementEffect`: next-draw replacement payload read by DrawService (Words of War), with its target and last-known source; same DrawService redesign.
- `RegisterNextDrawDiscardOpponentsReplacementEffect`: next-draw replacement payload read by DrawService (Words of Waste), prompts inside the draw; same DrawService redesign.
- `RegisterNextDrawExileTopCardMayPlayThisTurnEffect`: next-draw replacement payload read by DrawService (Urabrask, Heretic Praetor); same DrawService redesign.
- `RegisterNextDrawFromExiledPileReplacementEffect`: a next-draw replacement payload DrawService applies inline (Mangara's Tome); a generic 'instead of your next draw, [effects]' needs effects and their prompts run inside a draw: a DrawService replacement-pass redesign (step model), not this plan.
- `RegisterNextDrawFromOutsideGameReplacementEffect`: next-draw replacement payload read by DrawService (Ring of Ma'ruf), prompts inside the draw; same DrawService redesign.
- `RegisterNextDrawGainLifeReplacementEffect`: next-draw replacement payload read by DrawService (Words of Worship); same DrawService redesign.
- `RegisterNextDrawLookAtTopReplacementEffect`: next-draw replacement payload read by DrawService (Aladdin's Lamp), with its X; same DrawService redesign.
- `RegisterNextDrawReturnPermanentsReplacementEffect`: next-draw replacement payload read by DrawService (Words of Wind), each player's choice inside the draw; same DrawService redesign.
- `RevealDrawnCardAndBoostEquippedCreatureByManaValueEffect`: the reveal is of the card of an unreplaced draw (ruling 2022-06-10), which the DRAW step doesn't record: draw-replacement provenance in DrawService is outside this plan (Pact Weapon).
- `RevealDrawnCardAndRemoveLoyaltyCountersEffect`: the reveal is of the card of an unreplaced draw (ruling 2024-11-08), which the DRAW step doesn't record: draw-replacement provenance in DrawService is outside this plan (Jace, Mirror Mage).
- `SharedFateDrawReplacementEffect`: Shared Fate: a static draw replacement whose payload (exile the top card of an opponent's library face down, tracked per exiler) DrawService runs inline.
- `UnpredictableCycloneDrawReplacementEffect`: Unpredictable Cyclone: a draw replacement whose payload (exile until a shared card type, free cast, the rest to the bottom at random) DrawService runs inline: run 32's DrawService replacement-pass redesign, as Abundance and Shared Fate (Seen, not changed: its ….
- `ZursWeirdingDrawReplacementEffect`: Zur's Weirding: a draw replacement with a pay-life offer that DrawService runs inline (ReplaceSingleDrawEffect's ZURS_WEIRDING kind): run 32's DrawService replacement-pass redesign (Seen, not changed: only getOpponentId may pay, where the text says any other ….

#### Planar deck cards (13)

Unblocked by a planar-deck card subject with its reveal, bottom-order and planeswalk steps.

- `AllowPlayCardsExiledWithPlanarSourceEffect`: The Matrix of Time: plays cards linked to a face-up plane, which run 5's blocked ExileTopCardOfEachPlayersLibraryWithPlanarSourceEffect makes (the exile links only to a source permanent); waits with it for a link to the planar object.
- `AllPermanentsUntapDuringEachPlayersUntapStepEffect`: Horizon Boughs: the survivor's collector reads permanents and emblems only, its subject check allows you-sets, attached and source, and its set branch skips a source controlled by the active player.
- `DealDamageToAnyTargetThenDrawIfExcessDamageEffect`: excess damage to any creature dealt damage this way (redirects included); the damage primitives' excess read is the target's, planeswalkers and battles too; Vikya.
- `DealDamageToTargetAndTheirCreaturesEffect`: 7 of 8 cards split (DealDamageToTargetPlayerOrPlaneswalkerEffect + toCreaturesOfTargetedPlayer, one event); kept for Heart of Bogardan, an else-effect DestructionSupport.resolveForcedCostElseEffects runs synchronously with no target.
- `DealDamageToTargetAndUpToCreaturesThatPlayerControlsEffect`: two target groups (player or planeswalker, up to N creatures that player controls) and a can't-block rider; needs a multi-target-group damage primitive like Shellshock.
- `ExileRandomInstantOrSorceryFromTargetHandMayCastFreeEffect`: the random hand reveal exists; left: no exile step over a revealed hand card and the next-end-step return "if you haven't cast it" (Planeswalker's Mischief).
- `ExileTopCardOfEachPlayersLibraryWithPlanarSourceEffect`: linked to the planar object: the library exile links only to a source permanent (The Matrix of Time).
- `RevealPlanarCardsUntilFivePlanesEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom-in-any-order step over it); also a choice among them on top.
- `RevealPlanarCardsUntilPlaneAndPlaneswalkEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom-in-any-order step over it); also a planeswalk that does not depart.
- `RevealPlanarCardsUntilPlaneAndTriggerChaosEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom-in-any-order step over it); also a chaos-trigger step.
- `RevealPlanarCardsUntilTwoPlanesAndPlaneswalkEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom-in-any-order step over it); also a double planeswalk.
- `RevealTopPlanarCardMayPutOnBottomEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom step over it).
- `RevealTopPlanarCardsAndTriggerChaosEffect`: verdict corrected from unique: waits with the five other planar-deck reveals for a planar-deck card subject (its zone, a reveal step and a bottom-in-any-order step over it); also a chaos-trigger step.

#### Engine-built records (no card writes them) (10)

- `CastInvokeCalamityChosenSpellEffect`: engine-built half of Invoke Calamity's record (its per-selection router into the hand and graveyard free casts); goes with CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect.
- `DrawCardForPlayerEffect`: engine-built with a fixed player id (Seize the Spotlight, Cirdan the Shipwright); not a subject.
- `DrawUpToNCardsEffect`: different verb (draw up to N, a choice); DrawUpToRecipient is engine-built only, OPPONENT needs a single-opponent read.
- `LoseLifeToOpponentsWhoCastNamedSpellThisTurnEffect`: engine-built filtered each-opponent; needs a filtered each subject.
- `NihiloorTapAndStealEffect`: no card (engine-built by NihiloorEnterEffectHandler): the per-opponent tap choice and reflexive steal of Nihiloor; goes with NihiloorEnterEffect.
- `SourceFightsTargetCreatureControlledByPlayerEffect`: engine-built for Strax's reflexive ability; folding it needs a reflexive 'that player' read from playersThisWay(CHOOSE) (a QueueReflexiveAbilityEffect option or a target predicate over carried step results) that only Strax would set.
- `SourcePermanentControllerLosesLifeEffect`: engine-built with a fixed player id; not a subject.
- `TransmuteArtifactCardDispositionEffect`: Transmute Artifact's engine-built mover; waits with TransmuteArtifactSearchEffect.
- `TransmuteArtifactSelectedCardEffect`: Transmute Artifact's engine-built comparison; waits with TransmuteArtifactSearchEffect.
- `UnattachEquipmentIfAttachedToControlledCreatureEffect`: left: engine-built by ChooseEquipmentToUnattachEffectHandler and RegisterControlLossUnattachTriggerEffectHandler about a remembered Equipment; the fold needs a Condition 'that Equipment is attached to a creature you control', which no other record would use.

#### Out-of-battlefield characteristics (9)

Unblocked by a redesign of the out-of-battlefield characteristic queries.

- `AllCardsAreColorlessEffect`: Mycosynth Lattice: cards outside the battlefield and spells are colorless too (the outside-battlefield colour query): run 18's all-zones characteristic grant, waiting for the out-of-battlefield query redesign outside this plan.
- `AllPermanentsGainChosenColorEffect`: Painter's Servant: cards outside the battlefield and spells gain the colour too: run 18's all-zones characteristic grant, waiting for the out-of-battlefield query redesign outside this plan.
- `BecomeCreatureOutsideBattlefieldEffect`: Grist, the Hunger Tide: a characteristic outside the battlefield read by GameQueryService and DeckValidationService (SelfOutsideBattlefieldCreatureEffect, one implementer).
- `ControlledNonlandPermanentsAreColorEffect`: Celestial Dawn: its colour also applies to spells you control and nonland cards you own outside the battlefield (GameQueryService's outside-battlefield colour query): run 18's all-zones characteristic grant, waiting for the out-of-battlefield query redesign ….
- `GrantCardTypeToOwnCardsEffect`: an all-zones characteristic grant is read by each characteristic's own out-of-battlefield query through its capability (card types, creature types, land types, supertypes): one record needs those queries redesigned, outside this plan.
- `GrantCardTypeToOwnNonlandPermanentsEffect`: an all-zones characteristic grant is read by each characteristic's own out-of-battlefield query through its capability (card types, creature types, land types, supertypes): one record needs those queries redesigned, outside this plan.
- `GrantSubtypeToOwnCreaturesInAllZonesEffect`: an all-zones characteristic grant is read by each characteristic's own out-of-battlefield query through its capability (card types, creature types, land types, supertypes): one record needs those queries redesigned, outside this plan (Roshan).
- `GrantSubtypeToOwnLandsAndLandCardsEffect`: an all-zones characteristic grant is read by each characteristic's own out-of-battlefield query through its capability (card types, creature types, land types, supertypes): one record needs those queries redesigned, outside this plan (Dune Chanter).
- `GrantSupertypeToOwnLandsAndLandCardsEffect`: an all-zones characteristic grant is read by each characteristic's own out-of-battlefield query through its capability (card types, creature types, land types, supertypes): one record needs those queries redesigned, outside this plan (Rootpath Purifier: ….

#### A token controller on CreateTokenEffect (5)

Unblocked by a `PlayerSubject` token controller on `CreateTokenEffect` with the Esix, investigate and attack paths agreeing.

- `ChooseAttackTargetsForCreatedTokensEffect`: built at runtime by its handler's createdTokensAttack, called by CreateTokenEffectHandler, CreateTokenForTriggeringPlayerEffectHandler, CreateTokensAttackingEffectHandler, PayXManaCreateXTokensEffectHandler, PermanentChoiceTriggerHandlerService.
- `CreateTokenForPlayerEffect`: token-controller axis: CreateTokenEffect needs a PlayerSubject token controller first; paths differ (Esix offer via resolveForController vs direct applyCreateToken, investigate event, attack choice.
- `CreateTokenForSourceControllerEffect`: token-controller axis: CreateTokenEffect needs a PlayerSubject token controller first; paths differ (Esix offer via resolveForController vs direct applyCreateToken, investigate event, attack choice.
- `CreateTokenForTargetPlayerEffect`: token-controller axis: CreateTokenEffect needs a PlayerSubject token controller first; paths differ (Esix offer via resolveForController vs direct applyCreateToken, investigate event, attack choice.
- `CreateTokenForTriggeringPlayerEffect`: token-controller axis: CreateTokenEffect needs a PlayerSubject token controller first; paths differ (Esix offer via resolveForController vs direct applyCreateToken, investigate event, attack choice.

#### The owner's gift opponent (2)

Waits on the owner (no gift opponent is recorded; "Waiting on the owner" below).

- `EachOtherPlayerDrawsCardEffect`: the 4 non-gift files moved (Words of Wisdom, Deadpool Trading Card, Master of the Feast to DrawCardEffect(1, eachOpponent()); Baleful Mastery to ChoosePlayerEffect.opponent() + DrawCardEffect(1, playersThisWay(CHOOSE)), its multiplayer ruling).
- `TargetOpponentCreatesTokenEffect`: declares no target and derives the opponent (two players): the target or promised opponent must reach the entry before it can be a subject; also fires the gift-given event.

#### Other (each note names the missing part) (193)

- `ActivePlayerExilesCardFromGraveyardEffect`: "if the player doesn't" also covers an accepted exile from an empty graveyard: needs the player graveyard choice to record an EXILE step (Web of Inertia).
- `ActivePlayerRevealsUntilCreatureToBattlefieldRestToGraveyardEffect`: the handler now enters the creature through the entry batch (as-enters choices, a card that can't enter from the library stays there); still blocked on the record declaring Oath of Druids' player target.
- `AnimateControlledEnchantmentsEffect`: its 'as long as you control five or more enchantments' threshold would be an option only Starfield of Nyx sets; the reuse path, ConditionalEffect(ControlsPermanentCount(5, enchantment), survivor), needs that condition board-stable (ConditionBoardStability is ….
- `AttachOneOfEquipmentToSamuraiEffect`: left (Gilgamesh): 'attach one of them to a Samurai you control' makes two choices in one resolution (a Samurai that could take any one of the picked Equipment, then one of the Equipment that fits it).
- `AttachTargetEquipmentToCreatedPermanentEffect`: left: LivingWeaponEffectHandler builds its source form for every living-weapon card (the triage's 'no maker' was wrong); folding Grip alone leaves the record.
- `AwardManaOfColorsInGraveyardEffect`: Corrupted Grafstone's colours of graveyard cards would be a ManaSpendRestriction value only it sets, and the survivor's land-replacement amount ignores CR 106.5 (no colour, no mana).
- `AwardManaOfSourceCardColorsEffect`: Wrath of Sod's manabond grant: the survivor's SOURCE_PERMANENT_COLORS (Katilda) has no potential-mana model of the source's current colours (the record's estimate facets and availableManaColors), and its land-replacement amount is 1 for a colourless source ….
- `BattleAngelsOfTyrEffect`: Battle Angels of Tyr: the split needs three Conditions on the damaged player, more cards in hand / lands / life than each other player (you included); subjects inside Conditions are outside this plan and each Condition would be its card's alone.
- `BecomeCopyOfChosenCreatureYouControlUntilEndOfTurnEffect`: Deepfathom Echo: ChoosePermanentsEffect keeps a lone chosen permanent as the source's chosen permanent, so a copy of a 'the chosen creature' card (Dauntless Bodyguard) would have a choice it never made; the choose step needs a no-keep form first.
- `BecomeCopyOfTargetCreatureEffect`: the optional copy runs through BecomeCopyOfTargetCreatureChoiceHandler (keeps its trigger, may keep color); the two siblings are mandatory with their own retention: a copy verb needs the "except" profile first (step 10).
- `BoostAllCreaturesExceptChosenTypeEffect`: ChooseCreatureTypeAtResolutionEffect + BoostAllCreaturesEffect(-3, -3, Not(PermanentHasTypeChosenThisResolutionPredicate)) says it, but BoostAllCreaturesEffect is no BoardWipeEffect, so Crippling Fear would lose the sweepsBoard view SpellEvaluator's phase and ….
- `BoostAndGrantKeywordToTriggeringAndSharingCreaturesUntilEndOfTurnEffect`: Haunted One's 'other creatures that share a creature type with it' uses the triggering creature's last-known types once it left (CR 608.2h); Subjects.otherPermanentsSharing reads live permanents only and would name nothing, a narrowing.
- `BoostByAttackCountEffect`: implements StaticCreatureBoostEffect, which five AI readers use; DynamicStaticBoostEffect has no such view, so the fold would change the AI's reading of Moraug and Rampaging Ursaguana.
- `BoostEquippedCreatureOfEnchantedEquipmentEffect`: Rune of Might, Rune of Speed: the Rune gives the Equipment the static ability (Oracle: it has Equipped creature gets ...), which ability loss removes (EnchantedEquipmentGrantSupport).
- `BoostNonHumanCreaturesByCreatureTypeCountEffect`: a creature-type-count amount of the amount source (changeling counts all, capped) would be read only by Diligent Zookeeper.
- `BoostOtherMulticoloredCreaturesByColorCountEffect`: a colour-count amount of the amount source would be read only by Knight of New Alara.
- `BoostOwnCreaturesAttackingPlayersByDefendingPlayerCreatureCountEffect`: needs per-boosted-creature amounts (step 10's boost merge, 5i) and a count of creatures controlled by the player that creature attacks, which only Jurin would read.
- `BoostTargetCreatureByTargetPlayerCountEffect`: Dark Salvation: the amount is read against another target group ('each Zombie that player controls'); same missing part as Orim's Thunder's blocked row (DestroyTargetPermanentThenDealManaValueDamageToTargetCreatureEffect), 2 classes.
- `CantBeBlockedByCreaturesWithPowerLessThanIslandCountEffect`: Kraken of the Straits: no predicate says 'power less than a count'; the at-most count predicates are not strict, and a new predicate only Kraken would use moves the special case.
- `CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect`: Invoke Calamity casts from a hand and a graveyard under one total mana-value cap with an exile-instead replacement; the cast-now queue (ExileFreeCastQueueSupport) casts only from exile, and the hand and graveyard free casts are two other flows ….
- `ChooseCardFromGraveyardAndConjureDuplicateIntoHandEffect`: no conjure-a-duplicate step over a CardSubject (with Holographic Double's; two classes); its choice is secret, where ChooseCardEffect names a graveyard card in the log (Nashi, Illusion Gadgeteer).
- `ChooseCounterTypeOnControlledCreatureThenPutOnOtherCreaturesEffect`: no recorded choice of a kind of counter among a permanent's; two classes with Aven Courier's (Contractual Safeguard).
- `ChooseCounterTypeOnControlledPermanentThenPutOnTargetPermanentEffect`: no recorded choice of a kind of counter among a permanent's; two classes with Contractual Safeguard's (Aven Courier).
- `ChooseCreatureCardFromHandAndConjureDuplicateIntoHandEffect`: ChooseCardEffect is its first half; no conjure-a-duplicate step over a CardSubject; two classes of the family with Nashi's (Holographic Double).
- `ChooseCreatureOnEnterEffect`: kept with EnchantedCreatureIsCopyOfChosenCreatureEffect (same static Aura path); its choice now drops a creature that can't be chosen (CR 608.2d).
- `ChooseKeptPermanentOfEachTypeThenSacrificeRestEffect`: different verb (keep one of each type, sacrifice the rest); its recipient became PlayerSubject players (each only).
- `ChooseNameAndNumberRevealLibraryDamageEffect`: no "exactly the chosen number" condition between a count and the entry's number and no reveal of a whole library; two classes with Scrying Glass's reveal (Mindblaze).
- `ChooseOneForTargetCreatureEffect`: the suspected defect does not exist (its cards have one target group, so the permanent form's group binding isn't needed, and its no-target return covers the up-to-one case).
- `ChooseOneForTargetPermanentEffect`: see ChooseOneForTargetCreatureEffect (per-mode AI polarity, the no-target prompt).
- `ChooseOpponentOnEnterEffect`: four entry paths read it (auto-choice of a sole opponent, the chooser it records, the put-onto-battlefield support, cleanup hand size); ChoosePlayerOnEnterEffect is read by one.
- `ConjureDarigaazShivanChampionSpellbookEffect`: left. Every part but one exists (ConjureCardsEffect.atRandomFrom(13 printings, intoExile()), PutCounterOnExiledCardsEffect(cardsThisWay(CONJURE), EGG, 3), withAbilities(the exile upkeep ability)).
- `ConjureDuplicateOfSourceCardIntoHandEffect`: the card axis: no source-card CardSubject, and it conjures the catalog printing with removed keywords.
- `ConjureDuplicateOfTargetExiledCardIntoHandEffect`: left. Each face folds onto ConjureCardsEffect.duplicateOf(targetCardExiledWithSource(filter), intoHand()) + the perpetual steps over cardsThisWay(CONJURE), but not at a clean point: (1) the specialize trigger is one made ability whose steps would each need ….
- `CopyTargetSpellOrAbilityEffect`: copies a targeted stack entry of any of those kinds with its own retarget choice (Return the Favor): one copy path with the triggering sibling first.
- `CopyTriggeringSpellOrAbilityEffect`: dispatches to three copy paths by what triggered (spell, activated, triggered ability), from the trigger snapshot; the target sibling has a fourth: one copy path first (step 10).
- `CreateTokenAttachedToDefendingPlayerEffect`: host is a player (defending player), not a PermanentSubject; folds once the attach verb takes a player host.
- `CreateTokenCopyOfSourceForEachOtherPlayerEffect`: token-controller axis of CreateTokenCopyOfTargetPermanentEffect (its createForTargetController flag is controllerOf(target())); the source copies belong with CreateTokenCopyOfSourceEffect (step 10).
- `CreateTokenCopyOfSourceForTargetPlayerEffect`: token-controller axis of CreateTokenCopyOfTargetPermanentEffect (its createForTargetController flag is controllerOf(target())); the source copies belong with CreateTokenCopyOfSourceEffect (step 10).
- `CreaturesMustAttackTargetPlayerUntilNextTurnEffect`: no card: the floating requirement payload two handlers make and AttackLegalityService reads.
- `DealDamageToAnyOtherTargetThenLockPlayerLifeGainEffect`: the can't-gain-life-for-the-rest-of-the-game records (PlayersCantGainLifeRestOfGameEffect, TargetPlayerCantGainLifeRestOfGameEffect) take no PlayerSubject; fold them first, then playersThisWay(DEAL_DAMAGE); Screaming Nemesis.
- `DealDamageToAnyTargetThenPerpetuallyGrantStaticEffectIfCreatureEffect`: the Perpetually* grants take no PermanentSubject; Melt Through.
- `DealDamageToAnyTargetThenPerpetuallyGrantStaticEffectsIfCreatureDamagedEffect`: the Perpetually* grants take no PermanentSubject (would read thisWay(DEAL_DAMAGE, creature)); Switchgrass Grazer.
- `DealDamageToCombatOpponentControllerEffect`: declares a harmful permanent target over a baked non-targeting entry; the survivor's controllerOf(target()) declares a benign one.
- `DealDamageToEachPlayerAndTheirCreaturesEqualToControlledCreatureCountEffect`: the creature damage is evaluated per controller; DealDamageToPermanentsTargetControlsEffect evaluates one amount; Incite Rebellion.
- `DealDamageToEnchantedPermanentControllerEffect`: its last-known chain (Aura snapshot, then recorded host controller, then baked targetId) and its enchanted-permanent-as-source swap differ from controllerOf(attached()) + dealtByTriggeringPermanent(); fold with tests for the Aura-gone cases.
- `DealDamageToTargetPlayerControlsCreaturesThenPerpetuallyBoostEffect`: PerpetuallyBoostTargetCreatureEffect takes no PermanentSubject; Chaos Balor.
- `DestroySelfAtEndStepEffect`: see DestroyTargetPermanentAtEndStepEffect; also has the legacy source-to-targetId fallback.
- `DestroySourceThenDealDamageToControllerEffect`: Voodoo Doll; tried SequenceEffect.of(DestroyTargetPermanentEffect(source()), DealDamageToPlayersEffect(CountersOnSource(PIN), you())): after the destroy the amount reads the entry's source snapshot taken when the ability triggered, so pin counters added in ….
- `DestroyTargetArtifactDealManaValueDamageToSourceEffect`: 'that artifact deals damage … to this creature' (Goblin Tinkerer): no damage step takes a departed target as the damage source.
- `DestroyTargetCreatureAndCreateTokenCopiesEffect`: Saw in Half's 'except their power is half that creature's power and their toughness is half its toughness, round up' is a copy exception (copiable values, CR 707.9b) from its last-known P/T.
- `DestroyTargetCreaturesThenPutCountersOnSourceIfOwnDestroyedEffect`: 'if a creature you controlled was destroyed this way' (Demonic Junker) needs a condition on the DESTROY outcome's players; toA(DESTROY, controlled by you) can't read a departed snapshot's controller.
- `DestroyTargetNonblackCreatureAndGainControlOfAttachedEquipmentEffect`: 'all Equipment that was attached to it' after the destroy (Murderous Spoils): attachmentsOf reads live hosts only.
- `DestroyTargetPermanentThenDealManaValueDamageToTargetCreatureEffect`: Orim's Thunder's kicked damage reads 'that permanent's' mana value from the other target group; TargetManaValue reads the damage effect's own target.
- `DestroyUpToOneNonbasicLandPerPlayerThenSearchEffect`: Krenko's Buzzcrusher: 'for each player, destroy up to one' needs ChoosePermanentsEffect.oneForEach with no minimum and a multi-choice prompt that can be declined (oneForEach is exactly one, a lone candidate taken unasked).
- `DestroyUpToOneTargetPermanentEffect`: up to one target: OptionalTargetEffect is a marker interface, so the survivor can't absorb it per instance.
- `DistantMemoriesEffect`: 'any opponent may have you put that card into your hand' asks each opponent in turn order until one does (ruling); no MayEffect chooser or loop asks several players in turn; today only the first other seat is asked (defect queued).
- `DoubleCombatDamageToCreaturesThisTurnEffect`: left: 'if a creature would deal combat damage to a creature' is every controller's creatures as sources and creature recipients only, a source set and a scope no source doubler has (each set by Blind Fury alone).
- `DoubleDamageFromTargetPermanentThisTurnEffect`: left: Overblaze's doubling is a resolved spell's effect on the permanent, not an ability it gains (a layer-6 grant of DoubleDamageFromCreaturesEffect(source()) would end under Humility).
- `DrainLifeFromDyingCreatureOwnerEffect`: is ownerOf(triggering()) plus a fixed gain (gains the amount even when no life is lost) and a graveyard-owner lookup; not LoseLifeEffect's drain.
- `DrawCardIfEventValueAtLeastEffect`: ConditionalEffect(EventValueAtLeast(n), DrawCardEffect()) says it, but hides the CardDrawingEffect that BoardEvaluator.activatedAbilityThreat and HardAiDecisionEngine.isGoodTimingForAbility read on Black Panther's activated ability.
- `EachDestroyedPermanentControllerGainsLifeEqualToManaValueEffect`: runs 17-18: Seeds of Innocence. AmountThisWay(DESTROY, MANA_VALUE).includingUnremoved().controlledByYou() would name the set, but the record gains life once per artifact (one life-gain event each.
- `EachPlayerChoosesCardFromGraveyardToBattlefieldEffect`: the each-graveyard batch (PendingGraveyardReturnBatch) has no exile-if-it-leaves rider for the target-player sibling; differs in riders, not only in whose graveyard.
- `EachPlayerChoosesCreatureThenSacrificesRestEffect`: handler's completeChoice called by MultiPermanentChoiceHandlerService; the whole flow (choice context, completion) looks dead.
- `EachPlayerExilesTopCardMayPlayUntilNextEndStepEffect`: the permission is each owner's and ends at the controller's next end step: AllowPlayCardsFromExileEffect ends a duration on its holder's clock; two cards (Rocco, Memory Vessel).
- `EachPlayerExilesTopCardsMayPlayUntilNextTurnEffect`: as Rocco's: each owner plays until the controller's next turn; two cards (Memory Vessel).
- `EachPlayerTakesDamageUnlessPaysEffect`: left with Stench of Evil's record, its only builder.
- `EachTargetPlayerGainsLifeEffect`: amount evaluated once in the caster's context (Reward the Faithful reads your permanents) where a target-player GainLifeEffect re-bases it per target; and the AI scores it as own gain.
- `EcologicalAppreciationEffect`: Ecological Appreciation: needs a library-and-graveyard search step recording SEARCH (different names, mana value X or less; Doomsday holds the only other such pool).
- `EnchantedCreatureDealsDamageToTargetCreatureEffect`: fixed amount from the Aura's host (own departed-snapshot chain); the power survivor has no amount component.
- `EnchantedCreatureDealsPowerDamageToAnyTargetEffect`: any-target recipient (see TargetCreatureDealsPowerDamageToAnyTargetEffect) with its own triggering-or-attached last-known chain.
- `EnchantedCreatureIsCopyOfChosenCreatureEffect`: Metamorphic Alteration's 'enchanted creature is a copy of the chosen creature' is a static ability kept by AuraCopyService while attached, not a resolution.
- `EpicExperimentEffect`: 'put all cards exiled this way that weren't cast into your graveyard' is a remainder option only Epic Experiment would set on ExileTopCardsAndMayCastSpellsEffect, which records no EXILE step a later put step could read.
- `ErestorOfTheCouncilEffect`: reads the triggering vote (StackEntry.getTriggeringVotingResult, the 'players finish voting' event), not a VOTE step of its own entry.
- `ExileAllButBottomCardsOfEachLibraryFaceDownEffect`: the library exile has no face-down option and evaluates one count for every player, not each library size less six (Doomsday Excruciator).
- `ExileAnyNumberOfOwnGraveyardCardsThenEffect`: no any-number choice on the own-graveyard exile step (Specter of Mortality; as Winter).
- `ExileDyingCreatureAndCreateSpiritTokenCopyEffect`: the token's link to the exiled card and a copy of the creature as it last existed (Hofri Ghostforge; as Timothar).
- `ExileDyingInstantOrSorceryAndMayCastUntilNextTurnEffect`: 'exile it if it's an instant or sorcery card' needs a filter on the triggering-card exile (Cryptic Pursuit).
- `ExileMatchingCardsFromTargetPlayerHandEffect`: a filter on ExileTargetPlayerHandEffect would be set only by Thought Distortion (guard rail).
- `ExileOpponentsGraveyardsAndCreateArtifactTokenCopyEffect`: a reflexive target among the cards exiled this way: no target filter over cardsThisWay (Espers to Magicite).
- `ExileRandomInstantOrSorceryFromGraveyardAndMayCastFreeEffect`: the random step exists; the cast-now step (MayCastDiscardedCardWithoutPayingManaCostEffect) has no exile-instead-of-graveyard rider, which only Storm of Memories would set.
- `ExileSacrificedPermanentWithSourceEffect`: ExileTriggeringCardFromGraveyardEffect would express it with a source link and the sacrificed snapshot's card; the token rider is a ConditionalEffect (Prowling Geistcatcher, Bag of Devouring).
- `ExileSourceAndCreaturesAndPlaneswalkersWithManaValueAtMostSourceCountersEffect`: graveyard cards exiled with the permanents; no graveyard-set exile primitive; Sphere of Annihilation.
- `ExileSourceAndTopCardChooseOneMayPlayUntilNextTurnEffect`: a choice group on the permission over two exile steps' cards (Flameskull; as Lara Croft).
- `ExileSourceCardFromGraveyardAndCollectEvidenceEffect`: collect evidence records no step for "if you do" and its feasibility is checked before the exile (Lamplight Phoenix).
- `ExileTargetCreatureAndReturnAtNextEndStepEffect`: harmful creature spec and RemovalEffect where FlickerEffect's target is benign permanent: decide which is right before folding into FlickerEffect.exileTargetReturnAtEndStep.
- `ExileTargetCreatureCardFromGraveyardDealPowerDamageToSourceEffect`: the exiled card is the damage source: no damage step whose source is a CardSubject (Selfless Exorcist).
- `ExileTargetCreatureCardFromGraveyardPutPowerCountersEffect`: the any-graveyard target path reads every target of the entry: no target-group component for the fused spell (Flesh // Blood).
- `ExileTargetCreaturesAndControllersGainLifeEqualToPowerEffect`: Luminate Primordial only: each target's controller gains that creature's power (a per-object amount); run 9 split Swords to Plowshares, Avenger en-Dal, Captain Marvel as ExileTargetPermanentEffect + GainLifeEffect(TargetPower | TargetToughness, ….
- `ExileTargetGraveyardCardsAndSeparateIntoPilesEffect`: no separate-into-piles step over cardsThisWay(EXILE).
- `ExileTargetNonlandPermanentIfManaValueAtMostConvergeEffect`: ConditionalEffect(TargetPermanentManaValueAtMostColorsSpent, exile) expresses it, but the AI's removal scoring does not look inside a ConditionalEffect (Prismatic Ending).
- `ExileTargetPermanentAndCreateTokenCopyEffect`: token copy of a departed target needs CreateTokenCopyOfTargetPermanentEffect to read the exiled card's last-known copiable values; Dedicated Dollmaker, Kaya, Nemesis Trap.
- `ExileTargetPermanentAndGrantControllerCastPermissionUntilNextTurnEffect`: needs a cast-permission grant on the cards exiled this way; Hurl Through Hell.
- `ExileTargetPermanentAndTrackWithSourceAndAllowPlayEffect`: needs the source link on ExileTargetPermanentEffect the step-8 closing summary names, then AllowPlayCardsFromExileEffect.whileExiled(...).playableByOwner() (Prowl, Stoic Strategist).
- `ExileTargetPermanentThenEffect`: 20 of 25 cards split (runs 2-3); 5 left: seek (Fragment Reality, Obscura Polymorphist), incubate (Excise the Imperfect), counters LKI (Flay Essence), dealt-damage LKI (Sold Out).
- `ExileTargetPlayerAttackingCreaturesAndSearchBasicLandsToBattlefieldTappedEffect`: SearchLibraryEffect has no "that player may search for that many" that may search at zero and skips the shuffle when declined; with Winds of Abandon two cards (Settle the Wreckage).
- `ExileTargetPlayerGraveyardCardsEffect`: X cards targeted in one target player's graveyard plus per-card life riders; no exile step targets 'cards from target player's graveyard' (Suffer the Past).
- `ExileTopCardOfTargetOpponentLibraryWithArtifactThresholdEffect`: the cast-now offer is capped per face of an Adventurer card beside a timed permission: no such option on the cast-now step (Rashmi and Ragavan).
- `ExileTopCardsAndSuspendNonlandsWithManaValueEffect`: PutTimeCountersAndGainSuspendEffect takes a fixed count; the counters equal each card's mana value (The Parting of the Ways).
- `ExileTopCardsMayPlayThisTurnAndPutTimeCountersOnSuspendedCardsEffect`: time counters only on exiled cards that already have suspend: no such option on the suspend step (Ecstatic Beauty).
- `ExileTopCardsOfTargetOpponentCreateTokenPerChosenColorEffect`: no choose-a-color step before the exile and no card predicate reading that choice (Oona).
- `ExileTopCardsUntilPermanentCountToBattlefieldEffect`: exile until N permanent cards, then put them onto the battlefield: no counting until-step and no battlefield step over a CardSubject (Auspicious Starrix).
- `ExileTopCardsWithLukkaPermissionEffect`: with LukkaExileCastPermissionEffect (Lukka, Coppercoat Outcast): mayOnlyCast(creature) would stop casting an exiled adventurer card as its Adventure (ruling 2020-04-17).
- `ExileTopUntilNonlandMayCastWithoutPayingManaCostEffect`: the rider of DestroyTargetPermanentThenEffect run as the destroyed permanent's controller: the cast-now step offers the card to the resolving controller only (Transforming Flourish).
- `ExileTopUntilNonlandOfDamagedPlayerMayCastForLifeThisTurnEffect`: the exile-until step exists; the cast-now-for-life option exists only on the library primitive (Bismuth Mindrender).
- `ExileUpToCombatDamageCardsFromGraveyardEffect`: ExileGraveyardCardsEffect's target count is fixed; the trigger's damage sets this one (Froghemoth).
- `FatesealEffect`: ScryEffect lets the controller arrange only a targeted library (decisionMaker is read for targetPlayer() only, and an untargeted library is arranged by its owner), and its untargeted no-trigger log is clash's.
- `GainAbilitiesOfLastChosenExiledCardEffect`: needs a 'the last chosen card, still exiled with this' CardSubject (Permanent.lastChosenExiledCard) that only Koh would set, and its gained exile and return links rewritten together (CR 607.5); with Idris's triggered-abilities option once a second user appears.
- `GainControlOfAllPermanentsMatchingEffect`: its follow-ups read the permanents gained; no GAIN_CONTROL step kind.
- `GainControlOfAllPermanentsTargetPlayerControlsEffect`: its follow-ups read the permanents gained; no GAIN_CONTROL step kind.
- `GainControlOfAuraAttachedPermanentEffect`: Eriette, the Beguiler: GainControlOfTargetEffect would need a duration that tracks the triggering Aura's attachment, not the source's; its WHILE_ATTACHED should be the resolution form (Seen, not changed).
- `GainControlOfCreaturesOfChosenTypeIfMoreThanEachOtherPlayerEffect`: Peer Pressure: ControllerControlsMorePermanentsThanEachOtherPlayer has no permanent filter and APlayerControlsMoreCreaturesThanEachOtherPlayer asks about any player; a filter only Peer Pressure would set.
- `GainControlOfEnchantedPermanentEffect`: the record is the payload of the floating control effect (LayerClassifier, FloatingContinuousEffect, CreatureControlService read it): a fold changes the layer readers.
- `GainControlOfEnchantedTargetEffect`: the record is the payload of the floating control effect (LayerClassifier, FloatingContinuousEffect, CreatureControlService read it): a fold changes the layer readers.
- `GoadCreaturesUntilNextTurnEffect`: a floating rule over a predicate evaluated continuously, also requirement-only (Kardur); not the locked goad designation of the target head: step 10.
- `GrantAllCreatureTypesToOwnCreaturesEffect`: the static and until-end-of-turn changeling record; the Oko sibling never ends and grants types only.
- `GrantOffspringToWhiteCreatureCardInHandEffect`: no perpetual offspring grant over cardsThisWay(CHOOSE): recount with the perpetual verbs in the Perpetually run (Cottontail Caretaker).
- `GrantProtectionChoiceToControllerAndPermanentsUntilEndOfTurnEffect`: the color-choice protection step grants to permanents only: a player recipient through the choice's completion; two classes (Seht's Tiger, Faith's Shield).
- `GrantProtectionChoiceToControllerUntilEndOfTurnEffect`: the color-choice protection step grants to permanents only: a player recipient through the choice's completion; two classes (Seht's Tiger, Faith's Shield).
- `GrantSubtypeToTargetCreatureEffect`: not folded: needs an overriding component on GrantSubtypeUntilEndOfTurnEffect, the PERMANENT path's layer equivalence checked, Goatnapper's perpetual half split off, and a per-mode AI polarity rule (HARMFUL vs NEUTRAL today).
- `GraveEndeavorEffect`: left: 'return ... with a number of +1/+1 counters equal to that result' enters with the counters through ReturnCardFromGraveyardEffect's int plusOneCounterCount (carried by its choice prompt); a DynamicAmount count there would be set by it alone.
- `GuidedPassageEffect`: ChooseCardEffect.oneOfEach asks category by category, so a land creature taken as the creature can leave the land choice empty, where today's one prompt validates the whole set (GuidedPassageTest's land-creature cases).
- `HeistTargetLibraryEffect`: one keyword action with two prompts (HeistCardChoice here, LibrarySearch HEIST there): unify the prompt and completion first.
- `HeistTargetOpponentLibraryEffect`: one keyword action with two prompts (HeistCardChoice here, LibrarySearch HEIST there): unify the prompt and completion first.
- `HuntedByTheFamilyEffect`: Hunted by The Family: 'for each of them, that creature's controller faces a villainous choice' about that creature: TargetPlayerChoosesOneEffect.villainousChoiceFacedBy faces players, and no per-target loop binds the options to one target (kin of Kaboom!'s ….
- `LibraryOwner`: enum kept (CONTROLLER, ENCHANTED_PERMANENT_CONTROLLER) only for the TopCardOfLibraryType / TopCardOfLibraryMatchesPredicate conditions: subjects in conditions are a follow-up.
- `LookAtTopCardsHandBottomExileEffect`: as LookAtTopCardsHandTopBottomEffect: the prompt fold needs client work (game.component's handBottomExile flow).
- `LookAtTopCardsMayRevealMatchingToHandThenMayPutOntoBattlefieldEffect`: Break Out: the survivor's selected-card follow-up runs after the card is in the hand, and its battlefield-else-hand path offers only cards that may go onto the battlefield.
- `LukkaExileCastPermissionEffect`: ExileTopCardMayPlayThisTurnEffect.mayOnlyCast(creature) gives the permission to creature cards but also limits the cast to creature spells, while Lukka's ruling lets an adventurer card be cast as its Adventure.
- `ManaEchoesEffect`: AwardManaEffect(PermanentCount(creature + PermanentSharesCreatureTypeWithTriggeringPermanentPredicate)) can't say it: AmountEvaluationService.countPermanents' FilterContext carries no triggering permanent, and the predicate's last-known read is only the leave ….
- `ManifestDreadXTimesThenPutCountersEffect`: Valgavoth's Onslaught: RepeatEffect(X, ManifestDreadEffect.forController()) + counters over thisWay(MANIFEST) needs the repetitions to add to one MANIFEST step: ManifestDreadEffect's completion (LibraryChoiceHandlerService.resolveManifestChoice) records ….
- `MugEffect`: Locke, Treasure Hunter: the steps exist (MillEffect(1, eachPlayer()) recording MILL; ConditionalEffect(HappenedThisWay.toACard(MILL, land), CreateTokenEffect.ofTreasureToken(1))).
- `MultiplyCombatDamageFromTargetCreatureToOpponentsUntilNextTurnEffect`: left: 'one of your opponents' is the opponents of the ability's controller (the float's controller), not the creature's controller's; DoubleDamageFromCreaturesEffect would need a multiplier and a caster's-opponents recipient scope, each set by it alone.
- `MustBlockTargetCreatureEffect`: two positional targets (blocker and blocked); MustBlockSourceEffect is also its floating payload: merge in step 10.
- `OpponentChoosesCreatureTheyControlTokenCopyEffect`: handler's completeChoice called by PermanentChoiceBattlefieldHandlerService; the whole flow (choice context, completion) looks dead.
- `OpponentMayReturnExiledCardOrDrawEffect`: Distant Memories' payload; waits with DistantMemoriesEffect for an any-opponent-in-turn may.
- `OwnLandsGainAllBasicLandTypesUntilEndOfTurnEffect`: Energybending's skip of a type the land has of its own guards against the survivor's in-addition path granting an explicit mana ability beside the intrinsic one (CR 305.6).
- `PackHuntEffect`: Master of the Wild Hunt: 'tap all untapped Wolves you control; each Wolf tapped this way deals damage equal to its power to target creature.
- `PerpetuallyEnterTappedChosenCardEffect`: Boareskyr Tollkeeper's record is already a step after the CHOOSE (reads the chosen card); 'perpetually gains This permanent enters tapped' as an ability needs the entry path to read a perpetual static ability.
- `PerpetuallyGrantTriggeredAbilityToMatchingCardsEffect`: Seething Skitter-Priest's permanent half: the permanent-set grant survivor (PerpetuallyGrantTriggeredAbilityToTargetCreatureEffect over a set) grants once (Antique Collector), while each Skitter-Priest grant is its own instance (CR 113.2c).
- `PhyrexianPortalEffect`: RevealTopCardsAndSeparateEffect reveals the cards and keeps at most one pile face down; Phyrexian Portal's opponent only looks, and both piles are face down: an option only it would set.
- `PlayerCantCastSpellsAndAttackWithCreaturesEffect`: the floated payload of TargetOpponentChoosesPlayerForRestrictionEffect (Choose Your Champion), read by CastingPermissionService and AttackLegalityService; it goes with that record.
- `PreventAllDamageToAttachedCreatureEffect`: prevents damage to a player, its sibling to a permanent: different recipient types and pipelines.
- `PreventAllDamageToControllerEffect`: prevents damage to a player, its sibling to a permanent: different recipient types and pipelines.
- `PreventFixedDamagePerSourceToControllerEffect`: recipient is a player here and a permanent in its sibling, each read by its own damage pipeline.
- `PreventFixedDamagePerSourceToSelfEffect`: recipient is a player here and a permanent in its sibling, each read by its own damage pipeline.
- `ProtectionFromNonSubtypeCreaturesEffect`: the survivor judges battlefield permanents only, while 'protection from non-Spirit creatures' (Harbinger of Spring, Spare from Evil) also covers creature spells and cards on the stack (the record's card path, changeling read).
- `PutCageCounterOnExiledCardWithSourceEffect`: engine payload of the cage-counter exile: that choice records no EXILE for PutCounterOnExiledCardsEffect.
- `PutChosenCardFromHandIntoGraveyardEffect`: engine payload of the fused seek-three handler (its family's split); the graveyard step moves no hand card; one maker.
- `PutDiscardedCardOnTopOfLibraryThenBattlefieldEffect`: engine payload of a fused exile-discard-return handler; its discard is no step of the entry.
- `PutFaceUpExiledCardOwnedByTargetIntoGraveyardEffect`: also Binding Negotiation's decline payload, which needs a face-up qualifier on exiledCards(); two makers.
- `PutTopCardOfTargetLibraryOnBottomEffect`: engine may payload of the look-at-top handler, which records no card for a step to name.
- `RandomPlayerThenFightsTargetCreatureEffect`: Strax, Sontaran Nurse: the split needs the reflexive ability's target filter to read the carried playersThisWay(CHOOSE); that option has only this user (with SourceFightsTargetCreatureControlledByPlayerEffect).
- `ReboundCastFromExileEffect`: built at runtime by its handler's reboundAbility, called by StackResolutionService, ExileRandomInstantOrSorceryFromGraveyardAndCastNextUpkeepEffectHandler.
- `RedirectChosenColorSpellDamageToControllerEffect`: Harsh Judgment: a static redirection keyed by a source property (an instant or sorcery spell of the chosen colour), not by a source; SourceKeyedRedirectShield keys an object.
- `RedirectNextInstantOrSorceryDamageToControllerEffect`: Aegis of Honor: a floated one-shot redirection keyed by a source property (any instant or sorcery spell dealing damage as itself), not by a source; see Harsh Judgment's row: a source-filter key on SourceKeyedRedirectShield waits for a third card.
- `ResolveRiderForPlayerEffect`: Pain's Reward no longer uses it (split onto the BID step); it stays as DestroyTargetPermanentThenEffectHandler's rider step until that record's blocked cards (step 8) move.
- `ReturnDyingCreatureToBattlefieldEffect`: the same card by two paths: attach and steal tracking here, exile origin and a control effect there: one path first.
- `ReturnedPermanentReturnsTargetPermanentCardFromGraveyardEffect`: the made ability's source is now the spell (no source permanent; CR 603.7d), not the returned permanent. Still blocked for fold run 6c's reasons (Torpor Orb judged on the card, the mana-value bound). Jailbreak.
- `ReturnPermanentsOnCombatDamageToPlayerEffect`: Mistblade Shinobi is a targeted bounce now; left for Cephalid Constable: up to the damage many targets, declared through its own branch of the trigger queue (no event-value target count on ReturnToHandEffect).
- `ReturnSourceTransformedFromGraveyardAttachedToTargetPermanentEffect`: host is a player here and a permanent in its sibling, with their own target specs and rechecks.
- `ReturnSourceTransformedFromGraveyardAttachedToTargetPlayerEffect`: host is a player here and a permanent in its sibling, with their own target specs and rechecks.
- `ReturnTargetCreatureAndSameNameCardsFromGraveyardToBattlefieldEffect`: no CardSubject for the cards with the target card's name; its to-hand sibling moves through another path (Rat King, Verminister).
- `ReturnTargetCreatureAndSameNameCardsFromGraveyardToHandEffect`: no CardSubject for the cards with the target card's name; its battlefield sibling moves through another path (Echoing Return).
- `ReturnTargetCreatureCardsFromGraveyardToBattlefieldWithTotalPowerEffect`: the targeted reanimation head caps total mana value, not total power, which only this record would set (Nethroi, Reunion of the House).
- `ReturnTargetCreaturesUnlessControllersDrawEffect`: left: objects are targets, one draw per payer who chose it, all draws before the returns (its ruling; SourceControllerDrawsCost paid together draws once, Development's), and whether an opponent may choose 'you draw' when the caster can't draw isn't settled ….
- `ReturnTargetCreatureToHandAndCreateTokenCopyEffect`: the bounce + CreateTokenCopyOfTargetPermanentEffect would split, but the copy step copies the remembered card, not a face-down permanent's copiable values (CR 707.2) as this handler does; Supplant Form.
- `ReturnTargetPermanentsThenEffect`: 6 of 7 cards split (ReturnToHandEffect.target() + returned() gate / AmountThisWay(RETURN) / TargetManaValue / ungated 'Then').
- `RevealCardsChooseOneToCastEffect`: the target chooses which cards are looked at, then a free cast from that hand, which no step does (Extract Brain).
- `RevealCardsChooseOneToExileEffect`: the exile-from-hand continuation carries the permission for as long as you control the source and the any-mana rider (Taster of Wares).
- `RevealMatchingCardsFromTargetHandAndExileEffect`: the hand reveal and choice exist; left: exiling the chosen hand card with the draft by that player as its payload (Break Expectations).
- `RevealTopCardAndCounterTriggeringSpellIfMatchesEffect`: the REVEAL step exists now; left: CounterSpellEffect cannot name the triggering spell, and the match reads that spell as it last was (Counterbalance, Swindler's Scheme).
- `RevealTopCardOfOpponentLibraryAndBecomeCopyEffect`: the copy effects take no CardSubject (with the Nascent Metamorph record; two classes) (Shapeshifter's Marrow).
- `RevealTopCardsForCardTypesCastThisTurnEffect`: one choice for each card type found as it resolves: ChooseCardEffect's qualities are fixed on the card (with RevealTopCardsForVividEffect; two classes) (Hurkyl).
- `RevealTopCardsForVividEffect`: one choice for each color found as it resolves: ChooseCardEffect's qualities are fixed on the card (with Hurkyl's record; two classes) (Sanar).
- `RevealUntilNonlandBottomThenDealManaValueDamageEffect`: the reveal-until step and the library step exist (Erratic Explosion and Calibrated Blast would split); left: Kaboom!'s repeat of the whole process for each target in turn order, which keeps the record.
- `RiskyMoveEffect`: Risky Move: 'choose a creature you control and an opponent' is two CHOOSE steps (ChoosePermanentsEffect, ChoosePlayerEffect).
- `SacrificeEnchantedPermanentAndReattachSourceAuraEffect`: no 'attach the source Aura to a permanent that player controls' primitive after the sacrifice.
- `SacrificeOtherCreatureOrDamageEffect`: different verb (sacrifice or be dealt damage, asks); its recipient became a PlayerSubject player (you() or triggeringPlayer()).
- `SacrificePermanentAndReturnTargetCardsFromGraveyardEffect`: its cast-time graveyard targets are special-cased by class in SpellCastingService, TargetLegalityService and GameActionAvailabilityService; Victimize.
- `SacrificePermanentThenEffect`: run 7 split 111 of its 121 cards (SacrificePermanentsEffect + ConditionalEffect(sacrificed(), X | QueueReflexiveAbilityEffect(X))); kept for engine-internal uses (Forage, MayPayTapAndSacrificePermanent.
- `SacrificeSelfUnlessEscapedEffect`: conditional (not escaped) wrapper around SacrificeSelfEffect: a ConditionalEffect once an escaped condition exists (step 9).
- `SourcePermanentDealsPowerDamageToUpToOneTargetCreatureEffect`: carries the OptionalTargetEffect marker, which the survivor can't implement per shape.
- `TargetLandDealsDamageToTriggeringCreatureEffect`: fixed amount from a target land to the triggering creature; the power survivor has no amount component.
- `TargetOpponentMayDrawCardEffect`: Phelddagrif and Tataru Taru moved to MayEffect(DrawCardEffect(1, targetPlayerDeclaredElsewhere()), TARGET_PLAYER) and the chosen-target form went.
- `TargetPlayerChoosesCardFromGraveyardToBattlefieldEffect`: enters tapped and exile-if-it-leaves through its own immediate choice; the each-graveyard batch of the sibling has no such rider.
- `TargetPlayerChoosesCardsFromHandThenMayCastOneEffect`: handler's handleCardSelection called by TargetPlayerChoosesCardsFromHandChoiceInteractionHandler; the whole flow (pending interaction, AI strategy, projection) looks dead.
- `TargetPlayerDiscardsByConvergeEffect`: EffectResolution.hasConvergeEffect uses the class as the marker that snapshots converge into xValue; fold needs a converge DynamicAmount.
- `TargetPlayerExilesCardFromGraveyardEffect`: lifeGain and track riders of the graveyard-choice completion; the active-player sibling's decline branch needs an EXILE step recorded by this choice first.
- `TargetPlayerLosesGameEffect`: targetPlayer() with combat-damage-baked targetId plus an engine-bound playerId; folds into ControllerLosesGameEffect with a per-card triggeringPlayer mapping.
- `TargetPlayerReturnsCardFromGraveyardToHandEffect`: the target player chooses through its own path; the Oath of Ghouls sibling uses GraveyardReturnSupport: one path first.
- `TurnaboutEffect`: Turnabout: both choices are made on resolution (its ruling), so not a cast-time ChooseOneEffect; ChooseOneAtResolutionEffect declares a permanent target and resolves with an illegal target, where Turnabout's lone player target must be declared as a player and ….
- `TurnSourceFaceDownEffect`: two turn-face-down paths (the source one ends a copy, the target one skips double-faced cards): unify first, as face up.
- `TurnTargetCreatureFaceDownEffect`: two turn-face-down paths (the source one ends a copy, the target one skips double-faced cards): unify first, as face up.

---

## 17. Waiting on the owner (effect cleanup)

**Status:** open · **Found:** 2026-11-26, closing the effect cleanup (step 11)

The effect cleanup's plan and queues were deleted when it closed (2026-11-26). Their last versions:
`git show 3b0d60d42d4:effect-cleanup-refactor.md` (plan, Standing knowledge, the owner's decisions, step 10's Findings) and
`git show 3b0d60d42d4:effect-cleanup-queues.md` (fold queue, defect queue). What the cleanup built for card and engine authors is in
`agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict and
`python3 -I scripts/effect-inventory.py` the inventory.

50 items: every open question of the owner's and every orchestrator decision logged for the owner to review (the date is
the run's). An answer that changes play becomes a defect run (entry 18); one that confirms a decision just removes its line.

The full text of each item is in the cleanup plan's last version, `git show 3b0d60d42d4:effect-cleanup-refactor.md`: the open
questions under "The owner's open questions", the decisions under "The owner's decisions" (grep the run name), the T1 question in
"Step 10, run T1"; the defect lines in `git show 3b0d60d42d4:effect-cleanup-queues.md`.

#### Open questions

- 2026-11-25, face-down board views (`missing-features-to-do.md` entry 81): a player can't tell their own face-down permanents apart on the board or in id-only prompts; needs a per-viewer permanent view and client work.
- 2026-11-25, "if you do" after a replaced draw (defect run D14, line 17): a draw replaced by drawing more (Alhammarret's Archive) records no cards, so `HappenedThisWay.drew()` and `AmountThisWay(DRAW)` read nothing; `EachOpponentDrawsCardEffect` waits for it. Answered by rulings in DR-1 (2026-11-27): The Royal Scions ("If replacement effects cause you to draw five or more cards ... still triggers") and Ancient Excavation ("The number of cards that you actually drew") count a replacement's draws, so the DRAW step and `CardsDrawnThisResolution` now record them; Pact Weapon's ruling keeps "that card" for a draw no replacement changed. Nothing left to decide unless the owner disagrees.
- 2026-11-27, TK-1 (entry 18, lines S16 and L5): Asinine Antics and Twisted Sewer-Witch create one Role "attached to" each creature; when a replacement creates fewer Roles than creatures (the caster's Halving Season), which creatures get them? The engine spreads the Roles over the creatures in battlefield order (`AttachCreatedTokensToHostsEffectHandler`: Role i goes to creature i × creatures / Roles); neither CR 616.1 nor the Asinine Antics rulings say whether the creating player chooses.
- 2026-11-27, DR-1 (entry 18, line E6): "draw N cards, then discard one of them" (Casting of Bones, Krovikan Sorcerer, Soldevi Sage: `DiscardEffect`'s `onlyCardsDrawnThisResolution`) and `MayCastAnySpellFromHandWithoutPayingManaCostEffect.drawnCardsOnly` now offer every card the instruction drew, a replacement's draws included (a doubled draw used to offer none). That follows the count rulings (The Royal Scions, Ancient Excavation) and CR 614.6; only the singular "that card" readers (Pact Weapon, Jace, Mirror Mage) leave a replaced draw out (Pact Weapon's ruling). Is "them" right that way?
- 2026-11-27, PL-1 (entry 18, line S5): Gilded Ambusher "deals damage to them equal to the total mana value of the cards exiled
  this way": each opponent is dealt the total of their own two exiled cards (as now), or every opponent the total of all the cards
  exiled for every opponent? There is no ruling; the two readings differ only with two or more opponents.
- 2026-11-28, MC-2g (rules-fixes.md N93): a masked creature (Illusionary Mask) that bites or fights is turned face up before it
  deals the damage (its Oracle text: "instead it's turned face up and ... deals damage"), but the amount is the power read as the
  effect began, the face-down 2/2's (a fight reads both powers before either deals damage). Should "damage equal to its power"
  be its face-up power instead? Neither the card's rulings nor CR 614 says whether the replacement changes an amount already
  fixed.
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
- 2026-11-26, U7 Q5: Redirect Lightning stays on `PayLifeOrPayManaCost`.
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
- 2026-11-26, rest of step 10 Q6: `MakeAllCreaturesUnblockableEffect` stays out (CR 611.2c, Venser's ruling); `ExileGraveyardCardsEffect.eventValueFilter` stays; the survivor's log line wins.
- 2026-11-26, gated runs Q2 (U8): an X chosen while paying is made the entry's X (CR 107.3f).
- 2026-11-26, gated runs Q3 (U8): X = 0 declines, as before (no card observes the CR 118.12 difference).
- 2026-11-26, gated runs Q4 (U8): the strict question rule for "pay X" (asked unless the payer certainly can't pay X = 1); a rare extra prompt.
- 2026-11-26, gated runs Q5 (R2): Bogardan Phoenix's counter is put after it enters (its Oracle), not "enters with".
- 2026-11-26, gated runs Q6: the only player-facing changes beyond the rules are the survivors' log lines and U8's prompt text ("Pay {X}{R}?").

---

## 18. Rules defects seen during the effect cleanup

**Status:** open · **Found:** 2026-11-23 to 2026-11-26, the effect cleanup's defect queue; 2026-11-27 to 2026-11-28, the rules-fixes runs

The 252 defect lines this entry held were worked through by the rules-fixes runs (2026-11-27 to 2026-11-28). Their plan, every
run's Outcome and the lines they found (N1 to N100) are in `rules-fixes.md`; its history is `git log -- rules-fixes.md`, and the
run commits are `git log --oneline 0e1a0e686aa..75990c830da`. What the effect cleanup and the runs built for card and engine
authors is in `agent-docs/architecture/effect-building-blocks.md`; `scripts/effect-audit-ledger.csv` keeps every class's verdict.

**Problem.** 4 lines are left: what the runs didn't fix or drop. Each starts with its ID: a
letter and number refers to entry 18 at commit `0e1a0e686aa` (print them with the awk command under "Line IDs" in
`git show 75990c830da:rules-fixes.md`), an N number to that file's `N<n>` line. The run named after the ID is the one whose Outcome
left it. The owner answered every entry 17 question that held a line here (2026-11-28); the answers that change play are
written into their lines. Lines that need proper multiplayer move to `required-by-multiplayer.md` (the owner, 2026-11-28). The lines that were missing
features or redesigns rather than fixes moved out on 2026-11-28: M11, O81 and T13 to `required-by-multiplayer.md` entries 5 to 7;
N5, O86, O90 and O91 to `missing-features-to-do.md` entry 83, N80 and O47 to its entry 84, N77 to its entry 85; T1, L8, O33 and
N7 to entries 20 to 23 here. The latent lines (the owner, 2026-11-28): F2, N99, O60 and O76 fixed, O71 dropped (no
printed or implemented card has a mana ability that works from the graveyard, exile or the command zone), T5 moved to entry 24;
H1 dropped (no card reveals a card in its library, reorders that library and then reads the card again, CR
701.20d), and L11 moved to `missing-features-to-do.md` entry 86. P12 was fixed except for the library modal casts and Invasion of Alara,
which moved to entry 25. O13's spell-casting counter costs moved to entry 29.

**Why it matters.** Rules accuracy first (AGENTS.md); each line is behaviour the engine gets wrong or can't show.

**Proposed direction.** One group per run, failing tests first, each fix with its Oracle text, ruling or CR rule.

**Prompt to start it:**

```
Do refactors-to-do.md entry 18, group "<group>" (or line <ID>). For each line, read the Outcome of the run it names in
rules-fixes.md (git show 75990c830da:rules-fixes.md; the old line text is under "Line IDs", an N line under its run), then
confirm the defect with a failing test and fix it. Read AGENTS.md and agent-docs/ARCHITECTURE.md first; check Oracle text and
rulings with the Scryfall MCP and every CR number with get_rule. A line that turns out not to be a defect is removed with the reason in the report. Run only the touched test classes by FQCN.
Don't commit.
```



#### Other (4)

- O14 (CP-1): `hasLukkaExilePermission` matches a name starting "Lukka,", not the Lukka planeswalker type, because `CardSubtype` has no LUKKA. Adding it bumps `StoredSet.CONVERSION_VERSION`, so batch it with another mapping change. CP-1 made it read the live planeswalker type and skip face-down permanents. Sure, low.
- O23 (0): Reality Twist lets a Volcanic Island tap for the unlisted Island type's U, and `RealityTwistTest` asserts it. The owner decided (2026-11-28) that it can't: a land of a listed type produces the listed colour instead of any other type, so Volcanic Island (a Mountain) taps only for W. The test is rewritten. Sure of the code.
- O24 (0): Boseiju, Hall of the Bandit Lord's mana may lose its rider when a land-mana replacement applies (CR 106.6a). The owner decided (2026-11-28) that the "can't be countered" rider survives a replacement that changes the mana's type. Confirm with a failing test first. Unverified.
- O65 (CT-1): Perplex's discard-hand ransom names the payer as the discard's cause. So an opponent's Perplex doesn't count as "a spell or ability an opponent controls causes you to discard" for Obstinate Baloth or Wilt-Leaf Liege. The owner decided (2026-11-28) that it does: the payer discards because the opponent's spell offers the ransom (CR 118.12a), so the discard is caused by that spell, and Obstinate Baloth and Wilt-Leaf Liege enter the battlefield. Naming the payer as the only cause is the bug. CT-1 fixed The Serpent Society's poison half. Sure of the code.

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

## 20. Linked "chosen" values live on one permanent field

**Status:** open · **Found:** 2026-11-27, rules-fixes run TK-2 (entry 18, line T1); moved here 2026-11-28 by the owner

**Problem.** There is one `Permanent.chosenPermanentId`, and it outlives a copy effect. It is written by 49 call sites in 28
files and read in 26. A copied "the chosen creature" ability (Dauntless Bodyguard, or Deepfathom Echo if it is folded onto
`ChoosePermanentsEffect`) then reads a choice it never made. Only Zenos yae Galvus reads `ChoosePermanentsEffect`'s write.

**Why it matters.** CR 607.2d: an ability that refers to "the chosen [value]" refers only to a choice made by the ability it is
linked to, and CR 707.7: copied linked abilities are linked only to each other on the copy. A creature that becomes a copy of a
"choose" card, or a copy that keeps the field, reads the original's choice.

**Proposed direction.** Store choices keyed by the ability that made them (the linking ability's identity on that object), clear
them when the object changes, and have every reader ask for the choice its own linked ability made. Move the 49 writers and 26
readers in batches, with a test per batch that a copy doesn't see the original's choice.

**Prompt to start it:**

```
Do refactors-to-do.md entry 20: replace Permanent.chosenPermanentId with choices keyed by the ability that made them. Read
AGENTS.md and agent-docs/ARCHITECTURE.md first (card freezing, layers, deep copies) and verify CR 607.2d and 707.7 with get_rule.
Inventory every writer and reader of chosenPermanentId, propose the keyed store and how a copy's linked abilities find their own
choice, and show me before moving call sites. Start with failing tests (a copy of Dauntless Bodyguard, Zenos yae Galvus). Run only
the touched test classes by FQCN. Don't commit.
```

## 21. Perpetual colour, mana cost and supertype changes are written into runtime copies

**Status:** open · **Found:** 2026-11-27, rules-fixes run PP-1 (entry 18, line L8); moved here 2026-11-28 by the owner

**Problem.** Thought Partition and Hydroponics Architect write colour, mana cost and supertypes into the card's runtime copy
(layer 1 values, CR 613.1a), so a copy of that card copies them too. Hydroponics Architect's subtype and trigger already have
perpetual stores on the physical card.

**Why it matters.** A perpetual change follows the card, not its copiable values: a copy of a perpetually changed card should
copy the printed values. Readers outside the battlefield (hand, graveyard, library, exile) have to see the change, and the
battlefield's layered pass has to apply it to the card only.

**Proposed direction.** Perpetual colour, set-mana-cost and supertype stores on the physical card, beside the existing subtype
and trigger stores, read by the layered pass and by every reader of a card's colour, mana cost and supertypes outside the
battlefield. Then Thought Partition and Hydroponics Architect write to the stores instead of the copy.

**Prompt to start it:**

```
Do refactors-to-do.md entry 21: give perpetual colour, mana cost and supertype changes their own stores on the physical card.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and the layer system topic file first, then how Hydroponics Architect's perpetual
subtype and trigger stores work and the PP-1 Outcome in rules-fixes.md (git show 75990c830da:rules-fixes.md). Verify CR 613.1a
with get_rule. Find every reader of a card's colour, mana cost and supertypes outside the battlefield, propose the stores and
show me before moving readers. Start with failing tests: a copy of a Thought Partition-changed card copies the printed values.
Run only the touched test classes by FQCN. Don't commit.
```

## 22. A copied "exiled with" reader sees every exile of the copier

**Status:** open · **Found:** 2026-11-27, rules-fixes run LY-5 (entry 18, line O33); moved here 2026-11-28 by the owner

**Problem.** For Valki, and any "becomes a copy" of a card with an exile/return pair, a copied reader of every link
(`exiledWithSource()`, about 200 cards) still reads the cards the copier exiled with its own abilities. Valki's hand exile records
no link, so with two or more opponents a copied unlinked reader (Lazav, Wearer of Faces) sees it too. LY-5 fixed the borrowers
(Myr Welder, Territory Forge, Idris and Locus read their own exile's link). No two-player case was found where a copied
non-borrower reader observes it.

**Why it matters.** CR 607.1 and 607.2a: an "exiled with this" ability refers only to the cards its own linked exile ability
exiled, not to cards some other ability of the same object exiled.

**Proposed direction.** Every printed exile records a link to the ability that made it, and `exiledWithSource()` readers ask for
the link of their own paired ability. Migrate the about 200 readers by family.

**Prompt to start it:**

```
Do refactors-to-do.md entry 22: make every printed exile record its own ability link, and every "exiled with" reader read only
its paired ability's link. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then exiledWithSource(), how LY-5 linked the
borrowers (Myr Welder, Territory Forge, Idris, Locus) and the LY-5 Outcome in rules-fixes.md (git show
75990c830da:rules-fixes.md). Verify CR 607.1 and 607.2a with get_rule. Propose the link model and a migration order and show me
before changing readers. Start with failing tests (a copied Valki). Run only the touched test classes by FQCN. Don't commit.
```

## 23. Card tests carry their own `addOpponent` helpers

**Status:** open · **Found:** 2026-11-27, rules-fixes run CL-1 (entry 18, line N7); moved here 2026-11-28 by the owner

**Problem.** 135 card-test classes carry their own private `addOpponent` / `addThirdPlayer` helper (`DecoyGambitTest` is one),
which could be `GameTestHarness.addOpponent(name)`. Many copies differ from the harness's (a fixed connection name, no session
registration).

**Why it matters.** The copies drift: a fix to the harness's player setup doesn't reach them, and a copy that skips part of the
setup can hide or fake a multiplayer bug.

**Proposed direction.** Replace each private helper with `GameTestHarness.addOpponent(name)`, checking each copy's differences as
it is moved, and extend the harness's helper if a test needs something it lacks.

**Prompt to start it:**

```
Do refactors-to-do.md entry 23: replace the private addOpponent / addThirdPlayer helpers in card tests with
GameTestHarness.addOpponent(name). Read GameTestHarness.addOpponent first. Find every private copy, compare each with the
harness's, and move them in batches by letter, extending the harness only where a test needs it. Run only the touched test
classes by FQCN. Don't commit.
```

---

## 24. Prompt callers count candidates that can't be chosen

**Status:** open · **Found:** 2026-11-27, rules-fixes run TR-3 (entry 18, line T5); moved here 2026-11-28 by the owner

**Problem.** About 415 callers of `beginPermanentChoice`, `beginAnyTargetChoice`, `beginMultiPermanentChoice` and
`beginMultiPermanentOrPlayerChoice` count or auto-pick their candidates before prompting, and don't drop a permanent that can't
be chosen (`GameQueryService.cantBeChosen`). So a lone such candidate can be taken unasked, or an empty prompt opened. The prompts
themselves have dropped them since defect run D15. Unverified by a test.

**Why it matters.** Only Glimpse the Unthinkable (a playtest card) gives a permanent that ability today, so no printed card shows
it yet. The next card that does would hit it at every caller that counts before prompting.

**Proposed direction.** Filter the candidates once, at the point the callers get them (a shared candidate list that already asks
`cantBeChosen`), then sweep the callers onto it, so counting, auto-picking and prompting see the same list.

**Prompt to start it:**

```
Do refactors-to-do.md entry 24: make every caller of beginPermanentChoice, beginAnyTargetChoice, beginMultiPermanentChoice and
beginMultiPermanentOrPlayerChoice count and auto-pick only candidates that can be chosen (GameQueryService.cantBeChosen). Read
AGENTS.md and agent-docs/ARCHITECTURE.md first and the TR-3 Outcome in rules-fixes.md (git show 75990c830da:rules-fixes.md).
Confirm the defect with a failing test first (Glimpse the Unthinkable's ability on the only candidate). Propose the shared
candidate list, then move the callers in batches. Run only the touched test classes by FQCN. Don't commit.
```

## 25. Library free casts of modal spells ask for their cost increases before the mode

**Status:** open · **Found:** 2026-11-28, entry 18 line P12 (the free casts now ask for their cost-increase mana after their
targets, `FreeCastCostIncreaseSupport.payOrDefer` / `askAfterTargets`)

**Problem.** Two free-cast flows still ask for a spell's cost-increase mana (the `PayFreeCastCostIncreaseEffect` question, during
which mana abilities may be activated) before the choices that come first in casting:
- a single-choice modal spell found by a library search (`LibraryChoiceHandlerService.castCardWithoutPaying`, then
  `handleLibraryCastModeChoice`) or played from the top of a library (`MayCastHandlerService.payLibraryTopCostIncreases`, then
  `completeLibraryFreeCastModeChoice`) is asked before its mode is chosen, so before that mode's targets;
- Invasion of Alara's cast-one-put-other (`PausedCast.CastOneOtherToHand`) is asked before any card moves, so before the chosen
  card's targets.

CR 601.2b and 601.2c put the mode and targets before the mana abilities and payment (CR 601.2g, 601.2h). It shows only when a
mana ability activated while the question is asked removes the only target of a mode (or of the Invasion card), which keeps the
spell from being cast instead of letting it be cast and fizzle (CR 608.2b).

**Why it matters.** Rules accuracy (AGENTS.md). No test shows it; the queue, exile, hand, revealed-card, library-search,
library-top and graveyard flows already ask after targets, and the queue after modes.

**Proposed direction.** Defer the payment through the mode choice as the targeted flows do: `payOrDefer` for a modal spell, the
mode-choice completion re-keying the deferral to the face it casts (a modal double-faced card's back face), the target choice
asking as now, and an untargeted mode asking before its stack entry with a new `PausedCast` that completes the mode choice again.
Invasion of Alara needs the other card moved to the hand only after the cast, or put back when the payment is declined (the
card's ruling lets its caster choose the card for the hand when nothing is cast).

**Prompt to start it:**

```
Do refactors-to-do.md entry 25: make the library-search and library-top free casts of single-choice modal spells, and Invasion
of Alara's cast-one-put-other, ask for their cost-increase mana after the mode and targets are chosen (CR 601.2b, 601.2c,
601.2g). Read AGENTS.md, agent-docs/ARCHITECTURE.md and FreeCastCostIncreaseSupport (payOrDefer, askAfterTargets) first; the
queue's QueueEntryCast is the modal pattern. Confirm each with a failing test (Thalia on the battlefield, a modal spell with a
targeted mode, the target sacrificed for mana while the payment is asked). Run only the touched test classes by FQCN. Don't
commit.
```

## 26. Most token-copy creations aren't offered the first-token-creation replacements

**Status:** open · **Found:** 2026-11-28, entry 18 line L2 (the substitutes of Esix, Mirrormind Crown and Moonlit Meditation keep
the creating effect's instructions, `SubstituteTokenInstructions`)

**Problem.** Only `CreateTokenEffectHandler`, `CreateTokenCopyOfTargetPermanentEffectHandler`, `CreateTokenCopyOfSourceEffectHandler`
and the two source-copy-for-another-player handlers offer the "first time you would create one or more tokens" replacements
(`CreateTokenCopyOfTargetPermanentEffectHandler.replaceFirstTokenCreation`). About 30 other token-copy handlers that create through
`TokenCopySupport` never offer them (for example `PopulateSupport`, `EncoreEffectHandler`,
`CreateTokenCopyOfEnteringPermanentEffectHandler`, `CreateTokenCopyOfSacrificedPermanentEffectHandler`,
`CreateTokenCopyOfImprintedCardEffectHandler`, `ExileTargetPermanentAndCreateTokenCopyEffectHandler`,
`DestroyTargetCreatureAndCreateTokenCopiesEffectHandler`; `rg -l tokenCopySupport` in `service/effect/normalfx` lists them). And
`CreateTokenCopyOfTargetPermanentEffectHandler.resolveEsixReplacement` still returns early for copies created for another player
(`createForTargetController`, `tokenController`), so that player's Mirrormind Crown or Moonlit Meditation is never offered. Esix's
ruling: "This effect can apply to any token."

**Why it matters.** Rules accuracy (AGENTS.md): Populate, encore or a copy of a sacrificed creature with Esix or Mirrormind Crown
out creates the original tokens without the optional replacement, and the replacement stays available for a later creation that
turn.

**Proposed direction.** Offer through `replaceFirstTokenCreation(gd, entry, amount, creatorId, instructions)` in each handler before
it creates, passing `SubstituteTokenInstructions.of(copyEffect)` (and a follow-up where the handler acts on its tokens), parking on
the re-run as the target and source copies do; for another player's creation, pass that player as `creatorId`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 26: make every token-copy handler offer the first-token-creation replacements (Esix, Mirrormind
Crown, Moonlit Meditation) through CreateTokenCopyOfTargetPermanentEffectHandler.replaceFirstTokenCreation with the creation's
SubstituteTokenInstructions, including copies created for another player (createForTargetController, tokenController). Read
AGENTS.md, agent-docs/ARCHITECTURE.md and CreateTokenCopyOfSourceEffectHandler (the pattern) first. Confirm each with a failing
card test (Esix or Mirrormind Crown out, the card's copy offered and the substitute keeping its instructions). Run only the
touched test classes by FQCN. Don't commit.
```

## 27. A resolving ability leaves the stack before it resolves

**Status:** open · **Found:** 2026-11-28, entry 18 line O1 (confirmed with a failing test, not fixed)

**Problem.** `StackResolutionService.resolveTopOfStack` removes every stack object but an instant or sorcery spell before it
resolves (`removeResolvingSpellFromStack`), while CR 608.2n removes an ability only as the final part of its resolution. A spell
cast while an ability resolves (CR 608.2g) can't target that ability: Bloodbraid Elf cascading into Stifle bottoms Stifle ("can't be
cast"), though Stifle may be cast targeting the cascade ability and then fizzles once it has left. Some reads already work around
it (`ConditionEvaluationService`'s `StackIsEmpty` asks `resolvingEntry`, `DamageSourceChoiceSupport` adds the resolving ability).
Keeping abilities on the stack there (skipping the removal for `ACTIVATED_ABILITY` / `TRIGGERED_ABILITY`, as for instants) makes
the cascade case work, but abilities whose resolution pauses for a choice and resumes are then never disposed on some resume paths:
`ClovenCastingTest.payingCopiesMulticoloredSorcery` (the may-pay copy) and `KnowledgePoolTest.replacementSpellDoesNotRetrigger`
leave the trigger on the stack.

**Why it matters.** Rules accuracy (AGENTS.md): a resolution cast can't target the resolving ability, and any other read of the
stack during an ability's resolution ("sorcery timing", stack counts) sees it gone.

**Proposed direction.** Keep an ability on the stack until its disposition, like an instant: find every resume path that finishes a
parked or may-choice ability resolution (the may-ability handlers, `EffectResolutionService.resolveEffectsFrom`'s completion when
`currentlyResolvingControllerId` is set, the free-cast and choice handlers) and route them all through
`StackResolutionService.handleSpellDisposition`; then drop the `resolvingEntry` workarounds. Audit the effect handlers that scan
`gameData.stack` for ones that must skip the resolving ability ("other", "each ability").

**Prompt to start it:**

```
Do refactors-to-do.md entry 27: keep a resolving activated or triggered ability on the stack until the final part of its
resolution (CR 608.2n). Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Start from a failing BloodbraidElfTest case (cascade
into Stifle: Stifle may target the cascade ability, then fizzles). Stop removing abilities in StackResolutionService.resolveTopOfStack
and make every resume path dispose of the ability (ClovenCastingTest and KnowledgePoolTest show two that don't). Run only the
touched and related test classes by FQCN. Don't commit.
```

---

## 28. Seraph-style delayed returns put an Aura card onto the battlefield with no host choice

**Status:** open · **Found:** 2026-11-28, fixing entry 18 line O3 (Krovikan Vampire)

**Problem.** `ReturnDelayedGraveyardCardUnderControlEffectHandler` (the delayed return of `RegisterDelayedReturnDyingCreatureUnderControlEffect`:
Seraph, Endless Whispers, Grave Betrayal, Marchesa, Shirei, Liliana Defiant Necromancer and others) places the card itself with
`putPermanentOntoBattlefield`, so an Aura card that died animated enters attached to nothing and no host is chosen (CR 303.4f, 303.4g).
Krovikan Vampire's return had the same shape and now goes through the entry batch with a following
`RegisterSourceControlLossSacrificeTriggerEffect(Subjects.returnedThisResolution())`. Unverified.

**Why it matters.** Rules accuracy first (AGENTS.md): the Aura should enchant what its new controller chooses, or stay in the graveyard.

**Proposed direction.** Send the returned card through `BattlefieldEntryBatchSupport.begin` with its riders (counters, colour and subtype
grants as `EnteringAs`), as `ReturnDyingCreatureToBattlefieldEffectHandler` does for an Aura card, and link Seraph's control-loss
sacrifice after the batch has placed it (`RegisterSourceControlLossSacrificeTriggerEffect` reads `returnedThisResolution()`).

**Prompt to start it:**

```
Do refactors-to-do.md entry 28: route ReturnDelayedGraveyardCardUnderControlEffectHandler's return through the entry batch so an
Aura card that died animated gets its host choice (CR 303.4f, 303.4g), keeping its counters, grants, control and Seraph's
control-loss link. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Start from a failing SeraphTest case (a manifested Aura card
Seraph kills, as KrovikanVampireTest does). Run only the touched and related test classes by FQCN. Don't commit.
```

---

## 29. Spell-casting counter costs can be paid with a stun counter Fear of Sleep Paralysis locks

**Status:** open · **Found:** 2026-11-28, fixing entry 18 line O13

**Problem.** `GameQueryService.removableCounterCount` / `removableCounterKinds` / `removableCounterTotal` leave out the stun
counters an opponent's Fear of Sleep Paralysis keeps on a permanent (`stunCountersLocked`), and the activated-ability, resolution
and effect removals read them since O13. The spell-casting counter costs don't: `SpellCastingService.removeOneCounter` (its
`null` kind takes the first kind present), `removeAnyCounter`, `countAnyCounters` and `payExileCounterCost`, and the availability
checks in `CastingCostService` and `AdditionalSpellCostService` behind them (`RemoveCountersFromControlledCreaturesCastingCost`,
`RemoveCountersForCostReductionEffect`, the flashback and exile-cast counter costs) count and remove counters with
`getCounterCount`/`setCounterCount`. Unverified: confirm with a failing test first.

**Why it matters.** A locked stun counter can't be removed (Fear of Sleep Paralysis rulings), so a cost that needs it can't be
paid with it (CR 118.3); a payment that removes it breaks the lock.

**Proposed direction.** Count and pick the kinds of those costs through `GameQueryService.removableCounterCount` /
`removableCounterKinds`, as `RemoveCounterFromPermanentCostHandler` does.

**Prompt to start it:**

```
Do refactors-to-do.md entry 29: make the spell-casting counter costs in SpellCastingService, CastingCostService and
AdditionalSpellCostService read GameQueryService.removableCounterCount/removableCounterKinds so a stun counter an opponent's Fear
of Sleep Paralysis locks can't pay them (CR 118.3). Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Start from a failing
FearOfSleepParalysisTest case (e.g. a spell cast by removing a counter from a creature you control, as Falco Spara, Pactweaver
allows). Run only the touched and related test classes by FQCN. Don't commit.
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
