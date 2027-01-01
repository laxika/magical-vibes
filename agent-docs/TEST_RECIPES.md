# TEST_RECIPES

Purpose: minimal reusable test patterns for new cards using `BaseCardTest`.

## Base skeleton

All card tests extend `BaseCardTest`, which provides these fields and `@BeforeEach setUp()` automatically:

```java
// Inherited from BaseCardTest — do NOT redeclare these
protected GameTestHarness harness;
protected Player player1;
protected Player player2;
protected GameService gs;
protected GameQueryService gqs;
protected GameData gd;
```

`BaseCardTest` also provides these helpers. **Do not write a local copy** — a private
method with one of these signatures is a compile error anyway (it would narrow the
inherited method's access), and near-miss copies are how this duplication grew in the
first place:

```java
Permanent addCreatureReady(Player player, Card card)   // any permanent: on the battlefield, not summoning sick
Permanent findPermanent(Player player, String name)    // throws if there is no match
List<Permanent> findPermanents(Player player, String name)
long      countPermanents(Player player, String name)
int       battlefieldIndex(Permanent permanent)        // on player1's battlefield; -1 if it isn't there
int       battlefieldIndex(Player player, Permanent permanent)
void      assertPowerToughness(Permanent permanent, int power, int toughness) // the effective ones
boolean   gameLogContains(String substring)
void      drawCard(Player player)                      // as an effect draws; its triggers wait for the next pass

void prepareMainPhase(Player activePlayer)             // jumps to their precombat main with priority; no untap, trigger or draw
void prepareMainPhase()                                // player1's
void advanceToUpkeep(Player activePlayer)              // their untap step -> upkeep; the turn before is not ended, see below
void advanceToUpkeepAndResolve(Player activePlayer)    // and resolves what triggered, still in the upkeep; also () for player1
void advanceToNextTurnUpkeep(Player activePlayer)      // ends activePlayer's turn -> the next turn's upkeep; what triggered is on the stack
void advanceToNextTurnMain(Player activePlayer)        // ends it -> the next turn's precombat main: upkeep resolved, card drawn
void advanceToNextTurn(Player activePlayer, TurnStep step)                // ends it -> that step; UNTAP only while it asks something
void advanceToNextTurnAnsweringUntap(Player activePlayer, boolean untap)  // ends it, and the next player answers "may choose not to untap"
void advanceToDrawStep(Player activePlayer)            // their upkeep -> draw step, never the first turn's: the draw has happened
void advanceToPrecombatMain(Player activePlayer)       // their draw step -> precombat main: a Saga's chapter ability is on the stack
void advanceToBeginningOfCombat(Player activePlayer)   // their precombat main -> beginning of combat; what triggered is on the stack
void advanceToPostcombatMain(Player activePlayer)      // their end of combat -> postcombat main; what triggered is on the stack
void advanceToPrecombatMainAndResolve(Player activePlayer)     // and resolves it, still in that phase
void advanceToBeginningOfCombatAndResolve(Player activePlayer) // and resolves it, still in that step; each of these six also () for player1
void advanceToEndStep(Player activePlayer)             // their postcombat main -> end step; what triggered is on the stack
void advanceToEndStep()                                // player1's
void advanceToEndStepAndResolve(Player activePlayer)   // and resolves it, still in the end step; also () for player1
void declareAttackers(Player player, List<Integer> attackerIndices)
void declareAttackers(List<Integer> attackerIndices)   // player1 attacks
void declareAttackers(Player player, List<Integer> attackerIndices, Map<Integer, UUID> attackTargets) // index -> player or permanent attacked
void prepareDeclareAttackers()                         // opens attacker input for gs.declareAttackers; also (Player)
void declareAttackersAndPrepareBlockers(Player activePlayer, List<Integer> attackerIndices)
void declareAttackersAndPrepareBlockers(List<Integer> attackerIndices) // player1 attacks
void prepareDeclareBlockers()                          // opens blocker input for gs.declareBlockers; also (Player)
void declareBlock(Permanent blocker, Permanent attacker) // player2 blocks player1's attacker; needs open blocker input
void resolveCombat(Player activePlayer)                // declare blockers -> combat damage
void resolveCombat()                                   // player1 attacks
void resolveAllTriggers()                              // passes priority until the stack is empty
void resolveAllTriggersInStep()                        // and stays in the current step
```

The `advanceToNextTurn…` methods play the change of turn for real: end step triggers resolve, cleanup ends "until end of
turn" and removes damage, the next player untaps and their creatures lose summoning sickness, and the turn number and the
"this turn" records are new. The first two also take no player and end the turn of whoever is active. Use them for
anything about a next turn, each turn or "until your next turn". A player with more than seven cards must discard, and
then the method fails: call `emptyBothHands()` first (or `harness.setHand` for one of them). `advanceToUpkeep` only untaps and
goes to the upkeep: nothing ends, and the turn number stays. `harness.performUntapStep(player)` is the untap step alone.

Once the stack is empty and nobody can act, the game passes on by itself, through cleanup into the next turn: after
`harness.passUntil(step)` a plain `harness.passBothPriorities()` resolves the trigger and may leave the step. Use the
`...AndResolve` methods or `resolveAllTriggersInStep()` to look at the step itself. A test about what comes after
("until end of turn" has ended, the hand is discarded down) advances there by name, e.g.
`harness.passUntil(player2, TurnStep.UPKEEP)`. To walk through the turn instead of jumping to the postcombat main,
use `harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP)`.

`declareBlock` and `gs.declareBlockers` go on through combat damage when nothing stops them: calling
`harness.resolveCombatDamage()` afterwards deals the damage twice.

Set a library with `harness.setLibrary(player1, top, second)` or with a list; `harness.setLibrary(player1, List.of())`
empties it.

A helper that only puts one card of the test somewhere stays useful, as one line over these:

```java
private Permanent addReadyBears(Player player) {
    return addCreatureReady(player, new GrizzlyBears());
}
```

For tests that explicitly declare blocks, use `declareAttackersAndPrepareBlockers(...)`.
It holds priority during attacker declaration before opening blocker input. Ordinary
`declareAttackers(...)` can finish combat automatically when no legal blocks exist;
reopening blocker input afterwards then tests an already-completed combat. This matters
especially when asserting that flying, protection, landwalk, or another restriction
rejects a block.

To inspect an attack declaration before combat advances, wrap the action in
`harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(...))`.
For blocking restrictions, assert legality through `bls.canBlockAttacker(...)` rather
than the floating effects behind it: several effects can stop a creature from blocking.

If you need a variant (an extra priority pass, a different step), delegate to the
inherited helper rather than re-inlining its body:

```java
private void resolveCombatAndTrigger() {
    resolveCombat();
    harness.passBothPriorities(); // resolve what combat damage triggered
}
```

Minimal test class — assert **behavior through the engine**, never a card's effect wiring:

```java
@CardUsed({ExampleCard.class, GrizzlyBears.class})
class ExampleCardTest extends BaseCardTest {

    @Test
    @DisplayName("Casting ExampleCard deals 3 damage to the target")
    void dealsDamageToTarget() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ExampleCard()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        gs.playCard(gd, player1, 0, 0, targetId, null);
        harness.passBothPriorities(); // resolve

        // assert the observable outcome, not card.getEffects(...)
        assertThat(/* target's state after resolution */).isTrue();
    }
}
```

`@CardUsed` preloads oracle data before test setup. List every concrete card class constructed by
the annotated scope, including support cards. Put cards shared by the suite on the class and cards
used by only one scenario on that test method.

A "choose a card name" prompt offers only the cards in the game and the cards declared with
`@CardUsed`, not every implemented card as the application does. To name a card that is not in the
game, declare it.

**Do NOT test Scryfall metadata** (name, type, mana cost, color, power, toughness, subtypes, keywords) — it is auto-loaded from Scryfall.

**Do NOT write white-box "wiring" tests** (e.g. a `hasCorrectProperties` that constructs the card and asserts on `card.getSpellEffects()` / `getTriggeredAbilities()`, `EffectResolution.needsTarget(card)`, effect `instanceof`, or effect field values). They duplicate the behavioral tests and break on every effect refactor. Only test engine logic by observing behavior: effects, abilities, targeting, game interactions.

## Adding mana in tests

Generic mana (e.g. the `{2}` in `{2}{W}`) can be paid with any color. For single-color cards, add total CMC of that color in one call. For multi-color, add each color separately and generic as COLORLESS. See `ORACLE_TEXT_EFFECT_MAP.md → Mana cost → test addMana reference` for the full table.

Quick examples:
```java
// {2}{W} → 3 white covers 2 generic + 1 white
harness.addMana(player1, ManaColor.WHITE, 3);

// {1}{B}{G} → each color separately, generic as COLORLESS
harness.addMana(player1, ManaColor.BLACK, 1);
harness.addMana(player1, ManaColor.GREEN, 1);
harness.addMana(player1, ManaColor.COLORLESS, 1);

// {X}{R} with X=3 → 4 red covers X(3) + 1 red
harness.addMana(player1, ManaColor.RED, 4);

// {3} colorless artifact → any ManaColor works, COLORLESS is clearest
harness.addMana(player1, ManaColor.COLORLESS, 3);
```

## Recipe: cast targeted instant/sorcery

```java
harness.setHand(player1, List.of(new Shock()));
harness.addMana(player1, ManaColor.RED, 1);
UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
harness.castInstant(player1, 0, targetId);
harness.passBothPriorities();
```

## Recipe: cast non-target instant/sorcery

```java
harness.setHand(player1, List.of(new TempestOfLight()));
harness.addMana(player1, ManaColor.WHITE, 3);
harness.castInstant(player1, 0);
harness.passBothPriorities();
```

## Recipe: activated ability with target

```java
harness.addToBattlefield(player1, new ProdigalPyromancer());
UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
harness.activateAbility(player1, 0, null, targetId);
harness.passBothPriorities();
```

## Recipe: graveyard activated ability

```java
MagmaPhoenix phoenix = new MagmaPhoenix();
harness.setGraveyard(player1, List.of(phoenix));
harness.addMana(player1, ManaColor.RED, 2);
harness.addMana(player1, ManaColor.COLORLESS, 3);
harness.activateGraveyardAbility(player1, 0); // activates first ability on graveyard card at index 0
harness.passBothPriorities(); // resolve
assertThat(gd.playerHands.get(player1.getId()))
        .anyMatch(c -> c.getName().equals("Magma Phoenix"));
```

## Recipe: force turn-step context

```java
harness.forceActivePlayer(player1);
harness.forceStep(TurnStep.DECLARE_ATTACKERS);
```

Use this for cards that care about combat windows, attack restrictions, or blocking.

## Pitfall: flashback + combat targeting (passPriority drains mana)

**Problem:** When testing a flashback spell that targets attacking/blocking creatures, calling
`passPriority(player1)` before `castFlashback(player2, ...)` can trigger the auto-pass system.
Auto-pass checks whether player2 has playable cards **in hand** — it does not recognize flashback-castable
cards in the graveyard. If player2's hand has nothing playable, auto-pass fires for player2 too,
both players have passed, the step advances, and the **mana pool is emptied**. The subsequent
`castFlashback` then fails with "Not enough mana to pay flashback cost".

**Solution:** Do NOT call `passPriority()` before `castFlashback()`. The `castFlashback` helper
internally calls `ensurePriority(player)`, which sets up the priority state correctly without
triggering auto-pass.

```java
// WRONG — passPriority triggers auto-pass, which may drain mana
harness.forceStep(TurnStep.DECLARE_ATTACKERS);
harness.clearPriorityPassed();
harness.setGraveyard(player2, List.of(new MyFlashbackCard()));
harness.addMana(player2, ManaColor.WHITE, 1);
harness.addMana(player2, ManaColor.COLORLESS, 3);
harness.passPriority(player1);           // ← auto-pass may advance step & empty pool
harness.castFlashback(player2, 0, targetId); // ← "Not enough mana" error

// CORRECT — castFlashback handles priority internally via ensurePriority()
harness.forceStep(TurnStep.DECLARE_ATTACKERS);
harness.clearPriorityPassed();
harness.setGraveyard(player2, List.of(new MyFlashbackCard()));
harness.addMana(player2, ManaColor.WHITE, 1);
harness.addMana(player2, ManaColor.COLORLESS, 3);
harness.castFlashback(player2, 0, targetId); // ← works, ensurePriority sets up state
```

**Note:** This only affects flashback (graveyard) casts. Hand casts with `castInstant` still need
`passPriority(player1)` because the auto-pass system recognizes cards in hand as playable.

Reference: `BurningOilTest.java` — flashback instant targeting attacking/blocking creatures.

## Recipe: verify stack/fizzle behavior

```java
harness.activateAbility(player1, 0, null, targetId);
harness.getGameData().playerBattlefields.get(player2.getId()).clear(); // remove target
harness.passBothPriorities();
assertThat(harness.getGameData().gameLog).anyMatch(log -> log.contains("fizzles"));
```

## Recipe: assert zone movement

```java
assertThat(gd.playerBattlefields.get(player2.getId()))
        .noneMatch(p -> p.getCard().getName().equals("Llanowar Elves"));
assertThat(gd.playerGraveyards.get(player2.getId()))
        .anyMatch(c -> c.getName().equals("Llanowar Elves"));
```

## Recipe: assert life total changes

```java
harness.setLife(player1, 20);
harness.setLife(player2, 20);
// resolve effect
assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
```

## Recipe: dies → targeted trigger (creature targets creature)

Pattern for cards like Bogardan Firefiend, Festering Goblin, Necropede, Sparring Construct — creature dies and controller chooses a target creature for the death trigger.

### Helper: set up combat death

```java
private void setupCombatWhereCardDies(String cardName) {
    Permanent perm = findPermanent(player1, cardName);
    perm.setSummoningSick(false);
    perm.setAttacking(true);

    GrizzlyBears bigBear = new GrizzlyBears();
    bigBear.setPower(3);
    bigBear.setToughness(3);
    Permanent blockerPerm = new Permanent(bigBear);
    blockerPerm.setSummoningSick(false);
    blockerPerm.setBlocking(true);
    gd.playerBattlefields.get(player2.getId()).add(blockerPerm);
    blockAttackerAt(blockerPerm, 0); // the engine knows blocks by attacker id; this looks the id up

    harness.forceActivePlayer(player1);
    harness.forceStep(TurnStep.DECLARE_BLOCKERS);
    harness.clearPriorityPassed();
}
```

### Test: death trigger prompts for target

```java
@Test
@DisplayName("When CardName dies, controller is prompted to choose a target creature")
void deathTriggerPromptsForTarget() {
    harness.addToBattlefield(player1, new CardName());
    harness.addToBattlefield(player2, new GrizzlyBears());
    setupCombatWhereCardDies("CardName");

    harness.passBothPriorities(); // combat damage — CardName dies

    assertThat(gd.playerGraveyards.get(player1.getId()))
            .anyMatch(c -> c.getName().equals("CardName"));
    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
    assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId()).isEqualTo(player1.getId());
}
```

### Test: death trigger resolves on chosen target

```java
@Test
@DisplayName("Death trigger applies effect to chosen creature")
void deathTriggerResolvesOnTarget() {
    harness.addToBattlefield(player1, new CardName());
    harness.addToBattlefield(player2, new GrizzlyBears());
    UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

    setupCombatWhereCardDies("CardName");
    harness.passBothPriorities(); // CardName dies

    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

    // Choose target — handlePermanentChosen puts the triggered ability on the stack
    harness.handlePermanentChosen(player1, bearsId);

    // Verify stack entry
    assertThat(gd.stack).hasSize(1);
    assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
    assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("CardName");
    assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bearsId);

    // Resolve — assert the effect (damage, -1/-1, counters, etc.)
    harness.passBothPriorities();

    // TODO: assert the effect on bearsId (e.g. zone change, modifier, life change)
}
```

### Test: validIds contains only legal targets

```java
@Test
@DisplayName("Death trigger only offers valid creature targets")
void deathTriggerValidIds() {
    harness.addToBattlefield(player1, new CardName());
    GrizzlyBears bear = new GrizzlyBears();
    harness.addToBattlefield(player2, bear);
    UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

    setupCombatWhereCardDies("CardName");
    harness.passBothPriorities();

    assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(bearsId);
}
```

### Test: no valid targets after Wrath (creature-only triggers)

```java
@Test
@DisplayName("Death trigger skips if no creatures on battlefield (Wrath)")
void deathTriggerSkipsWithNoCreatures() {
    harness.addToBattlefield(player1, new CardName());
    harness.addToBattlefield(player2, new GrizzlyBears());

    harness.setHand(player1, List.of(new WrathOfGod()));
    harness.addMana(player1, ManaColor.WHITE, 4);

    harness.getGameService().playCard(gd, player1, 0, 0, null, null);
    harness.passBothPriorities(); // Wrath resolves — all creatures die

    // No creature-only trigger prompt (no valid targets)
    assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    assertThat(gd.gameLog).anyMatch(log -> log.contains("no valid targets"));
}
```

### Test: fizzle when target removed before resolution

```java
@Test
@DisplayName("Ability fizzles when target creature is removed before resolution")
void abilityFizzlesWhenTargetRemoved() {
    harness.addToBattlefield(player1, new CardName());
    harness.addToBattlefield(player2, new GrizzlyBears());
    UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

    setupCombatWhereCardDies("CardName");
    harness.passBothPriorities(); // CardName dies

    harness.handlePermanentChosen(player1, bearsId);

    // Remove target before resolution
    gd.playerBattlefields.get(player2.getId()).removeIf(p -> p.getId().equals(bearsId));

    harness.passBothPriorities(); // resolve — should fizzle

    assertThat(gd.stack).isEmpty();
    assertThat(gd.gameLog).anyMatch(log -> log.contains("fizzles"));
}
```

## Recipe: dies → targeted trigger (any target — creature or player)

Variant for cards like Perilous Myr, Pitchburn Devils — `DealDamageEffect` allows choosing a creature OR a player.

The combat-death helper and creature-target tests are identical to the creature-only recipe above. The difference is the player-targeting tests:

### Test: death trigger targets a player

```java
@Test
@DisplayName("Death trigger deals damage to chosen player")
void deathTriggerTargetsPlayer() {
    harness.addToBattlefield(player1, new CardName());
    harness.setLife(player2, 20);

    setupCombatWhereCardDies("CardName");
    harness.passBothPriorities(); // CardName dies

    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

    // Target a player (pass player UUID instead of permanent UUID)
    harness.handlePermanentChosen(player1, player2.getId());
    harness.passBothPriorities();

    assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18); // adjust for damage amount
}
```

### Test: any-target trigger still fires after Wrath (can target players)

```java
@Test
@DisplayName("Any-target death trigger still fires after Wrath (targets player)")
void deathTriggerAfterWrathTargetsPlayer() {
    harness.addToBattlefield(player1, new CardName());
    harness.setLife(player2, 20);

    harness.setHand(player1, List.of(new WrathOfGod()));
    harness.addMana(player1, ManaColor.WHITE, 4);

    harness.getGameService().playCard(gd, player1, 0, 0, null, null);
    harness.passBothPriorities();

    // Any-target trigger should still fire — players are valid targets
    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

    harness.handlePermanentChosen(player1, player2.getId());
    harness.passBothPriorities();

    assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
}
```

## Recipe: coin flips, dice and other random results

Decide the next results instead of asserting every possible outcome, retrying or mocking:

```java
harness.forceCoinFlips(true, false);                   // heads, then tails; one per coin (Krark's Thumb flips two)
harness.forceDieRolls(20);                             // any die, one per die (advantage rolls two)
assertThat(harness.diceRolled()).containsExactly(20);  // the sides of each die rolled so far; isEmpty() for no roll
harness.forcePlanarDie(PlanarDieResult.CHAOS);
harness.forcePicks(creature, player2);                 // picks at random: the object, or its id
harness.seed(42);                                      // everything not forced, such as shuffles, follows from the seed
new GameTestHarness(42);                               // the same from the opening hands on
```

Each kind has a queue of its own; once it is empty, results are random again. `BaseCardTest` fails a test that leaves a forced
result unused, but one roll more than was forced is silently random: count every die, advantage included. A forced
result that can't happen (a pick that is no candidate) fails where it is drawn.

## Recipe: interaction-required effects

- Use `handleMayAbilityChosen`, `handleCardChosen`, `handlePermanentChosen`, `handleListChoice`, or graveyard/library helpers depending on awaiting input.
- After each choice, call `harness.passBothPriorities()` only if the stack is still pending.

## Pitfall: a mocked `PredicateEvaluationService` rejects every target

A target's restriction is a real predicate evaluation, so in a service test a mocked evaluator answers `false` and no target is legal. Build a real
one over the mocked `GameQueryService`, or delegate `matchesPermanentPredicate` to it as `TargetLegalityServiceTest` does.

## High-value regression checks per new card

1. Resolves with legal target(s).
2. Fizzles correctly when all targets become illegal (if targeted).
3. Costs are enforced (mana, tap, sacrifice, summoning sickness).
4. Zone transitions are correct (battlefield, graveyard, hand, library, exile).
5. No extra side effects occur when resolution is interrupted by input prompts.

## GameTestHarness method reference

### Setup & state

| Method | Signature | Use when |
|--------|-----------|----------|
| `skipMulligan` | `()` | Called automatically by `BaseCardTest.setUp()` |
| `setHand` | `(Player, List<Card>)` | Set a player's hand to specific cards |
| `addMana` | `(Player, ManaColor, int)` | Add mana to a player's pool before casting |
| `addToBattlefield` | `(Player, Card)` | Put a permanent directly onto the battlefield |
| `setGraveyard` | `(Player, List<Card>)` | Set a player's graveyard contents |
| `setLife` | `(Player, int)` | Set a player's life total |
| `addOpponent` | `(String name)` → `Player` | Seat a third (or fourth) player for multiplayer tests; never write a private `addThirdPlayer` copy |
| `clearMessages` | `()` | Clear WebSocket messages from fake connections |

### Casting spells

| Method | Signature | Use when |
|--------|-----------|----------|
| `castCreature` | `(Player, int cardIndex)` | Cast a creature from hand |
| `castEnchantment` | `(Player, int)` | Cast non-aura enchantment |
| `castEnchantment` | `(Player, int, UUID targetId)` | Cast aura targeting a permanent |
| `castArtifact` | `(Player, int)` | Cast an artifact |
| `castPlaneswalker` | `(Player, int)` | Cast a planeswalker |
| `castSorcery` | `(Player, int, int xValue)` | Cast X-cost sorcery |
| `castSorcery` | `(Player, int, UUID targetId)` | Cast targeted sorcery |
| `castSorcery` | `(Player, int, int xValue, UUID targetId)` | Cast X-cost targeted sorcery |
| `castSorcery` | `(Player, int, List<UUID> targetIds)` | Cast multi-target sorcery |
| `castInstant` | `(Player, int)` | Cast non-targeted instant |
| `castInstant` | `(Player, int, UUID targetId)` | Cast targeted instant |
| `castInstant` | `(Player, int, List<UUID> targetIds)` | Cast multi-target instant |
| `castInstantWithConvoke` | `(Player, int, List<UUID>, List<UUID>)` | Cast instant with convoke creatures |
| `castWithConspire` | `(Player, int, UUID targetId, List<UUID> conspireCreatureIds)` | Cast a spell paying its conspire cost (taps two color-sharing creatures; queues a "copy it" trigger) |
| `castWithCasualty` | `(Player, int, UUID targetId, List<UUID> casualtyCreatureIds)` / `(..., UUID targetId, List<UUID> targetIds, List<UUID> casualtyCreatureIds)` | Cast a spell paying optional casualty costs (sacrifices the selected creatures; queues one copy trigger per cost) |
| `castWithGift` | `(Player, int, UUID targetId, List<UUID> targetIds, Integer discardHandCardIndex, boolean giftPromised)` | Cast from hand promising (or declining) a gift, discarding a hand card for an additional cost; doesn't give priority first |
| `castAndResolveInstant` | `(Player, int)` / `(..., UUID)` / `(..., List<UUID>)` | Cast + auto `passBothPriorities()` |
| `castAndResolveSorcery` | `(Player, int, int)` / `(..., UUID)` / `(..., int, UUID)` / `(..., List<UUID>)` | Cast + auto `passBothPriorities()` |
| `playLand` | `(Player, int)` | Play a land from hand (land play, not a cast — nothing goes on the stack) |
| `playGraveyardLand` | `(Player, int)` | Play a land from graveyard (Crucible of Worlds) |

### Abilities

| Method | Signature | Use when |
|--------|-----------|----------|
| `activateAbility` | `(Player, int permIdx, Integer xValue, UUID targetId)` | Activate first ability on a permanent |
| `activateAbility` | `(Player, int permIdx, Integer xValue, UUID targetId, Zone)` | Activate ability targeting a specific zone |
| `activateAbility` | `(Player, int permIdx, int abilityIdx, Integer xValue, UUID targetId)` | Activate Nth ability on a permanent |
| `activateGraveyardAbility` | `(Player, int graveyardCardIndex)` | Activate first graveyard ability on a card in graveyard |
| `activateGraveyardAbility` | `(Player, int graveyardCardIndex, int abilityIndex)` | Activate Nth graveyard ability on a card in graveyard |
| `activateAbilityOfPermanent` | `(Player, Permanent source, int abilityIndex, Integer xValue, UUID targetId)` | Activate by source permanent instead of index — use for "any player may activate" abilities on another player's permanent (Flailing Soldier), where the index is ambiguous |
| `sacrificePermanent` | `(Player, int permIdx, UUID targetId)` | Sacrifice a permanent (e.g. for Siege-Gang) |

### Player input handlers

| Method | Signature | Use when |
|--------|-----------|----------|
| `handlePermanentChosen` | `(Player, UUID)` | Game awaits permanent selection (sacrifice, etc.) |
| `handleMultiplePermanentsChosen` | `(Player, List<UUID>)` | Game awaits multiple permanent selections |
| `handleMultipleGraveyardCardsChosen` | `(Player, List<UUID>)` | Game awaits graveyard card selections |
| `handleCardChosen` | `(Player, int cardIndex)` | Game awaits hand card selection |
| `handleGraveyardCardChosen` | `(Player, int cardIndex)` | Game awaits graveyard card by index |
| `handleListChoice` | `(Player, String colorName)` | Game awaits color choice (e.g. "White") |
| `handleMayAbilityChosen` | `(Player, boolean)` | Game awaits may-ability yes/no |
| `handleCombatDamageAssigned` | `(Player, int attackerIdx, Map<UUID, Integer>)` | Assign combat damage to blockers |

### Game control

| Method | Signature | Use when |
|--------|-----------|----------|
| `forceActivePlayer` | `(Player)` | Set active player for deterministic tests |
| `forceStep` | `(TurnStep)` | Jump to a specific turn step |
| `clearPriorityPassed` | `()` | Reset priority state |
| `passPriority` | `(Player)` | Single player passes priority |
| `passBothPriorities` | `()` | Both players pass (resolves top of stack) |
| `getPermanentId` | `(Player, String cardName) → UUID` | Look up permanent UUID by card name |

### Assertions

| Method | Signature | Checks |
|--------|-----------|--------|
| `assertLife` | `(Player, int)` | Life total equals expected |
| `assertOnBattlefield` | `(Player, String cardName)` | Card is on battlefield |
| `assertNotOnBattlefield` | `(Player, String cardName)` | Card is NOT on battlefield |
| `assertInGraveyard` | `(Player, String cardName)` | Card is in graveyard |
| `assertNotInGraveyard` | `(Player, String cardName)` | Card is NOT in graveyard |
| `assertInHand` | `(Player, String cardName)` | Card is in hand |
| `assertNotInHand` | `(Player, String cardName)` | Card is NOT in hand |

Use these instead of asserting on the zone list by hand. They are exactly the raw
form, so the failure message is identical:

```java
harness.assertInGraveyard(player2, "Grizzly Bears");                     // do this
assertThat(gd.playerGraveyards.get(player2.getId()))                     // not this
        .anyMatch(c -> c.getName().equals("Grizzly Bears"));
```

Reach for a raw `assertThat` on the zone only when the helpers genuinely do not
cover the check — matching a specific card instance by id, `hasSize`, `isEmpty`,
or `contains(someCard)`.

Note also that `gd` is already an inherited field: a local
`GameData gd = harness.getGameData();` is a shadow of it, not a different game.

### Getters

| Getter | Returns | Use when |
|--------|---------|----------|
| `getGameData()` | `GameData` | Direct access to game state for custom assertions |
| `getPlayer1()` / `getPlayer2()` | `Player` | Get player references |
| `getConn1()` / `getConn2()` | `FakeConnection` | Inspect sent WebSocket messages |
| `getGameService()` | `GameService` | Call game engine methods directly |
| `getGameRegistry()` | `GameRegistry` | Access game registry |
| `getGameQueryService()` | `GameQueryService` | Query game state (static bonuses, etc.) |
| `getMessageHandler()` | `MessageHandler` | For AI/message handler tests |
| `getSessionManager()` | `WebSocketSessionManager` | Access session management |

## Recipe: aura with static effect

```java
// Setup: attach aura directly (skip casting)
Permanent bearsPerm = addCreatureReady(player1, new GrizzlyBears());

Permanent auraPerm = new Permanent(new YourAura());
auraPerm.setAttachedTo(bearsPerm.getId());
gd.playerBattlefields.get(player1.getId()).add(auraPerm);

// Assert static effect (e.g. P/T boost via GameQueryService)
assertThat(gqs.getEffectivePower(gd, bearsPerm)).isEqualTo(EXPECTED);

// Remove aura and verify effect is gone
gd.playerBattlefields.get(player1.getId()).remove(auraPerm);
assertThat(gqs.getEffectivePower(gd, bearsPerm)).isEqualTo(BASE);
```

## Recipe: aura's own activated ability (not granted)

The ability is on the aura permanent itself. `permanentIndex` points to the **aura**, not the enchanted creature.

```java
// Setup
Permanent bearsPerm = addCreatureReady(player1, new GrizzlyBears()); // index 0
Permanent auraPerm = new Permanent(new YourAura());
auraPerm.setAttachedTo(bearsPerm.getId());
gd.playerBattlefields.get(player1.getId()).add(auraPerm);           // index 1

harness.addMana(player1, ManaColor.COLORLESS, 1); // ability cost

// Activate on the AURA (index 1), no target needed
harness.activateAbility(player1, 1, null, null);
harness.passBothPriorities();

// Assert effect on enchanted creature
assertThat(bearsPerm.isTapped()).isTrue();
```

## Recipe: aura grants activated ability to creature

The creature gets the ability. `permanentIndex` points to the **creature**, not the aura.

```java
// Setup
Permanent bearsPerm = addCreatureReady(player1, new GrizzlyBears()); // index 0
Permanent auraPerm = new Permanent(new YourAura());
auraPerm.setAttachedTo(bearsPerm.getId());
gd.playerBattlefields.get(player1.getId()).add(auraPerm);           // index 1

// Activate on the CREATURE (index 0), with target
harness.activateAbility(player1, 0, null, targetId);
harness.passBothPriorities();
```

## Recipe: cast aura targeting a creature

```java
Permanent bearsPerm = addCreatureReady(player1, new GrizzlyBears());
harness.setHand(player1, List.of(new YourAura()));
harness.addMana(player1, ManaColor.WHITE, TOTAL_CMC);

gs.playCard(gd, player1, 0, 0, bearsPerm.getId(), null);
harness.passBothPriorities();

// Verify attached
assertThat(gd.playerBattlefields.get(player1.getId()))
        .anyMatch(p -> p.getCard().getName().equals("Your Aura")
                && p.isAttached()
                && p.getAttachedTo().equals(bearsPerm.getId()));
```

## Recipe: aura with upkeep MayEffect trigger + library manipulation

For auras like Call to the Kindred that have an upkeep "you may" trigger leading to a library search/choice interaction. This combines several patterns: aura setup, upkeep advancement, MayEffect handling, and library search interaction.

### Helper: set up aura attached to creature

```java
private void setupAuraOnCreature() {
    Permanent creature = addCreatureReady(player1, new GrizzlyBears());

    Permanent auraPerm = new Permanent(new YourAura());
    auraPerm.setAttachedTo(creature.getId());
    gd.playerBattlefields.get(player1.getId()).add(auraPerm);
}

private void setupLibraryTopCards(List<Card> cards) {
    List<Card> deck = gd.playerDecks.get(player1.getId());
    deck.clear();
    deck.addAll(cards);
}
```

`advanceToUpkeep(activePlayer)` is inherited from `BaseCardTest` — do not redeclare it.

### Test: upkeep prompts may ability

```java
@Test
void upkeepPromptsMayAbility() {
    setupAuraOnCreature();
    setupLibraryTopCards(List.of(new GrizzlyBears(), new LlanowarElves(), new Shock(), new Plains(), new Plains()));

    advanceToUpkeep(player1);
    harness.passBothPriorities(); // resolve MayEffect from stack

    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    assertThat(gd.interaction.awaitingMayAbilityPlayerId()).isEqualTo(player1.getId());
}
```

### Test: declining does nothing

```java
@Test
void decliningDoesNothing() {
    setupAuraOnCreature();
    Card topCard = new GrizzlyBears();
    setupLibraryTopCards(List.of(topCard, new LlanowarElves(), new Shock(), new Plains(), new Plains()));

    advanceToUpkeep(player1);
    harness.passBothPriorities();
    harness.handleMayAbilityChosen(player1, false);

    assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
}
```

### Test: accepting offers matching cards for library search

```java
@Test
void acceptingOffersMatchingCards() {
    setupAuraOnCreature();
    setupLibraryTopCards(List.of(new GrizzlyBears(), new LlanowarElves(), new Shock(), new Plains(), new Plains()));

    advanceToUpkeep(player1);
    harness.passBothPriorities();
    harness.handleMayAbilityChosen(player1, true);

    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
    assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isTrue();
    // Assert only expected cards are offered
    assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(EXPECTED_COUNT);
}
```

### Test: choosing a card puts it onto the battlefield, then reorders rest

```java
@Test
void choosingPutsOnBattlefieldThenReorders() {
    setupAuraOnCreature();
    setupLibraryTopCards(List.of(new GrizzlyBears(), new LlanowarElves(), new Shock(), new Plains(), new Plains()));

    advanceToUpkeep(player1);
    harness.passBothPriorities();
    harness.handleMayAbilityChosen(player1, true);

    // Choose first matching card
    harness.getGameService().handleLibraryCardChosen(gd, player1, 0);

    // Verify card on battlefield
    assertThat(gd.playerBattlefields.get(player1.getId()))
            .anyMatch(p -> p.getCard().getName().equals("Expected Card Name"));

    // Remaining cards in reorder phase
    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
    assertThat(gd.interaction.libraryView().reorderCards()).hasSize(REMAINING_COUNT);
}
```

### Test: declining to choose (index -1) reorders all

```java
@Test
void decliningToChooseReordersAll() {
    setupAuraOnCreature();
    setupLibraryTopCards(List.of(new GrizzlyBears(), new LlanowarElves(), new Shock(), new Plains(), new Plains()));

    advanceToUpkeep(player1);
    harness.passBothPriorities();
    harness.handleMayAbilityChosen(player1, true);

    int battlefieldBefore = gd.playerBattlefields.get(player1.getId()).size();
    harness.getGameService().handleLibraryCardChosen(gd, player1, -1);

    assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(battlefieldBefore);
    assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
}
```

Reference: `CallToTheKindredTest.java` — full working example.

## Recipe: transform DFC

### Helper: add artifact (or enchantment) ready on battlefield

```java
private Permanent addArtifactReady(Player player) {
    return addCreatureReady(player, new FrontFaceCard());
}
```

### Helper: add already-transformed permanent

```java
private Permanent addTransformedPermanent(Player player) {
    FrontFaceCard card = new FrontFaceCard();
    Permanent perm = addCreatureReady(player, card);
    perm.setCard(card.getBackFaceCard());
    perm.setTransformed(true);
    return perm;
}
```

### Test: card structure (front + back face)

```java
@Test
void frontFaceStructure() {
    FrontFaceCard card = new FrontFaceCard();
    assertThat(card.getBackFaceCard()).isNotNull();
    assertThat(card.getBackFaceClassName()).isEqualTo("BackFaceCard");
    // assert activated abilities, effects, etc.
}

@Test
void backFaceStructure() {
    FrontFaceCard card = new FrontFaceCard();
    BackFaceCard backFace = (BackFaceCard) card.getBackFaceCard();
    // assert back face abilities, effects, etc.
}
```

### Test: activated ability transforms at threshold

```java
@Test
void transformsWhenConditionMet() {
    Permanent perm = addArtifactReady(player1);
    harness.setLife(player1, 29); // will be 30 after gaining 1

    harness.activateAbility(player1, 0, null, null);
    harness.passBothPriorities();

    assertThat(perm.isTransformed()).isTrue();
    assertThat(perm.getCard().getName()).isEqualTo("Back Face Name");
}

@Test
void doesNotTransformWhenConditionNotMet() {
    Permanent perm = addArtifactReady(player1);
    harness.setLife(player1, 28); // will be 29, below threshold

    harness.activateAbility(player1, 0, null, null);
    harness.passBothPriorities();

    assertThat(perm.isTransformed()).isFalse();
}
```

### Test: upkeep may-transform (e.g. Arguel's Blood Fast pattern)

```java
@Test
void transformsWhenAcceptingMayAtUpkeep() {
    Permanent perm = addArtifactReady(player1);
    harness.setLife(player1, 5); // meets threshold

    harness.forceActivePlayer(player1);
    harness.forceStep(TurnStep.UNTAP);
    harness.clearPriorityPassed();
    harness.passBothPriorities(); // advance to upkeep, trigger goes on stack
    harness.passBothPriorities(); // resolve triggered ability — queues may prompt
    harness.handleMayAbilityChosen(player1, true);

    assertThat(perm.isTransformed()).isTrue();
}
```

### Test: back face activated ability

```java
@Test
void backFaceAbilityWorks() {
    Permanent perm = addTransformedPermanent(player1);
    harness.setLife(player2, 20);

    int permIdx = battlefieldIndex(perm);
    harness.activateAbility(player1, permIdx, null, player2.getId());
    harness.passBothPriorities();

    assertThat(gd.getLife(player2.getId())).isEqualTo(15); // adjust for effect
}
```

Reference: `ChaliceOfLifeTest.java`, `ArguelsBloodFastTest.java`, `TreasureMapTest.java`

## Recipe: end-to-end scenario in the browser

A scenario in `magical-vibes-e2e` plays through the real client and server: two browsers against the real application. Write one
for a path through the client (a kind of prompt, a zone to cast from), never for what a card does. Extend `E2eTest`:

```java
@Test
@DisplayName("A targeted burn spell cast from hand kills the creature clicked")
void targetedSpell() {
    scenario.hand(alice, new Shock());                 // hands and battlefields are empty, libraries hold 20 Plains
    scenario.battlefield(alice, new Mountain());       // not summoning sick
    scenario.battlefield(bob, new GrizzlyBears());
    scenario.start(alice, TurnStep.PRECOMBAT_MAIN);    // both log in; from here on use only the pages

    alicePage.cast("Shock");
    alicePage.choosePermanent(bob, "Grizzly Bears");
    alicePage.tapForMana("Mountain", 1);
    alicePage.pay();
    alicePage.pass();
    bobPage.pass();

    alicePage.expectInGraveyard(bob, "Grizzly Bears");
}
```

- Selectors and waiting belong in `PlayerPage`, never a sleep. An action there first waits until the page *offers* it (`.playable`,
  `.choosable-permanent`, `.can-attack`): a click before that does nothing, and the scenario fails somewhere later. It returns only when the
  page shows what came of it, so the next click can't hit a button of the old state. Add `data-testid`s for what has none.
- Both players stop in both main phases, and wherever something is on the stack: resolving it, or leaving the step, takes both to pass.
- Start in a main phase and pass into combat; `Scenario.start` refuses the steps in which the engine asks something as they begin.
- Visual effects are skipped, as they take seconds and the page shows the new board only after them. A class about them overrides
  `playsEffects()`.
- Every scenario also fails on an error in a page's console, an error message from the server, an `ERROR` in its log and a request to a
  host `BrowserSession` has no answer for.
- Run a class by its full name: `scripts/run-card-test.sh com.github.laxika.magicalvibes.e2e.CastingScenarios`. All of them:
  `./gradlew :magical-vibes-e2e:e2eTest`. The first run downloads the browser and builds the client. `gradlew test` only compiles them.
- A failed scenario leaves `magical-vibes-e2e/build/e2e-failures/<Class>.<method>/` with `server.log` and a trace of each player. Open one with
  `npx playwright show-trace <file>` in `magical-vibes-frontend`: it shows the page before and after each action.

## Reference tests

- `magical-vibes-card-test/o/src/test/java/com/github/laxika/magicalvibes/cards/o/OrcishArtilleryTest.java`
- `magical-vibes-card-test/s/src/test/java/com/github/laxika/magicalvibes/cards/s/ShockTest.java`
- `magical-vibes-card-test/a/src/test/java/com/github/laxika/magicalvibes/cards/a/ArcaneTeachingsTest.java` — aura granting activated ability to creature
- `magical-vibes-card-test/b/src/test/java/com/github/laxika/magicalvibes/cards/b/BurdenOfGuiltTest.java` — aura with own activated ability
- `magical-vibes-card-test/c/src/test/java/com/github/laxika/magicalvibes/cards/c/CondemnTest.java`
- `magical-vibes-card-test/t/src/test/java/com/github/laxika/magicalvibes/cards/t/TwincastTest.java`
- `magical-vibes-card-test/s/src/test/java/com/github/laxika/magicalvibes/cards/s/SiegeGangCommanderTest.java`
- `magical-vibes-card-test/b/src/test/java/com/github/laxika/magicalvibes/cards/b/BogardanFirefiendTest.java` — dies → targeted creature trigger
- `magical-vibes-card-test/p/src/test/java/com/github/laxika/magicalvibes/cards/p/PerilousMyrTest.java` — dies → any-target trigger (creature or player)
- `magical-vibes-card-test/f/src/test/java/com/github/laxika/magicalvibes/cards/f/FesteringGoblinTest.java` — dies → targeted creature trigger (-1/-1)
- `magical-vibes-card-test/b/src/test/java/com/github/laxika/magicalvibes/cards/b/BurningOilTest.java` — flashback instant targeting attacking/blocking creatures
- `magical-vibes-card-test/c/src/test/java/com/github/laxika/magicalvibes/cards/c/CallToTheKindredTest.java` — aura with upkeep MayEffect + library creature-sharing-type search

