# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 1. Abuelo's Awakening puts its X +1/+1 counters after the return instead of entering with them

**Found:** 2026-12-13, doing refactors entry 40 (graveyard returns worded "Put N counters on it").

Abuelo's Awakening (LCI 1) reads "Return target artifact or non-Aura enchantment card from your graveyard to the
battlefield with X additional +1/+1 counters on it": the counters are entry counters (CR 122.6), part of the one entry
event. The card resolves `PutCountersEffect(Subjects.returned(), PLUS_ONE_PLUS_ONE, XValue())` as a separate step, so
an enters-with modifier and a put modifier both apply (under Hardened Scales it gets X + 1 from the put alone, and
Grumgully-style "enters with an additional counter" effects and entry triggers see no counters). The return's entry
counter fields only take a fixed `plusOneCounterCount`; the fix needs a `DynamicAmount` entry-counter option on
`ReturnCardFromGraveyardEffect`, instructed in `GraveyardReturnSupport.instructReturnCounters`.

---

## 2. "Attack a player other than you if able" is a hard refusal instead of one requirement among others

**Found:** 2026-12-14, refactors entry 55 run 2a (Kardur, Doomscourge; Maximum Carnage).

CR 508.1d makes the declaration legal when it obeys as many requirements as can be obeyed without breaking a restriction.
Goad (CR 701.15b) and `MustAttackEffect.attackingAPlayerOtherThanYouIfAble()` instead reach
`AttackLegalityService.mustAttackOtherPlayerIfAble`, which `CombatAttackService` treats as a restriction: it refuses an
attack on anything but another player whenever one can be attacked. That breaks with two players too. Say you control
Maximum Carnage after chapter I, and your opponent has used Gideon Jura's +2 targeting you. Each of your creatures has two
requirements it can't both obey: attack a player other than you (your opponent), or attack Gideon. Attacking either obeys two
of the three requirements, so both are legal, but the engine refuses the attack on Gideon. The fix counts the "other player"
part as one requirement in the attack-requirement maximization instead of a refusal. Test: the Maximum Carnage + Gideon Jura
case accepts both declarations.

---

## 3. A trigger that fires while an ability resolves is put on the stack and targeted before that ability finishes

**Found:** 2026-12-15, fixing `KaervekThePunisherTest` after refactors entry 70. Seen in the game log, not yet pinned by
a test.

CR 603.3 puts a triggered ability on the stack the next time a player would receive priority, so its targets are chosen
after the ability that made it trigger has finished resolving. When Kaervek the Punisher's ability casts the copy it
exiled and so commits a crime, the second Kaervek trigger is logged "targeting no cards" before the first ability's
"loses 2 life". The trigger is put on the stack and targeted mid-resolution. The stack order comes out the same, but a
target chosen then can differ: a card the resolving ability puts into a graveyard after the trigger can't be targeted.
Confirm it first with a test where the resolving ability creates a legal target after the trigger event, then move the
put-on-stack step to the next priority check for every trigger raised during a resolution.

---

## 4. A "reveal a [subtype] card or pay {N}" cost never lets the caster pay instead of revealing or beholding

**Found:** 2026-12-15, refactors entry 70 step 5 (Lys Alana Dignitary).

CR 601.2b has the caster announce which way to pay an additional cost, and to behold is to reveal a card from hand or
choose a permanent (CR 701.4a). `IncreaseOwnCastCostUnlessRevealSubtypeEffect` without `explicitSelection` waives the
{N} automatically whenever a matching card is in hand (or, behind a `ConditionalEffect`, a matching permanent is
controlled). Its Javadoc calls paying instead "never advantageous", but keeping a hand card hidden is the player's
choice to make. Affected, all with `explicitSelection` false: Lys Alana Dignitary, Wren's Run Vanquisher, Thunderherd
Migration, Surtland Elementalist, Squeaking Pie Sneak, Soulbright Seeker, Silvergill Adept, Sadistic Skymarcher,
Goldmeadow Stalwart, Flamekin Bladewhirl and Daring Buccaneer. Silvergill Mentor, Mudbutton Cursetosser and Kinsbaile
Aspirant already take an explicit selection. The fix moves the others to the explicit form, so the cast names the
revealed card or beheld object as an ADDITIONAL part and pays {N} when it names none.

---

## 5. Repeatable additional costs lose their discard and exile counts when combined, and an instant skips the discard check

**Found:** 2026-12-15, refactors entry 70 step 3. Latent: only the squad creatures Thrill-Kill Disciple (repeated
discard) and Ruthless Radrat (repeated graveyard exile) use these costs today.

`RepeatableAdditionalManaCost.combine`, used when a spell has more than one repeatable cost, builds its result with a
`repeatedGraveyardCardCount` of 0, so a combined Ruthless Radrat squad would be paid without exiling cards. It also
applies the largest `repeatedHandCardCount` to every option, so a combined cost would demand a discard for payments that
take none. Separately, the instant and sorcery branch of `SpellCastingService.playCardInternalImpl` validates
`validateRepeatableGraveyardExileCost` but not `validateRepeatableHandDiscardCost` before paying, while the permanent
branch validates both. An unpayable repeated discard on an instant would then be refused only after mana was paid,
which breaks a cast being all or nothing (CR 601.2h). The fix keeps each option's own counts in `combine` and adds the
missing check.

---

## 6. Library ninjutsu that can't be paid traps its player in the attacker choice

**Found:** 2026-12-20, refactors entry 75 (activation pipeline); reasoned from the code, no failing test yet.

Selecting Panglacial Shinobi during a library search offers library ninjutsu whenever an unblocked attacker exists
and nothing prohibits the ability (`LibraryChoiceHandlerService`, `AbilityActivationPipeline.isProhibited`); its mana
isn't asked. When the activation is then refused (its mana or an activation tax can't be paid),
`completeLibraryNinjutsuChoice` catches the refusal, opens the same attacker choice again and rethrows, and that
choice has no way to decline, so every answer is refused again. CR 602.2 returns an illegal activation to the moment
before it began: the search's card choice, where the player may take the card as a plain search result. The fix
returns to the search choice on a refusal (or offers declining the attacker choice), with a test that a player who
can't pay library ninjutsu's mana still finds the card.

---

## 7. An exile permission that only lets a card be cast still lets a land card be played

**Found:** 2026-12-20, refactors entry 77 (stage 77b); reasoned from the code, no failing test yet.

`CastingPermissionService.exileLandPlayPermitted` (used by `LandPlayLegality` for `playLandFromExile` and the exile
view) accepts the same exile permissions the old `playLandFromExile` did. Some of them say only "you may cast that
card" (e.g. Hostage Taker exiling Dryad Arbor), and a land is never cast (CR 305.1), so those must not allow a land
play; only "play" permissions may. The fix audits each exile permission source's Oracle text, records whether it says
"play" or "cast", and lets only "play" permissions admit a land, with a Hostage Taker / Dryad Arbor test.

---

## 8. "Cast spells as though they had flash" lets a creature land be played at instant speed

**Found:** 2026-12-20, refactors entry 77 (stage 77b).

`LandPlayLegality` lets a creature land be played outside a main phase when it may be played with flash timing, per
Dryad Arbor's ruling (FUT 174: a Dryad Arbor that gains flash, or that you may *play* as though it had flash, ignores
the land-timing rules on your turn). It asks `CastingPermissionService.canCastWithTiming`, which also counts grants
that only let *spells* be cast as though they had flash (Vedalken Orrery). Playing a land isn't casting a spell
(CR 305.1), so those grants must not apply. The fix separates "play as though it had flash" (Scout's Warning, Teferi,
Mage of Zhalfir granting flash) from "cast spells as though they had flash" for land plays, with an Orrery test.

---

## 9. A land played while an effect resolves doesn't pay that land's own play cost

**Found:** 2026-12-20, refactors entry 77 (stage 77b).

Glade of the Pump Spells reads "You have to pay {2}{G} to play this land", and `LandPlayLegality` now charges it for
plays from the hand, the graveyard, exile and the library top. Land plays made while an effect resolves (madness-style
plays, `CastCardEffect`'s "you may play that card", Djinn-style plays) still go through
`canPlayLandDuringResolution` and never ask for or pay that cost. The fix routes those plays through
`LandPlayLegality`'s cost check (or charges the cost there), with a test.

---

## 10. A hand-play bar on a modal double-faced card misses its back face

**Found:** 2026-12-20, refactors entry 77 (stage 77a); reasoned from the code, no failing test yet.

`CastingPermissionService.isCardPlayRestrictedInHand` asks `gameData.isCardPlayBarredInHand(card.getId(), …)`. When the
availability or the cast judges a modal double-faced card's back face through `getBackFaceCard()`, that face has its
own id, so a bar placed on the card (e.g. by an effect that says the card can't be played this turn) doesn't stop the
back face being cast or played. The fix asks the bar by the physical card's id, with a test.

---

## 12. An additional land-drop or life cost is paid before the mana half of a "[mana] or [life]" cost

**Found:** 2026-12-20, refactors entry 77 (stage 77h fix); reasoned from the code, no failing test yet.

`SpellCastingService.payAdditionalCosts` pays a land-drop cost and a "pay N life" additional cost before the mana half
of a "[mana] or [life]" additional cost. If that mana then can't be paid, only the mana pool is restored, so the player
keeps the earlier payments for a cast that never happened (CR 601.2h, 734.1). Only a card that combines those costs
shows it. The fix checks and prices the mana half before paying anything, as entry 77h did for waterbend and the
sacrifice and counter cost reductions.

---

## 13. A sacrifice that reduces a spell's cost may count a permanent that can't be sacrificed

**Found:** 2026-12-20, refactors entry 77 (stage 77h fix); not yet checked.

`SpellCastingService.validateSacrificeCreaturesForCostReduction` prices a `SacrificeCreaturesForCostReductionEffect`
reduction from every chosen permanent that passes its validation. It hasn't been checked whether a permanent that
"can't be sacrificed" is rejected there. If it isn't, the reduction counts a creature the sacrifice then skips. The fix
adds that check with a test.

2026-12-21, refactors entry 79: read, not yet tested. The validation checks only the effect's filter, not
`GameQueryService.canChooseToSacrificeForCosts`; `CastCostQuestions.reductionSacrifice` (the candidates the AI picks
from) does check it, so the two disagree.

---

## 14. A player can choose A Good Thing for their own sacrifice effect and sacrifice nothing

**Found:** 2026-12-22, card review of MB1 86 (A Good Thing).

A Good Thing says that spells and abilities its controller controls can't cause that player to sacrifice it. Under CR
608.2d a player can't choose an illegal or impossible option while an effect is applied, so when its controller's own
Abzan Advantage makes them sacrifice an enchantment, they must sacrifice another enchantment if they control one.

The engine builds the candidates in SacrificePermanentsEffectHandler (resolveSinglePlayer, resolveSelectedPlayers,
resolveUpToCount and sacrificeCandidates) with GameQueryService.cantBeChosenToSacrifice. That method checks only
cantBeSacrificed and cantBeChosen, never cantBeAffectedByOwnEffects. A Good Thing is therefore offered beside the other
enchantment. If it is chosen, DepartureService.isUnaffected keeps it on the battlefield and nothing is sacrificed.

The likely fix is to give the candidate check the controller of the resolving spell or ability and leave out permanents
for which cantBeAffectedByOwnEffects is true, at every place that offers a sacrifice choice to a resolving effect.
Sacrifices caused by an opponent's spell must still offer it.

The failing test is AGoodThingTest, "The controller's own sacrifice spell takes another enchantment, as A Good Thing
can't be chosen".

---

## 15. A Good Thing's protection from its controller's own effects is lost after a resolution pauses for a choice

**Found:** 2026-12-22, card review of MB1 86 (A Good Thing).

A Good Thing says that spells and abilities its controller controls can't destroy or exile it, or cause that player to
sacrifice it. This holds for the whole resolution of such a spell, including the steps after a player has made a choice,
and CR 101.2 gives the "can't" effect precedence.

PermanentRemovalService (removePermanentToExile, destroyPermanentToGraveyard, sacrificePermanentToGraveyard) and
DepartureService.isUnaffected pass GameData.currentlyResolvingControllerId to
GameQueryService.cantBeAffectedByOwnEffects. StackResolutionService clears that field when the resolution stops for
input, and EffectResolutionService doesn't set it again when the parked resolution resumes. The check then receives null
and returns false, so the protection is ignored. With Selective Obliteration, each player chooses a color and the exile
that follows takes its caster's own A Good Thing. Only
SacrificeOrDestroyChosenContinuation.performForcedSacrificeWithResolvingController restores the controller, and only for
forced sacrifices. Its forcedDestroy method has the same gap.

The likely fix is for these checks to use the controller of the resolving or parked entry, as
GameData.resolvingControllerForRulesEvents already does for rules events, including its exception for sacrifices paid as
a cost. Restoring currentlyResolvingControllerId on resume would need care, because EffectResolutionService uses its
null value to recognize a resumed resolution.

The failing test is AGoodThingTest, "The controller's own spell can't exile A Good Thing after players made choices
during its resolution".

---

## 16. A permanent that left the battlefield connives for the ability's controller instead of the player who last controlled it

**Found:** 2026-12-22, card review of MSH 44 (A.I.M. Scientists).

CR 701.50b says that if a permanent is no longer on the battlefield as an effect instructs it to connive, its last known
information determines which object connived and who controlled it. So if an opponent gains control of A.I.M. Scientists
while its enters trigger is on the stack and it then dies, that opponent draws and discards.

DrawDiscardAndConniveEffectHandler.connivingPlayerId looks up the permanent's current controller and, when the permanent
is gone, falls back to entry.getControllerId(), the controller of the ability. Its Javadoc calls that player the last
known controller, which is wrong whenever control changed before the permanent left. The same wrong player is stored in
PendingConnive and passed to ActionEvents.connived, so abilities that trigger on conniving also see the wrong
controller. Every card using DrawDiscardAndConniveEffect on its source or triggering permanent shares the fallback.

The likely fix is to remember the source permanent's controller as it leaves. PermanentRemovalService already takes the
source snapshot for stack entries at that point and records removed controllers for target and triggering permanents
(getRemovedPermanentControllers), but not for the source. connivingPlayerId should read that record before falling back
to the ability's controller.

The failing test is AIMScientistsTest, "The player who last controlled it connives when it was stolen and died before
the trigger resolves".

---

## 17. Connive goes on to its discard while its draw is still waiting for a dredge or other draw replacement choice

**Found:** 2026-12-22, card review of MSH 44 (A.I.M. Scientists).

CR 701.50a has the permanent's controller draw a card, then discard a card. A replacement of that draw, such as dredge
(CR 702.52a), is part of the draw instruction and has to be completed before the discard, and the instructions are
followed in the order written (CR 608.2c). A player who dredges Stinkweed Imp for A.I.M. Scientists' connive must be
able to discard the Imp and get the +1/+1 counter.

DrawDiscardAndConniveEffectHandler.connive calls applyDrawCards and then at once computes the discard amount from the
hand and calls resolveDiscardCards, without checking whether the draw stopped for a choice. DrawService opens the dredge
prompt as a GraveyardChoice, and the DiscardChoice begun right after it replaces it, because
InteractionState.beginInteraction overwrites the active interaction outside a nested prompt window. With cards in hand,
the player is never offered dredge, and discards without having drawn. With an empty hand, the discard amount is
computed as zero, so the connived event fires early and no discard follows once the dredge choice is answered. The
handler's extra draws from DrawBeforeConniveReplacementEffect are made in the same way.

The likely fix is to split connive into a draw step and a discard-and-counter step on the resolving entry, as
conniveOneAtATime already does with insertEffectsToResolve, so the second step runs and reads the hand only after the
draw's choices are answered.

The failing test is AIMScientistsTest, "Dredging instead of connive's draw finishes before the discard, which can
discard the dredged card".

---

## 18. A Killer Among Us's "Reveal the creature type you chose" cost can be paid by a player who didn't choose the type, or when no type was chosen

**Found:** 2026-12-22, card review of MKM 167 (A Killer Among Us).

A Killer Among Us's last ability costs "Sacrifice this enchantment, Reveal the creature type you chose". Its official
ruling (2024-02-02) says that only the player who secretly chose the creature type can reveal it, so another player who
gains control of the enchantment is unable to activate the ability. If no type was chosen, for example because the
enters ability was countered or is still on the stack, there is nothing to reveal and the cost is unpayable. CR 601.2h,
which CR 602.2b applies to activated abilities, says unpayable costs can't be paid.

RevealSourceChosenSubtypeCostHandler.canPay always returns true and its validate method is empty. Its pay method logs
the type if there is one and otherwise does nothing. The player who made the choice is never recorded:
SubtypeChoiceContinuation.sourceSubtype stores only the subtype in the permanent's choices. After Steal Enchantment, the
new controller can therefore sacrifice the enchantment, reveal the former controller's secret choice and put the
counters on a matching token. With no type chosen, the enchantment is sacrificed with no possible effect.

The likely fix is to follow RevealChosenPlayerCostHandler, which already handles the same wording for a chosen player.
Record who chose the subtype in ScopedChoices when SubtypeChoiceContinuation.sourceSubtype stores it, and have canPay
and validate in RevealSourceChosenSubtypeCostHandler reject the cost when no subtype was chosen or when the payer isn't
the chooser.

The failing tests are in AKillerAmongUsTest: "A player who gains control of the enchantment can't reveal the type its
former controller chose" and "The ability can't be activated when no creature type was chosen".

---

## 19. A reflexive ability that counts the mana value of revealed cards ignores a revealed card that has since entered the battlefield as a copy

**Found:** 2026-12-22, card review of DSC 353 (A Premonition of Your Demise).

A Premonition of Your Demise reveals the top two cards of its controller's library, puts them into their hand, and
creates a reflexive ability that deals damage equal to the total mana value of the nonland cards revealed. Players can
respond to that ability, so a revealed card can be cast and resolve before the damage is dealt. The amount is about the
cards that were revealed. A card that has left the hand by then should count with its last known information (CR
608.2h), so a revealed Clone counts 4 whatever it became afterwards.

The engine instead evaluates the amount when the damage ability resolves. AmountEvaluationService.revealedStat calls
GameQueryService.findCardById for each card the reveal step recorded, and skips a card that isn't found. For permanents,
findCardById compares only the id of Permanent.getCard(). When a creature enters as a copy,
PermanentCopierService.applyCloneCopy replaces that card with a newly created Card that has its own id, so the revealed
card is no longer found and contributes 0. With Vedalken Orrery, casting the revealed Clone in response and copying
Grizzly Bears makes the scheme deal 0 damage instead of 4.

A likely fix is to keep the mana value of each revealed card with the reveal step's outcome, or at the latest when
QueueReflexiveAbilityEffectHandler makes the reflexive ability, and to have revealedStat use that value once the card
has left the zone it was expected in. Looking the card up through Permanent.getOriginalCard() as well would fix the
Clone case, but it would still not be last known information in general.

The failing test is APremonitionOfYourDemiseTest, "A revealed Clone that enters as a copy in response still counts its
own mana value".

---

## 20. Aang, Airbending Master gives an experience counter for each creature that leaves the battlefield without dying instead of one for the whole event

**Found:** 2026-12-22, card review of TLE 74 (Aang, Airbending Master).

Aang, Airbending Master (TLE 74, TLE 171) says "Whenever one or more creatures you control leave the battlefield without
dying, you get an experience counter." An ability triggers only once each time its trigger event occurs (CR 603.2c), and
here the event is one or more creatures leaving, so creatures that leave at the same time must give a single experience
counter however many there are.

The constructor of AangAirbendingMaster registers the ability with
addTrigger(Triggers.leavesBattlefieldWithoutDying(Triggers.CREATURE, ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL), new
ExperienceCountersEffect(1)). That overload uses TriggerOptions.DEFAULT, whose multiplicity is EACH.
RulesEventPipeline.triggerObservers therefore puts a separate ability on the stack for every creature in the batch, and
only abilities with another multiplicity are gathered into one trigger. If Evacuation returns Aang and two other
creatures you control, you get three experience counters instead of one, and later upkeeps create too many Ally tokens.

The likely fix is to pass TriggerOptions.ONE_OR_MORE to that addTrigger call, as Dour Port-Mage does for its matching
ability.

The failing tests are in AangAirbendingMasterTest: "Gets one experience counter when Evacuation returns Aang and other
controlled creatures together" and "Gets one experience counter when one or more controlled creatures leave without
dying". The second one already existed but resolved only the first of the triggers, which hid the defect; it now
resolves all of them.

---

## 22. A delayed "transform this" ability transforms a permanent that already transformed and transformed back since the ability was created

**Found:** 2026-12-22, card review of TLA 203 (Aang, at the Crossroads // Aang, Destined Savior).

CR 701.27g says that if a delayed triggered ability of a permanent tries to transform that permanent, the permanent does
so only if it hasn't transformed or converted since that delayed triggered ability was created. Aang, at the Crossroads
(TLA 203) creates such an ability: "When another creature you control leaves the battlefield, transform Aang at the
beginning of the next upkeep." If Aang transforms and then transforms back before that upkeep, for example through two
Moonmists with Maskwood Nexus making his back face a Human, the delayed ability must do nothing.

TransformToBackFaceEffectHandler.resolve only returns early when the source is gone or isTransformed() is true at that
moment. A permanent that is front face up again passes that check and is transformed once more.
RegisterDelayedStepTriggerEffectHandler does not record the permanent's transformation sequence when it creates the
delayed ability, so the handler has nothing to compare. Archangel Avacyn's delayed transform uses the same
TransformToBackFaceEffect and is affected the same way.

The likely fix is to store the source's Permanent.getTransformationSequence() with the delayed ability as it is created,
for example in DelayedReferents, and have the transform instruction do nothing when the sequence has changed.
TransformSelfEffectHandler already makes this comparison against the stack entry's source snapshot, but for a delayed
ability the reference point has to be its creation, not the time it is put on the stack.

Failing test: AangAtTheCrossroadsTest, "The delayed trigger does nothing if Aang transformed and transformed back since
it was created".

---

## 23. Airbending a copy of a spell doesn't trigger "whenever you airbend" abilities

**Found:** 2026-12-22, card review of TLA 204 (Aang, Swift Savior // Aang and La, Ocean's Fury).

Aang, Swift Savior can airbend a target spell, and that spell can be a copy. CR 701.65a says that to airbend permanents
or spells the player exiles those objects, and CR 701.65b says that an ability that triggers whenever a player airbends
triggers when that player exiles one or more objects as a result of an instruction to airbend. A copy of a spell is such
an object. It is exiled, and only afterwards does it cease to exist as a state-based action (CR 704.5e, 707.10a). Avatar
Aang's "Whenever you waterbend, earthbend, firebend, or airbend" must therefore trigger, and the airbend must count
towards doing all four in a turn.

AirbendTargetPermanentEffectHandler.airbendSpell removes the copy from the stack and returns false for it, as its
Javadoc says on purpose. When the copy was the only target, resolve then never calls ActionEvents.bent, so no airbend
event occurs. A token permanent exiled by the same handler does count.

The likely fix is to return true from the copy branch of airbendSpell, still without exiling a card or granting a cast
permission, and to correct the Javadoc.

The failing test is AangSwiftSaviorTest, "Airbending a copy of a spell counts as airbending".

---

## 24. Airbending a spell cast with flashforward exiles it instead of putting it on the bottom of its owner's library

**Found:** 2026-12-22, card review of TLA 204 (Aang, Swift Savior // Aang and La, Ocean's Fury).

Boltfire's flashforward lets its owner cast it from exile for the flashforward cost, "Then put it on the bottom of your
library." Flashforward isn't in the Comprehensive Rules. The engine treats it like flashback, with the library's bottom
as the destination however the spell leaves the stack: CounterSupport.replaceFlashforwardDestination does this for
counter effects and ExileTargetSpellEffectHandler does it for spell exile, and BoltfireTest covers both, including Aven
Interrupter and Mindbreak Trap.

AirbendTargetPermanentEffectHandler.airbendSpell doesn't call that replacement. When Aang, Swift Savior airbends a
flashforward spell, the card goes to exile and its owner may cast it for {2}, instead of going to the bottom of the
library.

The likely fix is to call CounterSupport.replaceFlashforwardDestination in airbendSpell after the copy check, as
ExileTargetSpellEffectHandler does, and to return without exiling the card, granting the cast permission or raising an
airbend event for it, because a replaced event never happens (CR 614.6).

The failing test is AangSwiftSaviorTest, "An airbent flashforward spell goes to the bottom of its owner's library
instead of exile".

---

## 25. Activating a waterbend ability taps the first artifacts and creatures on the battlefield instead of letting the player choose

**Found:** 2026-12-22, card review of TLA 5 (Aang's Iceberg).

Aang's Iceberg has "Waterbend {3}: Sacrifice this enchantment. If you do, scry 2." CR 701.67a says that for each generic
mana in a waterbend cost, the player may tap an untapped artifact or creature they control rather than pay that mana. So
the player decides how many permanents to tap and which ones.

AbilityActivationService.payWaterbendCost makes both decisions itself. It asks minimumWaterbendTaps for the fewest taps
that leave an amount the mana pool can pay, then taps that many permanents from the front of the list of untapped
artifacts and creatures, in battlefield order. No prompt opens and the activation request has no field for the choice;
ActivationCosts.paidByRoute skips the cost, so no objects are chosen for it. With four untapped creatures and no mana,
the first three are always tapped, even if the player wanted to keep one of them as a blocker. With floating mana, the
player can't tap creatures to save that mana. Every activated waterbend ability is affected, for example those of Giant
Koi and Aang, Swift Savior. Casting a spell with a waterbend cost does let the player name the permanents.

The list payWaterbendCost taps from also differs from the one minimumWaterbendTaps counts: it leaves out the
isTapRestrictedUnlessAttacking check. A creature affected by Ood Sphere's "can't become tapped unless it is attacking"
effect can therefore be tapped for the cost if it comes first on the battlefield.

The likely fix is to choose the taps as other tap costs do, before anything is paid: take the candidates from
PermanentTapPaymentSupport.candidates, which already applies the tap restriction and the "can't be chosen" check, and
ask the player which to tap whenever there is a real choice, with the remaining mana checked against the pool.
refactors-to-do.md entry 99 proposes a WaterbendCostHandler that would be the natural place for this.

The failing test is AangsIcebergTest, "Waterbend lets its player choose which creatures to tap when more are untapped
than needed". It has not been run yet.

---

## 26. Creature types missing from CardSubtype, such as Sloth, are dropped from cards and can't be chosen

**Found:** 2026-12-22, card review of TLE 212 (Aardvark Sloth).

Aardvark Sloth's type line is Creature — Sloth Beast, and Sloth is one of the creature types listed in CR 205.3m. The
card must have both types, and a player told to choose a creature type must be able to choose Sloth.

CardSubtype has no SLOTH constant. TypeLineParser.parse builds its subtype map from CardSubtype.values(), and a word it
can't find is only logged at fine level and skipped, so Aardvark Sloth is loaded as just a Beast.
PlayerInputService.beginSubtypeChoice and beginSpellCreatureTypeChoice also build their options from
CardSubtype.values(), so Sloth is never offered. With Adaptive Automaton, a player can't choose Sloth to give Aardvark
Sloth +1/+1. Effects that grant or count every creature type miss it too.

The same gap affects other types in the CR 205.3m list that have no constant, including Skunk, Slith, Spellshaper, Mole,
Weasel, Platypus, Possum, Porcupine, Capybara, Jellyfish, Mongoose and Wolverine.

The likely fix is to add SLOTH and the other missing CR 205.3m creature types to CardSubtype, and to bump
StoredSet.CONVERSION_VERSION so that the stored sets are mapped again.

The failing test is AardvarkSlothTest, "Aardvark Sloth gets the bonus for creatures of the chosen type when Sloth is
chosen".

---

## 30. Abandoned Sarcophagus exiles a dying permanent that had lost its cycling ability instead of letting it go to the graveyard

**Found:** 2026-12-22, card review of HOU 158 (Abandoned Sarcophagus).

Abandoned Sarcophagus exiles a card that has a cycling ability if it would be put into your graveyard from anywhere and
it wasn't cycled. Its official ruling of 2017-07-14 says that a nontoken permanent that lost cycling while it was on the
battlefield goes to your graveyard. An effect that removes abilities applies in layer 6 (CR 613.1f), so a Lurching
Rotbeast under Turn to Frog has no cycling ability when it dies.

The engine exiles it anyway. GraveyardService.graveyardExileApplies uses the replacement's permanentFilter for a move
from the battlefield only when one is set. Abandoned Sarcophagus sets only a cardFilter, so the method matches
CardHasCyclingPredicate against the moving card. PredicateEvaluationService answers that predicate from the card's
printed hand abilities, and the battlefield snapshot, which records that the permanent lost its printed abilities, is
never consulted.

A likely fix is to judge a card leaving the battlefield by the permanent as it last existed there. For example, give the
replacement a permanent filter for having a cycling ability that is false when the snapshot lost its printed abilities
or was face down and that reads the snapshot's current card, and use the permanentsAndCards form with unlessCycled in
AbandonedSarcophagus. Tokens must stay excluded.

Failing test: AbandonedSarcophagusTest, "A creature that lost cycling on the battlefield goes to the graveyard when it
dies". It was added from reading the code and has not been run locally.

---

## 31. "Whenever a creature dealt damage by this creature this turn dies" doesn't trigger when the creature that dies is the source itself

**Found:** 2026-12-22, card review of ISD 85 (Abattoir Ghoul).

Abattoir Ghoul says "Whenever a creature dealt damage by this creature this turn dies, you gain life equal to that
creature's toughness." The wording doesn't say "another creature", so a Ghoul that dealt damage to itself, as with
Justice Strike ("Target creature deals damage to itself equal to its power") or by fighting itself (CR 701.14c), is a
creature dealt damage by it. Leaves-the-battlefield abilities look back in time (CR 603.10a), so the ability triggers on
the Ghoul's own death and its controller gains 2 life.

The engine never triggers it. The self-damage is recorded on the permanent by
GraveyardService.recordCreatureDamagedByPermanent, but TriggerIndex.observerCandidates leaves the departed permanent out
of the observers of its own departure, so its abilities are matched only as the moving object's, through
TriggerMatcher.relatesToItself. That method requires ObjectRelation.includesThis(), which returns false for
DAMAGED_BY_THIS, and it never looks at the damage record. Every card using
Triggers.creatureDies(ObjectRelation.DAMAGED_BY_THIS) shares this path, such as Sengir Vampire, though it only matters
where the effect does something after the source has died.

The likely fix is in TriggerMatcher.relatesToItself: for DAMAGED_BY_THIS on a permanent leaving the battlefield, match
when the departed permanent's getPermanentIdsThatDealtDamageThisTurn() contains its own id and the trigger's filter
matches. Simply adding DAMAGED_BY_THIS to includesThis() would be wrong, because the ability would then trigger on every
death of its source, damaged by itself or not.

The failing test is AbattoirGhoulTest, "Gains life equal to its own toughness when it dies after dealing damage to
itself".

---

## 32. A card milled into the library by a replacement effect is not seen by "if a card was milled this way"

**Found:** 2026-12-22, card review of INR 52 (Aberrant Researcher // Perfected Form).

Aberrant Researcher (INR 52) says "mill a card. If an instant or sorcery card was milled this way, transform this
creature." Its official ruling of 2016-04-08 says that if a replacement effect causes the top card of the library to go
to a zone other than the graveyard, Aberrant Researcher still transforms if that card was an instant or sorcery card.
With Wheel of Sun and Moon enchanting its controller, the milled card is revealed and put on the bottom of the library,
and the creature should still transform.

The engine doesn't transform it. MillEffectHandler.resolve mills through
GraveyardService.resolveMillPlayerIncludingExiled, and GraveyardService.millCards then keeps only cards that entered the
graveyard or are found in exile. A card put on the bottom of the library is dropped, so the MILL step recorded by
MillEffectHandler.recordMilled is empty and HappenedThisWay.toACard(StepKind.MILL, ...) fails in
ConditionEvaluationService.isMet. Other cards that ask whether a card of some kind was milled this way through the same
step are affected in the same way.

CR 701.17c limits an effect to finding a milled card in a public zone, so effects that move or cast the milled card
should keep the present filter. The likely fix is to have the MILL step also record every card in the mill event,
including those a replacement moved to a hidden zone, and have only the "was milled this way" condition read that full
list. GraveyardService.resolveMillPlayerAndReturnAllMilledCards already returns such a list for other effects.

Failing test: AberrantResearcherTest, "Transforms when the milled instant is put on the bottom of the library instead".

---

## 33. A permanent that enters under the control of an opponent of your choice still does so after losing that ability

**Found:** 2026-12-22, card review of SLD 2202 (Abby, Merciless Soldier).

Abby, Merciless Soldier says "Abby enters under the control of an opponent of your choice." That is a replacement effect
from the permanent's own static ability. CR 614.12 says to determine which such effects apply by checking the
permanent's characteristics as it would exist on the battlefield, including continuous effects that already exist and
would apply to it. With Humility on the battlefield Abby would have no abilities there, so the replacement doesn't apply
and she enters under her caster's control. Xantcha, Sleeper Agent uses the same static effect and is affected too.

ChooseOpponentGainsControlOfSourceEffectHandler.resolveEnteringController only checks that the permanent is not face
down and that its card's getStaticEffects() contains the effect. It never checks whether the entering permanent has lost
its printed abilities, so Abby goes to the opponent anyway.

The likely fix is to return the intended controller when GameQueryService.hasLostPrintedAbilitiesAsEntering is true for
that controller and permanent, as BattlefieldPlacementService already does for other entry replacements.

The failing test is AbbyMercilessSoldierTest, "Abby enters under her caster's control when creatures lose all
abilities".

---

## 35. Manifest dread puts a card onto the battlefield even when Grafdigger's Cage stops creature cards in libraries from entering

**Found:** 2026-12-22, card review of DSK 42 (Abhorrent Oculus).

Abhorrent Oculus manifests dread at the beginning of each opponent's upkeep. A manifested card is a 2/2 face-down
creature card (CR 701.40a), and if a rule or effect prohibits that face-down object from entering the battlefield, the
card isn't manifested and remains in its previous zone (CR 701.40f). Manifest dread then puts the cards that were looked
at but not manifested into the graveyard (CR 701.62a). With Grafdigger's Cage on the battlefield, nothing should be
manifested and both cards should go to the graveyard, whatever their types.

The engine manifests the chosen card anyway and puts only the other one into the graveyard.
LibraryChoiceHandlerService.completeLibraryRevealChoice hands a manifest choice to resolveManifestChoice and returns
before it reaches the check for blocked cards. resolveManifestChoice calls
ManifestService.manifestCardAndReturnPermanent, which never asks GameQueryService.isManifestBlockedFromZone.
ManifestService.manifestTopCard and the cloak path do ask it. The same applies to the other cards that manifest through
this choice, and to other CardsCantEnterBattlefieldFromZonesEffect sources that cover creature cards in libraries.

The likely fix is for resolveManifestChoice to check isManifestBlockedFromZone with Zone.LIBRARY before it manifests.
When the card is blocked, a manifest dread choice should put both cards into the graveyard, record no manifested
permanent and still fire the "manifests dread" event (CR 701.62b). A choice that doesn't put the rest into the graveyard
should leave the blocked card in the library.

The failing test is in AbhorrentOculusTest: "With Grafdigger's Cage on the battlefield, nothing is manifested and both
cards go to the graveyard".

---

## 36. A player can choose a creature token protected by The Master, Multiplied for their own "sacrifice a creature" trigger and sacrifice nothing

**Found:** 2026-12-22, card review of THS 75 (Abhorrent Overlord).

The Master, Multiplied says that triggered abilities its controller controls can't cause that player to sacrifice or
exile creature tokens they control. Under CR 608.2d a player can't choose an illegal or impossible option while an
effect is applied, so when Abhorrent Overlord's upkeep trigger makes that player sacrifice a creature, they must
sacrifice a nontoken creature if they control one that can be sacrificed.

SacrificePermanentsEffectHandler.resolveSinglePlayer sends a bare creature filter for one player to
DestructionSupport.performSacrificeCreatureForPlayer. That method collects the candidates with
GameQueryService.cantBeChosenToSacrifice only. It never checks isCreatureTokenProtectedFromResolvingTriggeredAbility,
which every other candidate list in SacrificePermanentsEffectHandler does check. The Harpy tokens are therefore offered
beside the nontoken creatures. If one is chosen, DepartureService treats it as unaffected and keeps it on the
battlefield, so nothing is sacrificed.

The likely fix is to add the isCreatureTokenProtectedFromResolvingTriggeredAbility check to the candidate filter in
DestructionSupport.performSacrificeCreatureForPlayer, so that the prompt, the automatic sacrifice of a lone candidate
and the case with no candidates all leave protected tokens out. Triggers controlled by an opponent must still be able to
take the tokens, which that check already allows.

The failing test is AbhorrentOverlordTest, "Harpies protected by The Master, Multiplied can't be chosen for the upkeep
sacrifice".

---

## 37. A multi-target return from graveyards to the battlefield still returns a targeted card that left the graveyard and came back

**Found:** 2026-12-22, card review of ECC 7 (Aberrant Return).

Aberrant Return (ECC 7) puts one, two, or three target creature cards from graveyards onto the battlefield. An object
that changes zones becomes a new object (CR 400.7), and a target that's no longer in the zone it was in when it was
targeted is illegal (CR 608.2b). So if a targeted card is returned to the battlefield in response and dies again before
the spell resolves, the card now in the graveyard is not the target and must stay there. If that was the only target,
the spell doesn't resolve.

The engine returns it anyway. GameData.recordGraveyardTargetVersions records each target card's graveyard stay on the
stack entry, and StackEntry.isTargetCardSameGraveyardObject compares it, but only
GraveyardReturnSupport.processTargetedGraveyardTargets and ExileCardsEffectHandler ask it.
ReturnTargetCardsFromGraveyardToBattlefieldEffectHandler finds each target by card id alone, both in
resolveFromAllGraveyards and in resolveForController, so every card using
ReturnTargetCardsFromGraveyardToBattlefieldEffect is affected. TargetLegalityService.isTargetCardLegalOnResolution also
only checks that a card with that id is in a graveyard, so a spell whose only target did this isn't removed from the
stack as having no legal target.

The likely fix is to make TargetLegalityService.isTargetCardLegalOnResolution return false for a graveyard card when
entry.isTargetCardSameGraveyardObject(cardId, gameData.graveyardEntryVersion(cardId)) is false, and to skip such a card
in both target loops of ReturnTargetCardsFromGraveyardToBattlefieldEffectHandler and in its
resolveRandomTwoAndPutRestOnBottom, so the remaining legal targets still return.

The failing test is in AberrantReturnTest: "Doesn't return a targeted card that left the graveyard and came back before
resolution". It has not been run yet.

---

## 38. A modal triggered ability can choose a mode that targets a graveyard card while cards in graveyards can't be targeted

**Found:** 2026-12-22, card review of MH2 1 (Abiding Grace).

Abiding Grace says "At the beginning of your end step, choose one — You gain 1 life; or return target creature card with
mana value 1 from your graveyard to the battlefield." Under CR 603.3c and CR 700.2b, a mode that would be illegal
because no legal target can be chosen can't be chosen. With Ground Seal or Silent Gravestone on the battlefield no card
in a graveyard can be targeted, so the return mode must not be offered and only the gain-life mode is available.

The engine offers and accepts the return mode anyway. TriggeredAbilityQueueService.hasLegalTriggeredModeTarget, which
filters the modes offered, counts the graveyard cards that match the mode's filter but never asks
GameQueryService.canGraveyardCardsBeTargeted. TriggerTargetCollector.hasLegalGraveyardTarget, which
TriggeredModalChoiceContinuation.validate reaches through hasLegalModeTargets, has the same omission. After the mode is
chosen, TriggeredAbilityQueueService.processNextSpellGraveyardTargetTrigger does apply the restriction, finds no
candidates and drops the ability, so the controller gets neither mode. Any other modal triggered ability with a mode
that requires a target card in a graveyard goes through the same checks.

The likely fix is to treat a mode that requires a graveyard target as having no legal target in both methods when
canGraveyardCardsBeTargeted returns false. Sharing one candidate check with processNextSpellGraveyardTargetTrigger would
also cover its other targeting restrictions, such as isLandCardTargetRestricted.

The failing test is AbidingGraceTest, "Reanimation mode can't be chosen while cards in graveyards can't be targeted".

---

## 39. A modal double-faced creature with an instant or sorcery back face can become prepared

**Found:** 2026-12-22, card review of SOS 170 (Abigale, Poet Laureate // Heroic Stanza).

CR 723.3a says a permanent can't gain the prepared designation unless it has a prepare spell, and CR 723.2a defines a
prepare spell as the inset frame of a preparation card. The back face of a modal double-faced card is not one, so when
Skycoach Waypoint's "Target creature becomes prepared" targets Flamescroll Celebrant (its back face is the instant Revel
in Silence), nothing should happen.

PreparedSupport.hasPrepareSpell returns true for every card whose getBackFaceCard() is an instant or sorcery, unless the
card has an AdventureCast casting option. It never looks at Card.isModalDoubleFaced(). PreparedSupport.preparePermanent
therefore marks Flamescroll Celebrant prepared, exiles a copy of Revel in Silence and gives the creature's controller
permission to cast it. The same check is used by every effect that prepares a creature other than its source, such as
those of Biblioplex Tomekeeper and Codie, Ravenous Codex.

The likely fix is for hasPrepareSpell to return false for a modal double-faced card, or better, to recognise a prepare
spell by an explicit marker on preparation cards instead of inferring it from the back face's card type.

The failing test is AbigalePoetLaureateHeroicStanzaTest, "A modal double-faced creature with an instant back face has no
prepare spell and can't become prepared". It has not been run locally.

---

## 40. "When this creature dies, return it" returns no card of a melded creature and only one card of a mutated creature

**Found:** 2026-12-22, card review of M19 85 (Abnormal Endurance).

Abnormal Endurance gives a creature "When this creature dies, return it to the battlefield tapped under its owner's
control." If an effect can find the new object that a melded permanent becomes as it leaves the battlefield, it finds
both cards and takes the same action on each of them (CR 713.8c). The same is true of all the components of a merged
permanent (CR 731.3c). A Chittering Host that dies with this ability must therefore return both Graf Rats and Midnight
Scavengers, each tapped.

The ability names its card with Subjects.sourceObjectCard(), which SubjectResolutionService.sourceObjectCard resolves to
at most one card: the original card of the source permanent's snapshot. For a melded permanent that is the meld result
card created by MeldWithNamedCreatureEffectHandler.meld. That card never goes to a graveyard, because the two component
cards are put there instead, so the lookup finds nothing and neither card returns. For a creature merged by mutate, the
original card is the creature that was mutated onto, so only that component can return and the other cards stay in the
graveyard. Every card that returns or moves "it" from a dies trigger through this subject is affected, including
Supernatural Stamina, Undying Malice, Feign Death, Fake Your Own Death and Not Dead After All.

The likely fix is to have CardSubject.SourceObjectCard name every card in the snapshot's cardsLeavingBattlefield() for
an ability that triggered as its own permanent left the battlefield, each in the graveyard stay that event gave it.
ZoneChangeRequests already records those cards and stays for abilities about the enchanted permanent, which is how False
Demise returns both cards; it would need to record them for the object's own dies trigger too.

The failing test is AbnormalEnduranceTest, "When a melded creature dies, both cards that represented it return tapped".
It was not run during the review; the defect was confirmed by reading the code.

---

## 41. "You may draw a card. If you do, discard a card" is still offered to a player who can't draw, and accepting it makes them discard without drawing

**Found:** 2026-12-22, card review of KTK 159 (Abomination of Gudul).

Abomination of Gudul says "Whenever this creature deals combat damage to a player, you may draw a card. If you do,
discard a card." CR 121.3 says that if an effect says a player can't draw cards and another effect offers that player
the choice to draw a card, the player can't choose to do so, and CR 608.2d says a player can't choose an impossible
option. With Spirit of the Labyrinth on the battlefield and a card already drawn this turn, the draw can't be chosen, so
there is no discard either.

The card is built as a MayEffect around SequenceEffect.of(DrawCardEffect, DiscardEffect), with nothing linking the
discard to the draw. MayEffectHandler checks DrawService.isDrawPrevented before offering an optional draw, but both of
its checks are skipped when the local drawThenDiscard is true, which is the case whenever a DiscardEffect is a direct
step of the sequence. The comment there treats the discard as a separate instruction that is followed even though the
draw is impossible. That reasoning was written for "you may draw a card, then discard a card" (Visitor from Planet Q),
and it is wrong for the "If you do" wording. The choice is offered, the draw does nothing and the discard still happens.

The same composition is used by other cards with this wording, including Duelist of the Mind, Sage of the Falls,
Skyswimmer Koi, Transplant Theorist, Projektor Inspector and Rook Turret. The agent-docs entries for loot effects
recommend it for the "If you do" wording too. Baral, Chief of Compliance avoids the problem by wrapping the discard in a
ConditionalEffect on HappenedThisWay.drew(), which also makes the handler's draw check apply.

The likely fix is to let the handler tell the two wordings apart, so that an "if you do" sequence is not offered when
the draw is prevented, and to correct the affected cards and the docs. Copying Baral's condition as it stands needs
care: CR 118.12 makes "if you do" depend on whether the player chose the action, whatever events actually occurred, so a
player who chooses to draw and dredges instead must still discard, while HappenedThisWay.drew() reads the cards actually
drawn.

The failing test is AbominationOfGudulTest, "A player who can't draw another card this turn isn't offered the draw and
doesn't discard".

---

## 42. A permanent that entered this turn and then became a copy of a power-up creature doesn't get the power-up discount

**Found:** 2026-12-22, card review of MSH 198 (Abomination, Terrifying Titan).

Power-up reduces the ability's cost by the permanent's mana cost if this permanent entered this turn (CR 702.193a). A
permanent that becomes a copy while on the battlefield is still the same permanent and hasn't entered again (CR 707.4),
so one that entered this turn still qualifies. When Impossible Man enters and becomes a copy of Abomination, Terrifying
Titan in the same turn, its copied power-up ability should cost {2}{R/G}.

AbilityActivationService.effectiveAbilityManaCostForPayment applies the reduction only if EntryHistory.entered finds
permanent.getCard().getId() among the cards that entered this turn. PermanentCopierService.applyCloneCopy gives the
permanent a newly created Card with its own id, while the turn history keeps the id of the card it entered as. The
lookup fails, and the engine charges the full {5}{R/G}{R/G}. This affects every power-up card copied this way.

The likely fix is to also check the id of permanent.getOriginalCard(), as
PredicateEvaluationService.enteredBattlefieldThisTurn already does, or to share that check.
AttackLegalityService.canAttackAsThoughHaste makes the same lookup by current card id only and should use the shared
check too.

The failing test is AbominationTerrifyingTitanTest, "A permanent that entered this turn and then became a copy of
Abomination gets the power-up discount".

---

## 43. A creature suspected after it lost all abilities doesn't gain menace or "can't block"

**Found:** 2026-12-22, card review of MKM 2 (Absolving Lammasu).

A suspected permanent has menace and "This creature can't block" for as long as it's suspected (CR 701.60c), and the
official rulings for Absolving Lammasu (MKM 2) say a creature gains both when an effect suspects it. Adding and removing
abilities both happen in layer 6 (CR 613.1f), in timestamp order (CR 613.7), and an effect from a resolving spell or
ability gets its timestamp when it is created (CR 613.7b). So an earlier "loses all abilities" effect doesn't remove the
abilities of a creature that is suspected later. Only a later one does.

The engine ignores that order. Permanent.suspected is a plain boolean without a timestamp. The CharacteristicState
constructor seeds menace for a suspected permanent among its printed keywords, so CharacteristicState.loseAllAbilities
clears it whichever came first. GameQueryService.hasSuspectedAbilities, which BlockLegalityService reads for "can't
block", returns false whenever any effect makes the permanent lose all abilities. If Turn to Frog resolves on a creature
and Absolving Lammasu's death ability then suspects it, the creature is marked suspected but has no menace and can
block. Every card that suspects is affected, as are lasting ability removers such as Frogify.

The likely fix is to record a timestamp when a permanent becomes suspected, grant menace and the block restriction in
layer 6 at that timestamp, and have hasSuspectedAbilities read the layered result or compare the timestamps. The
timestamp must also be copied with the permanent and be part of the hash in LayerSystemService.hashPermanent. Failing
test: AbsolvingLammasuTest, "A creature suspected after losing all abilities has menace and can't block".

---

## 44. Absorb Identity doesn't make noncreature Shapeshifters you control become copies of the returned creature.

**Found:** 2026-12-22, card review of KHM 383 (Absorb Identity).

Absorb Identity says "You may have Shapeshifters you control become copies of that creature until end of turn." It
doesn't say "creature". CR 109.2 says that a description using a subtype without the word "card" means a permanent of
that subtype on the battlefield, and CR 308.2 gives kindreds the same subtypes as creatures. Firdoch Core is a Kindred
Artifact with the Shapeshifter subtype and changeling (CR 702.73a), so it should become a copy even while it isn't a
creature. The official ruling also says that either all Shapeshifters you control become copies or none of them do.

The AbsorbIdentity constructor builds the affected-permanent predicate from PermanentIsCreaturePredicate,
PermanentHasSubtypePredicate(CardSubtype.SHAPESHIFTER) and PermanentControlledBySourceControllerPredicate.
EachOtherPermanentMatchingPredicateBecomesCopyOfTargetPermanentUntilEndOfTurnEffectHandler.resolve copies only onto
permanents that match all three, so a noncreature Shapeshifter is skipped and stays what it was.

The likely fix is to remove PermanentIsCreaturePredicate from the shapeshiftersYouControl predicate in AbsorbIdentity.
The target predicate should still require a creature.

The failing test is in AbsorbIdentityTest: "A noncreature Shapeshifter you control also becomes a copy".

---

## 45. Haunt exiles a card that left the graveyard and came back before the haunt ability resolved

**Found:** 2026-12-22, card review of GPT 1 (Absolver Thrull).

Absolver Thrull (GPT 1) has haunt: when it's put into a graveyard from the battlefield, exile it haunting target
creature (CR 702.55a). An ability that attempts to do something to the card that left the battlefield checks for it only
in the first zone it went to (CR 603.6c), and an object that changes zones becomes a new object (CR 400.7). So if the
card is put on top of its owner's library with Reclaim in response and then milled back into the graveyard, the haunt
ability can no longer find it and it must stay in the graveyard.

The engine exiles it anyway. TriggeredAbilityStackService.ownZoneChangeRecord records the graveyard stay the death put
the card in, and StackEntry.sourceCardGraveyardEntryVersion returns it, but HauntEffectHandler.resolve never compares it
with the card's current stay. It looks the card up by id alone with GameQueryService.findCardInGraveyardById, exiles it
and records it as haunting the target. Its last ability then triggers when that creature dies. Every card using
HauntEffect is affected, including Blind Hunter, Exhumer Thrull and Orzhov Pontiff. By reading, the graveyard branch of
ExileSourcePermanentHauntingTargetEffectHandler.resolve has the same gap.

The likely fix is to return early in HauntEffectHandler.resolve when entry.sourceCardGraveyardEntryVersion() is recorded
(0 or more) and differs from gameData.graveyardEntryVersion(cardId), as PersistReturnEffectHandler does, and to add the
same check to the graveyard branch of ExileSourcePermanentHauntingTargetEffectHandler.

The failing test is in AbsolverThrullTest: "Haunt doesn't exile the card if it left the graveyard and came back before
resolution". It has not been run yet.

---

## 46. Absorbing Man and Titania doesn't double damage dealt by a creature source that isn't a permanent, such as a cycled creature card

**Found:** 2026-12-22, card review of MSC 510 (Absorbing Man and Titania).

Absorbing Man and Titania says "Double all damage that creature sources you control would deal." It names creature
sources, not creatures, so it isn't limited to permanents. The source of damage is the object that dealt it (CR 120.7),
and when something asks for the controller of a card that is neither a permanent nor a spell, its owner is used instead
(CR 108.4a). When you cycle Jund Sojourners and have it deal 1 damage to any target, the source is a creature card you
own in your graveyard, so it should deal 2 damage.

The engine deals the undoubled 1 damage. The AbsorbingManAndTitania constructor adds the no-argument
DoubleDamageFromCreaturesEffect, whose sources are Subjects.creaturesYouControl() and whose spellSourceFilter is null.
That form is right for Gratuitous Violence's "a creature you control", but not for "creature sources". The cycling
trigger has no source permanent, so GameQueryService.controllerDamageMultipliers relies on matchesSpellDamageSource,
which returns false when the spell filter is null.

The likely fix is to build the effect with DoubleDamageFromCreaturesEffect.fromSourcesYouControl(new
PermanentIsCreaturePredicate(), new CardTypePredicate(CardType.CREATURE)), the form Calamity Bearer uses for "a Giant
source you control". Creature spells and creature cards that deal damage would then be doubled along with creature
permanents.

Failing test: AbsorbingManAndTitaniaTest, "Doubles damage dealt by a creature card you cycled".

---

## 47. A perpetual change to what a card costs to cast also changes its plot cost

**Found:** 2026-12-22, card review of YMID 12 (Absorb Energy).

Absorb Energy makes cards in hand perpetually gain "This spell costs {1} less to cast." That ability changes only the
cost of casting the spell. Plotting a card is a special action in which its owner exiles it from their hand and pays its
plot cost (CR 702.170a, 702.170b, 116.2k). No spell is cast, so the plot cost must stay as printed.

The engine applies the perpetual change to the plot cost as well. SpellCastingService.plotCardFromHand asks
CastingCostService.getPlotCostModifier for the generic adjustment, which runs getCastCostModifierFromCurrentState with
plottingFromHand set to true. That method skips the card's own static cost changes and the battlefield modifiers unless
they are marked plotFromHandOnly, but it adds PerpetualCardCastCostSupport.changeFor(gameData, card) unconditionally. A
Djinn of Fool's Fall discounted by Absorb Energy can therefore be plotted for {2}{U} instead of {3}{U}. Every other
effect that writes to the same store is affected too, and a perpetual increase wrongly makes plotting more expensive.
CastingCostService also uses getPlotCostModifier when it works out what the player can afford, so that check uses the
same wrong cost.

The likely fix is to add the perpetual change in getCastCostModifierFromCurrentState only when plottingFromHand is
false.

The failing test is AbsorbEnergyTest, "The perpetual discount doesn't reduce a card's plot cost, because plotting isn't
casting".

---

## 48. An ability with a single graveyard target still resolves when the targeted card left the graveyard and came back

**Found:** 2026-12-22, card review of ACR 79 (Abstergo Entertainment).

Abstergo Entertainment (ACR 79) has "{3}, {T}, Exile Abstergo Entertainment: Return up to one target historic card from
your graveyard to your hand, then exile all graveyards." An object that changes zones becomes a new object (CR 400.7),
and a target that's no longer in the zone it was in when it was targeted is illegal; if all targets are illegal, the
ability doesn't resolve (CR 608.2b). So if the targeted card leaves the graveyard and is put back there in response, it
must stay in the graveyard and no graveyard may be exiled.

The engine returns the card and exiles all graveyards anyway. When the target is announced as a single target id with
the graveyard as its zone, AbilityStackEntryFactory stores it in the stack entry's targetId.
GameData.recordGraveyardTargetVersions records the graveyard stay only of the cards in targetCardIds, so nothing is
recorded for this target. The resolution check in TargetLegalityService (its Zone.GRAVEYARD branch for the entry's
targetId, and the matching branch of isPrimaryTargetLegalOnResolution) only asks whether a card with that id is in a
graveyard and still matches the filter. GraveyardReturnSupport.resolvePreTargetedById then finds the card by id as well.
Other abilities and spells that keep their one graveyard target in targetId go through the same checks.

This is related to the entry about multi-target returns from graveyards to the battlefield (Aberrant Return), but it is
a separate path: that entry's fix changes isTargetCardLegalOnResolution, which reads the recorded stays of
targetCardIds, and would not affect a target held in targetId.

The likely fix is to make GameData.recordGraveyardTargetVersions also record the stay of targetId when the entry's
target zone is the graveyard, and to have both Zone.GRAVEYARD branches in TargetLegalityService treat the target as
illegal when StackEntry.isTargetCardSameGraveyardObject returns false for the card's current graveyard entry version.

The failing test is in AbstergoEntertainmentTest: "Doesn't resolve if the targeted card left the graveyard and came back
before resolution". It has not been run yet.

---

## 49. Abstract Performance doesn't let its controller cast a land card's Adventure from the other pile

**Found:** 2026-12-22, card review of SOC 17 (Abstract Performance).

Abstract Performance says "You may cast a spell from among them without paying its mana cost." A land card with an
Adventure, such as Zanarkand, Ancient Metropolis // Lasting Fayth, can be cast as its Adventure this way: when casting
an adventurer card as an Adventure, only the alternative characteristics are evaluated to see if it can be cast (CR
716.3a, 601.3e), and the official rulings on Zanarkand say that effects letting a player cast a spell without paying its
mana cost may be applied to the Adventure.

GraveyardReturnSupport.completeAbstractPerformancePileChoice builds the offer from the pile's cards with
!card.hasType(CardType.LAND), which looks only at the card's normal characteristics. The land is left out of the offer,
and when the pile's other cards are lands too the whole pile goes to the hand with no offer.
LibraryChoiceHandlerService.handleCastOneAndPutRestIntoHandChoice has the same gap: it judges the chosen card with
freeCastRefusal on the card itself, not on its Adventure face.

The likely fix is to filter the offer with CastingPermissionService.castPermissionReaches, which already accepts a land
with an Adventure, and to have handleCastOneAndPutRestIntoHandChoice use castableFaces, as discover does, and pass those
faces to castThroughSession.

The failing test is AbstractPerformanceTest, "A land card with an Adventure in the other pile may be cast as its
Adventure (CR 716.3a)".

---

## 50. Abstract Performance puts the chosen pile into the graveyard as a separate event for each card

**Found:** 2026-12-22, card review of SOC 17 (Abstract Performance).

Abstract Performance says "Put that pile into your graveyard", which moves all the pile's cards at once (CR 608.2f). An
ability that triggers whenever one or more cards are put into a graveyard triggers only once for that event (CR 603.2c).
The official ruling on The Gitrog Monster says that its last ability triggers only once if multiple land cards are put
into your graveyard at once.

GraveyardReturnSupport.completeAbstractPerformancePileChoice loops over the chosen pile and calls
GraveyardService.addCardToGraveyard for each card without opening a rules event batch around the loop. The method runs
from the opponent's answer in MayAbilityHandlerService, outside the batch EffectResolutionService opens around an
effect's handler, so each call closes a batch of its own. RulesEventPipeline then matches a "one or more" ability once
per card: with The Gitrog Monster on the battlefield, a chosen pile of four lands draws four cards instead of one.

The likely fix is to wrap the loop in gameData.rulesEvents.beginBatch() and endBatch() in a try/finally, as
GraveyardService.addCardsFromLibraryToGraveyard does for cards coming from a library.

The failing test is AbstractPerformanceTest, "The chosen pile is put into the graveyard as one event, triggering a "one
or more" ability once (CR 603.2c)".

---

## 51. "Blocking or blocked by it" still counts a creature that was removed from combat before the source died

**Found:** 2026-12-22, card review of CHR 1 (Abu Ja'far).

Abu Ja'far says "When this creature dies, destroy all creatures blocking or blocked by it." A creature that is removed
from combat, for example because it regenerates, stops being an attacking, blocking, blocked or unblocked creature (CR
506.4). If it left combat before Abu Ja'far died, it was no longer blocking or blocked by Abu Ja'far as Abu Ja'far last
existed, so the ability must not destroy it.

The engine destroys it. In PredicateEvaluationService, the PermanentInCombatWithSourcePredicate case checks only that
the source is still attacking or blocking, never that the other creature is still in combat. When Abu Ja'far was
attacking, the last fallback reads GameData.combatBlockOpponentIdsThisCombat, which
CombatBlockService.recordCombatOpponent fills as blocks are declared and which nothing updates when a creature leaves
combat, so a blocker that regenerated still matches. When Abu Ja'far was blocking, its snapshot's blocking target ids
still hold the id of the attacker that regenerated, because GraveyardService.performRegeneration and
CombatRemovalSupport.removeFromCombat don't remove an attacker's id from the creatures blocking it.

The likely fix is to record which creatures were blocking or blocked by the source as it left the battlefield and have
the predicate read that record for a source that is gone. A smaller fix is to require the other creature to still be
attacking for the "blocked by it" half and still be blocking for the "blocking it" half and the fallback. The fallback
itself has to stay, because combat damage cleanup removes a dead attacker's id from its surviving blockers.

The failing tests are in AbuJafarTest: "Does not destroy a blocker that regenerated out of combat before it died" and
"Does not destroy an attacker it blocked that regenerated out of combat before it died".

---

## 52. A "blocking or blocked by it" death trigger does nothing if the source returned to the battlefield before the trigger resolved

**Found:** 2026-12-22, card review of CHR 1 (Abu Ja'far).

Abu Ja'far says "When this creature dies, destroy all creatures blocking or blocked by it." The ability needs
information about the Abu Ja'far that died, so it uses that object's last known information (CR 608.2h). A card that
returns to the battlefield is a new object with no relation to its previous existence (CR 400.7), so returning Abu
Ja'far with Shallow Grave in response to the trigger must not change which creatures are destroyed.

The engine destroys nothing in that case. In PredicateEvaluationService, the PermanentInCombatWithSourcePredicate case
first looks for the source with findPermanentByOriginalCardId, which compares card ids only, and uses the filter
context's source snapshot only if that search finds nothing. The returned card keeps its card id, so the search finds
the new permanent. That permanent is neither attacking nor blocking, and the predicate returns false for every creature.

The likely fix is to identify the source by permanent id. When the filter context has a source permanent id, look up the
permanent with that id, and use the source snapshot if it is no longer on the battlefield. The card id lookup should
remain only for callers that give no source permanent id.

The failing test is in AbuJafarTest: "Still destroys its blocker if it is returned to the battlefield in response to the
trigger".

---

## 53. A permanent returned from a graveyard "with" a granted keyword gets the keyword only after it has entered, and never gets it if it makes a card name or card type choice as it enters

**Found:** 2026-12-22, card review of LCI 1 (Abuelo's Awakening).

Abuelo's Awakening (LCI 1) returns an artifact or non-Aura enchantment card and says "It's a 1/1 Spirit creature with
flying in addition to its other types." When a resolving spell both puts a nontoken permanent onto the battlefield and
states that the permanent is or has a characteristic, that continuous effect applies simultaneously with the permanent
entering (CR 611.2e). The returned permanent must therefore have flying as it enters, just as it is already a 1/1 Spirit
creature then.

GraveyardReturnSupport's pre-targeted return adds the battlefieldEffectGrants to the permanent before entry only when
they are GrantColorEffect, SetCardTypesEffect, GrantCardTypeEffect, GrantSubtypeEffect or SetBasePowerToughnessEffect. A
GrantKeywordEffect is left to applyBattlefieldReturnRiders, which runs after putCardOntoBattlefield has finished. By
then handleCreatureEtbAndLegendRule has already matched the enters triggers through
RulesEventPipeline.triggerEnteringObservers, which judges the trigger filters on the permanent's characteristics at that
moment. With Watcher of the Spheres on the battlefield ("Whenever another creature you control with flying enters, this
creature gets +1/+1 until end of turn"), returning Charcoal Diamond doesn't trigger it.

The same gap loses the keyword completely for a card with ChooseCardNameOnEnterEffect or ChooseCardTypeOnEnterEffect,
such as Sorcerous Spyglass. putCardOntoBattlefield begins the choice and returns before the permanent is on the
battlefield. applyBattlefieldReturnRiders then finds no permanent with that card and returns early. For a card name,
CardNameContinuation.enterWithName later puts the prepared permanent onto the battlefield without applying the remaining
riders, so it is a 1/1 Spirit creature that never has flying.

The likely fix is to add the keyword grants that a card words as "is" or "with" to the permanent in the same pre-entry
step as the type, subtype and base power and toughness grants, and to skip them in applyBattlefieldReturnRiders when
they are already there. The same list also carries keywords for cards worded "it gains haste", which CR 611.2e applies
only after the permanent is on the battlefield, so the two wordings have to be told apart. The riders that stay after
entry also need to be applied once a pending entry choice is answered.

The failing tests are in AbuelosAwakeningTest: "The returned permanent has flying as it enters, so a
creature-with-flying enters trigger sees it (CR 611.2e)", whose expected power was corrected from 2 to 3 because Watcher
of the Spheres is a 2/2, and the new "An artifact that has its controller choose a card name as it enters still has
flying". Neither has been run yet.

---

## 55. Emerge loses the cost reduction of the creature sacrificed to pay for it

**Found:** 2026-12-22, card review of INR 1 (Abundant Maw).

Emerge lets a player pay the emerge cost and sacrifice a creature, with the total cost reduced by that creature's mana
value (CR 702.119a). The total cost is locked in before any cost is paid (CR 601.2f, 601.2h), and the official emerge
ruling says the chosen creature is still on the battlefield while the cost is determined, so its abilities may affect
the cost. Sacrificing Herald of Kozilek (mana value 3, colorless spells you cast cost {1} less) to cast Abundant Maw for
emerge {6}{B} must therefore cost {2}{B}.

The engine charges {3}{B}. SpellCastingService validates the alternative cost while the Herald is on the battlefield and
accepts {2}{B}. SpellCastingService.computeAlternateCastingManaPayment then records only the mana value reduction before
it sacrifices the creature. It calls applyColoredManaCostReductions and alternativeManaCostModifier after the sacrifice,
and both read the static cost modifiers from the current battlefield, where the Herald no longer is. With exactly {2}{B}
available the mana payment throws after the sacrifice was made, and with more mana the player overpays. The same order
affects any alternative cost with mana that also sacrifices or returns a permanent that changes the spell's cost, and a
sacrificed permanent that increases costs would wrongly stop doing so.

The likely fix is to work out the reduced mana cost and the generic modifier at the start of
computeAlternateCastingManaPayment, before the first nonmana cost is paid, and to pay that locked-in amount afterwards.
The branch for alternative costs without mana, which calls handAlternativeCostWithoutManaIncrease after the sacrifice,
needs the same change.

The failing test is AbundantMawTest, "Emerge keeps the cost reduction of the creature sacrificed to pay for it".

---

## 56. Emerge is offered as affordable because of a creature that can't be sacrificed

**Found:** 2026-12-22, card review of INR 1 (Abundant Maw).

A player can't pay a cost without the resources to pay it fully, and unpayable costs can't be paid (CR 118.3, 601.2h).
Emerge's reduction comes from the creature actually sacrificed (CR 702.119a), so a creature that can't be sacrificed,
such as Alexios, Deimos of Kosmos, can't make an emerge spell affordable. With Alexios (mana value 4), Grizzly Bears
(mana value 2) and {2}{B} available, Abundant Maw can't be cast for its emerge cost, because sacrificing the Bears still
leaves {4}{B}.

The engine shows it as castable. CastingCostService.canPayAlternateHandCastFrom counts the available sacrifices with
GameQueryService.canChooseToSacrificeForCosts, but then takes the emerge reduction from the highest mana value among all
permanents that match the cost's filter, without that check. Alexios sets the reduction while the Bears satisfy the
count. SpellCastingService does reject Alexios as the sacrifice, so every attempt at the offered cast is refused. The
branch for reduceManaBySacrificedManaCost (offering) in the same method omits the check in the same way.

The likely fix is to build one list of the permanents that match the filter and pass canChooseToSacrificeForCosts, and
to use it for the count, the emerge reduction and the offering reduction.

The failing test is AbundantMawTest, "Emerge isn't offered for a reduction only a creature that can't be sacrificed
would give".

---

## 57. No additional cleanup step follows a cleanup step in which abilities triggered, so "until end of turn" effects created during cleanup last into the next turn

**Found:** 2026-12-22, card review of GPT 43 (Abyssal Nocturnus).

CR 514.3a says that if state-based actions would be performed or triggered abilities are waiting during the cleanup
step, the active player gets priority, and once the stack is empty and all players pass in succession, another cleanup
step begins. Abyssal Nocturnus (GPT 43) reads "Whenever an opponent discards a card, this creature gets +2/+2 and gains
fear until end of turn." Its 2006-02-01 ruling covers this case: when an opponent discards down to maximum hand size,
the ability triggers, a new cleanup step begins after that one, and the effect ends then instead of carrying over into
the next turn.

The engine performs only one cleanup step. CardChoiceHandlerService.finishDiscardChoice calls
TurnProgressionService.applyCleanupResets as soon as the cleanup discard is finished, which ends the "until end of turn"
effects (CR 514.2). The discard trigger resolves only after that, when the players pass priority, so its boost and fear
begin after the reset. When the stack is empty and both players pass, TurnProgressionService.advanceStep takes
TurnStep.CLEANUP.next(), which is null, and calls advanceTurn. Nothing records that players received priority during
this cleanup step, so no other cleanup step begins. The boost and fear stay through the next player's turn until that
turn's cleanup. Any other "until end of turn" effect, damage or cards drawn during a cleanup step with priority has the
same problem, because the second hand-size discard and the second reset are both missing.

The likely fix is to record that a cleanup step gave players priority, because an ability was put on the stack or a
state-based action was performed. While that is set, advanceStep should begin CLEANUP again instead of calling
advanceTurn, repeating the hand-size discard, the cleanup triggers and the resets until a cleanup step passes without
giving priority. The cleanup step begun by TurnSupport.skipToCleanupStep and the sequential phases of Runed Terror
(advanceRunedTerrorPhase) need the same handling.

The failing test is AbyssalNocturnusTest, "The boost and fear from a cleanup step discard end in another cleanup step
before the next turn". It has not been run yet; the expected failure comes from reading the code.

---

## 58. Outlast abilities other than Herald of Anafenza's own are not marked as outlast, so Herald does not trigger when it activates one it gained

**Found:** 2026-12-22, card review of KTK 2 (Abzan Falconer).

Herald of Anafenza says "Whenever you activate this creature's outlast ability, create a 1/1 white Warrior creature
token." Outlast is a keyword that means an activated ability (CR 702.107a), so an outlast ability Herald gained from
another card is also this creature's outlast ability. With Agatha's Soul Cauldron on the battlefield, Abzan Falconer
exiled with it and a +1/+1 counter on Herald, activating the gained "Outlast {W}" must trigger Herald.

The engine puts only the outlast ability on the stack and creates no Warrior. AbilityTrigger.AbilityKind.OUTLAST matches
on ActivatedAbility.isOutlastAbility(), which is set only by ActivatedAbility.withOutlast(), and HeraldOfAnafenza is the
only card class that calls it. The AbzanFalconer constructor builds its outlast ability as a plain sorcery-speed ability
without the flag, so the copy handed out by GrantActivatedAbilitiesOfCardsExiledWithSourceEffectHandler is not
recognized as outlast. AbzanBattlePriest, AinokBondKin, ArcusAcolyte, DisownedAncestor, EnduringSliver, LongshotSquad,
MerEkNightblade, SaltRoadPatrol and TuskguardCaptain have the same omission, including the outlast abilities that
ArcusAcolyte and EnduringSliver grant to other creatures.

The likely fix is to add withOutlast() to the outlast ability in each of those card classes, or to build all of them
through one shared outlast factory that sets the flag, the cost, the timing and the counter effect.

The failing test is AbzanFalconerTest, "Falconer's outlast ability gained by Herald of Anafenza triggers Herald when
activated".

---

## 59. "That player may draw a card" is still offered to a player who can't draw, so Academy Loremaster taxes them without a draw

**Found:** 2026-12-22, card review of DMU 40 (Academy Loremaster).

Academy Loremaster says "At the beginning of each player's draw step, that player may draw an additional card. If they
do, spells they cast this turn cost {2} more to cast." CR 121.3 says that if an effect says a player can't draw cards
and another effect offers that player the choice to draw a card, the player can't choose to do so, and CR 608.2d says a
player can't choose an impossible option. With Spirit of the Labyrinth on the battlefield, the draw-step player has
already drawn their one card for the turn, so the additional draw can't be chosen and their spells must not be taxed.

The card is a MayEffect around SequenceEffect.of(DrawCardEffect for Subjects.triggeringPlayer(),
GrantStaticEffectToPlayerEffect). MayEffectHandler.resolve asks DrawService.isDrawPrevented before offering an optional
draw, but both of its checks require the draw's player to be PlayerSubject.You and only look at the entry's controller.
A draw by the triggering player, a target player, the defending player or the controller of the triggering permanent is
never checked, even when that player is the ability's own controller. The choice is therefore offered, the draw does
nothing, and the tax is still floated on the player.

This is a different cause from the documented "you may draw a card. If you do, discard a card" defect, where the draw is
by "you" and the check is skipped because a discard follows. Other cards whose optional draw names another player,
including Ludevic, Necro-Alchemist, Minamo, Fecundity, Synapse Sliver and Questing Phelddagrif, are also offered an
impossible draw, though with no further consequence on those cards.

The likely fix is to resolve the DrawCardEffect's player through SubjectResolutionService in MayEffectHandler and call
isDrawPrevented for that player, at least when the player making the choice is the one who would draw, going to the else
branch when the draw is prevented.

The failing test is AcademyLoremasterTest, "A player who can't draw another card this turn isn't offered the draw and
their spells aren't taxed". It was not run during the review; the defect was confirmed by reading the code.

---

## 61. A Clone that dies as a copy of Academy Rector can't be exiled, so its death trigger never offers the search

**Found:** 2026-12-22, card review of UDS 1 (Academy Rector).

Academy Rector says "When this creature dies, you may exile it. If you do, search your library for an enchantment card,
put that card onto the battlefield, then shuffle." A Clone that entered as a copy of it has this ability (CR 707.2). An
ability that triggers when an object moves to a public zone can find the new object it became there (CR 400.7e), so "it"
is the Clone card in its owner's graveyard. The Clone's controller must be offered the exile and, after accepting, the
search.

Instead the ability resolves without doing anything. PermanentCopierService.applyCloneCopy gives the copying permanent a
new Card with a fresh id, while the physical Clone card stays in Permanent.getOriginalCard(). When the permanent dies,
TriggerIndex.departedPermanentCandidates names that temporary copied card as the source of the printed abilities, and
TriggeredAbilityStackService.abilityEntry puts it on the stack entry. On resolution,
ConditionEvaluationService.isSourceCardInGraveyard searches the graveyards for the id of the entry's card. Only the
Clone card with its own id is there, so SourceCardInGraveyard is false and the MayEffect is skipped.

SubjectResolutionService.sourceCard, which resolves Subjects.sourceCard() for the exile step, has the same defect: it
looks up entry.getCard().getId() and would find nothing even without the condition.
SubjectResolutionService.sourceObjectCard already handles this case by using the source permanent snapshot's original
card, and StackEntry.sourceCardGraveyardEntryVersion also recognises the original card. Other dies triggers that exile
Subjects.sourceCard(), such as those of Gamekeeper, Undead Butler and Cavalier of Thorns, are affected in the same way
when copied.

The likely fix is to have both the SourceCardInGraveyard check and SubjectResolutionService.sourceCard use the original
card of the source permanent snapshot when the ability triggered as its own permanent left the battlefield, falling back
to the entry's card otherwise, and to keep comparing the recorded graveyard stay for that card.

The failing test is AcademyRectorTest, "A Clone that died as a copy of Rector may be exiled to search for an
enchantment". It was not run during the review; the defect was confirmed by reading the code.

---

## 63. A cast trigger of a card in exile still affects that card after it left exile before the ability resolved

**Found:** 2026-12-22, card review of YWOE 16 (Accident-Prone Apprentice // Amphibian Accident).

Accident-Prone Apprentice (YWOE 16) has "Whenever you cast a noncreature spell, Accident-Prone Apprentice perpetually
gets +1/+1. This ability also triggers if this card is in exile." An object that moves from one zone to another becomes
a new object with no relation to its previous existence (CR 400.7). So if the exiled card is put into its owner's
graveyard in response to the ability, for example with Pull from Eternity, or leaves exile and is exiled again, the
ability must not boost it.

The engine boosts it anyway. SpellTriggers goes through the face-up exiled cards and calls dispatchCardSpellAbilities,
which reaches handleGenericSpellCastTrigger. The record that method stamps on the stack entry never calls
StackEntry.setSourceExileEntryVersion, although the block, step and activated-ability paths do. As the ability resolves,
PerpetuallyBoostCardEffectHandler asks SubjectResolutionService.sourceObjectCard for the source. With no recorded stay,
that method falls back to looking for the card by id in the hand, exile and graveyard, so it finds the new object and
gives it a permanent +1/+1. Other cards whose cast abilities work from exile, such as Hex, Kellan's Companion, go
through the same reader.

The likely fix is to have SpellTriggers record the source card's current exile entry version
(GameData.exileEntryVersionsOf) on the stack entry when it dispatches an ability from Zone.EXILE, as BlockTriggers and
RulesEventPipeline do. sourceObjectCard then already returns nothing once that stay has ended.

The failing test is in AccidentProneApprenticeTest: "The exile trigger doesn't boost the card if it left exile before
the ability resolved". It has not been run yet.

---

## 64. A dies trigger that returns its source transformed and attached to a target still returns the card after it left the graveyard and came back

**Found:** 2026-12-22, card review of SOI 97 (Accursed Witch // Infectious Curse).

Accursed Witch (SOI 97) says "When this creature dies, return it to the battlefield transformed under your control
attached to target opponent." An ability that attempts to do something to the card that left the battlefield checks for
it only in the first zone it went to (CR 603.6c), and an object that changes zones becomes a new object (CR 400.7). So
if the card is put on top of its owner's library with Reclaim in response and then milled back into the graveyard, the
trigger can no longer find it and it must stay in the graveyard.

By reading the code, the engine returns it anyway.
ReturnSourceTransformedFromGraveyardAttachedToTargetEffectHandler.resolve looks the card up by id alone with
GameQueryService.findGraveyardOwnerById and passes it to GraveyardTransformedReturnService.returnTransformed, which also
searches by id only. Neither compares StackEntry.sourceCardGraveyardEntryVersion with the card's current graveyard stay.
Radiant Grace and Vengeful Strangler use the same handler and are affected too. The haunt handlers have a similar gap,
recorded separately as entry 45, but they are different code and fixing them doesn't fix this.

The likely fix is for the handler's resolve method to treat the card as gone when
entry.sourceCardGraveyardEntryVersion() is recorded (0 or more) and differs from
gameData.graveyardEntryVersion(card.getId()), exactly as the sibling ReturnSourceTransformedFromGraveyardEffectHandler
already does.

The failing test is in AccursedWitchTest: "Doesn't return if it left the graveyard and came back before the trigger
resolved". It has not been run yet.

---

## 65. Undercity's last room, Throne of the Dead Three, completes the dungeon without putting a creature onto the battlefield

**Found:** 2026-12-22, card review of AFR 87 (Acererak the Archlich).

Throne of the Dead Three says: "Reveal the top ten cards of your library. Put a creature card from among them onto the
battlefield with three +1/+1 counters on it. It gains hexproof until your next turn. Then shuffle." Under CR 309.4c this
is the effect of a room ability that triggers when the venture marker moves into the room. A player already in Undercity
advances through it with any venture, including the one from Acererak the Archlich (CR 701.49b).

VentureIntoDungeonEffectHandler.roomEffects returns only a CompleteDungeonEffect for room 8 of Dungeon.UNDERCITY. The
room ability goes on the stack and resolves, and the dungeon is completed, but no cards are revealed, no creature enters
and the library isn't shuffled. Every way of venturing into that room is affected, including taking the initiative with
Seasoned Dungeoneer.

The likely fix is to put the missing steps before the CompleteDungeonEffect in that case: reveal the top ten cards, have
the controller put a creature card from among them onto the battlefield with three +1/+1 counters on it, give that
creature hexproof until the controller's next turn, then shuffle. Existing library-reveal, enters-with-counters and
keyword-granting effects should be reused where they fit.

The failing test is AcererakTheArchlichTest, "Venturing into Throne of the Dead Three puts a revealed creature onto the
battlefield with three +1/+1 counters and hexproof".

---

## 66. Acidic Dagger stops the creature it destroys from being regenerated, though its Oracle text doesn't say so

**Found:** 2026-12-22, card review of MIR 291 (Acidic Dagger).

Acidic Dagger says "Whenever target creature deals combat damage to a non-Wall creature this turn, destroy that non-Wall
creature." Nothing in its Oracle text says that the creature can't be regenerated. CR 701.8c says a regeneration effect
replaces a destruction event, and CR 701.19a says a regeneration shield protects the permanent the next time it would be
destroyed this turn, so a damaged creature with a shield must be tapped, healed and removed from combat instead of
dying.

The constructor of AcidicDagger builds the delayed ability's effect as new
DestroyTargetPermanentEffect(Subjects.triggering(), true). The second argument is cannotBeRegenerated, which
DestroyTargetPermanentEffectHandler passes on to the destruction, so the regeneration shield is not applied and the
creature is put into the graveyard.

The likely fix is to use new DestroyTargetPermanentEffect(Subjects.triggering()) in AcidicDagger. The Acidic Dagger row
in agent-docs/ORACLE_TEXT_EFFECT_MAP.md shows the same wrong argument and should be corrected too.

The failing test is in AcidicDaggerTest: "A non-Wall creature the Dagger's ability would destroy can be regenerated".

---

## 70. A creature goaded by two static goad effects of the same player gets two attack requirements instead of one

**Found:** 2026-12-22, card review of PIP 53 (Acquired Mutation).

CR 701.15d says that once a player has goaded a creature, the same player goading it again has no effect and doesn't
create additional combat requirements. Under CR 701.15b the goading player of a static "is goaded" effect is the
controller of the permanent that causes it, so two Acquired Mutations (or any mix of the Impetus Auras, Bloodthirsty
Blade and similar cards) controlled by one player and attached to the same creature must impose the goad requirement
once.

AttackLegalityService.getMustAttackRequirementCount(GameData, Permanent) removes repeated goads by the same player only
in its loop over floating effects, through the goadingPlayerIds set. The earlier loop over the static effects of all
permanents counts every applicable CombatAttackRequirementEffect, including each GoadEquippedCreatureEffect, without
looking at who controls the source, and it doesn't record that player in goadingPlayerIds. Two static goads by one
player therefore count as two, and so do a static goad and a floating goad by the same player.

The count matters with two players because CombatAttackService.validateMaximumAttackRequirements compares totals under
CR 508.1d. With Silent Arbiter on the battlefield, a creature with two of the opponent's Acquired Mutations and another
creature with one of them each have a single goad requirement, so either may be the lone attacker. The engine rejects
attacking with the second creature because it thinks attacking with the first obeys more requirements.

The likely fix is to create goadingPlayerIds before the static loop and, for a static effect that is a GoadStatusEffect
with makesGoaded(), count it only when adding the source permanent's controller to the set succeeds. The floating loop
then shares the same set. Goads by different players must still count separately (CR 701.15c).

Failing test: AcquiredMutationTest, "A second Aura of the same player adds no attack requirement, so another goaded
creature may be the lone attacker". It was added from reading the code and has not been run.

---

## 71. An Equipment with reconfigure that is still a creature while attached never becomes unattached.

**Found:** 2026-12-22, card review of NEO 44 (Acquisition Octopus).

CR 704.5p says that if a creature is attached to an object or player, it becomes unattached and remains on the
battlefield. The rule makes no exception for reconfigure. The official ruling on Acquisition Octopus (2022-02-18) says
the same: if a permanent with reconfigure is somehow still a creature after it becomes attached, perhaps due to an
effect like that of March of the Machines, it immediately becomes unattached from the equipped creature. The permission
in CR 301.5c only lets a creature Equipment with reconfigure be attached in the first place, because attaching it
normally makes it stop being a creature (CR 702.151b).

The engine keeps it attached. AuraAttachmentService.illegalAttachmentReason, which the state-based attachment sweep in
enforceAttachmentLegality uses, reports an Equipment that is a creature as illegal only when
GameQueryService.hasReconfigure is false. With March of the Machines on the battlefield, layer 4 makes the attached
Octopus an artifact creature again, but the sweep skips it because it has reconfigure. It stays attached as a creature
and keeps triggering for the equipped creature's combat damage. Every card with reconfigure is affected.

The likely fix is to drop the hasReconfigure exemption from illegalAttachmentReason, so that any Equipment that is a
creature while attached becomes unattached. The exemption in EquipSupport.canAttachEquipment should stay, because it
judges the Equipment before it is attached, when a reconfigure Equipment is normally still a creature.

The failing test is AcquisitionOctopusTest, "Acquisition Octopus becomes unattached when another effect makes it a
creature while attached".

---

## 72. Act of Authority's upkeep ability changes control of the enchantment before it exiles the target

**Found:** 2026-12-22, card review of C13 1 (Act of Authority).

Act of Authority says "At the beginning of your upkeep, you may exile target artifact or enchantment. If you do, its
controller gains control of this enchantment." CR 608.2c has the ability's controller follow its instructions in the
order written, so the target is exiled while Act of Authority is still under its old controller, and only then does
control change. Who the target's controller was is then last-known information (CR 608.2h).

The constructor of ActOfAuthority builds the upkeep ability as a SequenceEffect with
TargetPlayerGainsControlOfSourceCreatureEffect first and ExileTargetPermanentEffect second.
TargetPlayerGainsControlOfSourceCreatureEffectHandler.resolve therefore moves Act of Authority to the target's
controller while the target is still on the battlefield, and PermanentRemovalService.removePermanentToExile then records
the target's last-known characteristics with Act of Authority already counted among that player's permanents. If an
opponent with devotion to white of four controls Heliod, God of the Sun and Ninth Bridge Patrol, Heliod is not a
creature and exiling him must not trigger the Patrol. The engine first raises that devotion to six, so Heliod leaves as
a creature and the Patrol wrongly gets a +1/+1 counter.

The likely fix is to swap the two steps in ActOfAuthority, with ExileTargetPermanentEffect first.
ExileTargetPermanentEffectHandler already records the exiled permanent's controller on the stack entry, and Starke of
Rath uses the same controllerOf(target()) subject after its destroy step, so the later control step should still find
the right player.

The failing test is in ActOfAuthorityTest, with the display name "The upkeep target is exiled before control changes, so
Act of Authority's devotion doesn't make Heliod leave as a creature". It has not been run; the failure is expected from
reading the code.

---

## 73. A creature that enters as a copy of a card with its own graveyard copy ability is never offered that copied ability

**Found:** 2026-12-22, card review of DMC 24 (Activated Sleeper).

Activated Sleeper may enter as a copy of any creature card in a graveyard that was put there from the battlefield this
turn. If the chosen card is another Activated Sleeper, Superior Spider-Man or The Mimeoplasm, the copied text includes
an ability that replaces the enters-the-battlefield event. CR 707.5 says such abilities take effect, and CR 616.1f
repeats the replacement process with the effects that are now applicable. The controller should therefore be offered the
copied card's own graveyard copy choice before the permanent enters.

CloneService.completeCloneEntry handles this chaining for a copied Clone by calling prepareCloneReplacementEffect again
on the copied card. It skips that call when the local variable graveyardCopyAlreadyChosen is true, and that variable is
true whenever the card as copied has a CopyCreatureCardInGraveyardOnEnterEffect. By then the permanent's card is already
the copied one, so the effect found is the newly copied ability and not the one already used. The second choice is never
offered. A Sleeper copying a dead Sleeper enters as a 0/0 and dies, and a Sleeper copying a dead Superior Spider-Man
can't use Spider-Man's copy ability. The same guard also applies when a Clone copies a permanent whose copiable values
include such an ability.

The likely fix is to remove the graveyardCopyAlreadyChosen guard, so the copied card's graveyard copy replacement is
prepared like any other. The original ability is not offered twice, because the copy has already overwritten it. The
deferred graveyardCardToExileAfterEntry handling should be checked for a chain in which more than one copied card has to
be exiled.

The failing test is ActivatedSleeperTest, "Copying another Activated Sleeper that died offers the copied card's own
graveyard copy".

---

## 74. A graveyard ability that watches for combat damage to a player triggers for a card that only died from that same combat damage

**Found:** 2026-12-22, card review of ACR 44 (Adéwalé, Breaker of Chains).

Adéwalé, Breaker of Chains says "Whenever a Vehicle you control deals combat damage to a player, you may return this
card from your graveyard to your hand." The ruling of 2024-07-05 says the ability triggers only if Adéwalé is already in
your graveyard as the Vehicle deals the damage. All combat damage is dealt simultaneously (CR 510.2), and the objects
that exist immediately after the event are checked for trigger conditions (CR 603.10). A creature dealt lethal damage in
that event is still on the battlefield then, and goes to the graveyard only when state-based actions are performed (CR
704.3). An Adéwalé that dies in the same combat damage step must therefore stay in the graveyard without triggering.

Instead the ability triggers and offers the return. CombatDamageService emits the AFTER_STATE_BASED_ACTIONS stage of the
combat damage event after performStateBasedActions. In that stage CombatDamageTriggers.putAfterStateBasedActions calls
processCombatDamageToPlayerTriggers, which reaches checkGraveyardAllyCreatureCombatDamageTriggers through
checkAllyCreatureCombatDamageToPlayerTriggers. That method iterates over the live gameData.playerGraveyards, which by
then holds the creature that just died. The ability snapshot taken as the damage was dealt
(EventAbilitySupport.snapshot) lists only permanents on the battlefield, so it doesn't exclude the card.

Every graveyard ability read by this method in that stage is affected in the same way when its card is a creature that
dies in that combat, such as Auntie's Snitch. The scan for "whenever a creature deals combat damage to you or a
planeswalker you control" (checkGraveyardCombatDamageToYouOrPlaneswalkerTriggers) already runs in the DEALT stage,
before the state-based actions, and is not affected.

The likely fix is to record in CombatDamageTriggers.Snapshot, during the DEALT stage, which cards are in each graveyard
together with their graveyard entry versions, and to have checkGraveyardAllyCreatureCombatDamageTriggers consider only
those cards in the second stage. A card whose entry version has changed since the damage was dealt should be skipped.

The failing test is AdWalBreakerOfChainsTest, "Doesn't return if it dies in the same combat damage step in which the
Vehicle deals damage". It was not run during the review; the defect was confirmed by reading the code.

---

## 75. Choosing a creature type offers Junk, Bobblehead, Vibranium, Outlaw and "Assassin or Freerunning", and never offers Toy

**Found:** 2026-12-22, card review of M12 201 (Adaptive Automaton).

Adaptive Automaton says "As this creature enters, choose a creature type." Its official ruling (2024-11-08) says that an
existing creature type must be chosen. CR 205.3g lists Junk, Bobblehead and Vibranium as artifact types, and CR 700.12
defines outlaw as a term for objects with any of five creature types, so none of these can be chosen. CR 205.3m lists
Toy as a creature type, so it must be available.

PlayerInputService.beginSubtypeChoice builds its options from CardSubtype.values() minus the class's own
NON_CREATURE_SUBTYPES set. That set lacks JUNK, BOBBLEHEAD, VIBRANIUM, OUTLAW and ASSASSIN_OR_FREERUNNING, so all five
are offered, and SubtypeChoiceContinuation stores whichever one is picked. The set does contain TOY, so Toy is never
offered. beginSubtypeChoiceForSource and beginSpellCreatureTypeChoice filter with the same set and have the same
problem, so every card that uses these choices is affected. This differs from the creature types that have no
CardSubtype constant at all, because all of these constants exist.

CardSubtype.creatureTypes() already excludes Junk, Bobblehead, Outlaw and "Assassin or Freerunning" and includes Toy,
but its NON_CREATURE_TYPES set lacks VIBRANIUM, as does the separate NON_CREATURE_SUBTYPES set in GameQueryService. The
likely fix is to add VIBRANIUM to CardSubtype.NON_CREATURE_TYPES and to replace the hand-kept sets in PlayerInputService
and GameQueryService with CardSubtype.creatureTypes() and isCreatureType().

The failing tests are in AdaptiveAutomatonTest: "Artifact types and outlaw groupings are not offered as creature types"
and "Toy is offered as a creature type". They have not been run yet.

---

## 76. Adaptive Armorer's "When an Equipment enters this way" ability still triggers while Doorkeeper Thrull stops entering artifacts from causing triggers

**Found:** 2026-12-22, card review of YECL 1 (Adaptive Armorer).

Adaptive Armorer drafts a card onto the battlefield, then says "When an Equipment enters this way, attach it to target
creature you control." That is a reflexive triggered ability whose trigger event is the Equipment entering (CR 603.12).
Doorkeeper Thrull says artifacts and creatures entering don't cause abilities to trigger, and its rulings say the
trigger event doesn't have to specify artifacts or creatures. If an opponent flashes in Doorkeeper Thrull in response to
the Armorer's enters trigger, the draft still puts the Equipment onto the battlefield, but the attach ability must not
trigger. The same applies to Torpor Orb and similar effects when the drafted Equipment enters as a creature, such as
Lion Sash or Cloudsteel Kirin.

The engine makes the attach ability anyway. SpellbookDraftChoiceInteractionHandler.handleAnswer queues the draft's
follow-up whenever the drafted permanent is on the battlefield, and AdaptiveArmorer's follow-up is
QueueReflexiveAbilityEffect.aboutPickedPermanent. QueueReflexiveAbilityEffectHandler.resolve checks for trigger
suppression (entryCausesTriggers) only when the effect's whenEnters subject is set, as Jailbreak does. The
aboutPickedPermanent branch never makes that check, and the QueueReflexiveAbilityEffect constructor rejects combining
whenEnters with aboutPickedPermanent.

The likely fix is to let an ability about a picked permanent be declared as an enters trigger, judge the picked
permanent with areArtifactOrCreatureETBTriggersSuppressed before the ability is made, and use that form in
AdaptiveArmorer. The other users of aboutPickedPermanent, Vivien's Invocation and Masterpiece Vault, should be checked
against their wording at the same time.

Failing test: AdaptiveArmorerTest, "Doorkeeper Thrull flashed in response to the draft trigger stops the attachment
ability from triggering".

---

## 77. Station ignores a "stations as though its power were N greater" bonus when the tapped creature left the battlefield before the ability resolves

**Found:** 2026-12-22, card review of EOE 250 (Adagia, Windswept Bastion).

Station puts charge counters on the permanent equal to the tapped creature's power (CR 702.184a), read as the ability
resolves. If that creature is no longer on the battlefield, its last known information is used (CR 608.2h). Stoic
Star-Captain makes each creature its controller controls station permanents as though its power were 2 greater, so a
Monoist Sentry with power 4 that was tapped to station Adagia, Windswept Bastion and then exiled in response should
still give 6 charge counters.

The engine gives only 4. AmountEvaluationService.chosenPermanentEffectivePower adds stationPowerBonus only while the
chosen permanent is still on the battlefield. When it is gone, the method returns the plain power stored on the stack
entry by PermanentRemovalService.snapshotChosenPermanentStats, which doesn't include the bonus. The same branch does
handle the toughness substitution of Tapestry Warden, so only the power bonus is lost.

A likely fix is to record the creature's station power bonus on the stack entry in snapshotChosenPermanentStats, while
the creature is still on the battlefield, and to add it in the last-known branch when the source has station. The stored
power is also clamped to 0 there. It should be kept unclamped until the bonus is added, so that a creature with negative
power gets the right total.

The failing test is AdagiaWindsweptBastionTest, "Station keeps Stoic Star-Captain's bonus for a tapped creature that
left the battlefield".

---

## 78. The last known power of a creature tapped or chosen for a cost misses a boost from a permanent that left the battlefield at the same time

**Found:** 2026-12-22, card review of EOE 250 (Adagia, Windswept Bastion).

If an effect needs information about an object that has left the battlefield, it uses that object's last known
information (CR 608.2h), which is the object as it was immediately before it left. When a creature dies at the same time
as another permanent that was boosting it, the boost still applied at that moment. For example, a Monoist Sentry has
power 5 during its controller's turn because of Memorial Team Leader. If it is tapped to station Adagia, Windswept
Bastion and both creatures then die to one Fiery Cannonade, station should put 5 charge counters on Adagia.

The engine puts only 4 when Memorial Team Leader comes first on the battlefield. DepartureService takes a snapshot of
every creature in the simultaneous departure before any of them is removed and publishes the powers in
GameData.simultaneousDyingPowers. PermanentRemovalService.removeFromBattlefield uses those values for the permanent's
own last known power and toughness, but then calls snapshotChosenPermanentStats with a fresh getEffectivePower and
getEffectiveToughness. The permanents are removed one after another, so by then the booster is already gone and the
lower values are stored on the stack entry. AmountEvaluationService.chosenPermanentEffectivePower reads those stored
values. snapshotBeheldPower recalculates the power in the same way.

A likely fix is to pass target.getLastKnownPower() and target.getLastKnownToughness(), which removeFromBattlefield has
already set from the simultaneous snapshot, to snapshotChosenPermanentStats, and to use the last known power in
snapshotBeheldPower too.

The failing test is AdagiaWindsweptBastionTest, "Station's last known power includes a boost from a creature that died
at the same time".

---

## 79. False Dawn does not turn colored mana with a spending restriction white when it comes from AwardRestrictedManaEffect.

**Found:** 2026-12-22, card review of ICE 1 (Adarkar Unicorn).

False Dawn says "Until end of turn, spells and abilities you control that would add colored mana instead add that much
white mana." This is a replacement effect (CR 614.1a), and a restriction on how mana can be spent does not affect the
mana's type (CR 106.6). Adarkar Unicorn's {C}{U} ability should therefore add {C}{W} under its controller's False Dawn,
with both mana still spendable only on cumulative upkeep costs.

The engine adds {C}{U} instead. In ActivatedAbilityExecutionService.doResolveManaAbility, the AwardRestrictedManaEffect
branch passes arm.color() straight to ManaRestriction.applyTo. The neighbouring branches for AwardManaOfColorsEffect,
AwardRestrictedManaOfColorsEffect with one color and AwardHasteGrantingManaEffect first pass the color through
ManaProductionSupport.effectiveColor, which applies ReplaceColoredManaWithWhiteUntilEndOfTurnEffect.
AwardRestrictedManaEffectHandler.resolve, used when the effect resolves from the stack, also uses e.color() unchanged.
Lands go through LandManaReplacementService first, so the mana ability gap concerns nonland sources.

The likely fix is to use ManaProductionSupport.effectiveColor with the controller and the source permanent in both
places before calling applyTo, and to log the resulting color in the handler. Colorless mana is already left alone by
that method.

The failing test is in AdarkarUnicornTest: "False Dawn makes the Unicorn's blue mana white, leaving its colorless mana
and restriction unchanged".

---

## 80. A delayed "when target creature dies this turn, return that card" ability returns no card of a melded creature and only one card of a mutated creature

**Found:** 2026-12-22, card review of CSP 1 (Adarkar Valkyrie).

Adarkar Valkyrie says "When target creature other than this creature dies this turn, return that card to the battlefield
under your control." If an effect can find the new object that a melded permanent becomes as it leaves the battlefield,
it finds both cards and takes the same actions on each of them (CR 713.8c), and the same is true of all the components
of a merged permanent (CR 731.3c). A Chittering Host that was targeted by this ability and dies must therefore return
both Graf Rats and Midnight Scavengers.

ReturnTargetCardOnDeathThisTurnEffectHandler.resolve creates a delayed ability with Triggers.dies(filter,
ObjectRelation.THIS) that returns Subjects.triggeringCards(). ZoneChangeRequests.zoneChangeRecord records every card
from cardsLeavingBattlefield() as the entry's triggering cards only when the trigger's relation is ENCHANTED. For this
delayed ability it records just the single card named by movedCard, the permanent's original card.
SubjectResolutionService.triggeringCards then falls back to that one id. For a melded permanent it is the meld result
card created by MeldWithNamedCreatureEffectHandler.meld, which is never put into a graveyard, so nothing is found and
neither component returns. For a creature merged by mutate, only the component that is the original card returns.
Graceful Reprieve and Saffi Eriksdotter use the same handler and are affected too.

This is separate from entry 40, which is about Subjects.sourceObjectCard() resolving to one card for a creature's own
dies trigger. Here the subject can already name several cards, but the event record doesn't supply them.

The likely fix is for zoneChangeRecord to record all of the permanent's cardsLeavingBattlefield(), each with its
graveyard stay, for a delayed ability about the permanent that died, as it already does for an Aura's "when enchanted
creature dies" ability such as False Demise's.

The failing test is AdarkarValkyrieTest, "When a targeted melded creature dies, both cards that represented it return".
It was not run during the review; the defect was confirmed by reading the code.

---

## 82. Adeline, Resplendent Cathar's Human token can be put onto the battlefield attacking a battle

**Found:** 2026-12-22, card review of MID 1 (Adeline, Resplendent Cathar).

Adeline, Resplendent Cathar says "Whenever you attack, for each opponent, create a 1/1 white Human creature token that's
tapped and attacking that player or a planeswalker they control." CR 508.4 lets the controller of a creature put onto
the battlefield attacking choose among defending players, their planeswalkers and the battles they protect only when the
effect doesn't specify what it's attacking. Adeline's effect does specify it, so a battle is never a legal choice.

The card uses CreateTokensAttackingEffect(1, humanToken), which carries no attack restriction.
CreateTokensAttackingEffectHandler.resolve calls ChooseAttackTargetsForCreatedTokensEffectHandler.createdTokensAttack
without a side, so chooseAttackTargets runs with a null side and adds every battle an opponent protects to the choices.
With an opponent protecting a Siege and controlling no planeswalker, the controller is prompted and may pick the Siege,
when the token should attack the opponent without a prompt.

The likely fix is to give the token creation the restriction AttackTargetRestriction.playerOrTheirPlaneswalkers already
describes. chooseAttackTargets already honors an AttackTargetRestriction.Side with planeswalkersTheyControl set, but
CreateTokensAttackingEffect has no parameter for it and the CreateTokenEffect constructor rejects a restriction that
allows planeswalkers. An effect that creates the token for each opponent and passes that opponent's Side with
planeswalkers allowed would also give the right result with several opponents.

The failing test is AdelineResplendentCatharTest, "The token can't attack a battle the opponent protects".

---

## 83. Adherent's Heirloom ignores Kindred cards when it determines the most prevalent creature type in your library

**Found:** 2026-12-22, card review of YECL 29 (Adherent's Heirloom).

Adherent's Heirloom says "When this artifact enters, seek a creature card of the most prevalent creature type in your
library." Only the card sought has to be a creature card; the prevalence is that of a creature type in the whole
library. CR 205.3m says creatures and kindreds share their lists of subtypes and that these subtypes are called creature
types, and CR 308.2 says the same of kindred subtypes, so a Kindred Instant — Goblin such as Tarfire adds to the number
of Goblins in the library. The card has no official rulings that say otherwise.

PredicateEvaluationService, in its CardSharesCreatureTypeWithLibraryCreaturePredicate case, skips every library card
that isn't a creature while it counts types for mostPrevalentOnly. With two Tarfires, one Goblin Piker and two Grizzly
Bears in the library, Goblin is the most prevalent type with three cards, but the engine counts one Goblin and two Bears
and seeks a Grizzly Bears. NoteMostPrevalentCreatureTypeOnEnterEffectHandler.apply, which handles the same wording on
Favored Enemy, does count Kindred cards, so the two implementations disagree.

The likely fix is to count the creature types of creature and Kindred cards alike in the mostPrevalentOnly branch, while
still requiring the sought card itself to be a creature card. Sharing one count between the predicate and the Favored
Enemy handler would keep them consistent. The branch without mostPrevalentOnly, used by Menagerie Curator, is separate
and isn't part of this defect.

The failing test is in AdherentsHeirloomTest: "Kindred cards count toward the most prevalent creature type but can't be
sought". It was not run during the review; the defect was confirmed by reading the code.

---

## 84. A copy of a spell or ability loses the power and toughness of the permanent sacrificed to pay the original's costs

**Found:** 2026-12-22, card review of WHO 10 (Adipose Offspring).

A copy of a spell or ability copies all decisions made for it, including alternative costs, and if an effect of the copy
refers to objects used to pay its costs, it uses the objects used to pay the costs of the original (CR 707.10). When
Adipose Offspring is cast for its emerge cost by sacrificing Grizzly Bears and the spell is copied with Double Major,
the token copy's enters ability must therefore also create two Aliens, for four in total.

The engine creates none for the copy. CopySupport.createCopyStackEntry builds a new StackEntry through
StackEntry.derivedFrom, which doesn't take over the costs paid, and then copies the alternative cost, the sacrificed
permanent's snapshot and its color count, but not sacrificedToughness or sacrificedPower.
StackResolutionService.createEnteringPermanent stamps the copy's toughness of 0 on the permanent, and
EtbTriggerService.ownEntryRecord passes it to the enters ability. As the copy still counts as cast for its alternative
cost, the ability takes the emerge branch with X equal to 0 instead of creating even one Alien.

The same omission affects a copy of Adipose Offspring's enters ability, and copies of other spells whose amounts are
SacrificedPermanentPower or SacrificedPermanentToughness, such as Momentous Fall, whose copy draws no cards and gains no
life.

The likely fix is to copy sacrificedPower and sacrificedToughness from the source entry in
CopySupport.createCopyStackEntry, next to the sacrificed permanent's snapshot and color count.

The failing test is AdiposeOffspringTest, "A copy of the spell cast for its emerge cost uses the toughness of the
creature sacrificed for the original".

---

## 86. Choosing a new target for a copied ability treats the original's X as 0

**Found:** 2026-12-22, card review of WHO 33 (Adric, Mathematical Genius).

Adric, Mathematical Genius copies an activated or triggered ability and lets its controller choose new targets for the
copy. The copy has the same value of X as the original (CR 707.10), and any new target must be legal (CR 707.10c), which
for an ability with X in its target restriction means legal for that X. When Minamo Sightbender's "Target creature with
power X or less can't be blocked this turn" is activated with X = 1 and copied, the copy may therefore be given any
creature with power 1 or less as its new target.

The engine offers only targets that are legal for X = 0. MayCopyHandlerService.handleCopyAbilityRetargetChoice calls the
ValidTargetService.computeValidTargetsForAbility overload that takes no X, although the copy's stack entry holds the
right value. Passing X there would not be enough for permanents: ValidTargetService.isValidAbilityPermanentTarget takes
no X, gives its target filters a null X and gives TargetValidationContext a fixed 0. PredicateEvaluationService then
reads a missing X as 0 for predicates such as PermanentPowerAtMostXPredicate. With only power 1 creatures on the
battlefield the engine reports that there are no valid new targets and the copy keeps its original target. Gorilla
Shaman's "noncreature artifact with mana value X" uses the same path, as do the other cards that copy abilities through
CopySpellOrAbilityEffect.

The likely fix is to pass copyEntry.getXValue() from handleCopyAbilityRetargetChoice and to carry the X through
computeValidTargetsForAbility into isValidAbilityPermanentTarget, for its target filters and its
TargetValidationContext. The synthetic ability in handleRedirectRetargetChoice makes the same call without X and should
be corrected with it. For a modal ability chosen at activation the X argument is also decoded as the mode, so that case
needs care.

The failing test is AdricMathematicalGeniusTest, "A copy of an ability with X in its target restriction may choose a new
target legal for the original's X". It was not run during the review; the defect was confirmed by reading the code.

---

## 87. A copy of an ability that targets a card in exile can't be given a new target

**Found:** 2026-12-22, card review of WHO 33 (Adric, Mathematical Genius).

Adric, Mathematical Genius lets the controller of the copied ability choose new targets for the copy, and any legal
target may be chosen (CR 707.10c). Soovril, Patient Antiquarian's ability targets a nonland card in exile that was put
there from its controller's graveyard this turn. If two such cards are in exile, a copy of the ability that targets the
first may be given the second as its new target.

The engine never offers it. MayCopyHandlerService.handleCopyAbilityRetargetChoice asks
ValidTargetService.computeValidTargetsForAbility for the legal targets, and that method returns the exiled cards in
their own list of the ValidTargetsResponse. The handler collects only the permanent, player and graveyard card ids and
ignores the exiled card ids. The list is therefore empty, the engine reports that there are no valid new targets, and
the copy keeps its original target. This affects every way of copying an ability with a single target card in exile.

The likely fix is to add the response's exiled card ids to the valid targets in handleCopyAbilityRetargetChoice, and to
make sure the choice that follows can show and accept cards in exile.

The failing test is AdricMathematicalGeniusTest, "A copy of an ability that targets a card in exile may choose another
exiled card". It was not run during the review; the defect was confirmed by reading the code.

---

## 88. Advent of the Wurm's token is named "Wurm" instead of "Wurm Token".

**Found:** 2026-12-22, card review of DGM 51 (Advent of the Wurm).

Advent of the Wurm says "Create a 5/5 green Wurm creature token with trample" and gives the token no name. CR 111.4 says
that when the spell or ability doesn't specify the name of the token, its name is the same as its subtypes plus the word
"Token", so this token must be named Wurm Token.

The AdventOfTheWurm constructor passes "Wurm" as the token name to CreateTokenEffect, and TokenCardFactory.create copies
that string unchanged into the token's name. Every effect that reads or compares the token's name therefore sees the
wrong one. The same cause affects other cards that pass a bare subtype as the name, while some cards, such as Allied
Reinforcements ("Knight Ally Token") and Audience with Trostani ("Plant Token"), already pass the correct default name.

The local fix is to pass "Wurm Token" in AdventOfTheWurm. A general fix would derive the default name from the subtypes
when a card specifies none, keeping explicit names and the names of predefined tokens apart, and would need the token
art lookup and the log texts that append the word "token" to be checked against the longer name.

The failing test is in AdventOfTheWurmTest, with the display name "The created token is named Wurm Token because the
spell specifies no name".

---

## 89. A Class's level 2 or level 3 triggered ability does nothing if the Class becomes a copy of a non-Class permanent before the ability resolves

**Found:** 2026-12-22, card review of YSOS 13 (Advanced Floral Invocations).

Advanced Floral Invocations (YSOS 13) has the level 2 ability "Whenever a land you control enters, creature cards in
your graveyard perpetually get +1/+1." Under CR 717.2a a class level bar means that as long as the Class is level N or
greater, it has the abilities in that section. The level therefore decides only whether the Class has the ability when
the event happens. It is not an intervening "if" clause under CR 603.4, and once the ability has triggered it exists on
the stack independently of its source (CR 113.7a). It must resolve whatever the Class has become since.

The card class registers the ability with TriggerOptions.DEFAULT.withInterveningIf(new SourceCounterThreshold(1,
CounterType.LEVEL)). TriggeredAbilityStackService.write wraps the effect in a ConditionalEffect with that condition, and
EffectResolutionService checks it again on resolution. ConditionEvaluationService.sourcePermanent prefers the live
permanent to the snapshot taken when the ability triggered. The SourceCounterThreshold case in
ConditionEvaluationService.isMet reads the class level only if the permanent's current card has an activated ability
with ClassLevelUpEffect, and otherwise counts level counters. If the Class has become a copy of Grizzly Bears, for
example through Cytoshape while Opalescence makes it a creature, that count is 0, the condition fails and the boost is
skipped. A Class that was destroyed or phased out is not affected, because its snapshot is used.

The likely fix is to register the level as an event condition, TriggerOptions.DEFAULT.withEventCondition(...), which is
checked only as the ability triggers. Ranger Class, Fighter Class and Monk Class already do this. The same
withInterveningIf pattern with SourceCounterThreshold on level counters is used by Cool but Rude, Stormchaser's Talent,
Sorcerer Class, Barbarian Class, Builder's Talent, Bard Class, Bandit's Talent, Warlock Class, Wizard Class, Alchemist's
Talent and Advanced Reconstruction, and those should be changed too. Party Dude, Leader's Talent and Scavenger's Talent
use withInterveningIf with SourceClassLevelAtLeast. That condition reads the retained level directly, so it does not
fail in this case, but it would be more accurate as an event condition as well.

The failing test is AdvancedFloralInvocationsTest, "Level two boost still resolves if the Class became a copy of another
creature after it triggered".

---

## 93. A permanent that becomes a copy of a preparation card loses its prepare spell and can't become prepared

**Found:** 2026-12-22, card review of SOS 72 (Adventurous Eater // Have a Bite).

Adventurous Eater says "This creature enters prepared." The existence and values of a prepare spell's alternative
characteristics are part of the object's copiable values (CR 723.2b), and when an object enters as a copy, copied
abilities that replace the enters-the-battlefield event take effect (CR 707.5). A Clone that enters as a copy of
Adventurous Eater must therefore enter prepared, with a copy of Have a Bite in exile that its controller may cast. The
official ruling of 2026-03-20 also says that a permanent that becomes a copy of a prepared creature has the alternative
characteristics, so another effect can prepare it later.

Instead the Clone enters unprepared and nothing is exiled. PermanentCopierService.applyCloneCopy builds a new Card and
copies the name, types, abilities and other values of the copied card, but never its back face card, which is where the
engine keeps the prepare spell. The copied BecomePreparedEffect is still applied as the Clone enters, but
PreparedSupport.hasPrepareSpell returns false because getBackFaceCard() is null, so PreparedSupport.preparePermanent
does nothing. For the same reason, later effects such as Skycoach Waypoint can't prepare the copy. Every preparation
card is affected, as is every copy effect that goes through applyCloneCopy. Token copies are not affected, because
TokenCopySupport.buildTokenCopyCard keeps an instant or sorcery back face.

The likely fix is for applyCloneCopy to keep the copied card's back face when it is a prepare spell, unchanged by any
copy exceptions (CR 723.3c). The back faces of transforming and modal double-faced cards should not be carried over by
that change, so the check has to recognise a prepare spell specifically.

The failing test is AdventurousEaterHaveABiteTest, "A Clone entering as a copy of Adventurous Eater enters prepared and
may cast Have a Bite". It has not been run; the failure is expected from reading the code.

---

## 94. Noncombat excess damage to a permanent that is both a creature and a planeswalker is measured only against its loyalty

**Found:** 2026-12-22, card review of KHM 200 (Aegar, the Freezing Flame).

CR 120.10 says that if a permanent has several of the types creature, planeswalker and battle, the excess damage dealt
to it is the greatest of the amounts calculated for each type. Aegar, the Freezing Flame's ruling (2021-02-05) says the
same: the minimum amount of damage that would be lethal is used. During its controller's turn Gideon Blackblade is a 4/4
creature that is still a planeswalker, so with six loyalty counters it is dealt 1 excess damage by Combust's 5
unpreventable damage, and an opponent's Aegar should trigger.

DamageSupport.finishPermanentDamage computes excessDamage with a conditional. When the target is a planeswalker, it
subtracts only the loyalty (or the toughness used as loyalty), and it calls computeExcessDamageToCreature only for other
permanents. In the example the excess is 0, so the DamageRecord and the DamageDealtEvent.ToPermanent both carry no
excess and DamageTriggers never checks the excess-damage abilities. A deathtouch source and damage already marked on the
creature are ignored in the same way. Every ability or condition that reads this excess is affected, not only Aegar.
Combat damage is right, because CombatDamageService.recordStepDamage takes the smaller of the two thresholds.

The likely fix is to use the existing DamageSupport.computeExcessDamageToAnyTarget in finishPermanentDamage, passing the
target's creature, planeswalker and battle status with its lethal damage threshold, marked damage, loyalty and defense.
The toughness-as-loyalty case has to be kept.

The failing test is in AegarTheFreezingFlameTest: "Triggers when a planeswalker creature is dealt more than lethal
damage but less than its loyalty". It has not been run yet.

---

## 95. The damage history records a source that has left the battlefield with its printed creature types instead of its last known ones

**Found:** 2026-12-22, card review of KHM 200 (Aegar, the Freezing Flame).

Aegar, the Freezing Flame checks whether a Giant, Wizard, or spell you controlled dealt damage to the permanent this
turn. If the source of an ability is no longer on the battlefield, its last known information is used (CR 608.2h, CR
113.7a). With Maskwood Nexus on the battlefield, Ember Hauler is every creature type, so it was a Giant as it was
sacrificed for its own ability, and its 2 damage to a creature with toughness 1 should make Aegar trigger.

DamageRecords.noncombatSource builds the layered characteristics with snapshotCard only while the source permanent is on
the battlefield. Otherwise it stores entry.getEffectiveDamageSourceCard(), which returns the card of the source snapshot
with its printed subtypes. DamageHistory.bySubtype reads that card, so Ember Hauler is recorded only as a Goblin and the
GiantWizardOrSpellDealtDamageToTargetThisTurn condition is false in ConditionEvaluationService. The same branch doesn't
add the creature types of a changeling that has left, although the on-battlefield branch does. Colors and card types
changed by other effects are read from the same card and are likely to be wrong too.

The likely fix is to record the source's last known characteristics when it has left. The off-battlefield branch of
noncombatSource could build the card from the stack entry's source permanent snapshot, using its last known subtypes
(Permanent.getLastKnownSubtypes) or the departure recorded for that permanent, and expand changeling as snapshotCard
does. The snapshot must have those subtypes filled in before the source leaves as a cost.

The failing test is in AegarTheFreezingFlameTest: "Triggers when a creature that was a Giant as it was sacrificed deals
the excess damage". It has not been run yet.

---

## 96. Suspend's last-counter cast ability doesn't trigger at all while an opponent's Teferi holds the owner to sorcery timing

**Found:** 2026-12-22, card review of PLC 32 (Aeon Chronicler).

Suspend's third ability triggers whenever the last time counter is removed from the exiled card, and its only condition
is that the card is exiled (CR 702.62a). An ability triggers automatically when its trigger event happens (CR 603.2) and
is then put on the stack (CR 603.3). Teferi, Mage of Zhalfir restricts when opponents can cast spells. According to its
rulings, the owner of a suspended card can't cast it as the suspend ability resolves, but nothing stops the ability from
triggering. If Teferi leaves the battlefield while the ability is on the stack, the owner may cast the card as it
resolves.

RemoveTimeCounterFromExiledCardEffectHandler.queueCastTrigger returns early when suspendHaste is true and
GameQueryService.isHeldToSorceryTiming is true for the owner, so the ability is never put on the stack. Nobody can
respond to it, and the card stays exiled for good even if Teferi leaves right afterwards. For Aeon Chronicler only the
draw ability is put on the stack instead of both abilities. Every suspend card goes through the same method.

The likely fix is to remove that early return from queueCastTrigger.
CastExiledCardWithoutPayingManaCostEffectHandler.resolve already makes the same isHeldToSorceryTiming check as the
ability resolves, so the cast stays prohibited while Teferi is still there.
TeferiMageOfZhalfirTest.opponentCannotCastSuspendedSpellWhenLastCounterIsRemoved asserts after one resolution that no
stack entry comes from the suspended card. It will need to resolve the cast ability before making that assertion.

The failing test is in AeonChroniclerTest: "Suspend's cast trigger still goes on the stack under an opponent's Teferi
and works if Teferi leaves first".

---

## 97. Reversing the turn order swaps the players' boards, life totals and names in the game view

**Found:** 2026-12-22, card review of C19 52 (Aeon Engine).

Aeon Engine reverses the game's turn order. Its 2019-08-23 ruling says that in a two-player game, or a multiplayer game
with only two players left, this has no noticeable effect. Each player's battlefield, life total, graveyard and name
must stay with that player in any case.

ReverseTurnOrderEffectHandler.resolve reverses GameData.orderedPlayerIds in place, but that list is also the index order
of every per-player list built by GameViewProjectionFactory (getLifeTotals, getPoisonCounters, the battlefields,
graveyards, hand sizes and deck sizes). GameStateMessage carries no player ids, and applyGameState in the frontend's
game.component.ts keeps the playerIds and playerNames received in JoinGame. From the first state update after the
reversal, each client therefore reads the other player's lists at its own index. On a rejoin,
GameViewProjectionFactory.getJoinGameWithinQueryScope sends the reversed orderedPlayerIds beside GameData.playerNames,
which is never reversed, so each id is paired with the other player's name. Time Distortion and Temple of Atropos use
the same effect and are affected too.

The likely fix is a fixed seating order in GameData, kept apart from the turn order, that GameViewProjectionFactory uses
for playerIds, playerNames and every per-player list in both JoinGame and GameStateMessage. Reversing playerNames as
well would only repair the rejoin and would leave connected clients wrong. The change should also get a test that the
lists in GameStateMessage keep the order sent in JoinGame, because the added card test covers only the JoinGame view.

The failing test is AeonEngineTest, "Each player keeps their own name and life total in the game view after the turn
order reverses". It was written from reading the code and has not been run.

---

## 99. A keyword granted by an "as long as" static boost, such as Aerial Engineer's flying, survives a later effect that removes that keyword

**Found:** 2026-12-22, card review of M19 211 (Aerial Engineer).

Aerial Engineer says "As long as you control an artifact, this creature gets +2/+0 and has flying." Ability-adding and
ability-removing effects are both applied in layer 6 (CR 613.1f), in timestamp order (CR 613.7). The effect of a static
ability has the timestamp of the object it is on (CR 613.7a), and an effect from a resolving spell gets its timestamp
when it is created (CR 613.7b). So when Canopy Claws resolves on an Aerial Engineer already on the battlefield, the
creature must lose flying until end of turn and keep only the +2/+0.

The engine leaves it flying. The card is a ConditionalEffect with ControlsPermanent around a StaticBoostEffect that also
grants the keyword. LayerSystemService.admitsConditionalWrapper lets a conditional wrapper into layer 6 only when it
wraps a GrantKeywordEffect and ConditionBoardStability.readsOnlyFingerprintedState accepts its condition. This card
fails both checks, because the wrapped effect is a StaticBoostEffect and ControlsPermanent is not listed as stable. The
flying is therefore added by ConditionalStaticSelfEffectHandler through
StaticEffectSupport.applySelfOnlyConditionalStaticEffect. The static bonus assembly in GameQueryService then unions
those keywords with the finished layered keywords, after the floating RemoveKeywordEffect was already applied in the
pass, so the removal is lost. Other cards that grant a keyword through a conditional StaticBoostEffect, or through a
condition that is not listed as stable, take the same path.

The likely fix is to admit the layer 6 part of a conditional StaticBoostEffect that grants keywords in
admitsConditionalWrapper, and to list ControlsPermanent in ConditionBoardStability when its filter reads only types, as
ControlsPermanentCount already is. The power and toughness part must still be applied once in layer 7c. Conditions that
read state outside the board fingerprint need another way to respect the timestamp order, for example by comparing the
source's timestamp with later removals when the keywords are merged.

The failing test is AerialEngineerTest, "A later effect that removes flying leaves only the +2/+0 while an artifact is
controlled". It was written from reading the code and had not been run when this was reported.

---

## 100. Exiling a mutated creature with Aerial Extortionist, Soul Partition or Extraordinary Journey lets its owner cast only one of its cards

**Found:** 2026-12-22, card review of NCC 11 (Aerial Extortionist).

Aerial Extortionist reads "exile up to one target nonland permanent. For as long as that card remains exiled, its owner
may cast it." When a merged permanent leaves the battlefield, each of its components is put into the appropriate zone
(CR 731.3), and an effect that can find the new object the permanent became finds all of those objects and takes the
same actions on each of them (CR 731.3c). The owner of an exiled mutated creature must therefore be allowed to cast
every card that represented it.

ExileTargetPermanentMayPlayWithOpponentTaxEffectHandler.resolve builds its list of exiled cards from
Permanent.getMeldComponentCards, and when that is empty it uses only Permanent.getOriginalCard. A creature merged by
mutate keeps its components in getMutatedComponentCards instead, so the handler sees only the original host card.
PermanentRemovalService.removePermanentToExile does exile every component, because it uses cardsLeavingBattlefield, but
only the host card then receives the exile play permission. The remaining cards stay in exile and can't be cast. Every
card using this effect is affected, including Soul Partition and Extraordinary Journey, and for those with an opponent
tax the tax is likewise recorded only for the host card.

The likely fix is to take the list from target.cardsLeavingBattlefield() before the permanent is removed. That method
already covers mutated, melded and ordinary permanents, and the existing loop would then grant the permission for each
card.

The failing test is AerialExtortionistTest, "When it exiles a mutated creature, its owner may cast each of the cards
that represented it".

---

## 101. A Vehicle that is a creature only because of Aerial Modification or Siege Modification doesn't get bonuses from other effects that apply to creatures

**Found:** 2026-12-22, card review of AER 1 (Aerial Modification).

Aerial Modification (AER 1) says "As long as enchanted permanent is a Vehicle, it's a creature in addition to its other
types." That is a type-changing effect, applied in layer 4 (CR 613.1d). Effects that modify power and toughness are
applied later, in layer 7c (CR 613.4c), and ability-adding effects in layer 6 (CR 613.1f). An uncrewed Vehicle enchanted
with Aerial Modification is therefore already a creature when they apply. With Chief of the Foundry on the battlefield
("Other artifact creatures you control get +1/+1"), an enchanted Sleek Schooner (4/3) must be 7/6.

The engine makes it 6/5. The card wraps its GrantCardTypeEffect in an EnchantedPermanentConditionalEffect.
LayerSystemService.admitsConditionalWrapper admits that wrapper only in layer 6, and only when a branch is a "loses all
abilities" effect. Its Javadoc says that no current branch is type-changing, which is wrong for Aerial Modification and
Siege Modification. The creature type is therefore never added to the Vehicle's CharacteristicState. It is only added to
the accumulator when GameQueryService assembles the static bonus, through EnchantedPermanentConditionalEffectHandler.
GameQueryService.isCreature reads that bonus and answers yes, but the subjects of other static abilities are judged by
StaticEffectSupport.isEffectivelyCreature, which reads the layered state, finds no creature type and answers no. Every
static ability that names creatures then skips the Vehicle until it is also crewed.

The likely fix is to admit EnchantedPermanentConditionalEffect in layer 4 when one of its branches is a type-changing
effect, and to add a case for it in LayerSystemService.applyL4Effect that judges the filter on the enchanted permanent
against the states computed so far and applies the matching branch. The recorded contribution must be replayed for the
wrapper, so that the handler doesn't apply it a second time, and the Javadoc of admitsConditionalWrapper must be
corrected.

The failing test is AerialModificationTest, "An enchanted uncrewed Vehicle gets the bonus of another effect that boosts
artifact creatures you control". It was not run during the review; the defect was confirmed by reading the code.

---

## 102. Heartwood tokens are created without the artifact subtype Heartwood.

**Found:** 2026-12-22, card review of FRA 121 (Aerid Konstrari).

Aerid Konstrari creates Heartwood tokens when it enters or dies and with its {6} ability. CR 111.10x defines a Heartwood
token as a red and green Heartwood artifact token with "{T}: Add {R} or {G}.", CR 205.3g lists Heartwood among the
artifact types, and the card's official ruling says each token has the artifact subtype Heartwood.

CreateTokenEffect.ofHeartwoodToken passes an empty subtype list, and the CardSubtype enum has no HEARTWOOD constant, so
the created token is an artifact with no subtype. Every effect that reads the token's subtypes sees none. The same
factory is used by Hungering Puppetbeast, Tenured Tethermage and Soul Tether, so their tokens are wrong too.

The likely fix is to add HEARTWOOD("Heartwood") to CardSubtype, list it among the noncreature types there so it isn't
offered or granted as a creature type, and pass List.of(CardSubtype.HEARTWOOD) in CreateTokenEffect.ofHeartwoodToken.
Adding a CardSubtype constant also requires a bump of StoredSet.CONVERSION_VERSION.

The failing test is in AeridKonstrariTest, with the display name "The created token has the artifact subtype Heartwood".
It was not run during the review; the defect was confirmed by reading the code.

---

## 103. An attack trigger's defending-player condition fails as it resolves once the attacked planeswalker or battle has left the battlefield

**Found:** 2026-12-22, card review of NEC 5 (Aerial Surveyor).

Aerial Surveyor says "Whenever this Vehicle attacks, if defending player controls more lands than you, search your
library for a basic Plains card, put it onto the battlefield tapped, then shuffle." CR 508.5 makes the defending player
the controller of the planeswalker the creature is attacking (or the protector of the battle), and the one from before
if the creature is no longer attacking it. CR 608.2h uses last known information for an object that has left its zone.
So when the attacked planeswalker leaves with the trigger on the stack, the recheck CR 603.4 requires must still compare
lands with the player who controlled it.

The engine treats the condition as false and the ability does nothing.
ConditionEvaluationService.defendingPlayerControlsMoreLandsThanController calls
ConditionEvaluationService.defendingPlayer, which passes the context's attackedTargetId to
GameQueryService.defendingPlayerOfAttackTarget. That method looks for the permanent's controller on the battlefield and
returns null once the permanent is gone. The stack entry does hold the right player:
AttackTriggers.putOwnAttackAbilities sets StackEntry.defendingPlayerId, and PermanentRemovalService updates it as the
attacked planeswalker or battle leaves. The condition never reads it, unlike SubjectResolutionService and
AmountEvaluationService.

The likely fix is for ConditionEvaluationService.defendingPlayer to use the defendingPlayerId of ctx.resolvingEntry()
when the attacked permanent is no longer on the battlefield. The other conditions that go through the same method
(defending player has more cards in hand, has at most N cards in hand, is poisoned, or controls a matching permanent)
share the lookup, so abilities that check them on resolution should be checked as well.

The failing test is in AerialSurveyorTest: "The trigger still searches after the attacked planeswalker leaves the
battlefield".

---

## 104. Persist and undying don't trigger when the permanent isn't a creature as it is put into the graveyard

**Found:** 2026-12-22, card review of EVE 65 (Aerie Ouphes).

CR 702.79a defines persist as "When this permanent is put into a graveyard from the battlefield, if it had no -1/-1
counters on it, return it to the battlefield under its owner's control with a -1/-1 counter on it", and CR 702.93a words
undying the same way with +1/+1 counters. Neither needs the permanent to be a creature, and an official ruling on Aerie
Ouphes (EVE 65) says that if a creature with persist stops being a creature, persist will still work. One with the Stars
(THB 59) makes the enchanted creature only an enchantment that keeps its abilities, so an Aerie Ouphes enchanted by it
and sacrificed for its own ability should return with a -1/-1 counter.

The engine counts these abilities only for creatures. DepartureService.snapshot returns an empty keyword-instance map
for a noncreature permanent, and DepartureService.publish returns before it stores the map. PermanentRemovalService sets
undyingInstances and persistInstances to 0 unless wasCreature, both where it builds DeathLookBack and in the direct
graveyard removal path, and processGraveyardAndTriggers calls collectUndyingTrigger and collectPersistTriggers only when
wasCreature is true. The card stays in the graveyard.

A likely fix is to count and publish the persist and undying instances for every departing permanent, and to drop the
wasCreature condition from the counts and from the two collect calls. The suppression of abilities caused by creatures
dying should stay, since it is about creatures only.

The failing test is in AerieOuphesTest: "Persist still returns Aerie Ouphes if it wasn't a creature when it was
sacrificed".

---

## 105. The last known power of a source that wasn't a creature when it left the battlefield is its printed power instead of none

**Found:** 2026-12-22, card review of EVE 65 (Aerie Ouphes).

CR 208.3 says that a noncreature permanent has no power or toughness, even if it's a card with a power and toughness
printed on it. When an ability needs information about a source that has left the battlefield, it uses the source's last
known information (CR 608.2h, CR 113.7a). Aerie Ouphes (EVE 65) has "Sacrifice this creature: It deals damage equal to
its power to target creature with flying." If One with the Stars (THB 59) has made it only an enchantment, it keeps the
ability but has no power as it last existed, so the ability deals no damage.

The engine deals 3. The SourcePower case of AmountEvaluationService yields 0 for a noncreature source only while that
source is still on the battlefield. Once the source has left, it reads getLastKnownPower, or getEffectivePower of the
snapshot when that is missing. DepartureService.snapshot fills the last known power with
GameQueryService.getEffectivePower whatever the permanent's types are, and that method returns the printed power for a
noncreature permanent. Other cards that sacrifice themselves and read their own power go through the same path.

A likely fix is to record a last known power and toughness of 0 in DepartureService.snapshot when the permanent isn't a
creature, including on the stack entries' source snapshots that it updates there, and to do the same in the other places
in PermanentRemovalService that set the last known power as a permanent leaves.

The failing test is in AerieOuphesTest: "Deals no damage if Aerie Ouphes wasn't a creature when it was sacrificed".

---

## 108. A spell whose text defines X has its targets asked with X as 0 when it is cast through the cast session, so Aether Burst can take only one target

**Found:** 2026-12-22, card review of ODY 60 (Aether Burst).

Aether Burst returns up to X target creatures, where X is one plus the number of cards named Aether Burst in all
graveyards as it is cast. X is defined by the spell's text, so that is its value (CR 107.3c), and a spell cast while
another resolves follows the same casting steps, choosing targets included (CR 608.2g, 601.2c). Cast with Memory Plunder
while another Aether Burst is in a graveyard, it should be able to target two creatures.

The TARGETS step of CastAnnouncer.announceFace takes xValue from request.xValue(), which is 0 because the mana cost has
no {X}, and passes it to CastTargetSupport.begin. There takesSeveralTargets reads
TargetLegalityService.spellTargetGroupBounds, which limits the X-scaled target group to min(0, 100), so the spell counts
as one that takes at most one target and a single-permanent choice is opened. The real X is only worked out later, by
SpellCastingService.resolveCastTimeXValue, when the cast is completed with the targets already chosen. A normal cast
that submits its whole target list at once is not affected.

The likely fix is to resolve the cast-time X value (CastTimeXValueEffect, with the modifiers
SpellCastingService.resolveCastTimeXValue applies) in the TARGETS step before the candidates, the bounds and the target
choice are computed, sharing that method instead of using the announced X.

Failing test: AetherBurstTest, "Cast from a graveyard by another spell, it may target one creature plus one for each
other Aether Burst".

---

## 109. A spell with at most one optional target can't be cast with no targets through the cast session when a legal target exists

**Found:** 2026-12-22, card review of ODY 60 (Aether Burst).

A spell that says "up to" lets its caster announce how many targets they choose, zero included (CR 601.2c), and this
also holds when it is cast while another spell or ability resolves (CR 608.2g). Aether Burst cast with Memory Plunder
while no other Aether Burst is in a graveyard has X equal to one, so its caster may choose no creature.

CastTargetSupport.begin sends every spell that doesn't take several targets to PlayerInputService.beginPermanentChoice,
a choice of exactly one of the candidates, without looking at the target group's minimum. CastAnnouncer.announceFace
casts such a spell with no targets only when there are no candidates at all. When the only creature on the battlefield
is the caster's own, they have to return it. Only the several-target path, CastTargetSupport.askNext, offers a choice
that may be left empty for a group with a minimum of zero.

The likely fix is to have CastTargetSupport.begin use the group-by-group path, or another choice that can be declined,
whenever the spell's single target group has a minimum of zero. This is separate from the X value being read as 0 in the
same step: with X correctly resolved to one, the spell still takes at most one target and still reaches the mandatory
choice.

Failing test: AetherBurstTest, "Cast from a graveyard by another spell with X equal to one, it may be cast with no
targets".

---

## 110. A spell that returns several target permanents to hand judges each one after the earlier ones have left, so a creature returned with an ability-removing Aura still triggers its leaves-the-battlefield ability

**Found:** 2026-12-22, card review of E02 7 (Aether Gale).

Aether Gale (E02 7) says "Return six target nonland permanents to their owners' hands." An action taken on multiple
objects is in most cases processed simultaneously (CR 608.2f), and leaves-the-battlefield abilities look back in time,
using the existence of those abilities and the appearance of objects immediately prior to the event (CR 603.10,
603.10a). If Darksteel Mutation enchants Thragtusk and Aether Gale returns both, Thragtusk had no abilities immediately
before the event, so its "When this creature leaves the battlefield" ability must not trigger.

The engine creates a Beast when the Aura was chosen as a target before the creature.
ReturnToHandEffectHandler.resolveTarget loops over the targets and calls bounceTarget for each, which calls
PermanentRemovalService.removePermanentToHand without first taking a snapshot of all the departing permanents. The event
batch that EffectResolutionService opens around the handler only delays trigger matching.
PermanentRemovalService.hadPrintedAbilitiesBeforeRemoval finds no entry in GameData.simultaneousDyingPermanents and
reads the live battlefield, where the Aura is already gone, so the departure is recorded as having had its printed
abilities. Other characteristics recorded at departure, such as power, toughness and card types, are read from the live
battlefield in the same way. The handler's subjects that return a whole set, such as the one Hubris uses, don't have
this problem because BounceSupport.applyReturnPermanentsToHand wraps its loop in performSimultaneousRemovals.

A likely fix is to collect the target permanents that will be returned in resolveTarget and run the loop of returns
inside PermanentRemovalService.removeTogether, which takes the snapshots and opens the leave batch. The life loss and
card draw riders and the return of target spells should keep working as they do now.

The failing test is AetherGaleTest, "Returning an ability-removing Aura with its creature does not restore the
creature's leave trigger".

---

## 111. Aether Gust puts a spell cast with flashback on the bottom of its owner's library instead of exiling it

**Found:** 2026-12-22, card review of M20 42 (Aether Gust).

Aether Gust (M20 42) has the owner of a red or green spell or permanent put it on their choice of the top or bottom of
their library. A card cast with flashback is exiled instead of being put anywhere else any time it would leave the stack
(CR 702.34a), so such a spell must be exiled whichever end its owner chooses.

The top choice delegates to PutTargetPermanentIntoLibraryNFromTopEffectHandler.putSpellIntoLibrary, which checks
StackEntry.isCastWithFlashback() and exiles the card. The bottom choice runs
PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffectHandler.putOnBottom, which removes the spell from the stack and
adds its card to the owner's library without that check. Clash of Elements, Sudden Setback and Plan for All Outcomes use
the same effect, so they share the defect wherever they can target such a spell. The sibling
PutTargetSpellOrPermanentOrGraveyardCardOnTopOrBottomOfLibraryEffectHandler already has the check in its own bottom
branch.

The likely fix is to exile the card in putOnBottom when the spell was cast with flashback, preferably by sharing one
spell-to-library routine between the top and bottom placements.

The failing test is AetherGustTest, "A red spell cast with flashback is exiled when its owner chooses the bottom". It
has not been run yet.

---

## 112. Aether Gust puts only the Adventure face of an Adventure spell on the bottom of its owner's library

**Found:** 2026-12-22, card review of M20 42 (Aether Gust).

When Aether Gust (M20 42) puts a red or green Adventure spell, such as Stomp, into its owner's library, the whole
adventurer card must go there. In every zone except the stack, an adventurer card has only its normal characteristics
(CR 716.4), so the library should contain Bonecrusher Giant.

For the bottom choice, PutTargetSpellOrPermanentOnTopOrBottomOfLibraryEffectHandler.putOnBottom adds
StackEntry.getCard() to the library. For an Adventure spell that is the Adventure face, so a standalone Stomp ends up in
the library and the Giant is lost. The top choice is correct because
PutTargetPermanentIntoLibraryNFromTopEffectHandler.putSpellIntoLibrary uses StackEntry.getPhysicalCard(), which is
documented as the card that moves when the object leaves the stack. A split card cast as one half has the same problem
at the bottom, because its physical card is the whole card (CR 709.4).
PutTargetSpellOrPermanentOrGraveyardCardOnTopOrBottomOfLibraryEffectHandler.putSpellOrPermanentOnBottom also uses
getCard() and needs the same correction.

The likely fix is to use getPhysicalCard() for the card and its owner in both bottom branches, preferably through one
routine shared with the top placement.

The failing test is AetherGustTest, "A red Adventure spell put on the bottom is the whole adventurer card in the
library". It has not been run yet.

---

## 113. "You may pay {E}{E}" is still offered to a player who doesn't have enough energy on cards that build the payment from MayEffect and a negative EnergyCountersEffect

**Found:** 2026-12-22, card review of AER 51 (Aether Poisoner).

Aether Poisoner (AER 51) reads "Whenever this creature attacks, you may pay {E}{E}. If you do, create a 1/1 colorless
Servo artifact creature token." A player can't pay a cost without the resources to pay it fully (CR 118.3), and while an
effect is applied a player can't choose an illegal or impossible option (CR 608.2d). With fewer than two energy counters
the controller can't choose to pay, so no choice should be offered.

The card wraps ConditionalEffect(ControllerEnergyAtLeast(2), SequenceEffect.of(EnergyCountersEffect(-2),
CreateTokenEffect)) in a MayEffect. MayEffectHandler.resolve withholds the choice for many impossible actions, such as
discards, sacrifices, counter removals and library searches, but has no check for energy. It therefore asks the player
whatever their energy total is. The energy condition is only read after the player accepts, and then nothing happens.
The final game state is the same as after declining, but the player is asked to make an impossible payment.

The same MayEffect construction with a ControllerEnergyAtLeast condition should be checked on the other cards that use
that condition with a ConditionalEffect, among them Aether Chaser, Aether Swooper, Aether Herder, Aether Inspector,
Aetherstorm Roc, Aetherstream Leopard, Voltaic Brawler and the Thriving creatures.

The likely fix is to build the payment as UnlessPaysEffect.youMayPay(new PayEnergyCost(2), CreateTokenEffect), the form
the PayEnergyEffect Javadoc prescribes. UnlessPaysEffectHandler already drops a payer who has no way to pay before it
asks. Tests of the other cards that answer the prompt without enough energy will need to expect no prompt.

The failing tests are in AetherPoisonerTest: "A player without energy isn't offered the payment and gets no Servo" and
"A player with a single energy counter isn't offered the payment and keeps the counter".

---

## 116. "If you discard a [quality] card this way" still reads the characteristics of a card Library of Leng put into the library unrevealed

**Found:** 2026-12-22, card review of INV 227 (Aether Rift).

Aether Rift says "If you discard a creature card this way, return it from your graveyard to the battlefield unless any
player pays 5 life." CR 701.9c says that if a card is discarded, but an effect causes it to be put into a hidden zone
instead of into its owner's graveyard without being revealed, all values of that card's characteristics are considered
to be undefined. Library of Leng's ruling confirms that the card goes directly to the library and is not revealed unless
the spell or ability requiring the discard says it is. Such a card is therefore not a creature card discarded this way,
and no player should be offered the payment.

The engine offers it anyway. ConditionEvaluationService.isMet, in its HappenedThisWay case with a card filter, looks up
each card recorded by the DISCARD step with GameQueryService.findCardById, which also searches libraries, and matches
the filter against the card's real characteristics. With Library of Leng's replacement accepted, Aether Rift asks each
player to pay 5 life, a player can pay for nothing, and the prompt reveals that the hidden card is a creature. The same
condition, HappenedThisWay.toACard(StepKind.DISCARD, ...), is used by about thirty cards, such as Lumengrid Augur,
Civilized Scholar and Seasoned Cryomancer. Discard triggers already follow the rule through
LibraryTriggers.isDiscardedToLibraryUnrevealed.

The likely fix is to leave out, for a DISCARD step with a card filter, every recorded card that a discard replacement
put into a library unrevealed, sharing the check LibraryTriggers uses. The unfiltered "if you discarded a card this way"
must keep counting such a card, because it was still discarded. twoCardsShareTypes in the same class looks up discarded
cards the same way and needs the same exclusion.

The failing test is AetherRiftTest, "A creature card discarded unrevealed onto the library by Library of Leng isn't a
creature card discarded this way: no payment is offered". It replaces an earlier test that expected the payment to be
offered.

---

## 117. Resolving spells and abilities that look for tokens ignore creatures made tokens by Intangible Vibes

**Found:** 2026-12-22, card review of DST 37 (Aether Snap).

Intangible Vibes says "All creatures are tokens. (They're considered tokens for spells and abilities. After a creature
leaves the battlefield, it ceases to exist.)" Aether Snap's "exile all tokens" must therefore exile every creature while
Intangible Vibes is on the battlefield, including those represented by nontoken cards.

The engine exiles only permanents whose card is itself a token. ExileTargetPermanentEffect.all(new
PermanentIsTokenPredicate()) is resolved by SubjectResolutionService.controlledBy, which calls
PredicateEvaluationService.matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext). Its
PermanentIsTokenPredicate case returns permanent.getCard().isToken() and never reads the token status given by a
continuous effect. The overload that takes a CharacteristicState does check state.isTokenized(), and
GameQueryService.isToken(GameData, Permanent) also includes it, so static abilities such as Intangible Virtue's and the
populate action see these creatures as tokens while predicate checks made as a spell or ability resolves do not. Every
card that uses PermanentIsTokenPredicate through this overload has the same problem, and a filter for nontoken
permanents built by negating it wrongly matches these creatures.

The likely fix is for the PermanentIsTokenPredicate case of that overload to answer from the active layered state when a
layered pass is running, and otherwise from gameQueryService.isToken(gameData, permanent) when game data is available
and no static evaluation is active, as the PermanentHasSubtypePredicate case does for subtypes.

The failing test is in AetherSnapTest: "Exiles nontoken creatures that Intangible Vibes makes tokens".

---

## 118. Aether Tradewinds returns its two targets as two separate events, so a permanent returned first does not see the second one return

**Found:** 2026-12-22, card review of KLD 38 (Aether Tradewinds).

Aether Tradewinds (KLD 38) says "Return target permanent you control and target permanent you don't control to their
owners' hands." This is one action taken on two objects, which is in most cases processed simultaneously (CR 608.2f).
Leaves-the-battlefield abilities and abilities that trigger when an object all players can see is put into a hand look
back in time, using the existence of those abilities immediately prior to the event (CR 603.10, 603.10a). If the caster
returns their own Warped Devotion together with an opponent's permanent, Warped Devotion must trigger twice, once for
each permanent.

The engine triggers it only for its own return. The AetherTradewinds constructor adds a separate
ReturnToHandEffect.target() to each of its two target groups, without marking them as simultaneous.
EffectResolutionService resolves each effect in its own rules-event batch, and ReturnToHandEffectHandler.resolveTarget
moves one permanent per effect. The first permanent's departure is therefore matched and finished before the second
permanent leaves, when Warped Devotion is no longer on the battlefield. For the same reason, an opponent's creature
returned with the caster's ability-removing Aura is judged after the Aura has gone.

This is not the same cause as the Aether Gale entry, where one effect loops over all its targets. Wrapping that loop in
PermanentRemovalService.removeTogether would not join two separate effects. Peel from Reality, Run Away Together and
Withdraw also contain two separate targeted return effects, and should be checked against their wording at the same
time.

The likely fix is to return the targets of both groups in one step that collects every still-legal target and removes
them inside PermanentRemovalService.removeTogether. Marking the two effects as simultaneous would share the event batch,
but the snapshots of both permanents must also be taken before the first one leaves. An illegal target must still be
skipped while the other one is returned.

The failing test is AetherTradewindsTest, "Warped Devotion returned together with an opponent's permanent triggers for
both".

---

## 119. A spell with exactly X targets is refused as having no legal targets when an effect that sets X to 0 checks its targets before offering the cast

**Found:** 2026-12-22, card review of EXO 27 (Aether Tide).

Aether Tide (EXO 27) costs {X}{U} and says "Return X target creatures to their owners' hands." When an effect lets a
player cast it while paying neither its mana cost nor an alternative cost that includes X, the only legal choice for X
is 0 (CR 107.3b). The number of targets is then zero, so the spell can be cast whatever is on the battlefield (CR
601.2c). The Infamous Cruelclaw exiles cards until a nonland card and lets its controller cast that card by discarding a
card rather than paying its mana cost, so it should offer Aether Tide with X equal to 0.

The engine never offers it. ExileTopUntilNonlandMayCastByDiscardEffectHandler.resolve calls
CastTargetSupport.hasLegalTargetSet for every card whose getMaxTargets() is above 0. That method knows nothing about X:
it loops up to Card.getMaxTargets() and, when it runs out of candidates, accepts only if it has already filled
Card.getMinTargets() slots. For a group declared with Card.targetExactlyX both numbers are the declared sanity ceiling,
Integer.MAX_VALUE for Aether Tide and 100 for Scorched Earth, so the check fails on any normal battlefield. The handler
then logs that the spell has no legal targets and leaves it in exile. ExileFreeCastQueueSupport.hasLegalModeOrTarget
makes the same call for cards cast from the free-cast queue, so spells cast that way are exposed to the same refusal.
CastAnnouncer avoids the problem in its own target step by counting legal targets against the announced X for such
spells.

The likely fix is to give CastTargetSupport.hasLegalTargetSet the X value of the cast, 0 for these free casts, and to
compute the least and most targets from it, for example with TargetLegalityService.spellTargetGroupBounds as
hasLegalGroupTargetSet in the same class already does. A spell whose bounds are zero then has a legal target set at
once. The later checks for a required target in the two callers should also accept a spell that needs no targets at that
X when no candidate exists. This is separate from the documented defect in which the cast session's target step can't be
answered with no targets: here the cast is never offered at all.

The failing test is AetherTideTest, "Exiled by The Infamous Cruelclaw, it may be cast with X equal to 0 and no targets".
It checks only that the cast is offered, so it does not depend on the target step.

---

## 120. A player activating an ability with Phyrexian mana in its cost can't choose to pay 2 life while they have mana of that color

**Found:** 2026-12-22, card review of MOM 88 (Aetherblade Agent // Gitaxian Mindstinger).

Aetherblade Agent (MOM 88) has "{4}{U/P}: Transform this creature. Activate only as a sorcery." CR 107.4f says a
Phyrexian mana symbol can be paid either with one mana of its color or by paying 2 life. CR 601.2b has the player
announce which of the two they intend to pay for each such symbol, and CR 602.2b applies that step to activating
abilities. A player with {U} and four colorless mana floating may therefore pay 2 life and keep the blue mana for
another spell.

The engine makes the choice itself. AbilityActivationService.payManaCost calls ManaCost.payPhyrexianManaAuto, which
spends mana of the symbol's color whenever the rest of the cost stays payable and uses life only otherwise. The
affordability check and AbilityActivationService.paysPhyrexianWithLife use the same automatic choice. Neither
ActivationRequest nor ActivateAbilityRequest has a field to announce the life payment, and nothing asks the player.
Spells already do this correctly: CastAnnouncer.announcePhyrexian asks how many symbols to pay with life and records the
answer as phyrexianLifeCount. Every activated ability with a Phyrexian mana symbol in its cost is affected, for example
Immolating Souleater's.

The likely fix is to add a Phyrexian life count to ActivationRequest and ask for it before any cost is paid, with the
same number prompt the cast uses, limited by the player's life and by whether they can pay life. The affordability
check, paysPhyrexianWithLife and payManaCost should then use the announced count through
ManaCost.withoutPhyrexianSymbols and demand colored mana for the remaining symbols. The prompt can be skipped when only
one way to pay is possible.

Failing test: AetherbladeAgentTest, "Can choose to pay 2 life for the Phyrexian mana while blue mana is available". It
expects the same number prompt that spells use.

---

## 122. A land card with an Adventure in hand is never offered by effects that let a player cast spells from hand without paying their mana costs

**Found:** 2026-12-22, card review of DRC 17 (Aetherflux Conduit).

Aetherflux Conduit says "You may cast any number of spells from your hand without paying their mana costs." A land card
with an Adventure, such as Zanarkand, Ancient Metropolis // Lasting Fayth, can be cast as its Adventure this way: when
casting an adventurer card as an Adventure, only the alternative characteristics are evaluated to see if it can be cast
(CR 716.3a, 601.3e). The official rulings on Zanarkand say that effects that allow a player to cast a spell without
paying its mana cost may be applied to the Adventure.

HandFreeCastOfferSupport.offers loops over the hand and skips a card as soon as card.hasType(CardType.LAND) is true.
That check looks only at the card's normal characteristics and comes before the code that adds the Adventure offer, so
the land's Adventure is never offered. If the hand holds nothing else castable, the player gets no prompt at all.
MayCastAnySpellFromHandWithoutPayingManaCostEffectHandler builds Aetherflux Conduit's offers there, and other cards
using that effect, such as Maelstrom Archangel, share the gap. CastCardsWithoutPayingManaCostEffectHandler and
CastCardEffectHandler use the same class. This is separate from the Abstract Performance entry, whose cause is in
GraveyardReturnSupport and LibraryChoiceHandlerService.

The likely fix is to apply the land check only to the offer of the card as itself, and to judge the Adventure offer by
the Adventure face alone, including whether its additional costs can be paid.
MayCastHandlerService.handleMayCastFromHandWithoutPaying already gives an Adventure offer the Adventure's
characteristics before its own land check, so that check should not reject the cast.

The failing test is AetherfluxConduitTest, "A land card with an Adventure in hand may be cast for free as its Adventure
(CR 716.3a)". It has not been run yet.

---

## 125. Choosing a single card from the top of the library to put onto the battlefield ignores Grafdigger's Cage

**Found:** 2026-12-22, card review of DIS 101 (Aethermage's Touch).

Aethermage's Touch (DIS 101) reveals the top four cards of its controller's library and lets them put a creature card
from among them onto the battlefield. Grafdigger's Cage says creature cards in graveyards and libraries can't enter the
battlefield. A "can't" effect takes precedence over one that directs something to happen (CR 101.2), and a player can't
choose an impossible option while a spell resolves (CR 608.2d). With the Cage on the battlefield, no revealed creature
card may be put onto the battlefield, and all four cards go to the bottom of the library.

The engine offers the creature and puts it onto the battlefield.
LookAtTopCardsEffectHandler.resolveMayPutOntoBattlefield builds the list of eligible cards from the mana value limits
and the card predicate only, and never asks GameQueryService.isCardBlockedFromEnteringFromZone. For a single pick it
then opens a LibrarySearch prompt. The LibraryChoiceHandlerService branch that answers it for revealed cards places the
chosen card with BattlefieldEntryService.putPermanentOntoBattlefield, again without the check.
BattlefieldPlacementService.place only stops blocked cards that come from exile. The multiple-pick path through
LibraryRevealChoice does check for blocked cards, as do ordinary library searches in SearchLibraryEffectHandler. The
same gap affects the other cards that use the single-pick path, such as Mayael the Anima, Call to the Kindred and
Summoning Trap, and other CardsCantEnterBattlefieldFromZonesEffect sources that cover libraries.

The likely fix is to leave out cards for which isCardBlockedFromEnteringFromZone returns true for Zone.LIBRARY when
resolveMayPutOntoBattlefield collects the eligible cards for a single pick, so that a reveal with only blocked cards
goes straight to its handling of the rest. For an effect that exiles the cards before choosing, the zone to check is
Zone.EXILE.

The failing test is AethermagesTouchTest, "With Grafdigger's Cage on the battlefield, no creature can be chosen and all
revealed cards go to the bottom".

---

## 126. Flanking doesn't trigger for a creature that is put onto the battlefield blocking

**Found:** 2026-12-22, card review of GPT 22 (Aetherplasm).

Flanking means "Whenever this creature becomes blocked by a creature without flanking, the blocking creature gets -1/-1
until end of turn" (CR 702.25a). An ability that triggers whenever a creature becomes blocked by a creature also
triggers if a creature is put onto the battlefield blocking that creature (CR 509.3d). So when Aetherplasm blocks a
creature with flanking, returns to hand and puts a creature without flanking onto the battlefield blocking that
attacker, flanking must trigger again and give the new blocker -1/-1.

Instead the new blocker is unaffected. Flanking abilities are put on the stack only by
CombatBlockService.putFlankingAbilities, which is called for declared blocks and by applyBlockFromEffect.
CombatBlockService.markTokenAsBlocking, which handles every creature that enters the battlefield blocking, emits its
ENTERED_BLOCKING event without calling it. Brimaz, King of Oreskos, Flash Foliage and Mirror Match use the same method
for their tokens and are affected too.

The likely fix is for markTokenAsBlocking to make the same check as applyBlockFromEffect after it emits the event: if
the attacker has flanking and the entering creature doesn't, call putFlankingAbilities, then order the new triggers in
APNAP order.

The failing test is AetherplasmTest, "Flanking of the attacker triggers for the creature put onto the battlefield
blocking it".

---

## 127. "Becomes blocked by a creature" abilities of attachments and of permanents watching any creature don't trigger for a creature put onto the battlefield blocking

**Found:** 2026-12-22, card review of GPT 22 (Aetherplasm).

Infiltration Lens says "Whenever equipped creature becomes blocked by a creature, you may draw two cards." Such an
ability triggers once for each creature that blocks, and also if a creature is put onto the battlefield blocking that
creature (CR 509.3d). If Aetherplasm blocks the equipped creature and is replaced by another creature that enters
blocking it, the Lens must trigger once for Aetherplasm and once more for the replacement.

Instead it triggers only for Aetherplasm. In BlockTriggers.trigger, the ENTERED_BLOCKING case calls becomesBlocked,
attachedCombat (only for a newly blocked attacker) and creatureYouControlBecomesBlocked, but never attachedPerBlocker,
which handles the EACH_BLOCKER abilities of Auras and Equipment. The EFFECT case does call it.

The ENTERED_BLOCKING case also omits creatureBecomesBlocked. Abilities of permanents that watch any creature becoming
blocked by a creature, such as No Quarter and Righteous Indignation, are therefore missed for an entering blocker.
Abilities that watch any creature becoming blocked, such as Spined Sliver and Berserk Murlodont, are missed when the
entering creature blocks a previously unblocked attacker, for which CR 509.3c requires a trigger.

The likely fix is to add both calls to the ENTERED_BLOCKING case as the EFFECT case has them: attachedPerBlocker for the
attacker and the entering blocker, and creatureBecomesBlocked with the attacker in its blocked list only when the event
is newly blocked. The "blocks" abilities must stay out of that case, because they don't trigger for a creature put onto
the battlefield blocking (CR 509.3a, CR 509.3b).

The failing test is AetherplasmTest, "Infiltration Lens triggers again for the creature put onto the battlefield
blocking the equipped creature".

---

## 128. Choosing new targets for a single-target spell with X in its target restriction treats X as 0

**Found:** 2026-12-22, card review of C15 9 (Aethersnatch).

Aethersnatch gains control of target spell and lets its new controller choose new targets for it. Any new target must be
legal (CR 115.7d), and while a spell is on the stack the X in its mana cost equals the value announced for it (CR
107.3a). When Repeal ("Return target nonland permanent with mana value X to its owner's hand") is cast with X = 2 and
Aethersnatch takes control of it, the new target may therefore be any other nonland permanent with mana value 2.

The engine judges the new target with X = 0. MayCopyHandlerService.handleRedirectRetargetChoice hands the choice to
PsychicBattleSupport.beginPermanentChoice, which collects the legal targets through collectLegalAlternatives. A spell
with one target keeps it in targetId, so usesTargetGroups is false and isLegalReplacement decides. For a spell that
targets a permanent or player, that method ends in the TargetLegalityService.checkSpellTargeting overload that takes no
X and passes a fixed 0, although the stack entry holds the right value. With only mana value 2 permanents available
nothing is offered and Repeal keeps its original target. A permanent with mana value 0 would be offered although it is
illegal, and Repeal would then not resolve. Killing Glare's "creature with power X or less" goes through the same check,
and so do the other effects that let a player choose new targets this way, such as Commandeer, Redirect and Deflecting
Swat.

The likely fix is to pass entry.getXValue() from isLegalReplacement into a checkSpellTargeting overload that accepts it,
and to add the X to the FilterContext used there for the entry's own target filter. The branch of the same method for
spells that target a spell on the stack also leaves X out, so a restriction such as Spell Blast's should be corrected
with it. Spells whose targets are a target-group list already pass their X through groupLegality. This is a different
code path from the entry about copied abilities, which concerns ValidTargetService.computeValidTargetsForAbility.

The failing test is AethersnatchTest, "A new target for a controlled spell with X must be legal for the X it was cast
with". It was not run during the review; the defect was confirmed by reading the code.

---

## 129. Aetherspouts asks the owners of attacking creatures in battlefield order instead of starting with the active player

**Found:** 2026-12-22, card review of M15 44 (Aetherspouts).

Aetherspouts (M15 44) has each attacking creature's owner choose the top or bottom of their library. Its 2014-07-18
ruling says that the active player makes all of their choices first, followed by each other player in turn order, which
is the APNAP order of CR 101.4.

PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler.resolve collects the attackers in battlefield order, and
beginNextChoice asks the owner of the first one still pending. In a two-player game, if the active player attacks with a
creature owned by the opponent and that creature comes before the active player's own attacker on the battlefield, the
nonactive opponent is asked first.

The likely fix is to sort the attacking creatures by their owner's place in turn order from the active player before the
first choice, as PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler.resolve already does.

The failing test is AetherspoutsTest, "The active player chooses before the nonactive owner of a stolen attacker". It
has not been run yet.

---

## 130. Aetherspouts removes the attacking creatures one after another, so an attacker's leave trigger misses the creatures that leave with it

**Found:** 2026-12-22, card review of M15 44 (Aetherspouts).

Aetherspouts (M15 44) puts all attacking creatures into their owners' libraries. The choices are made first and then the
actions happen simultaneously (CR 101.4, 608.2f). Leaves-the-battlefield abilities look back in time, using the
existence of those abilities immediately prior to the event (CR 603.10, 603.10a), so an attacking Dour Port-Mage must
see another attacker of its controller leave with it and draw a card.

CombatMultiChoiceContinuation.putAttackingCreaturesOnLibrary loops over the creatures and calls
PermanentRemovalService.removePermanentToLibraryTop or removePermanentToLibraryBottom for each, without opening a leave
batch or taking a snapshot of all the departing creatures. Each removal opens and closes its own event batch, so its
triggers are matched before the next creature leaves. If Dour Port-Mage is removed first, it is already gone when the
other creature leaves and its ability doesn't trigger. This is related to the Aether Gale entry about returning several
targets to hand, but it is in different code, and here even the event batch is missing.

The likely fix is to run both loops, for the top and the bottom creatures, inside one
PermanentRemovalService.removeTogether call that is given all the departing creatures.

The failing test is AetherspoutsTest, "An attacker sees the other attackers leave the battlefield at the same time". It
has not been run yet.

---

## 131. Aetherspouts's bottom ordering adds cards to the library that never went there, such as an unearthed attacker that was exiled instead

**Found:** 2026-12-22, card review of M15 44 (Aetherspouts).

When Aetherspouts (M15 44) puts several of one owner's creatures on the bottom, that owner may arrange those cards in
any order (CR 401.4). Only cards that were actually put into the library may be arranged. An unearthed creature that
would leave the battlefield is exiled instead of being put anywhere else (CR 702.84a), and a token that has left the
battlefield can't move to another zone (CR 111.8).

CombatMultiChoiceContinuation.putAttackingCreaturesOnLibrary records creature.getCard() for every creature for which
PermanentRemovalService.removePermanentToLibraryBottom returns true. That method also returns true when a replacement
effect exiled the permanent and when the permanent was a token. The recorded cards then go into a
LibraryBottomReorderRequest, and LibraryReorderInteractionHandler.handleAnswer adds all of them to the library. An
unearthed Dregscape Zombie sent to the bottom together with another creature therefore ends up both in exile and in the
library. Tokens are offered for ordering and put into the library until state-based actions remove them.

Using getCard() is also wrong for a permanent whose displayed card is not its physical card, such as a transformed
creature or a creature that is a copy. The removal puts Permanent.cardsLeavingBattlefield() into the library, so the
displayed card doesn't match the card that is there and is added next to it.

The likely fix is to build the ordering request from the physical cards of cardsLeavingBattlefield() that are found in
the owner's library after the removals, and to ask only when at least two of them are there.

The failing test is AetherspoutsTest, "An unearthed attacker sent to the bottom is exiled and isn't ordered with the
other cards". It has not been run yet.

---

## 132. Creatures Aetherspouts sends to the bottom are missing from the library until the stack is empty when another spell or ability is below it

**Found:** 2026-12-22, card review of M15 44 (Aetherspouts).

Aetherspouts (M15 44) puts each creature on the top or bottom of its owner's library as it resolves, and an owner with
several cards going to the bottom arranges them then (CR 401.4). This is part of the spell's resolution, so it must be
finished before the spell is put into its owner's graveyard as the final part of that resolution (CR 608.2n) and before
anything below it on the stack resolves.

When one owner has two or more creatures going to the bottom,
CombatMultiChoiceContinuation.putAttackingCreaturesOnLibrary takes their cards back out of the library and queues them
in GameData.pendingLibraryBottomReorders. InputCompletionService.processMayAbilitiesThenAutoPass begins such a queued
ordering only when the stack is empty. If Aetherspouts was cast in response to a spell or an attack trigger, or a
creature leaving puts a trigger on the stack, the owner isn't asked, and the cards are in no zone while the other
objects resolve. A draw, search or count of the library in the meantime sees the wrong library. The question is asked
only when some later player input finishes with an empty stack.

The likely fix is to begin the queued ordering as part of Aetherspouts's own resolution, whatever else is on the stack,
for example by calling WarpWorldService.beginNextPendingLibraryBottomReorder right after the creatures are moved. The
cards could also stay in the library until the owner's order is applied. Other effects that queue a
LibraryBottomReorderRequest should be checked for the same delay.

The failing test is AetherspoutsTest, "The owner orders the bottom cards at once while another spell is still on the
stack". It has not been run yet.

---

## 133. A nontoken copy of an Aeve, Progenitor Ooze storm token isn't legendary

**Found:** 2026-12-22, card review of MH2 148 (Aeve, Progenitor Ooze).

Aeve, Progenitor Ooze (MH2 148) says "Aeve isn't legendary if it's a token." That is a static ability with a
type-changing effect applied in layer 4 (CR 613.1d), and type-changing effects are not copied (CR 707.2). Storm itself
only says to copy the spell (CR 702.40a), with no exception for the legendary supertype. A storm copy is therefore still
legendary in its copiable values. A Clone that enters as a copy of an Aeve token copies the legendary supertype and the
static ability, and because the Clone isn't a token, it is legendary.

The AeveProgenitorOoze constructor adds withoutSupertypes(Set.of(CardSupertype.LEGENDARY)) to its storm effect.
CopyControllerCastSpellEffectHandler.createCopy then removes the supertype from the copy's card, so it is missing from
the copiable values. PermanentCopierService.applyCloneCopy copies the supertypes from that card, so the Clone is
nonlegendary and the legend rule never applies to it. The storm copies are also wrongly nonlegendary spells on the
stack, before they become tokens.

The likely fix is to remove the withoutSupertypes call from AeveProgenitorOoze. The card already has the static
LoseAllLandTypesEffect.supertype ability, filtered to tokens, which makes every Aeve token nonlegendary on the
battlefield.

The failing test is AeveProgenitorOozeTest, "A nontoken Clone of a storm token is legendary".

---

## 134. A spell with only optional targets isn't offered for a free cast from the library when it has no legal target

**Found:** 2026-12-22, card review of KLD 193 (Aetherworks Marvel).

Aetherworks Marvel says "You may cast a spell from among them without paying its mana cost." A spell with a variable
number of targets lets its caster announce how many they choose (CR 601.2c), and a spell that requires targets may allow
zero to be chosen (CR 115.6). A cast made while an ability resolves follows the same steps (CR 608.2g). Scale the
Heights (ZNR 202, "Put a +1/+1 counter on up to one target creature. You gain 2 life. You may play an additional land
this turn. Draw a card.") can therefore be cast with no targets when there are no creatures on the battlefield.

The engine never offers it. LookAtTopCardsAndMayCastEffectHandler.offersFace calls
LibraryChoiceHandlerService.canCastFromLibraryWithoutPaying, which asks freeCastRefusal. For a nonmodal spell that
method requires legalTargetsForCastWithoutPaying to return at least one target whenever EffectResolution.needsTarget is
true, and needsTarget doesn't look at the target group's minimum. With no candidates the spell is refused as having "no
legal targets", so it goes to the bottom of the library with the other cards. If nothing else is castable, the player
gets no prompt at all. A spell with several optional targets is refused the same way: CastTargetSupport.castableTargets
returns only the first target's candidates, and that list is empty even though hasLegalGroupTargetSet has accepted the
spell. LibraryChoiceHandlerService.legalModalOptions, through legalNextModes, makes the same non-empty check for the
modes of a modal spell. The other callers of freeCastRefusal, such as discover, library searches that cast the card
found, and Abstract Performance, share the refusal.

The likely fix is to have freeCastRefusal and legalNextModes accept a spell when every target group's minimum is zero,
or more generally when each group can be given its least number of targets, instead of requiring a non-empty candidate
list. CastAnnouncer.announceFace already casts such a spell with no targets when there are no candidates, through
choosesUpToZeroTargets, so only the check before the offer has to change. This is separate from the documented defect in
which the cast session's target step can't be answered with no targets when a legal target exists, and from the one
about spells with exactly X targets, whose cause is in CastTargetSupport.hasLegalTargetSet.

The failing test is AetherworksMarvelTest, "A spell with up to one target may be cast with no targets when there is no
legal target (CR 601.2c)". It has not been run yet.

---

## 135. Afterburner Expert's exhaust trigger returns it to the battlefield even if it left the graveyard before the ability resolved

**Found:** 2026-12-22, card review of DFT 150 (Afterburner Expert).

Afterburner Expert (DFT 150) has "Whenever you activate an exhaust ability, return this card from your graveyard to the
battlefield." An object that moves from one zone to another becomes a new object with no relation to its previous
existence (CR 400.7). So if the card is exiled in response, for example with Tormod's Crypt, is returned to its owner's
hand, or leaves the graveyard and comes back, the ability must not return it.

The engine returns it anyway. SpellTriggers.collectGraveyardActivationTriggers puts the ability on the stack with the
record built by SpellTriggers.activationRecord, which never calls StackEntry.setSourceGraveyardEntryVersion. The cast
abilities of graveyard cards in the same class do record it. As the ability resolves,
PutCardsOntoBattlefieldEffectHandler asks SubjectResolutionService.sourceObjectCard for the card. With no recorded stay
and no source permanent, that method falls back to looking for the card by id in the hand, exile and graveyard. It finds
the new object in whichever of those zones it is in, and the handler puts it onto the battlefield from there.

This is separate from entry 63, which is about cast abilities of cards in exile that don't record their exile stay. That
is a different collector and a different zone, although the fallback in sourceObjectCard is the same.

The likely fix is to have collectGraveyardActivationTriggers read gameData.graveyardEntryVersion(card.getId()) as the
ability triggers and stamp it on the entry with setSourceGraveyardEntryVersion, together with the activation record.
sourceObjectCard then already returns nothing once that stay has ended.

The failing test is in AfterburnerExpertTest: "Doesn't return Afterburner Expert if it was exiled from the graveyard
before the trigger resolved". It was not run during the review; the defect was confirmed by reading the code.

---

## 136. A spell that returns "up to" some target cards from graveyards to the battlefield can't be cast with no targets while cards in graveyards can't be targeted

**Found:** 2026-12-22, card review of TDC 25 (Afterlife from the Loam).

Afterlife from the Loam (TDC 25) says "For each player, choose up to one target creature card in that player's
graveyard." The player announces how many targets they choose as they cast the spell (CR 601.2c), and zero is a legal
number here. With Ground Seal or Silent Gravestone on the battlefield no card in a graveyard can be targeted, but the
spell can still be cast with no targets.

The engine silently drops the cast when a graveyard has a matching card. In
SpellCastingService.handCastGraveyardTargets, the branch for a ReturnTargetCardsFromGraveyardToBattlefieldEffect that
isn't X-scaled counts the matching cards without asking GameQueryService.canGraveyardCardsBeTargeted. The count is above
zero, so it calls GraveyardTargetingService.handleUpToNGraveyardSpellTargeting and returns CHOICE_BEGUN. That method
reads the graveyards through targetableGraveyard, which returns null under the restriction, finds no candidates and
returns without opening a choice because the minimum is zero. SpellCastingService.checkTargetLegality then throws
CastStoppedForGraveyardTargets, the card goes back to hand, and the replay stored in
graveyardTargetOperation.stoppedCast waits for an answer that nobody was asked for. The sibling branches for returning
cards to hand, putting them on top of the library and shuffling them into the library do check the restriction.

The same unchecked count is in the SpellCastingService method that begins a graveyard target choice from a list of
effects, in its returnToBattlefield part. It also reports that a choice has begun when none was opened. Other spells
with an "up to" count that use this effect, such as Ever After, go through the same code.

The likely fix is to count only targetable cards in both places, treating the count as zero when
canGraveyardCardsBeTargeted is false and leaving out cards that isLandCardTargetRestricted excludes, as
targetableGraveyard does. The existing path for a count of zero then puts the spell on the stack with no targets.

The failing test is in AfterlifeFromTheLoamTest: "Can be cast with no targets while cards in graveyards can't be
targeted". It has not been run yet.

---

## 137. A creature put onto the battlefield from an opponent's graveyard isn't recorded as having entered from a graveyard

**Found:** 2026-12-22, card review of WWK 48 (Agadeem Occultist).

Agadeem Occultist (WWK 48) puts target creature card from an opponent's graveyard onto the battlefield under your
control. Breathless Knight says "Whenever this creature or another creature you control enters, if that creature entered
from a graveyard or you cast it from a graveyard, put a +1/+1 counter on this creature." All permanents on the
battlefield are checked for matching enters-the-battlefield triggers when a permanent enters (CR 603.6a), and the
intervening "if" condition is true here (CR 603.4), so Breathless Knight must trigger and get a counter.

The engine doesn't trigger it. PutCardFromOpponentGraveyardOntoBattlefieldEffectHandler.resolve gets the permanent from
GraveyardReturnSupport.stealFromOpponentGraveyard. That method delegates to stealFromGraveyard, which creates it with
new Permanent(targetCard) and sets neither enteredFromZone nor enteredFromGraveyardOwnerId. The handler doesn't set them
either. PredicateEvaluationService evaluates PermanentEnteredOrCastFromZonePredicate for the graveyard by asking whether
enteredFromGraveyardOwnerId is set, so the condition is false. The other graveyard return paths, such as
GraveyardReturnSupport.putCardOntoBattlefield, do set both fields.

Other cards using PutCardFromOpponentGraveyardOntoBattlefieldEffect, such as Ashen Powder, Geth, Lord of the Vault and
Ink-Eyes, Servant of Oni, go through the same code. So does ReturnDyingOpponentCreatureUnderYourControlEffectHandler,
which also calls stealFromGraveyard. Watchers that use the same predicate, such as Twilight Diviner, read the same
missing field.

The likely fix is for GraveyardReturnSupport.stealFromGraveyard to call setEnteredFromZone(Zone.GRAVEYARD) and
setEnteredFromGraveyardOwnerId(graveyardOwnerId) on the permanent it creates, before it is placed.

The failing test is AgadeemOccultistTest, "The creature it puts onto the battlefield counts as having entered from a
graveyard". It has not been run yet.

---

## 138. A copy of a spell whose graveyard targets were chosen through the multi-card graveyard choice can't be given new graveyard targets

**Found:** 2026-12-22, card review of ZNR 90 (Agadeem's Awakening // Agadeem, the Undercrypt).

Agadeem's Awakening (ZNR 90) targets any number of creature cards in its controller's graveyard that each have a
different mana value X or less. When Twincast copies it, the copy's controller may choose new targets for the copy (CR
707.10c), and any other creature card that meets the restriction is a legal new target. With X = 2, a copy of a spell
that targets Grizzly Bears can target Elvish Mystic in the same graveyard instead.

The engine never offers that card. GraveyardChoiceHandlerService builds the spell's stack entry from the chosen cards
with a null target zone, unless the spell also has a counter target. GameData.ChosenGraveyardTargets carries that null
zone into the real cast, and CopySupport.createCopyStackEntry copies it. With one target,
MayCopyHandlerService.handleCopySpellRetargetChoice treats a null zone as the battlefield. It checks only players and
permanents, finds none legal, reports that no valid targets are available, and the copy keeps its original target. With
two or more targets, PsychicBattleSupport.collectCandidates also reads the zone and gathers permanents and players
instead of graveyard cards. For this card, isLegalReplacement then judges the raw ChooseOneEffect on the card, for which
TargetLegalityService.checkSpellTargeting skips the target type check, so permanents and players may even be offered as
new targets.

The likely fix is to record Zone.GRAVEYARD as the target zone of a spell whose only targets are the chosen graveyard
cards, or to have both retarget paths recognise an entry whose targets are all in targetCardIds as targeting graveyard
cards. The new targets must then be judged against the chosen mode's effects on the stack entry rather than the card's
raw ChooseOneEffect. That check has to use the effect's filter, the graveyard it names, the entry's X and the spell's
constraint between targets. TargetLegalityService.checkGraveyardRetargetCandidate currently passes no X and reads the
effects from the card. Entries 86 and 128 cover a wrong X in other retarget paths and don't cover this missing zone.

The failing test is AgadeemsAwakeningTest, "A copy can be given a different creature card in the graveyard as its new
target". It was not run during the review; the defect was confirmed by reading the code.

---

## 140. Ageless Sentinels keeps creature types from earlier effects when it becomes a Bird Giant

**Found:** 2026-12-22, card review of SCG 1 (Ageless Sentinels).

Ageless Sentinels says "When this creature blocks, it becomes a Bird Giant, and it loses defender." The effect sets its
creature types, and new subtypes replace all existing subtypes from the same set (CR 205.1a). Whatever its creature
types were when the ability resolves, it must be exactly a Bird Giant afterwards. If Imagecrafter made it a Goblin
earlier in the turn, it must stop being a Goblin.

The engine removes only Wall. AgelessSentinels uses BecomeCreatureTypeWithBasePowerToughnessEffect.replacingSubtype with
Bird added and Wall replaced, followed by a second, additive effect for Giant. In the replacedSubtype branch,
BecomeCreatureTypeWithBasePowerToughnessEffectHandler.resolve collects the current effective creature types, removes the
one replaced subtype, adds the new one, and stores every remaining type as a permanent floating effect. The Sentinels
therefore becomes a Goblin Bird Giant, and it stays a Goblin even after Imagecrafter's until-end-of-turn effect has
ended.

The likely fix is to replace the first two steps in AgelessSentinels with one
BecomeCreatureTypeWithBasePowerToughnessEffect.settingCreatureTypes(null, null, null, CardSubtype.BIRD,
CardSubtype.GIANT), which already overrides all earlier creature types. Evolved Sleeper's first ability and Figure of
Destiny's second ability use the same replacingSubtype form for "becomes a ..." text and should be changed the same way.

The failing test is in AgelessSentinelsTest: "Becoming a Bird Giant replaces a creature type set by an earlier effect".
It was written from reading the code and had not been run when this was reported.

---

## 141. Agency Coroner draws two cards for a suspected sacrifice as two separate one-card draws, so Alms Collector doesn't replace them

**Found:** 2026-12-22, card review of MKM 75 (Agency Coroner).

Agency Coroner (MKM 75) says "Draw a card. If the sacrificed creature was suspected, draw two cards instead." With a
suspected creature sacrificed, the "instead" makes this one instruction to draw two cards (CR 608.2c: later text may
modify the meaning of earlier text). An instruction to draw multiple cards can be modified by replacement effects that
refer to the number of cards drawn, before any of the individual draws is considered (CR 121.2a). Alms Collector ("If an
opponent would draw two or more cards, instead you and that player each draw a card") under an opponent must therefore
replace it, so that each of the two players draws one card.

The AgencyCoroner constructor instead lists an unconditional DrawCardEffect(1) followed by a ConditionalEffect on
SacrificedCardMatches wrapping another DrawCardEffect(1). Each is resolved by DrawCardEffectHandler as its own
instruction for one card, so DrawService.resolveDrawCards is called twice with an amount of 1. Its check for
OpponentDrawTwoOrMoreReplacedEffect needs an amount of at least two and never applies: the Coroner's controller draws
two cards and the Alms Collector's controller draws none.

The likely fix is in the card class: replace the two draws with one that is chosen by the condition, for example a
ConditionalReplacementEffect with DrawCardEffect(1) as the base and DrawCardEffect(2) as the upgrade, or two
complementary ConditionalEffects as in ZimoneQuandrixProdigy.

Failing test: AgencyCoronerTest, "Sacrificing a suspected creature is one two-card draw that an opponent's Alms
Collector replaces".

---

## 142. Agency Outfitter's search puts a named card from the library onto the battlefield even when Weathered Runestone stops it from entering

**Found:** 2026-12-22, card review of MKM 38 (Agency Outfitter).

Agency Outfitter (MKM 38) lets its controller search their graveyard, hand and/or library for a card named Magnifying
Glass and/or a card named Thinking Cap and put them onto the battlefield. Weathered Runestone (KHM 247) says nonland
permanent cards in graveyards and libraries can't enter the battlefield. A "can't" effect takes precedence over one that
directs something to happen (CR 101.2), so with the Runestone on the battlefield a named card in the library has to stay
there, while one in the hand can still be put onto the battlefield.

The engine offers the library card and puts it onto the battlefield.
SearchZonesForCardNamedToBattlefieldEffectHandler.resolveMultipleNames filters the graveyard matches with
GameQueryService.isCardBlockedFromEnteringFromZone, but collects the library matches by name only. As up to two cards
may be chosen, SearchLibraryAndOrGraveyardChoiceInteractionHandler.complete then places the chosen cards through
putCardsOntoBattlefield, which calls BattlefieldEntryService.putPermanentOntoBattlefield without the check.
BattlefieldPlacementService only stops blocked cards that come from exile. The single-card path of the same interaction
handler goes through GraveyardReturnSupport.putSearchedCardOntoBattlefield, which does check the origin zone.

The likely fix is to leave out library cards for which isCardBlockedFromEnteringFromZone returns true for Zone.LIBRARY
when resolveMultipleNames collects the library matches, as it already does for the graveyard. The library can still be
searched, and is still shuffled, when the player chooses to search it.

The failing test is in AgencyOutfitterTest: "With Weathered Runestone on the battlefield, a named card in the library
can't be chosen but one in hand can".

---

## 147. A creature that enters attacking as a copy through ninjutsu, and on a few other paths, is marked as having attacked this turn

**Found:** 2026-12-22, card review of PIP 89 (Agent Frank Horrigan).

A creature put onto the battlefield attacking is an attacking creature, but for trigger events and effects it never
"attacked" (CR 508.4). Agent Frank Horrigan has indestructible as long as it attacked this turn, and its official ruling
(2024-03-08) says that if it enters the battlefield attacking it doesn't have indestructible, since it was never
declared as an attacker. A Sakashima's Student put onto the battlefield with ninjutsu as a copy of Agent Frank Horrigan
must therefore be attacking without indestructible.

Permanent has two methods for this. enterAttacking only makes the creature attacking, while setAttacking(true) also sets
attackedThisTurn and attackedThisCombat and raises the attack counts. NinjutsuEffectHandler and
BattlefieldEntryBatchSupport correctly use enterAttacking, but CloneService calls setAttacking(true) when a creature
entering through ninjutsu becomes a copy. The copy then satisfies the SourceAttackedThisTurn condition and gains
indestructible. The same wrong call is made for creatures that enter attacking in
ResolvedPermanentSpellEntrySupport.applyCastContext (a permanent spell cast for an alternate cost that records an
attacked target), MeldWithNamedCreatureEffectHandler and
RevealUntilCardPredicateRestOnBottomRandomEffectHandler.completeAttackTargetChoice. Anything that reads whether or how
often a creature attacked is affected on those paths.

The likely fix is to replace setAttacking(true) with enterAttacking(true) in those four places, so that only the attack
declaration in CombatAttackService records an attack.

The failing test is in AgentFrankHorriganTest: "A copy of Agent Frank Horrigan that enters attacking hasn't attacked and
isn't indestructible".

---

## 148. Dies and leaves-the-battlefield triggers that ask whether the permanent was a token ignore creatures made tokens by Intangible Vibes

**Found:** 2026-12-22, card review of SPM 49 (Agent Venom).

Agent Venom says "Whenever another nontoken creature you control dies, you draw a card and lose 1 life." Intangible
Vibes says "All creatures are tokens. (They're considered tokens for spells and abilities. After a creature leaves the
battlefield, it ceases to exist.)" Leaves-the-battlefield abilities look back in time (CR 603.10a), so a creature that
dies while Intangible Vibes is on the battlefield died as a token and Agent Venom must not trigger.

The engine triggers Agent Venom anyway. TriggerMatcher.departedMatches treats PermanentIsTokenPredicate as a
characteristic of the departed copy's card and calls PredicateEvaluationService.matchesPermanentPredicate(departed,
predicate, null), which returns permanent.getCard().isToken(). A creature represented by a nontoken card therefore
counts as nontoken. The correct information is already there: PermanentRemovalService.emitDeparture calls
setLastKnownToken on the departure snapshot, and DepartureHistory.wasToken reads it for the turn history, but the
trigger filter never does. Triggers for nontoken permanents wrongly trigger, and triggers for tokens leaving or dying
wrongly don't. Other cards using Triggers.nontokenCreatureDies, Triggers.NONTOKEN or Triggers.TOKEN for a permanent
leaving the battlefield share this path.

This is separate from entry 117, which is about live permanents examined as a spell or ability resolves. The fix
proposed there needs game data and a permanent still on the battlefield, while this call passes no filter context and
the permanent has already left.

The likely fix is a PermanentIsTokenPredicate case in TriggerMatcher.departedMatches that matches when
departed.getCard().isToken() or departed.isLastKnownToken() is true. TriggerMatcher.lastKnownMatches, which judges a
source's own departure, should get the same case.

The failing test is AgentVenomTest, "A creature that Intangible Vibes made a token does not trigger Agent Venom when it
dies".

---

## 149. An additional combat/main phase pair and additional combat phases created in the same postcombat main phase are both used up by one combat, losing a combat phase and the additional main phase

**Found:** 2026-12-22, card review of ONS 185 (Aggravated Assault).

Aggravated Assault says "After this main phase, there is an additional combat phase followed by an additional main
phase", and Full Throttle says "After this main phase, there are two additional combat phases". CR 500.8 adds each phase
directly after the specified phase, with the most recently created occurring first. If Full Throttle resolves in a
postcombat main phase and Aggravated Assault's ability resolves later in that same phase, the turn must continue with a
combat phase, a main phase, two more combat phases and then the ending phase.

AdditionalCombatPhaseEffectHandler puts the two effects in separate counters: additionalCombatMainPhasePairs for the
pair and additionalCombatPhasesAfterMain for the plain combat phases. When the main phase ends,
TurnProgressionService.advanceStep first takes a pair (decrementing additionalCombatMainPhasePairs and setting the next
step to beginning of combat). A later, independent if then also decrements additionalCombatPhasesAfterMain for the same
transition. One combat phase therefore consumes two queued ones. At that combat's end, the remaining
additionalCombatPhasesAfterMain sends the turn straight into another combat, and
additionalCombatPhasesAfterMainReturnStep then sends it to the end step. The turn has two added combats instead of
three, and the additional main phase never happens. The same happens with any effect that adds combat/main pairs, such
as Relentless Assault.

The likely fix is to keep added phases in one ordered queue with the most recently created first, as entry 93 of
refactors-to-do.md proposes. Making the second branch conditional on no pair having been taken would stop the double
decrement, but the end-of-combat branches must also know that the current combat belongs to a pair, so that its main
phase comes before the other queued combats.

The failing test is AggravatedAssaultTest, "The additional main phase still follows the additional combat when Full
Throttle also added combats after the same main phase".

---

## 151. A token that gains the same targeted ability twice from one card, such as a recast Aggressive Biomancy, asks each of those abilities for the targets of both

**Found:** 2026-12-22, card review of M3C 69 (Aggressive Biomancy).

Aggressive Biomancy creates tokens that are copies of target creature you control, except they have "When this token
enters, it fights up to one target creature you don't control." An ability gained as part of the copying process is part
of the token's copiable values (CR 707.9a), so copying such a token with Aggressive Biomancy again gives the new token
that ability twice. Each instance of an ability functions independently (CR 113.2c), so each of the two should trigger
and choose its own single optional target.

The engine does this correctly only when the two abilities come from different card objects. When the same card is cast
twice, for example after Regrowth returns it to hand, both abilities hold the same FightEffect instance.
TokenCopySupport.buildTokenCopyCard first calls Card.copyTargetingFrom, which binds that instance to the copied token's
target group, and then Card.appendSpellTargetingForEffectsFrom, which adds a second group and binds the same instance to
it as well. Card.effectTargetIndexMap is keyed by effect identity, so the one key now lists both groups.

When the token enters, TriggeredAbilityStackService.targetGroupsOf returns both groups for each of the two abilities,
and choosesTargetsGroupByGroup sends them to the multi-group target choice. ETBTokenTargetService then asks each ability
for two targets. FightEffectHandler reads only the first group's target through StackEntry.targetsForBoundEffectGroup,
so the creature chosen for the second group is targeted without being fought, and declining the first group while
choosing in the second gives no fight at all.

The likely fix is to give the added ability its own effect instances whenever the copied card already binds the same
instance, or to key the target binding by ability rather than by effect identity alone. The same path serves every copy
effect that adds a targeted ability from its own card, such as Mythos of Illuna.

The failing test is AggressiveBiomancyTest, "Copying a token with the same Aggressive Biomancy again gives two fight
abilities with one target each". Its counterpart that uses a second, different Aggressive Biomancy card covers the case
expected to work. Neither test has been run yet; the defect was found by reading the code.

---

## 152. A spell that makes a player reveal their hand crashes instead of resolving its other parts when that player has become an illegal target

**Found:** 2026-12-22, card review of TDM 70 (Aggressive Negotiations).

Aggressive Negotiations reads "Target opponent reveals their hand. You choose a nonland card from it and exile that
card. Put a +1/+1 counter on up to one target creature you control." Under CR 608.2b a spell with at least one legal
target still resolves, and illegal targets aren't affected by it. If the opponent gains hexproof in response (CR
702.11c), for example with Blossoming Calm, nothing is revealed or exiled, but the creature still gets its counter.

TargetLegalityService.isTargetIllegalOnResolution correctly marks the opponent's position illegal and lets the spell
resolve for the creature. EffectResolutionService then still runs the ChooseCardsFromTargetHandEffect bound to the first
target group, although that group has no legal target left: its check for an empty group only skips groups after the
first, and only when the entry has no targets at all. ChooseCardsFromTargetHandEffectHandler passes the entry to
PlayerInteractionSupport.resolveHandRevealAndChoose, where the entry's target id is null and the fallback search for a
player among the remaining legal targets finds only the creature. The method then calls gameData.playerHands.get(null).
That map is a ConcurrentHashMap, so the call throws a NullPointerException, the resolution is aborted and the counter
step never runs. Any other spell that combines this hand choice with a second target takes the same path.

The likely fix is to make the hand choice do nothing when it has no legal target player:
ChooseCardsFromTargetHandEffectHandler.resolve should return, with its step recorded as having done nothing, before it
reads the hand. That guard should cover every destination and the zero-count branch, which also read the target id.
PlayerInteractionSupport.resolveHandRevealAndChoose should return early for a null player as well.

The failing test is AggressiveNegotiationsTest, "Still puts the counter when the targeted opponent gains hexproof before
resolution".

---

## 153. Agonasaur Rex's cycling trigger must target a creature or Vehicle and then asks whether to use it, instead of letting its controller choose up to one target

**Found:** 2026-12-22, card review of DFT 151 (Agonasaur Rex).

Agonasaur Rex (DFT 151) reads "When you cycle this card, put two +1/+1 counters on up to one target creature or Vehicle.
It gains trample and indestructible until end of turn." The number of targets, zero or one, is announced as the
triggered ability is put on the stack (CR 603.3d, 601.2c), and CR 115.6 allows zero targets to be chosen. The ability
has no "may", so once a target is chosen and is still legal, the counters and keywords are not optional.

The AgonasaurRex constructor declares no target group. It wraps a SequenceEffect of
PutCountersEffect.withTargetRestriction and GrantKeywordEffect in a MayEffect. TriggeredAbilityStackService therefore
asks for one mandatory target whenever a creature or Vehicle is on the battlefield, even if only an opponent controls
one, and the controller can't refuse it. This also makes that permanent the target of an ability when the controller
wanted no target. When the ability resolves, MayEffectHandler asks a yes/no question the card doesn't have, so the
controller can target a permanent and then decide against the effect after seeing responses.

The likely fix is to drop the MayEffect and declare the target with target(filter, 0, 1), using a permanent filter for
creatures or Vehicles, followed by addTrigger(Triggers.youCycleThisCard(), ...) with the counters and the keyword grant
as two effects on that target. The tests in AgonasaurRexTest that answer the yes/no prompt with handleMayAbilityChosen,
including the cycleAgonasaurRex helper, must then drop that answer.

Failing tests: AgonasaurRexTest, "The cycling trigger's controller may choose no target even though a creature is a
legal target" and "Once a target is chosen, the cycling trigger puts the counters on it without a further choice".

---

## 154. Delayed end-step returns set up by a "whenever a creature dies" ability return no card of a melded creature and only one card of a mutated creature

**Found:** 2026-12-22, card review of OHOP 3 (Agyrem).

Agyrem says "Whenever a white creature dies, return it to the battlefield under its owner's control at the beginning of
the next end step" and "Whenever a nonwhite creature dies, return it to its owner's hand at the beginning of the next
end step." If an effect can find the new object that a melded permanent becomes as it leaves the battlefield, it finds
both cards and takes the same actions on each of them (CR 713.8c), and the same is true of all the components of a
merged permanent (CR 731.3c). A Chittering Host that dies while Agyrem is face up must therefore put both Graf Rats and
Midnight Scavengers into their owner's hand at the next end step.

ZoneChangeRequests.zoneChangeRecord records every card from cardsLeavingBattlefield() only for an ability about the
enchanted permanent. For a "whenever a creature dies" ability it records only movedCard, the permanent's original card.
For a melded permanent that is the meld result card, which is never put into a graveyard. The two handlers that schedule
the return then keep one card as well. RegisterDelayedStepTriggerEffectHandler.registerAboutCard, used by the nonwhite
ability, takes the first graveyard card its subject names and creates nothing when there is none.
RegisterDelayedReturnDyingCreatureUnderControlEffectHandler.resolve, used by the white ability, reads only
entry.getTriggeringCardId() and builds its return from that single id. So no card of a melded creature returns, and for
a mutated creature only the component that is the original card can return. Other cards that use the second handler,
such as Lifeline and Grave Betrayal, have the same problem.

This is related to entry 80, which covers the delayed ability made by ReturnTargetCardOnDeathThisTurnEffectHandler, and
to entry 40, which covers Subjects.sourceObjectCard(). Correcting the event record for those abilities would not fix
this one, because the two scheduling handlers would still keep a single card.

The likely fix is for zoneChangeRecord to record all of the dead permanent's cardsLeavingBattlefield() with their
graveyard stays for these abilities too, and for both handlers to bind the delayed ability to every recorded card, each
in its own stay. DelayedReferents.graveyardCard holds one card and one entry version, so it would need a form that holds
several.

The failing test is AgyremTest, "When a melded nonwhite creature dies, both cards that represented it return to their
owner's hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 155. Aid the Fallen with both modes chosen can't target the same card twice and can be cast without a planeswalker card or creature card to target

**Found:** 2026-12-22, card review of WAR 76 (Aid the Fallen).

Aid the Fallen (WAR 76) says "Choose one or both — Return target creature card from your graveyard to your hand; Return
target planeswalker card from your graveyard to your hand." The word "target" appears once in each mode, so CR 601.2c
lets the same card be chosen for both when it fits both. Grist, the Hunger Tide is a creature and a planeswalker card in
the graveyard, so it can be the target of both modes even when it is the only card there. Under CR 700.2a a mode with no
legal target can't be chosen, so both modes can't be chosen when the graveyard has only creature cards or only
planeswalker cards.

The third option in the AidTheFallen constructor is a ReturnTargetCardsFromGraveyardToHandEffect with exactly two
targets, a filter matching either type, and maxOnePerCardType set to creature and planeswalker. SpellCastingService
therefore rejects the cast when Grist is the only matching card, because it needs two matching cards. With two creature
cards and no planeswalker card, SpellCastingService.validateGraveyardReturnTargets only counts two matching cards and
lets the cast go on. The player is then asked for two targets, and GraveyardChoiceHandlerService rejects every possible
pair.

The likely fix is to use ReturnTargetCardsFromGraveyardToHandEffect.oneOfEachCardType(CardType.CREATURE,
CardType.PLANESWALKER) for this option, as Grim Discovery and Fortuitous Find do for theirs. That form checks that each
type has a card before the cast and lets one card cover several types. Grist also needs the separate fix that makes
these type checks see its creature type in the graveyard, because they read only printed types.

The failing tests are in AidTheFallenTest: "Both modes can't be chosen without a planeswalker card in the graveyard" and
"Both modes can target the same card when it is a creature and a planeswalker". The second needs both fixes to pass.
They were not run during the review; the defect was confirmed by reading the code.

---

## 156. Assigning chosen graveyard cards to card types ignores types a card has only outside the battlefield, so Grist isn't accepted as the creature card

**Found:** 2026-12-22, card review of WAR 76 (Aid the Fallen).

Grist, the Hunger Tide says "As long as Grist isn't on the battlefield, it's a 1/1 Insect creature in addition to its
other types." Its rulings confirm that anything affecting a creature card in another zone can affect it. With Grist and
Gideon Blackblade in the graveyard, Aid the Fallen (WAR 76) cast with both modes can target Grist as the creature card
and Gideon Blackblade as the planeswalker card (CR 601.2c).

The engine offers both cards but rejects the choice. GraveyardChoiceHandlerService.canAssignDistinctCardTypes, which
checks an effect's maxOnePerCardType, asks card.hasType(type). That reads only the card's own type line and not the
creature type from BecomeCreatureOutsideBattlefieldEffect. Both cards then look like planeswalkers only, and the choice
fails with an IllegalStateException. The filter that built the offer uses GameQueryService.cardHasType, which does count
that type.

The same printed-type check is in GraveyardChoiceHandlerService.coversEveryRequiredCardType and in the requiredCardTypes
loop of SpellCastingService.validateGraveyardReturnTargets. Cards using the oneOfEachCardType form, such as Grim
Discovery and Fortuitous Find, go through those two. They would wrongly refuse Grist as their creature card.

The likely fix is to replace card.hasType with GameQueryService.cardHasType, passing the game data and the graveyard's
owner, in all three places. The static canAssignDistinctCardTypes helper then needs the type check passed in, and its
other callers updated.

The failing test is in AidTheFallenTest: "Both modes can target Grist as the creature card alongside another
planeswalker card". It was not run during the review; the defect was confirmed by reading the code.

---

## 157. Ainok Guide chooses its mode as it enters instead of as its enters ability is put on the stack

**Found:** 2026-12-22, card review of FRF 121 (Ainok Guide).

Ainok Guide says "When this creature enters, choose one — Put a +1/+1 counter on this creature; or search your library
for a basic land card, reveal it, then shuffle and put that card on top." This is a modal triggered ability, so its
controller announces the mode when putting the ability on the stack (CR 603.3c, 700.2b). The card's official ruling says
the same: the mode is chosen as the ability is put on the stack, after the creature has entered the battlefield.

The AinokGuide constructor instead uses the static ChooseModeOnEnterEffect, which models "As this enters, choose", and
wraps each half of the enters trigger in a ConditionalEffect on SourceHasChosenMode.
AsEntersInteractionService.handleCreatureEnteredBattlefield therefore asks for the mode before any trigger is
considered, and ChooseModeChoiceContinuation.applyAsEntersMode records it on the permanent. With Torpor Orb on the
battlefield the ability doesn't trigger, yet the player is still asked for a mode. With Panharmonicon the ability
triggers twice and each instance should get its own mode, as Panharmonicon's rulings state, but both read the single
mode recorded on the permanent, so the player can't take one counter and one land search.

The likely fix is to remove the static effect and the two conditional wrappers, and give the enters trigger a single
ChooseOneAtTriggerTimeEffect around a ChooseOneEffect with the two modes, as Aether Channeler does. The mode labels can
stay the same.

The failing tests are in AinokGuideTest: "With Panharmonicon, a mode is chosen separately for each of the two triggers"
and "With Torpor Orb the ability doesn't trigger, so no mode is chosen".

---

## 158. A permanent your commander has mutated onto or melded into isn't recognized as your commander

**Found:** 2026-12-22, card review of TDC 11 (Ainok Strike Leader).

Ainok Strike Leader says "Whenever you attack with this creature and/or your commander, for each opponent, create a 1/1
red Goblin creature token that's tapped and attacking that player." CR 903.3c says that if a player's commander is a
component of a merged permanent, the resulting merged permanent is that player's commander, and CR 903.3b says the same
of a melded permanent when the commander is one of its meld cards. Attacking with such a permanent must therefore
trigger the ability even if Ainok Strike Leader doesn't attack.

The engine doesn't trigger it. The card checks its attackers with PermanentIsCommanderPredicate, which
PredicateEvaluationService evaluates as permanent.isCommander() or
GameData.isCommander(permanent.getOriginalCard().getId()). When a commander mutates onto another creature,
MutationSupport.merge adds the commander's card to the host's mutatedComponentCards but leaves the host's original card
and commander flag unchanged, so the check sees only the host's card. When a commander melds,
MeldWithNamedCreatureEffectHandler.meld creates a permanent whose original card is the meld result, keeps the two real
cards in meldComponentCards, and doesn't set the commander flag either. The case where another creature mutates onto the
commander works, because the host's original card is then the commander.

The predicate is evaluated in three places in PredicateEvaluationService, and its ownedBySourceController variant
compares the same original card, so every card that uses it is affected. CombatDamageService also looks up only the
source's original card when it records commander damage, so combat damage from these permanents isn't counted as
commander damage.

The likely fix is one shared query that asks whether any card in Permanent.cardsLeavingBattlefield(), which already
returns the merged or melded components, is a designated commander, and of which player. All branches of the predicate
and the other callers that pass getOriginalCard().getId() to GameData.isCommander should use it, and commander damage
should be recorded under the id of the component that is the commander.

The failing test is AinokStrikeLeaderTest, "Attacking with a creature your commander mutated onto creates a Goblin".

---

## 159. A creature that attacked and then phased out still counts as having attacked this turn when it phases in on a later turn

**Found:** 2026-12-22, card review of TLE 75 (Air Nomad Student).

Air Nomad Student says "At the beginning of your end step, if this creature didn't attack this turn, put a +1/+1 counter
on it." If it attacks, phases out later that turn (for example to Reality Ripple), and phases in during its controller's
next untap step, it hasn't attacked during that new turn. If it then doesn't attack, the condition is true at the end
step (CR 603.4) and it must get a counter. A permanent keeps its history through phasing (CR 702.26d), but an attack on
an earlier turn is not an attack "this turn".

The engine stores the attack in Permanent.attackedThisTurn and attacksThisTurn. The per-turn reset in GameData that
increments turnSerial clears them, together with blockedThisTurn and becomeTargetCounterUsedThisTurn, through
forEachPermanent, which only visits playerBattlefields. Phased-out permanents are kept in phasedOutPermanents, and the
separate loop over that map in the same method clears only chosenModeLabelsThisTurn and
permanentIdsThatDealtDamageThisTurn. PhasingService.phaseIn doesn't clear the marks either, and the turn's reset has
already run by the time the creature phases in during the untap step.
ConditionEvaluationService.sourceDidntAttackThisTurn therefore still reads the old attack and the ability doesn't
trigger. TurnProgressionService.advanceTurn also calls recordTurnEnded on phased-out permanents, so the stale mark is
recorded as an attack during the opponent's turn too. Everything else that reads these per-turn marks is affected in the
same way, including raid-style "if this creature attacked this turn" conditions and predicates for creatures that
attacked or blocked this turn.

The likely fix is to run the same per-turn reset on the permanents in phasedOutPermanents as on those on the
battlefield, by sharing one reset for both loops.

The failing test is in AirNomadStudentTest: "A Student that attacked and then phased out gets a counter on the turn it
phases in if it doesn't attack".

---

## 160. Airbender's Reversal can't airbend a land creature you control

**Found:** 2026-12-22, card review of TLA 7 (Airbender's Reversal).

Airbender's Reversal (TLA 7) has the mode "Airbend target creature you control." Nothing in it excludes lands, so a land
that is also a creature, such as one animated by earthbend (CR 701.66a), is a legal target (CR 601.2c). The card's
official rulings also cover the case: a land exiled this way can't be played from exile, and a land animated by
earthbend returns to the battlefield tapped when it is exiled.

The engine rejects the target as the spell is cast. The AirbendersReversal constructor pairs
TargetFilters.creatureYouControl() with the no-argument AirbendTargetPermanentEffect, which is written for "airbend
target nonland permanent" and declares a TargetSpec with a not-a-land predicate.
TargetLegalityService.checkSpellTargeting first applies the mode's filter, which the land creature passes, and then
calls TargetValidationService.checkEffectTargets. Its validateSpec applies the effect's own nonland restriction and
refuses the target. The same check runs again as the spell resolves, so a creature that became a land in response would
also wrongly be an illegal target.

The likely fix is to use AirbendTargetPermanentEffect.targeting(TargetPredicates.creature()) in the airbend mode and
keep the creatureYouControl filter. AirbendTargetPermanentEffectHandler already withholds the cast permission from an
exiled land card, so it needs no change.

The failing test is AirbendersReversalTest, "The airbend mode can target an earthbent land creature, which then returns
tapped". It was not run during the review; the defect was found by reading the code.

---

## 161. Airbending a land card with an Adventure doesn't let its owner cast the Adventure for {2}

**Found:** 2026-12-22, card review of TLA 8 (Airbending Lesson).

Airbending Lesson (TLA 8) says "Airbend target nonland permanent." CR 701.65a says that for each card exiled this way,
for as long as it remains exiled, its owner may cast it by paying {2} rather than paying its mana cost. A land card with
an Adventure, such as Zanarkand, Ancient Metropolis // Lasting Fayth, can't be cast as the land, but it can be cast as
its Adventure: when casting an adventurer card as an Adventure, only the alternative characteristics are evaluated to
see if it can be cast (CR 716.3a). Airbending Lesson can exile such a card while it is a face-down 2/2 creature (CR
708.2a), and effects that airbend creatures, such as Avatar's Wrath, can exile it while it is an animated land.

AirbendTargetPermanentEffectHandler.grantAirbentCast grants the permission only when !exiledCard.hasType(CardType.LAND),
which looks only at the card's normal characteristics. The land card is exiled with no permission at all, so casting
Lasting Fayth from exile is refused with "No permission to play this exiled card". Every card that airbends permanents
shares this handler. This is separate from the Abstract Performance and Aetherflux Conduit entries, whose causes are in
other classes.

The likely fix is to use CastingPermissionService.castPermissionReaches in place of the land check, and to put
CastingPermissionService.castOnlySpellFilter on the granted permission, so that the Adventure may be cast but the land
still can't be played from exile.

The failing test is AirbendingLessonTest, "The owner of an airbent face-down land card with an Adventure may cast the
Adventure for {2} (CR 716.3a)". It has not been run yet.

---

## 163. An activated ability that distributes counters accepts targets that are assigned no counters, or no division at all

**Found:** 2026-12-22, card review of DMU 192 (Ajani, Sleeper Agent).

Ajani, Sleeper Agent (DMU 192) has "-3: Distribute three +1/+1 counters among up to three target creatures. They gain
vigilance until end of turn." CR 601.2d says the player announces the division and each of the targets must receive at
least one of whatever is being divided. CR 602.2b applies that step to activating abilities. A player who targets two
creatures therefore can't put all three counters on one of them, and a player who targets any creature must distribute
all three counters.

The engine never compares the announced targets with the announced division. ActivationTargets.validateDivision checks
only the entries of the division map: each amount is positive, each key is a legal target and the amounts sum to the
total. The target list is checked separately by TargetLegalityService.validateMultiTargetAbility, which doesn't know
about the division. With two targets and a division of three counters on the first, the activation is accepted, the
loyalty is paid and the second creature gains vigilance without a counter. validateDivision also skips the sum check
when the division is empty and the effect allows no targets, even if targets were announced, so the ability then places
no counters at all and only grants vigilance.

That empty case is what the game client produces. The multi-target confirmation in targeting-choice.service.ts sends
ACTIVATE_ABILITY with targetIds and no damageAssignments, and the server doesn't ask for the missing division. Other
activated abilities that use DistributeCountersAmongTargetsEffect in its CHOSEN mode with a separate target list, such
as the first ability of Ajani, Mentor of Heroes, go through the same validation.

The likely fix is to pass the announced target ids to validateDivision and, when the ability announces a target list,
require the division's keys to be exactly those targets, allowing an empty division only when no target was announced.
The activation should also ask the player for the division when targets are announced without one, so that the client
can use these abilities.

Failing test: AjaniSleeperAgentTest, "-3 can't target a creature that is assigned none of the counters".

---

## 164. An activated ability that distributes counters among targets accepts a chosen target that receives no counter.

**Found:** 2026-12-22, card review of JOU 145 (Ajani, Mentor of Heroes).

Ajani, Mentor of Heroes' first ability says "Distribute three +1/+1 counters among one, two, or three target creatures
you control." CR 601.2d, which applies to activated abilities through CR 602.2b, requires each of the targets to receive
at least one of whatever is being divided, and the card's ruling says the same.

The target list and the distribution are announced separately, and nothing compares them.
ActivationTargets.validateDivision checks only that each entry of the distribution is positive, is a legal target and
that the entries sum to the total. ActivationTargets.validatePermanentAbilityTargets checks only the target list.
Activating with two target creatures and a distribution of three counters on the first is therefore accepted, and the
second creature becomes a target that receives nothing. The reverse mismatch is accepted too: a distribution naming a
creature that is not in the target list passes validation, and DistributeCountersAmongTargetsEffectHandler then drops
those counters as the ability resolves.

The likely fix is for the activation to require, when an ability divides an amount and a target list is also announced,
that the keys of the distribution are exactly the targets of the dividing effect, before any cost is paid. Abilities
that announce their targets through the distribution alone must keep working.

The failing test is AjaniMentorOfHeroesTest, "First +1 rejects a distribution that gives a chosen target no counter".

---

## 165. The web client cannot activate an ability that distributes counters among several targets, because it never announces the distribution.

**Found:** 2026-12-22, card review of JOU 145 (Ajani, Mentor of Heroes).

Ajani, Mentor of Heroes' first ability distributes three +1/+1 counters among one, two, or three target creatures its
controller controls. Its controller announces the distribution while activating it (CR 601.2d through CR 602.2b).

In the frontend, confirmMultiTargets in targeting-choice.service.ts sends ACTIVATE_ABILITY with targetIds only. No
activation message the client builds carries damageAssignments; the only place the client sends that field is the combat
damage answer in damage-choice.service.ts. GameMessageHandler.handleActivateAbility passes the missing distribution on
unchanged, AbilityActivationPipeline has no step that asks for one, and ActivationTargets.validateDivision treats it as
empty and throws "Counter assignments must sum to 3". The ability is refused whatever targets the player picks.

The likely fix is for the server to ask for each target's share when an activation names its targets without a
distribution, as the cast session does for spells that divide an amount, or for the client to collect the amounts after
the targets are chosen and send them with the activation. Other activated abilities that divide counters or damage as
their controller chooses go through the same path and should be checked with the fix.

No failing test was added: the defect is in the exchange between the client and the server, and the card tests pass the
distribution to the engine directly. The fix needs a frontend spec or a server test for the new prompt.

---

## 171. Akiri, Fearless Voyager doesn't tap or protect a permanent that stops being a creature as the Equipment is unattached.

**Found:** 2026-12-22, card review of ZNR 220 (Akiri, Fearless Voyager).

Akiri, Fearless Voyager (ZNR 220) says "{W}: You may unattach an Equipment from a creature you control. If you do, tap
that creature and it gains indestructible until end of turn." The only condition on the second sentence is that the
Equipment was unattached. The permanent has to be a creature you control as the Equipment is unattached from it; after
that, "that creature" and "it" name that same permanent, whatever its characteristics have become. CR 608.2c says to
follow the instructions in the order written and apply the rules of English to the text.

Luxior, Giada's Gift (SNC 240) makes the equipped planeswalker a creature that isn't a planeswalker. When Akiri's
ability unattaches Luxior from it, the permanent is a noncreature planeswalker again at once, but it should still become
tapped and gain indestructible until end of turn. The engine unattaches Luxior and then does nothing more.
ChooseEquipmentToUnattachEffectHandler.completeChoice looks the permanent up again after calling unattach and returns
early if it is no longer a creature or is no longer controlled by the ability's controller.

The likely fix is to keep the creature and controller checks made before the unattachment, and afterwards require only
that the permanent is still on the battlefield before tapping it and granting the keyword.

The failing test is AkiriFearlessVoyagerTest, "Akiri taps and protects a permanent that stops being a creature as the
Equipment is unattached".

---

## 172. A copy of a flipped flip card copies its flipped half instead of entering unflipped with the card's normal characteristics

**Found:** 2026-12-22, card review of CHK 153 (Akki Lavarunner // Tok-Tok, Volcano Born).

CR 707.2 says that status is not copied, and flipped or unflipped is a status (CR 110.5). CR 710.2 says a flip card has
only its normal characteristics on the battlefield before the permanent flips. A Clone that enters as a copy of Tok-Tok,
Volcano Born, the flipped half of Akki Lavarunner (CHK 153), should therefore be an unflipped Akki Lavarunner.

The engine makes it a Tok-Tok. AnimationSupport.flipToBackFace flips a permanent by replacing its card with the back
face, and PermanentCopierService.printedCopiableCard returns permanent.getCard() as the copiable values, which is then
the flipped half. CloneService.completeCloneEntry and the other users of copiableCard and cardToCopy copy that card.
CreateTokenCopyOfTargetPermanentEffectHandler.copySourceFor also falls through to copiableCard for a flip card, because
its use of the original card is limited to daybound. Every flip card is affected.

The likely fix is for printedCopiableCard to return the normal half when the permanent is a flipped flip card, unlike a
transformed double-faced permanent, whose back face is what gets copied. The engine doesn't currently record that a card
is a flip card rather than a double-faced one, so the card or the permanent needs a marker for it.

The failing test is TokTokVolcanoBornTest, "A Clone copying Tok-Tok enters unflipped, as Akki Lavarunner".

---

## 173. A nontoken permanent that is a copy of a flip card can't flip

**Found:** 2026-12-22, card review of CHK 153 (Akki Lavarunner // Tok-Tok, Volcano Born).

A copy of an unflipped flip card has that card's flip ability, and when it flips it takes on the flipped half's
characteristics. The example under CR 110.5c describes this: Dimir Doppelganger as a copy of Jushi Apprentice flips
through the copied ability and becomes a copy of Tomoya the Revealer. CR 707.3 likewise applies the copy's flipped
status to the copied values. A Clone that is a copy of Akki Lavarunner (CHK 153) should become Tok-Tok, Volcano Born
after it deals damage to an opponent.

The engine triggers the ability but the flip does nothing. AnimationSupport.flipToBackFace reads the flipped half from
self.getOriginalCard().getBackFaceCard(), which for a Clone is the physical Clone card and has no back face, so it
returns false. The copied card doesn't carry the flipped half either, because PermanentCopierService.applyCloneCopy
builds the copy without setting its back face. Every flip card that uses TransformToBackFaceEffect with flip set is
affected.

The likely fix is for applyCloneCopy to carry over the flipped half when the copied card is a flip card, and for
flipToBackFace to read it from the card the permanent currently shows. The back face of a transforming double-faced card
must not be carried over, since a Clone of one can't transform. This needs flip cards to be distinguishable from
double-faced ones.

The failing test is AkkiLavarunnerTest, "A Clone that copied it flips after dealing damage to an opponent".

---

## 174. An amount that depends on the triggering permanent's subtype, such as Akoum Hellkite's damage, reads the printed subtypes of a permanent that has left the battlefield instead of its last known ones

**Found:** 2026-12-22, card review of BFZ 139 (Akoum Hellkite).

Akoum Hellkite's landfall ability deals 1 damage to any target, or 2 damage instead if the land that entered is a
Mountain. That is judged as the ability resolves. If the land is no longer on the battlefield by then, its last known
information is used (CR 608.2h). A Canopy Vista that entered under Blood Moon and was exiled in response was a Mountain
as it last existed, so the ability should deal 2 damage.

The engine deals 1 damage. The card's amount is a FixedIfCondition on TriggeringPermanentHasSubtype, evaluated by
AmountEvaluationService. Its conditionContext method fills the triggering card with gameQueryService.findCardById for
the entry's triggering card id, which returns the printed card in its new zone. When the permanent is gone, the
TriggeringPermanentHasSubtype branch of ConditionEvaluationService checks that card's subtypes, so type-changing effects
that applied on the battlefield are lost. The opposite error also happens: a land with a printed Mountain type that had
lost it when it left still counts as a Mountain.

PermanentRemovalService.rememberLastKnownTriggeringPermanent already stores the right card on the stack entry.
EffectResolutionService uses it, but only when readsTriggeringPermanentSubtype finds the condition in a
ConditionalEffect, a ConditionalReplacementEffect or a MayEffect around one. That is why Oran-Rief Hydra, which uses
ConditionalReplacementEffect, is written to handle the same situation. A condition inside a DynamicAmount never gets it.
Emiel the Blessed uses the same amount with Unicorn and shares the code path.

A likely fix is for AmountEvaluationService.conditionContext to use the stack entry's
getTriggeringPermanentLastKnownCard as the triggering card when the triggering permanent is no longer on the battlefield
and that card is set, falling back to the current lookup otherwise.

The failing test is AkoumHellkiteTest, "A nonbasic land that was a Mountain under Blood Moon when it was exiled still
deals 2 damage".

---

## 175. Exalted gained after a creature lost all abilities doesn't trigger

**Found:** 2026-12-22, card review of ALA 1 (Akrasan Squire).

Exalted means "Whenever a creature you control attacks alone, that creature gets +1/+1 until end of turn" (CR 702.83a).
Adding and removing abilities both happen in layer 6 (CR 613.1f), and effects within a layer apply in timestamp order
(CR 613.7). So a creature that lost all abilities and is then given exalted by an effect with a later timestamp has
exalted, and it must trigger. If Turn to Frog resolves on Akrasan Squire and Sublime Archangel ("Other creatures you
control have exalted") enters afterwards, the Squire has the granted exalted and gives a lone attacker +1/+1.

Instead the granted ability is ignored. The loop for granted exalted abilities in CombatAttackService (the one that uses
GRANTED_EXALTED_ABILITY) skips every permanent for which GameQueryService.hasLostPrintedAbilities is true. That method
only says that the permanent's own abilities were removed, not that a later grant was. The layered result is right:
CharacteristicState.loseAllAbilities clears the exalted instance count and the later grant adds one, so hasKeyword
returns true. A second problem is behind the skip: the loop always subtracts one instance for a card with printed
exalted, so the Squire's single granted instance would still count as zero.

The likely fix is to remove the hasLostPrintedAbilities check from the skip condition, relying on hasKeyword and
triggerKeywordInstances, and to subtract the printed instance only when the permanent has not lost its printed
abilities.

The failing test, added from reading the code and not run, is AkrasanSquireTest, "A Squire that gains exalted after
losing all abilities gives the exalted bonus".

---

## 176. Casting the front face of a modal double-faced card counts as casting a modal spell

**Found:** 2026-12-22, card review of ZNR 134 (Akoum Warrior // Akoum Teeth).

A spell is modal only if it has two or more options in a bulleted list preceded by an instruction to choose a number of
them (CR 700.2). Choosing which face of a modal double-faced card to cast is a separate choice made before the card is
put onto the stack (CR 712.8b), and on the stack the spell has only the characteristics of the face that's up (CR
712.6e). Casting Akoum Warrior, a creature whose only ability is trample, must therefore not trigger Riku of Many
Paths's "Whenever you cast a modal spell".

The card classes represent the face choice as a ChooseOneEffect among the front face's spell effects. When the front
face is cast, the choices step of SpellCastingService computes wasModal and modalModeCount from every ChooseOneEffect
the caster chooses, without excluding the face selector. SpellCastingService.stampCast then calls
StackEntry.setModalModeCount(1). StackEntryIsModalSpellPredicate, evaluated in PredicateEvaluationService and
TargetLegalityService, only checks that this count is not null, so Riku triggers, and TriggeringSpellModeCount lets its
controller choose one mode. Every modal double-faced card with such a face-selecting ChooseOneEffect is affected.

The likely fix is for the cast not to record a mode count when CastAnnouncer.selectsFace is true for the card being
cast. That check already keeps the face selector from gaining an additional mode when the card is cast from outside the
game. The unwrapping of the selector and the validation that uses wasModal can stay as they are, so only the stamp in
stampCast needs the distinction.

The failing test is AkoumWarriorTest, "Casting the creature face is not casting a modal spell".

---

## 178. Al Bhed Salvagers triggers twice for its own death when it is an artifact as it dies

**Found:** 2026-12-22, card review of FIN 88 (Al Bhed Salvagers).

Al Bhed Salvagers says "Whenever this creature or another creature or artifact you control dies, target opponent loses 1
life and you gain 1 life." This is one ability, and CR 603.2c says that an ability triggers only once each time its
trigger event occurs. If Al Bhed Salvagers has become an artifact, for example because Silverskin Armor (MBS 132) is
attached to it, its death must still cause one trigger.

The AlBhedSalvagers constructor writes the ability as two addTrigger calls: Triggers.creatureDies with a nonartifact
filter and ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL, and Triggers.dies(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL).
The nonartifact filter is meant to keep the two from overlapping, but TriggerMatcher.relatesToItself skips the filter
for the source's own death when ObjectRelation.thisAlwaysMatches() is true, which it is for THIS_OR_ANOTHER_YOU_CONTROL.
The first ability therefore always matches the source's own death. The second one includes the source too and matches
because its last-known card is an artifact. Two abilities go on the stack, the opponent loses 2 life and the controller
gains 2 life.

The likely fix is a single addTrigger call with Triggers.dies(Triggers.ARTIFACT_OR_CREATURE,
ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL). It matches each dying permanent once and still matches the source whatever
its card types are.

The failing test is in AlBhedSalvagersTest: "Al Bhed Salvagers dying while it is an artifact triggers only once".

---

## 179. A Clone that dies as a copy of Alabaster Dragon stays in the graveyard instead of being shuffled into its owner's library

**Found:** 2026-12-22, card review of POR 1 (Alabaster Dragon).

Alabaster Dragon says "When this creature dies, shuffle it into its owner's library." A Clone that entered as a copy of
it has this ability (CR 707.2). An ability that triggers when an object moves to a public zone can find the new object
it became there (CR 400.7e), so "it" is the physical Clone card in its owner's graveyard, and that card must be shuffled
into its owner's library.

Instead the library is shuffled but the Clone card stays in the graveyard. PermanentCopierService.applyCloneCopy gives
the copying permanent a new Card with a fresh id, while the physical card stays in Permanent.getOriginalCard().
TriggerIndex.departedPermanentCandidates names the temporary copied card as the source of the printed death ability.
ShuffleSelfFromGraveyardIntoLibraryEffectHandler.resolve then searches the graveyards for entry.getCard().getId(), finds
nothing and removes nothing. The copied card has no owner id either, so the handler falls back to the ability's
controller. When a player controls a Clone another player owns, the controller's library is shuffled instead of the
owner's.

This is related to the Academy Rector entry about SourceCardInGraveyard and SubjectResolutionService.sourceCard, but
this handler does its own lookup and would stay wrong after that fix. Other cards whose dies trigger uses
ShuffleSelfFromGraveyardIntoLibraryEffect are affected in the same way when copied.

The likely fix is for the handler to use the original card of the source permanent snapshot when there is one, falling
back to the entry's card, as SubjectResolutionService.sourceObjectCard does. It should use that card for the graveyard
lookup, the graveyard stay comparison, the owner and the card added to the library.

The failing test is AlabasterDragonTest, "A Clone that died as a copy of Alabaster Dragon is shuffled into its owner's
library". It was not run during the review; the defect was confirmed by reading the code.

---

## 182. Abilities and spells limited to "before attackers are declared" become usable again in an additional upkeep or draw step after the turn's first combat

**Found:** 2026-12-22, card review of P02 5 (Alaborn Veteran).

Alaborn Veteran says "Activate only during your turn, before attackers are declared." Its official ruling (2013-09-20)
says that if a turn has multiple combat phases, the ability can only be activated before the beginning of the declare
attackers step of the first combat phase in that turn. Once that step has begun, the window is closed for the rest of
the turn. Effects can add phases later in the turn (CR 500.8): Sphinx of the Second Sun and Temple of Atropos add a
beginning phase after the postcombat main phase, and Cyclonus, Cybertronian Fighter adds one after combat.

ActivationLegality tests ONLY_BEFORE_ATTACKERS_DECLARED and BEFORE_ATTACKERS_DECLARED with
step.isBeforeAttackersDeclared() && gameData.combatPhasesThisTurn <= 1. TurnStep.isBeforeAttackersDeclared only compares
step ordinals, and combatPhasesThisTurn is still 1 after the first combat. When TurnProgressionService.advanceStep
inserts an additional beginning phase after that combat, currentStep is UPKEEP or DRAW again, both tests pass, and the
ability can be activated although the first declare attackers step is over. Every card using these restrictions is
affected, for example Apprentice Sorcerer, Stern Marshal and King's Assassin.
CastingPermissionService.canCastWithSpellTimingRestriction has the same check for BEFORE_ATTACKERS_DECLARED and
OPPONENTS_TURN_BEFORE_ATTACKERS, and the BEFORE_BLOCKERS_DECLARED checks in both classes, and the BEFORE_COMBAT_DAMAGE
check in ActivationLegality, share the pattern.

The likely fix is to record in GameData that the turn's first declare attackers step has begun (and likewise the later
combat steps), reset it with the other per-turn state and copy it with the game data, and have both services read it
instead of inferring it from the step ordinal and the combat count. GameData.firstCombatDamageTimingClosed already does
this for spells limited to before combat damage.

The failing test is AlabornVeteranTest, "Cannot activate during an additional upkeep after combat".

---

## 187. Alandra, Sky Dreamer doesn't get her own boost when an opponent gains control of her before the ability resolves

**Found:** 2026-12-22, card review of MKC 94 (Alandra, Sky Dreamer).

Alandra, Sky Dreamer (MKC 94) says "Whenever you draw your fifth card each turn, Alandra and Drakes you control each get
+X/+X until end of turn, where X is the number of cards in your hand." CR 201.5 says that text referring to the object
it's on by name means just that particular object. "You control" describes the Drakes, so Alandra herself should get the
boost whoever controls her as the ability resolves. CR 603.3a keeps the ability under the control of the player who
controlled Alandra when it triggered, so that player's hand and Drakes are still the ones used. No official ruling
covers this exact case, so this rests on reading "you control" as applying to the Drakes only.

The AlandraSkyDreamer constructor uses BoostEffect.creaturesYouControl with a PermanentAnyOfPredicate of
PermanentIsSourcePermanentPredicate and the Drake subtype. That factory narrows Subjects.creaturesYouControl(), so the
source is only considered while it is on the battlefield of the ability's controller. If an opponent resolves Ray of
Command on Alandra in response, BoostEffectHandler.resolve finds only the original controller's Drakes, and Alandra
stays 2/4.

The likely fix is to give the boost the subject Subjects.allOf(Subjects.source(), ...) with the Drakes you control as
the second part. SubjectResolutionService already resolves that as a union without duplicates, so Alandra is still
boosted only once while she is also a Drake. BoostEffect needs a factory that takes such a combined subject and reads
the amounts once from the source. Other cards that boost themselves by name together with a group they control through
PermanentIsSourcePermanentPredicate should be checked for the same problem.

The failing test is in AlandraSkyDreamerTest: "Alandra still gets the boost if an opponent gains control of her before
the ability resolves".

---

## 188. The free-cast ability of a card whose last time counter was removed still casts the card after it left exile and was exiled again

**Found:** 2026-12-22, card review of HBG 230 (Alaundo the Seer).

Alaundo the Seer (HBG 230) gives the card it exiles "When the last time counter is removed from this card, if it's
exiled, you may cast it without paying its mana cost." An object that moves from one zone to another becomes a new
object with no memory of, or relation to, its previous existence (CR 400.7). So if the card is put into its owner's
graveyard in response, for example with Pull from Eternity, and then exiled again, for example with Coffin Purge, the
ability that is still on the stack must not let its owner cast that new exiled card. Suspend's last-counter ability (CR
702.62a) works the same way.

The engine still offers the cast and makes it. RemoveTimeCounterFromExiledCardEffectHandler.queueCastTrigger puts the
ability on the stack with only the card's id, in the CastExiledCardWithoutPayingManaCostEffect and as the entry's target
id. It never records which stay in exile the ability came from. As the ability resolves,
CastExiledCardWithoutPayingManaCostEffectHandler.resolve passes that id to
ExileFreeCastSupport.castFromExileWithoutPaying, which calls GameData.findExiledCard and finds the new object. Both the
ability gained from Alaundo and every suspend card's casting ability go through this path.

The likely fix is to have queueCastTrigger record the card's current exile entry version (GameData.exileEntryVersionsOf)
on the stack entry with StackEntry.setSourceExileEntryVersion, as BlockTriggers and RulesEventPipeline already do. The
ability should then do nothing, without asking its controller, when the card's exile entry version no longer matches or
the card isn't in exile.

The failing test is in AlaundoTheSeerTest: "The casting ability can't cast the card after it left exile and was exiled
again". It has not been run yet.

---

## 189. An instant or sorcery cast as an Omen doesn't trigger Alania, Divergent Storm as the first instant or sorcery spell of the turn, but still uses up that condition

**Found:** 2026-12-22, card review of BLB 204 (Alania, Divergent Storm).

Alania, Divergent Storm (BLB 204) triggers whenever its controller casts a spell that is the first instant spell, the
first sorcery spell or the first Otter spell other than Alania they've cast this turn. CR 721.3b says that while on the
stack as an Omen, a spell has only its alternative characteristics. Coil and Catch, the instant Omen of Marang River
Regent, is therefore an instant spell and must trigger Alania when it is the first instant cast that turn.

SpellCastingService.playOmenCard puts the spell on the stack with the physical creature card as the entry's card and
marks the entry with setCastWithOmen(true). The StackEntryIsFirstSpellOfKindThisTurnPredicate branch of
TargetLegalityService.matchesStackEntryPredicate tests stackEntry.getCard() against each kind, so it sees a Dragon
creature card, which is neither an instant nor a sorcery, and the ability doesn't trigger. The spells it counts come
from the turn history, where SpellCastFinalizer.castCharacteristics has recorded the Omen face. The Omen is therefore
counted as an instant or sorcery already cast, and the next instant or sorcery that turn gives a count of two and
doesn't trigger Alania either.

The likely fix is to test the kinds against castFaceCard(stackEntry), the helper in the same class that already returns
the Omen or Adventure face for protection and color checks. That helper returns the face object itself, so the
comparison with the source card's id used by CardIsSelfPredicate must keep using the physical card's id, for example
through createRuntimeCopyWithFace as SpellTriggers.adventureHalfOnStack does. Other branches of
matchesStackEntryPredicate that read stackEntry.getCard() directly, such as StackEntryCardTypeInPredicate and
StackEntrySubtypeInPredicate, should be checked for the same problem with Omen spells.

The failing test is AlaniaDivergentStormTest, "An instant Omen cast as the first instant spell of the turn triggers
Alania". It was not run during the review; the defect was confirmed by reading the code.

---

## 190. A mandatory choice of a card exiled with a permanent can be answered with no card, leaving the card in exile

**Found:** 2026-12-22, card review of MB2 289 (Alberix, the Trade Planet).

Alberix, the Trade Planet (MB2 289) says "Discard a card. If you do, put two of Alberix's resources into its owner's
hand." Once a card has been discarded, the return is not optional. The controller follows the instructions as written
(CR 608.2c), and only chooses which resources are returned. With at least two resources in exile, two must go to their
owner's hand.

The engine lets the controller choose nothing. When several cards qualify,
PutCardExiledWithSourceIntoHandEffectHandler.resolve opens a PendingInteraction.LibraryRevealChoice through the
constructor that has no minCount argument, which sets the minimum to zero.
LibraryChoiceHandlerService.handleLibraryRevealChoice checks the answer only against that minimum and the maximum of
one, so it accepts an empty list. handleReturnExiledWithSourceCard then moves no card and resolution continues. Alberix
resolves the effect twice, so its controller can decline both returns. When only one card qualifies it is moved without
a choice, so that case is correct.

Other cards using the same effect, such as Bane Alley Broker and Gustha's Scepter, have the same problem.
ReturnCardExiledWithSourceToBattlefieldEffectHandler.resolve opens its choice with the same constructor, so once
Purgatory's payment is made, its return can also be declined. Where a card says "you may", that decision is made by a
separate wrapper before the choice opens, so the card choice itself should still be mandatory.

The likely fix is to pass a minCount of one when both handlers create the LibraryRevealChoice. handleLibraryRevealChoice
then rejects an empty answer and leaves the prompt open.

The failing test is AlberixTheTradePlanetTest, "After discarding, the controller can't decline to put resources into
their owner's hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 191. A zone-change trigger of a card in exile still affects that card after it left exile before the ability resolved

**Found:** 2026-12-22, card review of YOTJ 19 (Albiorix, Goose Tyrant // Wild Goose Chase).

Albiorix, Goose Tyrant (YOTJ 19) has "Whenever you sacrifice a token, Albiorix perpetually gets +1/+1. This ability also
triggers if Albiorix is in exile." An object that moves from one zone to another becomes a new object with no relation
to its previous existence (CR 400.7). So if the exiled card is put into its owner's graveyard in response to the
ability, for example with Pull from Eternity, or leaves exile and is exiled again, the ability must not boost it.

By reading the code, the engine boosts it anyway. TriggerIndex.exileCandidates finds the ability of the face-up exiled
card, and TriggeredAbilityStackService.triggerOnce puts it on the stack with the record built by
ZoneChangeRequests.zoneChangeRecord. That record stamps the source's graveyard stay for an ability that works from the
graveyard, but it never calls StackEntry.setSourceExileEntryVersion for one that works from exile. As the ability
resolves, PerpetuallyBoostCardEffectHandler asks SubjectResolutionService.sourceObjectCard for the source. With no
recorded stay and no source permanent, that method falls back to looking for the card by id in the hand, exile and
graveyard, so it finds the new object and gives it a permanent +1/+1.

This is separate from entry 63, which is about cast abilities of exiled cards. Those go through SpellTriggers, a
different collector, although the fallback in sourceObjectCard is the same.

The likely fix is to have zoneChangeRecord read the source card's current exile entry version
(GameData.exileEntryVersionsOf) when the candidate's zone is Zone.EXILE and stamp it on the entry with
setSourceExileEntryVersion, next to the existing graveyard stay. sourceObjectCard then already returns nothing once that
stay has ended. AttackTriggers.exileYouAttack, used by Steady Tortoise, also doesn't stamp the exile stay and should be
fixed the same way.

The failing test is in AlbiorixGooseTyrantTest: "The exile trigger doesn't boost Albiorix if it left exile before the
ability resolved". It has not been run yet.

---

## 192. Spells and abilities limited to "during combat after blockers are declared" can be used at end of combat when the declare blockers step was skipped

**Found:** 2026-12-22, card review of MIR 155 (Aleatory).

Aleatory says "Cast this spell only during combat after blockers are declared." When no creatures are declared as
attackers or put onto the battlefield attacking, the declare blockers and combat damage steps are skipped (CR 508.8),
and CR 506.8f says such a spell may not be cast during that combat phase. CR 506.8g applies the same rule to activated
abilities with this restriction.

The engine skips the steps correctly: TurnProgressionService moves from declare attackers straight to end of combat when
nothing is attacking. But CastingPermissionService.canCastWithSpellTimingRestriction accepts COMBAT_AFTER_BLOCKERS
whenever the current step is a combat step at or after DECLARE_BLOCKERS, which includes END_OF_COMBAT, without checking
that a declare blockers step took place. Aleatory, Chaotic Strike, Curtain of Light and Flash Foliage use this
restriction. ActivationLegality has the same check for ONLY_DURING_COMBAT_AFTER_BLOCKERS_DECLARED, used by Trap Runner,
and AutoPassService repeats it when deciding whether to stop for such an ability.

The likely fix is to record in GameData that the current combat phase had a declare blockers step, set as that step
begins and cleared for each new combat phase, and to require it in all three places. Checking for attackers that are
still in combat would be wrong, because they may have left combat after blockers were declared. Existing tests that
force the end of combat step without a real combat, such as the one in ChaoticStrikeTest, will need to go through a
declare blockers step.

The failing test is AleatoryTest, "Cannot be cast at end of combat when no creature attacked and the declare blockers
step was skipped".

---

## 193. A spell can't be cast for its cleave or mutate cost in a real game because the cast changes a frozen card

**Found:** 2026-12-22, card review of VOW 47 (Alchemist's Retrieval).

Alchemist's Retrieval may be cast for its cleave cost of {1}{U}, and its text then loses the words in square brackets
(CR 702.148a), so it can target any nonland permanent.

In a real game the cast throws an IllegalStateException saying that the card is frozen. GameSetupService freezes every
deck card, because the Card objects are shared with AI simulation copies. When a spell is cast for an alternative cost
with its own target filter, SpellCastingService calls card.setCastTimeTargetFilter with that filter, and
Card.assertMutable refuses the change on a frozen card. The card was prepared by modalRuntimeCopyForHandCast, which
makes an unfrozen runtime copy only for modal spells, so a cleave card reaches the setter as the original hand card. The
existing cleave tests don't show it because the test harness puts unfrozen cards into the hand. In that case the filter
is written onto the original card, which keeps it after the spell has resolved.

The other cards that use AlternateHandCast.cleave with a target filter are affected in the same way.
AlternateHandCast.mutate also sets this filter, so mutate casts of frozen cards reach the same setter.

The likely fix is to replace the prepared card with a runtime copy, as is done for modal spells, whenever the
alternative cost being paid has an alternateTargetFilter, and to set the filter on that copy only.

The failing test is in AlchemistsRetrievalTest: "A card frozen at game setup can be cast for its cleave cost". It has
not been run yet.

---

## 194. A cleave card isn't offered as castable, and its extra targets aren't listed, when only the cleave cost makes the target legal

**Found:** 2026-12-22, card review of VOW 47 (Alchemist's Retrieval).

A player announces that they will pay an alternative cost before they choose targets (CR 601.2b, 601.2c), and a spell
whose cleave cost was paid has the text in square brackets removed (CR 702.148a). A player with {1}{U} can therefore
cast Alchemist's Retrieval when the only nonland permanent on the battlefield is controlled by an opponent.

The engine doesn't offer the card as castable. CastLegality.targetsAvailable calls
ValidTargetService.hasValidTargetsForSpell with the card alone, which judges permanents by Card.getTargetFilter. That is
the printed "nonland permanent you control" filter, because the alternateTargetFilter of AlternateHandCast is read in
only one place, SpellCastingService, once a cast for the alternative cost is already being made. The affordability check
does count the cleave cost, but the target check never considers the targets that cost allows.

The target listings have the same cause. GameMessageHandler.handleValidTargetsRequest and the TARGETS step of
CastAnnouncer.announceFace both use the card without the alternative filter, so opponents' permanents aren't listed even
when the player has chosen the cleave cost.

The likely fix is to have targetsAvailable also accept a legal target under the alternateTargetFilter of a printed
alternative cost, but only when that cost can be paid, and to have the target request and the TARGETS step apply that
filter when the player has chosen that cost. The filter should be applied to a runtime copy, since live cards are
frozen.

The failing test is in AlchemistsRetrievalTest: "It is offered as castable for its cleave cost when only an opponent
controls a nonland permanent". It covers the castability check and not the target listings. It has not been run yet.

---

## 195. A Clone returned from a graveyard tapped and attacking doesn't let its controller choose what it attacks

**Found:** 2026-12-22, card review of FRF 90 (Alesha, Who Smiles at Death).

Alesha, Who Smiles at Death returns a creature card with power 2 or less to the battlefield tapped and attacking. CR
508.4 says the creature's controller chooses which defending player, planeswalker or battle it is attacking as it
enters, and Alesha's official ruling (2021-03-19) says it doesn't have to attack the same player or planeswalker as
Alesha. That also holds for a returned Clone, a 0/0 card that Alesha can target.

GraveyardReturnSupport.resolvePreTargetedById puts the card onto the battlefield, sets its attack target to the one
Alesha is attacking, and then calls MakeChosenPermanentAttackingEffectHandler.resolve to offer the real choice. For a
Clone, the placement pauses for the copy choice (CloneService.beginEntryCopyChoice), so the permanent isn't on the
battlefield yet. The handler's findPermanentById call returns null and it returns without asking. When the copy choice
is answered, CloneService.completeCloneEntry places the permanent and never offers the attack choice. With the opponent
controlling a planeswalker and Alesha attacking the player, the Clone always attacks the player. Other cards whose
targeted graveyard return uses enterAttacking go through the same path.

The likely fix is to defer the attack choice when the returned permanent is still waiting for its copy choice. For
example, resolvePreTargetedById could insert a MakeChosenPermanentAttackingEffect for that permanent into the parked
stack entry, as the same method already does for its created-tokens-if-subtype check, so that it runs once the copy has
entered.

The failing test is in AleshaWhoSmilesAtDeathTest: "A returned Clone that enters as a copy can attack a planeswalker
while Alesha attacks the player". It has not been run yet.

---

## 196. A "mana value less than or equal to this creature's power" restriction uses the printed power of a source on the battlefield that isn't a creature

**Found:** 2026-12-22, card review of FDN 115 (Alesha, Who Laughs at Fate).

Alesha, Who Laughs at Fate (FDN 115) returns "target creature card with mana value less than or equal to Alesha's power
from your graveyard to the battlefield" at the beginning of her controller's end step if that player attacked this turn.
CR 208.3 says that a noncreature permanent has no power or toughness, even if it's a card with a power and toughness
printed on it. If One with the Stars (THB 59) has made Alesha only an enchantment, she keeps the ability but has no
power, and the official ruling of 2020-01-24 on One with the Stars says that an ability of the enchanted permanent that
refers to its power or toughness uses 0. So if another creature attacked, only a creature card with mana value 0 is a
legal target.

The engine offers cards with mana value up to 2. The CardManaValueAtMostSourcePowerPredicate case of
PredicateEvaluationService.matchesCardPredicate reads GameQueryService.getEffectivePower for a source that is on the
battlefield, without asking whether it is a creature, and that method returns the printed power plus modifiers for a
noncreature permanent. The same case is used when the target is chosen and when it is checked on resolution. The
CardManaValueLessThanSourcePowerPredicate case reads the live source in the same way, so cards that use either predicate
are affected. This is separate from the entry about the last known power of a source that wasn't a creature when it left
the battlefield, because here the source is still on the battlefield.

The likely fix is to use 0 as the source's power in these cases when GameQueryService.isCreature is false for the source
permanent, as the SourcePower case of AmountEvaluationService already does for a source on the battlefield. The
neighbouring predicates in PredicateEvaluationService that compare a card's or permanent's power with the source's power
should be checked at the same time.

The failing test is in AleshaWhoLaughsAtFateTest: "Raid has no legal target with mana value 2 while Alesha isn't a
creature and has no power". It has not been run yet.

---

## 198. Alex Wilder, Runaway boosts a creature that an opponent cast when it enters under Alex's controller's control

**Found:** 2026-12-22, card review of MSC 677 (Alex Wilder, Runaway).

Alex Wilder, Runaway (MSC 677) says "Whenever Alex Wilder or another creature you control enters, if you cast it from
anywhere other than your hand, it gets +2/+0 and gains haste until end of turn." The intervening "if" (CR 603.4)
requires that Alex's controller cast the creature. If an opponent escapes a creature and it enters under Alex's
controller's control because of Gather Specimens, that player didn't cast it, so the ability must not trigger. The same
is true of a creature spell taken with Aethersnatch.

The engine triggers it anyway. The filter in the AlexWilderRunaway constructor combines PermanentWasCastPredicate with
the negation of PermanentCastFromZonePredicate(Zone.HAND). PredicateEvaluationService evaluates the first as
permanent.isCast() and the second as permanent.wasCastFrom(zone), and neither looks at who cast the spell.
StackResolutionService.createEnteringPermanent does record the caster with setCastControllerId, and
StackEntry.getCasterId keeps the original caster when control of the spell changes, but this filter never reads it.

The likely fix is to replace PermanentWasCastPredicate in the card's filter with
PermanentCastBySourceControllerThisTurnPredicate, which compares the recorded caster with the source's controller and is
already used this way by Wild Pair.

The failing test is AlexWilderRunawayTest, "An Alex an opponent escaped that enters under your control isn't boosted,
because you didn't cast it". It has not been run yet.

---

## 199. Alex Wilder, Runaway doesn't trigger for a copy of a creature card its controller cast, because it ignores tokens

**Found:** 2026-12-22, card review of MSC 677 (Alex Wilder, Runaway).

Alex Wilder, Runaway (MSC 677) triggers for any creature its controller controls that enters, if that player cast it
from anywhere other than their hand. It has no "nontoken" restriction. A copy of a card that an effect lets a player
cast is created in the zone the object is in and is then really cast (CR 707.12), and a copy of a permanent spell
becomes a token as it resolves (CR 608.3f). When Garth One-Eye's controller casts the copy of Shivan Dragon, they have
cast a creature from somewhere other than their hand, so the Dragon must get +2/+0 and haste.

The engine doesn't trigger the ability. The filter in the AlexWilderRunaway constructor includes Triggers.NONTOKEN,
which rejects the Dragon because StackResolutionService.createEnteringPermanent calls becomeTokenFromCopiedSpell for it.
The rest of the filter would match: SpellCastingService.stampExileCast marks the spell as a cast copy with exile as its
source zone, and createEnteringPermanent then sets the permanent as cast.

The likely fix is to remove Triggers.NONTOKEN from the filter. Created tokens and copies of spells that weren't cast
stay excluded, because createEnteringPermanent sets cast to false for an uncast copy and created tokens are never marked
as cast.

The failing test is AlexWilderRunawayTest, "A copy of a creature card you cast from exile is boosted even though it
enters as a token". It has not been run yet.

---

## 200. A permanent that reveals or looks at an opponent's hand before choosing a card name as it enters makes no choice when it is blinked, put onto the battlefield from hand or library, or copied by a Clone

**Found:** 2026-12-22, card review of ORI 43 (Alhammarret, High Arbiter).

Alhammarret, High Arbiter (ORI 43) says "As Alhammarret enters, each opponent reveals their hand. You choose the name of
a nonland card revealed this way." That is a replacement effect (CR 614.1c), and its choice is made before the permanent
enters (CR 614.12a), however the permanent comes to enter. It also applies to an object that enters as a copy of
Alhammarret (CR 707.5).

The engine makes this choice only in StackResolutionService.beginChooseCardNameOnEnter, for a permanent spell that
resolves, and in GraveyardReturnSupport.putCardOntoBattlefield, for a graveyard return. Every other entry goes through
BattlefieldEntryService.place, or through BattlefieldEntryBatchSupport.prepareNativeChoices, and both rely on
BattlefieldEntryService.beginNativeCardNameChoice. That method calls beginLandCardNameChoice, which starts the choice
only when the effect's handAccess is HandAccess.NONE. For REVEAL_OPPONENT_HAND and LOOK_AT_OPPONENT_HAND it returns
false, so the permanent enters at once with no hand shown and no name chosen. CloneService also places its copy through
this path.

Alhammarret returned by Cloudshift therefore has no chosen name and stops no spells. Sorcerous Spyglass, which uses
LOOK_AT_OPPONENT_HAND, has the same fault.

The likely fix is to have beginLandCardNameChoice handle all three kinds of hand access: show or reveal the hands
through CardRevealService first, then call PlayerInputService.beginCardNameChoice with restrictToOpponentHands set for
REVEAL_OPPONENT_HAND. An empty list of revealed names should still let the permanent enter without a name. The callers
that already asked must not reveal the hands and ask again, including when they found no name to choose, so the three
copies of this logic are best merged into one.

The failing test is AlhammarretHighArbiterTest, "Returning from exile reveals the opponent's hand and chooses a new name
before entry".

---

## 201. Cards drawn through Blood Scrivener's replacement are not doubled by Alhammarret's Archive or other draw doublers

**Found:** 2026-12-22, card review of ORI 221 (Alhammarret's Archive).

Blood Scrivener (DGM 22) says "If you would draw a card while you have no cards in hand, instead you draw two cards and
you lose 1 life." Alhammarret's Archive (ORI 221) says "If you would draw a card except the first one you draw in each
of your draw steps, draw two cards instead." CR 616.1f repeats the replacement process after the chosen effect has been
applied, taking into account the effects that are now applicable, and CR 121.2 makes each of the two cards an individual
draw. With an empty hand, the first draw of the controller's draw step must therefore become two draws, the second of
which the Archive doubles, for three cards and 1 life lost. For a draw at any other time, a player who applies Blood
Scrivener first must draw four cards.

DrawService.performEmptyHandReplacementDraw calls performDrawCard directly for each replacement card. That method moves
the card to the hand without considering any other replacement effect, so the player draws only two cards in both cases.
Thought Reflection, Teferi's Ageless Insight and the other draw doublers go through the same code. The opposite order,
with the doubler chosen first, sends its draws back through resolveDrawCards and is not affected.

The likely fix is to perform the replacement draws through the normal draw path as draws of the modified event,
recording the Blood Scrivener that was applied so it does not apply to them again (CR 614.5), while a second Blood
Scrivener and any doubler that has not been applied still can. A doubling already applied to the event must stay
excluded.

The failing test is AlhammarretsArchiveTest, "The second card Blood Scrivener draws for the first draw-step draw is
doubled".

---

## 202. Setting a life total to a higher number applies life-gain replacements in a fixed order instead of letting the player choose

**Found:** 2026-12-22, card review of ORI 221 (Alhammarret's Archive).

CR 119.5 says that when an effect sets a player's life total to a specific number, the player gains or loses the
necessary amount of life. That gain can be replaced like any other, and when several replacement effects apply, CR 616.1
has the affected player choose one, with the process repeated for the rest (CR 616.1f). Alhammarret's Archive (ORI 221)
doubles life gained, and Nefarious Lich (ODY 153) says "If you would gain life, draw that many cards instead." A player
at 20 life who controls both and whose life total becomes 21 may apply the Archive first, turning the gain into 2 life,
and then the Lich, for two draws that the Archive's second ability doubles to four cards.

LifeSupport.applySetLifeTotal does not use ReplacementOrderService. It checks for Nefarious Lich first and at once draws
one card for each point of the original difference, so no choice is offered and the player draws two cards instead of
four. The same method also fixes the order for the effects that turn life gain into life loss, and for additional life
against multipliers, which it always applies in that order. An ordinary gain through LifeSupport.applyGainLife does ask
the player.

The likely fix is to run the gain part of applySetLifeTotal as a LifeGainEvent through ReplacementOrderService and
complete it with completeGainLife, as applyGainLife does. The callers that use its boolean result or change another life
total straight afterwards must then handle a pending choice.

The failing test is AlhammarretsArchiveTest, "When a set life total would gain life, the controller can double the gain
before Nefarious Lich replaces it".

---

## 204. Combat damage doubled by Bloodletter of Aclazotz can reduce a player below the life floor of Ali from Cairo or Worship.

**Found:** 2026-12-22, card review of ME4 107 (Ali from Cairo).

Ali from Cairo says that damage that would reduce your life total to less than 1 reduces it to 1 instead. Bloodletter of
Aclazotz makes an opponent lose twice as much life during its controller's turn, and that includes life lost to damage.
Both are replacement effects on the results of damage (CR 120.4c). After one is applied, the process repeats with those
that are now applicable (CR 616.1f). When Ali's controller is at 5 life and is dealt 3 combat damage, the loss of 3
would leave them at 2, so only Bloodletter applies at first. The doubled loss of 6 would take them to -1, so Ali's
effect then applies and they end at 1.

CombatDamageService.applyPlayerDamage compares the life floor with the undoubled damage, and only then multiplies the
capped loss by GameQueryService.opponentLifeLossMultiplier. The result is never compared with the floor again, so the
player goes to -1 and loses the game. DamageSupport.finishPlayerDamage does it in the right order for noncombat damage:
it multiplies first and applies the floor afterwards. Every card that uses DamageLifeFloorEffect is affected in combat,
including Worship, Fortune Thief, Sustaining Spirit, Elderscale Wurm and Angel's Grace.

The likely fix is to multiply the combat damage by the life loss multiplier before applying the floor, as
DamageSupport.finishPlayerDamage does, ideally through one shared method. The failing test is AliFromCairoTest, "Combat
damage whose life loss is doubled can't reduce its controller's life total below 1".

---

## 205. Combat damage applies a life floor such as Ali from Cairo's or Worship's before counting the life gained from lifelink in the same damage step.

**Found:** 2026-12-22, card review of ME4 107 (Ali from Cairo).

All combat damage is dealt simultaneously (CR 510.2), and the life gained from lifelink is one of the results of that
damage (CR 120.3f). The damage event is first processed into all its results and only then occurs (CR 120.4c, 120.4d).
The Worship example under CR 120.4d shows that life gained in the same event counts when deciding whether the damage
would reduce the life total to less than 1. If Ali from Cairo's controller is at 3 life, takes 3 damage from an
unblocked creature and has a blocker with lifelink dealing 2 damage, they lose 3 and gain 2 in one event. They end at 2
life and Ali's effect is not applied.

CombatDamageService.finishCombatDamageStep calls applyDamageToEachPlayer first. That method uses applyPlayerDamage to
subtract the damage and cap the result at the floor from GameQueryService.damageLifeFloor. processLifelink adds the life
gain only later in the step. The player is therefore held at 1 and then gains 2, ending at 3 life. Every card that uses
DamageLifeFloorEffect is affected.

The likely fix is to work out the lifelink gain each player will receive in the step before applying the floor, and to
apply the floor only when the current life plus that gain minus the life loss is below it. The gain and the loss still
have to be recorded as separate events for abilities that trigger on them. The failing test is AliFromCairoTest, "Life
gained from lifelink in the same combat damage counts before the life total is held at 1".

---

## 206. An effect that has each player gain control of the permanents they own moves them one after another, so a watcher that moves first misses the other control changes

**Found:** 2026-12-22, card review of MSC 48 (Alicia Masters, Skilled Sculptor).

Alicia Masters, Skilled Sculptor (MSC 48) says "At the beginning of your end step, each player gains control of all
creatures they own." An action taken on multiple objects is in most cases processed simultaneously (CR 608.2f), and
abilities that trigger when a player's opponent gains control of an object from that player look back in time (CR
603.10d). If a player controls Zidane, Tantalus Thief and another creature, both owned by an opponent, both go back in
one event. Zidane's "Whenever an opponent gains control of a permanent from you, you create a Treasure token" must
therefore trigger twice for the player who loses them.

The engine creates only one Treasure when Zidane comes before the other creature on the battlefield.
EachPlayerGainsControlOfOwnedPermanentsMatchingEffectHandler.resolve collects the permanents to return, then calls
CreatureControlService.applyControlEffect for each in turn. Each call recomputes control and moves its permanent at
once. ControlChangeTriggers.opponentGains reads the watchers from the previous controller's battlefield, so once Zidane
has moved it no longer sees the next creature change control. With the other creature first, both triggers happen, so
the result depends on battlefield order. Homeward Path, Brooding Saurian, Trostani Discordant and Herald of Leshrac use
the same effect and share the defect wherever several permanents return at once.

The likely fix is to build one CreatureControlService.ControlGrant per permanent and make a single call to the
CreatureControlService.applyControlEffects overload that takes a list of grants. That method stamps every control effect
first, and recomputeControls then reports all the changes before any permanent moves. The effect has to keep giving
permanent control to an owner who currently holds the permanent only through a temporary effect.

The failing test is AliciaMastersSkilledSculptorTest, "Creatures return to their owner simultaneously, so a returning
Zidane sees the other creature leave". It has not been run yet.

---

## 207. Alibou, Ancient Witness counts tapped artifacts again for its scry instead of using the same X as its damage

**Found:** 2026-12-22, card review of MAR 39 (Alibou, Ancient Witness).

Alibou, Ancient Witness (MAR 39) has "Whenever one or more artifact creatures you control attack, Alibou deals X damage
to any target and you scry X, where X is the number of tapped artifacts you control." One X is defined for both
instructions, and CR 608.2h says that information an effect requires from the game is determined only once, when the
effect is applied. The scry must therefore use the same number as the damage, even if the damage instruction changes how
many tapped artifacts there are.

The constructor of AlibouAncientWitness passes a plain PermanentCount to both DealDamageEffect.toAnyTarget and
ScryEffect. DealDamageEffectHandler and ScryEffectHandler.resolve each evaluate it through AmountEvaluationService, so
the scry counts the battlefield again after the damage step. Suppose the controller has two tapped artifacts and targets
their own Dralnu, Lich Lord. The 2 damage is replaced by sacrificing two permanents. If they sacrifice the two tapped
artifacts, the second count is 0 and they don't scry, although they should scry 2.

The likely fix is to wrap the count in DeterminedOnce and share that instance between the two steps, as Essence Harvest
and Niv-Mizzet, Guildpact do. The value is then still read as the ability resolves, but only once.

The failing test is in AlibouAncientWitnessTestMarRegression: "Scries the same X as the damage when the damage is
replaced by sacrificing the tapped artifacts".

---

## 208. Aligned Heart's Monk tokens get +2/+2 instead of +1/+1 for each noncreature spell because they have prowess twice

**Found:** 2026-12-22, card review of TDC 12 (Aligned Heart).

Aligned Heart creates 1/1 white Monk creature tokens with prowess. Prowess means "Whenever you cast a noncreature spell,
this creature gets +1/+1 until end of turn" (CR 702.108a), and only multiple instances of prowess trigger separately (CR
702.108b). The token has one instance, so one noncreature spell should make it 2/2.

The AlignedHeart constructor passes Keyword.PROWESS to CreateTokenEffect and also passes a TriggeredAbility in the
token's abilities that gives +1/+1 whenever its controller casts a noncreature spell. TokenCardFactory.create adds that
ability to the token card, and TriggerIndex.permanentAbilities returns it together with the KeywordTriggers.PROWESS
ability that keywordAbilities adds for the keyword. SpellTriggers.dispatchSpellWatch then puts both on the stack, so
each noncreature spell gives the Monk +2/+2. The explicit ability was not removed when prowess became a keyword ability
listed by the trigger index.

The likely fix is to remove the monkTokenEffects list from AlignedHeart and pass an empty list of token abilities, as
ElshaThreefoldMaster does for the same token.

The failing test is in AlignedHeartTest, with the display name "A Monk token gets only +1/+1 from prowess for one
noncreature spell". It was not run during the review; the defect was confirmed by reading the code. The older test of
the token's boost doesn't show the defect because it checks the Monk after only the first of the two triggers has
resolved.

---

## 210. A mass "exile until this leaves the battlefield" effect returns no card of a melded creature and only one card of a mutated creature

**Found:** 2026-12-22, card review of BFZ 222 (Aligned Hedron Network).

Aligned Hedron Network (BFZ 222) exiles all creatures with power 5 or greater until it leaves the battlefield. If an
effect can find the new object that a melded permanent becomes as it leaves the battlefield, it finds both cards and
takes the same actions on each of them (CR 713.8c). The same is true of all the components of a merged permanent (CR
731.3c). When the Network has exiled Brisela, Voice of Nightmares and then leaves, both Gisela, the Broken Blade and
Bruna, the Fading Light must return.

The engine returns neither. ExileAllPermanentsUntilSourceLeavesEffectHandler.resolve registers one PendingExileReturn
per permanent, for Permanent.getOriginalCard. For a melded permanent that is the meld result card, which is never put
into exile, because PermanentRemovalService.removePermanentToExile exiles the two component cards.
PermanentRemovalService.handleExileReturnOnLeave then finds no exile entry for the meld result and skips it. For a
creature merged by mutate, only the component that is the original card returns. The handler is shared, so Temporary
Lockdown, Consulate Crackdown, Pinnacle Starcage, Realm Razer, Worldgorger Dragon and Wall of Nets have the same problem
with any melded or merged permanent they exile.

The likely fix is to read Permanent.cardsLeavingBattlefield before the permanent is removed and to register one
PendingExileReturn for each of those cards, as ExileTargetPermanentUntilSourceLeavesEffectHandler already does.

The failing test is AlignedHedronNetworkTest, "Both cards of an exiled melded creature return when the network leaves".
It was not run during the review; the defect was confirmed by reading the code.

---

## 212. Casting a split card, as one half or fused, counts as casting a modal spell

**Found:** 2026-12-22, card review of DGM 121 (Alive // Well).

A spell is modal only if it has two or more options in a bulleted list preceded by instructions to choose a number of
them (CR 700.2). Choosing which half of a split card to cast is a separate choice made before the card is put onto the
stack (CR 709.3), and so is choosing to cast both halves with fuse (CR 702.102a). Neither half of Alive // Well (DGM
121) has modes, so casting Alive, Well or the fused spell must not trigger Riku of Many Paths's "Whenever you cast a
modal spell".

The card class represents the halves and the fused spell as options of a ChooseOneEffect. The choices step of
SpellCastingService computes wasModal and modalModeCount from any caster's ChooseOneEffect, without excluding split
cards. SpellCastingService.stampCast then calls StackEntry.setModalModeCount(1). StackEntryIsModalSpellPredicate,
evaluated in PredicateEvaluationService and TargetLegalityService, only checks that this count is not null, so Riku
triggers and its controller may choose a mode. Every instant or sorcery split card whose halves are ChooseOneEffect
options is affected.

Entry 176 describes the same stamp for modal double-faced cards, but the check it proposes, CastAnnouncer.selectsFace,
is false for a split card, so that fix alone would leave this defect in place. The likely fix is for stampCast to also
leave the mode count unset when SplitCards.isSplitCard is true for the card being cast, ideally in one shared check with
entry 176. The choices step already excludes both kinds of card in this way when it decides whether a spell cast from
outside the game may gain an additional mode. The unwrapping and validation that use wasModal can stay as they are.

The failing tests are in AliveWellTest: "Casting one half is not casting a modal spell" and "Casting both halves fused
is not casting a modal spell". They have not been run yet.

---

## 214. All Hallow's Eve returns no creatures when a replacement effect keeps it from being put into its owner's graveyard

**Found:** 2026-12-22, card review of LEG 88 (All Hallow's Eve).

All Hallow's Eve (LEG 88) says "If there are no more scream counters on it, put it into your graveyard and each player
returns all creature cards from their graveyard to the battlefield." The only condition is that no scream counters are
left. The return isn't worded "if you do", so it doesn't depend on the card reaching the graveyard. The controller
follows the instructions in the order written, and replacement effects may modify those actions (CR 608.2c). If an
opponent controls Leyline of the Void, the card is exiled instead of being put into the graveyard, and each player must
still return their creature cards.

By reading the code, the engine returns nothing in that case. The AllHallowsEve constructor wraps
EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect in a ConditionalEffect on
HappenedThisWay(StepKind.PUT_INTO_GRAVEYARD). PutExiledCardsIntoOwnersGraveyardEffectHandler.resolve adds the card to
that step only when GraveyardService.addCardToGraveyard returns true, and that method returns false whenever a
replacement sends the card elsewhere. The step then has an amount of zero, ConditionEvaluationService.isMet finds the
condition false, and the return is skipped. The same happens with Rest in Peace, Wheel of Sun and Moon and any other
graveyard replacement.

The handler is right to record only cards that really reached the graveyard, so the likely fix is in the card. The
return should be conditional on this resolution having removed a scream counter (HappenedThisWay on
StepKind.REMOVE_COUNTERS) and on the card no longer being in exile with a scream counter (the negation of
SourceCardInExileWithCounter). An ability that finds no counter to remove would still do nothing.

The failing test is in AllHallowsEveTest: "Creatures still return when a replacement effect exiles the spell card
instead of putting it into the graveyard". It was not run during the review; the defect was confirmed by reading the
code.

---

## 215. Assist kicker on All-Star Kicker lets only the caster pay, so another player can't help pay the kicker cost

**Found:** 2026-12-22, card review of MB2 321 (All-Star Kicker).

All-Star Kicker has "Assist kicker {3} (You and up to one other player can spend mana to pay this kicker cost.)". Its
rulings say that assist kicker is a variant of kicker, that the caster chooses another player to help pay, and that only
the assist kicker cost can be paid by that player. This follows assist (CR 702.132a), where the caster may choose
another player, who gets a chance to activate mana abilities and may then pay for any amount of the generic mana. The
other player may be the opponent, so this applies in a two-player game too.

The AllStarKicker constructor declares a plain KickerEffect("{3}"). KickerEffect has no way to say that another player
may contribute, and the engine has no assist support at all: SpellCastingService.assist handles only the caster's own
convoke, improvise and conspire style help, despite its name. SpellCastingService therefore checks and pays the whole
cost from the caster's mana, and rejects a kicked cast when the caster has only {1}{R}, even if another player has the
{3} and would pay it.

The likely fix is to mark the kicker as an assist kicker and add an assist step to casting: the caster chooses another
player, that player may activate mana abilities and commit mana, and the committed amount is subtracted from the
kicker's part of the cost only. The base cost and any other costs must still be paid by the caster. The playability
check must also stop refusing the kicked cast before that player has been asked.

The failing test is AllStarKickerTest, "Kicked casting can begin when another player has the mana to pay the assist
kicker cost". It only requires that the cast isn't refused outright; once an assist choice exists it should be extended
to make that choice and check the payment.

---

## 216. A spell with graveyard target groups still resolves when its only targeted card left the graveyard and came back

**Found:** 2026-12-22, card review of 5DN 81 (All Suns' Dawn).

All Suns' Dawn (5DN 81) returns up to one target card of each color from your graveyard to your hand, then exiles
itself. A card that changes zones becomes a new object (CR 400.7), and a target that is no longer in the zone it was in
when it was targeted is illegal; if all targets are illegal, the spell doesn't resolve and is put into its owner's
graveyard (CR 608.2b). So if the only targeted card leaves the graveyard and is put back there in response, All Suns'
Dawn must go to the graveyard and not be exiled.

The engine resolves the spell and exiles it. The targets are in the stack entry's targetIds and targetCardIds, and
GameData.recordGraveyardTargetVersions records their graveyard stays. The resolution check in TargetLegalityService, in
its loop over the declared targets, has a branch for a GraveyardCardPredicateTargetFilter that checks only that a card
with that id is in the right graveyard and matches the filter. It never asks StackEntry.isTargetCardSameGraveyardObject.
The return itself does ask it, in GraveyardReturnSupport.processTargetedGraveyardTargets, so the card stays in the
graveyard, but the remaining effects of the spell still happen. Other spells with declared graveyard target groups, such
as Shreds of Sanity, go through the same branch.

This is related to the entries about Aberrant Return and Abstergo Entertainment, but it is a separate path: their fixes
change isTargetCardLegalOnResolution and the checks of a target held in targetId, and neither is used for a declared
graveyard target group.

The likely fix is to make that branch treat the target as illegal when entry.isTargetCardSameGraveyardObject(targetId,
gameData.graveyardEntryVersion(targetId)) is false.

The failing test is in AllSunsDawnTest: "Doesn't resolve or exile itself if its only target left the graveyard and came
back". It has not been run yet.

---

## 217. A spell with graveyard target groups still affects its targets when cards in graveyards can no longer be targeted as it resolves

**Found:** 2026-12-22, card review of 5DN 81 (All Suns' Dawn).

All Suns' Dawn (5DN 81) targets cards in its controller's graveyard. Silent Gravestone and Ground Seal say that cards in
graveyards can't be the targets of spells or abilities. As a spell resolves, it checks whether its targets are still
legal, and other changes to the game state can make a target illegal (CR 608.2b). If Silent Gravestone enters the
battlefield while All Suns' Dawn is on the stack, every target is illegal, so the spell must not resolve and no card may
be returned.

The engine returns the cards and exiles the spell. The resolution check in TargetLegalityService, in its loop over the
declared targets, has a branch for a GraveyardCardPredicateTargetFilter that checks the card's presence, the graveyard
it is in and the filter, but not GameQueryService.canGraveyardCardsBeTargeted.
TargetLegalityService.isTargetCardLegalOnResolution does check it, but it isn't used for a declared graveyard target
group. The effect's handler doesn't check it either. Other spells with declared graveyard target groups, such as Shreds
of Sanity, go through the same branch.

The likely fix is to make that branch treat the target as illegal when canGraveyardCardsBeTargeted returns false.

The failing test is in AllSunsDawnTest: "Doesn't resolve if cards in graveyards can't be targeted anymore". It has not
been run yet.

---

## 218. A copy of All Suns' Dawn can be given a new target that isn't the color of the target it replaces

**Found:** 2026-12-22, card review of 5DN 81 (All Suns' Dawn).

All Suns' Dawn (5DN 81) says "For each color, return up to one target card of that color from your graveyard to your
hand." Its official ruling says the color each target must be is chosen as the target is chosen. A copy of a spell
copies the decisions made for it (CR 707.10), and a new target chosen for the copy must be legal (CR 707.10c). So when
Twincast copies the spell, a card targeted as the white card can be changed only to another white card.

The engine offers cards of any color. With one target, MayCopyHandlerService.handleCopySpellRetargetChoice validates
each candidate with TargetLegalityService.validateEffectTargetInZone. That uses only the target specification of
ReturnUpToOneCardOfEachColorFromGraveyardToHandEffect, which names the controller's graveyard and no color, so even a
colorless card is offered. With two or more targets, PsychicBattleSupport uses
TargetLegalityService.multiSpellTargetLegality. For the AT_MOST_ONE_PER_COLOR constraint,
validateSpellTargetLayoutPosition checks only that the card is in the controller's graveyard, and
validateSpellTargetLayoutConstraints checks only that the whole list can be assigned to different colors in some way.
The copy keeps the original's target group sizes, so a new target of the wrong color stays in the old color's group. The
resolution check then finds it illegal and it isn't returned.

The likely fix is to judge each new target against the filter of the target group its position belongs to, using the
stack entry's target group sizes, in both retarget paths.

The failing test is in AllSunsDawnTest: "A copy's white target can be changed only to another white card". It covers the
path with one target. It has not been run yet.

---

## 219. The caster of All Suns' Dawn can't choose which color a multicolored card is targeted as

**Found:** 2026-12-22, card review of 5DN 81 (All Suns' Dawn).

All Suns' Dawn (5DN 81) returns up to one target card of each color. Its official rulings say that you choose the color
each target must be when you choose it as a target, and that a card targeted as a blue card is an illegal target if it
isn't blue as the spell resolves. A player who targets a red, green and white card such as Naya Charm must therefore be
able to choose whether it is the red, the green or the white card. The choice matters for whether the target is still
legal if its color changes (CR 608.2b), and for which new targets a copy of the spell may be given (CR 707.10c).

The engine makes the choice itself. The cast carries only a list of target ids without a color for each.
TargetGroupAssignmentService.assignOptionalGraveyardGroups puts each card into the first free group it fits, in the
order white, blue, black, red, green. SpellCastingService then calls TargetGroupAssignmentService.assignDistinctColors
as it builds the stack entry, which also picks the colors itself. A lone Naya Charm is always targeted as the white
card, and nothing asks the player.

The likely fix is to let the cast announce a target group for each target, or to ask the caster for the color when a
card fits more than one free group, and to use the automatic assignment only when there is just one possible assignment.

No failing test was added in AllSunsDawnTest, because neither the cast request nor the test harness has a way to state
the chosen color. The defect was confirmed by reading the code.

---

## 220. Pinkie Pie's "your party is always full" ability keeps working after Pinkie Pie has lost all its abilities.

**Found:** 2026-12-22, card review of ZNR 1 (Allied Assault).

Pinkie Pie's static ability says that your party consists of each creature you control and is always full. A static
ability's effect is active only as long as the permanent has the ability (CR 604.2), so once something like Frogify
removes Pinkie Pie's abilities, the party is again up to one each of Cleric, Rogue, Warrior and Wizard (CR 700.8). With
a Frogified Pinkie Pie, a Fugitive Wizard and a Grizzly Bears, the party has one creature, and Allied Assault should
give +1/+1.

AmountEvaluationService.partySize looks for PartyAlwaysFullEffect in permanent.getCard().getStaticEffects(), which is
the printed list and ignores ability removal. It therefore returns the number of all creatures the player controls, and
Allied Assault gives +3/+3 in that example. ConditionEvaluationService.partyIsAlwaysFull reads the printed list in the
same way, so full-party conditions also stay true. Every card that uses the party size or the full-party condition is
affected.

The likely fix is for both methods to read the active static effects of the player's permanents, for example with
GameQueryService.activeStaticEffects(gameData, controllerId, PartyAlwaysFullEffect.class). The party size can also be
read during the layered pass, for power and toughness that depend on it, so the fix must stay safe when a pass is
already in progress.

The failing test is in AlliedAssaultTest: "Pinkie Pie that lost its abilities no longer puts every creature in your
party".

---

## 224. A creature that chooses a color as it enters still makes the choice when an effect such as Humility has removed its abilities

**Found:** 2026-12-22, card review of INV 297 (Alloy Golem).

Alloy Golem (INV 297) says "As this creature enters, choose a color. This creature is the chosen color." The choice is a
replacement effect (CR 614.1c). CR 614.12 says to determine which such effects apply by checking the characteristics of
the permanent as it would exist on the battlefield, including continuous effects that already exist and would apply to
it. With Humility on the battlefield the Golem would have no abilities there, so no color is chosen and it stays
colorless.

The engine asks for the color anyway. StackResolutionService.resolveArtifactSpell looks for a ChooseColorEffect among
the entered card's getStaticEffects() and calls PlayerInputService.beginColorChoice without checking whether the
permanent has lost its printed abilities. The color is then stored on the permanent, and because color effects apply in
layer 5, before abilities are removed in layer 6 (CR 613.1e, 613.1f), the Golem really becomes that color.
AsEntersInteractionService.handleCreatureEnteredBattlefield has the same unguarded lookup, which covers nonartifact
creatures and copies such as a Clone.

The likely fix is to skip the color choice in both places when GameQueryService.hasLostPrintedAbilities is true for the
permanent that just entered, as EtbTriggerService.processCreatureETBEffects already does for its mode and creature type
choices. The entry must then go on to its enters triggers without the choice. The neighboring as-enters choices in the
same two methods read the static effects in the same way and should be checked at the same time.

The failing test is in AlloyGolemTest: "Enters colorless without a color choice while Humility removes its abilities".

---

## 225. A static "creatures blocking or blocked by this creature" grant keeps applying after the attacker in that pair is removed from combat.

**Found:** 2026-12-22, card review of GTC 141 (Alms Beast).

Alms Beast says "Creatures blocking or blocked by this creature have lifelink." A creature removed from combat stops
being an attacking, blocking, blocked or unblocked creature (CR 506.4), and a static ability's continuous effect applies
at any given moment to whatever its text indicates (CR 611.3a). So when the attacking Alms Beast is removed from combat,
the creature that blocked it is no longer blocking it and must lose lifelink. Likewise, an attacker blocked by Alms
Beast must lose lifelink when that attacker is removed from combat.

The engine keeps the lifelink in both cases until combat ends. CombatRemovalSupport.removeFromCombat clears the removed
attacker's attacking flag and attack target, but leaves its id in the blockingTargetIds of the creatures blocking it.
PredicateEvaluationService.inCombatWithSourceStatic, which evaluates PermanentInCombatWithSourcePredicate for static
effects, checks only that the blocker is still blocking and that its blockingTargetIds contain the other creature. It
never checks that the blocked creature is still attacking. The non-static evaluation of the same predicate does reject a
source that is neither attacking nor blocking, but the static path has no such check. Entry 51 is related but concerns a
death trigger's last known combat information in the non-static path.

The likely fix is for inCombatWithSourceStatic to require the source to be attacking when the other creature is blocking
it, and the other creature to be attacking when the source is blocking it.

The failing tests are in AlmsBeastTest: "A blocker loses lifelink when the attacking Alms Beast is removed from combat"
and "An attacker blocked by Alms Beast loses lifelink when it is removed from combat". They have not been run yet.

---

## 226. Alms Collector doesn't replace a draw of two cards that Thought Reflection or another replacement effect made out of a single draw

**Found:** 2026-12-22, card review of SLD 1227 (Alms Collector).

Alms Collector (SLD 1227) says "If an opponent would draw two or more cards, instead you and that player each draw a
card." Thought Reflection (SHM 53) under that opponent turns a single draw into "draw two cards instead". CR 616.2 says
a replacement effect can become applicable to an event as the result of another replacement effect that modifies the
event, and CR 616.1f repeats the process with the effects that are now applicable. CR 121.2a has effects that refer to
the number of cards drawn modify the instruction before any individual draw is considered. The opponent's single draw
must therefore become a two-card draw, which Alms Collector then replaces, so that each of the two players draws one
card.

DrawService looks for OpponentDrawTwoOrMoreReplacedEffect only in resolveDrawCards, using the amount of the original
instruction. DrawService.applyDrawDoubling instead adds the doubled draws to pendingReplacementCardDraws one by one, and
performPendingReplacementDraws performs each with performDrawCard. Nothing considers Alms Collector, so the opponent
draws two cards and Alms Collector's controller draws none. applyFirstNonDrawStepDrawReplacement and
performEmptyHandReplacementDraw (Blood Scrivener) make their multi-card draws in the same way and skip the check too.

The likely fix is to treat the result of such a replacement as one modified instruction to draw that many cards and
check it for Alms Collector before performing the individual draws. The replacements already applied to the event must
be remembered: a doubler must not apply again to the draw Alms Collector leaves, and an Alms Collector that already
applied must not apply again when a doubler then doubles the resulting draw (CR 614.5 and Alms Collector's ruling about
Thought Reflection).

The failing test is AlmsCollectorTest, "Replaces the two-card draw that an opponent's Thought Reflection makes of a
single draw". It was written from reading the code and had not been run when this was reported.

---

## 227. Quantum Riddler applies a second time to the draw left after Alms Collector replaces the draw it had already enlarged

**Found:** 2026-12-22, card review of SLD 1227 (Alms Collector).

Quantum Riddler (EOE 72) says "As long as you have one or fewer cards in hand, if you would draw one or more cards, you
draw that many cards plus one instead." When its controller has an empty hand and would draw one card while an opponent
controls Alms Collector (SLD 1227), only Quantum Riddler applies at first and makes it a two-card draw. Alms Collector
then applies, so that each of the two players draws one card. CR 614.5 gives a replacement effect only one opportunity
to affect an event or any modified events that may replace it, so Quantum Riddler can't add another card to the
remaining draw. Each player must end up with one card.

DrawService.resolveDrawCards adds Quantum Riddler's card and records the Riddler in appliedReplacements, but then calls
resolveOpponentDrawTwoOrMoreReplacement without passing that set on. That method starts a new resolveDrawCards call for
one card for the drawer with no applied replacements. In addition, findQuantumRiddlerDrawReplacementSources never looks
at the applied replacements. The Riddler is therefore found again and raises the draw to two, while the call skips Alms
Collector, so the Riddler's controller draws two cards.

The likely fix is to pass the applied replacements through resolveOpponentDrawTwoOrMoreReplacement, and through the
choice between several Alms Collectors, to the drawer's remaining draw, and to have
findQuantumRiddlerDrawReplacementSources leave out the ones already applied. The order also needs care: for an
instruction to draw two or more cards both effects apply from the start, so CR 616.1 lets the drawing player choose Alms
Collector first and then add a card with Quantum Riddler, for two cards. The engine always applies Quantum Riddler first
and reaches that total only because of this second application.

The failing test is AlmsCollectorTest, "Quantum Riddler does not apply again to the draw left after Alms Collector
replaces its two-card draw". It was written from reading the code and had not been run when this was reported.

---

## 230. Noncombat damage to a creature from a source with both lifelink and wither or infect doesn't gain its controller any life

**Found:** 2026-12-22, card review of DKA 82 (Alpha Brawl).

Damage dealt by a source with lifelink causes that source's controller to gain that much life, in addition to the
damage's other results (CR 120.3f). The -1/-1 counters that wither or infect damage puts on a creature are only another
result of the same damage (CR 120.3d), so both must happen. Alpha Brawl (DKA 82) makes the targeted creature deal
noncombat damage itself, and its rulings say that lifelink is taken into account. If it targets Flensermite (MBS 41), a
1/1 with infect and lifelink, and that player also controls Hill Giant, the Giant gets one -1/-1 counter and the player
must gain 1 life.

The engine puts the counter on the Giant but gains no life. In DamageSupport.finishPermanentDamage, the
dealsCounterDamage branch places the counters, marks deathtouch, queues the enchanted creature trigger and returns the
damage. The calls to checkPermanentLifelink and checkSpellLifelink come after that branch, on the path for marked damage
only. No later step makes up for it, so every noncombat source that deals counter damage to a creature loses its
lifelink. Combat damage goes through CombatDamageService, which handles lifelink separately, and existing Flensermite
tests cover that path.

The likely fix is to run the same lifelink check in the dealsCounterDamage branch before it returns when the damage is
greater than 0, using checkPermanentLifelink for an explicit damage source and checkSpellLifelink otherwise. The
checkProliferatelink call is skipped by the same early return and should be moved with it.

The failing test is in AlphaBrawlTest: "A target with both infect and lifelink gains its controller life for the damage
it deals". It was not run during the review; the defect was confirmed by reading the code.

---

## 231. A changeling whose creature types were replaced or removed still shares a creature type with every creature

**Found:** 2026-12-22, card review of SCG 110 (Alpha Status).

Alpha Status gives the enchanted creature +2/+2 for each other creature on the battlefield that shares a creature type
with it. Changeling is a characteristic-defining ability that makes the object every creature type (CR 702.73a), and it
applies before the other effects in the type-changing layer (CR 613.3, 613.1d). An effect that then sets the creature's
type replaces all of those types (CR 205.1a), although the creature keeps the changeling ability. If Imagecrafter makes
Woodland Changeling a Goblin, it is only a Goblin and shares no creature type with Aven Farseer, a Bird Soldier.

The layer system gets the types right: LayerSystemService adds every creature type to a changeling's state before layer
4, and a type-setting effect then clears them, so GameQueryService.effectiveCreatureSubtypes returns only Goblin.
PredicateEvaluationService.sharesCreatureType(Permanent, Permanent), which Alpha Status uses during static evaluation,
ignores that result. It asks whether either permanent has the changeling keyword and, if so, returns true whenever the
other has any creature type. The keyword is still there, so Aven Farseer keeps the +2/+2 for the Goblin. The same
applies when a changeling has lost all creature types, for example to Amoeboid Changeling's second ability.

GameQueryService.shareCreatureType(GameData, Permanent, Permanent) and the permanent side of its Permanent and Card
overload make the same keyword check, so other shared-type effects, costs and targeting checks are affected too. Coat of
Arms style boosts go through StaticEffectSupport.sharesCreatureType, which calls the PredicateEvaluationService method.

The likely fix is to compare only the layered creature types when a permanent has a layered state, since that state
already contains every creature type for a changeling, and to use the keyword only for permanents or cards without a
layered state.

The failing test is AlphaStatusTest, "A changeling that became only a Goblin no longer shares a type with a Bird
Soldier". It was written from reading the code and had not been run when this was reported.

---

## 232. "Discard two cards unless you discard an artifact card" ignores card types granted to cards in hand, so Encroaching Mycosynth doesn't let the player stop after one card

**Found:** 2026-12-22, card review of EOE 212 (Alpharael, Dreaming Acolyte).

Alpharael, Dreaming Acolyte (EOE 212) says "draw two cards. Then discard two cards unless you discard an artifact card."
Encroaching Mycosynth makes nonland permanent cards its controller owns that aren't on the battlefield artifacts in
addition to their other types, and Biotransference does the same for creature cards. Such an effect applies at any given
moment to whatever its text indicates (CR 611.3a), so a Crawling Chorus in hand is an artifact card and discarding it
alone is enough.

The engine demands a second discard. CardChoiceHandlerService.handleDiscardCardChosen computes matchesStopCondition for
DiscardEffect.stopAfterDiscardingType with card.hasType(...), which reads only the card's own types. The next pick is
then not declinable. The neighbouring stopAfterDiscardingPredicate branch goes through PredicateEvaluationService, whose
CardTypePredicate case calls GameQueryService.cardHasType and counts the granted types. Thirst for Knowledge, Compulsive
Research and Wrench Mind also use the card type form and share the code path.

The likely fix is to call GameQueryService.cardHasType(card, type, gameData, playerId) there, preferably before the card
is removed from the hand.

The failing test is in AlpharaelDreamingAcolyteTest: "Discarding a creature card that Encroaching Mycosynth makes an
artifact is enough". It was not run during the review; the defect was confirmed by reading the code.

---

## 233. A card Library of Leng puts on the library unrevealed still satisfies "discard two cards unless you discard an artifact card"

**Found:** 2026-12-22, card review of EOE 212 (Alpharael, Dreaming Acolyte).

Alpharael, Dreaming Acolyte (EOE 212) lets its controller discard only one card if that card is an artifact card. CR
701.9c says that if a card is discarded, but an effect causes it to be put into a hidden zone instead of into its
owner's graveyard without being revealed, all values of that card's characteristics are considered to be undefined.
Library of Leng's rulings confirm that the card goes directly to the library and is not revealed. A card discarded that
way is therefore not a discarded artifact card, and the player must discard a second card. Using Library of Leng on an
artifact card is fine when two cards are discarded.

The engine lets the player stop after the one hidden card. CardChoiceHandlerService.handleDiscardCardChosen stages the
pick with the player's answer to the library replacement, then computes matchesStopCondition from the card's real
characteristics without looking at that answer. The next pick becomes declinable, and declining it ends the discard with
only the hidden card discarded. Both the stopAfterDiscardingType and the stopAfterDiscardingPredicate forms are
affected, so Thirst for Knowledge, Compulsive Research and similar cards behave the same way. This is separate from the
documented defect in ConditionEvaluationService about "if you discard a [quality] card this way", because the stop check
does not use that condition.

The likely fix is to treat the stop condition as unmet when the player accepted putting the picked card on top of the
library, that is when discardToLibraryDecision is true.

The failing test is in AlpharaelDreamingAcolyteTest: "An artifact card put unrevealed on the library by Library of Leng
doesn't end the discard". It was not run during the review; the defect was confirmed by reading the code.

---

## 234. A "choose a nonbasic land card name" prompt refuses the name of a land that is the back face of a double-faced card

**Found:** 2026-12-22, card review of M19 128 (Alpine Moon).

Alpine Moon (M19 128) says "As this enchantment enters, choose a nonbasic land card name." CR 201.4d lets a player
choose the name of the back face of a double-faced card, and says that only the back face's characteristics determine
whether a name with certain characteristics can be chosen. Azcanta, the Sunken Ruin, the back face of Search for Azcanta
(XLN 74), is a nonbasic land, so its name is a legal choice.

The engine neither offers nor accepts it. PlayerInputService.nonbasicLandCardNamesOfferedTo combines the names of cards
the chooser can know with CatalogNames.nonbasicLands. CatalogNames.cards builds one entry per printing from the front
face's names and types only, and collectCardNamesKnownTo also reads only the front face of a card that isn't showing its
back. CardNameContinuation.isCardNameAllowed then treats a nonbasic land prompt as limited to the offered names, so
typing the name is rejected as an invalid nonbasic land card name. The name is offered only while a permanent already
shows that back face. LibraryRevealSupport.isCatalogCardNameAllowed does check back faces, but it is not consulted for
this prompt. Prompts with a required card type build their lists from the same catalog entries and are also limited to
the offered names, so they have the same gap.

The likely fix is to add a separate CatalogCard entry for each card's back face in CatalogNames.cards, with the back
face's own names, types and supertypes, and to test the back face as its own candidate in collectCardNamesKnownTo.

The failing test, added from reading the code and not run, is AlpineMoonTest, "The land name of a double-faced card's
back face can be chosen".

---

## 235. A land that loses its abilities to a static effect such as Alpine Moon's still asks its controller to pay life or enter tapped

**Found:** 2026-12-22, card review of M19 128 (Alpine Moon).

Steam Vents (GRN 257) says "As this land enters, you may pay 2 life. If you don't, it enters tapped." CR 614.12 says to
determine which replacement effects apply to an entering permanent by checking its characteristics as it would exist on
the battlefield, including continuous effects that already exist and would apply to it. An official ruling for Alpine
Moon (M19 128) says that an affected land loses an ability that makes it enter tapped, or that applies as it enters,
before that ability applies. A Steam Vents named by an opponent's Alpine Moon must therefore enter untapped with no
payment offered.

BattlefieldPlacementService.applyMayPayLifeOrEntersTapped checks only GameData.losesAllAbilitiesByEffect, which covers
floating effects created by a resolution and not the static abilities of other permanents. The controller is therefore
asked to pay 2 life, and the land becomes tapped if they decline or can't pay. The sibling methods applySelfEnterTapped
and applyConditionalEnterTapped use GameQueryService.hasLostPrintedAbilitiesAsEntering and are correct. The reveal lands
have the same incomplete check in findActiveConditionalRevealEffect, findDirectRevealSubtypeOrEntersTappedEffect and
applyRevealSubtypeOrEntersTapped.

The likely fix is to skip these replacements when hasLostPrintedAbilitiesAsEntering is true before the land is placed,
or when GameQueryService.hasLostPrintedAbilities is true in the methods that run after it is on the battlefield.

The failing test, added from reading the code and not run, is AlpineMoonTest, "A matching Steam Vents enters untapped
without asking its controller to pay life".

---

## 236. A land that loses its abilities as it enters still makes its "as this land enters, choose" choice

**Found:** 2026-12-22, card review of M19 128 (Alpine Moon).

Unclaimed Territory (XLN 258) says "As this land enters, choose a creature type." This is a replacement effect (CR
614.1c), and CR 614.12 says to determine which such effects apply by checking the permanent as it would exist on the
battlefield, including continuous effects that already exist and would apply to it. An official ruling for Alpine Moon
(M19 128) says that an affected land loses abilities that apply "as" it enters before they apply. An Unclaimed Territory
named by an opponent's Alpine Moon must therefore enter with no choice made.

EtbTriggerService.processLandETBEffects looks for mode, color, creature type, basic land type and spellbook draft
choices in the card's getStaticEffects() and never checks whether the land has lost its printed abilities. The
controller is asked for a creature type and the answer is stored on the permanent, where it would become usable if
Alpine Moon left the battlefield. Entry 224 describes the similar missing check for creatures in StackResolutionService
and AsEntersInteractionService, but this land method is separate code and that fix would not cover it.

The likely fix is to skip all of these choices in processLandETBEffects when GameQueryService.hasLostPrintedAbilities is
true for the entering permanent, and go straight on to its enters triggers. EtbTriggerService.processCreatureETBEffects
already does this for its creature type choice.

The failing test, added from reading the code and not run, is AlpineMoonTest, "A matching Unclaimed Territory enters
without a creature type choice".

---

## 237. A creature that gains first strike during the first combat damage step deals no combat damage in the second one

**Found:** 2026-12-22, card review of M15 128 (Altac Bloodseeker).

CR 510.4 says the creatures that assign combat damage in the second combat damage step are the remaining attackers and
blockers that had neither first strike nor double strike as the first combat damage step began, plus those that
currently have double strike. CR 702.7c adds that giving first strike to a creature after the first step's damage
doesn't preclude it from assigning combat damage in the second step, and that removing first strike from a creature that
already dealt damage doesn't let it assign damage again. Altac Bloodseeker's ruling of 2014-07-18 describes this case:
if it gains first strike during the first combat damage step, it assigns its combat damage in the second.

The engine looks only at current keywords. In CombatDamageService, CombatantStats.participatesInDamagePhase answers the
REGULAR phase with double strike or no first strike, from a snapshot taken by snapshotCombatant as the second step's
damage is resolved. When an opposing creature dies to first-strike damage and Altac Bloodseeker's trigger resolves, the
attacking Bloodseeker has first strike in that snapshot and is skipped, so it deals no combat damage in that combat. By
the same check, a creature that dealt first-strike damage and then lost first strike would assign damage a second time.
The method collectManualAssignments repeats the same keyword test for attackers and for blockers.

The likely fix is to record which attackers and blockers had first strike or double strike as the first-strike step
began, in the way creaturesInFirstestStrikeDamageStepThisCombat already does for firstest strike. In the regular step, a
creature should then take part if it has double strike now or isn't in that recorded set. Both participatesInDamagePhase
and collectManualAssignments need the change, and the set must be copied with GameData and cleared with the rest of the
combat state.

The failing test is AltacBloodseekerTest, "Gaining first strike during the first combat damage step still lets it deal
damage in the second".

---

## 238. A becomes-the-target ability triggers twice when one activated or triggered ability targets the same permanent twice

**Found:** 2026-12-22, card review of DSK 166 (Altanak, the Thrice-Called).

Altanak, the Thrice-Called (DSK 166) says "Whenever Altanak becomes the target of a spell or ability an opponent
controls, draw a card." Its official ruling says that if a spell or ability targets Altanak more than once, this ability
still triggers only once. One ability can do that when it uses the word "target" in more than one place, because the
same object can be chosen once for each instance (CR 115.3). Rimehorn Aurochs's "Target creature blocks target creature
this turn if able" is an example, and the engine allows the same creature for both of its targets.

The engine triggers Altanak's ability twice in that case, so its controller draws two cards.
TargetTriggers.collectBecomesTargetOfAbilityTriggers collects the ability's targetId and targetIds into a list and loops
over that list as it is, so a permanent listed twice is handled twice. The spell counterpart,
collectBecomesTargetOfSpellTriggers, loops over a LinkedHashSet of the same ids and triggers once. In the ability path
only the player collectors and the collector for "you or a permanent you control" are guarded against repeats. The
collectors for the targeted permanent's own abilities, including ward and other "counter it unless" abilities, for
abilities that watch creatures or permanents a player controls, and for attached permanents all run once per repeated
id.

The likely fix is to loop over a LinkedHashSet of the target ids in collectBecomesTargetOfAbilityTriggers, as the spell
method does.

The failing test is in AltanakTheThriceCalledTest: "Draws only one card when one opponent's ability targets Altanak
twice". It has not been run yet.

---

## 240. Aluren's flash permission lets a creature spell be cast at instant speed while its mana cost or another alternative cost is paid

**Found:** 2026-12-22, card review of TMP 213 (Aluren).

Aluren says "Any player may cast creature spells with mana value 3 or less without paying their mana costs and as though
they had flash." This is one permission. Its ruling says a player can't cast a creature as though it had flash via
Aluren and still pay the mana cost, and another says Aluren can't be used when casting a creature by another alternate
means such as morph. Casting a spell without paying its mana cost is an alternative cost (CR 118.9), and only one
alternative cost can be applied to a spell (CR 118.9a). A player who pays the mana cost or a different alternative cost
is therefore not using Aluren's permission and needs normal timing.

The engine models the permission with two static effects, an AlternativeCostForSpellsEffect and a
GrantFlashToCardTypeEffect whose alternativeCostOnly flag is true. CastingPermissionService.hasFlashGrantForCard honours
that flag only when includeAlternativeCostFlash is false, and only canCastFaceDownWithTiming, the morph route, passes
false. Every other timing check, including CastLegality.check and SpellCastingService.canCastWithTimingFromSource,
passes true and never looks at the cost the cast pays. With Aluren on the battlefield, a player can name the mana cost
of Canyon Wildcat during the declare attackers step, pay {1}{R} and cast it. Krakilin can be cast then with X equal to 1
for {1}{G}{G}: the free cast is taken only when X is 0, so the mana cost is paid but the flash permission still applies.
A creature cast for its own alternative cost, such as evoke, goes through the same timing check. This was found by
reading the code; the tests have not been run.

The likely fix is to have the timing checks of an actual cast count an alternativeCostOnly grant only when the cast
takes that source's free cast: no announced mana cost, no other alternative cost chosen and X equal to 0. The
availability checks, which run before a cost is announced, can stay permissive as they are now, and the cast's cost
question should not offer the mana cost when the free cast is the only source of the timing.

The failing tests are in AlurenTest: "Aluren's flash permission can't be used while paying the creature's mana cost" and
"An X creature can't be cast during combat with a nonzero X paid for with mana".

---

## 241. Craft doesn't accept a graveyard card that is a creature card only because of an effect that applies outside the battlefield, such as Grist

**Found:** 2026-12-22, card review of LCC 10 (Altar of the Wretched // Wretched Bonemass).

Altar of the Wretched (LCC 10) has "Craft with one or more creatures {2}{B}{B}". CR 702.167b says that a material
described by a card type without the word "card" refers to either a permanent of that type or a card in a graveyard of
that type. Grist, the Hunger Tide is a 1/1 Insect creature in addition to its other types as long as it isn't on the
battlefield, and its rulings confirm that anything affecting a creature card in another zone can affect it. Grist in the
graveyard is therefore a legal material, and Wretched Bonemass crafted with it alone is 1/1.

The engine doesn't offer Grist, and refuses the activation when it is the only possible material.
CraftMaterialCostHandler.matches(GameData, Card, CraftMaterialCost), which builds the candidates and validates the
chosen graveyard cards, checks the required type with card.hasType. That reads only the card's own type line and ignores
BecomeCreatureOutsideBattlefieldEffect, card types granted to graveyard cards by other permanents and perpetual card
types. The shared-card-type check in the same class already uses GameQueryService.cardHasType. This is the same kind of
mistake as entry 156, but in a different class and for a different mechanic.

The likely fix is to use gameQueryService.cardHasType with the game data and the graveyard's owner for the required type
in that method, and for its nonland check as well. The payer then has to be passed in from candidates and validate.

The failing test is in AltarOfTheWretchedTest: "Grist in the graveyard is a creature card that can be used to craft". It
was not run during the review; the defect was confirmed by reading the code.

---

## 242. A craft ability still returns its card to the battlefield after the card left exile and was exiled again

**Found:** 2026-12-22, card review of LCC 10 (Altar of the Wretched // Wretched Bonemass).

Craft exiles the permanent as a cost and then returns that card to the battlefield transformed (CR 702.167a). The
ability can find the card its own cost moved to exile (CR 400.7j), but an object that moves from one zone to another
becomes a new object with no relation to its previous existence (CR 400.7). If Altar of the Wretched (LCC 10) is put
into its owner's graveyard with Pull from Eternity while the craft ability is on the stack, and is then exiled with
Coffin Purge, the ability must leave it in exile.

The engine returns it as Wretched Bonemass. ReturnSourceFromExileTransformedEffectHandler.resolve passes only the card's
id to ExileAndReturnTransformedService.returnTransformedFromExile, which calls GameData.findExiledCard. That matches any
stay in exile, and nothing compares the stay with the one the cost created. Every craft card goes through this path.
Entries 184, 188 and 191 describe the same kind of mistake for other abilities that go through different code.

The likely fix is to record the card's exile entry version (GameData.exileEntryVersionsOf) on the stack entry with
StackEntry.setSourceExileEntryVersion once the craft ability's costs are paid. AbilityStackEntryFactory already does
this for abilities that exile their own card from a graveyard. The handler should then do nothing when the current
version is different.

The failing test is in AltarOfTheWretchedTest: "Craft doesn't return the Altar after it left exile and was exiled
again". It was not run during the review; the defect was confirmed by reading the code.

---

## 243. A permanent returned by craft isn't treated as entering from exile, so Don't Blink and Bad Wolf Bay don't affect it

**Found:** 2026-12-22, card review of LCC 10 (Altar of the Wretched // Wretched Bonemass).

A craft ability returns the exiled card to the battlefield (CR 702.167a), so the crafted permanent enters from exile.
Don't Blink (WHO 40) says "Until end of turn, if one or more creatures would enter from exile or after being cast from
exile, their owners shuffle them into their libraries instead." This is a replacement effect (CR 614.1a), and the
permanent is judged as it would exist on the battlefield (CR 614.12). Wretched Bonemass would enter as a creature, so if
Don't Blink resolves while the craft ability of Altar of the Wretched (LCC 10) is on the stack, the card must be
shuffled into its owner's library.

The engine puts Wretched Bonemass onto the battlefield. ExileAndReturnTransformedService.returnTransformedFromExile
creates the new Permanent without calling setEnteredFromExile(true) and without setting its entered-from zone.
BattlefieldPlacementService.applyShuffleCreatureEnteringFromExile reads exactly those two values, finds neither, and
doesn't apply. BattlefieldPlacementService.keepCardThatCantEnterFromExile reads the same values, so Bad Wolf Bay's
"cards can't enter from exile this turn" doesn't stop crafted permanents either. Every craft card is affected. The
exile-and-return method in the same class does set the flag.

The likely fix is to call newPerm.setEnteredFromExile(true) in returnTransformedFromExile when the permanent is created,
before the optional card type choice, so that both ways of completing the return have it.

The failing test is in AltarOfTheWretchedTest: "Don't Blink shuffles the crafted Bonemass into its owner's library as it
would enter from exile". It was not run during the review; the defect was confirmed by reading the code.

---

## 247. A creature spell that enters as a copy loses its cast information, so copied "if you cast it" enters abilities don't trigger

**Found:** 2026-12-22, card review of INR 228 (Altered Ego).

Altered Ego (INR 228) and other Clone-like creatures enter as a copy of another creature, and the copied enters
abilities can trigger (CR 707.5). An ability of a permanent can reference information about the spell that became that
permanent as it resolved (CR 400.7d). When a player casts Altered Ego and copies Iridescent Tiger (TDM 109), "When this
creature enters, if you cast it, add {W}{U}{B}{R}{G}" must trigger, because that player cast the spell that became the
permanent.

Instead the ability never triggers. StackResolutionService.resolveCreatureSpell calls
CloneService.prepareCloneReplacementEffect and returns before it reaches createEnteringPermanent, the only place that
copies the cast information from the stack entry to the permanent. When the choice is answered,
CloneService.completeCloneEntry creates the permanent with new Permanent(physicalCard) and places it with only the X
value. Permanent.isCast() stays false and the cast controller stays null, so ConditionEvaluationService evaluates
WasCast as false and the intervening if fails. The zone the spell was cast from, the mana spent on it and the entry
counters, keywords and abilities granted to the spell are dropped for the same reason. This also happens when the player
declines to copy.

The likely fix is to build the entering permanent with createEnteringPermanent before the copy choice is offered and
hand it to the clone operation as its prepared permanent, together with the resolving stack entry, so that
completeCloneEntry places that permanent with the spell's cast context. The other permanent spell paths in
StackResolutionService that call prepareCloneReplacementEffect should be checked at the same time. X in the copied
abilities must keep its current handling.

The failing test is in AlteredEgoTest: "A copied enters ability that asks whether you cast it triggers, because you cast
Altered Ego". It was not run during the review; the defect was confirmed by reading the code.

---

## 248. A creature spell with an enter-as-a-copy ability is still offered the copy when an effect such as Humility has removed its abilities

**Found:** 2026-12-22, card review of INR 228 (Altered Ego).

Altered Ego (INR 228) says "You may have this creature enter as a copy of any creature on the battlefield, except it
enters with X additional +1/+1 counters on it." This is a replacement effect (CR 614.1c). CR 614.12 says to determine
which such effects apply by checking the characteristics of the permanent as it would exist on the battlefield,
including continuous effects that already exist and would apply to it. With Humility on the battlefield Altered Ego
would have no abilities there, so it must enter as itself, a 1/1 without counters, and no choice is offered. The same
applies to Clone and similar creatures.

The engine offers the copy anyway when the creature is cast. StackResolutionService.resolveCreatureSpell calls
CloneService.prepareCloneReplacementEffect, which looks for a CopyPermanentOnEnterEffect among the card's static effects
and never checks whether the entering permanent has lost its printed abilities. If the player accepts, the creature
becomes a copy and gets the X counters. CloneService.beginEntryCopyChoice, used for permanents put onto the battlefield
by an effect, does check GameQueryService.hasLostPrintedAbilitiesAsEntering and is correct.

The likely fix is to make the same hasLostPrintedAbilitiesAsEntering check in the cast path before the choice is
prepared, using the player the creature will enter under. The other direct callers of prepareCloneReplacementEffect, and
the repeated call in completeCloneEntry for a copy that gained another copy ability, need the same check. The spell must
then continue through normal resolution and enter as itself.

The failing test is in AlteredEgoTest: "Cast while Humility removes its abilities, it enters as itself without a copy
choice or counters". It was not run during the review; the defect was confirmed by reading the code.

---

## 250. A permanent that left the battlefield explores for the ability's controller instead of the player who last controlled it

**Found:** 2026-12-22, card review of LCI 221 (Amalia Benavides Aguirre).

CR 701.44c says that if a permanent is no longer on the battlefield as an effect instructs it to explore, its last known
information is used to determine which object explored and who controlled it. So if an opponent gains control of Amalia
Benavides Aguirre while her life-gain trigger is on the stack and she then dies, that opponent reveals the top card of
their library, and puts it into their hand if it is a land.

ExploreEffectHandler.resolve looks up the exploring permanent on the battlefield and, when it is gone, uses
entry.getControllerId(), the controller of the ability. That is the wrong player whenever control changed before the
permanent left. The same player is used for the library that is revealed, for the choice to put a nonland card into the
graveyard and for ActionEvents.explored, so abilities that trigger on exploring also see the wrong controller. Cards
that use ExploreEffect on their own source share the fallback. Entry 16 describes the equivalent defect for connive,
which is in a different handler and needs its own change.

The likely fix is to read the last controller of the departed permanent before falling back to the ability's controller.
PermanentRemovalService records removed controllers for target and triggering permanents, but not for the source of an
ability, so the record that entry 16 asks for would serve both handlers.

The failing test is in AmaliaBenavidesAguirreTest: "The player who last controlled Amalia explores when she was stolen
and died before the trigger resolves".

---

## 252. A copy of a modal spell whose only chosen mode targets a spell can't be given a new target

**Found:** 2026-12-22, card review of SPM 25 (Amazing Acrobatics).

Amazing Acrobatics (SPM 25) says "Choose one or both — Counter target spell; Tap one or two target creatures." When
Twincast (SOK 60) copies it with only the counter mode chosen, the copy's controller may choose new targets for the
copy, and any other spell on the stack is a legal new target (CR 707.10c).

The engine asks whether to choose a new target, but on a yes it reports that no valid targets are available and the copy
keeps its original target. MayCopyHandlerService.handleCopySpellRetargetChoice decides whether the copy targets a spell
with EffectResolution.needsSpellTarget(copiedCard), which reads the card's own spell effects. For a modal spell these
still hold the unresolved ChooseOneEffect, whose target spec is NONE, so the check is false. The next branch reads the
stack entry's unwrapped effects, but EffectResolution.needsTarget doesn't count spell targets, so the list of valid
targets stays empty. Every modal spell cast with a single target, a spell on the stack, takes this path.

The likely fix is to call needsSpellTarget with copyEntry.getEffectsToResolve(), as the branch for other targets already
does, and to use the chosen mode's stack target filter. MayCopyHandlerService.handleRedirectRetargetChoice makes the
same check on the card in its path for effects that must change all targets or choose them anew, and should be corrected
with it.

The failing test is AmazingAcrobaticsTest, "A copy with only the counter mode can choose a different spell to counter".
It has not been run yet; the defect was found by reading the code.

---

## 253. Choosing new targets for a spell that targets both a spell and a permanent offers only spells for the permanent target

**Found:** 2026-12-22, card review of SPM 25 (Amazing Acrobatics).

Amazing Acrobatics (SPM 25) cast with both modes targets a spell and one or two creatures. When Twincast (SOK 60) copies
it, the copy's controller may leave the spell target unchanged and choose another creature to tap. A new target must be
legal for the target it replaces (CR 707.10c, 115.7d), so only creatures may be offered for the creature targets.

The engine offers spells on the stack for the creature target and refuses creatures. SpellCastingService builds the
stack entry of such a spell with the spell as targetId, the permanents in targetIds and the target zone STACK for the
whole entry. PsychicBattleSupport.collectCandidates reads that one zone and gathers only stack objects for every target
position. PsychicBattleSupport.usesTargetGroups is false because targetId is set, so isLegalReplacement judges each
position by the STACK zone too, with the card's first target filter, which is null for the counter mode. A spell
therefore passes as a new target for the creature position. If it is chosen, that part of the copy does nothing. The
same code handles new targets for the original spell, and other spells that target both a spell and a permanent, such as
Lost in the Mist, are stored the same way.

The likely fix is to judge each position by its own target group when the primary target is stored separately: stack
objects for the group bound to the spell-targeting effect, and permanents or players checked against the group's own
filter for the others. collectCandidates should gather candidates of both kinds for such an entry.

The failing test is AmazingAcrobaticsTest, "A copy with both modes can keep its spell target and choose a different
creature to tap". It has not been run yet; the defect was found by reading the code.

---

## 254. A permanent that left the battlefield endures for the ability's controller instead of the player who last controlled it

**Found:** 2026-12-22, card review of YTDM 15 (Amber-Plate Ainok).

Amber-Plate Ainok (YTDM 15) has "At the beginning of your second main phase, if this creature is tapped, it endures 1."
CR 701.63a says that the enduring permanent's controller creates the Spirit token unless they put the counters on that
permanent. If the permanent is no longer on the battlefield, its last known information is used (CR 608.2h), which
includes who controlled it. So if an opponent gains control of the Ainok while the trigger is on the stack and it then
dies while tapped, that opponent creates the 1/1 Spirit.

EndureEffectHandler.resolve looks for the enduring permanent on the battlefield. When it is gone, the handler inserts a
plain CreateTokenEffect after the current effect, and that effect creates the token for the controller of the stack
entry. That is the wrong player whenever control changed before the permanent left. The branch for a permanent still on
the battlefield correctly uses its current controller. Every card using EndureEffect shares the fallback, for its source
as well as for a triggering permanent. Entries 16 and 250 describe the equivalent defects for connive and explore, which
are in different handlers and need their own changes.

The likely fix is to find the departed permanent's last controller and create the token with spirit.forController for
that player, falling back to the ability's controller only when no departure was recorded. PermanentRemovalService
already stores that player in GameData.departedPermanentControllerIds, and SubjectResolutionService already reads it for
a permanent that left before the entry resolved.

The failing test is AmberPlateAinokTest, "The player who last controlled Amber-Plate Ainok creates the Spirit when it
was stolen and died before the trigger resolves".

---

## 255. A creature equipped by an artifact that became an Equipment through an effect, such as Bludgeon Brawl's, is not treated as modified

**Found:** 2026-12-22, card review of NEO 133 (Ambitious Assault).

Ambitious Assault (NEO 133) says "If you control a modified creature, draw a card." A permanent is modified if it has
one or more counters on it, if it is equipped, or if it is enchanted by an Aura controlled by its controller (CR 700.9).
The creature an Equipment is attached to is the equipped creature (CR 301.5a), and effects that change an object's
subtypes apply in layer 4 (CR 613.1d), so an artifact that Bludgeon Brawl makes an Equipment, or a Blood token that
Arterial Alchemy makes one, modifies the creature it is attached to.

GameQueryService.isModified looks for Equipment through hasAttachedPermanent and attachedPermanentMatches, which test
attached.getCard().getSubtypes().contains(subtype). That reads only the subtypes on the card and misses a granted
Equipment subtype, so the creature is not modified and Ambitious Assault draws nothing. GameQueryService.isEquipped, in
the same class, uses hasEffectiveSubtype and does recognize such an Equipment. Every card that uses
PermanentIsModifiedPredicate is affected, for example Akki Ember-Keeper, Kodama of the West Tree and Thundering Raiju.

The likely fix is to have isModified judge attached permanents on the battlefield by their effective subtype, as
isEquipped does, while still using last known information for the permanents in simultaneousDyingPermanents.

The failing test is AmbitiousAssaultTest, "Draws if your creature is equipped by an artifact that Bludgeon Brawl made an
Equipment".

---

## 256. A permanent that enters with counters based on a graveyard misses cards that leave that graveyard for the battlefield at the same time

**Found:** 2026-12-22, card review of HBG 198 (Ambitious Dragonborn).

Ambitious Dragonborn (HBG 198) says "This creature enters with X +1/+1 counters on it, where X is the greatest power
among creatures you control and creature cards in your graveyard." This is a replacement effect (CR 614.1c), so X is
determined before the permanent is on the battlefield, while the cards moving in the same event are still in the
graveyard. The official rulings for Golgari Grave-Troll (RAV 167) and Unbreathing Horde (ISD 121) confirm this for the
entering card itself: each counts itself when it enters from a graveyard. The same reasoning applies to the other cards
returning in that event. If Rise of the Dark Realms returns Hill Giant and Ambitious Dragonborn from your graveyard
together, Hill Giant's power of 3 must be counted.

BattlefieldEntryBatchSupport.placeCards handles the batch one card at a time. It calls removeFromOrigin for a card,
places it, and only then moves on to the next. When a later card is placed, BattlefieldPlacementService.place hides the
earlier ones from the battlefield with hideSimultaneouslyEntered, which is correct, but nothing puts them back into the
graveyard for the evaluation. AmountEvaluationService.greatestPowerAmongCardsInGraveyard therefore sees neither the
permanent nor the card. Cards placed after Ambitious Dragonborn are still in the graveyard and are counted, so the
result depends on the order of the graveyard. With nothing else to count, Ambitious Dragonborn enters with no counters
and dies.

The cause is shared by every enters-with-counters amount that reads a graveyard, including the CardsInGraveyard amounts
of Golgari Grave-Troll and Unbreathing Horde. BattlefieldPlacementService.enteredFromGraveyardSelfCount adds back only
the entering card itself, and only for CardsInGraveyard terms, alone or inside a Sum. It doesn't look at the other cards
of the batch or at a greatest-power amount.

The likely fix is to evaluate the entry replacements of the whole batch against the graveyards as they were before any
of its cards moved. For example, placeCards could keep a snapshot of the graveyards, and the amount evaluation could
read it while a batch member is being placed. That would also cover the entering card itself and could replace
enteredFromGraveyardSelfCount.

The failing test, added from reading the code and not run, is AmbitiousDragonbornTest, "Counts a creature card that
leaves your graveyard for the battlefield at the same time".

---

## 258. Aminatou, the Fateshifter's -6 moves permanents to their new controllers one after another, so a watcher that moves first misses the other control changes

**Found:** 2026-12-22, card review of SLD 1421 (Aminatou, the Fateshifter).

Aminatou, the Fateshifter (SLD 1421) says "Choose left or right. Each player gains control of all nonland permanents
other than Aminatou controlled by the next player in the chosen direction." An action taken on multiple objects is in
most cases processed simultaneously (CR 608.2f), and the official ruling for this ability says each player takes control
of their new permanents at the same time. Abilities that trigger when a player's opponent gains control of an object
from that player look back in time (CR 603.10d). If Aminatou's controller also controls Zidane, Tantalus Thief and
another creature, both go to the opponent in one event, so Zidane's "Whenever an opponent gains control of a permanent
from you, you create a Treasure token" must trigger twice for Aminatou's controller.

The engine creates only one Treasure when Zidane comes before the other creature on the battlefield.
GainControlOfNextPlayerNonlandPermanentsEffectHandler.resolve collects all the changes first, but then calls
CreatureControlService.applyControlEffect for each one in turn, and each call recomputes control and moves its permanent
at once. ControlChangeTriggers.opponentGains reads the watchers from the previous controller's battlefield, so once
Zidane has moved it no longer sees the next permanent change control. This is the same pattern as entry 206, but in a
different handler, so fixing EachPlayerGainsControlOfOwnedPermanentsMatchingEffectHandler does not fix it.

The likely fix is to replace the handler's private ControlChange record with CreatureControlService.ControlGrant and
make a single call to the CreatureControlService.applyControlEffects overload that takes a list of grants. That method
stamps every control effect first, and recomputeControls then reports all the changes before any permanent moves.

The failing test is AminatouTheFateshifterTest, "-6 changes control of all the permanents simultaneously, so a departing
Zidane sees the other creature leave". It was not run during the review; the defect was confirmed by reading the code.

---

## 259. A player who puts several cards discarded by one effect on top of their library with Library of Leng can't choose their order

**Found:** 2026-12-22, card review of DRK 20 (Amnesia).

Amnesia (DRK 20) says "Target player reveals their hand and discards all nonland cards." If that player controls Library
of Leng, they may put each discarded card on top of their library instead of into their graveyard. CR 401.4 says that if
an effect puts two or more cards in a specific position in a library at the same time, the owner of those cards may
arrange them in any order. Library of Leng's 2004-10-04 ruling says the same: "You get to decide the order the cards are
placed on the library if more than one goes there."

The engine never offers that choice. PlayerInteractionSupport.discardCards calls discardOrAskReplacement for each card
in hand order, which queues one PendingMayAbility per card. PlayerInputService.processNextMayAbility always asks the
first queued question, and each answer goes to CardChoiceHandlerService.completeDiscardToLibraryChoice, which moves that
card at once. GraveyardService.discardCardFor puts it at index 0 of the library. The last nonland card in hand order
that the player accepts is therefore always on top, and the player can't change that.
PlayerInteractionSupport.resolveRandomDiscardCards uses the same path, so random discards of several cards have the same
problem.

The likely fix is to collect the answers for all cards of the discard first and then discard the cards together as one
event. When two or more of them go on top of the library, their owner should then be asked for the order with a
LibraryReorder interaction, without revealing that order to the other players. This would also stop the cards from being
discarded one after another as each question is answered.

The failing test is AmnesiaTest, "A player putting several discarded cards on top with Library of Leng chooses their
order". It was not run during the review; the defect was confirmed by reading the code.

---

## 260. A Room card given miracle by Aminatou, Veil Piercer can have either door cast for the first door's mana cost reduced by {4}

**Found:** 2026-12-22, card review of DSC 1 (Aminatou, Veil Piercer).

Aminatou, Veil Piercer (DSC 1) says each enchantment card in your hand has miracle, with a miracle cost equal to its
mana cost reduced by {4}. A Room is an enchantment card, and in every zone except the stack the mana cost of a split
card is the combined mana costs of its two halves (CR 709.4b). A generic reduction affects only the generic part of a
cost (CR 118.7a). Roaring Furnace // Steaming Sauna has the combined mana cost {4}{R}{U}{U}, so its miracle cost in hand
is {R}{U}{U}. No official ruling covers Aminatou with Rooms, but even if only the door being cast were considered,
Steaming Sauna would cost {U}{U}.

The engine charges {R} for either door. FaceOracleMapper.toOracleData strips everything after the first half from the
mana cost, and toSplitCardOracleData keeps that value for the whole card.
GrantMiracleReducedByManaCostEffect.miracleCostFor then reads it through GameData.baseManaCostOf and reduces only
{1}{R}. MayCastHandlerService.castMiracleThroughSession passes the result as one fixed price for the cast, whichever
door is chosen, so Steaming Sauna is cast without blue mana. Every Room is affected.

The likely fix is for GrantMiracleReducedByManaCostEffect to compute both the cost and the X reduction of a split card
from the combined mana costs of its splitHalves, instead of from the stored front-half cost.

The failing test is in AminatouVeilPiercerTest: "A Room's second door can't be cast for the first door's mana cost
reduced by four".

---

## 261. A drawn card granted miracle by two different permanents gets only the first permanent's miracle ability

**Found:** 2026-12-22, card review of DSC 1 (Aminatou, Veil Piercer).

Aminatou, Veil Piercer (DSC 1) gives each enchantment card in your hand miracle for its mana cost reduced by {4}, and
Molecule Man (MSC 9) gives nonland cards in your hand miracle {0}. An enchantment card drawn while you control both has
two miracle abilities with different costs. Each instance of an ability functions independently (CR 113.2c), and each
lets the player reveal the card and cast it for that ability's cost (CR 702.94a), so the player may use the {0} one.

The engine offers only one of them. GameQueryService.findGrantedMiracleCost walks the drawing player's battlefield and
returns the cost of the first MiracleGrantingEffect whose filter matches the card. DrawService.checkMiracleReveal offers
that single granted cost beside the card's native miracle. If Aminatou entered first, Form of the Dragon is offered only
for {R}{R}{R} and Molecule Man's {0} is never offered. findGrantedMiracleXReduction has the same first-match limit.

The likely fix is for the query to return every matching grant, each with its own cost and X reduction, and for
checkMiracleReveal to offer a separate reveal for each distinct one, as it already does for a native and a granted
miracle.

The failing test is in AminatouVeilPiercerTest: "An enchantment also granted miracle {0} by Molecule Man can be cast for
{0}".

---

## 262. A changeling that lost or replaced its creature types still counts as every creature type for protection, party and other type checks outside the shared-type comparison

**Found:** 2026-12-22, card review of LRW 51 (Amoeboid Changeling).

Amoeboid Changeling (LRW 51) says "{T}: Target creature loses all creature types until end of turn." Changeling is a
characteristic-defining ability that makes the object every creature type (CR 702.73a), and it applies before the other
effects in the type-changing layer (CR 613.3, 613.1d). A changeling that then loses all creature types has none,
although it keeps the changeling ability. Protection from a subtype applies to sources that are permanents with that
subtype (CR 702.16a), and only creatures with the stated quality are stopped from blocking (CR 702.16f). So a Woodland
Changeling without creature types can block Warren-Scourge Elf, which has protection from Goblins.

The engine refuses the block. LayerSystemService removes the types correctly, and GameQueryService.getEffectiveSubtypes
returns no Goblin. The Permanent overload of GameQueryService.hasProtectionFromSourceSubtypes then also checks
hasKeyword(gameData, source, Keyword.CHANGELING) and returns true for any protected creature type. BlockLegalityService
reaches it through hasProtectionFromSource and denies the block. The same method also serves the other protection checks
against a source permanent, such as damage. The result is equally wrong when an effect such as Imagecrafter's replaces
the changeling's types with a single other type.

The same extra keyword check follows the layered types in other methods, found by reading the code:
AmountEvaluationService.partySize, greatestCreatureTypeCountAmongControlled and creatureTypeCount,
GameQueryService.countControlledSubtypePermanents and controlsCreaturesSharingCreatureType,
ConditionEvaluationService.countAttackingCreaturesOfSubtype, CombatAttackService.snapshotDeclaredAttacker,
DamageRecords.snapshotCard and CrewCostHandler.creatureTypes. CombatBlockService.combatant also records the keyword
beside the effective subtypes. Entry 231 describes the related mistake in the methods that compare two objects for a
shared creature type. Its fix is limited to those methods and would not correct these.

The likely fix is to drop the keyword check wherever the permanent's layered types are available, since the layered
state already holds every creature type for a changeling, and to keep it only for cards and permanents without a layered
state. It would be sensible to fix this together with entry 231.

The failing test is AmoeboidChangelingTest, "A changeling that lost all creature types can block a creature with
protection from Goblins". It was written from reading the code and had not been run when this was reported.

---

## 263. An Equipment or Aura that makes only the attached creature every creature type also gives every creature type to its controller's creature cards outside the battlefield

**Found:** 2026-12-22, card review of MH1 219 (Amorphous Axe).

Amorphous Axe says "Equipped creature gets +3/+0 and is every creature type." The equipped creature is the creature the
Equipment is attached to (CR 301.5a), so the effect must not change creature cards in a hand, library, graveyard or
exile, or creature spells. With the Axe on the battlefield, a Mother Bear card in its controller's library is still only
a Bear, and Goblin Matron can't find it.

GameQueryService.computeGrantedSubtypesForOwnedCreatureCard(GameData, UUID, Card) handles
GrantAllCreatureTypesToOwnCreaturesEffect as an all-zone grant. It skips the effect only when its subject is
PermanentSubject.Source or when it has a filter. Amorphous Axe uses Subjects.attachedCreature() with no filter, so the
method adds every creature type to each creature card of the Axe's controller, even while the Axe is unattached.
GameQueryService.cardHasSubtype and getCardSubtypes read that result, so library searches, graveyard targets and other
card predicates accept the wrong cards, and GameViewProjectionFactory shows the extra types to the players. The layer
system applies the effect correctly on the battlefield.

Runed Stalactite, Stalactite Dagger and Arachnoform use the same effect with the same subject and have the same problem.
The all-zone branch is meant for Maskwood Nexus, whose text does cover creature cards its controller owns that aren't on
the battlefield.

The likely fix is to apply that branch only to a grant that explicitly reaches outside the battlefield, for example by
the subject Maskwood Nexus uses or by a separate reach on the effect like the one GrantSubtypeEffect has, and to make
the first loop that collects granting permanents use the same check.

The failing test is AmorphousAxeTest, "Creature cards in the library don't become every creature type while the Axe is
on the battlefield". It was written from reading the code and had not been run when this was reported.

---

## 264. Aminatou's Augury doesn't let its controller cast the Adventure of an exiled land card

**Found:** 2026-12-22, card review of CMM 73 (Aminatou's Augury).

Aminatou's Augury (CMM 73) says "Until end of turn, for each nonland card type, you may cast a spell of that type from
among the exiled cards without paying its mana cost." A land card with an Adventure, such as Zanarkand, Ancient
Metropolis // Lasting Fayth, can't be cast as the land, but it can be cast as its Adventure, which is a sorcery spell:
when casting an adventurer card as an Adventure, only the alternative characteristics are evaluated to see if it can be
cast (CR 716.3a, 601.3e). Zanarkand's official rulings also say that effects letting a player cast a spell without
paying its mana cost may be applied to the Adventure.

AminatousAuguryChoiceInteractionHandler.begin grants the exile play permission only to cards for which
card.hasType(CardType.LAND) is false, which looks only at the card's normal characteristics. If the land isn't put onto
the battlefield, it stays in exile with no permission, and casting Lasting Fayth is refused with "No permission to play
this exiled card". The Abstract Performance, Aetherflux Conduit and Airbending Lesson entries describe the same kind of
gap in other classes; this handler is a separate place to fix.

The likely fix is to use CastingPermissionService.castPermissionReaches in place of the land check, and to put
CastingPermissionService.castOnlySpellFilter on the granted permission, so that the Adventure may be cast but the land
still can't be played from exile. The one-spell-per-type check already judges the face being cast.

The failing test is AminatousAuguryTest, "A land card with an Adventure can be cast as its Adventure for the sorcery
type (CR 716.3a)". It has not been run yet; the defect was found by reading the code.

---

## 265. An exiled card that may only be cast without paying its mana cost can be cast for its evoke cost or its mana cost instead

**Found:** 2026-12-22, card review of CMM 73 (Aminatou's Augury).

Aminatou's Augury (CMM 73) lets its controller cast the exiled cards only "without paying its mana cost". That is an
alternative cost (CR 118.9), and only one alternative cost can be applied to a spell (CR 118.9a). The card's official
ruling says that a card cast this way can't be cast for any alternative costs, such as evoke costs. The player has no
permission to cast the card for its mana cost either, so a spell with {X} in its mana cost must have X equal to 0 (CR
107.3b).

SpellCastingService.checkExileCast accepts the direct exile play permission whichever cost the cast names. When the cast
names another alternative cost, or names the mana cost, the local variable freePlay is simply false, and nothing then
checks that the permission allows a cast that isn't free. ExilePlayPermissionEffect.withoutPayingManaCost is therefore
treated as an optional extra on a general permission. With Augury's permission on Mulldrifter, a player can name its
printed evoke cost and cast it from exile for {2}{U}. By naming the mana cost, a player can cast an X spell with X
greater than 0. Other cards that grant their free cast through the same permission flag are affected in the same way.

The likely fix is to have checkExileCast refuse a cast that relies only on a direct permission with
withoutPayingManaCost set when the cast isn't a free play and no other permission covers it. A permission that really
lets the card be played normally and also offers the free cast would need to be told apart, for example with a flag on
ExilePlayPermissionEffect. The availability check in CastLegality and the alternative costs offered for the card should
follow the same rule.

The failing test is AminatousAuguryTest, "An exiled card can't be cast for its evoke cost, only without paying its mana
cost". It has not been run yet; the defect was found by reading the code.

---

## 266. Cards exiled by Aminatou's Augury are still offered as castable after the spell for their card type has been cast

**Found:** 2026-12-22, card review of CMM 73 (Aminatou's Augury).

Aminatou's Augury (CMM 73) lets its controller cast one spell for each nonland card type from among the exiled cards. A
player can begin to cast a spell only if a rule or effect allows it (CR 601.3), so once a creature spell has been cast
this way, another exiled card that is only a creature can no longer be cast.

The cast itself enforces this: SpellCastingService.checkExileCast calls GameData.hasExileSpellTypePermission and refuses
the second creature. The availability side doesn't. CastLegality.exileSpellAvailable asks
CastingPermissionService.hasExilePlayPermission and exilePlayPermissionAdmitsSomeSpell, and neither reads the
one-spell-per-type history; hasExilePlayPermission only checks the group's total number of uses, which Augury sets to
the number of CardType values. CastLegality.exileCasts therefore keeps listing the second creature card, the game view
shows it as playable, and the attempt to cast it fails with "A spell of this card type has already been cast with this
permission".

The likely fix is to have CastingPermissionService.exilePlayPermissionAdmits also require
GameData.hasExileSpellTypePermission for the face it is given, so that the availability check and the cast use the same
rule for normal faces, split halves and Adventures. exileSpellAvailable must then reach that check for every face it
lists.

The failing test is AminatousAuguryTest, "After a creature spell is cast, the other exiled creature cards are no longer
offered as castable". It has not been run yet; the defect was found by reading the code.

---

## 267. "Becomes blocked by one or more [quality] creatures" abilities don't trigger when an effect adds the first matching blocker to an already blocked attacker

**Found:** 2026-12-22, card review of PLS 78 (Amphibious Kavu).

Amphibious Kavu (PLS 78) says "Whenever this creature blocks or becomes blocked by one or more blue and/or black
creatures, this creature gets +3/+3 until end of turn." An ability that triggers when a creature becomes blocked by at
least a certain number of creatures can also be triggered by effects that add blockers (CR 509.3e). So if the attacking
Kavu is blocked only by a green creature and Balduvian Warlord then makes a blue creature block it, the Kavu is blocked
by one or more blue or black creatures for the first time that combat and the ability must trigger.

Instead nothing triggers. BlockTriggers.becomesBlocked considers abilities without the EACH_BLOCKER multiplicity only
when its newlyBlocked argument is true. In BlockTriggers.trigger, the EFFECT and ENTERED_BLOCKING cases pass false when
the attacker was already blocked, whatever the qualities of its earlier blockers. That is right for a plain "becomes
blocked" ability (CR 509.3c), but not for one with a filter on the blockers. A creature put onto the battlefield
blocking the Kavu is missed in the same way. Serra Inquisitors is written the same way and is affected. Hedron Blade is
affected through attachedCombat, which both cases call only for a newly blocked attacker.

The likely fix is to treat an ability with a blocker filter and no EACH_BLOCKER multiplicity separately in the EFFECT
and ENTERED_BLOCKING cases: trigger it when the added blocker matches the filter and no matching creature had already
blocked that attacker this combat, and do the same in attachedCombat. It must not trigger again when a matching creature
had already blocked, because the official ruling says the ability triggers only once per combat. Unfiltered "becomes
blocked" abilities must keep the newlyBlocked check.

The failing test is AmphibiousKavuTest, "Blocked by a green creature, Amphibious Kavu gets the boost when an effect adds
a blue blocker". It has not been run yet.

---

## 268. A player's speed can increase a second time in the same turn when an opponent loses life during the cleanup step

**Found:** 2026-12-22, card review of DFT 248 (Amonkhet Raceway).

Amonkhet Raceway (DFT 248) has start your engines!, which gives its controller speed. CR 702.179d defines the inherent
ability of a player with speed: "Whenever one or more opponents lose life during your turn, if your speed is less than
4, your speed increases by 1. This ability triggers only once each turn." The cleanup step is still part of the turn,
and CR 514.3a lets triggered abilities be put on the stack and players receive priority during it. If the ability has
already triggered this turn, life an opponent loses during the cleanup step must not trigger it again.

LifeSupport.increaseActivePlayerSpeedIfEligible enforces the limit with
GameData.playersWhoseSpeedAbilityTriggeredThisTurn. That set is emptied by GameData.clearCleanupStepRecords, which
TurnCleanupService calls among the cleanup resets, not when the next turn begins.
CardChoiceHandlerService.finishDiscardChoice applies those resets as soon as the discard to maximum hand size is
finished, before the abilities triggered by that discard resolve. With Glint-Horn Buccaneer ("Whenever you discard a
card, this creature deals 1 damage to each opponent"), the cleanup discard's damage is dealt after the set was cleared,
while the same player is still active, so the speed ability triggers a second time that turn. Every card that uses speed
is affected. This is separate from the missing additional cleanup step in entry 57: adding that step would not restore
the cleared marker.

The likely fix is to clear playersWhoseSpeedAbilityTriggeredThisTurn in GameData.beginTurnRecords, with the other
once-per-turn records, instead of in clearCleanupStepRecords. The sequential phases of Runed Terror save and restore
this set through EndOfTurnStateField.GAME_PLAYERS_WHOSE_SPEED_ABILITY_TRIGGERED, so that handling has to be adjusted
with it.

The failing test is AmonkhetRacewayTest, "Speed that already increased this turn does not increase again when an
opponent loses life in the cleanup step". It has not been run yet; the expected failure comes from reading the code.

---

## 276. A copy of a spell forgets that the original's collect evidence, behold, teamwork or put-a-counter additional cost was paid

**Found:** 2026-12-22, card review of MKM 150 (Analyze the Pollen).

Analyze the Pollen (MKM 150) says "As an additional cost to cast this spell, you may collect evidence 8" and "If
evidence was collected, instead search your library for a creature or land card." A copy of a spell copies all decisions
made for it, including additional costs (CR 707.10). When the spell is cast with evidence collected and then copied with
Twincast, the copy must therefore also search for a creature or land card.

The engine lets the copy find only a basic land card. CopySupport.createCopyStackEntry builds a new StackEntry through
StackEntry.derivedFrom, which takes over none of the costs paid, and then copies some cast facts one by one, such as
kicked, giftPromised, waterbendCostPaid and revealCardFromHandCostPaid. It never copies collectEvidenceCostPaid, which
stays false. ConditionEvaluationService then evaluates CollectEvidenceCostPaid as false for the copy, so the
ConditionalReplacementEffect uses its basic land search.

The flags beholdCostPaid, teamworkCostPaid and putCounterCostPaid are omitted in the same way; SpellCastingService sets
them on the original only. Copies of other spells that read these conditions, such as Osseous Exhale, Helicarrier Strike
and Cinder Strike, should therefore lose their bonus too. Permanent spells with an optional collect evidence cost, such
as Crimestopper Sprite and Vitu-Ghazi Inspector, are affected when copied, because StackResolutionService stamps the
permanent from the copy's stack entry. This was found by reading the code; the test has not been run.

The likely fix is to copy collectEvidenceCostPaid, beholdCostPaid, teamworkCostPaid and putCounterCostPaid from the
source entry in CopySupport.createCopyStackEntry, next to the kicked flag, and to check whether the facts recorded about
the beheld object, such as beholdPower, need to be copied with them.

The failing test is in AnalyzeThePollenTest: "A copy of the spell cast with evidence collected also searches for a
creature or land card".

---

## 277. Anafenza, the Foremost exiles a creature card that a static effect had made a noncreature permanent, because its types are read after it has left the battlefield

**Found:** 2026-12-22, card review of KTK 163 (Anafenza, the Foremost).

Anafenza, the Foremost says "If a nontoken creature an opponent owns would die or a creature card not on the battlefield
would be put into an opponent's graveyard, exile that card instead." Its official ruling of 2014-09-20 says the ability
cares only what the card would be in the zone it's moving from, not what it would be in the graveyard. Type-changing
effects apply in layer 4 (CR 613.1d), so a Grizzly Bears enchanted by Song of the Dryads ("Enchanted permanent is a
colorless Forest land") is not a creature. If it is destroyed, it isn't a creature dying, and it isn't a creature card
moving from another zone, so it must go to its owner's graveyard.

By reading the code, the engine exiles it. PermanentRemovalService.removePermanentToGraveyard takes the permanent off
the battlefield first, and only then does processGraveyardAndTriggers build its graveyardSnapshot as a plain copy of the
permanent and pass it to GraveyardService.addCardToGraveyard. GraveyardService.graveyardExileApplies evaluates the
replacement's permanentFilter, PermanentIsCreaturePredicate, on that snapshot through GameQueryService.isCreature.
LayerSystemService records layer 4 contributions only for permanents on the battlefield, so
LayeredBoardState.replayL4Contribution finds nothing for the departed Bears even though the Aura is still attached. The
query falls back to the printed card types and answers that it is a creature. Resolved effects on the permanent itself,
such as an animated Treetop Village, are not affected, because GameData.departedPermanentEffects keeps them.

The likely fix is to judge the permanentFilter by the permanent as it last existed on the battlefield. Either decide
which graveyard exile replacements apply before the permanent is removed, or give graveyardSnapshot the effective card
that removeFromBattlefield already captures (RemovedPermanentInfo.lastKnownCard, or the simultaneous batch's snapshot)
and have the filter read its types from there. The physical card must still be the one that is exiled.

The failing test is AnafenzaTheForemostTest, "A creature card that was a noncreature land on the battlefield goes to the
graveyard". It was added from reading the code and has not been run locally.

---

## 278. A kicked Anavolver or similar creature loses the abilities it entered with when it becomes a copy of another creature

**Found:** 2026-12-22, card review of APC 75 (Anavolver).

Anavolver (APC 75) says that if it was kicked with its {1}{U} kicker it enters with two +1/+1 counters on it and with
flying, and that if it was kicked with its {B} kicker it enters with a +1/+1 counter on it and with "Pay 3 life:
Regenerate this creature." An effect that says a permanent "enters with" something is a replacement effect (CR 614.1c),
applied once as the permanent enters. The abilities it gives are not part of the card's copiable values (CR 707.2). A
later copy effect applies in layer 1 (CR 613.1a) and the added abilities in layer 6 (CR 613.1f), so a kicked Anavolver
that becomes a copy of Bog Gnarr through Cytoshape must keep flying and the regeneration ability, just as it keeps its
counters.

Instead both abilities disappear while the copy lasts. The Anavolver constructor registers them as ConditionalEffect
static abilities wrapping GrantKeywordEffect and GrantActivatedAbilityEffect on Subjects.source(), so they exist only
while the permanent's current card has that text. PermanentCopierService.applyCloneCopy gives the permanent a new Card
with only the copied creature's static abilities, so the grants are gone. The kicked state stays on the permanent, but
nothing reads it any more.

The same modelling is used for "enters with" abilities on Cetavolver, Degavolver, Necravolver, Rakavolver, Kavu Titan,
Faerie Squadron, Pouncing Kavu and Dralnu's Pet. Other kicker creatures should be checked too.

The likely fix for keywords is to use the existing EnterWithKeywordEffect, as Duskwalker does.
BattlefieldPlacementService.applyEnterWithKeywords grants it to the permanent as it enters, and its Javadoc says the
grant survives the permanent becoming a copy. It already receives the kicked state and the repeated additional costs, so
both kinds of kicker condition work. Activated and triggered abilities need an equivalent as-enters grant, because
EnterWithKeywordEffect only takes a keyword.

The failing tests are in AnavolverTest: "Kicked with blue, Anavolver keeps flying after it becomes a copy of another
creature" and "Kicked with black, Anavolver keeps its regeneration ability after it becomes a copy of another creature".

---

## 279. A spell that counts cards with a given name in a graveyard doesn't count a card that has all card names

**Found:** 2026-12-22, card review of SOS 106 (Ancestral Anger).

Ancestral Anger gives +X/+0, where X is 1 plus the number of cards named Ancestral Anger in your graveyard. Omnipresent
Impostor says that it has all card names. That is a characteristic-defining ability, which functions in all zones (CR
604.3), so an Omnipresent Impostor in the graveyard is a card named Ancestral Anger and X should be 2.

The engine makes X 1. While a spell resolves, AmountEvaluationService.countGraveyardCards passes the spell's name to
matchesGraveyardCountFilter, whose CardNamedPredicate case compares named.cardName() with card.getName() and otherwise
accepts only a CountAsNamedCardForSpellEffect (Pardic Firecat, Diligent Farmhand). It never asks Card.hasName, which
covers cards with all names and both names of a split card. The ordinary CardNamedPredicate case in
PredicateEvaluationService does use Card.hasName, so the same count made by an ability is correct.

The defect is shared by the other spells that count named cards in graveyards through CardsInGraveyard, such as
Accumulated Knowledge, Take Inventory, Frantic Inventory, Galvanic Bombardment, Growth Cycle, Kindle, Flame Burst,
Muscle Burst, Life Burst, Rite of Flame and Rune Snag.

The likely fix is to replace the name comparison in the CardNamedPredicate case of matchesGraveyardCountFilter with
card.hasName(named.cardName()), keeping the CountAsNamedCardForSpellEffect check as the alternative.

The failing test is AncestralAngerTest, "A card with all card names in your graveyard counts as a card named Ancestral
Anger". It has not been run yet.

---

## 280. Ancestral Communion is copied when its caster controls only an opponent's commander

**Found:** 2026-12-22, card review of MSC 64 (Ancestral Communion).

Ancestral Communion (MSC 64, MSC 376) says "When you cast this spell while you control your commander, copy this spell."
The word "your" refers to the spell's controller (CR 109.5), and being a commander is a designation of a particular card
in a particular player's deck (CR 903.3). Controlling a commander that belongs to an opponent, for example after gaining
control of it, must therefore not trigger the ability. This differs from cards that say "if you control a commander",
which count any player's commander (CR 903.3d).

The AncestralCommunion constructor uses ControlledCommanderAsCast as the event condition of its cast trigger.
ConditionEvaluationService evaluates that condition with controlsCommander, which matches the caster's permanents
against the designated commanders of every player in GameData.playerCommanders. The ability therefore triggers and
copies the spell when the only commander its caster controls is an opponent's.

The likely fix is to use the existing ControllerControlsOwnCommander condition as the event condition in
AncestralCommunion. It checks only the controller's own designated commanders, and an event condition is already checked
only as the ability triggers. ControlledCommanderAsCast should stay as it is, because the other cards that use it, such
as Akroma's Will and Jeska's Will, refer to "a commander".

The failing test is AncestralCommunionTest, "Controlling only an opponent's commander doesn't copy the spell". It was
not run during the review.

---

## 281. Exiling any number of the looked-at cards with Ancestral Knowledge or Dimir Machinations exiles them as a separate event for each card

**Found:** 2026-12-22, card review of WTH 32 (Ancestral Knowledge).

Ancestral Knowledge (WTH 32) says "look at the top ten cards of your library, then exile any number of them and put the
rest back on top of your library in any order." Exiling the chosen cards is one action taken on multiple objects, so
they are exiled simultaneously (CR 608.2f). An ability that triggers whenever one or more cards are put into exile
triggers only once for that event (CR 603.2c). The official ruling on Laelia, the Blade Reforged says that its last
ability triggers only once for each time cards are put into exile from your library and/or graveyard, no matter how many
cards were exiled at the same time.

LookAtTopCardsOfTargetLibraryEffectHandler.resolveExileOne opens a LibrarySearch prompt with repeatUntilDecline for
TargetLibraryAction.MAY_EXILE_ANY_NUMBER. For each answer, the EXILE branch of LibraryChoiceHandlerService that handles
looked-at cards calls ExileService.exileCard at once and then opens the prompt again for the cards that are left. Each
answer is handled separately, outside the rules event batch EffectResolutionService opens around the effect's handler,
so every exiled card closes a batch of its own. A "one or more" ability is then matched once per card: with Laelia on
the battlefield, exiling two cards puts two +1/+1 counters on it instead of one. Dimir Machinations uses the same action
and is affected in the same way.

The likely fix is to only collect the chosen cards while the prompt repeats, for example in the search's
accumulatedCards, and to exile them together inside one gameData.rulesEvents.beginBatch() and endBatch() scope when the
player declines or no cards are left, before the rest are put back on top. A single prompt that chooses any number of
cards at once would also work.

The failing test is AncestralKnowledgeTest, "The chosen cards are exiled at the same time, triggering a "one or more
cards" ability once". It was not run during the review; the defect was confirmed by reading the code.

---

## 282. Declining a land's "you may reveal" or "you may pay life" entry choice taps it even when its controller has an effect that makes lands enter untapped

**Found:** 2026-12-22, card review of LRW 266 (Ancient Amphitheater).

Ancient Amphitheater (LRW 266) says "As this land enters, you may reveal a Giant card from your hand. If you don't, this
land enters tapped." This is a replacement effect (CR 614.1c), and so is Spelunking's (LCI 213) "Lands you control enter
untapped" (CR 614.1d). When both apply, the land's controller chooses which to apply first (CR 616.1, 616.1e).
Spelunking's official ruling of 2023-11-10 says the same for a land with an ability that says it enters tapped: its
controller can choose to have it enter tapped or untapped. A player who controls Spelunking and declines to reveal must
therefore still be able to have the land enter untapped.

The engine always leaves the land tapped. BattlefieldPlacementService applies the enters-untapped effects in
applyEnterUntappedEffects and offers the TappedEntryStateChoice before the land is placed, but only if the land is
already tapped at that point. With a Giant card in hand it isn't, because the reveal question is asked only after the
land is on the battlefield, in applyRevealSubtypeOrEntersTapped. When the player declines,
RevealSubtypeOrEntersTappedHandler.handle calls source.tap() without looking at any enters-untapped effect. With no
Giant card in hand the land is tapped earlier and the choice is offered correctly, so holding a Giant gives a worse
result. MayPayLifeOrEntersTappedHandler.handle taps the land in the same way when the payment is declined, so lands such
as Steam Vents are affected too. The other cards that use ControlledPermanentsEnterUntappedEffect, such as Archelos,
Lagoon Mystic and The Wandering Minstrel, are ignored for the same reason.

The likely fix is to ask the reveal and payment questions before the land is placed, as CR 614.12a requires, so that the
answer goes into the existing tapped-entry processing. A smaller fix is for both handlers to check for an applicable
enters-untapped effect when the player declines and to offer the tapped or untapped choice before tapping the land.

The failing test is AncientAmphitheaterTest, "After declining to reveal, Spelunking's controller can still have the land
enter untapped". It has not been run; the defect was confirmed by reading the code.

---

## 284. Damage marked on a phased-out permanent isn't removed during the cleanup step

**Found:** 2026-12-22, card review of FIN 172 (Ancient Adamantoise).

During the cleanup step all damage marked on permanents, including phased-out permanents, is removed (CR 514.2). Ancient
Adamantoise's official ruling confirms that this also happens to it while it is phased out, because its ability that
keeps damage from being removed doesn't apply then.

TurnCleanupService.resetEndOfTurnModifiers removes marked damage and the deathtouch mark only inside
gameData.forEachPermanent, which visits playerBattlefields. PhasingService keeps phased-out permanents in
GameData.phasedOutPermanents, so the cleanup never reaches them, and phasing out or in doesn't clear the damage either.
A creature that is damaged and then phases out, for example to Reality Ripple, phases in on a later turn with the old
damage still marked and can die to a small amount of further damage.

The likely fix is for resetEndOfTurnModifiers to also go through phasedOutPermanents and call healDamage on each
permanent, without consulting any damage-persistence effect.

The failing test is in AncientAdamantoiseTest: "Damage marked on a phased-out Ancient Adamantoise is removed during
cleanup".

---

## 286. Ancient Ooze doesn't count the mana value of a noncreature permanent that has become a creature

**Found:** 2026-12-22, card review of SCG 112 (Ancient Ooze).

Ancient Ooze's power and toughness are each equal to the total mana value of other creatures you control. Type-changing
effects are applied in layer 4 (CR 613.1d), before characteristic-defining abilities set power and toughness in layer 7a
(CR 613.4a), so the Ooze must count every permanent that is a creature after layer 4. With March of the Machines and Ark
of Blight (mana value 2) under its controller's control, Ark of Blight is an artifact creature and Ancient Ooze should
be 2/2.

The engine makes it 0/0. SetPowerToughnessToAmountSelfEffectHandler evaluates the amount while the Ooze's static bonus
is being assembled, so GameQueryService.isStaticEvaluationActive is true. In that case
AmountEvaluationService.sumPermanentManaValues uses FilterContext.empty() but still calls
PredicateEvaluationService.matchesPermanentPredicate. Without game data, the PermanentIsCreaturePredicate case of that
method reads only the printed card types and awakening counters, and never the layered state. For the same reason, a
printed creature that is no longer a creature is still counted.

The likely fix is for sumPermanentManaValues to call PredicateEvaluationService.matchesStaticFilter during static
evaluation, as the greatest mana value calculation in AmountEvaluationService already does. That method reads the
layer-4 state through LayerSystemService.activeStateFor. AmountEvaluationService.countDistinctPermanentNames builds its
filter context the same way and should be checked at the same time.

The failing test is in AncientOozeTest: "Counts a noncreature artifact that another effect has made a creature".

---

## 288. Ascend on a permanent doesn't give the city's blessing when a player's tenth permanent phases in

**Found:** 2026-12-22, card review of HOC 40 (Andúril, Narsil Reforged).

Andúril, Narsil Reforged (HOC 40) has ascend. Ascend on a permanent is a static ability that means "Any time you control
ten or more permanents and you don't have the city's blessing, you get the city's blessing for the rest of the game" (CR
702.131b). A phased-out permanent is treated as though it does not exist (CR 702.26b), and once it phases in the game
again treats it as though it exists (CR 702.26c). So a player who controls Andúril, eight other phased-in permanents and
one phased-out creature must get the blessing as soon as that creature phases in.

The engine does not check ascend continuously. AscendEffectHandler.checkPermanentAscend is called only from
BattlefieldPlacementService, when a permanent enters the battlefield, and from CreatureControlService, when a permanent
changes control. PhasingService.phaseIn adds the permanent to playerBattlefields directly and emits a PHASED_IN event,
but never runs the ascend check. The player controls ten permanents without the blessing until another permanent enters
or changes control, and never gets it if they drop below ten first. Andúril's attack trigger then puts one +1/+1 counter
on each creature instead of two. Every permanent with ascend is affected, for example Wayward Swordtooth, Twilight
Prophet and Arch of Orazca. The same missing check applies when the permanent that phases in is the one with ascend.

The likely fix is to run checkPermanentAscend for each player whenever the game state is checked, for example alongside
state-based actions, while keeping the immediate check on entry so that a tenth permanent that leaves at once still
counts. A narrower fix is to call it for the affected controllers in PhasingService once all simultaneous phasing in and
out has finished, so that a permanent phasing out in the same event isn't counted.

The failing test is AndRilNarsilReforgedTest, "Ascend gives the city's blessing when your tenth permanent phases in".

---

## 289. Andúril, Flame of the West doesn't use the last known information of an equipped attacker that left the battlefield when it checks whether that creature is legendary

**Found:** 2026-12-22, card review of HOC 39 (Andúril, Flame of the West).

Andúril, Flame of the West (HOC 39) says "Whenever equipped creature attacks, create two tapped 1/1 white Spirit
creature tokens with flying. If that creature is legendary, instead create two of those tokens that are tapped and
attacking." "That creature" is the creature that attacked. If it is no longer on the battlefield as the ability
resolves, CR 608.2h says the effect uses its last known information. A legendary attacker returned to hand in response
must therefore still give attacking Spirits, and a nonlegendary one must not, whatever Andúril is attached to by then.

The card uses a ConditionalReplacementEffect with the EnchantedPermanentMatches condition.
ConditionEvaluationService.enchantedPermanentMatches takes the attached creature's id from the source snapshot and looks
it up with GameQueryService.findPermanentById, which only finds permanents on the battlefield. When the attacker has
left and Andúril is unattached, the method returns false, so the Spirits don't attack. When the attacker has left and
Andúril is attached to another creature, the method falls back to that creature and tests it instead, so the departed
nonlegendary attacker gives attacking Spirits if the new creature is legendary.

The stack entry already holds the needed information. AttackTriggers.recordAttachedEvent sets its
attachedPermanentSnapshot, and PermanentRemovalService refreshes that snapshot as the creature leaves.
enchantedPermanentMatches never reads it. The likely fix is to match the filter against the resolving entry's
attachedPermanentSnapshot when the creature with that id is no longer on the battlefield, before falling back to the
current attachment. The fallback exists for Breath of Fury, whose condition asks about the Aura's attachment after it
was moved, so that card needs to keep its current behavior, for example through a separate condition. Other cards whose
resolving ability uses EnchantedPermanentMatches for "that creature" should be checked as well.

The failing tests are in AndRilFlameOfTheWestTest: "A legendary attacker that left the battlefield still creates
attacking Spirits" and "A departed nonlegendary attacker's Spirits don't attack when Andúril moved to a legendary
creature". They have not been run yet.

---

## 290. A registered token printing such as Angel is accepted as a card in a casual starting deck

**Found:** 2026-12-22, card review of SLD 1340 (Angel).

Angel (SLD 1340) is a token printing with the type line "Token Creature — Angel". CR 108.2b says tokens aren't
considered cards, even when a card-sized game supplement represents them, and CR 100.2 says a deck is made of
traditional Magic cards. No starting deck may therefore contain it, in any format.

DeckValidationService.validate checks copy limits, planar cards, forbidden cards and color identity, but never whether
an entry is a token. The format legality lookup is skipped for DeckFormat.CASUAL, so a casual deck with four Angels is
valid. DeckService.build creates the entries through CardPrinting.createCard, which returns an ordinary Card whose token
flag is false. The Angel then behaves as a real creature card in the library, hand and graveyard, where effects can draw
it, discard it or return it to the battlefield.

The likely fix is to keep the fact that a printing is a token when its type line or layout is mapped (TypeLineParser and
FaceOracleMapper currently drop it, and OracleData has no field for it), and to have DeckValidationService.validate
reject such printings in every format. That mapping change needs a StoredSet.CONVERSION_VERSION bump. Marking the
registered token classes explicitly and checking that mark in the validator would also work.

The failing test is in AngelTest: "Angel is a token, not a card, so it can't be in a casual starting deck".

---

## 303. Protection from a card type still applies against a permanent that has lost that card type

**Found:** 2026-12-22, card review of ULG 1 (Angelic Curator).

Angelic Curator (ULG 1) has protection from artifacts. When the quality is a card type, protection applies to sources
that are permanents with that card type (CR 702.16a), and an effect that sets an object's card type normally replaces
its existing card types (CR 205.1a). Iron Myr enchanted by Frogify is a creature and no longer an artifact, so its
damage to Angelic Curator must not be prevented (CR 702.16e covers only sources with the stated quality), and it may
block the Curator if it is otherwise able to (CR 702.16f).

By reading the code, the engine still treats the Myr as an artifact. The Permanent overload of
GameQueryService.hasProtectionFromSourceCardTypes first checks the layered types through isArtifact and isCreature, but
then also compares the protected types with source.getCard().getType() and source.getCard().getAdditionalTypes(), which
are the printed types. The printed artifact type therefore matches even when the layered state says that the card types
were replaced. CombatDamageService reaches this method through hasProtectionFromDamageSource and prevents the damage,
and BlockLegalityService reaches it through hasProtectionFromSource and denies the block. Every permanent with
protection from a card type is affected.

The likely fix is for the Permanent overload to compare the protected types only with the source's effective card types,
for example through hasEffectiveCardType or getEffectiveCardTypes, and to drop the printed type checks. The Card
overload of the same method also reads printed types. TargetValidationService.checkProtection and TargetLegalityService
call it for abilities whose source is on the battlefield, so those callers should judge the source permanent's effective
types as well.

The failing test is AngelicCuratorTest, "Takes combat damage from an artifact creature that has lost the artifact type".
It was added from reading the code and has not been run locally.

---

## 304. Angelic Intervention puts its +1/+1 counter on the creature before the protection is chosen and granted

**Found:** 2026-12-22, card review of MOM 5 (Angelic Intervention).

Angelic Intervention reads "Target creature or planeswalker you control gains protection from colorless or from the
color of your choice until end of turn. If it's a creature, put a +1/+1 counter on it." CR 608.2c has the controller of
a spell follow its instructions in the order written, so the quality is chosen and the protection granted first, and
only then is the counter put on the creature.

The constructor of AngelicIntervention adds the ConditionalEffect with the PutCountersEffect as the first spell effect
and GrantProtectionChoiceUntilEndOfTurnEffect.colorOrColorless() as the second. The spell's effects resolve in that
order, so the counter is already on the creature when GrantProtectionChoiceUntilEndOfTurnEffectHandler.resolve asks for
the color. The controller makes the choice after the counter has been placed, along with any replacement effect that
changes how many counters are put, instead of before.

The likely fix is to swap the two addSpellEffect calls in AngelicIntervention so the protection comes first. Gods
Willing and Shelter already put another effect after the same protection choice. Choosing white must still leave the
counter placed, because the target's legality is checked only once, as the spell starts to resolve (CR 608.2b).

The failing test is AngelicInterventionTest, "The protection is chosen before the +1/+1 counter is put on the creature".

---

## 306. A static ability that works from the graveyard, such as Anger's haste, is applied before every other effect instead of at the time its card entered the graveyard

**Found:** 2026-12-22, card review of JUD 77 (Anger).

Anger says "As long as this card is in your graveyard and you control a Mountain, creatures you control have haste." An
object receives a timestamp at the time it enters a zone (CR 613.7d), and the effect of a static ability has the
timestamp of the object it is on (CR 613.7a). Anger's official ruling says the same: the timestamp of the ability is set
when the card goes to the graveyard, regardless of whether its owner controls a Mountain then. Adding and removing
abilities both happen in layer 6 (CR 613.1f), in timestamp order (CR 613.7). So if Humble resolves on a creature and
Anger is put into the graveyard later that turn, the creature must have haste.

The engine leaves the creature without haste. Cards in a graveyard have no recorded timestamp.
LayerSystemService.collectInstances wraps each graveyard card with a static ability in a new Permanent and uses that
object's getTimestamp, which is always 0 because it never enters a battlefield list. The haste grant is therefore
applied first in layer 6, and any "loses all abilities" or keyword-removing effect removes it, even one that is older
than Anger's arrival in the graveyard. GameQueryService.collectStaticSources likewise passes a literal 0 for graveyard
sources. Wonder, Brawn, Filth and Valor use the same WrappedGraveyardStaticEffect and have the same defect. Several
graveyard sources are also ordered among themselves by player and graveyard position, not by when they arrived.

The likely fix is to record a timestamp from GameData.nextTimestamp for a card as it is put into a graveyard, drop it
when the card leaves, and copy it with the game state. Both collectInstances and collectStaticSources should then use it
for graveyard sources, and it should be part of the board fingerprint in LayerSystemService so that a cached board is
not reused with an old order.

The failing test is AngerTest, "Anger put into the graveyard after a creature lost all abilities gives that creature
haste". It was written from reading the code and had not been run when this was reported.

---

## 307. Angel's Tomb and other permanents that become a "[creature type] artifact creature" keep the creature types earlier effects gave them

**Found:** 2026-12-22, card review of AVR 211 (Angel's Tomb).

Angel's Tomb (AVR 211) says "Whenever a creature you control enters, you may have this artifact become a 3/3 white Angel
artifact creature with flying until end of turn." An effect that makes an object a "[creature type or types] artifact
creature" lets it keep its prior card types and its subtypes other than creature types, but replaces any existing
creature types (CR 205.1b). If an animated Tomb is made a Goblin by Imagecrafter and its ability then resolves again, it
must be only an Angel.

The engine makes it a Goblin Angel. AnimationSupport.addAnimationFloatingEffects lets the first named creature type
override the others only when the AnimatePermanentsEffect has cardTypeOverriding set, because creatureTypesSet starts as
!effect.cardTypeOverriding(). Angel's Tomb correctly doesn't set that flag, since it keeps its other card types, so
Angel is added with a non-overriding GrantSubtypeEffect and LayerSystemService only adds the subtype. Other cards that
use this effect for "becomes a [creature type] artifact creature", such as Glint Hawk Idol, Chimeric Staff and Thunder
Totem, have the same problem.

The likely fix is to give AnimatePermanentsEffect a way to replace creature types separately from card types, and to use
it for this wording. It must not be applied to animations worded "in addition to its other types" or "it's still a
land", because those keep all prior subtypes (CR 205.1b).

The failing test is AngelsTombTest, "Becoming an Angel artifact creature replaces a creature type set by an earlier
effect". It was not run during the review; the defect was confirmed by reading the code.

---

## 308. Angel's Tomb doesn't become an artifact again when its ability animates it after it lost the artifact type

**Found:** 2026-12-22, card review of AVR 211 (Angel's Tomb).

Angel's Tomb (AVR 211) becomes "a 3/3 white Angel artifact creature with flying until end of turn". The effect makes it
both an artifact and a creature, and type-changing effects apply in timestamp order (CR 613.7). If Neurok Transmuter's
second ability made an animated Tomb a nonartifact creature earlier in the turn, a later resolution of the Tomb's
ability must make it an artifact again.

The engine leaves it a nonartifact creature. The AngelsTomb constructor uses the AnimatePermanentsEffect form with no
granted card types, so AnimationSupport.addAnimationFloatingEffects adds a GrantCardTypeEffect only for CREATURE.
Nothing with a later timestamp than the Transmuter's RemoveCardTypeFromTargetPermanentEffect restores the artifact type.
AnimatePermanentsEffect.crew() already grants ARTIFACT explicitly for this reason.

The likely fix is to pass Set.of(CardType.ARTIFACT) as the granted card types in AngelsTomb, as Inkmoth Nexus does.
Glint Hawk Idol, Chimeric Staff and Thunder Totem have the same "artifact creature" wording and also omit the artifact
type, so they and similar cards should be changed the same way.

The failing test is AngelsTombTest, "Becoming an Angel artifact creature makes a Tomb that lost the artifact type an
artifact again". It was not run during the review; the defect was confirmed by reading the code.

---

## 309. Animal Friend doesn't count an attached artifact that became an Equipment through an effect, such as Bludgeon Brawl's

**Found:** 2026-12-22, card review of PIP 72 (Animal Friend).

Animal Friend (PIP 72) gives the enchanted creature "Whenever this creature attacks, create a 1/1 green Squirrel
creature token. Put a +1/+1 counter on that token for each Aura and Equipment attached to this creature other than
Animal Friend." Effects that change an object's subtypes apply in layer 4 (CR 613.1d), so a noncreature artifact that
Bludgeon Brawl makes an Equipment must be counted while it is attached to the creature.

CreateTokenWithAttachedCountCountersEffectHandler.countAttachedAurasAndEquipment tests permanent.getCard().getSubtypes()
for Aura or Equipment. That reads only the subtypes on the card and misses a granted Equipment subtype, so the Squirrel
gets no counter for the artifact. PermanentRemovalService.attachedAurasAndEquipment, which records the attachments for
when the attacking creature has left the battlefield (CR 608.2h), makes the same check.

AmountEvaluationService.countAttachmentsOnSource reads the card's subtypes in the same way for the AttachmentsOnSource
amount, so cards that use it, such as Champion of the Flame and Goblin Gaveleer, should be checked with the same fix.
This is separate from the entry about modified creatures, which is in GameQueryService.isModified.

The likely fix is to use GameQueryService.hasEffectiveSubtype in these places, as GameQueryService.isEquipped already
does, judging the attachments before the creature is removed in the last known information case.

The failing test is AnimalFriendTest, "Counts an attached artifact that Bludgeon Brawl made an Equipment". It has not
been run yet.

---

## 310. Casting a card as an Omen ignores every additional cost its caster announces, so a casualty granted by Anhelo, the Painter can't be paid for it

**Found:** 2026-12-22, card review of NCC 1 (Anhelo, the Painter).

Anhelo, the Painter (NCC 1) gives the first instant or sorcery spell its controller casts each turn casualty 2. CR
721.3b says that while on the stack as an Omen, a spell has only its alternative characteristics, so Coil and Catch, the
instant Omen of Marang River Regent (TDM 51), is an instant spell and has casualty 2 when it is the first one cast that
turn. CR 702.153a makes casualty an optional additional cost, announced and paid under CR 601.2b and 601.2f-h, with a
triggered ability that copies the spell when that cost was paid.

SpellCastingService.beginsAnotherRoute sends an Omen cast to castOmenOrPlot and then playOmenCard, passing only the card
index, X and the targets of the CastRequest. The request's cost payments are never read or validated on that path.
playOmenCard pays the mana cost with paySpellManaCost and puts the spell on the stack without calling payTotalCost or
payCasualty. The creature named for casualty is therefore not sacrificed, no copy ability triggers, and the player gets
no error. The Omen is still recorded as an instant or sorcery cast this turn, so the next such spell doesn't get
casualty either. Other optional help and costs that the normal cast pipeline handles, such as convoke creatures and
granted conspire, are dropped in the same way because playOmenCard passes an empty convoke list and reads nothing else
from the request.

The likely fix is to cast an Omen through the same pipeline as an Adventure, with the alternative face as the spell
being cast and the entry marked as cast with Omen, so that additional and keyword costs are offered, validated and paid
like those of any other spell. A smaller fix would be to pass the whole request to playOmenCard and have it validate and
pay the costs listed by CastCosts.imposedAndKeywordCosts for the Omen face. The casualty copy count is stored under the
id of the card given to payCasualty and is read back in SpellEvents under the id of the card given to finishSpellCast,
which is the physical card here, so the two ids must agree.

The failing test is AnheloThePainterTest, "The casualty of the first instant or sorcery can be paid when it is cast as
an Omen". It was not run during the review; the defect was confirmed by reading the code.

---

## 311. A token or permanent that is a copy of a Room can't have its doors unlocked, because the copy loses the Room's door costs

**Found:** 2026-12-22, card review of CMM 705 (Anikthea, Hand of Erebos).

Anikthea, Hand of Erebos (CMM 705) exiles up to one target non-Aura enchantment card from its controller's graveyard and
creates a token that's a copy of it, except it's a 3/3 black Zombie creature in addition to its other types. A Room is a
legal target. CR 709.5b says the existence of each half of an object with a shared type line is part of its copiable
values, and CR 709.5d says a Room that enters without either half having been cast has neither unlocked designation. The
token copy should therefore enter with both doors locked, and CR 709.5e lets its controller pay the mana cost of a
locked half to unlock it.

The engine creates the token with both doors locked, but they can never be unlocked. TokenCopySupport.buildTokenCopyCard
builds a new Card and copies its characteristics and abilities one by one, but never copies roomDoorManaCosts, which
stays empty. GameService.unlockRoomDoorFor requires exactly two door costs and otherwise throws "Permanent is not a
Room". UnlockControlledRoomDoorEffectHandler makes the same check, so effects that unlock a door of a Room its
controller controls ignore the copy as well. PermanentCopierService.applyCloneCopy has the same omission, so a nontoken
permanent that becomes or enters as a copy of a Room is affected too. CopySupport already copies the door costs for
copies of spells on the stack.

The likely fix is for both TokenCopySupport.buildTokenCopyCard and PermanentCopierService.applyCloneCopy to call
setRoomDoorManaCosts with the source card's door costs when it has two, as CopySupport does. The selected door must not
be copied, because the unlocked designations aren't copiable and the copy wasn't cast.

The failing test is AniktheaHandOfErebosTest, "A token copy of a Room enters locked and its controller can unlock its
doors". It covers the token path; the nontoken path was confirmed by reading the code only.

---

## 312. A copy of a creature spell also gets the additional +1/+1 counter granted by the mana spent on the original

**Found:** 2026-12-22, card review of TLE 128 (Animal Attendant).

Animal Attendant (TLE 128) says "If that mana is spent to cast a non-Human creature spell, that creature enters with an
additional +1/+1 counter on it." This is an additional effect that affects the spell the mana is spent on (CR 106.6). A
copy of that spell isn't cast and no mana is spent on it (CR 707.10). A copy takes the copiable values and the choices
made when casting the spell, but other effects are not copied (CR 707.2). If a player casts Grizzly Bears with Animal
Attendant's mana and copies the spell with Double Major, the original must enter with one +1/+1 counter and the token
with none.

The engine gives the counter to both. ManaSpendRules.applySpellRiders records the counter in
GameData.spellAdditionalEnterCounters, and SpellEvents moves it to StackEntry.additionalEnterCounters as the spell
becomes cast. CopySupport.createCopyStackEntry then copies that field to the copy unconditionally, and
StackResolutionService.createEnteringPermanent gives the token the counters. Biophagus and Guildmages' Forum use the
same mana rider and have the same problem. Counters from a casting permission
(CastingPermissionService.markTopLibraryCastPermissionUsed) and from a "next creature spell" effect
(SpellEvents.applyNextSpellRiders) are stored in the same field, so they are copied as well.

The field also holds counters from an additional cost that was paid, as with Chorus of the Conclave
(SpellCastingService.addCreatureSpellAdditionalCounters). Additional costs are among the decisions a copy keeps, so
simply no longer copying the field would change that case. The likely fix is to keep the counters that come from paid
additional costs apart from the counters that mana, permissions and other effects gave the original spell, and to have
CopySupport.createCopyStackEntry copy only the former.

The failing test is in AnimalAttendantTest: "A copy of the creature spell its mana was spent on doesn't enter with the
additional counter". It was not run during the review; the defect was confirmed by reading the code.

---

## 313. Animal Magnetism puts the chosen creature card into the graveyard when it can't enter the battlefield

**Found:** 2026-12-22, card review of ONS 245 (Animal Magnetism).

Animal Magnetism (ONS 245) says "An opponent chooses a creature card from among them. Put that card onto the battlefield
and the rest into your graveyard." "The rest" is the revealed cards other than the chosen one. Grafdigger's Cage says
creature cards in libraries can't enter the battlefield. A "can't" effect takes precedence (CR 101.2), and the
impossible part of an instruction is ignored (CR 101.3). The chosen card is therefore not moved at all: it stays in the
library, and only the other revealed cards go to the graveyard. No official ruling covers this exact interaction. This
reading treats choosing the card as legal, because the choice is a separate instruction from putting the card onto the
battlefield.

By reading the code, the engine puts the chosen card into the graveyard too.
BattlefieldEntryBatchSupport.continueChoices correctly skips a card that
GameQueryService.isCardBlockedFromEnteringFromZone reports as blocked, so the card stays in the library. The last step
in the AnimalMagnetism constructor is PutExiledCardsIntoOwnersGraveyardEffect with Subjects.revealedThisWay().
SubjectResolutionService.cardsThisWay resolves that to every revealed card still in the library, which includes the
chosen one. The same happens with any other CardsCantEnterBattlefieldFromZonesEffect that covers the chosen card in a
library, such as Weathered Runestone's.

The likely fix is in the card. The last step should name Subjects.except(Subjects.revealedThisWay(),
Subjects.cardsThisWay(StepKind.CHOOSE)), as Interplanar Tunnel and Ecological Appreciation already do. When no creature
card was revealed, the choose step records nothing, so all the revealed cards still go to the graveyard.

The failing test is AnimalMagnetismTest, "With Grafdigger's Cage on the battlefield, the chosen creature stays in the
library and only the rest go to the graveyard". It was not run during the review; the defect was confirmed by reading
the code.

---

## 315. Animate Artifact sets base power and toughness by the artifact's printed card type instead of by whether it was a creature when the type change applied

**Found:** 2026-12-22, card review of 4ED 60 (Animate Artifact).

Animate Artifact (4ED 60) says "As long as enchanted artifact isn't a creature, it's an artifact creature with power and
toughness each equal to its mana value." The official ruling says that if it is enchanting an artifact that's already a
creature, it won't change its power and toughness. The type change applies in layer 4 (CR 613.1d) and the power and
toughness in layer 7b (CR 613.4b), and an effect that applies in several layers applies to the same set of objects in
each of them (CR 613.6). The layer 7b part must therefore apply exactly when the layer 4 part did.

Layer 4 is right: LayerSystemService.applyL4Effect skips the enchanted artifact when its layered state is already a
creature, and records a contribution otherwise. Layer 7b does not read that decision. LayerSystemService.applyLayer7b
runs EnchantedPermanentBecomesCreatureEffectHandler.apply through applyStaticInstanceViaHandlers and adds a base power
and toughness entry for whatever the handler returns. The handler tests only whether the card is printed as a creature
and whether GameQueryService.hasSelfBecomeCreatureEffect finds a conditional static animation of its own, such as that
of Warden of the Wall.

An artifact made a creature by a resolved effect passes that test, so its power and toughness are overwritten. A crewed
Smuggler's Copter that gets enchanted becomes 2/2 instead of keeping its printed 3/3, because crewing adds no layer 7b
entry of its own. A Chimeric Staff that animated itself with X=5 and is then enchanted becomes 4/4 instead of staying
5/5, because the Aura has the later timestamp.

The same test fails the other way for a card printed as a creature that is no longer one. An Air Elemental enchanted by
Minimus Containment is a noncreature Treasure artifact, so Animate Artifact should make it a 5/5 artifact creature.
Layer 4 makes it a creature, but the handler returns early because of the printed type, and it keeps its printed 4/4.

The likely fix is to make the mana value variant of EnchantedPermanentBecomesCreatureEffect follow the recorded layer 4
decision. In applyLayer7b, add the mana value entry only for permanents for which
board.hasL4Contribution(instance.original(), targetId) is true, much as addManaValueBasePtEntries uses the permanents
March of the Machines animated in layer 4, and remove the printed type and self-animation tests from the handler. The
static-bonus assembly in GameQueryService already skips the handler when there is no layer 4 contribution.

The failing tests are in AnimateArtifactTest: "Enchanting an artifact that already animated itself doesn't change its
power and toughness", "Enchanting a crewed Vehicle leaves it with its printed power and toughness" and "A creature card
that is only a Treasure artifact is animated with P/T equal to its mana value". They were not run during the review; the
defect was confirmed by reading the code.

---

## 317. Animate Dead and Dance of the Dead stay attached to a permanent that is no longer a creature

**Found:** 2026-12-22, card review of 5ED 140 (Animate Dead).

Once its enters ability has resolved, Animate Dead (5ED 140) has "enchant creature put onto the battlefield with this
Aura." If the enchanted permanent stops being a creature, for example because Song of the Dryads makes it a Forest land,
it is an illegal object for that enchant ability. CR 303.4c and CR 704.5m then put the Aura into its owner's graveyard,
and its delayed ability has the permanent's controller sacrifice it.

Instead nothing happens. AuraAttachmentService.illegalAttachmentReason checks an Aura's enchant restriction only through
the target filter its card declares. The AnimateDead and DanceOfTheDead constructors declare no target group, because
the spell targets a graveyard card through ReturnCardFromGraveyardEffect, so getDeclaredTargetFilter returns null and
the method reports the attachment as legal. canEnchant in the same class does treat a missing filter as "enchant
creature", so the two methods disagree.

The likely fix is for illegalAttachmentReason to require a creature host when the Aura has
LinkedChoice.PUT_ONTO_BATTLEFIELD set by its enters ability, and to require that host to be the linked permanent, as
canEnchant already does.

The failing test is AnimateDeadTest, "Animate Dead is put into the graveyard and the permanent is sacrificed when it
stops being a creature".

---

## 319. Animate Dead's and Dance of the Dead's sacrifice ability is a printed ability instead of a delayed one, so it is lost with the Aura's abilities and triggers before it should exist

**Found:** 2026-12-22, card review of 5ED 140 (Animate Dead).

"When this Aura leaves the battlefield, that creature's controller sacrifices it" is part of the enters ability of
Animate Dead (5ED 140). The official ruling of 2016-06-08 calls it a delayed triggered ability. It is created when the
enters ability resolves (CR 603.7a), and from then on it doesn't depend on the Aura still having its abilities. If the
Aura leaves before the enters ability resolves, the delayed ability never triggers.

The AnimateDead and DanceOfTheDead constructors instead add it as a separate printed ability with
addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), ...). TriggerIndex.departedPermanentCandidates skips a
permanent's printed abilities when it had lost them as it left. If Song of the Dryads turns Animate Dead into a Forest,
which removes its printed abilities (CR 305.7), and the Forest is then destroyed, nothing triggers and the returned
creature stays on the battlefield. In the other direction, destroying Animate Dead in response to its enters ability
puts a sacrifice ability on the stack that shouldn't exist. It finds no linked creature and does nothing, but it is an
extra object on the stack.

The likely fix is for ReanimateEnchantedCreatureCardEffectHandler, or a step after it in the same enters ability, to
register a delayed triggered ability about the Aura leaving the battlefield that sacrifices the returned creature, and
for both cards to drop the printed trigger. TriggerIndex already matches delayed abilities about a departed permanent
through delayedAbilitiesAbout.

The failing tests are in AnimateDeadTest: "The creature is sacrificed when Animate Dead leaves after having lost its
abilities" and "No sacrifice ability triggers when Animate Dead leaves before its enters ability resolves (CR 603.7a)".

---

## 320. A discarded card with madness granted by Falkenrath Gorger isn't seen as having madness, so Anje Falkenrath doesn't untap

**Found:** 2026-12-22, card review of SLD 1874 (Anje Falkenrath).

Anje Falkenrath (SLD 1874, C19 37) says "Whenever you discard a card, if it has madness, untap Anje Falkenrath."
Falkenrath Gorger says "Each Vampire creature card you own that isn't on the battlefield has madness. The madness cost
is equal to its mana cost." A Vampire creature card its owner discards while controlling Gorger therefore has madness,
both in hand and in the exile zone the discard puts it into, and Anje must untap.

The engine exiles the card for madness, but Anje's ability never triggers. The card's trigger is filtered with
CardKeywordPredicate(Keyword.MADNESS), which LibraryTriggers.discardedCardMatches evaluates through
PredicateEvaluationService.matchesCardPredicate. The CardKeywordPredicate branch there checks the card's own keywords,
the perpetual keyword maps, and special cases for granted convoke and flash. It has no case for madness. Gorger's grant
is a GrantMadnessEqualToManaCostEffect that only GameQueryService.findGrantedMadnessCost reads, and the only caller of
that method is GraveyardService.discardCardFor.

The likely fix is to have the CardKeywordPredicate branch treat Keyword.MADNESS as granted when
GameQueryService.findGrantedMadnessCost finds a grant for the card and its owner, as it already does for convoke. Anje's
"if it has madness" is also an intervening "if" clause (CR 603.4), checked again as the ability resolves, while the
trigger filter is judged only when the card is discarded. With printed madness this makes no difference, but once
granted madness is recognized, the ability should do nothing if Gorger has left the battlefield before it resolves,
because Gorger's rulings say the card then no longer has madness. The fix should therefore also add that second check.

The failing test is AnjeFalkenrathTest, "Discarding a Vampire card given madness by Falkenrath Gorger untaps Anje
Falkenrath". It was not run during the review; the defect was confirmed by reading the code.

---

## 321. Annie Flash, the Veteran returns a card from your graveyard when an opponent cast it and it enters under your control

**Found:** 2026-12-22, card review of OTJ 190 (Annie Flash, the Veteran).

Annie Flash, the Veteran (OTJ 190) says "When Annie Flash enters, if you cast it, return target permanent card with mana
value 3 or less from your graveyard to the battlefield tapped." The intervening "if" (CR 603.4) requires that the
ability's controller cast the spell. If an opponent casts Annie Flash and it enters under your control because of Gather
Specimens, you didn't cast it, so the ability must not trigger.

The engine triggers it anyway. The AnnieFlashTheVeteran constructor uses new WasCast(), whose byController component is
false. For that form, ConditionEvaluationService only checks Permanent.isCast() and never compares the caster with the
ability's controller. StackResolutionService.createEnteringPermanent does record the caster with setCastControllerId,
but only the byController form of the condition reads it.

The likely fix is to use new WasCast(true) in AnnieFlashTheVeteran, as Zacama, Primal Calamity, Iridescent Tiger and
Sigardian Savior do. Other cards also construct WasCast without the argument, and those whose Oracle text says "if you
cast it" should be checked at the same time; they were not reviewed here. Entry 198 describes a similar result for Alex
Wilder, Runaway, but that comes from a permanent filter on that card, and fixing it would not change this condition.

The failing test is AnnieFlashTheVeteranTest, "Doesn't return a card when an opponent cast Annie and it enters under
your control". It was not run during the review; the defect was confirmed by reading the code.

---

## 322. Annie Joins Up doesn't double the dies ability of a legendary creature that leaves the battlefield at the same time as it

**Found:** 2026-12-22, card review of OTJ 191 (Annie Joins Up).

Annie Joins Up says "If a triggered ability of a legendary creature you control triggers, that ability triggers an
additional time." Leaves-the-battlefield abilities look back in time, using the existence of abilities and the
appearance of objects immediately prior to the event (CR 603.10, 603.10a), and the number of times an ability triggers
is determined as it triggers (CR 603.2d). When Planar Cleansing destroys Annie Joins Up and Kokusho, the Evening Star
together, Kokusho's dies ability must therefore trigger twice. Teysa Karlov's official rulings state the same for a
creature dying at the same time as Teysa.

The engine makes it trigger only once. GameQueryService.countAdditionalTriggeredAbilityTriggers collects its static
sources from the battlefields and, when a creature is dying, adds only the permanents in
GameData.simultaneousDyingCreatures. PermanentRemovalService.performSimultaneousRemovals and DepartureService.publish
put a permanent in that map only if it was a creature, and the zone changes are matched against triggers after the whole
batch has left. Annie Joins Up is an enchantment, so it is in neither place and its AdditionalTriggeredAbilityEffect
isn't counted. Any other noncreature permanent with this effect goes through the same code.

The likely fix is to read GameData.simultaneousDyingPermanents and simultaneousDyingPermanentControllers there instead
of the creature-only maps, keeping the check that skips permanents still on the battlefield. The sibling methods
countAdditionalCreatureDeathTriggeredAbilityTriggers and countAdditionalCreatureDeathTriggeredAbilityTriggersForEmblem
also read the creature-only map and should be checked for noncreature sources at the same time.

The failing test is in AnnieJoinsUpTest: "Annie Joins Up doubles the dies trigger of a legendary creature destroyed at
the same time as it". It was not run during the review; the defect was confirmed by reading the code.

---

## 323. Annul and other spells that target by a spell's card type ignore types granted to spells, so a creature spell that Encroaching Mycosynth makes an artifact can't be targeted

**Found:** 2026-12-22, card review of MRD 29 (Annul).

Annul (MRD 29) says "Counter target artifact or enchantment spell." Encroaching Mycosynth (ONE 47) makes permanent
spells its controller controls artifacts in addition to their other types, and Biotransference (40K 30) does the same
for creature spells. Such an effect applies at any given moment to whatever its text indicates (CR 611.3a), so an Auriok
Bladewarden spell cast by a player who controls Encroaching Mycosynth is an artifact spell and a legal target for Annul.

The engine rejects the target with "Target must be an artifact or enchantment spell." The StackEntryCardTypeInPredicate
branch of TargetLegalityService.matchesSeenEntry, reached through matchesStackEntryPredicate, checks a spell with
stackEntry.getCard()::hasType, which reads only the card's own types. The StackEntryTypeInPredicate branch of the same
method calls GameQueryService.cardHasType and counts the granted type, which is why Halt Order can counter the same
spell. PredicateEvaluationService.matchesSeenEntry has the same plain hasType check for StackEntryCardTypeInPredicate.
Other cards that use this predicate to look for artifact spells, such as Artifact Blast, share the defect.

The likely fix is to call gameQueryService.cardHasType with the entry's card, each type, the game data and the entry's
controller in both branches when the entry is a spell. The existing handling of an ability's source permanent can stay,
and a spell cast face down must keep being judged by its face-down characteristics with any granted types added. Entry
189 mentions the same branch, but for the characteristics of Omen spells, not for granted types; entry 232 is the same
kind of mistake in the discard code.

The failing test is in AnnulTest: "Counters a creature spell that Encroaching Mycosynth makes an artifact". It was not
run during the review; the defect was confirmed by reading the code.

---

## 324. Choosing several cards to return from your graveyard to your hand makes them leave one at a time, so "one or more cards leave your graveyard" abilities trigger more than once

**Found:** 2026-12-22, card review of LCI 90 (Another Chance).

Another Chance (LCI 90) reads "Return up to two creature cards from your graveyard to your hand." That is one action
taken on several objects, so the cards are returned simultaneously (CR 608.2f). An ability triggers only once each time
its trigger event occurs (CR 603.2c), so Attuned Hunter's "Whenever one or more cards leave your graveyard during your
turn" must trigger once. The official ruling on Chalk Outline (2024-02-02) says the same: if multiple creature cards
leave your graveyard at the same time, its ability triggers only once.

The engine returns the cards one at a time. ReturnCardsFromControllerGraveyardToHandEffectHandler.resolve queues a
PendingGraveyardReturnChoice and calls GraveyardReturnSupport.beginNextGraveyardReturnFromQueue, which opens no
graveyard-leave batch. After each answer, GraveyardChoiceHandlerService removes the chosen card from the graveyard and
puts it into the hand at once, before the next choice is offered. RulesEventLog.emit closes a batch of its own for each
move made outside an open batch, so a TriggerOptions.ONE_OR_MORE ability sees two events and triggers twice. The same
handler's automatic path, used for a mandatory return when no choice is needed, does wrap its moves in
beginGraveyardLeaveBatch and endGraveyardLeaveBatch, so only the path with choices is wrong. Other cards that use
ReturnCardsFromControllerGraveyardToHandEffect with a choice of several cards share the defect.

The likely fix is for the handler to call GraveyardReturnSupport.beginGraveyardReturnQueueAsOneEvent instead, as
ReturnUpToOneCardOfEachManaValueFromGraveyardToHandEffectHandler already does for Seasons Past. That keeps one batch
open until the queue runs out.

The failing test is in AnotherChanceTest: "Two returned cards leave the graveyard as one event, so a "one or more cards"
ability triggers once (CR 603.2c)". It has not been run; the defect was confirmed by reading the code.

---

## 325. A permanent spell that chooses a card name as it enters loses its cast information, so Containment Priest exiles it although it was cast

**Found:** 2026-12-22, card review of DMU 2 (Anointed Peacekeeper).

Anointed Peacekeeper (DMU 2) says "As this creature enters, look at an opponent's hand, then choose any card name." That
is a replacement effect (CR 614.1c) whose choice is made before the permanent enters (CR 614.12a), and it doesn't change
that the permanent was cast. Containment Priest (M21 13) exiles only a nontoken creature that wasn't cast, so a cast
Peacekeeper must enter normally. Abilities of a permanent can also reference information about the spell that became it
(CR 400.7d).

Instead Containment Priest exiles it. StackResolutionService.resolveCreatureSpell calls beginChooseCardNameOnEnter and
returns before it reaches createEnteringPermanent, the only place that copies the cast information from the stack entry
to the permanent. No prepared permanent is passed to PlayerInputService.beginCardNameChoice, so when the name is chosen
CardNameContinuation.enterWithName builds the permanent with new Permanent(card) and places it. Permanent.isCast() stays
false, and BattlefieldPlacementService.exileUncastEnteringCreatureApplies then applies the exile replacement.

The caster, the zone the spell was cast from, the mana spent on it, and the counters, keywords and abilities granted to
the spell are dropped for the same reason. A copy of such a spell also skips becomeTokenFromCopiedSpell. The artifact,
enchantment, Aura and planeswalker paths of StackResolutionService that call beginChooseCardNameOnEnter return early in
the same way, so other cards with ChooseCardNameOnEnterEffect, such as Meddling Mage and Phyrexian Revoker, share the
defect. Entry 247 describes the same loss for spells that enter as a copy, but that happens in CloneService and needs
its own fix.

The likely fix is to build the permanent with createEnteringPermanent before the name choice begins and pass it as the
choice's prepared permanent, together with the resolving stack entry, so that enterWithName places that permanent with
the spell's cast context. enterWithName also uses the absence of a prepared permanent to decide whether the permanent
was cast from hand, so that check must be changed at the same time.

The failing test is in AnointedPeacekeeperTest: "A cast Peacekeeper enters under Containment Priest because it was
cast". It was not run during the review; the defect was confirmed by reading the code.

---

## 326. A copy of a permanent that taxes activated abilities of sources with the chosen name doesn't tax the abilities of permanents with that name

**Found:** 2026-12-22, card review of DMU 2 (Anointed Peacekeeper).

Anointed Peacekeeper (DMU 2) says "Activated abilities of sources with the chosen name cost {2} more to activate unless
they're mana abilities." A Clone that is a copy of it has that ability (CR 707.2), and the copied choice and the copied
tax are linked to one another on the Clone (CR 707.7). The Clone must therefore add {2} to the total cost of abilities
of sources with the name chosen for the Clone (CR 601.2f, 602.2b).

The engine adds nothing when the source of the ability is a permanent. CastingCostService.activationTax builds the
filter context with only withSourceCardId(perm.getOriginalCard().getId()) and the source's controller. For
PermanentHasSourceChosenNamePredicate, PredicateEvaluationService then has no source permanent id and falls back to
findPermanentByCurrentCardId, which compares that id with p.getCard().getId(). PermanentCopierService.applyCloneCopy
gives a copy a new Card with its own id, so for a copy the current card's id differs from the original card's id. No
source is found, the chosen name is read as missing and the predicate is false. The spell tax and the tax on cards
outside the battlefield pass the source permanent's id and aren't affected.

CastingCostService.getActivatedAbilityTaxByController builds its context the same way. Skyseer's Chariot has the same
kind of tax, so a copy of it, for example by Sculpting Steel, is affected too. For Peacekeeper the defect is currently
hidden by entry 200, because a Clone of it isn't asked for a name, but it remains once that entry is fixed.

The likely fix is to add the taxing permanent's id to the filter context with withSourcePermanentId(perm.getId()) in
activationTax and getActivatedAbilityTaxByController, and in the other cost methods of CastingCostService that identify
their source only by its original card's id.

The failing test is in AnointedPeacekeeperTest: "A Clone copying Peacekeeper taxes abilities of sources with the name
chosen for the Clone". It sets the Clone's chosen name directly so that it doesn't depend on entry 200. It was not run
during the review; the defect was confirmed by reading the code.

---

## 330. Anrakyr the Traveller never offers a modal double-faced card whose back face is an artifact

**Found:** 2026-12-22, card review of 40K 28 (Anrakyr the Traveller).

Anrakyr the Traveller says "you may cast an artifact spell from your hand or graveyard by paying life equal to its mana
value rather than paying its mana cost." A player casting a modal double-faced card chooses which face they are casting
(CR 712.8b), and only that face is evaluated to determine if it can be cast (CR 712.8c). Halvar, God of Battle // Sword
of the Realms may therefore be cast as Sword of the Realms, a legendary artifact with mana value 2, by paying 2 life.
Halvar himself may not be cast this way, as he isn't an artifact.

MayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValueEffectHandler.resolve filters the hand and graveyard with
isEligibleArtifact and canPayLife, which read only the card's front face. A card with a nonartifact front face is never
offered. MayCastHandlerService.handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue repeats the same
front-face checks when the offer is accepted. The later castForLifeThroughSession does add a back face that is an
artifact, but such a card never gets there. For the same reason, a card whose two faces are both castable artifacts is
judged by the front face's mana value, even when only the back face is affordable.

The likely fix is to judge each spell face (MayCastHandlerService.spellFaces) by its own card types, including types
granted to it, and by its own mana value, both when the offer is made and when it is accepted. castForLifeThroughSession
must then stop admitting the front face unconditionally through its "face == card" test, or Halvar himself would become
castable. Tergrid, God of Fright and Cosima, God of the Voyage are affected in the same way.

The failing test, added from reading the code and not run, is AnrakyrTheTravellerTest, "A modal double-faced card's
artifact back face can be cast for life equal to that face's mana value".

---

## 331. A spell with mana value 0 can't be cast by paying life equal to its mana value while its caster can't pay life

**Found:** 2026-12-22, card review of 40K 28 (Anrakyr the Traveller).

CR 119.4b says that players can always pay 0 life, even if an effect says players can't pay life. Platinum Emperion's
reminder text says the same: "You can't pay any amount of life except 0." An artifact with mana value 0, such as an
unkicked Everflowing Chalice, can therefore be cast with Anrakyr the Traveller's ability while its controller has
Platinum Emperion, or while Yasharn, Implacable Earth stops players from paying life to cast spells.

The engine refuses it. MayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValueEffectHandler.canPayLife requires
canPlayerLoseLife and canPayLifeForCosts whatever the amount, so the card isn't offered.
MayCastHandlerService.canPayManaValueLife and CastingCostService.canPayLifeEqualToManaValue, which the cast itself goes
through, have the same unconditional checks. The graveyard permission branch in CastLegality that pays life equal to
mana value is written the same way, and so are the life checks for library-top and graveyard casts in
SpellCastingService, so other cards with this alternative cost, such as Bolas's Citadel, are likely affected too.

The likely fix is one shared check that returns true when the amount is 0 and otherwise requires enough life and no
prohibition, used by all of these places.

The failing test, added from reading the code and not run, is AnrakyrTheTravellerTest, "An artifact with mana value 0
can be cast by a player who can't pay life".

---

## 333. Triggered abilities can't target a creature that only can't be the target of spells

**Found:** 2026-12-22, card review of 5ED 72 (Anti-Magic Aura).

Anti-Magic Aura (5ED 72) says "Enchanted creature can't be the target of spells and can't be enchanted by other Auras."
A triggered ability isn't a spell: a spell is a card on the stack (CR 112.1), while a triggered ability chooses its
targets as it is put on the stack (CR 115.1d, 603.3d). Man-o'-War's enters ability may therefore target the enchanted
creature. Dense Foliage's "Creatures can't be the targets of spells" works the same way.

TargetLegalityService.checkTriggeredPermanentTargetableReason calls checkSpellProtection with sourceIsSpell set to
false, but checkSpellProtection consults that flag only for the color restrictions and protection from colored spells.
It then calls GameQueryService.cantBeTargetedByAnySpell unconditionally and reports that the creature can't be the
target of spells. The collectors of triggered ability targets, among them TriggerTargetCollector, ETBTokenTargetService
and TriggeredAbilityQueueService, leave the creature out of the offered targets. If it is the only possible target, the
ability is lost. Activated abilities use another check and aren't affected.

The likely fix is to apply the cantBeTargetedByAnySpell check in checkSpellProtection only when sourceIsSpell is true.
The cantBeTargetedByAuraSpells check at the end of the same method is about Aura spells and needs the same condition,
because it currently also blocks triggered abilities whose source is an Aura.

The failing test is AntiMagicAuraTest, "A triggered ability can target the enchanted creature". It was not run when this
was written.

---

## 334. A spell that distributes counters can target a creature that can't be the target of spells

**Found:** 2026-12-22, card review of 5ED 72 (Anti-Magic Aura).

Anti-Magic Aura (5ED 72) says the enchanted creature can't be the target of spells. Spoils of War (ICE 164) says
"Distribute X +1/+1 counters among any number of target creatures." Its targets are chosen as it is cast and must be
legal (CR 601.2c), so the enchanted creature can't be among them.

The targets of such a spell are announced through the counter assignments. The branch of SpellCastingService that
handles a chosen counter distribution validates each of them with
TargetLegalityService.validatePermanentTargetableBySpell. That method checks untargetableReason, protection from the
spell's colors and protection from the source, but it never asks GameQueryService.cantBeTargetedByAnySpell, so casting
the spell with the enchanted creature as a target is accepted. The spell-color restrictions checked by
cantBeTargetedBySpellColor and hexproof from a color are absent from the method as well. Spells that divide damage use
checkSpellPermanentTargetableReason and reject the creature correctly.

The likely fix is for the counter distribution branch to use checkSpellPermanentTargetableReason, as the divided damage
branches do, and to remove validatePermanentTargetableBySpell, which has no other caller.

The failing test is AntiMagicAuraTest, "A spell that distributes counters can't target the enchanted creature". It was
not run when this was written.

---

## 336. Antique Collector's death ability shuffles away and investigates for a creature in an opponent's graveyard, though it must be in your graveyard

**Found:** 2026-12-22, card review of YMID 46 (Antique Collector).

Antique Collector (YMID 46) perpetually gives creatures you control "When this creature dies, you may shuffle it into
its owner's library if it's in your graveyard. If you do, investigate." A creature you control but an opponent owns goes
to that opponent's graveyard when it dies. It isn't in your graveyard, so it can't be shuffled and you don't
investigate.

Instead you are offered the shuffle and, after accepting, get a Clue. The AntiqueCollector constructor wraps the
MayEffect in a ConditionalEffect with SourceCardInGraveyard. ConditionEvaluationService.isSourceCardInGraveyard looks
for the card in every player's graveyard and never compares the graveyard's owner with the ability's controller.
ShuffleSelfFromGraveyardIntoLibraryEffectHandler.resolve then finds the card in the opponent's graveyard and shuffles it
into that player's library.

The likely fix is a form of the condition that requires the graveyard to be the controller's, used by this card. The
existing condition should keep its meaning for cards such as Academy Rector, whose "you may exile it" doesn't care whose
graveyard the card is in.

The failing test is AntiqueCollectorTest, "A creature you control but don't own can't be shuffled from its owner's
graveyard". It was not run during the review; the defect was confirmed by reading the code.

---

## 337. An Antique Collector that enters again doesn't give creatures a second instance of its perpetual death ability

**Found:** 2026-12-22, card review of YMID 46 (Antique Collector).

Antique Collector (YMID 46) says "When this creature enters, creatures you control perpetually gain" a death ability.
Each time the enters ability resolves, those creatures gain the ability again. Under CR 113.2c, if an object has
multiple instances of the same ability, each instance functions independently. A creature that gained it twice must
therefore trigger twice when it dies.

If the same Antique Collector card enters twice, for example because of Cloudshift, or its enters ability triggers an
additional time, the second grant does nothing and the creature triggers only once. For a set of creatures,
PerpetuallyGrantTriggeredAbilityToTargetCreatureEffectHandler.resolve calls GameData.grantPerpetualAbilityOnce, which
skips an ability equal to one the card already has. The ability object belongs to the Antique Collector card, so its
repeated grants are equal. Two different Antique Collector cards do stack, but only because the Clue's ActivatedAbility
inside the granted ability has no value equality and so differs between cards.

The likely fix is to call GameData.grantPerpetualAbility in that branch, as the targeted branch of the same handler
already does, and to correct the Javadoc of PerpetuallyGrantTriggeredAbilityToTargetCreatureEffect, which says a card
that already has the ability doesn't get it again.

The failing test is AntiqueCollectorTest, "The same Antique Collector entering again grants a second instance of the
death ability". It was not run during the review; the defect was confirmed by reading the code.

---

## 338. A copy of a card that is cast from exile or a graveyard counts as not cast for "if this spell was cast from anywhere other than your hand"

**Found:** 2026-12-22, card review of SOS 7 (Antiquities on the Loose).

Antiquities on the Loose (SOS 7) says "Then if this spell was cast from anywhere other than your hand, put a +1/+1
counter on each Spirit you control." When an effect tells a player to cast a copy of a card, the copy is created in the
zone the card is in and is then really cast, following the rules for casting spells (CR 707.12). This differs from a
copy of a spell put onto the stack, which isn't cast (CR 707.10). If Shiko, Paragon of the Way exiles Antiquities on the
Loose from its controller's graveyard and that player casts the copy, the spell was cast from exile, so each Spirit they
control, Shiko included, must get a +1/+1 counter.

The engine puts no counters. SpellCastingService.stampExileCast marks the spell as both a copy and a cast copy, with
exile as its source zone. ConditionContext.forStackEntry then fills copiedSpell from StackEntry.isCopy() alone and
ignores isCastCopy(). The CastNotFromHand case of ConditionEvaluationService requires copiedSpell to be false, so the
condition fails for the cast copy. The CastFromZone and WasCast cases in the same method read the same flag, so spells
that ask whether they were cast, or cast from a particular zone, are affected in the same way. Otterball Antics, See the
Truth and Twinned Vision also use CastNotFromHand.

The likely fix is for ConditionContext.forStackEntry to pass entry.isCopy() && !entry.isCastCopy() as copiedSpell, the
distinction StackEntry.manaSpentToCastThisSpell and StackResolutionService.createEnteringPermanent already make. The
other condition in ConditionEvaluationService that reads copiedSpell should be checked against that meaning. Copies put
onto the stack without being cast stay excluded.

The failing test is AntiquitiesOnTheLooseTest, "A copy of the card that is cast from exile puts counters on each Spirit
you control". It has not been run yet.

---

## 339. "Players have no maximum hand size" overrides a maximum hand size set by an effect with a later timestamp

**Found:** 2026-12-22, card review of VIS 141 (Anvil of Bogardan).

Anvil of Bogardan says "Players have no maximum hand size." CR 613.11 applies effects that modify a player's maximum
hand size in timestamp order. Anvil's 2009-10-01 ruling gives the example: if Null Profusion ("Your maximum hand size is
two") enters first and Anvil second, its controller has no maximum hand size, but if they enter in the opposite order,
the maximum hand size is two.

The engine gives that player no maximum hand size in both orders. TurnCleanupService.hasNoMaximumHandSize compares
timestamps with latestHandSizeSettingStamp only for a GrantNoMaximumHandSizeEffect on the player and for a
NoMaximumHandSizeEffect that is a static ability of a permanent the player controls (Spellbook). Its later loop over all
battlefields returns true for any active PlayersHaveNoMaximumHandSizeEffect without looking at timestamps, and the check
of face-up planar objects does the same. The set value of two that getMaxHandSize would compute is therefore never used.
The other cards with PlayersHaveNoMaximumHandSizeEffect go through the same code: Folio of Fancies, Price of Knowledge,
The Second Doctor, The Lux Foundation Library and Stairs to Infinity.

The likely fix is to collect the newest timestamp among all the effects that remove the player's maximum hand size,
including PlayersHaveNoMaximumHandSizeEffect on any battlefield or face-up planar object, and to return true only if it
is newer than the stamp from latestHandSizeSettingStamp. The branches for emblems, for floating NoMaximumHandSizeEffect
and for effects granted through static bonuses also return true without a comparison and should use the same check.

The failing test is AnvilOfBogardanTest, "A later Null Profusion sets its controller's maximum hand size to two despite
an earlier Anvil".

---

## 340. An additional combat phase created during a combat that was itself added after a postcombat main phase is lost or uses up another added combat

**Found:** 2026-12-22, card review of MKM 186 (Anzrag, the Quake-Mole).

Anzrag, the Quake-Mole says "Whenever Anzrag becomes blocked, untap each creature you control. After this phase, there
is an additional combat phase." CR 500.8 adds each phase directly after the specified phase. If Full Throttle resolves
in a postcombat main phase, it adds two combat phases after that main phase. If Anzrag becomes blocked in the second of
them, one more combat phase must follow before the ending phase. If it becomes blocked in the first, two more must
follow.

AdditionalCombatPhaseEffectHandler.addCombatPhases counts combats created in a postcombat main phase in
additionalCombatPhasesAfterMain, with additionalCombatPhasesAfterMainReturnStep set to the end step, and combats created
during a combat phase in additionalCombatPhasesOnly. When a combat ends, TurnProgressionService.advanceStep first takes
a combat from additionalCombatPhasesOnly, decrementing it and setting the next step to beginning of combat. A separate
if/else-if then runs for the same transition. If additionalCombatPhasesOnly has just reached zero and
additionalCombatPhasesAfterMain is still positive, that is decremented too, so one combat uses up two queued ones. If
additionalCombatPhasesAfterMain is zero, the else-if overwrites the next step with
additionalCombatPhasesAfterMainReturnStep, so the turn goes to the end step and Anzrag's combat never happens. Any other
effect that creates a combat phase with no main phase during such a combat, such as Aurelia, the Warleader, goes through
the same code.

This is a different transition from the documented defect about a combat/main phase pair and additional combats created
in the same postcombat main phase, which is a double decrement as the main phase ends. Making only that branch
conditional would not fix this one. The likely fix is to run the additionalCombatPhasesAfterMain and return-step
branches at end of combat only when no combat was taken from additionalCombatPhasesOnly in that transition, or to keep
all added phases in one ordered queue with the most recently created first, which would fix both.

The failing test is AnzragTheQuakeMoleTest, "Anzrag's additional combat still happens when it is blocked in the last
combat Full Throttle added after a postcombat main phase".

---

## 341. Apathy untaps the creature it is attached to on resolution instead of the creature it enchanted when its upkeep ability triggered

**Found:** 2026-12-22, card review of WTH 33 (Apathy).

Apathy (WTH 33) says "At the beginning of the upkeep of enchanted creature's controller, that player may discard a card
at random. If the player does, untap that creature." "That creature" is the enchanted creature named by the trigger
condition. If Apathy is attached to a different creature while the ability is on the stack, the ability must still untap
the original creature.

The Apathy card class builds the reward as new UntapPermanentsEffect(Subjects.attached()).
SubjectResolutionService.attachedId reads the source's current host while the Aura is on the battlefield, so after
Enchantment Alteration moves Apathy in response, the player discards a card, the original creature stays tapped and the
new host is untapped. If Apathy only leaves the battlefield, its last known host is used and the result is correct.

The likely fix is to use Subjects.attachedAtTrigger() in Apathy, as Paroxysm and Curse Artifact do. Its Javadoc in
PermanentSubject.AttachedAtTrigger describes this wording, and RulesEventPipeline already records the host on the stack
entry for step triggers.

The failing test is ApathyTest, "Moving Apathy in response still untaps the creature it enchanted when the ability
triggered". It was not run when this entry was written.

---

## 342. Cards that should stay in exile are also put on the bottom of the library when the creature chosen from among them opens a choice as it enters

**Found:** 2026-12-22, card review of MKM 111 (Anzrag's Rampage).

Anzrag's Rampage (MKM 111) exiles the top X cards of its controller's library and lets them put a creature card exiled
this way onto the battlefield. The other cards stay in exile. Nothing on the card puts them back into the library,
whatever happens to the creature that enters.

LibraryChoiceHandlerService.handleLibraryCardChosen places the chosen creature and then checks whether its entry opened
another prompt. One such prompt is the legend rule choice (CR 704.5j) that the same method opens through
LegendRuleService.checkLegendRule. If a prompt is open, the method handles the remaining source cards early and returns.
That early branch knows only restToHand and the bottom of the library: every other case adds the cards to
GameData.pendingLibraryBottomReorders. The restToExile and restToGraveyard branches further down are never reached. When
the prompt has been answered, InputCompletionService begins the queued request and
WarpWorldService.beginNextPendingLibraryBottomReorder adds the cards to the library. Anzrag's Rampage has already exiled
them, so each card is then in exile and in the library at once. An effect that exiles the rest only after the choice, or
that puts the rest into the graveyard, sends them to the wrong zone in the same way.

The likely fix is to make the early branch honour restToExile and restToGraveyard: leave cards that are already in exile
alone, exile or put into the graveyard the ones that are not there yet, and queue a bottom ordering only when the rest
really goes to the bottom.

The failing test is AnzragsRampageTest, "The rest stay in exile when the legend rule applies to the creature put onto
the battlefield". It has not been run; the defect was confirmed by reading the code.

---

## 343. A creature put onto the battlefield from looked-at or exiled library cards that "gains haste" loses haste at end of turn

**Found:** 2026-12-22, card review of MKM 111 (Anzrag's Rampage).

Anzrag's Rampage (MKM 111) says of the creature it puts onto the battlefield "It gains haste. Return it to your hand at
the beginning of the next end step." No duration is stated for haste, so the effect lasts until the end of the game (CR
611.2a). This matters when the return ability is countered, for example by Stifle, because the delayed ability triggers
only once (CR 603.7b). It also matters when the spell resolves during an end step, because the return then waits for the
next turn's end step (CR 513.2).

The single-pick battlefield branch of LibraryChoiceHandlerService.handleLibraryCardChosen handles the grantHaste flag by
adding a GrantKeywordEffect for haste with Duration.UNTIL_END_OF_TURN. The creature therefore has no haste from the next
turn on.

The likely fix is to grant haste with Duration.PERMANENT for cards that state no duration. The flag is shared by other
library effects, so each card that uses it should be checked, and the duration should be carried in the parameters if
any of them says "until end of turn".

The failing test is AnzragsRampageTest, "The creature keeps haste on later turns if the return ability is countered (CR
611.2a)". It has not been run; the defect was confirmed by reading the code.

---

## 344. The delayed return ability created by Anzrag's Rampage has the returned creature as its source instead of the spell

**Found:** 2026-12-22, card review of MKM 111 (Anzrag's Rampage).

Anzrag's Rampage (MKM 111) creates a delayed triggered ability that returns the creature to its controller's hand at the
beginning of the next end step. If a spell creates a delayed triggered ability, the source of that ability is that spell
(CR 603.7d). The ability on the stack must therefore have Anzrag's Rampage, a red sorcery, as its source.

LookAtTopCardsEffectHandler.resolveMayPutOntoBattlefield builds the LibrarySearchParams without a source permanent, as a
sorcery has none. When LibraryChoiceHandlerService.handleLibraryCardChosen schedules the return, it asks
delayedTriggerSourceCard for the source. That method returns null as soon as sourcePermanentId is null, before it looks
at the parked stack entry in GameData.pendingEffectResolutionEntry. The caller then falls back to the entering
permanent's card and id, so the ability is put on the stack as an ability of the creature. The exile at end step in the
same method uses the same lookup and has the same problem when a spell creates it.

The likely fix is to let delayedTriggerSourceCard return the card of pendingEffectResolutionEntry when there is no
source permanent, or to schedule both actions with DelayedPermanentActions.scheduleForResolution, which already takes
the source and controller from the resolving entry.

The failing test is AnzragsRampageTest, "The source of the delayed return ability is Anzrag's Rampage, not the creature
(CR 603.7d)". It has not been run; the defect was confirmed by reading the code.

---

## 346. A spell that chooses a creature type as it is cast is never asked for the type when it is cast step by step, so Aphetto Dredging can't be cast from the client

**Found:** 2026-12-22, card review of ONS 125 (Aphetto Dredging).

Aphetto Dredging (ONS 125) says "Return up to three target creature cards of the creature type of your choice from your
graveyard to your hand." Its official ruling (2004-10-04) says the creature type must be chosen before the targets. The
targets are announced as the spell is cast (CR 601.2c), so its caster has to be asked for the type during the cast,
before the targets.

The engine never asks. The client starts every cast with a BEGIN_CAST message, which
PlayCardRequestDispatchService.beginCast turns into a cast request with all its steps open and no chosenCreatureType.
CastAnnouncer.announceFace has no step for effects that implement CastTimeCreatureTypeChoiceEffect; the only creature
types it asks for are those of costs, ChooseCreatureTypeCost and BeholdCost. Its TARGETS step then finds the creature
cards in the graveyard. SpellCastingService.choosesGraveyardTargetsAsCast doesn't know
ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect and returns false, so CastTargetSupport.begin asks for a
target with no type chosen. When the cast is completed, SpellCastingService.validateCastTimeCreatureTypeChoice throws
"Must choose a creature type" because the request still has none. With no creature card in the graveyard no target is
asked, but the cast is refused in the same way.

Casts an effect makes while it resolves go through the same steps and fail too. A ReturnToHandEffect that chooses its
creature type as the spell is cast implements the same interface and has the same missing question. Only a request that
already carries chosenCreatureType works, which is what the AI and the existing tests send.

The likely fix is for CastAnnouncer.announceFace to ask for a creature type before the TARGETS step when an effect of
the spell requires a cast-time type choice and the request has none, and to keep the answer in
CastRequest.chosenCreatureType. The TARGETS step must then leave this effect's targets to the server's graveyard choice,
which already filters by the chosen type, and must judge targets on the battlefield by the chosen type.

The failing test is AphettoDredgingTest, "Cast step by step, it asks for the creature type before the targets". It was
not run during the review; the defect was confirmed by reading the code.

---

## 347. Aphetto Dredging can't be cast with no targets while cards in graveyards can't be targeted

**Found:** 2026-12-22, card review of ONS 125 (Aphetto Dredging).

Aphetto Dredging (ONS 125) returns up to three target creature cards of the chosen type. The player announces how many
targets they choose as they cast the spell (CR 601.2c), and a spell may allow zero targets to be chosen (CR 115.6). With
Ground Seal or Silent Gravestone on the battlefield no card in a graveyard can be targeted, but the spell can still be
cast with no targets.

The engine silently drops the cast when the graveyard has a creature card of the chosen type. In
SpellCastingService.handCastGraveyardTargets, the branch for ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect
counts the matching cards without asking GameQueryService.canGraveyardCardsBeTargeted. The count is above zero, so it
calls GraveyardTargetingService.handleUpToNGraveyardSpellTargeting and returns CHOICE_BEGUN. That method reads the
graveyard through targetableGraveyard, which returns null under the restriction, so it finds no candidates and returns
without opening a choice. The cast is then stopped with CastStoppedForGraveyardTargets, the card goes back to hand, and
the stored replay waits for an answer nobody was asked for.

Entry 136 describes the same kind of unchecked count for ReturnTargetCardsFromGraveyardToBattlefieldEffect. This is a
separate branch for a different effect, and the two places that entry proposes to change don't include it.

The likely fix is to count only targetable cards in this branch, treating the count as zero when
canGraveyardCardsBeTargeted returns false and leaving out cards that isLandCardTargetRestricted excludes. The existing
path for a count of zero then puts the spell on the stack with no targets. Having handleUpToNGraveyardSpellTargeting
report whether it opened a choice would protect every caller.

The failing test is AphettoDredgingTest, "Can be cast with no targets while cards in graveyards can't be targeted". It
was not run during the review; the defect was confirmed by reading the code.

---

## 348. Aplan Mortarium's Alien Angel tokens lose every card type except artifact, not just creature, when an opponent casts a creature spell

**Found:** 2026-12-22, card review of WHO 568 (Aplan Mortarium).

Aplan Mortarium (WHO 568) creates Alien Angel artifact creature tokens with "Whenever an opponent casts a creature
spell, this token isn't a creature until end of turn." The effect removes only the creature card type. Every other card
type the token has stays, and under CR 205.1a only the subtypes correlated with the removed card type go with it. With
Enchanted Evening on the battlefield ("All permanents are enchantments in addition to their other types"), the token
must become an artifact enchantment that isn't a creature.

The AplanMortarium constructor gives the token SetCardTypesUntilEndOfTurnEffect(Set.of(CardType.ARTIFACT),
Subjects.source()). The SetCardTypesUntilEndOfTurnEffect case in LayerSystemService calls overrideCardTypes with that
set, which replaces all the token's card types. Its timestamp is later than Enchanted Evening's, so the enchantment type
is wiped and the token is only an artifact until end of turn. Any other card type gained before the ability resolves is
lost the same way.

The likely fix is to use RemoveCardTypeFromTargetPermanentEffect(CardType.CREATURE, Subjects.source()), as Blink (WHO
116) does for the same token. The RemoveCardTypeFromTargetPermanentEffect case in LayerSystemService only calls
removeCardType and doesn't drop the creature subtypes. It should also call removeSubtypesOfLostCardTypes, or the token
would keep Alien and Angel while it isn't a creature, against CR 205.1a and the card's official ruling.

The failing test is in AplanMortariumTest: "A token that stops being a creature keeps the other card types it has
gained". It was not run during the review; the defect was confirmed by reading the code. The test "The tokens lose Alien
and Angel while they aren't creatures and regain them as the turn ends" in the same class guards the subtype part of the
fix.

---

## 349. Spectra Ward stops protection from other sources from removing Auras on the enchanted creature

**Found:** 2026-12-22, card review of NPH 2 (Apostle's Blessing).

Spectra Ward (M15 36) gives the enchanted creature protection from each color and says "This effect doesn't remove
Auras." CR 702.16n limits that exception to the protection the Aura itself gives: if the creature has other instances of
protection from the same quality, those instances affect Auras as normal. Spectra Ward's ruling of 2014-07-18 says the
same, that Spectra Ward is put into its owner's graveyard if the creature gains protection from white in another way. An
Aura with the quality of such another protection must be put into its owner's graveyard as a state-based action (CR
702.16c).

The engine keeps every Aura attached instead. The attachment check in AuraAttachmentService skips the protection test
for an Aura whenever hostHasAuraSafeProtection returns true, and that method returns true as soon as any permanent
attached to the host has a ProtectionFromColorsEffect with AuraRemoval.KEEPS_AURAS. It never asks whether the host also
has protection from the Aura that comes from somewhere else. The creature's printed protection, protection granted by an
Equipment and protection given until end of turn are all ignored for Auras while Spectra Ward is attached. This was
confirmed by reading the code.

With Apostle's Blessing (NPH 2) the case needs some setup, because the Blessing is white and can't target a creature
that already has Spectra Ward's protection. A creature enchanted by Pacifism gains protection from blue from the
Blessing, Spectra Ward then becomes attached to it, and Pacifism becomes blue. Pacifism must be put into its owner's
graveyard because of the protection from blue, but it stays attached.

The likely fix is to replace the early exit with a test of the host's protection that leaves out only the grants marked
KEEPS_AURAS. GameQueryService.hasProtectionFromAuraIgnoringOwnGrant already does this for one Aura's own grant by
excluding a source from the layer pass. The exclusion would have to cover every attached permanent with a KEEPS_AURAS
grant, so that two Spectra Wards still preserve each other.

The failing test is ApostlesBlessingTest, "The chosen protection removes an Aura that becomes that color while Spectra
Ward is attached". It was added from reading the code and has not been run locally.

---

## 350. A creature with several instances of training triggers only once when it attacks

**Found:** 2026-12-22, card review of VOW 185 (Apprentice Sharpshooter).

Training means "Whenever this creature and at least one other creature with power greater than this creature's power
attack, put a +1/+1 counter on this creature" (CR 702.149a), and if a creature has multiple instances of training, each
triggers separately (CR 702.149b). Apprentice Sharpshooter (VOW 185) has training printed on it, and Warrior's Resolve
(FIC 465) says "Creatures you control have training." With both on the battlefield, Apprentice Sharpshooter attacking
alongside a creature with greater power must trigger twice and get two +1/+1 counters.

Instead only one ability goes on the stack and the creature gets one counter. The training loop in
CombatAttackService.finishAttackerDeclaration only asks GameQueryService.hasKeyword whether the attacker has
Keyword.TRAINING and then calls putKeywordAttackAbility once. The battle cry, dethrone and double team loops in the same
method repeat that call for each instance reported by GameQueryService.triggerKeywordInstances. Training instances
aren't counted either: Keyword.TRAINING is missing from TRIGGER_INSTANCE_KEYWORDS in CharacteristicState, so
triggerKeywordInstances would report one for it. Every creature with more than one instance of training is affected,
including a token made by Torens, Fist of the Angels while its controller has Elder Arthur Maxson, and any creature
under two copies of Warrior's Resolve.

The likely fix is to add Keyword.TRAINING to CharacteristicState.TRIGGER_INSTANCE_KEYWORDS and to have the training loop
put the ability on the stack once for each instance returned by GameQueryService.triggerKeywordInstances, as the
dethrone loop does.

The failing test is ApprenticeSharpshooterTest, "Printed training and training granted by Warrior's Resolve trigger
separately". It was not run during the review; the defect was confirmed by reading the code.

---

## 351. Applied Geometry's token enters with its six +1/+1 counters instead of entering as a 0/0 and getting them afterwards

**Found:** 2026-12-22, card review of SOS 172 (Applied Geometry).

Applied Geometry (SOS 172) says "Create a token that's a copy of target non-Aura permanent you control, except it's a
0/0 Fractal creature in addition to its other types. Put six +1/+1 counters on it." These are two instructions followed
in the order written (CR 608.2c). The token enters as a 0/0, and the counters are put on it while it is already on the
battlefield. It isn't an "enters with" replacement effect (CR 614.1c). Enters abilities are checked against the
permanent as it exists immediately after it enters (CR 603.6a, 603.10), so Elemental Bond's "Whenever a creature you
control with power 3 or greater enters" must not trigger for a token whose copied values give it no other power bonus.

The AppliedGeometry constructor passes the six counters as the initialCounters of
CreateTokenCopyOfTargetPermanentEffect. TokenCopySupport.putPreparedTokenCopiesOntoBattlefield gives those to
Permanent.enterWithCounters before it calls putPermanentOntoBattlefield, and BattlefieldPlacementService adds them to
the counters the permanent enters with. The token is therefore a 6/6 when enters abilities are matched, and Elemental
Bond triggers. Evolve (CR 702.100a) compares power and toughness at the same moment and is affected in the same way. The
six counters are also merged with any counters the token enters with from other effects, so a counter replacement such
as Hardened Scales applies once to the total instead of once to each placement.

The likely fix is in the card class: create the copy without initial counters, then add a second spell effect in the
same target group's spell, PutCountersEffect on Subjects.createdThisResolution() with six +1/+1 counters, as
BodyOfResearch does for its Fractal token. TokenCopySupport already records the created tokens on the stack entry, so
that subject should find them. The initialCounters component itself is correct for cards that really say the token
enters with counters, such as Littjara Mirrorlake.

The failing test is AppliedGeometryTest, "The token enters as a 0/0 and gets its counters afterwards, so Elemental Bond
doesn't trigger". It was not run during the review; the defect was confirmed by reading the code.

---

## 354. April O'Neil, Hacktivist ignores card types granted to spells, so a creature spell that Encroaching Mycosynth makes an artifact counts as only one card type

**Found:** 2026-12-22, card review of TMT 29 (April O'Neil, Hacktivist).

April O'Neil, Hacktivist (TMT 29) says "At the beginning of your end step, draw a card for each card type among spells
you've cast this turn." Encroaching Mycosynth (ONE 47) makes permanent spells its controller controls artifacts in
addition to their other types, and such spells keep their prior card types (CR 205.1b). A Grizzly Bears spell cast by a
player who controls both is therefore an artifact creature spell, and if it is the only spell they cast that turn, April
should draw two cards.

The engine draws only one. AmountEvaluationService.countCardTypesAmongSpellsCastThisTurn goes through
GameData.getSpellsCastThisTurn and adds each card's getType() and getAdditionalTypes(), which are only the card's own
types. The cast record already keeps whether the spell was an artifact spell, printed or by a static grant:
SpellEvents.asCast fills SpellEvent.AsCast.artifact through GameQueryService.cardHasType, and
GameData.wasArtifactSpellWhenCastThisTurn reads it. The amount never uses that record. Biotransference, which does the
same for creature spells, is affected in the same way.

The likely fix is to record the spell's full set of effective card types in SpellEvent.AsCast as it becomes cast and to
have the amount join those sets, falling back to the card's own types when nothing was recorded. The types should not be
recalculated as April's ability resolves, because the granting permanent may have left by then. Reading the existing
artifact flag as well would fix the known artifact grants alone. The entries about Annul and about discarding an
artifact card describe the same kind of mistake in the stack-target and discard code, which this fix would not touch.

The failing test is in AprilONeilHacktivistTest: "A creature spell that Encroaching Mycosynth makes an artifact
contributes both card types". It was not run during the review; the defect was confirmed by reading the code.

---

## 356. Approach of the Second Sun cast with flashback goes into its owner's library instead of being exiled

**Found:** 2026-12-22, card review of AKH 4 (Approach of the Second Sun).

When Approach of the Second Sun (AKH 4) doesn't win the game, it puts itself into its owner's library seventh from the
top and its controller gains 7 life. If its flashback cost was paid, for example after Recoup gave it flashback, the
card must be exiled instead of being put anywhere else any time it would leave the stack (CR 702.34a). The controller
still gains 7 life.

ApproachOfTheSecondSunEffectHandler.resolve removes the spell from the stack and adds its card to the owner's library
without checking StackEntry.isCastWithFlashback(). It then sets spellMovedDuringResolution, so
StackResolutionService.handleSpellDisposition returns before it reaches its own flashback exile. The card ends up in the
library, where it can be drawn and cast again.

The likely fix is to exile the card in the handler when the spell was cast with flashback, preferably through a
spell-to-library routine shared with the other effects that already make this check, such as
PutTargetPermanentIntoLibraryNFromTopEffectHandler.putSpellIntoLibrary. The handler has no check for the engine's
flashforward replacement either, so that should be handled in the same place.

The failing test is ApproachOfTheSecondSunTest, "Cast with flashback, it is exiled instead of going into the library and
still gains 7 life". It has not been run yet.

---

## 357. Approach of the Second Sun wins the game when it was cast from another player's hand

**Found:** 2026-12-22, card review of AKH 4 (Approach of the Second Sun).

Approach of the Second Sun (AKH 4) wins only if it "was cast from your hand" and you've cast another spell with that
name this game. "Your" refers to the spell's controller (CR 109.5), so a spell cast from an opponent's hand, or one an
opponent cast from their own hand before you gained control of it, doesn't meet the condition. It should go into its
owner's library and its controller should gain 7 life.

ApproachOfTheSecondSunEffectHandler.resolve tests only that entry.getSourceZone() is Zone.HAND. A player who cast one
Approach earlier and then casts another from an opponent's hand with Sen Triplets therefore wins the game. So does a
player who cast two earlier and gains control of an opponent's Approach with Aethersnatch or Commandeer, because the
handler takes a count of two to mean this spell plus one other.

The likely fix is to use StackEntry.wasCastFrom(Zone.HAND), which already returns false when the spell's owner override
differs from its controller, and to keep the check that the spell isn't a copy.

The failing tests are ApproachOfTheSecondSunTest, "A second Approach cast from an opponent's hand does not win the game"
and "Gaining control of an opponent's Approach does not win for a player who cast two others". They have not been run
yet.

---

## 361. Arabella, Abandoned Doll counts creatures again for its life gain instead of using the same X as its damage

**Found:** 2026-12-22, card review of DSK 208 (Arabella, Abandoned Doll).

Arabella, Abandoned Doll (DSK 208) has "Whenever Arabella attacks, it deals X damage to each opponent and you gain X
life, where X is the number of creatures you control with power 2 or less." One X is defined for both instructions. CR
608.2h says that information an effect requires from the game is determined only once, when the effect is applied, and
the card's official ruling (2024-09-20) says the value of X is determined only once, as Arabella's ability resolves.

The constructor of ArabellaAbandonedDoll passes a plain PermanentCount to both
DealDamageEffect.to(Subjects.eachOpponent(), ...) and GainLifeEffect inside a SequenceEffect.
DealDamageEffectHandler.evaluatePlayerAmount and GainLifeEffectHandler.gainLife each evaluate it through
AmountEvaluationService, so the life gain counts the battlefield again after the damage has been dealt. Suppose the
opponent is at 12 life and the controller has Arabella and a Guul Draz Vampire, which is 1/1 until an opponent has 10 or
less life. The 2 damage puts the opponent at 10, the Vampire becomes 3/2, and the second count is 1. The controller
gains 1 life instead of 2.

The likely fix is to wrap the count in DeterminedOnce and share that amount between the two steps, as Essence Harvest
and Niv-Mizzet, Guildpact do. The value is then still read as the ability resolves, but only once. Alibou, Ancient
Witness has the same mistake in its own constructor and needs its own card fix.

The failing test is ArabellaAbandonedDollTest, "Gains the same X life as the damage dealt when that damage raises a
counted creature's power above 2". It has not been run yet.

---

## 362. A creature modified only by an Equipment or Aura that dies from the same combat damage it dealt to a player doesn't trigger "whenever a modified creature you control deals combat damage to a player"

**Found:** 2026-12-22, card review of SPM 123 (Araña, Heart of the Spider).

Araña, Heart of the Spider (SPM 123) says "Whenever a modified creature you control deals combat damage to a player,
exile the top card of your library. You may play that card this turn." A permanent is modified if it has one or more
counters on it, if it is equipped, or if it is enchanted by an Aura controlled by its controller (CR 700.9). An ability
triggers when a game event matches its trigger event (CR 603.2), and objects that exist immediately after the event are
checked to see whether it matched (CR 603.10). All combat damage is dealt simultaneously (CR 510.2), and state-based
actions are only checked afterwards, when a player would get priority (CR 704.3). An equipped trampling creature that
deals damage to the player and lethal damage is dealt to it in the same step is therefore still on the battlefield and
equipped when the damage is dealt, so the ability must trigger.

Instead nothing triggers. CombatDamageService emits the AFTER_STATE_BASED_ACTIONS stage of CombatDamageStepEvent after
performStateBasedActions, and CombatDamageTriggers.putAfterStateBasedActions collects these abilities in that stage. It
reaches collectAllyCombatDamageAbilities, which judges the trigger's filter on the damaging creature against the live
game state. The snapshot taken in the DEALT stage keeps the abilities of each permanent, but not whether the creature
was modified. By then StateBasedActionService has run removeOrphanedAuras, where AuraAttachmentService sets the
Equipment's attachedTo to null or puts the Aura into the graveyard, and the simultaneousDyingPermanents snapshots of the
departure have been cleared. GameQueryService.isModified then finds no attached Equipment or Aura and returns false. A
creature modified by a counter isn't affected in this way, because the counter stays on the Permanent object.

Other cards that use PermanentIsModifiedPredicate as the filter of a combat damage trigger, such as Kodama of the West
Tree, take the same path. This is separate from the entry about artifacts that became Equipment through an effect, which
concerns how isModified reads subtypes.

The likely fix is to judge the trigger filters during the DEALT stage, or to record in CombatDamageTriggers.Snapshot
which creatures matched each watcher's filter as the damage was dealt, and to use that result when the abilities are put
on the stack after state-based actions.

The failing test is AraAHeartOfTheSpiderTest, "An equipped trampling creature that dies as it deals combat damage to a
player still exiles a card". It was not run during the review; the defect was confirmed by reading the code.

---

## 363. A permanent that chooses a card type as it enters makes no choice when it is blinked, put onto the battlefield directly, or copied by a Clone

**Found:** 2026-12-22, card review of SPM 2 (Arachne, Psionic Weaver).

Arachne, Psionic Weaver (SPM 2) says "As Arachne enters, look at an opponent's hand, then choose a card type other than
creature." That is a replacement effect (CR 614.1c), and its choice is made before the permanent enters (CR 614.12a),
however the permanent comes to enter. It also applies to an object that enters as a copy of Arachne (CR 707.5).

The engine makes this choice only in StackResolutionService.beginChooseCardTypeOnEnter for a resolving permanent spell,
in GraveyardReturnSupport.putCardOntoBattlefield for a graveyard return, and in
BattlefieldEntryBatchSupport.beginCardTypeChoice for cards that enter through the entry batch. Every other entry goes
through BattlefieldEntryService.place, which calls only beginNativeCardNameChoice and then
BattlefieldPlacementService.place. Neither of them looks for ChooseCardTypeOnEnterEffect.
FlickerEffectHandler.returnAfterImmediateExile uses the batch only for Auras and copy-on-enter cards, so Arachne
returned by Cloudshift enters at once with no hand shown and no type chosen, and its cost increase never applies.
CloneService places a single copy through the same path. Other cards with this effect, such as Archon of Valor's Reach,
Serra's Emissary, Umori, the Collector, Stenn, Paranoid Partisan and Cloud Key, are affected too.

The likely fix is to start the card type choice in BattlefieldEntryService.place next to the card name choice, passing
the prepared permanent, and to skip it when the permanent already has a chosen type or enters face down. The callers
must not run the enters abilities before the answer, and the existing copies of this logic are best merged into one.
Entry 200 describes the same symptom for card name choices that show a hand, but its cause is the hand access check in
beginLandCardNameChoice, so fixing it doesn't fix this.

The failing test is ArachnePsionicWeaverTest, "Arachne returned from exile looks at the hand and chooses a new type
before entering". It was not run during the review; the defect was confirmed by reading the code.

---

## 364. A permanent spell that chooses a card type as it enters loses its cast information, so Containment Priest exiles it although it was cast

**Found:** 2026-12-22, card review of SPM 2 (Arachne, Psionic Weaver).

Arachne, Psionic Weaver (SPM 2) chooses a card type as it enters. That is a replacement effect (CR 614.1c) whose choice
is made before the permanent enters (CR 614.12a), and it doesn't change that the permanent was cast. Containment Priest
(M21 13) exiles only a nontoken creature that wasn't cast, so a cast Arachne must enter normally. Abilities of a
permanent can also reference information about the spell that became it (CR 400.7d).

Instead Containment Priest exiles it. StackResolutionService.resolveCreatureSpell calls beginChooseCardTypeOnEnter and
returns before it reaches createEnteringPermanent, which copies the cast information from the stack entry to the
permanent. beginChooseCardTypeOnEnter calls the overload of PlayerInputService.beginCardTypeOnEnterChoice that passes no
prepared permanent, so EnterChoiceContinuation.enterWithCardType builds the permanent with new Permanent(card) and
places it. Permanent.isCast() stays false, and BattlefieldPlacementService.exileUncastEnteringCreatureApplies then
applies the exile replacement. The zone the spell was cast from, the mana spent on it, and the counters, keywords and
abilities granted to the spell are dropped for the same reason.

The likely fix is to build the permanent with createEnteringPermanent before the type choice begins, pass it as the
choice's prepared permanent together with the resolving stack entry, and have enterWithCardType place it with the
spell's cast context. enterWithCardType also always reports the permanent as cast from hand to
processCreatureETBEffects, even for a graveyard return, and that should be corrected at the same time. Entry 325
describes the same loss for card name choices. That choice is completed separately in
CardNameContinuation.enterWithName, so both paths need the change and are best fixed together.

The failing test is ArachnePsionicWeaverTest, "A cast Arachne enters under Containment Priest because it was cast". It
was not run during the review; the defect was confirmed by reading the code.

---

## 366. Arachnus Spinner puts Arachnus Web onto the battlefield from the graveyard or library even when Weathered Runestone stops it from entering

**Found:** 2026-12-22, card review of M12 162 (Arachnus Spinner).

Arachnus Spinner (M12 162) puts a card named Arachnus Web from its controller's graveyard or library onto the
battlefield. Weathered Runestone (KHM 247) says nonland permanent cards in graveyards and libraries can't enter the
battlefield. A "can't" effect takes precedence over one that directs something to happen (CR 101.2), so the Web has to
stay where it is.

SearchZonesForCardNamedToBattlefieldEffectHandler.doResolve, which handles searches for a single card name, matches
cards by name only. It takes the graveyard match and calls BattlefieldEntryService.putPermanentOntoBattlefield without
asking GameQueryService.isCardBlockedFromEnteringFromZone. Library matches are offered the same way, and the
BATTLEFIELD_ATTACHED_TO_PERMANENT branch of LibraryChoiceHandlerService places the chosen card without the check.
BattlefieldPlacementService only stops blocked cards that come from exile. Entry 142 describes the missing library check
in resolveMultipleNames, the separate path for several names, and its fix would not change this one.

The likely fix is to leave out graveyard and library cards for which isCardBlockedFromEnteringFromZone returns true when
doResolve collects its matches, while still searching and shuffling a library the player chose to search.

The failing test is in ArachnusSpinnerTest: "With Weathered Runestone on the battlefield, a Web in the graveyard stays
there". It was not run when this was written.

---

## 368. A creature dealing combat damage to the monarch puts the "its controller becomes the monarch" ability on the stack twice

**Found:** 2026-12-22, card review of LTC 5 (Aragorn, King of Gondor).

Aragorn, King of Gondor (LTC 5) makes its controller the monarch, which brings the inherent ability "Whenever a creature
deals combat damage to the monarch, its controller becomes the monarch" (CR 726.2). An ability triggers only once each
time its trigger event occurs (CR 603.2c), so one creature dealing combat damage to the monarch must put exactly one
such ability on the stack.

CombatDamageService.finishCombatDamageStep calls updateMonarchFromCombatDamage twice for the same damage: once right
after the poison and toxic counters are applied, and again after state-based actions, just before
queueInitiativeTransferFromCombatDamage. The method used to set gameData.monarchPlayerId directly, so the second call
found that the monarch had already changed and did nothing. It now puts a triggered ability on the stack through
TriggeredAbilityStackService.putInherent and the monarch doesn't change until that ability resolves, so both calls queue
one. Every creature that damages the monarch therefore gives two abilities. With nothing in between, the second resolves
without effect, but if a player counters one of them, or the damaged player becomes the monarch again between the two
resolutions, the remaining ability still moves the monarchy.

The likely fix is to remove the first call and keep the one after state-based actions, which sits with the initiative
trigger and the other combat damage triggers and is covered by the reorderTriggersAPNAP call that follows. The other
cards that use the monarch share this path.

Failing test: AragornKingOfGondorTest, "One creature dealing combat damage to the monarch triggers the monarch's ability
only once".

---

## 371. A Clone that dies as a copy of Arashin Sovereign stays in the graveyard instead of being put on the top or bottom of its owner's library

**Found:** 2026-12-22, card review of DTK 212 (Arashin Sovereign).

Arashin Sovereign (DTK 212) says "When this creature dies, you may put it on your choice of the top or bottom of its
owner's library." A Clone that entered as a copy of it has this ability (CR 707.2). An ability that triggers when an
object moves to a public zone can find the new object it became there (CR 400.7e), so "it" is the physical Clone card in
its owner's graveyard, and that card must be put into its owner's library when the controller chooses to.

Instead the controller is asked and picks top or bottom, but the Clone card stays in the graveyard.
PermanentCopierService.applyCloneCopy gives the copying permanent a new Card with a fresh id, while the physical card
stays in Permanent.getOriginalCard(). TriggerIndex.departedPermanentCandidates names the temporary copied card as the
source of the printed death ability. PutSourceCardFromGraveyardIntoLibraryNFromTopEffectHandler.resolve then searches
the graveyards for entry.getCard().getId(), finds nothing and logs that the ability fizzles.

This has the same origin as the Academy Rector and Alabaster Dragon entries about copied death abilities, but this
handler does its own lookup and would stay wrong after those fixes. Other cards whose dies trigger uses
PutSourceCardFromGraveyardIntoLibraryNFromTopEffect, such as Undying Beast, Enigma Sphinx and Avenging Angel, are
affected in the same way when copied.

The likely fix is for the handler to use the original card of the source permanent snapshot when the ability triggered
as its own permanent left the battlefield, falling back to the entry's card otherwise, as
SubjectResolutionService.sourceObjectCard does. It should use that card for the graveyard lookup, the graveyard stay
comparison, the owner and the card added to the library.

The failing test is ArashinSovereignTest, "A Clone that died as a copy of Arashin Sovereign may be put on top of its
owner's library". It was not run during the review; the defect was confirmed by reading the code.

---

## 372. Exiling up to several target cards from a graveyard still exiles a targeted card that left the graveyard and came back

**Found:** 2026-12-22, card review of TDM 3 (Arashin Sunshield).

Arashin Sunshield (TDM 3) says "When this creature enters, exile up to two target cards from a single graveyard." An
object that changes zones becomes a new object (CR 400.7), and a target that's no longer in the zone it was in when it
was targeted is illegal and isn't affected by the ability (CR 608.2b). So if one of the two targeted cards leaves the
graveyard and is put back there in response, only the other card may be exiled.

The engine exiles both. GameData.recordGraveyardTargetVersions records the graveyard stay of each card in targetCardIds
as the ability is put on the stack, but ExileCardsFromGraveyardEffectHandler.resolve finds each target with
GameQueryService.findCardInGraveyardById and never asks StackEntry.isTargetCardSameGraveyardObject. It only checks the
graveyard's owner in some cases and the effect's filter. Every card that uses ExileCardsFromGraveyardEffect is affected,
such as Rooftop Percher, Faerie Macabre and Rapid Decay.

This is related to entry 37 (Aberrant Return). That entry's change to
TargetLegalityService.isTargetCardLegalOnResolution would stop this ability from resolving when all its targets left and
came back. It would not help when another target is still legal, because that check doesn't remove individual illegal
ids from targetCardIds and this handler is not the one entry 37 changes.

The likely fix is to treat a target as missing in ExileCardsFromGraveyardEffectHandler.resolve when
entry.isTargetCardSameGraveyardObject(cardId, gameData.graveyardEntryVersion(cardId)) returns false, as
ExileCardsEffectHandler.isTargetedGraveyardObject already does. The list of cards whose last known characteristics are
recorded should skip it too.

The failing test is in ArashinSunshieldTest: "Doesn't exile a targeted card that left the graveyard and came back before
resolution". It was not run during the review; the defect was confirmed by reading the code.

---

## 373. A creature whose own ability says it doesn't untap during your next untap step is treated as exerted, so "whenever you exert a creature" abilities trigger

**Found:** 2026-12-22, card review of M12 5 (Arbalest Elite).

Arbalest Elite (M12 5) says "{2}{W}, {T}: This creature deals 3 damage to target attacking or blocking creature. This
creature doesn't untap during your next untap step." It never tells its controller to exert it. Exerting is a keyword
action in which a player chooses to have a permanent not untap during their next untap step (CR 701.43a); an effect that
simply keeps the creature tapped is not that action. With Trueheart Twins ("Whenever you exert a creature, creatures you
control get +1/+0 until end of turn") on the battlefield, resolving the Elite's ability must not trigger the Twins.

The engine can't tell the two apart. Arbalest Elite uses new SkipNextUntapEffect(Subjects.source(), 1, false, false,
true), where controllerStepOnly correctly ties the restriction to the ability controller's next untap step.
SkipNextUntapEffect.exert() builds exactly the same record. SkipNextUntapEffectHandler.resolve treats every source
subject with controllerStepOnly as an exertion and calls ActionEvents.exerted, and because
SkipNextUntapEffect.exertsAsItAttacks() tests the same two fields it also calls ActionEvents.exertedAsItAttacks. The
Twins therefore trigger and the creature is recorded in the turn history as exerted. Homarid Warrior, Deep Spawn,
Spectral Bears, Spectral Force and Reveka, Wizard Savant build the same effect and share the cause.

The likely fix is to make exertion explicit on SkipNextUntapEffect, for example with a separate flag set only by
exert(), and have exertsAsItAttacks() and the handler's exert events read that flag instead of controllerStepOnly. The
untap restriction itself should stay as it is.

The failing test is ArbalestEliteTest, "The ability doesn't exert the Elite, so it doesn't trigger "whenever you exert a
creature"".

---

## 375. Mana abilities whose amount is counted from the board, such as Arbor Adherent's, add nothing to the mana a player could still make, so X payments are capped too low

**Found:** 2026-12-22, card review of TDC 42 (Arbor Adherent).

Arbor Adherent says "{T}: Add X mana of any one color, where X is the greatest toughness among other creatures you
control." A player may activate a mana ability whenever a rule or effect asks for a mana payment, even in the middle of
resolving an ability (CR 605.3a). When Flameblast Dragon attacks and its ability asks its controller to pay {X}{R}, an
untapped Arbor Adherent beside the 5/5 Dragon can add five red mana, so its controller must be able to choose X = 4.

The engine offers at most X = 1. ResolutionCostPaymentService.mostXPayable bounds the question with
PotentialManaService.buildManaWindowPoolForSpecialAction, which reads each mana ability through manaOptionsFor. For an
AwardAnyColorManaEffect with a dynamic amount and no restriction, estimatedMutuallyExclusiveManaColors,
estimatedCountsAllColors and estimateManaAmount decide what is counted. AwardAnyColorManaEffect.estimatedFlatAmount only
knows Fixed and FixedIfCondition, and PotentialManaService.estimateManaAmount only knows Fixed, CountersOnSource,
SourcePower and FixedIfCondition and returns 0 for every other amount. GreatestToughnessAmongControlled is therefore
counted as no mana, and only the Adherent's first ability, one mana of any color, is left.
XValueChoiceInteractionHandler.handleAnswer then rejects any X above that bound, even after the player has added the
mana.

The same pool bounds the X, kicker and alternative cost questions of spells cast step by step and decides which cards
and abilities are shown as payable, so those are too restrictive in the same way. Other mana abilities with an amount
outside that short list go through the same estimateManaAmount fallback.

The likely fix is to have PotentialManaService.estimateManaAmount evaluate the remaining amounts with
AmountEvaluationService and AmountContext.forManaAbility for the permanent and its controller, as
ActivatedAbilityExecutionService does when the ability resolves, and to have manaOptionsFor offer that amount in each of
the five colors for an unrestricted AwardAnyColorManaEffect whose amount isn't flat.

The failing test is in ArborAdherentTest: "A payment of {X}{R} counts the mana the second ability could still add". It
has not been run yet; the defect was found by reading the code.

---

## 376. Arboria credits a permanent put onto the battlefield to the player it enters under instead of the player who put it there

**Found:** 2026-12-22, card review of LEG 174 (Arboria).

Arboria (LEG 174, ME3 113, DMR 149) says "Creatures can't attack a player unless that player cast a spell or put a
nontoken permanent onto the battlefield during their last turn." Its official ruling of 2022-12-08 says that the effect
cares who put a permanent onto the battlefield, as opposed to under whose control it entered. The controller of a spell
or ability follows its instructions (CR 608.2c), and an effect can have a player put an object onto the battlefield
under another player's control (CR 110.2a). So a player who activates Eldrazi Displacer during their own turn to exile
an opponent's creature and return it under its owner's control has put a nontoken permanent onto the battlefield, and
the creature's owner has not.

BattlefieldPlacementService.completePlacement takes puttingPlayerId from BattlefieldEntryRequest.controllerId() and
passes it to GameData.recordNontokenPermanentPutOntoBattlefield. That request holds the player the effect has the
permanent enter under, not the player who follows the instruction. FlickerEffectHandler.placeAfterImmediateExile, for
example, passes the owner as the return controller. If the Displacer's controller returns an opponent's creature during
their own turn, nothing is recorded for them, and Arboria wrongly keeps protecting them. If an opponent returns the
active player's creature during that player's turn, the active player is recorded as having acted, and Arboria wrongly
lets creatures attack them.

The likely fix is to carry the player who puts the permanent onto the battlefield separately from the player it enters
under, in BattlefieldEntryRequest and BattlefieldEntryCard. It would be the controller of the resolving spell or ability
by default, the player playing the land for a land play, and the named player when the effect instructs a particular
player to put the permanent. completePlacement should pass that player to recordNontokenPermanentPutOntoBattlefield. The
token owner it also derives from puttingPlayerId should keep its present meaning.

The failing tests are ArboriaTest, "A player who returned an opponent's creature to the battlefield under its owner's
control can be attacked" and "A player whose creature an opponent returned to the battlefield during their last turn
can't be attacked". They were added in the card review and have not been run there.

---

## 377. Choosing new targets for a divided-damage spell can pick a target it already has, and part of the damage is lost

**Found:** 2026-12-22, card review of KTK 97 (Arc Lightning).

Arc Lightning deals 3 damage divided as you choose among one, two, or three targets. When Howl of the Horde copies it,
the copy's controller may choose new targets for the copy. The same target can't be chosen multiple times for one
instance of the word "target", also when choosing new targets (CR 115.3). Only the final set of targets is evaluated, so
two targets may be swapped (CR 115.7e), and the original division can't be changed (CR 115.7f).

The engine offers a player or permanent that is already another target of the spell, even when no legal final set of
targets contains that change. PsychicBattleSupport.usesTargetGroups returns false for a divided-damage spell, so
collectLegalAlternatives judges each candidate with isLegalReplacement instead of GroupRetarget. The divided-damage
branch of isLegalReplacement only checks that the candidate is a legal target on its own and never compares it with the
spell's other targets. mustChangeTarget also returns false for such a spell, so nothing makes the player change the
second target afterwards.

The damage is then wrong too. PsychicBattleSupport.replaceTarget moves the old target's share with a put into the
division map, which is keyed by target, so it overwrites the share the new target already had. With 2 damage divided to
a creature and 1 to the opponent, changing the creature to the opponent leaves the opponent targeted twice with a single
share of 2, and the third point of damage is lost. A legal swap of the two targets loses a share the same way, because
the first step overwrites the second target's amount before it is moved.

The likely fix is to judge new targets of a divided-damage spell on the whole list, as GroupRetarget does for
target-group spells, requiring distinct targets in the final set and forcing the second half of a swap. The division
should be kept by target position while the sequence runs, and the map rebuilt from the final targets. The same code
serves other effects that choose new targets one at a time and every spell with damage divided as its controller
chooses, such as Forked Bolt and Pyrotechnics.

The failing test is in ArcLightningTest: "A copy can't be given a player it already targets as the new target for
another part of its damage". It was added without being run.

---

## 379. "Target creature that's blocking it" still accepts the former blocker after the attacking source is removed from combat

**Found:** 2026-12-22, card review of SNC 233 (Arc Spitter).

Arc Spitter grants "{1}: This creature deals 1 damage to target creature that's blocking it." A creature that's removed
from combat stops being an attacking, blocking, blocked or unblocked creature (CR 506.4). So once the equipped attacker
is removed from combat, for example by Reconnaissance, no creature is blocking it any more, even though its former
blocker remains a blocking creature. The ability can't be activated targeting that creature, and an ability already on
the stack has an illegal target and doesn't resolve (CR 608.2b).

The engine still treats the former blocker as a legal target in both cases. CombatRemovalSupport.removeFromCombat clears
the removed attacker's attacking flag and attack target but leaves its id in the blockingTargetIds of the creatures
blocking it. The PermanentBlockingSourcePredicate case in PredicateEvaluationService checks only that the candidate is
blocking and that its blockingTargetIds contain the source or, for an attachment, the attached creature. It never checks
that this creature is still attacking. Other cards using the predicate, such as Plasma Caster, Godo's Irregulars and
Master of Arms, share the check. Entries 51 and 225 describe similar gaps in the separate
PermanentInCombatWithSourcePredicate, for a death trigger and for static effects; fixing those checks would not fix this
predicate.

The likely fix is for the PermanentBlockingSourcePredicate case to also require the blocked creature to be attacking
while it is on the battlefield. The last known information path for a source that has left the battlefield must stay,
because a blocker of an attacker that died in response is still a legal target (CR 608.2b). The variant of the predicate
that names the triggering permanent has the same missing check. Removing the attacker's id from its blockers in
CombatRemovalSupport.removeFromCombat and the other places that take an attacker out of combat would be an alternative.

The failing tests are in ArcSpitterTest: "Cannot target the former blocker after the equipped attacker is removed from
combat" and "Deals no damage if the equipped attacker is removed from combat in response". They have not been run yet.

---

## 381. When two permanents each let a player cast the same card from their graveyard, the engine picks which once-per-turn permission is spent

**Found:** 2026-12-22, card review of PIP 92 (Arcade Gannon).

Arcade Gannon (PIP 92) and Lurrus of the Dream-Den each let their controller cast one matching spell from their
graveyard during each of their turns. A ruling on Arcade Gannon (2024-03-08) says that if you cast an artifact or Human
spell from your graveyard using another permission, Arcade Gannon's effect doesn't apply and you can still cast another
such spell. The permissions are therefore separate, and the player decides which one a cast uses. With Lurrus and an
Arcade Gannon with one quest counter, a player can cast Elite Vanguard through Arcade Gannon and then Grizzly Bears
through Lurrus.

The engine doesn't offer that choice. CastingPermissionService.findFilteredGraveyardPermission returns the first
matching permission in battlefield order, and graveyardCastPermissions adds only one entry of the kind
FILTERED_PERMISSION, whose id is the same for every source. A cast therefore can't name the permanent it uses, and
SpellCastingService.graveyardCastPermission doesn't see that several permissions apply. If Lurrus entered first, casting
Elite Vanguard marks Lurrus's permission as used, and Grizzly Bears, which only Lurrus allows, can no longer be cast
that turn. All cards using CastSpellFromGraveyardOncePerYourTurnEffect are affected, and so are other filtered graveyard
permissions with different costs or riders.

The likely fix is to list one filtered permission for each granting source, with the source's id as part of the
permission's identity, and to have graveyardCastSource use the named one. The graveyard view and the client would then
show the permissions separately.

The failing test is ArcadeGannonTest, "A Human cast through Arcade Gannon leaves Lurrus's own permission available for
another spell". If the fix makes the player name the permission when several apply, the test's first cast must name
Arcade Gannon's. It has not been run yet; the defect was found by reading the code.

---

## 383. A creature spell controlled by a player who doesn't own it is judged by its owner's creature type grants instead of its controller's when an effect checks the spell's subtype

**Found:** 2026-12-22, card review of XLN 46 (Arcane Adaptation).

Arcane Adaptation (XLN 46) gives the chosen type to "creature spells you control". On a static ability, "you" is the
current controller of the object it's on (CR 109.5), and a spell's controller is by default the player who put it on the
stack, whoever owns the card (CR 112.2). If the Adaptation's controller chose Faerie and casts an opponent's Jungle
Delver exiled with Hostage Taker, that spell is a Faerie spell and Faerie Trickery ("Counter target non-Faerie spell")
can't target it.

TargetLegalityService.matchesSeenEntry evaluates StackEntrySubtypeInPredicate by calling GameQueryService.cardHasSubtype
with stackCard.getOwnerId(). That method passes the id on to computeGrantedSubtypesForOwnedCreatureCard, which reads
GrantChosenSubtypeToOwnCreaturesEffect and GrantAllCreatureTypesToOwnCreaturesEffect only from that player's
battlefield. For a spell cast by a player who doesn't own it, the caster's Arcane Adaptation is never found, so the
spell counts as a non-Faerie spell and Faerie Trickery can target and counter it. Leyline of Transformation, Conspiracy
and Maskwood Nexus also apply to creature spells their controller controls and are affected in the same way.

The likely fix is to pass stackEntry.getControllerId() instead of the card's owner when StackEntrySubtypeInPredicate is
evaluated, since the entry being tested is a spell on the stack.

The failing test is ArcaneAdaptationTest, "A creature spell you control but an opponent owns is the chosen type". It was
not run during the review; the defect was confirmed by reading the code.

---

## 384. A player who looks at the top cards of their library and finds no eligible card is never shown those cards

**Found:** 2026-12-22, card review of MID 210 (Arcane Infusion).

Arcane Infusion (MID 210) says "Look at the top four cards of your library. You may reveal an instant or sorcery card
from among them and put it into your hand. Put the rest on the bottom of your library in a random order." CR 701.20e
says that looking at a card follows the same rules as revealing it, except that the card is shown only to the specified
player. The controller must therefore see all four cards even when none of them can be taken.

LookAtTopCardsEffectHandler.resolveMayRevealToHand shows the looked-at cards only through the choice prompt it opens
when at least one card matches. When matchingCards is empty and the rest go to the bottom in a random order, it calls
bottomInRandomOrder and returns. That method shuffles the cards onto the bottom and logs that no eligible cards were
found. No prompt and no private reveal is sent, so the controller never learns which cards they looked at. Every card
using LookAtTopCardsEffect.mayRevealOneToHandRestOnBottomRandom goes through the same path. The no-match branches of
resolvePutOneOnTop and resolveMayPutOntoBattlefield call bottomInRandomOrder in the same way when the cards were only
looked at.

The likely fix is to send the looked-at cards to the controller with CardRevealService.revealToPlayer and
RevealZone.LIBRARY when nothing matches and the effect doesn't reveal the cards publicly. The cards should be listed in
the order they were looked at, not in their shuffled order, so that the random order on the bottom stays unknown.
PrivateInformationProjectionFactory looks the cards up in the authoritative game state, so they must be back in the
library when the message is built.

The failing test is ArcaneInfusionTest, "With no instant or sorcery among them, the four cards are shown to their
controller only".

---

## 385. An effect that makes a creature lose hexproof, such as Arcane Lighthouse's, doesn't remove hexproof from monocolored, from multicolored or from a card type

**Found:** 2026-12-22, card review of C14 59 (Arcane Lighthouse).

Arcane Lighthouse says "Until end of turn, creatures your opponents control lose hexproof and shroud and can't have
hexproof or shroud." A "hexproof from [quality]" ability is a hexproof ability (CR 702.11d), and any effect that causes
an object to lose hexproof causes it to lose all "hexproof from [quality]" abilities (CR 702.11e). After the ability
resolves, an opponent's Sphinx of the Guildpact must be a legal target for a monocolored spell such as Shock.

The engine only does this for hexproof from a color. GameQueryService.hasHexproofFromColor returns false when HEXPROOF
is among the removed keywords or cantHaveOrGainKeyword reports it as blocked.
GameQueryService.hasColorModeSourceRestriction, which answers hasHexproofFromMonocolored and
hasHexproofFromMulticolored, has no such check, and neither has hasHexproofFromCardType. They find the printed or
granted TargetingRestrictionEffect and still report the restriction, so TargetLegalityService.validateHexproofFromColor
rejects the target. Sphinx of the Guildpact, General Ferrous Rokiric, Niv-Mizzet, Guildpact, Niv-Mizzet, Supreme and
Elenda, Saint of Dusk are affected, and so is every other effect that removes or forbids hexproof, such as Archetype of
Endurance.

The likely fix is to move the check at the start of hasHexproofFromColor into a shared helper and use it in
hasHexproofFromCardType, hasAnyHexproofVariant and the opponent-only case of hasColorModeSourceRestriction. The
restrictions that aren't hexproof, which also stop the permanent's own controller, must stay unaffected.

The failing test is ArcaneLighthouseTest, "Losing hexproof also removes hexproof from monocolored". It was written from
reading the code and had not been run when this was reported.

---

## 386. A "can't have hexproof" restriction, such as Arcane Lighthouse's, is erased when the affected creature later loses all abilities

**Found:** 2026-12-22, card review of C14 59 (Arcane Lighthouse).

Arcane Lighthouse stops the affected creatures from having hexproof or shroud until end of turn. While an effect says an
object "can't have" an ability, no effect or keyword counter can add that ability to it, and the part of a resolving
spell that would add it doesn't apply (CR 113.11). The restriction is not an ability the creature gained; a stated
quality of an object is different from a granted ability (CR 113.12). So if Turn to Frog makes the creature lose all
abilities and its controller then casts Ranger's Guile on it, the creature must get +1/+1 but not hexproof.

The engine treats the restriction as a granted ability. For a floating CantHaveOrGainKeywordEffect,
LayerSystemService.applyL6Instance calls CharacteristicState.blockKeyword and then addStaticEffect. When a later
LosesAllAbilitiesEffect applies, CharacteristicState.loseAllAbilities clears blockedKeywords and removes every granted
static effect that isn't registered as a non-ability effect. GameQueryService.cantHaveOrGainKeyword then returns false,
so GrantKeywordEffectHandler creates the hexproof grant and the later layer 6 pass applies it. loseAllNonManaAbilities
clears the restriction in the same way. The static form used by the Archetype cards, such as Archetype of Endurance,
goes through the same blockKeyword and addStaticEffect calls, so it is lost too when the ability removal has the later
timestamp.

The likely fix is to register the restriction with addNonAbilityEffect instead of addStaticEffect in both places in
applyL6Instance, and to stop clearing blockedKeywords in loseAllAbilities and loseAllNonManaAbilities.

The failing test is ArcaneLighthouseTest, "A creature that later loses all abilities still can't gain hexproof". It was
written from reading the code and had not been run when this was reported.

---

## 388. Whether a prototyped spell may be cast is judged by the card's normal color, mana value and size instead of its prototype ones

**Found:** 2026-12-22, card review of BRO 75 (Arcane Proxy).

Arcane Proxy (BRO 75) has Prototype {1}{U}{U} — 2/1. While casting a prototyped spell, only its alternative power,
toughness and mana cost are used to see if it can be cast (CR 719.3a), and a prototyped spell with colored mana symbols
in that cost is that color (CR 719.3b). A prototyped Arcane Proxy is therefore a blue creature spell with mana value 3,
and an opponent's Llawan, Cephalid Empress ("Your opponents can't cast blue creature spells") must stop it. The normal
cast for {7} is colorless and stays legal.

The engine allows the prototyped cast. SpellCastingService.chooseCastFace builds the CastCandidate it gives to
CastLegality.check from handCardForTiming. That variable has cases for an Adventure, a modal back face, a transformed
cast, an aftermath half, bestow and a face-down cast, but none for prototype, so the colorless seven-mana card is
judged. The prototype characteristics are only applied later, by prototypeRuntimeCopyForHandCast in prepareSpell, and
the legality check isn't run again. The same mistake can wrongly refuse a legal prototyped cast when a restriction
matches only the normal characteristics. Casts from other zones pass the same face to checkSourceCast, so a permission
limited by color or mana value is judged by the wrong characteristics too. Every card that uses Card.addPrototype is
affected.

The likely fix is to build the prototyped runtime copy in chooseCastFace when the cast uses the prototype option, as is
already done for bestow, and use it as handCardForTiming. The availability side in CastLegality should judge the normal
and the prototyped way of casting separately.

The failing test is ArcaneProxyTest, "A ban on blue creature spells stops the blue prototyped cast".

---

## 389. A prototype card can't be cast prototyped without paying its mana cost or for another alternative cost

**Found:** 2026-12-22, card review of BRO 75 (Arcane Proxy).

Prototype lets a player choose to cast the card with its alternative power, toughness and mana cost (CR 702.160a,
719.3). It isn't an alternative cost. Arcane Proxy's official ruling says that casting a prototyped spell isn't the same
as casting it for an alternative cost, that an alternative cost may be applied to a spell cast this way, and that an
effect letting a player cast an artifact card without paying its mana cost allows either the normal or the prototyped
cast. With Omniscience on the battlefield, its controller may cast Arcane Proxy for free as a 2/1 blue creature.

The engine models prototype as an AlternateHandCast, made by AlternateHandCast.prototype and listed by
GameQueryService.handAlternativeCosts as the card's printed alternative cost. A cast can name only one alternative cost
(CR 118.9a), so the prototype option and Omniscience's cost exclude each other.
SpellCastingService.chooseHandAlternativeCost picks a single one, and a forced cast that names none is refused because
there are two. SpellCastingService.prepareSpell uses the prototype characteristics only when the printed alternative
cost is the one being paid. Free plays from other zones have the same limit: checkLibraryTopCast, for example, treats a
cast as free only when no alternative cost is chosen. Every card that uses Card.addPrototype is affected.

The likely fix is to make casting prototyped a separate choice on the cast request that selects the spell's
characteristics, as choosing a face does, with the prototype mana cost as that spell's own mana cost. Alternative costs
and free casts could then be applied on top of it.

The failing test is ArcaneProxyTest, "Can be cast prototyped without paying its mana cost". It uses the current
alternate-cost harness call to ask for the prototyped cast, so that call may need to change with the fix.

---

## 390. An Equipment put onto the battlefield attached to a creature by Equipment swap doesn't trigger its "becomes attached" abilities

**Found:** 2026-12-22, card review of MB2 272 (Arcanum Things).

Arcanum Things (MB2 272) has "Equipment swap {2}{W}", which exchanges it with an Equipment card in its controller's hand
and attaches the new Equipment to the creature it was attached to. CR 701.12e says that when a card in one zone is
exchanged with a card in a different zone and either of them is attached to an object, that card stops being attached to
that object and the other card becomes attached to that object. If the new Equipment is Enormous Energy Blade, its
"Whenever this Equipment becomes attached to a creature, tap that creature" must therefore trigger and tap the creature.

The engine puts the new Equipment onto the battlefield attached to the creature, but nothing triggers.
EquipmentSwapEffectHandler.resolve begins a TargetedHandCardChoice, and
CardChoiceHandlerService.resolveTargetedCardChoice answers it by setting attachedTo on the new permanent and calling
BattlefieldEntryService.putPermanentOntoBattlefield. BattlefieldPlacementService.completePlacement emits an attachment
event only for an Aura (AttachmentEvent.AuraAttached). For an Equipment the caller has to call
AttachmentTriggers.equipmentBecameAttached, as BattlefieldEntryBatchSupport and LibraryChoiceHandlerService do, and this
path doesn't. The "as this Equipment becomes attached to a creature" abilities (AsThisBecomesAttachedEffect, used by
Sanctuary Blade among others) are applied in the same method, so they are skipped too.

This is separate from the documented entry about enters abilities on the same path: calling
handleCreatureEnteredBattlefield there would not by itself report the attachment.

The likely fix is for resolveTargetedCardChoice to call equipSupport.notifyEquipmentAttached(gameData, permanent, null)
after placing an Equipment. Any choice opened by an "as this becomes attached" ability must not stop the source
Equipment from being returned to hand as part of the same exchange.

The failing test is ArcanumThingsTest, "An Equipment attached by Equipment swap triggers its becomes-attached ability
(CR 701.12e)". It was not run during the review; the defect was confirmed by reading the code.

---

## 392. Arcbound Reclaimer's ability can be activated without choosing a target artifact card

**Found:** 2026-12-22, card review of DST 101 (Arcbound Reclaimer).

Arcbound Reclaimer (DST 101) has "Remove a +1/+1 counter from this creature: Put target artifact card from your
graveyard on top of your library." The ability requires exactly one target. A player activating an ability announces a
choice for each target it requires (CR 601.2c, applied to activated abilities by CR 602.2b), and only an ability that
allows zero targets may be activated with none (CR 115.6). Without a legal target the ability can't be activated and its
cost can't be paid.

The engine accepts the activation with an empty list of graveyard targets. The ArcboundReclaimer constructor uses
PutTargetCardsFromGraveyardOnTopOfLibraryEffect with a maxTargets of 1, and that effect only has a maximum, so it means
"up to one target". ActivationTargets.validatePermanentAbilityTargets passes the empty list to
TargetLegalityService.validateMultiTargetGraveyardAbility, which sets zeroTargetsAllowed for every
TargetedGraveyardCardsEffect that doesn't target a player. The +1/+1 counter is then removed and an ability that does
nothing goes on the stack, so the creature can be made to die for free whenever its controller wants. ValidTargetService
also reports a minimum of 0 targets for such an effect and prompts with "Select up to 1 target cards from a graveyard".

The likely fix is to build the ability like Academy Ruins, which has the same instruction: ReturnCardFromGraveyardEffect
with the destination TOP_OF_OWNERS_LIBRARY, the artifact filter and targetGraveyard set to true. That effect requires
its one target unless it is marked as "up to". The other cards that use PutTargetCardsFromGraveyardOnTopOfLibraryEffect
should keep accepting zero targets when their text says "up to" or "any number of".

The failing test is ArcboundReclaimerTest, "Can't be activated without choosing a target, and no counter is removed". It
has not been run yet.

---

## 394. Eloren Wilds doesn't trigger when the permanent tapped for mana was sacrificed to pay for that mana ability

**Found:** 2026-12-22, card review of INV 320 (Archaeological Dig).

Archaeological Dig's second ability is "{T}, Sacrifice this land: Add one mana of any color." Activating a mana ability
with {T} in its activation cost is tapping the permanent for mana (CR 106.12), and an ability that triggers on a
permanent being tapped for mana triggers whenever such a mana ability resolves and produces mana (CR 106.12a). The
permanent doesn't have to be on the battlefield at that time. Eloren Wilds says "Whenever a player taps a permanent for
mana, that player adds one mana of any type that permanent produced", so sacrificing Archaeological Dig for green mana
should give two green mana.

The engine adds only the Dig's own mana. ActivatedAbilityExecutionService emits TapEvent.PermanentTappedForMana with the
permanent, but by then it has been sacrificed as a cost. TapTriggers.anyPlayerTapsPermanent looks it up again with
GameQueryService.findPermanentById, gets null and returns before it matches any ability, those of face-up planes
included. Any permanent with a "{T}, Sacrifice this" mana ability is affected, for example a Treasure token. The
land-only trigger doesn't have this problem: ManaChoiceSupport.completeParkedManaActivation and TapTriggers.landTapped
handle a land that has already left the battlefield, so Overabundance is written to work with the same activation.

The likely fix is to stop returning early in anyPlayerTapsPermanent and use the permanent carried by the event, or its
departed snapshot, for its id. The rest of the path already copes with a departed permanent:
TapTriggers.tappedAsItLastExisted reads the snapshot, and an ability that needs the produced mana is held until the
color is chosen. A trigger with a filter on the tapped permanent goes through tapForManaMatches, which deliberately
matches no filter for a departed permanent, and that can stay as it is.

Failing test: ArchaeologicalDigTest, "Sacrificing it for mana triggers Eloren Wilds, which adds one more mana of the
chosen color". It has not been run yet.

---

## 395. A sunburst permanent put onto the battlefield after its spell was countered gets counters for the mana spent on the countered spell

**Found:** 2026-12-22, card review of 5DN 103 (Arcbound Wanderer).

Arcbound Wanderer (5DN 103) has modular—sunburst: it enters with a +1/+1 counter on it for each color of mana spent to
cast it. Sunburst adds counters only if the object is entering the battlefield from the stack as a resolving spell (CR
702.44b), and a card that changes zones becomes a new object with no memory of its previous existence (CR 400.7). If
Arcbound Wanderer is cast with white and blue mana, is countered by Cancel, and is then returned with Beacon of Unrest,
it must enter with no counters and die.

The engine gives it two counters. SpellCastingService.recordManaSpent stores the number of colors in
GameData.spellCastConvergeValue under the card's id. StackResolutionService and EffectResolutionService clear that value
only for the entry that resolved, so countering the spell leaves it in place, and GameData.forgetEarlierCastSnapshots
drops it only when the same card is cast again. When the card is put onto the battlefield,
BattlefieldPlacementService.applyEnterWithCountersEffect reads the value by card id without checking that the permanent
is entering as a resolving spell. The other cards whose EnterWithCountersEffect counts colors spent, such as Engineered
Explosives and Skyrider Elf, are affected in the same way.

The likely fix is to use the recorded value in applyEnterWithCountersEffect only when the permanent is entering from its
own resolving cast spell, and 0 otherwise. Forgetting the cast snapshots whenever a spell leaves the stack without
resolving would also remove the stale value.

The failing test is in ArcboundWandererTest: "Returned from the graveyard after its spell was countered, it enters
without counters and dies". It was not run during the review; the defect was confirmed by reading the code.

---

## 396. Sunburst gained by a spell that already has sunburst adds no counters

**Found:** 2026-12-22, card review of 5DN 103 (Arcbound Wanderer).

Solar Array (EOC 18) says "When you next cast an artifact spell this turn, that spell gains sunburst." If an object has
multiple instances of sunburst, each one works separately (CR 702.44d), and Solar Array's official ruling says that a
spell with multiple instances applies each of them. Arcbound Wanderer (5DN 103) already has modular—sunburst, which
gives it a +1/+1 counter for each color of mana spent (CR 702.44c). Cast with two colors of mana after Solar Array's
ability, it must enter with four +1/+1 counters.

The engine gives it only two. BattlefieldPlacementService.applySpellGrantedSunburst returns without adding counters when
the permanent's card has the sunburst keyword itself, so the gained instance is dropped for every card that prints
sunburst. The same method also adds the counters only once however many times sunburst was gained:
GrantKeywordsToCastSpellEffectHandler adds the keyword to the stack entry's granted keywords, which
StackResolutionService.createEnteringPermanent turns into a single GrantKeywordEffect with a set of keywords. The case
in the ruling, two Solar Arrays and one spell, therefore also gives one counter for each color instead of two.

The likely fix is to remove the check for the printed keyword, since the printed ability places its own counters through
its EnterWithCountersEffect, and to carry the number of gained sunburst instances to the permanent so that
applySpellGrantedSunburst multiplies the colors spent by it.

The failing test is in ArcboundWandererTest: "Sunburst gained from Solar Array adds its own counters to those of
modular—sunburst". It was not run during the review; the defect was confirmed by reading the code.

---

## 397. A spell that enters as a copy of a sunburst permanent gets no counters for the colors of mana spent on it

**Found:** 2026-12-22, card review of 5DN 103 (Arcbound Wanderer).

When an object enters the battlefield as a copy, the "enters with" abilities it copies take effect (CR 707.5), and an
ability of a permanent can reference what mana was spent to cast the spell that became that permanent (CR 400.7d). If a
player casts Sculpting Steel (MRD 238) with white, blue and colorless mana and copies Arcbound Wanderer (5DN 103), the
copy has modular—sunburst and enters from the stack as a resolving spell, so it must enter with two +1/+1 counters (CR
702.44b, 702.44c).

The engine puts no counters on it, and the 0/0 copy dies. SpellCastingService.needsConvergeValue looks only at the card
being cast. Sculpting Steel has neither sunburst nor an effect counting colors spent, so
SpellCastingService.recordManaSpent never stores a value in GameData.spellCastConvergeValue. When
CloneService.completeCloneEntry places the copy, BattlefieldPlacementService.applyEnterWithCountersEffect asks for that
value and gets 0. Clone, Phyrexian Metamorph and other spells that enter as a copy are affected in the same way, as are
copies of the other cards whose EnterWithCountersEffect counts colors spent.

Entry 247 describes how CloneService loses other cast information. Its fix alone would not correct this, because the
number of colors is never recorded for the copying spell and is not read from the permanent or the stack entry.

The likely fix is for applyEnterWithCountersEffect to count the colors spent on the spell that became the permanent.
SpellCastingService already records them for every permanent spell in GameData.spellCastColorsSpent, under the physical
card's id. StackResolutionService clears that record at the end of the resolution step, which may be before the copy
choice is answered, so the colors would have to be carried on the clone operation, the stack entry or the permanent.

The failing test is in ArcboundWandererTest: "Sculpting Steel copying it enters with a counter for each color of mana
spent on Sculpting Steel". It was not run during the review; the defect was confirmed by reading the code.

---

## 398. Arcee, Acrobatic Coupe gets a counter for each time a spell targets the same creature instead of one for that creature

**Found:** 2026-12-22, card review of BOT 7 (Arcee, Sharpshooter // Arcee, Acrobatic Coupe).

Arcee, Acrobatic Coupe (the back face of BOT 7) says "Whenever you cast a spell that targets one or more creatures or
Vehicles you control, put that many +1/+1 counters on Arcee. Convert Arcee." "That many" is the number of creatures or
Vehicles you control that the spell targets, not the number of times it targets them. A spell that uses the word
"target" in multiple places can choose the same object once for each instance (CR 115.3), and Seeds of Strength (RAV
227) does so three times. If it targets one Hill Giant twice and another Hill Giant once, it targets two creatures, so
Arcee must get two counters.

The engine puts three counters on Arcee. AmountEvaluationService.triggeringSpellTargetCount copies the spell's declared
target ids into a list and adds one for each entry that matches the filter. An id that is listed twice is therefore
counted twice.

The likely fix is to collect the target ids in a LinkedHashSet for the filtered count, so each permanent is counted
once. The unfiltered count, which Voracious Bibliophile uses for the number of targets, is a separate branch and wasn't
judged in this review. Arcee is the only card that uses the filtered count today.

The failing test is ArceeSharpshooterTest, "A creature targeted several times by one spell counts only once". It was not
run during the review; the defect was confirmed by reading the code.

---

## 399. Creatures tapped for convoke add their colors to the number of colors of mana spent for converge and sunburst

**Found:** 2026-12-22, card review of SOS 107 (Archaic's Agony).

Archaic's Agony deals X damage, where X is the number of colors of mana spent to cast it. Convoke lets a player tap a
creature rather than pay a mana (CR 702.51a), so a creature tapped this way is not mana spent and adds no color. With
convoke granted by Wand of the Worldsoul, casting Archaic's Agony with one red mana, three colorless mana and a tapped
green Grizzly Bears should give X = 1.

The engine gives X = 2. SpellCastingService.recordManaSpent passes the convoke contributions to
ManaPool.countDistinctColoredManaSpent, which adds the color of each contribution to the colors spent. The same count is
stored as the spell's converge value, so other converge spells and sunburst permanents (CR 702.44a) are affected when
they are convoked. The rest of the payment code is already right: recordManaSpent passes an empty list when it records
the colors spent and the mana spent by color, and the mana total returned after payment leaves convoke out and cites CR
702.51a.

The likely fix is to count only the difference between the two pool snapshots, by dropping the contributions parameter
from countDistinctColoredManaSpent or passing an empty list. The unit test ManaPoolConvergeTest, "Includes convoke
contributions in Converge count", asserts the wrong behavior and must be changed or removed with it.

The failing test is ArchaicsAgonyTest, "A creature tapped for convoke doesn't add its color to the colors of mana
spent". It has not been run; the failure is expected from reading the code.

---

## 400. A creature can't tap for mana to pay the cost of its own block or attack, because the mana must be made before the declaration and the tapped creature is then refused

**Found:** 2026-12-22, card review of ORI 4 (Archangel of Tithes).

While Archangel of Tithes is attacking, creatures can't block unless their controller pays {1} for each of them. The
defending player first chooses blockers, which must be untapped at that moment (CR 509.1a), then the total cost is
locked in (CR 509.1d), and only then does that player get a chance to activate mana abilities (CR 509.1e) before paying
(CR 509.1f). Nothing requires a chosen creature to stay untapped after it is chosen, so a player whose only mana source
is an untapped Leaf Gilder may block with it and tap it for {G} to pay for its own block. The same order applies to
attacking (CR 508.1a, 508.1h, 508.1i, 508.1j): a creature with vigilance, which isn't tapped by attacking, may be tapped
for mana to pay its own attack cost.

The engine has no payment step after the creatures are chosen. GameService.isBlockCostManaPayment and
isAttackTaxManaPayment open the mana window while the declaration prompt is still unanswered, so the mana has to be made
before the blockers or attackers are submitted. CombatBlockService.processBlockerDeclaration then recomputes the legal
blockers with getBlockableCreatureIndices, and BlockLegalityService.canBlock refuses the creature because it is now
tapped. Submitting the block first doesn't work either: processBlockerDeclaration throws "Not enough mana to pay block
cost" when the mana isn't already in the pool. CombatAttackService.declareAttackers has the same shape, with
getAttackableCreatureIndices and canPayCombatMana judged against the state and mana pool at submission.

A likely fix is to validate the submitted declaration, lock in its cost, and, when the pool can't pay it, open a payment
prompt that allows mana abilities before the costs are paid and the creatures become blocking or attacking, going back
to the declaration if the player can't or won't pay. A smaller alternative is to remember which creatures were untapped
when the declaration prompt opened and were tapped by a mana ability during it, and to accept those as untapped when the
declaration is judged, for attackers only when attacking wouldn't tap them.

The failing test is ArchangelOfTithesTest, "A blocking creature can tap for mana to pay its own block cost". It taps
Leaf Gilder during the open blocker declaration and then declares it as a blocker; if the fix adds a separate payment
prompt after the declaration, the test should be changed to that order.

---

## 401. A creature type added by an effect stays on a permanent after it stops being a creature

**Found:** 2026-12-22, card review of MOM 6 (Archangel Elspeth).

Archangel Elspeth (MOM 6) says "Put two +1/+1 counters on target creature. It becomes an Angel in addition to its other
types and gains flying." The effect has no duration. An object can't gain a subtype that doesn't correspond to one of
its types (CR 205.3d). The official ruling for this card says that if the target stops being a creature after the
ability has resolved, it also stops being an Angel until it becomes a creature again. A crewed Flywheel Racer that was
targeted must therefore stop being an Angel when the crew effect ends, and be an Angel again the next time it is crewed.

The engine keeps the Angel type on the noncreature Vehicle. GrantSubtypeUntilEndOfTurnEffectHandler adds a floating
GrantSubtypeEffect with Duration.PERMANENT. The GrantSubtypeEffect case in LayerSystemService.applyL4Effect then calls
CharacteristicState.addSubtype for a non-overriding grant without checking that the permanent has a card type the
subtype belongs to. No later step of layer 4 removes it, so GameQueryService.hasEffectiveSubtype and
effectiveCreatureSubtypes report Angel for a permanent that is only an artifact. The same happens to an animated land
once its animation ends, and to other effects that add a creature type through a non-overriding GrantSubtypeEffect that
outlasts the animation.

The likely fix is to drop creature types at the end of layer 4 from every permanent that is neither a creature nor a
kindred, as LayerSystemService.removeSubtypesOfLostCardTypes already does after an effect sets the card types. Checking
only when the grant is applied would depend on timestamps, because the effect that makes the permanent a creature can be
newer than the grant. The recorded layer 4 contributions that are replayed while static bonuses are assembled should
follow the same rule.

The failing test is ArchangelElspethTest, "-2 on a crewed Vehicle stops making it an Angel once it is no longer a
creature (CR 205.3d)". It has not been run; the defect was confirmed by reading the code.

---

## 402. Archangel of Wrath and three other cards with two kicker costs don't count as kicked when only the second kicker is paid

**Found:** 2026-12-22, card review of DMU 3 (Archangel of Wrath).

Archangel of Wrath (DMU 3) has "Kicker {B} and/or {R}", which means the same as kicker {B}, kicker {R} (CR 702.33b). A
spell has been kicked if its controller declares the intention to pay any of its kicker costs, and a spell with two
kicker costs may be kicked multiple times (CR 702.33d). Paying only {R} must therefore make it a kicked spell, and
paying both must count as kicking it twice.

The ArchangelOfWrath constructor declares {B} as a KickerEffect but {R} as
RepeatableAdditionalManaCost.singlePayment(List.of("{R}")). That factory builds the cost with multikicker set to false,
so RepeatableAdditionalManaCost.multikickerPaymentCount returns 0 for the {R} payment. StackEntry.wasKicked then returns
false for a spell kicked only with {R}, and SpellTriggers.kickedCount leaves the {R} payment out of the number of times
the spell was kicked. As a result Ertai's Trickery ("Counter target spell if it was kicked") doesn't counter the spell,
and abilities such as that of Roost of Drakes don't trigger on it. The Archangel's own enters abilities are unaffected,
because they read the {B} and {R} payments separately.

The likely fix is to declare the cost as new RepeatableAdditionalManaCost(List.of("{R}"), true, 1), as Stormscape
Battlemage, Anavolver and the other cards with two kicker costs already do. Thornscape Battlemage ({W}), Degavolver
({R}) and Necravolver ({W}) use singlePayment for their second kicker too and need the same change. No other card class
calls that factory, so it could be removed or replaced by one that marks the payment as a kicker payment.

The failing test is ArchangelOfWrathTest, "Paying only the red kicker makes it a kicked spell that Ertai's Trickery
counters".

---

## 403. Archdruid's Charm puts a found land card into hand when it can't enter the battlefield

**Found:** 2026-12-22, card review of MKM 151 (Archdruid's Charm).

Archdruid's Charm (MKM 151) says "Search your library for a creature or land card and reveal it. Put it onto the
battlefield tapped if it's a land card. Otherwise, put it into your hand. Then shuffle." "Otherwise" refers to the card
not being a land card, not to the card failing to enter the battlefield. Worms of the Earth (DRK 56) says lands can't
enter the battlefield. A "can't" effect takes precedence over one that directs something to happen (CR 101.2), and the
impossible part of an instruction is ignored (CR 101.3). A found land therefore stays in the library, which is then
shuffled. The same applies to Dryad Arbor, a land creature card, under Grafdigger's Cage. No official ruling covers this
exact interaction.

By reading the code, the engine puts the land into its controller's hand. BattlefieldEntryBatchSupport.continueChoices
correctly skips a card that GameQueryService.isCardBlockedFromEnteringFromZone reports as blocked, so the land stays in
the library after the PutCardsOntoBattlefieldEffect step. The next step in the ArchdruidsCharm constructor is
PutCardsIntoHandEffect with Subjects.foundThisWay(), which has no restriction on the card.
SubjectResolutionService.cardsThisWay resolves it to every found card still in the library, which includes the blocked
land, and PutCardsIntoHandEffectHandler.resolve moves it to the hand.

The likely fix is in the card. The hand step should name only found cards that aren't lands, with
Subjects.cardsThisWay(StepKind.SEARCH, new CardNotPredicate(new CardTypePredicate(CardType.LAND))). The final
ShuffleLibraryEffect then shuffles the blocked land into the library.

The failing test is ArchdruidsCharmTest, "With Worms of the Earth on the battlefield, a found land stays in the library
instead of going to hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 404. A one-shot keyword grant from Spry and Mighty, Ride Down or a boost that also gives a keyword is stored on a creature that can't gain the keyword, and appears once the restriction leaves

**Found:** 2026-12-22, card review of BNG 88 (Archetype of Aggression).

Archetype of Aggression says "Creatures your opponents control lose trample and can't have or gain trample." If a
resolving spell or ability creates a continuous effect that would add an ability to an object that can't have it, that
part of the effect does not apply (CR 113.11). The card's official ruling says such effects aren't created, so the
creature doesn't get the ability even if the Archetype leaves the battlefield later that turn.

GrantKeywordEffectHandler follows this by filtering the keywords through GameQueryService.cantHaveOrGainKeyword before
it creates the floating effect. Other handlers create a floating GrantKeywordEffect without that check:
ChooseTwoCreaturesByPowerDifferenceEffectHandler.completeChoice (Spry and Mighty),
GrantTrampleToCreaturesBlockedByTargetEffectHandler.resolve (Ride Down) and BoostEffectHandler.applyBoost for a
BoostEffect with keywords (Bestial Fury, Spiked Ripsaw, Reckless Velocitaur, Garruk, Apex Predator's emblem). The
creature lacks trample while the Archetype is on the battlefield, because GameQueryService removes blocked keywords from
the final result. The stored grant starts to apply as soon as the Archetype leaves. The same applies to other keywords a
BoostEffect gives and to the other Archetypes.

The likely fix is to move the grantableKeywords filter of GrantKeywordEffectHandler into a shared helper and use it in
these three handlers, creating no keyword grant when nothing is left. The power and toughness part must still apply, and
the log should not say that the creature gained the keyword.

The failing test is ArchetypeOfAggressionTest, "Trample from Spry and Mighty that was prevented does not appear after
the restriction leaves". It covers only the Spry and Mighty path; the other two handlers were found by reading the code.
The test had not been run when this was reported.

---

## 405. Tokens created tapped stay tapped even when an effect makes permanents enter untapped

**Found:** 2026-12-22, card review of DMC 140 (Archelos, Lagoon Mystic).

Archelos, Lagoon Mystic (DMC 140) says "As long as Archelos is untapped, other permanents enter untapped." This is a
replacement effect (CR 614.1d). Its official ruling of 2020-11-10 says that a permanent simply put onto the battlefield
tapped, without a replacement effect being applied, always enters untapped if Archelos is untapped. The thirteen Zombies
of Army of the Damned must therefore enter untapped, and tokens created "tapped and attacking" must enter untapped and
attacking.

The engine leaves the tokens tapped. PermanentControlSupport.createTokens puts each token onto the battlefield untapped
with putPermanentOntoBattlefield and calls tokenPermanent.tap() afterwards, for both the tapped and the
tappedAndAttacking blueprints. BattlefieldPlacementService.place, which applies the enters-untapped effects over an
instruction to enter tapped, never learns of that instruction. TokenCopySupport.putPreparedTokenCopiesOntoBattlefield
taps token copies after placement in the same way. MakeCreatedPermanentsAttackingEffectHandler.resolve also taps every
created permanent that is still untapped, so it would undo a correct untapped entry. Cards put onto the battlefield
tapped, as by Rampant Growth, are tapped before placement and are correct.

The likely fix is to tap the token before it is passed to putPermanentOntoBattlefield in both token services and to
remove the later tap() calls. MakeCreatedPermanentsAttackingEffectHandler should then no longer tap permanents that its
creators already put onto the battlefield with the tapped instruction.

The failing test is ArchelosLagoonMysticTest, "Tokens a spell creates tapped enter untapped while Archelos is untapped".
It has not been run; the defect was confirmed by reading the code.

---

## 406. When several tokens created together each need a tapped-or-untapped choice, only the last one enters the battlefield

**Found:** 2026-12-22, card review of DMC 140 (Archelos, Lagoon Mystic).

When one effect makes permanents enter tapped and another makes them enter untapped, the entering permanent's controller
chooses which to apply (CR 616.1, 616.1e). The official ruling of 2020-11-10 for Archelos, Lagoon Mystic (DMC 140) says
the same for two Archelos. With a tapped Archelos and an opponent's untapped Archelos on the battlefield, Raise the
Alarm must still create two Soldiers, each entering tapped or untapped as its controller chooses.

Only one Soldier enters. PermanentControlSupport.createTokens loops over the tokens and calls
putPermanentOntoBattlefield for each. BattlefieldPlacementService.place begins a TappedEntryStateChoice and returns
without placing the token, and the loop goes on to the next token without checking for the open question. The next token
begins its own question, which replaces the first, because InteractionState.beginInteraction overwrites the active
interaction outside a nested prompt window. The first token's entry request exists only in the replaced question, so
that token is lost. The loop also calls notifyEntered for a token that is still waiting, and
LibraryChoiceHandlerService.completeTappedEntryStateChoice processes its entry again once the question is answered.
TokenCopySupport.putPreparedTokenCopiesOntoBattlefield has the same kind of loop without a check for a waiting entry.

The likely fix is to send such tokens through BattlefieldEntryBatchSupport.begin, as createTokens already does for
tokens with devour. That path asks each permanent's entry questions through prepareNativeBatchChoices before any of the
batch enters, and puts them all onto the battlefield together afterwards.

The failing test is ArchelosLagoonMysticTest, "Both tokens enter when their controller chooses between a tapped and an
untapped Archelos". It has not been run; the defect was confirmed by reading the code.

---

## 407. A static "can't have" keyword rule, such as Archetype of Courage's, doesn't stop a later static grant during layer 6, so other continuous effects still see the forbidden keyword

**Found:** 2026-12-22, card review of BNG 4 (Archetype of Courage).

Archetype of Courage says "Creatures your opponents control lose first strike and can't have or gain first strike."
Continuous effects created by static abilities that would add the forbidden ability don't apply to such an object (CR
113.11), and effects that say an object can't have an ability are applied in layer 6 (CR 613.1f). So if one player
controls Archetype of Courage and the opponent controls a later Archetype of Courage, a Zhalfirin Knight and Kwende,
Pride of Femeref ("Creatures you control with first strike have double strike"), the Knight has no first strike and must
not get double strike from Kwende.

The engine gives the Knight double strike. The Archetype cards register the rule as a GrantNonAbilityEffectEffect around
a CantHaveOrGainKeywordEffect. LayerSystemService.applyL6Instance harvests it through getNonAbilityEffects and calls
only CharacteristicState.addNonAbilityEffect. The call to CharacteristicState.blockKeyword exists only in the branches
for floating restrictions and for getGrantedEffects. The first Archetype's RemoveKeywordEffect takes away the first
strike present at its timestamp, but the opponent's later grant then adds it to the layered state again, because nothing
is blocked. GameQueryService removes the forbidden keywords only when it merges the finished result into the
StaticBonus. A direct query for first strike is therefore correct, but
PredicateEvaluationService.matchesPermanentPredicate answers PermanentHasKeywordPredicate from the in-flight state,
where the keyword is still present, and Kwende's grant applies.

Archetype of Aggression, Archetype of Endurance, Archetype of Finality and Archetype of Imagination use the same
construction. With Archetype of Imagination, for example, a creature with a later static flying grant would still be
counted by a continuous effect that changes creatures with flying.

The likely fix is to call blockKeyword in applyL6Instance when a harvested non-ability effect is a
CantHaveOrGainKeywordEffect, and to keep those blocked keywords in CharacteristicState.loseAllAbilities and
loseAllNonManaAbilities, since the restriction is not an ability of the affected creature (CR 113.12).

The failing test is ArchetypeOfCourageTest, "A later static first-strike grant that can't apply doesn't let Kwende give
double strike". It was written from reading the code and had not been run when this was reported.

---

## 408. Effects that stop a creature from having hexproof, such as Archetype of Endurance's, don't suppress the hexproof granted by Asceticism

**Found:** 2026-12-22, card review of BNG 116 (Archetype of Endurance).

Archetype of Endurance (BNG 116) says "Creatures your opponents control lose hexproof and can't have or gain hexproof."
Asceticism says "Creatures you control have hexproof." CR 113.11 says that while an effect says an object can't have an
ability, continuous effects created by static abilities that would add that ability don't apply to that object. An
opponent's creatures must therefore be legal targets for the Archetype's controller even while that opponent controls
Asceticism.

Asceticism doesn't grant Keyword.HEXPROOF. It grants TargetingRestrictionEffect.hexproof() through a GrantEffectEffect.
LayerSystemService.applyL6Instance adds that effect with CharacteristicState.addStaticEffect, which doesn't look at
blocked keywords. GameQueryService.computeStaticBonus removes only keywords for a CantHaveOrGainKeywordEffect, so the
granted restriction stays among the granted effects. GameQueryService.cantBeTargetedByOpponentSpellsOrAbilities then
finds it and returns true without calling cantHaveOrGainKeyword, and TargetLegalityService.untargetableReason rejects
the target as having hexproof. Other effects that forbid hexproof, such as Arcane Lighthouse's, reach the same check.
This is a different code path from the "hexproof from [quality]" checks in entry 385.

The likely fix is to make Asceticism grant the keyword with GrantKeywordEffect(Keyword.HEXPROOF,
Subjects.creaturesYouControl()), as the other cards with that wording do, and to update the AsceticismTest assertions
that read the marker through cantBeTargetedBySpellsOrAbilities. If the marker is kept,
cantBeTargetedByOpponentSpellsOrAbilities and cantBeTargetedBySpellsOrAbilities should ignore hexproofLike restrictions
when the permanent can't have hexproof. Restrictions that aren't hexproof, such as the one from Vines of Vastwood, must
stay unaffected.

The failing test is ArchetypeOfEnduranceTest, "An opposing creature can be targeted despite its controller's
Asceticism". It was written from reading the code and had not been run when this was reported.

---

## 409. A boost that also grants a keyword, such as Hedron Blade's deathtouch, is still created on a creature that can't gain that keyword, and appears when the restriction ends

**Found:** 2026-12-22, card review of BNG 58 (Archetype of Finality).

Archetype of Finality (BNG 58) says creatures your opponents control lose deathtouch and can't have or gain deathtouch.
If a resolving spell or ability creates a continuous effect that would add the ability to such an object, that part of
the effect does not apply (CR 113.11). The official ruling adds that the creature doesn't get the ability even if the
Archetype leaves the battlefield later in the turn. So if a creature equipped with Hedron Blade (BFZ 224) becomes
blocked by a colorless creature while an opponent controls Archetype of Finality, it must not have deathtouch after the
Archetype leaves.

The engine gives it deathtouch at that point. HedronBlade uses BoostEffect.of(Subjects.triggering(), 0, 0,
Keyword.DEATHTOUCH). BoostEffectHandler.applyBoost adds a floating GrantKeywordEffect with all of the boost's keywords
through GameData.addEffectOnPermanent and never asks GameQueryService.cantHaveOrGainKeyword. The restriction only hides
the grant while the Archetype is on the battlefield. GrantKeywordEffectHandler does filter its keywords with that
method, so ordinary keyword grants are correct. Other cards that put the keyword inside the boost are affected in the
same way by the matching restriction, for example Reckless Velocitaur, Bestial Fury and Spiked Ripsaw with trample and
Ring of Evos Isle with hexproof.

The likely fix is to filter boost.keywords() with cantHaveOrGainKeyword in BoostEffectHandler.applyBoost before creating
the grant, and to create none when no keyword is left. The power and toughness part must still apply. The log text
should name only the keywords that were granted.

The failing test is ArchetypeOfFinalityTest, "Hedron Blade's prevented deathtouch does not appear after the restriction
leaves". It was written from reading the code and had not been run when this was reported.

---

## 410. A source that has left the battlefield deals damage with the keyword of its keyword counter even though it couldn't have that keyword when it left

**Found:** 2026-12-22, card review of BNG 58 (Archetype of Finality).

Archetype of Finality (BNG 58) says creatures your opponents control can't have or gain deathtouch. While an effect says
that, a keyword counter can't add the ability to the creature either (CR 113.11). An effect that needs information about
an object that is no longer in the zone it was expected to be in uses its last known information (CR 608.2h). So if an
opponent's Perilous Myr (SOM 192) with a deathtouch counter dies while the Archetype is on the battlefield, its ability
deals 2 damage without deathtouch, and the undamaged 2/3 Archetype survives it.

The engine destroys the Archetype. DamageSupport asks GameQueryService.sourceHasKeyword whether the source has
deathtouch. For a source that has left, that method returns true when source.hasKeyword(keyword) is true on the source
snapshot. Permanent.hasKeyword returns true whenever the matching keyword counter is on the snapshot, and the Permanent
copy constructor copies the counters. The snapshot's card does hold the correct effective keywords, because
PermanentRemovalService.snapshotEffectivePermanentCard stores them, but the counter check overrides them.
GameQueryService.hasKeyword has the same problem when no static bonus is computed for the snapshot, because it then
falls back to Permanent.hasKeyword. Lifelink counters use the same path, so an effect that makes a creature lose
lifelink, or stops it from having it, is probably ignored in the same way.

The likely fix is to record the complete set of damage keywords the permanent really had as it left, including an empty
set, and to let sourceHasKeyword and hasKeyword answer from that record for a departed permanent instead of reading the
counters again. PermanentRemovalService already collects these keywords for setLastKnownKeywords, but it skips the call
when the set is empty, and the readers only add those keywords and never use them to rule one out. A creature whose
keyword counter was working as it left must keep the keyword.

The failing test is ArchetypeOfFinalityTest, "An opposing creature with a deathtouch counter that died deals damage
without deathtouch". It was written from reading the code and had not been run when this was reported.

---

## 411. A creature that can't have flying because of Archetype of Imagination still gets bonuses for creatures with flying when a later effect grants it flying

**Found:** 2026-12-22, card review of BNG 32 (Archetype of Imagination).

Archetype of Imagination says "Creatures your opponents control lose flying and can't have or gain flying." While an
effect says an object can't have an ability, continuous effects from static abilities that would add it don't apply to
that object (CR 113.11). The restriction is applied in layer 6 (CR 613.1f), before power and toughness changes in layer
7 (CR 613.1g). So an opponent's Great Hart enchanted with a Stratus Walk that entered after Archetype has no flying, and
that opponent's Favorable Winds must not give it +1/+1.

The engine gives it the bonus. The Archetype cards apply the restriction through GrantNonAbilityEffectEffect. For that
static form, LayerSystemService.applyL6Instance only calls CharacteristicState.addNonAbilityEffect and never
CharacteristicState.blockKeyword. The keyword is blocked there only when a CantHaveOrGainKeywordEffect arrives as a
granted ability or as a floating effect. RemoveKeywordEffect removes flying at Archetype's timestamp, but the later Aura
then adds it back to the state. GameQueryService.computeStaticBonus removes the blocked keyword only when it assembles
the final keyword set, so hasKeyword answers correctly. The filter of a static boost is answered by
PredicateEvaluationService.matchesPermanentPredicate from CharacteristicState.hasKeyword, which still reports flying.
The same happens with the other Archetype cards and their keywords.

The likely fix is to call state.blockKeyword in applyL6Instance when a harvested non-ability effect is a
CantHaveOrGainKeywordEffect. The block must also survive a later loss of all abilities, because loseAllAbilities and
loseAllNonManaAbilities clear blockedKeywords.

The failing test is ArchetypeOfImaginationTest, "An opposing creature whose later Aura can't give it flying gets no
bonus for creatures with flying". It was written from reading the code and had not been run when this was reported.

---

## 412. An animation or a boost that also grants a keyword creates the grant even though the creature can't gain that keyword, so the keyword appears once the restriction ends

**Found:** 2026-12-22, card review of BNG 32 (Archetype of Imagination).

If a resolving spell or ability creates a continuous effect that would add an ability to an object that can't have it,
that part of the effect does not apply, while its other parts still do (CR 113.11). The official ruling for Archetype of
Imagination says that such effects aren't created, so the creature doesn't get the ability even if Archetype leaves the
battlefield later in the turn. If Hydroform resolves on an opponent's Dryad Arbor, which is already a creature, while
you control Archetype of Imagination, the Arbor must become a 3/3 Elemental without flying and must stay without flying
after Archetype leaves.

The engine creates the flying grant anyway. AnimationSupport.addAnimationFloatingEffects adds a floating
GrantKeywordEffect for all of the animation's granted keywords without asking GameQueryService.cantHaveOrGainKeyword,
and AnimationSupport.animateWhileSource does the same. BoostEffectHandler.applyBoost has the same gap for a BoostEffect
with keywords, such as Bestial Fury's trample against Archetype of Aggression. While Archetype is on the battlefield the
keyword is hidden, but the floating effect is still there and gives the creature the keyword as soon as Archetype
leaves. GrantKeywordEffectHandler already filters the keywords through its private grantableKeywords method, so a plain
"gains flying" is handled correctly.

The likely fix is to move that filter into a shared helper and use it in both AnimationSupport methods and in
BoostEffectHandler.applyBoost, skipping the grant when no keyword is left.

The failing test is ArchetypeOfImaginationTest, "Flying from an animation that resolved under Archetype does not appear
after Archetype leaves". It was written from reading the code and had not been run when this was reported.

---

## 413. A permanent returned by persist, undying and several other graveyard returns doesn't count as having entered from a graveyard for its own "if it entered from your graveyard" ability

**Found:** 2026-12-22, card review of M21 88 (Archfiend's Vessel).

Archfiend's Vessel (M21 88) says "When this creature enters, if it entered from your graveyard or you cast it from your
graveyard, exile it. If you do, create a 5/5 black Demon creature token with flying." Undying returns the permanent from
the graveyard to the battlefield under its owner's control (CR 702.93a), and persist does the same with a -1/-1 counter
(CR 702.79a). If the Vessel's owner controls it when it returns this way, it entered from their graveyard, so the
intervening "if" condition is true (CR 603.4) and the ability must trigger.

The engine doesn't trigger it. PersistReturnEffectHandler.resolve, which handles both keywords, creates the permanent
with new Permanent(card) and calls setEnteredFromGraveyardOwnerId, but never sets enteredFromZone.
BattlefieldEntryService.putPermanentOntoBattlefield doesn't fill it in either. The EnteredFromZone case of
ConditionEvaluationService requires getEnteredFromZone() to be the graveyard before it compares the graveyard's owner,
so the condition is false and the Vessel stays on the battlefield without a Demon.

Other paths set only the owner in the same way: ReturnDyingCreatureToOwnerBattlefieldEffectHandler, the battlefield
destination in GraveyardChoiceHandlerService, TargetOpponentChoosesCardFromGraveyardEffectHandler,
PutTargetCreatureCardFromControllerGraveyardUnderTargetPlayerEffectHandler and
PutRandomCreatureFromRandomGraveyardOntoBattlefieldAndDealManaValueDamageEffectHandler. Phyrexian Dragon Engine uses the
same condition and is affected too. This differs from entry 137, where GraveyardReturnSupport.stealFromGraveyard sets
neither field: here the owner is recorded, so PermanentEnteredOrCastFromZonePredicate works and only the EnteredFromZone
condition fails.

The likely fix is to create these permanents with new Permanent(card, Zone.GRAVEYARD), or to have
Permanent.setEnteredFromGraveyardOwnerId also set enteredFromZone to the graveyard when the owner isn't null, so that
the two fields can't disagree.

The failing test is ArchfiendsVesselTest, "Returning it from your graveyard with undying exiles it and creates a Demon".
It was not run during the review; the defect was confirmed by reading the code.

---

## 414. Archipelagore and other mutate creatures can't be cast for their mutate cost

**Found:** 2026-12-22, card review of IKO 41 (Archipelagore).

Archipelagore has "Mutate {5}{U}". Mutate is an alternative cost: its controller may pay it rather than the mana cost,
and the spell then becomes a mutating creature spell that targets a non-Human creature with the same owner (CR
702.140a). As it resolves with a legal target it merges with that creature (CR 702.140c), which triggers "whenever this
creature mutates" abilities (CR 702.140d).

The constructor of Archipelagore declares only the Triggers.mutates() ability. It has no AlternateHandCast.mutate
casting option, and nothing in the engine derives one from the MUTATE keyword, so the card can be cast only for
{5}{U}{U} as an ordinary creature. The engine already supports the mechanic through SpellCastingService and
MutationSupport, and cards such as Dreamtail Heron, Chittering Harvester and Parcelbeast declare the option.

The same option is missing from Auspicious Starrix, Boneyard Lurker, Brokkos, Apex of Forever, Cavern Whisperer,
Cloudpiercer, Gemrazer, Glowstone Recluse, Huntmaster Liger, Illuna, Apex of Wishes, Majestic Auricorn, Mindleecher,
Necropanther, Pouncing Shoreshark, Sea-Dasher Octopus, Souvenir Snatcher, Vadrok, Apex of Thunder and Zagoth Mamba. The
comment on BrokkosApexOfForever says its graveyard mutate casting waits until the engine supports merging creature
spells, which it now does for casts from hand.

The likely fix is to add addCastingOption(AlternateHandCast.mutate("{5}{U}", ...)) to Archipelagore with the same
non-Human creature target filter Dreamtail Heron uses, and to do the same with the printed mutate cost on each of the
other cards. Brokkos also needs its permission to be cast from the graveyard using mutate.

The failing test is ArchipelagoreTest, "Can be cast for its mutate cost of {5}{U}, merging with a creature and
triggering its ability". It has not been run yet.

---

## 415. A permanent that watches for any creature dealing combat damage to an opponent, a player or its owner doesn't trigger if it dies in that same combat damage step, such as Archivist of Gondor

**Found:** 2026-12-22, card review of LTC 18 (Archivist of Gondor).

Archivist of Gondor (LTC 18, LTC 101, LTC 420) says "When your commander deals combat damage to a player, if there is no
monarch, you become the monarch." An ability triggers when a game event matches its trigger event (CR 603.2), and
objects that exist immediately after the event are checked to see whether it matched (CR 603.10). All combat damage is
dealt simultaneously (CR 510.2), and state-based actions are only checked afterwards, when a player would get priority
(CR 704.3). An Archivist that is dealt lethal damage in the same step in which your commander damages a player is
therefore still on the battlefield when the damage is dealt, so its ability must trigger and make you the monarch.

Instead nothing triggers. CombatDamageService.finishCombatDamageStep emits the AFTER_STATE_BASED_ACTIONS stage of
CombatDamageStepEvent after performStateBasedActions, and CombatDamageTriggers.putAfterStateBasedActions collects these
abilities in that stage. It works out which permanents have left in departedWatchersByController, but
processCombatDamageToPlayerTriggers passes them only to checkAllyCreatureCombatDamageToPlayerTriggers, the "a creature
you control" collector. DamageTriggers.checkAnyCreatureCombatDamageToOpponentTriggers takes its watchers from
EventAbilitySupport.watchers, and DamageTriggers.checkAnyCreatureCombatDamageToOwnerTriggers takes them from
GameData.forEachPermanent. Both read only the permanents still on the battlefield, so a watcher that has just died is
never asked.

The same path serves every permanent with Triggers.creatureDealsCombatDamageToOpponent(),
creatureDealsCombatDamageToPlayer() or creatureDealsCombatDamageToItsOwner(), for example Edric, Spymaster of Trest,
Cabal Slaver and Brood Sliver. This is separate from the entry about a modified creature that dies as it deals its
damage, where the watcher survives and its filter is judged too late.

The likely fix is to pass the departed permanents with their controllers to both DamageTriggers methods and to include
them among the watchers, as checkAllyCreatureCombatDamageToPlayerTriggers already does. Their abilities can be read from
the snapshot taken in the DEALT stage.

The failing test is ArchivistOfGondorTest, "Your commander's combat damage still makes you the monarch if Archivist dies
in the same damage step". It was not run during the review; the defect was confirmed by reading the code.

---

## 416. A card granted flashback several times by effects can only be cast for one of its flashback costs, with {0} always chosen

**Found:** 2026-12-22, card review of OTJ 39 (Archmage's Newt).

Archmage's Newt (OTJ 39) gives an instant or sorcery card in its controller's graveyard flashback at its mana cost, or
flashback {0} if the Newt is saddled. A ruling on the card (2024-04-12) says that if a card has multiple instances of
flashback, you may choose any of its flashback costs to pay. Each instance of an ability functions independently (CR
113.2c), and the player announces which alternative cost they pay as they cast the spell (CR 601.2b, 118.9a). This
matters for a card such as Blaze ({X}{R}): with flashback {0} X must be 0, but with the flashback at its mana cost the
player can choose and pay for X = 3. A card can get both in one turn when an unsaddled and a saddled Newt deal combat
damage, when one Newt connects in two combats, or when another effect such as Snapcaster Mage's also targets the card.

The engine doesn't offer that choice. Each grant is stored as its own floating GrantedCardAbilityEffect, but
CastingPermissionService.graveyardCastPermissions adds only one entry of the kind GRANTED_FLASHBACK. Its cost comes from
grantedFlashbackManaCost, which returns {0} as soon as any grant is without paying the mana cost, then the newest fixed
cost, and the card's mana cost only when neither exists. SpellCastingService.graveyardFlashbackManaCost reads the same
method, so the cast pays {0}, and choosing X = 3 is refused with "X must be 0 when paying an alternative cost without
X". A fixed cost, such as the one The Fugitive Doctor grants, hides a grant at the card's mana cost in the same way.

The likely fix is to list one granted flashback permission for each distinct granted cost, with something that
identifies the grant or cost as part of the permission's id, and to have the cast pay the cost of the named permission.
The graveyard view and the client would then show the costs separately. Entry 381 describes the same kind of missing
choice for filtered graveyard permissions, but that comes from a different lookup.

The failing test is ArchmagesNewtTest, "A card granted flashback at its mana cost and then flashback {0} can still be
cast for its mana cost with X = 3". If the fix makes the player name the permission when several apply, the test's cast
must name the one at the mana cost. It has not been run yet; the defect was found by reading the code.

---

## 417. A "whenever you cast a spell, copy it" ability gives the copy to an opponent who gained control of the spell before the ability resolved

**Found:** 2026-12-22, card review of WOC 9 (Archmage of Echoes).

Archmage of Echoes (WOC 9) says "Whenever you cast a Faerie or Wizard permanent spell, copy it." A copy of a spell is
controlled and owned by the player under whose control it was put on the stack (CR 707.10). That player is the
controller of the resolving ability, whoever controls the original spell by then. If a player casts Hypnotic Sprite and
the opponent takes the spell with Aethersnatch in response to the ability, the opponent gets the original, and
Archmage's controller must still get the token copy.

The engine gives both to the opponent. CopyTriggeringSpellEffectHandler.resolve uses the controller of the copied spell
as the copier whenever the effect's copiers field is null. CopySupport.triggeringSpell returns the live stack entry
while the spell is still on the stack, and GainControlOfTargetSpellEffectHandler has already changed that entry's
controller through StackEntry.gainControl. The copy is therefore created under the new controller. copyOntoEachPermanent
has the same default. Every other card whose "you" ability uses CopyTriggeringSpellEffect without naming its copiers
should be affected too, including storm and replicate, which are built from the same effect.

The likely fix is to make the resolving entry's controller the default copier. Cards whose text has another player copy
the spell ("that player copies it") rely on the present default, so they would have to name that player through
copiedBy. As an immediate fix for this card alone, ArchmageOfEchoes could call copiedBy(Subjects.you()).

The failing test is ArchmageOfEchoesTest, "Archmage's controller gets the copy even if an opponent gained control of the
original spell". It was not run during the review; the defect was confirmed by reading the code.

---

## 420. A bargained spell counts as kicked, so Ertai's Trickery counters it and it uses up Vine Gecko's first kicked spell

**Found:** 2026-12-22, card review of WOE 2 (Archon's Glory).

Archon's Glory (WOE 2) has bargain, an optional additional cost of sacrificing an artifact, enchantment, or token (CR
702.166a). A spell whose controller declares the intention to pay that cost has been bargained (CR 702.166b). A spell
has been kicked only if its controller declares the intention to pay one of its kicker costs (CR 702.33d). A bargained
spell without kicker is therefore not kicked, and Ertai's Trickery ("Counter target spell if it was kicked") must not
counter it.

The ArchonsGlory constructor declares bargain as a KickerEffect with the sacrifice-only constructor, which sets
countsAsKicker to true. StackEntry.wasKicked looks only at the paid flag and countsAsKicker, so it returns true for a
bargained spell. PredicateEvaluationService and TargetLegalityService answer StackEntryKickedPredicate with that method,
so Ertai's Trickery counters the spell. SpellEvents.asCast also writes the value into the turn history.
GameData.getKickedSpellsCastThisTurn then lists the bargained spell, and
ReduceCastCostForFirstMatchingSpellEachTurnEffectHandler takes it for the first kicked spell of the turn, which costs
Vine Gecko's controller the reduction on a later spell that really is kicked. SpellTriggers.kickedCount and the mana
spending checks in SpellCastingService exclude Keyword.BARGAIN themselves, so cast triggers such as Roost of Drakes are
not affected.

The other bargain cards declare the cost with the same KickerEffect, among them Torch the Tower, Candy Grapple, Ice Out,
Johann's Stopgap, Stonesplitter Bolt, Back for Seconds, Beseech the Mirror and Hamlet Glutton, so they are affected too.

The likely fix is to declare bargain with countsAsKicker set to false, ideally through one shared KickerEffect factory
for bargain that all these cards use, or to make StackEntry.wasKicked exclude spells with bargain as
SpellTriggers.kickedCount does. Several places use wasKicked to ask whether the optional cost was paid and must read the
plain kicked flag instead: ReturnTargetCardsFromGraveyardToHandEffectHandler (Back for Seconds),
SearchLibraryForCardToExileFaceDownAndMayCastOrPutIntoHandEffectHandler (Beseech the Mirror), and the target group size
in StackEntry. The other callers, TargetRedirectionSupport and the spell trigger entry in SpellTriggers, should be
checked as well.

The failing test is ArchonsGloryTest, "A bargained spell isn't kicked, so Ertai's Trickery doesn't counter it". It was
added without being run.

---

## 421. The original controller instead of the player a creature enters under chooses its card type when Gather Specimens takes it

**Found:** 2026-12-22, card review of C20 202 (Archon of Valor's Reach).

Archon of Valor's Reach (C20 202) says "As this creature enters, choose artifact, enchantment, instant, sorcery, or
planeswalker." That is a replacement effect (CR 614.1c). Gather Specimens (ALA 45) changes under whose control the
creature enters, and such an effect is applied first (CR 616.1b). Its official ruling of 2008-10-01 says that if Voice
of All would enter under an opponent's control, you choose the color as it enters under your control. The Gather
Specimens player must therefore choose the Archon's card type.

The engine asks the player who cast the Archon. StackResolutionService.resolveCreatureSpell computes
enteringControllerId with GameQueryService.resolveGatherSpecimensController and uses it for the Clone copy choice, but
then passes the unchanged controllerId to beginChooseCardTypeOnEnter. The permanent is redirected only after the answer,
when it is placed. The neighboring call to beginChooseCardNameOnEnter passes the same controllerId, and
GraveyardReturnSupport.putCardOntoBattlefield also begins its card type and card name choices for the original
controller. EnterChoiceContinuation.enterWithCardType then runs the legend rule check and the enters processing with the
original controller id too.

The likely fix is to resolve the entering controller before these choices begin, as is already done for Clone, and to
pass that player to the card type and card name choices in both places and to the processing that follows the answer.

The failing test is ArchonOfValorsReachTest, "The player the Archon enters under because of Gather Specimens chooses the
type". It was not run during the review; the defect was confirmed by reading the code.

---

## 422. A permanent spell that chooses a card type as it enters still makes the choice when an effect such as Humility has removed its abilities

**Found:** 2026-12-22, card review of C20 202 (Archon of Valor's Reach).

Archon of Valor's Reach (C20 202) chooses a card type as it enters, which is a replacement effect (CR 614.1c). CR 614.12
says to determine which such effects apply by checking the characteristics of the permanent as it would exist on the
battlefield, including continuous effects that already exist and would apply to it. With Humility on the battlefield the
Archon would have no abilities there, so no type is chosen. If Humility later leaves, the Archon has no chosen type and
restricts nothing.

The engine asks for the type anyway. StackResolutionService.beginChooseCardTypeOnEnter looks for
ChooseCardTypeOnEnterEffect among the card's static effects and never checks whether the entering permanent has lost its
printed abilities. The answer is stored on the permanent, so the restriction starts to apply once Humility leaves.
BattlefieldEntryBatchSupport.beginCardTypeChoice has no such check either.

The likely fix is to skip the choice when GameQueryService.hasLostPrintedAbilitiesAsEntering is true for the prepared
permanent and the player it will enter under, and to let the spell continue through normal resolution. The card name
choice beside it, beginChooseCardNameOnEnter, should be checked at the same time. Entries 224 and 248 describe the same
omission for color choices and for enter-as-a-copy choices, but those are made in other methods, so fixing them doesn't
fix this.

The failing test is ArchonOfValorsReachTest, "Enters without a type choice while Humility removes its abilities". It was
not run during the review; the defect was confirmed by reading the code.

---

## 424. Mana abilities that cost mana, such as Arcum's Astrolabe's, are left out of the mana a player could still make, so a payment that needs their color isn't offered

**Found:** 2026-12-22, card review of MH1 220 (Arcum's Astrolabe).

Arcum's Astrolabe says "{1}, {T}: Add one mana of any color." A player may activate a mana ability whenever a rule or
effect asks for a mana payment, even in the middle of resolving an ability (CR 605.3a). When Flameblast Dragon attacks
and its ability lets its controller pay {X}{R}, a controller with an untapped Arcum's Astrolabe and three untapped
Plains can spend one white mana on Astrolabe to make {R} and pay X = 2 with the other two Plains.

The engine counts no red mana and judges the cost unpayable, so the payment is never offered. UnlessPaysEffectHandler
offers a payment only when ResolutionCostPaymentService.couldPossiblyPay accepts it, and the bound on X comes from
ResolutionCostPaymentService.mostXPayable. The mana still available comes from PotentialManaService.buildManaWindowPool
or buildManaWindowPoolForSpecialAction. The tap abilities in that pool pass through canTapForManaNow, which requires
isFreeTapManaAbility and so rejects every ability with a mana cost. The second loop in buildManaWindowPool, for
abilities that don't tap, also skips any ability whose getManaCost() isn't null. The method's Javadoc promises that a
question bounded by this pool never leaves out mana the player could make, which isn't true for these abilities.

The same pool is used by CastPayability and CastAnnouncer for the kicker, X and other cost questions of a spell being
cast, so those are too restrictive in the same way when the color or snow mana has to come from such an ability. Every
mana ability with a mana cost is affected, including other permanents that turn one mana into another color. Adding the
mana to the pool before the question is asked avoids the problem.

The likely fix is to have the mana window pool model mana abilities that cost mana as conversions: when the rest of the
pool can pay the ability's cost, offer its output with the source's traits (snow for Astrolabe) and record the mana
spent on it as an overcount, so the total doesn't rise. The payment itself is still checked against the real pool.

The failing test is in ArcumsAstrolabeTest: "A payment of {X}{R} counts the red mana an untapped Astrolabe could make
from a Plains". It has not been run yet; the defect was found by reading the code.

---

## 426. A token copy of a card that "is every creature type", such as Mistform Ultimus, keeps every creature type when the copy effect makes it only a Demon or Zombie

**Found:** 2026-12-22, card review of FIN 89 (Ardyn, the Usurper).

Ardyn, the Usurper (FIN 89) creates "a token that's a copy of that card, except it's a 5/5 black Demon." The official
ruling says the token is a Demon instead of its other types. When a copy effect provides a specific set of values for a
characteristic, a characteristic-defining ability of the copied object that defines that characteristic isn't copied (CR
707.9d). Mistform Ultimus says "Mistform Ultimus is every creature type (even if this card isn't on the battlefield)",
which is a characteristic-defining ability (CR 604.3a). A token Ardyn makes from it must be only a Demon.

The engine creates a token with every creature type. CreateTokenCopyOfCardEffectHandler applies the exception through
TokenCopySupport.replaceCreatureTypes, after TokenCopySupport.buildTokenCopyCard has already copied the card's static
abilities. replaceCreatureTypes replaces the printed subtypes and removes the changeling keyword, but leaves a copied
GrantAllCreatureTypesToOwnCreaturesEffect whose subject is the source. LayerSystemService then applies that effect to
the token and adds every creature type back. buildTokenCopyCard does leave the ability out, using
definesOwnCreatureTypes, but only when the types are given by the copy effect's creatureSubtypeOverride, which this path
doesn't use.

The Scarab God, Hour of Eternity, God-Pharaoh's Gift and Lazotep Quarry use the same withCreatureTypesInstead option and
have the same problem with their Zombie tokens.

The likely fix is for TokenCopySupport.replaceCreatureTypes to also remove the static effects that
definesOwnCreatureTypes recognizes from the token card, for example with Card.removeEffectsIf, as it already removes
changeling. Its recursive call would then cover the back face too.

The failing test is in ArdynTheUsurperTest: "The token doesn't copy an "is every creature type" ability, so it is only a
Demon". It was not run during the review; the defect was confirmed by reading the code.

---

## 427. An ability of a plane that has been planeswalked away from counts the counters the plane had when the ability triggered instead of the counters it last had

**Found:** 2026-12-22, card review of OPC2 10 (Aretopolis).

Aretopolis says "Whenever chaos ensues, put a scroll counter on Aretopolis, then draw cards equal to the number of
scroll counters on it." An ability on the stack exists independently of its source and checks information about the
source as it resolves. If the source is no longer where it is expected to be, its last known information is used (CR
113.7a, CR 608.2h). A face-up plane card that is turned face down becomes a new object (CR 311.6), so a pending ability
must use the counters the plane had just before it was turned face down.

The engine uses an older count. PlanechaseService.trigger, StateTriggerService.checkPlanarStateTriggers and the trigger
pipeline each store a copy of the PlanarObject on the stack entry when the ability triggers.
AmountEvaluationService.sourcePlanarObject reads the live plane while it is face up, and otherwise falls back to that
stored copy. PlanechaseService.finishPlaneswalk and PlanechaseService.planeswalkTo clear the face-up planes without
updating the copies held by entries on the stack. Counters added or removed after the ability triggered are therefore
lost. With nine scroll counters and two chaos abilities on the stack, the first puts the tenth counter and draws ten
cards, and the state trigger then planeswalks away. The second ability should draw ten cards but draws nine.
Aretopolis's life gain ability reads its amount the same way, as does any other plane ability that uses
CountersOnSource.

The likely fix is to refresh the stored copy as a plane leaves, as PermanentRemovalService already does with the source
permanent snapshot. Before the face-up list is cleared in finishPlaneswalk and planeswalkTo, each entry from
GameData.stackEntriesAndTriggerRecords, and the resolving or pending entry, whose source planar object has the departing
object's id should get a fresh copy of that object.

The failing test is AretopolisTest, "A chaos ability still on the stack after planeswalking away draws for the counters
Aretopolis last had".

---

## 428. Argentum Masticore doesn't have its printed protection from multicolored

**Found:** 2026-12-22, card review of ONE 222 (Argentum Masticore).

Argentum Masticore (ONE 222) has "First strike, protection from multicolored". A multicolored object is two or more of
the five colors (CR 105.2b). The Masticore therefore can't be targeted by multicolored spells or by abilities from
multicolored sources (CR 702.16b), can't be enchanted by multicolored Auras (CR 702.16c), has all damage from
multicolored sources prevented (CR 702.16e) and can't be blocked by multicolored creatures (CR 702.16f).

The engine gives it no protection at all. The ArgentumMasticore constructor adds only the upkeep trigger. Protection
isn't a loaded keyword: GameQueryService.hasProtectionFromMulticolored reads it only from the card's static effects,
through printedProtectionEffects, and from granted effects. With no such effect on the card, a blue and red Serum-Core
Chimera can block it, and multicolored removal can target it.

The likely fix is to add addStaticEffect(new ProtectionFromMulticoloredEffect()) to the ArgentumMasticore constructor,
as SoldierOfThePantheon, StonecoilSerpent and SpectrumSentinel do.

The failing test is ArgentumMasticoreTest, "Protection from multicolored stops a multicolored creature from blocking
it". It was not run during the review; the defect was confirmed by reading the code.

---

## 429. A double-faced or meld card that is a copy of a melding creature melds with that creature's partner into its own unrelated back face

**Found:** 2026-12-22, card review of BRO 256 (Argoth, Sanctum of Nature).

Titania, Voice of Gaea exiles itself and a land named Argoth, Sanctum of Nature, then melds them into Titania, Gaea
Incarnate. Only two cards belonging to the same meld pair can be melded (CR 701.42b), and objects that can't be melded
stay in their current zone (CR 701.42c). If the permanent with Titania's ability is really another card that is a copy
of Titania, that card and Argoth must both be exiled and remain in exile.

MeldWithNamedCreatureEffectHandler.meld checks that neither permanent is a token, that the source's original card has
some back face, and that the partner's original card has the expected name. It never checks that the source's original
card is the meld card whose ability is resolving. A single-faced card copying Titania is handled correctly only because
it has no back face. A nontoken card with a back face passes the check, and the handler puts that back face onto the
battlefield as the meld result. For example, Mishra, Claimed by Gix as a copy of Titania melds with Argoth into Mishra,
Lost to Phyrexia, and Mirrorhall Mimic as a copy of Titania puts Ghastly Mimicry onto the battlefield as a melded
permanent. Every card using MeldWithNamedCreatureEffect shares the defect.

The likely fix is to verify the source's physical card as well as the partner's before melding, for example by giving
MeldWithNamedCreatureEffect the name of the source meld card or of the expected meld result and comparing it with the
source's original card or its back face. On a mismatch the existing branch that exiles both permanents without melding
should be used.

The failing test is ArgothSanctumOfNatureTest, "Argoth and a Mishra that is a copy of Titania stay exiled because they
aren't a meld pair". It has not been run yet.

---

## 430. An activated ability with several targets can be activated targeting a permanent that has protection from its source

**Found:** 2026-12-22, card review of USG 233 (Argothian Elder).

Argothian Elder (USG 233) is a green creature with "{T}: Untap two target lands." A permanent with protection can't be
targeted by abilities from a source with the stated quality (CR 702.16b), and targets are announced under that
restriction when an ability is activated (CR 601.2c via CR 602.2b). A Dryad Arbor equipped with Sword of Body and Mind
has protection from green, so it can't be chosen as one of the two lands.

The engine accepts the activation. ActivationTargets.validatePermanentAbilityTargets sends an ability with several
targets to TargetLegalityService.validateMultiTargetAbility. For each permanent that method checks shroud, hexproof,
hexproof from a color, the restrictions on non-color and Wall-only sources, and the filter of the target's position, but
it never asks GameQueryService.hasProtectionFrom or hasProtectionFromSource. The single-target path,
TargetLegalityService.validateActivatedAbilityTargeting, does ask both. The cost is therefore paid and the ability goes
on the stack with an illegal target. The check on resolution, isBattlefieldTargetLegalOnResolution, does look at
protection, so the protected land isn't untapped, but the activation should never have been possible. ValidTargetService
also checks protection when it lists targets for the client, so the server accepts a target that it doesn't offer.

Every activated ability validated by validateMultiTargetAbility is affected. From reading the code, the same method also
lacks two other checks that the single-target path makes: GameQueryService.cantBeTargetOfOpponentAbilities (Shanna,
Sisay's Legacy) and GameQueryService.abilityCardTypeRestriction.

The likely fix is to move the per-permanent checks of validateActivatedAbilityTargeting (protection from the source's
colors, protection from the source, and the two ability restrictions) into one helper and call it for each permanent
target in validateMultiTargetAbility as well.

The failing test is ArgothianElderTest, "Can't target a land with protection from green". It was written from reading
the code and had not been run when this was reported.

---

## 431. Arid Archway's first enters ability doesn't surveil when it returns the same Archway after it was flickered in response

**Found:** 2026-12-22, card review of OTJ 252 (Arid Archway).

Arid Archway (OTJ 252) says "When this land enters, return a land you control to its owner's hand. If another Desert was
returned this way, surveil 1." An object that moves from one zone to another becomes a new object with no memory of, or
relation to, its previous existence (CR 400.7), and a triggered ability exists on the stack independently of its source
(CR 113.7a). So if Archway is flickered in response to its enters ability, for example with Ghostly Flicker, the Archway
that comes back is a different object from the source of the first ability. Returning it with that first ability returns
another Desert, and the player must surveil 1.

The engine doesn't surveil. The AridArchway constructor tests the returned permanent with
HappenedThisWay.toA(StepKind.RETURN, ...) and a negated PermanentIsSourceCardPredicate. ConditionEvaluationService.isMet
passes it to ConditionEvaluationService.matchesPermanent, which builds the FilterContext with the source card's id and
the source permanent snapshot, but never with the source permanent's id, although ConditionContext carries it.
PredicateEvaluationService compares permanent ids for PermanentIsSourceCardPredicate only when the context has a source
permanent id, and otherwise compares card ids. The flickered Archway is a new Permanent around the same Card, so it is
taken for the source and is not "another" Desert.

The likely fix is to add withSourcePermanentId(ctx.sourcePermanentId()) to the filter context in
ConditionEvaluationService.matchesPermanent. ConditionContext.forStackEntry already fills that id from the entry. Other
conditions that use PermanentIsSourceCardPredicate through this method have the same problem when their source has left
and returned as a new object, so they should be checked with the change.

The failing test is in AridArchwayTest: "Arid Archway flickered in response is another Desert for its first ability". It
was not run during the review; the defect was confirmed by reading the code.

---

## 432. A card milled by Ark of Hunger or Tablet of Discovery can't be played when a replacement effect exiles it instead of putting it into the graveyard

**Found:** 2026-12-22, card review of SOS 173 (Ark of Hunger).

Ark of Hunger (SOS 173) says "{T}: Mill a card. You may play that card this turn." CR 701.17c says that an effect that
refers to a milled card can find that card in the zone it moved to from the library, as long as that zone is a public
zone. With Rest in Peace on the battlefield the milled card goes to exile, which is a public zone when the card is face
up, so Ark of Hunger's controller may still play it from exile that turn. Tablet of Discovery uses the same wording and
the same composition.

The engine grants no permission in that case. MillEffectHandler.recordMilled records the exiled card, and
SubjectResolutionService.cardsThisWay locates it in exile for StepKind.MILL. Both cards then use
AllowCastTargetCardFromGraveyardThisTurnEffect.of(Subjects.cardsThisWay(StepKind.MILL), false), and
AllowCastTargetCardFromGraveyardThisTurnEffectHandler.resolve skips every located card whose zone is not the graveyard.
The card stays in exile and can't be played.

The likely fix is to have the two cards use
AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL)).alsoFromGraveyard(), as Locke, Treasure
Hunter already does with a cast-only version. Its graveyard permission must be checked to also allow playing a milled
land from the graveyard, since these cards say "play" and not "cast". The present graveyard-only effect should stay as
it is for cards that say "from your graveyard".

Failing test: ArkOfHungerTest, "A milled card exiled instead of going to the graveyard may be played from exile this
turn".

---

## 433. Abilities granted by an emblem, such as the haste and tap ability from Arlinn, Embraced by the Moon, survive a later effect that makes the creature lose all abilities

**Found:** 2026-12-22, card review of INR 230 (Arlinn Kord // Arlinn, Embraced by the Moon).

Arlinn, Embraced by the Moon's emblem says "Creatures you control have haste and '{T}: This creature deals damage equal
to its power to any target.'" Ability-adding and ability-removing effects are both applied in layer 6 (CR 613.1f), in
timestamp order (CR 613.7). The effect of a static ability has the timestamp of the object it is on (CR 613.7a), here
the emblem, and an effect from a resolving spell gets its timestamp when it is created (CR 613.7b). So when Turn to Frog
resolves on a creature after the emblem was created, that creature must lose haste and the granted activated ability
until end of turn. If Turn to Frog resolved before the emblem was created, the creature keeps both.

The engine leaves the creature with haste and the tap ability in both orders. LayerSystemService does not collect
emblems as layer 6 sources; its Javadoc lists them as unmanaged sources whose grants are added outside timestamp order.
The emblem loop in the static bonus assembly of GameQueryService adds the keywords and activated abilities to the
accumulator without looking at Emblem.timestamp, and the assembly then unions them with the finished layered keywords
and granted abilities. ActivationSources.battlefieldAbilities removes only the printed abilities and adds every granted
one. Other emblems that grant keywords or activated abilities, such as those of Domri Rade and Elspeth, Knight-Errant,
go through the same code, and so does an effect that removes a single keyword.

The likely fix is to collect the ability-granting effects of emblems as layer 6 instances in LayerSystemService with the
emblem's timestamp, and to suppress their output in the emblem loop, as is done for face-up planar objects. A smaller
fix is to skip an emblem's grants when a "loses all abilities" effect on the permanent has a later timestamp, but that
would not cover the removal of single keywords.

The failing test is ArlinnKordTest, "A creature that loses all abilities after the emblem is created loses the emblem's
abilities". It was not run during the review; the defect was confirmed by reading the code.

---

## 434. An emblem that affects creatures, such as Arlinn, Embraced by the Moon's, ignores a permanent that is a creature only because of a type-changing effect

**Found:** 2026-12-22, card review of INR 230 (Arlinn Kord // Arlinn, Embraced by the Moon).

Arlinn, Embraced by the Moon's emblem gives haste and a tap ability to creatures its owner controls. Type-changing
effects are applied in layer 4 (CR 613.1d), before ability-adding effects in layer 6 (CR 613.1f). With Nature's Revolt
on the battlefield ("All lands are 2/2 creatures that are still lands"), a Forest controlled by the emblem's owner is a
creature and must have haste and the tap ability.

The engine gives the Forest neither. The emblem's effects name permanents you control with a
PermanentIsCreaturePredicate filter. The emblem loop in the static bonus assembly of GameQueryService evaluates the
filters of GrantKeywordEffect and GrantActivatedAbilityEffect with PredicateEvaluationService.matchesPermanentPredicate
and null game data, to avoid recursion. Without game data, the PermanentIsCreaturePredicate case of that method reads
only the printed card types and awakening counters, never the layered state. Lands and artifacts turned into creatures
are therefore skipped, and a printed creature that is no longer a creature would still get the abilities. The branches
for SetBasePowerToughnessEffect, DynamicStaticBoostEffect and GrantTriggeredAbilityEffect in the same loop evaluate
their filters the same way, so filters of other emblems that depend on types are affected too. Ancient Ooze's defect has
a similar symptom but is in AmountEvaluationService, and fixing it would not fix this one.

The likely fix is to evaluate these filters with PredicateEvaluationService.matchesStaticFilter and a FilterContext that
carries the emblem's controller, as the StaticBoostEffect branch of the same loop already does. That method reads the
layer 4 state of the current pass without recursion. LayerSystemService.applyLayer7b evaluates an emblem's
SetBasePowerToughnessEffect filter with a null context as well and should be changed at the same time.

The failing test is ArlinnKordTest, "The emblem gives its abilities to a land that has become a creature". It was not
run during the review; the defect was confirmed by reading the code.

---

## 435. "Each creature you control enters with an additional +1/+1 counter" from a resolved ability ignores a noncreature card that enters as a creature

**Found:** 2026-12-22, card review of MID 211 (Arlinn, the Pack's Hope // Arlinn, the Moon's Fury).

Arlinn, the Pack's Hope (MID 211) says "Until your next turn, ... each creature you control enters with an additional
+1/+1 counter on it." This is a replacement effect (CR 614.1c). CR 614.12 says to determine which such effects apply by
checking the characteristics of the permanent as it would exist on the battlefield, including continuous effects that
already exist and would apply to it. With March of the Machines on the battlefield, Moonsilver Key would enter as an
artifact creature, so it must get the counter.

The engine gives it none. BattlefieldPlacementService.applyAdditionalEnterCountersThisTurn returns early unless
permanent.getCard().hasType(CardType.CREATURE), which reads only the card's own types. For the same reason a creature
card that wouldn't be a creature on the battlefield passes the check and gets a counter it shouldn't have. Zameck
Guildmage uses the same effect and is affected too. The sibling method for static abilities,
applyControlledCreaturesEnterWithAdditionalCounters, already uses isCreatureAsEntering.

The likely fix is to replace the printed type check with isCreatureAsEntering(gameData, controllerId, permanent), made
only when a matching floating effect exists so that ordinary entries don't pay for the extra query.

The failing test is in ArlinnThePacksHopeTest: "+1 gives a counter to an artifact that enters as a creature because of
March of the Machines". It was not run during the review; the defect was confirmed by reading the code.

---

## 436. A permanent that has lost daybound or nightbound still transforms as it becomes night or day

**Found:** 2026-12-22, card review of MID 211 (Arlinn, the Pack's Hope // Arlinn, the Moon's Fury).

Daybound and nightbound are static abilities of the permanent that has them (CR 702.145b, 702.145e). Imprisoned in the
Moon (EMN 65) makes the enchanted permanent lose all other abilities, which applies in layer 6 (CR 613.1f). An Arlinn,
the Pack's Hope (MID 211) enchanted with it has no daybound, so it must stay on its front face as it becomes night.

The engine transforms it anyway. DayNightService.transformDayNightPermanents selects permanents by
permanent.getCard().getKeywords() containing DAYBOUND or NIGHTBOUND, which are the printed keywords of the current face,
and never asks whether the permanent still has the ability. Every daybound and nightbound card is affected, with any
effect that removes all abilities. AnimationSupport.isDayNightBound reads the printed keywords in the same way, so a
permanent without daybound is also wrongly prevented from being transformed by other effects.

The likely fix is to test the effective keyword, or to skip permanents for which
GameQueryService.hasLostPrintedAbilities is true, in both places. Because a player transforms such a permanent any time
it has the ability on the wrong face (CR 702.145c, 702.145f), one that regains daybound at night must then transform at
that moment.

The failing test is in ArlinnThePacksHopeTest: "Arlinn doesn't transform as it becomes night after losing daybound". It
was not run during the review; the defect was confirmed by reading the code.

---

## 437. A daybound or nightbound permanent that phases in on the wrong face for the current day or night doesn't transform

**Found:** 2026-12-22, card review of MID 211 (Arlinn, the Pack's Hope // Arlinn, the Moon's Fury).

Any time a player controls a permanent that is front face up with daybound and it's night, that player transforms it,
and any time a player controls a permanent that is back face up with nightbound and it's day, that player transforms it.
This happens immediately (CR 702.145c, 702.145f). A phased-out permanent is treated as though it does not exist (CR
702.26b), so it doesn't transform while it is phased out, but it must do so as soon as it phases in. For example,
Arlinn, the Moon's Fury (MID 211) becomes a creature at night and is phased out with Slip Out the Back. It becomes day
during the opponent's untap step and is still day when Arlinn phases in. Arlinn must transform into Arlinn, the Pack's
Hope.

The engine leaves it on its nightbound face. DayNightService.transformDayNightPermanents runs only when the designation
changes and visits only playerBattlefields, while phased-out permanents are kept in phasedOutPermanents.
PhasingService.phaseIn puts the permanent back on the battlefield without checking its face against the current
designation, and UntapStepService then calls DayNightService.checkAtUntap, which does nothing when the designation stays
the same. The permanent stays on the wrong face until the designation changes again. Every daybound and nightbound card
is affected.

The likely fix is a DayNightService method that transforms every permanent on the wrong face for the current
designation, called by PhasingService after all simultaneous phasing in and out is done and before the day or night
check of the untap step.

The failing test is in ArlinnThePacksHopeTest: "Arlinn transforms on phasing in if it became day while phased out". It
was not run during the review; the defect was confirmed by reading the code.

---

## 438. "Whenever enchanted creature deals damage" triggers once for each recipient of simultaneous noncombat damage instead of once for the total

**Found:** 2026-12-22, card review of INV 229 (Armadillo Cloak).

Armadillo Cloak (INV 229) says "Whenever enchanted creature deals damage, you gain that much life." An ability triggers
only once each time its trigger event occurs (CR 603.2c), and the event here is the creature dealing damage, with no
mention of a recipient. When an enchanted Thrashing Wumpus deals 1 damage to each creature and each player, that is one
occurrence, so the Cloak should trigger once and gain life equal to all of that damage.

The engine puts one ability on the stack for each recipient. For permanents, DamageSupport.finishPermanentDamage calls
queueEnchantedCreatureDealsDamageTrigger for every damaged permanent, which emits a DamageDealtEvent.DealtByCreature of
its own. For players, DamageTriggers.toPlayer calls queueEnchantedCreatureDealsDamageTriggers for every damaged player.
With only the Wumpus on the battlefield, three abilities of 1 life each go on the stack instead of one of 3. The life
total usually ends up the same, but the number of abilities and life-gain events is wrong, which matters to effects that
counter a triggered ability and to "whenever you gain life" abilities. Combat damage is right, because
CombatDamageTriggers.dealt queues the ability once with the source's total. The creature's own "whenever this deals
damage" abilities are also totalled for noncombat damage, through DamageDealtEvent.SourcesDealtDamage. Every card using
Triggers.enchantedCreatureDealsDamage() shares the defect: Spirit Link, Vampiric Link, Spirit Loop, Soul Link, Guilty
Conscience and Visions of Brutality.

The likely fix is to add up the enchanted creature's noncombat damage per source and damage event and to queue the
ability once with that total, as is done for the source's own abilities, removing the per-recipient calls. The attached
Auras and their abilities have to be read as the damage is dealt, and damage dealt by separate instructions of one
resolution has to stay separate events.

The failing test is ArmadilloCloakTest, "Noncombat damage dealt to several creatures and players at once triggers once
for the total". It was added from reading the code and has not been run.

---

## 439. "Whenever enchanted creature deals damage" triggers twice for noncombat damage to a permanent that is both a planeswalker and a creature

**Found:** 2026-12-22, card review of INV 229 (Armadillo Cloak).

Armadillo Cloak (INV 229) gains its controller life equal to the damage the enchanted creature deals. Damage dealt to a
permanent that is both a planeswalker and a creature removes loyalty counters (CR 120.3c) and is marked on it (CR
120.3e), but it is dealt only once, so the ability should count it once (CR 603.2c). During its controller's turn Gideon
Blackblade is a creature that is still a planeswalker. If damage can't be prevented because of Flaring Pain and a
Thrashing Wumpus with the Cloak deals 1 damage to each creature and each player, the damage to Gideon should gain 1
life.

The engine gains 2 life for it. In DamageSupport.finishPermanentDamage, the planeswalker branch calls
queueEnchantedCreatureDealsDamageTrigger after removing the loyalty counters and returns only when the permanent isn't a
creature or uses its toughness as loyalty. For a planeswalker creature the method continues to the creature part, which
marks the damage and calls queueEnchantedCreatureDealsDamageTrigger again with the same amount, or does so in the wither
and infect branch. The battle branch has the same structure, so a battle that is also a creature is counted twice too.
Lifelink is not affected, because those branches apply it only when they return. All cards using
Triggers.enchantedCreatureDealsDamage() are affected, such as Spirit Link, Vampiric Link and Guilty Conscience, which
would deal double damage.

The likely fix is to queue the ability once per call of finishPermanentDamage, for example only on the paths that return
from the planeswalker and battle branches, leaving the creature part to queue it otherwise. Queuing the ability once for
each source's total noncombat damage instead of in this method would also remove the double count.

The failing test is ArmadilloCloakTest, "Noncombat damage to a planeswalker that is also a creature is counted only
once". It was added from reading the code and has not been run.

---

## 440. Armed and Armored and Beatrix, Loyal General can't attach an artifact that became an Equipment through an effect, such as Bludgeon Brawl's

**Found:** 2026-12-22, card review of NEC 80 (Armed and Armored).

Armed and Armored (NEC 80, KHM 379) says "Choose a Dwarf you control. Attach any number of Equipment you control to it."
Effects that change an object's subtype apply in layer 4 (CR 613.1d), so a noncreature artifact that Bludgeon Brawl
makes an Equipment, or a Blood token that Arterial Alchemy makes one, is an Equipment its controller may attach this
way.

The engine never offers such an artifact.
AttachAnyNumberOfControlledEquipmentToTargetCreatureEffectHandler.controlledEquipmentIds first tests
GameQueryService.permanentHasSubtype(equipment, CardSubtype.EQUIPMENT), a static method that reads only the subtypes on
the card (or the last known ones) and misses a granted Equipment subtype. If the player controls no printed Equipment,
no choice is made at all and nothing is attached. Beatrix, Loyal General uses the same handler and is affected in the
same way.

The likely fix is to remove that test. EquipSupport.canAttachEquipment, called right after it, already requires the
Equipment subtype through GameQueryService.hasEffectiveSubtype, which includes granted subtypes.
EquipSupport.attachEquipment makes the same check, so the attachment itself needs no change.

The failing test is ArmedAndArmoredTest, "Can attach an artifact that Bludgeon Brawl made an Equipment". It was not run
during the review; the defect was confirmed by reading the code.

---

## 441. A keyword granted by an Aura or Equipment "as long as" the attached creature has some quality, such as Armament of Nyx's double strike, survives a later effect that makes the creature lose all abilities

**Found:** 2026-12-22, card review of JOU 4 (Armament of Nyx).

Armament of Nyx (JOU 4) says "Enchanted creature has double strike as long as it's an enchantment." Ability-adding and
ability-removing effects are both applied in layer 6 (CR 613.1f), in timestamp order (CR 613.7). The effect of a static
ability has the timestamp of the object it is on (CR 613.7a), an Aura gets a new timestamp when it becomes attached (CR
613.7e), and an effect from a resolving spell gets its timestamp when it is created (CR 613.7b). So when Humble resolves
on a Hopeful Eidolon that is already enchanted with Armament of Nyx, the Eidolon must lose double strike until end of
turn. If the Aura becomes attached after Humble resolved, the creature has double strike.

The engine leaves the creature with double strike in both orders. The card wraps its GrantKeywordEffect in an
EnchantedPermanentConditionalEffect. LayerSystemService.admitsConditionalWrapper admits that wrapper in layer 6 only
when one of its branches is a "loses all abilities" effect, so the grant takes no part in the layered pass.
EnchantedPermanentConditionalEffectHandler adds the keyword to the accumulator during the static bonus assembly in
GameQueryService instead, and the assembly then unions the accumulator's keywords with the finished layered keywords.
Granted effects are checked there with survivesAbilityLoss against the source's timestamp, but keywords are not. An
effect that removes only that one keyword is ignored in the same way. Other cards that grant a keyword through this
wrapper, such as Runes of the Deus, take the same path.

This is related to the entry about Aerial Engineer's flying, which concerns ConditionalEffect wrappers around a static
boost and conditions missing from ConditionBoardStability. Admitting those would not change this wrapper, which is
handled by its own branch of admitsConditionalWrapper and has a permanent predicate instead of a condition.

The likely fix is to admit EnchantedPermanentConditionalEffect in layer 6 when one of its branches grants a keyword,
judging its filter on the attached permanent against the states computed so far, as is already done for Ray of Frost,
and applying the matching branch at the source's timestamp. The power and toughness part of a boost that also grants a
keyword must still be applied once in layer 7c. Alternatively, the assembly could record each keyword grant's timestamp
and compare it with later removals when the keywords are merged, which would also cover the Aerial Engineer entry.

The failing test is ArmamentOfNyxTest, "A later effect that makes the enchanted enchantment creature lose all abilities
removes double strike". It was not run during the review; the defect was confirmed by reading the code.

---

## 442. Ward granted by another permanent, such as Armguard Familiar's to the equipped creature, still triggers after an effect made the creature lose ward

**Found:** 2026-12-22, card review of NEO 46 (Armguard Familiar).

Armguard Familiar (NEO 46) says "Equipped creature gets +2/+1 and has ward {2}." Shay Cormac (ACR 65) says "{1}:
Permanents your opponents control lose hexproof, indestructible, protection, shroud, and ward until end of turn." An
effect that removes an ability removes all instances of it (CR 113.10b), and ability-adding and ability-removing effects
both apply in layer 6 (CR 613.1f). When Shay's ability resolves after the Familiar became attached, the equipped
creature must lose the granted ward, and a spell Shay's controller then casts at it must not cause a ward trigger.

The engine still triggers the granted ward and counters the spell unless its controller pays {2}. LayerSystemService
applies RemoveKeywordEffect by removing only the keyword from the creature's state, while the granted TriggeredAbility
stays among its granted abilities. TargetTriggers.collectBecomesTargetOfOpponentCounterTriggers is meant to drop the
ability of a removed ward, but its printedWardRemoved check requires the creature's own card to have the ward keyword. A
creature without printed ward, such as Grizzly Bears, therefore keeps the granted ability. TriggerIndex.wardCosts has
the same printed-keyword condition. From reading the code, Psychic Paper's granted ward is affected in the same way even
though that card also grants the keyword. Armguard Familiar grants only the triggered ability and not Keyword.WARD, so
the engine can't tell from the keyword whether the equipped creature has ward.

The likely fix is to make removal of ward also remove granted ward abilities that are older than the removal, in
timestamp order with the grants in layer 6, so that both TargetTriggers and TriggerIndex.wardCosts read the result. Ward
granted after the removal must still work, and a "counter it unless" ability that isn't ward must stay. Armguard
Familiar and other cards that grant ward only as a triggered ability should also grant Keyword.WARD, as Psychic Paper
does, or the granted ability should be marked as ward.

The failing test is in ArmguardFamiliarTest: "The equipped creature's ward doesn't trigger after an effect made it lose
ward". It was added from reading the code and has not been run yet.

---

## 445. A perpetual +1/+1 given to a creature that is a copy is lost when it leaves the battlefield or stops being a copy

**Found:** 2026-12-22, card review of YSNC 16 (Arming Gala).

Arming Gala (YSNC 16) perpetually gives +1/+1 to creatures you control. A perpetual change belongs to the physical card
and stays with it in every zone. If a Clone that entered as a copy of Grizzly Bears gets the boost and is then returned
to its owner's hand, the Clone card must still have +1/+1. When it is cast again and its controller declines to copy
anything, it must enter as a 1/1 and survive.

The engine forgets the boost, so that Clone enters as a 0/0 and dies. PermanentCopierService.applyCloneCopy gives the
copying permanent a newly created Card with its own id, while the physical card stays in Permanent.getOriginalCard().
PerpetuallyBoostOtherControlledCreaturesAndCardsInHandAndLibraryEffectHandler.resolve passes permanent.getCard() to
PerpetualCardPowerToughnessSupport.remember, so the modifier is stored under the id of the temporary copied card and is
never found again once that card is gone. Stalwart Speartail uses the same handler.
PerpetuallyBoostTargetCreatureEffectHandler.resolve also passes target.getCard() and has the same defect.

The likely fix is to store the modifier under permanent.getOriginalCard() in both handlers. The keyword and triggered
ability grants, such as PerpetuallyGrantKeywordToMatchingCardsEffectHandler, already do this. GameQueryService already
adds the modifier of the original card to a permanent that is a copy, so the boost would still apply on the battlefield.
The other callers of PerpetualCardPowerToughnessSupport.remember that pass a permanent's current card should be checked
as well.

The failing test is ArmingGalaTest, "A Clone boosted while it is a copy keeps the boost after it is returned to hand and
cast again". It was not run during the review; the defect was confirmed by reading the code.

---

## 446. "You may draw" several cards is still offered to a player whose one-card-per-turn limit allows only some of those draws

**Found:** 2026-12-22, card review of MSH 203 (Armor Wars).

Armor Wars (MSH 203) has the chapter ability "You may draw a card for each artifact you control. If you do, each
opponent draws a card." CR 121.2b says that when an effect says a player can't draw more than one card each turn, and
another effect offers that player a choice to draw multiple cards, the player can't choose to do so. With Spirit of the
Labyrinth on the battlefield, no card drawn yet this turn and two artifacts under the Saga's controller, the draw can't
be chosen, so nobody draws.

The engine offers the choice anyway. MayEffectHandler.resolve checks an optional draw by the controller with
DrawService.isDrawPrevented(gameData, playerId), which only asks whether the very next draw is prevented. It never looks
at the DrawCardEffect's amount. With one draw still allowed the check passes, the player accepts, draws one card, and
the rest of the sequence makes each opponent draw. Any other optional draw of two or more cards by "you" that is built
as a MayEffect around a DrawCardEffect goes through the same check.

This is a different cause from the documented defects about optional draws. In those the next draw is already
impossible, and the check is skipped because a discard follows or because the draw names another player. Here the check
runs but ignores how many cards would be drawn.

The likely fix is to evaluate the DrawCardEffect's amount in both draw checks of MayEffectHandler and, when it is more
than one, call the existing DrawService.isDrawPrevented overload with committedDraws set to the amount minus one, as
ResolutionCostPaymentService already does for a draw of several cards.

The failing test is ArmorWarsTest, "Chapter I isn't offered when it would draw two cards and its controller can draw
only one this turn". It was not run during the review; the defect was confirmed by reading the code.

---

## 452. Attaching several Equipment with one instruction moves them one at a time, so protection granted by the first keeps a later one on its previous creature.

**Found:** 2026-12-22, card review of FIC 336 (Armory Automaton).

Armory Automaton (FIC 336, C16 51) says "Whenever this creature enters or attacks, you may attach any number of target
Equipment to it." This is one action taken on several objects, which is in most cases processed simultaneously (CR
608.2f). Whether each Equipment can be attached must therefore be judged before any of them moves. If Sword of Fire and
Ice and the red Embercleave are both targeted while Embercleave is attached to another creature, both become attached to
the Automaton. The Automaton then has protection from red, so Embercleave becomes unattached as a state-based action and
remains on the battlefield (CR 702.16d, 704.5n). It must not still be attached to its previous creature.

The engine attaches the Equipment one after another. AttachSourceEquipmentToTargetCreatureEffectHandler.resolve loops
over the attachments and calls EquipSupport.canAttach and then EquipSupport.attach for each before going on to the next.
Once the Sword is attached, GameQueryService.hasProtectionFromSource finds protection from red on the Automaton, so
canAttach refuses Embercleave and the loop skips it. Embercleave stays on its previous creature, which keeps the bonus.
If Embercleave is processed first, it does move and is then unattached, so the result depends on the order of the
targets. Other cards that attach a set of Equipment or Auras to one permanent or player through this handler use the
same loop.

The likely fix is to do what attachEachToItsHost in the same class already does: first collect every attachment that can
legally be attached to the host, then attach all of them. The attachToCard method has the same check-and-move loop and
should be changed in the same way.

The failing test is ArmoryAutomatonTest, "Attaches all targeted Equipment at once, so protection granted by one doesn't
keep another on its previous creature". It was added from reading the code and has not been run locally.

---

## 456. A creature put onto the battlefield attacking from hand doesn't trigger "enters attacking" abilities when its controller has a choice of what it attacks

**Found:** 2026-12-22, card review of MAT 16 (Arni Metalbrow).

Arni Metalbrow (MAT 16) says "Whenever a creature you control attacks or enters attacking, you may pay {1}{R}." CR 508.4
says the controller of a creature put onto the battlefield attacking chooses what it's attacking as it enters, so it is
already attacking when enters triggers are checked (CR 603.6a). Arni's official ruling (2023-05-12) says that putting a
creature onto the battlefield attacking with the ability causes the ability to trigger again.

CardChoiceHandlerService.resolveUntargetedCardChoice makes the creature attacking before it processes the enters
abilities only when there is a single legal attack target. When the opponent also controls a planeswalker or protects a
battle, chooseAttackTarget is true. The method then calls handleCreatureEnteredBattlefield while the creature isn't
attacking and begins the attack target choice only at the end. RulesEventPipeline.triggerEnteringObservers judges Arni's
PermanentIsAttackingPredicate filter during that call, so it doesn't match.
ChosenPermanentActionContinuation.attackChosenTarget later marks the creature as attacking but triggers nothing. The
same happens when Ilharg, the Raze-Boar puts the creature onto the battlefield.

The likely fix is to make the attack target choice before the enters abilities are processed, and to process them once
the creature is attacking the chosen player or permanent. Marking the creature as attacking first would not be enough,
because the triggered ability also records what it is attacking. Other paths that offer the attack choice after the
creature has entered, such as MakeChosenPermanentAttackingEffectHandler, should be checked for the same order.

The failing test is in ArniMetalbrowTest: "A creature put onto the battlefield attacking triggers the ability when its
controller chooses what it attacks". It has not been run yet.

---

## 457. A creature put onto the battlefield attacking from hand attacks a planeswalker that already left the battlefield instead of the defending player

**Found:** 2026-12-22, card review of MAT 16 (Arni Metalbrow).

Arni Metalbrow (MAT 16) puts a creature card from hand onto the battlefield tapped and attacking without saying what it
attacks. CR 508.4 then lets its controller choose among the defending players, their planeswalkers and the battles they
protect as it enters. If the attacked planeswalker left before the ability resolves and the opponent has no other
planeswalker or battle, the defending player is the only legal choice, so the creature must attack that player.

CardChoiceHandlerService.resolveUntargetedCardChoice counts the legal attack targets. With only one, it calls
enterAttackingWithInheritedTarget, which copies the attacked target recorded on the resolving ability, or the source
creature's current attack target, without checking that it is still legal. The creature therefore enters attacking the
id of the planeswalker that is gone. CombatDamageService.accumulatePlayerDamageInternal finds no permanent with that id
and returns, so the unblocked creature deals no combat damage.

The likely fix is to use the single id returned by AttackLegalityService.getValidAttackTargetIds when there is only one,
as MakeChosenPermanentAttackingEffectHandler.resolve already does. Every effect that puts a card from hand onto the
battlefield attacking through this method is affected.

The failing test is in ArniMetalbrowTest: "After the attacked planeswalker leaves, the creature put onto the battlefield
attacks the defending player". It has not been run yet.

---

## 458. A copy creature put onto the battlefield attacking from hand doesn't let its controller choose what it attacks

**Found:** 2026-12-22, card review of MAT 16 (Arni Metalbrow).

Arni Metalbrow (MAT 16) puts a creature card from hand onto the battlefield tapped and attacking. CR 508.4 says its
controller chooses which defending player, planeswalker or battle it is attacking as it enters. That also holds for a
creature that enters as a copy, such as Phantasmal Image.

CardChoiceHandlerService.resolveUntargetedCardChoice begins the entry, and CloneService.beginEntryCopyChoice pauses it
with the question whether the creature enters as a copy. When the method reaches its attack target choice, that question
is still open, so its isAwaitingInput branch calls enterAttackingWithInheritedTarget instead of offering the choice.
CloneService.completeCloneEntry later places the creature and never asks. With Arni attacking the player and the
opponent controlling a planeswalker, the copy always attacks the player.

This resembles the documented defect for a Clone returned from a graveyard by Alesha, Who Smiles at Death, but that one
is in GraveyardReturnSupport and the fix described there doesn't reach this path. The likely fix here is to defer the
attack target choice while another choice is open, for example by inserting a MakeChosenPermanentAttackingEffect for the
permanent into the parked stack entry. The creature must also be attacking before its enters triggers are checked, so
that Arni still triggers for it.

The failing test is in ArniMetalbrowTest: "A Phantasmal Image put onto the battlefield as a copy can attack a
planeswalker while Arni attacks the player". It has not been run yet.

---

## 459. Arrester's Zeal grants flying to a player who gained control of it during their main phase although an opponent cast it

**Found:** 2026-12-22, card review of RNA 4 (Arrester's Zeal).

Arrester's Zeal (RNA 4, RVR 4) says "Addendum — If you cast this spell during your main phase, that creature gains
flying until end of turn." "You" on an object refers to its controller (CR 109.5). If an opponent casts Arrester's Zeal
during your main phase and you gain control of it with Aethersnatch, you control the spell but didn't cast it, so the
creature must get only +2/+2.

The engine also grants flying. The ArrestersZeal constructor combines new WasCast() with new ControllerMainPhase(). In
ConditionEvaluationService, the first is true for any spell that isn't a copy and has a source zone, and the second only
compares the spell's current controller with the active player during a main phase. Neither looks at who cast the spell,
although StackEntry.gainControl remembers the original caster and StackEntry.getCasterId returns it. Arrester's
Admonition, Code of Constraint and Sentinel's Mark use the same pair of conditions.

The likely fix is a condition that is true only when the spell was cast, its caster is its current controller, and it
was cast during that player's main phase. StackEntry already records the last part as castDuringMainPhase for the
caster, so the CastDuringMainPhase condition could also require the resolving entry's getCasterId to equal its
controller, and these cards could use it. As written, CastDuringMainPhase doesn't compare the caster with the controller
either, so cards that use it need the same comparison where their text says "you cast this spell". Switching to new
WasCast(true) alone would not work, because that form reads the caster only from a permanent and is false for a
resolving instant. Entry 321 concerns the caster recorded on a permanent and its fix would not change this case.

The failing test is ArrestersZealTest, "Gaining control of an opponent's spell during your main phase does not grant
flying". It has not been run yet; the defect was confirmed by reading the code.

---

## 460. A player who gains control of an addendum spell during their own main phase gets the addendum bonus although they didn't cast it

**Found:** 2026-12-22, card review of RNA 31 (Arrester's Admonition).

Arrester's Admonition (RNA 31) says "Addendum — If you cast this spell during your main phase, draw a card." "You" on an
object refers to its controller (CR 109.5). If a player casts it during an opponent's main phase and that opponent gains
control of it with Aethersnatch, the new controller didn't cast the spell, so nobody draws a card.

The engine makes the new controller draw. The ArrestersAdmonition constructor gates the draw with AllOf(new WasCast(),
new ControllerMainPhase()), which is evaluated as the spell resolves. In ConditionEvaluationService, the WasCast case
without byController only checks that the resolving spell isn't a copy and has a source zone, and never looks at who
cast it. The ControllerMainPhase case compares the active player with the current controller, which
GainControlOfTargetSpellEffectHandler has changed through StackEntry.gainControl. Both are true for the player who took
the spell during their own main phase. ArrestersZeal and CodeOfConstraint use the same pair of conditions for their
addendum and are affected in the same way.

The likely fix is a condition that is true only if the spell was cast during its caster's main phase and
StackEntry.getCasterId, which keeps the original caster, equals the current controller. new WasCast(true) alone doesn't
work today, because its byController form reads only a permanent and is always false for a resolving instant, so it
would have to read the caster of the resolving stack entry as well. Switching to CastDuringMainPhase alone isn't enough
either: it reads a flag stamped for the original caster, so a player who takes the spell during the caster's main phase
would then get the bonus. This differs from the documented defect of Annie Flash, the Veteran, which is about a
permanent's enters ability and is fixed by the existing permanent form of the condition.

The failing test is ArrestersAdmonitionTest, "A player who gains control of the spell during their main phase doesn't
draw, because they didn't cast it". It was not run during the review; the defect was confirmed by reading the code.

---

## 461. A spell that divides a fixed amount of damage among any number of targets can't be cast with zero targets

**Found:** 2026-12-22, card review of ZEN 2 (Arrow Volley Trap).

Arrow Volley Trap (ZEN 2) deals 5 damage divided as its controller chooses among any number of target attacking
creatures. CR 107.1c says that a player instructed to choose "any number" may choose any positive number or zero, and CR
115.6 says that a spell that requires targets may allow zero targets to be chosen. CR 601.2d only requires that each
chosen target receives at least one of what is divided, so with no targets there is nothing to divide. The card's
rulings say only that each target must be assigned at least 1 damage.

The engine refuses the cast. In SpellCastingService, the divided damage branch for a Fixed total requires the
assignments to add up to the total. Its only exception is for a card with an X-scaled target group and X equal to 0, and
it never reads DealDividedDamageEffect.allowsZeroTargetsWithPositiveTotal. An empty division therefore fails with
"Damage assignments must sum to 5". The comment there cites a Pyrotechnics ruling of 2014-11-24 for requiring at least
one target, but the published rulings of that date only say that each target must be assigned at least 1 damage. In a
cast made through the cast session, CastAnnouncer.announceDivision also requires a target, because
divisionAllowsNoTargets reads the same flag and the ArrowVolleyTrap constructor leaves it false. CastLegality, on the
other hand, treats an unbounded division as optional, so the spell is offered even when no creature is attacking.

The likely fix is to set allowsZeroTargetsWithPositiveTotal for effects worded "any number of targets" and to have the
Fixed branch accept an empty division when it is set, as the branch for dynamic totals already does for Impact
Resonance. Cards worded "one, two, or three targets", such as Arc Lightning, must keep requiring a target. Other fixed
divisions among any number of targets, such as Pyrotechnics, Boulderfall, Spreading Flames and Volley of Boulders, are
affected too, and their tests currently expect the refusal. The X-based and other dynamic divisions that don't set the
flag, such as Rolling Thunder and Jaws of Stone, should be checked at the same time.

The failing test is ArrowVolleyTrapTest, "Can be cast with zero targets, dealing no damage". It has not been run; the
failure is expected from reading the code.

---

## 462. Arterial Alchemy turns nontoken copies of a Blood token into Equipment

**Found:** 2026-12-22, card review of VOC 23 (Arterial Alchemy).

Arterial Alchemy (VOC 23) says "Blood tokens you control are Equipment in addition to their other types and have
'Equipped creature gets +2/+0' and equip {2}." Its official ruling of 2025-01-24 says that an effect that refers to a
Blood token means any artifact token with the subtype Blood. A token is a marker used to represent any permanent that
isn't represented by a card (CR 111.1), and a copy acquires only the copiable values of the original's characteristics
(CR 707.2). A Sculpting Steel that entered as a copy of a Blood token therefore has the Blood subtype and the Blood
ability but is not a token, so Arterial Alchemy must not affect it.

The engine makes such a copy an Equipment, gives it the +2/+0 ability and lets its controller equip it for {2}. The
ArterialAlchemy constructor builds one filter, new PermanentHasSubtypePredicate(CardSubtype.BLOOD), and passes it to the
GrantSubtypeEffect, the GrantEffectEffect and the GrantActivatedAbilityEffect. That filter never asks whether the
permanent is a token.

The likely fix is to combine the filter with PermanentIsTokenPredicate in a PermanentAllOfPredicate, as Voldaren
Bloodcaster does for its Blood tokens, and to use it for all three static effects.

The failing test is ArterialAlchemyTest, "A nontoken copy of a Blood token doesn't become Equipment". It was not run
during the review; the defect was confirmed by reading the code.

---

## 463. Arsenal Thresher and creatures with amplify still offer their reveal choice when an effect such as Humility has removed their abilities

**Found:** 2026-12-22, card review of ARB 131 (Arsenal Thresher).

Arsenal Thresher (ARB 131) says "As this creature enters, you may reveal any number of other artifact cards from your
hand. This creature enters with a +1/+1 counter on it for each card revealed this way." These are replacement effects
(CR 614.1c). CR 614.12 says to determine which such effects apply by checking the characteristics of the permanent as it
would exist on the battlefield, including continuous effects that already exist and would apply to it. With Humility on
the battlefield the Thresher would have no abilities there, so there is nothing to reveal and it must enter without a
choice.

The engine asks for the reveal anyway. BattlefieldPlacementService.beginAmplifyChoice checks only
GameData.losesAllAbilitiesByEffect, which doesn't cover a static effect such as Humility's on a permanent that hasn't
entered yet. It then opens a RevealAnyNumberOfCardsFromHandChoice. BattlefieldPlacementService.applyEnterWithCounters
does check GameQueryService.hasLostPrintedAbilitiesAsEntering, so no counters are placed, but the player has been asked
to show hidden cards for nothing. Every card with AmplifyEffect is affected. Entries 224, 248 and 422 describe the same
omission for color, copy and card type choices, but those are made in other methods, so fixing them doesn't fix this.

The likely fix is for beginAmplifyChoice to return false when hasLostPrintedAbilitiesAsEntering is true for the
permanent and the player it will enter under, as beginUnleashChoice and beginRiotChoices already do.

The failing test is ArsenalThresherTest, "Enters without a reveal choice while Humility removes its abilities". It was
not run during the review; the defect was confirmed by reading the code.

---

## 464. The original controller instead of the player a creature enters under reveals cards for Arsenal Thresher or amplify when Gather Specimens takes a creature returned from a graveyard

**Found:** 2026-12-22, card review of ARB 131 (Arsenal Thresher).

Arsenal Thresher (ARB 131) has its controller reveal artifact cards from their hand as it enters, which is a replacement
effect (CR 614.1c). Gather Specimens (ALA 45) changes under whose control a creature enters, and such an effect is
applied first (CR 616.1b). Its official ruling of 2008-10-01 says it is applied before any other replacement effect that
modifies how the creature enters, and that the player it enters under makes choices such as Voice of All's color. If an
opponent casts Zombify on their Arsenal Thresher after you resolved Gather Specimens, you must choose which artifact
cards to reveal from your own hand.

The engine asks the opponent and offers the opponent's cards. GraveyardReturnSupport.putCardOntoBattlefield passes the
original controller to BattlefieldEntryService.putPermanentOntoBattlefield. BattlefieldPlacementService.place then calls
beginAmplifyChoice, which uses request.controllerId() both for the player and for the hand. Only later does place call
resolveEnteringController, so the creature enters under the Gather Specimens player's control with counters for the
other player's cards. A creature spell isn't affected, because StackResolutionService.resolveCreatureSpell resolves the
entering controller before it places the permanent. Entry 421 describes a similar fault for card type and card name
choices, but those begin in other methods.

The likely fix is to resolve the entering controller at the start of BattlefieldPlacementService.place and to use the
updated request for every choice made before the permanent enters. beginUnleashChoice and beginRiotChoices read
request.controllerId() in the same way and should be covered too. The finishing step after the answer,
ResolvedPermanentSpellEntrySupport.finishResumedEntry, also uses the request's controller to find the permanent, so it
needs the resolved player as well.

The failing test is ArsenalThresherTest, "Returned from a graveyard under Gather Specimens, the player it enters under
reveals the cards". It was not run during the review; the defect was confirmed by reading the code.

---

## 465. Amplify lets a player reveal cards that are entering the battlefield at the same time as the creature with amplify

**Found:** 2026-12-22, card review of ARB 131 (Arsenal Thresher).

Amplify says "You can't reveal this card or any other cards that are entering the battlefield at the same time as this
card" (CR 702.38a). If Tooth and Nail (MRD 134) puts two Kilnmouth Dragons (LGN 104) from hand onto the battlefield,
neither can be revealed for the other, so with no other Dragon card in hand both enter without counters.

The engine offers each Dragon for the other. PutCardsOntoBattlefieldTogetherEffectHandler sends the held cards to
BattlefieldEntryBatchSupport.begin, which leaves them in hand until every choice is made.
BattlefieldPlacementService.beginAmplifyChoice then collects the matching cards in that hand and excludes only the
entering card itself, not the other members of the batch. Each Dragon can therefore enter with three +1/+1 counters it
shouldn't have.

The likely fix is for beginAmplifyChoice to exclude the other cards of the pending entry batch when the ability is
amplify. Arsenal Thresher (ARB 131) uses the same AmplifyEffect but must keep offering them: its ruling of 2009-05-01
says another artifact entering from hand at the same time may be revealed for it, and that two Arsenal Threshers may be
revealed for each other. AmplifyEffect therefore needs a way to tell the two wordings apart.

No failing test was added, because the affected amplify cards were outside the test files this review could edit; the
defect was confirmed by reading the code. ArsenalThresherTest, "Two entering from hand at the same time can each be
revealed for the other", covers the behavior the fix must preserve.

---

## 466. A creature put onto the battlefield attacking from the top of the library never triggers "enters attacking" abilities

**Found:** 2026-12-22, card review of BLC 41 (Arthur, Marigold Knight).

Arthur, Marigold Knight (BLC 41) says "You may put a creature card from among them onto the battlefield tapped and
attacking." CR 508.4 says the controller of a creature put onto the battlefield attacking chooses what it's attacking as
it enters, so it is already attacking when enters-the-battlefield abilities are checked (CR 603.6a). If the chosen card
is Arni Metalbrow, whose ability triggers whenever a creature its controller controls attacks or enters attacking, that
ability must trigger.

Arthur's LookAtTopCardsEffect makes the creature attacking through a LibrarySelectionFollowUp holding
MakeChosenPermanentAttackingEffect. LibraryChoiceHandlerService.completeLibraryRevealChoice places the card, taps it and
calls BattlefieldEntryService.handleCreatureEnteredBattlefield while it isn't attacking. Only afterwards does
queueLibrarySelectionFollowUp insert the follow-up, and MakeChosenPermanentAttackingEffectHandler.resolve marks the
creature as attacking when that step resolves. RulesEventPipeline.triggerEnteringObservers has by then judged Arni's
PermanentIsAttackingPredicate filter against a creature that wasn't attacking, so nothing triggers. Unlike the
documented defect for creatures put onto the battlefield from hand, which needs more than one legal attack target, this
happens every time. Winota, Joiner of Forces uses the same follow-up mechanism to make its creature attack.

The likely fix is to make attacking part of the entry on this path. LookAtTopCardsEffect and LibraryRevealChoice could
carry a tapped-and-attacking destination, so that completeLibraryRevealChoice settles the attack target and marks the
creature as attacking before it processes the enters abilities. When there are several legal targets, the enters
abilities should wait until the choice is answered. This could share its solution with the put-from-hand path in
CardChoiceHandlerService.resolveUntargetedCardChoice.

The failing test is ArthurMarigoldKnightTest, "Arni Metalbrow put onto the battlefield attacking triggers its own
enters-attacking ability". It has not been run; the defect was confirmed by reading the code.

---

## 467. Triggered abilities can target a creature that can't be the target of abilities from their source's card type, such as one enchanted by Artifact Ward

**Found:** 2026-12-22, card review of ATQ 3 (Artifact Ward).

Artifact Ward (ATQ 3) says "Enchanted creature can't be the target of abilities from artifact sources." A triggered
ability's targets are chosen as it is put on the stack (CR 115.1d, 603.3d), so the enters ability of an artifact such as
Meteor Golem can't choose the enchanted creature.

The engine offers that creature. TargetLegalityService.checkTriggeredPermanentTargetableReason calls only
checkSpellProtection and untargetableReason, and neither asks GameQueryService.cantBeTargetedByAbilityFromCardType.
TriggerTargetCollector, ETBTokenTargetService, TriggeredAbilityQueueService and StepTriggerService rely on that method
for their candidates. The resolution check, isBlockedByAbilityTargetingRestriction, does look at the restriction, so the
ability is put on the stack with an illegal target and then does nothing. Its controller should have had to choose
another legal target, or the ability should have been removed from the stack if there was none. From reading the code,
the same method also misses GameQueryService.cantBeTargetOfOpponentAbilities (Shanna, Sisay's Legacy). Entry 430
describes the same missing checks for activated abilities with several targets, which go through a different method.

The likely fix is to call isBlockedByAbilityTargetingRestriction from checkTriggeredPermanentTargetableReason, with the
source permanent's id where the caller knows it.

The failing test is ArtifactWardTest, "A triggered ability of an artifact can't choose the enchanted creature as its
target". It was written from reading the code and had not been run when this was reported.

---

## 469. An Equipment that lost its abilities still restricts which creatures can block the equipped creature

**Found:** 2026-12-22, card review of ATQ 3 (Artifact Ward).

Prowler's Helm limits which creatures can block the equipped creature. That restriction is a static ability of the
Equipment. When Immovable Rod makes the Equipment lose all abilities (CR 613.1f), the Equipment stays attached but the
restriction should no longer apply.

The engine keeps applying it. BlockLegalityService.buildAttackerFacts goes through the permanents attached to the
attacker and adds every BlockabilityRestrictionEffect from source.getCard().getStaticEffects(). It skips only face-down
attachments and never asks GameQueryService.hasLostPrintedAbilities. The list it reads, built in
buildBlockLegalityContext, isn't filtered either, and findPairRestrictionDenial applies the restrictions without a later
check. GameQueryService.hasAuraWithEffect, collectAuraEffects and attachedPermanentRestrictions all skip an attachment
that lost its printed abilities.

The likely fix is to skip attachments for which hasLostPrintedAbilities is true in that loop of buildAttackerFacts.

This was found by reading the code Artifact Ward (ATQ 3) uses for "can't be blocked by artifact creatures". No failing
test was added, because the case needs an Equipment and doesn't involve Artifact Ward itself. A test in ProwlersHelmTest
with Immovable Rod would cover it.

---

## 470. A "becomes a copy, except it has this ability" ability doesn't give the copy that ability if its source became a copy of something else before it resolved

**Found:** 2026-12-22, card review of THS 40 (Artisan of Forms).

Artisan of Forms (THS 40) says "you may have this creature become a copy of target creature, except it has this
ability." The copy effect itself gives the ability to the copy, and the ability becomes part of the copy's copiable
values (CR 707.9a). The triggered ability exists on the stack independently of its source (CR 113.7a), so it doesn't
matter whether the permanent still has the ability when it resolves.

BecomeCopyOfSubjectEffectHandler.becomeCopy looks for the ability to keep only among the activated and triggered
abilities of the copier's current card (asItWas = copier.getCard()). Suppose a heroic trigger targeting Hill Giant is on
the stack and an opponent responds with Cytoshape, making Artisan a copy of Grizzly Bears. The current card then has no
ability containing the copy effect, so both keptActivated and keptTriggered are empty. The trigger resolves and Artisan
becomes a Hill Giant without heroic. The copy has no stated duration, so the ability is lost for good. The same code
serves the other users of keepingThisAbility, such as Cryptoplasm, Unstable Shapeshifter, Protean Thaumaturge, Dimir
Doppelganger and Volrath, the Shapestealer.

The likely fix is to take the kept ability from the resolving ability rather than from the permanent: when the current
card doesn't have it, find it on the stack entry's card, which is the source's card as the ability was put on the stack,
and copy its target group from that card as well. The linked copy scope of a kept activated ability must then also come
from that card.

The failing test is in ArtisanOfFormsTest: "The copy has heroic even if Artisan became another creature before the
trigger resolved".

---

## 473. Changing the text of a permanent whose activation cost names a creature type, such as Goblin Sledder, doesn't change what the cost requires

**Found:** 2026-12-22, card review of ONS 67 (Artificial Evolution).

Goblin Sledder (ONS 209) says "Sacrifice a Goblin: Target creature gets +1/+1 until end of turn." Artificial Evolution
(ONS 67) says "Change the text of target spell or permanent by replacing all instances of one creature type with
another." A text-changing effect can apply to the words of an object's rules text (CR 612.1), and it changes a creature
type word used as a creature type (CR 612.2). The activation cost is everything before the colon (CR 602.1a), so it is
part of that text. If Goblin is changed to Elf on Goblin Sledder, its cost must be "Sacrifice an Elf", which Elvish
Warrior or the Sledder itself, now an Elf, can pay.

The engine still asks for a Goblin. The cost is a SacrificePermanentCost with a PermanentHasSubtypePredicate(GOBLIN),
and SacrificePermanentCostHandler finds its candidates with that printed filter. In the activation code only
ActivatedAbilityExecutionService.snapshotEffects passes the ability's effects through TextChangeTransformer.transform.
It runs for the effects put on the stack and skips every CostEffect. The private TextChangeTransformer.apply(CardEffect,
Substitution) also has no case for SacrificePermanentCost and would return it unchanged. With only Elves on the
battlefield, the changed Sledder's ability therefore can't be activated at all. Other costs that name a creature type,
land type or color are not rewritten either.

The likely fix is to read the activated ability through its source's text changes once, before its costs are checked,
offered and paid, and to add cases to TextChangeTransformer.apply for SacrificePermanentCost and the other cost records
that hold a permanent or card predicate. The cost's description text, used in the prompts, should follow the changed
word as well.

The failing test is in ArtificialEvolutionTest: "Goblin Sledder changed from Goblin to Elf has an Elf sacrificed for its
cost". It was not run during the review; the defect was confirmed by reading the code.

---

## 474. Arvinox, the Mind Flail and many Theros Gods lose every card type except enchantment, not just creature, while their "isn't a creature" ability applies

**Found:** 2026-12-22, card review of SLD 340 (Arvinox, the Mind Flail).

Arvinox, the Mind Flail (SLD 340) says "Arvinox isn't a creature unless you control three or more permanents you don't
own." The effect removes only the creature card type. Under CR 205.1a only the subtypes correlated with the removed card
type go with it, and every other card type stays. With Mycosynth Lattice ("All permanents are artifacts in addition to
their other types") already on the battlefield, Arvinox must be an artifact enchantment that isn't a creature.

The ArvinoxTheMindFlail constructor instead uses SetCardTypesEffect(Set.of(CardType.ENCHANTMENT), Subjects.source()).
The SetCardTypesEffect case in LayerSystemService calls overrideCardTypes with that set, which replaces all of the
permanent's card types. When the effect that added the other type has an earlier timestamp, it is applied first (CR
613.7) and its type is then wiped.

The same SetCardTypesEffect call on the source appears in KruphixGodOfHorizons, KeranosGodOfStorms, KlothysGodOfDestiny,
ThassaDeepDwelling, NyleaGodOfTheHunt, AthreosShroudVeiled, AthreosGodOfPassage, XenagosGodOfRevels,
EpharaGodOfThePolis, ErebosBleakHearted, IroasGodOfVictory, PhenaxGodOfDeception, PurphorosBronzeBlooded and
PharikaGodOfAffliction. These classes were found by searching for the call and were not reviewed one by one. The Aplan
Mortarium entry describes a similar mistake made with a different effect.

The likely fix is to use RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source()) inside the same
ConditionalEffect, as HeliodSunCrowned and HeliodGodOfTheSun already do. That effect removes only the creature type and
its creature subtypes.

The failing test is ArvinoxTheMindFlailTest, "Keeps the artifact type it has gained while it isn't a creature (CR
205.1a)". It was not run during the review; the defect was confirmed by reading the code.

---

## 475. Arvinox, the Mind Flail lets colored mana pay the {C} in the cost of a card it exiled

**Found:** 2026-12-22, card review of SLD 340 (Arvinox, the Mind Flail).

Arvinox, the Mind Flail (SLD 340) says "you may spend mana as though it were mana of any color to cast those spells."
Colorless isn't a color, and the {C} symbol represents a cost that can be paid only with one colorless mana (CR 107.4c).
Matter Reshaper, which costs {2}{C}, therefore still needs one colorless mana when it is cast this way. Only the "mana
of any type can be spent" wording lets mana be spent as though it were colorless (CR 118.14).

The ArvinoxTheMindFlail constructor creates its AllowCastFromCardsExiledWithSourceEffect with anyManaType set to true
but never calls withManaAsThoughAnyColor(), so manaSpending() returns AnyManaSpending.ANY_TYPE.
ExileBottomCardsToSourceEffectHandler.exileBottomCards copies that value to the exile play permission, and
CastingPermissionService.anyManaSpending also reads it from the static ability while Arvinox is on the battlefield. Both
routes let three blue mana pay for Matter Reshaper.

The likely fix is to add .withManaAsThoughAnyColor() to the effect in the card's constructor, as StolenStrategy and
RobberOfTheRich do. Both routes then use AS_THOUGH_ANY_COLOR.

The failing test is ArvinoxTheMindFlailTest, "Colored mana can't pay the {C} in an exiled spell's cost (CR 107.4c)". It
was not run during the review; the defect was confirmed by reading the code.

---

## 476. A permission to cast only permanent spells from among cards exiled with Arvinox, the Mind Flail also lets an exiled creature card be cast as its instant or sorcery Adventure

**Found:** 2026-12-22, card review of SLD 340 (Arvinox, the Mind Flail).

Arvinox, the Mind Flail (SLD 340) says "you may cast permanent spells from among them." A permanent spell is an
artifact, battle, creature, enchantment or planeswalker spell (CR 110.4b). When an adventurer card is cast as an
Adventure, only the alternative characteristics are evaluated to see if it can be cast (CR 716.3a), and the Garruk's
Horde example in CR 601.3e says that a permission to cast creature spells covers Giant Killer but not its instant Chop
Down. An exiled Bonecrusher Giant may therefore be cast as the creature but not as the instant Stomp.

The engine allows Stomp. ExileBottomCardsToSourceEffectHandler.exileBottomCards tests the permission's filter once
against the card's normal characteristics and then grants an exile play permission without a spell filter, so
CastingPermissionService.exilePlayPermissionAdmits accepts the Adventure face. While Arvinox is on the battlefield there
is a second route: CastingPermissionService.applies matches the filter against entry.card(), again the normal
characteristics, and SpellCastingService.checkExileCast accepts the result of hasCastFromExiledWithSourcePermission and
findAdditionalCounterCostFromSource without passing on the face being cast. CastLegality.exileSpellAvailable has the
same gap, because it skips the face check when the card is castable with its source. An instant or sorcery back face of
a modal double-faced permanent card goes through the same checks and should be tested with the fix.

The likely fix has two parts. The handler should put the permission's filter on the granted permission with
withSpellFilter, as ExileTopCardMayPlayThisTurnEffectHandler does. The source-linked permission checks should take the
face being cast and match the filter against it, both in checkExileCast and in the availability check. Fixing only the
handler isn't enough while Arvinox is on the battlefield. Other cards that use AllowCastFromCardsExiledWithSourceEffect
with a card type filter share the second route.

The failing test is ArvinoxTheMindFlailTest, "An exiled creature card can't be cast as its instant Adventure (CR
716.3a)". It was not run during the review; the defect was confirmed by reading the code.

---

## 477. The web client never asks for X when an activated ability's only X is in a "Tap X untapped permanents you control" cost, so X is always 0.

**Found:** 2026-12-22, card review of DOM 192 (Aryel, Knight of Windgrace).

Aryel, Knight of Windgrace has "{B}, {T}, Tap X untapped Knights you control: Destroy target creature with power X or
less." The value of X isn't defined by the ability's text, so its controller chooses and announces it while activating
the ability (CR 107.3a, and CR 601.2b through CR 602.2b), before choosing the target.

The client has no way to announce that X. In targeting-choice.service.ts, activateAbilityAtIndex opens the X prompt only
when the ability view has requiresXValue, a variable loyalty cost, a variable counter cost, or a mana cost containing
{X}. The AryelKnightOfWindgrace constructor doesn't mark the ability with ActivatedAbility.withXValue(), and
CardViewFactory.createAbilityView copies that flag without looking at the costs, so none of these apply. The client goes
straight to targeting and requests the valid targets without an X. PredicateEvaluationService reads the missing X as 0
for PermanentPowerAtMostXPredicate, so only creatures with power 0 or less are offered. The activation is also sent
without an X, and AbilityActivationService.activateAbilityInternalImpl treats that as 0, so no Knights are tapped. Its
only server-side prompt for a missing X is for RemoveXCountersFromSourceCost.

The same applies to the other cards that use TapMultiplePermanentsCost with an XValue count and have no {X} in the mana
cost: Hazel of the Rootbloom, Secluded Starforge, Belisarius Cawl and Merchant's Dockhand. Necron Overlord has {X} in
its mana cost, so its player is asked.

The likely fix is to have the ability view say that X is needed when a tap cost's count is an XValue, with a maximum
equal to the number of untapped matching permanents (excluding the source where the cost does) and a minimum of 0.
Calling withXValue() on the cards isn't enough, because the client's availableXValue then caps X by the +1/+1 counters
on the source and canUseAbility requires at least 1 by default. Alternatively, the server could ask for X before the
targets are chosen, as it does for RemoveXCountersFromSourceCost.

No failing test was added. The defect is in the exchange between the client and the server, and the card tests pass X to
the engine directly, where it works. The fix needs a frontend spec, or a server test for the new view data or prompt.
The defect was confirmed by reading the code.

---

## 478. A player with several once-each-turn free casts such as two As Foretolds can't choose which one a spell uses

**Found:** 2026-12-22, card review of AKH 42 (As Foretold).

As Foretold (AKH 42) says that once each turn its controller may pay {0} rather than pay the mana cost for a spell with
mana value X or less, where X is the number of time counters on it. A ruling (2017-04-18) says that a player who
controls multiple As Foretolds may cast one spell for each of them paying {0}. Each is a separate alternative cost, only
one alternative cost can be applied to a spell, and the player announces which one they pay as they cast it (CR 118.9a,
601.2b). With one As Foretold at two time counters and another at one, a player can cast Opt through the smaller one and
then Haze of Pollen through the larger one.

The engine doesn't offer that choice. CastingCostService.findFreeCastSource goes through the permanents in battlefield
order and keeps the first once-each-turn source that qualifies as oncePerTurnFallback, and
consumeFreeCastFromBattlefield marks that permanent in GameData.freeCastPermanentUsedThisTurn. If the As Foretold with
two counters entered first, casting Opt uses it up, and Haze of Pollen, which the other one doesn't allow, can no longer
be cast for {0} that turn. The cost question asked for casts made while an effect resolves,
CastAnnouncer.alternativeCostQuestion, also offers only one free cast, under the single id
HandAlternativeCost.FREE_CAST_ID. Other once-each-turn {0} costs built with AlternativeCostForSpellsEffect are affected
in the same way.

The likely fix is to list one free cast for each source that offers it, with the source permanent's id as part of the
cost's identity, to let the cast name one, and to have findFreeCastSource use the named one. The hand view and the
client would then show the sources separately. When the cast names none, using the qualifying source with the lowest
mana value limit would be a better default. Entry 381 describes the same kind of missing choice for filtered graveyard
permissions, but that comes from a different lookup.

The failing test is AsForetoldTest, "A cheap spell can use the As Foretold with fewer counters, leaving the other for a
costlier spell". If the fix makes the player name the source when several apply, the test's first cast must name the
smaller one. It has not been run yet; the defect was found by reading the code.

---

## 479. As Foretold compares the combined mana value of a split card with its time counters instead of the mana value of the half being cast

**Found:** 2026-12-22, card review of AKH 42 (As Foretold).

As Foretold (AKH 42) lets its controller pay {0} for a spell with mana value less than or equal to its number of time
counters. A ruling (2017-04-18) says that for a split card only the mana value of the half being cast is compared to the
number of time counters. Only the chosen half is evaluated to see if it can be cast (CR 709.3a), and a split spell's
mana value is that of the chosen half (CR 202.3d). With two time counters, Cut from Cut // Ribbons and either half of
Fire // Ice may therefore be cast for {0}.

FaceOracleMapper stores the combined mana value on the whole split card, and GameData.manaValueOf returns it, which is 4
for both cards. CastingCostService.manaValueCapSatisfied compares that number with the counters. An ordinary split card
is narrowed to its chosen half during the cast by SpellCastingService.applyModeManaCost, but the first half of an
aftermath card isn't a mode, so SpellCastingService.prepares and pays for the whole card and the free cast of Cut is
refused for lack of mana. The half of an aftermath spell is only derived afterwards, in StackEntry.aftermathHalf.

The availability check has the same problem for every split card. CastLegality.affordable passes the whole card to
hasAlternativeZeroCostFromBattlefield, so Fire // Ice isn't listed as playable with two counters and no mana, and
GameViewProjectionFactory.offersFreeCast doesn't mark a free cast for it. Other mana value limits on
AlternativeCostForSpellsEffect are read by the same method and are affected too.

The likely fix is to cast the first half of an aftermath card from a runtime copy with Card.applySplitHalf applied, as
is done for the chosen half of an ordinary split card, and to have the availability check and the hand view judge the
free cast for each castable half, with an aftermath card's second half left out outside the graveyard.

The failing tests are in AsForetoldTest: "The first half of an aftermath card is cast for {0} by that half's mana value
alone" and "A split card is hinted playable when only one half's mana value qualifies for the free cast". They have not
been run yet; the defect was found by reading the code.

---

## 483. A graveyard card's "whenever a source you control deals noncombat damage to an opponent" ability triggers once for several sources dealing damage at once instead of once for each source

**Found:** 2026-12-22, card review of MSC 678 (Asgardian Inspiration).

Asgardian Inspiration (MSC 678) says "Whenever a source you control deals noncombat damage to an opponent, you may pay
{2}. If you do, return this card from your graveyard to your hand." An ability triggers once each time its trigger event
occurs, and it can trigger repeatedly if one event contains multiple occurrences (CR 603.2c). When Lukka, Coppercoat
Outcast's -7 has two creatures each deal damage to an opponent, two sources dealt noncombat damage, so the ability must
trigger twice.

The engine triggers it once. DamageSupport.emitDealtAtOnce splits damage that several sources deal one player at once
into a DamageDealtEvent.Part.RECIPIENT event with the total and a Part.SOURCE event for each source.
DamageTriggers.toPlayer calls checkNoncombatDamageToOpponentTriggers only for the RECIPIENT and WHOLE parts. That is
right for the "whenever an opponent is dealt noncombat damage" abilities the method collects first, but the same method
also collects the graveyard abilities watching Triggers.sourceYouControlDealsNoncombatDamageToOpponent() through
putGraveyardDamageAbilities. The battlefield abilities with that same trigger are collected in
checkAllySourceDealtNoncombatDamageToOpponentTriggers, which correctly runs for each SOURCE part.

The RECIPIENT event also names a source controller only when all the sources share one (DamageSupport.dealtToRecipient).
When the sources that damage the player at once have different controllers, that controller is null,
checkNoncombatDamageToOpponentTriggers returns before it looks at any graveyard, and the ability doesn't trigger at all
even though a source its controller controls dealt damage.

The likely fix is to move the putGraveyardDamageAbilities call for sourceYouControlDealsNoncombatDamageToOpponent() out
of checkNoncombatDamageToOpponentTriggers and into checkAllySourceDealtNoncombatDamageToOpponentTriggers, so that it
runs for WHOLE and SOURCE events with that source's own controller. It must stay outside that method's early return for
a missing battlefield.

The failing test is AsgardianInspirationTest, "Triggers once for each source you control that deals noncombat damage to
an opponent at once". It was not run during the review; the defect was confirmed by reading the code.

---

## 484. "The first artifact spell you cast each turn" abilities forget that an earlier spell was an artifact through a type grant, so Ashad, the Lone Cyberman gives casualty to a second artifact spell

**Found:** 2026-12-22, card review of WHO 113 (Ashad, the Lone Cyberman).

Ashad, the Lone Cyberman (WHO 113) gives casualty 2 to the first nonlegendary artifact spell its controller casts each
turn. Encroaching Mycosynth (ONE 47) makes permanent spells its controller controls artifacts in addition to their other
types, and Biotransference (40K 30) does the same for creature spells. A Grizzly Bears spell cast while its caster
controls Ashad and Encroaching Mycosynth is therefore the first nonlegendary artifact spell of the turn, and a Mind
Stone cast after it resolves must not have casualty.

The engine still offers casualty for the Mind Stone. CastingCostService.spellCastingAbilityGrantValues goes through
GameData.getSpellsCastThisTurn and matches each earlier card against the grant's filter with
PredicateEvaluationService.matchesCardPredicate. Its CardTypePredicate case calls GameQueryService.cardHasType, which
works out the granted types from where the card is now. Once the Bears are on the battlefield,
SubjectResolutionService.namesCardOutsideTheBattlefield returns false for them, so they no longer count as an artifact
spell. The reverse error follows from the same code: a creature card cast before the grant existed and since put into
its owner's graveyard is seen as an artifact and uses up the first artifact spell.
GameQueryService.hasSpellCastingAbilityGrant and getSpellCastingAbilityGrantValues contain the same check.

The cast record already keeps whether a spell was an artifact spell as it was cast: SpellEvents.asCast fills
SpellEvent.AsCast.artifact, and GameData.wasArtifactSpellWhenCastThisTurn reads it, as CastingPermissionService does for
Ethersworn Canonist. The likely fix is to record the spell's effective characteristics as it becomes cast and to match
earlier spells against those in all three methods, through one shared helper. The entry about April O'Neil, Hacktivist
describes a related mistake in AmountEvaluationService.countCardTypesAmongSpellsCastThisTurn, but that is separate code
which reads only printed types, so fixing it alone would not fix this.

The failing test is in AshadTheLoneCybermanTest: "A creature spell that Encroaching Mycosynth made an artifact spell is
the first artifact spell of the turn". It was not run during the review; the defect was confirmed by reading the code.

---

## 485. Creatures that Ashaya, Soul of the Wild turns into Forests keep a separately granted green mana ability after losing all abilities or becoming another land type

**Found:** 2026-12-22, card review of ZNR 179 (Ashaya, Soul of the Wild).

Ashaya, Soul of the Wild (ZNR 179) says "Nontoken creatures you control are Forest lands in addition to their other
types." It grants no ability by itself: the creatures can tap for {G} only because an object with the land card type and
a basic land type has the intrinsic mana ability of that type (CR 305.6). The type change applies in layer 4 (CR
613.1d), so an effect that removes all abilities in layer 6 (CR 613.1f) also removes that mana ability, whichever effect
is newer. If a later effect sets the land's subtype to Island, the land is no longer a Forest and has only the blue mana
ability (CR 305.7).

The AshayaSoulOfTheWild constructor adds a GrantActivatedAbilityEffect with ManaAbilities.tapFor(ManaColor.GREEN) next
to the Forest type. LayerSystemService.applyL6Instance applies it as an ability grant in layer 6 at Ashaya's timestamp.
If Grizzly Bears is enchanted by Kasmina's Transmutation before Ashaya enters, the grant comes after the ability loss
and the Bears can tap for {G}. If Spreading Seas enchants the Bears while Ashaya is on the battlefield, the Bears are
only an Island but still have the granted green ability besides the blue one. Swampbenders and KhodEtlanShiisEnvoy add
the same kind of grant next to a basic land type and have the same defect.

The likely fix is to remove the GrantActivatedAbilityEffect from all three classes.
GameQueryService.missingIntrinsicManaAbilities already gives a permanent the mana abilities of its current basic land
types and gives none after it lost all abilities, and Yavimaya, Cradle of Growth relies on it.

The failing tests are AshayaSoulOfTheWildTest, "A creature that already lost all abilities becomes a Forest land but
can't tap for mana" and "A creature land that later becomes an Island taps for blue mana and not for green". They were
not run during the review; the defect was confirmed by reading the code.

---

## 487. "You may mill four cards. If you do, ..." is still offered to a player with fewer cards in their library, such as with Ashcoat of the Shadow Swarm

**Found:** 2026-12-22, card review of PZA 6 (Ashcoat of the Shadow Swarm).

Ashcoat of the Shadow Swarm (PZA 6) says "At the beginning of your end step, you may mill four cards. If you do, return
up to two Rat creature cards from your graveyard to your hand." CR 701.17b says that a player can't mill a number of
cards greater than the number of cards in their library, and that if given the choice to do so, they can't choose to
take that action. With three or fewer cards in the library, the player can't choose to mill, so nothing is milled and no
Rat is returned.

The engine offers the choice anyway. The card is a MayEffect around SequenceEffect.of(MillEffect,
ReturnCardsFromControllerGraveyardToHandEffect). MayEffectHandler.resolve has a check for CR 701.17b, but it tests
whether e.wrapped() itself is a MillEffect, so it only covers a mill that is the whole optional action. A mill that is
the first step of a SequenceEffect isn't checked. If the player accepts, MillEffectHandler mills the cards that are left
and the next step returns up to two Rats. Barrowgoyf builds its optional mill the same way and has the same defect.

The likely fix is to test the leadingEffect that MayEffectHandler.resolve already computes from the sequence's first
step instead of e.wrapped(), and to call insertElseEffect when the choice is withheld, so that an "if you don't" branch
is still followed.

The failing test is in AshcoatOfTheShadowSwarmTest: "With fewer than four cards in the library, milling can't be chosen
and no Rat is returned (CR 701.17b)". It was not run during the review; the defect was confirmed by reading the code.

---

## 489. Players are not asked to arrange cards put into their graveyard together when only a "cards above this card" ability reads the order

**Found:** 2026-12-22, card review of ICE 114 (Ashen Ghoul).

Ashen Ghoul (ICE 114) can be returned only if three or more creature cards are above it in the graveyard. CR 404.3 says
that if an effect or rule puts two or more cards into the same graveyard at the same time, the owner of those cards may
arrange them in any order, and Ashen Ghoul's 2008-10-01 rulings repeat this. When Jokulhaups destroys Ashen Ghoul
together with three other creatures, its owner may put the Ghoul at the bottom and so meet the condition.

The engine never offers that choice. GraveyardArrangementService.beginNextArrangement drops the recorded arrivals unless
orderRead finds a part of some card in the game that implements GraveyardOrderReader. The conditions
CardsAboveSelfInGraveyard and CardDirectlyAboveSelfInGraveyard both read graveyard order but do not implement that
interface, so the scan of a card using them finds nothing. The cards stay in the order the engine put them there, and
the Ghoul may end up above the creatures. Nether Shadow, Death Spark and Krovikan Horror use the same two conditions and
are affected in the same way.

The likely fix is to have both condition records implement GraveyardOrderReader. The default graveyardOrderType of null,
meaning the whole order is read, is safe for both. It is needed for Krovikan Horror, where any card directly above
matters, and for Death Spark, which is not itself a creature card. The walker in GraveyardArrangementService already
visits every record an ability holds, so it should find the conditions without further changes.

The failing test is AshenGhoulTest, "Owner may put Ashen Ghoul below the creatures destroyed at the same time and then
return it".

---

## 490. "For each Zubera that died this turn" doesn't count a Zubera that wasn't a creature as it died

**Found:** 2026-12-22, card review of CHK 101 (Ashen-Skin Zubera).

Ashen-Skin Zubera says "When this creature dies, target opponent discards a card for each Zubera that died this turn."
The count doesn't say "creature". CR 700.4 defines dies as "is put into a graveyard from the battlefield", and CR 308.2
gives kindreds the same subtypes as creatures, so a noncreature permanent can be a Zubera. Firdoch Core is a Kindred
Artifact with changeling, which makes it every creature type (CR 702.73a). If it is destroyed while it isn't a creature
and Ashen-Skin Zubera dies later that turn, the opponent should discard two cards.

The opponent discards only one. The card's amount is CreatureSubtypeDeathsThisTurn, which
AmountEvaluationService.countCreatureSubtypeDeathsThisTurn evaluates with DepartureHistory.countCreatureDeathsUnder.
That method starts from creatureDeathsUnder, which drops every departure whose last known card isn't a creature before
the subtype is checked. Dripping-Tongue Zubera, Ember-Fist Zubera, Floating-Dream Zubera and Silent-Chant Zubera use the
same amount and have the same defect.

The likely fix is for countCreatureSubtypeDeathsThisTurn to count over DepartureHistory.deathsUnder and check the
subtype on DepartureHistory.lastKnownCard, without requiring a creature. The five Zuberas are the only cards that use
this amount. The last known card already holds the effective subtypes, so nothing else has to be recorded.

The failing test is in AshenSkinZuberaTest: "A noncreature Zubera that died this turn counts".

---

## 491. A creature put onto the battlefield from an opponent's graveyard goes back to the spell's controller after Gather Specimens has it enter under another player's control

**Found:** 2026-12-22, card review of 6ED 112 (Ashen Powder).

Ashen Powder (6ED 112) says "Put target creature card from an opponent's graveyard onto the battlefield under your
control." Gather Specimens (ALA 45) says "If a creature would enter the battlefield under an opponent's control this
turn, it enters under your control instead." That is a replacement effect (CR 614.1a), and it is applied before other
replacement effects that change how the creature enters (CR 616.1b). A permanent's controller is by default the player
under whose control it entered the battlefield (CR 110.2). So if an opponent has resolved Gather Specimens this turn,
the creature Ashen Powder returns must enter under that opponent's control and stay there. The official ruling of
2008-10-01 says Gather Specimens also affects creatures put onto the battlefield by a resolving spell.

The engine gives the creature back to Ashen Powder's controller. BattlefieldPlacementService.place calls
resolveEnteringController and correctly puts the permanent on the Gather Specimens player's battlefield.
PutCardFromOpponentGraveyardOntoBattlefieldEffectHandler.resolve then calls GraveyardReturnSupport.trackStolenCreature
with the spell's original controller. That method adds a permanent GainControlOfTargetEffect floating effect for that
player without checking where the permanent actually entered. At the end of the next state-based action check,
CreatureControlService.reconcileControl finds that effect, GameData.deriveControllerOf returns the spell's controller,
and the creature is moved to that player's battlefield.

Every card using PutCardFromOpponentGraveyardOntoBattlefieldEffect goes through this code, including Agadeem Occultist,
Geth, Lord of the Vault and Ink-Eyes, Servant of Oni. GraveyardReturnSupport.reanimateTargetedCard also calls
trackStolenCreature with the original controller, before the permanent enters, so it should be checked for the same
fault. Entry 34 covers a different problem, the enters triggers that are missed when the entering controller changes.
Entries 421 and 464 cover choices made by the wrong player as the creature enters.

The likely fix is to record the player the permanent really enters under. The handler could look up the actual
controller after placement with GameData.findControllerOf and pass that player to trackStolenCreature, adding a control
effect only when that player isn't the owner. Calling BattlefieldPlacementService.resolveEnteringController before the
permanent is placed and using its result for every later step would work too, and would also cover entries that pause
for a choice.

The failing test is AshenPowderTest, "The creature stays under the control of an opponent whose Gather Specimens takes
it as it enters". It was not run during the review; the defect was confirmed by reading the code.

---

## 492. Ashes to Ashes exiles its two targets as two separate events, so a creature exiled first does not see the second one leave

**Found:** 2026-12-22, card review of 4ED 119 (Ashes to Ashes).

Ashes to Ashes (4ED 119) says "Exile two target nonartifact creatures. Ashes to Ashes deals 5 damage to you." The exile
is one action taken on two objects, which is in most cases processed simultaneously (CR 608.2f). Leaves-the-battlefield
abilities look back in time, using the existence of those abilities immediately prior to the event (CR 603.10, 603.10a).
If the caster exiles their own Dour Port-Mage together with another creature they control, Dour Port-Mage's "Whenever
one or more other creatures you control leave the battlefield without dying" ability must trigger and draw a card.

The engine draws no card when Dour Port-Mage is the first target. The AshesToAshes constructor declares two target
groups and adds a separate ExileTargetPermanentEffect to each. EffectResolutionService resolves each effect in its own
rules-event batch, and ExileTargetPermanentEffectHandler.resolve only finds the one target of the group it is resolving,
so its exileTogether method never joins the two departures. The Mage is already gone when the second creature is exiled.
No snapshot of the departing pair is taken either, so the second creature's abilities and characteristics are read after
the first permanent has left.

This resembles the Aether Tradewinds entry (118), but it is a different card and a different handler, and a fix to the
return-to-hand effects would not correct it. The handler here already exiles several targets of one group together.

The likely fix is to declare a single target group of exactly two nonartifact creatures with one
ExileTargetPermanentEffect, as Divergent Transformations does. The handler then calls
PermanentRemovalService.removeTogether for both, and the 5 damage stays a separate effect after it. Dust to Dust has the
same construction with two artifact targets and should be changed at the same time. Grip of Desolation also uses two
separate exile effects, for a creature and a land, and needs a step that covers both groups.

The failing test is AshesToAshesTest, "Both creatures are exiled simultaneously, so Dour Port-Mage targeted first sees
the other leave". It was not run during the review; the defect was confirmed by reading the code.

---

## 493. Ashes of the Fallen doesn't give the chosen creature type to a graveyard card that is a creature card only because of an effect, such as Grist

**Found:** 2026-12-22, card review of SOK 152 (Ashes of the Fallen).

Ashes of the Fallen (SOK 152) says "Each creature card in your graveyard has the chosen creature type in addition to its
other types." Grist, the Hunger Tide is a 1/1 Insect creature in addition to its other types as long as it isn't on the
battlefield, and its rulings confirm that anything affecting a creature card in another zone can affect it. With Elf
chosen, Grist in the graveyard is an Elf card, so Elvish Eulogist should count it.

The engine doesn't give Grist the type. GameQueryService.computeGrantedGraveyardSubtypesForOwnedCreatureCard returns an
empty list when card.hasType(CardType.CREATURE) is false, and
GrantChosenSubtypeToOwnGraveyardCreatureCardsEffect.appliesTo makes the same check. Both read only the card's own type
line. They miss the type from BecomeCreatureOutsideBattlefieldEffect, perpetual card types and graveyard card
animations. The callers, cardHasSubtype and getCardSubtypes, already use GameQueryService.cardHasType, which counts all
of those.

The likely fix is to use cardHasType(card, CardType.CREATURE, gameData, ownerId) in
computeGrantedGraveyardSubtypesForOwnedCreatureCard and to drop the printed type check from the effect's appliesTo,
because the method has already made it. The entries about Aid the Fallen and craft describe the same kind of mistake in
other code, and fixing those doesn't fix this one.

The failing test is AshesOfTheFallenTest, "Grist in your graveyard is a creature card, so it has the chosen creature
type". It was not run during the review; the defect was confirmed by reading the code.

---

## 494. A Conspiracy that entered after Ashes of the Fallen doesn't replace the creature type Ashes gives to creature cards in the graveyard

**Found:** 2026-12-22, card review of SOK 152 (Ashes of the Fallen).

Ashes of the Fallen (SOK 152) adds the chosen creature type to creature cards in its controller's graveyard. Conspiracy
makes creature cards its controller owns outside the battlefield the type chosen for it, which replaces their other
creature types (CR 205.1a). Both are type-changing effects in layer 4 (CR 613.1d) and neither depends on the other (CR
613.8a), so they apply in timestamp order (CR 613.7), and each has the timestamp of its permanent (CR 613.7a). If Ashes
enters first with Elf chosen and Conspiracy enters later with Samurai chosen, creature cards in the graveyard are only
Samurai.

The engine makes them both Samurai and Elf. GameQueryService.getCardSubtypes removes the creature types when a
Conspiracy is present and adds the result of computeGrantedSubtypesForOwnedCreatureCard, which does sort its sources by
timestamp. It then adds everything from computeGrantedGraveyardSubtypesForOwnedCreatureCard without comparing
timestamps. cardHasSubtype uses getCardSubtypes when such an override exists, so graveyard counts, targets and other
card predicates see the extra type. The opposite order, with Conspiracy first, gives the right result.

The likely fix is to include GraveyardSubtypeGrantingEffect sources in the timestamp-ordered loop of
computeGrantedSubtypesForOwnedCreatureCard when the card is in its owner's graveyard, so that a later overriding grant
removes the type. The separate method could then go, and GameViewProjectionFactory, which also calls it, would need the
combined result.

The failing test is AshesOfTheFallenTest, "A Conspiracy that entered later replaces the type given by Ashes of the
Fallen". It was not run during the review; the defect was confirmed by reading the code.

---

## 496. A creature card returned from exile under a non-owner's control stays with its owner after the owner's temporary control effect ends

**Found:** 2026-12-22, card review of THS 188 (Ashiok, Nightmare Weaver).

Ashiok, Nightmare Weaver (THS 188) says "Put a creature card with mana value X exiled with Ashiok onto the battlefield
under your control." A permanent's controller is, by default, the player under whose control it entered the battlefield
(CR 110.2). If the creature's owner then gains control of it until end of turn, for example with Act of Treason, that
effect ends during the cleanup step (CR 514.2) and the creature must go back to Ashiok's controller.

The engine leaves the creature with its owner for good.
ReturnCardExiledWithSourceToBattlefieldEffectHandler.returnToBattlefield puts the permanent onto the battlefield through
BattlefieldEntryService.putPermanentOntoBattlefield, but records neither an entry in GameData.stolenCreatures nor a
lasting control effect. The placement code doesn't do so either. When the temporary effect ends,
GameData.deriveControllerOf finds no control effect and calls GameData.defaultControllerOf, which returns the owner
stamped on the card at game setup. CreatureControlService.reconcileControl therefore never moves the creature back. Any
other control effect on the creature that ends has the same result.

The handler is shared, so other cards that use ReturnCardExiledWithSourceToBattlefieldEffect and can return a card owned
by another player, such as Sisters of Stone Death, should be checked for the same fault. Sibling handlers such as
ReturnAllCardsExiledWithSourceEffectHandler already call GraveyardReturnSupport.trackStolenCreature for this case.

The likely fix is to read the card's owner from its exile entry before it is removed from exile and, when the permanent
enters under another player's control, call GraveyardReturnSupport.trackStolenCreature after placement. It should pass
the player the permanent actually entered under rather than the ability's controller, so that it doesn't repeat the
Gather Specimens fault described in entry 491.

The failing test is AshiokNightmareWeaverTest, "A returned creature goes back to Ashiok's controller after its owner's
Act of Treason ends". It was not run during the review; the defect was confirmed by reading the code.

---

## 497. "Its owner" names the last controller instead of the owner after a stolen token or copy has been returned to hand

**Found:** 2026-12-22, card review of THB 208 (Ashiok, Nightmare Muse).

Ashiok, Nightmare Muse (THB 208) says "Return target nonland permanent to its owner's hand, then that player exiles a
card from their hand." The player who creates a token is its owner (CR 111.2), so when another player has gained control
of the token, its creator must still be the one to exile a card. The official rulings confirm that returning a token
still makes its owner exile a card if possible.

The engine asks the wrong player. The later steps read Subjects.ownerOf(Subjects.target()) after the permanent has left.
SubjectResolutionService.ownerOf then takes the card recorded by StackEntry.rememberLastKnownPermanentCard and asks
GameData.ownerOf for its owner. TokenCardFactory.create never sets an owner on a token's card, so that is null, and the
method falls back to controllerOf, which returns the last known controller recorded by
ReturnToHandEffectHandler.bounceTarget. While the token is on the battlefield the same service uses
GameData.defaultControllerOf, which knows the real owner through stolenCreatures, but that record is removed as the
permanent leaves.

A nontoken permanent that is a copy, such as a stolen Clone, has the same problem. bounceTarget records
target.getCard(), and the card built by PermanentCopierService.applyCloneCopy has no owner, while
target.getOriginalCard() has one. Other cards that name the owner after the permanent has left, such as Recoil and
Dinrova Horror, use the same lookup.

The likely fix is to record the permanent's owner as it leaves, for example next to rememberRemovedPermanentController,
and to have SubjectResolutionService.ownerOf read that record before it falls back to the last known controller.

The failing test is AshiokNightmareMuseTest, "-3 on a stolen token makes the token's owner, not its controller, exile a
card (CR 111.2)". It has not been run yet; the defect was confirmed by reading the code.

---

## 498. A spell with only an optional target can't be cast for free from exile when it has no legal target

**Found:** 2026-12-22, card review of THB 208 (Ashiok, Nightmare Muse).

Ashiok, Nightmare Muse (THB 208) says "You may cast up to three spells from among face-up cards your opponents own from
exile without paying their mana costs." A spell with a variable number of targets lets its caster announce how many they
choose (CR 601.2c), and a spell that requires targets may allow zero to be chosen (CR 115.6). A spell cast during a
resolution follows the same steps (CR 608.2g). Scale the Heights (ZNR 202, "Put a +1/+1 counter on up to one target
creature. You gain 2 life. You may play an additional land this turn. Draw a card.") can therefore be cast with no
targets when there are no creatures on the battlefield.

The engine offers the card but doesn't cast it once it is chosen. ExileFreeCastQueueSupport.castThroughSession keeps
only the faces for which hasLegalModeOrTarget is true. For a nonmodal spell with at most one target, that method
requires CastTargetSupport.firstSlotCandidates to return at least one candidate whenever needsCastTarget is true, and
neither check looks at the target group's minimum of zero. With no candidates no face is left, so skipUncastableCard
logs that the spell has no legal targets and leaves it in exile. Every effect that casts exiled cards through this
free-cast queue is affected.

The likely fix is to have hasLegalModeOrTarget accept a spell whose target groups all have a minimum of zero, instead of
requiring a candidate. CastAnnouncer already casts such a spell with no targets when there are no candidates, so only
this check has to change. This is separate from the documented Aetherworks Marvel entry, whose cause is
LibraryChoiceHandlerService.freeCastRefusal for casts from the library, and from the Aether Tide entry about spells with
exactly X targets, whose cause is CastTargetSupport.hasLegalTargetSet.

The failing test is AshiokNightmareMuseTest, "-7 may cast a spell with up to one target when there is no legal target
(CR 601.2c)". It has not been run yet; the defect was confirmed by reading the code.

---

## 499. Cards exiled by Ashiok, Wicked Manipulator instead of paying life for a spell are exiled as a separate event for each card

**Found:** 2026-12-22, card review of WOE 78 (Ashiok, Wicked Manipulator).

Ashiok, Wicked Manipulator (WOE 78) says "If you would pay life while your library has at least that many cards in it,
exile that many cards from the top of your library instead." That is one replaced payment, so the cards are exiled at
the same time. An ability triggers only once each time its trigger event occurs (CR 603.2c), and the official ruling on
Laelia, the Blade Reforged says that its last ability triggers only once for each time cards are put into exile from
your library and/or graveyard, no matter how many cards were exiled at the same time.

LifeSupport.applyLifePayment moves the cards in a loop that calls gameData.addToExile once per card, without opening a
rules event batch. An event emitted outside a batch is a batch of its own, so the result depends on the caller.
Activation costs are correct because ActivationCosts.payOne opens a batch around each cost. A spell's life cost is paid
through SpellCastingService.paySpellLifeCost and PayLifeCostHandler.pay, and neither opens one. Casting Hatred with X =
2 while controlling Ashiok and Laelia therefore triggers Laelia twice and puts two +1/+1 counters on it instead of one.
The other callers that pay life outside a batch, such as Phyrexian mana in a spell's cost, go through the same loop.

The likely fix is to wrap the exile loop in LifeSupport.applyLifePayment in gameData.runAsSingleCardExileBatch, as
ExileTopCardOfLibraryCostHandler already does. Batch scopes nest, so callers that already opened one are not affected.

The failing test is AshiokWickedManipulatorTest, "Cards exiled instead of paying life for a spell are exiled at the same
time". It was not run during the review; the defect was confirmed by reading the code.

---

## 500. "The Nth time this ability has resolved this turn" counts every resolution-counting ability of the permanent together instead of each ability on its own.

**Found:** 2026-12-22, card review of LRW 149 (Ashling the Pilgrim).

Ashling the Pilgrim's ability checks whether this is the third time "this ability" has resolved this turn. Its official
ruling says it counts the number of times that same ability from this creature has already resolved that turn. A
permanent can have several such abilities: Necrotic Ooze has all activated abilities of all creature cards in all
graveyards, so with Ashling the Pilgrim and Inner-Flame Igniter there it has two abilities that each count their own
resolutions.

The engine keeps one count per permanent. AbilityResolutionHistory.countedResolutions counts every
SpellEvent.AbilityResolved of the source permanent whose effects include any effect with hasAbilityResolutionCondition,
without checking which ability resolved. ConditionEvaluationService compares that total with n for
NthAbilityResolutionThisTurn, and AmountEvaluationService uses the same total for TimesSourceAbilityResolvedThisTurn.
The event, emitted by StackResolutionService.countAbilityResolution, carries only the source permanent, the controller
and the effects. After two resolutions of Inner-Flame Igniter's ability, the first resolution of Ashling's ability on
that Necrotic Ooze is therefore treated as its third: it removes the +1/+1 counter and deals 1 damage to each creature
and each player. In other orders the bonus is missed on the real third resolution.

The likely fix is to give the stack entry and the AbilityResolved event an identity for the ability that resolved, kept
by copies of the ability and stable across control changes, and to have countedResolutions count only events with the
identity of the ability resolving now. Two instances of the same ability on one object function independently (CR
113.2c), so comparing the effects alone would not separate them.

The failing test is AshlingThePilgrimTest, "Resolutions of a different ability of the same creature don't count toward
the third resolution". It has not been run; the failure is expected from reading the code.

---

## 502. Ashling, the Limitless grants evoke to Elemental spells cast from outside the hand, such as from the top of the library

**Found:** 2026-12-22, card review of ECC 1 (Ashling, the Limitless).

Ashling, the Limitless (ECC 1) says "Elemental permanent spells you cast from your hand gain evoke {4} as you cast
them." An Elemental cast from any other zone doesn't gain evoke, so it can't be cast for {4}. An alternative cost
applied by another effect is available only when that effect applies to the spell (CR 118.9).

The engine offers the granted evoke whatever zone the spell is cast from. GameQueryService.handAlternativeCosts receives
the source zone, but passes it only to manaPaymentAlternativeCosts. It calls findGrantedEvokeAlternateCast without the
zone, and that method checks only the grant's card filter. SpellCastingService.castAlternativeCosts uses the same list
for casts from the library top, exile and graveyards, so naming the granted evoke cost there is accepted. CastLegality's
library-top check reads the same list, so the card is also shown as castable for {4}. With Ashling and Future Sight on
the battlefield, a player can cast Air Elemental from the top of the library for {4}, and Ashling then copies it when it
is sacrificed.

The likely fix is to pass the source zone to findGrantedEvokeAlternateCast and return no grant unless it is Zone.HAND,
or to add the zones it reaches to GrantEvokeToSpellsEffect. A commander cast from the command zone has no CastSource in
castAlternativeCosts, so it is treated there as a cast from hand. That route should be checked at the same time. A
card's own printed evoke must keep working from every zone it can be cast from (CR 702.74a).

The failing test is in AshlingTheLimitlessTest: "An Elemental cast from the top of the library doesn't have the evoke
granted to spells cast from hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 503. Exiling the rest of the looked-at cards with Ashnod's Cylix exiles them as a separate event for each card

**Found:** 2026-12-22, card review of ALL 117 (Ashnod's Cylix).

Ashnod's Cylix (ALL 117) says "Target player looks at the top three cards of their library, puts one of them back on top
of their library, then exiles the rest." Exiling the rest is one action taken on multiple objects, so the cards are
exiled simultaneously (CR 608.2f). An ability triggers only once each time its trigger event occurs (CR 603.2c), and the
official ruling on Laelia, the Blade Reforged says that its last ability triggers only once for each time cards are put
into exile from your library and/or graveyard, no matter how many cards were exiled at the same time.

LookAtTopCardsOfTargetLibraryEffectHandler.resolveKeepOneOnTopExileRest opens a LibrarySearch prompt with restToExile.
When it is answered, the restToExile branch of LibraryChoiceHandlerService.handleLibraryCardChosen calls
ExileService.exileCard once per remaining card. The answer is handled outside the batch EffectResolutionService opens
around the effect's handler, and neither this branch nor LibrarySearchInteractionHandler opens one, so every exiled card
is a batch of its own. If the target player controls Laelia and has three cards in their library, Laelia triggers twice
and gets two +1/+1 counters instead of one.

The likely fix is to wrap the loop in gameData.runAsSingleCardExileBatch, as ExileTopCardOfLibraryCostHandler already
does. The two remainingToExile loops in the same class, which handle the answer to a LibraryRevealChoice (the one that
exiles the rest after a card is put into hand is used by Browse), have the same unbatched form and should be wrapped
too. This is a different code path from the one-at-a-time exile choice of Ancestral Knowledge and from the life payment
replacement of Ashiok, Wicked Manipulator, which are documented separately.

The failing test is AshnodsCylixTest, "The rest are exiled at the same time, triggering a "one or more cards" ability
once". It was not run during the review; the defect was confirmed by reading the code.

---

## 504. "Whenever you activate an ability of an artifact" doesn't trigger when the source was an artifact only because of an effect and was sacrificed to pay for the ability

**Found:** 2026-12-22, card review of BRC 4 (Ashnod the Uncaring).

Ashnod the Uncaring (BRC 4) says "Whenever you activate an ability of an artifact or creature that isn't a mana ability,
if one or more permanents were sacrificed to activate it, you may copy that ability." The ability triggers once the
costs are paid (CR 602.2b, 601.2i). If the source has been sacrificed for its own ability by then, its last known
information is used (CR 608.2h, 113.7a). When Liquimetal Coating has made Seal of Fire an artifact and the Seal is then
sacrificed for its own ability, that was an ability of an artifact, so Ashnod must trigger.

The engine doesn't trigger it. ActivatedAbilityExecutionService pays the sacrifice first and then passes the departed
permanent to SpellEvents.activated. SpellTriggers.activationTriggers judges the trigger's source filter with
PredicateEvaluationService.matchesPermanentPredicate, which calls GameQueryService.isArtifact. That method reads the
printed card types and the types granted by the static bonus. GameQueryService.assembleStaticBonusUnguarded does go
through the departed permanent's ended effects in GameData.departedPermanentEffects, but for a card type grant it only
replays the contribution the layer 4 pass recorded, and LayerSystemService records contributions only for permanents on
the battlefield. The granted artifact type is therefore missing. A type granted by a static ability, such as Encroaching
Mycosynth's, is lost in the same way. The creature half of the filter is less affected, because
GameQueryService.isCreature has separate fallbacks for a departed permanent that was animated.

Other activation triggers that filter on an artifact source, such as Kurkesh, Onakke Ancient's, use the same path. The
activation already records whether its source was an artifact before the costs were paid (the artifactSource value of
SpellEvents.Activation), but the source filter doesn't read it.

The likely fix is to judge the source filter of a departed permanent by the card types it had just before the costs were
paid. This could be done with the effective card that PermanentRemovalService stores as the last known card of the
departure snapshot, or by evaluating the filter against characteristics captured before payment.

The failing test is AshnodTheUncaringTest, "Sacrificing an enchantment that an effect made an artifact for its own
ability triggers Ashnod". It was written from reading the code and had not been run when this was reported.

---

## 506. A Room permanent always has its first door's mana cost for devotion, whichever of its doors are unlocked

**Found:** 2026-12-22, card review of BNG 117 (Aspect of Hydra).

Aspect of Hydra (BNG 117) gives +X/+X where X is the controller's devotion to green, which is the number of green mana
symbols among the mana costs of permanents that player controls (CR 700.5). CR 709.5 says that a permanent with a shared
type line doesn't have the mana cost of a half that isn't unlocked. A Room with both doors locked therefore has no mana
cost and adds nothing, and a Room with both doors unlocked has the combined mana cost of its halves (CR 709.4b). Walk-In
Closet // Forgotten Cellar, with door costs {2}{G} and {3}{G}{G}, should add zero green symbols when fully locked, one
with only the first door unlocked, two with only the second, and three with both.

The engine adds one in every case. FaceOracleMapper.toOracleData strips everything after the first half from the mana
cost, and toSplitCardOracleData keeps that value for the whole card. GameQueryService.getPermanentManaCost returns this
stored cost through GameData.manaCostOf and never looks at the permanent's unlocked doors.
GameQueryService.countColorManaSymbolsAmongPermanents and getDevotionToColors both read it, so every devotion and chroma
count is affected for every Room, as is anything else that reads a permanent's mana cost through that method. This
differs from the miracle entry about Aminatou, Veil Piercer, which concerns the cost of a Room card in hand, where both
halves always count.

The likely fix is for GameQueryService.getPermanentManaCost to build a Room's cost from the door costs in
Card.getRoomDoorManaCosts for the doors that Permanent.isRoomDoorUnlocked reports as unlocked, returning null when
neither is unlocked.

The failing tests are in AspectOfHydraTest: "A Room with both doors locked adds nothing to devotion" and "A Room with
both doors unlocked adds the green mana symbols of both doors to devotion". They have not been run; the failures are
expected from reading the code.

---

## 507. A card cast from a graveyard through a permission that pays its mana cost can't be cast for its own printed alternative cost, so Asmoranomardicadaistinaculdacar can't be cast from there at all

**Found:** 2026-12-22, card review of MH2 186 (Asmoranomardicadaistinaculdacar).

Asmoranomardicadaistinaculdacar (MH2 186) says "As long as you've discarded a card this turn, you may pay {B/R} to cast
this spell." That is an alternative cost (CR 118.9), and nothing in the text limits it to casts from hand. An ability
that lets a player pay an alternative cost for the object functions on the stack (CR 113.6d), and the player announces
the cost as they cast the spell (CR 601.2b). The card has no mana cost, which is an unpayable cost, but an alternative
cost applied to it may be paid (CR 118.6, 118.6a). Chainer, Nightmare Adept says "Discard a card: You may cast a
creature spell from your graveyard this turn." A player who discards Asmoranomardicadaistinaculdacar to Chainer may
therefore cast it from the graveyard for {B/R}.

The engine never allows this. PlayCardRequestDispatchService.dispatch refuses a graveyard cast that names an alternative
cost, unless it is the discard a permanent grants, with "Only a cast from hand, exile or a library's top names an
alternative cost". SpellCastingService.castFromGraveyard also ignores a named printed cost: it overwrites
GameData.announcedAlternativeCostId with the permission's own cost, the granted discard, bestow or null. For Chainer's
permission the result is null, so the cast tries to pay the missing mana cost and is refused.
CastLegality.graveyardRouteAffordable returns false when the permission's mana cost is null, so the card isn't offered
as castable either.

Casts from exile and from the top of a library do accept the printed alternative cost. Every card with a printed
AlternateHandCast is affected when a graveyard permission has its caster pay the mana cost, for example Mulldrifter's
evoke with Chainer. Those cards can still be cast for their mana cost, while Asmoranomardicadaistinaculdacar can't be
cast at all.

The likely fix is to let a graveyard cast name an alternative cost of the card when its permission doesn't already
require one, and to keep that announced cost in castFromGraveyard. It must still be refused for flashback, escape,
disturb, harmonize and other permissions that are themselves alternative costs, because only one can be applied (CR
118.9a). CastLegality.graveyardRouteAffordable and the graveyard view should count and list the printed cost as well.

The failing test is in AsmoranomardicadaistinaculdacarTest: "Can be cast from the graveyard for {B/R} with Chainer's
permission after being discarded to it". It was not run during the review; the defect was confirmed by reading the code.

---

## 508. A Copy Enchantment that was a copy of Aspect of Mongoose stays in the graveyard instead of returning to its owner's hand

**Found:** 2026-12-22, card review of TSP 191 (Aspect of Mongoose).

Aspect of Mongoose (TSP 191) says "When this Aura is put into a graveyard from the battlefield, return it to its owner's
hand." A Copy Enchantment that entered as a copy of it has this ability (CR 707.2). An ability that triggers when an
object moves to a public zone can find the new object it became there (CR 400.7e), so "it" is the physical Copy
Enchantment card in its owner's graveyard, and that card must return to its owner's hand.

Instead the ability triggers and resolves without doing anything. PermanentCopierService.applyCloneCopy gives the
copying permanent a new Card with a fresh id, while the physical card stays in Permanent.getOriginalCard().
TriggerIndex.departedPermanentCandidates names the temporary copied card as the source of the printed ability, but
TriggeredAbilityStackService.ownZoneChangeRecord records the graveyard stay of the physical card.
ReturnCardFromGraveyardEffectHandler.returnCard then compares that stay with
gameData.graveyardEntryVersion(entry.getCard().getId()), which is 0 for the temporary card, takes the difference to mean
the card has left the graveyard, and returns early. GraveyardReturnSupport.resolveReturnAll repeats the same comparison,
and its CardIsSelfPredicate filter would also look for the temporary card's id and find nothing.

This has the same origin as the Academy Rector, Alabaster Dragon and Arashin Sovereign entries about copied death
abilities, but this handler does its own lookup and would stay wrong after those fixes. Other permanents whose own
graveyard trigger uses ReturnCardFromGraveyardEffect with CardIsSelfPredicate are affected in the same way when copied.

The likely fix is for ReturnCardFromGraveyardEffectHandler and GraveyardReturnSupport to use the original card of the
source permanent snapshot when the ability triggered as its own permanent left the battlefield, falling back to the
entry's card otherwise, as SubjectResolutionService.sourceObjectCard does. That card's id should be used for both the
graveyard stay comparison and the source card id given to the CardIsSelfPredicate filter.

The failing test is in AspectOfMongooseTest: "A Copy Enchantment that was a copy of Aspect of Mongoose returns to its
owner's hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 510. When several permanents each let a player cast the same card from the top of their library, the engine picks which once-per-turn permission is spent

**Found:** 2026-12-22, card review of MKM 3 (Assemble the Players).

Assemble the Players (MKM 3) lets its controller cast one creature spell with power 2 or less from the top of their
library each turn. The Fourth Doctor (WHO 2) lets its controller play one historic land or cast one historic spell from
there each turn. A ruling on Assemble the Players (2024-02-02) says that if you control several of them, each one has a
different casting permission that may be used once each turn. The permissions of different permanents are separate in
the same way, and the player decides which one a cast uses. With both permanents on the battlefield, a player can cast
Memnite through Assemble the Players and then Thinking Cap, a noncreature artifact, through The Fourth Doctor.

The engine doesn't offer that choice. CastingPermissionService.findTopLibraryCastPermissionInternal returns a single
permission in a fixed order: the shared land-and-cast permission of PlayLandOrCastSpellFromTopOfLibraryOncePerTurnEffect
first, then an unlimited permission, then the first unused once-per-turn AllowCastFromTopOfLibraryEffect in battlefield
order. SpellCastingService.stampLibraryTopCast then marks that permission used. Casting Memnite therefore always spends
The Fourth Doctor's permission, whichever permanent entered first, and Thinking Cap can no longer be cast from the
library that turn even though Assemble the Players' permission is unused. The shared permission is even spent when an
unlimited one covers the spell. Two once-per-turn AllowCastFromTopOfLibraryEffect permissions with overlapping filters,
such as those of Cemetery Illuminator and Assemble the Players, have the same problem when the broader one entered
first.

The likely fix is to list one library-top permission for each granting source, with the source permanent's id as part of
its identity, to let the cast request name one, and to have checkLibraryTopCast use and mark the named one. The library
view and the client would then show the permissions separately. When the cast names none, an unlimited permission should
at least be used before the shared once-per-turn one. Entries 381 and 478 describe the same kind of missing choice for
graveyard permissions and once-each-turn free casts, but those come from different lookups.

The failing test is AssembleThePlayersTest, "A creature cast through Assemble the Players leaves The Fourth Doctor's own
permission available for another spell". If the fix makes the player name the permission when several apply, the test's
first cast must name Assemble the Players. It has not been run yet; the defect was found by reading the code.

---

## 511. Searching for a card with the same name as a revealed or exiled card ignores that the card has all card names

**Found:** 2026-12-22, card review of MMQ 286 (Assembly Hall).

Assembly Hall says to reveal a creature card in your hand and search your library for a card with the same name as that
card. Omnipresent Impostor has all card names. Its ruling (2024-11-08) says this is a characteristic-defining ability
that functions in all zones, which agrees with CR 604.3. Two objects have the same name if they have at least one name
in common (CR 201.2a), so after revealing Omnipresent Impostor the player may find any named card in the library.

The engine offers only cards named Omnipresent Impostor and otherwise ends the search with nothing found.
SearchLibraryEffectHandler.doResolve binds the filter through SubjectResolutionService.bindCardSubjects. Its
CardSharesNameWithCardsPredicate case collects Card.getNames() of the named cards and turns each into a
CardNamedPredicate. Card.getNames() returns only the printed name, or the two halves of a split card, and the case never
asks Card.hasAllCardNames(). The opposite direction works, because the CardNamedPredicate case in
PredicateEvaluationService uses Card.hasName and the search handler always accepts a library card with all names.

Infernal Tutor and Secret Salvage use the same predicate and are affected in the same way. This is separate from the
entry about Ancestral Anger, which concerns counting named cards in a graveyard in AmountEvaluationService.

The likely fix is in the CardSharesNameWithCardsPredicate case of bindCardSubjects: when one of the cards has all card
names, bind the predicate to one that matches every card with a name.
SearchLibraryForTargetCreatureNameToBattlefieldEffectHandler already treats a target with all names this way for
Bifurcate.

The failing test is AssemblyHallTest, "Revealing a creature card with all card names can find any card in the library".
It has not been run yet.

---

## 512. Library of Leng wrongly replaces the discard of "you may discard your hand. If you do", so Astonishing Spider-Man draws the discarded hand back

**Found:** 2026-12-22, card review of MSC 740 (Astonishing Spider-Man).

Astonishing Spider-Man (MSC 740) says "Whenever Astonishing Spider-Man attacks, you may discard your hand. If you do,
draw a card for each card you've discarded this turn." CR 118.12 says that in "[A player] may [do something]. If [that
player] [does], [effect]" the action is a cost, paid when the ability resolves. Library of Leng only applies if an
effect causes you to discard, and its 2004-10-04 ruling says it can't be used when you discard a card as a cost, because
costs aren't effects. The discarded hand must therefore go to the graveyard.

The engine puts the hand on top of the library instead, and the draw that follows picks the same cards up again.
DiscardEffectHandler.resolve marks a discard read by a later "if they do" with GameData.discardPaidAsCost, but
DiscardHandEffectHandler.resolve and discardHand never set that mark.
GraveyardService.findDiscardToLibraryReplacementSource therefore still finds Library of Leng, and
GraveyardService.discardCardFor moves each card to the top of the library. The card class also gives the handler nothing
to recognise: it is a MayEffect around a sequence of DiscardHandEffect and DrawCardEffect, with no condition reading the
discard. Narset, Jeskai Waymaster (TDM 209) has the same wording and the same structure, and other "you may discard your
hand. If you do" cards built this way share the problem.

The likely fix is to set discardPaidAsCost while DiscardHandEffectHandler discards a hand as the optional action of an
"if you do", and to clear it afterwards. The cards need a way to say so, for example a ConditionalEffect on
HappenedThisWay.discarded() or a flag on the effect. A plain condition on the number of cards discarded would be wrong,
because a player with an empty hand may still choose to discard it and draw for cards discarded earlier in the turn.

The failing test is in AstonishingSpiderManTest: "Library of Leng doesn't replace the hand discard, as "you may discard
your hand. If you do" is a cost". It was not run during the review; the defect was confirmed by reading the code.

---

## 513. Library of Leng puts every card of a discarded hand on top of the library without asking its controller

**Found:** 2026-12-22, card review of MSC 740 (Astonishing Spider-Man).

Library of Leng (5ED 387) lets its controller choose to put a card an effect makes them discard on top of their library
instead of into their graveyard. Its 2004-10-04 ruling says that if more than one card is discarded due to a single
effect, the player decides whether or not to use it on each of the cards. A player discarding their hand to an effect
such as One with Nothing should therefore be asked about each card and may let any of them go to the graveyard.

The engine never asks when a whole hand is discarded. DiscardHandEffectHandler.discardHand calls
GraveyardService.discardCard for each card, and GraveyardService.discardCardFor puts the card on top of the library
whenever findDiscardToLibraryReplacementSource finds a replacement. The question is only asked on the other discard
paths, such as PlayerInteractionSupport.discardOrAskReplacement and CardChoiceHandlerService. Every spell or ability
that uses DiscardHandEffect as an effect rather than a cost is affected, as are the other callers of discardHand. This
is separate from the missing choice of order when several cards go on top, which concerns the paths that do ask.

The likely fix is to have discardHand collect the player's answer for each card before the hand is discarded, then
discard all the cards together as one event, and to hold the rest of the resolution, such as a following draw, until the
answers are in.

No failing test was added, because Astonishing Spider-Man's own discard is a cost that Library of Leng doesn't apply to.
The defect was found during its review and confirmed by reading the code.

---

## 516. Targeting an opponent's activated or triggered ability on the stack isn't treated as committing a crime

**Found:** 2026-12-22, card review of OTJ 193 (At Knifepoint).

CR 700.13 says that a player commits a crime as they cast a spell, activate an ability or put a triggered ability on the
stack that targets, among other things, at least one spell or ability an opponent controls. Casting Stifle on an
opponent's activated ability must therefore trigger At Knifepoint (OTJ 193) and every other "whenever you commit a
crime" ability, and count for effects that ask whether a player committed a crime this turn.

The engine doesn't see the crime. GameData.isCommittedCrime calls targetsOpponentStackObject for a spell or ability
whose target zone is the stack, and that method looks for a stack entry whose card id equals the target id. An activated
or triggered ability is targeted by its own stack id, StackEntry.getTargetableId(), which differs from its source card's
id; TargetLegalityService.findAnyEntryOnStack accepts only that id as a target. No entry matches, so
ActionEvents.crimeCommitted raises no event. A spell cast face down also has a stack id of its own and is missed in the
same way.

The likely fix is to compare the target id with StackEntry.getTargetableId(), or use StackEntry.isIdentifiedBy, in
GameData.targetsOpponentStackObject. The check that the entry has a card should be dropped too, so that abilities
without a card source are found.

The failing test is AtKnifepointTest, "Targeting an opponent's activated ability on the stack is a crime". It was not
run during the review; the defect was confirmed by reading the code.

---

## 517. A spell that targets a card in its controller's own graveyard and also an opponent or an opponent's permanent isn't treated as committing a crime

**Found:** 2026-12-22, card review of OTJ 193 (At Knifepoint).

CR 700.13 says that a player commits a crime as they cast a spell that targets at least one opponent, at least one
permanent, spell or ability an opponent controls, and/or at least one card in an opponent's graveyard. One such target
is enough, whatever else the spell targets. Kolaghan's Command cast to return a creature card from its controller's
graveyard and to deal 2 damage to the opponent targets that opponent, so it must trigger At Knifepoint (OTJ 193).

The engine raises no crime event. SpellCastingService builds the stack entry of a spell with both graveyard and other
targets with the target zone Zone.GRAVEYARD, the graveyard cards in targetCardIds and all the targets in targetIds.
GameData.targetsOpponentOrOpponentObject returns early for that zone and checks only whether targetId or targetCardIds
name a card in an opponent's graveyard, so the player or permanent in targetIds is never examined. The Zone.STACK branch
returns early in the same way and looks at targets only as stack objects, so a spell that targets its controller's own
spell and an opponent's permanent would be missed too.

The likely fix is to have GameData.targetsOpponentOrOpponentObject check every target id (targetId, targetIds and
targetCardIds) as a player, a permanent, a stack object and a graveyard card, whatever the entry's target zone is. The
ids are unique, so checking each kind should not give false matches.

The failing test is AtKnifepointTest, "A spell that targets a card in your graveyard and an opponent is a crime". It was
not run during the review; the defect was confirmed by reading the code.

---

## 519. Connive gives a +1/+1 counter for a nonland card that Library of Leng put on the library unrevealed

**Found:** 2026-12-22, card review of MSC 616 (Atlantean Skirmisher).

Atlantean Skirmisher (MSC 616) connives whenever it attacks. CR 701.50a puts a +1/+1 counter on the conniving permanent
only if a nonland card is discarded this way. CR 701.9c says that if a card is discarded, but an effect causes it to be
put into a hidden zone instead of into its owner's graveyard without being revealed, all values of that card's
characteristics are considered to be undefined. Library of Leng's ruling confirms that the card goes directly to the
library and is not revealed. Such a card is therefore not a nonland card discarded this way, and the creature gets no
counter.

The engine adds the counter anyway. CardChoiceHandlerService.discardChosenCard works out that the card went to the
library hidden (putOnLibraryHidden) and uses that to clear the discarded card's mana value, but then calls
checkPendingConniveOnDiscard with only the card. That method counts a nonland discard whenever the card's real types
don't include land. The counter is wrong and shows the opponent that the hidden card is not a land. Every connive card
shares this path. It is separate from entry 116, which is about ConditionEvaluationService, and from entry 233, which is
about the stop condition of a discard choice, because connive uses neither.

The likely fix is to pass putOnLibraryHidden to checkPendingConniveOnDiscard and not count a hidden card as nonland. The
card must still count toward the remaining discards, so that the permanent still connives and abilities that trigger on
conniving still trigger. The other caller of checkPendingConniveOnDiscard in the same class should be given the same
information.

The failing test is AtlanteanSkirmisherTest, "A nonland card Library of Leng puts on the library unrevealed gives no
+1/+1 counter". It was not run during the review; the defect was confirmed by reading the code.

---

## 520. Teamwork isn't offered in the cast session when a creature with negative power lowers the sum of the caster's creatures below the required power

**Found:** 2026-12-22, card review of MSH 46 (Atlantis Attacks).

Atlantis Attacks (MSH 46) has teamwork 4: "As an additional cost to cast this spell, you may tap any number of creatures
you control with total power 4 or more" (CR 702.194a). The caster chooses which creatures to tap, so a player with two
untapped 2/2 creatures and an untapped -1/1 creature can pay by tapping only the two 2/2 creatures. A negative power
counts as negative only for a creature that is actually tapped for the cost (CR 107.1b).

The cast session, used for example when the spell is cast by cascade, doesn't offer teamwork in that situation.
CastAnnouncer.allModesAnswer decides whether the cost is payable by comparing the required power with
CastCostQuestions.totalPower over every candidate creature. That method adds up the effective powers, negative ones
included, so it gets 3 and leaves out the answer that pays the cost and chooses every mode. The TeamworkCost case of
CastAnnouncer.announceChoosingCost makes the same comparison, so teamwork spells that don't choose modes with it are
treated as if the cost had been declined, without asking. The other availability checks,
PowerBasedTapCostHandler.available, CastingPermissionService.hasAvailableTeamworkPayment and
ValidTargetService.hasAvailableTeamworkPayment, already count a negative power as 0.

The likely fix is for both checks in CastAnnouncer to use the greatest total power the candidates can reach, which is
the sum of their positive powers, for example by asking TeamworkCostHandler.canPay. CastCostQuestions.totalPower also
has a caller that uses it to read the power of a single creature, so it shouldn't simply be changed for every caller.
The validation of the creatures actually chosen must keep counting negative powers.

The failing test is AtlantisAttacksTest, "Cast by cascade, teamwork is offered even if the caster also controls a
creature with negative power". It has not been run yet; the defect was confirmed by reading the code.

---

## 521. A Spacecraft's station ability doesn't set its base power and toughness, so an earlier effect such as Humility's wrongly overrides them

**Found:** 2026-12-22, card review of EOE 171 (Atmospheric Greenhouse).

A station symbol in the same striation as a power/toughness box means "As long as this permanent has N or more charge
counters on it, it has [abilities] and is a creature with base power and toughness [P/T] in addition to its other types"
(CR 722.2b). Setting base power and toughness applies in layer 7b (CR 613.4b), in timestamp order (CR 613.7), and the
static ability has the timestamp of the Spacecraft (CR 613.7a). If Humility is already on the battlefield when
Atmospheric Greenhouse (EOE 171) enters and gets eight charge counters, Humility's 1/1 applies first and the
Greenhouse's 5/4 applies after it. The type change already applied in layer 4, so the rest of the effect keeps applying
even though Humility removes the ability in layer 6 (CR 613.6). The Greenhouse must be 5/4.

The engine makes it 1/1. The AtmosphericGreenhouse constructor builds the 8+ animation as an AnimatePermanentsEffect
with null power and toughness. LayerClassifier therefore classifies it as layer 4 only, and
LayerSystemService.applyLayer7b gets no entry for it. The printed 5/4 is used only as a fallback when no other effect
sets base power and toughness, so every setter wins regardless of its timestamp. Susurian Dirgecraft, Fell Gravship,
Pinnacle Kill-Ship and Wurmwall Sweeper are written the same way, and other Spacecraft probably are too.

A likely fix is to give the animation the fixed power and toughness from the station box, here 5 and 4.
LayerSystemService.isFixedSelfAnimation then recognizes it, the layer 7b part is ordered by the Spacecraft's timestamp,
and it is carried past the ability removal. The other Spacecraft need the same change.

The failing test is AtmosphericGreenhouseTest, "The 8+ ability sets base power and toughness 5/4 over an earlier
Humility".

---

## 522. Keywords from a static ability that also makes its source a creature, such as a Spacecraft's station ability, are lost when an earlier effect such as Humility removes its abilities

**Found:** 2026-12-22, card review of EOE 171 (Atmospheric Greenhouse).

Atmospheric Greenhouse's (EOE 171) "8+ | Flying, trample" with its power/toughness box is one static ability that makes
it a creature and gives it flying and trample (CR 722.2b). If an effect starts to apply in one layer, it continues to be
applied to the same objects in later layers even if the ability generating it is removed during the process (CR 613.6).
The type change applies in layer 4. With Humility already on the battlefield, Humility removes the abilities in layer 6
first, because it has the earlier timestamp (CR 613.7), and the station effect then adds flying and trample. The
stationed Greenhouse must have both keywords.

The engine gives it neither. The card writes the ability as two separate ConditionalEffects, an AnimatePermanentsEffect
and a GrantKeywordEffect, and nothing records that they are one ability. When layer 6 reaches the keyword grant,
LayerSystemService.staticSourceAbilitiesGone reports that the source has lost all abilities and the instance is skipped.
Layer 7b has an exception for this case through sameAbilityLayer4Part and hasL4Contribution, but layer 6 has none. The
other Spacecraft that pair an animation with a keyword grant are affected too.

A likely fix is to let a keyword grant name the layer 4 effect it belongs to, as
SetBasePowerToughnessEffect.partOfSameAbilityAs does, and to keep applying it in layer 6 when that layer 4 effect
applied to the permanent. The layer 4 contribution must then also be recorded for self-animations without a fixed power
and toughness. A Humility with a later timestamp must still remove the keywords.

The failing test is AtmosphericGreenhouseTest, "The 8+ ability still grants flying and trample under an earlier
Humility".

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

## 524. A creature spell cast with suspend still has haste after another player gains control of the spell

**Found:** 2026-12-22, card review of WHO 12 (Atraxi Warden).

Suspend's third ability says "If you cast a creature spell this way, it gains haste until you lose control of the spell
or the permanent it becomes" (CR 702.62a). If an opponent gains control of the creature spell while it is on the stack,
for example by casting Aethersnatch on an Atraxi Warden cast with suspend, the haste ends at that moment. The creature
then enters under the opponent's control without haste.

The engine gives the creature haste anyway. CastSessionService.grantCreatureRiders sets the suspendHasteOnEntry flag on
the stack entry when the spell is cast. StackEntry.gainControl, which GainControlOfTargetSpellEffectHandler,
GainControlOfTargetSpellAndCopyWithRandomTargetsEffectHandler and ExchangeControlOfPermanentAndSpellEffectHandler all
call, changes only the controller and leaves the flag set. When the spell resolves,
ResolvedPermanentSpellEntrySupport.applyCastContext sees the flag and adds a haste effect with
Duration.UNTIL_CONTROL_LOST for the player the permanent entered under, so the new controller keeps haste for as long as
they control the creature. Every creature card with suspend goes through this path.

The likely fix is to clear suspendHasteOnEntry in StackEntry.gainControl when the new controller is a different player
from the current one. The flag must stay cleared if the original caster later regains control of the spell, because the
effect has already ended.

The failing test is in AtraxiWardenTest: "An opponent who gains control of the suspend-cast spell gets the creature
without haste". It has not been run yet.

---

## 525. The game log says the controller of Atris, Oracle of Half-Truths or Fortune's Favor looks at the cards when only the targeted opponent does

**Found:** 2026-12-22, card review of THB 209 (Atris, Oracle of Half-Truths).

Atris, Oracle of Half-Truths says "target opponent looks at the top three cards of your library and separates them into
a face-down pile and a face-up pile". Looking at a card shows it only to the specified player (CR 701.20e), so the
controller doesn't see the cards before the piles are made, and the face-down pile stays unknown to them while they
choose.

RevealTopCardsAndSeparateEffectHandler.resolve writes the wrong player into the game log. The line naming the targeted
player is written only when both piles are face down (Phyrexian Portal). An effect with one face-down pile falls into
the next branch, which always logs that the controller looks at the top cards of their library, even when the effect's
targetedSeparator is true. The separation prompt itself goes to the targeted opponent, so only the log is wrong, but it
tells every player that the controller has seen the cards. Fortune's Favor builds the same effect and is affected too.
Effects where the controller separates, such as Curator of Destinies, are logged correctly.

The likely fix is to use the targeted player's line whenever targetedSeparator is true and the cards are looked at
rather than revealed, that is, for faceDownPile as well as bothPilesFaceDown.

The failing test is AtrisOracleOfHalfTruthsTest, "Only the targeted opponent is logged as looking at the top three
cards".

---

## 527. A creature tapped by Aurelia's Fury or Dread Wight doesn't trigger "becomes tapped" abilities.

**Found:** 2026-12-22, card review of LCI 4 (Attentive Sunscribe).

Attentive Sunscribe (LCI 4) says "Whenever this creature becomes tapped, scry 1." CR 603.2e says that such an ability
triggers when the status of a permanent already on the battlefield changes from untapped to tapped. Aurelia's Fury (GTC
144) says "Tap each creature dealt damage this way", so an untapped Sunscribe that it deals 1 damage to becomes tapped
and its controller must scry 1.

The engine taps the creature but nothing triggers. DealDividedDamageEffectHandler, in its loop over the damage
assignments, calls targetPermanent.tap() directly when tapDamagedCreatures is set and only writes a log line. It never
emits TapEvent.BecameTapped, which is the event TapTriggers reads for becomes-tapped abilities.
PutCounterOnCombatOpponentAtEndOfCombatEffectHandler.resolve has the same defect: with alsoTap set, as Dread Wight (ICE
122) uses it, it calls combatOpponent.tap() without the event. Every becomes-tapped ability is missed in both cases,
whether it is the creature's own, an Aura's or another permanent's.

The likely fix is to tap through TapUntapSupport in both handlers, naming the effect's controller as the tapping player.
TapUntapSupport emits TapEvent.BecameTapped only when the permanent was untapped before, so an already tapped creature
still triggers nothing.

The failing test is AttentiveSunscribeTest, "Sunscribe scries when Aurelia's Fury damages and taps it". The Dread Wight
case was found by reading the code and has no test yet.

---

## 528. Attentive Skywarden and other cards that target an Incubator token look for the name Incubator instead of the artifact subtype, so a token that lost that subtype can still be targeted

**Found:** 2026-12-22, card review of MOM 7 (Attentive Skywarden).

Attentive Skywarden (MOM 7) says "transform up to one target Incubator token you control." Incubator is an artifact type
(CR 205.3g), and a description that uses a subtype means a permanent of that subtype (CR 109.2). A token's name and its
subtypes are independent once it is on the battlefield (CR 111.4). When an effect removes the artifact card type, the
artifact types go with it (CR 205.1a). An Incubator token that Oko, Thief of Crowns turned into a green Elk creature is
therefore no longer an Incubator token and isn't a legal target.

The engine still offers it and transforms it. The AttentiveSkywarden constructor builds its target filter with
PermanentNamedPredicate("Incubator"), and PredicateEvaluationService compares only the permanent's effective name for
that predicate. LayerSystemService.removeSubtypesOfLostCardTypes correctly removes the Incubator subtype for Oko's
effect, but the filter never reads it. SeedpodCaretaker, TheArgentEtchings, ElvishVatkeeper, ProgenitorExarch and
GlissaHeraldOfPredation use the same name predicate for Incubator tokens and are affected in the same way.

The likely fix is to replace the name predicate in these cards with PermanentHasSubtypePredicate(CardSubtype.INCUBATOR),
as SunderTheGateway already does. TokenCardFactory.create gives every Incubator token that subtype. Hand-built Incubator
tokens in the tests of the other cards may need it added. The change is also needed before the token's name can be
corrected to Incubator Token, because the name predicate would then match nothing.

The failing test is in AttentiveSkywardenTest, with the display name "An Incubator token that lost its artifact types to
Oko is not a legal target". It was not run during the review; the defect was confirmed by reading the code.

---

## 530. A player choosing a card from the looked-at top cards of their library is shown only the eligible cards, not all the cards they look at

**Found:** 2026-12-22, card review of M13 43 (Augur of Bolas).

Augur of Bolas (M13 43) says "look at the top three cards of your library. You may reveal an instant or sorcery card
from among them and put it into your hand. Put the rest on the bottom of your library in any order." CR 701.20e says
that looking at a card follows the same rules as revealing it, except that the card is shown only to the specified
player, and CR 608.2c has the instructions followed in the order written. The controller must therefore see all three
cards before deciding whether to take one.

LookAtTopCardsEffectHandler.resolveMayRevealToHand opens a LibrarySearch prompt for a single pick whose rest is ordered
on the bottom. It passes only the matching cards as the offered cards and keeps all the looked-at cards in sourceCards.
InteractionPromptProjectionRegistry.projectLibrarySearch builds the message from params().cards() alone and never reads
sourceCards, and no private reveal is sent. The controller decides without knowing the other cards. They see them only
afterwards, in the ordering prompt, and if a single card is left over
LibraryChoiceHandlerService.handleLibraryCardChosen puts it on the bottom without a prompt, so it is never shown at all.
Other effects that open a LibrarySearch prompt over a filtered part of privately looked-at cards have the same gap.

This differs from the documented case in which no looked-at card is eligible: there no choice is opened, while here the
choice prompt itself leaves cards out. The LibraryRevealChoice prompt used for several picks or a random bottom order
carries all the looked-at cards together with the ids that may be chosen.

The likely fix is to show every card in sourceCards in the prompt with only the matching ones selectable, or to open a
LibraryRevealChoice for this case as orderedBottomViaRevealChoice already does. Sending the looked-at cards to the
controller privately before the prompt opens would also work, and could share the fix for the case with no eligible
card.

The failing test is AugurOfBolasTest, "All looked-at cards are shown to the controller only before they choose". It was
not run during the review; the defect was confirmed by reading the code.

---

## 531. Printed prowl checks the creature types written in the card class instead of the types the spell currently has

**Found:** 2026-12-22, card review of MMA 72 (Auntie's Snitch).

Auntie's Snitch (MMA 72) has prowl {1}{B}. Prowl lets its controller pay the prowl cost if a player was dealt combat
damage this turn by a source that, at the time it dealt that damage, was under their control and had any of this spell's
creature types (CR 702.76a). The Goblin and Rogue named in the reminder text are only the card's usual types. Arcane
Adaptation gives the chosen type to creature spells you control and to creature cards you own that aren't on the
battlefield, so with Elf chosen the Snitch is also an Elf, and combat damage from Elvish Warrior must make its prowl
cost available.

The engine refuses the cast. The AuntiesSnitch constructor passes the fixed set GOBLIN and ROGUE to AlternateHandCast,
and both SpellCastingService and CastingCostService.canPayAlternateHandCastFrom pass prowlDamageSubtypes() unchanged to
CastingCostService.prowlConditionMet, which looks only for damage from sources of those types. The spell's current
creature types are never read. The opposite error follows from the same cause: if Conspiracy has replaced the Snitch's
types with another type, damage from a Goblin or Rogue still enables prowl. Every card with printed prowl is affected,
such as Latchkey Faerie, Earwig Squad, Morsel Theft and Notorious Throng, when an effect changes the creature types of
the spell. Prowl granted by another permanent is not affected, because GameQueryService.findGrantedProwlAlternateCast
already builds its set from getCardSubtypes.

The likely fix is to have both callers of prowlConditionMet compute the creature types of the card being cast with
GameQueryService.getCardSubtypes, filtered to creature types as the granted case does, and to treat the printed
AlternateHandCast only as a marker that the card has prowl.

The failing test is AuntiesSnitchTest, "Prowl is available after combat damage from a creature of a type the Snitch was
given". It was not run during the review; the defect was confirmed by reading the code.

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

## 536. Several "blocks this creature this turn if able" effects on one creature naming the same attacker count as only one blocking requirement

**Found:** 2026-12-22, card review of DST 105 (Auriok Siege Sled).

Auriok Siege Sled (DST 105) says "{1}: Target artifact creature blocks this creature this turn if able." Each resolution
creates its own effect, and so its own requirement. A declaration of blockers is illegal if it obeys fewer requirements
than the maximum possible without disobeying a restriction (CR 509.1c). If the ability of one attacking Siege Sled
resolves twice on a creature that can block only one attacker, and the ability of a second attacking Siege Sled resolves
once on it, blocking the first obeys two requirements and blocking the second obeys one. The creature must block the
first.

The engine accepts either block. Both resolutions are stored as separate floating MustBlockSourceEffect records, but
GameData.requiredBlockSourceIds collects their source ids into a Set, and CombatBlockService.requiredBlockSourceIds
passes that Set on. CombatBlockService.pairRequirementCount then adds one for the attacker however many effects name it.
CombatBlockService.validatePerCreatureMustBlockRequirements only checks that the creature blocks as many distinct
required attackers as it can, so it is satisfied by a block of the second Siege Sled and the exact search never runs.
Lure-like requirements are already counted one by one in GameQueryService.lureRequirementCount. Other cards that use
MustBlockSourceEffect go through the same code.

The likely fix is to keep a count of the effects per attacker id, add that count in pairRequirementCount, and make
validatePerCreatureMustBlockRequirements compare the summed weights of the blocked attackers with the greatest sum the
creature could reach, or leave the judgement to BlockRequirementSearch. The search takes its weights from
pairRequirementCount, so it would then find the better declaration.

The failing test is AuriokSiegeSledTest, "A creature required twice to block one Siege Sled and once to block another
must block the first". It has not been run yet.

---

## 538. Auriok Windwalker and Brass Squire can't choose an Equipment that is also a creature for both of their targets

**Found:** 2026-12-22, card review of 5DN 5 (Auriok Windwalker).

Auriok Windwalker (5DN 5) says "{T}: Attach target Equipment you control to target creature you control." The ability
uses the word "target" in two places, so the same object can be chosen once for each of them as long as it fits both (CR
115.3, and CR 601.2c applied to activated abilities by CR 602.2b). An Ensouled Scimitar that its own ability has made a
creature is both an Equipment and a creature its controller controls, so it is a legal choice for both targets. The
ability then resolves without moving it, because an Equipment can't equip itself (CR 301.5c, 701.3b), but the activation
is legal: Auriok Windwalker becomes tapped and the Scimitar becomes the target of an ability.

The engine refuses the activation. TargetLegalityService.validateMultiTargetAbility passes
ActivatedAbility.isAllowSharedTargets() to validateMultiTargetCount, which requires every target to be different unless
that flag is set, and throws "All targets must be different". The AuriokWindwalker class never sets the flag.
BrassSquire builds the identical ability and has the same defect.

The likely fix is to call withAllowSharedTargets() on the activated ability in both card classes, as other cards with
overlapping target restrictions do. The attachment itself needs no change, because EquipSupport.canAttach already
refuses to attach a permanent to itself.

The failing test is AuriokWindwalkerTest, "An animated Equipment can be chosen for both targets and does not become
attached to itself". It has not been run yet; the defect was confirmed by reading the code.

---

## 539. Aurora Shifter loses its beginning of combat ability after it becomes a copy, because the copy handler doesn't look inside reflexive abilities

**Found:** 2026-12-22, card review of M3C 45 (Aurora Shifter).

Aurora Shifter (M3C 45) says "At the beginning of combat on your turn, you may pay {E}{E}. When you do, this creature
becomes a copy of another target creature you control, except it has this ability and 'Whenever this creature deals
combat damage to a player, you get that many {E}.'" The ability is part of the copy's copiable values (CR 707.9a), so
the copy can pay again on a later turn and become another creature.

Instead the copy only has the energy trigger, and the beginning of combat ability is gone for good.
BecomeCopyOfTargetCreaturePermanentlyEffectHandler.findRetainedAbility looks for a triggered ability with the retained
trigger that contains the copy effect. Its containsEffect method looks inside SequenceEffect, ConditionalEffect,
ConditionalReplacementEffect and MayEffect, but not inside QueueReflexiveAbilityEffect, where Aurora Shifter's copy
effect sits. It therefore returns null and nothing is added to the copy.

The likely fix is for containsEffect to also check the effect wrapped by a QueueReflexiveAbilityEffect. The kept ability
must keep its target restriction, "another creature you control", on the copy.

The failing test is in AuroraShifterTest: "The copy keeps the beginning of combat ability and can become another
creature on a later turn".

---

## 540. Aurora Shifter keeps combat damage triggers it only had from an earlier copied creature when it becomes a copy of another creature

**Found:** 2026-12-22, card review of M3C 45 (Aurora Shifter).

Aurora Shifter's copy effect makes exactly two exceptions: the copy has the beginning of combat ability and "Whenever
this creature deals combat damage to a player, you get that many {E}." Everything else comes from the creature it copies
now (CR 707.2). An Aurora Shifter that is a copy of Stealer of Secrets ("Whenever this creature deals combat damage to a
player, draw a card") and then becomes a copy of Air Elemental must no longer draw cards.

The engine keeps the draw trigger. BecomeCopyOfTargetCreaturePermanentlyEffectHandler.resolve builds
additionalRetainedAbilities from every triggered ability of the permanent's current card that has one of the triggers in
additionalRetainedTriggers. Aurora Shifter names Triggers.dealsCombatDamageToPlayer(), so any copied ability with that
trigger is kept too. If it was a copy of another Aurora Shifter, both energy triggers are kept instead of one.

The likely fix is for the effect to name the additional ability itself, trigger and effect together, and for the handler
to add exactly one instance of it. Selecting by trigger can't tell the abilities apart, even when the lookup uses the
card of the resolving ability.

The failing tests are in AuroraShifterTest: "The copy doesn't keep a combat damage trigger Aurora Shifter had only from
another copy effect" and "Becoming another creature on a later turn drops the combat damage trigger of the creature
copied before". The second one currently stops earlier, because the copy has lost its beginning of combat ability.

---

## 541. BecomeCopyOfTargetCreaturePermanentlyEffect doesn't give the copy its kept abilities if the source became a copy of something else before the ability resolved

**Found:** 2026-12-22, card review of M3C 45 (Aurora Shifter).

Aurora Shifter's reflexive ability gives the copy the beginning of combat ability and the energy trigger as part of the
copying process (CR 707.9a). An ability on the stack exists independently of its source (CR 113.7a), so the copy gets
both even if the permanent no longer has them when the ability resolves.

Suppose the reflexive ability targeting Air Elemental is on the stack and Cytoshape makes Aurora Shifter a copy of
Stealer of Secrets in response. The ability then resolves and the permanent becomes an Air Elemental that gives no
energy for combat damage. BecomeCopyOfTargetCreaturePermanentlyEffectHandler.resolve reads both the retained ability and
the additional retained abilities from source.getCard(), which is the Stealer of Secrets copy at that point, so it
doesn't find them. The other cards that name a retained trigger for this effect use the same code: Irma, Part-Time
Mutant, Kimahri, Valiant Guardian, Sunfrill Imitator and Court of Vantress.

The entry about Artisan of Forms describes the same mistake in BecomeCopyOfSubjectEffectHandler. This handler has its
own lookup and needs its own change. The likely fix is to take the kept abilities and their target groups from the
resolving ability, either from the stack entry's card or from the effect itself, when the permanent's current card
doesn't have them.

The failing test is in AuroraShifterTest: "The copy gives energy even if Aurora Shifter became another creature before
the ability resolved".

---

## 542. A permanent copy made by BecomeCopyOfTargetCreaturePermanentlyEffect is undone when an older until-end-of-turn copy effect ends

**Found:** 2026-12-22, card review of M3C 45 (Aurora Shifter).

A continuous effect from a resolving ability with no stated duration lasts until the end of the game (CR 611.2a), and
within a layer the effect with the later timestamp is applied after the earlier one (CR 613.7). If Cytoshape makes
Aurora Shifter a copy of Stealer of Secrets until end of turn and Aurora Shifter's own ability then makes it a copy of
Air Elemental, it must still be an Air Elemental after Cytoshape's effect ends.

Instead it turns back into the original Aurora Shifter at the end of the turn.
BecomeCopyOfTargetCreaturePermanentlyEffectHandler.resolve replaces the permanent's card through
PermanentCopierService.applyCloneCopy but never records the copy as a floating effect. When Cytoshape's effect ends,
PermanentCopierService.endCopies finds no other recorded copy effect and restores the card from before Cytoshape. Every
card that uses this effect is affected, including Irma, Part-Time Mutant, Kimahri, Valiant Guardian, Sunfrill Imitator,
Silent Hallcreeper and Court of Vantress.

BecomeCopyOfSubjectEffectHandler.becomeCopy already handles this case: when the permanent has active copy effects, it
also records a permanent copy with PermanentCopierService.beginCopy. The likely fix is to do the same here, after the
name, keywords and kept abilities have been put on the copy.

The failing test is in AuroraShifterTest: "The copy lasts after an older until-end-of-turn copy effect ends".

---

## 543. Mana that may be spent only to activate abilities can pay a suspend cost, because suspending a card is paid for as an activated ability instead of a special action

**Found:** 2026-12-22, card review of NEO 239 (Automated Artificer).

Automated Artificer's mana may be spent only to activate an ability or cast an artifact spell. Exiling a card with
suspend from hand is a special action (CR 116.2f), and CR 702.62a says the action doesn't use the stack. It is neither
activating an ability nor casting a spell, so with one blue mana and the Artificer's restricted colorless mana a player
must not be able to suspend Errant Ephemeron for {1}{U}.

The engine allows it. HandAbilitySteps.takeSpecialAction recognizes suspend as a special action, but it checks and pays
the mana through AbilityActivationService.validateManaCostForSourceCard and payManaCostForSourceCard. Both build the
payment as a ManaPaidFor.Ability of kind ACTIVATED, so ManaSpendRules accepts every restriction that allows abilities.
Other mana that is restricted to abilities of any source, such as Guidelight Optimizer's and Purple Dragon Punks's, goes
through the same path. By the same cause, a restriction that allows special actions but not abilities would wrongly be
refused for suspend.

The likely fix is to let those two methods take the ManaPaidFor of the payment and have takeSpecialAction pass a
ManaPaidFor.SpecialAction. The check in AbilityActivationPipeline that decides whether a hand ability is payable, which
also calls validateManaCostForSourceCard, should use the same payment kind for suspend so that the action isn't offered
when it can't be paid.

The failing test is in AutomatedArtificerTest: "Automated Artificer's mana cannot pay to suspend a card, which is a
special action".

---

## 545. A colorless counterspell that an effect made blue or black crashes when it tries to counter a spell protected by Autumn's Veil

**Found:** 2026-12-22, card review of M11 162 (Autumn's Veil).

Autumn's Veil (M11 162) says "Spells you control can't be countered by blue or black spells this turn." Its rulings say
that a counterspell that is blue or black at the time it would resolve still resolves, but the part that would counter
the spell does nothing. An effect can give a color to a colorless object (CR 105.3). Painter's Servant (SHM 257) naming
blue makes the colorless Warping Wail (OGW 12) a blue spell, so its "Counter target sorcery spell" mode must resolve
without countering a sorcery its opponent cast after Autumn's Veil, and that sorcery stays on the stack.

GameQueryService.isProtectedFromCounterBySpellColor reads the counterspell's current colors through
getEffectiveCardColors and correctly reports that the spell is protected. CounterSupport.findCounterTarget then writes a
log line with counterSource.getCard().getColor().name(). That is the printed color, which FaceOracleMapper leaves null
for a colorless card, so the call throws a NullPointerException and the resolution of the counterspell is aborted. Every
counter effect that looks up its target through findCounterTarget is affected, whenever the counterspell is printed
colorless and gets a protected color from another effect.

The likely fix is to stop reading the printed color in that log line. It can name the counterspell itself, or log the
colors returned by GameQueryService.getEffectiveCardColors, which would also be right for multicolored and recolored
counterspells.

The failing test is AutumnsVeilTest, "A colorless counterspell that Painter's Servant made blue can't counter a
protected spell". It was not run during the review; the defect was confirmed by reading the code.

---

## 548. A nightbound permanent that can't transform still transforms to its front face as it becomes day

**Found:** 2026-12-22, card review of MB2 273 (Avacyn's Collar, the Symbol of Her Church).

Avacyn's Collar, the Symbol of Her Church (MB2 273) says "Equipped creature can't attack, block, or transform, and its
activated abilities can't be activated." Nightbound instructs a player to transform the permanent as it becomes day (CR
702.145e, 702.145f), but an effect that says something can't happen takes precedence over one that directs it to happen
(CR 101.2). A Tavern Smasher, the nightbound back face of Tavern Ruffian (MID 163), equipped with the Collar must
therefore stay on its back face as it becomes day.

The engine transforms it anyway. DayNightService.transformDayNightPermanents calls
AnimationSupport.transformToFrontFaceForDayNight for each nightbound permanent, and neither that method nor the private
AnimationSupport.transformToFrontFace it delegates to asks GameQueryService.isTransformPrevented. The opposite direction
is correct, because the private AnimationSupport.transformToBackFace makes that check itself. The other callers of
transformToFrontFace, which are TransformSelfEffectHandler, TransformToFrontFaceEffectHandler and
TransformAllEffectHandler, check it before calling, so only the change from night to day is affected. Every effect built
on PreventTransformEffect has the same defect, including Bound by Moonsilver and Immerwolf.

The likely fix is to make the private AnimationSupport.transformToFrontFace return false when
GameQueryService.isTransformPrevented is true, as transformToBackFace does.

Failing test: AvacynsCollarTheSymbolOfHerChurchTest, "An equipped nightbound creature doesn't transform as it becomes
day". It was not run during the review; the defect was confirmed by reading the code.

---

## 550. Avalanche of Sector 7 triggers when an opponent activates an ability of an artifact they don't control

**Found:** 2026-12-22, card review of FIC 53 (Avalanche of Sector 7).

Avalanche of Sector 7 (FIC 53) says "Whenever an opponent activates an ability of an artifact they control, Avalanche of
Sector 7 deals 1 damage to that player." The opponent must control the artifact. Normally only an object's controller
can activate its abilities, but an object can say otherwise (CR 602.2), as Armageddon Clock does with "Any player may
activate this ability". An opponent activating the Clock of Avalanche's controller must not trigger Avalanche.

The engine triggers it. The AvalancheOfSector7 constructor uses Triggers.opponentActivatesAbility().withSource(new
PermanentIsArtifactPredicate()), which checks only that the activating player is an opponent and that the source is an
artifact. SpellTriggers.activationTriggers has no check that the activating player controls the activated permanent.
Because the damage goes to the controller of the triggering permanent, Avalanche's own controller is dealt the damage.

The likely fix is to let the trigger require that the activating player controls the activated permanent, by comparing
activatingPlayerId with activatedPermanentControllerId of SpellEvent.Activated. That value is recorded before the costs
are paid, so it is also right for an artifact sacrificed to pay for its own ability.

The failing test is AvalancheOfSector7Test, "An opponent activating an ability of an artifact they don't control deals
no damage". It was written from reading the code and had not been run when this was reported.

---

## 551. Avalanche of Sector 7 damages the artifact's current controller instead of the opponent who activated its ability

**Found:** 2026-12-22, card review of FIC 53 (Avalanche of Sector 7).

Avalanche of Sector 7 (FIC 53) deals 1 damage to "that player", the opponent who activated the ability. A later change
of the artifact's controller doesn't change who that player is. If an opponent activates Rod of Ruin and Avalanche's
controller responds to the trigger by taking the Rod with Word of Seizing, the opponent must still be dealt the damage.

The engine deals it to the player who controls the artifact as the trigger resolves, here Avalanche's own controller.
The AvalancheOfSector7 constructor uses DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), 1).
SubjectResolutionService.controllerOf returns the permanent's current controller while it is on the battlefield and uses
the controller recorded by the trigger only once the permanent has left.

The likely fix is to use Subjects.targetPlayer(), as Burning-Tree Shaman and Flamescroll Celebrant do.
SpellTriggers.activationRecord already stamps the activating player on the entry as the non-targeting "that player" of
an "an opponent activates" trigger.

The failing test is AvalancheOfSector7Test, "The opponent who activated the ability is dealt the damage after losing
control of the artifact". It was written from reading the code and had not been run when this was reported.

---

## 552. Tapping a land for the mana of its basic land type doesn't trigger "whenever a player activates an ability" abilities

**Found:** 2026-12-22, card review of FIC 53 (Avalanche of Sector 7).

A land with a basic land type has the intrinsic ability "{T}: Add [mana symbol]" (CR 305.6). It is an activated mana
ability (CR 605.1a), so tapping the land for mana activates an ability of that land. Avalanche of Sector 7 (FIC 53)
triggers whenever an opponent activates an ability of an artifact they control, with no exception for mana abilities.
When Liquimetal Coating has made an opponent's Mountain an artifact and that player taps it for mana, Avalanche must
deal 1 damage to them.

The engine doesn't trigger it. AbilityActivationService.tapPermanent sends a permanent without a basic land type or an
overridden land type to activateAbilityInternalImpl, which ends in ActivatedAbilityExecutionService and calls
SpellEvents.activated. For a land with intrinsic or overridden basic land mana, tapPermanent taps the land and adds the
mana itself. It emits SpellEvent.ManaAbilityResolved and the tap events but never calls SpellEvents.activated, so
SpellTriggers.activated never sees the activation. Any other ability that triggers on activated abilities including mana
abilities misses these lands in the same way.

The likely fix is to call SpellEvents.activated in that branch of tapPermanent once the costs are paid, with the land's
intrinsic mana ability, the entry it would have been on the stack and manaAbility set to true. The resulting triggers
should be moved to pendingManaAbilityTriggers and included in the deferred triggers recorded for the revertable mana
activation, so that undoing the tap also removes them.

The failing test is AvalancheOfSector7Test, "An opponent tapping an artifact Mountain for mana is dealt damage". It was
written from reading the code and had not been run when this was reported.

---

## 553. An exchange of control moves the two permanents one after another, so a watcher that moves first wrongly triggers for its new controller

**Found:** 2026-12-22, card review of 5DN 104 (Avarice Totem).

When control of two permanents controlled by different players is exchanged, each of those players simultaneously gains
control of the other's permanent (CR 701.12b). Abilities that trigger when a player's opponent gains control of an
object from that player look back in time (CR 603.10d). If Switcheroo (M13 71) exchanges player A's Zidane, Tantalus
Thief with player B's creature, Zidane was controlled by A immediately before the event, so its "Whenever an opponent
gains control of a permanent from you, you create a Treasure token" must trigger once, for A, and B must get nothing.

The engine also gives B a Treasure when Zidane is the first target. CreatureControlService.exchangeControl stamps both
control effects but then calls recomputeControl separately for the first and the second permanent. The first call moves
Zidane to B's battlefield. The second call then reports that A gains control of B's creature, and
ControlChangeTriggers.opponentGains reads the watchers from B's current battlefield, where it finds Zidane. With Zidane
as the second target the result is correct, so it depends on target order. The method is used by
ExchangeControlOfTargetPermanentsEffectHandler, which many exchange cards share. Avarice Totem (5DN 104) uses it too,
but always moves itself first, so it doesn't show the defect. Entry 206 has a similar symptom, but its cause is in a
different handler, and its fix would not change this method.

The likely fix is to replace the two recomputeControl calls in CreatureControlService.exchangeControl with one call to
recomputeControls for both permanents, which reports every change before any permanent moves.

No failing test was added, because the defect can't be shown with Avarice Totem and the review could only edit that
card's tests. It was confirmed by reading the code. A test for the fix belongs in SwitcherooTest: exchange Zidane as the
first target with an opponent's creature and check that only Zidane's previous controller gets a Treasure.

---

## 555. Library of Leng wrongly replaces the discard of "sacrifice it unless you discard" on cards built from a MayEffect with an else branch, such as Avatar of Discord

**Found:** 2026-12-22, card review of DIS 140 (Avatar of Discord).

Avatar of Discord (DIS 140) says "When this creature enters, sacrifice it unless you discard two cards." CR 118.12a says
"[Do something] unless [a player does something else]" means the same as "[A player may do something else]. If [that
player doesn't], [do something]", and CR 118.12 says that such an action is a cost, paid when the ability resolves.
Library of Leng only applies if an effect causes you to discard, and its 2004-10-04 ruling says it can't be used when
you discard a card as a cost, because costs aren't effects. Both discarded cards must therefore go to the graveyard.

The engine instead asks for each card whether to put it on top of the library. The card is a MayEffect around a
DiscardEffect with SacrificeSelfEffect as its elseEffect. When the choice is accepted, EffectResolutionService resolves
the wrapped DiscardEffect directly. DiscardEffectHandler.resolve sets GameData.discardPaidAsCost only if
readByLaterIfTheyDo finds a later ConditionalEffect that reads whether the discard happened, and here there is no later
step. The mark stays false, so GraveyardService.findDiscardToLibraryReplacementSource finds Library of Leng and
CardChoiceHandlerService offers its replacement.

Hidden Horror, Mercenary Knight, Balduvian Horde, Pillaging Horde, Razormane Masticore and Mishra's War Machine have the
same structure and are affected in the same way. Entry 512 has the same symptom for "you may discard your hand. If you
do", but its cause is in DiscardHandEffectHandler, which never sets the mark, so its fix wouldn't cover these cards.

The likely fix is to build these cards with UnlessPaysEffect.unlessYouPay and a discard cost, here new
DiscardCardTypeCost(null, null, 2) with SacrificeSelfEffect. ResolutionCostPaymentService already sets discardPaidAsCost
for such a payment. Alternatively, the engine could set the mark when an accepted MayEffect that has an elseEffect leads
with a DiscardEffect.

The failing test is in AvatarOfDiscordTest: "Library of Leng doesn't replace the discards, as "unless you discard two
cards" is a cost". It was not run during the review; the defect was confirmed by reading the code.

---

## 557. Avatar Aang's bend trigger transforms him although he transformed and transformed back while it was on the stack

**Found:** 2026-12-22, card review of TLA 207 (Avatar Aang // Aang, Master of Elements).

CR 701.27g says that if an activated or triggered ability of a permanent that isn't a delayed triggered ability tries to
transform it, the permanent does so only if it hasn't transformed or converted since the ability was put onto the stack.
Avatar Aang (TLA 207) has such an ability: "Whenever you waterbend, earthbend, firebend, or airbend, draw a card. Then
if you've done all four this turn, transform Avatar Aang." If that trigger is on the stack and Aang transforms and then
transforms back, for example through two Moonmists with Maskwood Nexus making his back face a Human, the trigger must
draw the card and leave him on his front face.

The engine transforms him again. The AvatarAang constructor uses TransformToBackFaceEffect, and
TransformToBackFaceEffectHandler.resolve returns early only when the source is gone or isTransformed() is true at that
moment. It never compares the permanent's transformation sequence with the one in the stack entry's source snapshot, so
a permanent that is front face up again passes the check.

Entry 22 describes the delayed abilities that use the same effect. Those must be compared with the moment the delayed
ability was created, which needs a value recorded at that time. Avatar Aang's ability is an ordinary triggered ability,
and the value it needs is already in the stack entry's source snapshot, so the fix described there does not cover it.

The likely fix is to make the comparison TransformSelfEffectHandler already makes, between
StackEntry.getSourcePermanentSnapshot() and the current Permanent.getTransformationSequence(), in
TransformToBackFaceEffectHandler for abilities that aren't delayed. Using TransformSelfEffect in AvatarAang would also
work, because that handler ignores the instruction once the source has transformed. That also keeps a second pending
trigger from turning him back.

The failing test is AvatarAangTest, "A bend trigger doesn't transform Aang if he transformed and transformed back while
it was on the stack". It was added without being run.

---

## 558. An opponent's land that earthbend returns under your control goes to its owner for good once a later control effect on it ends

**Found:** 2026-12-22, card review of TLE 130 (Avatar Kyoshi, Earthbender).

Avatar Kyoshi, Earthbender (TLE 130) earthbends a land its controller controls, and earthbend says "When that land dies
or is put into exile, return it to the battlefield tapped under your control" (CR 701.66a). The land can be owned by an
opponent, for example when it was taken with Annex. A permanent's controller is, by default, the player under whose
control it entered the battlefield (CR 110.2). If the owner later takes the returned land with their own Annex and that
Annex is destroyed, the land must go back to the player who earthbended it.

The engine leaves the land with its owner. ReturnEarthbendedLandEffectHandler.returnFromGraveyard and returnFromExile
put the permanent onto the battlefield through BattlefieldEntryService.putPermanentOntoBattlefield, but record neither
an entry in GameData.stolenCreatures nor a lasting control effect. When the later control effect ends,
GameData.deriveControllerOf finds no control effect and falls back to GameData.defaultControllerOf, which returns the
owner stamped on the card at game setup. CreatureControlService.reconcileControl therefore never moves the land back.
The defect was confirmed by reading the code; the test was not run during the review. Every card that earthbends uses
this handler, so all of them are affected.

Entry 496 describes the same kind of omission in ReturnCardExiledWithSourceToBattlefieldEffectHandler, but that is a
separate handler and fixing it does not fix this one. The likely fix is to call
GraveyardReturnSupport.trackStolenCreature after placement in both return methods when the player the land entered under
is not the card's owner. The owner is already known as graveyardOwnerId in the graveyard method and must be read from
the exile entry or GameData.ownerOf in the exile method. The call should use the player the permanent actually entered
under.

The failing test is AvatarKyoshiEarthbenderTest, "An opponent's land returned by earthbend goes back to the earthbender
after its owner's Annex is destroyed".

---

## 559. Mana that lasts until end of combat is not lost when an effect ends the combat phase or the turn.

**Found:** 2026-12-23, card review of TLE 112 (Avatar Roku, Firebender).

Avatar Roku, Firebender (TLE 112) says "Whenever a player attacks, add six {R}. Until end of combat, you don't lose this
mana as steps end." When Mandate of Peace ends the combat phase, effects that last until end of combat expire (CR
725.2d), and unspent mana empties as the phase ends (CR 500.5). When Time Stop ends the turn during combat, the current
phase ends as well (CR 725.1d). In both cases the mana must be gone.

The engine keeps it. This mana is stored with ManaExpiry.END_OF_COMBAT, and ManaPool.clearCombatMana is what makes it
drainable. The only production caller is TurnProgressionService.advanceStep, when the current step is END_OF_COMBAT.
TurnSupport.endCombatPhase calls clearCombatState and then TurnCleanupService.drainManaPools without clearing the combat
expiry, so the drain skips the mana and it stays available in the postcombat main phase. EndTurnEffectHandler.resolve
calls TurnSupport.clearCombatState and skipToCleanupStep, and the cleanup resets only call ManaPool.clearPersistentMana,
which covers END_OF_TURN mana. The combat mana therefore survives into the next turn, until some later end of combat
step ends. Every card using AwardManaUntilEndOfCombatEffect is affected, including the firebending cards.

The likely fix is for TurnSupport.clearCombatState, which both paths call, to call clearCombatMana on every player's
mana pool, so the drain that follows removes the mana. The end the turn path should also drain the pools as the current
phase ends, before the cleanup step begins.

The failing tests are in AvatarRokuFirebenderTest: "The attack mana is lost when an effect ends the combat phase" and
"The attack mana does not last into the next turn when an effect ends the turn during combat".

---

## 560. Avatar of Woe's cost reduction doesn't count a graveyard card that is a creature card only because of an effect, such as Grist

**Found:** 2026-12-23, card review of PCY 56 (Avatar of Woe).

Avatar of Woe (PCY 56) costs {6} less to cast if there are ten or more creature cards total in all graveyards. Grist,
the Hunger Tide (MH2 202) is a 1/1 Insect creature in addition to its other types as long as it isn't on the
battlefield, and its 2021-06-18 ruling says that it is a creature card in a graveyard and contributes to a count of
creature cards there. With nine other creature cards in graveyards and Grist as the tenth, Avatar of Woe must cost
{B}{B}.

The engine still charges {6}{B}{B}. The TotalCreatureCardsInGraveyardsAtLeast condition is evaluated by
ConditionEvaluationService.totalCreatureCardsInGraveyards, which counts cards with card.hasType(CardType.CREATURE). That
reads only the card's own type line and ignores BecomeCreatureOutsideBattlefieldEffect, card types granted to graveyard
cards by other permanents and perpetual card types. This is the same kind of mistake as entries 156, 241 and 493, but in
a different class and for a different mechanic, so fixing those doesn't fix this one.

The likely fix is to go through the graveyards by owner in that method and use gameQueryService.cardHasType with the
game data and the graveyard's owner, keeping the existing token check.

The failing test is AvatarOfWoeTest, "Grist in a graveyard is a creature card and counts toward the ten creature cards".
It was added without being run; the defect was confirmed by reading the code.

---

## 561. A flashforward card can be cast from exile while an effect such as Avatar's Wrath says its owner can't cast spells from anywhere other than their hand

**Found:** 2026-12-23, card review of TLA 12 (Avatar's Wrath).

Avatar's Wrath (TLA 12) says "Until your next turn, your opponents can't cast spells from anywhere other than their
hands." Boltfire's flashforward lets its owner cast it from exile for its flashforward cost, and exile is not the hand.
A player can begin to cast a spell only if no rule or effect prohibits that player from casting it (CR 601.3), and a
"can't" effect takes precedence over one that allows something (CR 101.2), so the flashforward cast must be refused.

The engine accepts it when the request announces the whole cast. SpellCastingService.checkExileCast asks
GameQueryService.canCastSpellFromZone for Zone.EXILE only when the card has no FlashforwardCast option (the condition
contains "!hasFlashforwardOption"), so the zone restriction is never checked for such a card. CastLegality.check, which
runs afterwards, checks zone restrictions only for casts from a hand. A cast begun step by step is still refused,
because CastAnnouncer.announcePlayerFace checks the zone, and CastLegality.exileSpellAvailable doesn't list the card as
castable. PlayCardRequestDispatchService also accepts casts announced in full, and those leave no face step open and
skip that check. Drannith Magistrate and every other restriction that covers casting from exile are bypassed in the same
way.

The likely fix is to remove the "!hasFlashforwardOption" condition from checkExileCast, so that every cast from exile
its player begins asks canCastSpellFromZone. BoltfireTest expects a normal-cost cast from exile to fail with a message
about permission, which still holds when no zone restriction is in force.

The failing test, added from reading the code and not run, is AvatarsWrathTest, "Opponents can't cast flashforward
spells from exile".

---

## 563. A plotted card that may also be cast from exile through another permission can't be cast through it on the turn it became plotted

**Found:** 2026-12-23, card review of OTJ 4 (Aven Interrupter).

Plot lets the card's owner cast it from exile without paying its mana cost during their main phase while the stack is
empty, on any turn after the one it became plotted in (CR 702.170d). This is a permission and it takes nothing away from
the card's other permissions. A player may begin to cast a spell if any rule or effect allows it and none prohibits it
(CR 601.3). Misthollow Griffin (AVR 68) says "You may cast this card from exile." If Aven Interrupter (OTJ 4) exiles it
and it becomes plotted, its owner can still cast it that same turn for {2}{U}{U}, plus {2} for Aven Interrupter's cost
increase, once the stack is empty in their main phase.

The engine refuses that cast. SpellCastingService.checkExileCast tests GameData.plottedCardIds before it looks at which
permission the cast uses. It throws "A plotted card cannot be cast on the turn it became plotted", or "A plotted card
can be cast only at sorcery speed", even when the cast announces the mana cost and the card has its own ExileCast
option. CastLegality.exileSpellAvailable has the same unconditional check, so the card isn't offered either. Eternal
Scourge and Squee, the Immortal are affected in the same way, as is any plotted card that another effect also lets a
player cast from exile. The sorcery-speed check also wrongly limits such a cast when the card is an instant or has
flash.

The likely fix is to apply the plot timing only to the free cast that plot itself allows. In checkExileCast, a cast that
another permission covers (the card's own exile cast, foretell, flashforward or a permission from another source) should
skip the plot checks and follow the spell's normal timing and costs. The free cast from plot should then stay
unavailable until a later turn. PlotExiledCardsEffectHandler grants plot's permission as a general exile play permission
with a free cast, so the engine must tell it apart from the other permissions. CastLegality.exileSpellAvailable should
follow the same rule.

The failing test is AvenInterrupterTest, "A plotted card that may be cast from exile by its own ability can be cast for
its mana cost on the turn it became plotted". It was not run during the review; the defect was found by reading the
code.

---

## 566. "The same name as that spell" ignores that the triggering spell has all card names

**Found:** 2026-12-23, card review of ODY 9 (Aven Shrine).

Aven Shrine says "Whenever a player casts a spell, that player gains X life, where X is the number of cards in all
graveyards with the same name as that spell." Omnipresent Impostor has all card names. That is a characteristic-defining
ability, which functions in all zones (CR 604.3), so the spell has every card name while it is on the stack. Two objects
have the same name if they have at least one name in common (CR 201.2a), so casting Omnipresent Impostor should gain its
caster 1 life for each named card in all graveyards.

The engine gains life only for graveyard cards named Omnipresent Impostor or with all card names, and usually none.
AmountEvaluationService.triggeringSpellName returns only spell.getCard().getName(), and the
CardSharesNameWithTriggeringSpellPredicate case of AmountEvaluationService.bindTriggeringSpellName turns that single
name into a CardNamedPredicate. Neither asks Card.hasAllCardNames(). The opposite direction works: an Omnipresent
Impostor in a graveyard is counted for any named spell, because the CardNamedPredicate case in
PredicateEvaluationService uses Card.hasName.

Cabal Shrine, Cephalid Shrine, Dwarven Shrine, Nantuko Shrine, Bloodbond March, Harness the Storm and Mishra, Artificer
Prodigy use the same predicate, so any of them that can trigger for such a spell is affected. This is separate from the
entry about Assembly Hall, which concerns SubjectResolutionService.bindCardSubjects, and from the entry about Ancestral
Anger, which concerns the name comparison in matchesGraveyardCountFilter while a spell resolves.

The likely fix is in the CardSharesNameWithTriggeringSpellPredicate case of bindTriggeringSpellName: when the triggering
spell isn't face down and its card has all card names, bind the predicate to one that matches every card with a name.

The failing test is AvenShrineTest, "Casting a spell with all card names counts every card in all graveyards". It has
not been run yet; the defect was found by reading the code.

---

## 567. Domain power and toughness, such as Aven Trailblazer's, ignore the basic land types of permanents that are lands only because of an effect

**Found:** 2026-12-23, card review of CON 4 (Aven Trailblazer).

Aven Trailblazer (CON 4) says "Domain — Aven Trailblazer's toughness is equal to the number of basic land types among
lands you control." Ashaya, Soul of the Wild (ZNR 179) says "Nontoken creatures you control are Forest lands in addition
to their other types." Type-changing effects are applied in layer 4 (CR 613.1d), before characteristic-defining
abilities set power and toughness in layer 7a (CR 613.4a), so the creatures Ashaya affects are lands with the basic land
type Forest when the toughness is determined. With Ashaya and a Plains under the same player's control, Aven
Trailblazer's toughness must be 2.

The engine makes it 1. SetPowerToughnessToAmountSelfEffectHandler evaluates the amount while the creature's static bonus
is being assembled, so GameQueryService.isStaticEvaluationActive is true. In that case
AmountEvaluationService.countBasicLandTypesAmongControlledLands decides whether a permanent is a land with
permanent.getCard().hasType(CardType.LAND), which reads only the printed card types. Every creature that became a land
in layer 4 is skipped before its land types are looked at. The land types themselves are read from the layered state, so
a printed land whose type was changed is counted correctly. Outside static evaluation the method calls
GameQueryService.isLand and is correct, so domain spells are not affected. Other cards whose static abilities use
BasicLandTypesAmongControlledLands go through the same branch.

The likely fix is to read the land card type from the layer 4 state during static evaluation, through
LayerSystemService.activeStateFor, and to use the printed type only when no layered state is available.
GameQueryService.basicLandTypesForStaticEvaluation needs a similar change, because for the permanent whose own bonus is
being assembled it returns only the printed land types. Without it, a domain creature that is itself a Forest would
still not count its own type. This is related to the entry about Ancient Ooze, which has the same kind of printed type
check in a different method.

The failing test is in AvenTrailblazerTest: "Counts the Forest type of creatures that an effect has made Forest lands".
It was not run during the review; the defect was confirmed by reading the code.

---

## 568. Aven Warhawk and seven other creatures with amplify check only their printed creature types instead of the types they have as they enter

**Found:** 2026-12-23, card review of LGN 4 (Aven Warhawk).

Aven Warhawk (LGN 4) has amplify 1. Amplify lets its controller reveal any number of cards from their hand "that share a
creature type with it" (CR 702.38a). The reminder text names Bird and Soldier only because those are its printed types.
How the replacement effect applies is determined from the characteristics the permanent would have on the battlefield,
including continuous effects that already exist and would apply to it (CR 614.12). If its controller has Conspiracy with
Goblin chosen, Aven Warhawk enters as a Goblin and every creature card in that player's hand is a Goblin too, so a
Beacon of Destiny in hand can be revealed for a +1/+1 counter.

The engine offers no reveal in that case. The AvenWarhawk constructor passes AmplifyEffect a CardAnyOfPredicate of
CardSubtypePredicate for BIRD and SOLDIER. BattlefieldPlacementService.beginAmplifyChoice evaluates that filter on the
cards in hand, which are now Goblins and match neither type, so the creature enters without counters. An effect that
adds a type, such as Xenograft, goes wrong in the same way for cards that share only the added type.

DaruStinger, CanopyCrawler, EmbalmedBrawler, FeralThrowback, GhastlyRemains, GloweringRogon and ZombieBrute also pass a
fixed CardSubtypePredicate and have the same fault. KilnmouthDragon uses CardSharesCreatureTypeWithSourcePredicate,
which beginAmplifyChoice already evaluates against the entering permanent.

The likely fix is to use CardSharesCreatureTypeWithSourcePredicate in all eight cards. Arsenal Thresher also uses
AmplifyEffect, but its text asks for artifact cards, so its filter must stay.

The failing test is AvenWarhawkTest, "Amplify reveals cards sharing the creature types it has as it enters". It was not
run during the review; the defect was confirmed by reading the code.

---

## 569. An Aven Wind Guide token doesn't give flying and vigilance to itself

**Found:** 2026-12-23, card review of AKH 195 (Aven Wind Guide).

Aven Wind Guide (AKH 195) reads "Creature tokens you control have flying and vigilance." The wording is not "other
creature tokens", so the ability also applies to the Wind Guide while it is itself a creature token, most commonly after
its embalm ability creates a token copy of it. The token's printed flying and vigilance usually hide this. It shows when
an older effect removes one of them: with Gravity Sphere ("All creatures lose flying") already on the battlefield when
the embalmed token enters, the token loses its printed flying and then regains flying from its own ability, because
within a layer an effect with a later timestamp applies after one with an earlier timestamp (CR 613.7), and a static
ability's effect normally has its object's timestamp (CR 613.7a).

The AvenWindGuide constructor registers the grant as a GrantKeywordEffect with the subject
Subjects.otherCreaturesYouControl() and a PermanentIsTokenPredicate filter. That subject excludes the source, so
GrantKeywordSelfEffectHandler.apply finds that the grant doesn't name the source and adds nothing. The embalmed token
stays without flying.

The likely fix is to use Subjects.creaturesYouControl() with the same token filter. GrantKeywordSelfEffectHandler
already evaluates the subject and filter against the source, so no engine change should be needed, and a nontoken Wind
Guide is still left out by the filter. This is the same kind of mistake as the "Vehicles you control have" entry for
Aeronaut Admiral, but on another card. TheBrokenSky and InsidiousRoots also combine Subjects.otherCreaturesYouControl()
with the token filter and should be checked against their wording at the same time.

The failing test is AvenWindGuideTest, "Embalmed Wind Guide grants flying to itself after an older effect removed
flying". It was not run during the review.

---

## 571. A queued "skip your next untap step" is used up by an untap step that Stasis or Sands of Time already skips.

**Found:** 2026-12-23, card review of WTH 35 (Avizoa).

Avizoa's ability says "You skip your next untap step." Its official ruling says you skip the next untap step that you
are not skipping for any other reason, and that the skips save up until you skip as many as required. CR 614.10a
likewise says that anything scheduled for the next occurrence of something waits for the first occurrence that isn't
skipped. If Stasis ("Players skip their untap steps") is already skipping the untap step, Avizoa's skip must therefore
wait for a later one.

The engine uses the queued skip up first. TurnProgressionService.advanceTurn calls gameData.applySkipNext(nextActive,
SkipKind.UNTAP_STEP) after checking only the extra-turn skip flag. It asks UntapStepService.playersSkipUntapStepApplies,
which finds Stasis, Sands of Time and The Eon Fog, only later, once the floating skip has ended. When Stasis then
leaves, the player untaps normally on their next turn although Avizoa's skip was never satisfied.
beginAdditionalBeginningPhase and beginRunedTerrorBeginningPhase use the same order.
processAdditionalBeginningPhaseUntap already checks the static skip first and leaves the queued skip waiting. Other
users of SkipNextEffect with SkipKind.UNTAP_STEP, such as Yosei, the Morning Star and Brine Elemental, go through the
same code.

The likely fix is to check playersSkipUntapStepApplies before applySkipNext in those three methods, and to use the
queued skip only when no static ability already skips the step. In advanceTurn the check reads gameData.activePlayerId,
so it has to run after the new active player is set, or take the player as a parameter.

The failing test is AvizoaTest, "The skip waits for an untap step that Stasis isn't already skipping".

---

## 572. Awaken the Sleeper and other effects that destroy all Equipment attached to a creature leave an artifact that became an Equipment through an effect, such as Bludgeon Brawl's

**Found:** 2026-12-23, card review of ONE 119 (Awaken the Sleeper).

Awaken the Sleeper (ONE 119) says "If it's equipped, you may destroy all Equipment attached to that creature." Effects
that change an object's subtype apply in layer 4 (CR 613.1d), so a noncreature artifact that Bludgeon Brawl makes an
Equipment is an Equipment, and the creature it is attached to is the equipped creature (CR 301.5a). Accepting the choice
must destroy that artifact.

The engine offers the choice, because PermanentIsEquippedPredicate goes through GameQueryService.isEquipped, which uses
hasEffectiveSubtype. Accepting it then destroys nothing. DestroyAttachmentsOnTargetCreatureEffectHandler.resolve decides
whether an attached permanent is an Equipment with p.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT), which
reads only the subtypes on the card and misses a granted Equipment subtype. The same handler serves Turn to Slag, Strip
Bare, Corrosive Ooze and the other cards that use DestroyAttachmentsOnTargetCreatureEffect, so they miss such an
Equipment as well while it is attached. This is separate from the entries about modified creatures, Animal Friend and
Armed and Armored, which have the same kind of printed-subtype check in other classes.

The likely fix is to inject GameQueryService into the handler and test attached permanents with
hasEffectiveSubtype(gameData, p, CardSubtype.EQUIPMENT), and the same for the Aura subtype.

The failing test is AwakenTheSleeperTest, "Destroys an attached artifact that Bludgeon Brawl made an Equipment". It was
not run during the review; the defect was confirmed by reading the code.

---

## 574. Awakener Druid's animation adds green to the Forest's existing colors instead of replacing them

**Found:** 2026-12-23, card review of M10 167 (Awakener Druid).

Awakener Druid (M10 167, M11 163) says that target Forest becomes a 4/5 green Treefolk creature for as long as Awakener
Druid remains on the battlefield. If an effect gives an object a new color, the new color replaces all previous colors
the object had, unless the effect says the object became that color in addition to its other colors (CR 105.3). "It's
still a land" keeps the Forest's types, not its colors. A Forest that Thoughtlace has made blue must therefore be only
green while the Druid's effect applies, and blue again once the Druid leaves.

The engine makes it both blue and green. AnimationSupport.animateWhileSource adds the color as new
GrantColorEffect(effect.animatedColor(), Subjects.target()), and that constructor leaves overriding false.
LayerSystemService then sees that the floating effect is not color setting and calls CharacteristicState.addColor
instead of overrideColors. The other animation durations go through AnimationSupport.addAnimationFloatingEffects, whose
addAnimationColorFloatingEffect helper passes overriding as true, so they replace the colors correctly. An ordinary
colorless Forest hides the difference.

The likely fix is to create the color grant in animateWhileSource with overriding set to true, or to have that method
use addAnimationFloatingEffects with Duration.WHILE_SOURCE_ON_BATTLEFIELD instead of building its own list of floating
effects.

The failing test is AwakenerDruidTest, "A blue Forest becomes only green while animated and is blue again after the
Druid leaves". It was not run during the review; the defect was confirmed by reading the code.

---

## 576. Awakened Awareness's conditional base power and toughness 1/1 is overridden by earlier setters and by the enchanted creature's own characteristic-defining ability

**Found:** 2026-12-23, card review of NEO 47 (Awakened Awareness).

Awakened Awareness (NEO 47) says "As long as enchanted permanent is a creature, it has base power and toughness 1/1."
This sets power and toughness in layer 7b (CR 613.4b), after characteristic-defining abilities have applied in layer 7a
(CR 613.4a). Within layer 7b, effects apply in timestamp order (CR 613.7), and an Aura gets a new timestamp when it
becomes attached (CR 613.7e). Its ruling of 2022-02-18 says that it overwrites any previous effects that set the
creature's power and toughness to specific numbers. A Fountain of Youth that Tezzeret, Betrayer of Flesh made a 4/4
creature must therefore have base 1/1 once the Aura is attached to it, and an enchanted Maro must be 1/1 whatever its
controller's hand size is.

The engine leaves the artifact at base 4/4 and Maro at its hand size. The card wraps its SetBasePowerToughnessEffect in
an EnchantedPermanentConditionalEffect. LayerSystemService.admitsConditionalWrapper admits that wrapper only in layer 6,
and only when a branch is a "loses all abilities" effect, so LayerSystemService.applyLayer7b gets no entry for the Aura.
The 1/1 is only written to the accumulator by EnchantedPermanentConditionalEffectHandler while GameQueryService
assembles the static bonus. In the same assembly, SetPowerToughnessToAmountSelfEffectHandler then writes the creature's
own layer 7a value over it, and the layer 7b result from the board is merged last and replaces it regardless of
timestamps. The 1/1 therefore survives only when nothing else sets the creature's power and toughness.

The likely fix is to admit EnchantedPermanentConditionalEffect in layer 7b when one of its branches is a
SetBasePowerToughnessEffect, and to add a case for it in applyLayer7b that judges the filter on the attached permanent
against the layered states computed so far and adds the matching branch's values at the Aura's timestamp. This has the
same root as the entries about Aerial Modification's creature type (layer 4) and Armament of Nyx's double strike (layer
6), but their fixes admit the wrapper only in those layers and would not correct layer 7b.

The failing tests are AwakenedAwarenessTest, "Overwrites an earlier effect that set the enchanted creature's base power
and toughness" and "Overwrites power and toughness set by the enchanted creature's characteristic-defining ability".
They were not run during the review; the defect was confirmed by reading the code.

---

## 579. Radiant Swan (Awestruck Cygnet) loses its name and base power and toughness 4/4 when it loses all abilities

**Found:** 2026-12-23, card review of YBLB 1 (Awestruck Cygnet).

Awestruck Cygnet (YBLB 1) says "As long as this card's intensity is 3 or more, it has base power and toughness 4/4, has
flying and vigilance, and is named Radiant Swan." This is one static ability with parts in several layers. Setting the
name is a text-changing effect (CR 612.8) and applies in layer 3 (CR 613.1c), the keywords apply in layer 6 (CR 613.1f),
and the base power and toughness apply in layer 7b (CR 613.4b). An effect that starts to apply in one layer keeps
applying to the same objects in later layers even if the ability generating it is removed during the process (CR 613.6).
If Merfolk Trickster makes a Radiant Swan lose all abilities, the name has already been set in layer 3, so the creature
stays a 4/4 named Radiant Swan and loses only flying and vigilance.

From reading the code, the engine makes it a 2/1 named Awestruck Cygnet. The AwestruckCygnet constructor writes the
ability as three separate ConditionalEffects, and nothing records that they are one ability.
LayerSystemService.admitsConditionalWrapper doesn't admit a conditional SetNameEffect to layer 3, and it admits a
conditional SetBasePowerToughnessEffect to layer 7b only when that effect names a layer 4 part of the same ability or
depends on an unlocked Room door. Both parts are therefore left to the loop over the target's own static effects in
GameQueryService's static bonus computation, which skips every effect that isn't layer-managed once the permanent's
state says it loses all abilities. The name is wrongly removed as well, although layer 3 comes before the ability
removal in layer 6.

The likely fix is to admit a conditional SetNameEffect to layer 3 when its condition reads only fingerprinted state,
which SourceIntensityThreshold does, and to keep the legacy loop from applying it a second time. The same-ability link
of SetBasePowerToughnessEffect, now limited to a layer 4 part, should be extended to a layer 3 part whose contribution
is recorded, and the card should use it. The keyword grant needs the same link so that it survives an ability removal
with an earlier timestamp. That half resembles entry 522, which concerns a layer 4 part and keyword grants only and
wouldn't correct the name or the base power and toughness here.

The failing test is AwestruckCygnetTest, "Radiant Swan keeps its name and base 4/4 but not its keywords when it loses
all abilities". It was written from reading the code and has not been run yet.

---

## 580. Mana abilities that add a choice or combination of listed colors, such as Axebane Guardian's, count as no mana when the engine works out what a player could still pay

**Found:** 2026-12-23, card review of RTR 115 (Axebane Guardian).

Axebane Guardian (RTR 115) says "{T}: Add X mana in any combination of colors, where X is the number of creatures you
control with defender." A player may activate a mana ability whenever a rule or effect asks for a mana payment, even in
the middle of resolving an ability (CR 605.3a). When Flameblast Dragon attacks and its ability asks its controller to
pay {X}{R}, an untapped Guardian beside two Gatecreeper Vines can add three red mana, so X = 2 must be possible.

The engine counts nothing for the Guardian. ResolutionCostPaymentService.mostXPayable reads the mana still available
from PotentialManaService.buildManaWindowPoolForSpecialAction, which describes each mana ability through manaOptionsFor.
That method has no case for AwardManaOfColorsEffect, and the effect keeps the neutral defaults of ManaProducingEffect
(no estimated color, no mutually exclusive colors, not all colors), so it matches no branch and yields an empty option.

This is a different cause from the uncounted dynamic amounts described for Arbor Adherent in entry 375.
AwardManaOfColorsEffect is skipped whatever its amount is, so evaluating dynamic amounts in estimateManaAmount would not
fix it. Abilities with a fixed amount are affected too, for example the "Add {B} or {G}" of Haunted Mire, whenever no
land-mana replacement changes the land's mana. The same pools are used for other payment questions and for deciding what
is shown as payable.

The likely fix is to give manaOptionsFor a branch for AwardManaOfColorsEffect that evaluates its amount with
AmountEvaluationService and AmountContext.forManaAbility, and offers the listed colors. For an amount above one, each
mana's color is chosen separately, so the pool must allow mixed colors as well as all of one color, while the total
still counts as a single activation.

The failing test is in AxebaneGuardianTest: "A payment of {X}{R} counts the mana the Guardian could still add". It has
not been run yet; the defect was found by reading the code.

---

## 581. An ability that adds mana of any type a permanent produced sees only the last color chosen when that permanent produced a combination of colors

**Found:** 2026-12-23, card review of RTR 115 (Axebane Guardian).

Kinnan, Bonder Prodigy (IKO 192) says "Whenever you tap a nonland permanent for mana, add one mana of any type that
permanent produced." Axebane Guardian (RTR 115) can add mana in any combination of colors. When it is tapped for one
green and one blue mana, Kinnan's controller must be able to choose either green or blue for the additional mana. An
ability that triggers when a permanent is tapped for mana triggers when the mana ability resolves and produces mana (CR
106.12a), and that ability produced both types.

The engine adds one mana of the color picked last, without a choice. TapTriggers.collect holds Kinnan's ability until
the Guardian's color choices are made. ManaColorChoiceContinuation.addChosenMana asks for each color in turn in its
fixedColorOptions branch, but calls ManaChoiceSupport.resolveProducedManaTriggers only after the final pick and passes
only that pick's color. That method then sets the held ability's produced colors to a set of that single color, so
AddManaOfTypeProducedByTappedPermanentEffectHandler takes its one-color path. The earlier picks are not recorded
anywhere the trigger can read. Its several-color path, which does ask the player, is never reached for these abilities.

Other abilities that read the produced types through the same held entry are affected in the same way, as is any
permanent whose mana ability uses AwardManaOfColorsEffect with more than one mana.

The likely fix is to carry the colors already produced in ChoiceContext.ManaColorChoice from one pick to the next, and
to have resolveProducedManaTriggers and TapTriggers.putResolvedProducedManaTrigger take the whole set of colors instead
of a single one.

The failing test is in AxebaneGuardianTest: "Kinnan's additional mana can be of any type among the combination the
Guardian produced". It has not been run yet; the defect was found by reading the code.

---

## 584. Setting or exchanging life totals ignores Flames of the Blood Hand's replacement of life gain with no life

**Found:** 2026-12-23, card review of XLN 3 (Axis of Mortality).

Flames of the Blood Hand (BOK 101) says "If that player or that planeswalker's controller would gain life this turn,
that player gains no life instead." This is a replacement effect (CR 614.1a), not a prohibition on gaining life. When an
effect sets a life total, the player gains or loses the necessary amount of life (CR 119.5). When life totals are
exchanged, each player gains or loses the necessary amount and replacement effects may modify those gains and losses (CR
701.12c). If Axis of Mortality (XLN 3) exchanges the totals of a player at 11 life affected by Flames and a player at 20
life, the exchange happens: the first player gains nothing and stays at 11, and the second loses 9 life and goes to 11.

The engine raises the affected player to 20. LifeSupport.applyGainLife checks for the floating
TargetPlayerCantGainLifeThisTurnEffect, but LifeSupport.applySetLifeTotal never does.
ExchangeTargetPlayersLifeTotalsEffectHandler changes both totals through applySetLifeTotal, as do the other
life-exchange handlers, SetLifeTotalEffectHandler, DoubleControllerLifeEffectHandler and
RedistributePlayerLifeTotalsSupport, so they share the defect. GameQueryService.canPlayerGainLife correctly stays true
for that player, because the gain is replaced and not forbidden, so it doesn't stop the gain either.

The likely fix is to apply this replacement in the gain branch of applySetLifeTotal, leaving that player's total
unchanged while the rest of the exchange continues. LifeSupport.lifeLossOfSettingLifeTotal, which predicts the losses of
such a change, should take it into account too. The effect must not be added to canPlayerGainLife, since that would
wrongly stop the whole exchange. Entry 202 concerns the order of the replacements that applySetLifeTotal does apply.
Routing the gain through ReplacementOrderService for that entry fixes this defect only if the Flames replacement is
included.

The failing test is AxisOfMortalityTest, "A player whose life gain is replaced with nothing gains no life while the
other player still loses life". It was not run during the review; the defect was confirmed by reading the code.

---

## 585. A modal triggered ability offers a mode with several targets even when one of those targets can't be chosen, such as Ayula, Queen Among Bears's fight mode with no opposing creature

**Found:** 2026-12-23, card review of MH1 155 (Ayula, Queen Among Bears).

Ayula, Queen Among Bears (MH1 155) says "Whenever another Bear you control enters, choose one — Put two +1/+1 counters
on target Bear; or target Bear you control fights target creature you don't control." Under CR 603.3c and CR 700.2b, a
mode of a triggered ability that would be illegal because no legal targets can be chosen can't be chosen. If the
opponent controls no creature, only the counters mode may be offered.

The engine offers and accepts the fight mode anyway. A mode with one filter per target keeps them in
ChooseOneOption.targetFilters and has a null targetFilter. TriggeredAbilityQueueService.hasLegalTriggeredModeTarget and
TriggerTargetCollector.hasLegalModeTargets, which PlayerInputService.beginTriggeredModalChoice and
TriggeredModalChoiceContinuation.validate use, read only targetFilter. With no filter, and with FightTargetsEffect
declaring any player or permanent as its target, both checks find a target and call the mode legal. After the mode is
chosen, ETBTokenTargetService.processNextETBTokenMultiTargetTrigger does apply the filters, finds that the second target
group can't be filled and removes the ability, so its controller gets neither mode. Any other modal triggered ability
with a mode built from a targetFilters list goes through the same checks.

The likely fix is to have both methods check each filter of targetFilters when the mode has that list, and to treat the
mode as illegal if any required target group has no legal target. Sharing the group check that ETBTokenTargetService
already uses in laterRequiredGroupWithoutTargets would keep the mode choice and the target choice consistent.

The failing test is AyulaQueenAmongBearsTest, "The fight mode can't be chosen when the opponent controls no creature".
It was not run during the review; the defect was confirmed by reading the code.

---

## 586. Azlask, the Swelling Scourge doesn't give indestructible and annihilator 1 to noncreature Scions and Spawns

**Found:** 2026-12-23, card review of M3C 5 (Azlask, the Swelling Scourge).

Azlask, the Swelling Scourge (M3C 5) says "Scions and Spawns you control gain indestructible and annihilator 1 until end
of turn." Unlike the sentence before it, this one doesn't say "creatures". CR 109.2 says that a description using a
subtype without the word "card" means a permanent of that subtype on the battlefield, and CR 308.2 gives kindreds the
same subtypes as creatures. Firdoch Core (ECL 255) is a Kindred Artifact with changeling, which makes it every creature
type (CR 702.73a), so it gains both abilities even while it isn't a creature. The set of affected objects is fixed when
the effect begins (CR 611.2c), so if Firdoch Core's own ability makes it a creature later that turn, it must be
indestructible and its annihilator must trigger when it attacks.

The AzlaskTheSwellingScourge constructor registers both grants, a GrantKeywordEffect and a GrantEffectToTargetEffect,
with Subjects.creaturesYouControl() narrowed by the Scion or Spawn filter. That subject requires a creature, so
GrantKeywordEffectHandler.resolveSet and GrantEffectToTargetEffectHandler.resolve both skip a noncreature Scion or
Spawn. This is the same kind of mistake as the Along the Crooked Way entry, but in a different card class.

The likely fix is to use Subjects.permanentsYouControl() with the same Scion or Spawn filter for both grants in the
AzlaskTheSwellingScourge constructor. The +X/+X boost must keep Subjects.creaturesYouControl(). Both handlers already
accept any set of permanents, so no engine change should be needed.

The failing test is in AzlaskTheSwellingScourgeTest: "A noncreature Scion and Spawn gains indestructible and annihilator
1, which it keeps when it becomes a creature". It was not run during the review; the defect was confirmed by reading the
code.

---

## 587. A "during that player's next turn" effect ends at the cleanup step's reset instead of lasting the whole turn, so an opponent restricted by Azor, the Lawbringer can cast instants in that cleanup step

**Found:** 2026-12-23, card review of RIX 154 (Azor, the Lawbringer).

Azor, the Lawbringer (RIX 154) says "When Azor enters, each opponent can't cast instant or sorcery spells during that
player's next turn." A continuous effect lasts as long as the ability that created it states (CR 611.2a), here that
player's whole next turn. The cleanup step ends only "until end of turn" and "this turn" effects (CR 514.2), and "during
that player's next turn" is neither. When a triggered ability is waiting during the cleanup step, players get priority
and may cast spells (CR 514.3a). It is still that player's turn, so the opponent still can't cast instants.

The engine lets the opponent cast them. Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN is defined with
Duration.End.END_OF_TURN, and DurationClock.endsAtCleanup ends every such effect on TurnEvent.Cleanup, which
TurnCleanupService publishes during the cleanup resets. After a discard to maximum hand size,
CardChoiceHandlerService.finishDiscardChoice applies those resets before players get priority for the discard trigger.
By then GameData.restrictionsOnPlayer no longer holds Azor's restriction, and GameQueryService.restrictedSpellTypes
finds nothing to stop an instant.

Sphinx's Decree uses the same duration and has the same problem. Duration.DURING_YOUR_NEXT_TURN, used by Galvanic
Relay's permission to play the exiled card, also ends with END_OF_TURN and should be checked at the same time. This is
separate from entry 57, the missing additional cleanup step: adding that step would not bring back a restriction that
the first cleanup step's reset has already ended.

The likely fix is to end DURING_AFFECTED_PLAYERS_NEXT_TURN as the following turn begins, with Duration.End.NEXT_TURN.
The existing THROUGH_AFFECTED_PLAYERS_NEXT_TURN already combines that start and end for effects that control a player,
so the two constants could become one. The combat requirements that share the duration would not change in practice,
because no combat follows the cleanup step.

The failing test is in AzorTheLawbringerTest: "The restriction still applies when players get priority in the cleanup
step of the opponent's next turn". It has not been run yet; the defect was found by reading the code.

---

## 588. Azor's Elocutors loses only one filibuster counter when several sources deal damage to its controller at the same time

**Found:** 2026-12-23, card review of RTR 210 (Azor's Elocutors).

Azor's Elocutors (RTR 210) says "Whenever a source deals damage to you, remove a filibuster counter from this creature."
The official ruling of 2012-10-01 says that the ability removes one filibuster counter per source, and that two
attacking creatures dealing damage to you at the same time remove two counters. All combat damage is dealt
simultaneously (CR 510.2), but an ability can trigger repeatedly if one event contains multiple occurrences (CR 603.2c),
and each source dealing damage is an occurrence here.

The engine triggers the ability once. The card class registers it with Triggers.youAreDealtDamage(), which is the
trigger for "whenever you're dealt damage". The last part of the combat damage processing in CombatDamageTriggers adds
up the damage of all sources and calls DamageTriggers.checkControllerDealtDamageTriggers once with the total. That is
right for cards such as Darien, King of Kjeldor, but not for this wording. Noncombat damage that several sources deal at
once has the same problem: DamageTriggers.toPlayer collects this trigger only on the DamageDealtEvent.Part.RECIPIENT
event, which carries the total, and not on each Part.SOURCE event.

The likely fix is to register the ability with TriggerOptions.EACH_SOURCE and to make the engine read that multiplicity
for this trigger. At the moment DamageTriggers.putPlayerDamageAbilities calls requireNothingToJudge, which throws for
any multiplicity other than EACH, so changing the card class alone is not enough. Abilities with EACH_SOURCE should be
collected once for each source, in the per-source loop of the combat damage processing and on the WHOLE and SOURCE parts
in toPlayer, and be skipped when the total is reported. The Javadoc of checkControllerDealtDamageTriggers and the
agent-docs entries for this trigger still say it fires once per damage source and should be corrected too.

The failing test is AzorsElocutorsTest, "Two attackers dealing combat damage at the same time remove two counters". It
was not run during the review; the defect was confirmed by reading the code.

---

## 589. A creature put onto the battlefield with ninjutsu is still attacking when the planeswalker or battle it would attack has left the battlefield

**Found:** 2026-12-23, card review of MH1 79 (Azra Smokeshaper).

Azra Smokeshaper (MH1 79) has ninjutsu. CR 702.49c says the creature enters attacking the same player, planeswalker or
battle as the creature that was returned to its owner's hand. CR 508.4a says that if a creature would be put onto the
battlefield attacking a planeswalker or battle that is no longer on the battlefield, is no longer a planeswalker or
battle, or is no longer controlled or protected by a defending player, the creature is put onto the battlefield but is
never considered an attacking creature. So if the attacked planeswalker is destroyed in response to the ninjutsu
ability, Azra must enter tapped and not attacking.

AbilityActivationPipeline.returnNinjutsuAttacker records the id of what the returned creature was attacking, and that id
travels on the NinjutsuEffect. NinjutsuEffectHandler.resolve then always calls enterAttacking(true) and setAttackTarget
with that id, without checking that it still names a legal object to attack. The creature is therefore an attacking
creature with the id of a missing permanent as its attack target, and anything that counts, targets or affects attacking
creatures wrongly includes it. LibraryNinjutsuEffectHandler also calls enterAttacking(true) unconditionally and should
be checked, as should the copy path that starts in CloneService.prepareNinjutsuCloneReplacementEffect.

This is separate from entry 457, where an effect that doesn't say what the creature attacks must fall back to the
defending player. Ninjutsu specifies what is attacked, so the creature must not attack at all, and the code is in a
different class.

The likely fix is to check, as the ability resolves, that the recorded id is still a player in the game, a planeswalker
controlled by a defending player or a battle protected by one, and to mark the creature as attacking only then. It still
enters tapped in either case.

The failing test is in AzraSmokeshaperTest: "Azra enters tapped but not attacking if the attacked planeswalker left
before ninjutsu resolved". It has not been run yet.

---

## 590. Ninjutsu still puts its card onto the battlefield after the card left the hand and returned to it before the ability resolved

**Found:** 2026-12-23, card review of MH1 79 (Azra Smokeshaper).

Azra Smokeshaper (MH1 79) has ninjutsu, which puts "this card" onto the battlefield from its owner's hand. An object
that moves from one zone to another becomes a new object with no relation to its previous existence (CR 400.7), and the
card's official ruling (2019-06-14) says that if the Ninja leaves the hand before the ability resolves, it won't enter
the battlefield at all. So if its owner responds with Brainstorm, puts Azra on top of the library and draws it again
with a second Brainstorm, the ninjutsu ability must do nothing.

The engine puts it onto the battlefield anyway. NinjutsuEffectHandler.resolve only checks that the card can be removed
from the controller's hand, which succeeds for the redrawn card. GameData.addCardToHand does count every entry into the
hand in handEntryVersions, but AbilityStackEntryFactory.handEntry returns early for a ninjutsu ability and never records
that version on the stack entry. It records it only for abilities whose source stays in hand.

The likely fix is to call setSourceHandEntryVersion for ninjutsu entries in AbilityStackEntryFactory.handEntry, and to
have NinjutsuEffectHandler do nothing when the card's current hand entry version differs from the recorded one. Every
card with ninjutsu is affected.

The failing test is in AzraSmokeshaperTest: "Ninjutsu doesn't put Azra onto the battlefield if it left the hand and was
drawn again in response". It has not been run yet.

---

## 591. Baboon Spirit doesn't create a Spirit token when another nontoken noncreature Spirit its controller controls enters

**Found:** 2026-12-23, card review of TLE 89 (Baboon Spirit).

Baboon Spirit (TLE 89, TLE 177) says "Whenever another nontoken Spirit you control enters, create a 1/1 colorless Spirit
creature token with 'This token can't block or be blocked by non-Spirit creatures.'" The trigger doesn't say "Spirit
creature". CR 109.2 says that a description using a subtype without the word "card" means a permanent of that subtype on
the battlefield, and CR 308.2 gives kindreds the same subtypes as creatures. Firdoch Core (ECL 255) is a Kindred
Artifact with changeling, which makes it every creature type (CR 702.73a), so Baboon Spirit should trigger when it
enters even though it isn't a creature.

The BaboonSpirit constructor builds the trigger with Triggers.enters and a PermanentAllOfPredicate of
Triggers.NONTOKEN_CREATURE and PermanentHasSubtypePredicate(CardSubtype.SPIRIT). A Spirit that isn't a creature as it
enters fails the first predicate, so no ability triggers and no token is created. This is the same kind of mistake as
the Aether Charge entry (107), the April O'Neil entry (355) and the Avatar Enthusiasts entry (554), but in a different
card class that needs its own correction.

The likely fix is to replace Triggers.NONTOKEN_CREATURE with Triggers.NONTOKEN in the filter and keep the Spirit subtype
predicate. No engine change should be needed.

The failing test is in BaboonSpiritTest: "Another nontoken noncreature Spirit entering under your control creates a
Spirit token". It was not run during the review; the defect was confirmed by reading the code.

---

## 592. A token copy of a double-faced permanent that exiles itself and returns transformed comes back to the battlefield

**Found:** 2026-12-23, card review of NEO 172 (Azusa's Many Journeys // Likeness of the Seeker).

Chapter III of Azusa's Many Journeys (NEO 172) says "Exile this Saga, then return it to the battlefield transformed
under your control." A token that is a copy of a double-faced permanent is itself a double-faced token (CR 707.8a), but
a token that has left the battlefield can't come back onto the battlefield (CR 111.8). A token copy of the Saga must
therefore be exiled and cease to exist, and its controller gets no Likeness of the Seeker.

Instead the engine returns the token as Likeness of the Seeker. TokenCopySupport.buildTokenCopyCard gives the token card
a back face, and ExileAndReturnTransformedService.exileAndReturn only checks whether the original card has a back face.
It exiles the token, removes it from exile at once and puts a new permanent made from the token card onto the
battlefield, without ever checking whether the permanent was a token. BattlefieldPlacementService doesn't stop it
either. Every card that uses this service is affected, including the other Sagas whose last chapter returns them
transformed, such as Fable of the Mirror Breaker, and permanents that exile themselves and return on either face.

The likely fix is for ExileAndReturnTransformedService.exileAndReturn to exile a token and then stop, as it already does
for a single-faced card that copies a double-faced one. The check should be made before the permanent leaves and should
also cover a permanent that an effect has made a token. The method's return value should be reviewed at the same time,
because callers read it as "if you do" for the exile.

The failing test is AzusasManyJourneysTest, "Chapter III doesn't return a token copy of the Saga, because an exiled
token can't come back". It has not been run yet.

---

## 595. A bargained Back for Seconds leaves a creature card in the graveyard when it is chosen for the battlefield but can't enter because of Grafdigger's Cage

**Found:** 2026-12-23, card review of WOE 80 (Back for Seconds).

Back for Seconds (WOE 80) returns up to two target creature cards from your graveyard to your hand, and if it was
bargained, you may put one of those cards with mana value 4 or less onto the battlefield instead of putting it into your
hand. Grafdigger's Cage (DKA 149) says creature cards in graveyards can't enter the battlefield. A "can't" effect takes
precedence (CR 101.2), and a player can't choose an illegal or impossible option while a spell resolves (CR 608.2d).
With the Cage on the battlefield the battlefield option is therefore not available, and every target has to go to its
controller's hand.

ReturnTargetCardsFromGraveyardToHandEffectHandler.resolve collects the eligible cards for the bargained choice by the
creature filter and mana value only, and never asks GameQueryService.isCardBlockedFromEnteringFromZone. It begins the
MultiGraveyardChoice with the blocked card in it. When the player chooses that card, GraveyardChoiceHandlerService
removes it from the graveyard and calls GraveyardReturnSupport.putCardOntoBattlefield, which finds it blocked and adds
it back to the graveyard. The card is never put into hand, and because it was removed first, the graveyard-leave
notification is also sent for a card that stayed there. The same happens with other
CardsCantEnterBattlefieldFromZonesEffect sources that cover graveyards, such as Kunoros, Hound of Athreos and Weathered
Runestone.

The likely fix is to leave out of eligibleCards every card for which isCardBlockedFromEnteringFromZone returns true for
Zone.GRAVEYARD. When no eligible card is left, the handler already goes on to return all the targets to hand without
asking.

The failing test is BackForSecondsTest, "With Grafdigger's Cage on the battlefield, a bargained cast returns the
creature card to hand". It was added without being run; the defect was confirmed by reading the code.

---

## 596. Back from the Brink creates no token if the card exiled for its cost leaves exile before the ability resolves

**Found:** 2026-12-23, card review of ISD 44 (Back from the Brink).

Back from the Brink (ISD 44) says "Exile a creature card from your graveyard and pay its mana cost: Create a token
that's a copy of that card." The card is not a target. CR 608.2h says that an effect that needs information from a
specific object uses that object's last known information if it is no longer in the public zone it was expected to be
in. So if an opponent or the controller puts the exiled card into its owner's graveyard in response, for example with
Pull from Eternity, the ability must still create a token that's a copy of the card as it last existed in exile.

The engine creates nothing. The ability uses CreateTokenCopyOfCardEffect.of(Subjects.exiledAsCost(), ...), and
CreateTokenCopyOfCardEffectHandler.copyNamedCards returns without a token when the subject names no card.
SubjectResolutionService.exiledAsCost looks up the recorded card id with GameData.findExiledCard and drops a card that
is no longer in exile. The stack entry already keeps the card in exiledCostCardSnapshot, but this path never reads it.
Osgir, the Reconstructor creates its token copies through the same subject and is affected in the same way.

The likely fix is for CreateTokenCopyOfCardEffectHandler to fall back to the stack entry's exiledCostCardSnapshot when
its subject is CardSubject.ExiledAsCost and the card has left exile. The subject itself should keep naming only cards
still in exile, because effects that move or play the exiled card, such as Coin of Fate and Chitinous Crawler, must not
find it once it has become a new object (CR 400.7).

The failing test is BackFromTheBrinkTest, "The token is created even if the exiled card leaves exile in response". It
was written from reading the code and had not been run when this was reported.

---

## 597. A spell that returns exactly X target cards from a graveyard to the battlefield opens an unanswerable target choice while cards in graveyards can't be targeted

**Found:** 2026-12-23, card review of OTC 18 (Back in Town).

Back in Town (OTC 18) says "Return X target outlaw creature cards from your graveyard to the battlefield." The player
must announce an appropriate object for each target the spell requires (CR 601.2c), and a cast that can't comply with a
step is illegal and is reversed (CR 601.2). With Ground Seal or Silent Gravestone on the battlefield no card in a
graveyard can be targeted, so the spell can be cast only with X = 0. A cast with X of 1 or more must be refused.

The engine accepts the cast when the graveyard has enough matching cards. The X-scaled
ReturnTargetCardsFromGraveyardToBattlefieldEffect check in SpellCastingService.checkTargetLegality counts the matching
cards without asking GameQueryService.canGraveyardCardsBeTargeted. SpellCastingService.handCastGraveyardTargets then
calls GraveyardTargetingService.handleExactNGraveyardSpellTargeting, which reads the graveyard through
targetableGraveyard. That returns null under the restriction, so the method begins a MultiGraveyardChoice with no valid
cards and a minimum of X. GraveyardChoiceHandlerService.handleMultipleCardsChosen rejects an empty answer because
exactly X cards are required, and rejects any card because none is valid. The player can only get out by cancelling the
cast. CastAnnouncer.xTargetCardCap has the same unchecked count, so the step by step cast also offers values of X that
have no legal targets.

Other spells that use the X-scaled form of this effect, such as Return to the Ranks, go through the same code. Entry 136
covers the separate branch for "up to" counts, where the cast is legal with no targets and is silently dropped. Its
proposed fix doesn't touch the X-scaled checks.

The likely fix is to count only targetable cards in the X-scaled check and in xTargetCardCap, treating the count as zero
when canGraveyardCardsBeTargeted returns false. The existing targetableGraveyardCardCount helper with
requireGraveyardTargets, already used for this effect in the SpellCastingService method that begins a graveyard target
choice from a list of effects, does this. Having handleExactNGraveyardSpellTargeting throw when it finds fewer
candidates than targets would protect every caller.

The failing test is BackInTownTest, "Can't be cast with X=1 while cards in graveyards can't be targeted". It was not run
during the review; the defect was confirmed by reading the code.

---

## 598. A creature that lost its abilities can still use its own "can attack as though it didn't have defender" ability

**Found:** 2026-12-23, card review of SNC 35 (Backstreet Bruiser).

Backstreet Bruiser (SNC 35) says "As long as there are two or more counters among creatures you control, this creature
can attack as though it didn't have defender." Deep Freeze (DOM 50) says the enchanted creature has defender and loses
all other abilities. Abilities are added and removed in layer 6 (CR 613.1f), so an enchanted Bruiser has defender and no
longer has its attack permission. A creature with defender can't attack (CR 702.3b), however many counters its
controller's creatures have.

The engine still lets it attack. AttackLegalityService.canAttack correctly sees defender, then calls
canAttackDespiteDefender, which calls hasUnconditionalNoDefenderPermission. That method loops over the creature's
printed static effects (creature.getCard().getStaticEffects()) and accepts a NoDefenderAttackPermissionEffect, bare or
inside a ConditionalEffect, without checking whether the creature lost its abilities. The loop over other permanents'
global grants later in the same method does check this with GameQueryService.hasLostPrintedAbilities, and
canAttackAsThoughHaste in the same class checks hasLostAllAbilities. The targeted overload of canAttackDespiteDefender
reads the printed static effects without the check as well.

The cause is shared by other creatures that carry their own CanAttackAsThoughNoDefenderEffect as a static ability.

The likely fix is to skip the creature's own printed static effects in hasUnconditionalNoDefenderPermission, and in the
targeted canAttackDespiteDefender overload, when GameQueryService.hasLostPrintedAbilities is true for it. Permissions
given by Auras, other permanents and resolved abilities are read separately and should stay as they are.

The failing test is in BackstreetBruiserTest: "Cannot attack when it has defender from Deep Freeze but lost its own
attack permission". It was not run during the review.

---

## 599. "Whenever enchanted creature deals damage to you" doesn't trigger when the creature dies in the same combat damage step in which it deals the damage, such as with Backfire

**Found:** 2026-12-23, card review of 4ED 62 (Backfire).

Backfire (4ED 62, LEG 47) says "Whenever enchanted creature deals damage to you, this Aura deals that much damage to
that creature's controller." An ability triggers when a game event matches its trigger event (CR 603.2), and objects
that exist immediately after the event are checked to see whether it matched (CR 603.10). All combat damage is dealt
simultaneously (CR 510.2), and state-based actions are only checked afterwards, when a player would get priority (CR
704.3). An enchanted trampling attacker that deals damage to Backfire's controller and is dealt lethal damage by its
blocker is therefore still on the battlefield and enchanted when the damage is dealt, so Backfire must trigger.

Instead nothing triggers. CombatDamageService.finishCombatDamageStep emits the AFTER_STATE_BASED_ACTIONS stage of
CombatDamageStepEvent after performStateBasedActions, and CombatDamageTriggers.putAfterStateBasedActions calls
DamageTriggers.checkEnchantedCreatureDealtDamageToControllerReflectTriggers in that stage. That method looks up the
creature with GameQueryService.findPermanentById and returns when it is no longer on the battlefield. It also reads only
the Auras still on the damaged player's battlefield that are attached to the creature, and Backfire has already gone to
the graveyard. The abilities snapshot taken in the DEALT stage doesn't help, because neither permanent is ever asked.

DamageTriggers.checkDamageDealtToControllerTriggers, called right before it, has the same early return for a damage
source that has left. Abilities with Triggers.creatureDealsCombatDamageToYou() or Triggers.permanentDealsDamageToYou()
therefore also miss a creature that dies as it deals its combat damage. This is separate from the entry about a watcher
that dies in the same combat damage step, where the damaging creature is found and only the watcher is missing.

The likely fix is to collect these abilities in the DEALT stage, as CombatDamageTriggers.dealt already does for
queueEnchantedCreatureDealsDamageTriggers, or to pass the damaging Permanent, its controller and the attachments
recorded in that stage to both methods.

The failing test is BackfireTest, "Reflects trample damage from an enchanted attacker that dies in the same combat
damage step". It was not run during the review; the defect was confirmed by reading the code.

---

## 600. "Whenever enchanted creature deals damage to you" triggers for damage an Equipment deals through the enchanted creature's ability, such as Razor Boomerang's with Backfire

**Found:** 2026-12-23, card review of 4ED 62 (Backfire).

Backfire (4ED 62, LEG 47) triggers only when the enchanted creature deals damage to its controller. The object that
deals damage is the source of that damage (CR 120.1). Razor Boomerang (WWK 129) gives the equipped creature an ability
with which the Boomerang deals 1 damage to any target, and a ruling on it (2010-03-01) says that the source of the
damage is Razor Boomerang, not the equipped creature. If a creature enchanted by Backfire uses that ability on
Backfire's controller, Backfire must not trigger.

The engine triggers it. The stack entry of the ability has the creature as its source permanent and the Equipment as its
damage source card. DamageSupport.finishPlayerDamage detects this with damageComesFromOtherObject and leaves
dealtByCreature and dealingPermanent empty in DamageDealtEvent.ToPlayer, so Auras such as Curiosity correctly don't
trigger. DamageTriggers.toPlayer ignores that for Backfire and calls
checkEnchantedCreatureDealtDamageToControllerReflectTriggers with entry.getSourcePermanentId(), which is the creature.
The method finds Backfire attached to it, and the creature's controller is dealt 1 damage.

The likely fix is to pass the id of the event's dealingPermanent, or null when there is none, instead of
entry.getSourcePermanentId(). The call to checkDamageDealtToControllerTriggers just above it passes the same id, so it
should be corrected in a way that names the Equipment as the source of the damage.

The failing test is BackfireTest, "Does not reflect damage an Equipment deals through the enchanted creature's ability".
It was not run during the review; the defect was confirmed by reading the code.

---

## 603. A split card granted flashback at its mana cost is always charged its first half's mana cost, even when the second half is cast

**Found:** 2026-12-23, card review of 2X2 103 (Backdraft Hellkite).

Backdraft Hellkite (2X2 103) gives each instant and sorcery card in its controller's graveyard flashback until end of
turn, with a flashback cost equal to the card's mana cost. A ruling on the card (2021-03-19) says that if a split card
gains flashback, you pay only the cost of the half you're casting. This fits CR 709.3a, under which only the chosen half
is evaluated to see if it can be cast. Ice from Fire // Ice must therefore cost {1}{U}, and Fire {1}{R}.

The engine charges {1}{R} for either half. SpellCastingService.graveyardFlashbackManaCost takes the whole card from
GameData.castSourceGraveyardCard and passes it to CastingPermissionService.grantedFlashbackManaCost, which returns
GameData.baseManaCostOf(card). For a split card that is the stored cost of the first half. The result becomes the
FLASHBACK alternative cost and replaces the mana cost of the half chosen by applyModeManaCost, so Ice can't be cast with
two blue mana and can be cast with {1}{R}. CastLegality.graveyardSpellFaces does judge each half separately, so the card
is offered as playable for {1}{U} and the cast is then refused.

Every effect that grants flashback at the card's mana cost through GrantAbilityToGraveyardCardsEffect is affected, such
as Past in Flames. The STATIC_FLASHBACK branch of the same method has the same problem, because
findStaticGrantedFlashback and flashbackOption also read the whole card's stored cost.

The likely fix is for graveyardFlashbackManaCost to use the characteristics of the half the cast chooses, from
selectedSplitModeCharacteristics with the announced mode, when the granted flashback cost is the card's mana cost. Fixed
granted costs, free grants and printed flashback costs should stay as they are.

The failing test is BackdraftHellkiteTest, "A split card cast with the granted flashback pays only the mana cost of the
half being cast". It has not been run yet; the defect was found by reading the code.

---

## 604. Backdraft adds up the damage of both spells when the same sorcery card was cast twice in one turn

**Found:** 2026-12-23, card review of LEG 132 (Backdraft).

Backdraft (LEG 132) deals damage equal to half the damage dealt by one of the sorcery spells the chosen player cast this
turn. A card that is cast, goes to the graveyard and is cast again with flashback is a new object each time it changes
zones (CR 400.7), so the two casts are two different sorcery spells. If a player casts Firebolt for 2 damage and then
flashes it back for 2 more, Backdraft must use one of those spells and deal 1 damage.

The engine deals 2. ResolvingEntryChoiceContinuation.apply collects the chosen player's sorceries as card ids and calls
distinct(), so the two casts become a single option and the controller isn't asked to choose.
AmountEvaluationService.damageDealtByTargetPlayerSorceryThisTurn then sums every damage record whose source id is that
card id. DamageRecord.Source stores only the card id for a spell, so the damage of both casts is added together before
it is halved. The same happens when a sorcery card is returned to hand and cast again in the same turn.

The likely fix is to give each cast its own identity, record it on the stack entry, the cast event and the damage
record's source, and have Backdraft's choice and amount use that identity instead of the card id.

The failing test is BackdraftTest, "Counts only one of the two spells when the same sorcery card was cast again with
flashback". It has not been run yet; the defect was confirmed by reading the code.

---

## 605. Backdraft counts no damage from a sorcery that was cast as a copy of a card

**Found:** 2026-12-23, card review of LEG 132 (Backdraft).

Backdraft (LEG 132) uses the damage dealt by a sorcery spell the chosen player cast this turn. When an effect tells a
player to cast a copy of a card, as Mizzix's Mastery does, that copy is really cast and is a spell like any other (CR
707.12). This differs from a copy of a spell put onto the stack, which isn't cast (CR 707.10). If a player casts a copy
of Flame Rift through Mizzix's Mastery and it deals 4 damage to each of two players, Backdraft can use that spell and
must deal 4 damage.

The engine deals 0. The cast copy is recorded in the turn's cast history, so ResolvingEntryChoiceContinuation offers it
as one of the player's sorceries. SpellCastingService.stampExileCast marks its stack entry as both a copy and a cast
copy, but the method in DamageRecords that builds a damage record's source fills spellCopy from StackEntry.isCopy()
alone. AmountEvaluationService.damageDealtByTargetPlayerSorceryThisTurn excludes every record with spellCopy set, so the
cast copy's damage is left out. Entry 338 describes the same missing distinction in ConditionContext, but this is
separate code and fixing that entry doesn't correct it.

The likely fix is to exclude only copies that weren't cast, by passing entry.isCopy() && !entry.isCastCopy() as
spellCopy in DamageRecords after checking the other readers of that field, or by recording the cast copy flag on the
source and reading it in the amount.

The failing test is BackdraftTest, "Counts the damage dealt by a copy of a sorcery card that the chosen player cast". It
has not been run yet; the defect was confirmed by reading the code.

---

## 606. The web client can't answer Backdraft's choice of a sorcery that has already left the stack

**Found:** 2026-12-23, card review of LEG 132 (Backdraft).

Backdraft (LEG 132) uses the damage dealt by one of the sorcery spells the chosen player cast this turn. Its controller
makes that choice while the spell resolves (CR 608.2d), and by then the sorceries have usually resolved and are in a
graveyard or in exile.

When the chosen player cast more than one sorcery, ResolvingEntryChoiceContinuation.apply calls
PlayerInputService.beginPermanentChoice with the card ids of those sorceries.
InteractionPromptProjectionRegistry.projectPermanentChoice sends them as a PERMANENT_PICK prompt that holds only the ids
and the prompt text, with no card data. In the web client, game-choice.service.ts keeps the ids as choosable permanents,
but only permanents on the battlefield, stack entries and player badges can be clicked to answer. The graveyard cards in
side-panel.component.html have no click handler for this choice, and the side prompt shows only its text. The player
sees "Choose the sorcery whose damage to use", has nothing to click and can't decline, so the game can't go on.

The likely fix is to ask this question with an interaction that carries the cards, or as a list of options naming each
sorcery and the damage it dealt, instead of a permanent choice. That would also let two casts of the same card be shown
separately.

There is no failing test, because the harness answers the prompt directly with a card id and so doesn't go through the
client. The defect was confirmed by reading the engine and client code.

---

## 607. Delirium doesn't count a card type that a graveyard card has only because of an effect, such as Grist being a creature card

**Found:** 2026-12-23, card review of EMN 150 (Backwoods Survivalists).

Backwoods Survivalists (EMN 150) gets +1/+1 and has trample as long as there are four or more card types among cards in
your graveyard. Grist, the Hunger Tide (MH2 202) is a 1/1 Insect creature in addition to its other types as long as it
isn't on the battlefield, and its 2021-06-18 rulings say that it is a creature card in the graveyard. With Grist, an
instant and a sorcery in the graveyard there are four card types (planeswalker, creature, instant and sorcery), so
Backwoods Survivalists must be 5/4 with trample.

The engine leaves it a 4/3 without trample. The Delirium condition is evaluated by
ConditionEvaluationService.isDeliriumMet, which collects only card.getType() and card.getAdditionalTypes(). Those are
the types on the card's own type line, so the method ignores BecomeCreatureOutsideBattlefieldEffect, card types granted
to graveyard cards by other permanents and perpetual card types. Every card that uses the Delirium condition is
affected. The methods cardTypesAmongCardsInGraveyardAtLeast and permanentTypesInGraveyardAtLeast in the same class, and
AmountEvaluationService.countCardTypesAmongCardsInGraveyard, collect the types the same way. This is the same kind of
mistake as entries 156, 241, 493 and 560, but in different methods and for a different mechanic, so fixing those doesn't
fix this one.

The likely fix is a shared helper that collects the card types of a graveyard card by testing each CardType with
gameQueryService.cardHasType, passing the game data and the graveyard's owner, and keeps the existing token check. All
of these methods should use it.

The failing test is BackwoodsSurvivalistsTest, "Grist in the graveyard counts as both a planeswalker and a creature card
for delirium". It was not run during the review; the defect was confirmed by reading the code.

---

## 608. A player with Library of Leng is never asked whether to use it when an "each opponent discards" or "each player discards" effect makes them discard, and every chosen card goes on top of their library

**Found:** 2026-12-23, card review of M21 89 (Bad Deal).

Bad Deal (M21 89) makes each opponent discard two cards. Library of Leng says that if an effect causes you to discard a
card, you may put it on top of your library instead of into your graveyard. Its 2004-10-04 ruling says that when a
single effect discards more than one card, the player decides for each card whether to use it. An opponent who controls
Library of Leng must therefore be asked about each chosen card and may let any of them go to the graveyard.

The engine never asks. DiscardEffectHandler.resolveEachPlayer collects the choices through GameData.eachPlayerRummage
with deferDiscards set, and CardChoiceHandlerService.handleDeferredEachPlayerDiscardCardChosen records each pick with
the two-argument SelectedDiscard constructor, which sets applyDiscardToLibraryReplacement to true.
CardChoiceHandlerService.discardCollectedCards passes that value to GraveyardService.discardCard, and discardCardFor
then puts the card on top of the library whenever findDiscardToLibraryReplacementSource finds Library of Leng. The
sibling methods handleDeferredDiscardCardChosen and handleEachPlayerQueueDiscardCardChosen do ask the question for each
pick. Every card whose DiscardEffect names each player or each opponent is affected, as is CaitCageBrawlerEffectHandler,
which uses the same state. This is separate from entry 513, which concerns DiscardHandEffectHandler discarding a whole
hand without a choice of cards.

The likely fix is to ask the DiscardToTopOfLibraryInsteadEffect question in handleDeferredEachPlayerDiscardCardChosen in
the same way as handleDeferredDiscardCardChosen does, and to store the answer in the SelectedDiscard.
GameData.discardCausedByOpponent should also be set for the choosing player before the replacement is looked up, because
findDiscardToLibraryReplacementSource reads it for replacements that only apply to discards caused by an opponent.

The failing test is BadDealTest, "An opponent with Library of Leng may let the discarded card go to their graveyard". It
was not run during the review; the defect was confirmed by reading the code.

---

## 609. The game log names cards that Library of Leng puts unrevealed on top of a library when several players' chosen discards are carried out together

**Found:** 2026-12-23, card review of M21 89 (Bad Deal).

When Bad Deal (M21 89) makes an opponent with Library of Leng discard and the card is put on top of their library, the
card must stay hidden. Library of Leng's 2004-10-04 ruling says that the card goes directly to the library and is not
revealed unless the spell or ability requiring the discard says so, and Bad Deal doesn't. CR 701.9c describes the same
situation, a discarded card put into a hidden zone without being revealed.

CardChoiceHandlerService.discardCollectedCards ignores the result of GraveyardService.discardCard and always appends
GameLog.playerDiscards with the card, so the public log says which card was discarded even though it is now on top of
the library. The path for a single player's discard, CardChoiceHandlerService.discardChosenCard, handles this correctly
by checking whether the card went to the library and then logging only that the player discards a card. Every effect
that discards through discardCollectedCards is affected, including the paths that already ask about Library of Leng for
each card, so correcting the missing question alone would not fix this.

The likely fix is to use the same check in discardCollectedCards: when discardCard reports that the card didn't enter
the graveyard and it is on top of its owner's library, log that the player discards a card without naming it.

The failing test is BadDealTest, "A card Library of Leng puts on top of the library isn't named in the game log". It was
not run during the review; the defect was confirmed by reading the code.

---

## 611. Dual lands keep the mana ability of a basic land type that a text-changing effect replaced

**Found:** 2026-12-23, card review of SUM 282 (Badlands).

Badlands (SUM 282) has only reminder text in its text box. It can tap for {B} or {R} because a land with a basic land
type has the intrinsic mana ability of that type (CR 305.6). If Magical Hack (SUM 65) changes Mountain to Island in its
type line (CR 612.1), Badlands is a Swamp Island and is no longer a Mountain, so it must not have "{T}: Add {R}."

The engine still lets its controller activate the red ability. The Badlands constructor adds
ManaAbilities.tapFor(ManaColor.BLACK) and ManaAbilities.tapFor(ManaColor.RED) as printed abilities.
ActivationSources.battlefieldAbilities drops printed abilities only when the permanent has lost them, which happens when
an effect sets the land type (Evil Presence) but not when a text change rewrites one type. It keeps both printed
abilities, and GameQueryService.missingIntrinsicManaAbilities adds the blue one, so the land can tap for {B}, {R} or
{U}. Bayou, Scrubland, Savannah, Plateau, Taiga, Tundra, Tropical Island, Underground Sea, Volcanic Island and Blood
Crypt also add the mana of their basic land types as printed abilities and have the same defect. Other lands with basic
land types may be written the same way.

The likely fix is to remove the explicit mana abilities from these card classes, as Swamp and the other basic lands
already do. GameQueryService.missingIntrinsicManaAbilities then gives each land exactly the abilities of its current
basic land types. Tests and other code that rely on the order of the abilities, or on Taiga's single ability with a
color choice, need to be adjusted.

The failing test is BadlandsTest, "Badlands whose Mountain type was changed to Island has no red mana ability". It was
written from reading the code and had not been run when this was reported.

---

## 612. A land can be played from exile while Bad Wolf Bay stops cards from entering from exile, and its enters ability triggers although it stays in exile

**Found:** 2026-12-23, card review of WHO 569 (Bad Wolf Bay).

Bad Wolf Bay (WHO 569) says "When chaos ensues, cards can't enter from exile this turn. Then planeswalk." To play a
land, a player puts that land onto the battlefield from the zone it was in (CR 116.2a), and a "can't" effect takes
precedence over an effect that allows something (CR 101.2). So for the rest of the turn a land in exile that a player
has permission to play, for example one exiled by Reckless Impulse, can't be played. In any case, enters-the-battlefield
abilities trigger only when a permanent enters the battlefield (CR 603.6a). No official ruling covers the land play
itself.

The engine accepts the play. LandPlayLegality.zoneRefusal asks GameQueryService.isCardBlockedFromEnteringFromZone for a
land played from a library, but for a land played from exile it only asks for a play permission.
SpellCastingService.playLandFromExile then uses up the exile play permission and removes the card from exile.
BattlefieldPlacementService.keepCardThatCantEnterFromExile refuses the entry and puts the card back into exile, now
without its permission. playLandFromExile doesn't notice this. It treats the land as entered because no interaction is
waiting, calls processLandETBEffects and reports the land as played. EtbTriggerService.putOwnEntryAbilities adds the
card's printed enters abilities even when there is no entering permanent, so Temple of Malice's scry ability goes on the
stack while the Temple is still in exile. SpellCastingService.playLandFromExileDuringResolution, used for madness and
for plays during a resolution, has the same code after the placement. Creatures and other permanents returned from exile
aren't affected in this way, because AsEntersInteractionService.handleCreatureEnteredBattlefield checks that the
permanent is on the battlefield.

The likely fix is to refuse the play in the EXILE case of LandPlayLegality.zoneRefusal when
isCardBlockedFromEnteringFromZone is true for Zone.EXILE, as the LIBRARY case does, and to make
playLandFromExileDuringResolution return false in the same situation before it commits the play. As a safeguard, both
methods should run the enters abilities and report the land play only when the permanent is on the battlefield or its
entry is waiting on a choice.

The failing test is in BadWolfBayTest: "After chaos, a land can't be played from exile and its enters ability doesn't
trigger". It was not run during the review; the defect was confirmed by reading the code.

---

## 613. Badgermole Cub adds {G} when a creature is tapped for a mana ability that produces no mana

**Found:** 2026-12-23, card review of TLA 167 (Badgermole Cub).

Badgermole Cub (TLA 167) says "Whenever you tap a creature for mana, add an additional {G}." An ability that triggers
whenever a permanent is tapped for mana triggers whenever such a mana ability resolves and produces mana (CR 106.12a).
If Magus of the Coffers ("{2}, {T}: Add {B} for each Swamp you control") is activated by a player with no Swamps, no
mana is produced and the Cub must not trigger.

The engine adds {G} anyway. ActivatedAbilityExecutionService.payCostsAndActivate emits TapEvent.CreatureTappedForMana
for every {T} mana ability of a creature, without checking whether mana was added, and the event carries no information
about what was produced. TapTriggers.creatureTapped then collects the Cub's ability with an empty set of produced
colors. The check in TapTriggers.collect for a tap that produced nothing only skips abilities that read the type of mana
produced, and the Cub's doesn't. TapTriggers.nonlandPermanentTapped, used for Kinnan, Bonder Prodigy, does return early
when no mana was produced.

The likely fix is to emit the creature event only when the ability added mana or is still waiting for its color choice,
or to give the event the mana totals from before the activation and the pending flag, as PermanentTappedForMana has, and
return early in creatureTapped when nothing was produced. AbilityActivationService also emits the event for the mana of
basic land types and should follow the same rule.

The failing test is BadgermoleCubTest, "A creature's mana ability that produces no mana adds no additional green mana".
It has not been run yet; the defect was found by reading the code.

---

## 614. An opponent's land creature tapped for its basic land type mana through Piracy doesn't count as a creature tapped for mana

**Found:** 2026-12-23, card review of TLA 167 (Badgermole Cub).

Piracy lets a player tap lands they don't control for mana. Tapping a permanent for mana is activating a mana ability of
it that includes {T} in its cost (CR 106.12), so tapping an opponent's Dryad Arbor this way is tapping a creature for
mana. Badgermole Cub (TLA 167), "Whenever you tap a creature for mana, add an additional {G}", must trigger for the
player who tapped it, because the ability doesn't require that player to control the creature.

The engine adds only the land's own mana. For a land that makes mana from its basic land types,
AbilityActivationService.tapForeignLandForMana taps the permanent and adds the mana itself, then emits only
TapEvent.LandTappedForMana. It never emits TapEvent.CreatureTappedForMana, so TapTriggers.creatureTapped isn't reached.
The ordinary tap path in the same class also emits CreatureTappedForMana, SelfTappedForMana, PermanentTappedForMana and
BecameTapped, and all of these are missing here. Other abilities that watch those events, such as Eloren Wilds'
"Whenever a player taps a permanent for mana", therefore miss the tap too. A foreign land with a written mana ability
goes through activateAbilityInternalImpl and does emit them.

The likely fix is to share the event sequence of the ordinary tap path with tapForeignLandForMana, reading whether the
land is a creature before the mana is added.

The failing test is BadgermoleCubTest, "Tapping an opponent's land creature for mana through Piracy adds an additional
green mana". It has not been run yet; the defect was found by reading the code.

---

## 615. A targeted graveyard card that can't enter the battlefield because of Grafdigger's Cage is treated as having left the graveyard, so Badlands Revival doesn't return it to hand

**Found:** 2026-12-23, card review of OTJ 194 (Badlands Revival).

Badlands Revival (OTJ 194) says "Return up to one target creature card from your graveyard to the battlefield. Return up
to one target permanent card from your graveyard to your hand." The same creature card can be chosen for both targets,
because the spell uses the word "target" twice (CR 115.3). Grafdigger's Cage (DKA 149) says creature cards in graveyards
can't enter the battlefield, and that "can't" takes precedence (CR 101.2), so the first instruction does nothing and the
card never leaves the graveyard. The instructions are followed in the order written (CR 608.2c), and the card is still
the same object and a legal target for the second one, so it must be returned to its controller's hand.

The engine leaves it in the graveyard. ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffectHandler.resolve moves
each group through GraveyardReturnSupport.processTargetedGraveyardTargets. For the battlefield group, that method
removes the card from the graveyard list and calls putCardOntoBattlefield, which finds it blocked and adds it back to
the graveyard. The method then counts the card as moved, logs it as returned to the battlefield and calls
GraveyardService.notifyCardsLeftGraveyard, which calls GameData.markGraveyardExit and gives the card a new graveyard
version. When the hand group is processed, StackEntry.isTargetCardSameGraveyardObject compares the version recorded at
cast time with the new one, finds a difference and skips the card as a new object.

Other CardsCantEnterBattlefieldFromZonesEffect sources that cover graveyards lead to the same result. Every other caller
of processTargetedGraveyardTargets that puts cards onto the battlefield also marks a blocked card as having left. Entry
595 mentions the wrong notification for Back for Seconds, but that is a choice made on resolution in a different method,
and its proposed fix doesn't change this path.

The likely fix is for processTargetedGraveyardTargets to treat a card as moved only if it actually left the graveyard.
The battlefield consumer could check GameQueryService.isCardBlockedFromEnteringFromZone for Zone.GRAVEYARD before the
card is removed, or the method could skip the notification, the count and the log when the consumer reports that the
card was put back.

The failing test is BadlandsRevivalTest, "With Grafdigger's Cage on the battlefield, a creature card chosen for both
targets is returned to hand". It was not run during the review; the defect was confirmed by reading the code.

---

## 616. A discarded madness card that its owner declines to cast can't be found in the graveyard by "whenever you discard a card" abilities, so Bag of Holding doesn't exile it

**Found:** 2026-12-23, card review of M20 222 (Bag of Holding).

Bag of Holding (M20 222) says "Whenever you discard a card, exile that card from your graveyard." A card with madness is
discarded into exile, and if its owner doesn't cast it as the madness ability resolves, they put it into their graveyard
(CR 702.35a). After that ability has resolved, effects that refer to the discarded card can find it in the public zone
it was moved to (CR 400.7k, 702.35c). The player controls both triggers and may put them on the stack in either order
(CR 603.3b). If the Bag's trigger goes on the stack first, madness resolves first, and once the cast is declined the
Bag's trigger must exile the card from the graveyard and hold it.

The engine leaves the card in the graveyard. LibraryTriggers.discardRecord stamps the trigger with
GameData.graveyardEntryVersion of the discarded card at the time of the discard. A card discarded into exile by madness
isn't in a graveyard then, so the recorded value is 0, or the version left by an earlier graveyard stay. When madness is
declined, MayCastHandlerService.handleMayCastForMadnessCost calls GraveyardService.addCardToGraveyard, which gives the
card a new version. ExileDiscardedCardFromGraveyardEffectHandler.exileFromGraveyard compares the two, treats the card as
a different object and does nothing. GameData.markGraveyardEntry does stamp waiting triggers when the card arrives, but
only those whose triggeringCardGraveyardEntryVersion is -1, and the discard record never leaves it at -1.

The likely fix is for the discard record to leave the graveyard stay unset (-1) for a card discarded into exile by
madness, and to bind it when the resolving madness ability puts the card into the graveyard. The handler reads
StackEntry.getEventCardGraveyardEntryVersions for the event's cards before it looks at the single triggering card, so
that map has to be bound as well as triggeringCardGraveyardEntryVersion. The binding should apply only to the move made
by the madness ability, so that a card that was cast and reached the graveyard later is still a new object. The record
and the handler are shared, so other discard abilities that use ExileDiscardedCardFromGraveyardEffect, such as those of
Containment Construct and Currency Converter, have the same problem.

The failing test is BagOfHoldingTest, "A discarded madness card its owner declines to cast is exiled with the Bag from
the graveyard". It discards Kitchen Imp to the Bag's own ability, puts the Bag's trigger on the stack first, declines
the madness cast and expects the Bag to exile the Imp.

---

## 617. An attack tax on the defending player waives "this creature also attacks if able" requirements even when the creature could attack a battle without paying

**Found:** 2026-12-23, card review of DOM 4 (Baird, Steward of Argive).

Ekundu Cyclops (MIR 171) reads "If a creature you control attacks, this creature also attacks if able." CR 508.1d says a
player is not required to pay a cost to obey an attack requirement, but the requirement still counts when the creature
can attack something at no cost. Baird, Steward of Argive (DOM 4) taxes only attacks on their controller and
planeswalkers that player controls. If the attacking player also controls a Siege protected by Baird's controller,
Ekundu Cyclops can attack that battle for free. When another creature attacks, the Cyclops must therefore attack too.

CombatAttackService.validateAttackTogetherRequirements returns at once when
CastingCostService.hasAttackPaymentForAnyCreature is true or any Phyrexian attack payment exists, without looking at the
individual attack targets. CombatAttackService.getMustAttackAlongsideIndices has the same early return, so the reported
requirements are wrong in the same way. The attacking player can pay {1} to attack with one creature and leave the
Cyclops at home. Plain "attacks each combat if able" requirements don't have this problem under Baird, because
searchAttackRequirements checks the payment for each attack target. Viashino Bey, War's Toll and Magnetic Web use the
same effect and are affected too, as are the other attack taxes that don't cover battles.

A likely fix is to remove the global early return from both methods and require a creature to join only when it has at
least one legal attack target with no generic, life or Phyrexian payment, as canAttackForFree and
searchAttackRequirements already judge generic and life payments. CombatAttackService.canAttackAlongside should then try
those free targets for the added creature, because it currently assumes the creature attacks the defending player.

The failing test is BairdStewardOfArgiveTest, "Ekundu Cyclops must join an attack when it can attack a battle without
paying for Baird". It has not been run; the failure is expected from reading the code.

---

## 618. A copy of a double-faced permanent spell has no other face, so the token it becomes can't transform

**Found:** 2026-12-23, card review of MID 42 (Baithook Angler // Hook-Haunt Drifter).

Baithook Angler (MID 42) is a transforming double-faced card whose back face is Hook-Haunt Drifter. If an effect creates
a copy of a double-faced permanent spell, the copy is also a double-faced permanent spell with both faces, it is created
with the same face up as the original, and the token it becomes is a double-faced token (CR 707.10g). Permanents
represented by double-faced tokens can transform (CR 701.27a). When a Baithook Angler spell is copied with Double Major
and Moonmist ("Transform all Humans") then resolves, both the original and the token must become Hook-Haunt Drifter.

Instead the token stays Baithook Angler. CopyControllerCastSpellEffectHandler.createCopy builds the copy's card with
CopySupport.createCopyCard, which copies the name, types, abilities and other values of the face on the stack but never
sets the back face card. The token made by Permanent.becomeTokenFromCopiedSpell therefore has an original card without a
back face, and TransformAllEffectHandler has nothing to turn it to. Token copies of permanents are not affected, because
TokenCopySupport.buildTokenCopyCard does copy the back face.

A spell cast transformed has the same defect. CopySupport.createCopyStackEntry doesn't carry over the castWithDisturb or
castTransformed state, and the copied card has only the back face's characteristics. The token of a copied disturb spell
looks like Hook-Haunt Drifter but isn't marked transformed and has no front face. Every transforming double-faced
permanent spell copied through CopySupport is affected.

The likely fix is for the copy of a permanent spell to be built from the spell's physical card with both faces, applying
the effect's copy exceptions to each face, and for createCopyStackEntry to record that the copy has its back face up
when the original does. The mana value of a copy that has its back face up must be checked against CR 202.3b at the same
time, because StackEntry.isCastTransformedNonmodal would otherwise give it the front face's mana value.

The failing test is BaithookAnglerTest, "The token a copy of a Baithook Angler spell becomes is double-faced and can
transform". It was added from reading the code and has not been run.

---

## 619. Bala Ged Thief doesn't trigger when another noncreature Ally its controller controls enters

**Found:** 2026-12-23, card review of ZEN 79 (Bala Ged Thief).

Bala Ged Thief (ZEN 79) says "Whenever this creature or another Ally you control enters, target player reveals a number
of cards from their hand equal to the number of Allies you control. You choose one of them. That player discards that
card." It doesn't say "Ally creature". CR 109.2 says that a description using a subtype without the word "card" means a
permanent of that subtype on the battlefield, and CR 308.2 gives kindreds the same subtypes as creatures. Firdoch Core
(ECL 255) is a Kindred Artifact with changeling, which makes it every creature type (CR 702.73a), so Bala Ged Thief
should trigger when it enters even though it isn't a creature.

The BalaGedThief constructor builds the trigger with Triggers.enters, ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL and a
PermanentAllOfPredicate of Triggers.CREATURE and PermanentHasSubtypePredicate(CardSubtype.ALLY). TriggerMatcher skips
that filter only for the source's own entry, so another Ally that isn't a creature as it enters fails the first
predicate. No ability triggers, and the target player neither reveals nor discards a card. The count of Allies in the
same ability has no creature restriction. This is the same kind of mistake as the Avatar Enthusiasts entry (554), but in
a different card class that needs its own correction. HeroOfGomaFada uses the same filter, and the other Ally cards with
this kind of trigger should be checked at the same time.

The likely fix is to pass only new PermanentHasSubtypePredicate(CardSubtype.ALLY) as the filter and remove
Triggers.CREATURE and the surrounding PermanentAllOfPredicate. No engine change should be needed.

The failing test is in BalaGedThiefTest: "A noncreature Ally entering under your control triggers the ability". It was
not run during the review; the defect was confirmed by reading the code.

---

## 620. A land tapped for a mana ability that produces no mana still triggers abilities that watch for a land being tapped for mana

**Found:** 2026-12-23, card review of HBG 266 (Baldur's Gate).

Baldur's Gate (HBG 266) says "{2}, {T}: Add X mana of any one color, where X is the number of other Gates you control."
With no other Gates, the ability resolves and adds nothing. An ability that triggers whenever a permanent is tapped for
mana triggers whenever such a mana ability resolves and produces mana (CR 106.12a), so Manabarbs ("Whenever a player
taps a land for mana, Manabarbs deals 1 damage to that player") must not trigger.

The engine triggers it anyway. When no color choice is pending, ActivatedAbilityExecutionService emits
TapEvent.LandTappedForMana for the land's mana ability with the set of newly produced mana types, even when that set is
empty. TapTriggers.landTapped never checks for an empty set, and the check in TapTriggers.collect for a tap that
produced nothing applies only to its permanentTap callers, which land taps are not, and only to abilities that read the
type of mana produced. Manabarbs therefore deals its damage. Triggered mana abilities that add fixed mana, such as Wild
Growth's, also resolve and add mana. Any land whose mana ability can add zero mana is affected, for example one that
adds mana for each permanent of some kind.

This is separate from the Badgermole Cub defect, which concerns TapEvent.CreatureTappedForMana and
TapTriggers.creatureTapped. Fixing that event does not change the land event.

The likely fix is to emit LandTappedForMana and LandManaAbilityAddedMana from ActivatedAbilityExecutionService only when
the ability added mana. The path that waits for a color choice already emits the event after the mana is added, in
ManaChoiceSupport.completeParkedManaActivation. The check should compare the mana totals from before and after the
ability, and leave alone abilities whose mana is added later, which are already excluded by manaAddedAtResolution.
TapTriggers.anyPlayerTapsPermanent likewise has no general early return for a tap that produced nothing and should
follow the same rule.

The failing test is in BaldursGateTest: "The second ability adding no mana doesn't trigger Manabarbs (CR 106.12a)". It
has not been run yet; the defect was found by reading the code.

---

## 621. A "whenever this permanent's cumulative upkeep is paid" ability, such as Balduvian Fallen's, still triggers after the permanent has lost all its abilities

**Found:** 2026-12-23, card review of CSP 51 (Balduvian Fallen).

Balduvian Fallen (CSP 51) has cumulative upkeep {1} and a separate triggered ability: "Whenever this creature's
cumulative upkeep is paid, it gets +1/+0 until end of turn for each {B} or {R} spent this way." An ability triggers when
a game event matches its trigger event (CR 603.2), and normally the objects that exist immediately after the event are
checked for that (CR 603.10). The payment isn't one of the look-back exceptions. A cumulative upkeep ability already on
the stack exists independently of its source (CR 113.7a), so if Humble resolves in response and makes Balduvian Fallen
lose all abilities, the upkeep can still be paid, but the creature no longer has the second ability and nothing should
trigger.

The engine still triggers the boost. The card passes it as a paid effect of CumulativeUpkeepEffect.withPaidEffects, so
it travels with the cumulative upkeep ability. CumulativeUpkeepEffectHandler.resolve wraps each paid effect in a
QueueReflexiveAbilityEffect, and QueueReflexiveAbilityEffectHandler.resolve puts it on the stack once the cost is paid.
Neither checks whether the permanent still has its abilities. The same handler wraps the unpaid effects, so from reading
the code the other cards that use these lists for a printed "is paid" or "doesn't pay" ability, such as Hibernation's
End and Heart of Bogardan, are likely affected too; for the unpaid ones, the permanent has to be judged with care
because it is sacrificed in the same step.

The likely fix is to make these separate triggered abilities of the permanent that watch for its cumulative upkeep being
paid or not paid, so the trigger pipeline judges whether the permanent has them. A smaller fix is for
CumulativeUpkeepEffectHandler to leave out the wrapped effects when GameQueryService.hasLostAllAbilities is true for the
permanent as the ability resolves. Braid of Fire's added mana is the cost itself and must stay.

The failing test is BalduvianFallenTest, "Paying cumulative upkeep after Balduvian Fallen lost all abilities doesn't
trigger the boost". It was not run locally.

---

## 622. "For each creature blocking it" amounts, including rampage, still count the former blockers after the attacker is removed from combat

**Found:** 2026-12-23, card review of ALL 66a (Balduvian War-Makers).

Balduvian War-Makers (ALL 66a) has rampage 1: "Whenever this creature becomes blocked, it gets +1/+1 until end of turn
for each creature blocking it beyond the first." The bonus is calculated when the triggered ability resolves (CR
702.23b). A creature that's removed from combat stops being an attacking, blocking, blocked or unblocked creature (CR
506.4). So if the attacker is removed from combat in response to the trigger, for example by Reconnaissance, no creature
is blocking it as the ability resolves and it must get no bonus.

The engine still counts the former blockers, so the War-Makers blocked by two creatures get +1/+1.
CombatRemovalSupport.removeFromCombat clears the removed attacker's attacking flag and attack target but leaves its id
in the blockingTargetIds of the creatures blocking it. AmountEvaluationService.countCreaturesBlockingSource, which
evaluates the CreaturesBlockingSource amount used by RampageEffectHandler, checks only that a permanent is blocking and
that its blockingTargetIds contain the watched creature. It never checks that this creature is still attacking. Other
cards using the amount, such as Rabid Elephant, Gang of Elk, Elvish Berserker and Johtull Wurm, share the check. Entries
51, 225 and 379 describe similar gaps in the predicates PermanentInCombatWithSourcePredicate and
PermanentBlockingSourcePredicate; fixing those checks would not fix this amount.

The likely fix is for countCreaturesBlockingSource to return 0 when the watched creature is on the battlefield and is
not attacking, keeping the present count for a source that has left the battlefield. Removing the attacker's id from its
blockers in CombatRemovalSupport.removeFromCombat and the other places that take an attacker out of combat would be an
alternative that also covers the related entries.

The failing test is in BalduvianWarMakersTest: "Rampage gives no bonus if the attacker is removed from combat before it
resolves". It has not been run yet.

---

## 623. An enchantment that lost its printed cumulative upkeep still counts as having it, so Balduvian Shaman can't target it

**Found:** 2026-12-23, card review of ICE 59 (Balduvian Shaman).

Balduvian Shaman (ICE 59) says "{T}: Change the text of target white enchantment you control that doesn't have
cumulative upkeep by replacing all instances of one color word with another. That enchantment gains 'Cumulative upkeep
{1}.'" Ability-removing effects are applied in layer 6 (CR 613.1f), so an enchantment that has lost all abilities
doesn't have cumulative upkeep and is a legal target. For example, Opalescence (UDS 13) makes Energy Storm (ICE 24) a
creature, and Ovinize (PLC 57) then makes it lose all abilities until end of turn. It is still a white enchantment and
must be a legal target for the Shaman.

The engine refuses the target. PredicateEvaluationService evaluates PermanentHasCumulativeUpkeepPredicate with
GameQueryService.hasCumulativeUpkeep, which returns true as soon as the permanent's card has a printed upkeep trigger
with a CumulativeUpkeepEffect. It never checks whether the permanent has lost its printed abilities. The same method is
used when the target is rechecked on resolution, so an enchantment that loses the ability in the meantime is judged
wrongly there too.

Correcting the target check alone would not be enough. GrantEffectToTargetEffectHandler.grantTo skips the grant when
alreadyHasGrantedEffect finds an equal effect, and that method also reads the printed trigger effects of the card
without checking whether they were lost. Energy Storm's printed cost is {1}, the same as the granted one, so the
enchantment would not gain the new ability. The granted ability has a later timestamp than the removal and must apply.

The likely fix is to look at the printed abilities in GameQueryService.hasCumulativeUpkeep and in
GrantEffectToTargetEffectHandler.alreadyHasGrantedEffect only when GameQueryService.hasLostPrintedAbilities is false for
the permanent, while still counting granted abilities that apply.

The failing test is in BalduvianShamanTest: "Can target a white enchantment that lost its printed cumulative upkeep". It
was not run during the review; the defect was confirmed by reading the code.

---

## 625. Balduvian Warlord and False Orders can't make a creature block an attacker that is attacking a protected battle or whose attacked planeswalker has left the battlefield

**Found:** 2026-12-23, card review of CSP 77 (Balduvian Warlord).

Balduvian Warlord (CSP 77) says the removed creature "blocks an attacking creature of your choice". A creature attacking
a battle can be blocked by the creatures of the player who protects that battle (CR 509.1a). A creature whose attacked
planeswalker or battle was removed from combat continues to be an attacking creature and may be blocked (CR 506.4c).
Both kinds of attacker must therefore be available for the choice.

The engine leaves both out. BalduvianWarlordEffectHandler.legalAttackerIds and completeChoice call the private method
attacks, which compares the blocker's controller with the attacker's attack target or, when that target isn't a player,
with the result of GameQueryService.findPermanentController for it. A Siege is controlled by the attacking player and
protected by the opponent, so the comparison fails. For a planeswalker or battle that has left the battlefield the
lookup returns null, so it fails as well. If that attacker is the only one, the creature is removed from combat, the
attacker becomes unblocked and no new block is made. False Orders uses the same handler and is affected in the same way.

The likely fix is to have attacks use GameQueryService.defendingPlayerOfAttackTarget, which already returns a battle's
protector, and to accept an attacker whose attacked permanent is no longer on the battlefield. In a two-player game such
an attacker can always be blocked by the attacking player's opponent. With more players, the defending player would have
to be remembered from when the permanent left.

The failing tests are in BalduvianWarlordTest: "The removed creature can block a creature attacking a battle its
controller protects" and "The removed creature can block an attacker whose attacked planeswalker has left the
battlefield". They have not been run yet; the defect was found by reading the code.

---

## 626. Balin, Loremaster doesn't trigger when another noncreature Dwarf its controller controls enters

**Found:** 2026-12-23, card review of HOB 87 (Balin, Loremaster).

Balin, Loremaster (HOB 87) says "Whenever Balin or another Dwarf you control enters, you may discard your hand. Draw X
cards, where X is the number of cards discarded this way." It doesn't say "Dwarf creature". CR 109.2 says that a
description using a subtype without the word "card" means a permanent of that subtype on the battlefield, and CR 308.2
gives kindreds the same subtypes as creatures. Firdoch Core (ECL 255) is a Kindred Artifact with changeling, which makes
it every creature type (CR 702.73a), so Balin should trigger when it enters even though it isn't a creature.

The BalinLoremaster constructor builds the second trigger condition with Triggers.enters,
ObjectRelation.ANOTHER_YOU_CONTROL and a PermanentAllOfPredicate of Triggers.CREATURE and
PermanentHasSubtypePredicate(CardSubtype.DWARF). A Dwarf that isn't a creature as it enters fails the first predicate,
so no ability triggers and the player can't discard, draw or deal the enduring story damage. This is the same kind of
mistake as the Bala Ged Thief entry (619), but in a different card class that needs its own correction.

The likely fix is to pass only new PermanentHasSubtypePredicate(CardSubtype.DWARF) as the filter and remove
Triggers.CREATURE and the surrounding PermanentAllOfPredicate. No engine change should be needed.

The failing test is in BalinLoremasterTest: "A noncreature Dwarf entering under your control triggers the ability". It
was not run during the review; the defect was confirmed by reading the code.

---

## 627. Sutured Ghoul can exile creature cards that are entering the battlefield from the graveyard at the same time as it

**Found:** 2026-12-23, card review of JUD 61 (Balthor the Defiled).

Sutured Ghoul (JUD 73) says "As this creature enters, exile any number of creature cards from your graveyard." While
applying an effect that modifies how a permanent enters the battlefield, a player can't choose the object that will
become that permanent or any other object entering or leaving any zone at the same time (CR 614.13a). The rule uses
Sutured Ghoul returning together with Runeclaw Bear as its example. If the ability of Balthor the Defiled (JUD 61)
returns Sutured Ghoul and Cabal Trainee from the same graveyard, Cabal Trainee can't be exiled for the Ghoul.

The engine offers it. EachPlayerReturnsCardsFromGraveyardToBattlefieldEffectHandler sends the returning cards to
BattlefieldEntryBatchSupport.begin, which leaves them all in the graveyard until every member's entry choices are made.
PreEntryChoiceSupport.beginGraveyardExileChoice then collects the matching cards in that graveyard and leaves out only
the entering card itself, not the other members of the batch. A chosen member is exiled, so
BattlefieldEntryBatchSupport.removeFromOrigin no longer finds it in the graveyard and placeCards skips it. The card
never enters, and Sutured Ghoul counts its power and toughness.

The same method serves every as-enters graveyard exile, including
ExileUpToXCreatureCardsFromGraveyardOnEnterWithCountersEffect and
ExileXCreatureCardsFromGraveyardOnEnterWithCountersEffect, and every mass return that uses the entry batch.

The likely fix is for beginGraveyardExileChoice to also leave out the cards of GameData.pendingBattlefieldEntryBatch,
both its remaining and its ready members, before it computes the minimum and maximum number of cards.

The failing test is BalthorTheDefiledTest, "Sutured Ghoul can't exile a creature card returning at the same time as it".
It was not run during the review; the defect was confirmed by reading the code.

---

## 629. Bandit's Talent's level 3 ability triggers in its controller's upkeep instead of their draw step

**Found:** 2026-12-23, card review of BLB 83 (Bandit's Talent).

Bandit's Talent (BLB 83) says at level 3 "At the beginning of your draw step, draw an additional card for each opponent
who has one or fewer cards in hand." Under CR 603.2b an "at the beginning of" ability triggers when the step it names
begins. In the draw step the active player first draws a card as a turn-based action that doesn't use the stack (CR
504.1), and the active player gets priority after that (CR 504.2), so the additional draw resolves after the normal
draw.

The BanditsTalent constructor registers the ability with Triggers.upkeep(ActivePlayer.YOU). StepTriggerService therefore
puts it on the stack in the upkeep and nothing triggers in the draw step. The additional cards are drawn before the
normal draw, the opponents' hands are counted in the upkeep, and the controller still gets the cards when their draw
step is skipped. The existing tests missed this because they only compare the hand size after both steps.

The likely fix is to register the ability with Triggers.drawStep(ActivePlayer.YOU), as Sylvan Library does, and leave
the effect as it is.

The failing test is in BanditsTalentTest: "The level 3 ability triggers in the draw step, after the normal draw, not in
the upkeep". It was not run during the review; the defect was confirmed by reading the code.

---

## 632. A miracle trigger can still cast its card after the card left the hand and was drawn again

**Found:** 2026-12-23, card review of AVR 7 (Banishing Stroke).

Banishing Stroke (AVR 7) has miracle {W}: you may reveal the card as you draw it if it's the first card you've drawn
this turn, and when you reveal it this way you may cast it for its miracle cost (CR 702.94a). Its 2018-07-13 ruling says
that if the card leaves your hand before the triggered ability resolves, you won't be able to cast it using its miracle
ability. An object that moves from one zone to another becomes a new object with no relation to its previous existence
(CR 400.7). So if the revealed card is shuffled into the library in response, for example with the activated ability of
Whirlpool Warrior (APC 36), and is drawn again as the second card of the turn, the first trigger must not offer to cast
it.

The engine still offers the cast. MiracleRevealHandler.handle puts the trigger on the stack without recording which stay
in the hand the card was revealed in. MiracleMayCastEffectHandler.resolve then only checks that a card with the same id
is in the controller's hand, so it finds the redrawn card and asks to cast it for the miracle cost.
MayCastHandlerService.handleMayCastForMiracleCost makes the same check by id. The handlers are shared, so every card
with native or granted miracle is affected.

GameData.handEntryVersions already counts each time a card enters a hand, and StackEntry has a sourceHandEntryVersion
field that is set for abilities activated from hand. The likely fix is to record the card's current hand entry version
on the miracle trigger as it is put on the stack, and to have MiracleMayCastEffectHandler.resolve do nothing when the
current version differs.

The failing test is BanishingStrokeTest, "Miracle can't cast the card if it left the hand and was drawn again in
response".

---

## 634. Banshee deals its damage to the target and to its controller as two separate damage events instead of one

**Found:** 2026-12-23, card review of CHR 29 (Banshee).

Banshee (CHR 29) says "{X}, {T}: This creature deals half X damage, rounded down, to any target, and half X damage,
rounded up, to you." This is one instruction in which one source deals damage to several recipients, and an action taken
on multiple players and/or objects is in most cases processed simultaneously (CR 608.2f). Both halves are therefore one
instance of damage. An effect that prevents the next time a specific source would deal damage prevents the next instance
of damage from it, regardless of how much damage that is (CR 615.8), so Awe Strike cast on Banshee must prevent both
halves and gain its caster life equal to all of X.

The Banshee constructor lists the two DealDamageEffect records as separate effects of the ActivatedAbility.
StackEntry.damageEventAt then gives each effect its own damage event, and StackEntry.isInSimultaneousDamageEvent returns
false for both, so EffectResolutionService deals the first half completely before it starts the second. With X equal to
5 and Awe Strike's shield on Banshee, DamagePreventionService.applyChosenSourceNextDamageToAnyTargetShield prevents the
2 damage to the target and ends the shield, and the 3 damage to Banshee's controller is dealt. When Banshee's controller
is the target, the two halves are also not combined into one damage event, so an effect that applies once per event
applies twice.

The likely fix is to wrap the two effects in SequenceEffect.simultaneous in the Banshee constructor, as Orcish Artillery
does for "2 damage to any target and 3 damage to you". DamageSupport.dealSimultaneousDamage then holds and combines the
damage and keeps the shield in force for both recipients. This is separate from the entry about a next-damage shield and
a single effect with several recipients, because here the card itself never declares its two effects as simultaneous.

The failing test is BansheeTest, "Both halves are one instance of damage, so preventing the next damage it would deal
prevents both". It was not run during the review; the defect was confirmed by reading the code.

---

## 635. Myriad creates a token attacking the defending player when the attacked planeswalker changes control before the trigger resolves

**Found:** 2026-12-23, card review of C15 16 (Banshee of the Dread Choir).

Banshee of the Dread Choir (C15 16) has myriad, which creates a token for each opponent other than defending player (CR
702.116a). CR 506.4 removes a planeswalker from combat when its controller changes, and CR 508.5 says that if the
creature is no longer attacking it, the defending player is the controller of the planeswalker that creature was
attacking before it was removed from combat. So if the Banshee attacks an only opponent's planeswalker and its
controller gains control of that planeswalker with Word of Seizing while the myriad trigger is on the stack, that
opponent is still the defending player and no token may be created.

The engine offers the token anyway. CreateTokenCopyOfAttackingCreatureForEachOtherOpponentEffectHandler.resolve takes
the attacker's attack target and, while the attacked planeswalker is still on the battlefield, looks up its current
controller with GameQueryService.findPermanentController. After the control change that is the attacking player, so the
filter that leaves out the defending player removes nobody and the original defending player is treated as another
opponent. The stack entry already holds the right player, because AttackTriggers sets StackEntry.defendingPlayerId as
the ability triggers, but the handler reads it only when the planeswalker has left the battlefield. Every card whose
ability uses this effect shares the defect.

The likely fix is for the handler to prefer entry.getDefendingPlayerId() and to look the player up from the attack
target only when it is not set. PermanentRemovalService also overwrites defendingPlayerId with the planeswalker's last
controller when it leaves the battlefield, so it should not do that once the planeswalker has already been removed from
combat by a control change.

The failing test is BansheeOfTheDreadChoirTest, "Gaining control of the attacked planeswalker doesn't make myriad copy
the Banshee for its former controller". It was not run during the review; the defect was confirmed by reading the code.

---

## 637. Baral, Chief of Compliance doesn't make its controller discard when the draw they chose is replaced, such as by dredge

**Found:** 2026-12-23, card review of AER 28 (Baral, Chief of Compliance).

Baral, Chief of Compliance (AER 28) says "Whenever a spell or ability you control counters a spell, you may draw a card.
If you do, discard a card." CR 118.12 says that the "If [a player] does" clause checks whether the player chose to pay
an optional cost, regardless of what events actually occurred. A player who chooses to draw and then uses dredge to
replace that draw (CR 702.52a) has still chosen the action, so they must discard a card. The same is true of a player
who chooses to draw from an empty library, which CR 121.3 allows, and stays in the game.

The card wraps its discard in a ConditionalEffect on HappenedThisWay.drew(). DrawCardEffectHandler.recordWhenDrawn
records only the cards actually drawn as the DRAW step, so a dredged draw is recorded with an amount of zero.
ConditionEvaluationService.isMet compares that amount with the minimum of one, finds the condition false, and the
discard is skipped. The player returns the dredged card to their hand and discards nothing.

The likely fix is to make the discard depend on the player having accepted the optional draw rather than on the cards
drawn, for example by making it a plain step of the sequence inside the MayEffect. That has to be done together with the
fix for the entry about "You may draw a card. If you do, discard a card" being offered to a player who can't draw,
because MayEffectHandler skips its DrawService.isDrawPrevented check when a DiscardEffect is a direct step of the
sequence. Baral currently handles that case correctly only because of the condition.

The failing test is BaralChiefOfComplianceTest, "Dredging instead of the chosen draw still requires the discard". It was
not run during the review; the defect was confirmed by reading the code.

---

## 638. A spell with only optional targets can't be cast for free from hand when it has no legal target

**Found:** 2026-12-23, card review of AER 29 (Baral's Expertise).

Baral's Expertise (AER 29) says "You may cast a spell with mana value 4 or less from your hand without paying its mana
cost." A spell with a variable number of targets lets its caster announce how many they choose (CR 601.2c), and a spell
that requires targets may allow zero to be chosen (CR 115.6). A spell cast during a resolution follows the same steps
(CR 608.2g). Scale the Heights (ZNR 202, "Put a +1/+1 counter on up to one target creature. You gain 2 life. You may
play an additional land this turn. Draw a card.") can therefore be cast with no targets when there are no creatures on
the battlefield.

The engine offers the card but refuses the cast once the offer is accepted. The private
MayCastHandlerService.handleMayCastFromHandWithoutPaying rejects a nonsplit card when EffectResolution.needsTarget or
needsSpellTarget is true and buildValidSpellTargets returns no candidates. The only exception,
choosesUpToZeroGraveyardTargets, covers spells that return up to some number of cards from graveyards to the
battlefield. No part of that condition looks at the target group's minimum of zero, so the engine logs that the spell
has no legal targets and leaves it in hand. The next check in the same condition, hasNoLegalHandCastTarget, already
accepts such a spell, because handCastTargets uses hasOnlyOptionalDeclaredTargets, but the first check has already
refused it. Every effect that casts cards from hand through this method is affected, including the other Expertise cards
and Maelstrom Archangel.

The likely fix is to drop the first check and rely on hasNoLegalHandCastTarget, or to exempt spells for which
hasOnlyOptionalDeclaredTargets is true. CastAnnouncer.announceFace already casts such a spell with no targets when there
are no candidates, through choosesUpToZeroTargets. This is separate from the documented Aetherworks Marvel entry, whose
cause is LibraryChoiceHandlerService.freeCastRefusal for casts from the library, from the Ashiok, Nightmare Muse entry,
whose cause is ExileFreeCastQueueSupport.hasLegalModeOrTarget for casts from exile, and from the Aether Burst entry,
which concerns choosing no targets when a legal target exists.

The failing test is BaralsExpertiseTest, "A free spell with up to one target may be cast with no targets when there is
no legal target (CR 601.2c)". It has not been run yet; the defect was confirmed by reading the code.

---

## 639. An omen card in hand is never offered as its Omen by effects that let a player cast spells from hand without paying their mana costs

**Found:** 2026-12-23, card review of MOM 218 (Baral and Kari Zev).

Baral and Kari Zev (MOM 218) lets its controller cast a spell with lesser mana value that shares a card type with the
triggering spell from their hand without paying its mana cost. As a player casts an omen card, they choose whether to
cast it normally or as an Omen (CR 721.3), and when it is cast as an Omen only the alternative characteristics are
evaluated to see if it can be cast (CR 721.3a). With Stoke the Flames (mana value 4, instant) as the triggering spell,
Dirgur Island Dragon in hand must be offered as Skimming Strike, an instant with mana value 2.

HandFreeCastOfferSupport.offers makes offers for the card itself, for split halves, for a modal double-faced back face
and for an Adventure, which it recognises by the AdventureCast casting option. Omen cards carry OmenCast instead, are
not modal double-faced cards, and have no branch of their own, so only the creature face is tested. If nothing else
qualifies, the player gets no prompt and the "if you don't" token is created.
MayCastAnySpellFromHandWithoutPayingManaCostEffectHandler, CastCardsWithoutPayingManaCostEffectHandler and
CastCardEffectHandler use the same class, so other free casts from hand, such as Maelstrom Archangel, share the gap.
This is separate from entry 122, which is about the land check that comes before the Adventure offer.

The likely fix is to add an Omen offer judged by the Omen face alone and to let
MayCastHandlerService.handleMayCastFromHandWithoutPaying cast it as that face. The free cast needs an Omen route through
the cast session, because SpellCastingService.playOmenCard always pays the mana cost. The resulting spell must be marked
as cast with Omen so that it is shuffled into its owner's library as it resolves (CR 721.3d).

The failing test is BaralAndKariZevTest, "Offers an Omen whose spell has lesser mana value and shares a card type (CR
721.3a)". It was not run during the review; the defect was confirmed by reading the code.

---

## 640. "Shares a card type with it" reads the creature card instead of the Omen when the triggering spell was cast as an Omen

**Found:** 2026-12-23, card review of MOM 218 (Baral and Kari Zev).

Baral and Kari Zev (MOM 218) triggers on its controller's first instant or sorcery spell each turn and lets them cast a
cheaper spell that shares a card type with that spell. While on the stack as an Omen, a spell has only its alternative
characteristics (CR 721.3b). When Marang River Regent is cast as Coil and Catch, an instant with mana value 4, the
ability must offer cheaper instants such as Dark Ritual and must not offer creature spells such as Grizzly Bears.

SpellCastingService.playOmenCard puts the spell on the stack with the physical creature card as the entry's card and
marks it with setCastWithOmen(true). The trigger itself works, because SpellTriggers.adventureHalfOnStack reads the Omen
face, and the mana value is right, because GameData.spellManaValueOf handles Omens. As the ability resolves, however,
AmountEvaluationService.bindTriggeringSpellCardTypes takes the card types from
CastingPermissionService.spellAsEffectsSeeIt(spell).getCard(), and that method replaces the characteristics only for
face-down spells. It returns the Dragon creature card, so the filter becomes "creature". Grizzly Bears is offered and
Dark Ritual is not. An Adventure cast from hand isn't affected, because its stack entry is built with the Adventure face
as its card.

The likely fix is to make spellAsEffectsSeeIt return a spell cast as an Omen with the Omen face's characteristics under
the card's identity, for example through createRuntimeCopyWithFace as SpellTriggers.adventureHalfOnStack does, or to do
the same in bindTriggeringSpellCardTypes. Entry 189 describes a similar misreading in
TargetLegalityService.matchesStackEntryPredicate, but its cause is in different code and its fix would not correct this
one.

The failing test is BaralAndKariZevTest, "An instant cast as an Omen lets a cheaper instant be cast, not a creature
spell (CR 721.3b)". It was not run during the review; the defect was confirmed by reading the code.

---

## 641. A Saga that enters at the same time as Barbara Wright wrongly has read ahead as it enters

**Found:** 2026-12-23, card review of WHO 14 (Barbara Wright).

Barbara Wright (WHO 14) says "Sagas you control have read ahead." CR 614.12 says that the replacement effects that apply
to an entering permanent are determined using continuous effects that already exist and would apply to it. When Eerie
Ultimatum returns Barbara Wright and History of Benalia together, Barbara's effect doesn't exist yet, so the Saga enters
without read ahead. It must enter with one lore counter (CR 715.3a) and its controller chooses no number.

The engine offers the chapter choice. BattlefieldEntryBatchSupport.placeCards puts the cards of a batch onto the
battlefield one after the other and calls SagaChapterService.initializeSaga for each Saga in the same loop.
SagaChapterService.hasReadAhead looks at every permanent its controller has on the battlefield, including a Barbara
Wright placed earlier in the same batch. The result also depends on the order of the cards: a Saga placed before Barbara
is handled correctly.

The likely fix is to leave permanents that entered in the same batch out of the check when a Saga enters, except the
Saga itself for its own printed read ahead. For example, placeCards could determine before placing anything which Sagas
have read ahead, or pass the already entered members to initializeSaga. The later check in completeReadAheadIfPresent
must use the same answer.

The failing test is BarbaraWrightTest, "A Saga entering at the same time as Barbara Wright enters with one lore counter
and no choice". It was not run during the review; the defect was confirmed by reading the code.

---

## 642. When several Sagas with read ahead enter at the same time, only the last one gets its chapter choice and the others stay without lore counters

**Found:** 2026-12-23, card review of WHO 14 (Barbara Wright).

Each Saga with read ahead has the abilities "As this Saga enters, choose a number between one and this Saga's final
chapter number" and "This Saga enters with the chosen number of lore counters on it" (CR 702.155b, 715.3b). With Barbara
Wright (WHO 14) on the battlefield, Replenish returning two History of Benalia must therefore ask its controller for a
number for each of them, and both must enter with the chosen number of lore counters.

Only the last Saga gets a choice. BattlefieldEntryBatchSupport.placeCards calls SagaChapterService.initializeSaga for
each Saga in a loop without checking whether a question is already open. initializeSaga calls
PlayerInputService.beginNumberChoice, and the second call replaces the first question, because
InteractionState.beginInteraction overwrites the active interaction outside a nested prompt window. Nothing remembers
the first Saga, so it stays on the battlefield with no lore counters and no chapter ability triggers for it. It gets its
first counter only in its controller's next precombat main phase. The loop over created tokens in TokenCopySupport that
calls initializeSaga has the same shape, so several token copies of a Saga are affected too, as are Sagas with printed
read ahead.

Entries 329 and 406 describe other callers that lose a question the same way; fixing them doesn't fix this one. The
likely fix is to ask the read ahead numbers one at a time before the batch is placed, along with the batch's other
as-enters choices, or to queue the Sagas that still need a number and continue with the next one once the open question
is answered.

The failing test is BarbaraWrightTest, "Two Sagas entering at the same time each get their own chapter choice". It was
not run during the review; the defect was confirmed by reading the code.

---

## 643. Doubled precombat main phase lore counters trigger skipped chapters of a Saga with read ahead on the turn it entered

**Found:** 2026-12-23, card review of WHO 14 (Barbara Wright).

Read ahead means "Chapter abilities of this Saga can't trigger the turn it entered the battlefield unless it has exactly
the number of lore counters on it specified in the chapter symbol of that ability" (CR 702.155a). Suppose History of
Benalia is cast in its controller's upkeep with Vedalken Orrery while they control Barbara Wright (WHO 14), and it
enters with one lore counter. If that player controls Vorinclex, Monstrous Raider when their precombat main phase
begins, the turn-based action (CR 715.3c) puts two lore counters on the Saga instead of one. It then has three, so only
chapter III may trigger.

The engine triggers both chapter II and chapter III. StepTriggerService.handleSagaLoreCounters goes through each counter
placed and calls SagaChapterService.putChapterAbility for every number passed. The read ahead restriction is checked
only in SagaChapterService.triggerSagaChapter, which this method doesn't use. Counters that a spell or ability puts on
the Saga go through triggerSagaChapter and are handled correctly. Every Saga with read ahead is affected.

The likely fix is to move the read ahead check from triggerSagaChapter into putChapterAbility for chapters that aren't
copied, so that both paths apply it.

The failing test is BarbaraWrightTest, "Doubled precombat main phase lore counters on the entry turn trigger only the
chapter reached". It was not run during the review; the defect was confirmed by reading the code.

---

## 644. Snow landwalk granted by Barbarian Guides survives a later effect that makes the creature lose all abilities

**Found:** 2026-12-23, card review of ICE 174 (Barbarian Guides).

Barbarian Guides (ICE 174) says "Target creature you control gains snow landwalk of the chosen type until end of turn."
Landwalk is an ability, so the grant and an effect such as Humble's "loses all abilities" both apply in layer 6 (CR
613.1f), in timestamp order (CR 613.7), and each gets its timestamp when it is created (CR 613.7b). If Humble resolves
after the Guides' ability, the creature has no snow landwalk and can be blocked.

The engine keeps the creature unblockable. GrantChoiceContinuation.grantSnowLandwalk stores a bare
CantBeBlockedIfDefenderControlsMatchingPermanentEffect as a floating effect on the creature instead of an ability grant.
BlockLegalityService, where it builds the attacker's facts, and CombatHelper.isCantBeBlockedDueToDefenderCondition both
read it through GameData.unblockableIfDefenderControls, which returns every such floating effect without looking for a
later LosesAllAbilitiesEffect. GrantChoiceContinuation.grantLandwalk stores the same kind of effect when a land type
without its own landwalk keyword is chosen, so that grant has the same defect.

The likely fix is to grant the ability as a GrantEffectEffect wrapping the landwalk effect, so that the layered pass
removes it when a later effect removes all abilities and the block checks read it from the granted effects.
RemoveAllLandwalkAbilitiesEffectHandler ends the bare floating effect by its class and must then end the wrapped grant
instead. Alternatively, GameData.unblockableIfDefenderControls can skip grants older than a "loses all abilities" effect
on the same permanent.

The failing test is BarbarianGuidesTest, "A creature that loses all abilities after gaining snow landwalk can be
blocked". It was not run during the review.

---

## 645. Gaining snow landwalk from Barbarian Guides gives a creature back the printed snow landwalk that Hammerheim removed

**Found:** 2026-12-23, card review of ICE 174 (Barbarian Guides).

Hammerheim (LEG 302) says "Target creature loses all landwalk abilities until end of turn." If Barbarian Guides (ICE
174) then gives that creature snow swampwalk, the new ability has the later timestamp and works (CR 613.7), but
Hammerheim's effect still lasts until end of turn (CR 611.2a). Rime Dryad's printed snow forestwalk must therefore stay
removed, and a player who controls a snow Forest but no snow Swamp can block it.

The engine makes Rime Dryad unblockable again. RemoveAllLandwalkAbilitiesEffectHandler removes the landwalk keywords
with RemoveKeywordEffect, but a printed snow landwalk is a static CantBeBlockedIfDefenderControlsMatchingPermanentEffect
and is only switched off by a floating LandwalkIgnoredForBlockingEffect on the creature.
GrantChoiceContinuation.grantSnowLandwalk expires that LandwalkIgnoredForBlockingEffect so that the new grant can work.
BlockLegalityService then reads the creature's printed snow landwalk as active again.

The likely fix is to leave Hammerheim's effect in place and compare timestamps: the marker should switch off the
creature's printed landwalk abilities and the grants older than it, while a newer grant still applies. The marker is
read in BlockLegalityService and in CombatHelper.isLandwalkIgnoredForBlocking, and both must follow the same rule. The
global version of the effect used by Staff of the Ages must keep ignoring every landwalk ability.

The failing test is BarbarianGuidesTest, "Gaining snow swampwalk doesn't give back the snow forestwalk that Hammerheim
removed". It was not run during the review.

---

## 650. Reversing a land tap doesn't take back the damage a triggered mana ability such as Barbflare Gremlin's made the land deal

**Found:** 2026-12-23, card review of DSC 26 (Barbflare Gremlin).

Barbflare Gremlin (DSC 26) says "Whenever a player taps a land for mana, if this creature is tapped, that player adds
one mana of any type that land produced. Then that land deals 1 damage to that player." This is a triggered mana
ability, so it resolves immediately after the land's mana ability (CR 605.4a). When a player reverses the mana abilities
they activated for a play they don't complete, no effects apply as a result of an undone action (CR 734.1), so the
damage must be taken back with the mana, or the activation must not be reversible at all.

The engine undoes only part of it. AbilityActivationService.tapPermanent records every basic land tap through
recordRevertableManaActivation, and ActivatedAbilityExecutionService does the same for a land's written mana ability.
The record holds the mana added and the deferred stack triggers. The Gremlin's ability has already resolved through
TapTriggers.resolveAtOnce by then, so its additional mana is in the record but its damage is not.
AbilityActivationService.revertManaActivations then untaps the land and removes both mana, while the player stays at 19
life. Other triggered mana abilities that also deal damage, such as Overabundance's, should be affected in the same way.

The likely fix is to treat an activation as not revertable once a triggered mana ability it caused did anything besides
adding mana, and to clear revertableManaActivations as ActivatedAbilityExecutionService already does for a mana ability
with side effects such as a pain land's damage.

The failing test is in BarbflareGremlinTest: "Reversing a land tap takes back the land's damage too, or leaves the whole
tap in place". It has not been run yet; the defect was found by reading the code.

---

## 651. Reversing a land tap leaves the additional mana in the pool when its type was chosen for a triggered mana ability

**Found:** 2026-12-23, card review of DSC 26 (Barbflare Gremlin).

Barbflare Gremlin (DSC 26) adds one mana of any type the tapped land produced. When the land is Simic Growth Chamber,
which adds {G}{U}, the player chooses the type. If the player then reverses the land's mana ability, the mana from the
triggered mana ability it caused must go too, because no effects apply as a result of an undone action (CR 734.1).

The engine leaves the chosen mana in the pool. ActivatedAbilityExecutionService works out whether a mana choice is
pending before it emits TapEvent.LandTappedForMana. AddOneOfEachManaTypeProducedByLandEffectHandler opens its choice
only while that event is handled, so the activation is not parked and is recorded at once by
AbilityActivationService.recordRevertableManaActivation with only the land's own {G}{U}.
FixedManaColorThenEffectsContinuation.apply later adds the chosen mana without updating that record.
AbilityActivationService.revertManaActivations finds {G}{U} in the pool, removes it and untaps the land, and the third
mana remains. The land can be tapped again, so this can be repeated for more mana. Other abilities that ask for the type
of the additional mana through the same handler, such as Mana Flare's, should be affected too, as their choice is also
answered after the record is made.

The likely fix is to check for an open triggered mana choice after the land-tap event and either park the activation
until it is answered, so that the record includes the chosen mana, or leave the activation out of the undo window.

The failing test is in BarbflareGremlinTest: "Reversing a land tap doesn't leave the chosen additional mana in the
pool". It has not been run yet; the defect was found by reading the code.

---

## 654. A creature affected by both an attached toughness assignment effect, such as Bark of Doran's, and Narod, the Beige Flower always assigns combat damage equal to its mana value

**Found:** 2026-12-23, card review of ECL 6 (Bark of Doran).

Bark of Doran (ECL 6) says "As long as equipped creature's toughness is greater than its power, it assigns combat damage
equal to its toughness rather than its power." Narod, the Beige Flower (MB2 360) says "Each creature assigns combat
damage equal to its mana value rather than its power." The official ruling on Narod (2024-11-08) says that if multiple
effects attempt to modify how a creature assigns combat damage, that creature's controller chooses which effect applies.
A Grizzly Bears equipped with Bark of Doran is 2/3 with mana value 2, so while Narod is on the battlefield its
controller may have it assign 3 damage.

The engine assigns 2 damage without asking. GameQueryService.hasCompetingCombatDamageAssignmentEffects compares the mana
value effect only with toughness effects whose subject is the creature itself, every creature or the creatures its
controller controls. It doesn't look for an AssignCombatDamageWithToughnessEffect on an attached Equipment or Aura, so
CombatDamageService.askCombatDamageAssignmentModes never opens the choice. GameQueryService.getEffectiveCombatDamage
then returns the mana value before it reaches the checks for attached effects. Other cards with an attached toughness
effect that go through the same checks, such as Solid Footing, are affected in the same way.

The likely fix is to include attached effects in hasCompetingCombatDamageAssignmentEffects, using the same conditions as
getEffectiveCombatDamage: an effect with alwaysUseToughness always counts, and any other attached effect counts only
while the creature's toughness is greater than its power. The existing choice and the stored TOUGHNESS mode then handle
the rest.

The failing test is BarkOfDoranTest, "Controller may choose toughness when a mana value assignment effect also applies".
It has not been run yet; the failure is expected from reading the code.

---

## 655. An activated ability that targets a graveyard card can be activated while cards in graveyards can't be targeted, if its target is announced as a list

**Found:** 2026-12-23, card review of BLB 243 (Barkform Harvester).

Barkform Harvester (BLB 243) has "{2}: Put target card from your graveyard on the bottom of your library." Ground Seal
says "Cards in graveyards can't be the targets of spells or abilities." A player activating an ability must announce an
appropriate object for each target it requires (CR 601.2c, applied to activated abilities by CR 602.2b), and an
activation that can't comply with a step is illegal and is reversed (CR 602.2). With Ground Seal on the battlefield the
ability has no legal target, so it can't be activated and no mana is spent.

The engine accepts the activation when the target is announced in the request's list of target ids with the graveyard as
its zone. ActivationTargets.validatePermanentAbilityTargets then calls
TargetLegalityService.validateMultiTargetGraveyardAbility. Its ReturnCardFromGraveyardEffect branch checks that there is
exactly one card, that it is in the right graveyard and that it matches the filter, but it never asks
GameQueryService.canGraveyardCardsBeTargeted. The cost is paid and the ability goes on the stack, where
TargetLegalityService.isTargetCardLegalOnResolution finds the target illegal. The same activation announced with a
single target id is refused correctly, because it goes through TargetValidationService.validateSpec, which does ask.

The same branch also doesn't ask GameQueryService.isLandCardTargetRestricted, which TargetValidationService applies on
the single target path. Other effect branches of validateMultiTargetGraveyardAbility, such as the one for
ReturnTargetCardsFromGraveyardToHandEffect, don't check either restriction, so other abilities that announce a list of
graveyard cards are affected too. The documented Ground Seal entries concern casting spells, choosing modes of triggered
abilities, and resolution, not this activation check.

The likely fix is to refuse a non-empty target list at the start of validateMultiTargetGraveyardAbility when
canGraveyardCardsBeTargeted returns false, and to refuse any listed card for which isLandCardTargetRestricted is true.
An empty list must stay legal for abilities that allow zero targets.

The failing test is BarkformHarvesterTest, "Cannot be activated while cards in graveyards can't be targeted". It has not
been run yet.

---

## 656. A modal double-faced land played while an effect resolves always enters with its front face up

**Found:** 2026-12-23, card review of KHM 251 (Barkchannel Pathway // Tidechannel Pathway).

Barkchannel Pathway (KHM 251) is a modal double-faced card with a land on each face. A player playing a modal
double-faced card as a land chooses one of its faces that's a land before putting it onto the battlefield, and it enters
with that face up (CR 712.9). The card's rulings add that an effect that allows a player to play a specific modal
double-faced card lets them play it with whichever face they choose. If the card is exiled with Howltooth Hollow, whose
ability says "You may play the exiled card without paying its mana cost if each player has no cards in hand", the player
must be able to play it as Tidechannel Pathway.

The engine never asks for the face. MayCastHandlerService.handlePlayImprintedCardChoice creates a Permanent directly
from the physical card, so Barkchannel Pathway always enters. The other land plays made during a resolution do the same:
MayCastHandlerService.playLandFromLibrary, the graveyard land play in MayCastHandlerService, and
SpellCastingService.playLandFromExileDuringResolution, which calls selectedModalDoubleFacedLandFace with a fixed mode of
0. That last method is used for madness, suspended lands and accepted CastCardEffect.play offers of an exiled land.
Ordinary land plays from the hand, graveyard, exile and library top do honor the chosen face. All modal double-faced
cards with two land faces are affected.

These paths also decide whether the card is a land from its front face alone, so a card with a nonland front face and a
land back face is probably never offered as a land play either. That part was not tested and should be checked with the
fix.

The likely fix is one shared method for land plays during a resolution that collects the card's land faces that may be
played now, asks the player which one to play when there is more than one, and sets that face on the permanent as
SpellCastingService.playLand does. The land-play legality, the entry abilities and the land-played event should all use
the chosen face.

The failing test, added from reading the code and not run, is BarkchannelPathwayTest, "Playing the card as Howltooth
Hollow's ability resolves lets the player choose the face". It expects the player to be asked for a face after accepting
the play, before the land enters.

---

## 657. Baron Strucker, HYDRA Overlord doesn't trigger when another noncreature Villain its controller controls enters

**Found:** 2026-12-23, card review of MSH 88 (Baron Strucker, HYDRA Overlord).

Baron Strucker, HYDRA Overlord (MSH 88) says "Whenever another Villain you control enters, you may have it connive. Do
this only once each turn." It doesn't say "Villain creature". CR 109.2 says that a description using a subtype without
the word "card" means a permanent of that subtype on the battlefield, and CR 308.2 gives kindreds the same subtypes as
creatures. Firdoch Core (ECL 255) is a Kindred Artifact with changeling, which makes it every creature type (CR
702.73a), so Baron Strucker should trigger when it enters even though it isn't a creature. CR 701.50a has a permanent
connive, not only a creature, so Firdoch Core can connive and get the +1/+1 counter.

The BaronStruckerHYDRAOverlord constructor builds the trigger with Triggers.enters and a PermanentAllOfPredicate of
Triggers.CREATURE and PermanentHasSubtypePredicate(CardSubtype.VILLAIN). A Villain that isn't a creature as it enters
fails the first predicate, so no ability triggers and the player is never offered the connive. This is the same kind of
mistake as the Aether Charge entry (107), the April O'Neil entry (355) and the Avatar Enthusiasts entry (554), but in a
different card class that needs its own correction.

The likely fix is to pass only new PermanentHasSubtypePredicate(CardSubtype.VILLAIN) as the filter and remove
Triggers.CREATURE and the surrounding PermanentAllOfPredicate. No engine change should be needed.

The failing test is in BaronStruckerHYDRAOverlordTest: "Triggers when a noncreature Villain enters under your control".
It was not run during the review; the defect was confirmed by reading the code.

---

## 658. A cost that counts colored mana symbols among graveyard cards counts only the first half of a split card

**Found:** 2026-12-23, card review of MSH 87 (Baron Helmut Zemo).

Baron Helmut Zemo (MSH 87) has the boast cost "Exile any number of black cards from your graveyard with fifteen or more
black mana symbols among their mana costs." In every zone except the stack a split card has the characteristics of its
two halves combined (CR 709.4), and its mana cost is the combined mana costs of those halves (CR 709.4b). Unholy Annex
// Ritual Chamber, with {2}{B} and {3}{B}{B}, therefore has three black mana symbols in the graveyard. Together with
twelve Dark Rituals it pays the cost.

The engine counts one symbol for that card and refuses the activation, because it finds only thirteen.
CollectEvidenceCostHandler.value calls countColorSymbols on GameData.manaCostOf(card), which returns the card's stored
mana cost. FaceOracleMapper.toOracleData strips everything after the first half from that cost, and
toSplitCardOracleData keeps the value for the whole card. The mana value form of the same cost isn't affected, because
the combined mana value is stored separately. Entries 260, 506 and 603 describe other code that reads the first half's
stored cost, but their fixes don't touch this cost handler.

The likely fix is for CollectEvidenceCostHandler.value to add up the colored symbols of every half in
Card.getSplitHalves when the card is a split card. A shared query for the combined mana cost of a card off the stack
would also serve other counts of mana symbols among cards.

The failing test is BaronHelmutZemoTest, "Boast counts the black mana symbols of both halves of a split card". It has
not been run; the defect was confirmed by reading the code.

---

## 659. A copy of an adventurer card that an effect lets a player cast can't be cast as its Adventure

**Found:** 2026-12-23, card review of MSH 87 (Baron Helmut Zemo).

Baron Helmut Zemo (MSH 87) says "Copy those exiled cards. You may cast up to three of the copies without paying their
mana costs." The existence and values of an adventurer card's alternative characteristics are part of its copiable
values (CR 716.2b), and a player who plays an adventurer card chooses whether to play it normally or as an Adventure (CR
716.3). The official rulings on Foulmire Knight (2019-10-04) add that an effect that lets a player cast a spell without
paying its mana cost may be applied to the Adventure. A copy of Foulmire Knight may therefore be cast as Profane
Insight.

The engine casts the copy as the creature without asking. CopyImprintedCardAndMayCastCopyEffectHandler creates its
copies with CopySupport.createCardCopyToCast, which keeps the back face of a modal double-faced card but drops an
adventurer card's Adventure face and its AdventureCast casting option. ExileFreeCastQueueSupport.admittedFaces then
finds no Adventure and admits only the card itself. Even with the Adventure kept, admittedFaces would offer both faces
only for a card listed in GameData.pendingFreeCastEitherFaceIds, and queueCopiesForFreeCast never adds the copies to it.
Other cards that cast copies of adventurer cards through CopyImprintedCardAndMayCastCopyEffect use the same copy method.

The likely fix is for createCardCopyToCast to keep the Adventure as CopySupport.createCopyCardWithAdventure already
does, and for the copies to be registered through ExileFreeCastQueueSupport.offerFaces before they are queued, so the
caster chooses the face.

The failing test is BaronHelmutZemoTest, "A copy of an adventurer card may be cast as its Adventure". It has not been
run; the defect was confirmed by reading the code.

---

## 660. An ability that copies the cards exiled for its cost and lets its controller cast the copies skips a card that left exile before it resolved

**Found:** 2026-12-23, card review of MSH 87 (Baron Helmut Zemo).

Baron Helmut Zemo (MSH 87) exiles black cards from the graveyard as its boast cost, and the ability then says "Copy
those exiled cards." The cards are not targets. An effect that needs information from a specific object uses that
object's last known information if it is no longer in the public zone it was expected to be in (CR 608.2h). If one of
the exiled cards is put into its owner's graveyard in response, for example with Pull from Eternity, the ability must
still copy it as it last existed in exile and offer that copy with the others.

The engine offers no copy of that card. CopyImprintedCardAndMayCastCopyEffectHandler.offerCopiesOfSubjectCards asks
SubjectResolutionService.cardsToDuplicate for the cards. That method has last known information branches for several
subjects but none for CardSubject.ExiledAsCost, which falls through to locatedCards.
SubjectResolutionService.exiledAsCost then looks up each recorded id with GameData.findExiledCard and drops a card that
is no longer in exile.

Entry 596 describes the same symptom for Back from the Brink, but its fix doesn't reach this ability. That fix is in
CreateTokenCopyOfCardEffectHandler and reads StackEntry.exiledCostCardSnapshot, which holds one card. For Zemo's cost,
ActivatedAbilityExecutionService.PaidCosts.of records only the ids of the exiled cards, which AbilityStackEntryFactory
stores in activatedAbilityExiledCardIds, so the stack entry has no snapshot to fall back to.

The likely fix is to record the cards themselves on the stack entry when a cost exiles several, and to give
cardsToDuplicate a branch for ExiledAsCost that uses the recorded card, located in exile, when it has left that zone.
The subject itself should keep naming only cards still in exile for effects that move or play them, because a card that
has changed zones is a new object (CR 400.7).

The failing test is BaronHelmutZemoTest, "Boast still copies an exiled card that left exile before the ability
resolved". It has not been run; the defect was confirmed by reading the code.

---

## 661. Barret, Avalanche Leader can't choose an Equipment that is also a Rebel for both targets of its beginning of combat ability

**Found:** 2026-12-23, card review of FIC 79 (Barret, Avalanche Leader).

Barret, Avalanche Leader (FIC 79) says "At the beginning of combat on your turn, attach up to one target Equipment you
control to target Rebel you control." The ability uses the word "target" in two places, so the same object can be chosen
once for each of them as long as it fits both (CR 115.3, and CR 601.2c applied to triggered abilities by CR 603.3d).
With Maskwood Nexus on the battlefield, an unattached Lizard Blades is an Equipment and a creature of every creature
type, so it is a legal choice for both targets. The ability then resolves without moving it, because an Equipment can't
equip itself (CR 301.5c, 701.3b), but the choice of targets is legal.

The engine doesn't offer it. ETBTokenTargetService.groupTargets removes every permanent for which targetAlreadyChosen
returns true, and that method rejects a target chosen for an earlier group unless Card.isAllowSharedTargets() is set.
The BarretAvalancheLeader constructor declares its two target groups but never sets that flag, so after Lizard Blades is
chosen as the Equipment it is missing from the Rebel choices.

The likely fix is to call setAllowSharedTargets(true) in the BarretAvalancheLeader constructor, as other cards with
overlapping target restrictions do. The attachment itself needs no change, because EquipSupport.canAttach already
refuses to attach a permanent to itself. The documented defect of Auriok Windwalker and Brass Squire is similar, but it
concerns the separate flag on their activated abilities, so fixing those cards doesn't fix this one.

The failing test is BarretAvalancheLeaderTest, "An Equipment that is also a Rebel can be chosen for both targets and
does not attach to itself". It has not been run; the defect was confirmed by reading the code.

---

## 662. Barrensteppe Siege's Mardu trigger does nothing if the Siege becomes a copy of another permanent before the ability resolves

**Found:** 2026-12-23, card review of TDM 171 (Barrensteppe Siege).

Barrensteppe Siege (TDM 171) says "Mardu — At the beginning of your end step, if a creature died under your control this
turn, each opponent sacrifices a creature of their choice." Under CR 614.12c an anchor word means that the permanent has
the ability as long as that word was chosen as it entered. The choice therefore decides only whether the Siege has the
ability when the end step begins. The intervening "if" that CR 603.4 checks again on resolution is only "if a creature
died under your control this turn". Once the ability has triggered, it exists on the stack independently of its source
(CR 113.7a), so it must resolve whatever the Siege has become since.

The BarrensteppeSiege constructor registers the ability with TriggerOptions.DEFAULT.withInterveningIf(new
AllOf(List.of(new SourceHasChosenMode("Mardu"), new CreatureDiedUnderYourControlThisTurn()))). The chosen mode is
therefore checked again as the ability resolves. ConditionEvaluationService.sourcePermanent prefers the live permanent
to its last known information, and the SourceHasChosenMode case reads the modes through Permanent.choicesFor, which
looks them up under the copy scope of the permanent's current card. PermanentCopierService.applyCloneCopy gives the copy
a new copy scope, so after Mirrorform turns the Siege into a copy of a creature the lookup finds no mode. The condition
fails and no opponent sacrifices anything. A Siege that has left the battlefield is not affected, because its last known
information is used.

The likely fix is to register the mode as an event condition and keep only the death check as the intervening "if":
TriggerOptions.DEFAULT.withEventCondition(new SourceHasChosenMode("Mardu")).withInterveningIf(new
CreatureDiedUnderYourControlThisTurn()). The Siege's own Abzan ability and the triggered abilities of the other cards
that use SourceHasChosenMode already use an event condition for the mode, apart from Ainok Guide, which has its own
entry. This is similar to the entry about the level 2 and level 3 abilities of Classes, but it concerns a different
condition and card.

The failing test is BarrensteppeSiegeTest, "Mardu trigger still resolves if the Siege became a copy of another permanent
after it triggered".

---

## 663. The cost of exiling the top creature card of your graveyard skips a card that is a creature card only because of an effect, such as Grist

**Found:** 2026-12-23, card review of WTH 61 (Barrow Ghoul).

Barrow Ghoul (WTH 61) says "At the beginning of your upkeep, sacrifice this creature unless you exile the top creature
card of your graveyard." Grist, the Hunger Tide (MH2 202) is a 1/1 Insect creature in addition to its other types as
long as it isn't on the battlefield, and its 2021-06-18 rulings say that it is a creature card in the graveyard. With
Grist put into the graveyard after Benalish Infantry, Grist is the top creature card and must be the one exiled.

The engine exiles Benalish Infantry instead. When Grist is the only creature card in the graveyard, the engine judges
the cost unpayable and sacrifices Barrow Ghoul without asking. ExileTopCardOfGraveyardCostHandler.top, which canPay,
candidates, validate and pay all use, looks for the required type with card.hasType. That reads only the card's own type
line and ignores BecomeCreatureOutsideBattlefieldEffect, card types granted to graveyard cards by other permanents and
perpetual card types. Circling Vultures uses the same kind of cost and has the same upkeep ability. This is the same
kind of mistake as entries 156, 241, 493, 560 and 607, but in a different class and for a different mechanic, so fixing
those doesn't fix this one.

The likely fix is to use GameQueryService.cardHasType in that method, with the game data and the payer as the
graveyard's owner, or to pass a CardTypePredicate to GraveyardCardPaymentSupport.graveyardCards, which already evaluates
it that way. GraveyardArrangementService.arrangeableCards makes the same printed type check when it decides which
simultaneously arriving cards the owner may order, so it should be changed along with it. Otherwise the owner isn't
offered the order of Grist and another creature card.

The failing test is BarrowGhoulTest, "Grist on top of the graveyard is the top creature card and is the one exiled". It
was not run during the review; the defect was confirmed by reading the code.

---

## 664. Undercity's Trap! room lets the venturing player move to Catacombs, though it leads only to Archives

**Found:** 2026-12-23, card review of AFR 218 (Barrowin of Clan Undurr).

Undercity's Oracle text (TCLB 20) says "Trap! — Target player loses 5 life. (Leads to: Archives)". Only Arena leads to
both Archives and Catacombs. A player who ventures into the dungeon moves their venture marker to an adjacent room by
following an arrow that points away from the current room (CR 701.49b), so from Trap! the marker must go to Archives
with no choice. This applies to any venture by a player already in Undercity, including the one from Barrowin of Clan
Undurr's enters ability.

Dungeon.nextRooms handles rooms 3 (Trap!) and 4 (Arena) of UNDERCITY in one case that returns rooms 6 and 7.
VentureIntoDungeonEffectHandler.resolve therefore sees two outgoing arrows from Trap! and prompts the player to choose
between Archives and Catacombs. Choosing Catacombs is accepted and creates the 4/1 Skeleton.

The likely fix is to split that case in Dungeon.nextRooms, so that room 3 returns only room 6 and room 4 keeps returning
rooms 6 and 7.

The failing test is BarrowinOfClanUndurrTest, "Venturing from Undercity's Trap! room leads only to Archives (CR
701.49b)". It has not been run yet.

---

## 666. Basri, Devoted Paladin's -6 doesn't give flying to Basri himself while he is a creature

**Found:** 2026-12-23, card review of M21 320 (Basri, Devoted Paladin).

Basri, Devoted Paladin (M21 320) has "-6: Creatures you control get +2/+2 and gain flying until end of turn." The
wording is not "other creatures", so both parts apply to Basri if he is a creature as the ability resolves. The set of
affected objects is determined when the continuous effect begins (CR 611.2c). This can happen when Luxior, Giada's Gift
(SNC 240) is attached to him: he is then a creature and not a planeswalker, and his loyalty abilities can still be
activated. With seven loyalty counters he stays on the battlefield with one counter after paying the cost, and should
become a 3/3 with flying.

The engine gives him +2/+2 but not flying. The BasriDevotedPaladin constructor builds the boost with
BoostEffect.creaturesYouControl(2, 2), which includes the source, but builds the keyword grant as a GrantKeywordEffect
with the subject Subjects.otherCreaturesYouControl(). That subject carries the "not the source" restriction, so
GrantKeywordEffectHandler.resolveSet leaves Basri out of the permanents it grants flying to.

The likely fix is to use Subjects.creaturesYouControl() for the flying grant in the BasriDevotedPaladin constructor. No
engine change should be needed. This is the same kind of mistake as the At Knifepoint and Aven Wind Guide entries, but
in a different card class that needs its own fix.

The failing test is BasriDevotedPaladinTest, "-6 gives Basri +2/+2 and flying while he is a creature". It was not run
during the review; the defect was confirmed by reading the code.

---

## 667. Basri, Tomorrow's Champion's cycling trigger doesn't give hexproof and indestructible to noncreature Cats

**Found:** 2026-12-23, card review of DFT 3 (Basri, Tomorrow's Champion).

Basri, Tomorrow's Champion (DFT 3) says "When you cycle this card, Cats you control gain hexproof and indestructible
until end of turn." It doesn't say "creatures". CR 109.2 says that a description using a subtype without the word "card"
means a permanent of that subtype on the battlefield, and CR 308.2 gives kindreds the same subtypes as creatures.
Firdoch Core (ECL 255) is a Kindred Artifact with changeling, which makes it every creature type (CR 702.73a), so it
gains both keywords even while it isn't a creature. The set of affected objects is fixed when the effect begins (CR
611.2c), so it must keep them if its own ability makes it a creature later that turn.

The BasriTomorrowsChampion constructor registers the grant as a GrantKeywordEffect whose subject is
Subjects.creaturesYouControl(), narrowed by PermanentHasSubtypePredicate(CardSubtype.CAT). That subject requires a
creature, so GrantKeywordEffectHandler.resolveSet skips a noncreature Cat. This is the same kind of mistake as entries
228 (Along the Crooked Way) and 586 (Azlask, the Swelling Scourge), but in a different card class.

The likely fix is to use Subjects.permanentsYouControl() with the same Cat filter in the BasriTomorrowsChampion
constructor. resolveSet already accepts any set of permanents, so no engine change should be needed.

The failing test is in BasriTomorrowsChampionTest: "Cycling protects a noncreature Cat, which keeps the protection when
it becomes a creature". It was not run during the review; the defect was confirmed by reading the code.

---

## 668. An enters ability that counts the kind of mana spent to cast its permanent reads it by card id, so an additional trigger counts none and a flickered permanent counts mana spent on its earlier self

**Found:** 2026-12-23, card review of LCI 5 (Bat Colony).

Bat Colony (LCI 5) says "When this enchantment enters, create a 1/1 black Bat creature token with flying for each mana
from a Cave spent to cast it." An ability of a permanent can reference what mana was spent to cast the spell that became
that permanent (CR 400.7d), and a permanent that leaves and returns is a new object with no memory of its previous
existence (CR 400.7). If an effect makes the ability trigger an additional time (CR 603.2d), as Elesh Norn, Mother of
Machines (ONE 10) does, each instance must count the same mana: with two mana from Caves spent, the two instances create
four Bats in total. If Bat Colony is flickered with Flicker of Fate (THB 16) in response to its enters ability, the
ability of the returned Bat Colony must create no Bats, and the original ability must still create two.

The engine creates two Bats in total with Elesh Norn. SpellCastingService.recordSpentManaSources stores the number in
GameData.spellCastCaveManaSpent under the card's id, and AmountEvaluationService reads it by that id when the ability
resolves. EffectResolutionService.resolveEffects then clears the record at the end of the first triggered ability whose
source is that card, because isAbilityOfSpellStillOnStack only looks for the spell itself. The second instance therefore
reads 0. In the flicker case the returned permanent has the same card id, so its ability, which resolves first, reads
the old payment and creates two Bats, and the original ability then reads 0.

The snow, Treasure, artifact and Desert mana counts are stored, read and cleared in the same way, so other permanents
whose enters abilities use those counts are exposed to the same defect. Mana spent by color is already handled correctly
when the permanent has it: StackResolutionService.createEnteringPermanent copies it to the permanent, and
AmountEvaluationService.colorManaPairsSpentToCast reads it from there. Entry 395 describes a related stale record, for a
spell that was countered, but its proposed fix would not correct either case here.

The likely fix is to record the Cave, snow, Treasure, artifact and Desert mana on the permanent in
createEnteringPermanent, as is done for the mana spent by color, and to have the amounts and conditions read it from the
source permanent or its last-known snapshot. The record by card id would then be used only while the spell is on the
stack.

The failing tests are in BatColonyTest: "When its enters ability triggers an additional time, each instance creates a
Bat for each Cave mana" and "Flickered in response to its enters ability, only the original ability counts the Cave
mana". They were not run during the review; the defect was confirmed by reading the code.

---

## 669. A copy of a sunburst spell enters with counters for the colors of mana spent on the original spell

**Found:** 2026-12-23, card review of 5DN 105 (Baton of Courage).

Baton of Courage (5DN 105) has sunburst: it enters with a charge counter on it for each color of mana spent to cast it
(CR 702.44a). Sunburst adds counters only if colored mana was spent on the object's costs (CR 702.44b). A copy of a
spell isn't cast, and mana spent on the original isn't carried over to it, as the Dawnglow Infusion example in CR 707.10
shows. If a player casts Baton of Courage with white, blue and black mana and copies the spell with Lithoform Engine
(ZNR 245), the original must enter with three charge counters and the token with none.

The engine gives the token three counters as well. SpellCastingService.recordManaSpent stores the number of colors spent
as the X value of the stack entry when the mana cost has no {X}. CopySupport.createCopyStackEntry then passes that X
value to the copy. It sets the value to 0 only for a card with the converge keyword or an X set by a cast trigger, and
does not check for sunburst. When the copy resolves, StackResolutionService passes the entry's X value to the
battlefield entry, and BattlefieldPlacementService.applyEnterWithCountersEffect uses it because Baton of Courage's
EnterWithCountersEffect counts a plain XValue without the countColorsSpent flag. Clearwater Goblet, Opaline Bracers,
Infused Arrows and Pentad Prism are built the same way and are affected too. Engineered Explosives sets the flag and
reads the count by card id, so its copy does not take this path.

The likely fix is for CopySupport.createCopyStackEntry to also use 0 for a spell with sunburst whose mana cost has no
{X}; a sunburst spell with a real {X} must keep its chosen X. Alternatively, the sunburst cards could set
countColorsSpent on their EnterWithCountersEffect as Engineered Explosives does, but they would then also be exposed to
the stale count described in entry 395 until that is fixed.

The failing test is in BatonOfCourageTest: "A copy of the spell enters without charge counters because no mana was spent
to cast it". It was not run during the review; the defect was confirmed by reading the code.

---

## 670. Batroc the Leaper's enters ability can't target a battle

**Found:** 2026-12-23, card review of MSC 49 (Batroc the Leaper).

Batroc the Leaper (MSC 49) says "When Batroc enters, he deals damage equal to his power to each of up to X targets,
where X is the number of times he was kicked." CR 115.4 says that when an ability that refers to damage requires "any
target", "two targets" or similar rather than "target [something]", these targets may be creatures, players,
planeswalkers, or battles. A battle is therefore a legal target for Batroc's ability.

The BatrocTheLeaper constructor declares the target group with an AnyTargetPredicateTargetFilter whose permanent
predicate lists only PermanentIsCreaturePredicate and PermanentIsPlaneswalkerPredicate.
ETBTokenTargetService.matchesPermanentTargetFilter checks each candidate permanent against that filter as the ability is
put on the stack, so a battle is never offered and choosing one is rejected.

The likely fix is to add PermanentIsBattlePredicate to the PermanentAnyOfPredicate in the constructor, as
BogardanHellkite does for its "any number of targets", and to correct the filter's error message. The damage effect,
DealDamageEffect.toEachTarget without a target filter, needs no change to its own target declaration.

The failing test is BatrocTheLeaperTest, "Batroc can deal damage to a battle". It was added without being run.

---

## 671. A block created by an effect or by a creature entering the battlefield blocking does not spread to the rest of the attacking band

**Found:** 2026-12-23, card review of 5ED 353 (Battering Ram).

If an attacking creature becomes blocked by a creature, each other creature in the same band becomes blocked by that
same blocking creature (CR 702.22h). If one member of a band would become blocked due to an effect, the entire band
becomes blocked (CR 702.22i). Battering Ram (5ED 353) says "Whenever this creature becomes blocked by a Wall, destroy
that Wall at end of combat." If the Ram attacks in a band with Giant Spider and Balduvian Warlord makes a Wall block
that Giant Spider, the Wall must also block the Ram, and the Ram's ability must trigger.

The engine makes the Wall block only the chosen attacker. CombatBlockService applies the band rule only to declared
blocks, through applyBandSharedBlocking and addBandMatesOfBlockedAttackers. CombatBlockService.applyBlockFromEffect,
used by Balduvian Warlord, False Orders and other effects that create or swap blocks, records and emits a block for the
single attacker it is given and never reads its band id. CombatBlockService.markTokenAsBlocking does the same for
creatures that enter the battlefield blocking. CombatBlockService.makeAttackingCreatureBlockedWithoutBlockers likewise
marks only the one attacker as blocked when an effect makes it blocked without a blocker. The other band members
therefore stay unblocked if nothing else blocks them, deal their combat damage to the defending player, and miss their
"becomes blocked" abilities.

The likely fix is for all three methods to extend the block to every other attacking creature with the same band id. The
first two should add the blocker to each member it isn't already blocking and emit the block for each, with the newly
blocked state judged separately for each member. The third should mark each member that isn't blocked yet and fire its
"becomes blocked" triggers. The added blocks must bypass block legality, as applyBandSharedBlocking already does for
declared blocks. Effects that swap blocks must not add the same pair twice.

The failing test is BatteringRamTest, "An effect that makes a Wall block another member of Battering Ram's band also
makes it block the Ram". It has not been run yet; the defect was found by reading the code. The entering-blocking and
blocked-without-a-blocker cases have no test yet.

---

## 672. A "for each player, exile up to one target permanent that player controls" Saga chapter exiles nothing when one of its targets changes controller, and still exiles a lone target that did

**Found:** 2026-12-23, card review of CMM 719 (Battle at the Helvault).

Battle at the Helvault (CMM 719) says "For each player, exile up to one target non-Saga, nonland permanent that player
controls until this Saga leaves the battlefield." Each target is tied to the player who controlled it when it was
chosen. The official ruling for Decoy Gambit, which uses the same kind of wording, says that a targeted creature that
changes controller is no longer a legal target. Under CR 608.2b an illegal target isn't affected, but the ability still
resolves for its other targets. If the Saga's controller targets their own creature and an opponent's creature and then
takes control of the second one with Ray of Command, the first must be exiled and the second must stay. If the
opponent's creature was the only target, nothing is exiled.

The engine gets both cases wrong. TargetLegalityService.isTargetIllegalOnResolutionInScope first compares the current
controllers of all targets when the card has MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER. If two targets now have
the same controller it returns true for the whole entry, so the chapter doesn't resolve and the target that is still
legal isn't exiled. With a single target that comparison finds no duplicate. The later check against
StackEntry.getTargetControllersAtCast has nothing to compare, so the creature that changed controller is exiled anyway.
That map is filled only by SpellCastingService for cards with targetControllersFixedAtCast, which only Decoy Gambit
sets, and by CastStepMultiChoiceContinuation. TriggeredAbilityQueueService.processNextSagaChapterMultiTarget never fills
it when it finishes a chapter ability.

The likely fix is to record each chosen permanent's controller in getTargetControllersAtCast when a chapter ability with
this wording is finished, and to set the card's targetControllersFixedAtCast flag. The early duplicate-controller check
must then be skipped for entries whose target controllers are fixed, so that only the moved target is marked illegal.
Decoy Gambit itself goes through the same early check. The other cards with the constraint should be sorted by wording:
"for each player" or "for each opponent" needs the fixed controllers, while "controlled by different players", such as
Run Away Together, should keep the current comparison.

The failing tests are in BattleAtTheHelvaultTest: "A target that changed controller isn't exiled, but the other player's
target still is" and "A single target that changed controller before resolution isn't exiled". They were not run during
the review; the defect was confirmed by reading the code.

---

## 673. Battle for Bretagard's chapter III compares tokens by their printed names, ignoring names set by effects and face-down status

**Found:** 2026-12-23, card review of KHM 203 (Battle for Bretagard).

Chapter III of Battle for Bretagard (KHM 203) says "Choose any number of artifact tokens and/or creature tokens you
control with different names. For each of them, create a token that's a copy of it." Objects have different names only
if each of them has at least one name and no two of them have a name in common (CR 201.2b). An effect that sets an
object's name makes it lose any names it had and have only the specified name (CR 612.8), and a face-down permanent has
no characteristics other than those listed by what made it face down (CR 708.2). With two Elf Warrior tokens, one of
them enchanted with Witness Protection and so named Legitimate Businessperson, both may be chosen. Two tokens that are
both enchanted with Witness Protection may not be chosen together.

The engine does the opposite in both cases. ParkedEntryMultiChoiceContinuation.validate collects
permanent.getCard().getName() for each chosen token, and
CreateTokenCopiesOfChosenDistinctControlledTokensEffectHandler.completeChoice filters the choices again by the same
printed name. Neither reads the layered name or checks whether the token is face down, so two face-down tokens with
different hidden names are also accepted together although neither has a name, and a refused choice can reveal that
hidden names match.

The likely fix is for both methods to read the name through GameQueryService.getEffectiveName and to refuse a choice of
two or more tokens when one of them has no name. The copies must still use the copiable values, as they do now, because
a name set by such an effect isn't copied (CR 707.2). This has the same shape as entry 213, but that entry is about
AmountEvaluationService.countDistinctPermanentNames, which this card doesn't use.

The failing tests are in BattleForBretagardTest: "Chapter III can copy two Elf Warrior tokens when Witness Protection
has renamed one of them" and "Chapter III can't copy two tokens that Witness Protection has given the same name". They
were not run during the review; the defect was confirmed by reading the code.

---

## 674. Battle Cry Goblin's activated ability doesn't give haste to noncreature Goblins

**Found:** 2026-12-23, card review of AFR 132 (Battle Cry Goblin).

Battle Cry Goblin (AFR 132) says "{1}{R}: Goblins you control get +1/+0 and gain haste until end of turn." It doesn't
say "creatures". CR 109.2 says that a description using a subtype without the word "card" means a permanent of that
subtype on the battlefield, and CR 308.2 gives kindreds the same subtypes as creatures. Firdoch Core (ECL 255) is a
Kindred Artifact with changeling, which makes it every creature type (CR 702.73a), so it gains haste even while it isn't
a creature. The set of affected objects is fixed when the effect begins (CR 611.2c), so if its own ability makes it a
creature later that turn it must still have haste, and can attack even if it came under its controller's control that
turn (CR 702.10b).

The BattleCryGoblin constructor registers the grant as a GrantKeywordEffect whose subject is
Subjects.creaturesYouControl(), narrowed by PermanentHasSubtypePredicate(CardSubtype.GOBLIN). That subject requires a
creature, so GrantKeywordEffectHandler.resolveSet skips a noncreature Goblin. This is the same kind of mistake as
entries 228 (Along the Crooked Way) and 667 (Basri, Tomorrow's Champion), but in a different card class.

The likely fix is to use Subjects.permanentsYouControl() with the same Goblin filter for the haste grant in the
BattleCryGoblin constructor. resolveSet already accepts any set of permanents, so no engine change should be needed for
the haste. The +1/+0 half of the ability has the defect that entry 81 describes and should be corrected with that entry,
because BoostEffectHandler.resolve also skips permanents that aren't creatures.

The failing test is in BattleCryGoblinTest: "A noncreature Goblin gains haste and keeps it when it becomes a creature".
It was not run during the review; the defect was confirmed by reading the code.
