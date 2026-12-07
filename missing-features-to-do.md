# Missing features to do

Engine features that don't exist yet, found while fixing card tests. Each entry lists the tests that
fail because the feature is missing, what the rules require, and a ready-to-use prompt that kicks off
the implementation.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once the feature has landed and its tests pass.

---

## 67. Ability copies go on the stack before their new targets are chosen

**Status:** open · **Found:** 2026-10-28, copy-spell staging fix (C batch)

**Failing tests:**
- None yet. Add one per retarget handler: while the "choose new targets" prompt for a copied activated or
  triggered ability is pending, the copy must not be on `gd.stack`.

**What the rules require.** CR 707.10c: "Once the player has decided what the copy's targets will be, the
copy is put onto the stack with those targets." This applies to copies of abilities as well as spells. Spell
copies now wait in `GameData.stagedSpellCopies` until the decision is made
(`CopySupport.addCopyToStack(..., retargetPrompt)` and `commitDecidedStagedCopies`, called from the
`InputCompletionService` epilogue). Ability copies still go straight onto the stack first and are then
retargeted there: `CopyAbilityRetargetHandler`, `CopyActivatedAbilityRetargetHandler`,
`CopyTriggeredAbilityRetargetHandler`, `CopyControllerActivatedAbilityEffectHandler.copy` (every ability copy, `CopySpellOrAbilityEffectHandler`'s too), and the
ability per-target (psychic-battle) prompts. Becomes-target triggers such as ward (CR 702.21a) can
therefore fire for the copy's original targets even when it is retargeted.

**Why it's large.** It spans several copy handlers (Rings of Brighthearth, Strionic Resonator, Lithoform
Engine, Kurkesh and similar) and their retarget handlers. Each retarget lookup must find staged ability
copies, and many existing tests assert the copy on the stack while its prompt is pending (the spell fix
changed about 45 such assertions).

**Prompt to start it:**

```
In magical-vibes, extend the spell-copy staging from CopySupport (stagedSpellCopies,
addCopyToStack with a retargetPrompt, commitDecidedStagedCopies) to copies of activated and triggered
abilities, so an ability copy enters the stack only after its controller decides its targets (CR 707.10c;
verify with get_rule). Cover CopyAbilityRetargetHandler, CopyActivatedAbilityRetargetHandler,
CopyTriggeredAbilityRetargetHandler, CopyControllerActivatedAbilityEffectHandler.copy (every ability copy) and the
ability psychic-battle prompts. Commit triggers (ability-copy triggers, becomes-target triggers for the
final targets only) must fire when the copy enters the stack. Add tests (copy absent from the stack while
the prompt is pending; ward on a retargeted-away original target doesn't trigger), update tests that read
the copy from the stack mid-prompt, and run the copy-card regression tests one class at a time.
```

## 68. Triggers from a committed copy are placed between copies created together

**Status:** open · **Found:** 2026-10-28, copy-spell staging fix (C batch)

**Failing tests:**
- None yet. Add one with storm (or another multi-copy effect) plus a "whenever you copy a spell" or ward
  trigger, checking that all copies are on the stack before any of those triggers.

**What the rules require.** CR 603.3: a triggered ability is put on the stack "the next time a player would
receive priority." When one effect creates several copies, no player receives priority between them, so
every copy should be on the stack before any trigger they caused, and those triggers then go on top, in
APNAP order (CR 603.3b). `CopySupport.commitDecidedStagedCopies` (and the immediate `addCopyToStack` path)
calls `checkSpellCopyTriggers` and `checkBecomesTargetOfSpellTriggers` per copy. Any trigger those checks
put onto the stack right away can end up between copies. The pre-staging code did the same per copy.

**Why it's large.** The fix is to queue those triggers as pending until the batch of copies is committed,
then stack them together. That touches how the copy and becomes-target trigger collectors push entries,
and those collectors are shared with ordinary spell casting.

**Prompt to start it:**

```
In magical-vibes, make the triggers caused by copying spells (checkSpellCopyTriggers and
checkBecomesTargetOfSpellTriggers called from CopySupport.addCopyToStack and commitDecidedStagedCopies)
wait until all copies made by the same effect are on the stack, then go on the stack together in APNAP
order (CR 603.3 / 603.3b; verify with get_rule). First write a failing test (e.g. Grapeshot or another
storm card with a "whenever you copy a spell" permanent or a ward target) showing a trigger landing
between copies. Keep ordinary cast-time trigger behavior unchanged; run the copy-card and storm
regression tests one class at a time.
```

---

## 69. The frontend can't activate an "any player may activate" ability on another player's permanent

**Status:** open (backend done 2026-10-30) · **Found:** 2026-10-28, F-card test batch

**What the rules require.** Flailing Soldier and similar permanents (Oona's Prowler and others flagged
`ActivatedAbility.isActivatableByAnyPlayer()`) let any player activate the ability. The backend now accepts an
optional `sourcePermanentId` on `ActivateAbilityRequest` (resolved through `GameService.activateAbility`'s
source-ID overload), so the index ambiguity is gone server-side; the harness uses `activateAbilityOfPermanent`.
The Angular app still only offers activations on the player's own battlefield (`targeting-choice.service.ts`
reads `myBattlefieldFn()`), and the permanent view doesn't expose `activatableByAnyPlayer`.

**Why it's large.** The permanent view needs the flag, opponent permanents need click handling and an
ability menu, and the request has to carry `sourcePermanentId`.

**Prompt to start it:**

```
In magical-vibes, let the Angular frontend activate "any player may activate" abilities (ActivatedAbility
.isActivatableByAnyPlayer()) on permanents the player doesn't control: expose the flag in the permanent view,
offer those abilities when clicking an opponent's permanent, and send ActivateAbilityRequest.sourcePermanentId.
Read agent-docs/ARCHITECTURE.md first (view immutability, networking).
```

---

## 70. Snowfall's "may add" mana needs an optional choice inside a triggered mana ability

**Status:** open · **Found:** 2026-10-30, O/P mixed card-test batch

**Disabled tests:**
- `SnowfallTest` "The Island's controller may decline Snowfall's additional mana"

**What the rules require.** Snowfall's Oracle text says that whenever an Island is tapped for mana, its
controller *may* add an additional {U} (and another if the Island is snow). That is a triggered mana ability
(CR 605.1b): it resolves immediately, without the stack, but the "may" is still a choice for the Island's
controller. `LandTapTriggerCollectorService.handleAddRestrictedManaWhenSubtypeLandTapped` adds the mana with no
choice at all.

**Why it's large.** The engine has no way to ask a question in the middle of a mana ability, because mana
abilities resolve synchronously inside cost payment and auto-tapping. It needs a pending optional-choice path
for triggered mana abilities that also works while a cost is being paid. The other `SnowfallTest` tests
(`opponentIslandAlsoBenefits`, `islandAddsRestrictedBlue`, `snowIslandAddsTwoRestrictedBlue`,
`islandManaPaysCumulativeUpkeep`, `multipleSnowfallsAddSeparateSnowBonuses`, `insufficientManaSacrificesSnowfall`)
assume the mana is added with no prompt. Once the prompt exists they have to answer it, or the engine has to
add the mana by default and only ask when it matters.

**Prompt to start it:**

```
In magical-vibes, support optional choices in triggered mana abilities (CR 605.1b), starting with Snowfall's
"that player may add an additional {U}". LandTapTriggerCollectorService.handleAddRestrictedManaWhenSubtypeLandTapped
currently adds the mana unconditionally. Design how a mana ability can ask its controller a yes/no question,
including while mana is being tapped to pay a cost, then make SnowfallTest "The Island's controller may decline
Snowfall's additional mana" pass and update the other SnowfallTest flows to answer the new prompt. Read
agent-docs/ARCHITECTURE.md first and verify every CR number with the rules MCP.
```

---

## 71. Fluttershy's "creature with a tail" depends on card art

**Status:** open · **Found:** 2026-10-30, mixed card-test batch

**Disabled tests:**
- `FluttershyTest` "Only creatures with tails receive counters"

**What the rules require.** Fluttershy (`SLD` 1538) reads "Put a +1/+1 counter on each creature with a tail
target player controls." Whether a creature has a tail is decided by looking at its art, as with the
Unfinity-style physical-characteristic cards. Scryfall has no ruling and the card data has no field for it. The
engine currently puts a counter on every creature the target player controls.

**Why it's large.** It needs a way to answer art-based questions: either per-card data (a curated "has a
tail" flag, a guess for thousands of cards) or a prompt that lets the players decide each creature. Neither
exists.

