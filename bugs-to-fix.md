# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 99. Other free casts don't report a paid tax, and a graveyard cast's mana question ignores life and any-type payment

**Status:** open · **Found:** 2026-12-13, fixing entry 98 (an abandoned graveyard cast's life payments and tax notices):
reading `FreeCastCostIncreaseSupport.askGraveyardCastMana`, `payFreeCastCostIncrease` and `payFreeCastManaPortion`

**Failing tests:**
- None yet. Add to `TaxTakerTest`: an opponent's free cast from exile (e.g. Hazoret's Undying Fury) and a free hand cast
  (e.g. Kari Zev's Expertise) that pay Thalia, Guardian of Thraben's tax each make a Treasure; a free cast paying Icefall
  Regent's targeting tax does too. Add to `HelmutZemoMastermindTest`: with K'rrik, Son of Yawgmoth's life payment (or North
  Star's permission) as the only way to pay, a paid graveyard cast still asks its mana question.

**What the rules require.** Tax Taker triggers whenever an opponent pays a tax from a spell or permanent its controller
controls. Only `payFreeCastCostIncreases` reports a paid tax now: exile casts through `payFreeCastCostIncrease` and hand or
alternative-cost free casts through `payFreeCastManaPortion` don't, and `payFreeCastCostIncreases` reports no targeting tax
since it gets no targets. CR 601.2g and 601.2h: `askGraveyardCastMana`'s "payable with mana abilities" check ignores K'rrik's
life payment and North Star's permission, so such a cast is abandoned without the question. Also, rules events a refunded life
payment emitted (speed increases) aren't undone (CR 734.1). Read from the code.
