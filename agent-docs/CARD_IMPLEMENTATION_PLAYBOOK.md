# CARD_IMPLEMENTATION_PLAYBOOK

Purpose: a minimal workflow for adding cards with fewer repeated lookups and lower token usage.

## Fast workflow

1. **Reprint check** — run `grep -r --include=*.java "class CardName " magical-vibes-card/` (replace `CardName` with the PascalCase class name). If the class already exists, just add a `@CardRegistration` annotation for the new set/collector-number and stop — no new code or tests needed.
2. Find a similar card in `CARD_PATTERN_INDEX.md` for reference.
3. Pick the verb, then the subject: each instruction is a verb's record ("Verbs and their subjects" in `EFFECTS_INDEX.md`) with a subject from `Subjects` (`SUBJECTS_REFERENCE.md`); compose fused text from steps (below).
4. Check `ACTIVATED_ABILITY_GUIDE.md` for constructor patterns and the trigger quick reference.
5. Add card class + `@CardRegistration` in `magical-vibes-card/{letter}/` — or in `magical-vibes-card/shared/` if a card of another letter constructs it (back face, meld partner, conjure target), since letter modules can't depend on each other.
6. Use `target(filter).addSpellEffect(effect)` for a targeting spell and `target(filter).addTrigger(Triggers.x(), effect)` for a targeted triggered ability.
7. Write focused tests extending `BaseCardTest` (provides `harness`, `player1`, `player2`, `gs`, `gqs`, `gd`). Do NOT test Scryfall metadata.
8. Only if needed: add new effect record + `NormalEffectHandlerBean` handler (see below).

## Card class template

```java
@CardRegistration(set = "10E", collectorNumber = "000")
public class ExampleCard extends Card {
    public ExampleCard() {
        // Spell effects: addSpellEffect(effect); targeting: target(filter).addSpellEffect(effect)
        // Static abilities: addStaticEffect(effect)
        // Triggered abilities: addTrigger(Triggers.x(), effects...); targeting: target(filter).addTrigger(...)
        // For multi-target: multiple target() calls, one per target
        // For activated abilities: addActivatedAbility(...)
    }
}
```

## Canonical patterns

- Targeted burn spell:
  - `addSpellEffect(DealDamageEffect.toAnyTarget(N))`
  - Targeting is computed from effects — no `setNeedsTarget` call needed.
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/Shock.java`

- **Power-based damage (fight, bite, Pack Hunt, Berserker, Arc-Lightning-style source damage, planeswalker power-to-loyalty):**
  - `GameQueryService` exposes three related but distinct queries. Pick the right one:
    - `getEffectivePower(gameData, creature)` — **raw signed stat.** Use for predicates, crew, X-cost, AI evaluation, display, and P/T math. Can be negative.
    - `getEffectiveCombatDamage(gameData, creature)` — **combat only.** Clamped to �A 0 and honors Belligerent-Brontodon / Bark-of-Doran "assign combat damage equal to toughness" static effects. Used by `CombatDamageService`.
    - `getPowerBasedDamage(gameData, creature)` — **non-combat "deals damage equal to its power" effects.** Clamped to �A 0 but ignores toughness-assign effects (they are combat-only). Used by `DamageSupport` / damage handlers in `normalfx`.
  - When implementing a new "deals damage equal to its power" effect, call `getPowerBasedDamage` and pass the result directly to `dealCreatureDamage` / `dealDamageToPlayer` — do **not** add a manual `if (power > 0)` guard; the helper already clamps, and the damage primitives gate triggers on `damage > 0`.
  - **Damage never kills inline.** `DamageSupport.dealCreatureDamage` (and the combat pipeline) only *record*: marked damage (CR 704.5g), the `Permanent.damagedByDeathtouch` flag (CR 704.5h), loyalty removal for planeswalkers (CR 120.3c), or -1/-1 counters for infect/wither. The destruction itself happens exclusively in `StateBasedActionService.performStateBasedActions`, which runs after every resolution and combat damage step. Never re-check lethality (`isLethalDamage`/indestructible/regeneration) in a damage handler.
  - Rationale: a single `getEffectivePower` call with a manual guard is the historical source of "stuck game" bugs (attacker with negative effective power sent a negative damage total to the engine). The three-way split makes "signed stat" vs. "damage amount" a compile-time-visible distinction.

- Multi-step spell resolution with shared target:
  - chain effects in order with repeated `addSpellEffect(...)`
  - Example: `magical-vibes-card/c/src/main/java/com/github/laxika/magicalvibes/cards/c/Condemn.java`

- Spell that targets stack entries:
  - `target(new StackEntryPredicateTargetFilter(...)).addSpellEffect(new CounterSpellEffect())` if restricted
  - `addSpellEffect(new CounterSpellEffect())` if targeting any spell (no filter needed)
  - Spell targeting is computed from effects — no `setNeedsSpellTarget` call needed.
  - Example: `magical-vibes-card/t/src/main/java/com/github/laxika/magicalvibes/cards/t/Twincast.java`

- Static combat restriction on self:
  - `addStaticEffect(new CantBlockEffect())`
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SpinelessThug.java`

- Static "controller can't cast spells of specified types":
  - `addStaticEffect(new CantCastSpellTypeEffect(Set.of(CardType.CREATURE)))`
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SteelGolem.java`

- Aura with static effect:
  - Auras automatically derive that they NEED a target from `isAura()` — but NOT what they may target. Every aura MUST declare its oracle "Enchant X" line explicitly: `target(TargetFilters.creature())` for "Enchant creature" (swap the predicate for other enchant types); "Enchant player" auras use the Curse subtype or `setEnchantPlayer(true)`; only "Enchant permanent" needs no filter. Without the filter, every validation path (UI and AI) will attach the aura to any permanent, including lands. Guarded by `AuraEnchantTargetInvariantTest` (magical-vibes-card-data), which cross-checks every registered aura class against its oracle text.
  - Example: `magical-vibes-card/p/src/main/java/com/github/laxika/magicalvibes/cards/p/Pacifism.java`

- Aura with static + activated ability:
  - static enchanted effect + `addActivatedAbility(...)`
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/ShimmeringWings.java`

- ETB trigger + activated ability with additional cost:
  - add ETB effect + ability containing cost-like effect first, then outcome effect
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SiegeGangCommander.java`

- ETB target-opponent control handoff:
  - `setTargetFilter(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT), ...))`
  - `addTrigger(Triggers.enters(ObjectRelation.THIS), new TargetPlayerGainsControlOfSourceCreatureEffect())`
  - Targeting is computed from the ETB effect — no `setNeedsTarget` call needed.
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SleeperAgent.java`

- Composition before custom effect:
  - combine multiple existing effects in one ability/spell
  - Example: `magical-vibes-card/o/src/main/java/com/github/laxika/magicalvibes/cards/o/OrcishArtillery.java`

- Upkeep sacrifice-unless-discard (any card):
  - `addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(new DiscardEffect(1, Subjects.you()), prompt, new SacrificeSelfEffect()))` ("unless" is "you may … If you don't", CR 118.12a)
  - For a reflexive post-discard effect ("when you discard a card this way"), the may wraps `SequenceEffect.of(new DiscardEffect(1, you()), new ConditionalEffect(HappenedThisWay.discarded(), QueueReflexiveAbilityEffect.withEventValue(thenEffect, AmountThisWay.discardedManaValue())))`; `thenEffect`'s target filters read the discarded card's mana value as the event value (`PermanentManaValueAtMostEventValuePredicate`, Argentum Masticore).
  - Use `DiscardEffect.matching(1, Subjects.you(), filter)` to restrict to a kind of card
  - Example: `magical-vibes-card/r/src/main/java/com/github/laxika/magicalvibes/cards/r/RazormaneMasticore.java`

- Controller draw step may-trigger with targeting:
  - `addTrigger(Triggers.drawStep(ActivePlayer.YOU), new MayEffect(DealDamageEffect.toTargetCreature(N), "prompt"))`
  - `Triggers.drawStep(ActivePlayer.YOU)` fires only on the controller's draw step; use `Triggers.drawStep(ActivePlayer.ANY)` for all draw steps
  - Example: `magical-vibes-card/r/src/main/java/com/github/laxika/magicalvibes/cards/r/RazormaneMasticore.java`

- Opponent draw trigger:
  - use `addTrigger(Triggers.opponentDrawsCard(), DealDamageEffect.to(Subjects.targetPlayer(), N))` when the effect should hit the player who drew
  - Example: `magical-vibes-card/u/src/main/java/com/github/laxika/magicalvibes/cards/u/UnderworldDreams.java`

- Conditional self cast-cost reduction ("this spell costs {N} less to cast if …"):
  - wrap the single `ReduceOwnCastCostEffect` in a `ConditionalEffect`: `addStaticEffect(new ConditionalEffect(Conditions.anOpponentHasAtLeastMore(M, PermanentCount.creaturesYouControl()), new ReduceOwnCastCostEffect(new Fixed(N))))`
  - reuse an existing `Condition` (Metalcraft, ControlsPermanent, Conditions.anOpponentHasAtLeastMore(n, PermanentCount.creaturesYouControl()), Conditions.cardsLeftGraveyardThisTurnAtLeast(1), …); "for each …" reductions instead pass a counting `DynamicAmount` directly to `ReduceOwnCastCostEffect`. **Never add a per-variant `ReduceOwnCastCostIf*`/`Per*` record** — see `COST_MODIFICATION_HANDLERS.md`.
  - Example: `magical-vibes-card/a/src/main/java/com/github/laxika/magicalvibes/cards/a/AvatarOfMight.java`