**Prompt to start it:**

```
In magical-vibes, decide how art-based characteristics such as Fluttershy's "creature with a tail" should be
answered (curated per-card data or a player prompt), implement it, restrict Fluttershy's counter effect to
creatures with a tail, and re-enable FluttershyTest "Only creatures with tails receive counters". Read
agent-docs/ARCHITECTURE.md first.
```

---

## 72. The AI's must-attack-alongside hint ignores attacker-count caps

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Failing tests:**
- None yet. Add an AI test: Silent Arbiter (or another "no more than one creature can attack") with a conditional
  "attacks if another creature attacks" requirement; the AI's declaration must be legal.

**What the rules require.** CR 508.1d: the declaration must obey the maximum number of requirements that can be obeyed
without disobeying a restriction. The engine's legality check searches for that maximum (`CombatAttackService`), but
`CombatAttackService.getMustAttackAlongsideIndices`, which `AiDecisionEngine` uses to add required attackers, adds every
creature a conditional requirement names without checking attacker caps, so the AI can propose an illegal declaration.

**Why it's large.** The hint has to reuse the requirement search's restriction model (caps, taxes, alone/power
restrictions) rather than a list of indices.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 72: make CombatAttackService.getMustAttackAlongsideIndices (used by
AiDecisionEngine) respect attacker-count caps and the other restrictions the requirement search obeys (CR 508.1d,
verify with get_rule). Add an AI test with Silent Arbiter and a conditional requirement. Don't commit until I say so.
```

---

## 73. Attack and block requirement searches give up after 200,000 declarations

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Failing tests:**
- None. A board large enough to exhaust the budget is needed to show it.

**What the rules require.** CR 508.1d and 509.1c: a declaration is illegal if it obeys fewer requirements than the
maximum possible. `CombatAttackService` and `CombatBlockService` find that maximum by search
(`REQUIREMENT_SEARCH_BUDGET = 200_000`); past the budget they settle for the best found so far, so on a huge board a
declaration obeying fewer than the true maximum can be accepted.

**Why it's large.** An exact answer needs a better algorithm (pruning, a matching formulation for block requirements)
whose cost stays bounded for AI simulations.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 73: replace the budgeted requirement searches in CombatAttackService and
CombatBlockService (REQUIREMENT_SEARCH_BUDGET) with exact maximum-requirement computations that stay fast (CR 508.1d,
509.1c; verify with get_rule). Benchmark against the current searches and keep the existing requirement tests green.
Don't commit until I say so.
```

---

## 74. Underbridge Warlock: is its one-time boon spent as it triggers or as it resolves?

**Status:** open · **Found:** 2026-11-19, closing the durations refactor

**Failing tests:**
- None; this is an open rules question.

**What the rules require.** Unsettled: Underbridge Warlock's boon ("at the beginning of your end step, if you have a
boon, …") has no official ruling on when a one-time boon is used up. Other boons are spent as they trigger
(`GameData.useDelayedAbility`); this one is spent as it resolves (`CreateBoonEffect.usedAsItResolves`,
`ConsumeBoonEffect`), so its "if you have a boon" rider still sees it, which keeps the engine's earlier behaviour.

**Why it's large.** Not large; it needs a ruling (Scryfall `get_rulings`, then the web) before any change.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 74: check Underbridge Warlock's rulings with get_rulings and search the web for how
a one-time boon is used up. If spent as it triggers, drop usedAsItResolves/ConsumeBoonEffect for it and update its
tests; otherwise remove this entry. Don't commit until I say so.
```

---

## 75. Exiling a resolving spell: no CR 616.1 choice beyond two source-tracked exiles

**Status:** open · **Found:** 2026-11-19, Triggering-class audit

**Failing tests:**
- None yet. Add one: a dream-counter (or plot / suspend / Feather-style return) exile and a source-tracked exile
  (Rod of Absorption) both apply to one instant; its controller must choose which.

**What the rules require.** CR 616.1: when two or more replacement effects would modify the same event, the affected
object's controller chooses one to apply. `ExileTriggeringSpellEffectHandler` offers that choice only between two
`TRACKED_BY_SOURCE` exiles (`StackEntry.competingExileSourcePermanentIds`). Any other pair is settled by marking order:
the handler returns early once the spell has an `ExileSpellEffect`, while `DREAM_COUNTER` / `PLOTTED` go to
`GameData.spellsWithDreamCounterOnResolution` / `spellsWithPlotOnResolution` and `RETURN_TO_HAND_AT_NEXT_END_STEP` to a
`StackEntry` flag without checking the others.

**Why it's large.** Every `TriggeringSpellExile` kind needs one competing-replacement record and one choice point where
the spell resolves.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 75: generalize StackEntry.competingExileSourcePermanentIds into a record of every
TriggeringSpellExile replacement that applies to a resolving instant/sorcery, and let its controller choose one as it
resolves (CR 616.1, verify with get_rule). Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Add tests for each kind
competing with a source-tracked exile. Run only touched test classes by FQCN. Don't commit until I say so.
```

---

## 77. "Cast from your hand" triggers match a spell cast from another player's hand

**Status:** open · **Found:** 2026-11-19, Triggering-class audit

**Failing tests:**
- None yet. Add one: under Sen Triplets, its controller casts an instant from an opponent's hand while controlling
  Goliath Daydreamer; Goliath must not trigger.

**What the rules require.** Goliath Daydreamer ("from your hand"), Lilah, Undefeated Slickshot and Gandalf of the Secret
Fire trigger only for spells cast from their controller's own hand; Swindler's Scheme ("from their hand") only for the
caster's own hand. `StackEntryCastFromZonePredicate` compares only `StackEntry.getSourceZone()`
(`PredicateEvaluationService.matchesStackEntryPredicate`, `TargetLegalityService`), and a Sen Triplets cast through
`SpellCastingService.playFromHandOf` records `Zone.HAND` (`GameData.castingSourceZone`), so the spell matches.

