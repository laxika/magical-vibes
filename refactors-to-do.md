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

## 59. Graveyard returns that place their cards one by one lose a card when two pause for a pre-entry choice

**Status:** open · **Found:** 2026-12-13, doing entry 39 (Rise of the Dark Realms returning two Adaptive Automatons)

**Problem.** Several multi-card returns in `GraveyardReturnSupport` still put each card through
`putCardOntoBattlefield` / `BattlefieldEntryService.putPermanentOntoBattlefield` in a loop: `resolveReturnAll` when the
effect has riders (haste, end-step exile, counters, granted colour or types, entering attacking), the tracked "this turn"
returns (`returnTrackedCardsFromAllGraveyards` and the controller-only branch of `resolveReturnAll`),
`resolveReturnAllWithAttachments` and `putCardsFromGraveyardAndExileOntoBattlefieldSimultaneously`. When a card's entry
pauses for a `PreEntryChoiceSupport` choice (devour, "you may have it enter tapped", a creature-type choice that shapes
entry counters, "enters with your choice of" counters, tribute), the loop goes on, and the next paused card's prompt
replaces the first one's: the first card has left the graveyard but is never placed. A paused card also enters after
the rest rather than with them. A plain return-all already enters as one batch through `BattlefieldEntryBatchSupport`
(`isPlainBattlefieldReturnAll`), as does every return with `chooseAuraAttachment`.

**Why it matters.** A card vanishes (two Tributes returned by a haste-granting mass return; two devour creatures from a
tracked return), and a paused card's entry triggers don't see the others it entered with (CR 614.12, 603.6a).

**Proposed direction.** Route these returns through `BattlefieldEntryBatchSupport` too, carrying their riders on each
`BattlefieldEntryCard` (or as after-entry steps) the way `applyEnteringAs` carries counters and attack sides, then
remove the per-card loops.

**Prompt to start it:**

```
Do refactors-to-do.md entry 59: make the remaining multi-card graveyard returns enter as one batch through
BattlefieldEntryBatchSupport. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then agent-docs/architecture/entry.md.
Start with failing card tests: a rider return-all (haste or end-step exile) and a tracked "this turn" return, each
returning two creatures with a pre-entry choice (tribute, devour), asserting both enter and both choices are asked.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 63. Graveyard-target abilities and damage-trigger filters that don't know whose choice they read

**Status:** open · **Found:** 2026-12-16, doing entry 62

**Problem.** Two places still read a chosen value without knowing which ability they judge for:
- Multi-target graveyard abilities: `TargetLegalityService.validateMultiTargetGraveyardAbility` and the
  `validateDeclarativeGraveyardTargets` it calls get only a source card id, never the `ActivatedAbility`. Their
  `matchesCardPredicate` calls and the `TargetValidationContext` they build have no gain link, so a gained
  graveyard-target ability reads the source's own "chosen type / color / name". Its callers in
  `AbilityActivationService` (the `validateMultiTargetGraveyardAbility` calls) have the ability.
- Damage-trigger filters with no source: `DamageTriggers.checkAnyCreatureCombatDamageToOpponentTriggers` and
  `checkAnyCreatureCombatDamageToOwnerTriggers` (`dealerContext`), `checkPlanarAllyCreatureCombatDamageToPlayerTriggers`
  (`triggerContext`) and `checkDelayedCreatureDealtDamageBySourceTriggers` (the source filter's context) build a
  `FilterContext` with only the watcher's controller. A source-relative filter there ("a creature of the chosen type",
  "another creature") finds no source: it reads no choice at all, the watcher's own included, and has no gain link.

**Why it matters.** CR 607.5a: a gained ability whose linked "choose" ability wasn't gained with it refers to an
undefined choice, so a Quicksilver Elemental that gained a graveyard-target ability "of the chosen type" would target by
its own choice. In the damage collectors a watcher's printed "whenever a creature of the chosen type deals combat damage
to an opponent" would never trigger, a rules error independent of gains.

**Proposed direction.** Pass the ability (or its `getGainLink()`) into `validateMultiTargetGraveyardAbility` and stamp
the link on its card-predicate checks and `TargetValidationContext`. Build the four damage contexts per ability from the
watcher (source card, permanent, snapshot) with `.withGainLink(ability.gainLink())`, as `damageFilterMatches` does.
Check first whether any card uses a source-relative filter in those four collectors.

**Prompt to start it:**

```
Do refactors-to-do.md entry 63: give multi-target graveyard ability validation the ability's gain link, and give the
four source-less DamageTriggers filter contexts their watcher as source and the reading ability's gain link (CR 607.5a).
Read AGENTS.md, agent-docs/ARCHITECTURE.md and the "linked choice" rules in
agent-docs/architecture/effect-building-blocks.md first; verify CR numbers with get_rule. Start with failing tests: a
gained graveyard-target ability "of the chosen type", and a watcher whose combat-damage trigger filter is
source-relative. Run only the touched test classes by FQCN. Don't commit.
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
