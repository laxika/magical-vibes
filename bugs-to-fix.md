# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 27. Tokens created together stop entering as one event once a creation pauses for a choice

**Status:** open · **Found:** 2026-12-12, fixing entry 6 (each player's token copy entering one after another)

**Failing tests:**
- `SimultaneousTokenEntryMechanicTest`'s `nextPlayerOrdersTheirOwnCreationAndCountersWaitUntilEveryTokenHasEntered` shows player
  1's tokens on the battlefield before player 2 orders their replacements; turn it into a failing test of simultaneous entry.

**What the rules require.** CR 101.4 and 614.12: tokens that several players create at once enter simultaneously, and an
enter replacement from one of them doesn't apply to the others. Entry 6's fix opens one `SimultaneousTokenEntry` around every
creator's token copies, but the event lives only within one synchronous call: when a creation pauses (replacement ordering, an
Esix or Mirrormind offer, an Aura host or attack target choice), the event closes and that creator's tokens enter on their own
after the answer. `CreateTokenEffectHandler` behaves the same way. Fixing it needs the event kept open across prompts.

## 28. A modal double-faced card's back face still misses some per-face cost readings

**Status:** open · **Found:** 2026-12-12, fixing entry 8 (granted alternative costs judged by the face being cast): reading
`GameActionAvailabilityService`, `SpellCastingService` and the client's cast flow

**Failing tests:**
- None yet. Add card tests with Extus, Oriq Overlord (or another modal double-faced card whose faces differ): a perpetually
  granted alternative cost on the card is offered by the playability preview for its back face; a granted discard or collect
  evidence cast of the back face applies the back face's cost modifiers; a battlefield alternative cost is judged by the back
  face when it is cast.

**What the rules require.** CR 712.8c: only the face being cast is evaluated to see whether it can be cast, and its costs are
that face's. Entry 8's fix passes the cast face to the hand alternative-cost choice and the view, but: the playability
preview checks the raw back-face object, which has its own id, so an alternative cost perpetually granted to the physical card
isn't seen for the back face; the granted discard and collect-evidence routes' mana portion and cost modifiers still read the
front face (`getCastCostModifier(card)`); battlefield alternative costs (`findAffordableAlternativeCostSelection`) look at the
front face; and the client offers the alternative-cost choice before the face choice, so a cost listed for one face can be
named with the other (the engine refuses that cast). Read from the code, not reproduced.

## 30. Dredge, the empty-library return and Enduring Renewal's draw stay outside the draw replacement choice

**Status:** open · **Found:** 2026-12-12, fixing entry 21 (one option list for a draw's replacements): reading `DrawService`

**Failing tests:**
- None yet. Add to `DrawServiceTest` or card tests: with a dredge card in the graveyard and Sages of the Anima on the battlefield,
  the drawing player chooses between them in one prompt; dredge is offered while a skip-draw replacement also applies; with
  Enduring Renewal revealing a noncreature card, its "draw a card" is still replaced by another applicable replacement (Notion
  Thief).

**What the rules require.** CR 702.52a: dredge is a replacement effect for a draw, and CR 616.1 and 616.1e: the drawing player
chooses among every applicable replacement, repeating for those still applicable (CR 616.1f). After entry 21's fix, dredge is
still offered first in its own prompt, outside the shared option list, and isn't offered at all when a skip applies; the
empty-library creature-return replacement (`EmptyLibraryDrawReplacementEffect`) isn't in the list; and Enduring Renewal's
"otherwise, draw a card" draws with no replacements applied, though only Enduring Renewal itself can't apply to that draw again
(CR 614.5). Read from the code, not reproduced.

## 31. A triggering face-down spell's colors are read from its real card

**Status:** open · **Found:** 2026-12-12, fixing entry 29 (Essence Backlash and face-down spells): reading
`AmountEvaluationService.findTriggeringSpell`

**Failing tests:**
- None yet. Add a card test with one of `RamosDragonEngine`, `MoonveilRegent`, `ManaCannons`, `AncientCornucopia` or
  `TabletOfTheGuilds`: a face-down creature spell (morph or disguise) of a colored card counts as colorless with no mana
  symbols.

**What the rules require.** CR 708.2 and 708.4: a face-down spell has only the characteristics the ability that cast it face
down lists, colorless with no mana cost for morph and disguise, and effects that care about a spell's characteristics see only
those. `findTriggeringSpell` returns the real card from the stack or the spells-cast-this-turn list, and it feeds
`TriggeringSpellColorCount`, `TriggeringSpellChosenColorCount` and `TriggeringSpellColorManaSymbols`, so those count the real
card's colors and mana symbols. The mana-value, name and card-type readers beside them already see the face-down spell. Read
from the code, not reproduced.
