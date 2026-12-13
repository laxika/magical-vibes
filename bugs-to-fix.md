# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 77. A split card cast from the graveyard keeps the whole card's characteristics, and split costs elsewhere judge the whole card

**Status:** open · **Found:** 2026-12-13, fixing entry 75 (split pricing on the library top and in the graveyard): reading the
graveyard cast path, `getCastCostModifier(card)` and Bolas's Citadel's life payment

**Failing tests:**
- None yet. Add to `YawgmothsWillTest`: Fire // Ice cast as Ice from the graveyard is named "Ice" on the stack with Ice's colour
  and mana value. Add an aftermath test (Yawgmoth's Will can cast an aftermath card's first half from the graveyard? check the
  rules). Add to `BolassCitadelTest`: casting Ice from the top pays life equal to Ice's mana value.

**What the rules require.** CR 709.3b: on the stack only the cast half's characteristics exist. A split card cast from the
graveyard goes on the stack with the whole card's characteristics ("Fire // Ice", combined colours and mana value), because
the graveyard path unwraps the mode on a throwaway copy. From the graveyard Yawgmoth's Will treats an aftermath card only as
its flashback half (CR 702.127a: verify which half may be cast from a graveyard). Cost modifiers and Bolas's Citadel's "life
equal to its mana value" on the library top judge the whole split card (`getCastCostModifier(card)`, `manaValueOf(card)`).
Read from the code, not reproduced.

## 78. A hand cast completed after a graveyard choice skips stack-entry stamping, and resolution casts pause in the wrong order

**Status:** open · **Found:** 2026-12-13, fixing entry 73 (resolution casts' graveyard targets): reading
`GraveyardChoiceHandlerService`'s hand completion and `ExileFreeCastQueueSupport.beginSacrificeCostIfNeeded`

**Failing tests:**
- None yet. Add to a convoke or overload card test with a graveyard-card target, or to `MorbidPlunderTest` with an alternative
  cost: the completed spell keeps its convoke creatures / alternative-cost flag. Add to a free-cast test: a graveyard-target spell
  with no legal targets can't be cast during resolution.

**What the rules require.** CR 601.2c and 601.2f-h: targets are chosen, then the total cost is determined and paid; a spell
without legal targets can't be cast. The hand completion after a graveyard choice skips the stamping the hand path does before
`finishSpellCast` (behold, alternate-cost or prowl flags, overload, convoke creatures, chosen object, the instant/sorcery
return-to-hand binding, modal mode count). A paid resolution cast asks for graveyard targets after paying its mana, and not at all
with a behold+sacrifice pair or a discard additional cost; free casts ask cost increases before the targets; and when no legal
graveyard target exists a resolution cast goes on without targets. Read from the code, not reproduced.

## 79. Free-cast cost increases and the {N} offer's mana question still come before targets

**Status:** open · **Found:** 2026-12-13, fixing entry 51 (alternative-cost casts paying before targets): reading
`FreeCastCostIncreaseSupport.payOrDefer`, the hand offer's {N} mana-ability question and the exact-N graveyard completion

**Failing tests:**
- None yet. Add to a free-cast test with a cost increase (Thalia, Guardian of Thraben with Omniscience or a cascade spell) and a
  targeted spell: the increase is paid after the target is chosen, also when the pool could pay it at once.

**What the rules require.** CR 601.2c, 601.2f and 601.2h: targets are chosen, then the total cost (including increases) is
determined and paid. `FreeCastCostIncreaseSupport.payOrDefer` pays from the pool before targets whenever it can; when the pool
can't pay the hand offer's {N}, its mana-ability question comes before the targets (the payment itself now waits); the exact-N
graveyard completion pays without asking Lich's Duel Mastery's question; and `AlternativeCostPayment` records keyed by card id
could go stale if a cast is abandoned outside the covered paths. Read from the code, not reproduced.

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
