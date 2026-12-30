# ACTIVATED_ABILITY_GUIDE

`.withExilesSourceFromHand()` exiles the source card instead of discarding it. Mana abilities resolve immediately; non-mana abilities are put on the stack after the source is exiled, as with Glamorous Outlaw.

Quick reference for building `ActivatedAbility` instances. Covers all constructor overloads, all parameters, and when to use each variant.

`Triggers.sourceYouControlDealsNoncombatDamageToOpponent()` scans the damaging source controller's battlefield and fires only from the noncombat player-damage path. Chandra's Pyreling uses it with `SequenceEffect.of(BoostEffect.self(1, 0), GrantKeywordEffect(DOUBLE_STRIKE, Subjects.source()))`.

## Fields reference

| Field | Type | Description |
|-------|------|-------------|
| `requiresTap` | `boolean` | `true` if the ability has {T} in its cost (tap as cost) |
| `requiresUntap` | `boolean` | `true` if the ability has {Q} in its cost (untap as cost); set via `.withRequiresUntap()`, never combined with `requiresTap` |
| `manaCost` | `String` | Mana cost string like `"{2}{B}"`, or `null` for no mana cost |
| `manaCostOfEnchantedPermanent` | `boolean` | Uses the mana cost of the permanent enchanted by this Aura; set via `.withManaCostOfEnchantedPermanent()` |
| `effects` | `List<CardEffect>` | Effects to resolve (costs first, then actual effects) |
| `description` | `String` | Rules text shown to the player (e.g. `"{T}: Draw a card."`) |
| `targetFilter` | `TargetFilter` | Restricts valid targets (permanent filter or stack filter) |
| `loyaltyCost` | `Integer` | Planeswalker loyalty cost (e.g. `+1`, `-2`, `-8`). `null` for non-planeswalker abilities. `0` when `variableLoyaltyCost` is `true` |
| `variableLoyaltyCost` | `boolean` | `true` for -X loyalty abilities where X is chosen by the player. The chosen X is passed as xValue |
| `maxActivationsPerTurn` | `Integer` | Maximum activations per turn (printed fixed number). `null` for unlimited |
| `maxActivationsPerTurnAmount` | `DynamicAmount` | Board-derived per-turn cap for "Activate no more times each turn than [count]" (Withering Wisps). Re-evaluated at every activation. Set via `.withMaxActivationsPerTurn(amount, description)`; `null` for no dynamic cap |
| `timingRestriction` | `ActivationTimingRestriction` | When the ability can be activated. `null` for default (instant speed) |
| `requiredControlledSubtype` | `CardSubtype` | Subtype you must control N+ of to activate (e.g. `CardSubtype.VAMPIRE`). `null` for no restriction |
| `requiredControlledSubtypeCount` | `int` | Minimum count of `requiredControlledSubtype` permanents you must control. `0` when unused |

**Targeting is computed from effects and ability filters** — `ActivatedAbility.isNeedsTarget()` and `isNeedsSpellTarget()` are derived getters, never stored as fields. An ability-side `targetFilter` is itself targeting information, including when the effect is target-neutral (for example, looking at a target player's library). For Cards, use `EffectResolution.needsTarget(card)` / `EffectResolution.needsSpellTarget(card)` instead. Override `targetSpec()` on your effect record to return a non-NONE `TargetSpec` (category + `harmful` flag + optional predicate) — see `EFFECTS_INDEX.md`.

### ActivationTimingRestriction values

| Value | Use when |
|-------|----------|
| `SORCERY_SPEED` | Equip abilities, sorcery-speed activated abilities |
| `ONLY_DURING_YOUR_TURN` | Activate only during your turn (any phase/step, instant speed) |
| `ONLY_DURING_YOUR_UPKEEP` | Abilities that can only be used during your upkeep |
| `ONLY_DURING_ANY_UPKEEP` | Abilities usable during any player's upkeep step (only checks `currentStep == UPKEEP`, not the active player). Pair with `.withActivatableByAnyPlayer()` for "any player may activate this ability but only during any upkeep step" (Infinite Hourglass) |
| `ONLY_DURING_YOUR_DRAW_STEP` | Abilities usable only during the activating player's draw step (`currentStep == DRAW` and activator == active player). Pair with `.withActivatableByAnyPlayer()` for "any player may activate this ability but only during their draw step" (Well of Knowledge) |
| `ONLY_DURING_OPPONENTS_UPKEEP` | Abilities usable only during an upkeep step of a turn whose active player is not the activating player (`currentStep == UPKEEP` **and** activator != active player). Trade Caravan |
| `ONLY_DURING_OPPONENTS_TURN` | Activate only during a turn whose active player is not the activating player (`activator != gameData.activePlayerId`). Ghost Town's "Activate only if it's not your turn." |
| `ONLY_DURING_OPPONENTS_TURN_BEFORE_COMBAT` | Abilities usable only during a turn whose active player is not the activating player **and** only in a step before the combat phase (`TurnStep.isBeforeCombat()` — untap/upkeep/draw/precombat main). Maddening Imp |
| `ONLY_WHILE_ATTACKING` | Activate only if this creature is attacking (checks `permanent.isAttacking()`) |
| `ONLY_WHILE_ATTACKING_OR_BLOCKING` | Activate only if this creature is attacking or blocking (checks `permanent.isAttacking() \|\| permanent.isBlocking()`). Sawback Manticore |
| `ONLY_BEFORE_ATTACKERS_DECLARED` | Activate only during your turn, before attackers are declared (active player + step before `DECLARE_ATTACKERS`). Stern Marshal |
| `BEFORE_ATTACKERS_DECLARED` | Activate only before attackers are declared (any player's turn). Read with `GameData.isBeforeFirstCombats`, so a turn with multiple combats only allows activation before the first declare-attackers step. Norritt |
| `BEFORE_BLOCKERS_DECLARED` | Activate only before blockers are declared (any player's turn). Read with `GameData.isBeforeFirstCombats`, so a turn with multiple combats only allows activation before the first declare-blockers step. Acidic Dagger |
| `BEFORE_COMBAT_DAMAGE` | Activate only before the combat damage step (any player's turn). Uses `GameData.isBeforeFirstCombats(COMBAT_DAMAGE)`. Angus Mackenzie |
| `ONLY_BEFORE_END_OF_COMBAT` | Activate only during a step that precedes the end of combat step, on any player's turn (`gameData.currentStep.isBeforeEndOfCombat()`). Dwarven Sea Clan |
| `ONLY_DURING_COMBAT` | Activate only during the combat phase (checks `gameData.currentStep.isCombatPhase()`). Jade Statue |
| `ONLY_DURING_END_OF_COMBAT` | Activate only during the end of combat step (`currentStep == END_OF_COMBAT`). Desert |
| `ONLY_DURING_DECLARE_ATTACKERS_IF_ATTACKED` | Activate only during the declare attackers step and only if you've been attacked this step (a creature is attacking you or a planeswalker you control). Kongming's Contraptions. Checks `gameData.currentStep == DECLARE_ATTACKERS` + `CombatHistory.playerWasAttacked(gd.turnHistory(), playerId)` |
| `ONLY_DURING_DECLARE_BLOCKERS` | Activate only during the declare blockers step (`currentStep == DECLARE_BLOCKERS`). General Jarkeld |
| `ONLY_DURING_COMBAT_AFTER_BLOCKERS_DECLARED` | Activate during declare blockers, combat damage, or end of combat. Trap Runner |
| `ONLY_DURING_DECLARE_BLOCKERS_IF_BLOCKED` | Activate only during the declare blockers step and only if at least one creature is blocking this creature (`gameQueryService.isBlockedByAnyCreature`). Grizzled Wolverine |
| `ONLY_WHILE_CREATURE` | Abilities on creature lands that only work while animated |
| `ONLY_WHILE_ANIMATED_BY_ITS_OWN_ABILITY` | An ability granted by the permanent's own animation ("becomes a creature with '{B}: Regenerate this creature'"); another effect animating it does not grant it |
| `CAST_NONCREATURE_SPELL_THIS_TURN` | Activate only if you've cast a noncreature spell this turn (checks `gameQueryService.playerCastNoncreatureSpellThisTurn()`). Seeker of Insight |
| `METALCRAFT` | Activate only if you control three or more artifacts |
| `COVEN` | Activate only if you control three or more creatures with different powers (checks distinct effective powers via `gameQueryService.isCovenMet()`). Ambitious Farmhand |
| `MORBID` | Activate only if a creature died this turn (checks `gameQueryService.isMorbidMet()`) |
| `POWER_4_OR_GREATER` | Activate only if this creature's power is 4 or greater (checks effective power incl. static bonuses) |
| `RAID` | Activate only if you attacked this turn (checks `AttackHistory.attacked`). Works with both battlefield and graveyard activated abilities |

---

## Constructor quick-pick guide

### 1. Basic ability (most common)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
```

**Use when:** Simple tap ability, mana ability, pump, or any ability with no target restrictions.

```java
// Tap to deal damage to any target
new ActivatedAbility(true, null, List.of(DealDamageEffect.toAnyTarget(3)),
    "{T}: Kamahl, Pit Fighter deals 3 damage to any target.")

// Pay mana to pump self
new ActivatedAbility(false, "{R}", List.of(BoostEffect.self(1, 0)),
    "{R}: Furnace Whelp gets +1/+0 until end of turn.")

// Tap + mana to mill
new ActivatedAbility(true, "{2}", List.of(new MillEffect(2, Subjects.targetPlayer())),
    "{2}, {T}: Target player mills two cards.")
```

Cards: `KamahlPitFighter`, `FurnaceWhelp`, `Millstone`, `ProdigalPyromancer`, `ArcanisTheOmnipotent`

### 1a. "{T}: Add …" mana ability

```java
addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));         // {T}: Add {G}.
addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS, 3));  // {T}: Add {C}{C}{C}.
addActivatedAbility(ManaAbilities.tapForAnyColor());                // {T}: Add one mana of any color.
```

**Use when:** Any "{T}: Add …" ability of a nonbasic land, mana creature or mana rock (CR 605.1a). It is an
ordinary activated ability in the card's activated ability list, so it takes an ability index like the
others; a card adds it after its other activated abilities, so
Mutavault's "{1}: … becomes a 2/2" is ability 0. One ability that adds several mana is one
`ActivatedAbility` (Gyre Engineer's "{T}: Add {G}{U}." has two `AwardManaEffect`s).

A land with a basic land type doesn't print that type's ability: the type gives it "{T}: Add [mana]"
(CR 305.6), so the constructor of a basic land (Forest, Dryad Arbor), a dual land (Badlands, Steam Vents) or a Triome
adds no mana ability for its types. The engine lists those intrinsic abilities, in type line order, after the
permanent's printed and granted abilities
(`GameQueryService.missingIntrinsicManaAbilities`), follows the type when an effect changes it (CR 305.7), and
`ManaAbilities.intrinsic(card)` / `withIntrinsic(card)` give it for a card that isn't on the battlefield.

A "Sacrifice this: …" ability is an activated ability with `SacrificeSelfCost` in its effects (Seal of
Cleansing, Aura of Silence), activated like any other.

---

### 2. Ability with target filter

```java
new ActivatedAbility(requiresTap, manaCost, effects, description, targetFilter)
```

**Use when:** Ability targets a permanent but only specific ones (e.g. "target creature with power 2 or less", "target blue or red creature").

```java
// Target creature with power 2 or less
new ActivatedAbility(true, null, List.of(new MakeCreatureUnblockableEffect()),
    "{T}: Target creature with power 2 or less can't be blocked this turn.",
    new PermanentPredicateTargetFilter(
        new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentPowerAtMostPredicate(2)
        )),
        "Target creature's power must be 2 or less"
    ))

// Target blue or red creature
new ActivatedAbility(false, "{2}", List.of(BoostEffect.target(1, 0)),
    "{2}: Target blue or red creature gets +1/+0 until end of turn.",
    new PermanentPredicateTargetFilter(
        new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentColorInPredicate(Set.of(CardColor.BLUE, CardColor.RED))
        )),
        "Target must be a blue or red creature"
    ))
```

Cards: `CraftyPathmage`, `HateWeaver`, `FemerefArchers`, `IcyManipulator`

---

### 3. Ability with max activations per turn

```java
new ActivatedAbility(requiresTap, manaCost, effects, description, maxActivationsPerTurn)
```

**Use when:** Ability text says "Activate only once each turn" or similar.

```java
// Activate only once per turn
new ActivatedAbility(false, "{2}", List.of(BoostEffect.self(2, 2)),
    "{2}: This creature gets +2/+2 until end of turn. Activate only once each turn.", 1)
```

**Note:** This overload has the same parameter types as the targetFilter variant (`String` for description, then `Integer` vs `TargetFilter`), so the compiler resolves them by type. Use this when you need a per-turn limit but no target filter.

**Counting:** uses are counted per object and, within it, per ability, not per position in the effective ability list (`ActivationUseLedger.useIndex`). The object is the permanent, or a card in another zone in its current stay there (`ActivationUseKey`, CR 602.5b, 400.7), so a limit holds for graveyard, hand, exile, stack and command-zone abilities too and a card that left its zone and came back may activate again. A printed ability is keyed by its index among the card's printed abilities (what `ActivationCount` names); a granted/temporary ability by its acquisition id, or else its granting permanent + description (CR 602.5c), mapped to a stable game-long key in `GameData.nonPrintedAbilityUseKeys`. Losing an ability or an earlier grant ending therefore never moves a count onto another ability.

---

### 3b. Ability with max activations per *game* (`.withMaxActivationsPerGame`)

```java
new ActivatedAbility(...).withMaxActivationsPerGame(1)
```

**Use when:** Ability text says "Activate only once" (no "each turn") — the cap spans the whole game, not the turn.

```java
// {1}{R}: This creature gets +2/+0 and gains flying. … Activate only once and only if you control a snow Mountain.
new ActivatedAbility(false, "{1}{R}",
        List.of(BoostEffect.self(2, 0), new GrantKeywordEffect(Keyword.FLYING, Subjects.source()),
                RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endStep(ActivePlayer.ANY),
                        SacrificeSelfEffect.ofTriggeringPermanent(true, null))),
        "…")
    .withMaxActivationsPerGame(1)
    .withRequiredControlledPermanents(new PermanentAllOfPredicate(List.of(
            new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN),
            new PermanentHasSupertypePredicate(CardSupertype.SNOW))), 1, "snow Mountains")
```

Counted in `GameData.activatedAbilityUsesThisGame` (permanent id → ability use key → count), which is never cleared at turn cleanup — only by Karn's game restart. Because the count is keyed by permanent id, a permanent that leaves and re-enters the battlefield is a new object and may activate again (CR 400.7). Goblin Ski Patrol.

---

### 3c. Exhaust ability (`.withExhaust()`)

Exhaust is a whole-game, once-per-permanent activated ability. Mark the ability separately from
the activation cap so cards with "whenever you activate an exhaust ability" can distinguish it
from ordinary abilities.

```java
new ActivatedAbility(false, "{4}", List.of(effect),
        "Exhaust — {4}: [effect] (Activate each exhaust ability only once.)")
    .withMaxActivationsPerGame(1)
    .withExhaust()
```

Use `Triggers.youActivateExhaustAbility()` for a trigger that watches the
controller's exhaust activations. The trigger is collected once the exhaust ability is on the stack.
For a trigger that functions while its source card is in the graveyard and returns that card from
there (Afterburner Expert), use `Triggers.youActivateExhaustAbility() from the graveyard`;
the trigger pipeline reads the cards in every graveyard that have such an ability there.

---

### 3c. Modal ability ("{cost}: Choose one …")

Put a raw `ChooseOneEffect` in the ability's effect list. Unlike a modal *spell* (mode unwrapped at cast time in `SpellCastingService`), an activated ability keeps the `ChooseOneEffect` on the stack and `ChooseOneEffectHandler` prompts for the mode as the ability resolves. A mode may hold several effects via `ChooseOneOption(label, List.of(...))`.

```java
// {G}: Choose one. Activate only once each turn.
addActivatedAbility(new ActivatedAbility(false, "{G}", List.of(new ChooseOneEffect(List.of(
        new ChooseOneEffect.ChooseOneOption(RHINO_MODE, List.of(
                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(GrantSubtypeEffect.becomes(CardSubtype.RHINO), Subjects.source()),
                new SetBasePowerToughnessEffect(4, 4, Subjects.source()),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source()))),
        …))),
        "{G}: Choose one. Activate only once each turn.", 1));
```

**Limitation:** the per-mode `targetFilter` is only wired into the cast path, so modes must be non-targeting. Skinshifter. When the modes need *different* targets, split the ability into one `ActivatedAbility` per mode sharing the same cost — a mode is chosen while the ability is activated (CR 601.2b via CR 602.2b), at the same time as its targets, so this is behaviourally identical and each mode can declare its own target filter (Disciple of the Ring). When every mode applies to the *same* target creature, use `ChooseOneForTargetPermanentEffect.creature(options)` instead — it declares a benign `CREATURE` target spec, so the target is chosen at activation and the mode still at resolution (Nature's Blessing). Tests answer the prompt with `harness.handleListChoice(player, modeLabel)`.

---

For modal abilities whose mode must be selected during activation, add
`.withModalChoiceAtActivation()`; the activation's `xValue` is the zero-based mode index and
the selected mode is placed on the stack immediately. For "choose one that hasn't been chosen",
also add `.withModalModesMustBeUnused()`. The engine records the selected mode label on the
source permanent after activation legality and costs succeed, so each mode is available once per
permanent object.

### 4. Ability with timing restriction

```java
new ActivatedAbility(requiresTap, manaCost, effects, description, timingRestriction)
```

**Use when:** The ability can only be activated at specific times.

```java
// Regenerate, only while this land is animated by its own ability (it grants the regeneration)
new ActivatedAbility(false, "{B}", List.of(new RegenerateEffect()),
    "{B}: Regenerate this creature.",
    ActivationTimingRestriction.ONLY_WHILE_ANIMATED_BY_ITS_OWN_ABILITY)

// Sorcery-speed sacrifice ability
new ActivatedAbility(false, null,
    List.of(new SacrificeSelfCost(), new ChooseCardsFromTargetHandEffect(1, List.of(), HandChoiceDestination.DISCARD)),
    "Sacrifice: Target player reveals their hand...",
    ActivationTimingRestriction.SORCERY_SPEED)
```

Cards: `SpawningPool` (ONLY_WHILE_ANIMATED_BY_ITS_OWN_ABILITY), `ThrullSurgeon` (SORCERY_SPEED), `ColossusOfSardia` (ONLY_DURING_YOUR_UPKEEP), `SkyshroudRanger` (SORCERY_SPEED), `VonaButcherOfMagan` (ONLY_DURING_YOUR_TURN)

**Note:** For abilities that target spells on the stack (e.g. activated counter ability), spell targeting is auto-derived from effects (e.g. `UnlessPaysEffect.targetSpec()` returns `benign(SPELL_ON_STACK)`). Use a `StackEntryPredicateTargetFilter` if target legality is restricted.

---

### 5. Loyalty ability (planeswalkers)

```java
new ActivatedAbility(loyaltyCost, effects, description)
```

**Use when:** Planeswalker loyalty ability with no target restrictions.

```java
// +1: Create a token
new ActivatedAbility(+1, List.of(new CreateTokenEffect("Kithkin", 1, 1, CardColor.WHITE, Set.of(CardColor.GREEN, CardColor.WHITE), List.of(CardSubtype.KITHKIN))),
    "+1: Create a 1/1 green and white Kithkin creature token.")

// -8: look at the top X cards (X = your life total), put any number of matching ones onto the battlefield, shuffle
new ActivatedAbility(-8, List.of(LookAtTopCardsOfTargetLibraryEffect.lookingAt(new ControllerLifeTotal(), Subjects.you()),
        ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK, filter), Integer.MAX_VALUE, label),
        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
        new ShuffleLibraryEffect(Subjects.you())),
    "\u22128: Look at the top X cards...")
```

Cards: `AjaniOutlandChaperone`

---

### 6. Loyalty ability with target filter

```java
new ActivatedAbility(loyaltyCost, effects, description, targetFilter)
```

**Use when:** Planeswalker loyalty ability that targets a specific permanent.

```java
// -2: Deal 4 damage to target tapped creature
new ActivatedAbility(-2, List.of(DealDamageEffect.toTargetCreature(4)),
    "\u22122: Ajani deals 4 damage to target tapped creature.",
    new PermanentPredicateTargetFilter(
        new PermanentIsTappedPredicate(),
        "Target must be a tapped creature"
    ))
```

Cards: `AjaniOutlandChaperone`

---

### 7. Variable loyalty ability (-X)

```java
ActivatedAbility.variableLoyaltyAbility(effects, description, targetFilter)
```

**Use when:** Planeswalker -X loyalty ability where the player chooses X (e.g. "−X: Deal X damage to target creature"). The chosen X is stored as `xValue` on the stack entry and also used as the loyalty cost (removing X counters).

```java
// −X: Chandra Nalaar deals X damage to target creature.
ActivatedAbility.variableLoyaltyAbility(
    List.of(DealDamageEffect.toTargetCreature(new XValue())),
    "\u2212X: Chandra Nalaar deals X damage to target creature.",
    null)
```

Cards: `ChandraNalaar`

---

### 8. Ability with subtype count restriction

```java
new ActivatedAbility(requiresTap, manaCost, effects, description, requiredControlledSubtype, requiredControlledSubtypeCount)
```

**Use when:** Ability text says "Activate only if you control N or more [subtype]" (e.g. "Activate only if you control five or more Vampires").

```java
// {B}: Transform Bloodline Keeper. Activate only if you control five or more Vampires.
new ActivatedAbility(false, "{B}",
    List.of(new TransformSelfEffect()),
    "{B}: Transform Bloodline Keeper. Activate only if you control five or more Vampires.",
    CardSubtype.VAMPIRE, 5)
```

Cards: `BloodlineKeeper`

---

### 8a. Ability with predicate-count restriction (`.withRequiredControlledPermanents`)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
    .withRequiredControlledPermanents(PermanentPredicate predicate, int count, String description)
```

