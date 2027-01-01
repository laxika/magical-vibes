# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 145. Large effect records are built through ladders of positional constructors

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** The domain's records have about 2,160 extra constructors that only pass defaults on. `CreateTokenCopyOfTargetPermanentEffect`
has 31 components and 24 of them, `CreateTokenEffect` 27 and 23, `PendingMayAbility` 26 and 23, `AwardAnyColorManaEffect` 18 and 22,
`CopyPermanentOnEnterEffect` 27 and 18, `ChooseCardsFromTargetHandEffect` 18 and 17. 57 records have 12 components or more. By a count of
arguments, roughly 120 of the extra constructors have no caller.

**Why it matters.** `new X(a, null, false, false, 0, true)` can't be read, swapping two booleans compiles, and each new component touches
every rung. `DealDamageEffect` (21 components, no extra constructor, factories and `with...` methods) shows the better form.

**Proposed direction.** For records of 8 components or more: one canonical constructor, named factories for the common forms and
`with...` methods or a builder for the rest. Group components that go together into a record of their own (`EnteringAs` for how a token
enters). Delete the constructors without a caller first.

**Prompt to start it:**

```
Do refactors-to-do.md entry 145 for CreateTokenCopyOfTargetPermanentEffect and CreateTokenEffect. Read AGENTS.md and
architecture/effect-building-blocks.md first. List which components each card sets, propose the factories and grouped parts, and show me.
Rewrite the cards with a script, check that it compiles, and run the tests of a sample of changed cards per form. Then report which
record to do next. Don't commit.
```

---

## 147. The effect catalogues in `agent-docs` are 6 MB kept by hand

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** `ORACLE_TEXT_EFFECT_MAP.md` (3.2 MB), `EFFECTS_INDEX.md` (1.5 MB) and `EFFECTS_QUICK_REFERENCE.md` (1.2 MB) describe the same
effects three times, beside their Javadoc. By name, 244 effect classes are missing from the index, and a few entries name classes that no
longer exist. Four files hold 545 broken characters (U+FFFD). In December, 859 of 4,045 commits touched `agent-docs`.

**Why it matters.** Every effect change has to update three places, and a merged effect leaves wrong advice behind, which leads to new
duplicate effects. Agents grep these files for each card.

**Proposed direction.** Generate them. A script writes one line per effect record (name, components, first Javadoc sentence, number of
cards, two example cards), and an Oracle phrase index from the cards' own text and the effects their classes use. What only a person can
write moves to the record's Javadoc. A test fails when the generated file is out of date.

**Prompt to start it:**

```
Do refactors-to-do.md entry 147: generate the effect catalogues. Read AGENTS.md and the implement-card skill first. Compare the three files
for 20 effects and say what each holds that Javadoc doesn't. Write the generator for EFFECTS_INDEX and EFFECTS_QUICK_REFERENCE as one
file, and move the hand-written notes worth keeping into Javadoc. Try it on ten cards from different sets: is the right effect
still found? Then propose the same for ORACLE_TEXT_EFFECT_MAP. Don't commit.
```

---

## 148. Card tests carry 28,500 private helpers, many of them the same

**Status:** open · **Found:** 2026-12-28, architecture survey

**Problem.** The 31,615 card test classes have about 28,500 private helper methods (162,000 lines). Some differ by card, but others are the
harness's job: `indexOf` (297 classes, 19 different bodies), `battlefieldIndex` (270, 17), `prepareMainPhase` (200, 11), `setLibrary` (100,
12), `advanceToCombat` (159, 25), `advanceToEndStep` (389, 93), `declareBlock` (90, 30), `addReadyCreature` (144, 68), `resolveCombatAndTrigger`
(91, 20).

**Why it matters.** Ways to reach the same step differ in what they skip, so tests pass or fail for reasons unrelated to the card, and an
engine change to steps or priority breaks them one by one.

**Proposed direction.** Add the missing ones to `BaseCardTest` or `GameTestHarness` under one name each, replace the exact copies by a
script, and describe them in `TEST_RECIPES.md` so new tests use them. Leave helpers that say something about the card.

**Prompt to start it:**

```
Do refactors-to-do.md entry 148: move the repeated card test helpers into the harness. Read AGENTS.md and agent-docs/TEST_RECIPES.md first.
Group the private helpers of magical-vibes-card-test by name and body. For the ten most repeated, propose one harness method each and
say which bodies mean the same. Replace only those with a script, one helper per batch, and run a sample of the changed classes; ask me
to run the full suite at the end. Don't commit.
```

