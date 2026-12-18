# Refactors to do

Refactor opportunities spotted during other work, deferred so they don't bloat unrelated changes.
Each entry describes the problem, why it matters, the proposed direction, and a ready-to-use prompt
that kicks off the refactor.

To add an entry, copy the template at the bottom, fill it in, and append it above the template.
Remove an entry once its refactor has landed.

---

## 19. A seeded random source for each game

**Status:** open · **Found:** 2026-11-25, the effect cleanup (entry 17's open question, entry 18 line O21); the owner said yes
2026-11-28

**Problem.** The engine has no game-owned random source. About 170 call sites draw their own randomness:
`Collections.shuffle` with no `Random` argument (about 94: library shuffles in `LibraryShuffleHelper`, "in a random order" puts to
the bottom, seek and conjure handlers), `ThreadLocalRandom.current()` (about 78: coin flips in `CoinFlipService`, dice in
`DiceRollService`, `D20RollService` and `PlanarDieRoller`, random discards, random targets and random graveyard picks in the effect
handlers, `TriggeredAbilityStackService`, `PlayerInteractionSupport`), and private `new Random()` fields in `GameSetupService`,
`MulliganService`, `GameTimeoutService` and the webservice's `DraftService`. The AI's `MCTSEngine` and `Determinizer` already take
a seed, but only for their own simulations.

**Waiting on it.** `LichsDuelMasteryRiderTest` calls `gd.beginTurnRecords()` so Game of Chaos's flip-again is the
turn's first flip for Edgar, King of Figaro; a flip-again is always the turn's second flip, so the test should force a
heads coin instead once the harness can.

**Why it matters.** A test can't fix a random pick: a random discard, a coin flip, a die roll, a random target or the order of a
shuffle can only be asserted by its set of possible outcomes, or worked around by giving the effect a single candidate. The
harness's opening hand is random too (7 cards from a shuffled deck), so hand assertions on its cards flake. A game can't be
replayed from its seed to reproduce a reported bug.

**Proposed direction.** One random source per game, held on `GameData` (or a `GameRandom` bean keyed by game) and seeded at game
creation; every site above draws from it (`Collections.shuffle(list, random)`, `random.nextInt(...)`). The seed is logged with the
game so a game can be replayed. `GameTestHarness` gets a way to set the seed, and a way to force the next outcomes (the next coin
flip, die roll or random pick) for tests that need a specific result. Deep copies for the AI keep a copy of the source, so a
simulation doesn't advance the real game's sequence. An architecture test bans `ThreadLocalRandom`, `Math.random`, `new Random()`
and the one-argument `Collections.shuffle` in the engine's main sources outside the game random source.

**Prompt to start it:**

```
Do refactors-to-do.md entry 19: give each game one seeded random source and route every random draw through it. Read AGENTS.md
and agent-docs/ARCHITECTURE.md first (thread safety, GameData deep copies for the AI). Inventory every ThreadLocalRandom,
Math.random, new Random() and one-argument Collections.shuffle in the engine, AI, webservice and card modules' main sources, then
propose where the source lives (GameData or a per-game bean), how it is seeded and logged, how AI deep copies treat it, and the
GameTestHarness API (set the seed; force the next coin flip, die roll or random pick). Show me the design before changing the
call sites. Then move the call sites in batches by service, add an architecture test that bans the old calls, and add tests that
a fixed seed gives the same shuffle and that a forced outcome is used. Run only the touched test classes by FQCN. Don't commit.
```

---

## 73. One engine cast session for every cast; the legacy "cast during resolution" routes move onto it

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (casting) · **Rescoped:** 2026-12-16, stage 1
of the server-driven cast flow (stages 2–4 are entries 73a–73c)

**Problem.** Player-initiated casts from every zone share one pipeline (`castFromSource` → `playCardInternal`, with a
`CastSource` per zone), but that pipeline only checks a cast that is already fully announced: the client builds the
whole `CastRequest` (modes, targets, X, kicker, cost objects, alternative cost) in `targeting-choice.service.ts`
(5,288 lines) and sends one `PlayCardRequest`. A cast an effect makes while it resolves (CR 608.2g) has no client to
announce it, so each handler family announces it itself and only shares the last step (`SpellCastFinalizer`).
`CastSource.ResolutionCast` exists, but only `Exile` and `OutsideGame` carry one and it has no price (free, its mana
cost, "{N}", "if able"); its callers other than `ExileResolutionCastSupport` (`PermanentChoiceSpellHandlerService` and
four exile or outside-game supports, through `playCardFromExileAsResolutionCast`) still ask for targets and modes
themselves and pass them in.

Inventory of the legacy routes (2026-12-16):

| Family | Entry points | Re-implements | `GameData` fields only it uses |
|---|---|---|---|
| A. Library: `LibraryChoiceHandlerService` (5.8k lines), `SpellCastingService.castCardFromLibraryWhileSearching` (gone, run 2c) | cascade, discover, Sunbird's Invocation, search destinations `CAST_WITHOUT_PAYING` / `EXILE_AND_MAY_CAST_WITHOUT_PAYING`, the paid cast while searching, `ReverseMiracleSupport` | modes (`legalModalOptions`, `legalNextModes`, `nextModes`, `LibraryCastModeChoice`), targets (`FreeCastTargetSupport`, `LibraryCastSpellTarget`), announcements, cost increases, additional costs through the queue; prohibitions `freeCastRefusal`, `canCastRevealedFromHandWithoutPaying` | `freeCastEscalateModeCounts` (with C) |
| B. May-cast: `MayCastHandlerService` (3.8k lines) | Word of Command, library-top, revealed/ripple, graveyard and opponent-graveyard, imprinted, miracle, madness (convoke), sideboard, hand without paying, suspend cost, command zone, artifact for life | modes (`nextModes`, `legalNextModes`, queue's `modeCount`), targets (`FreeCastTargetSupport`, graveyard/hand target contexts), announcements, cost increases, alternative cost after targets (`AlternativeCostPaymentSupport`); prohibition `resolutionCastProhibited` | `freeCastCostIncreasesAfterTargets`, `alternativeCostPaymentsAfterTargets`, `freeCastTargetsChosenBeforePayment` |
| C. Exile queue: `ExileFreeCastQueueSupport` (2.4k lines) | Brilliant Ultimatum, Eye of the Storm, Improvisation Capstone, copy-and-cast effects, `MayPlayExiledCardWithoutPayingManaCost` | modes (`modeCount`, `legalNextModeIndices`, `prepareModalCast`, mode mana), targets (`ExileCastTargetSupport`), announcements, cost increases, its own cost dispatcher (`beginOneCost`) behind an 11-type whitelist (`preparedCostPayable`, `skipCardWithUnsupportedCost`); prohibition `castableFromExile` | the ten `pendingFreeCast*` fields, `freeCastCostsLeftToPay`, `freeCastRevealedCardsToBottom`, `freeCastKickerDecidedIds`, `freeCastKickerXValues`, `freeCastAnnouncedCostWays`, `freeCastCopyRiders` |
| D. Single exile: `ExileFreeCastSupport`, `ParadigmCastSupport` | cast an exiled or transformed card free, with a mana value limit, as an admitted spell; Paradigm | targets (`ExileCastTargetSupport`, `FreeCastTargetSupport`), announcements, cost increases, costs through the queue | — |
| E. Split cards: `SplitCardCastSupport` (1k lines; gone, run 6l) | called by A–D and by four pipeline resolution casts | half and fuse choice, targets, alternative cost question, cost increases | — |
| F. Hand "if able": `CastCardWithoutPayingManaCostIfAbleEffectHandler` | "cast it without paying its mana cost if able" | targets, announcements, cost increases, costs through the queue | — |

**Progress.** Run 1 (2026-12-16): the session skeleton. `CastRequest.openSteps` (`CastStep`: face, modes, kicker, X,
targets), `CastAnnouncer` (asks each open step with only legal answers; closes the rest silently), `CastSessionService`
(answers, replay, reversal with "if you don't", "if you do" riders; every pipeline resolution replay now finishes
there), `SpellCastingService.castDuringResolution` (face before the card moves, CR 712.8b),
`CastSource.ResolutionCast.faces`. `ExileResolutionCastSupport` (Chandra, Torch of Defiance; Vaan, Street Thief) moved
onto it; `PaidExileCastFaceChoice` and `PaidExileCastSpellTarget` are gone. This fixed its modal spells (always mode 0)
and its kicker and X (never offered). Left for later runs: the price on `ResolutionCast` and a mana-ability window
step (601.2g) before payment (both done in run 2a); kicker announced before modes when it changes the mode count (`kickerChangesModeCount`); kickers with non-mana costs or
{X} (not offered, as before); modes of a modal double-faced card's back face (its X selects the face); a cancel option
in mid-cast. The other pipeline resolution callers (`PermanentChoiceSpellHandlerService`, `ExileReducedCastSupport`,
`ExileNormalCostCopySupport`, `OutsideGameNormalCostCastSupport`, `CopyImprintedCardAndMayCastCopyHandler`) still send
fully announced requests.

Run 2a (2026-12-16): the session prerequisites for family A, part 1. `CastStep.PAYMENT` (CR 601.2g): a session cast
whose total cost the mana its caster has can't pay (`NotEnoughManaException`, now thrown by every "Not enough mana"
check of the pipeline and `AdditionalSpellCostService`) stops before paying anything and asks "Pay" / "Don't cast it"
while mana abilities may be activated (`GameService.isMayCostManaPayment`); it is asked only while their mana abilities
could add mana, again after a "Pay" that still falls short, and "Don't cast it" reverses the cast like any failed one.
`ResolutionCast.genericCost` / `forGeneric(n)`: the price, free (0) or "by paying {N}" (CR 118.9), honoured by the
exile and outside-game cast checks (X is 0, CR 107.3b). A kicker is now offered on a free or priced cast too
(CR 702.33a), checked with `kickerPayable` there. The AI and the simulator answer a payment step "Don't cast it" (they
don't tap mana there; as before, such a cast fails), see 73c. Tests: `CastSessionServiceTest`.

Run 2a, part 2 (2026-12-16): `CastSource.Library(ownerId, cardId, resolution)` and
`CastSessionService.castFromLibrary`: a library card leaves the library as the cast begins and is put back at its
position on a stop or a failure (`GameData.castSourceLibraryCard`), stamped from the library with its owner kept. A kicker
that changes the mode count is asked before the modes (`ExileFreeCastQueueSupport.modeCount`, `legalNextModeIndices`
and `prepareModalCast` take the kicked flag instead of reading `freeCastKickedIds`). `CastStep.COST_WAY`: the side of
each "[A] or [B]" additional cost, asked when several are payable, named alone when one is; a side that takes an object
(sacrifice, discard, behold) has it asked as the cast pays (`unnamedSourceCastCost`, now also for a targeted spell once
the session has its targets). Before this a session cast paid the life or mana side silently.

Run 2b (2026-12-16): family A's library routes moved onto the session through
`LibraryChoiceHandlerService.castThroughSession`: the `CAST_WITHOUT_PAYING` search destination (Knowledge
Exploitation), `handleCastWithoutPayingChoice` (Sunbird's Invocation, Djinn of Wishes, Jadzi, cascade's library casts,
Strago and Relm, `offerCastFromLibrary` with "by paying {N}"), discover and Abstract Performance's cast-one choice.
`ResolutionCastFollowUp` carries the riders: `notCastTo` (library top, bottom, shuffled in, hand, stays exiled), a
discover value (the player has discovered whether the cast is made or not, CR 701.57b), `withCreatureRiders` (haste
with no duration and "At the beginning of the end step, sacrifice this creature";
`GameData.spellsSacrificedAtEndStepOnEntry`; Strago and Relm's haste was until end of turn before) and
`withRestToHand` (Abstract Performance now puts the rest into the hand after the cast, as its Oracle orders, and casts
the card from exile, not "from the library"). Fixed in the session on the way, for every route on it: a face a casting
restriction forbids is no longer offered (Soulless Jailer); a spell that targets a spell is asked its target (it was cast
with none); an unkicked "choose any number if kicked" spell's one mode is encoded as the cast decodes it (the cast
failed); targets chosen before the payment step aren't checked again after "Pay" (`castTargetsChosenBeforePayment`,
CR 601.2g); a discovered Adventure or back face above the discover value isn't offered (CR 701.57a). A single legal
mode is chosen without asking, and the session log has no "chooses [mode]" line (hand casts don't log it either).
`LibraryFreeCastFaceChoice` is deleted. Left: split cards on these routes still go through `castCardWithoutPaying`, so
`LibraryCastModeChoice` and `PayFreeCastCostIncreaseEffect.LibraryCast` stay until family E; a discovered card whose
additional cost the session can't ask (tapping several permanents, Guardian of the Great Door) still goes through the
exile queue: the session needs a question for a cost that takes several objects; `EXILE_AND_MAY_CAST_WITHOUT_PAYING`
hands off to the exile queue's may-cast (family C).

Run 2c (2026-12-17): the casts made while searching a library moved onto the session: Panglacial Wurm
(`handleLibrarySearchCast`) and Sunimret's reverse miracle (`ReverseMiracleSupport`). `ResolutionCastFollowUp.whileSearching`
carries the search, which goes on once the cast is made (without the card) or isn't (as it was, the card back in its
place) through `LibraryChoiceHandlerService.continueSearchAfterCast`, instead of the resolution resuming.
`ResolutionCast.genericCost` became `price`, a mana cost: `forGeneric(n)` as before, and `forOwnAlternativeCost` for a
card's own alternative cost (the reverse miracle {B}), whose spell then has its alternative cost paid (`isAlternateCost`).
The Wurm's cast now has the payment step, so its caster may tap lands for mana before paying, as its rulings say; before,
it paid from the pool alone and a cast it couldn't pay threw. A cast that can't be made (Silence, Rule of Law, not
enough mana) now goes back to the search instead of rejecting the answer. A permanent's alternative cost is asked by the
session's own question. Deleted: `castCardFromLibraryWhileSearching` (three overloads),
`castCardFromLibraryForAlternateCostWhileSearching`, `payAlternateManaCostFromNonHandZone`,
`completeLibrarySearchCastAlternativeCostChoice` and `ChoiceContext.LibrarySearchCastAlternativeCostChoice`. Left: a
Panglacial Wurm the search could also find is found, not offered to cast (`castOnlyCardIds`), as before.

Run 3a (2026-12-17): family D, the single-card exile free casts (`ExileFreeCastSupport`: `castFromExile`, reached from
suspend, Epochrasite, Omen Machine, Invasion of Alara, Jeleva, Krang, Kaho and the other "cast it without paying" exile
effects, and `castAdmittedFace`), moved onto the session through `ExileFreeCastSupport.castThroughSession`: the faces
are those its effect admits (mana value limit, card predicate), the card not cast stays exiled or goes to its owner's
hand, and the follow-up's haste is now `ResolutionCastFollowUp.Haste`: until end of turn
(`spellsGrantedHasteOnEntry`), no duration (the old `withCreatureRiders` haste) or, for suspend, until its caster loses
control of the permanent (`setSuspendHasteOnEntry`, CR 702.62a). `CastSessionService.castDuringResolution` gained an
inline form (`inline` true) for a cast made inside a resolution that then goes on by itself, so the session doesn't
resume it a second time. A card not cast that stays in exile is now logged ("isn't cast. It stays in exile."), never
named when it is face down (CR 406.3). An offer from among several exiled cards now withdraws its round's other offers
as the spell becomes cast (`SpellCastFinalizer.becomesCast` calls `CastOfferRounds.cast`), so every route, the session
included, ends the round. Players see: a cost increase is asked as the payment step ("Pay" / "Don't cast it") instead of
a "may pay" prompt, a kicker as the session's kicker question, and mana abilities are activated at the payment step
only (CR 601.2g), not while the kicker is announced; a modal spell with only one mode that can have a legal target is
cast as that mode without asking. Still on the legacy path (`castThroughSession` returns false): a land card (suspend
plays it), a split card (family E), a modal double-faced card whose spell chooses its face as a mode (Valki through
Solstice Revelations or Beseech the Mirror), and a face with a cost the session doesn't ask: a cost that takes several
objects (tapping several creatures, exiling two graveyard cards, forage) or a kicker whose cost isn't only mana
(`SpellCastingService.sessionAsksEveryCastCost` now checks kickers too, `CastAnnouncer.asksKicker`). Family A's library
routes now send such cards to the legacy path as well (`sessionAsksEveryCastCostOfEveryFace`; Blood Tribute's tap
kicker, Soaring Stoneglider, Feed the Cycle). A face whose additional cost nothing can pay isn't offered (Beseech the
Mirror's mandatory sacrifice).

Run 3b (2026-12-17): family C, the free-cast queue (`ExileFreeCastQueueSupport.castNextFromQueue`: Brilliant
Ultimatum, Hazoret's Undying Fury, Eye of the Storm, Improvisation Capstone, the copy-and-cast effects,
`MayPlayExiledCardWithoutPayingManaCost` and the other "cast any number of them" exile effects), casts each queued card
through the session (`ExileFreeCastQueueSupport.castThroughSession`), free, as the faces the queue admits (an
Adventure or a back face alone, either face, `offerFaces`) within the shared mana value limit, each with a legal mode or
target. `ResolutionCastFollowUp.FREE_CAST_QUEUE_GOES_ON` makes the session go on with the queue's next card once the
cast is made or isn't (`continueAfterSessionCast`: spends the limit by the mana value of the face cast, marks a copy's
"if you do" rider for the queue's end, logs a card not cast with where the effect will put it). Players see: a cost
increase is asked as the payment step ("Pay" / "Don't cast it") after the modes and targets, and a kicker as the
session's question. Still on the queue's own cast: a land, a split card, a modal double-faced card whose face is a mode
of its spell, a copy of a permanent card or of a card with another face, a card whose X, kicker or cost way its offer
announced already (Soundwave, Sonic Spy's copy), a face with a cost the session doesn't ask, and a card with no face to
offer (skipped with its reason as before), so `beginOneCost`, the mode code and the queue's `pendingFreeCast*` fields
stay until those move. Fixed on the way: a run-3a test the family D list missed (Discover the Impossible: the Adventure
is on the stack as the hand pipeline puts it, the card its physical card; a face-down card not cast is logged as such)
and `ExileFreeCastQueueSupportTest`'s mock of `payingAnnouncedAlternativeCost` (run 2c), which now runs the payment.
Fixed in the session for every route on it: a permanent sacrificed for a session cast's cost has its competing death
replacements asked before it leaves (CR 616.1; `SpellCastingService.askCostSacrificesFirst` skipped every cast made
while something resolves, though the session makes the cast again once they are answered: a cascaded Bone Splinters
sacrificing Gravebane Zombie under Kalitas), and a kicked "choose any number instead" spell may choose no mode
(CR 107.1c; `ChooseOneEffect.encodeModeSelection` encodes it as 0, as the cast decodes it).

Run 4a (2026-12-17): the session gains a hand source, `CastSource.Hand(ownerId, cardId, resolution)`
(`CastSessionService.castFromHand`): the card leaves its hand as the cast begins and is put back at its position on a
stop or failure (`GameData.takeOutHandCastCard`, CR 601.2a, 734.1), and a card of another player's hand stays theirs.
Family F, Wild Evocation's and Omen Machine's "cast it without paying its mana cost if able" of a hand card
(`CastCardWithoutPayingManaCostIfAbleEffectHandler.castThroughSession`), casts free as any face whose additional costs
can be paid; not cast, the card stays in the hand ("<card> isn't cast. It stays in <player>'s hand."). Family B's
"you may cast a card from your hand without paying its mana cost" offer (`MayCastHandlerService.castHandOfferThroughSession`:
Kari Zev's Expertise and the other expertises, Mindclaw Shaman, Spellbook and the "up to N" rounds, the guessing offers
of Master of Predicaments) casts as the face it names, free or for its "{N}", its "if you don't" and "if you do" as the
follow-up, its round proposed before the cast and forgotten when the cast fails. Players see the payment step ("Pay" /
"Don't cast it") instead of the cost-increase may prompt. Still on the legacy hand cast: split cards, a spell exiled
instead of put into a graveyard, a face with a cost the session doesn't ask, a modal double-faced card whose face is a
mode of its spell, and F's cards with no face whose additional cost can be paid (Fling without a creature: logged as
before). Fixed on the way: Jund 'Em Out's random-copy test, flaky since run 3b (a copy of a targeted spell stays in
exile while its target is asked). B's other routes (graveyard, library top and revealed, miracle, madness, sideboard,
suspend cost, command zone, artifact for life, imprinted, Word of Command) are next.

