# Required by multiplayer

Rules defects and missing features that only show in a game with more than two players, or that need the engine,
the view or the client to model more than one opponent. Everything here waits until proper multiplayer is
implemented; don't fix an entry before then.

To add an entry, give it the next number and append it at the bottom. Remove an entry once multiplayer has landed
and the entry's behaviour is right.

---

## 1. A player who loses leaves the game while the others play on

**Found:** 2026-11-27, rules-fixes run MP-2 (refactors-to-do.md entry 18, line M3); moved here 2026-11-28 by the owner

**Problem.** Every loss ends the game (`ControllerLosesGameEffectHandler`, `GameOutcomeService.checkWinCondition`,
`declareWinner` with `getOpponentId` of the loser). There is no model of a player leaving while the others play on
(CR 104.2a, 800.4a). So Triskaidekaphobia's "each player with exactly 13 life loses" can't eliminate one of three
players, and declares the first survivor the winner.

**Needs.** A player-elimination model: the leaving player's objects leave the game, control effects that give them
objects end (CR 800.4a), priority passes on, and the game ends only when one player is left (CR 104.2a).

## 2. A revealed opponent hand is shown for one opponent only

**Found:** 2026-11-27, rules-fixes run MP-2 (refactors-to-do.md entry 18, line H7); moved here 2026-11-28 by the owner

