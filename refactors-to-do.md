# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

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

**Waiting on it.** `LichsDuelMasteryRiderTest` calls `gd.beginTurnRecords()` so Game of Chaos's flip-again is the
turn's first flip for Edgar, King of Figaro; a flip-again is always the turn's second flip, so the test should force a
heads coin instead once the harness can.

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

## 56. Fewer Roles than hosts are spread in battlefield order instead of where their creator chooses

**Status:** open · **Found:** 2026-11-27, rules-fixes run TK-1; the owner decided 2026-12-13 (entry 17's open question)

**Problem.** Asinine Antics and Twisted Sewer-Witch create one Role "attached to" each creature. When a replacement makes fewer
Roles than there are creatures (an opponent's Halving Season: "half that many of each of those kinds of tokens instead, rounded
down"), `AttachCreatedTokensToHostsEffectHandler` gives Role `i` to host `i * hosts / Roles`, so the creatures earliest in
battlefield order get them.

**Why it matters.** No rule picks battlefield order. The owner's decision follows the nearest rule, CR 303.4d ("If a spell or
ability would cause an Aura to become attached to more than one object or player, the Aura's controller chooses which object or
player it becomes attached to"): the creating player chooses which hosts get the Roles. The split for as many Roles as hosts or
more (a doubler) stays: each host gets as many as were made of its token, as the Roles' Doubling Season ruling has it.

**Proposed direction.** When the Roles are fewer than the hosts, the Roles' controller chooses that many distinct hosts (a
multi-permanent choice; the AI picks the opponents' best creatures for a drawback Role, its own for a boon); with as many Roles
as hosts or more, keep today's split.

**Prompt to start it:**

```
Do refactors-to-do.md entry 56: when a token creation makes fewer Aura tokens than it has hosts
(AttachCreatedTokensToHostsEffectHandler), the tokens' controller chooses which hosts get them (owner's decision, by CR 303.4d);
keep today's split when there are as many tokens as hosts or more. Read AGENTS.md, agent-docs/ARCHITECTURE.md and the topic file
for player choices first. Check Asinine Antics' and Twisted Sewer-Witch's rulings with get_rulings and verify every CR number with
get_rule. Add the choice (engine, AI, client prompt if needed), then tests in AsinineAnticsTest and TwistedSewerWitchTest with an
opponent's Halving Season: two creatures, one Role, the creator picks the second creature. Run only the touched test classes by
FQCN. Don't commit.
```

---

## 58. Mana an opponent pays into join forces or Mana-Charged Dragon is not a tax for Tax Taker

**Status:** open · **Found:** 2026-11-28, rules-fixes entry 18 line O60; the owner decided 2026-12-13 (entry 17's open question)

**Problem.** `EachPlayerPaysAnyManaEffectHandler` ("each player may pay any amount of mana": Minds Aglow, Shared Trauma,
Collective Voyage, Alliance of Arms, Mana-Charged Dragon) raises no `ActionEvents.taxPaid` for mana an opponent pays, so Tax Taker
("Whenever an opponent pays a tax from a spell or permanent you control ... This happens each time a spell you control or an
ability of a permanent you control causes an opponent to pay extra mana") doesn't see it.

**Why it matters.** Reflect's optional payment (Mirrored Lotus) already counts as a tax (rules-fixes run PY-1), and a join forces
contribution is the same kind of voluntary payment an opponent's spell or permanent causes; the owner decided both count. Tax
Taker is a playtest card with no rulings, and the Comprehensive Rules define no "tax" beyond the commander tax (CR 903.8).

**Proposed direction.** `EachPlayerPaysAnyManaEffectHandler` raises `ActionEvents.taxPaid(gameData, payer, controller, amount)`
for each opponent of the effect's controller who pays more than 0, as `ResolutionCostPaymentService` does for other payments.

**Prompt to start it:**

```
Do refactors-to-do.md entry 58: mana an opponent pays to EachPlayerPaysAnyManaEffectHandler (join forces, Mana-Charged Dragon)
is a tax paid to the effect's controller (owner's decision, consistent with Reflect from rules-fixes PY-1). Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then how ResolutionCostPaymentService raises ActionEvents.taxPaid. Raise it once per paying
opponent with the amount they paid; the controller's own payment is no tax. Add tests to TaxTakerTest: an opponent pays 2 into
the Tax Taker controller's Minds Aglow and the controller creates two Treasures; paying 0 creates none; the controller's own
payment creates none. Run only the touched test classes by FQCN. Don't commit.
```

---

## 61. Chosen-card graveyard returns still place their cards one by one

**Status:** open · **Found:** 2026-12-16, doing entry 60 (targeted returns and Aura return-alls now enter through `BattlefieldEntryBatchSupport`)

**Problem.** `GraveyardReturnSupport.putCardsOntoBattlefieldSimultaneously` (`GraveyardChoiceHandlerService`,
`ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffectHandler`, `ReturnCardsFromControllerGraveyardToBattlefieldEffectHandler`)
and `putCardsOntoBattlefieldSimultaneouslyUnderController` (the `PendingGraveyardReturnBatch` that
`beginNextGraveyardReturnFromQueue` and `DawnbreakReclaimerEffectHandler` finish) put each chosen card through
`putPermanentOntoBattlefield` in a loop. A card whose entry pauses for a `PreEntryChoiceSupport` choice (devour, tribute)
leaves the loop running, so a second paused card's prompt would replace the first and that card would never be placed:
the defect entries 59 and 60 fixed for return-alls and targeted returns. The Aura half of the under-controller put is the
last user of the retether placement (`GameData.retetherOperation`, `placePendingRetetherAuras`,
`completeRetetherAuraChoice`). Not yet shown by a test.

**Why it matters.** Two tribute or devour creatures returned by one chosen-card return could lose one, and a paused card
enters after the rest instead of with them (CR 603.6a).

**Proposed direction.** These paths take each chosen card out of its graveyard as it is chosen
(`GraveyardChoiceHandlerService` appends it to the pending batch), so the entry batch's `removeFromOrigin` would not find
it. Either keep the chosen cards in their graveyards until all choices are made (excluding them from later choices by
id) and enter them through `BattlefieldEntryBatchSupport` with a `GraveyardReturnRiders`-style carrier for the batch's
grants, keywords and counter, or give the batch an origin for cards already set aside. Then delete the retether
placement and `RetetherOperationState`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 61: make the chosen-card graveyard returns (putCardsOntoBattlefieldSimultaneously and
putCardsOntoBattlefieldSimultaneouslyUnderController) enter as one batch through BattlefieldEntryBatchSupport, then
retire the retether placement. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md.
Start with a failing card test: a chosen-card return putting two tribute (or devour) creatures onto the battlefield,
asserting both choices are asked before either enters and both enter. Run only the touched test classes by FQCN. Don't
commit.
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