**Use when:** Ability text says "Activate only if you control N or more [permanents matching a predicate]" where the filter is a **color/type/etc.** rather than a creature subtype (use section 8 for subtypes). `description` is the plural noun phrase spliced into the error message ("Activate only if you control N or more <description>"). Validated in `AbilityActivationService` via `gameQueryService.countControlledPermanentsMatching`.

```java
// {B}, {T}: Each opponent loses 1 life. Activate only if you control two or more black permanents.
new ActivatedAbility(true, "{B}",
    List.of(new LoseLifeEffect(1, Subjects.eachOpponent())),
    "{B}, {T}: Each opponent loses 1 life. Activate only if you control two or more black permanents.")
    .withRequiredControlledPermanents(new PermanentColorInPredicate(Set.of(CardColor.BLACK)), 2, "black permanents")
```

Cards: `LeechriddenSwamp`

---

### Time-counter payment from a permanent or suspended card

Use `RemoveTimeCounterFromPermanentOrSuspendedCardCost` for an activated ability that lets its
controller remove a time counter from either a permanent they control or a suspended card they
own. If more than one eligible object exists, the engine presents a mixed permanent/card choice.

```java
new ActivatedAbility(false, "{1}{R}",
    List.of(new RemoveTimeCounterFromPermanentOrSuspendedCardCost(),
            BoostEffect.self(2, 0)),
    "{1}{R}, Remove a time counter from a permanent you control or suspended card you own: "
            + "This creature gets +2/+0 until end of turn.")
```

Used by `RiftElemental` (`FUT`).

### 8a-counters. Ability gated on counters on the source (`.withRequiredSourceCounters`)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
    .withRequiredSourceCounters(CounterType counterType, int count)
```

**Use when:** Ability text says "Activate only if there are N or more [type] counters on this permanent." Checked against the **source permanent itself** (`permanent.getCounterCount(type) >= count`) in `ActivationLegality.checkTiming` — source-exact, unlike the board-wide `.withRequiredControlledPermanents`. Does NOT remove the counters (that would be `RemoveCounterFromSourceCost`).

```java
// {1}, {T}: <detain effect>. Activate only if there are three or more brick counters on this artifact.
new ActivatedAbility(true, "{1}",
    List.of(new LockTargetPermanentEffect(true, true, true, Duration.UNTIL_YOUR_NEXT_TURN)),
    "{1}, {T}: Until your next turn, ...")
    .withRequiredSourceCounters(CounterType.BRICK, 3)
```

Cards: `EdificeOfAuthority`

---

### 8a-graveyard. Ability gated on cards in the controller's graveyard (`.withRequiredGraveyardCards`)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
    .withRequiredGraveyardCards(CardPredicate predicate, int count, String description)
```

**Use when:** Ability text says "Activate only if there are N or more [matching] cards in your graveyard" (e.g. Gate to the Afterlife's "six or more creature cards in your graveyard"). Counts only **non-token** cards in the controller's own graveyard matching the `CardPredicate`, in `ActivationLegality.checkTiming`. `description` is the noun phrase spliced into the error ("Activate only if there are N or more <description>").

```java
// {2}, {T}, Sacrifice this artifact: <tutor>. Activate only if there are six or more creature cards in your graveyard.
new ActivatedAbility(true, "{2}",
    List.of(new SacrificeSelfCost(), new SearchLibraryEffect(new CardNamedPredicate("God-Pharaoh's Gift"), LibrarySearchDestination.BATTLEFIELD).andOrIn(Zone.GRAVEYARD, Zone.HAND)),
    "{2}, {T}, Sacrifice Gate to the Afterlife: Search your graveyard, hand, and/or library for a card named God-Pharaoh's Gift and put it onto the battlefield. ...")
    .withRequiredGraveyardCards(new CardTypePredicate(CardType.CREATURE), 6, "creature cards in your graveyard")
```

Cards: `GateToTheAfterlife`

---

### 8a-condition. Ability gated on an arbitrary Condition (`.withActivationCondition`)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
    .withActivationCondition(Condition condition, String description)
```

**Use when:** Ability text says "Activate only if …" and the gate is a **compound** condition the typed helpers above cannot express alone (notably OR of board + graveyard Desert). Reuses the sealed `Condition` hierarchy / `ConditionEvaluationService` (same `AnyOf` + `ControlsPermanent` + `Conditions.cardsInGraveyardAtLeast` pattern as Sidewinder Naga / Desert's Hold). `description` is the full error message thrown when the condition is not met. Prefer `.withRequiredControlledPermanents` / `.withRequiredGraveyardCards` / timing enums when they cover the oracle text by themselves.

```java
// {T}: deals 1 damage to target player or planeswalker.
// Activate only if you control a Desert or there is a Desert card in your graveyard.
new ActivatedAbility(true, null,
    List.of(DealDamageEffect.toTargetPlayerOrPlaneswalker(1)),
    "{T}: … Activate only if you control a Desert or there is a Desert card in your graveyard.")
    .withActivationCondition(
        new AnyOf(List.of(
            new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.DESERT)),
            Conditions.cardsInGraveyardAtLeast(1, new CardSubtypePredicate(CardSubtype.DESERT)))),
        "Activate only if you control a Desert or there is a Desert card in your graveyard")
```

Cards: `WallOfForgottenPharaohs`

For a turn-scoped OR gate that checks either an oil counter removal from a permanent the
activating player controlled or an oil-bearing permanent entering a graveyard, use
`OilCounterEventThisTurn`. The engine records both event forms centrally and clears them at turn
progression; `ChurningReservoir` is the reference implementation.

For "Activate only if you created a token this turn," use `Conditions.createdTokenThisTurn()` with
`.withActivationCondition`. Token creation is recorded when a token enters the battlefield and
cleared during turn progression; `IdolOfOblivion` is the reference implementation.

For an Aura ability gated on what it is attached to ("Activate only if enchanted creature is white"), use
`EnchantedPermanentMatches(PermanentPredicate filter, String description)` — false unless the source is an
attached Aura whose host matches the predicate. Nature's Chosen:
`new EnchantedPermanentMatches(new PermanentColorInPredicate(Set.of(CardColor.WHITE)), "enchanted creature is white")`.

Also used for graveyard activated abilities whose gate needs the source card itself (e.g. Ashen Ghoul's
`CardsAboveSelfInGraveyard(3, CardTypePredicate(CREATURE))` with `ONLY_DURING_YOUR_UPKEEP`). Evaluated by
`ActivationLegality`'s timing check via `ConditionContext.forCard`.

Cards: `AshenGhoul`

---

### 8a-dynamic-limit. Per-turn activation cap computed from the board (`.withMaxActivationsPerTurn`)

```java
new ActivatedAbility(requiresTap, manaCost, effects, description)
    .withMaxActivationsPerTurn(DynamicAmount amount, String description)
```

**Use when:** Ability text says "Activate no more times each turn than [some count]" — the cap is not a
printed number, so the `Integer maxActivationsPerTurn` constructor parameter can't express it. The amount is
re-evaluated from the current game state at **every** activation (`AmountEvaluationService` with the source
permanent + its controller in context), so losing the counted permanents mid-turn lowers the cap immediately.
`description` is spliced into the activation error message ("… no more times each turn than <description> (N)").
A cap of 0 blocks activation entirely. Composes with the fixed `maxActivationsPerTurn` (both are enforced).

```java
// {B}: This enchantment deals 1 damage to each creature and each player.
// Activate no more times each turn than the number of snow Swamps you control.
new ActivatedAbility(false, "{B}", List.of(DealDamageEffect.toEachCreature(1).andTo(Subjects.eachPlayer())), "{B}: …")
    .withMaxActivationsPerTurn(
        new PermanentCount(new PermanentAllOfPredicate(List.of(
                new PermanentHasSubtypePredicate(CardSubtype.SWAMP),
                new PermanentHasSupertypePredicate(CardSupertype.SNOW))), CountScope.CONTROLLER),
        "the number of snow Swamps you control")
```

Cards: `WitheringWisps`

---

### 8b. Ability any player may activate

```java
new ActivatedAbility(false, null, effects, description).withActivatableByAnyPlayer()
```

**Use when:** Ability text says "Any player may activate this ability" (e.g. Oona's Prowler).
The `.withActivatableByAnyPlayer()` fluent flag lets a player who does **not** control the
source activate it; that activating player pays the costs (mana/discard/etc.) from their own
resources, while the effect still resolves against the source permanent (e.g. `BoostEffect.self`
applies to the source regardless of who activated). Resolution finds the source across all
battlefields when the activator isn't the controller.

```java
// Discard a card: Oona's Prowler gets -2/-0 until end of turn. Any player may activate this ability.
new ActivatedAbility(false, null,
    List.of(new DiscardCardTypeCost(null, null), BoostEffect.self(-2, 0)),
    "Discard a card: Oona's Prowler gets -2/-0 until end of turn. Any player may activate this ability.")
    .withActivatableByAnyPlayer()
```

Cards: `OonasProwler`, `Mercenaries`, `ArmageddonClock`, `InfiniteHourglass`, `AetherStorm`, `FeralHydra`

Use `.withActivatableOnlyByOwner()` when the source card's owner is the only player allowed to
activate the ability. This also makes the ability reachable from another player's battlefield after
a control change. `PersonalIncarnation` uses it for its damage-redirection ability.

Chain `.withActivatableOnlyByEnchantedPermanentController()` on top of the any-player flag for an
Aura ability only the enchanted permanent's controller may activate ("That creature's controller may
sacrifice a permanent…", Volrath's Curse). The any-player flag makes the Aura reachable from a
battlefield the activator doesn't control; the second flag rejects every player except the enchanted
permanent's controller (`ActivationLegality.validate`).

```java
// Sacrifice a permanent: the enchanted creature's controller ignores this Aura until end of turn.
new ActivatedAbility(false, null,
    List.of(new SacrificePermanentCost(new PermanentTruePredicate(), "a permanent"),
            new IgnoreSourceAuraEffectsUntilEndOfTurnEffect()), description)
    .withActivatableByAnyPlayer()
    .withActivatableOnlyByEnchantedPermanentController()
```

Cards: `VolrathsCurse`

Chain `.withActivatableOnlyByOpponents()` instead for "Only your opponents may activate this
ability" (Soul Ransom) — same two-flag shape, but the second flag rejects only the source
permanent's own controller. Pair it with an effect that acts on the source's controller rather than
the entry's controller (`SacrificeSelfEffect(source(), controllerOf(source()))` and `DrawCardEffect(2, controllerOf(source()))`), since the activator is the opponent.

```java
// Discard two cards: this Aura's controller sacrifices it, then draws two cards.
new ActivatedAbility(false, null,
    List.of(new DiscardCardTypeCost(null, null, 2),
            new SacrificeSelfEffect(Subjects.source(), Subjects.controllerOf(Subjects.source())),
            new DrawCardEffect(2, Subjects.controllerOf(Subjects.source()))), description)
    .withActivatableByAnyPlayer()
    .withActivatableOnlyByOpponents()
```

Cards: `SoulRansom`

---

### 8b. Untap-symbol cost `{Q}` (`.withRequiresUntap()`)

```java
new ActivatedAbility(false, "{1}{W}{W}", effects, description).withRequiresUntap()
```

**Use when:** the ability's cost includes the untap symbol `{Q}` (e.g. Order of Whiteclay).
Pass `requiresTap = false` (never combine `{T}` and `{Q}`) and chain `.withRequiresUntap()`.
The source must be **tapped** to activate; paying the cost **untaps** it. Creatures obey the
same summoning-sickness restriction as `{T}` (CR 302.6). No enchanted-permanent-tap triggers
fire (untapping, not tapping).

Cards: `OrderOfWhiteclay`

---

### 9. Equipment ability (equip with sorcery speed + controlled creature filter)

```java
new EquipActivatedAbility(manaCost)
```

**Use when:** Any equipment card with a mana-cost-only equip ability. `EquipActivatedAbility` extends `ActivatedAbility` and wires up `EquipEffect`, sorcery-speed timing, and the "target creature you control" filter automatically — only the mana cost varies.

Cards: `LoxodonWarhammer` ({3}), `LeoninScimitar` ({1}), `BarkOfDoran` ({1}), `WhispersilkCloak` ({2})

For an ability granted by an Equipment that uses "Unattach [this Equipment]" as a cost, use
`new UnattachSourceEquipmentCost()` before the ability's resolving effects. The activation flow
detaches the granting Equipment and leaves it on the battlefield.

For an ability on a permanent that says "Unattach an Equipment from [this permanent]" and uses
that Equipment's mana value as X, use `new UnattachEquipmentFromSourceCost()`. It searches all
battlefields for an Equipment attached to the source, detaches the chosen Equipment, and records
its mana value as the activated ability's X value.

For an ability granted by an Equipment that uses "Exile [this Equipment]" as a cost, use
`new ExileSourceEquipmentCost()` before the ability's resolving effects. The activation flow
exiles the granting Equipment.

For "this Equipment can be attached only to …" use the three-argument overload
`new EquipActivatedAbility(manaCost, restrictionPredicate, failureMessage)`, which ANDs the
predicate onto the "creature you control" filter, **and** call `setAttachRestriction(predicate)` on
the card so the same requirement is enforced continuously — an Equipment whose host stops matching
becomes unattached as a state-based action (CR 704.5n, `AuraAttachmentService`). Konda's Banner
(legendary creature only).

---

### 10. Full constructor (all parameters)

```java
new ActivatedAbility(requiresTap, manaCost, effects,
    description, targetFilter, loyaltyCost, maxActivationsPerTurn, timingRestriction)
```

**Use when:** None of the simpler overloads fit. Pass `null` for unused optional parameters.

---

### 11. Multi-target ability constructor

```java
new ActivatedAbility(requiresTap, manaCost, effects, description,
    multiTargetFilters, minTargets, maxTargets)
```

**Use when:** The ability targets multiple permanents or players. Each position in `multiTargetFilters` (a `List<TargetFilter>`) constrains the corresponding target selection. Use `PlayerPredicateTargetFilter` for player-targeting positions or permanent filters for permanent-targeting positions. `minTargets` and `maxTargets` define the required count. The frontend enters multi-target selection mode when `maxTargets > 1`. Targets are passed via `StackEntry.getTargetIds()`.

For separate instances of "target" that may choose the same object (an Equipment that is also a creature), add
`.withAllowSharedTargets()`; a card's spell and triggers use `setAllowSharedTargets(true)`.

Cards: `BrassSquire` (2 targets: Equipment + creature), `SoulConduit` (2 targets: player + player)

**Filterless "any target" group** ("−6: deals 6 damage to each of up to six targets" — Chandra, the Firebrand): pass `multiTargetFilters = List.of()` with `minTargets 0` / `maxTargets 6` on the full ctor. With no global and no per-position filter, `ValidTargetService`/`TargetLegalityService` derive the slot type from the effects' `targetSpec()`: when every permanent-targeting effect also targets players the slot is "any target", so players are offered alongside creatures and planeswalkers and every other permanent type is rejected. A filterless group is routed onto the multi-target path by `maxTargets > 1` even though `isMultiTarget()` (per-position filters) is false — X-scaled groups stay on the single-target path.

**Exactly X targets** (Runed Arch, Alexi, Zephyr Mage): use the constructor taking a single `targetFilter`, then chain `.withExactXTargets()`. Both effective target bounds equal the announced X, including zero, with no fixed cap. `TargetLegalityService.checkMultiTargetAbility(..., xValue)` enforces that count and `ValidTargetService.computeValidTargetsForAbility(..., xValue)` reports it to the client. Per-position filtering falls back to the ability's single `targetFilter`, and the chosen group rides on `StackEntry.getTargetIds()`, so handlers that iterate over that list work unchanged. The older `.withXScaledTargets()` clamps configured numeric bounds to X; do not use `100, 100` to encode an exact-X requirement.

```java
addActivatedAbility(new ActivatedAbility(true, "{X}",
        List.of(new SacrificeSelfCost(), new MakeCreatureUnblockableEffect()),
        "{X}, {T}, Sacrifice this artifact: X target creatures with power 2 or less can't be blocked this turn.",
        creatureWithPowerAtMost2Filter)
        .withExactXTargets());
```

**Minimum X:** chain `.withMinimumXValue(n)` when an activated ability says that X cannot be
zero or has another printed lower bound. The activation legality check and dry-run availability
query both use this bound; the chosen value still flows to the stack entry as normal.

**Dynamic maximum target count:** use `.withDynamicMaxTargets(amount)` with a multi-target-capable
full constructor when the maximum is computed from the battlefield as the ability is activated
(for example, "up to X target creatures, where X is the number of Bobbleheads you control"). Keep
the configured maximum as a generous static ceiling, such as `100`; target enumeration and
activation legality both apply the evaluated amount.

Test harness: `activateAbilityWithMultiTargets(player, permanentIndex, abilityIndex, xValue, targetIds)`.

---

### 12. Graveyard activated ability

```java
addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(requiresTap, manaCost, effects, description))
```

**Use when:** The card has an activated ability that can be used while it is in the graveyard (e.g. "{3}{R}{R}: Return ~ from your graveyard to your hand."). These are distinct from `Triggers.upkeep(ActivePlayer.YOU) from the graveyard` triggered abilities — graveyard activated abilities can be activated at instant speed whenever the player has priority, not just during upkeep.

- The `AbilityZones.GRAVEYARD` argument makes it function from the graveyard (CR 113.6); a card has one activated ability list, each ability with its zones
- The ability is exposed via `Card.getActivatedAbilities(Zone.GRAVEYARD)`
- Activated as an `ActivationRequest` from `ActivationSource.InGraveyard` through `AbilityActivationPipeline` (`GameService.activateGraveyardAbility` builds it; harness `activateGraveyardAbility`)
- Blocked by Pithing Needle (checks `ActivatedAbilitiesOfChosenNameCantBeActivatedEffect`)
- Creates a `StackEntry` with `StackEntryType.ACTIVATED_ABILITY` using the Card reference (no source permanent)
- Frontend sends `ACTIVATE_GRAVEYARD_ABILITY` message with `graveyardCardIndex` and `abilityIndex`
- `CardView` includes `graveyardActivatedAbilities` list for frontend rendering

```java
// {3}{R}{R}: Return Magma Phoenix from your graveyard to your hand.
addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
    false, "{3}{R}{R}",
    List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
    "{3}{R}{R}: Return Magma Phoenix from your graveyard to your hand."));
```

Cards: `MagmaPhoenix`

### 12a. Exile activated ability

```java
addActivatedAbility(new ActivatedAbility(
    false, "{3}{B/G}{B/G}",
    List.of(new ReturnSourceCardFromExileToBattlefieldEffect(true)),
    "{3}{B/G}{B/G}: Put this card from exile onto the battlefield tapped. Activate only as a sorcery.",
    ActivationTimingRestriction.SORCERY_SPEED).withZones(AbilityZones.EXILE));
```

`addActivatedAbility(AbilityZones.EXILE, ability)` is the same thing.

**Use when:** The card has an ability that functions while the card is in exile. These abilities use
`ActivatedAbility.withZones(AbilityZones.EXILE)` and are activated by card id, not an exile list index, because the
exile zone is unified and can contain cards owned by different players.

- The ability is read through `Card.getActivatedAbilities(Zone.EXILE)` and exposed through `CardView.exileActivatedAbilities`
- Activation is an `ActivationRequest` from `ActivationSource.InExile` through `AbilityActivationPipeline` (GS
  `activateExiledAbility`, the `ACTIVATE_EXILED_ABILITY` message, harness `activateExiledAbility`); only the card's owner
  may activate it, and the card is never a permanent: locks and taxes on abilities of permanents of some type
  (Cursed Totem, Gloom) don't reach it (CR 109.2), while Suppression Field's tax does. Costs such as Greater Gargadon's
  sacrifice are paid through the pipeline's cost handlers
- The source card remains in exile until the ability resolves, so the return effect does nothing if it
  has moved elsewhere in response

Card: `TorrentElemental`

**Command-zone abilities** (Derevi, Empyrial Tactician's "{1}{G}{W}{U}: Put Derevi onto the battlefield from the command
zone", CR 113.6m) are `addActivatedAbility(AbilityZones.COMMAND, ability)`: read through
`Card.getActivatedAbilities(Zone.COMMAND)`, never offered on the battlefield, activated by its owner as an
`ActivationRequest` from `ActivationSource.InCommandZone` (`GameService.activate` / harness `activateCommandZoneAbility`). Don't gate a
battlefield ability with `SourceCardInCommandZone` instead.

**Targeted graveyard abilities** (e.g. Gryff's Boon "{cost}: Return this card … attached to target creature") use an effect with a non-`NONE` `targetSpec()` plus an optional `TargetFilter` on the `ActivatedAbility`. Activation accepts `targetId` via `activateGraveyardAbility(..., xValue, targetId)` / wire `ActivateGraveyardAbilityRequest.targetId`. The stack entry carries the target and `ability.getTargetFilter()` so illegal targets fizzle on resolution.

**Graveyard abilities targeting graveyard cards** (Soul of Innistrad "{3}{B}{B}, Exile this card from your graveyard: Return up to three target creature cards from your graveyard to your hand") pass a list of card ids: `activateGraveyardAbility(..., xValue, targetId, graveyardTargetIds)` / `ActivateGraveyardAbilityRequest.graveyardCardIds` / harness `activateGraveyardAbilityWithGraveyardTargets(player, graveyardCardIndex, abilityIndex, ids)`. The ids are validated by `TargetLegalityService.checkMultiTargetGraveyardAbility` **before** any cost is paid (CR 601.2c), so a self-exiling ability may legally target its own source card — that target is simply gone by resolution. They ride on the stack entry as `targetCardIds` with `Zone.GRAVEYARD`, the same shape the battlefield path uses (`activateAbility(..., Zone.GRAVEYARD, targetIds)`).

**Multi-target graveyard abilities** (Soul of Shandalar "{3}{R}{R}, Exile this card from your graveyard: It deals 3 damage to target player or planeswalker and 3 damage to up to one target creature that player … controls") declare `multiTargetFilters` + `minTargets`/`maxTargets` on the graveyard ability exactly as a battlefield ability would, `MultiTargetConstraint` included. `ActivationTargets.checkCardTargets` detects them (`isMultiTarget() || maxTargets > 1`) and reuses the same id-list parameter for the announced targets: they go through `TargetLegalityService.checkMultiTargetAbility` before any cost is paid and land in the stack entry's flat `targetIds` (no `Zone.GRAVEYARD`), so ordinary multi-target handlers resolve them unchanged. Harness: `activateGraveyardAbilityWithTargets(player, graveyardCardIndex, abilityIndex, targetIds)`. Wire: the ids reuse `ActivateGraveyardAbilityRequest.graveyardCardIds`; the frontend enumerates each position via `ValidTargetsRequest.graveyardCardIndex` + `abilityIndex`.

```java
addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
    false, "{3}{W}",
    List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceCard()).underControlOf(Subjects.you()).attachedTo(Subjects.target())),
    "{3}{W}: Return this card … attached to target creature. Activate only as a sorcery.",
    TargetFilters.creature(),
    null, null, ActivationTimingRestriction.SORCERY_SPEED));
