# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 6. Each player's token copy enters one player after another, not at the same time

**Status:** open · **Found:** 2026-12-11, doing missing-features-to-do.md entry 103: with Human-Time Lord Meta-Crisis's
encounter, player 1 copying Thalia, Heretic Cathar and player 2 copying Grizzly Bears, player 2's Bears token entered tapped
(a probe test, since removed)

**Failing tests:**
- None yet. Add to `HumanTimeLordMetaCrisisTest` (and `CaughtInAParallelUniverseTest`): when one player copies Thalia, Heretic
  Cathar, the other player's token copy enters untapped.

**What the rules require.** CR 101.4: each player chooses in APNAP order, "then the actions happen simultaneously", so every
player's token is created at once. CR 614.12: a replacement effect that modifies how a permanent enters comes from continuous
effects that already exist (Orb of Dreams doesn't affect itself), so a token entering alongside Thalia's copy isn't tapped by
it. `CreateTokenCopyOfTargetPermanentEffect...forController(itsChooser())` creates each chooser's copies as that player's own
token creation (so each player orders their own replacements, CR 616.1), but the first player's token is on the battlefield
before the next player's enters. Both Human-Time Lord Meta-Crisis and Caught in a Parallel Universe read this path; the deleted
bespoke Meta-Crisis handler did the same.

## 8. A modal double-faced card cast as its back face is judged by its front face's granted alternative costs

**Status:** open · **Found:** 2026-12-11, doing the former missing-features-to-do.md entry 104 (the granted web-slinging cast): reading
`SpellCastingService.playCardInternalImpl`

**Failing tests:**
- None yet. Add a card test: with Amazing Spider-Man out, a modal double-faced card whose back face is a legendary coloured
  spell and whose front face isn't (or the other way round) is offered the granted web-slinging only for the legendary coloured
  face; likewise a blitz or prowl grant whose filter matches only one face.

**What the rules require.** CR 712.8b: the player chooses which face of a modal double-faced card they cast before it goes on
the stack, and only that face's characteristics count for whether it can be cast that way (the cards' rulings). The cast path
asks `GameQueryService.handAlternativeCosts` about the hand card (`handEarly.get(cardIndex)`), its front face, even when the
request casts the back face, so a permanent's grant (prowl, blitz, evoke, freerunning, discard, web-slinging) is judged by the
front face's types, colours and supertypes, and the view and the playability preview do the same. The deleted inferred
web-slinging route picked the back face for its grant; the named route doesn't yet. Pass the cast face to
`chooseHandAlternativeCost` (and list each face's costs in the view).

## 20. Lodestone Bauble's player with no card targeted is chosen as the ability resolves

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 109 (part 3, Lodestone Bauble): its zero-target
player choice is a `ChoosePlayerEffect` step, asked as the ability resolves

**Failing tests:**
- None checked in; `LodestoneBaubleTest` "With no card targeted the controller still chooses a player, who draws at the next
  upkeep" asserts today's timing (the prompt after both players pass).

**What the rules require.** "Up to four target basic land cards from a player's graveyard": "a player" is chosen with the
targets, and its ruling says that with zero targets "you still choose a player", so it is a choice made as the ability is
activated (CR 601.2c, 602.2b), not one its effect offers as it resolves (CR 608.2d). Choosing at resolution lets the
controller pick after seeing the responses, and the opponents respond without knowing who will draw. With one card or more
targeted the player is their owner, fixed at activation, so only the zero-target case differs. Suspected fix: an activation-time
player choice for an ability whose graveyard targets are "from a player's graveyard" when none is targeted (a prompt during
activation, before costs, kept on the stack entry for `playersThisWay(CHOOSE)` to read), with its client and AI answers. Sure of
the ruling, reasonably sure of the timing; no ruling says when.

## 21. A static or next-draw replacement applies before several older draw replacements without asking

**Status:** open · **Found:** 2026-12-12, doing missing-features-to-do.md entry 109 (part 4, Shared Fate): folded onto
`DrawReplacementEffect`, Shared Fate keeps the competitors it had as an inline exile replacement, but neither it nor any other
static or next-draw replacement competes with the replacements `DrawService.resolveCurrentDrawCardInEvent` tries after it

**Failing tests:**
- None yet. Add to `SharedFateTest`: with Sages of the Anima under player 1 and Shared Fate under player 2, player 1's draw
  asks player 1 which replacement applies, and nothing is exiled or revealed before the answer.

**What the rules require.** CR 616.1: when two or more replacement effects would modify one draw, the drawing player chooses
which applies. `DrawService` applies the first static `DrawReplacementEffect` or `RegisterNextDrawReplacementEffect` as soon as
it is found, so it never competes with Forbidden Crypt, Sages of the Anima, Enduring Renewal, a study counter (Pursuit of
Knowledge), Uba Mask, Notion Thief / Hullbreacher, a first-non-draw-step replacement, Plagiarize or Blood Scrivener; only a
draw doubler, a skip, a look-at-the-top replacement, the exile-style ones and an empty library's win-instead one are offered
against it. The same gap was there for Shared Fate's inline path. Suspected fix: collect every replacement that applies to the
draw into one option list before applying any (the way `beginDrawReplacementSourceChoice` already takes mixed sources), and
answer each kind in `resolveChosenDrawReplacementSource`. Sure of the rule; the list of kinds is from reading the method.

## 22. Essence Backlash reads a countered spell's power from the card in its graveyard

**Status:** open · **Found:** 2026-12-12, fixing entry 15 (perpetual power off the battlefield): reading
`AmountEvaluationService.targetSpellPower`

**Failing tests:**
- None yet. Add to `EssenceBacklashTest`: with an effect that makes graveyard cards lose all abilities on the battlefield,
  countering a creature spell whose power is characteristic-defining deals damage equal to its power on the stack.

**What the rules require.** CR 608.2h: once the countered spell has left the stack, "that spell's power" is its last known
information, the spell as it last existed on the stack. `targetSpellPower` reads the countered spell's last-known card through
`GameQueryService.getEffectiveCardPower`, which applies graveyard-zone effects (graveyard animations, graveyard cards losing
their abilities and so their characteristic-defining power) as if the card were judged where it is now. Sure of the code path,
not reproduced.

## 24. The casualty, gift, plot, warp and morph cast routes drop announced cost choices

**Status:** open · **Found:** 2026-12-12, fixing entry 7 (the alternative-cost discard route): reading
`PlayCardRequestDispatchService.dispatch`

**Failing tests:**
- None yet. Add to `PlayCardRequestDispatchServiceTest`: a casualty (and a gift, plot, warp, morph) cast request carrying
  `payLifeForAdditionalCost`, `waterbendPaid` or `chosenAdditionalCostObjectId` casts with that choice.

**What the rules require.** CR 601.2b: the player announces every additional cost they pay along with the alternative cost or
other casting choice. Entry 7's fix put the alternative-cost discard on the main `playCard` route, but the casualty, gift,
plot/warp and morph branches of the dispatch still call `GameService` overloads without some of those parameters (casualty has
no waterbend, pay-life or chosen-object choice), so those choices are dropped. Read from the code, not reproduced.

## 25. Knowledge Pool never offers a modal double-faced card's back face or an Adventure

**Status:** open · **Found:** 2026-12-12, fixing entry 23 (hand back-face casts): reading
`ExileSupport.handleKnowledgePoolCastChoice`

**Failing tests:**
- None yet. Add to `KnowledgePoolTest`: with Flamescroll Celebrant exiled with Knowledge Pool, a player who casts a spell from
  their hand may cast Revel in Silence; with an adventurer card exiled with it, they may cast its Adventure.

**What the rules require.** CR 712.8b: a player casting a modal double-faced card chooses which face they cast; CR 716.3: a
player casting an adventurer card chooses whether to cast it as an Adventure. Knowledge Pool's "cast another nonland card
exiled with Knowledge Pool without paying its mana cost" allows either. `handleKnowledgePoolCastChoice` casts only the card's
front face, and its untargeted path builds a plain `StackEntry` without the free-cast helpers the other flows use. Read from
the code, not reproduced.

## 26. A free hand or exile cast that fails after it is accepted uses up one of "up to N" spells

**Status:** open · **Found:** 2026-12-12, fixing entry 13 (the same defect in the graveyard flow): reading
`MayCastHandlerService.handleMayCastFromHandWithoutPaying` and `MayPlayExiledCardWithoutPayingManaCostHandler`

**Failing tests:**
- None yet. Add to `InvokeCalamityTest`: with Giant Growth (no creature on the battlefield), Shock and Opt in the hand, accepting
  Giant Growth, then casting Shock, still offers Opt; the same for an exile offer that queues `nextOffers`.

**What the rules require.** CR 601.2: a cast whose requirements can't be met is illegal and the game returns to the moment
before it was proposed. Entry 13's fix makes the graveyard flow withdraw its round and queue the next one only once the spell
is on the stack (`GraveyardCastOfferRounds`). The hand flow does that after its pre-checks but before the target choice, so a
cast that fails at the target choice has already lost the round; `MayPlayExiledCardWithoutPayingManaCostHandler` queues
`nextOffers` as soon as an offer is accepted. Read from the code, not reproduced.
