# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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
