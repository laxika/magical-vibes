# Target Predicate Migration Plan

Working document for replacing `TargetCategory` (14 constants in
`magical-vibes-domain/.../model/effect/TargetCategory.java`) with a composable `TargetPredicate`
sum type layered over the predicate hierarchies that already exist in
`magical-vibes-domain/.../model/filter/`.

`TargetCategory` and the predicate system are **not** duplicates today — the category picks the
candidate *domain* (battlefield / players / stack / graveyard / exile) and the predicate filters
*within* one domain. But the domain axis is currently expressed as a flat enum that gets squeezed
through two booleans (`includesPermanents()` / `includesPlayers()`), which loses information, and
three of its constants duplicate an enum (`GraveyardSearchScope`) that already exists. This plan
keeps the domain axis but makes it a composable value instead of an enum.

---

## How to run this plan

Steps are executed **one at a time, each in a fresh context**. The context is cleared between
steps, so every step must be self-contained: this file is the only state that carries across.

**Protocol for each step:**

1. Read this file and the step's entry below.
2. **Verify the premise yourself before editing.** The audit behind this plan was thorough but is
   not a substitute for looking. If a premise no longer holds, say so and stop rather than forcing
   the change.
3. Read `agent-docs/ARCHITECTURE.md` before any change beyond a card class + its test
   (per `AGENTS.md`) — card freezing, CR 613 layers, thread safety, Jackson 3 imports,
   view immutability.
4. **Behavior must stay identical** unless the step explicitly says otherwise. Where a step notes
   a behavior change or a latent bug, make the change deliberately and cover it with a test.
5. Verify every Comprehensive Rules number with the `rules` MCP `get_rule` tool before writing it
   anywhere.
6. Update the relevant `agent-docs/` files — `EFFECTS_INDEX.md` (the category table at lines
   ~115-133 is the canonical spec and **must** be rewritten), `PREDICATES_REFERENCE.md`,
   `TRIGGERED_ABILITY_TARGETS.md`, `CARD_IMPLEMENTATION_PLAYBOOK.md`, `architecture/casting-stack.md`.
7. Add or update tests. **Never run the full test suite** — run only the affected test classes
   with `--tests` filters.
8. Mark the step `DONE` in the Step Index, with a one-line note if anything deviated.
9. **Finish by printing the prompt for the next step** (template at the bottom).
10. **Do not commit.** Commits happen only when explicitly asked.

---

## Why this is worth doing

Four concrete defects in the current design, in descending order of confidence:

**1. `AnyTargetPredicateTargetFilter` requires writing one restriction twice.**

```java
public record AnyTargetPredicateTargetFilter(PermanentPredicate permanentPredicate,
                                             PlayerPredicate playerPredicate,
                                             String errorMessage) implements TargetFilter {}
```

The two predicates are supposed to express the same restriction over two different kinds, and
nothing checks that they agree. This is the clearest symptom that the type system is missing a
cross-kind disjunction.

**2. `ANY_TARGET` is inferred, not declared.** `ValidTargetService:531-545` never compares against
`TargetCategory.ANY_TARGET`. It reconstructs it:

```java
boolean allAnyTarget = !permanentEffects.isEmpty()
        && permanentEffects.stream().allMatch(e -> e.targetSpec().category().includesPlayers());
if (allAnyTarget) {
    if (!gameQueryService.isCreature(gameData, perm) && !isPlaneswalker(perm)) return false;
}
```

`PLAYER_OR_PERMANENT` is `(includesPermanents=true, includesPlayers=true)`, so it satisfies
`allAnyTarget` and receives the creature/planeswalker narrowing even though it means "a player or
*any* permanent". The two categories are semantically distinct and the enumerator cannot tell them
apart.

> **REFUTED by Step 2, then FIXED by Step 2b — read those two outcome sections instead of this
> paragraph.** The claim below (two producers; `ClashEffect` reaching `PLAYER_OR_PERMANENT` for Fire
> Juggler; `CreatureModTargetValidators` covering `DistributeCountersAmongTargetsEffect`) is wrong on
> every particular, and the direction of the defect is inverted: `PLAYER_OR_PERMANENT` was an
> *unchecked escape hatch*, and the `allAnyTarget` inference was the only thing narrowing eight real
> cards. Step 2b made those effects declare honestly and deleted the inference. Original text, kept
> for the record:
>
> ~~Both producers of `PLAYER_OR_PERMANENT` were checked. `DistributeCountersAmongTargetsEffect`
> selects it deliberately as a documented null-tolerance escape hatch (its own comment says
> "PLAYER_OR_PERMANENT is a no-op in the spec interpreter"), and creature-only legality is enforced
> downstream by `CreatureModTargetValidators` plus the cast-time assignment loop in
> `SpellCastingService`. `ClashEffect` only computes `PLAYER_OR_PERMANENT` when its child effects
> target both kinds — e.g. Fire Juggler ("creature or player"), where narrowing to
> creature/planeswalker is correct.~~

**3. `MayAbilityHandlerService` open-codes the category switch and gets it wrong.** Duplicated
verbatim at lines 367-399 **and** 776-805:

```java
matches = switch (permanentTargetCategory) {
    case CREATURE -> gameQueryService.isCreature(gameData, p);
    case CREATURE_OR_PLANESWALKER, ANY_TARGET -> ...;
    case PLAYER_OR_PERMANENT, PERMANENT -> true;
    default -> false;
};
```

`LAND` and `PLAYER_OR_PLANESWALKER` fall into `default -> false`, so a may-ability with a bare
`LAND` spec and no target filter finds zero legal permanents — while `TargetValidationService`
would accept the same target. The `default` arm defeats the sealed-switch exhaustiveness that
protects the rest of the codebase.

> **CONFIRMED and fixed by Step 3** — see "Step 3 outcome". Boggart Shenanigans (LRW 155) was a live
> victim: its `PLAYER_OR_PLANESWALKER` may-trigger never offered a planeswalker.

**4. "Any target" omits battles.** CR 115.4 (verified): *"These targets may be creatures, players,
planeswalkers, or battles."* `CardType.BATTLE` exists and is handled in combat code, but
`grep Battle` over `model/filter/` returns zero hits — there is no battle predicate, and
`ANY_TARGET` resolves to creature/planeswalker/player in all three enumeration paths. Under the new
design this is a one-line fix in a single factory instead of an edit to every path that
special-cases `ANY_TARGET`.

### What is NOT a blocker

The `TargetSpec` javadoc warns that predicates sit inside Jackson-serialized effect records, so the
hierarchy cannot change shape:

> *"Effects are Jackson-serialized by their record components, so adding a component would change
> the wire format and `equals()`."*

**This is stale.** Nothing deserializes effects. `ObjectMapper`/`readValue` appear only in
`JacksonConfig`, `FakeConnection` (test fixture), `CardBrowserService`, and `DeckService`, none of
which touch `CardEffect`. `magical-vibes-networking` has zero references to `TargetCategory`,
`TargetFilter`, or `PermanentPredicate` — the client receives resolved UUID lists
(`ValidTargetsResponse`) and derived booleans (`CardView.needsTarget`), never the targeting model.
No effect record carries `@JsonTypeInfo`/`@JsonSubTypes`, so polymorphic round-tripping is not
possible today regardless. Correct the javadoc in Step 1; do not let it veto the design.

---

## The design

```java
public sealed interface TargetPredicate {

    /** A battlefield permanent matching {@code inner}. */
    record Permanents(PermanentPredicate inner) implements TargetPredicate {}

    /** A player matching {@code inner}. */
    record Players(PlayerPredicate inner) implements TargetPredicate {}

    /** A card in a graveyard within {@code scope} matching {@code inner}. */
    record GraveyardCards(CardPredicate inner, GraveyardSearchScope scope) implements TargetPredicate {}

    /** A card in exile matching {@code inner}. */
    record ExiledCards(CardPredicate inner) implements TargetPredicate {}

    /** A spell or ability on the stack matching {@code inner}. */
    record Spells(StackEntryPredicate inner) implements TargetPredicate {}

    /** Disjunction across kinds — the ONLY cross-kind combinator. See the algebra rules. */
    record AnyOf(List<TargetPredicate> options) implements TargetPredicate {}
}
```

### Algebra rules — the part to get right

This is where a naive unified predicate hierarchy goes wrong, so the constraints are structural,
not documentary.

1. **Only `AnyOf` crosses kinds. There is no `AllOf` and no `Not` at the `TargetPredicate` level.**
   Conjunction and negation are only sound *within* a kind, where the existing
   `PermanentAllOfPredicate` / `PermanentNotPredicate` / `CardNotPredicate` / … already provide
   them. The reason: if a kind-mismatched leaf evaluates to `false`, then `Not(Permanents(isCreature))`
   is `true` for every player, graveyard card and spell — so `Not` stops being
   complement-within-domain and silently produces over-permissive targeting. And `AllOf` spanning
   two kinds is unsatisfiable by construction. Forbidding both at this level removes the hazard
   instead of documenting it.

2. **`AnyOf` holds at most one leaf per kind, enforced in the compact constructor.** Flatten nested
   `AnyOf`s, then reject duplicates. This makes `AnyOf` isomorphic to a `kind -> predicate` map,
   which is precisely what enumeration needs: "what is the permanent restriction? what is the
   player restriction?" — a lookup, not a search. Two leaves of the same kind should be merged by
   the caller into one `PermanentAnyOfPredicate`, which is the sound spelling.

3. **Enumeration reads the top-level leaves to decide which collections to iterate.** No scan of
   the whole game universe; `ValidTargetService` keeps bucketing into `validPermanentIds` /
   `validPlayerIds` / `validGraveyardCardIds` exactly as it does now.

4. **The kind leaves are adapters, not rewrites.** Each delegates to the evaluator that already
   owns that hierarchy, so `FilterContext`, the CR 613 static whitelist, and the four existing
   evaluator signatures are untouched. The 132 existing predicate records do not change.

### Category → factory mapping

All 14 constants become factories on a `TargetPredicates` helper. Migration is mechanical.

| Category | Replacement |
|---|---|
| `NONE` | `null` spec / `TargetSpec.NONE` (unchanged) |
| `PLAYER` | `players(ANY)` |
| `PERMANENT` | `permanents(TRUE)` |
| `CREATURE` | `permanents(isCreature)` |
| `LAND` | `permanents(isLand)` |
| `CREATURE_OR_PLANESWALKER` | `permanents(anyOf(isCreature, isPlaneswalker))` |
| `PLAYER_OR_PERMANENT` | `anyOf(players(ANY), permanents(TRUE))` |
| `PLAYER_OR_PLANESWALKER` | `anyOf(players(ANY), permanents(isPlaneswalker))` |
| `ANY_TARGET` | `anyOf(players(ANY), permanents(anyOf(isCreature, isPlaneswalker)))` |
| `SPELL_ON_STACK` | `spells(TRUE)` |
| `GRAVEYARD_CARD` | `graveyardCard(OPPONENT_GRAVEYARD)` |
| `ANY_GRAVEYARD_CARD` | `graveyardCard(ALL_GRAVEYARDS)` |
| `CONTROLLERS_GRAVEYARD_CARD` | `graveyardCard(CONTROLLERS_GRAVEYARD)` |
| `EXILE_CARD` | `exiledCards(TRUE)` |

Two wins fall out of the table itself: `ANY_TARGET` and `PLAYER_OR_PERMANENT` become structurally
distinct (defect 2), and the three graveyard constants collapse onto the `GraveyardSearchScope`
enum that `GraveyardCardPredicateTargetFilter` already carries — deleting the hand-copied mapping
in `GraveyardTargetingSupport`, `ValidTargetService`, `AiTargetSelector`, `SpellCastingService`,
`TriggeredAbilityQueueService` and elsewhere. *(Step 5 did this. There were fourteen copies, not
five, and they disagreed with each other — see "Step 5 outcome".)*