**Problem.** `GameViewProjectionFactory.getRevealedOpponentHand` (Zur's Weirding, Telepathy) returns only the first
opponent's hand, since `GameStateMessage` and the frontend have one opponent hand slot.

**Needs.** A hand per opponent in the game view and the client.

## 3. The gift goes to "the" opponent, not to the opponent chosen as the gift cost

**Found:** 2026-11-23, effect cleanup step 9 (`missing-features-to-do.md` entry 80, refactors-to-do.md entry 18 line M9);
moved here 2026-11-28 by the owner. Its two-player part was fixed then: Cruelclaw's Heist, Consumed by Greed and Perch
Protection give their gift without targeting, and every gift instant or sorcery gives its gift as it resolves. On
2026-12-05 (refactors entry 16 C100) every gift effect was moved onto one subject, `Subjects.giftOpponent()`, and a
permanent's gift triggered ability onto `TriggerOptions.GIFT`, which gives the gift as the ability resolves.

**Problem.** CR 702.174a: gift's first ability is "As an additional cost to cast this spell, you may choose an
opponent", and each gift's effect goes to "the chosen player" (CR 702.174d-i). The rulings say a copy of the spell has
the gift promised to the same opponent. The engine records only that the gift was promised (`StackEntry.giftPromised`,
copied to `Permanent.giftPromised`), never which opponent, so `PlayerSubject.GiftOpponent` resolves to
`GameQueryService.getOpponentId` of the controller, one opponent picked by the engine. With three or more players
every gift (a card, a token, Archival Whorl's Rhystic Study, Perch Protection's extra turn) goes to that opponent rather
than the chosen one.

**Needs.** The gift choice as a real additional-cost choice: the cast protocol and the client's cast flow gain an
opponent choice (today a boolean), the AI picks one, and `StackEntry` / `Permanent` carry the chosen player through
copies (the same opponent), the permanent's enters trigger and the opponent leaving the game (CR 800.4a).
`SubjectResolutionService` then resolves `GiftOpponent` to that recorded player (no gift effect changes). Choosing the
opponent isn't targeting, so hexproof or protection doesn't stop it. Tests: in a three-player game, a "gift a card"
spell (Dewdrop Cure) and a "gift a tapped Fish" spell (Into the Flood Maw) promised to one opponent give only that
opponent the gift.

## 4. "Other attacking creatures get" leaves out a teammate's attackers

**Found:** 2026-11-28, rules-fixes run Z (refactors-to-do.md entry 18, lines O93 and O97); moved here 2026-11-28 by the owner

**Problem.** Battle cry and the "attacking creatures get" / "other attacking creatures get" boosts are built over the creatures
their controller controls: battle cry on "creatures you control" (B2 keeps it), and Iroh, Firebending Instructor, Kangee's
Lieutenant, Motivated Pony, Targ Nar, Honored Crop-Captain and others on `BoostEffect.creaturesYouControl(…, attacking)`. CR
702.91a gives battle cry's +1/+0 to "each other attacking creature", so in a Two-Headed Giant game (CR 810.1) a teammate's
attacking creatures get it too, and the same goes for the "attacking creatures get" cards. With no team play the two forms give
the same result.

**Needs.** Team play (Two-Headed Giant's shared turns and attacks). Then these effects say what their text says,
`BoostEffect.allCreatures(…, attacking)` (an opponent's creatures can't be attacking on your turn), each with a test where a
teammate's attacker gets the boost.

## 5. Only the first opponent declares blockers

**Found:** 2026-11-27, rules-fixes run CB-1 (refactors-to-do.md entry 18, line M11); moved here 2026-11-28 by the owner. CB-1
fixed the `DefendingPlayer…` conditions.

**Problem.** `CombatBlockService.handleDeclareBlockersStep`, `declareBlockers` and `getBlockableAttackerIndices` take the
defending player as `getOpponentId`. So only the first opponent declares blockers, and that opponent may block every attacker,
including the ones attacking another player.

**Needs.** Each defending player declares blockers in APNAP order (CR 802.4), with only the creatures they control and only
against the creatures attacking them, their planeswalkers or the battles they protect (CR 802.4a, 802.4b). That needs
`CombatDamageService` to read more than one defending battlefield first (`buildBlockerMap` and its index-keyed damage state use
`getOpponentId`'s), then the AI and the frontend. To settle as it is built: whether several defenders' blocks are one "one or
more creatures become blocked" event.

## 6. Sword-Point Diplomacy's caster doesn't choose the order of the revealed cards

**Found:** 2026-11-27, rules-fixes run MC-1 (refactors-to-do.md entry 18, line O81); the owner chose the prompt 2026-11-28 and
moved it here the same day

**Problem.** Sword-Point Diplomacy reveals three cards, and for each one any opponent may pay 3 life to stop you from putting it
into your hand. The engine processes the revealed cards in library order. Its ruling: "In a multiplayer game, each opponent in
turn order chooses whether to pay life for one card before proceeding to the next card. You choose the order to perform this
process for the cards". With one opponent, who sees every revealed card, the order changes no outcome.

**Needs.** A caster prompt, card by card (the owner, 2026-11-28): the caster picks the next revealed card, each opponent in turn
order chooses whether to pay life for it, then the caster picks the next. No player gets priority and no hidden information
changes between the picks, so choosing the whole order up front would be equivalent. Test: in a three-player game, the caster's
chosen order decides which card the second opponent can still afford to pay for.

## 7. Nowhere to Run lifts hexproof only for its controller's spells and abilities

**Found:** 2026-11-27, rules-fixes run 0 (refactors-to-do.md entry 18, line T13); the owner decided the reading 2026-11-28, and it
moved here the same day

**Problem.** Nowhere to Run: "Creatures your opponents control can be the targets of spells and abilities as though they didn't
have hexproof." Unlike Glaring Spotlight it doesn't say "you control", and the owner decided (2026-11-28) that it covers every
player's spells and abilities. The engine models it as `IgnoreOpponentHexproofEffect.opponentsCreatures()`, which
`GameQueryService.hasHexproofIgnore` reads for the targeting player only. With two players the outcome is the same: hexproof
only stops the creature controller's opponents (CR 702.11b), and the only one is Nowhere to Run's controller.

**Needs.** A breadth on `IgnoreOpponentHexproofEffect` for "spells and abilities" of any player: the hexproof of a creature is
lifted for every targeting player when a player of whom the creature's controller is an opponent has the effect. Test: in a
three-player game, the third player can target a hexproof creature of Nowhere to Run's controller's opponent.

## 9. A search with no opponent left to choose isn't searched or shuffled

**Found:** 2026-11-29, library-search choke point refactor (refactors-to-do.md entry 1, stage 2)

**Problem.** Threats Undetected, Gifts Ungiven and Turtles Forever return when no opponent is left to choose
(`ChoosePlayerEffectHandler.onlyOpponent` is null), before or without ending the search. Their library is then not
searched, recorded or shuffled, though each says "search your library ..., then shuffle". `onlyOpponent` is null only
when every opponent has left the game, which needs the player-elimination model of entry 1.

**Needs.** Begin the search (`LibrarySearchSupport.beginSearch`) before choosing the opponent, and end it with `endSearch`
(shuffled) when no opponent can be chosen. Test: once players can leave (entry 1), a search resolving after every
opponent has left is recorded and the library shuffled.

## 10. "Each opponent discards two cards unless they discard a nonland card" pays as each opponent answers

**Found:** 2026-11-29, refactors-to-do.md entry 16 fold run F3 (Bandit's Talent onto `UnlessPaysEffect.eachUnless`)

**Problem.** `eachUnless(eachOpponent(), DiscardCardTypeCost(nonland), players -> DiscardEffect(2, players))` asks the
opponents in APNAP order, and an opponent who chooses to pay discards the nonland card right then, before the next opponent
answers; the two-card branch then has the others choose and discard together. CR 101.4 has every opponent choose first and all
the discards happen at once. With one opponent nothing differs.

**Needs.** Let `eachUnless` take `.payingTogether()` with a `DiscardCardTypeCost` ransom (each payer picks as they answer, every
chosen card is discarded together with the unpaid branch's discards), and use it on Bandit's Talent. Test: in a three-player
game, the second opponent sees the first opponent's chosen card still in hand when answering.

## 11. Substitutes for "for each opponent" token copies all follow the first opponent's instruction

**Found:** 2026-11-30, refactors-to-do.md entry 26 (first-token-creation replacements offered for every token copy)

**Problem.** When Esix, Mirrormind Crown or Moonlit Meditation replaces a creation that makes one copy per opponent with a
per-opponent instruction (encore's "attacks that opponent this turn if able", `TokenCopySupport.createTokenCopiesForEachOpponent`;
myriad's attack targets), `TokenCopySupport.answerFirstCreationReplacement` gives the substitutes the instruction rider with no
copied card and the first copy's attack target, so every substitute follows the first opponent's instruction. With one opponent
nothing differs.

**Needs.** Pair the substitutes with the replaced copies one to one, passing each the copied card of the copy it replaces, as
Jinnie Fay's substitutes are. Test: in a three-player game, Esix replaces an encore creation and each substitute must attack a
different opponent.

## 12. "Each opponent may discard a card or sacrifice a permanent" pays as each opponent answers

**Found:** 2026-12-02, refactors-to-do.md entry 16 step C15 (Zoyowa Lava-Tongue and Osseous Sticktwister onto
`UnlessPaysEffect.eachUnless`)

**Problem.** Both are `eachUnless(eachOpponent(), AnyOfCost.of(discard, sacrifice), players -> DealDamageEffect.to(players, …))`.
An any-of ransom can't be `.payingTogether()`, so an opponent who chooses to discard or sacrifice does it right then, before
the next opponent answers. Osseous Sticktwister's ruling has every opponent choose first (the discarded card unrevealed),
and then all of the actions happen at once (CR 101.4). With one opponent nothing differs.

**Needs.** Let `.payingTogether()` take an `AnyOfCost` whose alternatives are each payable together (a discard and a
sacrifice), keeping the chosen alternative and its pick on the `UnlessAnswer`, and use it on both cards. Test: in a
three-player game, the second opponent answers while the first opponent's chosen permanent is still on the battlefield.

## 13. Distant Memories asks only the first other player

**Found:** 2026-12-03, refactors-to-do.md entry 16 step C22 (re-check of `DistantMemoriesEffect`)

**Problem.** "Any opponent may have you put that card into your hand. If no player does, you draw three cards."
`DistantMemoriesEffect` asks only the first other seat. Its ruling has the opponents decide in turn order (until one
does). With one opponent nothing differs.

**Needs.** A may asked of each opponent in turn order that stops at the first yes (no `MayChoicePlayer` names an
opponent, and `EachPlayerMayEffect` asks every opponent), then fold `DistantMemoriesEffect` and its payload
`OpponentMayReturnExiledCardOrDrawEffect` onto `SearchLibraryEffect(null, EXILE)` + `cardsThisWay(SEARCH)` + that may.
Test: in a three-player game, the second opponent isn't asked once the first says yes. (The record's blocked line moved
here from refactors-to-do.md entry 16 on 2026-12-05, step C99: its only remaining block is this multiplayer may. Its payload's line, `OpponentMayReturnExiledCardOrDrawEffect`, followed on 2026-12-07, step C118.)

## 14. Boldwyr Heavyweights' later opponents' searches are dropped

**Found:** 2026-12-04, refactors-to-do.md entry 16 step R4 (audit of plain nested `resolveEffects` calls)

**Problem.** `EachOpponentMaySearchLibraryForCreatureToBattlefieldEffectHandler` resolves each opponent's turn as a
derived entry (the may search, then the same effect for the opponents left) with a plain `resolveEffects` inside the
resolving trigger. When the first opponent's may stops that entry for an answer, the trigger's own effect loop parks
itself in its place, so the entry's second step, the next opponent's search, never resolves. With one opponent nothing
follows the may.

**Needs.** Resolve the derived entry with `EffectResolutionService.resolveNestedInCurrentResolution`, so the trigger
resumes only after every opponent has answered. Test: in a three-player game, both opponents are asked in APNAP order and
the trigger then leaves the stack. Folding `EachOpponentMaySearchLibraryForCreatureToBattlefieldEffect` onto shared steps
also needs each opponent asked before seeing their library, free to search and find nothing (CR 701.23b), before the next
is asked; the search queue knows a searcher only by a card taken. (Its blocked line moved here from refactors-to-do.md
entry 16 on 2026-12-05, step C99.)

## 15. Fortunate Few's later choosers follow you, not the active player

**Found:** 2026-12-04, refactors-to-do.md entry 16 step C47 (Fortunate Few onto `ChoosePermanentsEffect`)

**Problem.** Fortunate Few's ruling: after you choose, each other player chooses "in turn order starting from the player
whose turn it is". `ChoosePermanentsEffect.startingWith(FirstChooser.YOU)` orders the others in turn order from you. The
two differ only when it resolves on another player's turn (a sorcery given flash, a copy) with three or more players; with
one opponent the order is you, then them, either way.

**Needs.** A first chooser "you, then the others in APNAP order" for `ChoosePermanentsEffect.FirstChooser` (its `order`
puts the controller before `players` as named). Test: in a three-player game where the third player is active, Fortunate
Few is chosen by you, then the third player, then the second.

## 16. Order of Succession and Caught in a Parallel Universe choose from any other player, not the next one

**Found:** 2026-12-04, refactors-to-do.md entry 16 step C48 (both onto `ChoosePermanentsEffect` + `itsChooser()`)

**Problem.** Order of Succession: "Choose left or right. Starting with you and proceeding in the chosen direction, each
player chooses a creature controlled by the next player in that direction." Caught in a Parallel Universe: "each player
chooses a creature controlled by the player to their left." Both are now
`ChoosePermanentsEffect.eachChoosesOneTheyDontControl(eachPlayer(), creatures)` (Order of Succession with
`.startingWith(FirstChooser.YOU)`), and Order of Succession no longer asks for a direction. With two players the next player
either way is the other player and the direction changes nothing; with three or more each chooser may pick any other
player's creature, the choosers don't proceed in the chosen direction, and no direction is chosen.

**Needs.** A choice among the creatures of the player seated next to each chooser (`EachChoice.among` "the next player in
a direction", the direction chosen as the spell resolves for Order of Succession, always left for Caught in a Parallel
Universe) and a chooser order that proceeds in that direction from you. Test: in a three-player game, Order of Succession
with "left" has you choose among the left player's creatures, then that player among theirs, and so on; Caught in a
Parallel Universe offers each player only their left neighbour's creatures.

## 17. Jeska, Thrice Reborn triples combat damage to a teammate

**Found:** 2026-12-07, refactors-to-do.md entry 16 step C116 (re-check of
`MultiplyCombatDamageFromTargetCreatureToOpponentsUntilNextTurnEffect`, folded since onto `MultiplyDamageFromSourcesEffect`
with `onlyTo(eachOpponent(), null)`)

**Problem.** Jeska's 0 ability: "Until your next turn, if that creature would deal combat damage to one of your
opponents, it deals triple that damage to that player instead." `GameQueryService` multiplies the creature's combat
damage to every player other than the float's controller. With two players (or free-for-all) every other player is an
opponent, so this is right; in a team game a teammate of Jeska's controller would also take triple damage. The recipient is
read through `SubjectResolutionService.namesPlayer(..., eachOpponent())` with the float's controller as "you".

**Needs.** The recipient read as an opponent of the float's controller once teams exist. Test: in a team game, an
opponent's creature chosen with Jeska deals normal combat damage to Jeska's controller's teammate; a creature of Jeska's
controller's chosen this way deals triple damage to an opponent.

## 18. "Target creature of an opponent's choice" is always chosen by the first opponent

**Found:** 2026-12-07, refactors-to-do.md entry 16 step C123 (Preacher's fold onto
`ActivatedAbility.withOpponentChosenTargetByController`)

**Problem.** An activated ability whose target an opponent chooses ("target creature of an opponent's choice they
control": Preacher, Arena, Magus of the Arena; "an opponent chooses target creature they control": Echo Chamber; Nova
Pentacle, Cuombajj Witches, Diaochan, Artful Beauty) has `AbilityActivationService` hand the choice to the first other
seat: the activating player never chooses which opponent chooses (Preacher's ruling: "you choose an opponent, then
that opponent chooses the target"). "They control" is read as `creatureAnOpponentControls()`, so a chooser could pick a
creature another opponent controls, and the target isn't rechecked against the chooser's control as the ability
resolves. With two players the one opponent is the chooser and every opponent's creature is theirs, so this is right.

**Needs.** An opponent choice by the activating player before the target is chosen, kept on the stack entry, and a
"controlled by the chooser" target restriction checked at activation and on resolution. Test: in a three-player game,
Preacher's controller chooses the second opponent, who is offered only their own creatures; if control of the chosen
creature passes to the other opponent before resolution, Preacher's ability does nothing.

## 19. "Any player may activate" abilities are offered only on the one opponent's battlefield

**Found:** 2026-12-07, missing-features-to-do.md entry 69 (frontend activation of `isActivatableByAnyPlayer()`
abilities)

**Problem.** The client offers an "any player may activate this ability" ability (Flailing Soldier, Oona's Prowler)
on another player's permanent through `TargetingChoiceService.activateOpponentPermanentAbility`, which reads the single
`opponentBattlefieldFn()` the game component supplies; a held payment and an in-progress choice look the named source up
on that battlefield too. The server takes any battlefield (`ActivateAbilityRequest.sourcePermanentId`,
`ValidTargetsRequest.sourcePermanentId`, and `GameActionAvailabilityService.getPotentialPayableAbilityIndices` lists
every other player's permanents). With two players the one opponent's battlefield is every other battlefield, so this
is right.

**Needs.** A battlefield per opponent in the client, and the activation source looked up by ID across all of them.
Test: in a three-player game, the second opponent's Flailing Soldier is offered, activates, and its held payment fires.

## 20. Several reflexive abilities of one resolution go on the stack in the order they were made

**Found:** 2026-12-11, refactors-to-do.md entry 47 run 2 (Nihiloor's and Explosion of Riches' folds)

**Problem.** A resolution that makes several reflexive abilities at once puts them on the stack one step at a time, in
the order its steps name them: `QueueReflexiveAbilityEffect.eachAbout` in the order of the tapped creatures (Nihiloor),
a `RepeatEffect` of `QueueReflexiveAbilityEffect` one ability per repetition (Explosion of Riches). Their controller
never chooses the order (Nihiloor's ruling: "Those abilities are placed on the stack in the order you choose";
CR 603.3b). Nihiloor makes several only with two or more opponents. Explosion of Riches makes several with two players
too, but each targets the one opponent and deals the same damage, so the order changes nothing there.

**Needs.** The reflexive abilities one resolution makes collected, then ordered by their controller as triggered
abilities are (CR 603.3b), before they go on the stack. Test: in a three-player game, Nihiloor taps one creature for
each opponent, and its controller chooses which of the two abilities goes on the stack first.

## 21. "Whenever one or more opponents are dealt noncombat damage" triggers once per opponent

**Found:** 2026-12-12, implementing Master of Barbs (`FRA` 88)

**Problem.** Master of Barbs uses `Triggers.opponentDealtNoncombatDamage()`, which triggers once for each opponent
dealt noncombat damage. "One or more opponents" should trigger once when a single event deals noncombat damage to
several opponents at once. With one opponent the two are the same.

**Needs.** A batched "one or more opponents are dealt noncombat damage" read (`TriggerOptions.ONE_OR_MORE` on the
noncombat-damage-to-opponent collector). Test: in a three-player game, a spell dealing damage to each opponent gives
Master of Barbs's controller's creatures only +1/+0.

## 22. A paused attacking-token creation restarts its opponent loop

**Found:** 2026-12-13, bugs-to-fix.md entry 76 (token handlers' work after a paused replacement-order creation)

**Problem.** `CreateTokensAttackingEachOpponentEffectHandler` and `CreateTokensForEachOpponentAttackingEffectHandler` rerun
after a replacement-order answer and restart their loop over opponents, so with more than two players the opponents handled
before the pause get tokens again. With one opponent the loop has a single pass.

**Needs.** The rerun resumes at the opponent whose creation paused (as `resumedTokenCreator` resumes a creator). Test: in a
three-player game with Queen Allenal and Parallel Lives, Ainok Strike Leader's ability makes one set of attacking tokens per
opponent.

## 23. Gilded Ambusher's damage is untested with two or more opponents

**Found:** 2026-11-27, rules-fixes run PL-1; decided and moved here 2026-12-13 by the owner (refactors-to-do.md entry 17)

**Problem.** "Each opponent exiles a nonland, nontoken permanent they control and a random nonland card from their library, then
Gilded Ambusher deals damage to them equal to the total mana value of the cards exiled this way." The owner decided each opponent
is dealt the total of their own exiled cards, not of every opponent's (the card has no rulings). The two readings differ only
with two or more opponents, so no test can pin the decision yet.

**Needs.** Once a game can have two opponents, a `GildedAmbusherTest` case with two opponents that checks each is dealt only the
mana value of the two cards they exiled.


## 24. Maddening Hex picks its random opponent only among those it could enchant

**Found:** 2026-12-14, refactors entry 54 run 2a (Maddening Hex fold)

**Problem.** "Then attach Maddening Hex to another one of your opponents chosen at random." The card is now
`ChoosePlayerAtRandomEffect(except(eachOpponent(), enchantedPlayer())).thatCanHost(source())` + `AttachSourceEquipmentToTargetCreatureEffect.toPlayer`,
which keeps the old handler's reading: the random pick is made only among the other opponents the Aura could enchant
(protection, an enchant restriction). The other reading picks among every other opponent, and the Aura stays where it is when
the picked one can't be enchanted (CR 701.3b). The card has no ruling on it, and the readings differ only with two or more
other opponents.

**Needs.** An owner decision once games can have three or more players; the second reading drops `.thatCanHost(source())`. A
`MaddeningHexTest` case with two other opponents, one of them with protection from the Hex's color, pins it.

## 25. "The player to your right" is read from turn order, not seating

**Found:** 2026-12-14, refactors entry 54 run 6c (Juggle the Performance)

**Problem.** `ConjureCardsEffect.duplicatesOfRandomLibraryCards(PlayerDirection.RIGHT, ...)` (Juggle the Performance: "each
player conjures a duplicate of each of seven random cards from the library of the player to their right") finds that player as
`PlayerSeatedInDirectionPredicate` does, one step back in turn order. With two players it is always the other player. With three
or more, seating and turn order can differ once turn order changes, and the predicate's other users share the reading.

**Needs.** A seating order kept apart from turn order, read by `PlayerSeatedInDirectionPredicate` and this conjure source. Test:
in a three-player game, each player's Juggle duplicates come from the library of the player to their right.

---

## 26. "Attack a player other than you if able" has only one opponent to choose

**Found:** 2026-12-14, refactors entry 55 run 2a (Kardur, Doomscourge; Maximum Carnage)

**Problem.** `MustAttackEffect.attackingAPlayerOtherThanYouIfAble()` (Kardur: "creatures your opponents control attack each
combat if able and attack a player other than you if able"; Maximum Carnage chapter I) and goad share
the attack requirement count (`AttackLegalityService.getMustAttackRequirementCount`). With two players the only "player other than you" is the creature's
controller's opponent, so Kardur's part does nothing (its ruling: attack you or a planeswalker) and Maximum Carnage only steers
your own creatures toward the opponent. `CombatAttackService` / `AttackLegalityService.buildAvailableTargets` offer a single
defending opponent, so "attack another opponent" never comes up.

**Needs.** Several defending players to choose among. Test: in a three-player game, after Kardur resolves, an opponent's
creature must attack the third player rather than Kardur's controller if able, and may attack Kardur's controller when it can't.

## 27. "An opponent was dealt damage this turn" counts any other player

**Found:** 2026-12-15, refactors entry 66 (damage history)

**Problem.** `DamageHistory.toPlayerOtherThan(controllerId)` stands in for "an opponent" in
`ConditionEvaluationService` (noncombat and combat damage to an opponent this turn) and in
`DealDamageToEndStepPlayerUnlessOpponentWasDealtDamageEffectHandler`. With two players the only other player is the
opponent; with teams a teammate dealt damage would count.

**Needs.** An opponent relation between players. Test: in a two-headed-giant game, damage dealt to your teammate this turn
doesn't satisfy "if an opponent was dealt damage this turn".


## 28. Mystic Barrier's chosen direction isn't kept per copy effect or gain

**Found:** 2026-12-16, refactors entry 61 (as-enters choices kept per `LinkedScope`)

**Problem.** The direction Mystic Barrier chose ("choose left or right") is the plain field
`Permanent.chosenAttackDirection`, read by `AttackLegalityService.chosenDirection`, so a permanent that becomes a new copy
of Mystic Barrier reads the direction chosen for the earlier copy instead of none (CR 607.5a, 707.7). With two players
the nearest opponent is the same either way, so it can't show.

**Needs.** Keep the direction in `ScopedChoices` like the other linked choices. Test: in a three-player game, a permanent
that becomes a copy of Mystic Barrier doesn't restrict attacks by the earlier copy's direction.

## 29. Only one player can be controlled at a time, and Two-Headed Giant control doesn't take the whole team

**Found:** 2026-12-21, refactors entry 78

**Problem.** `GameData.playerControl()` returns the newest begun `ControlPlayerEffect`, and `ActingSeat`
(`controlledPlayer`, `controllerOf`, `decisionRecipient`, `viewSeat`) is built on that one lookup. With three or more
players, different players can be controlled at once by different controllers, and only one of them would be honoured.
Mindslaver's ruling says that in a Two-Headed Giant game, gaining control of a player gains control of each player on
that team; nothing models that. `GameViewProjectionFactory`'s `opponentHand` and Sen Triplets indices also assume the
first opponent.

**Needs.** A control relation per controlled player (and per team in Two-Headed Giant) that `ActingSeat` reads. Test:
in a three-player game, player A controls B while C controls A on its own turn, and each message is routed to the
right seat.

## 30. The AI's simulator and target ranking assume one opponent

**Found:** 2026-12-21, refactors entry 79

**Problem.** `CastStepPolicy.opponentOf` and `GameSimulator.getOpponentId` pick a single opponent for target ranking,
rollout scoring and "an opponent" choices, and `GameData.handPlayableBy` (Sen Triplets) names one hand, which the live
AI (`tryPlayFromOpponentHand`, Hard's MCTS hand enumeration) and the simulator read. With three or more players the AI
ignores every other opponent.

**Needs.** Opponent-aware target ranking and rollout evaluation (each opponent's threat), and one list of hands a
player may cast from. Test: in a three-player game the AI's removal targets the strongest creature among both
opponents.

## 31. Choice deciders assume one player per decision and two players per game

**Found:** 2026-12-22, refactors entry 80

**Problem.** Since entry 80, `InteractionHandlerRegistry.dispatchAnswer` and `ChoiceContinuationRegistry` accept an
answer only from the interaction's `decidingPlayerId()` (one seat, mapped through `ActingSeat`). In Two-Headed Giant a
team makes some decisions together, and either teammate may send the answer. Choices several players make in APNAP order
(votes, "each player chooses", per-player sacrifices) ask one player after another in turn order, which is only correct
with two players. `ChosenOpponentChoiceContinuation`'s choose-an-opponent-to-choose-a-trigger-target refuses the
controller and players who left, which only matters with three or more players; `ChosenOpponentSupport.chooseThen` skips
the prompt with one opponent, so those paths are exercised only in multiplayer.

**Needs.** A decider that can be a team (and the acting-seat check accepting any teammate), and APNAP ordering of
choosers by turn order from the active player. Test: in a three-player vote the players are asked in turn order starting
with the active player, and in Two-Headed Giant either teammate can answer the team's choice.

## 32. An attacker whose attacked planeswalker or battle is gone may be made blocked by a creature of any opponent

**Found:** 2026-12-23, bug-fix batch B27 (Balduvian Warlord)

**Problem.** A creature may be made to block only a creature attacking its controller, a planeswalker they control or a
battle they protect. Once the attacked permanent has left the battlefield, `CombatBlockService.isDefendingPlayerFor`
takes every player but the attacker's controller for the defending player, because the attacking permanent doesn't
remember whom it attacked. With two players that is always right. With more, a creature of a player who was not attacked
may block it.

**Needs.** The defending player of each attacker, recorded as it attacks (CR 508.5), and read once the attacked permanent
is gone. Test: in a three-player game a creature attacks the second player's planeswalker, which then leaves; the third
player's creature can't be made to block it, the second player's can.

## 33. "Whenever combat damage is dealt to you" isn't tested with attackers of several players

**Found:** 2026-12-24, while damage triggers became one trigger

**Problem.** Risona, Asari Commander and Swarmborn Giant used to trigger once for each player whose creatures dealt you
combat damage in the step instead of once for the step (CR 603.2c). `DamageDealtTriggers` groups by the damaged player
only, so this is right by design now, but nothing tests it: with two players all the attackers are one player's.

**Needs.** Several players dealing one player combat damage in a step (a shared team turn). Test: such a step triggers
the ability once, with the total.

## 34. Hordewing Skaab draws one card however many opponents were dealt combat damage

**Found:** 2026-12-24, while the combat damage triggers became one trigger

**Problem.** "Whenever one or more Zombies you control deal combat damage to one or more of your opponents, you may draw cards
equal to the number of opponents dealt damage this way. If you do, discard that many cards." The ability triggers once for the
combat damage step, which is right, but its effect always draws and discards one card. With two opponents dealt damage it
should be two.

**Needs.** An amount "the number of players dealt damage by this event", recorded on the stack entry by
`DamageDealtTriggers.put` from the match's hits, read by both effects. Test: Zombies deal two opponents combat damage at
once; the controller draws two cards and discards two.

## 35. A restarted game includes the players who had already left

**Found:** 2026-12-25, restarted game (R90); read from the code, not run.

A restarted game is played by the players who were in the game when it ended (CR 728.1), and a player who left takes the cards they own
with them (CR 800.4a). `KarnRestartGameEffectHandler` rebuilds zones, draws a hand and asks for a mulligan for every one of
`GameData.orderedPlayerIds`, a player who lost or conceded before the restart included.

**Needs.** The players still in the game. Test: with three players, one concedes, another restarts the game with Karn Liberated; the new
game has two players and none of the third's cards.

## 36. What a player who left the game had isn't remembered

**Found:** 2026-12-26, while folding the conditions about other players.

"If defending player controls more lands than you" of an ability whose defending player has left the game should use the last known information about that player (CR 800.4i). A player never leaves
`orderedPlayerIds` today, and once one does, `ConditionEvaluationService.playersInScope` and `AmountEvaluationService.playersInScope` take them for no such player: the condition isn't met and an amount is 0. Nothing records what
they had. `ConditionEvaluationServicePlayerComparisonTest.playerWhoLeft` pins today's answer.