**Why it's large.** Not large: record that the spell came from another player's hand (or compare the card's owner with
the caster, CR 400.3 puts a card only in its owner's hand) and teach the predicate.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 77: make StackEntryCastFromZonePredicate(HAND) (or a variant) match only spells cast
from the caster's own hand, so a Sen Triplets cast from an opponent's hand doesn't fire Goliath Daydreamer, Lilah,
Gandalf of the Secret Fire or Swindler's Scheme. Verify every CR number with get_rule. Add tests with Sen Triplets.
Don't commit until I say so.
```

---

## 79. A card's id survives zone changes, so an opponent can recognize a card cast face down

**Status:** open · **Found:** 2026-11-22, face-down stack leak fix (`b6fa735b07`), by reading the code

**Failing tests:**
- None yet. Add one: an opponent is sent a card face up (revealed from a hand, or returned from the battlefield to a hand),
  it's then cast face down, and no id in what that opponent is sent afterwards matches an id sent with the card's name.
  `FaceDownStackIdentityTest.differentMorphsLookTheSame` leaves the ids out of its comparison today.

**What the rules require.** CR 708.5: a player can't look at face-down spells or permanents another player controls.
CR 400.7: an object that changes zones becomes a new object with no relation to its previous existence, and CR 701.20d
says the same of revealed library cards that are reordered. CR 708.6 still needs face-down objects to be told apart
while they stay where they are. The engine keeps one `Card.getId()` for the card's whole game and sends it to every
player: `StackEntryViewFactory.createFaceDownSpell` uses `getTargetableId()` (the card's id, for a spell) and
`PermanentViewFactory` passes `permanent.getCard().getId()` to `CardViewFactory.createFaceDown`. The masked views hide
the name, but a client that remembers the id from when the card was public or revealed knows which card it is.

**Why it's large.** It needs opaque ids across the protocol: the engine keys zones, targets, tracking maps and prompts by
the card's id, the networking views, the game log's card segments and the prompts send it, and the client sends it back
in answers and uses it to follow cards. An id that changes as a card becomes hidden has to be translated in both
directions, per game, and survive reconnects, and any path that still sends the engine's id reopens the leak.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 79: stop clients from linking a hidden or face-down card to an earlier sighting by
its id. First read agent-docs/ARCHITECTURE.md, agent-docs/architecture/casting-stack.md (the face-down section),
FaceDownVisibility and FaceDownStackIdentityTest, and verify CR 400.7, 701.20d, 708.5, 708.6 and 708.9 with get_rule.
Then inventory every card id that leaves the server (views, log segments, prompts, events, reconnect) and every id the
client sends back, including hands, libraries and cards exiled face down, and propose a design: prefer opaque ids at
the protocol boundary that change when a card becomes hidden and stay stable while it stays put, over changing
Card.getId() in the engine. Show me the design and wait for my approval before implementing it, since it changes the
protocol and the frontend. Then start with a failing test. Don't commit until I say so.
```

---

## 81. A player can't tell their own face-down permanents apart on the board or in id-only prompts

**Status:** open · **Found:** 2026-11-23, face-down prompt fix (`7f0153443c`), by reading the code

**Failing tests:**
- None yet. Add: a player controls two face-down permanents of different cards; the board state sent to that player
  tells them apart (the card, or at least a stable per-player label), the state sent to the opponent doesn't, and a
  "choose a permanent you control" prompt offering both lets that player tell which is which.

**What the rules require.** CR 708.5: a player may look at a face-down permanent they control, and no player may look
at one another player controls. CR 708.6: a player who controls several face-down spells or permanents must be able to
tell them apart at all times. CR 724.4: the controller of a controlled player also sees that player's face-down
permanents. `7f0153443c` fixed the prompts that carry text (`FaceDownVisibility.nameShownTo(gameData, permanent,
viewerId)`): damage replacement-order labels, combat damage assignment and the Illicit Auction bid. But
`PermanentViewFactory` masks a face-down permanent the same way for every player (`createFaceDownCardView`), and the
usual permanent prompts (`permanentPick`, `multiPermanentPick`) send only ids, which the client draws from that masked
board. So two of a player's own face-down creatures look identical to them on the board and in those prompts.

**Why it's large.** The board view has to differ per player: the controller (and whoever controls that player) gets the
card's view alongside the face-down one, and everyone else keeps the masked view. That touches how game state is built
and broadcast (one shared view today, or per player?), reconnects and spectators, and the client, which has to show a
face-down permanent its controller may peek at (a face-down frame plus the card on hover) and use it in permanent
choices. It must not reopen entry 79 (ids that link a hidden card to an earlier sighting). About 90 text prompts in some
60 handlers still name a face-down permanent with `publicName`, and about 94 targeting error messages in
`TargetLegalityService` have no known recipient; those can move to `nameShownTo` in the same pass.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 81: let a player tell their own face-down permanents apart on the board and in
permanent prompts, without showing them to anyone else. First read agent-docs/ARCHITECTURE.md, the face-down sections of
agent-docs/architecture/casting-stack.md, FaceDownVisibility (maySee, nameShownTo), PermanentViewFactory,
FaceDownControllerPromptTest and FaceDownStackIdentityTest, and verify CR 708.5, 708.6 and 724.4 with get_rule. Then
trace how board state reaches each player (built once or per viewer, reconnects, spectators) and how the client renders
a permanentPick/multiPermanentPick choice, and propose a design: a per-viewer permanent view that adds the card for its
controller, how the client shows it, and how it stays clear of entry 79's id linking. Show me the design and wait for my
approval before changing the protocol or the frontend. Start with failing tests. Don't commit until I say so.
```

---

## 82. No client chooser for an "[A] or [B]" additional cast cost

**Status:** open · **Found:** 2026-11-26, effect cleanup step 10 run U7 (entry 17's U7 Q3, refactors-to-do.md entry 18 line O85);
moved here 2026-11-28 by the owner

**Failing tests:**
- None yet (the engine side works: the card tests cast these spells by request). Add frontend tests: casting Bone Shards from hand
  with both a creature and another card available asks whether to sacrifice a creature or discard a card, then asks for the
  permanent or the card, and the cast request carries `sacrificePermanentId` or `discardHandCardIndex`; with only one alternative
  payable, it goes straight to that alternative's picker.

**What the rules require.** CR 601.2b: a player announces which alternative or additional costs they intend to pay as the spell is
cast. Bone Shards ("sacrifice a creature or discard a card"), Demand Answers ("sacrifice an artifact or discard a card"), Minion
Missile and Souls of the Lost ("discard a card or sacrifice a permanent") have an `AnyOfCost` as `addCastingCost`.
`AdditionalSpellCostService.chosenAlternative` reads the chosen alternative from whichever selection field of the cast request is
filled in, and the AI fills them in. The client has a life-or-mana chooser (`additionalCostLifePayment` /
`additionalCostManaCost` in `targeting-choice.service.ts`) and a sacrifice picker, but nothing that offers the discard
alternative, so a human player can't cast these spells by discarding a card.

**Why it's large.** The game view has to tell the client which alternatives a hand card's additional cost has and which are
payable now (today it sends only the life-and-mana pair), and the client needs a chooser plus a hand-card picker for the discard,
fitted into the cast flow before targets (CR 601.2b, before 601.2c). Free casts have their own engine chooser
(`ExileFreeCastQueueSupport`, "Choose how to pay the additional cost."), which entry 83 tracks (refactors-to-do.md entry 18
lines O86, O90 and O91, moved there).

**Prompt to start it:**

```
Do missing-features-to-do.md entry 82: a client chooser for an "[A] or [B]" additional cast cost (AnyOfCost as addCastingCost).
Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then AdditionalSpellCostService (chosenAlternative), how the game view
describes a hand card's additional costs, and the cast flow in magical-vibes-frontend's targeting-choice.service.ts
(additionalCostLifePayment, the sacrifice picker). Verify CR 601.2b and 601.2c with get_rule. Propose the view field and the
client flow (choose the alternative, then its permanent or card, before targets) and show me before changing the protocol.
Cover Bone Shards, Demand Answers, Minion Missile and Souls of the Lost, with tests on both sides. Don't commit.
```

---

## 83. Free casts can't pay a non-mana additional or kicker cost, or choose it at announcement

**Status:** open · **Found:** 2026-11-27, rules-fixes run FC-4 (refactors-to-do.md entry 18, lines N5, O86, O90 and O91); moved
here 2026-11-28 by the owner

**Failing tests:**
- None yet. Add, each cast free from exile (`ExileFreeCastQueueSupport`) and from the top of a library: a kicker with a sacrifice,
  tap or discard cost is offered and paid; a free Soaring Stoneglider exiles two graveyard cards instead of paying its mana
  alternative; a free Feed the Cycle forages; Disruption Protocol (tap), Wild Unraveling (blight) and Soaring Stoneglider can be
  cast from exile and from the top of the library; the additional-cost chooser is asked before the targets.

**What the rules require.** CR 601.2b: as a spell is cast, its caster announces which additional and kicker costs they intend to
pay, and that is before targets are chosen (CR 601.2c). The free-cast paths fall short in four ways:
- N5: a free cast never offers a kicker with a non-mana cost (sacrifice, tap or discard). FC-4 made the mana kicker offered
  whenever mana abilities could pay it (`ExileFreeCastSupport.offerKickerForFreeCast`, CR 601.2g).
- O90: a free cast doesn't offer an "[A] or [B]" cost's graveyard-exile or forage alternative, so a free Soaring Stoneglider or
  Feed the Cycle pays its mana alternative or is skipped.
- O91: exile and library-top casts refuse tap, blight and graveyard-exile-or-mana spells (Disruption Protocol, Wild Unraveling,
  Soaring Stoneglider) as "not supported from this zone". FC-3 made library top take an "[A] or [B]" cost of sacrifice, mana,
  life and discard alternatives.
- O86: the free-cast additional-cost chooser ("Choose how to pay the additional cost.") is asked after the targets. It changes
  play for no card today.

**Why it's large.** The free-cast flow needs pickers it doesn't have (a graveyard-exile picker, a Food picker, the non-mana kicker
pickers) on the prepared entry, and the exile and library-top casts need request fields for them. Moving the chooser before the
targets means carrying the chosen alternative through every free-cast target prompt (`ExileCastSpellTarget`,
`LibraryCastSpellTarget`, `GraveyardCastSpellTarget`) to `beginSacrificeCostIfNeeded`. The AI has to answer each new prompt.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 83: let free casts and exile / library-top casts pay every non-mana additional and kicker
cost, chosen as the spell is announced. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then ExileFreeCastQueueSupport,
ExileFreeCastSupport.offerKickerForFreeCast, the free-cast target prompts (ExileCastSpellTarget, LibraryCastSpellTarget,
GraveyardCastSpellTarget) and beginSacrificeCostIfNeeded, and the FC-3 / FC-4 Outcomes in rules-fixes.md (git show
75990c830da:rules-fixes.md). Verify CR 601.2b, 601.2c and 601.2g with get_rule and the cards' Oracle text with get_card. Propose
the pickers and request fields and show me before changing the protocol. Start with failing tests for the cards the entry
names. Run only the touched test classes by FQCN. Don't commit.
```

## 84. A graveyard cast request can't name which cast permission to use

**Status:** open · **Found:** 2026-11-27 and 2026-11-28, rules-fixes runs PP-1 and MC-2d (refactors-to-do.md entry 18, lines
O47 and N80); moved here 2026-11-28 by the owner

**Failing tests:**
- None yet. Add: with Jaya Ballard's emblem, a graveyard card whose printed flashback cost can be paid can be cast through the
  emblem for its mana cost instead.

**What the rules require.** CR 601.2b and 118.9a: the caster announces which alternative cost they apply, and only one can be
applied. The engine picks for them here:
- N80: with Jaya Ballard's emblem, a card whose printed flashback cost can be paid is always cast with flashback, because the
  graveyard request has no way to ask for the emblem's cast. The emblem casting for the mana cost, not with flashback, is
  already right and pinned (P3).

A hand cast already names its alternative cost (`PlayCardRequest.alternativeCostId`, announced by
`GameService.castForAlternativeCost`, listed by `GameQueryService.handAlternativeCosts`); O47 was fixed that way.

**Why it's large.** A request field naming the chosen cost or permission has to be threaded through the about 14
`playFlashbackSpell` overloads of `GameService` and `SpellCastingService`, `GameData.GraveyardCastReplay`,
`PlayCardRequestDispatchService`, the websocket message, the frontend's cast flow and the AI.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 84: a graveyard cast request that names the cast permission the caster chose. Read
AGENTS.md and agent-docs/ARCHITECTURE.md first, then how a hand cast names its alternative cost
(GameService.castForAlternativeCost, GameQueryService.handAlternativeCosts), the playFlashbackSpell
overloads in GameService and SpellCastingService, GameData.GraveyardCastReplay and PlayCardRequestDispatchService. Verify CR
601.2b and 118.9a with get_rule. Propose the request field, the view data the client needs to offer the choice, and the AI's
pick, and show me before changing the protocol. Start with a failing test for Jaya Ballard's emblem. Run only the touched
test classes by FQCN. Don't commit.
```

## 85. An exile play permission can't cast an Adventure

**Status:** open · **Found:** 2026-11-27, rules-fixes runs CP-1 and FC-4 (refactors-to-do.md entry 18, line N77, with N11 and
N12's rest); moved here 2026-11-28 by the owner

**Failing tests:**
- None yet. Add: Ragavan's or Daxos's "you may cast that card" on an exiled land card with an Adventure (one of the FIN towns)
  lets its Adventure be cast but not the land be played; Nathan Drake, Treasure Hunter's exile cast can cast an Adventure;
  an adventurer creature card exiled by Lukka, Coppercoat Outcast's +1 can be cast as its Adventure (its ruling).

**What the rules require.** CR 716.3: as a player plays an adventurer card, they choose whether to play it normally or as an
Adventure, and CR 716.3a: only the Adventure's characteristics are evaluated to see if it can be cast. The FIN towns' rulings let
a "you may cast that card" effect cast the Adventure. No exile cast path does: `playCardFromExile` casts the card itself, the
dispatch's `adventure` flag goes to the hand path, and `ExileReducedCastSupport.castFromExileWithNormalCostDuringResolution`
also casts only the card. So `ExileTopCardMayPlayThisTurnEffect`'s `castOnly` gives such a land card no permission, and the
permission can't be given without also letting the land be played.

**Why it's large.** Every exile cast path (plain permission, reduced cost, free cast during resolution) needs an Adventure
branch, and the request and the client have to say which half is cast.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 85: let an exile play or cast permission cast an adventurer card as an Adventure. Read
AGENTS.md and agent-docs/ARCHITECTURE.md first, then playCardFromExile, the adventure flag in PlayCardRequestDispatchService,
ExileReducedCastSupport.castFromExileWithNormalCostDuringResolution and ExileTopCardMayPlayThisTurnEffect. Verify CR 716.3 and
716.3a with get_rule and the FIN towns' rulings with get_rulings. Start with failing tests (Ragavan or Daxos on a town, Nathan
Drake, Treasure Hunter). Show me any protocol change first. Run only the touched test classes by FQCN. Don't commit.
```

---

## 86. Ability borrowers in a dependency loop aren't applied in timestamp order

**Status:** open · **Found:** 2026-11-27, rules-fixes run LY-5 (refactors-to-do.md entry 18, line L11); moved here 2026-11-28 by
the owner

**Failing tests:**
- None yet. Add: an Experiment Kraj under each player, each with a +1/+1 counter, so each has the other's activated abilities;
  neither has a second copy of its own "{T}: Put a +1/+1 counter on target creature." ability. Then a loop of three borrowers
  (Experiment Kraj with Marvin, Murderous Mimic or Robaran Mercenaries), where none misses a lender's borrowed abilities.

**What the rules require.** Experiment Kraj "has all activated abilities of each other creature with a +1/+1 counter on it", so
two of them each borrow from the other: each borrowing effect depends on the other, a dependency loop. CR 613.8b: the effects
in a dependency loop are applied in timestamp order, the dependency rule ignored. The engine
(`GainActivatedAbilitiesOfOwnCreaturesEffect`, every player's creatures for Kraj) approximates it by the order it assembles the
borrowers in: the borrower being assembled supplies only its card's own abilities, so an earlier lender in the loop comes out
right, but a later one supplies its borrowed abilities too. By the code, of two Experiment Krajs the earlier gets a second copy
of its own ability, and a three-borrower cycle can miss a lender's borrowed abilities. Rare: it needs Kraj (legendary, so one
per player) or another borrower lending to and borrowing from each other.

**Why it's large.** The layered pass needs every borrower's lender graph to find the loops, then applies each loop's borrowing
in timestamp order (CR 613.8b) and the rest in dependency order. Borrowed abilities feed the linked-ability and exile links that
LY-5 built (CR 607.2a), and the layered board fingerprint has to stay right for cached borrows.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 86: apply ability borrowers that form a dependency loop in timestamp order (CR 613.8b).
Read AGENTS.md, agent-docs/ARCHITECTURE.md and the layer system topic file first, then GainActivatedAbilitiesOfOwnCreaturesEffect,
how the layered pass assembles borrowed abilities, and the LY-5 Outcome in rules-fixes.md (git show 75990c830da:rules-fixes.md).
Verify CR 613.8 and 613.8b with get_rule and Experiment Kraj's rulings with get_rulings. Start with failing tests (two Experiment
Krajs, one per player; a three-borrower loop), then propose the lender graph and loop handling and show me before changing the
layered pass. Run only the touched test classes by FQCN. Don't commit.
```

---

## 87. A play request can't announce X for a "choose X" modal spell

**Status:** open · **Found:** 2026-12-01, Random AI fuzz failure on Doomsday Confluence

**Failing tests:**
- None. The AIs now skip such spells (`AiDecisionEngine.prepareModalSpellCast` returns null for
  `ChooseOneEffect.choicesEqualModalXValue()`); once the request can carry X, replace the four
  "choose-X-modes" skip tests in `Easy/Medium/Hard/RandomAiDecisionEngineTest` with cast tests.

**What the rules require.** CR 601.2b: the caster announces the mode choice and, for an {X} in the mana
cost, the value of X. Doomsday Confluence ("Choose X. You may choose the same mode more than once.") needs
both. The engine supports this only through `GameService.playModalXCard`, which the test harness uses.
`PlayCardRequest` has a single `xValue` slot, and the AI and client put the mode selection there, so
`PlayCardRequestDispatchService` never passes a modal X. `SpellCastingService.validateModalXSelection` then
rejects every cast ("This modal spell requires a paid X value"). Neither a human nor the AI can cast the card.

**Why it's large.** It adds a field to `PlayCardRequest` and its dispatch, a frontend chooser for X plus
repeated modes, and AI planning that picks X and X modes and pays X at every mana-payment site
(`paidXValue` currently pays X = 0 for every caster's modal).

**Prompt to start it:**

```
In magical-vibes, let a play request announce X for a "choose X" modal spell (ChooseOneEffect with
choicesEqualModalXValue, e.g. Doomsday Confluence) as CR 601.2b requires. Add a modal-X field to
PlayCardRequest, route it in PlayCardRequestDispatchService to the cast path GameService.playModalXCard
uses, add a frontend chooser for X and the repeated modes, and teach AiDecisionEngine to plan X modes,
send X and pay for it (paidXValue). Then remove the choicesEqualModalXValue skip in
prepareModalSpellCast/hasValidModalMode and turn the "choose-X-modes" skip tests in the
Easy/Medium/Hard/Random AI tests into cast tests.
```

---

## 88. Inspirit, Flagship Vessel misses its station thresholds and targets too narrowly

**Status:** open · **Found:** 2026-12-02, refactors entry 16 P6 (choose-one-for-a-target fold)

**Failing tests:**
- None yet. `InspiritFlagshipVesselTest` asserts the too-narrow target and fires the trigger at 0 charge counters.

**What the rules require.** Oracle (EOC 2): "1+ | At the beginning of combat on your turn, put your choice of a
+1/+1 counter or two charge counters on up to one other target artifact. 8+ | Flying". The card instead lets you
target only artifacts you control, fires the combat trigger with no charge counters, and never becomes an 8+
artifact creature with flying.

**Why it's large.** It isn't; it is one card, but its test has to be rewritten against the Oracle text.

**Prompt to start it:**

```
Review EOC 2 Inspirit, Flagship Vessel (/review-card EOC 2): give its combat trigger the 1+ station threshold, let
it target any other artifact ("up to one other target artifact", not only yours), add the 8+ flying artifact-creature
threshold the way the other Spacecraft do, and rewrite InspiritFlagshipVesselTest against the Oracle text.
```

---

## 89. Mastermind's Acquisition lets you choose nothing from outside the game

**Status:** open · **Found:** 2026-12-02, refactors entry 16 C5 (next-draw replacement fold)

**Failing tests:**
- None yet. `MastermindsAcquisitionTest` asserts that the outside-the-game mode may choose nothing.

**What the rules require.** Oracle (RIX 77): "• Put a card you own from outside the game into your hand." There is no
"may", so a player who has a card outside the game must put one into their hand. The card maps the mode onto the optional
`SearchOutsideGameForCardToHandEffect`; entry 16 C5 added `SearchOutsideGameForCardToHandEffect.required()` for Ring of
Ma'rûf's identical wording.

**Why it's large.** It isn't; one card and its test.

**Prompt to start it:**

```
Review RIX 77 Mastermind's Acquisition (/review-card RIX 77): make its outside-the-game mode use
SearchOutsideGameForCardToHandEffect.required() as Ring of Ma'rûf does, and rewrite MastermindsAcquisitionTest's
"may choose nothing" case against the Oracle text.
```

---

## 90. A paid cast from exile during a resolution can't cast a land card's Adventure

**Status:** open · **Found:** 2026-12-02, refactors entry 16 C10 (CastCardEffect.ifNotCast)

**Failing tests:**
- `VaanStreetThiefTest`'s Adventure case, disabled with this reason: a land card with an Adventure (Zanarkand) exiled
  by Vaan should be castable as its Adventure for its mana cost.

**What the rules require.** CR 716.3a lets a player cast an adventurer card as its Adventure. A land card with an
Adventure can be cast that way even though the land half can't be cast. `CastCardEffect.ifNotCast` (Chandra, Torch of
Defiance; Vaan, Street Thief) offers only nonland cards, so the Adventure isn't offered and "if you don't" applies at
once. Before C10 the cast was offered, but accepting it only created the Treasure.

**Why it's large.** The paid cast from exile during a resolution (`ExileResolutionCastSupport`) has no Adventure-face
choice; it needs one, with the face's cost and targets.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 90: let CastCardEffect's paid cast from exile during a resolution
(ExileResolutionCastSupport) cast an adventurer card as its Adventure, including a land card's Adventure (CR 716.3a —
verify with get_rule), for that face's mana cost and targets. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
casting-stack.md. Re-enable VaanStreetThiefTest's Adventure case (Zanarkand) and add one for Chandra, Torch of Defiance.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 91. Mana from a triggered mana ability can't pay for the spell being cast

**Status:** open · **Found:** 2026-12-02, refactors entry 16 R2 (stuck-on-stack audit)

**Failing tests:** none yet. R2 tapped a land for mana with Overabundance on the battlefield while paying for Jeweled
Torque; the triggered mana ability's colour choice waited until the payment was over.

**What the rules require.** CR 605.4a: a triggered mana ability resolves immediately after the mana ability that
triggered it, and the extra mana "is added immediately and can be used to pay for the spell." Here the bonus mana's
colour choice (`ChoiceHandlerService`'s produced-mana triggers, `FixedManaColorThenEffectsChoice`) is answered only
after the payment, so the mana can't help pay. Rhystic Cave's choice path in `ActivatedAbilityExecutionService` may
behave the same way when activated mid-payment; it hasn't been tested.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 91: let a triggered mana ability's mana (Overabundance, Mana Flare-style
"adds one additional mana" triggers with a colour choice) be added during a spell's mana payment and used toward it
(CR 605.4a — verify with get_rule). Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the mana/casting topic
file. Write a failing card test first (tap a land with Overabundance out while paying for a spell that needs the bonus
mana), then fix the payment flow; check Rhystic Cave mid-payment too. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 92. Graveyard and library-top free casts ask for only one target

**Status:** open · **Found:** 2026-12-03, refactors entry 16 R3 (Quistis Trepe mode fix)

**Failing tests:** none yet.

**What the rules require.** A spell cast from a graveyard or the top of a library is cast normally: its controller
chooses every target its text (or chosen mode) asks for (CR 601.2c — verify with get_rule). `MayCastHandlerService`'s
graveyard and library-top free-cast paths ask for a single target, so a mode like "one or two target creatures"
(Abzan Charm's counters mode) can only pick one creature and puts both counters on it.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 92: let MayCastHandlerService's graveyard and library-top free casts choose
every target the spell or its chosen mode needs (several targets, "one or two", "up to N"), the same way a hand cast
does (CR 601.2c — verify with get_rule). Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then casting-stack.md.
Write a failing card test first (Quistis Trepe casting Abzan Charm's counters mode onto two creatures), then reuse
the hand cast's target flow. Run only the touched test classes by FQCN. Don't commit.
```