- Attacker blocked-only-by-flying-or-subtype:
  - prefer composed permanent predicates on attacker: `addStaticEffect(new CanBeBlockedOnlyByFilterEffect(new PermanentAnyOfPredicate(List.of(new PermanentHasKeywordPredicate(Keyword.FLYING), new PermanentHasSubtypePredicate(CardSubtype.X))), "creatures with flying or Xs"))`
  - Example: `magical-vibes-card/e/src/main/java/com/github/laxika/magicalvibes/cards/e/ElvenRiders.java`

- Equipment with static keyword + evasion:
  - `addStaticEffect(new CantBeBlockedEffect())` + `addStaticEffect(new GrantKeywordEffect(Keyword.X, Subjects.attachedCreature()))` + equip ability
  - Example: `magical-vibes-card/w/src/main/java/com/github/laxika/magicalvibes/cards/w/WhispersilkCloak.java`

- Creature land (manland) — enters tapped, taps for mana, animates:
  - `addStaticEffect(new EntersTappedEffect())` + `addActivatedAbility(ManaAbilities.tapFor(...))` + `addActivatedAbility(new ActivatedAbility(false, cost, List.of(new AnimatePermanentsEffect(power, toughness, subtypes, keywords, color)), description))`
  - Example: `magical-vibes-card/f/src/main/java/com/github/laxika/magicalvibes/cards/f/FaerieConclave.java`

- Kindred Enchantment with ETB token creation + activated token ability:
  - `addTrigger(Triggers.enters(ObjectRelation.THIS), new CreateTokenEffect(N, tokenName, power, toughness, color, colors, subtypes))` + `addActivatedAbility(new ActivatedAbility(false, cost, List.of(new CreateTokenEffect(tokenName, power, toughness, color, colors, subtypes)), description))`
  - Example: `magical-vibes-card/c/src/main/java/com/github/laxika/magicalvibes/cards/c/ClachanFestival.java`

- Per-blocker trigger ("becomes blocked by a creature"):
  - `addTrigger(Triggers.becomesBlocked(), TriggerOptions.EACH_BLOCKER, effect)` — fires once per blocking creature
  - The multiplicity is the ability's option, not the effect's — keeps effects pure and reusable
  - Example: `magical-vibes-card/i/src/main/java/com/github/laxika/magicalvibes/cards/i/InfiltrationLens.java`

- One trigger for several permanents tapped as one event:
  - `addTrigger(Triggers.permanentYouControlBecomesTapped(), TriggerOptions.ONE_OR_MORE, effect)` ("whenever one or more creatures you control become tapped": `.withFilter(creature)`)
  - The tap-payment path brackets multi-permanent tap events so the registration fires once

- "Whenever one or more creature cards are put into your graveyard from anywhere":
  - `addTrigger(new TriggerCondition(Triggers.putIntoGraveyardFromAnywhere(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_OWN)), TriggerOptions.ONE_OR_MORE, effect)` — creature cards that die in one simultaneous batch share one trigger
  - Example: `magical-vibes-card/r/src/main/java/com/github/laxika/magicalvibes/cards/r/RobotDomination.java`

- "Whenever one or more lands enter under your control":
  - `addTrigger(new TriggerCondition(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL)), TriggerOptions.ONE_OR_MORE, effect)` — lands entering in one simultaneous event share one trigger, listed in `StackEntry.triggeringPermanentIds`
  - Example: `magical-vibes-card/m/src/main/java/com/github/laxika/magicalvibes/cards/m/MythweaverPoq.java`

- "Create a X token, a Y token, and a Z token" is one creation event (Esix, token doublers): use `new CreateTokenEffect(X...).withSimultaneousTokens(List.of(Y, Z))`, never separate `CreateTokenEffect`s (Mascot Exhibition, Bestial Menace)

- "Whenever you create one or more tokens" (a token-creation event, not an enter trigger):
  - `addTrigger(new TriggerCondition(Triggers.tokensCreated(filter, ObjectRelation.YOU_CONTROL)), TriggerOptions.ONE_OR_MORE, effect)` fires once per creation event and is neither doubled nor suppressed by Elesh Norn, Mother of Machines
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/StaffOfTheStoryteller.java`

- Predicate-based targeting:
  - prefer `setTargetFilter(new PermanentPredicateTargetFilter(...))` over ad-hoc `TargetFilter` permutations
  - compose with `PermanentAllOfPredicate`, `PermanentAnyOfPredicate`, and atoms like `PermanentIsCreaturePredicate`, `PermanentIsTappedPredicate`, `PermanentColorInPredicate`, `PermanentHasSubtypePredicate`, `PermanentHasSupertypePredicate`

- Flashback spell (cast from graveyard for alternate cost, then exile):
  - `addCastingOption(new FlashbackCast("{cost}"))` + normal effects/targeting
  - Variable counter costs use `new RemoveXCountersFromControlledPermanentsCastingCost(counterType, predicate)` in the `FlashbackCast` cost list; pass the selected permanent IDs through the flashback additional-cost selection field
  - For "Exile X [quality] cards from your graveyard" in the flashback cost, compose `new ManaCastingCost("{cost}")` with `new ExileXCardsFromGraveyardCastingCost(new CardColorPredicate(COLOR), "label")`; the graveyard cast path validates and pays the selected indices against the announced X
  - Card is cast as a spell from the graveyard (counterable, triggers "whenever you cast"), then exiled whether it resolves or fizzles
  - Distinct from graveyard activated abilities (which put ABILITIES on stack, not spells)
  - Example: `magical-vibes-card/a/src/main/java/com/github/laxika/magicalvibes/cards/a/AncientGrudge.java`
- Miracle spell (reveal on first draw, cast for miracle cost during trigger resolution):
  - `addCastingOption(new MiracleCast("{cost}"))` + normal effects (e.g. `ControllerExtraTurnEffect` + `ExileSpellEffect`)
  - Do **not** use `AlternateHandCast` — miracle cost is only available via the draw→reveal→trigger path
  - Example: `magical-vibes-card/t/src/main/java/com/github/laxika/magicalvibes/cards/t/TemporalMastery.java`

- Aftermath split (front half from hand; back half from graveyard only, then exile):
  - Front class: normal SPELL effects + `setBackFaceCard(new Back())` + `getBackFaceClassName()` (same DFC wiring as transform)
  - Back class (no `@CardRegistration`): its own SPELL effects + `addCastingOption(new FlashbackCast("{cost}"))` using the back half's mana cost
  - Do **not** put `FlashbackCast` on the front — that would allow casting the front half from the graveyard
  - Engine uses `Card.effectiveFlashbackCast()` / `graveyardCastHalf()` so GY cast pays the back cost, resolves the back effects/type, and exiles the parent card
  - Example: `magical-vibes-card/f/src/main/java/com/github/laxika/magicalvibes/cards/f/FarmMarket.java` (+ `cards/m/Market.java`)

- Alternate hand cast (non-mana alternate cost from hand):
  - `addCastingOption(new AlternateHandCast(List.of(new LifeCastingCost(N), new SacrificePermanentsCost(N, predicate))))`
  - `addCastingOption(new AlternateHandCast(List.of(new ExileCardsFromHandCastingCost(new CardColorPredicate(COLOR), "label"))))` — exile a matching card from hand rather than pay mana (Scars of the Veteran). Paid via cast-request `discardHandCardIndex`; multi-card costs use `discardHandCardIndices` alongside the first index (exiled, no discard triggers)
  - `addCastingOption(new AlternateHandCast(List.of(new ExileTopCardsFromGraveyardCastingCost(new CardColorPredicate(COLOR), "label", N))))` — exile the top N matching cards of **your graveyard** rather than pay mana (Spinning Darkness, `BLACK`/3). The cards are determined, not chosen: `SpellCastingService.findTopMatchingGraveyardCards` walks the graveyard from the top (the list's tail) and takes the first N matches, skipping non-matching cards. No cast-request payload, so — like evoke/prowl/overload — it must be forced explicitly via `TestCasts.playCardWithAlternateCost` (harness `castWithAlternateCost(player, cardIndex, targetId)`)
- Chosen graveyard-card alternate cost:
  - `addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{cost}"), new ExileCardFromGraveyardCastingCost(new CardTypePredicate(CardType.CREATURE), "creature"))))` — pay mana and exile a chosen matching card from your graveyard rather than pay the spell's mana cost. The choice is the cast's one `exileGraveyardCardIndices` entry in `PlayCardRequest` (harness `castCreatureWithGraveyardExile`)

- Emerge (sacrifice a creature; pay emerge mana cost reduced by its mana value):
  - `addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{cost}"), new SacrificePermanentsCost(1, PermanentIsCreaturePredicate())), true))` — trailing `true` = `reduceManaBySacrificedManaValue` (generic only)
  - Replaces normal mana cost; composed from `CastingCost` components (`LifeCastingCost`, `SacrificePermanentsCost`, `ManaCastingCost`, `TapUntappedPermanentsCost`, `ReturnPermanentsCost`, `ExileCardsFromHandCastingCost`, `ExileTopCardsFromGraveyardCastingCost`)
  - Example (sacrifice + life): `magical-vibes-card/d/src/main/java/com/github/laxika/magicalvibes/cards/d/DemonOfDeathsGate.java`
  - Example (mana + tap artifact): `magical-vibes-card/z/src/main/java/com/github/laxika/magicalvibes/cards/z/ZahidDjinnOfTheLamp.java`
  - Example (mana + return basic land — the Alara Reborn Borderposts): `magical-vibes-card/f/src/main/java/com/github/laxika/magicalvibes/cards/f/FieldmistBorderpost.java` uses `new ReturnPermanentsCost(1, new PermanentAllOfPredicate(List.of(new PermanentIsLandPredicate(), new PermanentHasSupertypePredicate(CardSupertype.BASIC))))`

