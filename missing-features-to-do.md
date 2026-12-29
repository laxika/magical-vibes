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
ExileOwnCardsInsteadOfGraveyardEffect and GameData's per-card exile-instead-of-graveyard as outcomes in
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
(`SpellCastingService`, `consumeFreeCastFromBattlefield(..., Zone.GRAVEYARD)`), and the graveyard views carry no `freeCastOffered`. `CastStart`
lets a graveyard cast name an `alternativeCostId`; whether naming the mana cost there declines the grant is unchecked. Only "mana spent
to cast" readers and once-each-turn grants notice the difference.

**Why it's large.** Not large: the graveyard route resolves its own cast permission (`castPermissionId`) and
flashback around the same request, so the dispatch has to tell a mana-cost announcement apart from those, and the
client's graveyard cast flow (`announceOptionalCosts` with a graveyard index) needs the free-cast prompt.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 117: let a graveyard cast decline a permanent's {0} grant (Rooftop Storm) by
naming HandAlternativeCost.MANA_COST_ID, as entry 116 did for the other zones. Read AGENTS.md and
agent-docs/ARCHITECTURE.md first, then how CastStart and CastSessionService begin a graveyard cast that names an alternativeCostId, the graveyard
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

## 124. The client shows a controller only the controlled player's hand for the whole controlled turn

**Status:** open · **Found:** 2026-12-21, refactors entry 78 (decision D1)

**Failing tests:** none; the engine accepts every cast and activation below, but the client can't send them.

**What the rules require.** A player who controls another player keeps making their own decisions (CR 724.8), and makes
the controlled player's decisions only while that player is the one deciding (CR 724.5). The engine does this
(`ActingSeat.of`). The view does not: `GameViewProjectionFactory` reads `ActingSeat.viewSeat`, which names the
controlled player for the whole control, and `game.component.ts` swaps `hand` and `opponentHand` whenever
`GameStateMessage.mindControlledPlayerId` is set. The swap happens for both clients, the controlled player's too. So
the controller can't cast their own instants or activate their own abilities from the UI during the controlled turn,
and the controlled player's client shows the controller's hand as theirs.

**Why it's large.** It needs a wire change and a frontend change together. The server sends a per-viewer
`actingForPlayerId`, and the lists follow the moment-level seat. The client swaps hands only for the controller, and
offers its own cards while it holds priority itself. Switching the server alone would make a click on hand card i cast
the controller's own card i while the controlled hand is shown.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 124: show a controller their own and the controlled player's options at the right
moments (CR 724.5, 724.8). Add a per-viewer acting-seat field to GameStateMessage, compute the availability lists for
ActingSeat.of(gd, viewer).seatId() instead of ActingSeat.viewSeat, and make game.component.ts swap hand/opponentHand
only for the controller and only while it acts for the controlled seat; the controlled player's client must not swap.
Read AGENTS.md, agent-docs/ARCHITECTURE.md (view immutability) first; verify CR numbers with get_rule. Add server
tests (GameViewProjectionFactoryControlTest) and frontend specs. Run only touched tests and tsc. Don't commit.
```

---

## 125. A human player can't cast a spell for its overload cost

**Status:** open · **Found:** 2026-12-21, refactors entry 78 (decision D7)

**Failing tests:** none; card tests overload through `TestCasts.playCardWithOverload`, which builds a
`CastRequest` with `overloaded(true)`.

**What the rules require.** Overload is an alternative cost; a spell cast for it changes its text, so "target"
becomes "each" (CR 702.96a), and it needs no targets (CR 702.96b). The engine models it with `CastRequest.overloaded`, but nothing a client sends sets
that flag: `BeginCastRequest` has no overload field, the cast session doesn't ask for it, and overload isn't
one of the `HandAlternativeCost` sources a client can name. The AI doesn't overload either.

**Why it's large.** It needs a wire field or a `HandAlternativeCost` source for overload, its way through `CastStart`, the
availability offer, a client choice and the AI's cast enumeration.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 125: let a client (and the AI) cast a spell for its overload cost (CR 702.96a).
Prefer offering overload as a HandAlternativeCost the client names with alternativeCostId, mapped in
CastSessionService.begin to CastRequest.overloaded(true); publish it in the card view; add the client choice.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md first; verify CR numbers with
get_rule. Add CastStartTest cases and an overload card test through GameMessageHandler.handleBeginCast, plus
frontend specs. Run only touched tests and tsc. Don't commit.
```

---

## 126. A controller is asked to choose a card from outside the game for the player they control

**Status:** open · **Found:** 2026-12-21, refactors entry 78 (decision D8)

**Failing tests:** none.

**What the rules require.** Information about cards outside the game is visible only to the controlled player, not to
their controller (CR 724.4). Mindslaver's ruling: "If an effect instructs that player to choose a card from outside
the game, you can't have that player choose any card." Today a wish-style prompt of the controlled player goes to the
controller (`ActingSeat.decisionRecipient`), who sees the outside-the-game cards and picks one.