---

## 93. Hand alternative costs ignore target-dependent cost changes

**Status:** open · **Found:** 2026-12-03, refactors entry 16 C26 (one targeting cost reader)

**Failing tests:** none yet.

**What the rules require.** The total cost is the mana cost or alternative cost plus all cost increases, minus all
cost reductions (CR 601.2f), so a "spells that target …" reduction or tax applies to an alternative cost too
(Killian, Ink Duelist's ruling: it can reduce alternative costs). Since C26, `CastingCostService.targetingCostChange`
applies to bestow, escalate and web-slinging payments. A hand alternative cost (Baleful Mastery's {1}{B}) is checked
and paid in `SpellCastingService.playCardInternalImpl` / `computeAlternateCastingManaPayment`, which never read it:
Killian doesn't reduce it and a targeting tax (Kopala) isn't charged on it.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 93: make the hand alternative-cost path (SpellCastingService.playCardInternalImpl,
computeAlternateCastingManaPayment and the playability preview) apply CastingCostService.targetingCostChange like
the bestow path does (CR 601.2f — verify with get_rule). Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then
casting-stack.md. Write failing card tests first (Killian reducing Baleful Mastery's alternative cost; Kopala taxing
it), then fix. Run only the touched test classes by FQCN. Don't commit.
```

---

## 94. Eye of Doom's doom counters are put by its controller, not by each chooser

**Status:** open · **Found:** 2026-12-03, refactors entry 16 C34 (per-chooser CHOOSE step)

**Failing tests:** none yet.

**What the rules require.** Eye of Doom: "each player chooses a nonland permanent and puts a doom counter on it." Each
player puts the counter on what they chose, so a replacement that reads who puts counters (Doubling Season, Hardened
Scales and the like: "if you would put one or more counters…") applies to a counter only when its controller is the
player who chose that permanent. Since C34 the card is `ChoosePermanentsEffect.eachChoosesOneOf` + `PutCountersEffect(
thisWay(CHOOSE), DOOM, AmountThisWay.timesChosen())`, which puts every counter as the ability's controller. The CHOOSE
step now keeps who chose what (`StepOutcome.choices`), so the information is there.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 94: let PutCountersEffect put counters per chooser over a CHOOSE step's
StepOutcome.choices (each chooser puts one counter on what they chose), so Eye of Doom's counter replacements are
judged by the player who puts each counter. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Check Eye of Doom's
rulings with get_rulings and verify any CR number with get_rule. Write a failing card test first (an opponent's
Doubling Season doubles only the counter that opponent puts), then fix. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 95. Tokens several players create in one step enter one player after another

**Status:** open · **Found:** 2026-12-03, refactors entry 16 C35 (The Pit)

**Failing tests:** none yet.

**What the rules require.** When one effect has several players create tokens ("each player creates…", The Pit's
"each player creates the token they chose"), all of those tokens enter the battlefield at the same time (The Pit's
ruling). `CreateTokenEffect` over several players (`forController(players)`) creates them per creator, one event
after another. The difference shows with an "enters" trigger or replacement that sees other permanents entering at the
same time, and with "whenever one or more tokens enter" triggers, which should fire once per event.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 95: make CreateTokenEffect over several players put every player's tokens onto
the battlefield as one simultaneous event. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then the battlefield
entry docs (grep BattlefieldEntryBatchSupport). Check The Pit's rulings with get_rulings and verify any CR number
with get_rule. Write failing card tests first (a "whenever one or more tokens enter" trigger firing once for The Pit's
tokens), then fix. Run only the touched test classes by FQCN. Don't commit.
```

---

## 96. A mana ability with a sacrifice cost can't be activated while a resolution asks for mana

**Status:** open · **Found:** 2026-12-04, refactors entry 16 C49 (Fade Away)

**Failing tests:** none yet.

**What the rules require.** A player may activate a mana ability whenever a rule or effect asks for a mana payment,
even in the middle of resolving a spell (CR 605.3a). Fade Away's ruling relies on it: a creature sacrificed for mana
while its controller pays still counts toward the sacrifices. Since C49 the paid-for choice
(`ChoosePermanentsEffect.eachChoosesWhichToPayFor`) opens a mana window while the choice is asked, but a mana ability
with a sacrifice cost (Blood Pet) is refused there with "awaiting input", so that ruling can't be reproduced.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 96: let a mana ability whose cost sacrifices a permanent (Blood Pet, Ashnod's Altar)
be activated in the mana window of a mid-resolution payment (CR 605.3a — verify with get_rule), the same as a tap
mana ability. Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Write a failing card test first (Fade Away: its
controller sacrifices Blood Pet for mana while choosing, and the sacrifice count is still the creatures they had as it
resolved), then fix. Run only the touched test classes by FQCN. Don't commit.
```

---

## 97. A copy of a morph or disguise creature loses its morph cost

**Status:** open · **Found:** 2026-12-04, refactors entry 16 C61 (turn-face-down verb)

**Failing tests:** none yet (C61's tests work around it).

**What the rules require.** A copy acquires the copiable values of the original, which are derived from its printed text,
rules text included (CR 707.2). Morph is a keyword ability in that rules text, so a face-up copy of a morph creature has
morph too. `PermanentCopierService` doesn't copy the morph cost, so the copy can't be turned face up after being turned
face down, and an effect that reads "a creature with morph" doesn't see it. Examples: Backslide can't target a Vesuvan
Shapeshifter copying Fathom Seer; a Clone of Wall of Deceit turned face down can't be turned face up.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 97: make PermanentCopierService copy the morph (and disguise, if modelled the same
way) cost as part of the copiable values (CR 707.2 — verify with get_rule). Read AGENTS.md and agent-docs/ARCHITECTURE.md
first, then the layer/copy docs. Write failing card tests first (Backslide targets a Vesuvan Shapeshifter copying
Fathom Seer; a Clone of Wall of Deceit turned face down can be turned face up for its morph cost), then fix and remove
the C61 test workarounds. Run only the touched test classes by FQCN. Don't commit.
```

---

## 98. A spell cast from the graveyard skips its X target graveyard cards

**Status:** open · **Found:** 2026-12-04, refactors entry 16 C82 (Suffer the Past onto `TargetGraveyardCards.exactlyX`)

**Failing tests:** none yet.

**What the rules require.** Casting a spell with flashback follows the normal casting steps (CR 702.34a), so its targets
are announced as it is cast, including a variable number of them (CR 601.2c). Suffer the Past ("Exile X target cards from
target player's graveyard...") given flashback (Snapcaster Mage, Past in Flames) should ask for X target cards in the
target player's graveyard. The flashback cast path only handles the exact-X target-player graveyard targets that
`SpellCastingService` handles for a cast from hand, so it asks for none and the spell exiles nothing. The old record
had the same gap.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 98: make a spell cast from the graveyard (flashback, Past in Flames, Snapcaster Mage)
choose its CardSubject.TargetGraveyardCards targets — exact X from the target player's graveyard (Suffer the Past) and
the up-to-N forms — the way SpellCastingService does for a cast from hand (CR 601.2c, 702.34a — verify with get_rule).
Read AGENTS.md and agent-docs/ARCHITECTURE.md first. Write a failing card test first (Suffer the Past given flashback by
Snapcaster Mage exiles X chosen cards and drains X), then fix. Run only the touched test classes by FQCN. Don't commit.
```

---

## 99. Living weapon offers a token a replacement added as the Equipment's host

**Status:** open · **Found:** 2026-12-05, refactors entry 16 C83 (living weapon onto the attach verb)

**Failing tests:** none; `BarbedSpikeTest` currently expects the choice.

**What the rules require.** Living weapon means "create a 0/0 black Phyrexian Germ creature token, then attach this
Equipment to it" (CR 702.92a). "It" is the Germ the ability created. When a replacement such as Chatterfang, Squirrel
General adds tokens to the creation, the engine records them in the same `createdThisResolution()` set, so the attach
step offers the Squirrel as a host too. The engine has no way to tell the token the effect created from tokens a
replacement added; a name filter would break copies (Esix). The 12 "create a token, then attach this to it" cards kept on
`AttachMatchingEquipmentToCreatedPermanentEffect` avoid this by attaching to the first created permanent.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 99: make the CREATE_TOKEN step result tell the tokens an effect itself created from
tokens a replacement added (Chatterfang, Squirrel General), so living weapon (CR 702.92a — verify with get_rule) and the
"create a token, then attach this to it" cards attach only to "it". Read AGENTS.md and agent-docs/ARCHITECTURE.md first.
Write failing card tests first (Barbed Spike with Chatterfang attaches to the Germ without offering the Squirrel; the same
with an Esix-copied token), then fix; then move the 12 cards on AttachMatchingEquipmentToCreatedPermanentEffect onto
AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent if it now fits. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 101. Idris, Soul of the TARDIS targets the artifact its imprint trigger exiles

**Status:** open · **Found:** 2026-12-05, refactors entry 16 C94 (Idris onto `GainActivatedAbilitiesOfExiledCardsEffect.andTriggered`)

**Failing tests:** none; `IdrisSoulOfTheTARDISTest` chooses the artifact as a target.

**What the rules require.** Idris's Oracle text reads "Imprint — When Idris enters, exile another artifact you control
until Idris leaves the battlefield." There is no "target": the artifact is chosen as the ability resolves. The card
declares a target (`target(ControlledPermanentPredicateTargetFilter(artifact))`), so the artifact is chosen when the
trigger is put on the stack, and the trigger does nothing if that artifact leaves before it resolves. The choice should
happen on resolution, among the artifacts its controller controls then.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 101: Idris, Soul of the TARDIS (WHO) chooses "another artifact you control" as its
imprint trigger resolves, not as a target. Read AGENTS.md first. Write failing card tests first (the trigger goes on the
stack without a target; the artifact is chosen on resolution; an artifact that arrived after the trigger was put on the
stack can be chosen), then rewrite it with ChoosePermanentsEffect.exactly + the imprint exile over thisWay(CHOOSE),
keeping the imprint link GainActivatedAbilitiesOfExiledCardsEffect.andTriggered and ImprintedCardManaValue read.
Run only the touched test classes by FQCN. Don't commit.
```

---

## 102. A spell whose player target only its effects' subjects read may be castable with no target

**Status:** open (unconfirmed) · **Found:** 2026-12-05, refactors entry 16 C98 (Dubious Challenge)

**Failing tests:** none yet.

**What the rules require.** A spell that says "target opponent" or "target player" can't be cast without a legal
target for it (CR 601.2c). In C98, Dubious Challenge declared its opponent with only a target filter
(`target(PlayerPredicateTargetFilter(...))`), and its steps read the player through
`Subjects.targetPlayerDeclaredElsewhere()`. A test showed the spell could then be cast with no target at all; adding
`DeclareTargetEffect(TargetSpec.harmful(TargetPredicates.player()))` closed it. Intuition and Early Harvest use the same
filter-only pattern and may have the same hole; nobody has checked them, or any other card built this way.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 102: check whether a spell whose only player target is a target filter, read by
its steps through Subjects.targetPlayerDeclaredElsewhere(), can be cast with no target (Intuition, Early Harvest).
Read AGENTS.md first, verify CR 601.2c with get_rule. Write a failing card test first for each card that shows it, then
fix it generally (the target requirement should come from the filter-only target group itself, not from a per-card
DeclareTargetEffect) and grep for every other card built the same way. Run only the touched test classes by FQCN.
Don't commit.
```

## 103. No step sequence runs once per player in turn order

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet. Add one each for Grave Sifter and Orzhov Advokist (the order defects below) before the fix.

**What the rules require.** CR 101.4: when several players make choices, each makes theirs in APNAP order and then the
actions happen together; CR 608.2e: a spell with several steps involving several players makes the choices of each step in
APNAP order and processes that step before the next. Some cards go further and run a whole sequence for one player (or one
object) before the next starts. Today `ChoosePermanentsEffect.eachChooses…`, `ChooseCardEffect.eachChooses`,
`ChooseOptionEffect.each`, `EachPlayerMayEffect` and `UnlessPaysEffect.eachUnless` / `forEach` each ask one question of every
player, and the next step asks the next one; `RepeatEffect` repeats a count, each target, or a "you may repeat". Missing:

- a step repeat over players: a `SequenceEffect` run once for each player of a `PlayerSubject` in turn order, the player bound
  (as `triggeringPlayer()` or a new "this player" subject) for that run's steps, and the runs' step results kept per player
  (Grave Sifter: type, then that player's cards, before the next player chooses; Protection Racket: reveal, the opponent may pay
  life, exile or into your hand, for each opponent in turn; Conundrum Sphinx: each player names a card, then reveals);
- rounds over several payers that repeat until none pays (Plague of Vermin);
- one reflexive ability per object or player an earlier step named, each with its own target (Explosion of Riches: one per card
  drawn this way, an opponent chosen at random; Nihiloor: one per creature tapped, naming that opponent);
- a separation that every player makes before any pile is chosen (Make an Example);
- "each player who …" casts offered to several players in turn (Guff Rewrites History);
- the order of one player's picks and "the token they created" read per chooser (Human-Time Lord Meta-Crisis).

Two handlers act before every player has chosen, against CR 101.4: Grave Sifter's
(`EachPlayerReturnsCreaturesOfChosenTypeFromGraveyardToHandEffect` asks every type first, then every card choice) and Orzhov
Advokist / Agitator Ant's (`EachPlayerMayPutCountersOnCreatureAndRestrictAttacksEffect` puts each player's counters before the
next player chooses; both rulings put them all at once).

**Why it's large.** A per-player run needs its own step-result scope inside one resolution (the CHOOSE, REVEAL and DRAW results
of player 1's run must not leak into player 2's), pauses and resumes across prompts in the middle of each run, and a way for the
AI and the client to see whose run is asking. Refactors-to-do.md entry 47 lists the 15 records that fold once it exists.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 103: build a step repeat that runs a sequence of steps once for each player of a
PlayerSubject in turn order, binding that player for the run and keeping each run's step results apart, plus the reflexive
"one ability per object named this way" queue. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md
and agent-docs/architecture/effect-building-blocks.md first. Verify CR 101.4 and 608.2e with get_rule. Start with failing tests
for Grave Sifter (each player chooses a type and then their cards before the next player chooses) and Orzhov Advokist (every
player chooses before any counters are put); check both cards' rulings with get_rulings. Then fold the records in
refactors-to-do.md entry 47 that the new part unblocks. Run only the touched test classes by FQCN. Don't commit.
```

## 104. A resolution can't cast a card by paying a cost, and the cast request can't carry some cost choices

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet. Add a JadziOracleOfArcavios test: Thalia, Guardian of Thraben on the battlefield, Jadzi reveals a noncreature spell
  and you cast it by paying {1}; the cast must cost {2} (CR 601.2f).

**What the rules require.** A spell cast by paying an alternative cost (CR 118.9) has its total cost worked out as any other
cast: the alternative cost plus additional costs and increases, less reductions (CR 601.2f). Casting a copy of an object while a
spell or ability resolves follows the casting rules, the copy created in the zone the object is in (CR 707.12). Web-slinging is a
static ability of the spell, an alternative cost that also returns a tapped creature (CR 702.188a). What's missing:

- a paid or alternative-cost cast at resolution: `CastCardEffect` casts a library card only for free (`of`, `play`); the free cast
  (`LibraryChoiceHandlerService` CAST_WITHOUT_PAYING, `FreeCastCostIncreaseSupport`, `PayFreeCastCostIncreaseEffect`'s paused
  casts) charges {0} plus increases less reductions, and a {1} base (Jadzi) must go through every pause (targets, modes, split
  halves, cost-increase questions). Jadzi's record today asks for {1} as an "unless" payment and then puts the spell on the stack
  without charging its cost increases (a defect);
- free casts from a hand and a graveyard under one total mana-value cap with an exile-instead replacement (Invoke Calamity), and a
  free cast from another player's hand of a card that player chose to show (Extract Brain);
- cost choices carried on the cast request: Dream Halls' shared-colour discard (`sharedColorDiscardHandCardIndex` through
  `PlayCardRequest`, `SpellCastingService`, `GameActionAvailabilityService`, the projection, the AI and the frontend), a
  web-slinging cast granted to other spells (Amazing Spider-Man), Jaya's emblem flashback (emblem graveyard permissions aren't read
  by `CastingPermissionService.findFilteredGraveyardPermission`; `SpellCastingService.isFlashbackGrantedOnlyByEmblem`
  special-cases it), and a perpetually granted additional cost read by the cast path in every zone (Cottontail Caretaker's
  offspring, today a runtime copy of the hand card);
