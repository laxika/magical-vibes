# Mana units plan (refactors-to-do.md entry 67)

Working plan for re-modelling `ManaPool` as mana units. Each step is done by one agent, reviewed, committed and
pushed. This file is deleted in the last step.

## Rules facts (verified with the rules MCP, 2026-12-15)

- CR 106.6: a restriction or rider is a property of the mana and doesn't change its type. Its Doubling Cube example
  says mana *added by doubling* is unrestricted ("{R}{G} of which can be spent on anything"). The engine's
  `DoubleManaPoolEffect` already adds plain mana; keep it that way.
- CR 106.6a: a replacement effect that increases production gives every produced mana the same restrictions and
  riders; a delayed "when this mana is spent" trigger is one per mana.
- CR 106.13: Drain Power moves mana keeping its producers, restrictions and riders (`ManaPool.addManaFrom`).
- CR 609.4b: "spend mana as though it were mana of any color/type" only changes how a cost may be paid, not the
  mana. It is a payment permission, not a property of mana.
- CR 601.2h: the player pays the total cost. The engine chooses the mana automatically (unchanged by this plan).

## Target model

- `ManaUnit(color, restriction, riders, provenance, expiry)`: an immutable record (domain, `model/`). The pool is a
  count per unit (a multiset, e.g. `LinkedHashMap<ManaUnit, Integer>`); equal units are interchangeable. A field
  that needs identity carries it (the spell-cast trigger's source id, the exiled card's id).
  - `restriction`: a `ManaRestriction` (or `null`/`NONE` for unrestricted). In the end it is a predicate over what
    is being paid for, parameterized (`Spells(CardPredicate, CastCondition)`, `Abilities(AbilityKind,
    CardPredicate source)`, `AnyOf`, `Not`, `Payments(CostShape)`, ...), not one record per card. Cards keep
    static factories so card classes barely change.
  - `riders`: `Set<ManaRider>` (haste, uncounterable, counters, riot, copy, ...); usually empty.
  - `provenance`: what produced the mana (snow, cave, desert, Treasure, artifact source, basic land, multicolored
    source, legendary source, creature, life-loss ability, spell-cast-trigger source id).
  - `expiry`: `STEP` (empties at each step/phase end), `END_OF_COMBAT`, `END_OF_TURN`.
- `ManaSpendContext`: built once per payment by the engine: spell or ability, the spell's card and cast facts
  (kicked, X, zone/method cast from, commander, face-down, ...), the ability's kind and source, plus the spending
  permissions (CR 609.4b). The engine evaluates each restriction present in the pool against it (with
  `PredicateEvaluationService` for card predicates) and hands the domain solver only which unit kinds it accepts,
  so `ManaCost` needs no engine services.
- Solver (domain): a min-cost flow from unit kinds to cost symbols. Edge where the restriction accepts the payment,
  the color can pay the symbol (spending permissions included), the symbol's source requirement holds ({S},
  creature-only, basic-land-only, legendary-source) and any symbol scope holds (colored symbols only, X only).
  Preference (cost): rider fires for this payment < narrower restriction < unrestricted < rider can't fire; ties by
  expiry, shortest-lived first. Result `ManaPayment` lists the spent units; riders and "mana spent from a snow /
  Treasure / creature source" facts are read from it, not from before/after pool diffs.
- Public read API `get(color)`, `getTotal()` stays throughout. Bucket getters used by tests may stay as thin views
  over the units until the last step decides their fate.

## Steps

Each step deletes the stores it migrates (and their `promoted…` twins, promote/restore pairs, clamps, and
before/after diffs), with the rules behaviour unchanged unless a bug is found (then fixed, tested and reported).

1. **Foundation + expiry.** `ManaUnit`, the multiset store replacing the plain `pool` map, copy/merge/clear/drain
   over units, `ManaPoolTest`. Expiry family: `persistentMana`, `combatMana` (powerstone's persistent bucket moves
   in step 6).
2. **Provenance.** `snowMana`, `caveMana`, `desertMana`, `treasureMana`, `artifactSourceMana`, `basicLandMana`,
   `multicoloredSourceMana`, `legendarySourceMana`, `creatureMana`, `spellCastTriggerMana`, `lifeLossAbilityMana`.
   Fixes `remove(color)` lowering every tag of that colour independently (a snow {G} and a Treasure {G}: spending
   one {G} clears both tags). Spent-unit records replace the before/after diffs.
