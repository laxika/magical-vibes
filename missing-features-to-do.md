# Missing features to do

Engine features that don't exist yet, found while fixing card tests. Each entry lists the tests that
fail because the feature is missing, what the rules require, and a ready-to-use prompt that kicks off
the implementation.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once the feature has landed and its tests pass.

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

## 114. "When it leaves the battlefield, it deals damage to you" can't have the token deal the damage

**Status:** open · **Found:** 2026-12-12, doing entry 109 part 1 (Splintering Wind's fold)

**Failing tests:**
- None yet. Add one to `SplinteringWindTest`: with Beloved Chaplain (protection from creatures) on its activator's
  battlefield, a Splinter leaving deals it no damage; the existing stolen-Splinter test must still pass.

**What the rules require.** Splintering Wind (`ALL` 99): "When it leaves the battlefield, it deals 1 damage to you and each
creature you control." "It" is the Splinter token, as it last existed (CR 608.2h: "if an ability states that an object does
something, it's the object as it exists—or as it most recently existed—that does it, not the ability"), and "you" is the
player who activated Splintering Wind, the controller of the delayed ability (CR 603.7e), even if someone else controls the
token. The engine has Splintering Wind deal the damage instead (the green enchantment), so protection from creatures, a
"whenever a creature deals damage" trigger or a lifelink or infect grant the token had are all judged wrongly.
- `DealDamageEffect.byTriggeringPermanent()` makes the token the dealer, but `DealDamageEffectHandler.damageEachPermanent`
  then resolves the set and `andTo` players with the dealer's entry, whose controller is the token's controller, so a
  stolen Splinter would damage the thief and their creatures.
- `dealtBy(Subjects.triggering())` resolves the recipients with the ability's entry, but `DealDamageEffect` refuses a
  triggering-permanent dealer, and a `RegisterDelayedEventTriggerEffect.whenLeaves` entry records the token only as its
  triggering permanent snapshot, not as `triggeringPermanentId` (what `Subjects.triggering()` and
  `DamageSupport.entryDealtByTriggeringPermanent` read).

**Why it's large.** Either fix changes a shared damage path ("each creature blocking it" of Ib Halfheart and Arcbond's set
are found with the dealer as the source), or every leaves/dies delayed ability's record, with the cards using those paths to
re-run.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 114: make Splintering Wind's Splinter deal its own "when it leaves the battlefield"
damage while "you" stays the delayed ability's controller. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
agent-docs/architecture/effect-building-blocks.md first, then DealDamageEffectHandler (damageEachPermanent, damageByDealers),
DamageSupport.entryDealtByTriggeringPermanent, RegisterDelayedEventTriggerEffectHandler.registerOnPermanentEvent and
EventAbilitySupport.DelayedRecord. Verify CR 608.2h and 603.7e with get_rule. Add the Beloved Chaplain test to
SplinteringWindTest, and re-run the test classes of every card using byTriggeringPermanent() or whenLeaves/whenDies. Run
only touched test classes by FQCN. Don't commit.
```

---

## 115. Other graveyard replacements don't compete with a resolving spell's own replacements

**Status:** open · **Found:** 2026-12-12, doing entry 110 (static graveyard exiles against a resolving spell's own)

**Failing tests:**
- None yet. Add one: with Yawgmoth's Will resolved this turn, an instant with rebound resolves from its caster's hand;
  its controller must choose between rebound and Yawgmoth's Will's exile.

**What the rules require.** CR 616.1: every replacement effect that would modify the spell going to its owner's
graveyard as it resolves is a candidate, and the spell's controller chooses one. `StackResolutionService`
(`resolvingSpellReplacementOptions`) now offers the battlefield-wide `GraveyardExileReplacementEffect`s next to the
spell's own replacements (rebound, flashback, "exile it instead", bottom of library, trigger-created
`SpellExileReplacement`s), but the other replacements `GraveyardService.addCardToGraveyard` reads are still seen only
when the spell has none of its own: Wheel of Sun and Moon's bottom of library, Yawgmoth's Testament's bottom of library,
the turn-long "exile your cards instead" of Yawgmoth's Will, Gaea's Will, Magus of the Will and Walk-In Closet, and a per-card
`GameData.endExileInsteadOfGraveyard` exile. So with any of those, the spell's own replacement always wins.

**Why it's large.** Each needs a query `GraveyardService` can answer without changing state (the per-card exile is
consumed as it is read), an outcome key that merges with the spell's own ones (plain exile, bottom of library) and
tests per card.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 115: offer Wheel of Sun and Moon, Yawgmoth's Testament, the turn-long
ExileOwnCardsInsteadOfGraveyardUntilEndOfTurnEffect and GameData's per-card exile-instead-of-graveyard as outcomes in
StackResolutionService.resolvingSpellReplacementOptions when the spell has a replacement of its own, as entry 110 did
for GraveyardExileReplacementEffect (GraveyardService.resolvingSpellGraveyardExiles). Read AGENTS.md and
agent-docs/ARCHITECTURE.md first. Verify every CR number with get_rule. Add tests with rebound against each. Run only
touched test classes by FQCN. Don't commit.
```

---