- Prowl ("Prowl {cost}" — an alternate hand cost gated on combat damage):
  - `addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{cost}")), CardSubtype.X))` — the second arg makes it prowl, gating the alternate cost on "you dealt combat damage to a player this turn with a source that had one of this spell's creature types"; pass the card's printed creature types, the engine reads the spell's current ones. For "with a Faerie or Rogue" (multiple qualifying subtypes) pass `Set.of(CardSubtype.FAERIE, CardSubtype.ROGUE)` instead. Read from the controller's `DamageHistory` combat records to players (`DamageHistory.bySubtype`), checked by `CastingCostService.prowlConditionMet`.
  - Like evoke, it is a pure-mana alternate cost forced through a dedicated entry point (`TestCasts.playCardWithProwl` / harness `castWithProwl`); the availability gate runs in `SpellCastingService`.
  - A static "[filter] spells you cast have prowl {cost}" grant uses `GrantProwlToSpellsEffect`; the engine synthesizes the alternate cast from the spell's effective creature types.
  - A static "[filter] permanent spells you cast have evoke {cost}" grant uses `GrantEvokeToSpellsEffect` (its last argument says "from your hand"); the engine synthesizes the alternate cast and adds the standard evoke sacrifice ETB to the runtime card.
  - "When this creature enters, if its prowl cost was paid, [effect]": `addTrigger(Triggers.enters(ObjectRelation.THIS), TriggerOptions.DEFAULT.withInterveningIf(new CastForProwlCost()), innerEffect)` (Latchkey Faerie = `DrawCardEffect`). The prowl flag is stamped on the `StackEntry`/`Permanent` at cast/resolution and gated by `EtbEffectResolver` (unwrap when paid, drop otherwise — CR 603.4).
- Freerunning ("Freerunning {cost}" — an alternate hand cost gated on combat damage with an Assassin or commander): use `new AlternateHandCast(List.of(new ManaCastingCost("{cost}")), new Freerunning(), false)`. The condition reads the existing combat-damage source history and designated commander identities; cast it through `TestCasts.playCardWithAlternateCost` / harness `castWithAlternateCost`.
  - Example: `magical-vibes-card/k/src/main/java/com/github/laxika/magicalvibes/cards/k/KnowledgeExploitation.java`

- Blitz ("Creature spells you cast from your hand have blitz {cost}"): use `GrantBlitzToSpellsEffect("{cost}", new CardTypePredicate(CardType.CREATURE)).onlyFromHand()` (without it for "creature spells you cast"); the granted alternate cast adds haste, a next-end-step sacrifice, and draw on death to the runtime card.

- Overload ("Overload {cost}" — CR 702.96, RTR/GTC/GRN, e.g. Blustersquall, Vandalblast, Cyclonic Rift):
  - Two halves. The **cost** is a plain pure-mana alternate hand cast: `addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{cost}"))))` — same shape as evoke/prowl, so it replaces the mana cost and is forced through a dedicated entry point (`TestCasts.playCardWithOverload` / harness `castWithOverload(player, cardIndex)`; no target argument).
  - The **text change** ("replace all instances of 'target' with 'each'", CR 702.96a) is a `ConditionalReplacementEffect(new Overloaded(), printedTargetedEffect, massEffect)` added with `addSpellEffect`. Declare the printed targeting normally with `target(...)`; per CR 702.96b an overloaded spell chooses **no** targets, so the upgraded branch must be a non-targeting mass effect.
    - Blustersquall = `ConditionalReplacementEffect(new Overloaded(), new TapPermanentsEffect(Subjects.target()), new TapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(), new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(), new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))))))` + `target(TargetFilters.creatureAnOpponentControls())`.
  - `Overloaded` is the one `ConditionalReplacementEffect` condition whose branches differ in **target shape**, so `ConditionalReplacementEffect.targetSpec()` special-cases it and reports the *base* (printed) spec. The overload cast path instead resolves the wrapper away up front via `EffectResolution.resolveEffects(effects, kicked, overloaded, modeIndex)` before deciding whether a target is required, and stamps `StackEntry.overloaded` so the same swap happens again at resolution (`ConditionContext.overloaded()` → `ConditionEvaluationService`).
  - Like evoke and prowl, overload has **no websocket/UI path yet** — it is reachable from the engine and tests only. The AI never overloads.
  - Example: `magical-vibes-card/b/src/main/java/com/github/laxika/magicalvibes/cards/b/Blustersquall.java`

