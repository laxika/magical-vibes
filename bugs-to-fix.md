# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 100. A free cast made during a resolution doesn't pay its targeting tax

**Status:** open · **Found:** 2026-12-13, fixing entry 99 (free casts reporting a paid tax): probing Kari Zev's Expertise and
Finale of Promise casting Shock at Icefall Regent

**Failing tests:**
- None yet. Add to `IcefallRegentTest`: an opponent's Kari Zev's Expertise (and Finale of Promise) casting Shock at Icefall
  Regent must pay {2}; with no mana it can't target it. Add the same for Mind's Desire's free exile cast.

**What the rules require.** CR 601.2f: the total cost includes every cost increase, and a spell's targets are chosen before
it (CR 601.2c), so a "spells that target this cost more" increase applies to a free cast too. Kari Zev's Expertise or Finale of
Promise casting Shock at Icefall Regent leaves the caster's pool untouched: neither `payOrDefer` nor `payFreeCastCostIncreases`
knows the targets, and Mind's Desire's free exile cast (`playWithoutPaying`) skips them too. Hand alternative costs that include
mana (dash, evoke, blitz, morph, bestow) also report no paid tax to Tax Taker; for morph and bestow the tax lookup would read the
wrong characteristics. Also, a refunded life payment leaves `playersWhoseSpeedIncreasedThisTurn` set (no real card found).
Read from a probe and the code.