**Why it's large.** Each outside-the-game choice (wishes, sideboard lookups) must recognise control and choose
nothing, without the controller seeing the cards; prompts are built in several handlers.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 126: while another player controls the chooser, an effect telling the controlled
player to choose a card from outside the game chooses nothing and shows the controller no outside-the-game cards
(CR 724.4; Mindslaver ruling). Find every outside-the-game choice (grep the wish effects and sideboard prompts), check
ActingSeat.controllerOf at prompt time, and add card tests (a wish cast for the controlled player under Mindslaver).
Read AGENTS.md first; verify CR numbers with get_rule. Run only touched tests. Don't commit.
```

---

## 127. Pokey, the Scallywagg replaces every d20 roll without asking

**Status:** open · **Found:** 2026-12-23, folding the dice-roll effects

**Failing tests:** none; no test declines the replacement yet.

**What the rules require.** Pokey, the Scallywagg (`MB2` 600) reads "If you would roll a d20, you may instead flip a
coin." Its rulings (2024-11-08) say "each time a spell or ability instructs you to roll a d20, you may apply" that
ability, so the player chooses for each roll. `D20RollService` (`rollResult`, `rollEach`) flips a coin whenever the
rolling player controls Pokey and never asks. A player who would rather roll can't, and with Pixie Guide they always lose
the extra die. The other direction already asks: `CoinFlipService.beginPokeyReplacementChoice` offers a d20 in place of a
coin flip.

**Why it's large.** The question comes before the roll, so the resolving effect has to stop and be resolved again with
the answer, as the coin-flip direction and Krark's Thumb's kept result already do. The answer has to survive a further
stop for Krark's Thumb. An effect that rolls two d20 (Berserker's Frenzy) needs an answer for each die, so one roll can
mix a die and a coin, and "each player rolls a d20" (Chaos Dragon) needs one from each player who controls Pokey. Every
d20 card runs through this code.

**Prompt to start it:**

```
Do missing-features-to-do.md entry 127: Pokey, the Scallywagg's "If you would roll a d20, you may instead flip a coin"
must ask the rolling player for each d20 instead of always flipping. Follow CoinFlipService.beginPokeyReplacementChoice /
answerPokeyReplacement (the opposite direction) and cover D20RollService.rollResult with several dice (Berserker's
Frenzy), rollEach (Chaos Dragon), Krark's Thumb stopping the same effect again, and Pixie Guide's extra die when the
player declines. Check Pokey's rulings first (get_rulings MB2 600). Update the tests that expect the flip unasked
(PokeyTheScallywaggTest, KrarksThumbTest, BerserkersFrenzyTest) and add tests for declining. Read AGENTS.md first. Run
only touched tests. Don't commit.
```

---

## 128. The AI casts no Adventure or Omen face from its hand, and gives "exile it, you may play it" no value

**Found:** 2026-12-24, plan of the AI's casts from other zones (R101); read from the code. Cut from that entry.

- `legalHandCastIds` keeps only the `FRONT` and `BACK` faces `CastLegality` lists, so neither the live AI nor the simulator ever considers
  casting a card's Adventure or Omen (the cast session itself can ask the face step and cast them).
- `SpellEvaluator` values an effect that exiles cards its controller may then play at 0; about 225 card files use such effects, so the AI
  casts them only by accident of their other text. A permission that exists is a different matter: R101 has the AI use it before it ends.

**Direction.** List the `ADVENTURE` / `OMEN` faces as candidates of their own, valued by the face's effects plus what the card is still worth
from exile (Adventure) or the library (Omen), and let the evaluator value an "exile, may play" effect by the cards it gives access to and how
long the permission lasts.

---

## 129. The client can't tell which picks of a multi-card prompt are valid together

**Found:** 2026-12-25, step-by-step permission costs (R101); read from the client code.

`MULTI_CARD_PICK` carries only `minCount` and `maxCount`, so the Confirm button of `game.component.html` is enabled for a pick the engine then
refuses: Nethergoyf's escape needs four card types among the cards exiled (`CastCostCards.minimumCardTypes`), and collecting evidence needs a
total mana value (`MultiGraveyardChoice.minimumTotalManaValue`). Both are named only in the prompt text; the prompt stays open after a refusal.

**Direction.** Send both bounds with the prompt and let `confirmGraveyardCardChoice` and the button judge the picks by them, showing what is
still missing.

---

## 130. The AI never foretells or plots a card

**Found:** 2026-12-25, the AI's casts from other zones (R101); read from the code.

Foretelling and plotting are special actions (CR 116.2h, 116.2k), not casts, so `CastLegality.legalCasts` doesn't list them and no AI takes
one: a foretold or plotted card is cast from exile only when something else put it there. A card on top of the library that a permission
lets its player plot (`CastLegality.canPlotLibraryTop`) is left as well.

**Direction.** List these actions beside the casts, each with its card and the mana it takes now, and have the scored AIs and Hard take one with
mana that would go unused this turn, valued by the card's own value less a turn's delay; the simulator could then offer them like a cast.

---

## 131. A cast begun step by step never asks for conspire, splice or a casualty another permanent grants

**Found:** 2026-12-25, step-by-step casts from hand (R103); read from the code.

`CastCosts` lists the parts of conspire, of splice and of a casualty cost another permanent grants, but the costs step never offers them. Only a
request that names them up front (tests) can pay them, so neither a player at the client nor the AI can.

**Direction.** Ask for each in the cast session like the other optional costs: conspire's two creatures and the granted casualty's sacrifice in
the costs step, the cards to splice as they are announced (CR 601.2b).

---

## 132. The AI values "target creature gets -3/-3" as a loss, so Easy and Medium don't cast it as removal

**Found:** 2026-12-26, refactors entry 110 (R103); read from the code, no failing test written.

- `SpellEvaluator.evaluateSingleEffect` scores a targeted `CreatureBoostEffect` as power * 2 + toughness, whoever's creature it can reach. A negative
  boost therefore has a negative value (-9 for -3/-3), while `AiTargetSelector` does aim it at an opposing creature. Only Hard's combat simulation of
  instants (`HardAiDecisionEngine`, "pump/debuff applied") sees what it does.
- Entry 110 left it as it was: it changes how the AI plays, not only which targets count.

**Direction.** Score a negative boost by the best opposing creature it can target: its threat when the boost kills it (toughness, damage marked), else
the part of its power it loses, through `bestTargetValue` like damage; a -X/-X by the X the evaluator already estimates.
Check the same for targeted -1/-1 counters.

---

## 133. Hard's search tries the largest X first and settles on it after few visits

**Found:** 2026-12-26, stage 4 of refactors entry 103 (R103), measured.

Hard casts now follow the line the search settled on. For 236 cards with a choice (about 10 visits on the cast, 24 paired rollouts each) that line beat the
separate plan by 0.022 +- 0.006 on average (modes +0.15, faces +0.08), but where only X differed it was even: +0.007 +- 0.027 over 17 cards, 6 better, 8 worse
(Blaze for 9 at a creature that 4 kills, Procrastinate X=9 where 4 was enough).

**Direction.** `GameSimulator.xValuesToTry` could put the X the live plan would choose (`AiManaManager.calculateSmartX`) first instead of the largest.

---

## 134. A loop of mandatory actions isn't a draw

**Found:** 2026-12-27, the one-card scenario fuzz on MarchOfTheMachines (seed 153532008488793).

CR 104.4b: a game that enters a loop of mandatory actions with no way to stop is a draw. The engine never notices one. March of the Machines makes a
Clue a 0/0 creature, so with Eloise, Nephalia Sleuth ("whenever another creature you control dies, investigate") on the battlefield each Clue dies as
it is created and investigates again, for as long as the players pass priority. Only `MillRepetition` cites the rule, for one effect that repeats itself.
In a real game two passing players (or an AI and one) never get out of it, and the stack grows without end when a second ability watches the deaths.

**Likely fix.** Count the abilities resolved since a player last made a choice other than passing priority, and call
the game a draw past a high limit; or compare the state (board, life, hand and stack sizes, the abilities put on the stack) at each repetition. Loops with an optional action aren't draws.

---

## 135. No client can turn a face-down permanent face up, unlock a Room's door, or take four other actions the engine has

**Found:** 2026-12-28, methods only tests call; run in a test.

A player may turn a face-down permanent with morph face up any time they have priority (CR 116.2b, 702.37e), and may pay a locked half's
mana cost to unlock it during their main phase (CR 116.2m, 709.5e). The engine does both, and card tests use them, but nothing a player
or the AI has reaches them: `MessageType` has no message for them, `GameMessageHandler` never calls them and the game state offers no
such action, so a morph creature cast face down stays face down and a Room keeps its second half locked. The same holds for casting a face-down permanent with spellmorph, tapping another player's land for mana, paying life for
colorless mana (Channel) and paying {1} to prevent damage (Guardian Angel). The methods: `GameService.turnFaceUp`, `unlockRoomDoor`,
`playCardWithSpellmorph`, `tapForeignLandForMana`, `payLifeForColorlessMana`, `payGuardianAngel`; the costs:
`CastingCostService.getRoomUnlockCost`, `modifyRoomUnlockCost`, `ManaPaidFor.unlockDoor`.

**Fix.** Offer each action in the projected game state while it is legal, add its message and handler, a button in the client, and an AI
decision at least for turning face up and unlocking.

---

## 136. The AI makes no mana for the player it controls, so Word of Command's card isn't cast

**Status:** open · **Found:** 2026-12-29, fuzz failure of Imp's Mischief chosen with Word of Command

**What the rules require.** Word of Command (`ME4` 103): "The player plays that card if able." An official ruling says
its controller must order the play if it is possible.

**What happens.** `AiDecisionEngine.answerCastPayment` answers only for the AI's own cast. For a cast by a player the AI
controls, `ColorChoiceAiStrategy` answers "Pay" with no land tapped, then "Don't cast it" when asked again, so the
card stays in hand even though that player's lands could pay for it.

**Prompt to start it:**

```
Let the AI answer the payment step of a cast by a player it controls: plan and tap the lands of the choice's player, not
the AI's own. Check the mana color and Phyrexian questions of that cast too. Cover Word of Command in
EasyAiDecisionEngineTest, MediumAiDecisionEngineTest and HardAiDecisionEngineTest.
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
