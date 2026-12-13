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