---

## 149. `GameData` pays for concurrent collections although the game's monitor guards it

**Status:** open, measure first · **Found:** 2026-12-28, architecture survey

**Problem.** `GameData` creates concurrent or synchronized collections on 206 lines. By the thread safety rule in `ARCHITECTURE.md`, every
command and query already holds the `GameData` monitor, and an AI simulation works on a copy that only its own thread uses.

**Why it matters.** `StateCopier` builds all of them again for each copied game, and the AI search copies games constantly. Their
unspecified order may also stand in the way of replaying a game from its seed (`GameRandom`, seeded by `magicalvibes.game.seed`).

**Proposed direction.** Measure a copy with plain collections first. If it is clearly faster, use `HashMap` or `LinkedHashMap`. Two
things change with it: plain maps throw when changed while being iterated, where concurrent ones don't, and any reader outside the
monitor turns from harmless into a bug, so both have to be found first.

**Prompt to start it:**

```
Do refactors-to-do.md entry 149: find out whether GameData needs concurrent collections. Read AGENTS.md and agent-docs/ARCHITECTURE.md (thread
safety, state copying) first. Measure StateCopier and mctsBench with today's collections and with plain ones on a throwaway change.
Report the numbers before going on. If it is worth it, list readers outside the monitor and loops that change what they iterate, fix
them, then convert the fields in groups. Don't commit.
```

---

## 151. More end-to-end scenarios, and a test that says which are missing

**Status:** open, steps 1 and 2 done · **Found:** 2026-12-28, during entry 140; the owner asked for it and wants many scenarios

**What there is.** `magical-vibes-e2e` drives the real client in two browsers against the real server: `Scenario` sets up a board, `PlayerPage`
is what a player does and sees, `BrowserSession` holds the browsers and the checks every scenario gets. It has a whole game from registration to
the win, a land from hand, a targeted spell and a combat with a block, and runs in a GitHub job of its own. How to write one is in
`agent-docs/TEST_RECIPES.md`.

**Problem.** Those four take only a few of the paths through the client. Most prompts, zones to cast from and kinds of ability are still
tested on one side at a time, where a disagreement between client and server passes every test.

**Which scenarios.** Choose them by path through the client, not by card: what cards do is tested by the card tests.

| Area | Scenarios still missing |
|---|---|
| Casting | several targets, X, modes, kicker, convoke, alternative cost, cancel, mana taken back, from graveyard, from exile, face down, foretell, plot |
| Abilities | mana ability with a color choice, activated with a target, loyalty, from graveyard, from hand, from exile |
| Combat | attack a planeswalker, several blockers on one attacker |
| Prompts | one for each of the 12 values of `InteractionShape` but `PERMANENT_PICK` |
| Turn | auto stops, answer on the opponent's turn |
| Reveals | hand, top of library, permanent |
| Connection | log in again during a prompt, opponent disconnects, surrender, leave |
| Later | draft, deck builder, planechase, subgame |

For coin flips and dice, let `Scenario` give the game a `ScriptedGameRandom`, which is package-private in the engine's test fixtures today.

When the areas are covered, add a test that fails if a message type the client can send, or an `InteractionShape`, has no scenario. Record what
was sent from the browser's WebSocket frames, and keep the exceptions in a list with a reason each.

**Prompt for each batch:**

```
Do the next area of refactors-to-do.md entry 151. Read AGENTS.md and the end-to-end recipe in agent-docs/TEST_RECIPES.md. List the
scenarios with the cards you would use and the client messages each one covers, then write them. If one finds a bug, show me the bug and don't
change the scenario to pass. Run the new ones 20 times in a row, then remove the area from the entry's table. Don't commit.
```

---

## 154. Fifty-one files still stop an effect in the middle and run it again from the start

**Status:** open · **Found:** 2026-12-28, the open step of the finished leave-the-battlefield redesign

**Problem.** An effect that needs an answer can set `GameData.rerunCurrentEffectAfterInteraction`; the handler ends and is run again with the
answer at hand. 51 main files name the flag and 29 lines set it (182 files did when the redesign began). The largest groups: choices made
at resolution (colour, number, card type, subtype, mana value parity), draws and discards, damage (`DamageJournalService`), and casts made
while resolving. Removals already work the other way: the effect ends its step, the answer is stored, and the rest is a step of its own
(`StepDepartureSupport`).

**Why it matters.** A handler that is run again repeats every change it made before the question, so each one has to know what it must not
do first, and a random pick or a coin flip may not come before the question at all.

