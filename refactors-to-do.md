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

## 82. Free casts from a library still go through library search parameters

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices). Searches, hand choices and looks whose card is
picked in the search window are steps by now (`SearchLibraryEffect`, `ChooseCardEffect`, `LookAtTopCardsEffect.followingSteps`).

**Problem.** A free cast of a card looked at, revealed or exiled from a library is still a `LibrarySearchParams` with a destination
that means "cast it": `CAST_WITHOUT_PAYING`, `DISCOVER`, `CAST_ONE_AND_PUT_REST_INTO_HAND`, `EXILE_AND_MAY_CAST_WITHOUT_PAYING`,
`EXILE_FACE_DOWN_AND_MAY_CAST_OR_PUT_INTO_HAND`, each with its own handler in `LibraryChoiceHandlerService`. Only they use
`sourceCards` as cards held out of the library, `reorderRemainingToTop/Bottom`, `restToExile`, `grantHaste`,
`sacrificeAtEndStep`, `discoverValue`, `filterCardTypes`, `mayCastManaValueAtMost`, `offeredFaces` and `castBaseGenericCost`.
Users: `LookAtTopCardsAndMayCastEffect`, `LookAtTopCardsMayCastExiledNonlandCardEffect`, cascade, discover, Discover the
Impossible, `CastCardEffectHandler`'s library cast, `GraveyardReturnSupport` and
`RevealTopCardsOfTargetPlayerUntilInstantOrSorceryAndCastEffect`.

**Proposed direction.** Look or exile, `CastCardEffect` / `CastCardsWithoutPayingManaCostEffect` over the cards that step named, then the
rest as a following step (`Subjects.theRest`); a spell that isn't cast stays among the rest. What the player is shown stays the same.

**Also open.**
- Searches of "your library and/or graveyard" (`AndOrSearchZonesChoice`, `BATTLEFIELD_ATTACHED_TO_PERMANENT`) and the search that exiles
  any number of cards one by one (`EXILE_PLAYABLE_ANY_NUMBER`) still move what they find (`finishMovingSearch`); the first waits for
  the owner's decision about its prompts.
- Looks whose cards are picked in a list (`PendingInteraction.LibraryRevealChoice`, about 30 components) are flag records of the same
  kind. File them as an entry of their own when the free casts are done.

---

## 131. An AI pays activated abilities and resolution costs only with sources it just taps
**Found:** 2026-12-27, refactors entry 116.
`ManaPaymentPlanner` finds the mana abilities for every payment, but uses those that cost mana, a counter, life or their source only
for a spell (`ManaPaymentPlanner.plans`, `AiManaManager.buildVirtualManaPoolForCast`). The callers that pay an activated ability
(`AiManaManager.tapSourcesForAbilityCost`, about ten places in the engines and `GameSimulator.executeActivatedAbility`), a tax or
an effect's cost judge `buildVirtualManaPool` alone and then tap, without asking the plan, so a pool that is an upper bound
(`ManaPool.isUpperBound`) would make them activate what they can't pay. Likely fix: have them ask `canPay` with a `ManaPaidFor` of
the ability, then let the plan use the other abilities there too, with a price that fits what is bought.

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