`TargetSpec` keeps `harmful`, `selfTargeting`, and `playerTargetCount` unchanged — those are
orthogonal axes, not targeting domains. `harmful` in particular drives the CR 702.16b protection
check (verified: *"A permanent or player with protection can't be targeted by spells with the
stated quality…"*) and must not be folded into the predicate.

---

## Risk hotspots

Read these before touching the corresponding step. Each is a place where widening the targeting
model can silently break rules correctness.

| Hotspot | Why it is dangerous |
|---|---|
| `PredicateEvaluationService.matchesStaticFilter` (line ~926) | A **whitelist** that `throw`s on unsupported predicates, plus a CR 613.6 memo `LayerSystemService.activeL4FilterVerdict` keyed by *filter instance*. Layer 4 is type-changing, so a new leaf reaching this path can recurse through `computeStaticBonus`. New leaves must not widen what reaches it. |
| `TargetLegalityService.matchesStackEntryPredicate` (line ~1918 region) | An `if/instanceof` chain ending in `return false;` — no compile-time exhaustiveness, unlike every other evaluator. Stack predicates are evaluated in **two** services with a deliberate split (`PredicateEvaluationService` returns hard-coded `false` for the targeting-only ones). Do not make this the fallback for the new hierarchy. |
| `EffectResolution.targetsSpellOnStack` | Special-cases four effect classes by `instanceof` (`ChangeColorTextEffect` is left; the colour ones are now `BecomeColorsEffect.orTargetSpell()` and the library tuck `PutTargetPermanentIntoLibraryNFromTopEffect.orTargetSpell()`, honest `anyOf`s) because they target a spell *or* a permanent. These become honest `AnyOf(spells(...), permanents(...))` — but the `instanceof` list must be deleted in the same step, not left as a parallel truth. |
| `PutCountersEffect` | Carries **three** `PermanentPredicate` components with different semantics (`predicate` = resolution-time chooser, `targetPredicate` = target legality with no cast-time gate, `resolutionCondition` = placement gate) and is read through `EffectResolution.targetPredicateOf`. Do not collapse these. |
| Card-level `TargetFilter` vs effect-level `TargetSpec` | Both are enforced, independently. Unifying them is **out of scope** for this plan — it is a second, larger refactor. Keep both paths working. |
| CR 608.2b resolution recheck | Verified: targets are re-checked on resolution using last known information if the source has left its zone. `FilterContext.sourcePermanentSnapshot` exists for exactly this. Any new evaluation path must carry the snapshot through. |
| `TargetSpecRatchetTest` + `scripts/targetspec-audit.py` | Both used to regex for `\bTargetCategory\.(\w+)`. *(Handled: Step 4 taught them `\bTargetPredicates\.\w+\s*\(` and Step 7 dropped the dead arm. They stay in lockstep with each other — change an invariant in one and you must change it in the other.)* |

---

## Step Index

Phase 1 is additive and reversible. Phase 2 changes behavior at two known points. Phase 3 is
mechanical high-churn. Phase 4 is deletion.

| # | Step | Risk | Status |
|---|---|---|---|
| 1 | Introduce `TargetPredicate` + `TargetPredicates` factories + adapter evaluator. `TargetSpec` gains a derived `targetPredicate()` computed from the existing `category`+`predicate`; **no call site changes**. Fix the stale Jackson javadoc. Add the equivalence harness: for each of the 14 factories, assert it accepts/rejects exactly the candidate set the category does. | LOW | **DONE** — see "Step 1 outcome" below. Two deliberate divergences found and pinned; `StackEntryTruePredicate` added. |
| 2 | Move `TargetValidationService.validateSpec` and `ValidTargetService` enumeration onto `targetPredicate()`. Delete the inferred `allAnyTarget` block. **Confirm or refute defect 2** against Fire Juggler, Spoils of War, Blessings of Nature, Contagion before claiming a fix; record the finding here. **Also decide the two Step 1 divergences** (LAND / planeswalker layer-awareness) — they land the moment the interpreter moves. | MED | **DONE** — see "Step 2 outcome". Both divergences adopted. **Defect 2 refuted as written**: the `allAnyTarget` block was NOT deleted, and a new Step 2b owns that. |
| 2b | **Delete the `allAnyTarget` inference for real.** Blocked on making eight cards' effects declare honestly instead of using `PLAYER_OR_PERMANENT` as an unchecked escape hatch — see "Step 2 outcome" for the list, the two tiers, and the two mechanisms that must be replaced first (null-target tolerance, and the fact that validators are skipped for multi-target positions). Also covers the ability twin of the same inference (`ValidTargetService.isAnyTargetAbility`, read by `TargetLegalityService.validateMultiTargetAbility:391`), which must change in the same step or enumeration and cast-time validation will disagree. | HIGH | **DONE** — see "Step 2b outcome". Inference and its ability twin deleted; null tolerance now comes from `EffectResolution.distributesAmountsAmongTargets`, not from the target count. |
| 3 | Route `MayAbilityHandlerService` through the shared evaluator; delete both copies of the open-coded switch (defect 3). Add a regression test for a `LAND`-spec may-ability. | MED | **DONE** — see "Step 3 outcome". Defect 3 confirmed verbatim; both copies collapsed into one helper. No implemented card has a `LAND` may-ability, so that regression is a service test; `PLAYER_OR_PLANESWALKER` had a real card (Boggart Shenanigans) and got a card test. |
| 4 | Migrate the ~400 effect records' `targetSpec()` to the factories. Mechanical and scriptable; the Step 1 equivalence harness is the safety net. Batch by category, smallest first (`EXILE_CARD` 2, `CONTROLLERS_GRAVEYARD_CARD` 2, `LAND` 4, `PLAYER_OR_PLANESWALKER` 4 … `PLAYER` 155 last). | MED | **DONE** — see "Step 4 outcome". Batching was unnecessary (one scripted sweep, no import churn); `TargetSpec` now *stores* the declared target and `category()` became a bridge. |
| 5 | Collapse the three graveyard categories onto `GraveyardCards.scope`; delete the five hand-copied scope mappings. | LOW | **DONE** — see "Step 5 outcome". Not LOW and not five: there were **fourteen** copies and they disagreed, so six effects were declaring a scope they did not mean. Six rules-visible fixes. |
| 6 | Migrate the derived-boolean readers (`includesPermanents` / `includesPlayers` / `isGraveyard`) in the trigger target code, `StepTriggerService`, AI, and `EffectResolution.collectTargetTypes`. ~30 call sites across engine + AI. | MED | **DONE** — see "Step 6 outcome". 152 call sites, not ~30, across 31 files; `TargetSpec.admits` was changed to read `declaredTarget()` so it stops allocating. |
| 7 | Delete `TargetCategory`; update `TargetSpecRatchetTest`, `scripts/targetspec-audit.py`, and the `EFFECTS_INDEX.md` category table. | LOW | **DONE** — see "Step 7 outcome". Genuinely LOW; the two `== ANY_TARGET` readers became `TargetSpec.declares(...)`, a new identity reader added for exactly that purpose. |
| 8 | **Optional, separate decision.** Add `PermanentIsBattlePredicate` and include battles in the `ANY_TARGET` factory per CR 115.4 (defect 4). Needs a rules review of the battle-damage path first — do not bundle into Step 7. | MED | **DONE** — see "Step 8 outcome". Battles are targetable. One site the review and 8a/8b both missed (`SoulBurnEffectHandler`) was found by asking which *resolution* paths read a permanent's type after any-target damage, and fixed here. |
| 8a | **Prerequisite for Step 8.** Teach the divided-damage and any-target damage paths to treat a battle as a damage recipient (CR 120.3h), and replace the two hand-rolled creature-or-planeswalker enumerations that bypass the declared predicate. See "Step 8 review outcome" for the exact sites. | MED | **DONE** — see "Step 8a outcome". Rows 1-4 fixed. The review under-counted the hand-rolled enumerations: **five more** were found, and Step 8 is still blocked on them plus row 5. |

| 8b | **Second prerequisite for Step 8**, discovered by 8a. Replace the five *remaining* hand-rolled `isCreature \|\| printed PLANESWALKER` any-target enumerations / validations — three in `TriggeredAbilityQueueService`, one in `SpellCastingService`, one in `DamageTargetValidators` — with an evaluation of the declared target, exactly as 8a did for the two it was given. Same shape, same risk, same class of live layer-4 fix. Exact sites and line numbers in "Step 8a outcome". | MED | **DONE** — see "Step 8b outcome". All five sites held; four were live layer-4 fixes, the fifth turned out to be dead code the spec interpreter already subsumed. |

Steps 1-3 are independently valuable and can be shipped without 4-8. If the plan is abandoned
after Step 3, the codebase is strictly better than it is today and `TargetCategory` still exists.

---

## Step 1 outcome

What landed: `TargetPredicate` + `TargetPredicates` (domain, `model/effect/`),
`TargetPredicateEvaluationService` (engine, `service/target/`), a derived `TargetSpec.targetPredicate()`,
the corrected `TargetSpec` javadoc, and `TargetPredicateEquivalenceTest`
(`magical-vibes-application/.../service/target/`). No call site reads the new type yet.

**Every premise in this document was re-verified and held**, including the two hand-copied graveyard
scope mappings and `MayAbilityHandlerService`'s duplicated `default -> false` switch.

Three things a later step needs to know:

**1. Two deliberate divergences, both in the rules-correct direction.** They are pinned by their own
tests in `TargetPredicateEquivalenceTest` (named `KNOWN DIVERGENCE: …`) rather than hidden inside the
sweep, and they take effect the moment **Step 2** moves `validateSpec` onto `targetPredicate()`:

| Category | Today | Under the predicate |
|---|---|---|
| `LAND` | `target.getCard().hasType(LAND)` — the *printed* type | `gameQueryService.isLand` — layer-aware |
| `ANY_TARGET` / `CREATURE_OR_PLANESWALKER` | `target.getCard().hasType(PLANESWALKER)` — printed | `gameQueryService.isPlaneswalker` — layer-aware |

Only a type-**replacing** effect (Imprisoned in the Moon; `StaticBonus.cardTypeOverriding`) can tell
them apart — an *animated* land is a land under both, which is why the harness's animated-land case
stays an equality assertion. Both new answers are correct per CR 613.1d (verified: "Layer 4:
Type-changing effects are applied"): a creature turned into a land *is* a legal "target land", and a
planeswalker that stopped being one is *not* a legal "any target" (CR 115.4, verified). `CREATURE`
does **not** diverge — both halves already went through `gameQueryService.isCreature`. Step 2 should
adopt both and cover them with a card-level test, not paper over them.

**2. `StackEntryTruePredicate` is new.** `SPELL_ON_STACK` maps to `spells(TRUE)` and no true-predicate
existed for the stack hierarchy, unlike `PermanentTruePredicate` / `CardTruePredicate`. Added to the
sealed `permits`, to `PredicateEvaluationService.matchesStackEntryPredicate` (exhaustive switch,
`-> true`) and to `TargetLegalityService.matchesStackEntryPredicate` (the `if/instanceof` chain,
early `return true`). It is deliberately NOT admitted by `predicateAdmitsAbilityTarget`: "a spell on
the stack" does not include abilities. The alternative — a nullable inner predicate — was rejected
because `null` already means "matches nothing" for permanents and "matches everything" for cards.

**3. `TargetSpecRatchetTest` invariant 1 forbids a method named `targetPredicate` under
`model/effect/` — but only with return type `boolean|int|PermanentPredicate`.** `TargetSpec`'s new
`public TargetPredicate targetPredicate()` does not match and the guard still passes. Step 7 must
keep that in mind when it rewrites the ratchet: the deleted legacy `CardEffect.targetPredicate()`
returned `PermanentPredicate`, and the name is now legitimately in use for something else.

Also worth carrying forward: `TargetLegalityService.matchesPlayerPredicate` was made public (it is
the null-controller-safe copy; `ValidTargetService` still has a private duplicate that NPEs on a null
controller — Step 6 territory). And the zone-wide `canGraveyardCardsBeTargeted` gate (Ground Seal) is
*not* part of the predicate and must stay in `validateSpec`.

---

## Step 2 outcome

What landed: `TargetValidationService.validateSpec` is now one predicate interpretation instead of a
14-arm category switch; `ValidTargetService` reads `TargetSpec.admits(Kind)` everywhere it used to
read `includesPermanents()` / `includesPlayers()` / `isGraveyard()`, and its "any target" narrowing
now evaluates `TargetPredicates.anyTarget()` instead of an open-coded `isCreature || printed
PLANESWALKER`. Two small additions carry it: `TargetPredicate.permanentRestriction()` and
`TargetSpec.admits(Kind)`.

**Both Step 1 divergences adopted, in the layer-aware direction.** `validateSpec` no longer reads a
printed type line anywhere: "target land" accepts a permanent a type-*replacing* effect turned into
a land, and "any target" rejects a planeswalker that stopped being one (CR 613.1d and CR 115.4, both
verified). Covered behaviourally by `ImprisonedInTheMoonTest` (Field of Ruin destroys a moon'd
creature; Lightning Bolt can no longer be pointed at a moon'd Jace) and pinned in
`TargetPredicateEquivalenceTest`, whose two `KNOWN DIVERGENCE` tests are now equality tests.

Error messages are generated from the predicate rather than hard-coded per category. A conjunction
blames the first component that actually failed, so "target artifact creature" still reports "Target
must be a creature" for a land and keeps the generic wording for the artifact half. One wording
changed: `PLAYER_OR_PLANESWALKER` now reads "a planeswalker or player" (player last, matching
`ANY_TARGET`); no test asserted it.

### Defect 2 is refuted as written — the `allAnyTarget` block stays for now

The premise in "Why this is worth doing" is **stale on every particular**:

- It says `PLAYER_OR_PERMANENT` has **two** producers. It has **eighteen** effect records.
- It says `ClashEffect` computes it "e.g. Fire Juggler". `ClashEffect` never reaches
  `PLAYER_OR_PERMANENT` for any implemented card — all twelve filterless clash cards have
  single-category children. And Fire Juggler (MOR 90) is "4 damage to each creature blocking it",
  not an any-target burn spell.
- `DistributeCountersAmongTargetsEffect`'s own comment claims `CreatureModTargetValidators` enforces
  creature-only legality. It does not: that validator registers only `StaticBoostEffect` and
  `AttachedBoostEffect`, and no `@ValidatesTarget` for the distribute effect exists anywhere.

The real shape of the problem is the opposite of the one described. `PLAYER_OR_PERMANENT` is not a
*declaration* that any permanent is legal — it is an **unchecked escape hatch**, chosen precisely
because it is a no-op in the interpreter, and the `allAnyTarget` inference is what silently supplies
the narrowing those effects decline to declare. Deleting it widens targeting on eight real cards:

| Tier | Cards | What breaks |
|---|---|---|
| A | Stomping Slabs, Blessings of Nature, Bounty of the Hunt, Spoils of War | single-target, no validator → **every** permanent (lands, artifacts, enchantments) becomes a legal target |
| B | Arc Trail, Cone of Flame, Fireball, Jaya's Immolating Inferno | filterless multi-target → falls to the `isMultiTarget && !isCreature` branch, so planeswalkers stop being offered for an "any target" spell |

Every other filterless `PLAYER_OR_PERMANENT` card (Rock Slide, Remedy, Aurelia's Fury, Fire Covenant,
Flames of the Firebrand, Hail of Arrows, Infernal Harvest, Jaws of Stone, Meteor Shower, Pyrokinesis,
Pyrotechnics, Fight with Fire) is already covered by `DamageTargetValidators.validateDealDividedDamage`
or `PreventionTargetValidators.validatePreventDividedDamage`, so the inference is dead weight there.

> **Both mechanisms below turned out to be the wrong boundary — Step 2b replaced neither of them.
> Read "Step 2b outcome" for what actually blocked the deletion.** Kept for the record:

**Step 2b must therefore replace two mechanisms before it can delete anything:**

1. **Null-target tolerance.** These effects' per-target amounts ride on
   `StackEntry.damageAssignments`, so the `targetId` validated at cast time is null. Today that is
   bought by picking a category the interpreter no-ops on, which `validateSpec.demandsPermanentTarget`
   reproduces exactly: a predicate that accepts every player *and* every permanent restricts nothing,
   so it demands nothing. An honest `anyTarget()` predicate would demand a target and break the cast
   path. The honest fix is to move "a target is required" off the spec and onto the declared target
   count (`TargetLegalityService.checkAbilityTargeting:475` is the one caller that relies on the spec
   throwing; `checkSpellTargeting` already rejects a null target before the spec is consulted).
2. **Validators are skipped for multi-target positions** (`ValidTargetService.isValidPermanentTarget`
   runs `checkEffectTargets` only when `positionFilter == null && !isMultiTarget`), which is why
   Tier B has no second line of defence. Either give those four cards real
   `AnyTargetPredicateTargetFilter`s (Injury already does) or extend the validator pass to
   multi-target positions.

Until then the inference stays, but it is now honest about what it is: it *recognises* the slot with
the same lossy `admits(PLAYER)` test, and gets the restriction itself from `TargetPredicates.anyTarget()`.
The comment at the call site says so and points here. *(Step 2b has since deleted it.)*

### Two other things a later step needs

- **`TargetValidationService` deliberately does not use `TargetPredicateEvaluationService`.**
  Injecting it closes a Spring constructor cycle (`TargetValidationService` →
  `TargetPredicateEvaluationService` → `TargetLegalityService` → `TargetValidationService`), so it
  reads `permanentRestriction()` and calls `PredicateEvaluationService.matchesPermanentPredicate`
  itself — the same call the adapter makes. `ValidTargetService` does take the adapter; its 5-arg
  constructor is built by hand in `AiTargetSelector` and in `ValidTargetServiceTest`.
- **Mocked-`PredicateEvaluationService` tests now need a real one.** Both
  `TargetValidationServiceSpecTest` and `ValidTargetServiceTest` construct a genuine
  `PredicateEvaluationService` over their mocked `GameQueryService`, because the type restrictions
  the interpreter used to open-code are now real predicate evaluations. Any future test that mocks
  predicate evaluation and expects targeting to work will silently reject every candidate.

---

## Step 2b outcome

The inference is gone, in both its spell form (`ValidTargetService.isValidPermanentTarget`) and its
ability form (`ValidTargetService.isAnyTargetAbility`, deleted, plus its reader
`TargetLegalityService.validateMultiTargetAbility`). What replaced it:

**An unfiltered slot is restricted by what its effects declare.**
`EffectResolution.declaredPermanentRestriction(List<CardEffect>)` conjoins every permanent
restriction the slot's effects carry (skipping the ones that carry none — a bare `PERMANENT` spec
and `PLAYER_OR_PERMANENT` both yield `PermanentTruePredicate`), and
`EffectResolution.allowsPlayerTargets` answers the player half. Four call sites read them:
enumeration for spells and for multi-target abilities, and validation in `validateMultiSpellTargets`
and `validateMultiTargetAbility`. A slot no effect restricts keeps the pre-existing creature-only
default when it is multi-target — that default is a separate legacy heuristic, not the inference,
and Karn's Temporal Sundering's bare "target player" group is its only live user.

**Both premises in the Step 2 outcome were re-verified and both were wrong about the boundary.** The
blockers named there do not describe the code:

1. *"Move 'a target is required' onto the declared target count"* does **not work**. Every
   `ActivatedAbility` convenience and loyalty constructor hard-codes `minTargets = 1`, including for
   abilities that target nothing, so a count-based check would reject every non-targeting activation.
   (`Card` is the opposite: `getMinTargets()` sums the declared groups, so a card with no `target()`
   call is 0/0.) The honest discriminator is a property of the *effect*, not of the count: an effect
   that announces a division (CR 601.2d) keeps its targets in `StackEntry.damageAssignments`, so
   there is no `targetId` to judge. `EffectResolution.needsAmountDistribution` already modelled
   exactly that set; it is now public as `distributesAmountsAmongTargets` and
   `TargetValidationService.demandsPermanentTarget` reads it. The old shape-sniffing arm ("accepts
   every player and every permanent") is kept underneath it, so no existing tolerance was withdrawn.
2. *"Extend the validator pass to multi-target positions"* was **not needed**, and would have been
   wrong — the `@ValidatesTarget` escape hatches are not written for a per-position call. Only the
   declarative spec had to reach those positions.

Also refuted: the spell cast path never reaches `validateSpec` with a null `targetId` at all
(`SpellCastingService:1169` / `:3275` gate on `targetId != null`, and `:1158-1166` already exempts
`needsDamageDistribution` from "Spell requires a target"). The null tolerance only ever mattered on
the activated-ability path — Huatli, Warrior Poet's −X and Samut, the Tested's −2.

### The escape hatch is closed

Five effect records now declare what they target. The audit behind this is exhaustive: these are the
*only* `PLAYER_OR_PERMANENT` producers that ever sit on a slot with no `TargetFilter`; every other
one (fight / attach / move-counter / untap-two-targets families, and `ClashEffect`, which no
implemented card drives to `PLAYER_OR_PERMANENT`) is on a slot whose per-position filters carry the
restriction, so deleting the inference cannot widen them.

| Effect | Now declares |
|---|---|
| `DealDividedDamageEffect` | `ANY_TARGET` when `canTargetPlayers`, else `CREATURE`, narrowed by `targetRestriction` (which stopped being "informational") |
| `DistributeCountersAmongTargetsEffect` | `CREATURE` in both modes |
| `PreventDividedDamageEffect` | `ANY_TARGET` (Remedy's oracle text is "any number of targets") |
| `RevealTopCardsBottomThenDamageIfCopyRevealedEffect` | `ANY_TARGET` |
| `DealDamageEffect.toEachTarget` | `harmful(ANY_TARGET)` — was `benign`, see below |

Behaviour changes, all rules-correct:

| Card(s) | Before | Now |
|---|---|---|
| Arc Trail, Cone of Flame, Fireball, Jaya's Immolating Inferno | enumeration offered a planeswalker but `validateMultiSpellTargets` then threw "is not a creature" | a planeswalker is legal (CR 115.4) |
| Fire Covenant, Infernal Harvest, Pyrokinesis, Blessings of Nature, Bounty of the Hunt, Spoils of War | players and planeswalkers offered for a creatures-only spell | creatures only |
| Hail of Arrows, Rock Slide | any creature/planeswalker + players offered | attacking (resp. attacking-or-blocking non-flying) creatures only |
| Huatli, Warrior Poet −X | every permanent + players offered | creatures only |
| Samut, the Tested −2 | every permanent + players offered | creature/planeswalker + players |
| Chandra, the Firebrand −6 | protection from the source was not checked (`isValidAbilityPermanentTarget` keys that on `harmful`) | protection blocks targeting (CR 702.16b) |

The `benign` → `harmful` flip on `DealDamageEffect.toEachTarget` is in scope because it is the same
defect: an effect that deals damage was declaring the opposite of what it does. On the spell path it
changes nothing (protection is checked structurally there regardless); on the ability path it fixes
Chandra's −6.

Pinned by three card tests confirmed to fail against a restored copy of the old code —
`ArcTrailTest` (a planeswalker is enumerated *and* castable; a land is rejected with the new
predicate-derived message) and `BlessingsOfNatureTest` (enumeration offers creatures only, no
planeswalker, no player) — plus `TargetLegalityServiceTest`, which now also covers the legacy
creature-only default explicitly (a slot whose only effect is `UntapPermanentsEffect(Subjects.allTargets())`).

### Two things a later step should know

- **A multi-target ability's `damageAssignments` are never validated.** `SpellCastingService` has
  ~200 lines validating sums, per-target legality and positivity for spells (`:1764-1957`); the
  ability path threads the map straight from `AbilityActivationService` into the stack entry
  (`ActivatedAbilityExecutionService:1233`) with no checks at all. Huatli's −X and Samut's −2 are
  affected. Out of scope here — it is a cast/activation-parity gap, not a targeting-model one.
- **Karn's Temporal Sundering enumerates permanents for its "target player" group.** Position 0 is a
  bare unfiltered group bound only to `ExtraTurnEffect`, but enumeration passes *all* spell effects
  to the slot check, so `ReturnToHandEffect`'s `PERMANENT` spec keeps permanents in play there and
  the legacy creature-only default narrows them to creatures. The fix is per-position effect scoping
  (`Card.getEffectTargetIndex` already binds effects to groups, and `doesPositionAllowPlayerTargets`
  already uses it for the player half). Deliberately left alone: it is pre-existing and orthogonal.

### Test-harness note (third time this has bitten)

`TargetLegalityServiceTest` mocks `PredicateEvaluationService`, and the unfiltered-slot narrowing is
a real predicate evaluation, so a mocked evaluator silently rejects every candidate. Its `setUp` now
delegates `matchesPermanentPredicate` to a genuine evaluator over the same mocked `GameQueryService`
and answers `isCreature` from the card type; `ValidTargetServiceTest` got the `isCreature` default
too. Any future test that mocks predicate evaluation and expects targeting to work will fail the
same way.

---

## Step 3 outcome

**Defect 3 held exactly as written.** Both switches were still there verbatim (lines 387-394 and
795-802), both with `default -> false` swallowing `LAND` and `PLAYER_OR_PLANESWALKER`, and both
reading the *printed* planeswalker type line.

They are now one private helper, `MayAbilityHandlerService.mayAbilityPermanentTargets`, shared by the
accept path (`handleTargetedMayAbilityAccepted`) and the CR 603.5 resolution-time path
(`handleResolutionTimeTargetSelection`). The service takes `TargetPredicateEvaluationService` as a new
constructor dependency — no cycle risk, since it already depended on `ValidTargetService`, which takes
the same adapter.

**The three-way precedence is unchanged**, and it is worth writing down because it is not what a
reader expects: a card-level `TargetFilter` or an effect-level `PermanentPredicate`
(`EffectResolution.targetPredicateOf`) *replaces* the spec's type restriction rather than stacking
with it. Only when the ability declares neither does the spec restrict anything — and that is the arm
that now evaluates `targetSpec().targetPredicate()` through the shared evaluator. Documented in
`TRIGGERED_ABILITY_TARGETS.md`.

Behaviour changes, both in the rules-correct direction and both pinned by a failing-before test:

| Spec | Before | Now |
|---|---|---|
| `LAND` | no legal permanent at all | layer-aware `isLand` |
| `PLAYER_OR_PLANESWALKER` | no legal permanent at all (players only) | layer-aware `isPlaneswalker` |
| `ANY_TARGET` / `CREATURE_OR_PLANESWALKER` | `isCreature \|\| printed PLANESWALKER` | `isCreature \|\| isPlaneswalker` (CR 613.1d, verified) |

`CREATURE`, `PERMANENT` and `PLAYER_OR_PERMANENT` are unchanged.

**Graceful Antelope is the first implemented card with a `LAND`-spec may-ability** (the four `LAND` producers are
`SequenceEffect.of(DestroyTargetPermanentEffect(), EachPlayerSearchesLibraryEffect.mustSearch(Subjects.eachPlayer(), CardPredicateUtils.basicLand(), Fixed(1), BATTLEFIELD))`, `GrantBasicLandTypeToTargetEffect`,
`TargetLandBecomesBasicLandTypeUntilSourceLeavesEffect`, `DestroyAttachmentsOnTargetCreatureEffect(…, LAND)`,
and Graceful Antelope combines the land spec with a `MayEffect`). The existing
`MayAbilityHandlerServiceTest` (`service/input/`) remains the service-level regression test; it
builds the service by hand over a **real**
`PredicateEvaluationService` + `TargetPredicateEvaluationService` — the Step 2 note applies here too,
a mocked predicate evaluator silently rejects every candidate. `PLAYER_OR_PLANESWALKER` *did* have a
real card: `BoggartShenanigansTest` now covers a planeswalker being offered and losing a loyalty
counter, plus a creature staying illegal. Both new tests were confirmed to fail against a restored
copy of the old switch.

Two things a later step should know:

- **The prompt label is still hard-coded and now visibly wrong for the widened cases.**
  `handleTargetedMayAbilityAccepted` ends with `targetDescription = … else "creature"`, so a `LAND`
  may-ability would prompt "Choose target creature." Step 2 built real predicate-derived wording in
  `TargetValidationService.rejectionMessage`, but it is `private` and reusing it would add a
  `MayAbilityHandlerService → TargetValidationService` edge. Left alone deliberately; it is
  pre-existing (a bare `PERMANENT` spec said "creature" too), not introduced here.
- **`MayAbilityHandlerService` still has legacy category reads** (`includesPermanents()` /
  `includesPlayers()` / `isGraveyard()`): the `isTargeted*Effect` triples at the top of
  `handleMayAbilityChosen` and in `handleResolutionTimeMayChoice`, and the two `canTargetPermanent` /
  `canTargetPlayer` guards around the new helper. Step 6 territory. *(Step 6 migrated all eight onto
  `admits(Kind)`.)* *(The graveyard-scope
  comparisons that were duplicated across `handleGraveyardTargetedMayAbility` and
  `handleResolutionTimeGraveyardTargetSelection` are gone — Step 5 collapsed both loops into one
  `graveyardTargetOf` helper.)*

---

## Step 4 outcome

The direction of the dependency is now flipped: `TargetSpec` **stores** a `TargetPredicate` and
`TargetCategory` is derived from it, not the other way round. Every one of the ~475 spec construction
sites (411 effect records, 12 card classes, `CounterAbilityAndLockSourceEffectHandler`, six test
classes) names a `TargetPredicates` factory. The 14 production files that still name a
`TargetCategory` constant are all *readers* — the graveyard-scope comparisons Step 5 collapses and
the derived-boolean / identity-comparison sites Step 6 migrates. Nothing *declares* a category.

**`TargetSpec`'s shape.** `TargetCategory category` became `TargetPredicate declaredTarget`
(`null` = targets nothing, replacing `TargetCategory.NONE`); `harmful`, `predicate`, `selfTargeting`
and `playerTargetCount` are untouched, and `targetPredicate()` still derives
`narrowPermanents(declaredTarget, predicate)` exactly as before. `TargetSpec.NONE` is
`new TargetSpec(null, false, null, false, 1)`.

**`predicate` deliberately stays a separate component rather than being folded into
`declaredTarget`.** Two readers need the narrowing *on its own*: `EffectResolution.targetPredicateOf`
and `PermanentCounterSupport`. Folding would change what they see — `targetPredicateOf` on a bare
`benign(creature())` would start returning `PermanentIsCreaturePredicate` where it returns `null`
today, and on `benign(creature(), artifact)` it would return the conjunction where it returns the
artifact half. That is arguably the *more* correct answer (Step 3 documented that an effect-level
predicate **replaces** the spec's type restriction in may-ability enumeration rather than stacking
with it), but it is a behaviour change and belongs to whoever revisits that precedence, not here.

**`category()` is a lookup, not a structural match — and it throws.** `TargetPredicates.categoryOf`
inverts `forCategory` through a `Map` built from `TargetCategory.values()`, so a declared target no
category can express (say `anyOf(player(), permanents(isArtifact))`) fails loudly instead of being
rounded to the nearest constant and silently widening or narrowing a card. Nothing constructs such a
target today; the throw is the tripwire that keeps that true until Step 7 deletes the bridge. Pinned
by three new tests in `TargetPredicateEquivalenceTest` (round-trip of all 14, narrowing does not
disturb the reported category, unmappable target throws).

The 14 canonical values are now interned `private static final`s behind the factories. `targetSpec()`
is rebuilt on every call and enumeration calls it in a loop, so the factories must not allocate.

**The ratchet had to move early.** "Risk hotspots" scheduled `TargetSpecRatchetTest` +
`scripts/targetspec-audit.py` for Step 7, but their invariant-2 detection recognises a non-NONE spec
by `benign(`/`harmful(` **or** a non-`NONE` `TargetCategory.X` — and `DealDividedDamageEffect` (a
`@ValidatesTarget` effect) declares its spec through the canonical constructor, so it stopped
matching the moment the enum left its body. Both files learned `\bTargetPredicates\.\w+\s*\(` in
lockstep. The remaining Step 7 work there is deleting the now-dead `TargetCategory` arm.

**No behaviour change.** No rules-visible arm moved; the whole step is a change of vocabulary.
`ClashEffect`, `FlipCoinWinEffect` and the four effects that carry the target as a record component
(`RedirectNextDamageEffect`, `DestroyAttachmentsOnTargetCreatureEffect`,
`GrantProtectionFromColorUntilEndOfTurnEffect`, `LockTargetPermanentEffect` — the four flagged under
"Do not regress these") were migrated by hand; the other 405 effect files were a scripted
constant→factory rewrite with no import churn, since `model/effect/` is the package both types live
in. `FlipCoinWinEffect` now asks `declaredTarget() != null` where it compared against
`TargetCategory.NONE`.

Two things a later step needs:

- **`SequenceEffect` compares `spec != TargetSpec.NONE` by identity**, and a self-targeting effect
  returns `new TargetSpec(null, false, null, true, 1)` — equal to `NONE` but not identical, which is
  what makes that comparison mean "declares something". Pre-existing and load-bearing; do not
  "simplify" it to `declaredTarget() == null`.
- **`ClashEffect` still reads `category().includesPermanents()` / `includesPlayers()` on its child
  effects** to compute its own spec. That is a Step 6 reader like any other, but it is the only one
  inside `model/effect/`, so a grep scoped to the engine will miss it. *(Step 6 found it and collapsed
  the four reads into one `admitsAny(Kind)` helper.)*

---

## Step 5 outcome

`TargetPredicates` has one graveyard factory now — `graveyardCard(GraveyardSearchScope)` — instead of
three named ones, and the scope is read back through `TargetPredicate.graveyardScope()` /
`TargetSpec.graveyardScope()`. The expansion "which players' graveyards does this search" is a single
method, `GraveyardSearchScope.graveyardOwners(orderedPlayerIds, controllerId)`, on the domain enum.

### The premise was wrong in two ways, and the second one is the whole step

**There were fourteen copies, not five**, spread over `GraveyardTargetingSupport`, `ValidTargetService`
(×3), `SpellCastingService`, `TriggeredAbilityQueueService` (×3, including an `isInScope` helper the
plan never mentioned), `GraveyardTargetingService` (×4), `MayAbilityHandlerService` (×2, the two
duplicated `handleGraveyard*` loops), `AiTargetSelector` and `GameSimulator`. All are gone.

**And they did not agree with each other.** Six of them expanded "not `ANY_GRAVEYARD_CARD`" to the
**controller's** graveyard; the other eight expanded it to **opponents'** graveyards — while
`TargetCategory.GRAVEYARD_CARD` documents itself as opponent-scoped. A mechanical collapse onto the
leaf's scope would therefore have silently broken every card on the controller's-graveyard side. The
step could only be done by first making each effect declare the scope its oracle text names:

| Effect | Was | Now |
|---|---|---|
| `ReturnCardFromGraveyardEffect` | `OPPONENT_GRAVEYARD` for all 216 construction sites | its own `source()` component (191 sites `CONTROLLERS_GRAVEYARD`, 25 `ALL_GRAVEYARDS`, 0 opponent) |
| `CastCardEffect` over `Subjects.targetCard(filter, scope)` | `OPPONENT_GRAVEYARD` always | the subject's `scope` |
| `ExileTargetCardFromGraveyardAndImprintOnSourceEffect` | `OPPONENT_GRAVEYARD` always | a new `scope` record component — Myr Welder is "from a graveyard", Rona is "from your graveyard" (both verified on Scryfall), so one constant could not serve both |
| `ExileTargetCardFromGraveyardMayPlayUntilNextTurnEffect` | `ownGraveyardOnly` → `OPPONENT_GRAVEYARD` | `ownGraveyardOnly` → `CONTROLLERS_GRAVEYARD` |
| `ExileTargetInstantOrSorceryFromOpponentGraveyardMayCastEffect` | `ALL_GRAVEYARDS` | `OPPONENT_GRAVEYARD` |

The three `// reproduces the legacy (graveyard=T, any=F) booleans exactly` comments that justified the
inverted declarations are deleted with them. The pattern they encoded — declare a wrong scope, let a
`@ValidatesTarget` validator carry the real one — is now called out as forbidden in
`EFFECTS_INDEX.md`.

### Behaviour changes, all rules-correct

| Card(s) | Before | Now |
|---|---|---|
| Myr Welder | imprint enumerated opponents' graveyards only (its validator has no scope check, so your own artifacts were simply unreachable) | "from a graveyard" — both graveyards |
| Snapcaster Mage, Flashback, Horde of Notions | enumeration offered opponents' graveyards; the validator then rejected the pick | the controller's own graveyard |
| Coffin Queen, Nomad Mythmaker, Liliana Vess −8, Grazing Kelpie, Nighteyes, Grimoire of the Dead, and every other `ReturnCardFromGraveyardEffect` **activated ability** | `computeValidGraveyardTargetsForAbility` offered opponents' graveyards regardless of `source()` | the declared `source()` |
| Nita, Forum Conciliator | enumerated every graveyard, validator rejected your own | opponents' graveyards only |
| Séance, Practiced Scrollsmith | unchanged (the readers on those paths already used the controller's graveyard) | unchanged, now honestly declared |
| A `CONTROLLERS_GRAVEYARD`-scoped prompt | said "an opponent's graveyard" / "a graveyard" | says "your graveyard" |

Pinned by two card tests confirmed to fail against a restored copy of the old declaration —
`MyrWelderTest.offersArtifactsFromEitherGraveyard` and
`CoffinQueenTest.offersCreatureCardsFromEitherGraveyard`, both asserting through
`ValidTargetService.computeValidTargetsForAbility` — plus `ValidTargetServiceTest` (a controller-scoped
spell effect reaches the controller's graveyard and no opponent's) and `AiTargetSelectorTest`.

### Three things a later step should know

- **Enumeration for an ability does not apply `ReturnCardFromGraveyardEffect.filter()`.**
  `ValidTargetService.matchesGraveyardEffectTypeFilter` has no arm for it, so Coffin Queen's
  activated ability offers noncreature cards too; the `@ValidatesTarget` validator rejects them on
  activation. Pre-existing and orthogonal to scope — the Coffin Queen test deliberately seeds only
  creature cards rather than asserting the gap.
- **`PutTargetCardsFromGraveyardOnTopOfLibraryEffect` declares `TargetSpec.NONE`** and keeps its scope
  in its own `source` component; its cards (Lodestone Bauble, Misinformation) target through a
  card-level `GraveyardCardPredicateTargetFilter`. Giving it a declared target is a behaviour change
  beyond this step.
- **(Removed: the beginning-of-combat graveyard targeting goes through the stack door.)**
  `StepTriggerService:3553` only ever hands it a `TARGET_CARDS_ANY_GRAVEYARD` effect
  (`.orElseThrow()` on that filter), so its non-`ALL_GRAVEYARDS` path was and is unreachable.

---

## Step 6 outcome

Every derived-boolean reader is gone. `TargetSpec.admits(TargetPredicate.Kind)` is now the single way
to ask "which kinds can this spec target", across 154 call sites in 31 files — not the ~30 the Step
Index guessed. The three booleans map onto the five kinds exactly:
`includesPermanents()` → `admits(PERMANENT)`, `includesPlayers()` → `admits(PLAYER)`,
`isGraveyard()` → `admits(GRAVEYARD_CARD)`.

**No behaviour change, and the equivalence is structural rather than case-by-case.** Two facts carry
it, both re-verified against the code rather than taken from this document:

1. Each of the fourteen categories admits exactly the kinds its booleans reported — the graveyard
   trio admits only `GRAVEYARD_CARD`, `SPELL_ON_STACK` and `EXILE_CARD` admit neither permanents nor
   players, and `PLAYER_OR_PERMANENT` / `PLAYER_OR_PLANESWALKER` / `ANY_TARGET` admit both.
2. `TargetPredicates.narrowPermanents` cannot add or remove a kind: it returns its base untouched
   unless the base has a permanent leaf, and otherwise swaps that leaf for another permanent leaf.

Both are pinned by two new sweeps in `TargetPredicateEquivalenceTest`
(`admitsMatchesTheLegacyDerivedBooleans`, `narrowingDoesNotDisturbWhichKindsAreAdmitted`), which
compare `admits(Kind)` against the legacy booleans for every category, bare and narrowed.

### `admits` stopped allocating

It read `targetPredicate()`, which rebuilds the composed predicate on every call — for a narrowed
`AnyOf` that means an `EnumSet`, an `ArrayList`, a sort and a `List.copyOf` per question. Fact 2
above says the narrowing is irrelevant to the answer, so `admits` and `graveyardScope()` now read
`declaredTarget()` directly. That matters because these readers sit in per-effect loops in the
trigger target code, `StepTriggerService` and target enumeration — the step would otherwise have made
those loops measurably more expensive than the enum lookup they replaced.

### Two arms migrated beyond the literal three booleans

`EffectResolution.collectTargetTypes` and `AiTargetSelector.computeBaseAllowedTargets` each ended in
`category == TargetCategory.EXILE_CARD`. `EXILE_CARD` is the only category with an exiled leaf, so
that is `admits(EXILED_CARD)` — the same question, spelled as an identity comparison only because the
enum never grew an `isExile()`. Both blocks were being rewritten anyway and keeping one enum read in
each would have left the import alive for no reason.

### What Step 7 inherits

Six production readers still name the enum, all genuine identity comparisons, all needing a decision
rather than a rename:

| Site | Comparison | Note |
|---|---|---|
| `EffectResolution.targetsSpellOnStack:214` | `== SPELL_ON_STACK` | `admits(Kind.SPELL)`, but the four `instanceof` special cases beside it are the "Risk hotspots" entry |
| `ActivatedAbility:446` | `allMatch(== SPELL_ON_STACK)` | same |
| `DrawService:738` | `== ANY_TARGET` | must NOT become `admits(PLAYER) && admits(PERMANENT)` — that is the lossy test the whole plan exists to kill; compare against `TargetPredicates.anyTarget()` |
| `TriggerTargetCollector:178` | `allMatch(== ANY_TARGET)` | same |
| `TriggerCollectionService:1389` | `== NONE` | `declaredTarget() == null` |
| `PermanentCounterSupport:507` | `!= NONE` | `declaredTarget() != null`, as `FlipCoinWinEffect` already does |

**One lossy shape-sniff survives and is not a Step 7 rename.** `StepTriggerService:448` recognises an
"any target" upkeep trigger as `admits(PLAYER) && admits(PERMANENT)` and names the result
`hasAnyTarget`. That is exactly the inference Step 2b deleted from `ValidTargetService`, still alive
on the upkeep path: it cannot tell `anyTarget()` from `playerOrPermanent()`. It is a *routing*
decision (which pending-interaction record to queue) rather than a narrowing, so nothing is currently
mis-targeted by it — `TriggerTargetCollector` applies the real narrowing afterwards, via the
`== ANY_TARGET` comparison two rows above. Deliberately left alone; whoever fixes the
`TriggerTargetCollector` row should fix this one in the same breath, because the two must agree.

---

## Step 7 outcome

`TargetCategory` is deleted, together with the `TargetSpec.category()` bridge and the
`TargetPredicates.forCategory` / `categoryOf` pair that backed it. Every premise held: the six
readers the Step 6 outcome listed were still there verbatim, and no seventh had appeared.

### The six readers

| Site | Was | Now |
|---|---|---|
| `EffectResolution.targetsSpellOnStack` | `== SPELL_ON_STACK` | `admits(Kind.SPELL)` |
| `ActivatedAbility.isSpellOnlyTarget` | `allMatch(== SPELL_ON_STACK)` | `allMatch(admits(Kind.SPELL))` |
| `DrawService:738` | `== ANY_TARGET` | `declares(TargetPredicates.anyTarget())` |
| `TriggerTargetCollector:178` | `allMatch(== ANY_TARGET)` | `allMatch(declares(TargetPredicates.anyTarget()))` |
| `TriggerCollectionService:1389` | `== NONE` | `declaredTarget() == null` |
| `PermanentCounterSupport:507` | `!= NONE` | `declaredTarget() != null` |

**`TargetSpec.declares(TargetPredicate)` is new** — an identity test against one interned factory
value, ignoring the `predicate()` narrowing exactly as `category()` did. It exists so the two
`ANY_TARGET` rows have a spelling that is *not* `admits(PLAYER) && admits(PERMANENT)`; its javadoc
says so, and `TargetPredicateEquivalenceTest.declaresDistinguishesWhatAdmitsCannot` pins it by
showing both specs answer the `admits` pair identically while `declares` separates them.

**The two `SPELL_ON_STACK` rows deliberately did NOT become `!admits(PERMANENT)`**, even though
`isSpellOnlyTarget`'s own javadoc ("no effect offers a permanent target as an alternative") reads
that way. The set those two see is `{declares spellOnStack()} ∪ {the four `instanceof` duals}`, and
the then colour effect with `scope == TARGET_PLAYERS_CREATURES` declared `player()` — so
`!admits(PERMANENT)` would call it spell-only where the enum did not. `admits(SPELL)` is exactly
equivalent for every effect in the set. Checked all four duals' specs individually; none declares
`NONE`, which is the other way the two spellings could have diverged.

### The equivalence test kept its name but changed what it proves

`TargetPredicateEquivalenceTest` was built to compare the predicate against the enum, so with the
enum gone every sweep would have been tautological. It now guards two things that survive the enum:

1. **The two evaluation paths agree.** `TargetPredicateEvaluationService` (enumeration) and the spec
   interpreter inside `TargetValidationService` are separate implementations of one restriction —
   the Step 2 outcome records *why* (injecting the adapter closes a Spring constructor cycle). Every
   canonical declared target is driven through both against the same board.
2. **Each factory admits exactly the kinds it claims**, as an explicit `ADMITTED_KINDS` table rather
   than something derived. That table plus `CANONICAL_TARGETS` is now the enumerable list of declared
   targets the enum used to be; a new factory must be added to both, and the test asserts the two
   key sets match so a half-added factory fails.

Deleted with the bridge: the round-trip test, the "narrowing does not disturb the reported category"
test (kept as `narrowingStaysOffTheDeclaredTarget`, asserting `declaredTarget()` instead), and
`anUnmappableDeclaredTargetThrows`. That last one is replaced by its inverse,
`aHandComposedCrossKindTargetIsEvaluatedByBothPaths`: a target no factory produces
(`anyOf(player(), permanents(isArtifact))`) is now a legal thing to build and both paths handle it.
The Step 4 throw was a migration tripwire, not a rule.

### Ratchet and audit script

Both lost only their `\bTargetCategory\.(\w+)` arm of invariant-2 detection — `benign(`/`harmful(`
and `\bTargetPredicates\.\w+\s*\(` already covered every effect, as Step 4 arranged when it moved
these files early. Still in lockstep; the script reports both invariants OK over 35 `@ValidatesTarget`
effects. One note added to both: invariant 1's `boolean|int|PermanentPredicate` return-type
alternation is load-bearing for the `targetPredicate` entry, because `TargetSpec.targetPredicate()`
legitimately uses that name for a `TargetPredicate`-returning method. Widening the alternation would
turn the guard into a false positive.

### What Step 8 inherits

- **The lossy shape-sniff at `StepTriggerService:448` is still there**, unchanged and still paired
  with `TriggerTargetCollector`'s narrowing. The Step 6 outcome asked that whoever fixes one fixes
  both; this step only changed *how* the collector spells its comparison
  (`declares(anyTarget())`), not the fact that the upkeep router cannot tell `anyTarget()` from
  `playerOrPermanent()`. Nothing is mis-targeted today because the collector applies the real
  narrowing afterwards.
- **The `EffectResolution.targetsSpellOnStack` `instanceof` list is untouched** — it is the "Risk
  hotspots" entry, and turning those four effects into honest `AnyOf(spells(...), permanents(...))`
  is its own change. Note that when it happens, `ActivatedAbility.isSpellOnlyTarget` must flip to
  `!admits(PERMANENT)` in the same commit: an honest dual would admit `SPELL`, and `admits(SPELL)`
  would then wrongly call it spell-only.
- **No behaviour change anywhere in this step.** Confirmed by `TargetPredicateEquivalenceTest`,
  `TargetSpecRatchetTest`, `MayAbilityHandlerServiceTest`, `ValidTargetServiceTest`,
  `TargetLegalityServiceTest`, `TargetValidationServiceSpecTest`, `EffectResolutionServiceTest`, and
  the card tests covering each migrated reader (Niv-Mizzet the Firemind / Dracogenius for
  `DrawService`, Flameblast Dragon + Form of the Dragon for `TriggerTargetCollector`, Livewire Lash
  for `TriggerCollectionService`, Defiant Greatmaw for `PermanentCounterSupport`, Spiketail Hatchling
  + Eight-and-a-Half-Tails for `ActivatedAbility`, Glamerdye + Magical Hack for the duals, plus Arc
  Trail and Boggart Shenanigans).

---

## Step 8 review outcome

**No code was changed.** Step 8 required a rules review of the battle-damage path before widening
`anyTarget()`; the review says the engine is **not ready**, so the step stopped at the gate rather
than shipping a target that enumeration offers and resolution mishandles.

CR 115.4 re-verified: *"These targets may be creatures, players, planeswalkers, or battles."* The
premise of defect 4 is correct — `anyTarget()` is missing battles, and there is still no
`PermanentIsBattlePredicate` in `model/filter/`. What is wrong is defect 4's **cost estimate**: it
calls this "a one-line fix in a single factory". It is not.

### What is already ready

More than the plan assumed. `GameQueryService.isBattle` **already exists** and is layer-aware
(`:973-975`, same shape as `isPlaneswalker`); the 0-defense state-based action is implemented and
correctly cited (`StateBasedActionService:206-211`, CR 704.5v verified); `BattleDefeatSupport`
implements the full Siege defeat → exile → cast-transformed flow; the hexproof / shroud / protection
gates in `TargetLegalityService` and `TargetValidationService` are type-agnostic and need no change;
`TargetPredicate.Kind` needs no new constant, because a battle is a battlefield permanent and belongs
under `PERMANENT`; and the view/frontend need nothing — battles already live in
`gameData.playerBattlefields`, serialize as ordinary `PermanentView`s with their `DEFENSE` counter,
and the client highlights targets purely by id. The `battle`-relevant "protector" mechanic
(`Permanent.protectorPlayerId`) gates **attacking** only (`AttackLegalityService`), never targeting,
so it is correctly irrelevant here.

`PredicateEvaluationService.matchesPermanentPredicate(Permanent, …)` (`:318-903`) is **exhaustive with
no `default`**, so adding a leaf to the sealed `PermanentPredicate` is a compile error until that arm
exists. That is the safety net the whole design relies on, and it works.

### Why it is blocked — resolution would mishandle an offered battle

Three of these are the exact failure the step was told to stop on. **Rows 1-4 were fixed by Step 8a;
row 5 is still open, and Step 8a found five more sites of the row 3/4 kind — read "Step 8a outcome"
before working from this table.**

| # | Site | What breaks |
|---|---|---|
| 1 | `DamageSupport.dealDividedDamageToAnyTargets:1013-1019` **and** `DealDividedDamageEffectHandler:113-120` | Both `continue` past a permanent that is not a creature or a printed planeswalker. `DealDividedDamageEffect` declares `anyTarget()`, so Fireball / Arc Trail / Cone of Flame / Jaya's Immolating Inferno would **offer** a battle and then deal it **zero** damage — no defense removed, no log, no defeat check. Their comment ("divided damage only ever targets creatures, planeswalkers, or players") is false post-battles. |
| 2 | `DamageSupport.resolveAnyTargetDamage:529-546` (the battle arm) | Returns before the shared pipeline, so it skips `applyCreaturePreventionShield`, every redirect shield (Harm's Way, Divine Deflection, Palisade Giant), `getDamageToRecipientMultiplier` (Gisela), `getSpellDamageReduction`, and **`checkSpellLifelink`** — a lifelink burn spell hitting a battle gains no life (CR 702.15b, verified). Path A's battle arm (`:270-285`) *does* call lifelink, so the two disagree. Six-plus `Prevent*` effects declare `anyTarget()`, so a shield could be legally placed on a battle and then ignored by the one path that damages it. |
| 3 | `TriggerTargetCollector:186-190` | Hand-rolls the any-target narrowing (`isCreature \|\| printed PLANESWALKER`) instead of evaluating the predicate. It *detects* the slot with `declares(anyTarget())` — which keeps working, since `ANY_TARGET` is interned — but then filters battles out by hand. Flameblast Dragon and Form of the Dragon would keep excluding battles no matter what the factory says. |
| 4 | `PermanentChoiceBattlefieldHandlerService:1040-1045` | Same hand-rolled pair for reflexive-trigger targets (Sorin, Imperious Bloodlord); it reads only `admits(Kind.PERMANENT)` and never the restriction. |
| 5 | `TargetValidationService.describe:180-196` | `default -> List.of()`, and the `PermanentAnyOfPredicate` branch bails to empty the moment *any* branch is unphraseable. Without a `"battle"` arm, **every** any-target rejection message silently degrades from "Target must be a creature, planeswalker, or player" to the generic string — regressing `TargetValidationServiceSpecTest:161`, `FireballTest:271`, `RodOfRuinTest:248`, `DarkNourishmentTest:110`, `FightWithFireTest:165`. |

`DamageSupport.dealCreatureDamageUnpreventable:347` also has no battle arm and would mark damage on a
battle instead of removing defense, but its only callers are "target creature" effects, so a battle
cannot reach it today. It is a latent hazard, not a blocker.

### What Step 8a must do, and what Step 8 then becomes

**8a (prerequisite, behaviour-changing, needs its own tests):** fix rows 1-4 above. Row 1 is the real
rules bug and is worth doing on its own merits — it is reachable today via combat and via any future
battle-damage source, independent of this plan. Row 3 and row 4 are the same class of defect Steps 2b
and 3 already fixed twice: an enumeration path that re-implements the restriction instead of
evaluating it.

**8 (after 8a):** add `PermanentIsBattlePredicate` (a bare record, mirroring
`PermanentIsPlaneswalkerPredicate`), add it to the sealed `permits`, then:

- `PredicateEvaluationService:448`-style arm with the `gameData == null` → printed-type branch (compile error until added);
- `PredicateEvaluationService:1148`-style layered arm `state.hasCardType(CardType.BATTLE)` — without it the `default` at `:1179` silently falls back to the non-layered path and ignores layer-4 type changes;
- `TargetValidationService.describe` → `List.of("battle")` (row 5);
- **do not** add it to `matchesStaticFilter`'s throwing whitelist (`:938-991`) unless a static/continuous ability actually filters on "battle" — `TargetPredicateEvaluationService:25-27` documents that nothing on the targeting path reaches it, and the "Risk hotspots" entry says new leaves must not widen what does;
- `TargetPredicates`: intern `IS_BATTLE` and give `anyTarget()` its **own** permanent leaf. It currently shares `IS_CREATURE_OR_PLANESWALKER` with `creatureOrPlaneswalker()`, which must stay battle-free ("target creature or planeswalker" is not "any target") — so `ANY_TARGET` becomes `anyOf(PLAYER, permanents(anyOf(IS_CREATURE, IS_PLANESWALKER, IS_BATTLE)))`.

Test material exists: Invasion of Innistrad (INR 120) is the **only** implemented battle, it is a
Siege, and `InvasionOfInnistradTest` already shows the setup (cast it, 5 defense counters, defeat via
`BattleDefeatSupport`).

### Unrelated verified defect found during the review

`DamageSupport:270` comments the damage→defense-counter removal as **CR 310.8**. Verified: CR 310.8 is
*"If a non-Siege battle's defense is 0, it's put into its owner's graveyard"* — a state-based action,
not the damage result. The correct citation is **CR 120.3h** (*"Damage dealt to a battle causes that
many defense counters to be removed from that battle"*, verified), which also matches the CR 120.3c
planeswalker citation 16 lines above it. CR 310.6 says the same thing and would also be correct.
`DamageSupport:944` has the same problem — it cites only CR 120.3c for a comment covering both the
planeswalker and battle destinations. Not fixed here; this step changed no code. *(Both corrected by
Step 8a.)*

---

## Step 8a outcome

Rows 1-4 of "Why it is blocked" are fixed, each with a test confirmed to fail against a restored
copy of the old code. `anyTarget()` was **not** widened and no `PermanentIsBattlePredicate` was
added, so battles are still unreachable as targets — every fix here is either latent (rows 1-2, only
reachable once Step 8 lands) or a live layer-4 correction (rows 3-4).

**Every premise held verbatim.** All four sites were still there, at the lines the review named.

### What landed

| Row | Site | Change |
|---|---|---|
| 1 | `DamageSupport.dealDividedDamageToAnyTargets` **and** `DealDividedDamageEffectHandler.dealToAssignments` | Both `continue` guards now call one shared `DamageSupport.isAnyTargetDamageRecipient(gameData, permanent)` — creature, printed planeswalker **or printed battle** (CR 115.4, verified) |
| 2 | `DamageSupport.resolveAnyTargetDamage` | The battle arm is **deleted**; a battle falls through to `dealCreatureDamage`, whose CR 120.3h branch already removes defense counters, checks Siege defeat and calls `checkSpellLifelink` |
| 3 | `TriggerTargetCollector` | The hand-rolled `isCreature \|\| printed PLANESWALKER` is replaced by evaluating `TargetPredicates.anyTarget().permanentRestriction()` through `PredicateEvaluationService` |
| 4 | `PermanentChoiceBattlefieldHandlerService.handleSacrificePermanentThen` | Same, but it evaluates the rider's *own* `targetSpec().targetPredicate()` through `TargetPredicateEvaluationService` (a new constructor dependency; its transitive closure does not reach this service, so no cycle) |

Also fixed, as the step asked: `DamageSupport:270` cited **CR 310.8** for the damage→defense-counter
removal; that rule is the non-Siege 0-defense state-based action. It now cites **CR 120.3h**
(*"Damage dealt to a battle causes that many defense counters to be removed from that battle"*,
verified), matching the CR 120.3c planeswalker citation above it. `DamageSupport:944`'s
redirect-destination comment cited only CR 120.3c for a block covering both destinations; it now
names CR 120.3c for loyalty and CR 120.3h for defense.

### Behaviour changes

| Path | Before | Now |
|---|---|---|
| Divided damage to a battle (both copies) | skipped silently — no defense removed, no log, no defeat check | CR 120.3h defense removal through the normal per-target damage loop |
| Any-target damage to a battle | own arm: no prevention shield, no redirect, no `getDamageToRecipientMultiplier`, no `getSpellDamageReduction`, **no lifelink** | the shared pipeline, so all of those apply (CR 702.15b lifelink verified) |
| `TriggerTargetCollector` any-target slot | printed planeswalker type | layer-aware `isPlaneswalker` (CR 613.1d) |
| Sorin, Imperious Bloodlord's reflexive trigger | printed planeswalker type, and the spec's restriction ignored entirely | the rider's declared target, layer-aware |

Rows 3 and 4 are the same class of defect Steps 2b and 3 fixed twice before, and their live effect
today is identical to the one Step 2 pinned for the spell path: a planeswalker Imprisoned in the Moon
turned into a colorless land is no longer offered.

### Tests

Six new tests, all confirmed to fail against a restored copy of the old code:

- `InvasionOfInnistradTest.DamageToBattle` (three) — divided damage through both entry points removes
  defense counters, and any-target damage to a battle gains life for a lifelink spell (Firesong and
  Sunspeaker + a red instant). Invasion of Innistrad cannot be *chosen* as an any target yet, so these
  drive `DamageSupport` / `DealDividedDamageEffectHandler` beans directly inside
  `harness.inMutationScope`, the way the existing Siege-defeat test drives `BattleDefeatSupport`.
- `FlameblastDragonTest` and `SorinImperiousBloodlordTest` — an ordinary planeswalker is offered, a
  moon'd one is not.
- `TriggerTargetCollectorTest.attackAnyTargetOffersLayeredPlaneswalker` — the collector admits a
  permanent that is a planeswalker only after layer 4.

**The mocked-evaluator trap bit for the fourth time.** `TriggerTargetCollectorTest` mocks
`PredicateEvaluationService`, and the any-target narrowing is now a real predicate evaluation, so two
existing tests started rejecting every candidate. Its `setUp` now delegates `matchesPermanentPredicate`
to a genuine evaluator over the same mocked `GameQueryService`, exactly as `TargetLegalityServiceTest`
and `ValidTargetServiceTest` already do.

### Step 8 is still blocked — the review under-counted the hand-rolled enumerations

The review named two. There are **seven**. The five it missed all open-code
`isCreature(gameData, p) || p.getCard().hasType(CardType.PLANESWALKER)` and are deliberately left
alone here, because the step's scope was the two it named — but Step 8 **must** fix them, or a battle
will be enumerated in one place and rejected in another:

| Site | What it is |
|---|---|
| `TriggeredAbilityQueueService.processNextDiscardTrigger` (~:445) | `DiscardTriggerAnyTarget` target list |
| `TriggeredAbilityQueueService.processNextSpellTargetTrigger` (~:490) | `SpellTargetTriggerAnyTarget`, the filterless branch |
| `TriggeredAbilityQueueService` (~:630) | `EnteringPermanentAnyTargetTrigger` target list (gone since; Flayer of the Hatebound's target is chosen as its ability is put on the stack) |
| `SpellCastingService` (~:1786) | cast-time validation of each divided-damage **assignment** target — would throw on a battle before resolution ever ran |
| `DamageTargetValidators.validateDealDividedDamage` (~:66) | the `@ValidatesTarget` escape hatch for `DealDividedDamageEffect`; message reads "Target must be a creature, planeswalker, or player" |

`MassDamageEffectHandler:62` (now `DealDamageEffect`'s mass factories, step 10 run Damage M2) also pairs the two types, but that one is correct — it implements
"damage to each creature and planeswalker", not "any target".

Row 5 of the review (`TargetValidationService.describe` needing a `"battle"` arm) is untouched and
remains a Step 8 item, as the review said.

### Two things Step 8 should know

- **`isAnyTargetDamageRecipient` reads the printed type line for planeswalker and battle**, not the
  layer-aware `GameQueryService.isPlaneswalker` / `isBattle`. That is deliberate and its javadoc says
  so: the destinations that consume the answer — `dealCreatureDamage`'s CR 120.3c and CR 120.3h
  branches — key off the printed line too, so a layered gate would let damage into a branch that then
  did nothing with it. Making the whole chain layer-aware is one coherent change, not four.
- **Routing battles through `dealCreatureDamage` inherits its creature-trigger block.**
  `checkOpponentCreatureDealtDamageTriggers` (Kazarov) and `checkAnyCreatureDealtDamageTriggers`
  (Death Pits of Rath) fire for whatever `Permanent` reaches them, with no creature gate — so they
  already mis-fire for a non-creature planeswalker today, and would now do the same for a battle.
  Nothing is affected until Step 8 makes battles targetable. Gating that block on
  `gameQueryService.isCreature` is the fix, it is rules-correct for planeswalkers too, and it was
  deliberately left out here because it is a fifth behaviour change beyond the four rows.

---

## Step 8b outcome

All five sites were still there, at the lines Step 8a named — with one naming correction: the first
is in `processNextDiscardSelfTrigger`, not `processNextDiscardTrigger` (`processNextDiscardTrigger`
services `DiscardControllerTriggerTarget`, which already goes through `TriggerTargetCollector` and was
never hand-rolled). No `PermanentIsBattlePredicate` was added and `anyTarget()` was not widened.

### What landed

| Site | Change |
|---|---|
| `TriggeredAbilityQueueService` ×3 (`processNextDiscardSelfTrigger`, `processNextSpellTargetTrigger`'s filterless branch, `processNextEnteringPermanentAnyTarget`) | Three copies of the same loop collapsed into one private `anyTargetPermanents(gameData, controllerId, sourceCard)`, evaluating a hoisted `TargetPredicates.anyTarget().permanentRestriction()` through `PredicateEvaluationService` |
| `SpellCastingService` (kicked divided-damage assignment loop) | Each announced assignment target (CR 601.2d, verified) is judged against `dividedEffect.targetSpec().targetPredicate().permanentRestriction()` — the effect's *own* declared target, so a creature-only divided-damage effect would narrow correctly too. Message unchanged. |
| `DamageTargetValidators.validateDealDividedDamage` | The type check is **deleted**, not rewritten — see below |

The filterless branch of `processNextSpellTargetTrigger` was pulled out of the filtered loop rather
than left as an `else` inside it; the two share nothing now that the filterless side is one call.

### Why site 5 was deleted instead of rewritten

`TargetValidationService.checkEffectTargets` interprets the declared `targetSpec()` **before** it
calls the registered validator (`:54-64`), and `DealDividedDamageEffect`'s spec is non-`NONE` for
every non-ETB instance. So by the time `validateDealDividedDamage` ran, `validateSpec` had already
evaluated the same restriction — layer-aware — and thrown with the *same* string
("Target must be a creature, planeswalker, or player" is what `describe(anyOf(isCreature,
isPlaneswalker))` plus the player noun produces). The hand-rolled pair could therefore only ever
*reject* something the spec had accepted: a permanent that is a planeswalker only after layer 4. No
implemented card creates one, so this site had no observable behaviour and no test is possible —
which is why it is the one of the five with no failing-before test.

What stayed: the player branch (`canTargetPlayers`), which `validateSpec` genuinely does not cover —
a player target for a creature-only divided-damage effect passes `validateSpec` because
`demandsPermanentTarget` is false for a distributing effect and `findPermanentById` then returns
null — and `requireBattlefieldTarget`, which is the only thing enforcing that a non-player `targetId`
is actually on the battlefield. `checkProtection` is also redundant (the spec is `harmful`, and
`validateSpec` calls it) but was left alone as out of scope.

`GameQueryService` is no longer a dependency of `DamageTargetValidators`.

### Behaviour changes

All four live ones are the same change Steps 2, 3 and 8a made before: the *printed* planeswalker type
line becomes layer-aware (CR 613.1d, verified), so a planeswalker Imprisoned in the Moon turned into a
colorless land stops being an any target (CR 115.4, verified).

| Path | Card | Before | Now |
|---|---|---|---|
| Discard-self any-target trigger | Guerrilla Tactics | offered a moon'd planeswalker | does not |
| Spell-target trigger, filterless | Spitemare (also Livewire Lash, Rage Extractor, Burning Vengeance, Chandra Dressed to Kill) | offered a moon'd planeswalker | does not |
| Entering-permanent any-target trigger | Warstorm Surge (also Scourge of Valkas, Vigilante Justice, Where Ancients Tread, Flayer of the Hatebound) | offered a moon'd planeswalker | does not |
| Kicked divided-damage assignment | Fight with Fire | a moon'd planeswalker was a legal assignment target | rejected at cast time |

### Tests

Four new tests, each confirmed to fail against a restored copy of the old code and pass against the
new: `GuerrillaTacticsTest.discardTriggerOffersPlaneswalkerUnlessLayerFourTookTheTypeAway`,
`SpitemareTest.reflectedDamageOffersPlaneswalkerUnlessLayerFourTookTheTypeAway`,
`WarstormSurgeTest.offersPlaneswalkerUnlessLayerFourTookTheTypeAway` (all three assert the offered
`PendingInteraction.PermanentChoice.validIds()` contains an ordinary planeswalker and not a moon'd
one), and `FightWithFireTest.kickedDamageAssignmentsRejectAPlaneswalkerLayerFourUnmade` — paired with
a new `kickedDamageAssignmentsAcceptAPlaneswalker` that pins the positive half. The two Fight with
Fire halves must stay separate tests: a rejected `castKickedSorcery` still consumes mana, so a second
cast in the same test fails with "Card is not playable".

The mocked-evaluator trap did not bite this time — no new service test was needed, since every one of
these paths has a real card.

### What Step 8 inherits

- **Row 5 of the review is still open**: `TargetValidationService.describe` needs a `"battle"` arm, or
  every any-target rejection message degrades to the generic string the moment `anyTarget()` grows a
  battle leaf. Unchanged by this step.
- **No hand-rolled any-target enumeration is left.** Re-grepped after the change: across all of
  `magical-vibes-engine/src/main`, the `isCreature(gameData, p) || p.getCard().hasType(PLANESWALKER)`
  pair now appears in exactly two places, both deliberate — `MassDamageEffectHandler:62` (now `DealDamageEffect`'s mass factories, step 10 run Damage M2), which
  implements "damage to each creature and planeswalker" and is not an any target, and
  `DamageSupport.isAnyTargetDamageRecipient`, which Step 8a made printed-type on purpose so it agrees
  with the CR 120.3c / CR 120.3h destinations it feeds. Every other surviving
  `hasType(CardType.PLANESWALKER)` is a loyalty-counter setup, a combat/attack-legality read, a damage
  *destination*, or `PredicateEvaluationService`'s own `gameData == null` fallback.
- **`DamageTargetValidators.validateDealDamageToTargetOpponentOrPlaneswalker` has the same
  spec-vs-validator overlap** (a printed-type check on `DealDamageToTargetOpponentOrPlaneswalkerEffect`
  that `validateSpec` has already answered layer-aware). It is a different effect and was outside this
  step's scope, but it is a candidate for the same deletion on its own merits.
- The `StepTriggerService:448` shape-sniff is still there, still paired with `TriggerTargetCollector`;
  Steps 6 and 7 both asked that whoever fixes one fixes both.

---

## Step 8 outcome

Defect 4 is fixed: `TargetPredicates.anyTarget()` is
`anyOf(player(), permanents(anyOf(isCreature, isPlaneswalker, isBattle)))`, and Invasion of Innistrad
(INR 120) can now be chosen as an "any target" (CR 115.4, re-verified: *"These targets may be
creatures, players, planeswalkers, or battles."*).

**Every premise held verbatim.** No `PermanentIsBattlePredicate` existed, `grep Battle` over
`model/filter/` still returned nothing, `ANY_TARGET` still shared `IS_CREATURE_OR_PLANESWALKER` with
`creatureOrPlaneswalker()`, `describe` still had no battle arm and `GameQueryService.isBattle`
(`:973`) was still there and layer-aware. `matchesPermanentPredicate` is still exhaustive with no
`default`, so the new leaf was a compile error until each arm existed.

### What landed

| Site | Change |
|---|---|
| `PermanentIsBattlePredicate` (domain, `model/filter/`) | new bare record, added to the sealed `permits` |
| `PredicateEvaluationService.matchesPermanentPredicate(Permanent, …)` | layer-aware arm with the `gameData == null` → printed-type fallback, mirroring the planeswalker leaf |
| `PredicateEvaluationService.matchesPermanentPredicate(CharacteristicState, …)` | `state.hasCardType(CardType.BATTLE)` — without it the `default` re-asks the non-layered path and layer 4 is silently ignored mid-pass |
| `PredicateEvaluationService.matchesStaticFilter` | **untouched**, as the step required: no static or continuous ability filters on "battle", nothing on the targeting path reaches that whitelist, and widening it would widen what can recurse through `computeStaticBonus` |
| `TargetPredicates` | `IS_BATTLE` interned; `anyTarget()` given its **own** permanent leaf `IS_ANY_TARGET_PERMANENT`. `creatureOrPlaneswalker()` keeps `IS_CREATURE_OR_PLANESWALKER` and stays battle-free |
| `TargetValidationService.describe` | `PermanentIsBattlePredicate -> List.of("battle")` (row 5 of the review) |
| `SpellCastingService` kicked divided-damage assignment loop | its hand-written rejection string, a literal copy of what `describe` produces, updated in lockstep |
| `SoulBurnEffectHandler` | new battle branches — see below |

### The site nobody had counted: Soul Burn

The review's blocker table and Steps 8a/8b covered every path that *enumerates* or *deals* any-target
damage. What none of them covered is a path that **measures** it afterwards. `SoulBurnEffectHandler`
computes "life equal to the damage dealt this way" as a before/after delta, with a loyalty branch for
planeswalkers and a marked-damage `else` for everything else. A battle marks nothing (CR 120.3h,
verified: *"Damage dealt to a battle causes that many defense counters to be removed from that
battle"*), so the moment battles became targetable Soul Burn would have dealt the damage and gained
zero life. It now has a defense-counter branch in both the pre-damage cap and the delta, mirroring the
loyalty pair exactly.

Found by asking the question the earlier sweeps did not: not "who enumerates an any target" but "who
reads a permanent's type *after* the damage resolves". The sweep behind it was exhaustive — all
seventeen effect records declaring `anyTarget()` had their handlers checked for type-specific logic,
and Soul Burn is the only one. (`SacrificeAnotherCreatureDealPowerDamageToAnyTargetEffectHandler`'s
`isCreature` is about the creature being sacrificed, not the target.)

### Behaviour changes

| Path | Before | Now |
|---|---|---|
| Every "any target" spell and ability | a battle was never offered and was rejected on cast | a battle is a legal target; damage removes defense counters and can defeat a Siege |
| Soul Burn at a battle | (unreachable) would have gained 0 life | gains life equal to the defense counters removed, capped as usual |
| Any-target rejection message | "Target must be a creature, planeswalker, or player" | "…creature, planeswalker, battle, or player" |

The message change is the reason row 5 was a Step 8 item rather than a nicety: `describe`'s
`PermanentAnyOfPredicate` branch yields empty the moment one branch is unphraseable, so without the
battle arm the whole any-target sentence would have collapsed to the generic
"Target does not match the required predicate". Five test classes assert the wording and were updated
together with it.

`creatureOrPlaneswalker()` is deliberately unchanged — "target creature or planeswalker" is a
narrower restriction than "any target", which is exactly why the two could not keep sharing a leaf.

### Tests

- `TargetPredicateEquivalenceTest` — a battle joins the shared board, so the two existing sweeps
  (evaluator vs spec interpreter, over every canonical declared target) now cover it for free, plus
  `anyTargetAdmitsABattleButCreatureOrPlaneswalkerDoesNot` asserting the split through both paths.
- `InvasionOfInnistradTest.ChosenAsAnyTarget` (two) — Shock is *enumerated* as able to hit the battle
  and removes 2 defense counters; a lethal Shock runs the whole Siege-defeat → exile → cast-transformed
  chain from a targeted burn spell. The pre-existing `DamageToBattle` tests still drive the services
  directly, since no implemented card can aim a *division* at a battle.
- `PredicateEvaluationServiceTest` (two) — the leaf accepts a battle and rejects a creature, and the
  layered overload answers from the `CharacteristicState`. The second was confirmed to fail with the
  layered arm removed, which is the failure mode that arm exists to prevent.
- `SoulBurnTest.gainsLifeForDamageDealtToABattle`.

### What is left in this area

Nothing blocks anything, but three known items outlive the plan:

- **`StepTriggerService:448`'s `admits(PLAYER) && admits(PERMANENT)` shape-sniff**, still paired with
  `TriggerTargetCollector`'s `declares(anyTarget())`. Steps 6 and 7 both asked that whoever fixes one
  fixes both. Still nothing is mis-targeted: the collector applies the real narrowing afterwards, and
  that narrowing now includes battles.
- **`EffectResolution.targetsSpellOnStack`'s four-`instanceof` list** — the "Risk hotspots" entry.
  When those four become honest `AnyOf(spells(...), permanents(...))`,
  `ActivatedAbility.isSpellOnlyTarget` must flip to `!admits(PERMANENT)` in the same commit.
- **`DamageSupport.dealCreatureDamage`'s creature-trigger block** fires Kazarov / Death Pits of Rath
  for whatever `Permanent` reaches it. Step 8a flagged this; it already mis-fires for a non-creature
  planeswalker today and now does the same for a battle. Gating it on `gameQueryService.isCreature` is
  rules-correct for both and is a change on its own merits. *(Done — see "Follow-up: the
  creature-trigger gate", which also caught a third ability in the same block:
  `Triggers.creatureYouControlDealsDamageToCreature()`.)*

---

## Follow-up: the creature-trigger gate

Not a numbered step — the third bullet above, executed on its own merits.

**The premise held verbatim.** `DamageSupport.dealCreatureDamage` queued both abilities for whatever
`Permanent` reached its `damage > 0` block, with no creature test. Both cards are worded
"a creature ... is dealt damage" (re-verified on Scryfall: Kazarov, Sengir Pureblood DOM 96 —
*"Whenever a creature an opponent controls is dealt damage, put a +1/+1 counter on Kazarov"*;
Death Pits of Rath TMP 127 — *"Whenever a creature is dealt damage, destroy it. It can't be
regenerated."*), so a non-creature permanent does not match the trigger event (CR 603.2, verified).

**A third ability in the same block had the identical defect and is fixed here too.**
`checkAllyDealtDamageToCreatureTriggers` (`Triggers.creatureYouControlDealsDamageToCreature()`) guards only
`damageSource != null` and never checks the damaged permanent's type, while all three cards with that ability
— one per effect type — are worded "deals damage **to a creature**": Greatbow Doyen (MOR 125,
verified: *"Whenever an Archer you control deals damage to a creature, that Archer deals that much
damage to that creature's controller"*), Bellowing Fiend (TMP 108, verified: *"Whenever this creature
deals damage to a creature, this creature deals 3 damage to that creature's controller and 3 damage to
you"*), and Cruel Deceiver's granted `DestroyDamagedCreatureEffect`.

All three calls are now inside one `if (gameQueryService.isCreature(gameData, target))`.
`damagedCreatureControllerId` and `reflectionSource` were hoisted above the gate — the Mangara's
Equity call *below* it reads both and is unchanged.

**The gate is deliberately layer-aware** (CR 613.1d, verified), which is the opposite choice from
`isAnyTargetDamageRecipient`'s printed-type read two steps up the call chain. Step 8a's note explains
why that one is printed-type: it feeds the CR 120.3c / CR 120.3h destinations, which key off the
printed line too. This gate feeds neither — "creature" here is a *trigger condition*, so a permanent
that stopped being a creature under layer 4 must not fire it, and a permanent that is both creature
and planeswalker must. Both facts follow from the same rule.

### Behaviour changes

| Path | Before | Now |
|---|---|---|
| Divided damage to a planeswalker (Arc Trail, Fireball, Cone of Flame, Jaya's Immolating Inferno) | Death Pits of Rath **destroyed** the planeswalker; Kazarov got a counter | neither fires |
| Any-target damage to a battle | Death Pits of Rath destroyed the battle; Kazarov got a counter | neither fires |
| Either of the above from a *permanent* source | Greatbow Doyen / Bellowing Fiend / Cruel Deceiver also reflected or destroyed | none fires |

The planeswalker half was live before Step 8: `resolveAnyTargetDamage` returns early for a printed
planeswalker, so the only route into `dealCreatureDamage` was the divided-damage path
(`dealDividedDamageToAnyTargets` / `DealDividedDamageEffectHandler.dealToAssignments`). The battle
half became reachable the moment Step 8 widened `anyTarget()`, via the plain any-target path. The
ally-reflection row additionally needs a *permanent* damage source — a spell source leaves
`reflectionSource` null and the method returns early.

### Tests

Six new tests, each confirmed to fail against its gate removed and pass with it (12 tests in the
Kazarov + Death Pits classes with exactly 4 failing; 5 in `BellowingFiendTest` with exactly 2):

- `DeathPitsOfRathTest.NonCreatureAnyTargets` — Arc Trail splits 2/1 across Liliana Vess and a Hill
  Giant: exactly **one** trigger is queued, the Hill Giant dies and Liliana survives at 3 loyalty
  (the positive control lives in the same test); Shock at Invasion of Innistrad queues nothing and
  leaves the battle at 3 defense.
- `KazarovSengirPurebloodTest.NonCreatureAnyTargets` — Arc Trail at an opponent's planeswalker and
  its controller (no creature damaged at all) leaves Kazarov at zero counters; likewise Shock at an
  opponent's battle.
- `BellowingFiendTest.NonCreatureAnyTargets` — the Fiend's own divided damage at a planeswalker
  (via `dealDividedDamageToAnyTargets`, which finds the source permanent by card identity) and its
  any-target damage at a battle (via `resolveAnyTargetDamage`) both remove the counters and queue
  nothing, so neither player loses the 3+3. No implemented card can aim either at a non-creature yet,
  so both drive `DamageSupport` inside `harness.inMutationScope`, the way
  `InvasionOfInnistradTest.DamageToBattle` does.

Also cleaned in `KazarovSengirPurebloodTest`: fifteen accidental duplicate
`import …model.amount.Fixed;` lines interleaved through the import block, and three `// ===== … =====`
divider comments (one of them heading an empty section) that `AGENTS.md` forbids. No test logic
touched.

### Where the gate was placed, and why not inside the trigger services

All three gates live at the `DamageSupport` call site, not inside `TriggerCollectionService`. Gating
`checkAllyDealtDamageToCreatureTriggers` internally would mean re-finding the damaged permanent from
its `UUID`, and by then it may have died to the same damage — `findPermanentById` would return null
and suppress a trigger that legitimately fired when the damage was dealt. The call site still holds
the live `Permanent`, so the question is answered without a lookup.

The other callers need no gate, re-verified rather than assumed: `CombatDamageService`'s three
`recordCombatDamageToCreature` sites are all attacker-vs-blocker, and its
`checkOpponentCreatureDealtDamageTriggers` pair reads `defDamageTaken` / `atkDamageTaken`, which only
ever hold combat creatures. `dealCreatureDamageUnpreventable` carries a byte-identical copy of the
whole block and was also left alone: its only callers are
`DealDamageEffectHandler`, so a non-creature cannot reach it.

Checked and **not** a defect: `checkCreatureDamageToYouOrYourPermanentTriggers` (Mangara's Equity)
applies `trigger.damagedPermanentFilter()` through `PredicateEvaluationService` in
the damage-trigger code, so the damaged permanent is already filtered; and
`checkDealtDamageToCreatureTriggers` (`Triggers.dealtDamage()`, Nested Ghoul) is self-referential — the
watcher *is* the damaged permanent, so "whenever this is dealt damage" is correct for any type.

---

## Do not regress these

- `TargetSpec.harmful` drives `checkProtection` (CR 702.16b). The imprint exile (now
  `ExileTargetPermanentEffect().imprintedOnSource()`) is `harmful`, not `benign` — this was fixed in commit `9b8147333`.
- `RedirectNextDamageEffect` derives harmfulness from `destinationRole == TARGET` (CR 702.16b), set
  in commit `9933614c2`. Its declared target is a genuine record component; so is
  `DestroyAttachmentsOnTargetCreatureEffect`'s, `GrantProtectionFromColorUntilEndOfTurnEffect`'s,
  and `LockTargetPermanentEffect`'s. Step 4 migrated all four from `TargetCategory targetCategory`
  to `TargetPredicate declaredTarget`, together with the card classes that construct them (`StreetSweeper`, `EightAndAHalfTails`, `ArchonOfTheTriumvirate`,
  `LyevSkyknight`, `NewPrahvGuildmage`, `Martyrdom`, `DaughterOfAutumn`, `HazduhrTheAbbot`,
  `VassalsDuty`, `ZhalfirinCrusader`, `ZealousInquisitor`, `PersonalIncarnation`) and from
  `CounterAbilityAndLockSourceEffectHandler:68`.
- `PermanentIsCreaturePredicate` and `PermanentIsLandPredicate` are layer-aware **only when
  `gameData` is non-null** (`PredicateEvaluationService:382-398` delegates to
  `gameQueryService.isCreature` / `isLand`; the `gameData == null` branch falls back to raw card
  types plus animation flags). `TargetValidationService.sourceFilterContext` always supplies
  `gameData`, so `CREATURE` → `permanents(isCreature)` is equivalent there — but any new call site
  that evaluates without a `FilterContext` will silently mis-handle animated lands. Assert
  non-null `gameData` on the targeting path.
- `matchesPermanentPredicate` treats a `null` predicate as **`false`**, while card predicates and
  static filters treat `null` as **`true`**. Do not "normalize" this during migration.

### Current-combat combat-damage predicate

`PermanentDealtCombatDamageToPlayerThisCombatPredicate` reads
`GameData.combatDamageToPlayersThisCombat`. The map is cleared at the beginning of combat and
records each source permanent's player recipients for the current combat, so it is suitable for
end-of-combat effects that require a permanent to have dealt combat damage this combat.

---

## Next-step prompt template

After finishing a step, print the next step's prompt in a copy-pasteable block, in this form:

```
Read agent-docs/TARGET_PREDICATE_PLAN.md and execute Step <N> — <title>.

Follow the protocol in that file: verify the premises yourself before editing, keep behavior
identical unless the step says otherwise, respect the "Risk hotspots" and "Do not regress these"
sections, verify any CR number with the rules MCP, and update the affected agent-docs. Run only
the affected test classes — never the full suite. Then mark the step DONE in the plan file and
print the prompt for the next step.

Do not commit.
```