3. **`ManaSpendContext` + solver.** Replace `ManaCost`'s greedy core and its boolean-flag overloads' internals with
   the solver; buckets not yet migrated are still promoted into plain units around it.
4. **Riders.** haste ×3 (`hasteGrantingMana`, `permanentHasteGrantingMana`, `subtypeHasteGrantingMana`),
   `uncounterableGrantingMana` (+ `spentUncounterableGrantingMana`), counters ×4 (`additionalCounterGrantingMana`,
   `nonHumanAdditionalCounterGrantingMana`, `creatureAdditionalCounterGrantingMana`,
   `commanderCounterGrantingMana`), `riotGrantingMana`, copy (`copyGrantingMana`, `spentCopyGrantingMana`,
   `copyGrantingManaHeldBack`), and the restriction+rider combos `uncounterableLegendarySpellMana`,
   `uncounterableSubtypeCreatureMana`.
5. **Spells vs abilities.** `spellOnlyMana`, `abilityOnlyMana`, `spellProhibitedMana`, `powerUpAbilityOnlyMana`,
   `landAbilityOnlyMana`, `commanderOnlyMana` (+ promoted twins).
6. **Artifact.** `artifactOnlyColorless`, `artifactOnlyMana`, `artifactSpellOnlyMana`/`Colorless`,
   `artifactAbilityOnlyMana`/`Colorless`, `artifactSpellOrAbilityOnlyMana`, `nonartifactSpellProhibitedMana`,
   `powerstoneOnlyColorless`, `persistentPowerstoneOnlyColorless`, `myrOnlyColorless` (+ promoted twins).
7. **Card characteristics.** creature, creature without abilities, blue creature, noncreature, creature or
   enchantment, creature-source creature spell, creature spell or ability, creature ability, instant/sorcery
   (colorless + colored), instant/sorcery or Class level (+ its flag), instant/sorcery or subtype, `restrictedRed`,
   legendary spell (colorless + colored), exactly three colors, multicolored, monocolored, colorless spell,
   colorless spell or permanent ability, colored spell without X, devoid, mana value ≥ 4, ≥ 5 or X, creature spell
   mana value ≥ 4 or X.
8. **Subtype.** `subtypeCreatureMana`, `subtypeOrLegendaryCreatureMana`, `subtypeSpellOrAbilityMana`,
   `anyZoneAbilitySourceSubtypes`, `subtypeSetSpellOrAbilityMana`, `subtypeSpellOnlyMana`,
   `subtypeCreatureSourceSpellOrAbilityMana`, `subtypeOrPlaneswalkerSpellMana`, `colorlessSubtypeSpellOrAbilityMana`,
   `partySpellOrAbilityMana`.
9. **Cost shape.** X cost (colorless + colored), X spell, `kickedOnlyGreen`, `kickedOnlyMana`, kicked or
   instant/sorcery (colorless + colored + its two flags), colored cost only (mana + colorless), cumulative upkeep
   (colorless + colored).
10. **Cast zone / method.** flashback, graveyard, non-hand (+ ability-prohibited), non-owned, outside starting deck,
    exiled card (by id), exiled spell, foretell (colorless + colored), foretell or instant/sorcery, disturb or
    instant/sorcery (+ promoted twins and the `…State`/`…PaymentState` records).
11. **Face-down / Rooms.** face-down spells or turn face up, face-down spells or turn creatures face up, enchantment
    or Room unlock or turn face up, Room spells or unlocks, turn permanents face up.
12. **Spending permissions leave the pool** for `ManaSpendContext` (CR 609.4b): `whiteSpendableAsRed`,
    `whiteSpendableAsAnyColor`(+`WithoutRestriction`), `allManaSpendableAsAnyColor`,
    `blueSpendableAsAnyColorForActivatedAbilities`, `allManaSpendableAsAnyColorForActivatedAbilities`,
    `snowManaSpendableAsAnyColor`.
