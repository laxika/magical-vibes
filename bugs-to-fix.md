# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 32. A free hand cast whose target is gone leaves the hand

**Status:** open · **Found:** 2026-12-12, fixing entry 26 (free hand and exile casts that fail): reading
`PermanentChoiceSpellHandlerService` and `MayCastHandlerService.castCardFromHandPayingAlternateCost`

**Failing tests:**
- None yet. Add to `InvokeCalamityTest`: Shock cast from the hand whose only target leaves before it is chosen stays in its
  owner's hand.

**What the rules require.** CR 601.2: a cast that can't be completed is illegal and the game returns to the moment before it
was proposed, so the card stays where it was. A free hand cast whose target is no longer valid when chosen (the else-branch of
the hand-cast target handler) and the no-valid-targets branch of `castCardFromHandPayingAlternateCost` put the card into its
owner's graveyard or exile instead. Also left from entry 26: a proposed round left by a failed cast is never cleared, and hand
offers made without a choice group and exclusive exile offers (Shell of the Last Kappa) still withdraw the other offers as
soon as one is accepted. Read from the code, not reproduced.

## 33. A cast forced onto an alternative cost, or resumed after an opponent chooses a target, drops announced choices

**Status:** open · **Found:** 2026-12-12, fixing entry 24 (the gift, casualty and warp routes): reading
`PlayCardRequestDispatchService.dispatch` and `SpellCastingService.playCardWithAlternateCost`

**Failing tests:**
- None yet. Add to `PlayCardRequestDispatchServiceTest`: a request naming `alternateCost` together with a kicker, a waterbend,
  a chosen object, a behold, convoke or a Phyrexian choice, and one naming `alternateCost` with casualty or gift, casts with
  those choices; a cast that stops for an opponent-chosen target keeps its announced choices when it resumes.

**What the rules require.** CR 601.2b: the player announces the alternative cost together with every additional cost and other
casting choice, and CR 118.9d: an alternative cost doesn't replace additional costs. The explicit `alternateCost` branch of the
dispatch goes through `SpellCastingService.playCardWithAlternateCost`, which always passes `kicked=false` and has no waterbend,
chosen-object, behold, convoke or Phyrexian parameters; a request that names `alternateCost` with casualty or gift loses the
casualty or gift; a cast that stops for an opponent-chosen target resumes through the short `playCard` and loses most announced
choices; and a forced alternative-cost cast of an adventurer card still goes to the Adventure branch. Read from the code, not
reproduced.

## 34. Some modal double-faced cards can't be cast as their back face by an exile free cast

**Status:** open · **Found:** 2026-12-12, fixing entry 25 (Knowledge Pool's back faces and Adventures): reading
`ExileFreeCastSupport` and the exile free-cast queue

**Failing tests:**
- None yet. Add to `KnowledgePoolTest` (or a cascade test): a modal double-faced card whose spell has no face-choice modal
  (Reidane, God of the Worthy // Valkmira, Protector's Shield; Valentin, Dean of the Vein // Lisette, Dean of the Root) can be cast
  as its back face; a cascade's mana-value limit is judged by the back face when the back face is cast.

**What the rules require.** CR 712.8b and 712.8c: a player casting a modal double-faced card chooses the face, and only that
face is evaluated, its mana value included. Knowledge Pool, the exile free-cast queue and `ExileFreeCastSupport` offer the back
face only through a face-choice modal, which these cards' spells don't have, and `castWithManaValueLimit` doesn't check the back
face's mana value through the mode prompt. Read from the code, not reproduced.
