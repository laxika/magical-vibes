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

## 535. A player choosing a source of damage can't choose an emblem or another face-up object in the command zone

**Found:** 2026-12-22, card review of SOM 138 (Auriok Replica).

Auriok Replica says "Prevent all damage a source of your choice would deal to you this turn." CR 609.7a lists what may
be chosen when an effect requires a player to choose a source of damage, and the list includes a face-up object in the
command zone. An emblem is such an object (CR 114.1), and its abilities function there (CR 114.4). With an opponent's
Chandra, Torch of Defiance emblem in the command zone ("Whenever you cast a spell, this emblem deals 5 damage to any
target"), Auriok Replica's controller must be able to choose the emblem before it triggers and have all its damage to
them prevented for the turn.

The engine never offers the emblem. DamageSourceChoiceSupport.candidates collects permanents, the resolving ability's
own source, spells and ability sources on the stack, objects the stack refers to, and the sources that waiting shields
name. It never looks at GameData.emblems or at any other face-up object in the command zone. An emblem only becomes
choosable while one of its own triggered abilities is on the stack, through the isCardSourcedAbility branch.
DamageSourceChoiceSupport.sourceCard has the same gap, so DamageSourceShieldContinuation would reject the emblem as a
source that no longer exists even if it were offered. Every chosen-source prevention or redirection effect that uses
this class is affected, not only Auriok Replica.

The likely fix is to add the source card id of each emblem in GameData.emblems to the candidates when it matches the
source filter, along with the other face-up command zone objects (face-up planar objects and commanders), and to make
sourceCard and controllerOf find them. An emblem's triggered ability is already identified by its source card's id in
the stack branch, so a shield that holds that id should match the damage. The choice sent to the client must also be
able to show an object that isn't a permanent.

The failing test is AuriokReplicaTest, "An emblem in the command zone can be chosen and its damage is prevented". It was
not run during the review; the defect was confirmed by reading the code.

---