13. **Cleanup.** Delete the boolean-flag `canPay`/`pay` overloads and any promote/restore left, decide the bucket
    getters' fate, update `agent-docs` (casting-stack topic, `ManaRestriction` Javadoc), remove entry 67 and this
    file.

## Ledger

(Filled in by the orchestrator after each step: commit, what moved, bugs found, follow-ups.)

- **Step 1.** `ManaUnit(color, expiry)`, `ManaExpiry`, package-private `ManaUnitStore` (insertion-ordered multiset;
  `spend` takes shortest-lived first, oldest first within an expiry, and throws when the colour is short instead of
  going negative). `pool`, `persistentMana`, `combatMana` deleted; `clearPersistentMana`/`clearCombatMana` shorten
  the expiry to `STEP` so the next drain empties it. Spend order changed from combat → step → turn to step → combat →
  turn (better automatic choice, not a rules fix). `ManaUnitStore.count(color, expiry)` builds a key: must filter
  once units gain fields.
- **Step 2.** `ManaProvenance(Set<ManaSourceTrait>, spellCastTriggerSourceId)` on `ManaUnit`; 11 tag stores deleted.
  Spend logs (`beginSpendLog`/`endSpendLog` → `ManaPayment`, nestable) replace the before/after diffs
  (`SpellCastingService.recordSpentManaSources`). Default spend order: shortest expiry, then tagged before plain,
  creature/life-loss/kept traits last, oldest first. {S} payments use `keepingForLater(SNOW)`. Bug fixed: spending
  one of a snow {U} and a Treasure {U} cleared both tags (`BergStriderTest`). Gap until steps 5–11: mana in a
  restricted bucket has no unit, so its provenance is dropped (a Cave's restricted mana isn't Cave mana spent,
  snow-sourced restricted mana can't pay {S}); restore it as each bucket becomes units. Tag wrappers
  (`addSnowManaTag`, `addCreatureMana`, ...) remain for ChoiceHandlerService, AiManaManager, the harness.
- **Step 3.** `ManaPaymentSolver` (package-private; max flow to check, min-cost flow to pay, {2/W}-style hybrids
  split outside the network) replaces `ManaCost`'s greedy core (4.5k → 2.6k lines, 44 methods deleted, no pool
  copies). `ManaSpendContext(Purpose, source card, Bucket set, subtypes, AnyManaSpending)`; the 54 boolean-flag
  overloads remain and build a context. Restricted buckets are ranked solver supplies; most promote/restore pairs
  remain (only colorless-spell-or-permanent-ability became a direct supply). Fixes: exact payment (greedy {S}/hybrid
  starvation, {2/W}); CR 609.4b mana spent as though another colour stays its colour (Soul Burn under Lattice);
  restricted colorless mana pays {C}; permissions apply to restricted mana; multi-{X} abilities no longer multiply
  the additional cost. Speed unchanged. Restricted mana as units deferred to step 4.
- **Step 4.** `ManaUnit(color, restriction, riders, provenance, expiry)`; sealed `ManaRider` (Haste, CantBeCountered,
  AdditionalCounter, CommanderCounters, Riot, Copy). Engine `ManaSpendRules`: restriction acceptance per spell
  (`ManaRestriction.SpellRestriction.spellPredicate`), rider firing, riders applied from the spent `ManaPayment`.
  `ManaSpendContext.acceptedRestrictions`; firing preference sits on the pool (`setFiringRiders`) while the legacy
  overloads remain. Migrated: the 12 rider stores, legendary-spell and subtype-creature buckets (with their
  uncounterable combos). Fixes: Carnelian Orb's haste reads effective subtypes (changelings); Cavern of Souls' flag
  no longer leaks onto a later spell; riot on the non-hand path; Delighted Halfling's mana keeps its rider when made
  colorless (CR 106.6a). Rider mana that can't fire is spent last. Follow-ups: non-copy riders apply only on
  `payManaCostFromPool`/`paySpellManaCostFromNonHandZone` (other paths, e.g. MayCastHandlerService, lose them as
  before); `GameActionAvailabilityService` still on legacy overloads (step 13).
