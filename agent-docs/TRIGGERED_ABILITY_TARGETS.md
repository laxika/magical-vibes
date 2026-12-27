# Targets of triggered abilities

How a triggered ability's targets are declared and chosen. Spell and activated-ability targets are
validated on their own path (`TargetValidationService`, `ValidTargetService`, `TargetLegalityService`):
see `EFFECTS_INDEX.md` § "Effect targeting declarations".

## When they are chosen

A triggered ability is one object on the stack (CR 603.3). Its mode is announced (CR 603.3c) and its
targets are chosen (CR 603.3d) as it is put on the stack, never as it resolves. The stack door,
`TriggeredAbilityStackService` (`service/trigger/pipeline/`), does both for every ability the pipeline
matched (`RulesEventPipeline` → `TriggerIndex` → `TriggerMatcher`), for abilities a resolution made
(`putMade`) and for delayed ones (`TemporaryGlobalTriggeredAbility`, `putDelayed`):

- when its controller must choose, the door parks the entry (`StackEntry.isParkedAtStackDoor()`),
  `TriggerChoiceService` asks for each choice, and `finishParked` puts it on the stack;
- an ability with no legal target, or no mode that can be chosen, is removed from the stack;
- once every choice of the batch is made, its controller orders the simultaneous abilities.

An ability of several target groups is asked group by group, the targets of one group together
(CR 601.2c). `StackEntry.targetGroupSizes` keeps each group's count, so a declined "up to" group doesn't
shift the next group's targets. A target is offered only while it leaves every later required group enough
legal targets (`TriggerTargetLegality.nextTargetChoice`); if a group lacks them anyway the ability is
removed unasked (CR 603.3d) rather than after a prompt for an earlier optional group (Earth Rumble with no
opposing creature). How the choices are kept and judged: `architecture/triggers.md` § "The stack door".

## How a card declares them

- **The effect declares what it can target** through `targetSpec()`. An effect that targets but leaves
  it at `TargetSpec.NONE` is never offered a target; `CardEffectTargetingConsistencyTest` guards the
  `Target*Effect` names.
- **The card narrows it with a target group:** `target(filter).addTrigger(Triggers.x(), effects…)`.
  The group's `TargetFilter` is the target restriction ("target creature an opponent controls",
  "target opponent"). A group counts only for the abilities whose effects are bound to it: a
  `target(...)` followed by an unbound `addTrigger` leaves the ability with what its effects alone say.
  `TriggerTargetBindingTest` refuses such a card.
- **`setCastTimeTargetFilter` says nothing about a trigger's target**; it narrows what the spell itself
  may target as it is cast.
- **A trigger filter is not a target restriction.** `Triggers.x().withFilter(…)`, the relation, and
  `TriggerOptions` decide which events trigger the ability; they never restrict what it may target.
  "Whenever a creature you control dies, target opponent loses 1 life" is a `creatureDies(YOU_CONTROL)`
  trigger plus a `target(...)` group for the opponent.
