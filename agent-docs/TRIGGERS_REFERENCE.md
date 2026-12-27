# Triggers reference

Which `Triggers` factory an Oracle wording is, and how its conditions, limits and zones are written. **Grep it by the
wording or the family heading and read that family's section; don't read it whole.** A matching line alone can miss the
section's rules. § "Rules for every trigger" holds for all of them and isn't repeated below.

- The factories are in `Triggers.java` (`magical-vibes-domain`, `model/trigger/`), most named after the wording their Javadoc
  quotes. The lists here are not complete: when a wording is missing, grep that Javadoc and copy the one that matches exactly.
- When each trigger fires and what its stack entry records: `ACTIVATED_ABILITY_GUIDE.md` § "Trigger quick reference".
- Targets, and "that creature" against a printed "target": `TRIGGERED_ABILITY_TARGETS.md`.
- How the engine matches triggers: `architecture/triggers.md`.

## Rules for every trigger

### One Oracle ability is one `addTrigger`

A triggered ability is one object on the stack (CR 603.3) with every effect it has, in order.

- Several effects go in one call: `addTrigger(trigger, a, b)`, with options `addTrigger(trigger, options, a, b)`; `target(filter)` has the same calls. "Target creature you control gets +1/+0 and gains haste" is
  `target(creatureYouControl).addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), BoostEffect.target(1, 0), new GrantKeywordEffect(Keyword.HASTE, Subjects.target()))`.
  "Add {U}{R}" is two mana effects in one call; mobilize's tokens and their end-step sacrifice are one ability.
- Two calls are two abilities, stacked and targeted separately. Write two only where the card prints two (Lunar
  Convocation's two end-step abilities, Bloodhall Ooze's two upkeep ones), never for the parts of one (Shipbreaker Kraken's
  "tap up to four target creatures. Those creatures don't untap …").
- Effects with different target groups, or with none beside one that targets: bind each targeted effect with
  `target(filter, min, max).bindEffect(effect)`, then add every effect in one `addTrigger` (Boros Battleshaper, Watcher of
  the Wayside, Gurmag Rakshasa).
- Effects that happen at once: `addSimultaneousTrigger(trigger, a, b)`.
- Bound to a target group: `target(filter).addTrigger(trigger, effect)`; it shares a group the card already declares with
  the same filter.
- A granted ability: `new TriggeredAbility(trigger, effect)`.

### One ability with several trigger conditions

- "Whenever you gain or lose life": `addTrigger(List.of(Triggers.youGainLife(), Triggers.youLoseLife()), effect)`, with options
  `addTrigger(List.of(t1, t2), options, effect)`.
- "Attacks or blocks": `addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE, effect)`. Without
  `ONE_OR_MORE` it would trigger once for each creature blocked.
- With zones or a target filter, build it whole:
  `addTriggeredAbility(new TriggeredAbility(List.of(new TriggerCondition(own), new TriggerCondition(other)), TriggerOptions.DEFAULT, List.of(new EffectRegistration(effect))))`,
  or `target(filter).addTriggeredAbility(…)` for a target group. A limit then covers all the conditions (Oni-Cult Anvil,
  Oasis of Renewal).

### Restrictions are the trigger's filter

- A quality of the object the event is about ("another Zombie", "a Dragon you control", "a creature spell") is the trigger's
  `.withFilter(…)` or its filter argument, never a wrapper effect. One filter per ability (Nicanzil is two abilities).
- Permanents take permanent predicates (`PermanentHasSubtypePredicate`, `PermanentColorInPredicate`,
  `PermanentHasKeywordPredicate`, `PermanentIsTokenPredicate`, `PermanentHasCountersPredicate`,
  `PermanentPowerAtLeastPredicate`, …), zone changes included; spells, played lands, discarded or explored cards take
  card predicates.
- A trigger's filter is never a target restriction.

### Event condition, intervening "if", or effect

| Text | Write | Checked |
|---|---|---|
| Part of the trigger event: "attacks **while** you control a Dinosaur", "attacks alone", "attacks with three or more creatures", "deals 5 or more damage", "during your turn" | `TriggerOptions.DEFAULT.withEventCondition(condition)` | Only as the event occurs (CR 603.2) |
| When the ability exists at all: "Max speed —", a Class level, station or Spaceship threshold, solved Case, unlocked door, chosen mode | `TriggerOptions.DEFAULT.withEventCondition(condition)` | Only as the event occurs |
| An "if" right after the trigger condition: "When this enters, **if** it was kicked, …" | `TriggerOptions.DEFAULT.withInterveningIf(condition)` | As it triggers and again as it resolves (CR 603.4) |
| Any other "if": "Then if …", "If you do, …", "If …, instead …", "you win the game if …" | `new ConditionalEffect(condition, effect)` among the effects | Only as it resolves |