- Graveyard cast ("You may cast this card from your graveyard"):
  - `addCastingOption(new GraveyardCast())` — uses the card’s normal mana cost, no exile after resolution (unlike flashback)
  - `addCastingOption(new GraveyardCast(new Condition()))` — same permission, but only while the supplied condition is met (e.g. max speed)
  - Card goes to graveyard normally if it dies, allowing repeated graveyard casts
  - Can be combined with additional costs like `ExileCardsFromGraveyardCost`
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SkaabRuinator.java`
  - `new GraveyardCast("{cost}")` overrides the normal mana cost with an alternate one paid *rather than* the card's mana cost when cast from the graveyard ("by paying {W}{U}{B}{R}{G} rather than paying its mana cost"). Paid like a normal mana cost (no flashback mana restriction), as the cast's alternative cost (`HandAlternativeCost.Source.GRAVEYARD_CAST`); advertised via the same alternate string in `GameActionAvailabilityService`.
  - For "If you do, it enters with … counters" (i.e. only when cast from the graveyard), add `STATIC ConditionalEffect(new CastFromZone(Zone.GRAVEYARD), new EnterWithCountersEffect(...))`. The entering permanent carries its cast-from zone (`Permanent.castFromZone`, stamped in `StackResolutionService.resolveCreatureSpell`) so the as-enters replacement `applyEnterWithCounters` can gate on it.
  - Example (alternate cost + graveyard-only ETB counters): `magical-vibes-card/w/src/main/java/com/github/laxika/magicalvibes/cards/w/WorldheartPhoenix.java`

- Mutate ("Mutate {cost}"): `addCastingOption(AlternateHandCast.mutate("{cost}"))`, with `Triggers.mutates()` for "whenever this creature mutates". A card with only that trigger and no Mutate line (Zagoth Mamba, Mysterious Egg) gets no casting option. "You may cast this card from your graveyard using its mutate ability" adds `GraveyardCast.mutate("{cost}")` (Brokkos, Apex of Forever).

- Exile cast ("You may cast this card from exile"):
  - `addCastingOption(new ExileCast())` — uses the card's normal mana cost, card goes to graveyard normally after resolution
  - Can be combined with `GraveyardCast` for cards castable from both zones
  - Example: `magical-vibes-card/s/src/main/java/com/github/laxika/magicalvibes/cards/s/SqueeTheImmortal.java`

- Graveyard activated ability (pay mana from graveyard zone):
  - `addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, cost, List.of(effect), description))` — activated ability usable while card is in graveyard
  - Distinct from `Triggers.upkeep(ActivePlayer.YOU) from the graveyard` which is a triggered ability firing on upkeep
  - Blocked by Pithing Needle. Mana is paid on activation. Puts ACTIVATED_ABILITY on stack.
  - Example: `magical-vibes-card/m/src/main/java/com/github/laxika/magicalvibes/cards/m/MagmaPhoenix.java`

- Shuffle-into-library replacement effect ("if would be put into graveyard from anywhere, shuffle into library instead"):
  - `addStaticEffect(new ShuffleIntoLibraryReplacementEffect())` — listed by `OwnMoveReplacements`. Works for all zone transitions that route through graveyard: combat death, sacrifice, mill, discard, spell resolution. It is one of the outcomes chosen among when other replacements compete (CR 616.1).
  - Example: `magical-vibes-card/b/src/main/java/com/github/laxika/magicalvibes/cards/b/BlightsteelColossus.java`, `magical-vibes-card/l/src/main/java/com/github/laxika/magicalvibes/cards/l/LegacyWeapon.java`

- Discard-to-battlefield replacement effect ("if opponent causes you to discard this card, put it onto the battlefield instead"):
  - `addStaticEffect(new EnterBattlefieldOnDiscardEffect())` (a replacement effect of a static ability that functions in the hand, CR 113.6m; not a trigger) — checked in `CardChoiceHandlerService` during both self-discard-choice and revealed-hand-choice flows. Only applies when `gameData.discardCausedByOpponent` is true. ETB triggers still fire normally.
  - For the variant that enters with counters, use `new EnterBattlefieldOnDiscardEffect(CounterType.PLUS_ONE_PLUS_ONE, 2)`; the counters are applied during battlefield entry only for the discard replacement.
  - Example: `magical-vibes-card/o/src/main/java/com/github/laxika/magicalvibes/cards/o/ObstinateBaloth.java`

## Composing fused text from steps

Each instruction of the Oracle text is one verb with its subject ("Verbs and their subjects" in `EFFECTS_INDEX.md`). Text
that fuses instructions is several steps: a later step reads what an earlier one did from the resolution's step results
(`architecture/resolution.md`, "Resolution scratchpad"), never from state of its own.

Readers, and nothing else: the `Condition` `HappenedThisWay(kind)` ("if you do", "if a [kind] was … this way": `toA`, `toACard`,
`atLeast`, `drew()`, `sacrificed()`, `exiled()`, `discarded()`, `transformed()`, `removedCounters()`, ...); the `DynamicAmount`
`AmountThisWay(kind)` ("that many", "its power": `died()`, `matching(...)`, `controlledByYou()`, `destroyedManaValue()`,
`exiledCards()`, `noted()`, `keepingNegative()`, ...); the subjects `thisWay(kind[, filter])`, `playersThisWay(kind)` and
`cardsThisWay(kind[, filter])`. Reading follows CR 608.2c (instructions in written order) and CR 608.2h. A reflexive or delayed
ability made by a resolution carries that resolution's results (`StackEntry.readStepResults`).

Fused text becomes `SequenceEffect.of(first, second)` (or flat `addSpellEffect` calls on a plain spell), the second step reading the
first's result:

- "If you do" is gated on the first step having happened, read from its result: a `ConditionalEffect(HappenedThisWay(...), ...)`
  step (`SequenceEffect` has no gate of its own). "When you do" is reflexive (CR 603.12): check the Oracle text.
- "X and Y" in one sentence is often one event (one damage event, deaths together): `SequenceEffect.simultaneous` or the survivor's
  batch form, not two sequential steps.
- One target shared by the steps stays one entry target; with two targets, each step names its target group. The cast-time target
  prompt must not change.
- A trigger slot holds one effect, so a split on a trigger slot stays one `SequenceEffect`.
- The first step's handler must be one a later step may follow (`architecture/resolution.md`, "Only a step that finishes before the
  next one starts may be read"); if it isn't, the text needs its own record until that handler moves onto the step model.

Oracle wording and the steps it becomes:

- "If you do" → `ConditionalEffect(HappenedThisWay.x(), …)` after the step; "Otherwise" → the negated filter, not a `NotCondition`
  (which would also fire when nothing happened); "if you don't [draw] this way" → `NotCondition(HappenedThisWay.drew())`.
- "That many" / "its power" → `AmountThisWay(kind)`; "its controller" of what a step moved → `playersThisWay(kind)`; "it" / "that
  creature" after a step → `thisWay(kind[, filter])` or `cardsThisWay(kind[, filter])`.
- "[Sacrifice / exile] this unless you [discard / sacrifice] …" → `UnlessPaysEffect` with the ransom as a cost (CR 118.12a); "you may
  sacrifice N … If you do / Otherwise" → `MayEffect(SequenceEffect.of(SacrificePermanentsEffect(N, …),
  ConditionalEffect(HappenedThisWay.atLeast(SACRIFICE, N), X)), prompt, Y)`; "if you can't sacrifice" →
  `ConditionalEffect(NotCondition(sacrificed()), …)` after the step.
- "Sacrifice any number … draw that many" → `SacrificePermanentsEffect.anyNumber(filter, you())` + `AmountThisWay(SACRIFICE)`.
- "Exile target card from a graveyard. If it was a [type] card" → the exile + `HappenedThisWay.toACard(EXILE, filter)`.
- "[Another player] may play those cards" → `.playableBy(subject)`; "during your next turn" → `.until(DURING_YOUR_NEXT_TURN)` on the
  library-exile permission step.
- "Destroy target X and all other … that share a [quality] with it" → `allOf(target(), otherPermanentsSharing(target(), quality,
  filter))`.
- "For each permanent destroyed this way, its controller …" → `AmountThisWay(DESTROY)` with `died` / `matching` / `controlledByYou`, or
  the verb over `eachPlayer()` evaluated per player.
- "Note its power … that much" → `NoteAmountEffect` + `AmountThisWay.noted()`; a delayed ability keeps it
  (`TemporaryGlobalTriggeredAbility.keepingNotedAmount`).
- "Choose N target permanents, [verb] one of them at random" → `ChoosePermanentsEffect.atRandom(1, Subjects.allTargets(), label)` + the
  verb over `thisWay(CHOOSE)`; "the other" → the verb over `except(allTargets(), thisWay(CHOOSE))`.
- "Choose a creature type, [verb] for each permanent of it you control" → `ChooseSubtypeAtResolutionEffect` + the verb over
  `PermanentCount(PermanentHasTypeChosenThisResolutionPredicate, CONTROLLER)`; a chosen card type is `ChooseCardTypeAtResolutionEffect` +
  `CardHasCardTypeChosenThisResolutionPredicate`; "choose a number" is `ChooseNumberAtResolutionEffect` (sets X).
- "Put counters on a [permanent] you control. It becomes …" → `ChoosePermanentsEffect.exactly(1, controlledBy(you(), filter), label)` +
  the verbs over `thisWay(CHOOSE)`. Amass = that choice over Armies + `PutCountersEffect(thisWay(CHOOSE), …)` +
  `GrantStaticEffectToPermanentsEffect(GrantSubtypeEffect.adds(subtype), thisWay(CHOOSE))`.
- "Tap any number of untapped [f] you control" → `ChoosePermanentsEffect.anyNumber(controlledBy(you(), allOf(f,
  PermanentCanBecomeTappedPredicate)))` + `TapPermanentsEffect(thisWay(CHOOSE))` + the verb over `AmountThisWay(TAP)` / `thisWay(TAP)`.
- "Remove all [kind] counters from this. If no counters were removed" → `RemoveCountersEffect.allFromSelf(kind)` +
  `ConditionalEffect(NotCondition(HappenedThisWay.removedCounters()), …)`.
- "Reveal it; if X put it onto the battlefield, otherwise into your hand" → `SearchLibraryEffect(filter, REVEAL_ONLY, null, false)` +
  `PutCardsOntoBattlefieldEffect(cardsThisWay(SEARCH, X))` + `PutCardsIntoHandEffect(cardsThisWay(SEARCH, not X))` +
  `ShuffleLibraryEffect(false)`.
- "Seek N; put one onto the battlefield, the rest on the bottom" → `SeekLibraryEffect` + `ChooseCardEffect.oneOf(cardsThisWay(SEEK))` +
  mover + `PutCardsIntoLibraryEffect.onBottomInRandomOrder(except(cardsThisWay(SEEK), cardsThisWay(CHOOSE)))`; a choice among sought
  cards is hidden.
- "An opponent chooses one of the revealed cards" → `ChoosePlayerEffect.opponent()` + `ChooseCardEffect.oneOf(revealedThisWay(filter))
  .by(playersThisWay(CHOOSE))`; "the rest" is `revealedThisWay()` once the chosen card has moved.
- "Look at target player's hand. You may choose a card from it. If you do" → `ChooseCardsFromTargetHandEffect(... KEEP_IN_HAND, upTo,
  look)` + `ConditionalEffect(HappenedThisWay(CHOOSE), …)` over `cardsThisWay(CHOOSE)`.
- "Choose two target creatures controlled by the same player; that player sacrifices one" → `ChoosePermanentsEffect.exactly(1,
  allTargets(), label).chosenBy(controllerOf(allTargets()))` + `SacrificeSelfEffect(thisWay(CHOOSE), controllerOf(thisWay(CHOOSE)))`.
- "You may destroy target X. If you do" → `MayEffect(SequenceEffect.of(destroy, ConditionalEffect(TargetPermanentMatches(not
  indestructible), …)))`; "you may pay {c}. If you do, destroy … and …" has no gate (CR 118.12).
- "You may pay {X}. When you do, [ability reading X]" → `MayEffect(SequenceEffect.of(EachPlayerPaysAnyManaEffect.byYou(X_MANA),
  QueueReflexiveAbilityEffect.withEventValue(effect, manaPaid())))`.
- "If you haven't cast a spell this turn, you may cast … If you do, you can't cast additional spells" →
  `ConditionalEffect(NotCondition(Conditions.castSpellThisTurn()), CastCardEffect.of(…).ifCast(
  PlayerRestrictionEffect.thisTurn(you(), castingSpells())))`.
- "Return that card to its owner's hand at the beginning of the next end step" → `aboutCardAtNext(endStep(ANY), triggeringCards() |
  sourceCard(), PutCardsIntoHandEffect(same subject))`.
- A static "can't be blocked if [condition]" → `ConditionalEffect(condition, GrantEffectEffect(CantBeBlockedEffect, source()))`; a
  turn-limited static cost change → `ConditionalEffect(ControllerTurn(), …)`.
- Several targets in one triggered ability → plain `target(...)` groups plus `addTrigger(trigger, e1, e2)` with
  `registerEffectTargetIndex(e, group)` for each effect.

## Targeting checklist

- Targeting is computed automatically from effects — and from an activated ability's `TargetFilter` — for both spells (`Card`) and activated abilities (`ActivatedAbility`).
- Override `targetSpec()` on your effect record to return a non-NONE `TargetSpec` built from a `TargetPredicates` factory — `TargetSpec.harmful(TargetPredicates.creature())`, `benign(TargetPredicates.permanent())`, `harmful(TargetPredicates.anyTarget())`, `benign(TargetPredicates.spellOnStack())`, `benign(TargetPredicates.graveyardCard())`, etc. (`harmful` = damage/fight/destroy/exile/sacrifice; add a `PermanentPredicate` argument to narrow). This is the ONE targeting declaration; the deleted legacy `canTarget*` booleans derived from it. See `EFFECTS_INDEX.md` § "Effect targeting declarations" for the factory table and a worked example.
- `EffectResolution.needsTarget(card)`, `EffectResolution.needsSpellTarget(card)`, `EffectResolution.computeAllowedTargets(card)` compute spell targeting from effects. `ActivatedAbility.isNeedsTarget()` also considers the ability's `TargetFilter` and `isNeedsSpellTarget()` remains effect-derived.
- For kicker/modal spells, use `EffectResolution.resolveEffects(effects, kicked, modeIndex)` to get the resolved effect list before computing targets.
- For non-battlefield targets on stack entries, use `Zone` (`Zone.GRAVEYARD`, `Zone.STACK`), not `TargetZone`.
- Add `setTargetFilter(...)` (on Card) or pass a `TargetFilter` to the `ActivatedAbility` constructor when target legality is restricted.
- Cross-group target uniqueness: by default, all targets across target groups must be distinct (matching the common MTG "another target" pattern). When the card's oracle text does NOT say "another" and its target filters can overlap (e.g. "target creature" + "target Merfolk"), call `setAllowSharedTargets(true)` to allow the same permanent for different target groups (CR 114.6c). Example: `RiverHeraldsBoon` allows a Merfolk as both targets; `BloodFeud` uses the default (distinct) since it says "another target creature".
- Multi-zone targeting (spell + permanent): when a spell targets both a spell on the stack and a permanent (e.g. Lost in the Mist), chain both effects (`CounterSpellEffect` + `ReturnToHandEffect.target()`). The engine stores the spell target in `targetId` (Zone.STACK) and permanent targets in `targetIds`. Uses multi-zone fizzle logic: only fizzles when ALL targets become illegal. Cast in tests via `castInstant(player, cardIndex, spellTargetId, permanentTargetId)`.
- Multi-zone targeting (graveyard + permanent): when a spell targets both a card in a graveyard and a permanent (e.g. Yawgmoth's Vile Offering), declare one bound target group for each "target" of the text, in the text's order: `target(new GraveyardCardPredicateTargetFilter(predicate, scope)[, min, max]).addSpellEffect(ReturnCardFromGraveyardEffect.builder().targetGraveyard(true)...)` for the graveyard card and `target(filter[, min, max]).addSpellEffect(...)` for the permanent. A graveyard target left outside a group beside a target group can't be asked by a cast made step by step. Cast in tests via `castSorcery(player, cardIndex, List.of(graveyardCardId, permanentId))`.

## MayEffect lifecycle

`MayEffect(CardEffect wrapped, String prompt)` wraps an inner effect with a "you may" choice at resolution time. Understanding the lifecycle prevents unnecessary code-tracing:

### Flow for `Triggers.upkeep(ActivePlayer.YOU)` with `MayEffect`

1. **Trigger time**: `StepTriggerService` sees `MayEffect` in the upkeep effects → calls `gameData.queueMayAbility(card, controllerId, may, null, perm.getId())` which pushes a `StackEntry` with the `MayEffect` and `sourcePermanentId = perm.getId()`.
2. **Stack resolution**: `EffectResolutionService` encounters the `MayEffect` → dispatches to the `MayEffectHandler` in `normalfx` → sets `resolvingMayEffectFromStack = true` and adds a `PendingMayAbility`.
3. **Player prompt**: The system pauses, awaiting `MAY_ABILITY_CHOICE` input from the controller.
4. **Player responds**: `MayAbilityHandlerService.handleResolutionTimeMayChoice()` sets `resolvedMayAccepted = true/false`.
5. **Re-entry**: `EffectResolutionService` re-runs the same effect index. Now `resolvedMayAccepted != null`:
   - **Accepted**: unwraps to `may.wrapped()` and resolves the inner effect via its handler.
   - **Declined**: skips the effect entirely.

### Test pattern for MayEffect upkeep triggers

```java
// 1. Set up permanent on battlefield
// 2. Advance to upkeep
advanceToUpkeep(player1);
// 3. Resolve stack → MayEffect prompts
harness.passBothPriorities();
assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
// 4. Accept or decline
harness.handleMayAbilityChosen(player1, true);  // or false to decline
// 5. Inner effect now resolves (may trigger further interaction)
```

### Usage on cards

```java
.addTrigger(Triggers.upkeep(ActivePlayer.YOU), 
        new MayEffect(new YourInnerEffect(), "Do the thing?"))