```

Cards: `GryffsBoon`

**Embalm / Eternalize** ("{cost}, Exile this card from your graveyard: Create a token that's a copy of it, except ... Activate only as a sorcery.") is a graveyard activated ability whose cost exiles the source card. Use `ExileSelfFromGraveyardCost()` (paid at activation, before the ability hits the stack, so it can't be activated twice off the same card) plus `Card.embalmCopy()` / `Card.eternalizeCopy()` (a `CreateTokenCopyOfTargetPermanentEffect` of `source()` with the color, Zombie type and P/T exceptions and `.withoutManaCost()`) for the transformed copy, and `ActivationTimingRestriction.SORCERY_SPEED` (enforced for abilities in every zone by `ActivationLegality`).

Plain embalm and eternalize are `addEmbalm` / `addEternalize` — pass the cost and the card's own
creature types, which is the only part of the reminder text that varies between cards (the
subtypes are loaded from Scryfall after the constructor runs, so they cannot be derived here):

```java
addEmbalm("{5}{W}", "Angel");          // Angel of Sanctions   → white Zombie Angel token
addEternalize("{3}{W}{W}", "Cat");     // Adorned Pouncer      → 4/4 black Zombie Cat token
```

Underneath, both build the shape below — reach for it directly only when the ability is not plain
embalm/eternalize (an extra activation cost, a different token transformation):

```java
addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
    false, "{5}{W}",
    List.of(
        new ExileSelfFromGraveyardCost(),
        Card.embalmCopy()),
    "Embalm {5}{W} (...)",
    ActivationTimingRestriction.SORCERY_SPEED));

// Eternalize: same shape but a BLACK Zombie with a fixed 4/4 base P/T.
Card.eternalizeCopy();
// A different transformation: build the copy profile and end it with .withoutManaCost().ofSource().
```

**Scavenge** is `addScavenge("{2}{B}")` (CR 702.97a) — `ExileSelfFromGraveyardCost()` plus
`PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new SourceCardPower())`, a
`TargetFilters.creature()` filter and `SORCERY_SPEED`. The count is `SourceCardPower`, not
`SourcePower`: the scavenged card was exiled as a cost and never was a permanent, so the number
comes from the card. Cards: `SewerShambler`. `Card.scavengeAbility(cost)` builds the same
`ActivatedAbility` standalone — used by `GrantGraveyardAbilityToCardsEffect`'s `PerCard.SCAVENGE_FOR_MANA_COST` (Varolz, the
Scar-Striped) to grant scavenge for each graveyard creature card's own mana cost. Both mark the
ability `withScavenge()` (`isScavengeAbility()`): as it is activated, the activation pipeline fixes
the counter count at the card's power before its cost exiles it, keeping every other property of
the ability. A card with scavenge always uses `addScavenge` (Dodgy Jalopy too: its power is its own
characteristic-defining power), never a hand-written "Scavenge ..." ability.

**Unearth** is `addUnearth("{B}")` — returns the card itself from the graveyard with haste, exiled
at the beginning of the next end step, sorcery speed only. It makes no token, so
`isEmbalmOrEternalize()` is false for it. Sedris, the Traitor King grants unearth to *other*
creatures and is unrelated to this helper.

**Extra activation costs on Embalm/Eternalize** (e.g. Sunscourge Champion's "Eternalize—{2}{W}{W}, Discard a card"): just add the cost effect to the list alongside `ExileSelfFromGraveyardCost`. A `DiscardCardTypeCost(null, null)` in a graveyard ability is now honored — activation suspends on a `DiscardCostChoice` (unpayable/empty hand → activation is illegal), the source is exiled first, and the ability completes after the discard is chosen (the request waits in `GameData.pendingActivation` until the card is chosen, as a battlefield activation's does). The token's own ETB triggers fire when it enters.

Cards: `AngelOfSanctions` (Embalm), `AdornedPouncer` (Eternalize), `SunscourgeChampion` (Eternalize + discard cost; ETB `GainLifeEffect(new SourcePower())`)

**X-cost graveyard abilities** are supported: use an `{X}...` mana cost and read the paid X at
resolution via `entry.getXValue()` in your effect handler. The paid X flows through
`activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, xValue)` onto the stack
entry (harness: `activateGraveyardAbility(player, gyIndex, abilityIndex, xValue)`; frontend routes any
graveyard ability whose cost contains `{X}` through the X-value prompt). Cards: `Evershrike`
(`{X}{W/B}{W/B}: Return this card from your graveyard to the battlefield. You may put an Aura card with
mana value X or less from your hand onto the battlefield attached to it. If you don't, exile this
creature.` — self-return `PutCardsOntoBattlefieldEffect(sourceCard())` + `PutCardsOntoBattlefieldEffect.fromYourHand(AllOf(CardCouldEnchantPredicate(returnedThisResolution()), CardStatAmountPredicate.manaValueAtMost(XValue())), label, put -> put.attachedTo(returnedThisResolution()))` + `ConditionalEffect(NotCondition(HappenedThisWay.returned()), exile)`).

---

### 13. Hand activated ability (Reinforce)

```java
addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, manaCost, effects, description, targetFilter))
```

**Use when:** The card has an activated ability usable only while it is in the owner's hand. Currently this is the **Reinforce** keyword ("Reinforce N—{cost} ({cost}, Discard this card: Put N +1/+1 counters on target creature.)"). Discarding the source card is an intrinsic part of the cost — the engine handles it; do **not** add a discard cost effect.

- Uses `Card.addActivatedAbility(AbilityZones.HAND, …)` / exposed via `Card.getActivatedAbilities(Zone.HAND)`
- Activated as an `ActivationRequest` from `ActivationSource.InHand` through `AbilityActivationPipeline` (`GameService.activateHandAbility` builds it): targets are checked by `ActivationTargets`, the mana and costs are paid, `HandAbilitySteps` discards the source card (its discard triggers wait above the ability), then the ability goes on the stack targeting the chosen permanent
- Targeting is a normal `TargetFilter` on the `ActivatedAbility` (e.g. `PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), ...)`)
- Frontend sends `ACTIVATE_HAND_ABILITY` with `handCardIndex`, `abilityIndex`, `targetId`, `xValue`; `CardView.handActivatedAbilities` exposes it
- Harness: `harness.activateHandAbility(player, handCardIndex, targetId)` (or `(..., targetId, xValue)` for an X cost)
- **Reinforce X** ("Reinforce X—{X}{W}{W}"): use an `{X}...` mana cost and a `new XValue()` amount on the counter effect. The paid X flows through `activateHandAbility(..., xValue)` onto the stack entry's `xValue`, which `XValue` reads at resolution.
- **`.withExilesSourceFromHand()`** — "Exile this card from your hand: Add {G}" (Elvish Spirit Guide). The intrinsic cost exiles the source instead of discarding it, so no discard triggers fire. The ability is a mana ability (`AwardManaEffect`) and therefore resolves immediately into the controller's pool without using the stack (CR 605.1a, 605.3b); `AbilityActivationPipeline` resolves it as soon as its costs are paid. Card: `e/ElvishSpiritGuide.java`.

```java
// Reinforce 2—{2}{W} ({2}{W}, Discard this card: Put two +1/+1 counters on target creature.)
addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{2}{W}",
    List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 2)),
    "Reinforce 2—{2}{W} ({2}{W}, Discard this card: Put two +1/+1 counters on target creature.)",
    TargetFilters.creature()));

// Reinforce X—{X}{W}{W} (Swell of Courage) — X counters via new XValue()
addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{X}{W}{W}",
    List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue())),
    "Reinforce X—{X}{W}{W} (...)",
    TargetFilters.creature()));
```

Cards: `BurrentonBombardier`

#### Cycling

Plain cycling is `addCycling("{2}")` — do not build it by hand. It registers the hand ability
and derives the reminder text from the cost, which matters because
`ActivatedAbility.isCyclingAbility()` decides what counts as cycling by reading the description
(the name segment before the first `{` must end in "cycling"). A retyped or reworded string
silently stops being cycling as far as the engine is concerned.

```java
addCycling("{1}{U}"); // Cycling {1}{U} ({1}{U}, Discard this card: Draw a card.)
```

Cycling that does something extra when activated is a *different* ability and keeps its explicit
construction — list the extra effect ahead of the draw, and keep the "Cycling {cost} (…)"
description so it is still recognised:

```java
// Renewed Faith: "Cycling {1}{W}. When you cycle this card, you may gain 2 life."
addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{1}{W}",
    List.of(new MayEffect(new GainLifeEffect(2), "Gain 2 life?"), new DrawCardEffect(1)),
    "Cycling {1}{W} ({1}{W}, Discard this card: Draw a card.)"));
```

Typecycling and landcycling (`Islandcycling`, `Basic landcycling`) search rather than draw, so
they are built explicitly too; `isCyclingAbility()` still recognises them by the name segment.

Static effects that grant a typecycling ability to cards in hand use the
`HandAbilityGrantingEffect` capability and `GrantHandActivatedAbilityToCardsEffect`. The effective
ability list is the card's printed hand abilities followed by matching grants from permanents on
the battlefield; the same list is used by activation and card-view projection. Homing Sliver uses
this for Slivercycling {3} in each player's hand.

Cards: `DesertCerodon` (plain), the Sojourners and Resounding cycles (with an extra effect)

#### Ninjutsu

Ninjutsu is `addNinjutsu("{2}{U}{U}")` — do not build it by hand. It registers a hand ability
flagged `ActivatedAbility.isNinjutsuAbility()` carrying a single `NinjutsuEffect`, and that flag is
what makes `AbilityActivationPipeline` treat it as ninjutsu: it pays the mana (activation taxes
included), returns the unblocked attacking creature `GameService.activateHandAbility` names by
`targetId` (a **cost** — `CostKey.ability(0)` in the `ActivationRequest` — not a target; the generic
targeting validation is skipped) to its owner's hand, and leaves the source card in hand, revealed,
until the ability resolves (CR 702.49a/b).

`NinjutsuEffectHandler` then moves the card from hand onto the battlefield tapped and attacking the
same defender the returned creature was attacking — that defender is captured at activation time and
baked into the `NinjutsuEffect(attackTargetId)` snapshot, because the returned attacker is gone by
resolution (CR 702.49c). The ninja was never declared as an attacker, so no attack triggers or attack
legality checks run.

`Card.ninjutsuAbility(cost)` builds the same flagged ability for static grants to creature cards in
hand. A battlefield trigger watching those grants is
`Triggers.youActivateAbility().withKind(AbilityTrigger.AbilityKind.NINJUTSU)`; a ninjutsu activation
is matched against the activation event like any other ability's, after its costs are paid, so
every "whenever [a player] activates an ability" trigger sees it.

Only a creature matching `PermanentIsUnblockedAttackingPredicate` **on the activating player's own
battlefield** is a legal cost; that predicate already refuses steps before declare blockers.

```java
addNinjutsu("{2}{U}{U}");
```

Cards: `HigureTheStillWind`

#### Hand ability targeting graveyard cards (Faerie Macabre)

A "Discard this card: ..." hand ability whose effect targets cards in graveyards (not a battlefield
permanent) uses the same `addActivatedAbility(AbilityZones.HAND, …)` registration with **no `TargetFilter`** — the
graveyard targets are supplied at activation time as a list of card IDs.

```java
// Discard this card: Exile up to two target cards from graveyards. (Faerie Macabre)
addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, null,
    List.of(ExileCardsEffect.cards(
            Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2))),
    "Discard this card: Exile up to two target cards from graveyards."));
