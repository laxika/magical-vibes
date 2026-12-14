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