**Proposed direction.** One family at a time: the question is a step, and what follows is the next step, reading the answer from the
resolution's scratchpad. Start with the choices made at resolution, end with `DamageJournalService`. Then delete the flag.

**Prompt to start it:**

```
Do refactors-to-do.md entry 154: move effects off GameData.rerunCurrentEffectAfterInteraction. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
architecture/resolution.md and architecture/replacement-damage.md first. List the files that set or read the flag by family, and what each
changes before it asks. Show me the families and the step that replaces the rerun. Move one family per session, with the card tests of its
effects, and a test that the question's effect isn't done twice. Don't commit.
```

---

## 161. What a target slot may name is answered from two sources in several places

**Status:** open · **Found:** 2026-12-29, leftover of entry 155

**Problem.** A card's `TargetFilter` says what its text says ("target creature you control"), and an effect's `TargetSpec` says what kind of
object the effect can work on. A slot without a filter takes its restriction from the spec. That choice is written out separately where
targets are offered, checked at the cast, collected for triggers, checked on resolution and picked by the AI. Nothing checks that the two
agree: Spectral Shift's modes carried a "permanent" filter that refused every spell, although the effect may change a spell's text.

**Why it matters.** The places can drift apart, and a filter that contradicts its effect makes a legal target unavailable without an error.

**Proposed direction.** One function answers "what may this slot target" from the filter and the specs, and all five places call it. A test
over all cards checks that a filter admits every kind of object its effects' specs do; cards that are narrower on purpose are listed.
Don't merge the two types: 9,875 card classes name a filter, several effects can share one slot, and messages and "the active player
chooses" live on the filter while harmful, random and player counts live on the spec.

**Prompt to start it:**

```
Do the refactors-to-do.md entry "What a target slot may name is answered from two sources in several places". Read AGENTS.md and
agent-docs/ARCHITECTURE.md (targeting) first. List every place that picks between a TargetFilter and a TargetSpec and what each does
differently. Then write the one function and move them to it, one at a time, with a test for each difference. Last, add the test over all
cards and judge each card it reports by its Oracle text. Don't commit.
```

---

## 162. Seven services still name cost types that a `CostHandler` could answer for

**Status:** open · **Found:** 2026-12-30, leftover of entry 138

**Problem.** Every cost is a `CostEffect` with a `CostHandler` that says what can pay it, asks for it, checks it and pays it. Some callers
still switch over the cost types: `SpellCastingService` names 38 of them, `CastCostQuestions` 25, `AdditionalSpellCostService` and
`ResolutionCostPaymentService` 22 each, `AbilityActivationService` 18, `CastCosts` 13 and `ActivationCosts` 7. In
`ResolutionCostPaymentService` the any-of and all-of costs, mana, X, coin flips, the token, draw and life ransoms, discards, poison, damage,
and counters or opponents picked one at a time have branches of their own, and a cost paid with objects of several zones is refused.

**Why it matters.** A new cost can still need a change outside its record and its handler, and a route that forgets it pays it differently.

**Proposed direction.** List the remaining switches by what they ask, and give the handler a method where the answer belongs to the cost
(`question`, `ownObjects`, `paidLast` and `sacrificed` are the examples). Leave a branch where the route decides and not the cost, such as
the mana part and the ransoms that are effects rather than costs, and say so there.

**Prompt to start it:**

```
Do the refactors-to-do.md entry "Seven services still name cost types that a CostHandler could answer for". Read AGENTS.md,
agent-docs/ARCHITECTURE.md and architecture/casting-stack.md (costs) first. List every place outside the handlers that names a cost type,
and what it asks. Show me which handler method would replace each and which should stay. Then move them one question at a time, with the
card tests of the costs concerned. Don't commit.
```

---

## 163. `GraveyardReturnRiders` serves one effect, and `GraveyardReturnSupport` holds what isn't about returning cards

**Found:** 2026-12-30, while finishing refactor 137.

- `GraveyardReturnRiders` and `GraveyardReturnRidersHandler` carry a return's grants through a paused entry. The only handler left that uses them is
  `ReturnAllCardsExiledWithSourceEffectHandler`. That record has 12 components (filter, face up, keywords, base power and toughness, subtype, counter, tapped, sacrifice, face down, cards);
  most of them are options `PutCardsOntoBattlefieldEffect` has too. With a subject for "the cards exiled with the source" the cards could use the put effect, and the record,
  the riders and their field in `BattlefieldEntryCard` could go.