- copies cast from the zone the card is in: God-Eternal Kefnet's copy is created in and cast from the hand with {2} less to pay,
  Spellweaver Volute's from the graveyard (the survivor `CopyImprintedCardAndMayCastCopyEffect` parks every copy in exile).

**Why it's large.** Each part goes through the casting path (`SpellCastingService`, the free-cast pauses, the request, the
projection, the AI, the client). Refactors-to-do.md entry 48 lists the 10 records that fold once they exist.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 104, starting with the paid library cast: give CastCardEffect an alternative-cost form
("you may cast it by paying {1} rather than paying its mana cost") that goes through every pause of the free cast with that base
cost. Read AGENTS.md, agent-docs/ARCHITECTURE.md and the casting topic file it names first. Verify CR 118.9, 601.2f and 707.12
with get_rule and check Jadzi's rulings with get_rulings. Start with a failing test: Thalia, Guardian of Thraben out, Jadzi's
{1} cast of a noncreature spell costs {2}. Then fold the Jadzi records listed in refactors-to-do.md entry 48 and take the other
casting parts one at a time. Run only the touched test classes by FQCN. Don't commit.
```

## 105. As-enters choices and some static abilities have no shared record

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None (each record works); this is a missing home for them.

**What the rules require.** "As [this] enters" and "[this] enters with" effects are replacement effects (CR 614.1c), as are
"[this] enters ..." effects (CR 614.1d): their choices are made before the permanent is on the battlefield. A static ability
applies as long as its source has it, unlike a resolved effect's locked set (CR 611.2c). What's missing:

- a shared as-enters replacement for "choose a player / an opponent" (`ChoosePlayerOnEnterEffect` and
  `ChooseOpponentOnEnterEffect` are two records read by different paths), for "you may have it enter tapped; if you do, [effect]"
  (Mariposa Military Base) and for "you may return a permanent; if you do, it enters with counters" (Rescuer Sphinx, which also
  waits for refactors-to-do.md entry 39's pre-entry choice), and the Aura copy pair (Metamorphic Alteration's choose-as-enters and
  "enchanted creature is a copy of the chosen creature", kept by `AuraCopyService`);
- static homes for: a prevention granted to another permanent as a quoted ability (Caduceus; `PreventDamageToRecipientsEffect` is
  read only as its holder's own static); a player restriction judged as checked, over `enchantedPlayer()`, with an activating kind
  that excepts loyalty abilities (Overwhelming Splendor); playing from the top of another player's library (a library-owner option
  on `AllowCastFromTopOfLibraryEffect` / `PlayLandsFromTopOfLibraryEffect`, for the plane's "each player" and a floated "target
  player" with any-colour spending); a count-gated animation (Starfield of Nyx, its own `LayerSystemService` and
  `GameQueryService` cases); protection from non-[subtype] creatures that also covers creature spells (Harbinger of Spring, Spare
  from Evil; `ProtectionFromPermanentsMatchingEffect` judges battlefield permanents only).

**Why it's large.** The as-enters records are read by `AsEntersInteractionService`, the put-onto-battlefield support and cleanup;
the statics by the layer system and `GameQueryService`. Refactors-to-do.md entry 49 lists the 12 records that fold once they exist.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 105, starting with the as-enters player choice: make one as-enters replacement for "choose a
player" / "choose an opponent" that every reader (AsEntersInteractionService, the put-onto-battlefield support, cleanup hand size)
reads. Read AGENTS.md, agent-docs/ARCHITECTURE.md and the topic file it names for entry replacements first. Verify CR 614.1c and
614.1d with get_rule. Then fold the records in refactors-to-do.md entry 49 that it unblocks, and take the static homes one at a
time. Run only the touched test classes by FQCN. Don't commit.
```

