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

## 82. Searches of "your library and/or graveyard" still move what they find through library search parameters

**Status:** open, waits for the owner's decision about its prompts · **Found:** 2026-12-16, engine-wide refactor
survey (choices). Other searches, hand choices, looks picked in the search window and free casts from a library are steps by now
(`SearchLibraryEffect`, `ChooseCardEffect`, `LookAtTopCardsEffect.followingSteps`, `SearchWindowCastSupport`).

**Problem.** Searches of "your library and/or graveyard" (`AndOrSearchZonesChoice`, `BATTLEFIELD_ATTACHED_TO_PERMANENT`) still move
what they find by their `LibrarySearchParams` (`finishMovingSearch`).

**Proposed direction.** Search with `LibrarySearchParams.choosing`, then a following step that moves the cards found, as the other
searches do; `finishMovingSearch` and the destination go with it.

---

## 132. Judging an entering permanent edits the live battlefields
**Found:** 2026-12-27, refactors entry 112.
`BattlefieldPlacementService.isCreatureAsEntering` and `hasLostAbilitiesAsEntering` put a battlefield list with the entering permanent into
`gameData.playerBattlefields` and swap `layeredBoardCache` back afterwards, and `hideSimultaneouslyEntered` takes batch-mates off the live
battlefields while an entry is judged and puts them back. All of it runs inside the entry of a permanent (a command, never an availability
question), so nobody else sees it, but it is the trick pricing a hand card used. `LayerSystemService.beginPassWithEnteringPermanent`
(`GameQueryService.withEnteringPermanent`) already judges the layers without it; what keeps the swap is that amounts, conditions and the
static-source scan walk `playerBattlefields` themselves and so wouldn't count the entering permanent (CR 614.12 wants its own static
abilities applied as though it were there). Likely fix: a view of the battlefields carried by the layered pass with one accessor, as
`LayerSystemService.handOf` is for hands; far more readers than hands have, so measure first.

---

## 134. Looks that put cards from a list onto the battlefield still move them in the answer

**Status:** open, the looks that put the chosen cards into the hand, on top of the library or into another zone are steps ·
**Found:** 2026-12-28, while the free casts from a library became steps (entry 82).

**Problem.** `PendingInteraction.LibraryRevealChoice` asks for cards from a list that shows every looked-at or revealed card. For most
effects it only asks: `ChooseCardEffect.pickingInWholeList` records the answer as its `StepKind.CHOOSE` step, and the steps after it
(`LookAtTopCardsEffect.followingSteps`) move the cards. Where the chosen cards enter the battlefield or are manifested, its `onto`
(`OntoBattlefield`, nine components) still says what to do with them and with the rest, the looked-at cards are out of the library
while the player chooses, and `LibraryChoiceHandlerService.completeLibraryRevealChoice` moves them as the answer comes in.

These looks begin it: `LookAtTopCardsEffectHandler.resolveMayPutOntoBattlefield` (about 40 cards, `movesTheCards`),
`LookAtTopXCardsPermanentsToBattlefieldRestToGraveyard` (4 cards), `GuildFeudSupport`, the throne room of
`VentureIntoDungeonEffectHandler`, `ManifestDreadEffectHandler` (36 cards) and `ManifestOneOfTopTwoEffectHandler`. So does
`ReturnCardExiledWithSourceToBattlefieldEffectHandler` (about 12 cards), which is no look and has a marker of its own
(`PendingReturnExiledWithSourceCard`).

**Proposed direction.** Two stages, each of which leaves nothing of the old way for the forms it moves:

1. Face-up entries: `PutCardsOntoBattlefieldEffect` over `cardsThisWay(CHOOSE)` after the choice, then the rest. The parts to carry
   over are the batch entry, tapped, an entry replacement (`EnterWithCountersEffect`), the follow-up on the entered permanents
   (`LibrarySelectionFollowUp`), the recorded count (`recordChosenCount`, readable as `AmountThisWay(CHOOSE)`), a declined card that may
   go to the hand instead, "exile them first" (Xenagos) and the total mana value (`ChooseCardEffect.withTotalManaValueAtMost` already
   bounds the list). A card that can't enter is already left out by `ChooseCardEffectHandler.withoutBarredFromEntering`.
   `PendingLibraryRevealRemainder` and `PendingReturnExiledWithSourceCard` go with them.
2. Face-down entries: cloaked, manifest dread, manifest one of two. Then `onto`, the placement in `LibraryChoiceHandlerService` and
   `LookAtTopCardsEffect.movesTheCards` can go.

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
