# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 8. A granted static ability's layer-6 part applies at the grant's timestamp, not the later of the two

**Found:** 2026-12-07, refactors entry 16 C119 (folding the KHM Runes onto `GrantEffectEffect`)

**Problem.** `LayerSystemService.applyL6Instance` applies a granted static ability's layer-6 part (for example the
keyword of a `StaticBoostEffect` that an Aura grants an Equipment) at the grant's timestamp. CR 613.7a gives such an
effect the timestamp of the object the ability is on or of the effect that created the ability, whichever is later, and
when the object gets a new timestamp, the granted ability's effects get new timestamps too, keeping their relative order.
CR 613.7a's own example is this case: Rune of Flight on Colossus Hammer ("equipped creature gets +10/+10 and loses
flying"). When the Hammer becomes attached to a creature (a new timestamp, CR 613.7e), the Hammer's "loses flying"
applies first and then the Rune's granted flying, so the creature flies. The engine removes flying. This was already wrong
with the old Rune handlers, so it is not a regression from C119. C119's analysis found it; no test reproduces it yet.

**Needs.** Slot a granted instance into the layer-6 timestamp order by the later of the holder's and the grant's
timestamps, re-stamped with the holder (keeping relative order), instead of applying it inline at the grant's timestamp.
See `agent-docs/LAYER_SYSTEM.md` §8. Add the CR 613.7a example as a test (Rune of Flight + Colossus Hammer, re-equipped).