- **Step 5.** `ManaPaidFor` (Spell, Ability(source, permanent, ACTIVATED|POWER_UP), SpecialAction, ResolutionCost,
  Other) and `ManaPaymentPredicate` (Spells(CardPredicate), CommanderSpells, Abilities(kind, PermanentPredicate),
  SpecialActions, ResolutionCosts, AnyOf, Not); `ManaRestriction.UnitRestriction` (payments, riders, applyTo).
  `ManaSpendRules.accepts/acceptedFor/contextFor/openPayment` (a payment acceptance opened on the pool for one
  payment). Migrated: spell-only, commander-only, ability-only, spell-prohibited, power-up, land-ability (+ promoted
  twins). Spell-only mana is a restricted unit, no longer in `get()`/`getTotal()`. Fixes: spell-only mana paid
  special actions and resolution costs; the resolution "can still pay" check and ability availability counted
  spell-only mana; Sunken Citadel's Cave provenance is back. Follow-ups: `OTHER` payments (combat taxes such as
  Propaganda in CombatAttackService) are judged as spells, so spell-only mana still pays them (pre-existing; the
  call sites must say what they pay for); AwardRestrictedManaEffectHandler, AwardManaToActivePlayerEffectHandler,
  AddRestrictedManaWhenLandTapped add restricted mana without provenance; `getPersistentMana` counts only
  unrestricted units.
- **Step 9.** Cost-shape family (15 stores, the two Volshe pool flags, `Bucket.KICKED`) are units. Kicked is judged by
  ManaSpendRules from `ManaPaidFor.Spell.kicked`; {X} costs and cumulative upkeep by the pool from the `ManaCost`
  (`ManaSpendContext.CostShape`, `ManaPaymentPredicate.acceptsCost`; predicates `AllPayments`, `KickedSpells`,
  `CostsWithX`, `CumulativeUpkeepCosts`); Jegantha's mana is `UnitRestriction.coloredSymbolsOnly()` (solver
  `Scope.COLORED_SYMBOLS`). Fixes: Jegantha's mana paid {S}/{L} (generic per its ruling); recolouring kept no
  restriction (CR 106.6); the kicker payment skipped the unused spell-cost reduction when kicked mana was in the pool;
  Volshe reads effective types; `getTotalAllMana` double-counted colorless X-spell mana. Follow-ups: legacy
  `kickedOnlyGreenContext` parameter (step 13); kicked mana from any-colour choices has no provenance.
- **Step 11.** `ManaPaidFor.Spell(card, faceDown)` (face-down characteristics, CR 708.4); `SpecialAction(kind
  OTHER|TURN_FACE_UP|UNLOCK_DOOR, permanent, FaceUpCost MORPH|DISGUISE|MANIFESTED_MANA_COST|CLOAKED_MANA_COST)`;
  predicates `FaceDownSpells`, `TurnFaceUp(costs, PermanentPredicate)`, `UnlockDoors`. The five face-down/Room
  buckets are units. GameService opens SpecialAction payments for unlock and turn face up. Fixes: Qarsi Deceiver's
  mana paid a cloaked card's disguise cost (CR 701.58d); face-down casts judged by face-down characteristics for every
  unit restriction; Tin Street Gossip's face-up mana checks the permanent is a creature. Follow-ups: the non-hand
  face-down path's other promotions and riders still read the real card (CR 708.4).
  Merge note: `ManaPaidFor.Spell(card, faceDown, kicked, xValue)` (no two-argument constructor; `Spell.kicked(card, k)`,
  `Spell.of(card, kicked, xValue)`, `ManaSpendRules.faceDownSpell`).