## 117. A Zombie cast from a graveyard can't decline Rooftop Storm's {0} cost

**Status:** open · **Found:** 2026-12-12, doing entry 116 (declining a free cast from hand, command zone, exile or library)

**Failing tests:**
- None yet. Add a test: with Rooftop Storm and Gravecrawler (in the graveyard, with a Zombie on the battlefield),
  casting Gravecrawler naming its mana cost spends {B}; a plain graveyard cast is still free.

**What the rules require.** CR 118.9: a cost an effect applies "rather than pay [its] mana cost" is one its
controller *may* pay, announced as the spell is cast (CR 601.2b). Entry 116 lets a cast name its mana cost
(`HandAlternativeCost.MANA_COST_ID`) from hand, the command zone, exile and the top of a library, which declines
the free cast (`GameData.castAnnouncesManaCost`). A graveyard cast still takes a battlefield {0} grant by itself
(`SpellCastingService`, `consumeFreeCastFromBattlefield(..., Zone.GRAVEYARD)`), `PlayCardRequestDispatchService`
refuses `alternativeCostId` on a graveyard cast, and the graveyard views carry no `freeCastOffered`. Only "mana spent
to cast" readers and once-each-turn grants notice the difference.

**Why it's large.** Not large: the graveyard route resolves its own cast permission (`castPermissionId`) and
flashback around the same request, so the dispatch has to tell a mana-cost announcement apart from those, and the
client's graveyard cast flow (`announceOptionalCosts` with a graveyard index) needs the free-cast prompt.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 117: let a graveyard cast decline a permanent's {0} grant (Rooftop Storm) by
naming HandAlternativeCost.MANA_COST_ID, as entry 116 did for the other zones. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then PlayCardRequestDispatchService's alternativeCostId refusal, the graveyard
free cast in SpellCastingService (consumeFreeCastFromBattlefield with Zone.GRAVEYARD) and the client's
freeCastOffered prompt in targeting-choice.service.ts. Verify CR numbers with get_rule. Add engine and frontend
tests. Run only touched test classes by FQCN. Don't commit.
```

---

## 118. A cast from exile paying waterbend drops its extra targets

**Status:** open · **Found:** 2026-12-14, the `CastRequest` refactor (refactors entry 64)

**Failing tests:** none yet. A spell Hama, the Bloodbender exiled, with more than one target, cast by waterbending
from exile, would show it.

**What the rules require.** The caster announces a target for each target the spell requires (CR 601.2c) whichever
cost they pay. `PlayCardRequestDispatchService.exileCast` adds `targetIds` to a cast from exile that names
waterbend permanents or a waterbend answer only when the request also names other cost choices
(`CastCostChoices`). A waterbend-only cast from exile (Hama's "waterbending {X} rather than paying its mana cost")
keeps its first `targetId` but loses every other target. The old `playCardFromExile` overload chain had no
overload taking both waterbend permanents and `targetIds`, and the dispatch kept that gap.

**Why it's large.** Not large: pass `targetIds` on every non-flashforward branch of `exileCast`. Check that
`playCardFromExileInternal` validates them like a hand cast's.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 118: a cast from exile paying waterbend (Hama, the Bloodbender) must keep every
announced target. Read AGENTS.md and agent-docs/ARCHITECTURE.md first, then PlayCardRequestDispatchService.exileCast.
Verify CR numbers with get_rule. First write a failing HamaTheBloodbenderTest that exiles a spell with two targets and
casts it by waterbending with both named, then pass targetIds on every non-flashforward branch. Update
PlayCardRequestDispatchServiceTest's waterbend case. Run only touched test classes by FQCN. Don't commit.
```

---

## 119. A flashforward cast naming convoke or counter-removal permanents loses its flashforward cost

**Status:** open · **Found:** 2026-12-14, the `CastRequest` refactor (refactors entry 64)

**Failing tests:** none yet. Boltfire cast for its flashforward cost with convoke creatures named (convoke granted by
another permanent or effect) would show it.

**What the rules require.** A spell cast from exile for its flashforward cost pays that cost in place of its mana
cost (CR 601.2b), and the total cost is that cost plus additional costs and increases, minus reductions (CR 601.2f).
Convoke pays part of that total cost (CR 702.51a). `PlayCardRequestDispatchService.exileCast` sends
`flashforwardCast` only when the request names no waterbend answer, waterbend permanents, counter-removal
permanents or convoke creatures. Otherwise it sends a plain cast from exile. Boltfire has no other permission to be
cast from exile, so that cast is refused ("No permission to play this exiled card").

**Why it's large.** Not large: keep `flashforwardCast` on the request whatever else it names. Check that the exile
cast path then pays convoke and counter removal against the flashforward cost.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 119: a flashforward cast (Boltfire) that also names convoke creatures or
counter-removal permanents must still be a flashforward cast. Read AGENTS.md and agent-docs/ARCHITECTURE.md first,
then PlayCardRequestDispatchService.exileCast and the flashforward handling in SpellCastingService's exile cast.
Verify CR numbers with get_rule. Write a failing test first (dispatch test plus a Boltfire card test with granted
convoke), then keep flashforwardCast on every branch. Run only touched test classes by FQCN. Don't commit.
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
