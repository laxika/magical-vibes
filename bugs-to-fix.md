# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 39. A simultaneous step that pauses splits its rules-event batch, and a resumed creation loses its earlier tokens

**Status:** open · **Found:** 2026-12-13, fixing entry 35 (tokens visible during a pause): reading `SimultaneousEventBatch`
and `CreateTokenEffectHandler`

**Failing tests:**
- None yet. Add to `ThePitTest` (or another `SequenceEffect.simultaneous` card): a step that pauses for an answer still
  reports its leave and enter events in one batch. Add to `SimultaneousTokenEntryMechanicTest`: after an each-player creation
  resumes from a replacement answer, a later step that reads "those tokens" sees every player's tokens.

**What the rules require.** CR 603.6a and 608.2c: one event's permanents enter together and the spell's later text acts on all
of them. The token entry now stays open across a pause, but the rules-event batch and the permanent-leave batch around
`SequenceEffect.simultaneous` steps still close when a step pauses, and when an each-player `CreateTokenEffect` resumes,
`createdBefore` is counted again, so the step's `CREATE_TOKEN` outcome holds only the tokens created after the answer. Read
from the code, not reproduced.

## 40. An Adventure cast drops its other announced choices

**Status:** open · **Found:** 2026-12-13, fixing entry 33 (the forced alternative-cost route): reading
`SpellCastingService.playAdventureCardInternal`

**Failing tests:**
- None yet. Add to `PlayCardRequestDispatchServiceTest`: an Adventure cast request with a kicker, convoke or a Phyrexian
  choice keeps it. Add a card test: Fist of Suns' cost forced onto an adventurer card's creature face.

**What the rules require.** CR 601.2b: the player announces every alternative and additional cost and casting choice while
casting the spell, and CR 716.3: an adventurer card may be cast normally or as its Adventure. `playAdventureCardInternal`
drops kicker, convoke and the other announcements. An `alternateCost` request that names no alternative cost still means
"cast the Adventure or Omen face, or plot" for those cards, because the client signals those casts that way, so a card's own
unnamed alternative cost (Fist of Suns) can't be forced onto an adventurer card. Read from the code, not reproduced.

## 41. A miracle, suspend or life-cost cast pays before its targets are chosen

**Status:** open · **Found:** 2026-12-13, fixing entry 37 (failed free casts): reading
`MayCastHandlerService.castCardFromHandPayingAlternateCost` and `LibraryChoiceHandlerService`

**Failing tests:**
- None yet. Add to a miracle X card's test (Bonfire of the Damned): a miracle cast with no legal target refunds nothing because
  nothing was paid, and no "whenever you pay life" trigger fires for a failed life-cost cast. Add a cascade test: a cascaded
  adventurer card whose cast fails goes to the bottom of the library.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid, and CR 734.1: a cast that can't be
completed is reversed with no triggers from it. Miracle (with or without X) and suspend pay mana, and the life-cost artifact
cast pays life, before `castCardFromHandPayingAlternateCost` chooses targets, so a failed cast keeps the payment and its
triggers. The fix is to carry the alternative cost (mana, X, life) in `HandCastSpellTarget` and pay it when the targets are
chosen, as `FreeCastCostIncreaseSupport.payOrDefer` and `askAfterTargets` already do for cost increases. Also, the cascade
adventurer path calls `castWithManaValueLimit` with `returnToHandIfUnable` set, so a failed or declined hit goes to the hand
instead of the bottom of the library (CR 702.85a). Reproduced for Bonfire of the Damned while fixing entry 37, test dropped.

## 42. Other card copies of a modal double-faced card can't be cast as its back face

**Status:** open · **Found:** 2026-12-13, fixing entry 38 (searched and copied MDFC faces): reading `CopySupport.createCopyCard`
and its callers

**Failing tests:**
- None yet. Add to the test of one of Teach by Example's card-copy cast, `CreateRandomCardCopyAndMayCastEffectHandler`, Discord
  or The Heron Moon: a copy of a modal double-faced card can be cast as its back face. Add one for a free copy cast with an
  `alternativeManaCost` (Shiko-style) choosing the back face.

**What the rules require.** CR 712.8b: a player casting a copy of a modal double-faced card chooses which face to cast. These
effects build their copies with `CopySupport.createCopyCard`, which drops the back face, instead of the new
`createCardCopyToCast`; a free copy cast with an `alternativeManaCost` can't pick the back face; and `castSplitCard` under a
mana-value limit doesn't check `castableTypes` (no wrong cast known, because the whole card's type is checked when offered).
Read from the code, not reproduced.

## 43. The client asks for a modal double-faced card's alternative cost before its face

**Status:** open · **Found:** 2026-12-12, fixing entries 28 and 36 (MDFC per-face costs): reading the client's
`targeting-choice.service.ts` and `GameViewProjectionFactory`

**Failing tests:**
- None yet. Add a `targeting-choice.service.spec.ts` case: playing an MDFC whose faces have different alternative costs asks
  for the face first and then offers only that face's costs; a free-cast offer for the back face only is offered for it.

**What the rules require.** CR 712.8c: only the face being cast is evaluated, its alternative costs included (CR 118.9). The
client asks for the alternative cost, Phyrexian, kicker and buyback choices first and picks the face later in the generic mode
picker in `continuePlayCard`, from one list merged across faces (`CardView.alternativeCosts`), and `withFreeCastOffer` sets
`freeCastOffered` from the front face only. Proposed: add `faces` to `AlternativeCostView` (filled per `castableFaces` in
`createHandCardView`), a modal double-faced flag and per-face free-cast offers on `CardView`, and in `playCard` ask for the face
first, filter the costs by it and skip the later mode picker.

## 44. A modal double-faced card's permanent back-face spell is on the stack under its own id

**Status:** open · **Found:** 2026-12-13, fixing entry 36: reading `SpellCastingService.finishSpellCast` and `SpellEvents`

**Failing tests:**
- None yet. Add to a test of an MDFC with a creature or artifact back face: a "whenever you cast" trigger that reads the spell
  sees the back face, the mana spent on it is read by its permanent (e.g. a "if mana from a Treasure was spent" check), and a
  perpetual change on the card survives onto the back-face permanent.

**What the rules require.** CR 712.8c: the face cast is the spell and the object it becomes. A permanent back-face spell's stack
card is the raw back face with its own id, so `finishSpellCast`'s `latestEntry.getCard().getId().equals(card.getId())` match
fails and cast triggers likely see the front face, spent mana is recorded under the back-face id while `SpellEvents` reads the
physical id, and the physical card's perpetual changes are probably lost on the permanent. Read from the code, not reproduced.
