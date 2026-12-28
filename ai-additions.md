# AI additions

Things the computer opponents (`magical-vibes-ai`) can't do yet although the engine and a human player can. Each entry
says what the AI is missing, what it should do, and a ready-to-use prompt that kicks off the work.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once the AI does it and its tests pass.

---

## 1. The AI never casts a spell from a graveyard

**Status:** open · **Found:** 2026-12-10, while letting a graveyard cast name its permission (missing-features-to-do.md
entry 84)

**Tests to add:**
- None yet. Add, for each of `EasyAiDecisionEngine`, `MediumAiDecisionEngine`, `HardAiDecisionEngine` and the random AI:
  the AI casts a flashback spell from its graveyard when it has the mana and nothing better to do. With Jaya Ballard's
  emblem and a Think Twice whose flashback it can also pay, it casts through the emblem for {1}{U}.

**What it should do.** Nothing in `magical-vibes-ai/src/main` casts from a graveyard: no request the AI sends sets
`flashback`, and the MCTS `SimulationAction.BeginCast` names a hand card only. So the AI never uses flashback, retrace,
jump-start, escape, disturb, harmonize, or a permission to cast from its graveyard (Jaya Ballard's emblem, Yawgmoth's Will,
Muldrotha, Lurrus of the Dream-Den, Snapcaster Mage's grant). The engine already lists what the AI needs:
`GameActionAvailabilityService.getPlayableFlashbackIndices` gives the castable graveyard cards, and
`CastingPermissionService.graveyardCastPermissions` gives the ways each one can be cast, with the mana cost each pays.
- Consider the playable graveyard cards alongside the hand when choosing a spell to cast.
- When a card has more than one way to be cast, name one in `CastStart.castPermissionId` (CR 601.2b, 118.9a).
  Pick the payable way with the lowest mana cost. If two cost the same, prefer the one whose costs leave the most
  resources (no discard, exile or tapped creatures).
- Pay the extra choices some ways need: the land card to discard for retrace, the card to discard for jump-start, the
  graveyard cards to exile for escape, the creature to tap for harmonize, and the card type a Muldrotha-style permission
  casts as (`chosenGraveyardType`).
- Give MCTS a graveyard cast move, so the hard AI's search weighs it against the hand.

**Why it's large.** Each decision engine builds its own list of hand casts, and the MCTS moves and their
determinization assume the cast card is in the hand. The extra cost choices each need their own picking logic.

**Prompt to start it:**

```
Do ai-additions.md entry 1: let the AIs cast spells from their graveyard. Read AGENTS.md and agent-docs/ARCHITECTURE.md
first, then how AiDecisionEngine and EasyAiDecisionEngine pick a hand spell (isSpellCastable, the handlePlayCard sends),
SimulationAction.BeginCast and MCTSEngine, GameActionAvailabilityService.getPlayableFlashbackIndices,
CastingPermissionService.graveyardCastPermissions and the graveyard branch of CastSessionService.begin. Name the chosen
way in CastStart.castPermissionId (cheapest payable mana cost first). Add AI decision engine tests, starting with a
flashback spell and Jaya Ballard's emblem against a payable flashback. Run only touched test classes by FQCN. Don't commit.
```

---

## 2. The hard AI values a spell that returns a card to its hand at nothing

**Status:** open · **Found:** 2026-12-13, while pricing madness and miracle offers with their cost changes (bugs-to-fix.md
entry 96)

**Tests to add:**
- None yet. Add to `AlternativeCostOfferTaxAiTest`: the hard AI accepts a free Call to the Netherworld madness offer with a
  black creature card in its graveyard.

**What it should do.** `HardAiDecisionEngine.estimateSpellValue` scores Call to the Netherworld (return a creature card from
the graveyard to hand) at 0, so the hard AI declines even a free madness offer of it. Give returning a card to hand a value
from the card it returns. `AiDecisionEngine.handleAlternateCastXValueChoice` also works out its maximum X without the tax;
harmless today, since it taps up to the engine's capped maximum.

**Why it's large.** It isn't; one scoring rule, but it changes how the hard AI ranks every return-to-hand spell.

**Prompt to start it:**

```
Do ai-additions.md entry 2: make HardAiDecisionEngine.estimateSpellValue value returning a card from a graveyard to hand.
Read AGENTS.md first, then estimateSpellValue and AlternativeCostOfferTaxAiTest. Add a hard AI test that accepts a free
Call to the Netherworld madness offer; keep MCTS iterations low (CI has a 5-minute test timeout). Run only touched test
classes by FQCN. Don't commit.
```

---

## 3. The AI values a spell that repeats a process at nothing

**Status:** open · **Found:** 2026-12-28, when a hard AI test turned out to depend on the search's seed

**Tests to add:**
- None yet. Add to `UnlessAlternativeRansomAiTest`: in its postcombat main phase, with twelve Swamps and the opponent at 10
  life with four cards and creatures to give up, the hard AI casts Torment of Hailfire (it wins the game with X = 10).

**What it should do.** `SpellEvaluator` has no case for `RepeatEffect`, so a spell whose text is "repeat the following process
X times" scores nothing. With one castable spell in the postcombat main phase the hard AI ranks by that score and doesn't
search, so it held Torment of Hailfire in 20 of 20 tries in that position. In the precombat main phase it searches, and passing
looks as good as casting, since the simulated player can still cast the spell after combat; the real AI then doesn't. Score
`RepeatEffect` as its effect's value times the number of repeats, with X the most the AI can pay. For an "unless" penalty the
later repeats cost the opponent more, once they have nothing left to sacrifice or discard.

**Why it's large.** It isn't; one scoring rule, but it changes how the AI ranks every spell and ability that repeats a process.

**Prompt to start it:**

```
Do ai-additions.md entry 3: have SpellEvaluator value RepeatEffect. Read AGENTS.md first, then SpellEvaluator's UnlessPaysEffect
cases, HardAiDecisionEngine.tryCastSpellMCTS and UnlessAlternativeRansomAiTest. Add a hard AI test that casts a winning Torment
of Hailfire after combat, and check it with several search seeds. Run only touched test classes by FQCN. Don't commit.
```

---

<!--
Template — copy everything between the lines, give it the next number, and append above.

## N. <Short title>

**Status:** open · **Found:** YYYY-MM-DD, <context>

**Tests to add:**
- <What the AI should be tested doing.>

**What it should do.** <What the AI misses, what the engine already offers it, and the decisions it should make.>

**Why it's large.** <Scope and regression risk.>

**Prompt to start it:**

```
<A self-contained prompt that can be pasted to kick off the work.>
```
-->
