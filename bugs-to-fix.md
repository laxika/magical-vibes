# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 29. Essence Backlash reads a face-down creature spell's real power

**Status:** open · **Found:** 2026-12-12, fixing entry 22 (Essence Backlash's last-known power): reading
`AmountEvaluationService.targetSpellPower`

**Failing tests:**
- None yet. Add to `EssenceBacklashTest`: countering a face-down creature spell (cast with morph or disguise) deals 2 damage to
  its controller, whatever the card's printed power.

**What the rules require.** A face-down spell has only the characteristics the ability that cast it face down lists, a 2/2
creature for morph and disguise, and effects see only those (CR 708.2, 708.4), so "that spell's power" is 2. `targetSpellPower` reads the stack entry's card directly, where other readers go through
`CastingPermissionService.spellAsEffectsSeeIt`, so it probably deals the real card's power. Read from the code, not reproduced.
