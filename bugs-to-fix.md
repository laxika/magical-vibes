# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 45. A paid copy cast can't cast a modal double-faced card's back face, and a chosen name is always a front face's

**Status:** open · **Found:** 2026-12-13, fixing entry 42 (card copies of modal double-faced cards): reading
`CopyImprintedCardAndMayCastCopyHandler` and Discord's name pool

**Failing tests:**
- None yet. Add to `NashiMoonsLegacyTest` or `KaervekThePunisherTest`: a copy of Valentin, Dean of the Vein or Valki, God of
  Lies cast by paying its costs can be cast as its back face. Add to Discord's test: the random name can be a back face's name.

**What the rules require.** CR 712.8b: a player casting a copy of a modal double-faced card chooses which face to cast, and
CR 712.16: an effect that chooses a card name may choose either face's name. The paid branch of
`CopyImprintedCardAndMayCastCopyHandler` (`payingItsCosts`) always casts the front face, the paid exile cast path has no
nonland back-face support, and Discord's random name pool holds only front-face names. Read from the code, not reproduced.

## 46. A paused each-player creation leaves some of its events outside the one batch

**Status:** open · **Found:** 2026-12-13, fixing entry 39 (paused step batches): reading `RulesEventLog`,
`ChoiceHandlerService.finishReplacementEvent` and `CreateTokenEffectHandler`

**Failing tests:**
- None yet. Add to `SimultaneousTokenEntryMechanicTest`: in an each-player creation where both players must order replacements,
  the second player's prompt opens only after the first answers; counters placed on entering tokens (Doubling Season with
  +1/+1-counter tokens) land in the same batch as the tokens' entry.

**What the rules require.** CR 603.6a and 608.2c: one event's permanents enter together and the spell's instructions are
followed in order. Only token zone-change events are held for the open token entry; side events such as counters placed on
entering tokens can still land in the earlier batch. The each-player loop keeps creating for later players while an earlier
player's replacement-order prompt is open, so two players who both must order get two prompts at once. The order answer adds
its tokens to `CREATE_TOKEN` even when the paused step is another effect that calls `applyCreateToken`. And the permanent-leave
batch of a simultaneous step that pauses after removing permanents still splits (no real card found that does). Read from the
code, not reproduced.

## 47. An alternative-cost hand cast still pays before its targets, and Anrakyr casts a graveyard Aura untargeted

**Status:** open · **Found:** 2026-12-13, fixing entry 41 (pay-before-targets order): reading
`MayCastHandlerService.castCardFromHandPayingAlternateCost` and `AnrakyrTheTraveller`'s graveyard cast

**Failing tests:**
- None yet. Add to `AnrakyrTheTravellerTest`: an artifact Aura cast from the graveyard asks for its enchant target. A
  payment-order test needs a target that becomes illegal between payment and the target prompt, which a synchronous prompt
  doesn't reach today, so the reorder is a design change rather than a visible failure.

**What the rules require.** CR 601.2c and 601.2h: targets are chosen before costs are paid, and CR 303.4a: an Aura spell
requires a target. Every alternative-cost hand cast (miracle, madness, suspend, life cost) now refuses before paying when no
legal target exists, but still pays before the target prompt. The full fix puts a payment record (mana cost, X, generic tax,
life, convoke creatures) on `HandCastSpellTarget` and the contexts that carry it (`CounterDistribution`, exact-N graveyard
targeting) and pays in `completeHandCast` and `completeHandCastDistribution`, as `askAfterTargets` does for cost increases; that
moves convoke taps, defers tap triggers and replays Lich's Duel Mastery's question. Anrakyr's graveyard path casts with no
target at all, so an artifact Aura cast from the graveyard goes on the stack untargeted. Read from the code, not reproduced.

## 48. The client still reads a modal double-faced card's front face for some cast prompts

**Status:** open · **Found:** 2026-12-13, fixing entry 43 (the client's face-first order): reading
`targeting-choice.service.ts`

**Failing tests:**
- None yet. Add `targeting-choice.service.spec.ts` cases: an exile or library-top cast of an MDFC asks for the face before the
  free-cast offer; casting the back face checks affordability, Phyrexian, kicker and buyback against the back face.

**What the rules require.** CR 712.8c: only the face being cast is evaluated. Exile and library-top casts still offer the free
cast (judged on the front face) before the face is chosen; the affordability check before holding a cast for payment reads the
card's front `manaCost` when the back face is cast; and the Phyrexian, kicker and buyback prompts read the card's own fields,
not the chosen face's. Read from the code, not reproduced.

## 49. An Adventure cast's client button, harness route, target check and modal X lag the main route

**Status:** open · **Found:** 2026-12-13, fixing entry 40 (an Adventure cast's announced choices): reading
`PlayCardRequestDispatchService`, `GameTestHarness` and the client's alternate-cost prompt

**Failing tests:**
- None yet. Add a `targeting-choice.service.spec.ts` case: a hand adventurer card's cast prompt offers the Adventure. Add to
  `PlayCardRequestDispatchServiceTest`: an Adventure cast with a modal X is accepted, and an opponent-chosen target check reads
  the Adventure face.

**What the rules require.** CR 716.3: an adventurer card may be cast normally or as its Adventure, and CR 601.2b: every choice is
announced while casting. The client's alternate-cost prompt seems to have no Adventure button for a hand adventurer card even
though the view describes the Adventure, and it can't force a Fist of Suns-style cost at all; `harness.castAdventure` and
`playAdventureCard` still use the old `playAdventureCardInternal`, so card tests cover a route clients no longer take; the
opponent-chosen target check reads the hand card's front face for an Adventure cast; and dispatch refuses `modalXValue` on
Adventure casts though the route can now carry it. Read from the code, not reproduced.