- **Step 7.** Card-characteristics family (~110 ManaPool members) are units: spell predicates over effective
  characteristics with the announced X (`ManaPaidFor.Spell` xValue, CR 202.3e); `AbilityKind.CLASS_LEVEL`;
  `ManaPaymentPredicate.CreatureSourceAbilities`; `MonocoloredSpells(CardColor)` per unit colour;
  `GameActionAvailabilityService.withSpellPaymentOpen` judges a spell's affordability against restricted units.
  Bucket constants RESTRICTED_RED, CREATURE_SPELL, MANA_VALUE_AT_LEAST_FOUR, COLORLESS_SPELL_OR_PERMANENT_ABILITY
  deleted; INSTANT_SORCERY stays as foretell/disturb staging (step 10). Fixes: "abilities of creature sources"
  (Shang-Chi, Gwenna: cards in hand too) vs "abilities of creatures" (Tazri, Lukka: battlefield only), CR 109.2;
  mana value with X judged with the announced X; effective types/colours; a kicker and other parts of the total cost
  accept every restricted unit the spell meets (CR 601.2f); other SpellTypes combinations no longer turn into plain
  mana; Geosurge red pays {R/P} without the lend/return hack. Follow-ups: dead legacy positional flags and
  `colorlessPermanentContext` (step 13); `PlainSource.CREATURE` (Myr Superion) excludes restricted units.
  Merged after 9 and 11: one open payment per spell payment carrying kicked and X; alternative-cost payments now
  open one too (restricted units weren't accepted there); `withSpellPaymentOpen` is the single helper for
  affordability and the view. Follow-up: the kicker payment opens with X 0.
- **Step 8.** Subtype family (9 stores) are units. `SubtypeSpellsOrAbilities(Set<CardSubtype>, anyZoneSources)`,
  `EquipmentSpellsOrEquipAbilities` (`AbilityKind.EQUIP`, CR 702.6a), `SubtypeCreatureSourceSpellsOrAbilities`;
  `ManaPaymentPredicate.SourceAbilities(PermanentPredicate, CardPredicate)`; `ManaPaidFor.ability(Permanent,
  ActivatedAbility)` picks the kind; subtype choice is `ChoiceContext.SubtypeSpellOrAbilityManaChoice`. Fixes (CR
  109.2): "[type] source" wordings (Avengers Tower, Brotherhood HQ, Ixalli's Lorekeeper, Jasmine Dragon Tea Shop,
  Woodland Weavemaster, Discreet Retreat, Villainous Hideout, Secluded Courtyard) pay abilities of cards in any zone;
  "abilities of [type]s" (Smokebraider, Primal Beyond, Eldrazi Temple, ...) only permanents; effective subtypes;
  class levels judged as CLASS_LEVEL in availability; The Ringhart Crest with no chosen type still pays legendary
  creature spells; subtype-choice mana keeps provenance. Follow-ups: legacy subtype parameters on ManaCost overloads,
  dead ManaColorChoice components, fold `CreatureSourceAbilities` into `SourceAbilities` (step 13).
- **Step 10.** Cast zone/method family are units: `ManaPaidFor.Spell` gains `CastFacts(zone, CastMethod
  NORMAL|FLASHBACK|DISTURB)`, derived from the cast in progress by `ManaSpendRules.castFacts` (and applied by
  `acceptedFor` to a hand-default `Spell`); foretelling is a `SpecialAction(FORETELL)` payment (CR 116.2h). Predicates
  `SpellsCastFrom(zone, yours)`, `FlashbackSpells`, `DisturbSpells`, `ForetellSpells`, `Foretelling`, `OwnedSpells`,
  `StartingDeckSpells`, `CardSpell(UUID)`, `AllOf`. 13 ManaCost graveyard/flashback/foretell/disturb methods and
  Bucket INSTANT_SORCERY/FLASHBACK deleted. Fixes: Altar of the Lost pays any spell with flashback cast from any
  graveyard (ruling); Lord of the Forsaken/Rootcoil Creeper only your graveyard; Karolina, Heartwood Crafter,
  Archaeomancer's Spade mana also pays special actions and resolution costs (Oracle: only "can't be spent to cast
  spells from your hand"); Karfell/Niko foretell mana judged as a real foretell payment. Follow-up: 12 test-only view
  getters.
- **Step 6.** Artifact family (13 stores, Bucket ARTIFACT/ARTIFACT_ABILITY/MYR/POWERSTONE) are units.
  `ArtifactSpells(artifactSources)`, `ArtifactSpellsOnly`, `ArtifactAbilities(artifactSources)`,
  `ArtifactSpellsOrAbilities`, `NonartifactSpellsProhibited` (= Powerstone's unit restriction; Karn's persisting
  Powerstone mana is END_OF_TURN expiry), `SubtypeSpells` (Myr Reservoir). Restricted supplies group units ignoring
  expiry and spend the soonest-expiring first. `promoteSpecialActionMana` only opens an acceptance. Fixes: "abilities
  of artifact sources" mana (Steelswarm Operator, Oaken Siren, Cargo Ship, Fabrication Foundry) pays abilities of
  artifact cards in any zone (CR 109.2), "abilities of artifacts" (Soldevi Machinist, Myr Reservoir) only
  permanents; artifact restrictions judge a face-down spell by its face-down characteristics (CR 708.4).
  Follow-ups: rename promote/restoreSpecialActionMana; overlapping getter views (Powerstone vs nonartifact-prohibited).
  Layered last: `SourceAbilities(PermanentPredicate, CardPredicate)` is the only source predicate (`CreatureSourceAbilities` and
  step 6's `SubtypeSpells` folded in); ManaCost has no bucket supplies left and `ManaSpendContext.Bucket` is empty.
- **Step 12.** Spending permissions are `ManaSpendPermissions` in `ManaSpendContext`, worked out per payment by
  `ManaSpendRules.permissionsFor` (the payer's own for every payment; perpetual, battlefield, library-top and
  `GameData.castSpendPermissions` (`allowForCast`) for spells; a source's own for its abilities); the solver reads them
  only from the context. ManaPool's 7 flags are gone; until the legacy overloads go, the pool holds one `OpenPayment`
  (acceptance + permissions), and payments with nothing open go through `ManaSpendRules.withPermissions` /
  `addPermissions` / `openedForQuestion`. `ManaSpendContext.Bucket` deleted. Fixes (CR 609.4b): cast-scoped
  permissions (Hostage Taker, exile/graveyard grants, Xanathar, perpetual) no longer leak onto later payments; the
  payable-abilities list sees Sunglasses/Celestial Dawn/False Dawn and source permissions; the payer's permissions
  reach every colored cost (madness, miracle, unless-pays, delayed-trigger costs such as Quenchable Fire, free-cast
  extras). Follow-ups: the AI's affordability checks open no permissions (needs `ManaSpendRules` in the AI, on copied
  pools); combat taxes bypass `ManaCost` (direct pool removal); move firing riders off the pool and delete the
  `OpenPayment` slot once every call passes a context.
- **Step 13a, part A.** Every payment says what it pays for: combat taxes are `ManaPaidFor.CombatCost` (CR 508.1h,
  509.1d) paid through `ManaCost` by `CombatAttackService.canPayCombatMana`/`payCombatMana`; `ManaPaidFor.Other` is
  deleted and Purpose OTHER accepts no restricted mana. Non-copy riders are collected from the units spent under a
  spell payment (`ManaPool.spentSpellRiderMana`) and applied once at `SpellEvents.cast` (CR 601.2i, 106.6a), judged
  by face-down characteristics when cast face down; the kicker payment carries its X. Effect-added restricted mana
  records provenance (`ManaAbilityManaSupport.provenanceOf`). CREATURE/BASIC_LAND source filters spend restricted
  units the payment accepts. Fixes: spell-only mana no longer pays attack/block taxes; Powerstone/Thran Turbine mana
  and Lattice/Celestial Dawn permissions apply to them; riders of mana spent on kicker/alternative costs apply;
  Myr Superion accepts restricted creature mana and creature-trigger mana (ruling).
- **Step 13a, part B.** The legacy payment API is gone: ManaCost's flag/restriction-set overloads and `legacy*`
  (2521/122 -> 1844/81 lines/public methods), the pool's `OpenPayment` slot, firing-rider state and
  promote/restore (ManaPool 1655/197 -> 1561/189). Every payment builds its context with `ManaSpendRules.contextFor`,
  which carries purpose, source, acceptance, permissions and firing riders. The AI judges payments with contexts on
  the pool it reads (`AiManaManager` takes `ManaSpendRules`; strategies use `AiGameActions.manaSpendContext`). Spell
  rider mana is kept per card id and forgotten when a cast begins, is undone (CR 734.1) or the step's mana empties
  (CR 106.4). Rider citations are CR 106.6. Leftovers: dead `ManaColorChoice` components (need a builder first);
  HardAi may-ability affordability, SpellEvaluator's estimated X, the planechase roll and the free-cast kicker
  (`Spell(null)`) use plain or purpose-only contexts.
