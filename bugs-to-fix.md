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