- An "if" about the object that died or left, or about another object that entered, as it was then ("when this dies, if it's not
  a token"), is that trigger's filter instead ("when this enters, if it was kicked" stays an intervening "if"): § "Dies and leaves: this object", § "Another object dies", § "Enters the battlefield".
- The choice is visible in play: an opponent's copy of a "during your turn" ability works (Brotherhood Scribe), but their copy
  of an "if it's your turn" one does nothing (Jeering Instigator), as the "if" is checked again for the copy's controller.
- One ability can have both: "at the end of combat on your turn, if a player was dealt 6 or more combat damage" is
  `withEventCondition(new ControllerTurn()).withInterveningIf(…)`.
- `InterveningIfOracleTextTest` (module `magical-vibes-card-data`) compares every card's options with its Oracle text.
- Never wrap an ability's effects in a `ConditionalEffect`, or in any other wrapper, for one of the first three.
- A zone-change trigger has `.onlyDuringYourTurn()`, a cast trigger `.duringYourTurn()`; others use
  `withEventCondition(new ControllerTurn())`.
- "You may" is a `MayEffect` among the effects, asked as the ability resolves (CR 603.5). "You may pay {N}. If you do" is
  `UnlessPaysEffect.youMayPay("{N}", effect)`, life `youMayPayLife`; "unless you pay" / "if you don't" `unlessYouPay`; another
  payer `mayPay(payer, …)` / `unlessPays(payer, …)`. Several effects of one optional ability are a `SequenceEffect.of(…)` in it.

### How often it triggers

| Text | Write |
|---|---|
| "This ability triggers only once each turn" | `TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN)` |
| "Do this only once each turn" | `withLimit(TriggerLimit.DO_ONLY_ONCE_EACH_TURN)` |
| "This ability triggers only once" | `withLimit(TriggerLimit.ONCE)` |
| "… for the first time each turn": attacks, you attack, deals combat damage to a player, is dealt damage, becomes the target of a spell or ability, +1/+1 counters put on this, tokens created, land cards put into your graveyard | `withLimit(TriggerLimit.FIRST_TIME_EACH_TURN)`, which also counts events from before the source was there |
| "… for the first time each turn": you gain or lose life, cycle, discard, surveil | the trigger's `.firstTimeEachTurn()` |
| "… for the first time each turn": any other event, and valiant | `withLimit(TriggerLimit.ONCE_EACH_TURN)`, unless a factory says it (`youInvestigateFirstTimeEachTurn()`) |
| "If it's the first time counters have been put on that creature this turn" | `withLimit(TriggerLimit.ONCE_EACH_TURN_FOR_EACH_CREATURE)` |
| "One or more …" | `TriggerOptions.ONE_OR_MORE` (with a limit: `TriggerOptions.ONE_OR_MORE.withLimit(…)`), unless the factory says "one or more" itself |

### From another zone

"While this card is in your graveyard" and the like pass the zone:
`addTrigger(new TriggerCondition(trigger, AbilityZones.GRAVEYARD), TriggerOptions.DEFAULT, effect)` (graveyard, hand, exile,
command zone). Every trigger of an ongoing scheme takes `AbilityZones.COMMAND`; "abandon this scheme" is `SacrificeSelfEffect`. One ability working from two zones: `AbilityZones.of(Zone.BATTLEFIELD, Zone.GRAVEYARD)`.

### Not triggers

- "Enters with …", "as this enters, …" (CR 614.1c), "as this is turned face up, …" (megamorph counters, a copy or P/T
  choice, attaching an Aura; CR 614.1e): `addStaticEffect`.
- "As this transforms into [this face], …": `addStaticEffect(new AsTransformsIntoThisEffect(effect))` on that face.
- "If an opponent causes you to discard this card, put it onto the battlefield instead":
  `addStaticEffect(new EnterBattlefieldOnDiscardEffect())`.
- "You may exert this creature as it attacks": § "Exert".
- Disguise needs no ward ability: the engine gives the face-down permanent ward {2}.

### Keywords

- The engine gives prowess, evolve and increment their triggers (`KeywordTriggers`): never write them.
- Bushido N: `addTrigger(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, new BushidoEffect(N))` and
  `addTrigger(Triggers.becomesBlocked(), new BushidoEffect(N))`.
- Renown N: `addTrigger(Triggers.dealsCombatDamageToPlayer(), TriggerOptions.DEFAULT.withInterveningIf(new NotCondition(new SourceIsRenowned())), new RenownEffect(N))`;
  `becomesRenowned()` is for abilities that trigger on it.
- A Case's "To solve — [condition]": `addTrigger(Triggers.endStep(ActivePlayer.YOU), TriggerOptions.DEFAULT.withInterveningIf(new AllOf(List.of(condition, new NotCondition(new SourceIsSolved())))), new SolveSourceEffect())`;
  its "Solved —" ability has the event condition `new SourceIsSolved()`.
- Any other keyword with a trigger: copy a card that has it.

## Relations

For zone changes and permanent changes, pick the `ObjectRelation` from the wording:

| Wording | `ObjectRelation` |
|---|---|
| "this creature", "this permanent" | `THIS` |
| "a creature you control" (includes the source: it sees its own death) | `YOU_CONTROL` |
| "another creature you control" | `ANOTHER_YOU_CONTROL` |
| "this creature or another creature you control" | `THIS_OR_ANOTHER_YOU_CONTROL` |
| "a creature" / "another creature" / "this creature or another creature" | `ANY` / `ANOTHER` / `THIS_OR_ANOTHER` |
| "a creature an opponent controls" | `OPPONENT_CONTROLS` |
| "equipped creature" / "enchanted permanent" | `EQUIPPED` / `ENCHANTED` |
| "a creature enchanted player controls" | `ENCHANTED_PLAYER_CONTROLS` |
| "the creature it haunts" | `HAUNTED` |
| "a creature dealt damage by this creature this turn" / "… by equipped creature" | `DAMAGED_BY_THIS` / `DAMAGED_BY_ATTACHED` |
| "put into your graveyard", "leaves your graveyard", "returned to your hand" (a card goes to its owner's zones) / "an opponent's" | `YOU_OWN`, `ANOTHER_YOU_OWN` / `OPPONENT_OWNS` |

- `THIS_OR_ANOTHER…` with a filter is right for "this creature or another [restricted] creature": the source matches whatever it
  was. When the restriction covers the source too ("this creature or another creature you control dies, **if** it had counters
  on it"), write one ability with two conditions and the same filter: `Triggers.dies(filter, THIS)` and
  `Triggers.creatureDies(filter, ANOTHER_YOU_CONTROL)` (Reluctant Role Model; Cass, Hand of Vengeance).
- "This [permanent] or another [enchantment, artifact, land, …]" that isn't about creatures is one ability with two
  conditions, `…(ObjectRelation.THIS)` and `…(filter, ObjectRelation.ANOTHER_YOU_CONTROL)`, never two abilities (Slayer's
  Bounty, Costume Closet, Eidolon of Blossoms, Whitewater Naiads, Field of the Dead).
- Never add a `Triggers.dies(THIS)` copy for the source's own death beside a relation that includes it.
- "That player" is named by the relation: the controller of an object an opponent or the enchanted player controls, the owner
  of one an opponent owns, the player who sacrificed. One the relation doesn't give is said by the effect (Liability's
  `Subjects.ownerOf(Subjects.triggeringCard())`).

**Filter constants** (`Triggers.X`, or `null` for none): `CREATURE`, `NONTOKEN`, `NONTOKEN_CREATURE`, `ARTIFACT`,
`NONTOKEN_ARTIFACT`, `ENCHANTMENT`, `LAND`, `LAND_CARD`, `NONLAND`, `NONCREATURE`, `NONCREATURE_ARTIFACT`, `PERMANENT_CARD`,
`TOKEN`, `AURA_OR_EQUIPMENT`, `ARTIFACT_OR_CREATURE`, `CREATURE_OR_PLANESWALKER`, `BLACK_CARD`, `NONBLACK_CARD`, `EQUIPMENT`,
`TRANSFORMED`, `CREATURE_OR_ENCHANTMENT`. A further restriction is the predicate alone where the constant would be `null`
("whenever you sacrifice a Food" `Triggers.sacrificed(new PermanentHasSubtypePredicate(CardSubtype.FOOD), ObjectRelation.YOU_CONTROL)`),
otherwise `new PermanentAllOfPredicate(List.of(constant, restriction))` ("whenever a nontoken Curse …"
`Triggers.dies(new PermanentAllOfPredicate(List.of(Triggers.NONTOKEN, new PermanentHasSubtypePredicate(CardSubtype.CURSE))), ObjectRelation.YOU_OWN)`).

## Dies and leaves: this object

"When this dies", "leaves the battlefield", "is put into a graveyard from …", "is milled", "when you sacrifice this":

- "when this dies": `Triggers.dies(ObjectRelation.THIS)`
- "when you sacrifice this": `sacrificed(THIS)`
- "when this leaves the battlefield": `leavesBattlefield(THIS)`
- "when this is put into a graveyard from the battlefield / your hand / your library": `putIntoGraveyardFrom(Zone.BATTLEFIELD | HAND | LIBRARY, THIS)`
- "… from anywhere": `putIntoGraveyardFromAnywhere(THIS)`
- "when this card is milled": `milled(THIS)`
- haunt on an instant or sorcery: `putIntoGraveyardWhileResolving(THIS)`

A condition on this object as it last existed is the trigger's filter, judged as the object left (CR 603.10a): "if it was a
creature" `Triggers.dies(Triggers.CREATURE, ObjectRelation.THIS)`, "if it's not a token" `Triggers.dies(Triggers.NONTOKEN, ObjectRelation.THIS)`, "if it had a -1/-1 counter on it"
`Triggers.dies(new PermanentHasCountersPredicate(CounterType.MINUS_ONE_MINUS_ONE), ObjectRelation.THIS)`; so are "if it wasn't
blocking", "if it was enchanted", "if its power was 3 or greater" and "is put into your graveyard". Any other intervening "if"
is an option: "when this dies, if you have no cards in hand"
`TriggerOptions.DEFAULT.withInterveningIf(Conditions.noCardsInHand())`. "You may exile it. If you do, …" needs the card still in
your graveyard, which is a check of the effect (`ConditionalEffect`).

## Another object dies

- "whenever a creature dies" and its relations: `Triggers.creatureDies(R)`, restricted `creatureDies(filter, R)`
- "whenever a nontoken creature dies": `nontokenCreatureDies(R)` / `nontokenCreatureDies(filter, R)`
- "a creature or planeswalker", "an artifact or creature": `dies(Triggers.CREATURE_OR_PLANESWALKER, R)`, `dies(Triggers.ARTIFACT_OR_CREATURE, R)`
- "whenever an artifact is put into a graveyard from the battlefield": `dies(Triggers.ARTIFACT, ANY)`; "an artifact you control" `dies(Triggers.ARTIFACT, YOU_CONTROL)`
- "whenever the creature it haunts dies": `dies(ObjectRelation.HAUNTED)`
- "whenever one or more creatures die": `TriggerOptions.ONE_OR_MORE`
- "dies during your turn": `.onlyDuringYourTurn()`

A restriction on the creature that died ("another Zombie", "a creature with power 5 or greater", "with a -1/-1 counter on it",
"a creature blocking this creature", "if it was a Human") is the filter, judged on the creature as it last existed (CR 603.10a):
`Triggers.creatureDies(new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE), ObjectRelation.ANOTHER_YOU_CONTROL)`,
`Triggers.dies(new PermanentAllOfPredicate(List.of(Triggers.CREATURE_OR_PLANESWALKER, filter)), R)`. Other intervening "if"s
("if you have the city's blessing", "if that creature's power is greater than this creature's") are `withInterveningIf`. A check
that is part of the effect ("put a +1/+1 counter on it. If that creature was a Villain, draw a card") stays in the effect.

## Other zone changes: sacrificed, destroyed, exiled, milled, returned, leaves

Each takes `(filter, R)`:

- "whenever you sacrifice a permanent" / "an opponent sacrifices" / "a player sacrifices": `sacrificed(filter, YOU_CONTROL / OPPONENT_CONTROLS / ANY)`
- "is sacrificed or destroyed": `sacrificedOrDestroyed`; "is destroyed": `destroyed`
- "leaves the battlefield": `leavesBattlefield`; "leaves the battlefield without dying": `leavesBattlefieldWithoutDying`
- "is put into a graveyard or exile from the battlefield": `putIntoGraveyardOrExileFromBattlefield`
- "is exiled from …": `exiledFrom(Set.of(Zone.…), filter, R)`, `Set.of()` for anywhere
- "is put into / returned to a player's hand from …": `putIntoHandFrom(Zone.BATTLEFIELD | LIBRARY | GRAVEYARD, filter, R)`
- "is put into a graveyard from a library": `putIntoGraveyardFrom(Zone.LIBRARY, filter, R)`; "from anywhere" `putIntoGraveyardFromAnywhere`; "from anywhere other than the battlefield" `putIntoGraveyardFromAnywhereButBattlefield`
- "is milled": `milled`; "mills", wherever the card ends up: `mills`
- "leaves your graveyard": `leavesGraveyard(filter, YOU_OWN)`
- "is put into a library" / "into the command zone": `putIntoLibrary`, `putIntoCommandZone`
- "a spell or ability an opponent controls causes …": `.causedBy(PlayerRelation.OPPONENT)`

The filter is judged on the object as it last existed, or as it is after the change ("a Kithkin card is put into your hand").

## Enters the battlefield

**This object** ("when this enters"): `addTrigger(Triggers.enters(ObjectRelation.THIS), effect)`.

- "when this enters, if …": `withInterveningIf(condition)`, also for the "if"s keywords define: kicker's and offspring's `Kicked`,
  ravenous's "if X is 5 or more" `Conditions.xAtLeast(5)`, squad's `Conditions.additionalCostPaid(cost)`, gift's `GiftPromised`.
- "when this land enters untapped": `withEventCondition(new SourceUntapped())`.
- An "If …" sentence in the effect ("When this enters, tap target creature. If you control …, it doesn't untap") is a
  `ConditionalEffect`. On a fact fixed as the permanent entered ("… instead" or "Then if …" on kicked, an alternative cost, the
  gift, X) the stack door judges it as the ability triggers, with the same result (Desolation Angel).

**Another object** ("whenever a creature you control enters", "another creature", "an artifact", landfall, constellation, "a
token", "a creature an opponent controls", "enters transformed"): `Triggers.enters(filter, R)`; "from a graveyard" / "from exile"
`Triggers.entersFrom(Zone.GRAVEYARD | EXILE, filter, R)`.

- "whenever another Elf you control enters":
  `Triggers.enters(new PermanentAllOfPredicate(List.of(Triggers.CREATURE, new PermanentHasSubtypePredicate(CardSubtype.ELF))), ObjectRelation.ANOTHER_YOU_CONTROL)`
- The filter is judged on the permanent as it entered. Origin and state: "if it entered or was cast from a graveyard"
  `PermanentEnteredOrCastFromZonePredicate(Zone.GRAVEYARD)`, "if it wasn't cast"
  `PermanentNotPredicate(new PermanentWasCastPredicate())`, "if it wasn't cast from your hand"
  `PermanentNotPredicate(new PermanentCastFromZonePredicate(Zone.HAND))`, "enters tapped" `PermanentIsTappedPredicate`, "with
  power 4 or greater" `PermanentPowerAtLeastPredicate`.
- "this creature or another [X] you control": `THIS_OR_ANOTHER_YOU_CONTROL` with the filter creature and X, or X alone when the text
  doesn't say "creature" ("another Dinosaur you control"); the source counts whatever its subtypes are. "A [X] you control": `YOU_CONTROL`, and the source has to match too.
- "one or more", also "one or more tokens you control enter": `TriggerOptions.ONE_OR_MORE`.

## Phases, transforms, turned face up

- "phases out" / "phases in": `phasesOut(filter, R)`, `phasesIn(filter, R)`
- "when this transforms into [face]": `transformsToBackFace(THIS)`, `transformsToFrontFace(THIS)`
- "whenever a permanent you control transforms": `transforms(filter, R)`, equipped creature `EQUIPPED`
- "when this is turned face up": `turnedFaceUp(null, THIS)`; another permanent `turnedFaceUp(filter, R)`
- "if it's your turn": `withInterveningIf(new ControllerTurn())`

## Beginning of a step or phase

`Triggers.upkeep(P)`, `drawStep`, `precombatMainPhase`, `beginningOfCombat`, `endOfCombat()`, `postcombatMainPhase`,
`secondMainPhase`, `endStep`, with `P` an `ActivePlayer`:

- "your upkeep": `YOU`; "each upkeep", "each player's": `ANY`; "each opponent's": `OPPONENT`
- "enchanted player's": `ENCHANTED_PLAYER`; "enchanted creature's / permanent's controller's": `ENCHANTED_PERMANENT_CONTROLLER`
- A Curse's "at the beginning of each end step, enchanted player …": `endStep(ANY)`; the engine gives the ability the enchanted player.
- "at the beginning of your upkeep, enchanted permanent's controller …": `upkeep(YOU)` on the Aura's target group.

## Spells, land plays and activated abilities

- "whenever you cast a spell": `youCastSpell()`; "an opponent casts" `opponentCastsSpell()`; "a player casts" `playerCastsSpell()`. Without a filter it is any spell; `.anySpell()` says so.
- "when you cast this spell": `youCastThisSpell()`, which functions from the stack; "if it was kicked" is `withInterveningIf(new Kicked())`
- "whenever you copy a spell": `youCopySpell()`; "an opponent copies" `opponentCopiesSpell()`
- "whenever you counter a spell": `youCounterSpell()`; "a spell you control is countered" `yourSpellCountered()`; "this spell is countered or fizzles" `thisSpellCounteredOrFizzles()`
- "whenever you play a land": `youPlayLand()`; "another land" `youPlayAnotherLand()`; "an opponent plays a land" `opponentPlaysLand()`
- "whenever you play an Island": `youPlayLand().withFilter(new CardSubtypePredicate(CardSubtype.ISLAND))`; "a nonbasic land" a `CardNotPredicate(new CardSupertypePredicate(CardSupertype.BASIC))`; "from exile" `.playedFrom(Zone.EXILE)`; "from anywhere other than your hand" `.notPlayedFrom(Zone.HAND)`
- "whenever you activate an ability", mana abilities included: `youActivateAbility()`, `opponentActivatesAbility()`; "that isn't a mana ability": `youActivateNonManaAbility()`, `opponentActivatesNonManaAbility()`
- "an exhaust ability": `youActivateExhaustAbility()`; "eternalize or embalm": `youActivateEternalizeOrEmbalm()`; a mana ability's "when you do": `thisManaAbilityResolves()`
- "an ability of an artifact": `youActivateAbility().withSource(new PermanentIsArtifactPredicate())`
- "a loyalty / ninjutsu / outlast / power-up / boast ability", "with / without {T} in its activation cost": `.withKind(AbilityTrigger.AbilityKind.LOYALTY)`, … `WITH_TAP_COST`, `WITHOUT_TAP_COST`

"If this permanent is an enchantment" is `withInterveningIf(new SourceIsEnchantment())`.

**Which spell** (`youCastSpell()`, `opponentCastsSpell()`, `playerCastsSpell()`, and the first two of these on `youCopySpell()`):

- "a [quality] spell": `.withFilter(cardPredicate)`
- as it is on the stack ("that targets this creature", "from your graveyard"): `.withStackEntryFilter(stackEntryPredicate)`
- "during your turn", "during an opponent's turn", "during a turn that isn't its caster's", "during combat": `.duringYourTurn()`, `.duringOpponentsTurn()`, `.notDuringCastersTurn()`, `.duringCombat()`
- "your second spell each turn": `.nthThisTurn(2)`; "your second or later": `.nthOrLaterThisTurn(2)`; "the first noncreature spell of a turn", whoever casts it: also `.countingEveryPlayersSpells()`
- "using mana from this" / "from a Treasure": `.paidWithManaFromThis()`, `.paidWithTreasureMana()`; "expend N": `.expend(n)`
- "with two or more card types": `.withTwoOrMoreCardTypes()`
- "from your graveyard", counting only spells cast from there: `.castFrom(Zone.GRAVEYARD)`; "from anywhere other than your hand": `.notCastFrom(Zone.HAND)`
- "a kicked spell": `.kicked()`, the kick count the `EventValue`; "whenever a player kicks a spell": `.eachKick()`

## Combat

- "whenever this creature attacks", on an Aura or Equipment also "enchanted / equipped creature attacks": `attacks()`
- "a creature you control attacks": `creatureYouControlAttacks()`; "a creature attacks": `creatureAttacks()`; "your commander attacks": `creatureAttacks().withFilter(new PermanentIsCommanderPredicate(true))` (`true`: owned by the ability's controller; `new PermanentIsCommanderPredicate()` is any commander)
- "whenever you attack": `youAttack()`; "a player attacks": `playerAttacks()`; "a player attacks one of your opponents": `playerAttacksOneOfYourOpponents()`, once for each opponent attacked
- "one or more Dragons you control attack", "you attack with one or more Zombies": `youAttack().withFilter(predicate)`, "that many" `new EventValue()`; "one or more [filter] attack": `playerAttacks().withFilter(predicate)`
- "attacks you": `creatureAttacksYou()`; "you or a planeswalker you control": `creatureAttacksYouOrYourPlaneswalker()`; "one or more creatures attack you": `creaturesAttackYou()`
- "attacks and isn't blocked": `attacksUnblocked()`
- "whenever this creature blocks" (once each combat, CR 509.3a): `blocks()` with `TriggerOptions.ONE_OR_MORE`; "blocks a creature" (once for each, CR 509.3b): `blocks()`
- "becomes blocked" (once, CR 509.3c): `becomesBlocked()`; "becomes blocked by a creature" (once for each blocker, CR 509.3d): `becomesBlocked()` with `TriggerOptions.EACH_BLOCKER`
- "a creature blocks": `creatureBlocks()`; "a creature you control becomes blocked": `creatureYouControlBecomesBlocked()`
- "becomes blocked by a white creature": `becomesBlocked().withFilter(…)`; for this creature's blocks the filter is the creature on the other side (CR 509.3f)
- "a Dragon you control attacks": `creatureYouControlAttacks().withFilter(new PermanentHasSubtypePredicate(CardSubtype.DRAGON))`

**"Attacks alone"**: `withEventCondition(new AttacksAlone())` on `attacks()` or `creatureYouControlAttacks()`. "This creature or a
commander you control attacks alone" must trigger once even if this creature is a commander, so it is `youAttack()` with
`new AllOf(List.of(new AttacksAlone(), Conditions.attackedWith(predicate)))` (Ironsoul Enforcer), not two trigger conditions that
can both match one attack.

**Event conditions** (`withEventCondition`): "this and at least two other creatures attack", "you attack with three or more
creatures", "attacks alone", "attacks while saddled", "attacks a battle / an opponent / the monarch", "all non-Wall creatures you
control attack", "you attack a player with one or more equipped creatures".

**Combat damage** (combat-only wordings; any damage is § "Damage"):

- "deals combat damage to a player", on an Aura or Equipment also the attached creature's: `dealsCombatDamageToPlayer()`; `equippedCreatureDealsCombatDamageToPlayer()`
- "a creature you control deals combat damage to a player": `creatureYouControlDealsCombatDamageToPlayer()`, "a Vampire you control" with `.withFilter(…)`
- "deals combat damage": `dealsCombatDamage()`; "to a creature": `dealsCombatDamageToCreature()`; "is dealt combat damage": `dealtCombatDamage()`
- "a creature deals combat damage to you": `creatureDealsCombatDamageToYou()`
- "one or more creatures you control deal combat damage to a player": `creaturesYouControlDealCombatDamageToPlayer()`; "… deal combat damage to you": `creaturesDealCombatDamageToYou()`

"It" / "that creature" of a watcher is the entry's triggering permanent (`PutCountersEffect(Subjects.triggering(), …)`), never an
effect on the source.

## Exert

- "You may exert this creature as it attacks" is an optional cost to attack (CR 701.43d), a static ability:
  `addStaticEffect(new ExertAsItAttacksEffect())`, never an attack trigger with a "you may". Its printed "When you do, …" is the
  linked `addTrigger(Triggers.exertedAsItAttacks(), effects)`.
- "Whenever you exert a creature": `Triggers.youExertCreature()`.
- A "when you do" that a resolving spell or ability makes: `QueueReflexiveAbilityEffect(effect)`, its "up to one target"
  `SequenceEffect.upToOneTarget(effect)`.

## Damage

- "whenever this deals damage": `dealsDamage()`; "to a player" / "to an opponent": `dealsDamageToPlayer()`, `dealsDamageToOpponent()`; "to one or more creatures": `dealsDamageToCreature().toOneOrMore()`
- "enchanted creature deals damage to a player / an opponent": `enchantedCreatureDealsDamageToPlayer()`, `enchantedCreatureDealsDamageToOpponent()`; "equipped creature": `equippedCreatureDealsDamageToPlayer()`
- "whenever this is dealt damage": `dealtDamage()`; "noncombat damage": `dealtDamage().withNoncombatDamageOnly()`; "excess damage": `.withExcessDamageOnly()`
- "whenever a source deals damage to this", once for each source: `sourceDealsDamageToThis()`
- "enchanted creature is dealt damage" / "deals damage": `enchantedCreatureDealtDamage()`, `enchantedCreatureDealsDamage()`
- "a creature is dealt damage": `creatureDealtDamage()`; "a Dragon you control is dealt damage": `permanentYouControlDealtDamage().withFilter(…)`
- "a creature you control deals damage to a creature": `creatureYouControlDealsDamageToCreature()`
- "whenever you're dealt damage": `youAreDealtDamage()`; "a source an opponent controls deals damage to you": `youAreDealtDamageBySourceOpponentControls()`; "a permanent deals damage to you": `permanentDealsDamageToYou()`; "damage that would be dealt to you is prevented": `damageToYouPrevented()`
- "a source you control deals damage to an opponent": `sourceYouControlDealsDamageToOpponent()`; "noncombat damage": `sourceYouControlDealsNoncombatDamageToOpponent()`
- "an instant or sorcery spell you control deals damage": `instantOrSorceryYouControlDealsDamage()`
- any other source and recipient: `sourceDealsDamage(R).to(Recipient.…)`. "One or more Pirates you control deal damage to a player" is `sourceDealsDamage(ObjectRelation.YOU_CONTROL).to(Recipient.player(DamagedPlayer.ANY)).byOneOrMore().withFilter(…).withDamageSourceSpellFilter(…)`

`.withFilter` is on the damaged permanent for "is dealt damage" and on the permanent dealing it for "deals damage";
`.withDamagedFilter` is always the damaged one. "Deals 4 or more damage", "is dealt 3 or more damage":
`withEventCondition(Conditions.eventValueAtLeast(n))`.

## Counters, renowned, monstrous, evolves, levels, energy, proliferate

- "one or more counters are put on this": `countersPutOnThis()`
- "one or more +1/+1 counters are put on this": `plusOneCountersPutOnThis()`; "a +1/+1 counter", once for each: `plusOneCounterPutOnThis()`; "you put … on this": `youPutPlusOneCountersOnThis()`
- "+1/+1 counters are put on a creature you control": `plusOneCountersPutOnCreatureYouControl()`; "you put …": `youPutPlusOneCountersOnCreatureYouControl()`; "you put … on another colorless creature": `youPutPlusOneCountersOnAnotherCreature().withFilter(new PermanentIsColorlessPredicate())`
- "you put one or more counters on a creature": `youPutCountersOnCreature()`; "… you control": `youPutCountersOnCreatureYouControl()`
- "one or more -1/-1 counters are put on a creature": `minusOneCountersPutOnCreature()`; "a -1/-1 counter", once for each: `minusOneCounterPutOnCreature()`
- "time counters are removed from this": `timeCountersRemovedFromThis()`; "a time counter is removed from this card while it's exiled": `timeCounterRemovedFromThisInExile()`, which functions from exile; "you remove …": `youRemoveTimeCounterFromThisInExile()`
- `becomesRenowned()`, `becomesMonstrous()`, `evolves()`, `trains()`, `reachesLevelTwo()`, `youGetEnergy()`, `youProliferate()`
- "when the Nth [kind] counter is put on this": `withEventCondition(Conditions.countersOnSourceAtLeast(N, kind))`; "when the last time counter is removed from this card while it's exiled": `withEventCondition(new NotCondition(new SourceCardSuspended()))` (Veiling Oddity)

## Becomes the target, ward

- "this becomes the target of a spell": `becomesTargetOfSpell()`; "a spell or ability": `becomesTargetOfSpellOrAbility()`
- "… an opponent controls": `becomesTargetOfOpponentSpell()`, `becomesTargetOfOpponentSpellOrAbility()`
- "… you control": `becomesTargetOfYourSpell()`, `becomesTargetOfYourSpellOrAbility()` (valiant)
- ward {N}: `addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(N))`; granted, the same in a `new TriggeredAbility(…)`
- "a creature you control becomes the target of …": `creatureYouControlBecomesTargetOfSpell()`, `creatureYouControlBecomesTargetOfInstantOrSorcerySpell()`, `creatureYouControlBecomesTargetOfOpponentSpellOrAbility()`; "a Dragon you control" with `.withFilter(…)`
- "a creature becomes the target of a spell or ability": `creatureBecomesTargetOfSpellOrAbility()`
- "you become the target of a spell": `youBecomeTargetOfSpell()`; "you or a permanent you control …": `youOrPermanentYouControlBecomesTargetOfOpponentSpellOrAbility()`
- "a player or permanent becomes the target of an ability you control": `playerOrPermanentBecomesTargetOfYourAbility()`; "a player chooses targets": `playerChoosesTargets()`

## Draw, discard, cycle, scry, surveil, search, shuffle

- "whenever you draw a card": `youDrawCard()`; "your second card each turn": `youDrawSecondCardEachTurn()`; "your third": `youDrawNthCardEachTurn(3)`; "your first or second": one ability of `youDrawNthCardEachTurn(1)` and `youDrawSecondCardEachTurn()`; "your first card during each of your draw steps": `youDrawFirstCardInDrawStep()`
- "an opponent draws a card": `opponentDrawsCard()`; "their second card each turn": `opponentDrawsSecondCardEachTurn()`; "except the first one they draw in each of their draw steps": `opponentDrawsCardExceptFirstInDrawStep()`; "enchanted player draws a card": `enchantedPlayerDrawsCard()`
- "whenever you discard a card": `youDiscardCard()`, "a creature card" `.withFilter(new CardTypePredicate(CardType.CREATURE))`; "one or more cards": `youDiscardOneOrMoreCards()`; "an opponent discards a card": `opponentDiscardsCard()`
- "a spell or ability an opponent controls causes you to discard a card": `opponentCausesYouToDiscardCard()`; "… this card": `opponentCausesYouToDiscardThisCard()`
- "whenever you cycle a card" (or "another card"): `youCycleCard()`; "a player cycles a card": `playerCyclesCard()`
- "when you cycle this card": `youCycleThisCard()`; "when you discard this card": `youDiscardThisCard()`. Neither needs a zone.
- `youScry()`, `opponentScries()`, `youSurveil()`, `opponentSurveils()`, `youSearchYourLibrary()`, `opponentSearchesTheirLibrary()`, `opponentShufflesLibrary()`

`LibraryTriggers` (`service/trigger/pipeline`) lists the triggers it matches; one it doesn't list never triggers.

## Taps and untaps

- "whenever you tap this permanent for mana": `tappedForMana()`
- "whenever a player taps a land for mana": `playerTapsLandForMana()`; narrower wordings have their own (`youTapLandForMana()`, `opponentTapsLandForMana()`, `enchantedLandTappedForMana()`, `youTapThisLandForMana()`); "a permanent": `playerTapsPermanentForMana()`
- "you tap a creature / nonland permanent / artifact token for mana": `youTapCreatureForMana()`, `youTapNonlandPermanentForMana()`, `youTapArtifactTokenForMana()`
- "this becomes tapped": `becomesTapped()`; "for the first time during each of your turns": `becomesTappedForFirstTimeDuringYourTurn()`; "while it has a -1/-1 counter on it": `becomesTapped().withFilter(…)`
- "a creature you control becomes tapped during your turn, if it's the first time that creature has become tapped this turn": `creatureYouControlBecomesTappedForFirstTimeDuringYourTurn()`
- "enchanted (equipped, fortified) permanent becomes tapped": `enchantedPermanentBecomesTapped()`
- "a permanent you control / an opponent controls becomes tapped": `permanentYouControlBecomesTapped()`, `permanentOpponentControlsBecomesTapped()`, "a Merfolk" with `.withFilter(…)`; "a [quality] permanent becomes tapped": one ability with both conditions
- "you tap an untapped creature an opponent controls": `youTapPermanentOpponentControls()`; "becomes tapped to pay a teamwork cost": `tappedToPayTeamworkCost()`
- "this becomes untapped": `becomesUntapped()`; "a permanent you control": `permanentYouControlBecomesUntapped()`; "a permanent": `permanentBecomesUntapped()`; "you untap one or more permanents during your untap step": `youUntapPermanentsDuringUntapStep()`

A granted ability keeps its limit for each granting permanent.

## Life

- "you gain life": `youGainLife()`; "an opponent gains life": `opponentGainsLife()`; "a player gains life": `playerGainsLife()`
- "you lose life", "an opponent loses life", damage included: `youLoseLife()`, `opponentLosesLife()`; "for the first time during each of their turns": `opponentLosesLifeForFirstTimeDuringTheirTurn()`
- "you gain or lose life", "a player loses life": one ability with both conditions
- "you pay life": `youPayLife()`

## Saga chapters

- "I —": `addTrigger(Triggers.chapter(1), effect)`. Several calls with the same number build one chapter ability; "I, II —" is
  one call for each chapter, each with its own effect instances.
- A chapter that targets: `target(filter[, min, max]).addTrigger(Triggers.chapter(N), …)`, `0, 1` only for "up to one".
- A chapter takes no `TriggerOptions` (it throws): its lore threshold is its only intervening "if" (CR 715.2b), so an "if" in a
  chapter's text is a `ConditionalEffect`.
- "Whenever the final chapter ability of a Saga you control triggers / resolves": `finalChapterAbilityTriggers()`,
  `finalChapterAbilityResolves()`; `ONCE_EACH_TURN` is the only option they take.

## Player and keyword actions

Crimes, dice, coin flips, the monarch, the Ring, investigate, clash, conjure, seek, discover, forage, foretell, exert, collect
evidence, dungeons, losing the game; explores, connives, exploits, fights, mutates, plotted (`ActionTriggers` matches them):

- `youCommitCrime()`, `opponentCommitsCrime()`, `youRollOneOrMoreDice()`, `youWinCoinFlip()`, `youBecomeMonarch()`, `ringTemptsYou()`, `youClash()`, `playerLosesGame()`, `creatureYouControlExplores()`, `exploits()`, `becomesPlotted()`, `mutates()`, …
- "whenever you roll a 4 or higher": an event condition
- "when this creature exploits a creature, draw two cards and lose 2 life": `addTrigger(Triggers.exploits(), new DrawCardEffect(2), new LoseLifeEffect(2))`
- "explores a land card", "exploits a non-Human creature": `.withFilter(cardPredicate)`
- "whenever you set a non-ongoing scheme in motion": `youSetSchemeInMotion().withFilter(…)`

## Control changes, attaching, crew, day and night, Rooms, Planechase

`ControlChangeTriggers`, `AttachmentTriggers`, `CrewTriggers`, `DayNightTriggers`, `RoomTriggers` and `SagaTriggers`
(`service/trigger/pipeline`) list the ones they match.

- "when you gain control of this from another player": `youGainControlOfThis()`; "when you lose control of this": `youLoseControlOfThis()`; "an opponent gains control of a permanent you control": `opponentGainsControlOfPermanentYouControl()`
- "an Aura becomes attached to this": `auraBecomesAttachedToThis()`; "this Equipment becomes attached to a creature": `becomesAttachedToCreature()`
- "crews a Vehicle": `crewsVehicle()`, `creatureYouControlCrewsVehicle()`; "saddles a Mount or crews a Vehicle during your main phase": `saddlesOrCrewsDuringMainPhase()`
- "becomes crewed / saddled": `becomesCrewed()`, `becomesSaddled()`; "for the first time each turn": `becomesCrewedForFirstTimeEachTurn()`, `becomesSaddledForFirstTimeEachTurn()`; stationed: `becomesStationed()`
- "day becomes night or night becomes day": `dayBecomesNightOrNightBecomesDay()`
- "you fully unlock a Room": `youFullyUnlockRoom()`; "when you unlock this door": `doorUnlocked(door)`, 0 the left door and 1 the right one
- Planechase, functioning from the command zone: `planeswalkToThis()`, `planeswalkAwayFromThis()`, `chaosEnsues()`, `encounterThis()`

## State triggers

A trigger on the game state (CR 603.8), "when you control no Islands":

- `Triggers.battlefieldHasAtMost(n, permanentPredicate)`, `battlefieldHasAtLeast`
- "when this creature has flying", layer-aware: `Triggers.sourceState(permanentPredicate)`
- anything else: `Triggers.state((gameData, source, controllerId) -> …)`
- `.withSource(…)`, `.withBattlefieldAtMost(…)` and `.referencing(…)` (a permanent the effect refers to) narrow them; "if this
  permanent is an enchantment" is `withInterveningIf(…)`. `Triggers.state()` alone and a `StateTriggerEffect` are rejected.

## Delayed abilities

An ability a resolution creates for a duration ("until end of turn, whenever …", "when that creature dies this turn", "whenever it
attacks this turn"):

- `RegisterGlobalTriggeredAbilityEffect(new TriggeredAbility(trigger, effects), Duration)`, or its `untilYourNextTurn` and
  `nextThisTurn` ("the next time")
- about the target: `GrantEffectToTargetEffect.delayedTriggerAboutTargetThisTurn(ability)`
- "when that creature leaves the battlefield this turn": `RegisterDelayedEventTriggerEffect.whenLeavesThisTurn(subject, effects)`
- "when that creature dies this turn, if …": `ResolveEffectOnTargetDeathThisTurnEffect.ifCondition`

Its source is the spell or ability that created it (CR 603.7d, 603.7e), never the creature the event is about:

- "It" / "that creature" is the event's object: `Subjects.triggering()`, `PutCountersEffect` (acts on the non-targeting creature the
  event names), `DestroyTargetPermanentEffect(Subjects.triggering())`, `DealDamageEffect.byTriggeringPermanent` for "it deals
  damage". Never `Subjects.source()`, `PutCountersEffect.onSelf` or another source-reading effect.
- "You" is the delayed ability's controller: "you draw" is `DrawCardEffect`, "when it dies under your control" the trigger filter
  `PermanentControlledBySourceControllerPredicate`.
- "This creature" is the maker's source permanent, which the entry names (Kjeldoran Elite Guard's `SacrificeSelfEffect`, Electric
  Seaweed's damage); "whenever another creature dies" is `Triggers.creatureDies(ObjectRelation.ANOTHER)`.
- "That creature's controller", of a dying creature: `Subjects.controllerOf(Subjects.triggering())`, never a target player.
