# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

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

## 35. Tokens created before a creation pauses are on the battlefield while the next player answers

**Status:** open · **Found:** 2026-12-12, fixing entry 27 (token entry across pauses): reading
`PermanentControlSupport.createTokens` and `TokenCopySupport`

**Failing tests:**
- None yet. Add to `SimultaneousTokenEntryMechanicTest`: while an each-player token creation waits for the second player's
  replacement order, the first player's tokens from the same event can't be chosen (an Aura host, a target) and aren't counted.

**What the rules require.** CR 603.6a: one event puts all the tokens onto the battlefield at once. The open
`SimultaneousTokenEntry` now survives a pause, but each token is still placed on the battlefield as it is prepared and only
hidden from the rest of its own batch, so a choice made during the pause can see the tokens created before it. Keeping them off
the battlefield until the event closes needs prepare and commit phases in `PermanentControlSupport.createTokens` and the
`TokenCopySupport` placement. Also, the rules-event batch around `SequenceEffect.simultaneous` steps (The Pit) still splits when
a step pauses. Read from the code, not reproduced.

## 36. A modal double-faced card's back face misses a free cast and per-face payment readings

**Status:** open · **Found:** 2026-12-12, fixing entry 28 (MDFC per-face cost readings): reading `SpellCastingService`
and the client's `targeting-choice.service.ts`

**Failing tests:**
- None yet. Add to `EsikaGodOfTheTreeTest`: with Omniscience, The Prismatic Bridge can be cast without paying its mana cost;
  a perpetual mana-cost change on the physical card applies to a back-face cast's payment.

**What the rules require.** CR 712.8c: only the face being cast is evaluated, and CR 118.9: a free cast is an alternative cost
that face may use. The back face's mode index rides in `effectiveXValue`, and both the zero-cost guard and
`consumeFreeCastFromBattlefield` require X to be 0, so Omniscience can't cast a back face (reproduced while fixing entry 28,
test dropped). The normal payment (`paySpellManaCost`) uses the raw back face, missing cost changes keyed by the physical card's
id, and the cast validation near the payment reads the front face's cost. The client asks for the alternative cost before the
face, from one list merged across faces (`CardView.alternativeCosts`), so it can offer a cost the chosen face can't use; fixing
that needs each cost tagged with its face in the view and the face choice moved first.