Run 4b (2026-12-17): the session gains a graveyard source for resolution casts, `CastSource.GraveyardResolution(ownerId,
cardId, resolution)` (`CastSessionService.castFromGraveyard`; the card leaves and goes back as a permission cast's does,
`GameData.takeOutGraveyardCastCard`), `ResolutionCast.exiledInsteadOfGraveyard` ("if that spell would be put into a
graveyard, exile it instead", stamped on the spell) and the not-cast destination `IfNotCast.STAYS_IN_GRAVEYARD` ("<card>
isn't cast. It stays in <player>'s graveyard."). Family B's graveyard cast offers (`CastCardEffect` from a graveyard,
`MayCastHandlerService.castGraveyardCardThroughSession`: "you may cast target instant or sorcery card from a
graveyard" as Helmut Zemo, Torrential Gearhulk, Finale of Promise, Memory Plunder, Bilbo, Spectral Arcanist, Chandra,
Flame's Catalyst) cast as the faces the offer's filter admits whose additional costs can be paid, free, for "{N}" or for
the mana cost, with the offer's "if you do". Players see the session's questions: the payment step instead of the
"pay the mana" / cost-increase prompts, the sacrifice for an additional cost before the payment, the kicker question, and
a modal spell's only legal mode chosen silently. Still on the legacy graveyard cast: split cards, an offer that copies
the spell or lets mana be spent as though any type, a face with a cost the session doesn't ask, a modal double-faced card
whose face is a mode of its spell. Fixed on the way, for every cast: the hand pipeline priced a cast's total cost as if
from a hand (`getTotalCostChange` got no zone), so "spells you cast from anywhere other than your hand cost {1} less"
(Bilbo) missed a graveyard or exile cast's X check; and a zone restriction judged a card a cast had already taken out of
another player's graveyard as the caster's own (Shaman's Trance stopped Memory Plunder; `GameQueryService
.canCastSpellFromZone` now takes the zone's owner). The test harness keeps a cast's payment step asked while a test
activates a mana ability (`activateAbility` no longer forces priority then, CR 601.2g, 605.3a).

Run 4c (2026-12-17): B's "play target card from a graveyard without paying its mana cost" offers
(`MayCastHandlerService.castGraveyardPlayThroughSession`: Horde of Notions, Kaya's emblem from a graveyard, Flotsam //
Jetsam's cast from each opponent's graveyard) cast a spell through the session's graveyard source, free, exiled instead
when the offer says so, a card not cast staying in the graveyard; a land is still played by the legacy handler, and a
split card, a cost the session doesn't ask, a caster-modal modal double-faced card or an unpayable additional cost stay
on the legacy cast.

Run 4d (2026-12-17): B's library-top cast (`MayCastHandlerService.castLibraryTopThroughSession`, Ziatora's Envoy's
"cast a spell ... from the top of your library without paying its mana cost. If you don't, put that card into your hand")
casts through the session's library source, free; not cast, the card goes into its owner's hand ("<card> isn't cast. It
is put into <player>'s hand."). Players see the session's kicker question and payment step. A land is still played by
the offer, and a split card, a cost the session doesn't ask or a caster-modal modal double-faced card stay on the legacy
cast. The revealed-card cast (`castRevealedCardWithoutPaying`: Talent of the Telepath, ripple) holds its cards outside
every zone, which the session has no source for yet; it stays on the legacy cast for now.

Run 4e (2026-12-17): B's miracle cast (`MayCastHandlerService.castMiracleThroughSession`, CR 702.94a) casts the card
from its hand through the session for its miracle cost, its own alternative cost (`ResolutionCast
.forOwnAlternativeCost`); not cast, it stays in the hand. A miracle cost with {X} or an X reduction (Entreat the Angels)
stays on the legacy cast, which asks X: a session price casts with X 0. Players see the session's target step before
its payment, so a miracle that can't be paid is undone after its target is chosen (Thunderous Wrath without red mana).
The session has no step yet for dividing damage or counters among targets (CR 601.2d): a divided spell (Blessings of
Nature) is now refused by `SpellCastingService.sessionAsksEveryCastCost`, so every session route leaves it to its legacy
cast. A division step is needed before the legacy casts can go.

Run 4f (2026-12-17): B's madness cast (`MayCastHandlerService.castMadnessThroughSession`, CR 702.35a, 702.35b) casts the
exiled card through the session for its madness cost (`ResolutionCast.forMadnessCost`, stamping the spell as cast for
it); not cast, it is put into its owner's graveyard (`IfNotCast.GRAVEYARD`, "<card> isn't cast. It is put into its
owner's graveyard."). A madness cost with {X} or a life payment, convoke, a land, a split card, a cost the session
doesn't ask or a caster-modal modal double-faced card stays on the legacy cast. An unpayable madness cast is undone after
its target is chosen, as every session cast is. Fixed on the way, for every session cast: a spell whose only targets
are "up to N" and that has nothing to target is cast with none, unasked (Chilling Grasp); its empty target question
used to complete inside the stopped cast and fail it (`CastAnnouncer`, CR 601.2c).

Run 4g (2026-12-17): B's free casts from outside the game (`MayCastHandlerService.castOutsideGameCardThroughSession`:
Spawnsire of Ulamog's Eldrazi, "cast a card from your sideboard without paying its mana cost") cast a card from its
caster's own sideboard through the session's outside-game source; not cast, it stays outside the game
(`IfNotCast.STAYS_OUTSIDE_GAME`), and an offer of one card among several withdraws the others once its spell is cast
(offer rounds). A cast the resolving effect makes from outside the game needs no other permission now
(`SpellCastingService.checkOutsideGameCast`, CR 608.2g). Another player's sideboard (moved in run 6e), split cards, costs the session doesn't ask and caster-modal modal double-faced cards stay on the legacy
cast.

Run 4h (2026-12-17): B's suspend-cost cast (`MayCastHandlerService.castForSuspendCostThroughSession`, The Face of Boe's
"cast it by paying its suspend cost") casts from the hand through the session for that price
(`ResolutionCast.forManaCost`, an alternative cost the effect gives it, CR 118.9); not cast, it stays in the hand, and the
other offered cards are withdrawn once its spell is cast. A suspend cost with {X} stays on the legacy cast.

Family B after run 4h: the imprinted (hideaway) cast already goes through the session through the exile free cast
(run 3a). What is left of B needs the session to learn something first, each a run of its own before the legacy
route can go:
- **X for a price**: done for miracle and madness in run 6a, a suspend cost with {X} (Detritivore, through The Face of
  Boe) in run 6i; a miracle with an X reduction stays legacy;
- **division** (CR 601.2d): done in run 6b for a spell whose only targets are those it divides among; a division beside
  another target (Fiery Justice, Magma Opus), in a mode (Fire // Ice's Fire, Volcanic Wind) or cast for madness (Avacyn's
  Judgment, whose amount reads the madness payment) stays legacy; a kicked division (Fight with Fire) in run 6c;
- **life as a price**: done in run 6d for "cast an artifact from your hand or graveyard by paying life equal to its mana
  value" (Anrakyr the Traveller); a madness cost with a life payment in run 6h;
- **convoke on a priced cast**: a madness card with convoke;
- **a command-zone resolution source**: done in run 6f (`CastSource.Command`);
- **a source for cards held outside every zone**: done in run 6g (`CastSource.Revealed`: ripple, scrycast);
- **another player's sideboard** for the outside-game source: done in run 6e;
- **Word of Command**, whose target opponent plays the chosen card while Word of Command's controller controls them:
  done in run 6j.

Run 5a (2026-12-17): family E's session side. A split card's half is a mode of its spell, so the session asks it with
the modes (CR 709.3); `SpellFace` gains `FIRST_HALF` and `SECOND_HALF`, and a split card cast as `CARD` is both halves
fused. Each half is judged alone (`CastAnnouncer.splitHalfMayBeCast`: the effect's faces, zone restrictions and
prohibitions, CR 709.3a) and offered only with a legal set of targets, now judged by the selection's modes
(`ExileCastTargetSupport.hasLegalTargetSet(..., modeEncoding)`; before, a mode with two target groups such as Thrash
never had one); fuse only from its caster's own hand (CR 702.102a: the mode zone check reads the cast source). A half the
only legal one is cast without a question, as a single legal mode is. A spell with a mode that divides an amount among its
targets stays legacy (`sessionAsksEveryCastCost` looks into its modes; the session has no CR 601.2d step). F's hand cast,
D's exile casts and C's queue now cast split cards through the session, and Chandra / Vaan's judges each half; the other
`SplitCardCastSupport` callers (family A's library routes, B's routes, the paid exile and outside-game supports,
`ExileNormalCostCopySupport`, `CopyImprintedCardAndMayCastCopyHandler`, `HandFreeCastOfferSupport`) are next, before
`SplitCardCastSupport` can go. `PaidResolutionCastTest` had four tests left on the legacy payment question since the
hand and exile "by paying {N}" casts moved (runs 3a-4a); they now answer the session's payment step.

Run 5b (2026-12-17): the split-card routes that already had a session cast. Family A's library routes (the
`CAST_WITHOUT_PAYING` search, `handleCastWithoutPayingChoice`, discover, Abstract Performance's cast-one) and the
look-at-the-top offers name each half whose own mana value fits the bound (CR 709.3a). B's library-top cast, graveyard
plays and offers, miracle, madness, outside-the-game and suspend-cost casts try the session before the legacy split
cast and name the halves; fuse comes only from its caster's own hand, which the session decides (CR 702.102a). B's hand
offers name the halves `HandFreeCastOfferSupport` matched, within the offer's mana value bound. Knowledge Pool casts
every card through the exile free cast. A resolution cast offers only a half its caster could pay for, as the legacy
split cast did (`CastAnnouncer.resolutionHalfPayable`: the effect's price or the half's mana cost, or a permanent's
alternative cost, from the mana window with its cost modifier, CR 601.2f, 601.2h). A half that is the only legal one
is now cast without a question, so card tests that answered a one-option half question assert the cast instead. Still on `SplitCardCastSupport`: the revealed-card
cast and every legacy fallback the session refuses (the four routes with no session route then moved in run 6k), plus the offer helpers `modesMatching` (`HandFreeCastOfferSupport`,
`LibraryChoiceHandlerService.canCastSearchedFace`).

Run 6a (2026-12-17): X for a price. A resolution cast whose price includes {X} has its X announced and paid with the
price (CR 107.3b, 601.2b): the source checks allow it (`SpellCastingService.priceIncludesX`) and `announceCosts` asks X
against the price (`xPrice`). Every session X step is capped by the graveyard cards an "X target cards" spell could
return (`CastAnnouncer.xTargetCardCap`, as the legacy X choice did), and the session's target step leaves graveyard
targets whose number is chosen as the spell is cast to the cast's own graveyard choice, which asked them a second time
before (CR 601.2c). Miracle (Entreat the Angels, Bonfire of the Damned) and madness (Welcome to the Fold, From Under the
Floorboards) costs with {X} go through the session; the legacy `beginAlternateCastXChoice` keeps a miracle with an X
reduction, madness with life or convoke and the suspend cost with {X}. X that can only be 0 is no longer asked.

Run 6b (2026-12-17): division. A spell that divides damage, prevention or counters among its targets (CR 601.2d), when
those are its only targets (`CastAnnouncer.sessionDivision`), is asked them in the session's target step
(`announceDivision`): its targets in one question (`MultiPermanentChoiceContext.CastStepDivision`), at most one for each
part of the amount since each gets at least one, then how much each gets through the existing per-target question
(`ChoiceContext.CounterDistributionAssignment`, its `spellCast` now either cast kind); a single target gets the whole
amount, and an amount of 0, or no target for a division that may have none (CR 115.6), divides nothing. The cast is made
again with the division as `CastRequest.damageAssignments` (`CastSessionService.answerDivision`), which the pipeline
checks as it checks a hand cast's. `sessionAsksEveryCastCost` admits these spells, so every session route casts them
(Blessings of Nature's miracle among them); the madness cast keeps every dividing spell legacy. A kicker whose kicked
spell divides (Fight with Fire, Pollen Remedy) isn't refused by the gate yet, though the session's target step doesn't
announce the kicked division (the hand cast's request carries it): fixed in run 6c.

Run 6c (2026-12-17): a kicked division. The session reads a spell's division from its effects as cast, its kicker's
branch chosen (`EffectResolution.resolveEffects` with the request's kicker), so a free or priced cast of Fight with Fire
that pays its kicker is asked its 10 damage's targets and division, and one that doesn't its one target creature;
before, the kicked cast was asked a single target and its check refused it. The gate
(`SpellCastingService.sessionAsksEveryCastCost`) judges a face's division kicked and unkicked alike. Pollen Remedy's
land-sacrifice kicker still keeps it legacy (`CastAnnouncer.asksKicker`).

Run 6d (2026-12-17): life as a price. `ResolutionCast.forLifeEqualToManaValue` casts a card by paying life equal to
its mana value rather than its mana cost (CR 118.9), an alternative cost the effect gives it: the hand and graveyard
sources offer the permission life cost (`SpellCastingService.castAlternativeCosts`, `HandAlternativeCost.Source
.PERMISSION_LIFE`, which `CastingCostService.alternativeCostSelection` now also allows from a hand for such a cast),
`castDuringResolution` names it as the one cost the cast pays, and its X is 0 (CR 107.3b). The pipeline pays the life
with the cost increases in mana (CR 601.2f) and asks the Lich's Duel Mastery questions before it, as for any named life
alternative. Anrakyr the Traveller's offer casts from the hand or the graveyard through the session
(`MayCastHandlerService.castForLifeThroughSession`; not cast, the card stays where it was); a card with a cost the
session doesn't ask or unpayable additional costs stays on the legacy cast.

Run 6e (2026-12-17): another player's sideboard. `CastSource.OutsideGame` gains the sideboard's owner (`ownerId`, null
for the caster's own; `sideboardOwner`), which the cast reads the card from and takes it out of, and
`CastSessionService.castFromSideboard` casts from it. Command the Chaff ("target opponent's sideboard") and Wormhole
Warp (the exiled creature's controller's) cast through the session, and one not cast stays in that sideboard. A card cast
from an opponent's sideboard is its caster's (decided 2026-12-17): CR 108.3 makes a card brought into the game from
outside it "the player who brought it into the game"'s, the rulings say nothing more, and every route records it
(`GameData.bringIntoGame`, the spell's `StackEntry.ownerIdOverride` set to the caster), so it goes to its caster's
graveyard and a permanent it becomes is theirs. The legacy free cast with a target no longer marks an opponent's library
card as cast from outside the game, nor puts it into their sideboard when its target is gone.

Run 6f (2026-12-17): a command-zone resolution source. `CastSource.Command` casts its caster's commander from the
command zone while an effect resolves (CR 608.2g): `castFromSource` sets `commandCastPlayerId` and `commandCastCardId`
around the cast, so it is cast as a commander cast, the commander tax added to its total cost and counted when it is
cast (CR 903.8), and the card stays in the command zone until the cast is made; the request points at its position there
(`atCommandZoneIndex`). The commander cast's own checks (timing, "can't cast") give way to the resolution cast's
(`checkZoneResolutionCast`). Geode Golem's offer casts through `CastSessionService.castFromCommandZone`
(`MayCastHandlerService.castCommanderThroughSession`); not cast, the commander stays in the command zone
(`IfNotCast.STAYS_IN_COMMAND_ZONE`), and once it is cast the other commanders' offers are withdrawn.

Run 6g (2026-12-17): a source for cards held outside every zone. `CastSource.Revealed` carries a card revealed from its
owner's library and held aside (ripple, scrycast); the cast reads it from the cast slot and is made from that library,
the spell staying its owner's. The follow-up carries the revealed cards held with it
(`ResolutionCastFollowUp.withHeldCards`): once the cast is made or isn't, those not cast go to the bottom of the library
in an order their owner chooses, held with a ripple offer still to answer so that every revealed card not cast goes
there together (`RippleFreeCastSupport.bottomOrHold`, CR 702.60a), or into the graveyard (scrycast's Biting Remark, as
before). `MayCastHandlerService.castRevealedThroughSession` casts through `CastSessionService.castRevealed`, inline as
both callers go on by themselves. A ripple cast that failed with another offer still open used to put its card into the
graveyard; it now waits for the bottom with the rest.

Run 6h (2026-12-17): a madness cost with a life payment. `ResolutionCast.priceLife` is the life a resolution cast's
price includes besides its mana (`forMadnessCost(manaCost, life)`): the cast checks its caster can pay it before
anything is paid (CR 119.4), counts it with the cast's other life payments so the Lich's Duel Mastery questions come
first (`sourceLifePayments`), and pays it with the source's permission costs (`paySourcePermissionCosts`, CR 702.35b,
601.2h). Shadowgrange Archfiend's "Madness—{2}{B}, Pay 8 life" now casts through the session; without 8 life it isn't
cast and goes to the graveyard.

Run 6i (2026-12-17): a suspend cost with {X}. The Face of Boe's cast for a suspend cost with {X} (Detritivore's
{X}{3}{R}, Benalish Commander's {X}{W}{W}) goes through the session like any other suspend cost: X is announced against
that price and paid with it (CR 107.3a), as for a miracle or madness cost with {X}. Suspend X's "X can't be 0" binds that X too
(decided 2026-12-17: the sentence limits the cost it is printed with, and The Face of Boe pays that cost; neither the
rules nor the rulings say otherwise): `ResolutionCast.priceMinimumX` is 1 for a suspend X cost, and the legacy X choice
(`AlternateCastXValueChoice.minValue`) asks from 1 as well.

Run 6j (2026-12-17): Word of Command. "Look at target opponent's hand and choose a card from it. You control that
player until Word of Command finishes resolving. The player plays that card if able. While doing so, the player can
activate mana abilities only if they're from lands that player controls and only if mana they produce is spent to
activate other mana abilities of lands the player controls and/or to play that card." (CR 724.2, 724.3.)
- The chosen card other than a land is cast by the controlled player from their hand through the session
  (`castSessionService.castFromHand`, faces `asTheCard`, not cast: it stays in the hand), every step asked of that
  player and answered by Word of Command's controller through the player control. The park, the lifted timing, the end
  of control as the spell is cast and the land play stay as they were.
- "Plays that card if able" (the rulings: "You must order your opponent to play the chosen card if it is possible to do
  so"): `ResolutionCast.castIfAble()` sets `mustCast`, and the session's payment step then offers no "Don't cast it"
  while the player's mana window could pay for the card (`CastAnnouncer.askPayment`). The mana window of the player
  playing Word of Command's card is their lands' mana (`PotentialManaService.buildLandManaPool`, through
  `buildManaWindowPool`), so a kicker is offered and an X allowed only as far as those lands could pay them: a choice
  can't make the card unplayable. The offer's "can't decline" check used the non-creature pool, which counted an
  artifact's mana (a Mox); it now uses the lands' pool.
- At the payment step the player may tap only lands they control, for mana the card's mana cost, its kicker once kicked
  and its announced X can still use (`GameService.requireWordOfCommandLandManaSource`); like the offer's check it
  ignores cost changes.
- A cast that can't be made (no legal target, no mana) leaves the card in the hand, and Word of Command finishes
  resolving (`CastSessionService.castFailed` ends its play).
- Deleted: Word of Command's targeted-card branch (`PermanentChoiceSpellHandlerService.handleWordOfCommandSpellTarget`)
  and its split-card origin (`SplitCardCast.WordOfCommandCast`, `SplitCardCastSupport.playFromHand`). A cast made during
  Word of Command's resolution now asks its graveyard targets before its costs, as any session cast does.

Run 6k (2026-12-17): the last four resolution casts with no session route move onto it, each keeping its legacy cast
only for a card the session doesn't cast (`SpellCastingService.sessionCasts`: a cost it doesn't ask, a modal
double-faced card whose face is a mode).
- Your Wish Is My Command's paid sideboard cast (`OutsideGameNormalCostCastSupport.castThroughSession`): the faces that
  are an instant or sorcery spell, so an adventurer card is cast as its instant or sorcery Adventure (CR 716.3a; the
  legacy cast now refuses a face that isn't one). Its offer round is proposed before the cast (`CastOfferRounds`), so a
  failed cast leaves the other offers open. The permission's additional mode widens the modal's maximum by one
  (`SpellCastingService.withAdditionalMode`), read through `CastAnnouncer.modalAsCast` by the mode step (the printed
  modal still judges each mode's legality) and the target step; a split card's halves are no modes of it (CR 709.3), in
  the pipeline too.
- The reduced and normal-cost exile casts (`ExileReducedCastSupport.castThroughSession`: Uvilda's refine counter,
  Chiss-Goria, Kylox's Voltstrider, Improvisation Capstone's paid cast, the paid library and exile cast offers): the
  nonland faces the spell filter admits that may be cast from exile, the reduction installed as the card's
  `ExilePlayCostModifier` (cleared if not cast). The X step now asks X for any reduced cost, and its maximum counts a
  cost change kept for the physical card on an Adventure face too (`CastAnnouncer.maxX`; it missed Horn of Valhalla's
  reduction). A face or X an earlier legacy prompt chose still resumes on the legacy cast.
- The copies cast from exile (`ExileNormalCostCopySupport.castCopyThroughSession`: teach, Garth One-Eye;
  `CopyImprintedCardAndMayCastCopyHandler`'s copies of named cards, Kaervek the Punisher, Narset, Enlightened Exile,
  Demilich, Soundwave, Sonic Spy): `ResolutionCast.copy`, for the effect's mana cost, "{0}" without paying its mana
  cost, or its own; the effect's "if you do" through `ResolutionCastFollowUp.afterCast`; a copy with no face to cast
  ceases to exist (CR 707.10a). The kicker is the session's question, its targets `CastStepTargets`.
- A split half is judged payable by life equal to its mana value too, when the effect or an exile permission lets it
  pay that (`CastAnnouncer.resolutionHalfPayable`; Bismuth Mindrender's exiled split card had no half to offer).
- Card tests that answered the legacy questions now answer the session's (Soundwave's kicker, a single payable split
  half cast without a question, Kaervek's Toil // Trouble copy with only Toil payable, the X prompt instead of a
  one-option half choice); Your Wish Is My Command's tests got their missing display names.

Run 6l (2026-12-18): the split cards the session refused. Only Fire // Ice and Start // Fire were left (their Fire
divides 2 damage among one or two targets, CR 601.2d); every other split card's halves already went through the session.
- A division in the one mode a modal spell chooses (`CastAnnouncer.choosesOneMode`: no kicker, condition, optional cost,
  budget or X lets it choose more) is announced by the session's division step (`sessionAnnouncesEveryDivision`), its
  targets judged by the mode the request's X selects (`announceDivision`'s `targetsXValue`; it read Start // Fire's Fire
  as Start). A division in a mode a spell may choose with another, or outside the modes, stays legacy.
- `ValidTargetService`: a chosen mode's target group declared without a filter (Fire's "any target") now offers the
  players its effect can target; it offered none, so the session found no legal mode for Fire.
- As many division targets as the amount each get one unasked, the only division (CR 601.2d).
- An alternative cost chosen for a modal spell (Jodah's WUBRG) kept X 0 for the request, which for a modal spell is its
  mode selection: Ice was cast as Fire. `requestWithoutX` now keeps a modal spell's selection.
- The routes that refused split cards for reasons of their own now go through the session, and family E is gone:
  `SplitCardCastSupport` (949 lines), `SplitCardCast`, its choice and target contexts, `PayFreeCastCostIncreaseEffect
  .SplitCast` and `GameData.SplitCastPaymentReplay` are deleted. Only the session casts a split card
  (`SpellCastingService.sessionCasts` is true for every one); `SplitCards` keeps what a split card is as a spell
  (`isSplitCard`, `castableHalves`, `isFusedMode`, `splitModal`) and `ExileFreeCastQueueSupport.splitModesMatching`
  the halves a "spell with" offer admits. A route whose offer leaves a split card no half logs it and leaves the card.
  - Library-top offers map every `LookDestination` onto the session; exile is the new `IfNotCast.EXILED` (only Ziatora's
    Envoy uses the offer, into the hand).
  - A graveyard cast's "copy each of those spells N times" is `ResolutionCastFollowUp.withCopies`, made by `castMade`
    through `CopySupport.copyGraveyardCastSpell` (held back as before); its "spend mana as though it were mana of any
    type" is `ResolutionCast.spendingManaAsAnyType` (CR 609.4b): `checkZoneResolutionCast` lets the cast spend so,
    `exileManaSpending` pays {C} with any type, and the announcer's payability and X judge with it.
  - A hand offer's "exile it instead" goes to the session (`exilingInsteadOfGraveyard`).
  - The graveyard play and miracle routes judge additional costs per face, so a split card's halves are judged alone.
  - `MayCastHandlerServiceTest` cases that reached the legacy hand and graveyard casts through "exile it instead",
    copies or any-type mana now reach them with a cost the session doesn't ask (`leaveToTheLegacyCast`).
  - The announcer's kicker payability judges with the cast's any-type spending too (Quistis Trepe kicks Inscription
    of Ruin with blue mana, now through the session's kicker question). Invoke Calamity's later split card with only
    Tear affordable is cast as Tear unasked; Finale of Promise's casts log as session casts.
- Card tests that answered the legacy half and target questions for Fire now answer the session's division; Start //
  Fire's tests got display names and a resolution cast through Invoke Calamity.

Run 6m (2026-12-18): the session asks five more additional costs, so cards with them leave the legacy casts on every
route that gates on `SpellCastingService.sessionCasts` (`sessionAsksCastCost`).
- Spree and tiered costs (21 and 6 cards): the mode step already offered only modes whose own cost could be paid, and the
  pipeline pays the mode mana on a free cast too, so only the gate held them back (CR 702.172a, 702.183a).
- Costs paid any number of times or once in mana (`RepeatableAdditionalManaCost` without graveyard or hand cards and not
  `additionalCostPerExtraTarget`: multikicker, replicate, the Battlemages' and Urborg Lhurgoyf's "[A] and/or [B]"
  kickers, offspring): a new `CastStep.REPEATS` after the kicker, each payment option asked in turn
  (`CastAnnouncer.repeatQuestion` / `nextRepeat`), bounded by the mana window beside the price, kicker and earlier
  options; a spell targeting exactly X (Primitive Justice) gets X = payments + 1, capped by its legal targets. The
  target step now checks an exactly-X spell's targets against X (`legalTargetCount`); it read the group's sanity cap.
- The card revealed from hand (`CastStep.REVEAL`, `announceReveal`): Scaleguard Sentinels and the other optional
  Dragon reveals are offered "Don't reveal a card"; Living Destiny's mandatory reveal names a single card name unasked.
  A cascaded Scaleguard Sentinels is now offered its reveal (`ScaleguardSentinelsTest`).
- Delve (`CastStep.DELVE`, `announceDelve`, after the targets, CR 702.66b): a `MultiGraveyardChoice` up to
  `maximumDelveReduction` and at least what the mana window can't pay; the answer waits in
  `GraveyardTargetOperationState.castDelve` (deep-copied) and `CastSessionService.answerDelve` names graveyard indices
  as the cast pays them, the cast card out of its graveyard. The AI delves its least valuable cards.
- `unnamedSourceCastCost` now also asks a single sacrifice, discard or behold beside the costs above.
- Still legacy: repeatable costs that exile or discard per payment (squad-like `graveyardExile`, `withDiscard`) or buy
  a target per payment (Strength of the Tajuru, Comet Storm), and every cost that takes several objects (tap several,
  exile several graveyard cards, collect evidence, casualty, teamwork, discard X, put counters, return to hand), pay
  life, and kickers with {X} or a non-mana cost. A cost a permanent grants (a granted delve or replicate) is asked only
  when the card's own costs let the session cast it.
- Pre-existing, left alone: the hand pipeline's "X must be 1 + payments" check for Primitive Justice compares a group's
  `getMinTargets()` to `getMaxTargets()`, which differ for an exactly-X group, so it never fires (`isExactlyXScaled`
  is the right test).

Run 6n (2026-12-18), in stages A1–E2a, each by a subagent: the session asks every cost, so no route has a legacy cast.
- A1, `CastStep.COSTS` (after the targets, CR 601.2b, 601.2h): each unnamed additional cost part's permanents in key
  order through `MultiPermanentChoiceContext.CastStepCosts` (`CastSessionService.answerCosts`,
  `AdditionalSpellCostService.costPermanentCandidates`): sacrifices of every form, taps, returns, counters, exiles;
  life costs (X bounded by life, CR 119.4), random and whole-hand discards, a forgone land play; "[A] or [B]" costs with
  life, mana or permanent sides (mana sides judged against the mana window). A face whose mandatory cost can't be paid
  isn't offered (CR 118.3).
- A2: cards. `GraveyardTargetOperationState.castDelve` became `CastCostCards(cast, key, step, zone)` for graveyard and
  hand cards (`answerCostCards`): graveyard exiles of every form, collect evidence with its total (CR 701.59a/b),
  discard N and X, the Marches' hand exile with delve's look-ahead, forage (CR 701.61a), squad's cards.
- A3: casualty (CR 702.153a), teamwork with its total power, behold incl. a chosen creature type (CR 701.4a), waterbend
  (CR 701.67a/b), Caller of the Hunt's type, Close Encounter, Monstrous Emergence, Processor Assault; a cost that
  chooses every mode when paid is the modes step's `PAY_FOR_ALL_MODES` (Pyrrhic Strike, the teamwork modal cards).
- B: entwine is a modes-step answer offered when payable beside the cast (CR 702.42a); escalate caps the modes by the
  payments the caster could make (CR 702.120a), Collective Brutality's discards and Collective Effort's taps asked in
  COSTS. Fixed: a cascaded Collective Defiance lost its extra mode (`nextMode` read a null cast source).
- C: every kicker: non-mana parts asked in COSTS and offered only when payable, {X} kickers announce X (CR 702.33a,
  107.3a); multikicker that buys targets caps payments by targets (Comet Storm, Strength of the Tajuru). Fixed in the
  hand pipeline: a free-cast instant or sorcery with a per-target multikicker paid nothing for it (CR 118.9d). Magma
  Burst's first target became a target group. The AI declines kickers that sacrifice, return, discard or forage.
- D: modal double-faced cards are cast by face (`CastAnnouncer.selectsFace`, CR 712.8b, 712.8c, a land face never,
  CR 305.9); the division step announces a division beside other targets first (Fiery Justice, Magma Opus), in a
  condition or a two-branch replacement (Sundering Stroke, Mythos of Vadrok, Shatterskull Smashing), with exactly X
  targets (Meteor Swarm), and a madness cast's division. Fixed: a discard paid during a cast asked a "you may" another
  offer had queued (`LibraryTriggers.discarded`).
- E1: the exile queue always casts through the session (a permanent-card copy as a copy, CR 707.12; a card no face of
  which may be cast is skipped with the reason logged); Paradigm's copy casts through the copy support; the may-cast
  routes offer each castable MDFC face; the AI taps mana and answers the payment step "Pay" (`AiDecisionEngine
  .answerCastPayment`; the hard AI only for a spell worth casting; it always declined before, a regression since run
  2b). Fixed: a queued card reserved its own mana value against the queue's limit.
- E2a: a convoke step (`CastStep.CONVOKE`, CR 702.51a, Markov Baron's madness) and a price X reduction
  (`ResolutionCast.priceXReduction`, Aminatou's miracle); then every legacy cast branch of the routes was deleted
  (MayCastHandlerService, LibraryChoiceHandlerService, the exile queue's own cast, ExileFreeCastSupport,
  CastCardWithoutPayingManaCostIfAbleEffectHandler, ExileReducedCastSupport, OutsideGameNormalCostCastSupport,
  ExileNormalCostCopySupport, CopyImprintedCardAndMayCastCopyHandler, ParadigmCastSupport,
  PermanentChoiceSpellHandlerService's cast-target resumes) with the interactions, contexts and `PayFreeCastCostIncrease`
  origins only they used (`AlternateCastXValueChoice`, `MayPayModeManaForFreeCastEffect`, nine mode/face choice
  contexts, three cast-target contexts, `pausedGraveyardCasts`). A card the session still can't cast (only
  `PayLifeCost.halfLife()`, used by no card's additional cost) is left uncast with a log line.
- Kept: a defeated Siege's transformed cast (`ExileFreeCastSupport.castSelectedFace` and its resumes; `SpellFace` has no
  transformed face). Left for E2b: `FreeCastTargetSupport`, `ExileCastTargetSupport` (the session uses parts of both),
  `FreeCastCostAnnouncementSupport`, `FreeCastCostIncreaseSupport`, `PayFreeCastCostIncreaseHandler`, the `freeCast*`
  fields (`resolutionCastAlternativeCostIds` is no longer written; `pendingFreeCastAdventureIds` and
  `pendingFreeCastFrontFaceIds` lost their writer) and merging the prohibitions into `canCastDuringResolution`.
- Approximations noted by the stages: convoke's and waterbend's fewest taps ignore delve and later reductions (the
  handler validates the real payment); spree and tiered mode mana isn't in `totalPayable` (the payment step catches a
  shortfall); the simulator answers "Pay" without tapping; the granted discard / collect evidence alternative cost path
  in the hand pipeline may drop per-target mana for an X spell as the free cast did.

Family A is too big for one run. Its order: **2a** the session prerequisites: done (payment step, price, kicker on free
casts, `CastSource.Library`, kicker before modes, cost way). **2b** a follow-up that carries family A's riders (the "if
you don't" destination: library top, bottom, shuffled in, stays exiled, hand; haste; sacrifice at the end step; discover
triggers), built with the routes that need them, and move the four `LibraryChoiceHandlerService.castCardWithoutPaying` entries onto the session (the
`CAST_WITHOUT_PAYING` search destination; `handleCastWithoutPayingChoice`, reached from Strago and Relm, the
look-at-the-top effects, `CastCardEffectHandler.offerCastFromLibrary` with its "by paying {N}" and cascade's library
casts; discover; Abstract Performance's cast-one choice) and delete `LibraryCastModeChoice`,
`PayFreeCastCostIncreaseEffect.LibraryCast` and `LibraryFreeCastFaceChoice`: done but for split cards (see run 2b).
**2c** `castCardFromLibraryWhileSearching`
(Panglacial Wurm, Sunimret through `ReverseMiracleSupport`): done (see run 2c).

`freeCastKickedIds` and `freeCastModeManaPaidIds` are shared by A–D and F; `resolutionCastAlternativeCostIds` is also
read by the pipeline. The shared supports are `FreeCastTargetSupport` (259 lines), `ExileCastTargetSupport` (271),
`FreeCastCostAnnouncementSupport` (904) and `FreeCastCostIncreaseSupport` (420); about 12.6k lines in all.

**Why it matters.** A resolution cast can do less than a hand cast, and each route refuses different things.
- Only the hand pipeline knew `RevealCardFromHandCost`: a cascaded or otherwise free-cast Scaleguard Sentinels (Orator
  of Ojutai, Silumgar's Scorn, Foul-Tongue Invocation) was never offered its optional reveal (fixed in run 6m: the
  session asks it). Any other cost type outside the exile queue's whitelist is still refused as uncastable.
- `castCardFromLibraryWhileSearching` threw "additional cast cost is not supported" and stacked the spell with no
  targets (fixed in run 2c: the search casts go through the session).
- Each route asks a different set of cast prohibitions: `resolutionCastProhibited`, `freeCastRefusal`,
  `canCastDuringResolution`, `canCastRevealedFromHandWithoutPaying`.
- A new cast option has to be added to the client and to five engine copies.

**Proposed direction.** A cast session in the engine walks CR 601.2 for every cast: the card moves to the stack
(601.2a); face or split half; modes, alternative and additional costs, X, hybrid and Phyrexian choices (601.2b);
targets (601.2c); division (601.2d); the legality check (601.2e); the total cost (601.2f); the mana-ability window
(601.2g); payment (601.2h); then `SpellCastFinalizer.becomesCast` (601.2i). Each step offers only legal choices, looking
ahead so that no choice leads to a dead end, and a cancelled or illegal cast is reversed (CR 734.1, the existing
put-back code).
- A step the `CastRequest` already answers is validated and passed, a step it leaves open becomes a prompt. Tests
  (about 64.8k cast calls), the AI and today's client keep sending fully announced requests and change nothing.
- `ResolutionCast` gains a price (free, its mana cost, generic {N}, "if able") and `LibraryTop`, `Graveyard`, the hand
  and the command zone gain a resolution; a card picked mid-search gets `CastSource.Library(ownerId, cardId)`. A "you
  may" cast offers a decline, an "if able" cast doesn't while a legal cast exists.
- Pauses the pipeline already has (`SpellCastReplay`) and the legacy paused-cast records become session state.

Order, one run each: the session skeleton, proven by moving the existing pipeline resolution casts onto it (`ExileResolutionCastSupport`
first); A (library and
cascade); C + D (D done in run 3a, C in run 3b, each with legacy leftovers); B + F (F and B's hand offers in run 4a, B's graveyard offers in run 4b, its graveyard plays in run 4c, its library-top cast in run 4d, its miracle cast in run 4e, its madness cast in run 4f, its outside-the-game casts in run 4g, its suspend-cost cast in run 4h, X for a price in run 6a, division in runs 6b and 6c, life as a price in run 6d, another player's sideboard in run 6e, the command zone in run 6f, revealed cards in run 6g, madness with life in run 6h, suspend X in run 6i, Word of Command in run 6j, spree, tiered, repeatable mana, reveal and delve costs in run 6m, every other cost, kicker, MDFC face and division and the deletion of the routes' legacy casts in run 6n); E (the session side and F, D, C in run 5a, A and B in run 5b, the routes without a session cast later); then delete `FreeCastTargetSupport`, `ExileCastTargetSupport`,
`FreeCastCostAnnouncementSupport`, `FreeCastCostIncreaseSupport`, the duplicated mode code and the `freeCast*` fields,
collapse the prohibitions into `canCastDuringResolution`, and rewrite the free-cast entries of `casting-stack.md`.
Estimated net deletion 6–9k lines. Players see the same prompts as today; no wire or frontend change (that is 73a, 73b).

**Prompt to start it:**

```
Do refactors-to-do.md entry 73, the next unfinished step of its order. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
agent-docs/architecture/casting-stack.md and resolution.md, and the entry's inventory. First run: design the cast
session (where it lives, its state on GameData and the simulation copy, how a pre-answered CastRequest step is
validated and skipped, how an open step prompts, how cancel reverses per CR 734.1) and show it to me before writing
code; then build it and move ExileResolutionCastSupport onto it. Later runs: migrate one handler family per run, writing
first a failing test for each cost, mode or target shape the old route refused (cascade into Scaleguard Sentinels, a
paid search cast with an additional cost and a target, a cascaded modal spell), and delete the support code and fields
that family alone used. Keep the entry's inventory up to date. Run only the touched test classes by FQCN. Don't commit.
```

---

## 73a. The wire protocol has no way to start a cast and answer its steps

**Status:** open (after 73) · **Found:** 2026-12-16, server-driven cast flow, stage 2

**Problem.** The only way a client casts is one fully announced `PlayCardRequest`, handled by
`PlayCardRequestDispatchService`. Once entry 73's cast session can prompt for any open step, there is still no message
to begin a cast with nothing announced, no generic cast-step prompt the client can render, and no message to cancel a
cast in progress.

**Why it matters.** Without it the session's prompts reach only resolution casts, and the client keeps building hand
casts itself (entry 73b cannot start).

**Proposed direction.** Add a "begin cast" message naming the card and the zone or permission it is cast from, cast-step
prompts (face, half, modes, cost announcements, X, targets, division, payment) carrying their legal options and the
spell's current stack view, and a "cancel cast" message that the session reverses (CR 734.1). The full
`PlayCardRequest` stays as the pre-announced form for the AI and tests. Prompt texts are `GameText`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 73a: the wire messages for a server-driven cast. Entry 73's cast session must be done.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md. Propose the message records
(begin cast, cast-step prompts with legal options, cancel cast), how GameMessageHandler and GameService route them, and
how reconnection resends an open cast step; show me before writing code. Then implement them with service tests, keeping
PlayCardRequest working unchanged. Run only the touched test classes by FQCN. Don't commit.
```

---

## 73b. The client builds whole casts instead of answering the engine's cast steps

**Status:** open (after 73a) · **Found:** 2026-12-16, server-driven cast flow, stage 3

**Problem.** `targeting-choice.service.ts` (5,288 lines, spec 3,026) assembles every hand, graveyard, exile, library-top
and command-zone cast in the browser from server-supplied hints (valid targets, modal options, alternative costs, cost
parts) and sends one `PlayCardRequest`. Resolution casts are asked by the engine instead, so the same spell is cast
through two different UIs.

**Why it matters.** Players get a different flow for a cascaded spell than for the same spell from hand, the client has
to mirror engine legality, and every new cast option is built twice.

**Proposed direction.** Every cast starts with entry 73a's "begin cast" and renders the session's step prompts: legal
choices highlighted, a cancel button, the spell shown on the stack from the first step (CR 601.2a). Resolution casts
use the same component with a decline button when the cast is optional. Delete the client-side cast assembly once all
zones are switched.

**Prompt to start it:**

```
Do refactors-to-do.md entry 73b: switch the frontend to the server-driven cast flow. Entries 73 and 73a must be done.
Read AGENTS.md and agent-docs/ARCHITECTURE.md (frontend notes). Map what targeting-choice.service.ts does per cast zone
and which of it the cast-step prompts replace; show me the plan. Then build the cast-step UI (legal choices, cancel,
decline for optional resolution casts), switch one zone at a time starting with the hand, and delete the client-side
assembly each switched zone no longer needs, keeping the spec green. Don't commit.
```

---

## 73c. The AI can only cast by sending a fully announced request

**Status:** open (after 73a, optional) · **Found:** 2026-12-16, server-driven cast flow, stage 4

**Problem.** The AI builds whole `PlayCardRequest`s and checks afterwards whether the cast happened (entry 79). Once
entry 73's session prompts for each open step with its legal options, an agent can cast by answering steps instead.

**Why it matters.** A step-by-step decision with a legal-option list is the action space a learning agent (MCTS or a
reinforcement-learning policy) needs: no combinatorial cast actions and no illegal proposals to learn away. Pre-filling
requests keeps a second view of cast legality in the AI. Today the AI and `GameSimulator` answer the session's payment
step (`CastStep.PAYMENT`, entry 73 run 2a) "Don't cast it", since they don't activate mana abilities there: a
resolution cast its mana pool can't already pay is never made by the AI.

**Proposed direction.** Give the AI a cast-step answering interface over the session's prompts, used by MCTS and a
future learning agent; the rule-based AIs may keep pre-filling requests. Coordinate with entries 77 (`legalCasts()`) and
79 (one cost planner) so the step answers and the planner share candidates.

**Prompt to start it:**

```
Do refactors-to-do.md entry 73c: let the AI cast by answering cast-session steps. Entries 73 and 73a must be done; read
entries 77 and 79 first. Read AGENTS.md and agent-docs/ARCHITECTURE.md (magical-vibes-ai notes). Propose the
cast-step decision interface for MCTS (and later a learning agent) and how it shares candidates with AiCostPlanner;
show me before writing code. Then move GameSimulator's casting onto it, checking with an MCTS test that it never
proposes an illegal cast. Run only the touched AI test classes by FQCN. Don't commit.
```

---

## 74. Each cost type is paid by four separate dispatchers

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (casting)

**Problem.** Paying a cost is a switch on the cost's type in four places that grew independently. Measured `instanceof`
sites and the distinct cost types each handles:

| Dispatcher | Sites | Cost types |
|---|---|---|
| `SpellCastingService` | 94 | 28 |
| `AdditionalSpellCostService` | 68 | 32 |
| `AbilityActivationService` | 64 | 27 |
| `ResolutionCostPaymentService` | 118 | 38 |
| `ExileFreeCastQueueSupport` | 30 | 12 |

`SacrificePermanentCost` alone is matched at 46 sites in 17 files. `payDiscardHandCost`, `payRandomDiscardCost`,
`payDiscardCost`, `payCollectEvidenceCost` and `payPutOpponentOwnedExiledCardIntoGraveyardCost` each exist in both
`SpellCastingService` and `AbilityActivationService`. A strategy shape already exists in `ability/cost/*CostHandler`
(`PermanentChoiceCostHandler` is 2.7k lines), but only activation uses it.

**Why it matters.** The copies drift. "Discard your hand" as a spell cost is paid inside `beginDiscardEvent` /
`finishDiscardEvent`, so it is one discard of several cards. As an ability cost (`AbilityActivationService.payDiscardHandCost`,
`payRandomDiscardCost`) it discards card by card with no discard event (`service/ability` has no `beginDiscardEvent`), so a
"whenever you discard one or more cards" ability can trigger once per card. That comes from reading the code and has not
been reproduced. A new cost type has to be taught to up to five dispatchers.

**Proposed direction.** One `CostHandler<C extends CostEffect>` per cost type with `canPay`, `candidates`, `choose` and
`pay(payer, source, CostRef, objects)`, with the event batching inside `pay`. Spell casts, activations, resolution costs
and free casts look handlers up in a registry; the context decides only when to pay and how triggers are deferred. It
pairs with entry 75 (activations adopt `CostRef` payments). Estimated 3–5k lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 74: one payment handler per cost type, shared by spell casts, activations, resolution costs
and free casts. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/casting-stack.md and
agent-docs/COST_MODIFICATION_HANDLERS.md. Tabulate, per cost record type, which of SpellCastingService,
AdditionalSpellCostService, AbilityActivationService, ResolutionCostPaymentService and ExileFreeCastQueueSupport handle it
and how their behaviour differs (event batching, triggers, logging, choices). Propose the CostHandler interface and
registry, building on ability/cost/*CostHandler, and show me before migrating. First write a failing test: an activated
ability with "Discard your hand" as a cost, with a "whenever you discard one or more cards" watcher, triggers once. Then
migrate cost types in batches, most-duplicated first. Run only the touched test classes by FQCN. Don't commit.
```

---

## 75. Activated abilities have a separate activation route per zone

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (casting)

**Problem.** `AbilityActivationService` (10.4k lines) activates from each zone by its own route: battlefield
(`activateAbilityInternalImpl`, about 1,490 lines), graveyard (`activateGraveyardAbilityImpl` +
`completeGraveyardAbilityActivation`), hand, exile, stack, emblem and command zone. The battlefield impl takes 19
positional parameters, one per cost shape (`discardCardIndex`, `exileGraveyardCardIndex`, `exileXGraveyardCardIndices`,
`revealedHandCardIds`, …). `activateAbilityInternal` has 8 overloads, `completeActivationAndRecord` 8 and
`ActivatedAbilityExecutionService.completeActivationAfterCosts` 9. Activations don't use the keyed cost payments
(`CostKey`/`CostRef`/`CostPayment`) that the spell side adopted: there are 0 references in `AbilityActivationService`,
`ActivatedAbilityExecutionService` and `ExileFreeCastQueueSupport`. Scavenge is detected by
`getDescription().startsWith("Scavenge ")`.

**Why it matters.** Each zone runs a different subset of the CR 602.2 validators. `validateActivationLimitPerTurn`,
`validateActivationLimitPerGame` and `recordAbilityActivationUse` run only on the battlefield route. Graveyard, exile and
stack abilities carry `maxActivationsPerTurn` but never enforce or record it. Hand abilities have their own copy
(`validateHandActivationLimitPerTurn`). This is latent today: no card was found relying on it.

**Proposed direction.** A sealed `ActivationSource` (permanent, graveyard card, hand card, exiled card, stack spell,
emblem, command zone), as `CastSource` is for spells. One `ActivationRequest` with keyed payments goes through one
pipeline: legality (every validator), targets, costs (through entry 74's handlers), push. Estimated 2–3k lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 75: one activation pipeline for every zone. Read AGENTS.md, agent-docs/ARCHITECTURE.md,
agent-docs/architecture/casting-stack.md and agent-docs/ACTIVATED_ABILITY_GUIDE.md. Map each zone's activation route in
AbilityActivationService (battlefield, graveyard, hand, exile, stack, emblem, command zone) step by step: which validators
it runs, how it collects targets and costs, how it records the activation. Propose ActivationSource and ActivationRequest
(keyed CostRef payments, as CastRequest has) and show me the design. First write failing tests for the gaps (a per-turn
activation limit on a graveyard ability is enforced). Then move zones onto the pipeline one at a time, battlefield
last, collapsing the telescoping overloads. Coordinate with entry 74 if it is in progress. Run only the touched test
classes by FQCN. Don't commit.
```

---

## 76. `playCardInternalImpl` is one 3,200-line method with 38 parameters

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (casting)

**Problem.** `SpellCastingService.playCardInternalImpl` spans about lines 3498–6711. It takes 38 positional parameters,
which `playCardInternalOnce` unpacks from `CastRequest`, and contains about 406 `if` / `else if` and inline keyword branches
(adventure 23, buyback 18, convoke 12, casualty 12, evoke 9, blitz 7, …). Several cast-scoped values travel as `GameData`
fields that `finally` blocks reset: `announcedAlternativeCostId`, `castCostMinimumManaOffset`, `beholdCostWaivedCardId`,
`flashSurchargeCardId`, `currentCastSacrificedPermanentIds`.

**Why it matters.** Every cast mechanic touches this method, and keyword branches that belong to one cost are spread
through all phases. Cast-scoped `GameData` fields violate the "lasting state is not a field with a reset" invariant, and a
missed reset leaks into the next cast. It is the main obstacle to entries 73 and 74.

**Proposed direction.** Build a `CastContext` from `CastRequest` and pass it through ordered phase objects: announce and
face, modes, targets, total cost, payment, becomes cast (entry 72's finalizer). Keyword-specific steps move into the
alternative- and additional-cost hooks; the cast-scoped `GameData` fields move onto the context. Modest net deletion
(500–1k lines), large drop in complexity.

**Prompt to start it:**

```
Do refactors-to-do.md entry 76: split SpellCastingService.playCardInternalImpl into CR 601.2 phases over a CastContext.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md. Outline the method's current
sections and which parameters and GameData cast-scoped fields each reads or writes, and propose the CastContext and the
phase boundaries; show me before moving code. Move one phase per run, keeping behaviour identical, and move each
cast-scoped GameData field onto the context once nothing outside the cast reads it. Run the casting-related engine tests
and the touched card tests by FQCN after each phase. Don't commit.
```

---

## 77. Whether a spell can be cast is decided by three separate implementations

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (availability)

**Problem.**
- Battlefield abilities answer "can this be activated" by dry-running the real validator:
  `AbilityActivationService.canActivateAbility` runs `validateActivationLegality` with a hypothetical pool and catches
  the exception.
- Spells do the opposite. `GameActionAvailabilityService` (1,876 lines) is a second rules engine:
  `isCardPlayableForFace`/`isPlayableAsSpell`, flashback and graveyard casting (`getPlayableFlashbackIndices`, about 380
  lines) and graveyard lands. `SpellCastingService` (about lines 3816–3956) uses that UI query as a gate. It then needs
  about 17 escape branches for what the query can't model: gift, declared targets, split halves, MDFC back faces,
  adventures, collect evidence, convoke, kicker, and "cost reduction will be validated during casting".
- A third copy lives in the view. `GameViewProjectionFactory.getPlayableExileCards` (336 lines) and
  `getPlayableLibraryTopCards` (190) compute castability inline.
- Land-play legality is written at least four times (`CastingPermissionService.canPlayLandNow`, the hand path,
  `canPlayGraveyardLand`, the exile view).

**Why it matters.**
- The exile view never checks targets (CR 601.2c) or the legendary sorcery restriction (CR 205.4e). Its convoke check
  is `pool total + untapped creatures >= mana value`, ignoring colours. So it shows uncastable spells as playable, and
  the cast then fails.
- `canActivateExileAbilityNow` ignores ability locks, cost modifiers and targets.
- The exile land view accepts a different set of permissions than `playLandFromExile`.
- Each new cost mechanic needs another escape branch, or a legal cast is refused.
- Exile, library-top and flashback playability exist only as view output, so the AI never casts from those zones; the AI
  module has no reference to them.

**Proposed direction.** One pure `CastLegality.check(gameData, playerId, CastRequest, pool)` that throws with a reason,
used by `SpellCastingService` for real. Availability becomes `List<CastOption> legalCasts(gameData, playerId)`: it lists
(zone, card, face, cost route) candidates and dry-runs each through the same check. The view and the AI consume the same
`CastOption`s. Land-play legality and the spell prohibitions become one predicate each. Estimated 1,200–1,600 lines
removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 77: make spell legality one check that availability dry-runs, as canActivateAbility already
does for abilities. Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/casting-stack.md. Compare the
playability logic in GameActionAvailabilityService, GameViewProjectionFactory.getPlayableExileCards /
getPlayableLibraryTopCards / canActivateExileAbilityNow, and the gate plus escape branches in SpellCastingService, and list
every rule one checks and another doesn't. Write failing tests first (a targeted spell castable from exile with no legal
target isn't offered; a legendary sorcery in exile without a legendary creature or planeswalker isn't offered). Propose
CastLegality and CastOption and show me the design. Then migrate hand, graveyard, exile and library-top in that order,
deleting the old logic and the escape branches. Run only the touched test classes by FQCN. Don't commit.
```

---

## 78. Every `GameService` action repeats its guards by hand; a controlled player can still act

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (availability)

**Problem.** `GameService` (2,331 lines, 97 public methods) wraps every action in the same ceremony: 59
`runAsActionIfNeeded`, 62 `synchronized (gameData)`, 43 `resolveActingPlayer`, 40 `requirePriority`. About 15 cast variants
(`playCardWithEvoke/Prowl/Morph/AlternateCost/Overload/Conspire/Splice`, `playModalXCard`, …) differ only in one
`CastRequest` flag; `PlayCardRequestDispatchService` already routes requests to them. The rule "the controller acts for
the controlled seat" is re-derived in at least 9 places: `GameService.resolveActingPlayer`, `GameViewProjectionFactory`
(three times, plus the whole list of availability calls repeated for the controlled seat), `PlanechaseViewService`,
`GameMessageHandler` (three times), `ReconnectionService`, `GameEventProjectionSubscriber` and `FaceDownVisibility`.

**Why it matters.** `requireNotControlledByAnotherPlayer` runs on only 14 actions, all of them spell casts. While
Mindslaver controls a player, `resolveActingPlayer` remaps only the controller's messages. Nothing blocks the controlled
player's own `activateAbility`, `passPriority`, `tapPermanent`, `playGraveyardLand`, `castCommander`, `foretellCard` or
`unlockRoomDoor`, or graveyard, hand, exile and stack abilities. CR 724.5 gives all those decisions to the controller.
`MindslaverTest` covers only casting and flashback.

**Proposed direction.** One `act(gameData, player, guards, action)` helper that applies declared guards (priority, not
controlled, can activate) and computes an `ActingSeat` once. The view, the planechase view, the web handler and
reconnection consume that same `ActingSeat`. Collapse the cast variants into `playCard(CastRequest)` and keep thin
adapters in the test fixtures, since tests call the variants heavily. Estimated 600–900 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 78: one guarded action pipeline in GameService and one acting-seat resolver. Read AGENTS.md
and agent-docs/ARCHITECTURE.md (thread safety). First write failing tests: while a player is controlled by Mindslaver,
their own activateAbility, passPriority and tapPermanent calls are refused (CR 724.5). Tabulate GameService's public
actions and which guards each applies, then propose the act(...) helper, the guard set and ActingSeat, and show me before
changing call sites. Migrate the actions, then point GameViewProjectionFactory, PlanechaseViewService, GameMessageHandler,
ReconnectionService, GameEventProjectionSubscriber and FaceDownVisibility at ActingSeat. Collapse the cast variants into
playCard(CastRequest), keeping test-fixture adapters. Run only the touched test classes by FQCN. Don't commit.
```

---

## 79. The AI re-implements cost choices and targeting instead of asking the engine

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (AI)

**Problem.**
- `GameSimulator` (1,934 lines) copies `AiDecisionEngine` method by method. `computeBeholdSelection` =
  `selectBeholdCost`, `computeOpponentOwnedExiledCard` = `chooseOpponentOwnedExiledCard`, `getMaxXForDiscardCost` and
  `findDiscardCardTypeCost` exist in both, and the `BeholdSelection` record is defined twice. Its cost planning
  (about 630 lines) also re-implements mana-source eligibility in `tapLandsForCard`.
- `GameSimulator.findCandidateTargets` filters only by `card.getTargetFilter()`. It ignores hexproof, shroud, protection
  and player hexproof, so MCTS explores illegal actions. The live AI uses `ValidTargetService`.
- `HardAiDecisionEngine.canEffectRemoveCreature` and `SpellEvaluator.canBeRemovalTarget` hand-roll targetability.
  Neither knows ward, and Hard checks hexproof regardless of controller.
- `EasyAiDecisionEngine.tryCastSpell` and `MediumAiDecisionEngine.tryCastSpell` are 265 lines each and differ in 52 diff
  lines (the scoring); their instant-speed flows differ in 17.
- The AI sends a cast and then checks whether the card left the hand ("PlayCard failed silently") in 6 places.
  `tryPlayLand` sends the first land in hand and gives up if that fails.

**Why it matters.** Engine rule changes don't reach the AI. The twins drift: the simulator's `computeSacrificeTarget`
lacks `declinesOptionalCostForSingleModalMode` and the weakest-creature choice. The live AI's `sacrificesChosenCreature`
branch lacks the `cantBeChosen` filter its other branch applies.

**Proposed direction.** The engine exposes the candidates for each cost part on `CastCosts.PayableCost`. One
`AiCostPlanner` used by both the live AI and `GameSimulator` picks from them. Simulator targeting goes through
`ValidTargetService`, and Easy/Medium become a scoring strategy over one cast flow. With entry 77, the AI picks from
`legalCasts()` instead of sending a request and checking afterwards. Estimated 900–1,200 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 79: one engine-backed cost planner for the live AI and the MCTS simulator. Read AGENTS.md,
agent-docs/ARCHITECTURE.md (the magical-vibes-ai notes) and the memory note on CI timeouts for Hard AI tests. Diff
GameSimulator's cost and targeting helpers against AiDecisionEngine's and list the drifts. Propose AiCostPlanner on top of
CastCosts.PayableCost candidates and show me. Then: route simulator targeting through ValidTargetService (test: MCTS
never targets a hexproof opponent creature), merge the cost twins into the planner, and fold Easy/Medium tryCastSpell
into one flow with a scoring strategy. Run only the touched AI test classes by FQCN. Don't commit.
```

---

## 80. Every choice kind validates, clears and continues by hand

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices)

**Problem.** Answers are routed by `InteractionHandlerRegistry` to 108 handler classes, but the generic shapes decide what
to do through long `instanceof` chains over a context record. `ColorChoice` takes 165 `ChoiceContext` records,
`PermanentChoice` 136 `PermanentChoiceContext` records and `MultiPermanentChoice` 82 `MultiPermanentChoiceContext`
records, about 500 choice kinds in all.
- `ChoiceHandlerService.handleListChoice` (about lines 308–1393) is one method with 162 context branches. Inside it,
  "Not your turn to choose" is checked 14 times and option membership 37 times. Five handlers (Torment, Forbidden Ritual,
  Eumidian Wastewaker, Villainous, Winter's Chill) are near copies.
- `PermanentChoiceHandlerService.handlePermanentChosen` is about 325 lines of branches.
- `MultiPermanentChoiceHandlerService.handleMultiplePermanentsChosen` is about 550 lines with 138 `instanceof`.
- Across the engine: 367 `clearAwaitingInput()` calls in 112 files, and about 850 hand-picked epilogue calls of six
  kinds.
- 175 `@Lazy` / `ObjectProvider` / `@Autowired` lines in `service/input/` point to circular wiring.
- Beyond the context records, many of the 116 `PendingInteraction` records are named after one card (`PlarggAndNassari*`,
  `BrilliantUltimatum*`, `HostileNegotiations*`, `Werewhat*`, `Doomsday`, `AminatousAugury`, …). Each has its own
  handler, a projector (96 registrations in the 1,778-line `InteractionPromptProjectionRegistry`) and `instanceof` cases
  in `InteractionState.deepCopy`.

**Why it matters.** Each handler gets the bookkeeping right or wrong on its own. Verified:
- **Clear before validate.** `handleTriggeredModalChoice` clears the awaited input and then throws on an invalid,
  target-less or repeated mode. The game is then left waiting for nothing, which the comments at
  `PermanentChoiceHandlerService:436` and `MultiPermanentChoiceHandlerService:214` call wedging. The same happens in
  `handleChooseUpToTwoColorsOnEnterChoice`.
- **Answering player never checked centrally.** `InteractionHandlerRegistry.dispatchAnswer` and
  `GameService.handleInteractionAnswer` never compare the answering player with `decidingPlayerId()`.
  `ExiledCreatureCopyChoiceInteractionHandler.handleAnswer` doesn't check it either, so it accepts another player's
  answer.
- **Unknown list labels.** `GameService.withListLabelResolved` maps a label to a key but never rejects an unknown label.
- **Epilogue bypassed.** There are 27 direct `resolveEffectsFrom` calls from `service/interaction` and `service/input`.
  `resolution.md` says a completion handler ends through the epilogue; whether each call is sanctioned hasn't been
  checked.

**Proposed direction.** Each context record declares its options, its deciding player and its count and distinctness
rules, and a `ChoiceContinuation<C>` bean keyed by the record's class holds only the "apply" step (as
`ChosenOpponentContinuation` and `EffectHandlerRegistry` already work). The registry checks the decider, membership, count
and duplicates, then clears, calls the continuation, and runs the epilogue the continuation's return value names.
Stage two folds the card-named `PendingInteraction` records into the generic card, pile, order and list shapes with
continuations. Estimated 2,500–3,500 lines for stage one and 2,000–3,000 more for stage two.

**Prompt to start it:**

```
Do refactors-to-do.md entry 80: one generic "validate the answer, clear, continue, epilogue" path for choices. Read
AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/resolution.md. First write failing tests: an invalid
mode answer to a triggered modal choice is rejected and the same choice is still awaited; a player who is not the decider
can't answer the exiled-creature copy choice. Propose how a context record declares options, decider and count rules,
the ChoiceContinuation registry, and how a continuation names its epilogue; show me before migrating. Migrate
ChoiceContext first (handleListChoice's branches), then PermanentChoiceContext, then MultiPermanentChoiceContext, one batch
of contexts per run, deleting the per-branch checks. Card-named PendingInteraction records are a later stage. Run only the
touched test classes by FQCN. Don't commit.
```

---

## 81. Per-card resolution progress lives on `GameData` instead of the resolving stack entry

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices)

**Problem.** `GameData` holds 18 per-card progress holders for effects that pause mid-resolution: `TormentState`,
`ForbiddenRitualState`, `VillainousChoiceState`, `WintersChillState`, `ForgottenLoreState`, `EumidianWastewakerState`,
`GoblinGameState`, `LifeBidState`, `ScytheSpecterState`, `CaitCageBrawlerState`, `ExpertLevelSafeState`,
`EachPlayerPayManaState`, `WhirlwindDenialState`, `CloneOperationState`, `WarpWorldOperationState` and others. Their
classes total 919 lines, and `GameData.simulationFrameCopy` spends 224 hand-written lines copying them. They are driven
by "store the answer in a global, set `rerunCurrentEffectAfterInteraction = true`".

**Why it matters.**
- **Verified copy gap.** `TormentState.deferEachIteration` and `targetedFlow` are set by `TormentOfHailfireEffectHandler`
  but not copied by `simulationFrameCopy`, which copies every other Torment field. An AI simulation taken during a
  deferred or targeted Torment starts from the wrong state.
- **Stale state risk.** Each holder's `active` guard is reset only when its handler finishes normally, so a flow cut off
  part-way leaves stale state. `resolution.md` already moved `unless` answers onto `StackEntry.unlessAnswer` for this
  reason.

**Proposed direction.** A typed progress slot on `StackEntry` (`entry.progress(TormentProgress.class)`), copied with the
entry and gone when the entry leaves the stack. A penalty or mode answer is written into that slot by one generic "resume
with answer" context instead of a `ChoiceContext` and handler per card. This moves these families toward the step model of
`leave-battlefield-redesign.md` step 14. Estimated 1,100–1,300 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 81: move per-card resolution progress from GameData holders onto the resolving StackEntry.
Read AGENTS.md, agent-docs/ARCHITECTURE.md (simulation copies) and agent-docs/architecture/resolution.md, and step 14 of
leave-battlefield-redesign.md. First write a failing deep-copy test: a simulation copy taken during a deferred Torment of
Hailfire keeps deferEachIteration and targetedFlow. List the GameData *State holders, their fields and their handlers,
and propose the StackEntry progress slot and the generic resume-with-answer context; show me. Then migrate one holder per
run, deleting its GameData field, copy lines, ChoiceContext record and handler branch, and record the progress in step
14's Findings if it retires rerunCurrentEffectAfterInteraction users. Run only the touched test classes by FQCN. Don't
commit.
```

---

## 82. Library searches and hand-card choices are flag records read by giant interpreters

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (choices)

**Problem.** `LibrarySearchParams` (603 lines) is a record with about 59 components, 25 of them booleans:
`restToGraveyard`, `restToExile`, `restToHand`, `reorderRemainingToTop/Bottom`, `finalCardToHand`, `grantHaste`,
`sacrificeAtEndStep`, `exileAtEndStep`, `returnToHandAtEndStep`, `battlefieldIfOpponentControlsMoreLands`, …. It has 8+
hand-written `withX` constructors that re-list every field. Its interpreter, `LibraryChoiceHandlerService.handleLibraryCardChosen`,
is one method of about 1,900 lines (lines 239–2144) with 235 `if`s and 87 early `return`s.
`PendingInteraction.HandCardChoice` has the same shape (about 36 components: `enterAttacking`, `faceDown*`,
`drawAndRepeat*`, `thenEffect`, `untapSourceIf…`), interpreted by `CardChoiceHandlerService.handleHandCardChosen`.

**Why it matters.** Every new card adds a flag, and combinations of flags are interpreted by whatever order the branches
happen to be in. The "rest of the cards", "then" and delayed riders re-implement what the resolution scratchpad and
following effects already do. No broken combination has been confirmed yet.

**Proposed direction.** A search becomes a pure selection step (filter, count, distinct name or power, mana value bounds)
that records the chosen cards in the resolution scratchpad ("cards found this way"). The destination, "the rest go to …"
and the delayed riders become ordinary following effects that read `thisWay`. Do the same for `HandCardChoice`.
Estimated 1,500–2,500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 82: turn library searches into a selection step plus ordinary following effects. Read
AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/resolution.md (the scratchpad) and
effect-building-blocks.md. Group LibrarySearchParams' components into selection (filter, count, distinctness, bounds),
destination, "rest" handling and riders, and count the cards using each. Propose the selection step and which existing
effects express each destination and rider over thisWay; show me before changing code. Migrate the components one group
per run (destinations first), rewriting the affected cards and deleting each flag and its branch in
handleLibraryCardChosen. Run the affected card tests by FQCN. Don't commit.
```

---

## 83. Leaving the battlefield for any zone but the graveyard bypasses `DepartureService`

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (zone changes)

**Problem.** `leave-battlefield-redesign.md` steps 1–13 built `DepartureService` (gather, choose, perform, report), but
only for departures to the graveyard; `DepartureIntent` has no destination. `PermanentRemovalService` (about lines
1260–1780) has its own near-identical route per destination: `returnPermanentToHand`, `removePermanentToCommandZone`,
`removePermanentWithoutDestination`, `removePermanentToExile`, `removePermanentToLibraryTop`, `…Bottom`, `…Position` and
`removePermanentToLibrary`. Each repeats `beginBatch`, `markDynamicToken`, the exile replacement,
`removeFromBattlefield`, the Werewhat companion, placing the cards, `handleExileReturnOnLeave` and `endBatch`. They have
about 120 call sites (`removePermanentToExile` alone has 69 in 46 files). Last-known information is snapshotted two ways:
- `performSimultaneousRemovals` saves six `simultaneousDying*` maps. It skips `simultaneousDyingTriggerKeywordInstances`,
  departed attachments and stack-source power.
- `DepartureService.snapshot` does all three.

The seven `simultaneousDying*` maps (about 142 references in 10 files) were meant to become the snapshot (redesign step
2), but `DepartureService.perform` still writes them and restores them afterwards.

**Why it matters.** The routes disagree. Verified:
- **Missing shuffle.** `removePermanentToLibraryTop(…, shuffle = true)` returns early when "exile it instead" applies, so
  Void Stalker's "then shuffle" never happens. `removePermanentToLibrary` shuffles in the same case.
- **Four token rules.**
  - The top-of-library route puts token cards into the library unchecked.
  - Bottom and position check `card.isToken()`.
  - The shuffle route uses `isToken(gameData, …)`, which also covers effect-made tokens.
  - Exile clears effect-made tokens, while the hand route puts them in hand.
- **Guard on some routes only.** `triggeredAbilityCanMoveCreatureToken` is checked only on the exile, sacrifice and
  destroy routes.
- **Exile replacement never a choice.** On the hand and library routes "exile it instead" is applied outright, never
  offered as a CR 616.1 choice as graveyard departures are.
- **Commander moves done twice.** The hand route parks a `CommanderBounceContext`, while library moves rely on
  `deferCommanderZoneMove` wrappers.

**Proposed direction.** Give `DepartureIntent` a `Destination`: graveyard, exile (with source or face down), hand, library
top / bottom / position / shuffled, command zone, none. Send every route through `DepartureService.depart`, so gather,
choose, perform and report cover every destination. The batch carries the snapshot; delete the `simultaneousDying*` maps
and have readers take the snapshot from the batch. The `removePermanentTo*` methods become one-line wrappers or go.
Estimated 600–900 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 83: send departures to every zone through DepartureService. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/architecture/entry.md and replacement-damage.md, and leave-battlefield-redesign.md's
design and Findings. First write failing tests: Void Stalker under an "exile it instead" replacement still shuffles; a
token put on top of a library doesn't stay there as a card. Tabulate what each PermanentRemovalService destination route
does (token rule, guards, replacement handling, commander, snapshot) and propose a Destination on DepartureIntent and the
per-destination perform step; show me. Then move one destination per run (library, hand, exile, command zone, none),
and finally replace the simultaneousDying* maps with the batch's snapshot. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 84. Replacement effects on graveyard moves and draws are listed in one place and applied in another

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (zone changes)

**Problem.** "Would be put into a graveyard" replacements are written three times:
- `PermanentRemovalService.deathExileReplacementOptionsInScope` (125 lines) lists the CR 616.1 options.
- `processGraveyardAndTriggers` (170 lines, plus about 250 lines of helper predicates) detects each replacement again and
  applies it with its own priority.
- `GraveyardService.addCardToGraveyard` is a fixed chain over 10 overloads: extra turn, egg counters, own library
  replacement, shuffle, own exile, Wheel of Sun and Moon, Yawgmoth's Testament, Nita, "exile your cards this turn", then
  the battlefield-wide exiles.

Draws are the same. `DrawService.collectDrawReplacementOptions` lists options, while `resolveCurrentDrawCardInEvent` is a
separate fixed chain of about 15 `find…Source` / `resolve…` pairs (Uba Mask, Quantum Riddler, doublers, study counters,
redirects, …).

**Why it matters.** Whether the affected player gets a CR 616.1 choice depends on where the card comes from. For a
battlefield death, the option list offers both Wheel of Sun and Moon and an "exile it instead" replacement. For a
discard, a mill or a resolving spell, `addCardToGraveyard`'s fixed order always applies Wheel first and asks no one. Its
"shuffle or exile" prompt weighs only `graveyardExileReplacements`, not Wheel, Testament or the card's own exile. Listing
and applying are kept in step by hand.

**Proposed direction.** A replacement registry per event kind (to a graveyard, draw, leaving the battlefield). Each entry
provides `applies(ctx)`, `option(ctx)` and `apply(ctx)`. One driver lists the applicable entries, asks the affected
object's controller or the affected player when there is more than one (CR 616.1), applies the chosen one and loops.
Options and application can no longer drift. It pairs with entry 83. Estimated 800–1,200 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 84: one replacement registry per event kind, used both to list choices and to apply them.
Read AGENTS.md, agent-docs/ARCHITECTURE.md and agent-docs/architecture/replacement-damage.md. First write a failing test:
a card discarded by a player enchanted by Wheel of Sun and Moon while an opponent controls Rest in Peace asks that player
which replacement to apply (CR 616.1). Inventory the graveyard replacements in deathExileReplacementOptionsInScope,
processGraveyardAndTriggers and GraveyardService.addCardToGraveyard, and the draw replacements in DrawService; propose
the registry entry interface and driver and show me. Migrate graveyard replacements first, then draws. Run only the
touched test classes by FQCN. Don't commit.
```

---

## 85. Damage triggers are 36 hand-written shapes with their own collectors

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (triggers)

**Problem.** `DamageTriggers` (3,532 lines) and `CombatDamageTriggers` (1,616 lines) have 62 public methods.
`DamageTrigger.DamageEvent` has 36 fixed shapes (`DEALS_DAMAGE_TO_OPPONENT`,
`OPPONENT_DEALT_NONCOMBAT_DAMAGE_BY_RED_INSTANT_SORCERY_OR_PLANESWALKER`, …), each with its own `check…Triggers`
collector. `CombatDamageTriggers` calls about 21 of them directly instead of emitting events. Zone changes already use one
declarative `ZoneChangeTrigger`, `TriggerIndex.observerCandidates` and `TriggerMatcher.matchedTrigger`.
`DamageDealtEvent` has separate `CombatToPermanent`, `CombatToCreature` and `CombatToPlayer` variants, and
`DamageTriggers.trigger` gives `CombatToPermanent` only `checkAnyPermanentDealtDamageTriggers`.

**Why it matters.** Which objects can trigger depends on the shape:
- 34 places scan the battlefields directly, which leaves out emblems and delayed triggered abilities.
- 12 places use `eventAbilitySupport.watchers`, which includes them.
- Planar sources are handled by about six methods of their own.

For example, `checkOpponentDealtDamageTriggers` scans battlefields only while `checkOpponentCreatureDealtDamageTriggers`
uses watchers. No card broken by this has been found yet. Every new damage trigger wording needs a new shape and
collector.

**Proposed direction.** Split `DamageTrigger` into a source relation and filter, a recipient kind, relation and filter,
combat / noncombat / excess flags, and per-source versus once-per-batch. Emit one `DamageDealtEvent(source, recipient,
amount, combat, excess)` per damage event, combat included, and match through `TriggerIndex` candidates and one generic
matcher, as zone changes do. Best done after entry 87. Estimated 2,500–3,500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 85: move damage triggers onto the generic trigger index and matcher. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, and grep agent-docs/architecture/triggers.md for the zone-change matcher and damage sections.
Tabulate the 36 DamageTrigger.DamageEvent shapes: source relation, recipient, combat flag, batching, and how each
collector finds watchers (battlefield scan vs watchers vs planar). Propose the declarative DamageTrigger fields and the
single DamageDealtEvent, and show me. Then migrate shapes in batches, rewriting their cards' trigger declarations, and
add a test that an emblem or delayed trigger with a damage condition fires. Run only the touched test classes by FQCN.
Don't commit.
```

---

## 86. Trigger target choices are named after where the trigger came from, and Sagas copy them

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (triggers)

**Problem.** `TriggeredAbilityStackService.routeEntry` already decides by what is chosen, but parks the ability in records
named after an origin: `AttackTriggerTarget` serves every single-target choice, `ETBTokenMultiTargetTrigger` every
group-by-group walk, `SpellGraveyardTargetTrigger` graveyard choices. Saga chapters copy the set with their own
`SagaChapterTarget`, `SagaChapterPlayerTarget` and `SagaChapterGraveyardTarget` and `processNextSagaChapterMultiTarget`.
In `TriggeredAbilityQueueService`, about 590 lines are specific to Sagas. The other pumps are
`processNextSpellGraveyardTargetTrigger` (about 400 lines), `processNextAttackTriggerTarget` (about 180) and
`processNextEntersTriggerTarget` (about 90); `ETBTokenTargetService` adds 1,061 lines. Every record copies the entry's
fields (controller, effects, source, X, event value) and also holds the entry itself.

**Why it matters.** A fix to one pump (target legality, "up to" handling, removing a trigger with no legal target) has to
be repeated in the others and in the Saga copies. Copied fields can disagree with the entry they came from.

**Proposed direction.** One `TriggerTargetChoice(entry, kind, progress)`. The kind is single target, group walk,
graveyard cards, player then that player's graveyard, battlefield plus graveyard, mode, or opponent chooses. Everything
else is read from the parked entry. Saga chapters route through the same `routeEntry`, and one pump drives every kind.
Estimated 1,000–1,500 lines removed, plus the matching `PermanentChoiceContext` records.

**Prompt to start it:**

```
Do refactors-to-do.md entry 86: one trigger-target choice keyed by what is chosen, shared by Saga chapters. Read
AGENTS.md, agent-docs/ARCHITECTURE.md and grep agent-docs/architecture/triggers.md for target choice and Saga sections.
Map each parked-trigger record (AttackTriggerTarget, ETBTokenMultiTargetTrigger, SpellGraveyardTargetTrigger, the three
SagaChapter* records) to the kind of choice it really is and to its pump in TriggeredAbilityQueueService /
ETBTokenTargetService, noting behavioural differences between pumps. Propose TriggerTargetChoice and show me. Migrate one
kind per run, Sagas last. Run only the touched test classes by FQCN. Don't commit.
```

---

## 87. Combat damage is applied by its own copy of the damage code, which skips several rules

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (damage)

**Problem.** Combat and non-combat damage share the replacement pool (`ReplacementOrderService`), then split.
`DamageSupport.finishDamage` sends combat events to `CombatDamageService.recordCombatDamageEvent`, which re-implements
dealing the damage in index-keyed accumulators applied at the end of the step:
- **Damage to a player, three copies:** `DamageSupport.finishPlayerDamage`; `recordCombatEventToPlayer` +
  `applyDamageToEachPlayer` + `applyPlayerDamage`; `dealRedirectedCombatDamageToPlayer`.
- **Damage to a permanent, three copies:** `finishPermanentDamage`; `recordCombatEventToCreature` /
  `recordCounterCombatDamage` / `applyStepDamageToPermanents`; `applyPlaneswalkerDamage` and
  `dealRedirectedCombatDamageToPermanent`.
- **Keywords twice:** lifelink and proliferatelink each have two implementations.
- **Size:** `CombatDamageState` has 41 fields, including six battlefield-index maps; the combat application code is about
  600 lines.

**Why it matters.** The copies disagree. The first two are verified in the code, the rest are from reading:
- **"Can't lose life" ignored in combat.** Combat damage to a player checks only `canPlayerLifeChange`
  (`CombatDamageService:1847`, `:1852`), never `canPlayerLoseLife`, which adds `PlayersCantLoseLifeThisTurnEffect`. So
  Everybody Lives doesn't stop combat life loss. Non-combat and redirected combat damage do check it.
- **Floor and multiplier in opposite orders.** Combat applies the life floor (Worship-style), then the loss multiplier;
  non-combat multiplies first. With both active, combat can drop a player below the floor.
- **Redirected combat damage to a player skips the life-loss path.** It sets the life total directly. It fires no
  `LifeEvent.Lost` and skips `damageDoesNotCauseLifeLoss`, the Lich shield, the Phyrexian Unlife conversion and the
  life-loss departure.
- **No counter triggers from combat wither or infect.** The -1/-1 counters fire none (`notifyCountersPlaced`,
  `fireMinusOneMinusOneCounterPutOnCreatureTriggers`), while non-combat does.
- **No loyalty loss for creature planeswalkers.** A creature that is also a planeswalker loses no loyalty to combat
  damage (CR 120.3c); only the non-combat path removes loyalty.

**Proposed direction.** Generalize `finishPlayerDamage` / `finishPermanentDamage` to take a multi-portion `DamageEvent`, and
have combat finish each recipient's event through them. A small `CombatStepBatch` holds what must wait for the end of the
step: trigger emission, lifelink and proliferatelink totals, commander, toxic and monarch bookkeeping, and the
state-based actions. Life loss from damage moves into one `LifeSupport.loseLifeFromDamage`. This also removes the
index-keyed state that `required-by-multiplayer.md` entry 5 says blocks multi-defender combat. Estimated 500–700 lines
removed, plus most of `CombatDamageState`.

**Prompt to start it:**

```
Do refactors-to-do.md entry 87: finish combat damage through the same code as non-combat damage. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/replacement-damage.md. First write failing tests: under Everybody
Lives an unblocked attacker's combat damage causes no life loss; a creature with wither dealing combat damage fires a
"-1/-1 counter put on a creature" trigger; combat damage to a creature planeswalker removes loyalty (CR 120.3c);
redirected combat damage to a player fires "whenever a player loses life". Then design the multi-portion finish and
CombatStepBatch, show me, and migrate player damage first, then permanent damage, deleting the combat copies and the
CombatDamageState fields they used. Run only the touched test classes by FQCN. Don't commit.
```

---

## 88. Damage prevention shields are about 20 bespoke types across three rule registries

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (damage)

**Problem.**
- **Service size.** `DamagePreventionService` is 3,478 lines with 33 public `has*` / `is*` and 56 public `apply*`
  methods, many of them overload ladders.
- **Shield types.** There are 20 `*Shield` record types, several named after cards (`ComeuppanceDamagePreventionShield`,
  `JudgmentOfAlexander…`, `EyeForAnEyeShield`, `ChannelHarmShield`). `PreventionScope` has 48 values, each checked by
  hand.
- **Card-named methods.** 15 in `DamagePreventionService` and 8 in `DamageSupport`.
- **Three registries with two interfaces.** `PlayerDamagePreventions` (37 families), `PermanentDamagePreventions` (29) and
  `DamagePreventionService.buildCreatureDamageSteps` (about 41 steps).
- **Families written twice.** Eight families exist in both the player and permanent registries; five more in both the
  player rules and the creature steps.

**Why it matters.** Each shield's "has" check and "apply" code are separate predicates, and the player and permanent
copies drift. For example, `GlobalPreventionShield` and `AllCombatDamagePrevented` are `.whole()` on the player side but
not in the creature steps; whether that gives a wrong result hasn't been checked. Every new prevention wording becomes a
new record, scope value and pair of methods.

**Proposed direction.** One `PreventionShield` data record with:
- a recipient matcher (player or permanent)
- a source matcher (reusing predicates)
- a combat / noncombat scope
- an amount mode (all, N remaining, half, all but N)
- a duration and uses
- riders as `CardEffect` lists ("gain that much life", "deals that much damage", draw, counters)

One candidate source emits one CR 616.1 option per shield instance for any recipient, so "has" and "apply" share one
`matches()`. Card-named shields become data. Estimated 1,500–2,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 88: make damage prevention shields data. Read AGENTS.md, agent-docs/ARCHITECTURE.md and
agent-docs/architecture/replacement-damage.md. Tabulate every shield record, PreventionScope value, PlayerDamagePreventions /
PermanentDamagePreventions family and creature damage step: recipient, source filter, scope, amount mode, duration, rider,
and where the player and permanent versions differ (check the .whole() difference for GlobalPreventionShield and
AllCombatDamagePrevented with a test). Propose the PreventionShield record and the single candidate source, and show me.
Migrate families in batches, deleting their records, scopes and methods. Run only the touched test classes by FQCN. Don't
commit.
```

---

## 89. Block requirements are checked by six local validators before the exact search

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (combat)

**Problem.** `CombatBlockService.validateBlockRequirementsInScope` runs six per-kind validators (about 560 lines with their
helpers): `validateMaximumBlockRequirements` (with its own max-flow), `validatePerCreatureMustBlockRequirements`,
`validateMustBeBlockedIfAbleRequirements`, `validateMustBeBlockedByMatchingCreatureIfAbleRequirements`,
`validateMustBlockIfAbleRequirements` and `validateMustBlockEachAttackingCreatureRequirements`. Only when one throws does the
exact CR 509.1c maximizer, `BlockRequirementSearch` (about 500 lines), run. That search is already the sole judge for the
AI's `requirementObeyingDeclaration`.

**Why it matters.** There are two definitions of a legal block declaration. One that passes all six local checks is
accepted without asking whether more requirements could be obeyed (CR 509.1c). No failing case has been built yet. Every
new requirement kind needs a local validator as well as search support. `bugs-to-fix.md` entry 2 shows the same
requirement-versus-restriction confusion on the attack side.

**Proposed direction.** Judge every declaration with requirements by `BlockRequirementSearch` alone: reject when it finds a
declaration obeying more requirements, and build the error message from that better declaration. Keep the budget bound
(`BRANCHING_FLOW_BUDGET`) and measure the cost on the combat tests. Estimated 500–600 lines removed. Check whether the
attack side (`AttackLegalityService`, `bugs-to-fix.md` entry 2) wants the same single-judge treatment while doing it.

**Prompt to start it:**

```
Do refactors-to-do.md entry 89: make BlockRequirementSearch the only judge of block requirements (CR 509.1c). Read
AGENTS.md, agent-docs/ARCHITECTURE.md and the CombatBlockService / BlockRequirementSearch Javadoc. Try to build a
declaration the six local validators accept but the search would reject, and add it as a failing test if one exists.
Replace validateBlockRequirementsInScope's validators with the search, deriving the error message from the better
declaration, delete the validators, and measure the combat test suite's runtime before and after. Run only the touched
test classes by FQCN. Don't commit.
```

---

## 90. Per-turn facts are still stored in fields beside the TurnHistory that records them

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** The TurnHistory refactor derived many "this turn" facts from events, but `GameData` still has about 30
`*ThisTurn` fields and 13 `*LastTurn` / `SinceTheirLastTurn` fields. `Permanent` has about 18 per-turn or per-combat
fields (`attackedThisTurn`, `attacksThisTurn`, `blockedThisTurn`, `creaturesThatCrewedThisTurn`,
`timesRegeneratedThisTurn`, `loyaltyActivationsThisTurn`, `chosenModeLabelsThisTurn`,
`permanentIdsThatDealtDamageThisTurn`, …). They are reset by hand in four places: `GameData.beginTurnRecords` (52 resets),
`TurnCleanupService.resetEndOfTurnModifiers` (22), `TurnProgressionService` (41) and `KarnRestartGameEffectHandler` (54).
19 fields that cleanup clears are not cleared by the Karn restart (`spellsGrantedHasteOnEntry`,
`drawStepFirstDrawTaken`, `conspiredSpellCopyCounts`, …). The Runed Terror split of field state by active player
(`EndOfTurnStateShare` 248 lines, `EndOfTurnStateField` 80, `Permanent.captureEndOfTurnState`) exists only because these
are fields; `TurnHistory.endTurnHistoryOf()` already splits events.

**Why it matters.** The same fact is stored twice, as a flag and as an event, and can drift. Every new per-turn fact needs
a reset at every reset site (cleanup, turn start, Karn restart, sequential phases), against the invariant that lasting
state isn't a field with a cleanup reset.

**Proposed direction.** Per-turn and per-combat facts become queries over `turnHistory()`. "Last turn" facts read the
previous turn's history, as `recordSpellCastsAsLastTurn` already does. Remove the fields, their reset lines and the
`EndOfTurnStateShare` machinery, adding events to `model/rules/` where a fact has none yet. Estimated 1,000–1,500 lines
removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 90: derive the remaining per-turn facts from the TurnHistory. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/game-state.md and DOMAIN_EVENTS.md. List every *ThisTurn,
*LastTurn, per-combat field on GameData and Permanent, which rules event (if any) already records the same fact, and its
reset sites (beginTurnRecords, TurnCleanupService, TurnProgressionService, KarnRestartGameEffectHandler); check whether the
fields Karn's restart misses can survive into the new game and add a failing test if one does. Show me the table, then
migrate fields in batches, adding events where none exists, and finally delete the EndOfTurnStateShare machinery. Run only
the touched test classes by FQCN. Don't commit.
```

---

## 91. Spell grants are kept in `GameData` sets keyed by card id instead of on the spell

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData` keeps grants made to a spell on the stack in maps and sets keyed by card id:
`spellsGrantedHasteOnEntry`, `spellsGrantedPermanentHasteOnEntry`, `spellsGrantedSuspendHasteOnEntry`,
`spellsGrantedRiotOnEntry`, `spellGrantedSubtypesOnEntry`, `spellAdditionalEnterCounters`, `spellsMadeUncounterable`,
`conspiredSpellCopyCounts`, `casualtySpellCopyCounts` and `castCopyCreationZones`. Cleanup clears them.
`spellsGrantedHasteOnEntry` alone has about 25 add/remove sites in 10 files. `StackEntry` already has matching fields:
`grantedKeywordsOnEntry`, `grantedSubtypesOnEntry`, `suspendHasteOnEntry`, `additionalEnterCounters` and
`grantedEntryCounters`.

**Why it matters.** A grant outlives the spell. `ManaSpendRules` adds a spell's card id to `spellsGrantedHasteOnEntry` when
haste mana is spent on it (Generator Servant). If that spell is countered, only cleanup removes the id. The free-cast
routes remove it on their own paths, and `recordSpellCast` / `clearSpellEntryGrants` clear only
`spellAdditionalEnterCounters`. So the same card cast again that turn without that mana is a new object (CR 400.7) but
enters with haste. The same holds for riot and "can't be countered". This comes from reading the code and has not been
reproduced.

**Proposed direction.** The cast writes these grants onto its `StackEntry`, and the permanent's entry reads them from
there. They go when the stack object goes, with no cleanup reset and no removal sites. Pairs with entry 72 (the finalizer
is where cast-time grants are stamped). Estimated 300–500 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 91: move spell grants from GameData card-id sets onto the spell's StackEntry. Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/architecture/casting-stack.md and entry.md. First write a failing test: a creature
spell cast with Generator Servant's mana is countered, returned to hand and cast again with other mana the same turn; it
enters without haste (CR 400.7). List every add/remove/read site of the GameData spell-grant collections, map each to the
StackEntry field it should use, and migrate one collection per run, deleting its cleanup reset and copy lines. Run only the
touched test classes by FQCN. Don't commit.
```

---

## 92. `StackEntry`'s copy constructor drops 11 fields, and simulation copies are 1,650 hand-written lines

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData.simulationFrameCopy()` is about 1,170 lines. The `StackEntry` copy constructor plus
`copyTriggerEventFrom` is 320 lines, the `Permanent` copy constructor 180, and `model/` has 127 more `deepCopy` /
`copyForSimulation` methods. `SimulationCopyCompletenessTest` covers `GameData`, but only checks that a field's name
appears in the copy body. No test covers the whole `StackEntry` or `Permanent` copy; `TriggerEventCopyCompletenessTest`
checks only the `triggering*`, `event*` and `*AtTrigger` fields. The `StackEntry` copy constructor serves both the
simulation copy and the rules copy (`copyForNewStackObject`). Dead fields are copied faithfully: `chosenSpellParity` and
`pendingEachPlayerDrawUpToInitialCount` are never written; `combatDamageExemptPredicate` and
`combatDamageExemptControllerId` are never set.

**Why it matters.** The `StackEntry` copy constructor doesn't copy 11 fields (verified for the first five):
- `madness`, `sourcePermanentControllerId`, `createdPermanentIds`, `tokenCopyXValue`, `amountsDeterminedOnce`
- `artifactManaSplitSecond`, `resolvingEffectTargetGroup`, `deferredLibraryShuffleOwnerIds`,
  `addedByReplacementPermanentIds`, `playersDealtDamageThisResolution`, `permanentsDealtDamageThisResolution`

`resolvingEntry` and `pendingEffectResolutionEntry` are copied with `new StackEntry(...)`, so an AI copy taken mid-resolution
loses "this resolution" state. For example, Gilt-Leaf Ambush pausing for its clash leaves the copy's `createdPermanentIds`
empty, so in the simulation its tokens don't get deathtouch. Entry 81's Torment gap is the same class on `GameData`; commit
`cda93b3de63` ("Carry the 24 fields simulationCopy silently dropped") was an earlier round.

**Proposed direction.** First, field-level completeness tests for `StackEntry` and `Permanent` that fail on an uncopied
field unless it is listed with a reason; fix the 11 gaps and delete the dead fields. Then split the simulation copy from
the rules copy, which must not carry resolution state into a new stack object. Then replace the hand-written copies:
group `GameData` state into sub-objects that copy themselves (combat damage, cast in progress, resolution in progress,
turn structure), or use one reflective or annotated deep copy, as `restoreMutableStateFrom` already does. Estimated
1,000+ lines removed in the last stage.

**Prompt to start it:**

```
Do refactors-to-do.md entry 92: close the StackEntry and Permanent copy gaps and shrink the hand-written simulation copy.
Read AGENTS.md and agent-docs/ARCHITECTURE.md (simulation copies). Add field-level completeness tests for StackEntry's
and Permanent's simulation copies modelled on SimulationCopyCompletenessTest but checking values, not names; fix every
field they flag (madness, sourcePermanentControllerId, createdPermanentIds, … ) and delete the never-written GameData
fields. Then propose how to separate the simulation copy from copyForNewStackObject and how to replace
simulationFrameCopy's hand-written body (self-copying groups or a reflective copier), with a benchmark of AI copy cost;
show me before doing that stage. Run only the touched test classes by FQCN. Don't commit.
```

---

## 93. Added phases and steps are 39 counter fields instead of a queue

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** `GameData` models the turn's added phases and steps with 39 fields: `additionalCombatMainPhasePairs`,
`…AfterSecondMain`, `…ReturnStep`, `additionalBeginningPhasesAfterPostcombatMain`, `…BeforeQueuedCombat`,
`additionalCombatPhasesOnly`, `aggressiveCombatPhasesOnly`, `additionalUpkeepStepsAfterCombat`,
`additionalEndStepsPending`, the `extraTurn*` fields, `runedTerror*`, `combatPhasesThisTurn` and more. They have 135
references in `TurnProgressionService`, whose `advanceStep` is about 360 lines of interlocking counter branches, and 157
in `GameData`. All are reset by hand in `beginTurnRecords` and the Karn restart.

**Why it matters.** CR 500.8 says the most recently created extra phase after the same phase occurs first. Here that is
hand-coded through combinations of counters, so every interaction of two kinds of added phase needs a new counter pair and
branch.

**Proposed direction.** A `Deque<TurnPart>` of upcoming phases and steps, built at the start of each turn. An "additional
phase" effect inserts after the named phase, most recent first, so CR 500.8 ordering comes for free; `advanceStep` pops,
and skip effects filter what is popped. Estimated 400–600 lines and about 30 fields removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 93: replace the added-phase counter fields with a queue of upcoming turn parts. Read AGENTS.md,
agent-docs/ARCHITECTURE.md and agent-docs/architecture/game-state.md. Inventory the GameData fields that add, skip or
reorder phases and steps and every card that sets them, and write tests pinning today's order for each combination the
cards can produce, plus a CR 500.8 test with two extra combat phases created after the same phase. Propose the TurnPart
queue and how each effect inserts into it; show me. Then migrate the effects, rewrite advanceStep over the queue and
delete the fields and their resets. Run only the touched test classes by FQCN. Don't commit.
```

---

## 94. "This turn" effect records are thin wrappers that float a static effect

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (domain state)

**Problem.** 108 effect records end in `ThisTurn`, `UntilEndOfTurn` or `Until(Your)NextTurn`. 100 of them have a dedicated
handler (6,058 lines in all), and 65 of those handlers only call `addFloatingEffect` or `addEffectOnPermanent`. Eleven
have a static twin: `CantBlockThisTurnEffect` / `CantBlockEffect`, `PlayersCantGainLifeThisTurnEffect` /
`PlayersCantGainLifeEffect`, `GrantSubtypeUntilEndOfTurnEffect` / `GrantSubtypeEffect`, `SetCardTypesUntilEndOfTurnEffect`,
`GrantFlashToCardTypeThisTurnEffect`, `DamageCantBePreventedThisTurnEffect`,
`ReduceCastCostForMatchingSpellsUntilEndOfTurnEffect`, …. For example, `CantBlockThisTurnEffectHandler` (140 lines) only
floats a `CantBlockEffect` per subject. Generic wrappers already exist: `ApplyRuleToPermanentEffect(rule, subject,
duration)`, `GrantStaticEffectToPlayerEffect` and `GrantStaticEffectToSourceEffect`.

**Why it matters.** Each wrapper resolves its subjects and durations its own way; `CantBlockThisTurnEffect` rejects any
duration other than end of turn or end of combat. A rule fix to the static effect doesn't reach its "this turn" twin's
handler, and the owner wants single-purpose records folded onto general options.

**Proposed direction.** The static record is the single definition. Resolution uses the generic "apply effect E to subject
S for duration D" wrappers, one for permanents and one for players, with one handler each. Delete the twin records and
their float-only handlers, rewriting their cards. Estimated up to 4,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 94: fold the "this turn" wrapper effects onto the generic apply-static-for-a-duration
wrappers. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/architecture/effect-building-blocks.md and
agent-docs/LAYER_SYSTEM.md. List every effect record ending in ThisTurn / UntilEndOfTurn / Until(Your)NextTurn, whether its
handler does more than float a static effect, its static twin if any, and its card count. Show me the list, then fold the
float-only ones in batches onto ApplyRuleToPermanentEffect / GrantStaticEffectToPlayerEffect (extending them if a subject
or duration is missing), rewriting their cards and deleting the records and handlers; update agent-docs/EFFECTS_INDEX.md
and the other agent-docs files that list them. Run the affected card tests by FQCN. Don't commit.
```

---

## 95. Whether an ability can target a permanent is coded in eight places that disagree

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (targeting)

**Problem.** Spells share one check, `TargetLegalityService.checkSpellPermanentTargetableReason`. For abilities, "can this
target this permanent" is coded separately in at least eight places:
- activation (two throw-based blocks in `TargetLegalityService`)
- `isLegalFlagbearerAbilityTarget`
- trigger target choice, `checkTriggeredPermanentTargetableReason` (13 callers: `TriggerTargetCollector`,
  `TriggeredAbilityQueueService`, `StepTriggerService`, `ETBTokenTargetService`, …)
- two resolution rechecks (an inline block and `isBattlefieldTargetLegalOnResolution`)
- the UI and AI list, `ValidTargetService.isValidAbilityPermanentTarget`
- the AI's own `SpellEvaluator.canBeRemovalTarget` and `HardAiDecisionEngine.canEffectRemoveCreature`

The hexproof-from-colour, monocolored and multicolored logic exists four times. `ValidTargetService.isBlockedByHexproofOrGrantedEffect`
re-implements `untargetableReason`. Four private helpers are copied word for word between the two services
(`findSourceChosenSubtype`, `hasCostDerivedManaValueTarget`, `isFlagbearerTarget`, `targetFilterAllowsPlayer/Permanent`).
About 52 `cantBe*` / `hasProtection*` / `hasHexproof*` queries are spread through `GameQueryService`.

**Why it matters.** The copies disagree. The first three are verified in the code:
- **Ability restrictions skipped at trigger target choice.** `checkTriggeredPermanentTargetableReason` checks only
  protection and `untargetableReason`. It never asks `cantBeTargetOfOpponentAbilities` (Shanna, Sisay's Legacy) or
  `cantBeTargetedByAbilityFromCardType`, which resolution does check through `isBlockedByAbilityTargetingRestriction`.
  So an opponent's trigger is offered Shanna and then fizzles.
- **"Hexproof from monocolored / multicolored" not lifted by permanent-hexproof effects.** That check lifts only for
  `ignoresOpponentCreatureHexproof`, while the per-colour check right below it uses `opponentHexproofLifted`, which also
  covers `ignoresOpponentPermanentHexproof`. CR 702.11e says an effect that ignores hexproof also ignores every
  "hexproof from" ability.
- **Exile-target spells always count as castable.** `ValidTargetService.hasValidTargetsForSpell` returns `true` on its
  exile branch whatever the enumeration found.
- **The two resolution rechecks differ.** One applies `isProtectedFromSource` only to ability entries, the other to every
  entry.
- **The source is identified differently at choice time and at resolution.** Resolution uses the granted-ability source;
  choice time looks the colours up by card id.
- **The AI's checks are incomplete.** They ignore Glaring Spotlight, `cantBeChosen`, Shanna and hexproof from
  mono/multicolored, and the Hard AI applies hexproof from colour without checking who controls the target.

**Proposed direction.** One `TargetabilityService.reason(gameData, target, TargetSource)` returning `Optional<GameText>`.
`TargetSource` holds the kind (spell, activated, triggered), the source card, the source permanent with the granted-ability
rule applied, its effective colours, the controller and the filters. Activation, trigger target choice, the UI/AI list,
both resolution rechecks and the AI all call it, and the targetability queries move out of `GameQueryService` behind it.
Pairs with entry 96 and covers the targeting half of entry 79. Estimated 700–1,000 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 95: one targetability check for spells and abilities, used at choice time, for the target
list, on resolution and by the AI. Read AGENTS.md, agent-docs/ARCHITECTURE.md, agent-docs/TARGET_PREDICATE_PLAN.md and
agent-docs/architecture/casting-stack.md. First write failing tests: an opponent's triggered ability can't choose Shanna,
Sisay's Legacy as its target; an effect that lets you target an opponent's permanents as though they didn't have hexproof
also lifts "hexproof from monocolored" (CR 702.11e); a spell whose only targets are exiled cards isn't offered when no
exiled card is a legal target. Tabulate the eight ability-target checks and which rules each applies, propose
TargetabilityService and TargetSource, and show me. Then move the callers over one stage at a time (resolution rechecks,
trigger choice, activation, ValidTargetService, AI), deleting the copies and the duplicated helpers. Run only the touched
test classes by FQCN. Don't commit.
```

---

## 96. Legality rules are written twice, once throwing and once returning a reason, and exceptions answer yes/no questions

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (targeting)

**Problem.** `TargetLegalityService` keeps throwing `validateX` methods beside `checkX` / `xReason` / `fitsX` versions of
the same rule: `validatePermanentTargetable` / `untargetableReason`, `validateHexproofFromColor` /
`hexproofFromColorReason`, `validateSpellTargeting` / `checkSpellTargeting`, `validateGraveyardRetargetCandidate` /
`check…`, and six `validateAtMost…` / `fitsAtMost…` pairs. Callers that need a yes/no turn the throwing version into a
boolean:
- `TargetLegalityService.passes(Runnable)` catches `IllegalStateException`; it is used six times.
- `PredicateEvaluationService.validateTargetFilter` throws, and `ValidTargetService.passesTargetFilter`, both resolution
  paths and the AI's `SpellEvaluator` catch it.
- Across the engine services there are 76 `catch (IllegalStateException` sites, 14 of them in `SpellCastingService` and 9
  in `PermanentChoiceSpellHandlerService`.

**Why it matters.** An `IllegalStateException` thrown by a real defect (missing entry, bad state) is silently read as
"not a legal target" or "can't be cast", and shows up as a fizzle or a missing option instead of an error. Each rule exists
twice and the copies drift; the hexproof difference in entry 95 is one.

**Proposed direction.** Every legality rule returns `Optional<GameText>`, and validation becomes
`check(...).ifPresent(reason -> throw …)`. The predicate service gets `matches` / `reason` APIs. Delete `passes(Runnable)`
and the catch-to-boolean wrappers; a catch of `IllegalStateException` that only converts to a boolean is banned by an
architecture test. Estimated 400–600 lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 96: make legality rules return reasons, and stop catching exceptions to answer yes/no. Read
AGENTS.md and agent-docs/ARCHITECTURE.md. List every validateX / xReason pair in TargetLegalityService and
PredicateEvaluationService and every catch (IllegalStateException ...) in the engine and AI main sources, classifying
each catch as "converts a rule check to a boolean" or "other". Replace each pair with one reason-returning method plus a
throwing wrapper, delete passes(Runnable), and convert the boolean catches to the reason API; then add an architecture
test banning new boolean catches. Do it alongside or after entry 95 if that is in progress. Run only the touched test
classes by FQCN. Don't commit.
```

---

## 97. About 95 threshold conditions duplicate amounts that already exist

**Status:** open · **Found:** 2026-12-16, engine-wide refactor survey (conditions and amounts)

**Problem.** `model/condition` has 504 condition records. 95 of them are thresholds (`…AtLeast`, `…AtMost`, `…OrMore`,
`…MoreThan`, `…Count`), about 1,910 lines of records plus their cases in `ConditionEvaluationService`. At least 20 have a
direct twin in `model/amount`:
- `CardsInHand` ↔ `CardsInHandAtLeast` / `…AtMost`; likewise `CardsInLibrary` and `CardsInExile`
- `TotalPower` / `ToughnessOfControlledCreatures` ↔ `ControlledCreaturesTotalPower` / `ToughnessAtLeast`
- `DevotionToColor`, `ColorsAmongControlledPermanents`
- `CreatureDeathsThisTurn` ↔ three separate conditions
- `SpellsCastThisTurn` ↔ `ControllerCastTwo` / `Three` / `FourOrMore…`
- `PermanentCount` ↔ `ControlsPermanentCount` / `…AtMost`, and others

Six `FixedIf*` amounts duplicate `FixedIfCondition` in the other direction. The root cause: `AmountAtLeast` exists, but it
returns false unless there is a resolving stack entry (`ConditionEvaluationService` around line 654), because
`ConditionContext` (957 lines) and `AmountContext` (266 lines) have parallel factories (`forStackEntry`,
`forStaticEffect`, `forCasting`). Player comparisons ("controls more lands than", …) are separate code in about 12
conditions, 6 amounts and 4 `GameQueryService` methods.

**Why it matters.** Twins compute the same number differently. From reading the code, not reproduced:
- In static evaluation, the total-power and total-toughness conditions use `getEffectivePower`, while the amounts use the
  recursion-safe `powerForStaticFilter` / `toughnessForStaticFilter`.
- "Spells cast this turn" is computed three ways. `hasControllerCastAnotherSpellThisTurn` counts a cast X in mana value
  (CR 202.3e); the `…Two/Three/FourOrMore…` queries don't; `AmountEvaluationService.countSpellsCastThisTurn` uses its own
  source-index logic.

Every new "if you have N or more …" card adds a record and a case instead of reusing an amount.

**Proposed direction.** Derive an `AmountContext` from any `ConditionContext`, so `AmountAtLeast` / `AtMost` / `Compare`
work in static, intervening-if, activation and casting contexts. Replace the twins with card-facing factories
(`Conditions.cardsInHandAtLeast(n)`), so the roughly 700 card usages change mechanically (`ControlsPermanentCount` alone is
in 202 card files). Do the same for one "player A's amount compared with player B's" condition. Estimated 1,500–2,500
lines removed.

**Prompt to start it:**

```
Do refactors-to-do.md entry 97: fold threshold conditions onto "amount compared with N". Read AGENTS.md,
agent-docs/ARCHITECTURE.md, agent-docs/PREDICATES_REFERENCE.md and agent-docs/architecture/effect-building-blocks.md. First
make AmountAtLeast/AtMost/Compare evaluate in every ConditionContext (static, intervening-if, activation, casting) by
deriving an AmountContext, with tests for each context. Then list every threshold condition with an amount twin, note
where the two compute differently (total power in static evaluation; spells cast this turn and cast X), add tests pinning
the rules-correct value, and fold the twins in batches behind factory methods, rewriting cards mechanically and deleting
the records and cases. Update agent-docs that list them. Run the affected card tests by FQCN. Don't commit.
```

---

<!--
Template — copy everything between the lines, give it the next number, and append above.

## N. <Short title>

**Status:** open · **Found:** YYYY-MM-DD, <context in which it was spotted>

**Problem.** <What's wrong / duplicated / fragile, with concrete file and method names.>

**Why it matters.** <Bugs it caused or could cause; concrete examples.>

**Proposed direction.** <Target design, kept short.>

**Prompt to start it:**

```
<A self-contained prompt that can be pasted to kick off the refactor.>
```
-->
