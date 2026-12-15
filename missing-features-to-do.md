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

## 118. The exile view doesn't list a card's alternative costs, nor ask for its additional costs' objects

**Status:** open · **Found:** 2026-12-14, moving casts from exile onto the hand's cast pipeline

**Failing tests:** none; the engine accepts the requests, only the view and the client don't offer them.

**What the rules require.** A player casting a spell names the alternative cost they pay and the objects that pay its
additional costs as the cast begins (CR 601.2b, 118.9a), from any zone. A player's cast from exile now goes through the
hand's cast pipeline and names an alternative cost by `alternativeCostId` (printed spectacle or evoke, a permanent's
"rather than pay the mana cost", `HandAlternativeCost.Source.FORETELL`, `FLASHFORWARD`, `EXILE_WATERBEND`,
`PERMISSION_LIFE`), but `GameViewProjectionFactory.getPlayableExileCards` lists none of them in
`CardView.alternativeCosts`, so the client can't offer them; the engine names only the one a permission forces
(`SpellCastingService.forcedExileAlternativeCostId`). Likewise the client names no sacrifice, discard or behold for a
cast from exile, so the engine stops such a cast before paying anything and asks for the one object
(`SpellCastingService.CastStoppedForUnnamedCost`, answered by `completeCastCostChoice`), an extra round trip the client
could save by naming it up front.

**Why it's large.** The exile view already carries foretell, flashforward and waterbend fields of its own; listing the
alternative costs through `withAlternativeCosts` (as `playableLibraryTopSpellView` does) means retiring those fields in
the view and in `targeting-choice.service.ts` together, and the client has to ask for the additional costs' objects
before it sends an exile cast.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 118: list a castable exiled card's alternative costs in its CardView (printed,
permanent-granted, foretell, flashforward, waterbend, permission life) the way playableLibraryTopSpellView does, have the
client name the chosen one by alternativeCostId and name the objects of a sacrifice, discard or behold additional cost
before sending a cast from exile, so the server's unnamed-cost stop (SpellCastingService.CastStoppedForUnnamedCost) is
only a fallback. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md first; verify CR numbers with get_rule. Add view
and frontend tests. Run only touched test classes by FQCN. Don't commit.
```

---

## 119. The client can't name the permission for a graveyard Adventure or MDFC back-face cast

**Status:** open · **Found:** 2026-12-15, making every graveyard cast name its permission

**Failing tests:** none; the engine accepts the requests, only the view and the client don't offer them.

**What the rules require.** A player casting a spell from a graveyard chooses which permission or alternative cost they
cast it through as the cast begins (CR 601.2b, 118.9a), and the engine now refuses a graveyard cast that names none
when several apply (`SpellCastingService.graveyardCastPermission`). The graveyard view lists a card's permissions
(`CardView.castPermissions`, `GameViewProjectionFactory.withGraveyardCastPermissions`) only for its front face, and the
client sends a graveyard cast only from the flashback route (`game.component.ts` `playFlashback`). It offers no
Adventure, modal double-faced back-face or Dream Halls discard-instead cast from a graveyard, though the dispatch takes
a `castPermissionId` on those requests, and no Muldrotha card-type slot (`chosenGraveyardType`). A card whose Adventure
or back face may be cast through two permissions (Yawgmoth's Will beside a permanent's grant) can't be cast from the
client at all, and one with a single permission only from a test.

**Proposed direction.** List the permissions per face the graveyard view counts as castable (as the library-top view
counts either face), let the client offer the Adventure and back face beside the front, ask for the permission among
those of the chosen face, and offer Muldrotha's free type slots.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 119: list a graveyard card's cast permissions per castable face in the graveyard
view and let the client cast an Adventure, an MDFC back face or a Dream Halls discard-instead from the graveyard,
naming the permission (castPermissionId) and Muldrotha's type slot. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
casting-stack.md ("A graveyard cast names the permission it uses"). Verify CR numbers with get_rule. Add engine and frontend tests. Run
only touched test classes by FQCN. Don't commit.
```

---

## 120. The client has no prompt for several graveyard-cast permission costs

**Status:** open · **Found:** 2026-12-15, keying permission cost payments to the part they pay (refactors entry 70)

**Failing tests:** none; the engine lists these costs as `CostPartView`s and accepts keyed payments for them, only the
client has no prompt that collects their objects.