- `GraveyardReturnSupport` (about 860 lines) still holds the two-pile separations, Truth or Tale's choice, Intrude's Thopter and the "exile a card from your graveyard" choice.
  None of them returns a card from a graveyard; each belongs with its own effect's handler.

---

## 164. `StaticBonusAccumulator` fields that nothing reads

**Status:** open · **Found:** 2026-12-31, refactor 143

**Problem.** The pass and `PermanentFinisher` read power, toughness, base values, colors, keywords, protection, abilities, devotion
and the tokenized and face-up flags. Nothing reads the name, granted card types, granted subtypes or
`cardTypeOverriding` any more: the pass applies layers 3 and 4 itself. About five handlers (`SetNameEffectHandler`,
`AnimatePermanentsEffectHandler`, `EnchantedPermanentBecomesCreatureEffectHandler`, `AllLandsAreCreaturesEffectHandler`,
`StaticEffectSupport`) still write them.

**Why it matters.** The handlers look as if they applied names and types, and a change there does nothing.

**Proposed direction.** Remove the fields and what writes them. Before a handler that only did this is deleted, `LayerSystemService` has to
stop using "has a static handler" as the sign that a gained effect is a static ability.

**Prompt to start it:**

```
Do refactors-to-do.md entry 164: remove the StaticBonusAccumulator fields nothing reads, and the handlers that only wrote
them. Read AGENTS.md and agent-docs/LAYER_SYSTEM.md first. Change LayerSystemService's sign for "a gained effect is a
static ability" before you delete a handler. No behavior change. Show me the plan. Don't commit.
```

---

## 165. `GameQueryService.wouldEnterAsCreature` reads printed animations

**Status:** open · **Found:** 2026-12-31, refactor 143

**Problem.** It asks `isAnimatedByPrintedStaticAnimation`, which looks only at `AnimateNoncreatureArtifactsEffect` that other
permanents print, not at animations they gained or at lands.

**Why it matters.** A permanent that would enter as a creature because of one of those is answered wrongly.

**Proposed direction.** `entersAsCreature` judges the card in the layers; the
callers need a controller to pass.

**Prompt to start it:**

```
Do refactors-to-do.md entry 165: replace GameQueryService.wouldEnterAsCreature with entersAsCreature. Read AGENTS.md and
agent-docs/LAYER_SYSTEM.md first (CR 614.12). List the callers and the controller each can pass, and test a case the
printed animations miss. Show me the plan. Don't commit.
```

---

## 166. A number question and a "you may" still run their effect again from the start

**Status:** open · **Found:** 2027-01-01, while planning entry 154

**Problem.** `EffectResolutionService` resolves the effect that asked again when the open question is a `PendingInteraction.XValueChoice` that isn't a cast's,
or when `GameData.resolvingMayEffectFromStack` is set. No handler asks for it: the loop decides from the kind of question. Seven handlers read their number from
`GameData.chosenXValue` in the second run (CollectEvidence, DiscardAnyNumber, EnchantedControllerMayPayToPreventDamage,
PayAnyAmountOfColorManaToDealDamageToAnyTarget, PayManaAnyNumberOfTimesPutCountersOnSelf, PayManaUpToNTimes, TargetPlayerChoosesNumber), and `CreateTokenEffect`
is run again after the "you may" of Esix, Mirrormind Crown or Moonlit Meditation, which it finds in `GameData.pendingTokenCreationReplacement`.

**Why it matters.** A new handler that asks for a number is run twice without saying so, and repeats what it did before it asked. The number is global, so a
question of a nested resolution could answer the outer one's.

**Proposed direction.** As entry 154 did for the other questions: the number is an answer kept on the resolving entry and the payment, discard or damage is the next
step; a "you may" puts the branch chosen next in the entry, as `UnlessPaysEffect` does; the token replacement offers finish the parked creation themselves, as
token copies do. Then the loop's two special cases and `chosenXValue` go.

---

## 167. Copying a card in a graveyard as it enters has two forms

`CopyPermanentOnEnterEffect.ofGraveyardCard` (Body Double, Echoing Deeps) and `CopyCreatureCardInGraveyardOnEnterEffect`
(Superior Spider-Man and others) say the same. `CopyPermanentOnEnterEffect` with a `CardSubject` of candidates could take both.

---

## 168. Token copies apply "except ..." in code of their own

`TokenCopySupport.buildTokenCopyCard` repeats what `CopyExceptionApplier` does for clones and "becomes a copy", down to
its own `definesOwnColor`. Switch it over once the token steps (154) have landed.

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