```

`MayEffect` works the same way in any triggered ability (`Triggers.enters(ObjectRelation.THIS)` and the rest): the "you may" is asked as the ability resolves.

## When a new effect is actually required

Create a new `CardEffect` record only if both are true:
- behavior cannot be represented by existing effect composition
- behavior cannot be represented by existing target filter + existing effects

Then do all of:
- Add effect record in `magical-vibes-domain/src/main/java/com/github/laxika/magicalvibes/model/effect/`
  - If it targets, override `targetSpec()` (left at `NONE`, the cast path checks no target type: the Fireball-burns-a-Plains bug) to return a non-NONE `TargetSpec` (a `TargetPredicates` factory + `harmful` flag + optional `PermanentPredicate`; see `EFFECTS_INDEX.md`). This drives `EffectResolution.needsTarget()`/`needsSpellTarget()` computation, the cast-time type check, and the `targetsPlayer` flag in `CardViewFactory`.
- Add a handler in `magical-vibes-engine/.../service/effect/normalfx/`:
  ```java
  @Component
  @RequiredArgsConstructor
  public class YourNewEffectHandler implements NormalEffectHandlerBean {
      private final YourDomainSupport support; // inject *Support or services as needed

      @Override
      public Class<? extends CardEffect> handledEffect() {
          return YourNewEffect.class;
      }

      @Override
      public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
          var e = (YourNewEffect) effect;
          // handler body
      }
  }
  ```
  Add the `@Component` handler in `service/effect/normalfx/`. Spring auto-discovers it via `GameEngineConfig`; card tests and MCTS simulation reuse the same graph through `GameTestEngineContext` / `HeadlessSimulationContext`.
- For static/continuous effects, create a `@Component` implementing `StaticEffectHandlerBean` in `service/effect/staticfx/`. See **STATIC_EFFECT_HANDLERS.md** for naming, self vs non-self handlers, and registration details.
- For cast-cost modifiers (cost reductions/taxes), create a `@Component` implementing `CostModificationHandlerBean` in `service/cast/costmod/`. See **COST_MODIFICATION_HANDLERS.md** for the `onSpellItself` (spell-carried) vs battlefield-permanent split, scoping via `CostModificationSource`, and registration. `CastingCostService` is the single source of truth — never re-add `instanceof` cost chains in `GameActionAvailabilityService`/`SpellCastingService`.
- Foretell special-action modifiers use `ForetellCostReductionEffect` and its `CostModificationHandlerBean`; route both the action-cost preview/payment and any-player-turn permission through `CastingCostService`.
- Structural targeting (category + predicate) needs NO validator — the `targetSpec()` interpreter handles it. Add a `@ValidatesTarget`-annotated method under `service/validate/` (see `EFFECTS_INDEX.md` target validator map) ONLY as an escape hatch for a non-structural rule the spec cannot express (opponent-relation, controller/owner compare, chosen-source, null-target tolerance) — and still declare the structural `targetSpec()`:
  ```java
  @ValidatesTarget(YourNewEffect.class)
  public Optional<GameText> validateYourNewEffect(TargetValidationContext ctx) { ... }
  // or with typed effect access:
  @ValidatesTarget(YourNewEffect.class)
  public Optional<GameText> validateYourNewEffect(TargetValidationContext ctx, YourNewEffect effect) { ... }
  ```
  It returns why the target isn't legal, empty when it is, and never throws for an illegal target. Use `TargetValidationService` helper methods: `checkTargetChosen()`, `checkBattlefieldTarget()`, `checkCreatureTarget()`, `checkTargetPlayer()`. Shroud, hexproof, protection and "can't be the target of" are not theirs: `TargetabilityService` answers those for every target.
- If the effect fits an AI-scored family, implement the matching **capability interface** in `model/effect/` (`DamageDealingEffect`, `RemovalEffect`, `ManaProducingEffect`, `CardDrawingEffect`, `LifeGainEffect`, `TokenCreatingEffect`, `CreatureBoostEffect`, `StaticCreatureBoostEffect`, `KeywordGrantingEffect`, `ControlStealingEffect`, `CounterSpellingEffect`, `RegenerationEffect`) so the AI reads a FACT about it instead of `instanceof`-ing the concrete type. Implementations return existing record components — purely additive. See `EFFECTS_QUICK_REFERENCE.md` § "Capability / marker interfaces". Do not reach for a new concrete-effect `instanceof` outside `service/effect/**` / `service/validate/**` — it is unenforced now, but still the pattern these interfaces replace.
- If Scryfall returns a new subtype or keyword, add it to `CardSubtype` / `Keyword` and bump `StoredSet.CONVERSION_VERSION`: sets are stored already mapped, so without the bump the stored card still lacks it.
- If the effect needs a new view flag, update `CardView` / `CardViewFactory` and the frontend `Card` interface in `websocket.service.ts`.
- Update the relevant `agent-docs/` files so the new effect is discoverable.
- Add test coverage for normal path + invalid/fizzle path if applicable, and for the new behavior of any service you extended that has unit tests

## When a new PermanentPredicate is required

Create a new predicate only when the targeting condition cannot be expressed by existing predicates or their compositions (`AllOf`, `AnyOf`, `Not`). Check **PREDICATES_REFERENCE.md** first.

Then do all of:

1. **Create predicate record** in `magical-vibes-domain/src/main/java/.../model/filter/`:
   ```java
   public record YourNewPredicate() implements PermanentStatePredicate {
   }
   ```
   Add constructor parameters only if the predicate needs static values (e.g. `(int maxPower)`). Dynamic predicates that read game state at evaluation time typically have no parameters.
   The base interfaces (`PermanentPredicate`, `CardPredicate`, `StackEntryPredicate`, `PlayerPredicate`, `TargetFilter`) are **sealed** — add your new record to the `permits` clause of the interface it implements. A permanent predicate implements the family of what it looks at (`PREDICATES_REFERENCE.md`, "Families of permanent predicates"), not `PermanentPredicate` itself.

2. **Add evaluation logic** in its family's evaluator (`PermanentStatePredicateEvaluator`, ... in `magical-vibes-engine/.../service/filter/`), which `PredicateEvaluationService.matchesPermanentPredicate()` asks; a card predicate's is in `CardPredicateEvaluator`, a stack entry predicate's in `StackEntryPredicateEvaluator`:
   - The switch is exhaustive over the sealed hierarchy, so after step 1 the file **fails to compile until you add a case** — a missing evaluation is a compile error, never a silent `false`
   - Add a new `case YourNewPredicate p ->` arm (search for `case PermanentPowerAtMostPredicate` to see examples)
   - Use `filterContext.gameData()`, `filterContext.sourceControllerId()`, `filterContext.sourceCardId()`, `filterContext.xValue()` as needed
   - Delegate to `GameQueryService` for engine-computed state (effective power/toughness, changeling-aware keywords, animation-aware `isCreature`)
   - Add the import at the top of the file

3. **Update agent-docs**:
   - Add the predicate to `PREDICATES_REFERENCE.md` in the appropriate section
   - Add the predicate to `ACTIVATED_ABILITY_GUIDE.md` if it's relevant to ability targeting
   - Add an oracle text mapping in `ORACLE_TEXT_EFFECT_MAP.md` if applicable
   - Add a card pattern entry in `CARD_PATTERN_INDEX.md`

## Lombok conventions

Domain model classes use Lombok `@Getter`/`@Setter`. Access fields via `getFieldName()`, not `fieldName()`. For example:
- `ActivatedAbility` → `ability.getEffects()`, `ability.getDescription()`, `ability.getManaCost()`
- `Card` → `card.getActivatedAbilities()`, `card.getSpellEffects()`, `card.getStaticEffects()`, `card.getTriggeredAbilities()`, `card.getName()`
- `Permanent` → `perm.getAttachedTo()`, `perm.isTapped()`, `perm.getCard()`
- `StackEntry` → `entry.getSourcePermanentId()`, `entry.getTargetId()`, `entry.getControllerId()`

Records (effect classes, predicates, filters) use Java record accessors: `effect.powerBoost()`, `filter.predicate()`.

## Resolution handler templates

Normal stack-resolution handlers live in `service/effect/normalfx/` as `@Component` classes implementing `NormalEffectHandlerBean`. Inject `GameQueryService`, `GameLogService`, and the relevant `*Support` class for the domain.

When adding a new effect that operates on the enchanted creature (for aura abilities):

```java
@Component
@RequiredArgsConstructor
public class YourEnchantedCreatureEffectHandler implements NormalEffectHandlerBean {
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return YourEnchantedCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // 1. Find the aura permanent via sourcePermanentId
        Permanent auraPerm = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (auraPerm == null) {
            return;
        }

        // 2. Find the enchanted creature via attachedTo
        UUID enchantedId = auraPerm.getAttachedTo();
        if (enchantedId == null) {
            return;
        }

        Permanent enchantedCreature = gameQueryService.findPermanentById(gameData, enchantedId);
        if (enchantedCreature == null) {
            return;
        }

        // 3. Apply effect to enchantedCreature

        gameLogService.append(gameData, GameLog.builder()
                .card(entry.getCard())
                .text(" affects ")
                .card(enchantedCreature.getCard())
                .text(".")
                .build());
    }
}
```

When adding a simple targeted effect:

```java
@Component
@RequiredArgsConstructor
public class YourTargetEffectHandler implements NormalEffectHandlerBean {
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return YourTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent target = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (target == null) {
            return;
        }

        // Apply effect to target

        gameLogService.append(gameData, GameLog.builder()
                .card(entry.getCard())
                .text(" affects ")
                .card(target.getCard())
                .text(".")
                .build());
    }
}
```

## Writing a new "look at top N cards" effect

"Look at top N" effects use handlers in `normalfx/` with shared helpers in `LibraryRevealSupport`. Use this template when creating a new variant:

```java
@Component
@RequiredArgsConstructor
public class YourLookAtTopEffectHandler implements NormalEffectHandlerBean {
    private final LibraryRevealSupport libraryRevealSupport;
  // inject SessionManager, CardViewFactory, etc. as needed

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return YourLookAtTopEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (YourLookAtTopEffect) effect;
        // 1. Take cards from top of library (broadcastLook=true logs "looks at the top N cards")
        TopCardsResult result = libraryRevealSupport.takeTopCardsFromLibrary(gameData, entry, e.count(), true);
        if (result == null) return;  // empty library — already logged
        // ... filter, present LibrarySearchParams choice, reorder remainder via libraryRevealSupport
    }
}
```

**Key helpers** (public on `LibraryRevealSupport`):
- `takeTopCardsFromLibrary(gameData, entry, count, broadcastLook)` → removes cards from top, returns `TopCardsResult(controllerId, topCards, playerName)` or `null` if empty.
- `reorderRemainingToBottom(gameData, controllerId, cards)` → if 1 card, puts directly on bottom; if >1, begins `LIBRARY_REORDER` interaction.

**LibrarySearchDestination options**: `HAND`, `BATTLEFIELD`, `BATTLEFIELD_TAPPED`, `TOP_OF_LIBRARY`, `GRAVEYARD`, `EXILE`, `KEEP_IN_LIBRARY` (later steps move the found cards), etc.

**Test flow** for the complete interaction:
```java
harness.passBothPriorities();                                    // effect resolves
assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
harness.getGameService().handleLibraryCardChosen(gd, player1, 0);  // choose first match (or -1 to decline)
assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
harness.getGameService().handleLibraryCardsReordered(gd, player1, List.of(0, 1, 2, ...));  // order remaining
```

## "Shares a creature type" pattern

When comparing creature types between two objects (permanents, cards, or a mix), use this Changeling-aware pattern from `BoostBySharedCreatureTypeEffectHandler` (Coat of Arms):

```java
// For permanents on the battlefield:
List<CardSubtype> typesA = new ArrayList<>(permanentA.getCard().getSubtypes());
typesA.addAll(permanentA.getTransientSubtypes());
boolean aIsChangeling = permanentA.hasKeyword(Keyword.CHANGELING);

// For cards NOT on the battlefield (library, hand, graveyard):
List<CardSubtype> typesB = cardB.getSubtypes();
boolean bIsChangeling = cardB.getKeywords().contains(Keyword.CHANGELING);

// Shares a creature type?
boolean sharesType = (aIsChangeling && (bIsChangeling || !typesB.isEmpty()))
        || (bIsChangeling && !typesA.isEmpty())
        || typesA.stream().anyMatch(typesB::contains);
```

**Why three conditions**:
1. A is Changeling (has all types) → shares with anything that has types
2. B is Changeling (has all types) → shares with anything that has types
3. Normal overlap check

**Permanent vs Card**: Permanents can gain subtypes and keywords from continuous effects, so ask the layered queries (`GameQueryService.getEffectiveSubtypes`, `hasKeyword(gameData, permanent, …)`). Cards in non-battlefield zones only have their printed subtypes/keywords.

## Transform DFC checklist

1. **Back face class** — Create `BackFaceName.java` in the appropriate `cards/{letter}/` package. No `@CardRegistration`. Add only engine logic (activated abilities, effects). Scryfall auto-loads metadata.
2. **Front face class** — Create `FrontFaceName.java` with `@CardRegistration`. In constructor:
   - Instantiate back face: `setBackFaceCard(new BackFaceName());` — do **not** copy `getSetCode()`/`getCollectorNumber()` onto it. The printing identity does not exist yet inside the constructor; `CardPrinting.createCard()` stamps both faces afterwards.
   - Add front face abilities/effects
   - Override `getBackFaceClassName()` returning `"BackFaceName"`
3. **Transform trigger** — Choose the right pattern:
   - Werewolf: `addTrigger(Triggers.upkeep(ActivePlayer.ANY), TriggerOptions.DEFAULT.withInterveningIf(new NoSpellsCastLastTurn()), wrapped)` (front) / `withInterveningIf(new TwoOrMoreSpellsCastLastTurn())` (back)
   - Life threshold: `ConditionalEffect(Conditions.lifeAtLeast(N), TransformSelfEffect())` or `ConditionalEffect(Conditions.lifeAtMost(N), MayEffect(TransformSelfEffect(), "..."))`; on an "At the beginning of …, if …" ability the condition is the option `TriggerOptions.DEFAULT.withInterveningIf(condition)` instead (Arguel's Blood Fast)
   - Every player's life: `addTrigger(Triggers.upkeep(ActivePlayer.YOU), TriggerOptions.DEFAULT.withInterveningIf(Conditions.eachPlayer(Conditions.lifeAtMost(N))), TransformSelfEffect())` (Cryptolith Fragment)
   - Counter threshold: `PutCountersEffect.onSelf(type)` then `ConditionalEffect(Conditions.countersOnSourceAtLeast(N, type), SequenceEffect.of(RemoveCountersEffect.allFromSelf(type), new TransformSelfEffect()))` (a `MayEffect` around the sequence for "you may"; Treasure Map)
   - Creature count: `ConditionalEffect(Conditions.controlsAtLeast(N, PermanentIsCreaturePredicate), TransformSelfEffect())`
   - Activated ability: `ActivatedAbility(tap, null, List.of(TransformSelfEffect()), "...")` with optional subtype restriction
   - Inline conditional: chain effects in activated ability list, e.g. `[GainLifeEffect(1), ConditionalEffect(Conditions.lifeAtLeast(30), TransformSelfEffect())]`
4. **Tests** — See TEST_RECIPES.md "Transform DFC" recipe

### Transform card template

```java
@CardRegistration(set = "SET", collectorNumber = "NUM")
public class FrontFace extends Card {
    public FrontFace() {
        setBackFaceCard(new BackFace());

        // Front face abilities here
    }

    @Override
    public String getBackFaceClassName() {
        return "BackFace";
    }
}
```

```java
public class BackFace extends Card {
    public BackFace() {
        // Back face abilities here
    }
}
```

## ConditionalEffect context reference

Which engine layers support each condition. Check this before using a conditional in a new context. "Trigger Time" means the condition works as a triggered ability's intervening "if" or event condition, written as `TriggerOptions.DEFAULT.withInterveningIf(condition)` / `withEventCondition(condition)`, never as a `ConditionalEffect` around the effects. A condition that is part of the trigger event — "whenever this and at least two other creatures attack", "whenever you attack with three or more creatures", "attacks while saddled", "attacks a battle / an opponent / the monarch", "whenever all non-Wall creatures you control attack" — is `TriggerOptions.DEFAULT.withEventCondition(condition)`, judged only as the ability triggers; `withInterveningIf` is only for an "if" that immediately follows the trigger condition (CR 603.4), checked again as the ability resolves. So is a condition on which the ability exists (a Class's level, a solved Case, a Siege's mode, an unlocked door). `ConditionalEffect(condition, effect)` is the "if" of an effect, checked only as the effect resolves. A triggered ability's intervening "if" ("When/Whenever/At [trigger event], if [condition], [effect]", CR 603.4) is never a `ConditionalEffect`: write it as `TriggerOptions.DEFAULT.withInterveningIf(condition)`, which the stack door checks as the ability triggers and wraps around its effects to check again as it resolves; a condition of the trigger event is `withEventCondition(condition)` (CR 603.2). An "if" anywhere else in the text ("draw a card if …", "Then if …", "If …, instead …") is a `ConditionalEffect`.

| ConditionalEffect | Static | Effect Resolution | Trigger Time |
|---|---|---|---|
| `ConditionalEffect(Conditions.lifeAtLeast(threshold), wrapped)` | yes | yes | - |
| `ConditionalEffect(Conditions.energyAtLeast(threshold), wrapped)` | - | yes | - | controller has at least N energy counters; an optional energy payment is `UnlessPaysEffect.youMayPay(new PayEnergyCost(N), effect)` |
| `ConditionalEffect(Conditions.lifeAtMost(threshold), wrapped)` | - | yes | yes (upkeep) |
| `ConditionalEffect(Conditions.eachPlayer(Conditions.lifeAtMost(threshold)), wrapped)` | - | yes | yes (upkeep) | "if each player has N or less life" (Cryptolith Fragment, 10) |
| `ConditionalEffect(Conditions.gainedLifeThisTurn(), wrapped)` | yes | yes | yes (end step) |
| `ConditionalEffect(new PlusOnePlusOneCounterPutOnCreatureThisTurn(), wrapped)` | yes | yes | - | controller put a +1/+1 counter on a permanent while it was a creature this turn; the event remains true if that permanent later leaves, loses its counters, or stops being a creature |
| `ConditionalEffect(Conditions.damageDealtToYouThisTurnAtLeast(n), wrapped)` | - | yes | yes (end step) | "if you were dealt N or more damage this turn" (Boarded Window, 4) — sums `DamageHistory` damage to the controller, any source |
| `ConditionalEffect(new Metalcraft(), wrapped)` | yes | yes | yes (graveyard upkeep) |
| `ConditionalEffect(new Morbid(), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(Conditions.creatureDiedUnderYourControlThisTurn(), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(Conditions.anOpponent(Conditions.creatureDiedUnderYourControlThisTurn()), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(Conditions.cardsLeftGraveyardThisTurnAtLeast(1), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(new DidntActivateLoyaltyAbilityThisTurn(), wrapped)` | - | yes | yes (controller end step) | controller activated no planeswalker loyalty ability this turn (The Chain Veil) — reads `ActivationHistory`, whose event is emitted as the ability is activated |
| `ConditionalEffect(new Kicked(), wrapped)` | - | yes | - |
| `ConditionalReplacementEffect(new ControlledMountAsCast(), base, upgraded)` | - | yes | - | cast-time snapshot for "if you controlled a Mount as you cast this spell"; the snapshot is retained even if the Mount leaves before resolution |
| `ConditionalReplacementEffect(new ControlledModifiedCreatureAsCast(), base, upgraded)` | - | yes | - | cast-time snapshot for "if you controlled a modified creature as you cast this spell"; the snapshot is retained even if the creature leaves before resolution |
| `ConditionalEffect(new NotKicked(), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(new Raid(), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(new SelfDealtDamageThisTurn(n), wrapped)` | - | yes | yes (end step) | source has dealt **n or more** damage this turn to *any* recipient — players, planeswalkers, battles, creatures; combat and noncombat alike (Chandra, Fire of Kaladesh). Sums `DamageHistory` records by the source, combat and noncombat. Damage dealt earlier in the same resolution already counts |
| `ConditionalEffect(new SelfDealtDamageToCreatureThisTurn(), wrapped)` | - | yes | yes (end step) | source dealt actual damage to another creature this turn, including a creature that later left the battlefield; combat and noncombat damage are tracked separately from player damage |
| `ConditionalEffect(new NotCondition(new SourceHasDealtDamage()), wrapped)` | yes | yes | - | source has not dealt damage since it became this game object; use for conditional static abilities such as Palladia-Mors's hexproof. `SourceHasDealtDamage.combat()` counts only combat damage (Ruric Thar). The damage source record is persistent for the permanent object and is not cleared at turn cleanup |
| `ConditionalEffect(new SelfDealtDamageToOpponentThisTurn(), wrapped)` | - | yes | yes (end step) | source dealt damage to an opponent of its *current* controller this turn (Whirling Dervish) — reads player recipients in `damageRecipientsBySource`, including noncombat damage |
| `ConditionalEffect(AmountComparison.atLeast(new DamageDealtToSourceThisTurn(), 1), wrapped)` | - | yes | yes (end step) | source was dealt damage this turn, combat or not (Wall of Resistance); pass a positive minimum to require N or more damage (Rushing-Tide Zubera) — sums `DamageHistory` records dealt to the source |
| `ConditionalEffect(new Equipped(), wrapped)` | yes | yes | - |
| `ConditionalEffect(new Enchanted(), wrapped)` | yes | yes | - |
| `ConditionalEffect(Conditions.aurasOnSourceAtLeast(minimum), wrapped)` | - | yes | yes (end step) | counts Auras attached to the source permanent |
| `ConditionalEffect(new ControlsAnotherPermanent(filter), wrapped)` | yes | yes | - |
| `ConditionalEffect(new ControlsPermanent(filter), wrapped)` | yes | yes | yes (attack) |
| `EnchantedPermanentConditionalEffect` | yes | - | - |
| `ConditionalEffect(Conditions.controlsAtLeast(n, filter), wrapped)` | - | yes | yes (attack, upkeep, end step) | attack-time count gates are checked when attackers are declared and the surviving effect is unwrapped |
| `ConditionalEffect(Conditions.controlsNoOther(filter), wrapped)` | - | yes | yes (upkeep) |
| `ConditionalEffect(new PlayerMeets(CountScope.ATTACHED_CONTROLLER, false, Conditions.controlsAtMost(0, AllOf(filter, Not(PermanentIsHostOfSourceAuraPredicate)))), wrapped)` | yes | yes | - | same as above but relative to the controller of the permanent the source Aura/Equipment is attached to, excluding that permanent (Predator's Gambit "as long as its controller controls no other creatures"); never met while the source is unattached |
| `ConditionalEffect(new NoSpellsCastLastTurn(), wrapped)` | - | yes | yes (each upkeep) |
| `ConditionalEffect(new TwoOrMoreSpellsCastLastTurn(), wrapped)` | - | yes | yes (each upkeep) |
| `ConditionalEffect(new ActivationCount(threshold, abilityIndex), wrapped)` | - | yes | - |
| `ConditionalEffect(new DidntAttack(), wrapped)` | - | yes | yes (end step) |
| `ConditionalEffect(Conditions.noCreaturesAttackedThisTurn(), wrapped)` | - | yes | yes (end step) | global turn condition; any player's attack makes it false |
| `ConditionalEffect(new CameUnderControlThisTurn(), wrapped)` | yes | yes | - | source is still summoning sick (came under your control this turn); usually wrapped in `NotCondition` |
| `ConditionalEffect(new SourceEnteredBattlefieldThisTurn(), wrapped)` | yes | yes | - | source entered the battlefield this turn (asks `EntryHistory`, survives control changes unlike `CameUnderControlThisTurn`); Fungus Elemental gate |
| `ConditionalEffect(new PermanentLeftBattlefieldUnderYourControlThisTurn(), wrapped)` | yes | yes | - | a permanent you controlled left the battlefield this turn; bounce, exile, graveyard, and library moves count while phasing and control changes do not |
| `ConditionalEffect(new AllOf(List.of(a, b, ...)), wrapped)` | yes | yes | yes (end step) | compound intervening-if — met only when every inner condition holds (Erg Raiders: `DidntAttack` + `NotCondition(CameUnderControlThisTurn)`) |
| `ConditionalEffect(new AnyOf(List.of(a, b, ...)), wrapped)` | yes | yes | yes (ETB) | compound intervening-if OR — met when at least one inner condition holds (Desert's Hold: `ControlsPermanent(DESERT)` or `Conditions.cardsInGraveyardAtLeast(1, DESERT)`) |
| `ConditionalEffect(new AttacksAlone(), wrapped)` | - | yes | yes (attack) |
| `TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(minimumAttackers))` | - | - | yes (attack) | "with N or more creatures", "this and at least N-1 other creatures": the trigger event's attacker count |
| `ConditionalEffect(Conditions.attackersExactly(attackerCount), wrapped)` | - | yes | yes (attack) | exact declared attacker count, snapshotted when the attack trigger is collected |
| `TriggerOptions.DEFAULT.withEventCondition(Conditions.attackedWith(predicate))` | - | yes | yes (attack) | "whenever you attack with your commander"; an event fact, so as an intervening "if" ("if a Pirate and a Vehicle attacked this combat") its wrapper comes off once judged. "Whenever one or more [filter] you control attack" is `Triggers.youAttack().withFilter(predicate)` instead |
| `ConditionalEffect(Conditions.cardsInGraveyardAtLeast(threshold, filter), wrapped)` | yes | yes | yes (upkeep) | counts **nontoken** cards only — a token that reaches a graveyard ceases to exist, so it can never be one of the "N or more … cards". Mortal Combat: `(20, new CardTypePredicate(CardType.CREATURE))` + `WinGameEffect()` |
| `ConditionalEffect(new SourceCardInGraveyard(), wrapped)` | - | yes | yes (graveyard triggers) | intervening-if for abilities that trigger from a graveyard ("... if this card is in your graveyard, ..."): true while the source card object is still in its controller's graveyard, in the incarnation it had as the ability triggered (the stack entry keeps it, CR 400.7). Vengeful Pharaoh. `SourceCardInGraveyard.yours()` also asks that it be the controller's graveyard, for a permanent they may not own (Antique Collector) |
| `ConditionalEffect(new SourceCardSuspended(), wrapped)` | - | yes | yes (suspended-card triggers) | intervening-if for abilities that require the source card to remain exiled with a positive time-counter entry. Curse of the Cabal |
| `ConditionalEffect(new CardsAboveSelfInGraveyard(threshold, filter), wrapped)` | - | yes | yes (graveyard upkeep) | source's controller graveyard is ordered; counts filter-matching cards positioned *above* self (higher index). Nether Shadow: `(3, new CardTypePredicate(CardType.CREATURE))` |
| `ConditionalEffect(new CardDirectlyAboveSelfInGraveyard(filter), wrapped)` | - | yes | yes (graveyard upkeep / graveyard end step) | like the above but matches only the single card *immediately* above self in the ordered graveyard. Krovikan Horror: `new CardTypePredicate(CardType.CREATURE)` |
| `ConditionalEffect(Conditions.cardsInLibraryAtLeast(threshold), wrapped)` | - | yes | yes (upkeep) |
| `ConditionalEffect(Conditions.cardsInHandAtLeast(threshold), wrapped)` | - | yes | yes (upkeep) |
| `ConditionalEffect(new SourceIsTapped(), wrapped)` | - | yes | - | intervening-if "if this permanent is tapped" — reads `source.isTapped()`. Mana Vault's `Triggers.drawStep(ActivePlayer.YOU)` ability, authored with `TriggerOptions.DEFAULT.withInterveningIf(new SourceIsTapped())`, deals 1 damage to controller only while tapped |
| `ConditionalEffect(new SourceStartedTurnUntapped(), wrapped)` | - | yes | - | intervening-if "if this permanent started the turn untapped" — reads the source's status before its controller's untap step; use for Rasputin Dreamweaver's upkeep trigger |
| `ConditionalEffect(new SourceIsCreature(), wrapped)` | - | yes | - | intervening-if "if this permanent is a creature" — reads the source's effective creature type |
| `ConditionalEffect(new SourceIsToken(), wrapped)` | - | yes | - | intervening-if "if this permanent is a token" — reads `source.getCard().isToken()`. Wrap in `NotCondition` for Progenitor Mimic's "if this creature isn't a token" |
| `ConditionalEffect(new NotCondition(inner), wrapped)` | as `inner` | yes | as `inner` | negated intervening-if ("When this enters, if you control no face-down permanents" — Glitch Interpreter); it is an ETB trigger-time gate exactly when `inner` is. A negated condition that is not right after the trigger event ("…, you lose 3 life if you don't control a Demon" — Raving Oni-Slave) must use `ConditionalEffect` |
| `ConditionalEffect(new SourceAttackingPlayer(), wrapped)` | - | yes | - | "whenever this creature attacks a player" (not a planeswalker or battle): a condition of the trigger event, so Master of Cruelties' "attacks a player and isn't blocked" is `Triggers.attacksUnblocked()` with `TriggerOptions.DEFAULT.withEventCondition(new SourceAttackingPlayer())` |
| `ConditionalEffect(new SourceIsAttacking(), wrapped)` | yes | - | - | "as long as this creature is attacking" — reads `source.isAttacking()`. Thorned Moloch STATIC first strike |
| `ConditionalEffect(new SourceIsAttackingOrBlocking(), wrapped)` | yes | - | - | "unless it's attacking or blocking" — reads the source's current combat flags. Tromokratis's conditional hexproof |
| `ConditionalEffect(new SourceAttackedThisTurn(), wrapped)` | yes | - | - | "as long as this permanent attacked this turn" — reads the source's turn attack record, so the condition remains true after combat. The Lunar Whale |
| `new ExertAsItAttacksEffect(new NotCondition(new SourceExertedThisTurn()))` | yes | - | - | "if this creature hasn't been exerted this turn, you may exert it as it attacks" — reads `KeywordActionHistory.exerted` (every exert path emits the exert event); the condition is judged as the creature attacks, and the exert choice is made then, off the stack. Combat Celebrant |
| `ConditionalEffect(Conditions.defendingPlayer(Conditions.poisonCountersAtLeast(1)), wrapped)` | - | yes | - |
| `ConditionalEffect(Conditions.permanentsEnteredThisTurnAtLeast(n, filter), wrapped)` | - | yes | - | Permanents that entered under the controller's control; `Conditions.targetPlayer(...)` around it for "that player" of a trigger event (Tunnel Ignus), `AmountComparison.atLeast(new PermanentsEnteredBattlefieldThisTurn(filter, CountScope.ANY_PLAYER), n)` for an unqualified "a permanent entered" |
| `ConditionalEffect(new ControllerTurn(), wrapped)` | yes | - | - |
| `ConditionalEffect(new ControllerMainPhase(), wrapped)` | - | yes | - | source/controller is the active player during precombat or postcombat main |
| `ConditionalEffect(new NotControllerTurn(), wrapped)` | yes | - | - |
| `ConditionalEffect(Conditions.anOpponent(new ControlsPermanent(filter)), wrapped)` | yes | yes | - |
| `ConditionalEffect(Conditions.permanentsOnBattlefieldAtLeast(1, filter), wrapped)` | yes | - | - |
| `ConditionalEffect(Conditions.activePlayer(new ControlsPermanent(filter)), wrapped)` | - | yes | yes (each-player upkeep) | "if **that player** controls a [filter]" on `Triggers.upkeep(ActivePlayer.ANY)`, authored as the option `TriggerOptions.DEFAULT.withInterveningIf(...)` — scoped to `gameData.activePlayerId`, not the source's controller (Urborg Stalker). Checked as intervening-if in `StepTriggerService` and re-checked at resolution |
| `ConditionalEffect(new SelfHasKeyword(keyword), wrapped)` | yes | - | - |
| `ConditionalEffect(new TopCardOfLibraryColor(color), wrapped)` | yes | - | - |
| `ConditionalEffect(new BlockedByMinCreatures(minBlockers), wrapped)` | yes | - | - |
| `ConditionalEffect(new SourceBlocksWithAtLeastAndOnlyMatchingBlockers(minimumBlockers, blockerPredicate), wrapped)` | - | yes | yes (block) | retains the blocked attacker as trigger context, counts its complete blocking group, and requires every blocker to match the supplied predicate |
| `ConditionalEffect(Conditions.anOpponent(Conditions.poisonCountersAtLeast(1)), wrapped)` | yes | - | - |

**Key:** "yes" = supported; "-" = not supported. If you need a conditional in a context marked "-", you must add a handler in the corresponding service (`staticfx` `StaticEffectHandlerBean`, `EffectResolutionService.evaluateCondition()`, or `StepTriggerService`).

## Quick anti-patterns

- Adding new effect records for simple two-step effects that already compose.
- Skipping target filters when oracle text requires constraints.
- Adding frontend/view changes for pure engine-only behavior that already serializes correctly.