```

- Activated through `AbilityActivationPipeline` (`GameService.activateHandAbilityWithGraveyardTargets` builds the
  request; `ActivationTargets.validateHandTargets` checks the graveyard targets via
  `TargetLegalityService.checkMultiTargetGraveyardAbility`, discards the
  source card, then pushes the ability with `Zone.GRAVEYARD` + `targetCardIds`). The
  `ExileCardsEffect` handler exiles the chosen cards; because targets are locked before
  the discard, the source card itself is never a legal target.
- Frontend sends `ACTIVATE_HAND_ABILITY` with `handCardIndex`, `abilityIndex`, `graveyardCardIds`.
- Harness: `harness.activateHandAbilityWithGraveyardTargets(player, handCardIndex, graveyardCardIds)`

Cards: `FaerieMacabre`

---

## Mana ability riders ("Add {X}. When you do, ...")

`GivePoisonCountersEffect` with recipient `CONTROLLER` is also supported as a mana-ability rider (Noxious Bayou). New rider effects belong in a `ManaAbilityEffectHandler` under `service/effect/manafx` so the class-keyed mana-ability registry handles them without adding engine-level type dispatch.

`MillEffect` with recipient `CONTROLLER` is also supported as a reflexive mana-ability rider (Shaun & Rebecca, Agents). The mana-ability classifier treats this controller-only mill form as an inline rider; targeted and opponent-recipient mill effects remain stack abilities.

An ability that produces mana and has no target/loyalty cost is a **mana ability** (resolves immediately, no stack). The other effects in its list resolve inline with the mana in `ActivatedAbilityExecutionService.doResolveManaAbility`. Supported inline effects include `GainLifeEffect`, `DealDamageEffect.to(Subjects.you(), n)`, `PutCountersEffect.onSelf` (Pyramid of the Pantheon: `{2}, {T}: Add one mana of any color. Put a brick counter on this artifact.` — the counter is placed on the source, respecting `cantHaveCounters`), and `RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn` (Ether, with `CardPredicateUtils.instantOrSorcery()` and `CopyTriggeringSpellEffect`: `{T}, Exile this artifact: Add {U}. When you next cast an instant or sorcery spell this turn, copy that spell.`). A `ConditionalEffect` wrapping one of those is also supported — the condition is evaluated at mana-ability resolution and the wrapped effect runs only when met (Avid Reclaimer: `{T}: Add {G} or {U}. If you control a Nissa planeswalker, you gain 2 life.`). **"Add [mana]. When you do, [effect]"** is a reflexive triggered ability, which can't add mana and so is not part of the mana ability (CR 603.12, 605.5a): write `new QueueReflexiveAbilityEffect(effect)` after the mana effect (Rubble Rouser: `QueueReflexiveAbilityEffect(DealDamageEffect.to(EACH_OPPONENT, 1))`; Shaun & Rebecca, Agents: `QueueReflexiveAbilityEffect(MillEffect(2, Subjects.you()))`), and `ReflexiveManaAbilityRiderEffectHandler` queues it with the other mana-ability triggers. Never write the bare effect: a `MillEffect` (any recipient) or an effect that draws from a library, such as `DrawCardEffect`, makes the ability use the stack instead, and an effect placed on a mana ability but not handled in `doResolveManaAbility` is silently dropped. To support a new inline effect, add a branch there.

## Costs in the effects list

Sacrifice and discard costs go in the `effects` list BEFORE the actual effect. The engine processes them in order.

All cost effects implement the `CostEffect` marker interface (which extends `CardEffect`). When creating a new cost effect, implement `CostEffect` instead of `CardEffect` — this ensures it is automatically filtered out during effect snapshotting and excluded from mana ability detection. It must say how it is paid as a spell's cost (`paidWith()`: the action, the objects its payment names, their number when the record fixes one, and whether X is part of it): `PaidWith.NOTHING` when a payment names nothing, `PaidWith.NOT_FOR_SPELLS` for a cost no spell pays, which a cast then refuses. A cost a spell pays with objects also gives its handler a `question(...)`, whose words come from the record's description, so write that as the noun with its article ("a creature", not "Sacrifice a creature").

**Naming a cost's objects.** An activation names what each cost takes as a `CostPayment` in its `ActivationRequest`, keyed `CostKey.ability(i)` where `i` is the cost's position among the ability's `CostEffect`s in effects-list order; the sacrifice tax and the additional costs permanents impose are `CostKey.of(CostKey.Group.IMPOSED, 0)` and `IMPOSED, 1…`. A cost the request doesn't name is asked for, one prompt at a time, and nothing is paid until every cost is chosen and checked (CR 601.2h via 602.2b). Tests usually answer the prompts; to name objects up front, build the request and call `harness.getGameService().activate(...)` (e.g. `.pay(CostPayment.handCard(CostKey.ability(0), handIndex))`, as `harness.activateStackAbility` does). A new cost type needs a `CostHandler` (`CostHandlerRegistry`, and `TestCostHandlers` for unit tests); exert is the cost `ExertSelfCost`, not a flag on an effect.

**Cost-vs-effect sacrifice invariant (rules-critical).** A sacrifice written *before the colon* of an **activated ability** is a **cost** — it MUST use a `Sacrifice…Cost` record so it is paid at activation, before priority passes. Never model an activated ability's sacrifice cost as a `Sacrifice…Effect` on the stack: that would hand opponents a response window they should not get and snapshot the sacrificed permanent's characteristics at the wrong time. Conversely, a sacrifice that happens during **resolution** — a spell's effect, a triggered ability, a delayed sacrifice, or anything written *after* the colon ("…: create a token, **then** sacrifice a creature") — is genuinely part of the effect and MUST use a `Sacrifice…Effect`; there is no cost there to pay. For characteristic-dependent sacrifice costs (X = the sacrificed creature's power/toughness/mana value/color symbols), `SacrificePermanentCost` snapshots those at payment time via its `tracking…()` withers — no effect-time workaround is needed.

| Cost effect | Constructor | Use when |
|------------|-------------|----------|
| `SacrificeSelfCost` | `()` or `(true)` | "Sacrifice this: ...". `(true)` snapshots this permanent's effective power into xValue at payment (Mausoleum Wanderer) |
| `SacrificePermanentCost.creature()` | `()` | "Sacrifice a creature: ..." |
| `SacrificePermanentCost.creature().snapshottingPermanent()` | `()` | preserve the sacrificed creature's last-known battlefield characteristics for a later effect in the same ability (Pyre of Heroes) |
| `SacrificePermanentCost.anotherCreature()` | `()` | "Sacrifice another creature: ..." (`excludeSource` prevents sacrificing the source) |
| `SacrificePermanentCost` | `(new PermanentIsArtifactPredicate(), "an artifact", false)` | "Sacrifice an artifact: ..." (`excludeSource=false` so an artifact source can sacrifice itself) |
| `SacrificePermanentCost` | `(PermanentPredicate filter, String description)` or `(PermanentPredicate filter, String description, boolean excludeSource)` | "Sacrifice an artifact or creature: ..." or "Sacrifice a Goblin: ..." — generic predicate-based sacrifice. Use `PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(), new PermanentHasSubtypePredicate(CardSubtype.GOBLIN)))` and `excludeSource=false` for subtype creature costs that can sacrifice the source. The 4-arg form `(filter, description, excludeSource, trackSacrificedPower)` snapshots the sacrificed permanent's effective power into the ability's xValue at payment — Freyalise Supplicant (`PermanentAllOfPredicate(creature + PermanentColorInPredicate(RED, WHITE))` + `DealDamageEffect.toAnyTarget(new Divided(new XValue(), 2))`). The 5-arg form adds `trackSacrificedManaValue` — Soldevi Adnate (`AwardManaEffect(ManaColor.BLACK, new XValue())`, a mana ability, `excludeSource=false` so it can eat itself). The 6-arg form adds `trackSacrificedToughness` — Korozda Guildmage (`creature + PermanentNotPredicate(PermanentIsTokenPredicate)` + `CreateTokenEffect(new XValue(), …)`) |
| `ExilePermanentCost` | `(PermanentPredicate filter, String description[, boolean excludeSource[, boolean trackExiledManaValue[, boolean trackWithSource]]])` | "Exile a creature you control: ..." or another predicate-based permanent exile cost. `trackExiledManaValue=true` snapshots the exiled permanent's mana value into the ability's xValue; `trackWithSource=true` associates the exiled card with the activating permanent |
| `ExileArtifactsWithTotalManaValueCost` | `()` | "Exile one or more other artifacts you control with total mana value X: ..."; prompts for a non-empty subset, sums the selected artifacts' mana values into the ability's xValue, and exiles them as the activation cost |
| `CraftMaterialCost` | `()`, `(CardSubtype)`, `(count, requiredType, nonlandOnly, requireActivatedAbility)`, or `fromGraveyard(count, CardPredicate)` | Craft's alternative material. The default exiles exactly one other artifact permanent you control or artifact card in your graveyard; pass `null` for `requiredType` to allow any other permanent/card. The subtype form requires exactly one matching permanent/card. Use `oneOrMore()` or `oneOrMore(subtype)` for open-ended craft costs, `nonlandsWithActivatedAbilities(N)` for N+ nonlands with activated abilities, or `fromGraveyard(count, predicate)` for a minimum number of matching cards from the controller's graveyard only. Pair with `ExileSelfCost` and a return-from-exile transformed effect. |
| `SacrificePermanentCost.of` | `(int count, PermanentPredicate filter)` | "Sacrifice three artifacts: ..." (use with matching predicate; the source can be one of them) |
| `SacrificeDistinctNamePermanentsCost` | `(int count, PermanentPredicate filter)` | "Sacrifice three artifact tokens with different names: ..." — matching permanents are chosen with distinct names and sacrificed together once all choices are made |
| `SacrificePermanentCost.all` | `(PermanentPredicate filter)[.trackingPower()]` | "Sacrifice all matching permanents you control: ..." — pays automatically, including the source when it matches; zero matching permanents is legal. Also a spell's additional cost (`addCastingCost`): Soulblast (creatures, total power as X), Kaervek's Spite (all permanents) |
| `SacrificePermanentsSequenceCost` | `(List<PermanentPredicate> filters, List<String> descriptions)` | "Sacrifice a green creature, a white creature, and a blue creature: ..." (Angel's Herald) — one distinct permanent per per-slot filter, in order. Use this single cost, NOT several `SacrificePermanentCost` entries: the activation resume path carries only one cost effect through interactive picks, so multiple distinct sacrifice costs on one ability would silently skip the 2nd/3rd. Only offers a slot permanents whose selection still leaves a full matching for the remaining slots (no dead-end mid-payment). Slot filters see the ability's source card, so a slot may be `PermanentIsSourceCardPredicate()` for "…, and this creature" — Urborg Panther ("Sacrifice a creature named Feral Shadow, a creature named Breathstealer, and this creature") uses two `PermanentNamedPredicate`s plus that source slot, which pins the third sacrifice to the activating Panther rather than any copy |
| `ReturnPermanentToHandCost` | `youControl(filter, "land you control")` / `youControl(count, filter, "lands you control")` | "Return a land / two lands you control to their owner's hand: ..." (returns N matching permanents you control as cost; the source counts when it matches). Works with battlefield, hand and graveyard activated abilities |
| `ReturnSelfToHandCost` | `()` | "Return this [permanent] to its owner's hand: ..." — bounces the source permanent as the activation cost (Cycle of Life, Ovinomancer). Paid in `ActivatedAbilityExecutionService` before the ability goes on the stack, so the ability still resolves from an empty battlefield slot. Pair with a `null` mana cost; combine with `requiresTap = true` when the cost is `{T}, Return this …` |
| `TapMultiplePermanentsCost` | `(int count, PermanentPredicate filter)` or `(int, PermanentPredicate, boolean excludeSource)` | "Tap N untapped [matching] you control: ..." — taps N untapped matching permanents as cost (Captivating Vampire, Gilt-Leaf Archdruid, Crackleburr's damage half). Combine `PermanentIsCreaturePredicate` + `PermanentColorInPredicate` via `PermanentAllOfPredicate` for "tap two red creatures". The 3-arg `(DynamicAmount, PermanentPredicate, boolean)` form takes `new XValue()` for "Tap X untapped [matching] you control" — X announced at activation (Aryel, Knight of Windgrace); `TapMultiplePermanentsCostHandler.count` evaluates it. |
| `WaterbendCost` | `(int amount)` | Waterbend cost: each untapped artifact or creature tapped while paying the waterbend cost pays for one generic mana. An activation asks its player which permanents to tap (`ActivatedAbilityCostPermanents`, before anything is paid) unless every candidate must be tapped or none can be; the mana pool pays the rest. A test with mana and an untapped artifact or creature answers with `handleMultiplePermanentsChosen` (an empty list pays all mana). |
| `UntapMultiplePermanentsCost` | `(int count, PermanentPredicate filter)` or `(int, PermanentPredicate, boolean excludeSource[, boolean opponentControlled])` | Untap-symbol `{Q}` mirror of `TapMultiplePermanentsCost`: "Untap N tapped [matching] you control: ..." — valid choices are *tapped* matching permanents, which get untapped as cost. Pair with `.withRequiresUntap()` on the ability. Crackleburr ("Untap two tapped blue creatures you control"). With `opponentControlled = true` the choices come from opponents' battlefields instead and the ability keeps `{T}`, not `{Q}`; a `count = 1` instance also keeps the untapped permanent on the activation for `AwardManaOfTypeLandsCouldProduceEffect` over `UNTAPPED_FOR_COST` (Benthic Explorers). |
| `SacrificePermanentCost.x` / `.xAtLeastOne` | `(PermanentPredicate filter)` | "Sacrifice X [matching]: ..." — sacrifices X permanents matching the filter, where X is the ability's xValue chosen at activation (the sacrifice-analog of `TapMultiplePermanentsCost` with an `XValue` count). Use `xAtLeastOne` for "sacrifice one or more" / "X can't be 0" wording. Springjack Pasture uses the default; Radiant Lotus requires at least one artifact |
| `DiscardCardTypeCost` | `(CardPredicate, String label)` or `(CardPredicate, String label, boolean manaValueEqualsX)` or `(CardPredicate, String label, int count)` or `(predicate, label, manaValueEqualsX, count, sameName, trackManaValue)` | "Discard a [label] card: ..." (null predicate = any card). E.g. `(new CardTypePredicate(CardType.LAND), "land")`, `(new CardIsHistoricPredicate(), "historic")`, `(null, null)` for any. `manaValueEqualsX=true` → "Discard a card with mana value X" (restricts valid discards to MV == chosen X; pair with an `{X}` cost). Knollspine Invocation. `count` (default 1) for "Discard N cards" (Haunted Dead = 2); activation prompts sequentially until all are paid. `(predicate, label, int count, boolean sameName)` with `sameName=true` for "Discard two nonland cards with the same name" (Sphinx of the Chimes): the first prompt only offers cards whose name appears at least `count` times in hand, and every later prompt is pinned to that name. `trackManaValue=true` snapshots the discarded card's mana value into the entry's `xValue` (Mercurial Chemister + `DealDamageEffect.toTargetCreature(new XValue())`) . `imprintOnSource=true` (7th component) imprints the discarded card on the source card so the ability's own effects can inspect it at resolution via `ImprintedCardMatches` — Necromancer's Stockpile's "If the discarded card was a Zombie card" |
| `ExileCardFromHandCost` | `()`, `(CardPredicate, String label)`, `(CardPredicate, String label, int count)`, or `(CardPredicate, String label, int count, boolean imprintOnSource)` | "Exile a card from your hand: ..." — null predicate = any card. Shares the `HandCardCost` activation path with `DiscardCardTypeCost` (up-front legality check, interactive hand pick), but exiles the chosen card, firing no discard triggers. `imprintOnSource=true` remembers the exiled card on the source for resolution-time comparisons (Holistic Wisdom), or for activation-time binding by an effect such as `PutTimeCountersOnImprintedCardEffect` (Jhoira of the Ghitu). Cadaverous Bloom. Its `anyNumber(...)` form is a spell's optional cost only; an ability refuses it when built |
| `ExileTopCardOfLibraryCost` | `(int count)` or `(int count, boolean imprintOnSource)` | "Exile the top card of your library: ..." — exiles the top N library cards as activation cost. Blocks activation if the library is too small. Royal Herbalist (`count=1`). `imprintOnSource=true` imprints the last card exiled this way on the source permanent so the ability's effect can inspect it at resolution via the `ImprintedCardMatches` condition (Storm Elemental) |
| `DiscardHandCost` | `()` | "Discard your hand: ..." — discards the controller's entire hand as a cost (no choice, no legality restriction; empty hand is fine). Fires per-card discard triggers. Works as an activation cost (Slate of Ancestry) **and** as a casting cost (`addCastingCost`) (Kaervek's Spite; spell already left the hand before payment) |
| `DiscardRandomCardCost` | `()` | "Discard a card at random: ..." — discards one uniformly-random card from the controller's hand as a cost (no player choice). Requires a non-empty hand to activate, or another card in hand when used as a spell's additional cost (`addCastingCost`). Fires the discarded card's discard triggers. Coral Helm; Acceptable Losses |
| `DiscardRandomCardCost` | `()` or `(int count)` | "Discard a card at random: ..." / "Discard N cards at random: ..." — discards the specified number of cards uniformly at random from the controller's hand as a cost (no player choice). Requires at least `count` cards to activate. Fires each discarded card's discard triggers. Coral Helm; Meteor Storm (`count=2`) |
| `ExileTopCardOfGraveyardCost` | `()`, `(CardType requiredType)` or `(CardType requiredType, CardPredicate predicate, int count)` | "Exile the top card of your graveyard: ..." — exiles the last (most recently added) card of the controller's graveyard. No player choice; activation is illegal when nothing matches. Alms (`()`). `requiredType` narrows it to "the top [type] card of your graveyard": the matching card closest to the top, with nonmatching cards above it skipped rather than blocking; `count` takes the top N matching cards (Spinning Darkness). Also a resolution ransom: Barrow Ghoul `UnlessPaysEffect.unlessYouPay(new ExileTopCardOfGraveyardCost(CREATURE), new SacrificeSelfEffect())`; with no creature card in the graveyard the payer isn't asked and the sacrifice follows |
| `ExileCardsFromGraveyardCost` (one card) | `one(...)` / `oneOf(...)` | `ExileCardsFromGraveyardCost.one(CardType)` (null = any card) / `.one(CardSubtype)` ("Exile an Elf card", Scarred Vinebreeder) / `.oneOf(CardType, CardType)` ("an instant or sorcery card", Disciple of the Ring); `.fromSingleGraveyard(1, type, predicate)` for "from a graveyard" (Thelon of Havenwood). One card from your graveyard alone takes `.imprinting()` (the exiled card is imprinted on the source, the ability's "the exiled card", CR 607.2a) and `.with(OneCardRider)`: `PAY_ITS_MANA_COST` (Back from the Brink), `ITS_MANA_VALUE_IS_X` (Osgir, the Reconstructor), and for a spell's additional cost `X_IS_ITS_POWER` (Corpse Lunge) or `X_IS_ITS_MANA_VALUE` (Draconic Intervention). A battlefield ability asks for the one card on its own before the rest of the cost (`GraveyardExileCostChoice`); a graveyard ability, a spell (the cast's `exileGraveyardCardIndices`) and a ransom pay it like any exact count |
| `ExileInstantOrSorcerySpellCost` | `()` | "Exile an instant or sorcery spell you control: ..." — prompts for one qualifying spell controlled by the activating player on the stack, then exiles it as the activation cost. Copies are removed from the stack without being put into exile. Nivmagus Elemental |
| `ExileInstantOrSorcerySpellCost` | `anySpellCost()` | "Exile a spell you control: ..." — accepts any non-ability spell controlled by the activating player on the stack, then exiles it as the activation cost. Synthesis Pod (`ONC` 23) |
| `ExileCardsFromGraveyardCost` | `(int count, CardType requiredType)` or `(int count, CardType requiredType, CardPredicate predicate)` | "Exile N matching cards from your graveyard: ..." (null type/predicate = unrestricted). Battlefield and graveyard-activated abilities prompt the player when more than one legal combination exists; the sole legal combination is paid automatically. Graveyard-activated abilities exclude the source card, so a self-return ability such as Salvage Titan needs N *other* matching cards. The AI chooses the lowest-mana-value legal cards. |
| `TapEnchantedPermanentCost` | `()` | "Tap enchanted [land]: ..." on an Aura's own activated ability (Earthlore). Taps the permanent the source Aura is attached to — not the Aura — and fires that permanent's tap triggers (Psychic Venom). Since an already-tapped permanent can't pay it, it also covers the printed "Activate only if enchanted land is untapped" clause; no separate activation condition is needed. Pair with `requiresTap = false`. |
| `TapTwoCreaturesSharingTypeCost` | `()` | "Tap two untapped creatures you control that share a creature type: ..." (Weight of Conscience). The two tapped creatures must share a creature type with each other (Changeling-aware, mutual constraint) — not expressible with `TapMultiplePermanentsCost`'s per-permanent filter. |
| `RevealTwoCardsSharingColorCost` | `()` | "Reveal two cards from your hand that share a color: ..." (Illuminated Folio). Revealed cards stay in hand; the cost only gates the ability, so payment auto-reveals any qualifying pair (a valid pair must exist to activate; colorless cards never qualify). |
| `RevealXCardsFromHandCost` | `(CardPredicate filter)` | "Reveal X [matching] cards from your hand: ..." — X is announced for the ability, the controller chooses exactly X matching cards, and the cards stay in hand while being revealed to all players. `withXValueFromCardsInHand(CardColor)` exposes the matching-color cap to the client. |
| `RemoveCounterFromSourceCost` | `()` | "Remove a counter from this: ..." |
| `RemoveXCountersFromSourceCost` | `(CounterType)` | "Remove X [type] counters from this: ..." (Night Dealings, Cruel Sadist). X is chosen at activation and capped by the counters on the source (not an `{X}` mana cost); it becomes the activation's `xValue`, readable by `XValue` / `ManaValueBound`. When the client does not announce X the engine prompts for it with an `XValueChoice` |
| `RemoveOneOrMoreCountersFromSourceCost` | `(CounterType)` | "Remove one or more counters from this: ..."; the chosen positive count is supplied as `xValue` |
| `RemoveOneOrMoreCountersFromControlledPermanentsCost` | `(CounterType, new PermanentIsCreaturePredicate())` | "Remove one or more counters from among creatures you control: ..."; counters split freely across your creatures, count supplied as `xValue`. Pair with `.withXValueFromControlledCreatureCounters()` so the client caps X by your whole board (Ooze Flux) |
| `PutCounterOnSourceCost` | `(CounterType)` = 1 counter, or `(CounterType, count)` | "Put a -1/-1 counter on this creature: ...", "Put a verse counter on this creature: ..." — puts counters of any kind on the source as a cost, paid immediately on activation after counter replacements (Vizier of Remedies). `MINUS_ZERO_MINUS_ONE` is Wall of Roots' -0/-1 counter, which -1/-1 replacements don't touch. A source that can't have the counters can't pay it (`cantHaveCounters`, and the +1/+1 / -1/-1 prohibitions). Pair with `CountersOnSource(type)` to size the effect (Yisan, the Wanderer Bard). Barrenton Medic, Devoted Druid |
| `IncreaseActivationCostEffect` / `ReduceActivationCostEffect` | `(DynamicAmount)` | raises / lowers the generic activation cost, the amount read at activation time; `new CountersOnSource(type)` (or `Scaled` of it) is "for each [type] counter on this permanent". For "{X}: … X is the number of [type] counters on this permanent" (Chromatic Armor) use `IncreaseActivationCostEffect.definingX(amount)` with a `{0}` mana cost: the cost still counts as containing {X}; Diary of Dreams reduces per page counter |
| `ReduceActivationCostEffect` | `(DynamicAmount amount)` | reduces the generic activation cost by the evaluated amount at activation time. Use a counting amount for "This ability costs {1} less to activate for each …" (Nemesis of Mortals) |
| `ReduceActivatedAbilityCostEffect` | `(PermanentPredicate, DynamicAmount, ActivatedAbilityKind)` | STATIC, controller-scoped reduction of one kind of ability: `BOAST` (Dragonkin Berserker, amount evaluated against the permanent carrying the effect), `EXHAUST` (Boom Scholar), `NON_MANA` (Zirda, with `preventsReductionBelowOneMana`), `POWER_UP` |
| `PutCounterOnControlledCreatureCost` | `(CounterType counterType, int count)` | "Put a -1/-1 counter on a creature you control: ..." — puts counter(s) on any creature you control (not just the source), chosen before any cost is paid like every permanent a battlefield ability's cost takes (named in the `ActivationRequest` at its `CostKey`, else auto-selected when only one creature exists, prompted when multiple). Also valid as a spell's additional cost (`addCastingCost`, Scarscale Ritual). Hatchet Bully |
| `ReturnCardFromGraveyardToHandCost` | `(CardPredicate predicate)` | A resolution ransom only (`UnlessPaysEffect.unlessYouPay(cost, …)`): "sacrifice this unless you return a [predicate] card from your graveyard to your hand" — Harvest Wurm (`CardPredicateUtils.basicLand()`). No matching graveyard card ⇒ the payer isn't asked; paying opens a mandatory `GraveyardChoice` to `HAND` |
| `RemoveCounterFromControlledPermanentCost` | `()` or `(CounterType...)` or `(int count, PermanentPredicate filter, boolean excludeSource)` | Removes one or more counters from permanents you control; the no-argument form allows any kind, varargs restrict the listed kinds, and the counted form can filter eligible permanents and exclude the source. As an activated-ability cost, one candidate pays automatically and several prompt a permanent choice. Chisei, Heart of Oceans; Power Conduit; Ion Storm; Tekuthal, Inquiry Dominus |
| `PayManaCost` | `(String manaCost)` | A ransom of `UnlessPaysEffect` only (not an `ActivatedAbility` cost). "you may pay {cost}; if you don't, [penalty]" — e.g. Force of Nature `UnlessPaysEffect.unlessYouPay("{G}{G}{G}{G}", penalty)` |
| `PayMulticoloredSourceManaCost` | `()` | Ability-only playtest `{Z}` cost: spends one mana tagged as produced by a source capable of producing at least two colors; use with the ordinary generic mana cost for cards such as Experiment Five (MB1 #73) |
| `FlipCoinsCost` | `(int count)` | A ransom of `UnlessPaysEffect` only: flips `count` coins (inside the Krark's Thumb window of the answer) and emits the payer's win/loss coin-flip triggers. Used by Karplusan Minotaur's `CumulativeUpkeepEffect.flipCoin()` |

```java
// {1}{R}, Sacrifice a Goblin: Deal 2 damage to any target
new ActivatedAbility(false, "{1}{R}",
    List.of(new SacrificePermanentCost(
        new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(), new PermanentHasSubtypePredicate(CardSubtype.GOBLIN))),
        "Sacrifice a Goblin", false), DealDamageEffect.toAnyTarget(2)),
    "{1}{R}, Sacrifice a Goblin: Siege-Gang Commander deals 2 damage to any target.")

// Sacrifice self: Gain 3 life
new ActivatedAbility(false, null,
    List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
    "Sacrifice Bottle Gnomes: You gain 3 life.")

// {T}, Sacrifice an artifact: Deal 2 damage to any target
new ActivatedAbility(true, null,
    List.of(new SacrificePermanentCost(new PermanentIsArtifactPredicate(), "an artifact", false),
            DealDamageEffect.toAnyTarget(2)),
    "{T}, Sacrifice an artifact: Barrage Ogre deals 2 damage to any target.")

// {T}, Sacrifice three artifacts: Search library for artifact to battlefield
new ActivatedAbility(true, null,
    List.of(SacrificePermanentCost.of(3, new PermanentIsArtifactPredicate()),
            new SearchLibraryEffect(new CardTypePredicate(CardType.ARTIFACT), LibrarySearchDestination.BATTLEFIELD)),
    "{T}, Sacrifice three artifacts: Search your library for an artifact card, put it onto the battlefield, then shuffle.")
