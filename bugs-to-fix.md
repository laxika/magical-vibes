# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 523. A Commander deck can't designate two commanders, so partner abilities such as Atreus, Impulsive Son's "Partner—Father & son" do nothing

**Found:** 2026-12-22, card review of SLD 2212 (Atreus, Impulsive Son).

Atreus, Impulsive Son (SLD 2212) and Kratos, Stoic Father (SLD 2213) both have "Partner—Father & son (You can have two
commanders if both have this ability.)". CR 702.124i says partner—[text] lets a player designate two legendary cards as
their commander if each has the same partner—[text] ability. CR 702.124b says the deck then has exactly 100 cards
including both commanders, and both begin the game in the command zone. CR 702.124a lists the other partner abilities,
which allow two commanders in the same way under their own requirements.

The engine has room for only one commander when a deck is built and a game is set up. DeckDefinition has a single
commander component, and SaveDeckRequest carries a single commander entry. DeckValidationService.validate requires
exactly 99 main-deck cards plus that one commander and checks color identity against it alone. GameSetupService puts
only that card into the command zone and designates only it. Keyword.PARTNER is mapped from the card data, but neither
deck validation nor game setup reads it. A player therefore can't pair Atreus with Kratos, and a deck led by Atreus
rejects Kratos as outside its color identity because Kratos is also white. Once a game is running, GameData can already
hold several commanders for a player.

The likely fix is to let DeckDefinition, the save request and the stored deck hold up to two commanders.
DeckValidationService.validate should then require 98 other cards when there are two, check that the pair satisfies a
shared partner ability (for partner—[text], the same text on both cards) and use their combined color identity.
GameSetupService should put both into the command zone and designate both. The Partner keyword alone doesn't tell the
variants apart, so the check needs the variant's text from the card.

No failing test was added, because the current deck model has no way to express a second commander and such a test could
not compile. AtreusImpulsiveSonTest should get one together with the fix.

---