- **"That creature" is not a target.** When the event names the object an effect acts on and the card
  declares no target for that effect, the effect acts on the event's object without targeting it
  (CR 115.10a). A printed "target …" in such an ability (a block ability's "target creature") must be
  declared with `target(...)`.
- **Several targets, one ability:** one `addTrigger` holds every effect; bind each targeted effect to
  its group with `target(filter, min, max).bindEffect(effect)`. One effect that acts on the targets of
  several groups is bound to each of them (Evolutionary Escalation, Uldaros Theorix). A group no effect
  is bound to belongs to the ability of the next bound group (Gimli's Reckless Might), or, when it is
  the last, to the last bound group's (Iroh, Tea Master). Two `addTrigger` calls are two abilities that
  are targeted separately.
- **A card in a graveyard:** `target(new GraveyardCardPredicateTargetFilter(predicate, scope)).addTrigger(…)`, or an effect that says
  it itself (`ReturnCardFromGraveyardEffect.builder()….targetGraveyard(true)`), which needs no group.
- **"Up to one":** `target(filter, 0, 1)`; the controller may choose none. An effect whose
  `hasOptionalTarget()` is true may also go on the stack without its target.
- **An ability with no card to hold its group** (an emblem's, a created token's, or a granted
  ability's "target opponent") names its filter itself: `new TriggeredAbility(…).withTargetFilter(filter)`,
  whatever its trigger.
- **Saga chapters** declare targets the same way, one group per chapter:
  `target(filter, min, max).addTrigger(Triggers.chapter(n), …)`. A card's per-player constraint ("for each
  player, up to one ...") is of the chapters with a group of several targets, not of one with a single target.
- **A total mana value the targets may have together** is said by the effect (`AggregateManaValueTargetEffect`;
  `GainControlOfTargetEffect.withinTotalManaValue(6)`).
- **"Of defending player's choice"** combat targets: `setCombatTriggerTargetChosenByDefendingPlayer(true)`.

## Printed "target" or the event's object

An effect that takes a target acts on the object or player the event names, without targeting it, unless the card declares
the target. So a printed "target …" is always declared with `target(...)`, and "that creature" / "that player" never is:
"deals 1 damage to that creature" is `addTrigger(Triggers.blocks(), DealDamageEffect.toTargetCreature(1))` (Ashmouth Hound),
"to target attacking creature" `target(TargetFilters.attackingCreature()).addTrigger(...)` (Elite Javelineer), "to any target"
`target(1, 1).addTrigger(...)` (Close Quarters). An effect that could target another kind of object too ("any target", "target
player or planeswalker", "target permanent or player") is always chosen.

| Ability | Its event names |
|---|---|
| Blocks, becomes blocked | "that creature": the creature on the other side of the block, for a watcher the blocked creature |
| Attacks | the attacking creature |
| Combat damage to a player | the damaged player |
| Step or phase | the player whose step it is, a Curse's enchanted player, the controller of an Aura's enchanted permanent |
| Cast, land play | the player who cast the spell or played the land, even for "whenever you cast" |
| "An opponent activates" | the activating player |
| Becomes the target | the creature that became the target |
| Damage, life, counters, tapping | the player or permanent the event was about |
| Draw, discard, scry, surveil, tax | the player who drew, discarded, scried, surveilled or paid |

- "Whenever you cast …, target player mills two cards": `target(new PlayerPredicateTargetFilter(new
  PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player")).addTrigger(...)` (Drowned Secrets). "Target opponent"
  beside a damaged player is the same with `PlayerRelation.OPPONENT` (Brash Taunter).
- "Whenever you clash, tap target creature an opponent controls": `target(TargetFilters.creatureAnOpponentControls()).addTrigger(...)`
  (Entangling Trap).
- "Other than that creature": `PermanentNotPredicate(PermanentIsTriggeringPermanentPredicate)` in the target's filter (Pawpatch
  Recruit; "any target other than that permanent", Toralf, God of Fury). "Target permanent that player controls":
  `PermanentControlledByTriggeringPlayerPredicate` (Scalelord Reckoner).
- "Deals damage to that permanent or player": `DealDamageEffect.toEventObject(...)` (Ghyrson Starn). "Any target of an opponent's
  choice": `DealDamageEffect.toAnyTargetOfAnOpponentsChoice(n)` (Karplusan Minotaur).
- An Aura's enchant target is a statement of its own. `target(TargetFilters.creature()).addTrigger(...)` would declare the
  trigger's "that player" a target (Destructive Urge writes the two apart).
- A cycling trigger beside a spell with its own target group names its filter itself:
  `addTriggeredAbility(new TriggeredAbility(Triggers.youCycleThisCard(), ...).withTargetFilter(TargetFilters.creature()))`
  (Choking Tethers).
- An effect whose Oracle text says no "target" must not declare a `targetSpec()`: the stack door chooses a declared target as the
  ability goes on the stack. "Each creature blocking or blocked by this creature" targets nothing (Dread Wight, Kjeldoran
  Frostbeast).

## Modes

A triggered "choose one —" is `ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(…))`: its mode is
announced as the ability is put on the stack (CR 603.3c), then that mode's targets are chosen. A choice
made as the ability resolves ("put a counter on it or create a Servo") is `ChooseOneAtResolutionEffect`
and targets nothing as it triggers. A mode chosen at random is picked by the door among the modes that
can be chosen.

## "You may" stays in the effects

An optional ability goes on the stack whether or not its controller means to take the option; the "you
may" is asked as it resolves (CR 603.5), so it is a `MayEffect` among the ability's effects, never a
`TriggerOptions` field. A targeting effect wrapped in `MayEffect` still has its target chosen as the
ability is put on the stack: answering the "you may" never chooses a target. `MayEffectHandler` doesn't
ask a "you may" whose wrapped effect `actsOnlyOnItsTargets()` when the entry has no target. Override
`actsOnlyOnItsTargets()` only for an effect that does nothing but act on its targets: a "you may pay
… If you do, … up to N target …" must still be asked with none chosen. A card a resolving effect has
its controller *choose* (no "target" in the text) is chosen by that effect's handler as it resolves.

## Intervening "if"

`TriggerOptions.withInterveningIf(condition)` (CR 603.4) is checked as the ability triggers, before any
target is chosen, and again as it resolves; an ability whose condition is false never asks for targets.

## Common pitfalls

- **No target offered though the filter matches:** the effect leaves `targetSpec()` at `NONE`.
- **The controller can pick themselves for "target opponent":** the group's filter is missing
  `PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT))`.
- **The target filter is ignored:** the group isn't bound to the ability's effects. Declare it with
  `target(...).addTrigger(...)` or `bindEffect`; no other group of the card, and no filter set on the
  card, stands in for it.
- **A restriction on the triggering object written as a target filter** (or the reverse): the
  triggering object's restriction is the trigger's `.withFilter(…)`, the target's is the group's.