```

Cards: `SiegeGangCommander`, `BottleGnomes`, `DoomedNecromancer`, `ThrullSurgeon`, `BloodfireColossus`, `BarrageOgre`, `KuldothaForgemaster`

---

## TargetFilter types and Predicates

**Full reference:** See **PREDICATES_REFERENCE.md** for complete tables of all TargetFilter types, PermanentPredicate, StackEntryPredicate, and PlayerPredicate compositions.

**Quick summary of TargetFilter types:**

For the common restrictions ("target creature", "target land you control", …) use the
`TargetFilters` factories instead of constructing these directly — see
PREDICATES_REFERENCE.md § TargetFilters.

| Filter class | Use when |
|-------------|----------|
| `PermanentPredicateTargetFilter` | Target any permanent matching predicate |
| `ControlledPermanentPredicateTargetFilter` | Target only permanents YOU control |
| `OwnedPermanentPredicateTargetFilter` | Target only permanents YOU OWN |
| `StackEntryPredicateTargetFilter` | Target a spell on the stack |
| `PlayerPredicateTargetFilter` | Target a player |

**Quick summary of composition predicates:**

| Predicate | Use |
|-----------|-----|
| `PermanentAllOfPredicate(List)` | AND: all must match |
| `PermanentAnyOfPredicate(List)` | OR: at least one matches |
| `PermanentNotPredicate(predicate)` | NOT: inverts |

---

## Card-level targeting (for spells, not abilities)

For spells (instants/sorceries) that need targets, targeting is auto-derived from effects. Override `targetSpec()` on your effect record to return a non-NONE `TargetSpec` (category + `harmful` flag + optional predicate — see `EFFECTS_INDEX.md`). Then in the card constructor:

```java
setTargetFilter(new SomeTargetFilter()); // restricts valid targets (optional)
addSpellEffect(effect);     // effect resolved when spell resolves
// EffectResolution.needsTarget(card) and EffectResolution.needsSpellTarget(card) are computed automatically from effects
```

---

## Trigger quick reference

When each trigger fires and what its entry records. Which factory an Oracle wording is: `TRIGGERS_REFERENCE.md`.

**Ongoing schemes use the ordinary triggers.** A face-up scheme in the command zone (CR 314.4) triggers
from the same triggers as a permanent: the trigger pipeline reads `GameData.permanentsAndFaceUpSchemes(playerId)`
or `GameData.forEachFaceUpSchemeSource` (a stable `Permanent` view of each face-up scheme, not on any
battlefield) next to the battlefield scan. Wired today: spell cast (any/controller/opponent), scheme set
in motion, another/ally permanent leaves the battlefield, creature/permanent deals damage to you, upkeep
(own/each/opponent), end step (each/controller/opponent), beginning of combat (own/each/opponent). A
new trigger an ongoing scheme needs must add the same scan. `SacrificeSelfEffect` abandons the scheme instead, as a
`StepKind.ABANDON` step: "you may abandon this scheme. If you do" is `MayEffect(SequenceEffect.of(new
SacrificeSelfEffect(), new ConditionalEffect(HappenedThisWay.abandoned(), X)))` (Reality Is Mine to Control).

A spell's own effects are not a triggered ability: `addSpellEffect(e)` (or `target(f).addSpellEffect(e)`) adds them
to its spell ability, which resolves with the instant or sorcery. Additional costs to cast it go in with
`addCastingCost(c)`.

Abilities that aren't triggered aren't added with `addTrigger` either; each is `addStaticEffect(e)`, functioning from the
zones its effect names (CR 113.6b): "enters with" and "as this enters" abilities (CR 614.1c), dredge
(`DredgeEffect`, the graveyard), mulligan-time actions (`SerumPowderEffect`, `NoRegretsEgretEffect`: the hand),
and opening-hand actions (`MayEffect(PregameChoiceEffect)`, CR 103.6: the hand). "Spells you cast have cascade" is a
triggered ability the spell has: `addTrigger(Triggers.youCastSpell()….grantedToTheSpell(), new CascadeEffect())`.

| Trigger | Fires when |
|---------|------------|
| `Triggers.enters(ObjectRelation.THIS)` | Permanent enters the battlefield (ETB) |
| `Triggers.upkeep(ActivePlayer.YOU)` | Controller's upkeep. The stack door chooses the ability's targets as it goes on the stack, like any trigger's: any target (Form of the Dragon), a player (Bloodgift Demon), a permanent; two target players (Axis of Mortality) are one `target(playerFilter, 2, 2)` group |
| `Triggers.upkeep(ActivePlayer.YOU) from the command zone` | Controller's upkeep while the source card is in their command zone; use an intervening `SourceCardInCommandZone` condition when leaving the command zone before resolution should stop the effect. A face-up scheme (CR 314.4) also fires its ordinary `Triggers.upkeep(ActivePlayer.YOU)` effects from here, with no source permanent (Fear My Authority) |
| `Triggers.upkeep(ActivePlayer.ANY)` | Each player's upkeep |
| `Triggers.upkeep(ActivePlayer.OPPONENT)` | Each opponent's upkeep |
| `Triggers.upkeep(ActivePlayer.CHOSEN_PLAYER)` | "At the beginning of the chosen player's upkeep": the player chosen as the source entered (`ChoosePlayerOnEnterEffect.opponent()`), whoever controls it now; never with no chosen player (a permanent that becomes a copy has none). The chosen player is the entry's non-targeting `targetId` (The Rack, Black Vise, Energy Vortex) |
| `Triggers.upkeep(ActivePlayer.ENCHANTED_PERMANENT_CONTROLLER)` | Upkeep of the enchanted permanent's controller (fires regardless of which player controls the aura). "That player" is the entry's non-targeting target: `LoseLifeEffect(N, triggeringPlayer())`, `DealDamageEffect.to(ENCHANTED_PERMANENT_CONTROLLER, N)` |
| `Triggers.drawStep(ActivePlayer.ENCHANTED_PERMANENT_CONTROLLER)` | Draw step of the enchanted permanent's controller (fires regardless of which player controls the aura). That player is baked as `targetId` — pair with `DrawCardEffect(1, Subjects.triggeringPlayer())` (Righteous Authority) |
| `Triggers.upkeep(ActivePlayer.ENCHANTED_PLAYER)` | Upkeep of the enchanted player (for player auras/Curses). The enchanted player's ID is passed as `targetId` on the stack entry. Curse subtype is auto-detected via `isEnchantPlayer()` |
| `Triggers.endStep(ActivePlayer.ENCHANTED_PLAYER)` | "At the beginning of enchanted player's end step, …" (player aura/Curse): fires only when the enchanted player is the active player. A Curse's "at the beginning of each end step, enchanted player …" is `Triggers.endStep(ActivePlayer.ANY)` and fires at every end step. For both, the enchanted player's ID (`attachedTo`) is baked as `targetId` on the stack entry (Curse of Obsession; Fraying Sanity's `MillEffect(new CardsPutIntoGraveyardThisTurn(null, CountScope.TARGET_PLAYER), TARGET_PLAYER)`) |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.ENCHANTED_PLAYER_CONTROLS)` | "Whenever a creature enchanted player controls enters, …" (player Aura/Curse trigger). Every Curse attached to the entering creature's controller triggers once, a non-targeting triggered ability controlled by the Aura's controller with the enchanted player baked as `targetId` — so `LoseLifeEffect(targetPlayer())` hits them and an accompanying `GainLifeEffect` feeds "you". Used by Trespasser's Curse (`LoseLifeEffect(1, targetPlayer())` + `GainLifeEffect(1)`) |
| `Triggers.endStep(ActivePlayer.ANY) from the command zone` | "At the beginning of each end step" trigger from a face-up card in any player's command zone (ongoing schemes). Fires at EVERY end step, scanned across all players' command zones in APNAP order by `StepTriggerService.handleEndStepTriggers`, skipping face-down cards; a wrapping `ConditionalEffect` is an intervening-if checked at trigger time. Used by Dark Wings Bring Your Downfall. Contrast `Triggers.endStep(ActivePlayer.YOU) from the command zone` (owner's end step only) |
| `Triggers.upkeep(ActivePlayer.YOU) from the graveyard` | Upkeep trigger from graveyard |
| `Triggers.endStep(ActivePlayer.ANY) from the graveyard` | End-step trigger from graveyard ("At the beginning of the end step, if this card is in your graveyard …"). Fires at EVERY end step, scanned across all players' graveyards in APNAP order by `StepTriggerService.handleEndStepTriggers`; a wrapping `ConditionalEffect` is an intervening-if checked at trigger time. Used by Krovikan Horror |
| `Triggers.endStep(ActivePlayer.YOU) from the graveyard` | End-step trigger from a graveyard card during its owner's end step ("At the beginning of your end step …"). Scans only the active player's graveyard when that player is the card's owner; a wrapping `ConditionalEffect` is checked at trigger time. Used by Silversmote Ghoul |
| `Triggers.youCastSpell() from the graveyard` | Spell-cast trigger from graveyard — fires when the controller casts a spell matching the trigger's `.withFilter(...)` while this card is in their graveyard (`new TriggerCondition(Triggers.youCastSpell().withFilter(p), AbilityZones.GRAVEYARD)`, e.g. Lingering Phantom). "You may pay" is a `UnlessPaysEffect` effect |
| `Triggers.youCastSpell() from the hand` | Spell-cast trigger from hand — fires when the controller casts another spell matching the trigger's `.withFilter(...)` while this card is in their hand; "if five or more mana was spent to cast it" is the ability's intervening "if", `TriggerOptions.DEFAULT.withInterveningIf(Conditions.manaSpentOnThatSpellAtLeast(5))`, judged on the spell (its mana spent recorded as it became cast), which the entry keeps as its triggering spell (Summitfest Closing Ceremony's Covercast; the graveyard reader likewise) |
| `Triggers.youSurveil() from the graveyard` | Surveil trigger from graveyard — fires whenever the controller surveils while this card is in their graveyard. Effects are queued from the card's graveyard entry; Blood Operative uses `TriggerOptions.DEFAULT.withInterveningIf(new SourceCardInGraveyard())` with `UnlessPaysEffect.youMayPay("{0}", 3, PutCardsIntoHandEffect(Subjects.sourceCard()), ...)` |
| `Triggers.sacrificed(null, ObjectRelation.YOU_CONTROL)` | Permanent-sacrifice trigger from graveyard — fires whenever the controller sacrifices a permanent while this card is in their graveyard. Narrow it with the trigger's filter to restrict the sacrificed permanent (`Triggers.sacrificed(PermanentHasSubtypePredicate(CLUE), ObjectRelation.YOU_CONTROL)`), judged as it last existed. A source card sacrificed in the same event does not trigger. Used by Curious Cadaver |
| `Triggers.leavesGraveyard(null, ObjectRelation.YOU_OWN)` | Fires once when one or more cards leave the controller's graveyard, batching simultaneous departures |
| `Triggers.leavesGraveyard(Triggers.ARTIFACT_OR_CREATURE, ObjectRelation.YOU_OWN)` | Fires once when one or more non-token artifact and/or creature cards leave the controller's graveyard, batching simultaneous departures |
| `Triggers.leavesGraveyard(Triggers.ARTIFACT, ObjectRelation.YOU_OWN)` | Fires once when one or more non-token artifact cards leave the controller's graveyard, batching simultaneous departures |
| `Triggers.leavesGraveyard(Triggers.NONTOKEN_CREATURE, ObjectRelation.OPPONENT_OWNS)` | Fires once per creature card that leaves an **opponent's** graveyard, while this card is in its owner's graveyard. Fired per leaving card from `GraveyardService.notifyCardLeftGraveyard` (single removals via `PermanentRemovalService.removeCardFromGraveyardById`) and from the bulk `clearGraveyard` path; never batched. Non-targeting. Used by Erebos's Titan |
| `Triggers.drawStep(ActivePlayer.YOU)` | At the beginning of controller's draw step (draw step only, not spell draws) |
| `Triggers.drawStep(ActivePlayer.ANY)` | At the beginning of any player's draw step (draw step only). For "each **opponent's** draw step", use `Triggers.drawStep(ActivePlayer.OPPONENT)` (Malignant Growth, Well of Ideas) |
| `Triggers.youDrawCard()` | Whenever controller draws a card (all draws: draw step, spells, abilities). For an exact per-turn draw number use `Triggers.youDrawSecondCardEachTurn()` / `youDrawNthCardEachTurn(n)`; for "your first card during each of your draw steps" `youDrawFirstCardInDrawStep()`. |
| `Triggers.playerDrawsCard()` | Whenever a player draws a card. Read only from an emblem's `TriggeredAbility` (`DrawService`'s emblem reader, Ob Nixilis Reignited); a permanent's ability with it never triggers |
| `Triggers.opponentDrawsCard()` | Whenever an opponent draws a card (all draws: draw step, spells, abilities). `Triggers.opponentDrawsSecondCardEachTurn()` / `opponentDrawsNthCardEachTurn(n)` narrow it to an opponent's exact per-turn draw number, `opponentDrawsCardExceptFirstInDrawStep()` skips the first card of their draw step. |
| `Triggers.enchantedPlayerDrawsCard()` | Whenever the player enchanted by this Aura draws a card (all draws: draw step, spells, abilities). The Aura controller is the triggered ability controller, and the attachment identifies the one enchanted player. |
| `Triggers.youRevealCardThisWay()` | "Whenever you reveal a [card] this way": a card the controller drew and this permanent's `RevealDrawnCardsEffect` revealed as it was drawn (Rowen, Keranos, God-Eternal Kefnet); narrow it with `withFilter(CardPredicate)`, judged on the revealed card, the card the entry's triggering card. A draw trigger's `withFilter` is judged on the drawn card the same way (Darigaaz's Whelp's "whenever you draw a Dragon card") |
| `Triggers.opponentDiscardsCard()` | An opponent discards a card |
| `Triggers.youDiscardCard()` | The controller discards a card ("whenever you discard a card"; cycling counts). Matched on the discarding player's own battlefield by `LibraryTriggers`. Used by Necropotence (`ExileDiscardedCardFromGraveyardEffect`, resolved inline), Curator of Mysteries (`ScryEffect`, enqueued as a `TRIGGERED_ABILITY`), Drake Haven (`UnlessPaysEffect`, enqueued as a `TRIGGERED_ABILITY` — its may-pay prompt comes up at resolution) and Hekma Sentinels (`BoostEffect.self`, enqueued as a `TRIGGERED_ABILITY` carrying the source permanent id so "this creature gets +1/+1"). Targeted variants queue a `PermanentChoiceContext.DiscardControllerTriggerTarget` instead: Zenith Seeker (`GrantKeywordEffect` with `Subjects.target()`) and Ominous Sphinx (`BoostEffect.target` with an opponent-creature `filter`) — the effect's own predicate narrows the target |
| `Triggers.youDiscardOneOrMoreCards()` | The controller discards one or more cards as one event; the event context carries the number discarded. Used by Cryptcaller Chariot for one trigger that creates one token per discarded card and Marauding Mako for one trigger that puts that many counters on itself |
| `Triggers.playerDiscardsOneOrMoreCards()` | Any player discards one or more cards as one event (once per discard event, the number discarded as the event value); "that player" is the discarding player. Used by Tinybones, Pocket Nuisance |
| `Triggers.ringTemptsYou()` | The controller is tempted by the Ring; queued as a non-targeting triggered ability |
| `Triggers.youCycleThisCard()` | This card is cycled. Queues a separate triggered ability above the cycling draw; targeted effects use their declared predicate through `DiscardControllerTriggerTarget`. With no legal target, the trigger is skipped and the cycling draw remains. Sanctuary Smasher. A card that calls `setSelfCycledTriggerPermanentTargets(n)` (Resounding Wave: `addCycling` + `Triggers.youCycleThisCard()` `ReturnToHandEffect.target()`) needs exactly `n` permanent targets: they are chosen in one multi-select as the trigger goes on the stack, and the trigger is removed when fewer than `n` legal targets exist |
| `Triggers.youDiscardThisCard()` | This card is discarded for any reason ("When you discard this card"). Non-targeting effects (e.g. `UnlessPaysEffect`) enqueue a `TRIGGERED_ABILITY`; any-target effects use `DiscardTriggerAnyTarget`. Used by Edgar's Awakening |
| `Triggers.opponentCausesYouToDiscardThisCard()` | This card is discarded by an opponent. Same split as `Triggers.youDiscardThisCard()`: any-target effects use the `DiscardTriggerAnyTarget` prompt (Guerrilla Tactics), non-targeting effects are enqueued straight onto the stack (Mangara's Blessing). `EnterBattlefieldOnDiscardEffect` is a replacement effect and is filtered out |
| `Triggers.endStep(ActivePlayer.ANY)` | End step (any player's turn — "at the beginning of the end step"). An ability that chooses no target records the end-step (active) player as the entry's triggering player and non-targeting `targetId` whatever its effects, so "… that player …" effects read it (Monsoon's `TapPermanentsEffect(controlledBy(triggeringPlayer(), Island))` + `DealDamageEffect.to(triggeringPlayer(), AmountThisWay(TAP))`); an intervening "if" about that player reads it as the reader's context target (Razor Pendulum's `Conditions.targetPlayer(Conditions.lifeAtMost(n))`) |
| `Triggers.endStep(ActivePlayer.YOU)` | Controller's end step only ("at the beginning of your end step") |
| `Triggers.attacks()` | This creature attacks. "Attacks for the first time each turn" is `TriggerOptions.DEFAULT.withLimit(TriggerLimit.FIRST_TIME_EACH_TURN)` (Aurelia, the Warleader): the creature's first attack of the turn, whatever the ability's conditions then say; `ONCE_EACH_TURN` is "this ability triggers only once each turn", marked for that ability as it triggers |
| `Triggers.youAttack()` | One or more creatures the controller controls attack (fires once per combat, not per creature). Scans all controller's permanents after attackers are declared. Targeted effects use the attack-trigger target-selection pipeline; non-targeting effects are pushed directly to the stack. `.withFilter(predicate)` is "whenever you attack with one or more [predicate] creatures": the ability triggers only if a declared attacker matches, is its own stack object, and its entry's attacking snapshots ("they", `Subjects.triggeringAttackers()`) and triggering permanents are the matching attackers. `TriggerOptions.DEFAULT.withMultiplicity(TriggerMultiplicity.EACH_BAND)` is "whenever two or more creatures you control attack in a band": an ability of its own for each declared band of two or more, whose attacking creatures are the band's |
| `Triggers.youAttack() from the graveyard` | Like Triggers.youAttack() but fires from the controller's graveyard. The attacker count is passed via xValue. "Whenever you attack with N or more creatures" is `TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(N))`, part of the trigger event (CR 603.4: not an intervening "if"). Used by Warcry Phoenix |
| `Triggers.creatureYouControlAttacksUnblocked() from exile` | Fires once per unblocked creature the controller controls from a face-up card in the controller's exile zone. The trigger's filter is judged on the attacker (Senu: `withFilter(PermanentHasSupertypePredicate(LEGENDARY))`); the stack entry carries the attacking creature and its attack destination, and the card's exile stay, so `Subjects.sourceCard()` names it only while it hasn't left exile since (CR 400.7). Dispatched by `BlockTriggers`. Used by Senu, Keen-Eyed Protector |
| `Triggers.youAttack() from exile` | Fires once per combat when one or more creatures the controller controls attack while this card is face-up in exile. The attacker count is passed via xValue. Checked in `CombatAttackService`. Used by Steady Tortoise (YWOE 25) |
| `Triggers.creatureYouControlDealsCombatDamageToPlayer() from the graveyard` | Like Triggers.creatureYouControlDealsCombatDamageToPlayer() but fires from the controller's graveyard. The creature's filter is the trigger's (`.withFilter(p)`); the stack entry's source is the graveyard card itself (no source permanent). Wrap the inner effect in `MayEffect(PutCardsIntoHandEffect(Subjects.sourceCard()), ...)` for "if this card is in your graveyard, you may return this card to your hand". Used by Auntie's Snitch (Goblin-or-Rogue dealer predicate). "Whenever one or more creatures you control deal combat damage to a player" is `Triggers.creaturesYouControlDealCombatDamageToPlayer()` — Pyrewild Shaman (`UnlessPaysEffect.youMayPay("{3}", PutCardsIntoHandEffect(Subjects.sourceCard()), …)`) |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL)` | Like Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL) but fires from the controller's graveyard. Narrow it with the trigger's filter (`PermanentAllOfPredicate(Triggers.CREATURE, PermanentHasSubtypePredicate(...))`) to gate on the entering creature's subtype. A `MayEffect` inner is queued as a may-ability; anything else (e.g. `UnlessPaysEffect`) goes on the stack. Excluded from Naban ETB doubling (a graveyard card is not a permanent). Used by Unconventional Tactics ("whenever a Zombie you control enters, you may pay {W}: return this from your graveyard to your hand") |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANY)` | Like Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER) but fires from every player's graveyard whenever any creature enters. The trigger's filter (`PermanentAllOfPredicate(Triggers.CREATURE, PermanentMinManaValuePredicate(...))`) can gate on the entering creature's mana value. Used by Dragon Scales ("when a creature with mana value 6 or greater enters") |
| `Triggers.putIntoGraveyardFromAnywhere(Triggers.LAND_CARD, ObjectRelation.ANY)` | Fires from every graveyard whenever any non-token land card enters any graveyard from any zone. `UnlessPaysEffect` can pay to return the source card to its owner's hand; checked in `GraveyardService.addCardToGraveyard`. Used by Centaur Vinecrasher. |
| `Triggers.enters(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL)` | Like Triggers.enters(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL) but fires from the controller's graveyard. The artifact restriction is the trigger's filter (`Triggers.ARTIFACT`). A `MayEffect` inner is queued as a may-ability; anything else goes on the stack. Used by Ovalchase Daredevil ("whenever an artifact you control enters, you may return this card from your graveyard to your hand") |
| `Triggers.enters(Triggers.ENCHANTMENT, ObjectRelation.YOU_CONTROL)` | Like Triggers.enters(Triggers.ENCHANTMENT, ObjectRelation.ANOTHER_YOU_CONTROL) but fires from the controller's graveyard. A `MayEffect` inner is queued as a may-ability; anything else goes on the stack. Used by Redtooth Vanguard ("whenever an enchantment you control enters, you may pay {2} to return this card from your graveyard to your hand") |
| `Triggers.creatureYouControlAttacks()` | Fires once per attacking creature the controller controls (unlike Triggers.youAttack() which fires once per combat). Scans all controller's permanents for each attacker. The trigger's filter is judged on the attacking permanent (e.g. "with a +1/+1 counter on it"). Mandatory effects go on the stack sourced by the ability's owner (attacked target captured for `DealDamageEffect.toPlayerOrPlaneswalkerAttackedBy`). A `MayEffect` is queued as a CR 603.5 resolution-time may whose source **permanent** is the *attacking* creature ("that creature") while the source **card** is the ability's owner — so the owner's card-level `target(...)` filter governs legal targets (give it a `PermanentPredicateTargetFilter(new PermanentIsPlaneswalkerPredicate())` for player-or-planeswalker damage). Used by Sanctum Seeker (Vampire drain), Hellrider (attacked-target damage), Rage Forger (counter-bearing attacker may ping a player/planeswalker) |
| `Triggers.youAttackPlayer()` | Fires once for each distinct player directly attacked by one or more creatures the controller controls. Attacking a planeswalker does not count, and multiple qualifying attackers aimed at one player still produce one trigger. The attacked player is captured as the trigger's non-targeting `attackedTargetId`. "With one or more creatures with power 4 or greater" is the ability's event condition (`withEventCondition(Conditions.attackedWith(…))`), judged against the creatures attacking that player, with their number as the X. Checked in `CombatAttackService.declareAttackers`. Used by Bitter Work and Karazikar, the Eye Tyrant |
| `Triggers.youAttackPlayerOrPlaneswalker()` | Like `Triggers.youAttackPlayer()`, but also fires once for each distinct planeswalker directly attacked ("whenever you attack a player or planeswalker with ..."). Attacked battles don't count. `Conditions.attackedWith` / `attackedWithAtLeast` only count creatures aimed at that player or planeswalker (an attacker's own `Triggers.attacks()` counts every declared attacker). Used by Rigo, Streetwise Mentor |
| `Triggers.creatureYouControlAttacksUnblocked()` | Fires once per **unblocked** attacking creature the controller controls, during the declare-blockers step (both when the defender declares blocks and when no blockers exist). The trigger's filter is judged on the unblocked creature. The unblocked creature is set as the trigger's non-targeting `sourcePermanentId`, so self-scoped effects like `BoostEffect.self` apply to "it" (the unblocked creature), not the source. Checked in `CombatBlockService`. Used by Stinkdrinker Bandit (Rogues get +2/+1) |
| `Triggers.creatureAttacksYouOrYourPlaneswalker()` | Whenever a creature attacks you or a planeswalker you control. Fires once per attacking creature, on the defending player's permanents (the player being attacked, directly or via their planeswalker). The attacking creature's permanent ID is set as the non-targeting `targetId` on the stack entry. Checked in `CombatAttackService.declareAttackers`. Used by Lost in the Woods |
| `Triggers.creatureAttacksYou()` | Whenever a creature attacks you. Fires once per attacking creature only when it attacks the player directly, not a planeswalker they control. The attacker is stored as the non-targeting `targetId`. Used by Barbed Foliage. On an emblem's `TriggeredAbility` (Garruk, Apex Predator) it is matched by `AttackTriggers`, the attacker the entry's triggering permanent |
| `Triggers.enlists()` | Whenever this creature enlists a creature: as it attacks, its controller taps a creature to pay its enlist cost (CR 702.154c). `.withFilter(p)` judges the enlisted creature ("a nontoken creature"), the entry's triggering permanent. Used by Guardian of New Benalia, Goblin Morale Sergeant, Benalish Knight-Counselor |
| `Triggers.creatureAttacksWhileYouDefend()` | Whenever a creature attacks the player you are defending, including attacks on a planeswalker they control and on a battle they protect. Fires once per attacking creature on the defending player's permanents. Unlike `Triggers.creatureAttacksYouOrYourPlaneswalker()`, attacks on battles fire only this trigger. The attacking creature is stored as the non-targeting `targetId`. Checked in `CombatAttackService.declareAttackers`. Used by Kazuul, Tyrant of the Cliffs |
| `Triggers.creaturesAttackYou()` | Whenever one or more creatures attack you. Fires **once per combat** (not per creature), on the attacked player's permanents, and only for creatures attacking that player directly — attacking a planeswalker they control does not count (unlike `Triggers.creatureAttacksYouOrYourPlaneswalker()`). No `targetId` is set; scale the effect with `PermanentCount(PermanentIsAttackingSourceControllerPredicate(), CountScope.ANY_PLAYER)`. Checked in `CombatAttackService.declareAttackers`. Used by Orim's Prayer |
| `Triggers.opponentAttacksYourPlaneswalker()` | Whenever an opponent attacks a planeswalker you control with one or more creatures. Fires once per combat on the defending player's permanents; the attacking player's ID is set as the non-targeting `targetId`. Checked in `CombatAttackService.declareAttackers`. |
| `Triggers.playerAttacks()` | Whenever ANY player attacks with one or more creatures. Fires once per combat (not per creature), on every permanent with this ability across all battlefields. The attacking player is set as the non-targeting `targetId`, so player-scoped effects (e.g. `DestroyTargetPermanentEffect.allTargetPlayerControls`) act on "that player". Checked in `CombatAttackService.declareAttackers`. A condition of the trigger event ("with three or more creatures", "attacks enchanted player", "an opponent attacks") is the event condition; "one or more creatures enchanted by an Aura you control attack" the trigger's filter. Used by Total War |
| `Triggers.playerAttacksOneOfYourOpponents()` | "Whenever a player attacks one of your opponents": once for each of your opponents attacked. The stack entry's attacked target is that opponent ("that opponent", "defending player"; an intervening "if" about it reads it, Breena), its non-targeting `targetId` the attacking player ("that attacking player"). "Those creatures" are the attackers attacking that opponent (`Subjects.triggeringAttackers()`); also matched as a delayed ability (`RegisterGlobalTriggeredAbilityEffect.untilYourNextTurn`, Garruk, Curse Breaker). Used by Combat Calligrapher, Ellie, Squall, Gunblade Duelist |
| `Triggers.opponentAttacksAnotherOpponent()` | "Whenever an opponent attacks another one of your opponents": `playerAttacksOneOfYourOpponents()` where the attacking player is an opponent. Used by Karazikar, the Eye Tyrant |
| `Triggers.creatureAttacks()` | Whenever ANY creature attacks (any controller, any defender). Fires once per attacking creature, on every permanent with this ability across all battlefields. The attacking creature is set as the non-targeting `targetId`, so a plain `DealDamageEffect` hits "it". Checked in `CombatAttackService.declareAttackers`. The trigger's filter restricts which attackers trigger it (Windreader Sphinx — flying attackers only; "a creature you control" is `PermanentControlledBySourceControllerPredicate` in it, Nahiri). Used by Caltrops |
| `Triggers.playerAttacks()` | Whenever ANY player attacks with one or more creatures. Fires once per combat (not per creature), on every permanent with this ability across all battlefields. The attacking player is set as the non-targeting `targetId`, so player-scoped effects (e.g. `DestroyTargetPermanentEffect.allTargetPlayerControls`) act on "that player". Checked in `CombatAttackService.declareAttackers`. Used by Total War |
| `Triggers.creatureAttacks()` | Whenever ANY creature attacks (any controller, any defender). Fires once per attacking creature, on every permanent with this ability across all battlefields. The attacking creature is set as the non-targeting `targetId`, so a plain `DealDamageEffect` hits "it"; the attack target is also captured as `attackedTargetId` for effects referring to the defending player. Checked in `CombatAttackService.declareAttackers`. The trigger's filter restricts which attackers trigger it (Windreader Sphinx — flying attackers only; "a creature you control" is `PermanentControlledBySourceControllerPredicate` in it, Nahiri). Used by Caltrops |
| `Triggers.creatureOpponentControlsBecomesTargetOfYourSpellOrAbility()` | Whenever a creature an OPPONENT controls becomes the target of a spell or ability YOU control. Fires on all permanents with this ability on the spell/ability controller's battlefield. Targeted creature set as non-targeting `targetId`, listening permanent as `sourcePermanentId`. Used by Willbreaker (`GainControlOfTargetEffect(WHILE_SOURCE_ON_BATTLEFIELD)`) |
| `Triggers.creatureBecomesTargetOfSpellOrAbility()` | Whenever ANY creature (any controller) becomes the target of ANY spell or ability. Fires on ALL permanents with this ability across every battlefield. The targeted creature is set as the non-targeting `targetId`. Checked in `TargetTriggers.checkBecomesTargetOfSpellTriggers`/`checkBecomesTargetOfAbilityTriggers`. Used by Cowardice (`ReturnToHandEffect.target()`) |
| `Triggers.creatureYouControlExplores()` | Whenever a creature you control explores. Fires after the explore process completes (land into hand, or +1/+1 counter and may-graveyard choice). `.withFilter(CardPredicate)` inspects the revealed card (one filter per ability), plus targeted effects (e.g. BoostEffect.target) via `ExploreTriggerTarget` queue — targets restricted to opponent's creatures. Used by Lurking Chupacabra and Nicanzil, Current Conductor |
| `Triggers.exploits()` | When this permanent exploits a creature (CR 702.110). Fired after a successful `ExploitEffect` sacrifice while the source was on the battlefield at resolution start (self-sac still counts). Stack-targeting effects (e.g. `CounterSpellEffect`) use `ExploitTriggerTarget` — pair with `StackEntryHasTargetPredicate` to include activated/triggered abilities. Used by Overcharged Amalgam |
| `Triggers.blocks()` | This creature blocks. As written it is "whenever this creature blocks a creature": once for each creature it blocks (CR 509.3b). "Whenever this creature blocks" is `TriggerOptions.ONE_OR_MORE`: once each combat however many creatures it blocks, and not again when an effect makes an already blocking creature block another (CR 509.3a); bushido's "blocks" half is written that way, and so is "whenever this creature attacks or blocks": `addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE, ...)` (a creature attacks once each combat anyway). "Blocks or becomes blocked by a creature" is for each creature (Ashmouth Hound's ruling): `Triggers.blocks()` as written beside `Triggers.becomesBlocked()` with `TriggerOptions.EACH_BLOCKER`. The pipeline reads this from each ability, printed, granted or temporary, and puts each ability on the stack as one object |
| `Triggers.becomesBlocked()` | This creature becomes blocked. Register effects with `TriggerOptions.EACH_BLOCKER` to fire once per blocker |
| `Triggers.attacksUnblocked()` | This creature attacks and isn't blocked. Fires once per unblocked attacker during the declare-blockers step (after blocks are declared, or immediately if the defender can't block) — before combat damage, and independent of whether damage is dealt. Player-affecting effects read the defending player from the non-targeting `targetId`. Checked in `CombatBlockService`. Used by Abyssal Nightstalker |
| `Triggers.enchantedCreatureAttacksUnblocked()` | Aura trigger: the creature this aura is attached to attacks and isn't blocked. Fires alongside `Triggers.attacksUnblocked()` for the Auras attached to each unblocked attacker; the enchanted attacker is baked as the non-targeting `sourcePermanentId` and the defending player as `targetId`. Used by Cloak of Confusion (`AssignNoCombatDamageEffect.ofTriggeringPermanent()` + `DiscardEffect(1, defendingPlayer(), true)`) |
| `Triggers.creatureYouControlBecomesBlocked()` | Whenever a creature you control becomes blocked. Fires once per blocked attacker, on every permanent with this ability on the blocked creature's controller's battlefield. The watching permanent is the source; the entry records the blocked creature as its triggering permanent and non-targeting target, so "it" is a triggering-permanent reference (`BoostEffect.of(Subjects.triggering(), ...)`). A target the card declares with `target(...)` is chosen as the ability goes on the stack (Close Quarters' "any target"); an undeclared one is the blocked creature. The trigger's filter is judged on the blocked creature (Tattered Ratter). Checked in `CombatBlockService`. Used by Unstoppable Ash and Close Quarters |
| `Triggers.creatureBlocks()` | Global watcher: whenever ANY creature blocks, regardless of controller. Fires once per blocking creature (not per attacker blocked) on every permanent with this ability across all battlefields; the blocker is baked in as the non-targeting `targetId`, so `LoseLifeEffect(N, controllerOf(target()))` is "that creature's controller". Used by Carnage Gladiator |
| `Triggers.creatureBecomesBlocked()` | Global watcher: whenever ANY creature becomes blocked, regardless of controller. Once per blocked attacker (its filter on the attacker, Spined Sliver), or with `TriggerOptions.EACH_BLOCKER` once per declared attacker/blocker pair, on every permanent with this ability across all battlefields. The watcher is the source, the attacker the entry's triggering permanent and, for a pair, the blocker its non-targeting target; a pair's comparison is the event condition (`BlockPairLesserPower`). Used by No Quarter and Righteous Indignation |
| `Triggers.creaturesBlock()` | Global watcher: whenever one or more creatures block. Fires **once per block declaration** (not per pair, unlike `Triggers.creatureBecomesBlocked()`) on every permanent with this ability across all battlefields, and only when at least one creature blocked. No `targetId` is set — effects read the board's blocking state themselves (`PermanentIsBlockingPredicate` / `PermanentIsBlockedPredicate`). Checked in `CombatBlockService`. Used by Tide of War |
| `Triggers.putIntoHandFrom(Zone.BATTLEFIELD, null, ObjectRelation.ANY)` | Whenever a permanent is returned to a player's hand (bounced from the battlefield). Fires on every permanent with this ability across all battlefields, once per returned permanent. The owner the permanent returned to is the non-targeting `targetId`, so a player-directed effect (e.g. `DiscardEffect(1, TARGET_PLAYER)`) acts on "that player". Used by Warped Devotion |
| `Triggers.putIntoHandFrom(Zone.BATTLEFIELD, Triggers.CREATURE, ObjectRelation.YOU_OWN)` | Whenever a creature is returned from the battlefield to this permanent's controller's hand. Fires once per matching creature, including the watching permanent itself, before removal. Used by Stormfront Riders |
| `Triggers.putIntoHandFrom(Zone.BATTLEFIELD, null, ObjectRelation.YOU_OWN)` | Whenever a permanent is returned from the battlefield to this permanent's controller's hand. Fires once per matching permanent, including the watching permanent itself, before removal. Used by Azorius Aethermage |
| `Triggers.dealsCombatDamageToPlayer()` | This creature deals combat damage to a player. Fires once per combat damage step, so double strike can trigger in both first-strike and regular damage steps. "To an opponent" is `Triggers.dealsCombatDamageToOpponent()` (Hydra Omnivore); "for the first time each turn" is `TriggerLimit.FIRST_TIME_EACH_TURN` (Raphael, Tag Team Tough). An Aura's or Equipment's "enchanted/equipped creature deals ..." is `enchantedCreatureDealsCombatDamageToPlayer()` / `equippedCreatureDealsCombatDamageToPlayer()`, a Curse's `Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE).to(Recipient.player(DamagedPlayer.ENCHANTED)).withCombatDamageOnly()` |
| `Triggers.dealsCombatDamageToPlayerOrBattle()` | This permanent itself deals combat damage to a player or battle. Uses the targeted combat-damage trigger flow, so an optional permanent target can be chosen when the trigger is put on the stack |
| `Triggers.dealsCombatDamageToCreature()` | This creature deals combat damage to a creature. Fires once per damaged creature; the damaged creature is baked as non-targeting `targetId` so effects like `DestroyTargetPermanentEffect` / `PutCountersEffect` act on "that creature"; the entry's event value is the excess damage dealt to that creature (`EventValue`, "that excess damage"), and an intervening "if" is judged against it as the ability triggers; granted, temporary, and persistent abilities are captured before combat deaths, so they still trigger when the granting permanent dies in the same damage event |
| `Triggers.dealsDamageToPlayer()` | Any damage to a player (not just combat). On an Aura or Equipment `enchantedCreatureDealsDamageToPlayer()` / `equippedCreatureDealsDamageToPlayer()` |
| `Triggers.dies(THIS)` | This permanent dies |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` | A creature (including tokens) enters battlefield under your control |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL)` | "Whenever this creature or another creature you control enters" — same scan as `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` minus the self-exclusion, so the source's own entry also fires it. The entering permanent rides along as the trigger's `triggeringPermanentId` (through `TriggerTargetChoice` for targeted effects), so "that creature" is resolvable. Gruul Ragebeast (`FightEffect.fightsTarget(Subjects.triggeringOrSource())`) |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL)` | "Whenever one or more creatures you control enter" — batched like `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` (one trigger per entering batch), but the source's own entry also counts. Kotis, Sibsig Champion |
| `Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` | A nontoken creature enters battlefield under your control (not this permanent, not tokens). Used with UnlessPaysEffect for Minion Reflector's copy trigger, or mandatory `CreateTokenCopyOfTargetPermanentEffect` (a subtype restriction is the trigger's filter: `PermanentAllOfPredicate(Triggers.NONTOKEN_CREATURE, PermanentHasSubtypePredicate(...))`) for Necroduality. Entering permanent ID is baked as stack `targetId` / PendingMayAbility.targetCardId so the copy effect knows which creature to copy |
| `Triggers.enters(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL)` | "Whenever an artifact you control enters" with no "another" wording: same scan as `Triggers.enters(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` minus the self-exclusion, so the source's own entry also fires it when the source is an artifact as it enters (CR 603.6a). Used by Fateful Discovery (HOB 40) |
| `Triggers.enters(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` | An artifact enters battlefield under your control (not this permanent). A restriction on the artifact (e.g. a Blood token) is the trigger's filter, and an intervening "if" such as `Conditions.controlsAtLeast` is `TriggerOptions.DEFAULT.withInterveningIf(...)` (Voldaren Bloodcaster). |
| `Triggers.enters(Triggers.NONTOKEN_ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` | A nontoken artifact enters battlefield under your control (not this permanent). Used with UnlessPaysEffect for Mirrorworks' copy trigger: "a copy of that artifact" is `CreateTokenCopyOfTargetPermanentEffect().ofTriggeringPermanent()`, the entering permanent the entry records as its triggering permanent (a may-pay payload that targets gets its target chosen as the ability goes on the stack) |
| `Triggers.enters(Triggers.NONTOKEN_ARTIFACT, ObjectRelation.YOU_CONTROL)` | "Whenever a nontoken artifact you control enters" (no "another"): like `Triggers.enters(Triggers.NONTOKEN_ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` but also fires when this permanent is itself a nontoken artifact as it enters (Replication Specialist). |
| `Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.YOU_CONTROL)` | "Whenever a nontoken creature enters under your control" (no "another"): like `Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` but also fires when this permanent is itself a nontoken creature as it enters (The Great Henge under March of the Machines). |
| `Triggers.enters(Triggers.TOKEN, ObjectRelation.YOU_CONTROL)` | One or more tokens enter battlefield under your control. Fires once per token-creation batch; give the trigger a filter (`Triggers.enters(PermanentAllOfPredicate(Triggers.TOKEN, ...), ObjectRelation.YOU_CONTROL)`) to restrict it to matching tokens. |
| `Triggers.creatureDies(ANY)` | Any creature (including tokens) on any battlefield dies. Fires for all permanents on all battlefields. Supports targeted effects via DeathTriggerTarget (e.g. Falkenrath Noble). A filter, `Triggers.creatureDies(predicate, ANY)`, is judged on the dying permanent — the predicate sees the dying creature's on-battlefield state incl. counters at death (e.g. Blowfly Infestation's "if it had a -1/-1 counter on it"). Use `TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN)` for "triggers only once each turn" (Morbid Opportunist). `DealDamageEffect.to(controllerOf(triggering()), n)` bakes the dying creature's controller as `targetId` (Dingus Staff) |
| `Triggers.nontokenCreatureDies(ANY)` | Any nontoken creature on any battlefield dies (not just controller's). Used with MayEffect for Mimic Vat's imprint trigger; use `TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN)` for "triggers only once each turn" (Ghoulish Procession) |
| `Triggers.dies(Triggers.ARTIFACT, ObjectRelation.ANY)` | Any artifact (any player's) is put into a graveyard from the battlefield. Fires for destroy, sacrifice, etc. |
| `Triggers.exiledFrom(Set.of(Zone.BATTLEFIELD), Triggers.ARTIFACT, ObjectRelation.ANOTHER)` | Any artifact (any player's, including tokens) is put into exile from the battlefield. |
| `Triggers.putIntoGraveyardOrExileFromBattlefield(Triggers.NONTOKEN_ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` | Another nontoken artifact you control is put into a graveyard or exile from the battlefield. Controller-scoped watcher; does not fire for tokens, bounce, tuck, or the source artifact itself. |
| `Triggers.dies(Triggers.ENCHANTMENT, ObjectRelation.ANY)` | Any enchantment (any player's) is put into a graveyard from the battlefield. Fires for destroy, sacrifice, etc. Used by Femeref Enchantress with `DrawCardEffect`. |
| `Triggers.dies(Triggers.ENCHANTMENT, ObjectRelation.YOU_CONTROL)` | An enchantment controlled by this permanent's controller is put into a graveyard from the battlefield. Fires for destroy, sacrifice, etc.; uses the dying enchantment's controller rather than its owner. Used by Starfield Mystic with `PutCountersEffect.onSelf(PLUS_ONE_PLUS_ONE)`. |
| `Triggers.dies(Triggers.ARTIFACT, ObjectRelation.OPPONENT_CONTROLS)` | An artifact controlled by an opponent is put into a graveyard from the battlefield. Only fires when the artifact's controller is an opponent of this permanent's controller. Supports MayEffect wrapping. |
| `Triggers.dies(Triggers.LAND, ObjectRelation.ANY)` | Any land (any player's) is put into a graveyard from the battlefield. Fires for destroy, sacrifice, etc. Used by Dingus Egg with `DealDamageEffect.to(TRIGGERING_PERMANENT_CONTROLLER, 2)` — target pre-set to the land's controller at trigger time. Any other effect has no target pre-set, e.g. Akki Raider with `BoostEffect.self(1, 0)`. |
| `Triggers.dies(null, ObjectRelation.OPPONENT_CONTROLS)` | A permanent of **any** type an opponent of this permanent's controller controls is put into a graveyard from the battlefield. Fired once per removal; the stack entry gets the card as its triggering card and that opponent as its triggering permanent's controller. Used by Prince of Thralls with `UnlessPaysEffect.unlessPaysLife(controllerOf(triggering()), 3, new PutCardsOntoBattlefieldEffect(triggeringCards()).underControlOf(you()))`. |
| `Triggers.dies(null, ObjectRelation.OPPONENT_OWNS)` | A permanent of **any** type **owned** by a player other than this permanent's controller is put into a graveyard from the battlefield. Ownership-based, not control-based (a stolen permanent still counts for its owner). Fired in `PermanentRemovalService.processGraveyardAndTriggers`. Used by Kothophed, Soul Hoarder with `SequenceEffect.of(DrawCardEffect(1), LoseLifeEffect(1))`. |
| `Triggers.putIntoGraveyardFromAnywhere(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_OWN)` | A creature card is put into your graveyard from anywhere (battlefield, hand, library, stack, exile). Uses printed card types (tokens never fire; a creature card that was a noncreature permanent still does). Fires on permanents the graveyard owner controls. Checked in `GraveyardService.addCardToGraveyard`. Used by Soulcipher Board (`SequenceEffect` of `RemoveCountersEffect.fromSelf(OMEN, 1)` + `ConditionalEffect(NotCondition(Conditions.countersOnSourceAtLeast(1, OMEN)), TransformSelfEffect)`). |
| `Triggers.putIntoGraveyardFromAnywhere(Triggers.BLACK_CARD, ObjectRelation.OPPONENT_OWNS)` | A black card is put into an opponent's graveyard from anywhere (battlefield, hand, library, stack, exile). Only fires on permanents controlled by an opponent of the graveyard owner. Checked in `GraveyardService.addCardToGraveyard`. Supports MayEffect wrapping. Used by Compost. |
| `Triggers.putIntoGraveyardFromAnywhere(Triggers.NONTOKEN_CREATURE, ObjectRelation.OPPONENT_OWNS)` | A creature card is put into an opponent's graveyard from anywhere (battlefield, hand, library, stack, exile). Only fires on permanents controlled by an opponent of the graveyard owner; printed types, so tokens never trigger. Checked in `GraveyardService.addCardToGraveyard`. Used by Profane Memento and Lorcan, Warlock Collector. |
| `Triggers.putIntoLibrary(null, ObjectRelation.ANOTHER)` | One or more cards are put into any player's library from anywhere. Fires once per library-entry event across all battlefield sources. |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER)` | Any other creature enters battlefield |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.ANY)` | Any creature enters the battlefield, including the source itself ("whenever a creature enters"; Intruder Alarm) |
| `Triggers.entersFrom(Zone.GRAVEYARD, null, ObjectRelation.ANY)` | Any permanent (not just creatures) enters from ANY graveyard, checked via `enteredFromGraveyardOwnerId`. Queues a non-targeting stack entry for the source's controller. Used by River Kelpie. Contrast `Triggers.entersFrom(Zone.GRAVEYARD, Triggers.CREATURE, ObjectRelation.ANY)` (Flayer of the Hatebound): creatures-only, controller's graveyard only, any-target pipeline |
| `Triggers.entersFrom(Zone.EXILE, null, ObjectRelation.YOU_CONTROL)` | A permanent enters the battlefield directly from exile under the source controller's control, checked via `enteredFromExile`. Queues a non-targeting stack entry for the source controller. Used by Fire Lord Zuko |
| `Triggers.entersFrom(Zone.GRAVEYARD, null, ObjectRelation.THIS)` | "When this creature enters from a graveyard" — fires **only for the entering permanent itself**, never for other permanents. A targeting effect picks its target as the ability goes on the stack (CR 603.3d), using the card's `target(...)` filter; a non-targeting effect goes straight onto the stack. Deliberately separate from `Triggers.enters(ObjectRelation.THIS)` so a normal cast never asks for a target. Used by Treacherous Pit-Dweller |
| `Triggers.enters(null, ObjectRelation.ANY)` | "Whenever a player puts a permanent onto the battlefield" — fires for EVERY permanent entering under ANY player's control (any type, including the source itself), once per entering permanent, for every permanent on any battlefield carrying this ability. The entering permanent's controller is the non-targeting `targetId`, so a player-directed effect (`SacrificePermanentsEffect(..., Subjects.targetPlayer())`) acts on "that player". Restrict which permanents trigger it with the trigger's filter (Tourach's Chant: `Triggers.enters(PermanentHasSubtypePredicate(FOREST), ObjectRelation.ANY)`). An ability with `TriggerOptions.ONE_OR_MORE` instead triggers once per source for a simultaneous "one or more permanents enter" event, the way Zone of Flame's entry trigger does. Used by Nature's Wrath |
| `Triggers.enters(null, ObjectRelation.ANOTHER_YOU_CONTROL)` | "Whenever another permanent you control enters" — fires for any permanent type under the source controller's control, excluding the source's own entry. The entering permanent is passed through the normal enters-trigger context; player or permanent targets are chosen as the trigger is put on the stack when needed. |
| `Triggers.creatureDies(YOU_CONTROL)` | A creature you control dies. Takes a `PermanentPredicate` filter on the dying creature, `Triggers.creatureDies(filter, YOU_CONTROL)`, judged as it last existed (e.g. Slimefoot only triggers for Saprolings, Requiem Angel for non-Spirits). Self-inclusion follows the relation, as the Oracle wording says: `YOU_CONTROL` ("a creature you control") includes the source when it was a creature as it died, an animated noncreature source too (CR 603.10a); `ANOTHER_YOU_CONTROL` ("another creature you control") never does; `THIS_OR_ANOTHER_YOU_CONTROL` ("this creature or another creature you control") always does. Never add a `Triggers.dies(THIS)` copy of the ability. |
| `Triggers.dies(Triggers.ARTIFACT_OR_CREATURE, YOU_CONTROL)` | One or more artifacts and/or creatures you control are put into a graveyard from the battlefield in one event. Batches the event once and uses the dying permanents' controller and last-known information. |
| `Triggers.dies(Triggers.CREATURE_OR_PLANESWALKER, YOU_CONTROL)` | A creature **or planeswalker** you control dies (`ANOTHER_YOU_CONTROL`, `THIS_OR_ANOTHER_YOU_CONTROL` for the other wordings). Same collection shape as `Triggers.creatureDies(YOU_CONTROL)` (MayEffect dispatched to a may-ability, other effects batched onto one stack entry) but fired for planeswalker deaths too, and only once for a permanent that is both. Ajani's Last Stand |
| `Triggers.nontokenCreatureDies(YOU_CONTROL)` | A nontoken creature you control dies. Only fires for nontoken creatures (tokens are excluded). Used by Gutter Grime |
| `Triggers.dies(Triggers.NONTOKEN, ObjectRelation.YOU_OWN)` | A nontoken permanent of any type is put into your graveyard from the battlefield. Fires only for the graveyard owner, including permanents you do not control, and excludes tokens. Used by Jinxed Ring with `DealDamageEffect.to(CONTROLLER, 1)`. |
| `Triggers.dies(Triggers.NONTOKEN, ObjectRelation.ANY)` | A nontoken permanent of any type is put into any player's graveyard from the battlefield. Fires for every graveyard owner and bakes that owner as the trigger's target. Used by Liability with `LoseLifeEffect(1, targetPlayer())`. |
| `Triggers.dies(null, ObjectRelation.YOU_OWN)` | A permanent of any type, including a token, is put into your graveyard from the battlefield. Fires only for the graveyard owner. Narrow it with the trigger's filter: Scrapheap is `Triggers.dies(PermanentAnyOfPredicate(List.of(PermanentIsArtifactPredicate(), PermanentIsEnchantmentPredicate())), ObjectRelation.YOU_OWN)` + `GainLifeEffect(1)`. |
| `Triggers.youTapPermanentOpponentControls()` | The controller is instructed to tap an opponent's permanent. Unlike `Triggers.permanentOpponentControlsBecomesTapped()`, it does not trigger when an opponent is instructed to tap their own permanent. Filter the tapped permanent with the trigger's `.withFilter(p)`; "one or more" is `TriggerOptions.ONE_OR_MORE`. Used by Solitary Sanctuary, Sharae of Numbing Depths |
| `Triggers.creatureDies(DAMAGED_BY_THIS)` | A creature damaged by this permanent dies |
| `Triggers.playerCastsSpell()` | Any player casts a spell |
| `Triggers.youCastSpell()` | Controller casts a spell ("whenever you cast...") |
| `Triggers.youCastSpell().exiledWithThis()`, `Triggers.youPlayLand().exiledWithThis()` | A card exiled with this permanent (or plane) is played from exile (Voltaic Visionary, Prowl, Share the Spoils, The Matrix of Time); in a `RegisterGlobalTriggeredAbilityEffect` after an EXILE step, a card that resolution exiled ("this way", Apple of Eden, Isu Relic) |
| `Triggers.ringTemptsYou()` | The controller is tempted by the Ring |
| `Triggers.youCopySpell()` | Controller copies an instant or sorcery spell |
| `Triggers.yourSpellCausesYouToGainCardAdvantage()` | A spell the controller controls finishes resolving and gives them card advantage (Toofer, Keeper of the Full Grip): read by its own reader, not by an effect's class |
| `Triggers.playerTapsLandForMana()` | Any player taps a land; `.withFilter(PermanentPredicate)` narrows the tapped land (Scald's Island, Burning Earth's nonbasic land), judged as the land is tapped |
| `Triggers.opponentTapsLandForMana()` | An opponent taps a land (Sanctimony, Vorinclex's untap lock, War's Toll, Mana Web); the trigger judges the tapping player |
| `Triggers.youTapLandForMana()` | You tap a land / a land you control is tapped (Crypt Ghast, Savage Firecat, Sasaya's Essence, Vorinclex); `.withFilter` narrows the land |
| `Triggers.enchantedLandTappedForMana()` | The land the source is attached to is tapped (Wild Growth, Fertile Ground, C.A.M.P.) |
| `Triggers.youTapThisLandForMana()` | The source land is tapped for mana (Forbidden Orchard) |
| `Triggers.opponentTapsPermanentForMana()` | An opponent taps a permanent for mana; `.withFilter` narrows it (Treasure Nabber's artifact) |
| `Triggers.youTapCreatureForMana()` | The controller taps a creature they control for mana |
| `Triggers.tappedForMana()` | You tap **this** permanent for mana. Dispatched from the mana-ability tap path only, so it never fires when the permanent is tapped to attack or by an opponent. Deferred into `pendingManaAbilityTriggers` like every other mana-ability trigger (CR 603.3) — see the timing note below this table. Used by Zhur-Taa Druid (`DealDamageEffect.to(EACH_OPPONENT, 1)`) |
| `Triggers.permanentOpponentControlsBecomesTapped()` | A permanent an opponent of the controller controls becomes tapped (any tap — for mana or forced). Opponent-scoped counterpart of `Triggers.permanentYouControlBecomesTapped()`; filter the tapped permanent with the trigger's `.withFilter(p)`, and write "whenever a [quality] permanent becomes tapped" as one ability with both conditions (`addTrigger(List.of(Triggers.permanentYouControlBecomesTapped().withFilter(p), Triggers.permanentOpponentControlsBecomesTapped().withFilter(p)), effect)`: Royal Decree, Haunting Wind). "Whenever this permanent becomes tapped" is `Triggers.becomesTapped()`. Both tap triggers set `StackEntry.triggeringPermanentId` to the tapped permanent (a non-target reference, never validated or fizzled) so `PutCountersEffect(Subjects.triggering(), …)` can act on "it" — Freyalise's Winds uses both triggers for "whenever *a* permanent becomes tapped". When the resolved effect is `DealDamageEffect.to(TRIGGERING_PERMANENT_CONTROLLER, …)`, the pipeline also bakes the tapped permanent's controller as `targetId` (Royal Decree); otherwise `targetId` stays null so may-target tap triggers (Surgespanner) still choose at resolution. Used by Thoughtleech |
| `Triggers.enchantedPermanentBecomesTapped()` | The permanent this aura is attached to becomes tapped. Does NOT fire for "enters tapped" (CR 603.6d). The tapped permanent is the entry's triggering permanent. Effects: `GivePoisonCountersEffect(1, controllerOf(triggering()))` (Relic Putrescence, "its controller gets a poison counter"), `DestroyTargetPermanentEffect(Subjects.attached())` (Spreading Algae — "destroy it"), `DealDamageEffect.to(TRIGGERING_PERMANENT_CONTROLLER, N)` (Psychic Venom — "deals N damage to that land's controller"; the pipeline bakes the target to the tapped permanent's controller), `MillEffect(N, TARGET_PLAYER)` (Chronic Flooding — "its controller mills N cards"; the pipeline bakes the tapped permanent's controller as `targetId`), `RemoveCountersEffect.fromSelf(ORE, 1)` (Orcish Mine — also on `Triggers.upkeep(ActivePlayer.YOU)`; the last-counter payoff is a separate `Triggers.sourceState(…)` state trigger), `DrawCardEffect` (Betrayal — "you draw a card"; controller is the Aura's controller). When the land taps for mana the trigger is deferred into `pendingManaAbilityTriggers` (CR 603.3) — see the timing note below this table |
| `Triggers.enchantedCreatureDealtDamage()` | The creature this aura or equipment is attached to is dealt damage (combat or non-combat). The ability is the Aura's or Equipment's; its entry records the creature as the triggering permanent (id, controller, power, snapshot) and the damage as the event value, whatever the effects are; a targeted ability's target is chosen as it goes on the stack. Effects: `DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), new EventValue())` (Binding Agony; `.byTriggeringPermanent()` for Spiteful Shadows), `DealDamageEffect.toAnyTarget(new SourcePower()).byTriggeringPermanent()` (Fiendlash), `DestroyTargetPermanentEffect(Subjects.triggering())` (Mortal Wound: the creature dealt damage), `LoseLifeEffect(new EventValue(), controllerOf(triggering()))` (Ragged Veins — life loss equal to the damage) |
| `Triggers.permanentDealsDamageToYou()` | Any permanent deals damage to this permanent's controller |
| `Triggers.creatureDealsCombatDamageToYou()` | "Whenever a creature deals combat damage to you, ..." — a watcher on the *damaged* side, creature- and combat-only, once per creature; "one or more creatures" is `Triggers.creaturesDealCombatDamageToYou()` (Norn's Decree). "That creature" is `Subjects.triggering()` and its controller `Subjects.controllerOf(Subjects.triggering())`; neither is a target (CR 115.10a). `Triggers.permanentDealsDamageToYou()` is any permanent source, combat damage or not. Teysa, Envoy of Ghosts (`new DestroyTargetPermanentEffect(Subjects.triggering())` + `CreateTokenEffect(...)`) |
| `Triggers.youAreDealtDamage()` | "Whenever you're dealt damage, ..." — this permanent's controller is dealt damage (combat or non-combat, from any source incl. spells/abilities). Unlike `Triggers.permanentDealsDamageToYou()` (reacts to the source, permanent sources only), this carries only the amount, snapshotted onto the trigger's `eventValue`. Read it with an `EventValue` amount: `PutCountersEffect.onSelf(CounterType.VITALITY, new EventValue())` ("put that many counters" — Living Artifact). Fires once for all the damage dealt at once, however many sources dealt it; "whenever a source deals damage to you" (once for each source) is `Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.YOU))` |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE).to(Recipient.YOU_OR_YOUR_PERMANENT)` | "Whenever a creature of the chosen color deals damage to you or a white creature you control, ..." — a watcher on the *damaged* side. The trigger's `withFilter` gates which damaging creatures qualify (`PermanentHasSourceChosenColorPredicate`) and its `withDamagedFilter` the "or a … you control" half (damage to the player themself always qualifies). Fires once for each creature and each of you and those permanents it deals damage to, from combat and non-combat damage to you and to your creatures; the creature is the entry's triggering permanent, the damage its event value. Used by Mangara's Equity (`DealDamageEffect.to(Subjects.triggering(), new EventValue())`) |
| `Triggers.sourceYouControlDealsDamageToOpponent()` | "Whenever a source you control deals damage to another player, ..." — the outbound mirror of `Triggers.youAreDealtDamage()`: it only fires when the damaged player is someone else. Fires once per source and opponent, amount snapshotted onto `eventValue` and read by an `EventValue` amount. "A source you control other than this" is the event condition `NotCondition(TriggeringPermanentMatches(PermanentIsSourcePermanentPredicate))` (Talon of Pain), "this deals damage to an opponent" the trigger's filter `PermanentIsSourcePermanentPredicate` (Flesh Reaver), "5 or more damage" `Conditions.eventValueAtLeast(5)`. The trigger's filter may restrict the damaging permanent and use `PutCountersEffect(Subjects.triggering(), ...)` to act on it. Used by Night Dealings (`PutCountersEffect.onSelf(CounterType.THEFT, new EventValue())`), which does not exclude its source |
| `Triggers.youAreDealtDamageBySourceOpponentControls()` | "Whenever a source an opponent controls deals damage to you, ..." — like `Triggers.youAreDealtDamage()` but gated so only damage from a source an **opponent** controls fires it (the controller's own self-damage is ignored). Same `eventValue` snapshot / `EventValue` read. The opponent gate is judged on the source's controller as the damage is dealt (combat = active player; non-combat = the spell/ability's controller). Wrap the effect in `MayEffect` for "you may" wording. Used by Retaliator Griffin (`MayEffect(PutCountersEffect.onSelf(PLUS_ONE_PLUS_ONE, new EventValue()))`) |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY)` / `Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL)` | Global watcher: any source (creature or spell; for the second, one its controller controls) deals damage to anything. Fires on every permanent with this ability across all battlefields; damage one source deals simultaneously is summed into one trigger. `withFilter` narrows the source as a permanent, `withDamageSourceSpellFilter` as a spell dealing the damage itself (Justice: a red creature or a red spell; never the card source of an ability, CR 113.7), `withNonPermanentSourceFilter` as any source that isn't a permanent, a spell or a card dealing damage from another zone ("a red source you control": The Red Terror, Tamanoa); the source is the entry's triggering permanent (none for a spell), its controller as it dealt the damage the fallback and the total the event value. |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.YOU))` | "Whenever a source deals damage to you, ..." — any source, a permanent or not, once for each source that deals damage to you (Circle of Affliction's ruling); filtered as `Triggers.sourceDealsDamage(ObjectRelation.ANY)` is (`withFilter` the source as a permanent, `withNonPermanentSourceFilter` as a spell or card: "a source of the chosen color" is `PermanentHasSourceChosenColorPredicate` / `CardHasSourceChosenColorPredicate`); the damage dealt to you is the event value, and a target is chosen as the ability goes on the stack. Circle of Affliction |
| `Triggers.sourceDealsDamage(ObjectRelation.ANOTHER_YOU_CONTROL).to(Recipient.ANYTHING)` | "Whenever another source you control deals damage to a permanent or player" — once for each source and each permanent and player it deals damage to (Ghyrson Starn's ruling): the recipient is the entry's non-targeting `targetId` (a player also its triggering player), the source its triggering permanent, the damage dealt to it the event value. `withFilter` / `withDamageSourceSpellFilter` / `withNonPermanentSourceFilter` narrow the source, `withDamagedFilter` / `withDamagedPlayerFilter` the recipient; "exactly 1 damage" is an event condition on the event value. "Whenever damage is dealt to [a player]" is `Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.ANY)).byOneOrMore()` |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.player(DamagedPlayer.ANY)).byOneOrMore()` | "Whenever damage is dealt to a player" — once for each player and damage event, however many sources deal it at once (CR 603.2c; Boros Reckoner's ruling; all the combat damage of a combat damage step is one event, as are the simultaneous sources of one resolution damage event): the player is the entry's non-targeting `targetId` and triggering player, the total damage dealt to them in the event the event value. `withDamagedPlayerFilter` narrows the player (Sower of Discord: `PlayerChosenBySourcePredicate`); it names no source, so it takes no `withFilter` |
| `Triggers.dealsDamage()` | "Whenever this creature deals damage, ..." — fires only for the damage **this** permanent deals (combat or non-combat, to a creature/player/planeswalker). Shares the summed choke point behind `Triggers.sourceDealsDamage(ObjectRelation.ANY)` but keyed off the source card, so it still triggers when the source dies dealing that damage; the summed total is snapshotted onto the trigger's `eventValue`. Read it with an `EventValue` amount: `GainLifeEffect(new EventValue())` ("you gain that much life" — El-Hajjâj) |
| `Triggers.instantOrSorceryYouControlDealsDamage()` | "Whenever an instant or sorcery spell you control deals damage, ..." — fires once per damage event no matter how many objects the spell damaged simultaneously, only for spells their controller controls. Shares the batched non-combat choke point behind `Triggers.sourceDealsDamage(ObjectRelation.ANY)`; the summed total is snapshotted onto the trigger's `eventValue`. "Deals damage to an opponent" is `Triggers.instantOrSorceryYouControlDealsDamage().to(Recipient.player(DamagedPlayer.OPPONENT))` (below). Blaze Commando |
| `Triggers.instantOrSorceryYouControlDealsDamage().to(new Recipient(ObjectRelation.ANY, Triggers.CREATURE, null, null, true))` | "Whenever an instant or sorcery spell you control that targets only a single creature deals damage to that creature, ..." — that creature is the stack entry's triggering permanent and the damage dealt to it the event value. Imodane, the Pyrohammer |
| `Triggers.instantOrSorceryYouControlDealsDamage().to(Recipient.player(DamagedPlayer.OPPONENT))` | "Whenever an instant or sorcery spell you control deals damage to an opponent, ..." — once for each opponent the spell dealt damage to (CR 603.2c), that opponent the stack entry's triggering player ("that player") and the damage dealt to them its `eventValue`; a targeted effect's target is chosen as the trigger goes on the stack. Satyr Firedancer |
| `Triggers.instantOrSorceryYouControlDealsDamage().to(Recipient.player(DamagedPlayer.ANY))` | "Whenever an instant or sorcery spell you control deals damage to a player, ..." — once for each player the spell dealt damage to, its controller included (CR 603.2c), that player the stack entry's triggering player and the damage dealt to them its `eventValue`. Syr Carah, the Bold |
| `Triggers.dealsDamage()` | "Whenever this creature deals damage, ..." — fires only for the damage **this** permanent deals (combat or non-combat, to a creature/player/planeswalker). Shares the summed choke point behind `Triggers.sourceDealsDamage(ObjectRelation.ANY)` but keyed off the source card, so it still triggers when the source dies dealing that damage; the summed total is snapshotted onto the trigger's `eventValue`. Read it with an `EventValue` amount: `GainLifeEffect(new EventValue())` ("you gain that much life" — El-Hajjâj)  Granted instances of this ability (`Permanent.addTemporaryAbility`/`addPersistentAbility`) trigger too — the Genju cycle grants the animated land "whenever this creature deals damage, its controller gains that much life" until end of turn.|
| `Triggers.sacrificed(null, ObjectRelation.YOU_CONTROL)` | "Whenever you sacrifice a permanent", this one included; `ANOTHER_YOU_CONTROL` for "another permanent" |
| `Triggers.sacrificed(Triggers.CREATURE, ObjectRelation.ANY)` | Global watcher: any player sacrifices a creature ("Whenever a player sacrifices a creature"). Fires on every permanent with this ability across all battlefields, once per sacrificed creature (last-known info); the trigger belongs to the scanning permanent's controller. A wrapped `MayEffect(PutCountersEffect.onSelf(PLUS_ONE_PLUS_ONE))` resolves onto the source (like Scavenger Drake's `Triggers.creatureDies(ANY)`). Fired for every sacrifice (edict or chosen sacrifices, sacrifice-self, sacrifice as a cost). Used by Thraximundar |
| `Triggers.becomesTargetOfSpell()` | This permanent becomes target of a spell |
| `Triggers.becomesTargetOfAuraSpell()` | This permanent becomes the target of an Aura spell (any controller's). Used by Fugitive Druid |
| `Triggers.becomesTargetOfOpponentSpellOrAbility()` | This permanent becomes target of an opponent's spell or ability (ward) |
| `Triggers.becomesTargetOfOpponentSpell()` | This permanent becomes target of an opponent's spell, but not an ability |
| `Triggers.becomesTargetOfSpellOrAbility()` | This permanent becomes target of any spell or ability |
| `Triggers.creatureYouControlBecomesTargetOfOpponentSpellOrAbility()` | Global monitor: a creature you control becomes target of opponent's spell/ability. Used by Shapers' Sanctuary |
| `Triggers.anotherCreatureYouControlBecomesTargetOfSpellOrAbility()` | Global monitor: another creature you control becomes target of any spell/ability. The targeted creature is stored as non-targeting `targetId`; the watcher itself is excluded. Used by Monk Gyatso |
| `Triggers.creatureYouControlBecomesTargetOfOpponentSpell()` | Global monitor: a creature you control becomes target of an opponent's spell; abilities do not trigger it. Used by Swarm Shambler |
| `Triggers.permanentYouControlBecomesTargetOfOpponentSpellOrAbility()` | Global monitor: a permanent you control becomes target of opponent's spell/ability. Player targets do not count. `.withFilter(subtype)` is "a Dragon you control", noncreature ones included. Used by Battle Mammoth, Thunderbreak Regent |
| `Triggers.creatureOrCreatureSpellYouControlBecomesTargetOfOpponentSpellOrAbility()` | Global monitor: a creature or creature spell you control becomes target of opponent's spell/ability. Used by Surrak, Elusive Hunter |
| `Triggers.creatureDies(EQUIPPED)` | Equipped creature dies |
| `Triggers.transforms(null, ObjectRelation.EQUIPPED)` | Equipped creature transforms (either direction) |
| `Triggers.dies(ObjectRelation.ENCHANTED)` | Enchanted permanent dies (graveyard only) |
| `Triggers.leavesBattlefield(null, ObjectRelation.ENCHANTED)` | Enchanted permanent leaves battlefield (any destination) |
| `Triggers.enters(Triggers.LAND, ObjectRelation.OPPONENT_CONTROLS)` | Opponent's land enters. "If that player had another land enter the battlefield under their control this turn" is `TriggerOptions.DEFAULT.withInterveningIf(Conditions.targetPlayer(Conditions.permanentsEnteredThisTurnAtLeast(2, filter)))` (Tunnel Ignus) |
| `Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL)` | Your land enters (landfall). Add it with `TriggerOptions.ONE_OR_MORE` for "whenever one or more lands enter": lands entering in one simultaneous event join one trigger's `triggeringPermanentIds` (Mythweaver Poq) |
| `Triggers.youPlayLand()` | You **play** a land ("whenever you play a land"; land-play special action only — not every land ETB). Fired by `BattlefieldPlacementService` for an entry that carries a `LandPlay` (every play, from any zone), so a land put onto the battlefield by an effect does NOT trigger it — use `Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL)` for landfall. Pair with `Triggers.youCastSpell()` to cover "whenever you play a card" (Search the City, Juju Bubble) |
| `Triggers.youPlayAnotherLand()` | The controller plays a land other than the source itself. Uses the land-play path, not general landfall (City of Traitors). |
| `Triggers.opponentPlaysLand()` | An **opponent** plays a land ("whenever an opponent plays a land"). Opponent-side mirror of `Triggers.youPlayLand()`, fired from the same land-play sites, so an opponent's land put onto the battlefield by an effect does NOT trigger it — use `Triggers.enters(Triggers.LAND, ObjectRelation.OPPONENT_CONTROLS)` for that. Dirtcowl Wurm |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY).to(Recipient.YOU_OR_YOUR_PERMANENT).withDamagedFilter(new PermanentIsPlaneswalkerPredicate()).byOneOrMore().withCombatDamageOnly() from the graveyard` | Combat damage is dealt to the controller or to a planeswalker they control, while this card is in their graveyard. Triggers once for each combat damage step for the player and once for each of their planeswalkers dealt damage (`DamageDealtTriggers`). Unlike most graveyard triggers this one **targets**: the stack door chooses its target as it goes on the stack, the card's `target(...)` filter narrows the legal targets, and the ability is removed when none exist (CR 603.3d). Used by Vengeful Pharaoh (`ConditionalEffect(SourceCardInGraveyard, DestroyTargetPermanentEffect)` + `PutSourceCardFromGraveyardIntoLibraryNFromTopEffect(0)`, `TargetFilters.attackingCreature()`) |
| `Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL)` | Like Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL) but fires from the controller's graveyard. Narrow it with the trigger's filter (`PermanentAllOfPredicate(Triggers.LAND, PermanentHasSubtypePredicate(...))`) to filter by the entering land, and wrap the effect in `MayEffect(new PutCardsIntoHandEffect(Subjects.sourceCard()), ...)` for "you may return this card from your graveyard to your hand". Used by Reach of Branches ("whenever a Forest you control enters") |
| `Triggers.creatureDies(OPPONENT_CONTROLS)` | An opponent's creature dies |
| `Triggers.dealtDamage()` | This creature is dealt damage (combat or non-combat). The damage amount is snapshotted onto the queued entry's `eventValue`, so "it deals that much damage" effects can read it with an `EventValue` amount (Stuffy Doll) |
| `Triggers.dealtDamage().withDamageSourceFilter(filter)` | "Whenever a creature deals damage to this creature" (Tephraderm), or in a delayed ability about a creature (`RegisterGlobalTriggeredAbilityAboutTargetUntilEndOfTurnEffect`) "whenever that creature is dealt damage by an attacking creature this turn" (Glyph of Life): once for each source whose permanent matches the filter as it deals the damage (last-known once it has left) |
| `Triggers.dealtDamage().withDamageSourceSpellFilter(filter)` | "Whenever a spell deals damage to this creature" (Tephraderm, `new CardTruePredicate()`): once for each spell matching the filter that deals the damage itself as it resolves; an ability's source, even a card in another zone, is no spell. |
| `Triggers.opponentLosesLife()` | Opponent loses life (damage or direct) |
| `Triggers.enters(Triggers.EQUIPMENT, ObjectRelation.ANOTHER_YOU_CONTROL)` | An Equipment enters under your control |
| `Triggers.enters(Triggers.CREATURE, ObjectRelation.OPPONENT_CONTROLS)` | An opponent's creature enters |
| `Triggers.opponentShufflesLibrary()` | Opponent shuffles library |
| `Triggers.playerShufflesLibrary()` | Any player shuffles their library; the trigger remembers that player |
| `Triggers.spellOrAbilityCausesItsControllerToShuffle()` | A spell or ability causes its controller to shuffle their library ("causes its controller to shuffle"): fires on every permanent only when the shuffling player is the controller of the resolving spell or ability (`LibraryShuffleHelper`). The shuffling player is the trigger's target. Used by Widespread Panic |
| `Triggers.opponentSearchesTheirLibrary()` | Opponent searches their own library; the searching player is baked in as `targetId` (Ob Nixilis, Unshackled) |
| `Triggers.youGainLife()` | Controller gains life |
| `Triggers.youGainLife().causedBySpell(CardPredicate)` | Controller gains life from a matching spell (Firesong and Sunspeaker): the spell itself, not an ability of its card |
| `Triggers.opponentDealtNoncombatDamage()` | Opponent dealt noncombat damage by any source, once for each opponent (Chandra's Spitfire); "one or more opponents are dealt noncombat damage" (Master of Barbs) is `Triggers.opponentDealtNoncombatDamage().onceEachEvent()`, once for the damage event; "a source you control deals noncombat damage to an opponent" is `Triggers.sourceYouControlDealsNoncombatDamageToOpponent()` (Niv-Mizzet, Visionary; Chandra's Incinerator) |
| `Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL).withDamageSourceFilter(new PermanentAllOfPredicate(List.of(new PermanentIsPlaneswalkerPredicate(), new PermanentColorInPredicate(Set.of(CardColor.RED))))).withDamageSourceSpellFilter(new CardAllOfPredicate(List.of(new CardAnyOfPredicate(List.of(new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY))), new CardColorPredicate(CardColor.RED)))).to(Recipient.player(DamagedPlayer.OPPONENT)) from the graveyard` | Opponent dealt damage by your red instant/sorcery spell or red planeswalker, fired from your graveyard |
| `Triggers.sourceYouControlDealsNoncombatDamageToOpponent() from the graveyard` | A source you control deals noncombat damage to an opponent, fired from your graveyard |
| `Triggers.creatureYouControlDealsCombatDamageToPlayer()` | A creature you control deals combat damage to a player; "to an opponent" is `Triggers.creatureYouControlDealsCombatDamageToOpponent()`, judged against the player dealt the damage, so damage redirected to you doesn't trigger it (Coastal Piracy) |
| `Triggers.creatureYouControlDealsCombatDamage().to(Recipient.playerOr(DamagedPlayer.ANY, new PermanentIsBattlePredicate())).byOneOrMore()` | One or more matching creatures you control deal combat damage to a player or battle: once for each damaged player or battle, with the matching dealers as the stack entry's triggering permanents ("one of them", "each of those creatures": `Subjects.triggeringAll()`) |
| `Triggers.creaturesYouControlDealCombatDamageToPlayer()` / `...ToPlayers()` / `...ToOpponents()` | One or more creatures you control deal combat damage "to a player": once for each player dealt damage; "to one or more players" (Contaminant Grafter, Forth Eorlingas!) and "to your opponents": once for the combat damage step however many players are dealt damage |
| `Triggers.creatureDealsCombatDamageToOpponent().byOneOrMore()` | One or more creatures, whoever controls them, deal combat damage to one of your opponents: once per damaged opponent. "Goaded creatures" is the filter `PermanentIsGoadedPredicate` (Puppet Master, String Puller) |
| `Triggers.creatureYouControlDealsCombatDamageToOpponent().byOneOrMore()` | "Whenever an opponent is dealt combat damage by one or more creatures you control" on an **emblem** (Lolth, Spider Queen): once for each opponent in a combat damage step, that player the entry's non-targeting `targetId` and triggering player, the combat damage dealt to them the event value. Only an emblem's ability with it triggers |
| `Triggers.mills(null, ObjectRelation.OPPONENT_OWNS)` | An opponent mills one or more cards in a single mill event |
| `Triggers.milled(THIS)` | This card is milled into graveyard |
| `Triggers.putIntoGraveyardFrom(Zone.LIBRARY, THIS)` | This card moves from its library to its graveyard, including effects that do not mill |
| `Triggers.state(predicate)`, `sourceState`, `battlefieldHasAtMost`, `battlefieldHasAtLeast` | State-triggered ability (CR 603.8): the trigger is its game state. Fires when it is true, won't retrigger while on the stack; an intervening "if" (`withInterveningIf`) is checked as it triggers and on resolution |
| `Triggers.chapter(1)` | Saga chapter I (first lore counter placed, on ETB and precombat main) |
| `Triggers.chapter(2)` | Saga chapter II (second lore counter) |
| `Triggers.chapter(3)` | Saga chapter III (third lore counter, saga sacrificed after) |
| `Triggers.chapter(4)` | Saga chapter IV (fourth lore counter, saga sacrificed after) |
| `Triggers.chapter(5)` / `Triggers.chapter(6)` | Saga chapters V and VI; the greatest chapter is the final one (CR 715.2d) |
| `Triggers.finalChapterAbilityTriggers()` / `Triggers.finalChapterAbilityResolves()` | The final chapter ability of a Saga you control triggers / resolves (CR 715.2e); "triggers only once each turn" is `TriggerLimit.ONCE_EACH_TURN` in its `TriggerOptions` |
| `Triggers.beginningOfCombat(ActivePlayer.YOU)` | Beginning of combat on controller's turn |
| `Triggers.beginningOfCombat(ActivePlayer.YOU) from the graveyard` | Beginning of combat on the card owner's turn while the card is in their graveyard |
| `Triggers.beginningOfCombat(ActivePlayer.ANY)` | Beginning of each combat (any player's turn) |
| `Triggers.beginningOfCombat(ActivePlayer.OPPONENT)` | Beginning of combat on each opponent's turn only (never the controller's) — Sentinel of the Eternal Watch |
| `Triggers.endOfCombat()` | "At end of combat" — as the end of combat step begins (CR 511.2), every combat, any player's turn |
| `Triggers.precombatMainPhase(ActivePlayer.YOU)` | Beginning of precombat main phase on controller's turn |
| `Triggers.precombatMainPhase(ActivePlayer.YOU) from the graveyard` | Beginning of the owner's precombat main phase while the source card is in its owner's graveyard |
| `Triggers.precombatMainPhase(ActivePlayer.ANY)` | Beginning of each player's first main phase (any player's turn). Stack entry is controlled by the source's controller with the active player carried as `targetId` |
| `Triggers.postcombatMainPhase(ActivePlayer.YOU)` | Beginning of each postcombat main phase on controller's turn |
| `Triggers.creatureOpponentControlsDealtDamage()` | An opponent's creature is dealt damage. Layer-aware: a planeswalker or battle that is not also a creature does not fire it |
| `Triggers.creatureOpponentControlsDealtDamage().onceEachEvent().withNoncombatDamageOnly().withExcessDamageOnly()` | One or more creatures an opponent controls are dealt excess noncombat damage. Fires once per noncombat damage event and captures the damaged creature as a non-targeting reference |
| `Triggers.creatureDealtDamage()` | Any creature (yours or an opponent's) is dealt damage — same layer-aware creature gate as above. Queued stack entry targets the damaged creature (targetId set, non-targeting). Register a target-taking effect like `DestroyTargetPermanentEffect(true)` — Death Pits of Rath |
| `Triggers.creatureYouControlDealsDamageToCreature()` (and `dealsDamageToCreature()`, `equippedCreatureDealsDamageToCreature()`, `Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE).to(Recipient.permanent(ObjectRelation.ANY, Triggers.CREATURE))`) | A creature you control (this creature, equipped creature, any creature) deals damage — combat or non-combat — to a creature; same layer-aware creature gate on the *damaged* permanent as the two triggers above. `.withFilter` narrows the creature that deals it, `.withDamagedFilter` the creature dealt it, `.withCombatDamageOnly()` the damage; the damaged creature is the stack entry's triggering permanent, the creature that dealt it its event damage source and the damage its event value. Greatbow Doyen (`.withFilter(Archer)` + `DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), new EventValue()).byEventDamageSource()`) |
| `Triggers.creatureYouControlDealsCombatDamage()` | A creature you control deals combat damage to anything — creature, player, or planeswalker. Fires on the watcher (which needn't be a creature), once per damage-dealing creature per combat damage step, with all that creature's simultaneous damage summed into one trigger (snapshotted as `eventValue`). Non-targeting, with the watcher bound as the trigger's source permanent so `PutCountersEffect.onSelf` lands on the watcher — Five-Alarm Fire |
| `Triggers.sourceDealsDamage(ObjectRelation.YOU_CONTROL).withFilter(Triggers.CREATURE).to(Recipient.permanent(ObjectRelation.ANY, new PermanentIsPlaneswalkerPredicate()))` | A creature you control deals damage to a planeswalker. Fires once per source and planeswalker damage event; the target planeswalker ID is baked into the non-targeting trigger entry, and the damaging creature is available as the non-targeting triggering permanent for referenced-permanent effects — Hooded Blightfang |
| `Triggers.youLoseLife()` | Controller loses life |
| `Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE).to(Recipient.permanent(ObjectRelation.ENCHANTED, new PermanentIsPlaneswalkerPredicate()))` | Any creature deals damage to the planeswalker receiving this granted ability. Fires once per source and planeswalker damage event; the damaging creature ID is baked into the non-targeting trigger entry as the effect target — Liliana's Talent |
| `Triggers.leavesBattlefield(THIS)` | This permanent leaves the battlefield (any means) |
| `Triggers.leavesBattlefield(null, ObjectRelation.ANOTHER)` | Another permanent (any type, any player's) leaves the battlefield by any means. Global watcher fired from every leave path in `PermanentRemovalService`; effects that need the departed permanent read the stack entry's triggering permanent (as it last existed on the battlefield, CR 603.10a) as they resolve; narrow it with the trigger's filter, judged from the source's point of view (My Champion Stands Supreme: `Triggers.leavesBattlefield(PermanentIsCommanderPredicate(true), ObjectRelation.ANOTHER)`, your commander under any control) |
| `Triggers.leavesBattlefield(null, ObjectRelation.ANOTHER_YOU_CONTROL)` | Another permanent (any type) you control leaves the battlefield by any means. Controller-scoped watcher fired from every leave path in `PermanentRemovalService`; conditional effects are evaluated against the leaving permanent before the trigger is queued |
| `Triggers.leavesBattlefield(Triggers.CREATURE, ObjectRelation.ANOTHER)` | Another creature (any player's) leaves the battlefield by any means (destroy, exile, bounce, sacrifice, tuck) — broader than "dies". Global watcher fired from every leave path in `PermanentRemovalService`; fires on every permanent with the ability except the leaving creature itself. A "you may have target player mill two cards" is a `MayEffect(MillEffect(2, TARGET_PLAYER), …)`: the player target is chosen as the ability goes on the stack and the "may" is asked as it resolves (Extractor Demon) |
| `Triggers.leavesBattlefield(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` | Another artifact **you control** leaves the battlefield by any means (destroy, exile, bounce, sacrifice, tuck). Controller-scoped watcher fired from every leave path in `PermanentRemovalService`; fires only on the leaving artifact's controller's battlefield, except the leaving artifact itself. Pair with `Triggers.enters(Triggers.ARTIFACT, ObjectRelation.ANOTHER_YOU_CONTROL)` (same effect on both triggers, or one `addTrigger(List.of(…), effect)`) for "whenever another artifact you control enters or leaves the battlefield". The player target is chosen as the ability goes on the stack and "you may pay {1}" is asked as it resolves, via `UnlessPaysEffect(SequenceEffect.of(LoseLifeEffect(targetPlayer()), GainLifeEffect))` (Sludge Strider) |
| `Triggers.leavesBattlefield(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` | Another creature **you control** leaves the battlefield by any means. Controller-scoped sibling of `Triggers.leavesBattlefield(Triggers.CREATURE, ObjectRelation.ANOTHER)`. Fired; effects needing the departing permanent's counters read the stack entry's triggering permanent (e.g. `CountersOnTriggeringPermanent`). Used by Luminous Phantom (`GainLifeEffect(1)`) and The Ooze (filter `PermanentAllOfPredicate(CREATURE, PermanentHasAtLeastCountersPredicate(PLUS_ONE_PLUS_ONE, 1))`, `CreateTokenEffect(...).withAmount(new CountersOnTriggeringPermanent(PLUS_ONE_PLUS_ONE))`) |
| `Triggers.exiledFrom(Set.of(Zone.BATTLEFIELD), Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)` | Another creature **you control** is put into exile from the battlefield. Narrower than `Triggers.leavesBattlefield(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL)`; fired after the card enters exile. Used by Syr Vondam, Sunstar Exemplar |
| `Triggers.putIntoGraveyardFromAnywhere(THIS)` | This card is put into a graveyard from anywhere (battlefield/hand/library/stack). Fired for every zone→graveyard transition in `GraveyardService.addCardToGraveyard` (card enters graveyard first, then trigger). Used by Purity with `ShuffleSelfFromGraveyardIntoLibraryEffect` |
| `Triggers.putIntoGraveyardFrom(Zone.BATTLEFIELD, THIS)` | This card is put into a graveyard specifically **from the battlefield** ("dies" for a permanent). Fired in `GraveyardService.addCardToGraveyard` only when the source zone is `BATTLEFIELD` (card enters graveyard first, then trigger). Used by Spreading Algae with `new PutCardsIntoHandEffect(Subjects.sourceCard())` ("return it to its owner's hand") |
| `Triggers.putIntoGraveyardFrom(Zone.HAND, THIS)` | This card is put into a graveyard from its owner's hand. Fired in `GraveyardService.addCardToGraveyard` only when the source zone is `HAND`, after the card enters the graveyard. Used by Gixian Recycler (YBRO 27) |
| `Triggers.dies(Triggers.AURA_OR_EQUIPMENT, ObjectRelation.YOU_CONTROL)` | Your Aura or Equipment dies |
| `Triggers.transformsToBackFace(ObjectRelation.THIS)` | This permanent transforms to back face |
| `Triggers.transformsToFrontFace(ObjectRelation.THIS)` | This permanent transforms back to front face |
| `Triggers.playerLosesGame()` | A player loses the game (fired in `GameOutcomeService`; 2-player engine ends before it resolves) |
| `TriggerCondition(Triggers.creatureDies(YOU_CONTROL), GRAVEYARD)` | Like Triggers.creatureDies(YOU_CONTROL) but fires from the controller's graveyard. Filter the dying creature with `Triggers.creatureDies(filter, YOU_CONTROL)`. A `MayEffect` inner is queued as a may-ability; anything else (e.g. `UnlessPaysEffect`) goes on the stack. A source card that dies in the same event does not trigger: it wasn't in the graveyard before it. Written `addTrigger(new TriggerCondition(Triggers.creatureDies(YOU_CONTROL), AbilityZones.GRAVEYARD), TriggerOptions.DEFAULT, effect)`. Used by Furious Forebear |
Cryptic Gateway uses `TapMultiplePermanentsCost(2, PermanentIsCreaturePredicate, false, true)` so the exact two tapped creatures are read by `CardSharesCreatureTypeWithPermanentsPredicate.withEach(paidAsCost())` in its `PutCardsOntoBattlefieldEffect.fromYourHand`.
| `Triggers.creatureDies(ObjectRelation.YOU_OWN)` | Fires from the controller's graveyard when a creature enters that graveyard from the battlefield. Give the trigger a filter for a nontoken or other dying-card restriction; the source is skipped when it dies in the same event. |
| `Triggers.creatureDies(ObjectRelation.OPPONENT_OWNS)` | Fires from a card's graveyard when a creature enters any opponent's graveyard from the battlefield. The source is skipped when it dies in the same event; used by Bridge from Below. |
`SacrificePermanentCost.anyNumber(filter)` (with `.trackingPower()` / `.excludingSource()`) is the activated-ability form for "sacrifice this permanent and any number of matching permanents." It permits zero choices, snapshots effective power before paying when requested, and carries the selected card IDs through the stack entry for later effects. Use `.excludingSource()` when the source is also paid with `SacrificeSelfCost`.

**Mana-ability trigger timing.** A non-mana trigger caused by a mana ability goes on the stack the next time a player would receive priority (CR 603.3). `GameService.tapPermanent`/`activateAbility` decide when that is from the `ManaPaymentIntent`: with no intent the mana ability was activated on its own, so its triggers go on the stack right after it (CR 117.3c) and that activation leaves the `revertableManaActivations` undo window; with an intent (any shape, including `ManaPaymentIntent.unspecified()`) the tap pays for a cast or activation the client or AI is about to send, so the triggers wait in `pendingManaAbilityTriggers`, are flushed above that spell or ability, and are dropped if the payment is reverted. In tests, `harness.tapPermanent` is a standalone tap; use `harness.tapPermanentToPayFor(player, index, new ManaPaymentIntent(handIndex, x, null, null))` when the tap pays for a following cast. A trigger that chooses a mode or target (Sanguine Bond, Disciple of the Vault) waits in the queue unchosen (`StackEntry.isHeldUnchosen()`) and asks its choice as it is flushed (CR 603.3d), so a test answers that prompt after the cast or pass.


Licid end payments use `ActivatedAbility.isSpecialAction()`, derived from the effects' `CardEffect.isSpecialAction()` capability. The engine pays the end cost and applies the effect immediately; the action does not create a stack entry or trigger abilities that watch activations.

Special actions may also include `CostEffect` entries, as Damping Engine does with `SacrificePermanentCost`. The engine validates and completes the cost choice before applying the special-action effect. Sacrifice triggers still go on the stack, but the special action itself does not, and restrictions on activated abilities do not prohibit it.
