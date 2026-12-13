# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 80. A paused counters-on-tokens creation reads its amount again, and each-player creations don't enter simultaneously

**Status:** open · **Found:** 2026-12-13, fixing entry 76 (token handlers' work after a paused creation): reading
`CreateTokenThenPutCountersEffectHandler`'s rerun and `EachPlayerCreatesTokenEffect`

**Failing tests:**
- None yet. Add to an each-player creation card test (Oversimplify, or an `EachPlayerCreatesTokenEffect` card) with an "enters"
  trigger counting creatures: each player's tokens enter at the same time. Add a counters-on-tokens test where the counted amount
  changes as earlier players' tokens are created.

**What the rules require.** CR 608.2h: information from the game is determined once, when the effect is applied, so a rerun after
a replacement-order answer must reuse the amount already read, not read it after earlier players' tokens exist (no change for
Outlaw Stitcher or Oversimplify). Each player's tokens from one instruction enter simultaneously: Oversimplify's Fractals and
`EachPlayerCreatesTokenEffect` creations enter one player at a time. Fold `EachPlayerCreatesTokenEffect` onto
`CreateTokenEffect.forController(players)` with a following `LinkCreatedTokensToSourceEffect` for `recordAsCreatedWithSource`
(rules-check the "no tokens if the source is gone" behaviour); this lets Esix and Moonlit offers apply, reads power/toughness
per controller and records a `CREATE_TOKEN` step. It touches 36 cards in 18 letter modules (/tmp/bug50cmd2.txt lists their
tests). Read from the code, not reproduced.

## 81. A split card cast from the graveyard passes its casting and timing checks as the whole card

**Status:** open · **Found:** 2026-12-13, fixing entry 77 (graveyard split characteristics): reading the graveyard cast path in
`SpellCastingService` before the mode split

**Failing tests:**
- None yet. Add to `YawgmothsWillTest`: a split card with an instant half and a sorcery half (e.g. one whose halves differ in
  type) can cast its instant half from the graveyard during the opponent's turn and not its sorcery half; and a "can't cast
  spells named X" effect (Meddling Mage) naming one half stops only that half.

**What the rules require.** CR 709.3a: only the chosen half is evaluated to see if it can be cast. On the graveyard path,
`isSpellCastingAllowed(castHalf)`, the timing check and the filtered-permission X check run before the mode split, so they judge
the whole split card; the hand path runs its name-based check on the half. Read from the code, not reproduced.

## 82. A targeted {0} hand offer under a tax can't use mana abilities, and a deferred zone cast's card stays in its zone

**Status:** open · **Found:** 2026-12-13, fixing entry 79 (free-cast cost increases before targets): reading
`MayCastHandlerService`'s base-0 hand offer and the deferred cost-increase path

**Failing tests:**
- None yet. Add to a "cast without paying its mana cost" hand offer test with Thalia, Guardian of Thraben and a targeted
  noncreature spell: with an empty pool and an untapped land, the tax is paid by activating the land after the target is chosen.

**What the rules require.** CR 601.2g and 601.2h: the caster may activate mana abilities before paying the total cost. A
targeted hand offer with base 0 under a tax pays only from the pool, and an empty pool declines the cast with no mana-ability
window; route it through `payOrDefer(HandOfferCast(ability, 0))`. While a payment is deferred, the cast card stays in its zone
during the target choice instead of moving to the stack (CR 601.2a). Read from the code, not reproduced.

## 83. A resolution cast with no legal graveyard targets is still cast, and graveyard targets come after payment

**Status:** open · **Found:** 2026-12-13, fixing entry 78 (hand-cast stamping after a graveyard choice): probing Epic Experiment
and reading `beginResolutionCastGraveyardTargetChoice` and the hand path

**Failing tests:**
- `EpicExperimentTest` (to add): Epic Experiment with X 3 exiles Death's Duet while one creature card is in the graveyard (it
  needs more targets than exist): Death's Duet isn't cast and stays exiled.

**What the rules require.** CR 601.2c and 734.1: a spell without enough legal targets can't be cast, and an illegal cast is
reversed. `beginResolutionCastGraveyardTargetChoice` catches the "not enough targets" exception and the cast goes on with no
targets; the check runs after the routes commit (on Chandra's exile path the mana is paid and the card moved). Needs a
side-effect-free "graveyard targets available" check used like `hasLegalModeOrTarget` on every route (about 25
`beginSacrificeCostIfNeeded` callers). Hand casts and paid resolution casts pay their costs before the graveyard-target choice
(CR 601.2c before 601.2h). Casts via Omniscience and Fist of Suns aren't flagged `isAlternateCost` though they are alternative
costs (CR 118.9). `graveyardTargetOperation.physicalCard` and `castWithAdventure` may be missing from `simulationFrameCopy`.
Reproduced by probe (Epic Experiment); the rest read from the code.
