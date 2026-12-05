# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 1. An illegally attached Aura goes to its controller's graveyard, not its owner's

**Found:** 2026-12-05, review of `AuraAttachmentService`

**Problem.** In `AuraAttachmentService.enforceAttachmentLegality`, the `PUT_INTO_GRAVEYARD` branch passes the
battlefield list's player (`playerId`, the controller) as the owner. It does this both to
`emitSweptDeparture(gameData, p, playerId, playerId, ...)` and to
`graveyardService.addCardToGraveyard(gameData, playerId, ...)`. `addCardToGraveyard` does not redirect to the card's
owner, so the Aura lands in whichever graveyard it is given. An Aura controlled by someone other than its owner, for
example one taken with a "gain control of target enchantment" effect, goes to the wrong graveyard when it becomes
illegally attached. One way this happens is when the enchanted creature gains protection from the Aura's color. That
breaks CR 704.5m ("put into its owner's graveyard") and CR 400.3. The departure event also reports the wrong owner.

**Needs.** Resolve the owner the way the orphan path in `removeOrphanedAuras` already does: `gameData.stolenCreatures`,
then `p.getOriginalCard().getOwnerId()`, then the controller. Use that owner for both the departure event and the
graveyard move. Extract one helper so the two sweeps can't drift apart again. Add a test that steals an Aura, makes its
attachment illegal, and asserts it ends up in its owner's graveyard.

## 2. An illegally attached Aura ignores its "exile it if it would leave the battlefield" replacement

**Found:** 2026-12-05, review of `AuraAttachmentService`

**Problem.** The `PUT_INTO_GRAVEYARD` branch of `AuraAttachmentService.enforceAttachmentLegality` always calls
`graveyardService.addCardToGraveyard`, and that method never reads `Permanent.isExileIfLeavesBattlefield`. The orphan
path in `removeOrphanedAuras` does check the flag and exiles the Aura instead. An Aura that Storm Herald (`THB` 156)
returned carries the replacement "If those Auras would leave the battlefield, exile them instead of putting them
anywhere else" (CR 614.1a). If that Aura becomes illegally attached, for example because the creature gains protection
or stops being a creature, it goes to the graveyard instead of exile. Each departure event's destination is corrected
when the card arrives in exile (`RulesEventLog.consumeDeparture`), so only the move itself needs fixing.

**Needs.** Check `isExileIfLeavesBattlefield` in the legality sweep before the graveyard move, as the orphan path does,
but don't copy the orphan path's `hasLostAllAbilities` guard (see entry 3). Exile the Aura to its owner's exile (see
entry 1) and skip the graveyard bookkeeping (`markUnattachedAuraPutIntoGraveyard`, the oil-counter record, the
`removals` entry). Ideally both sweeps share one "remove this Aura" routine. Add a Storm Herald test in which a
returned Aura becomes illegally attached and is exiled.

## 3. "Exile it if it would leave the battlefield" is switched off when the permanent loses all its abilities

**Found:** 2026-12-05, follow-up to entry 2

**Problem.** Two removal paths skip the replacement whenever `gameQueryService.hasLostAllAbilities` is true:
`PermanentRemovalService.exileReplacementAppliesInScope`, which every ordinary destroy, sacrifice or bounce goes
through, and the orphan path in `AuraAttachmentService.removeOrphanedAuras`. The guard came in with the
lost-ability sweep in `3e294217f70` and was copied into the orphan path in `a7ec4a948e2`. One flag,
`Permanent.exileIfLeavesBattlefield`, is set from three kinds of source, and the guard is right for only one of them:

- **Replacement created by the resolving spell or ability, not an ability of the permanent.** The guard is wrong here.
  This covers unearth (CR 702.84a: Sedris and Mishra's granted unearth, Salvation Colossus), Whip of Erebos, Gruesome
  Encore, Isareth the Awakener, Kheru Lich Lord, Moira and Teshar, Dreams of the Dead and Storm Herald. The official
  rulings for Whip of Erebos and Sedris say "neither of the 'exile' abilities is granted to that creature. If that
  creature loses all its abilities, … if it would leave the battlefield, it is still exiled instead." Today a Whip of
  Erebos creature that gets hit by Imprisoned in the Moon and is then destroyed goes to the graveyard instead of exile.
- **Ability granted by quoted text ("It gains 'If this creature would leave the battlefield, exile it instead…'").**
  This covers Geth, Thane of Contracts, Llanowar Greenwidow, Realmbreaker, the Invasion Tree and Spirit-Sister's Call.
  The ability is applied in layer 6 in timestamp order (CR 613.1f, 613.7). A "loses all abilities" effect with an
  earlier timestamp (Humility already on the battlefield) doesn't remove it; one with a later timestamp does. The flag
  has no timestamp, so the guard drops the ability in both cases. Elemental Expressionist's until-end-of-turn grant
  goes through `GrantExileIfLeavesBattlefieldUntilEndOfTurnEffect` with `grantedAbilitySurvivesRemoval` and is
  already right.
- **Printed ability.** This is Personal Decoy (`MB1` 96, through `ExileIfLeavesBattlefieldEffect`). The guard is right
  here: losing all abilities turns the replacement off.

**Needs.** Record which kind of source set the flag, and the grant's timestamp for the "it gains" kind. Then: never
check lost abilities for replacements from a resolving effect; use `grantedAbilitySurvivesRemoval` with the grant
timestamp for granted abilities; keep `hasLostAllAbilities` for printed ones. Apply this in both removal paths and in
the legality sweep fix from entry 2. Add tests: Whip of Erebos plus a lose-all-abilities effect, then destroy, is
exiled; Geth with Humility already out is exiled; Geth with Humility arriving later goes to the graveyard; Personal
Decoy that has lost its abilities goes to the graveyard.

## 4. A special action with only a mana cost skips its timing and activation-limit checks

**Found:** 2026-12-05, review of `AbilityActivationService`

**Problem.** In `AbilityActivationService.activateAbilityInternalImpl`, a special action whose effects include no
`CostEffect` takes a fast path. It checks only the mana, pays it, calls
`ActivatedAbilityExecutionService.performSpecialAction` and returns. It never reaches `validateActivationLegality`,
whose special-action branch is the only place that calls `validateTimingRestrictions` and
`validateActivationLimitPerTurn` for special actions (and checks owner-only activation). Nothing upstream fills the
gap: `GameService` only checks priority. `canActivateAbility` does run the validator, so the client probably won't
offer the action at the wrong time, but the server accepts it if asked directly. Lazier Goblin (`MB1` 56) is affected
today: its Motivate is `ActivationTimingRestriction.SORCERY_SPEED` ("Motivate only as a sorcery") but can be paid in
the beginning of combat step, on the opponent's turn, or with spells on the stack. Special actions that carry a
`CostEffect` (Damping Engine, Lost in Thought, Volrath's Curse) take the normal path and are validated.

**Needs.** Run the special-action legality checks (timing, activation limit, owner-only) before the fast path pays
anything, for example by calling `validateActivationLegality` first or pulling its special-action branch into a
helper both paths use. Add a Lazier Goblin test that Motivate is refused outside a main phase with an empty stack, and
leaves the mana pool untouched.