## 106. No step loops over objects that left the battlefield, and some last-known reads are missing

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet; each record handles its own case today.

**What the rules require.** An effect that needs information from an object that left its zone uses the object's last known
information, and "an object does something" means the object as it last existed (CR 608.2h). What's missing:

- `UnlessPaysEffect.forEach` over objects that left (`departedThisWay(DESTROY)`), each unpaid object's last-known controller kept
  on the CHOOSE step, and an amount summing per player "the unpaid lands that player controlled" (Stench of Evil);
- "all Equipment that was attached to it" after a destroy (Murderous Spoils): `DepartedAttachments` reaches a dies trigger's entry,
  not a destroy step's `DepartureResult`;
- a card as a damage source (Selfless Exorcist: the exiled card deals the damage);
- a triggering permanent's last-known card in `FilterContext` (Mana Echoes after the entering creature was bounced: its LKI
  creature types);
- a spell on the stack as a copy source after it left (The Myriad Pools: `CardsOf` names a spell only while it is there);
- a permanent subject that falls back from `returnedThisResolution()` to the source as it last existed (Bail Out's dealer).

**Why it's large.** Departed objects are snapshots, not permanents; each subject, amount and verb that takes them needs a snapshot
path that doesn't fall through to "nothing". Refactors-to-do.md entry 50 lists the 8 records that fold once it exists.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 106, starting with Stench of Evil: let UnlessPaysEffect.forEach ask about objects a step
removed (departedThisWay), keep each unpaid object's last-known controller, and sum per player the unpaid objects for
DealDamageEffect.eachEvaluatedFor. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md and
agent-docs/architecture/effect-building-blocks.md first. Verify CR 608.2h with get_rule; check rulings with get_rulings. Then
fold the records in refactors-to-do.md entry 50 that it unblocks. Run only the touched test classes by FQCN. Don't commit.
```

## 107. Damage doublers, redirects, damage triggers and divisions lack source and recipient scopes

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet; each record handles its own case today.

**What the rules require.** A resolved "damage ... this turn" doubler modifies the rules of the game, not an object's abilities
(CR 611.2c), so it can't end when the permanent loses its abilities; a static redirection lasts as long as its source has it;
a division of damage is announced as the spell or ability is put on the stack (CR 601.2d). What's missing:

- a floating doubler with a source set and a recipient scope (Blind Fury: every creature's combat damage to creatures), a floating
  (non-ability) doubler over a permanent subject (Overblaze), and a multiplier with "one of your opponents" judged from the
  float's controller (the multiply-until-next-turn record);
- a static redirection keyed by a spell quality (Harsh Judgment: `SourceKeyedRedirectShield.spellFilter` is floating only);
- a damage trigger's source filter on non-delayed abilities, with a spell-source form (Tephraderm's two abilities);
- a division read through `MayEffect` / `SequenceEffect` / `ConditionalEffect` by `StackedDividedDamageTriggerService`
  (Kuldotha Flamefiend), and a division prompt a damage step takes for damage dealt back (Master of the Wild Hunt; its Javadoc
  still says the damage back is divided evenly).

**Why it's large.** The doublers and redirects are read in `GameQueryService` and the damage pools; the trigger and division parts
touch `DamageTriggers` and the stacking services. Refactors-to-do.md entry 51 lists the 7 records that fold once they exist.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 107, one part at a time, starting with a floating damage doubler that takes a source set and
a recipient scope (Blind Fury, Overblaze, the multiply-to-opponents record). Read AGENTS.md, agent-docs/ARCHITECTURE.md and the
damage topic file it names first. Verify CR 611.2c, 616.1 and 601.2d with get_rule; check each card's rulings with get_rulings.
Then fold the records in refactors-to-do.md entry 51 that it unblocks. Run only the touched test classes by FQCN. Don't commit.
```

## 108. Mana abilities don't resolve through steps, and the potential-mana model can't see colour-reading mana

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet; each record handles its own case today.

**What the rules require.** A mana ability resolves at once, even mid-cast or mid-resolution (CR 605.3a); one that would make mana
of an undefined type makes none (CR 106.5). Mana abilities resolve off the stack in `ActivatedAbilityExecutionService`, with no
step records, so `AmountThisWay(REVEAL)` can't read Metalworker's or Sacellum Godspeaker's reveal; no `Condition` reads the
colours of mana spent to activate (Paragon of Modernity; `TreasureManaSpentToActivate` is the only activation amount); the
potential-mana model (`AwardAnyColorManaEffect.estimatedWildcardMana`, `AnyColorManaChoiceSupport`) can't see graveyard-card
colours (Corrupted Grafstone) or a source permanent's current colours (Wrath of Sod's manabond grant). Missing-features entry 70
(Snowfall's optional choice in a triggered mana ability) needs the same step path.

**Why it's large.** Mana abilities are on the hot path of every payment and of the AI's mana estimates.
Refactors-to-do.md entry 52 lists the 4 records that fold once it exists.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 108: let a mana ability resolve through steps (recording step results its own later steps
read) without going on the stack, and model graveyard-card and source-permanent colours in the potential-mana estimate. Read
AGENTS.md, agent-docs/ARCHITECTURE.md and the mana topic file it names first. Verify CR 605.3a and 106.5 with get_rule. Then fold
the records in refactors-to-do.md entry 52. Run only the touched test classes by FQCN. Don't commit.
```

## 109. Delayed abilities about put or created objects, and draw-replacement payload steps, are missing

**Status:** open · **Found:** 2026-12-07, moved from refactors-to-do.md entry 16 (effect cleanup leftovers, step C124)

**Failing tests:**
- None yet; each record handles its own case today.

**What the rules require.** A delayed triggered ability that refers to an object affects it only while it is still in the zone
it was expected in (CR 603.7c); a draw replaced within a sequence of draws is completed before the sequence resumes (CR 121.6b).
What's missing:

- a link step over `createdThisResolution()` with per-token delayed abilities (Stangg, Tetravus, Splintering Wind, Mysterio,
  Mechtitan Core; the paired leaves-the-battlefield sacrifice and `ExileTetraviteTokensToPutCountersOnSelfEffect` read
  `sourceCreatedTokens` and the CREATOR link);
- a command-zone put verb with a choice among commanders, a delayed return to the command zone, and a card subject over a hand and
  the command zone together (Hellkite Courser; Next of Kin, whose return is attached to what the put step put);
- a player choice when no graveyard card is targeted (Lodestone Bauble's ruling still has a player chosen);
- payload steps for `DrawReplacementEffect`: an exile of the top card of a chosen opponent's library face down, tracked per exiler
  with each exiler's look and play permission (Shared Fate), and a condition on the draw's cause, a cycling ability of another
  nonland card whose types the payload reads (Unpredictable Cyclone); both still run inline in `DrawService`.

**Why it's large.** Several unrelated services (`StepTriggerService`, the commander zone, `DrawService`) each need one part.
Refactors-to-do.md entry 53 lists the 6 records that fold once they exist.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 109, one part at a time, starting with the token link step over createdThisResolution() and
per-token delayed abilities. Read AGENTS.md, agent-docs/ARCHITECTURE.md and the topic file it names for delayed triggers first.
Verify CR 603.7c and 121.6b with get_rule; check each card's rulings with get_rulings. Then fold the records in
refactors-to-do.md entry 53 that it unblocks. Run only the touched test classes by FQCN. Don't commit.
```

---

<!--
Template — copy everything between the lines, give it the next number, and append above.

## N. <Short title>

**Status:** open · **Found:** YYYY-MM-DD, <context>

**Failing tests:**
- `<TestClass>.<test>()` (or the display name)

**What the rules require.** <Verified CR text / rulings, and what the engine does instead.>

**Why it's large.** <Scope and regression risk.>

**Prompt to start it:**

```
<A self-contained prompt that can be pasted to kick off the feature.>
```
-->