**What the rules require.** A player pays a spell's total cost, every additional cost of the permission it is cast
through included, as the spell is cast (CR 601.2h); to forage is to exile three cards from one's graveyard or
sacrifice a Food (CR 701.61a). The engine lists each object-taking cost of the permission a graveyard cast uses as a
PERMISSION part with its `CostAction` and `count` (`CastCosts.permissionCosts`). `targeting-choice.service.ts` prompts
per part only for EXILE_FROM_GRAVEYARD and DISCARD parts that ask for a fixed number of objects, the exiled permanent
of a graveyard cast (`graveyardCastRequiresPermanentExile`), harmonize's tap and an exile or library-top cast's counter
removal. It has no prompt for a FORAGE part (Osteomancer Adept's permission), a flashback's SACRIFICE, TAP or
RETURN_TO_HAND part, an exile or discard part whose count is 0 (an X, "any number of"), or a counter removal on a
graveyard cast, so such a cast can't be sent from the client with its cost named; the harness pays them in tests.

**Why it's large.** Each kind needs its own picker (a Food or three graveyard cards; untapped permanents to tap;
permanents to sacrifice or return; a variable count tied to X), wired into the graveyard-cast step queue
(`planGraveyardCastSteps`) and each sending its part's key, plus the view flags that tell the client to start the cast
through those pickers.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 120: give the client a prompt for each PERMISSION cost part of a graveyard cast it
can't collect yet (FORAGE, a flashback's SACRIFICE / TAP / RETURN_TO_HAND, exile or discard parts with count 0, counter
removal), one prompt per part in targeting-choice.service.ts's graveyard-cast step queue, each naming its part's key
from CostPartView. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md first;
verify CR numbers with get_rule. Add frontend specs. Run only touched spec files and tsc. Don't commit.
```

---

## 121. A modal double-faced card's back face publishes no additional-cost parts

**Status:** open (latent: no card needs it yet) · **Found:** 2026-12-15, keying the spell's own additional costs to
ADDITIONAL parts (refactors entry 70 step 5)

**Failing tests:** none; no modal double-faced card in the card modules has a back face whose additional cost takes
objects.

**What the rules require.** A player pays every additional cost of the face being cast as the spell is cast
(CR 601.2h). The server publishes a hand card's ADDITIONAL parts in `CardView.costParts` for the front face only: the
`backFace` view gets the back face's "[A] or [B]" alternatives but no `costParts`. The client's
`pendingOwnCostParts` reads the front face's parts, and `pendingCastFace` is cleared before the request is sent, so a
back face with a sacrifice, discard or exile cost would get no prompt and the server would refuse the cast for the
missing payment.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 121: publish a modal double-faced card's back-face ADDITIONAL parts on its backFace
view (handCostParts for faces.get(1), next to the back face's additionalCostAlternatives in CardViewFactory /
GameViewProjectionFactory) and have the client's pendingOwnCostParts read the cast face's costParts, keeping the face
until the request is sent. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md
first; verify CR numbers with get_rule. Add a server test and frontend specs. Run only touched tests and tsc.
Don't commit.
```

---

## 122. A free copy cast during a resolution can't name every object its mandatory additional cost takes

**Status:** open · **Found:** 2026-12-15, fixing `ReenactTheCrimeTest` (commit ca4282539a7)

**Failing tests:** none known.

**What the rules require.** A spell cast without paying its mana cost still pays its additional costs (CR 118.9d), all
of them as it is cast (CR 601.2h). `CopyImprintedCardAndMayCastCopyHandler.queuePaysOwnCosts` hands a free copy to the
free-cast queue, which asks for the objects, when its "[A] or [B]" cost takes objects or a mandatory cost takes a fixed
number of them. Two cases still go through the cast from exile, which names no object: a mandatory cost with no fixed
count (such as tapping a variable number of creatures, or exiling graveyard cards without an exact count), and a
targeted copy whose mandatory multi-object cost isn't an "[A] or [B]" choice, which goes through the target flow.

**Why it's large.** The free-cast queue needs a picker for each variable-count cost and has to order its questions
with the target flow (targets first, CR 601.2c, then costs).

**Prompt to start it:**

```
Do missing-features-to-do.md entry 122: let a free copy cast during a resolution name every object its mandatory
additional costs take, including variable-count costs and a targeted copy's multi-object costs. Start from
CopyImprintedCardAndMayCastCopyHandler.queuePaysOwnCosts and FreeCastCostAnnouncementSupport. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md first; verify CR numbers with get_rule. Find a
real card for each case and test it through the engine. Run only touched test classes by FQCN. Don't commit.
```

---

## 123. The client has no prompt for a Defiler's optional life payment

**Status:** open · **Found:** 2026-12-15, refactors entry 70 step 6

**Failing tests:** none; the engine, the AI and the harness announce it.

**What the rules require.** A Defiler lets its controller pay 2 life as an additional cost to cast a permanent spell of
its colour, which then costs one coloured mana less. The caster announces that choice as the spell is cast
(CR 601.2b). The engine lists each life-or-mana cost, the spell's own and each Defiler's, as its own ADDITIONAL position
with a PAY_LIFE side, and a keyed empty payment on that side announces it. The AI does this through
`lifeForManaReductionKeys`. The client sends only the spell's own life key (`CardView.additionalCostLifeKey`), so a
human player can never pay life to a Defiler.

**Why it's large.** The client needs a per-Defiler choice during the hand-cast flow and the keys for those parts
published on the card view.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 123: let a human player announce each Defiler's "pay 2 life" when casting a
permanent spell, sending the keyed empty payment for that Defiler's PAY_LIFE part. Publish the parts' keys on the card
view and add the prompt in targeting-choice.service.ts. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
agent-docs/architecture/casting-stack.md first; verify CR numbers with get_rule. Add a server test and frontend specs.
Run only touched tests and tsc. Don't commit.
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
