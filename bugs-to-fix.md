# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 1. A library free cast of a "target opponent" spell offers its caster as a target

**Status:** open · **Found:** 2026-12-09, doing missing-features-to-do.md entry 83: the target prompt of Blood Tribute cast
free by Djinn of Wishes (`BloodTributeTest$FreeCast`) listed its caster's id among the valid targets

**Failing tests:**
- None yet. Add to `BloodTributeTest$FreeCast`: choosing its caster as the target of a Djinn of Wishes cast is refused, and the
  prompt offers only the opponent.

**What the rules require.** CR 601.2c: the caster chooses a legal target for each target the spell requires; "target opponent"
can't be its controller. `LibraryChoiceHandlerService.computeCastWithoutPayingTargets` builds the `LibraryCastSpellTarget`
candidates; the player candidates don't seem to apply the spell's player filter. Sure of the prompt, not of the cause.

## 2. A cast from exile pays its costs before it checks its targets

**Status:** open · **Found:** 2026-12-10, doing missing-features-to-do.md entry 83: a kicked Falling Timber cast from exile
with one target sacrificed its land, then was refused for having too few targets

**Failing tests:**
- None yet. Add to `FallingTimberTest$KickedFromExile` (or any exile-castable targeted spell): an unkicked Falling Timber cast
  from exile with a play permission and two targets is refused, and its mana stays in the pool.

**What the rules require.** CR 601.2h: a cast either completes or leaves the game state untouched; the engine's invariant is
"validate everything before paying anything" (agent-docs/architecture/casting-stack.md). In
`SpellCastingService.playCardFromExileInternalOnce` the target checks (`validateMultiSpellTargets`, `validateSpellTargeting`,
`validateSpellTargetOnStack`) run after the mana payment, `payExileCounterCost` and `payAdditionalCosts`, so a refused target
keeps whatever was paid. A kicked cast whose kicker adds targets is now checked before payment; every other cast isn't.
