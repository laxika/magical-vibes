# The CR 613 Layer System (`model/layer`)

> `STATIC` in this file means a static ability (CR 113.3d), written `addStaticEffect(e)`, or
> `target(f).addStaticEffect(e)` for an Aura's enchant ability. It functions from the zones its effect's
> rule names (`CardEffect.staticAbilityZones()`): the battlefield, the stack for kicker, buyback, gift,
> "can't be countered" and "costs less to cast", the hand for splice, mulligan-time actions and opening-hand
> actions (`MayEffect(PregameChoiceEffect)`), and the graveyard for dredge. "Enters with" and "as this enters"
> abilities (CR 614.1c) are static abilities too, never `Triggers.enters(ObjectRelation.THIS)`. An ability that states its
> zones, such as Eminence, is written `addStaticEffect(AbilityZones.of(...), e)`. In a token's or a
> copy's ability list it is `StaticAbility.of(e)`, next to `new TriggeredAbility(Triggers.x(), e)` for
> a trigger. Readers use `getStaticEffects()`.

A question about a permanent that is entering (is it a creature, what are its types, has it lost its abilities) is asked with `GameQueryService.withEnteringPermanent`, or a shorthand of it (`entersAsCreature`, `entersWithCardType`, `hasLostPrintedAbilitiesAsEntering`): in a temporary layered board with the permanent in it, which is neither on the live battlefield nor cached (§10). What would apply to it applies, its own static abilities included (CR 614.12), so Humility suppresses its own enters-tapped and enters-with-counters abilities; but nothing counts it, so Heliod with four other white devotion enters as no creature.

Dependency-trial operations for granted abilities use their effect and cost values, rather than allocation identity: handlers may construct equivalent ability objects independently in each trial. Materialized control-Aura effects retain the Aura's attachment timestamp so simultaneous attachment order is preserved.

**Summary for card-implementation sessions.** Continuous effects are resolved by a
whole-battlefield CR 613 layered pass, not stored on permanents: `LayerSystemService` builds one
`CharacteristicState` per permanent and applies every continuous effect — the static abilities (`getStaticEffects()`)
plus `GameData.floatingEffects` — in layer (L1 copy → L2 control → L3 text → L4 types →
L5 colors → L6 abilities → 7a-7d P/T), CDA-first, timestamp (CR 613.7), and dependency
(CR 613.8, layers 4-6) order; `PermanentFinisher` turns a finished state into the permanent's
`StaticBonus` ("the static-bonus assembly" below) and adds layers 7a, 7c and 7d. Every query and view asks for it with
`GameQueryService.computeStaticBonus`, for a permanent off the battlefield too (below). The finished
board is memoized per `GameData` behind a structural fingerprint (§10) — extend
`computeBoardFingerprint` if the pass starts reading a new input. Rules for new code: register
every new static effect type in `LayerClassifier` (`LayerClassifierTest` enforces it); ask
characteristics via `GameQueryService` with a `GameData` (never `Permanent` fields directly);
every effect a resolution makes is a floating effect with a `Duration` (§6) and nothing else — no
`Permanent` or `GameData` field mirrors it. The regression spec
is `SevenLayerTest` (100/100, never weaken) plus `LayerDependencyTest`; open limitations are
listed in §9 and the current state in §11.

Canonical reference for continuous-effect handling under the CR 613 layer system (it replaced
the single-pass accumulator, `GameQueryService.computeStaticBonus` + `StaticBonusAccumulator`).
**Every session that changes continuous effects starts by reading this document** and updates it
to the code it leaves. The step-by-step migration history is in git:
`git show e59a9b3e0b:agent-docs/LAYER_SYSTEM.md` (its "Progress Log").

The acceptance spec is `SevenLayerTest`
(`magical-vibes-application/src/test/java/com/github/laxika/magicalvibes/layers/SevenLayerTest.java`,
100 tests). Since step 9 the suite is FULLY GREEN and serves as the layer-system regression
spec — it must stay 100/100 green; never weaken an expectation (oracle-wrong card data in a
setup may be corrected, Scryfall-verified — step 4/5/7 precedent).

## 1. Layer order (CR 613.1)

Continuous effects are applied in this order, modeled by the `Layer` enum
(`magical-vibes-domain/.../model/layer/Layer.java`, enum order == application order):

| Layer | Enum value | What it changes |
|---|---|---|
| 1 | `L1_COPY` | Copy effects — the copiable values (CR 707.2) |
| 2 | `L2_CONTROL` | Control-changing effects |
| 3 | `L3_TEXT` | Text-changing effects (CR 612) |
| 4 | `L4_TYPE` | Card types, subtypes, supertypes |
| 5 | `L5_COLOR` | Colors |
| 6 | `L6_ABILITIES` | Ability adding/removing |
| 7a | `L7A_CDA` | Characteristic-defining P/T (`*/*` abilities, CR 613.4a) |
| 7b | `L7B_SET_PT` | P/T setting ("has base power and toughness X/Y") |
| 7c | `L7C_MODIFY_PT` | P/T additions — INCLUDING +1/+1 and -1/-1 counters |
| 7d | `L7D_SWITCH_PT` | P/T switching |

## 2. Ordering rules within a layer

- **Layers 1–6** (CR 613.2b): apply characteristic-defining abilities first, then everything
  else in **timestamp order** (CR 613.7).
- **7a and 7b**: apply in timestamp order.
- **7c** is commutative — additions can be summed in any order.
- **7d**: each switch is applied as its **own step** on the current P/T; two switches cancel.
  A switch is never merged or reordered relative to other switches.
- **Dependency (CR 613.8)** overrides timestamp order **within a layer only** (never across
  layers): effect A waits for effect B if applying B first would change
  (a) whether A exists, (b) what A applies to, or (c) what A does.
  Implemented for layers 4, 5, and 6 (step 11) — see §8 "Dependency" for the doctrine, the
  trial-application algorithm, and its limits. Two land-type setters (Blood Moon vs. an
  "is a Swamp" Aura) are mutually INdependent per official rulings — plain timestamp order;
  the real dependency cases are existence (Blood Moon strips an Urborg-style land's ability)
  and applicability (Xenograft's "creatures you control" growing when March of the Machines
  animates an artifact). The effects of a dependency **loop** apply in timestamp order, before the
  effects that wait for the loop (CR 613.8b).

## 3. Cross-layer semantics that trip people up

State these explicitly because the old accumulator got them wrong:

- **Ability removal happens in L6 and is not retroactive on layers 1–5.** A "loses all
  abilities" effect does NOT un-apply contributions the removed ability already made in
  earlier layers — a changeling under a lose-all effect **keeps all creature types** (the
  changeling ability contributed in L4, before it was removed in L6). But it DOES stop the
  object's own CDAs from applying in **7a**: a `*/*` creature that lost all abilities is 0/0
  (SevenLayerTest: `loseAllRemovesPTDefiningCda`). `CharacteristicState.loseAllAbilities(ts)`
  records the removal timestamp so 7a can check it.
- **P/T boosts are not abilities.** Anthems and lord +1/+1 still apply in 7c to a creature
  that lost all abilities (`boostAppliesToAbilityLessCreature`).
- **Animate-and-set-P/T effects split across layers with ONE timestamp** (CR 613.4 examples):
  the type change applies in L4, the P/T setting in **7b**, both carrying the SAME timestamp.
  So March of the Machines' MV-based P/T is a **7b entry** that a later Lignify/Diminish
  (later timestamp, same sublayer) overrides — while the artifact remains a creature via L4
  (`laterSetterBeatsAnimationBasePT`, `setterOverridesAnimationBasePT`).
- **Copiable values (CR 707.2)** are the printed values as modified ONLY by other copy effects
  and by as-enters choices (e.g. a copy's "as enters" color choice) — NOT by type/color/text
  changes, counters, control effects, or P/T effects from other layers. Clone of a Lignified
  Air Elemental is a normal 4/4 flying Air Elemental.
- **Text changes (L3) rewrite what later-layer effects do.** Mind Bend on Goblin King changes
  which landwalk his L6 grant gives; Mind Bend on Sea's Claim changes which land type its L4
  override sets. Text changes are not copiable and persist indefinitely (no duration).

## 4. Timestamps (CR 613.7)

- A **permanent** gets its timestamp when it enters the battlefield
  (`Permanent.timestamp`, stamped from `GameData.nextTimestamp()` in
  `BattlefieldEntryService.putPermanentOntoBattlefield` — the single entry funnel; verified
  July 2026 that all other direct `playerBattlefields.get(..).add(..)` sites in engine main
  code are control-change *moves*, which per CR 613.7c do NOT re-stamp).
- An **Aura/Equipment gets a NEW timestamp each time it becomes attached** (CR 613.7e).
  Stamped at every resolution site that assigns a non-null `attachedTo` on an
  already-on-battlefield permanent (equip, reattach, Aura Graft, living weapon, ...). Sites
  that attach a *newly created* permanent immediately before `putPermanentOntoBattlefield`
  (an Aura spell resolving, search-to-battlefield-attached) rely on the entry stamp — entry
  and attach are the same event there.
- A **continuous effect created by a resolving spell/ability** (a
  `FloatingContinuousEffect`) gets its timestamp at creation (introduced in step 2).
- **Battlefield lists stamp direct insertions** (step 5): every battlefield list is created
  via `GameData.newBattlefieldList()`, which stamps any still-unstamped permanent
  (`timestamp == 0`) with `nextTimestamp()` on insertion. The engine's entry funnel stamps
  before adding (no-op there); test setups adding permanents by hand get real
  insertion-order timestamps automatically — this is what lets one-shot floating effects and
  hand-built permanents/attachments order correctly against each other (SevenLayerTest
  simulates timestamps by insertion order). Control-change moves re-insert already-stamped
  permanents and keep their stamp (CR 613.7c). Creation sites: `GameSetupService`,
  `DraftService`, `KarnRestartGameEffectHandler`, `GameData.simulationCopy`.
- **Equal-timestamp fallback:** when two timestamps ARE equal (both 0 in unit tests that
  replace the battlefield lists themselves), the layered engine falls back to **battlefield
  position order** (owner order, then list index). Within one object's equal-timestamp
  effects, ability removals apply before grants (an aura's "loses all OTHER abilities" must
  not eat the keyword the same aura grants — Deep Freeze's defender).
- `GameData.timestampCounter` is monotonic, never reset, and copied by
  `GameData.simulationCopy()` so AI simulations continue the sequence.

## 5. Target computation model

Flanking multiplicity is tracked separately from keyword membership in
`CharacteristicState.flankingInstances`. Printed flanking seeds one instance; each layer grant
adds one, and ability removal clears the count. One-shot flanking grants use their floating
layer effect without also seeding the legacy keyword bucket. Combat blocking queues one
non-targeting trigger per surviving instance against a blocker without flanking.

A whole-battlefield, layer-by-layer pass replacing the per-permanent
`computeStaticBonus` accumulator:

1. Per query epoch, build one mutable **`CharacteristicState`**
   (`model/layer/CharacteristicState.java`) per permanent, seeded from the **post-copy card**
   (L1 applied to the card identity before the pass — clones already mutate
   `Permanent.card`), its counters and its card's perpetual changes. The types, colours and indefinite
   keywords effects give it are floating effects applied at their timestamps, never seeds.
2. **L2 (control)** determines controller attribution for the rest of the pass.
   **Implemented (step 8), but OUTSIDE the per-query pass:** every control-changing effect is
   a floating `L2_CONTROL` effect; the controller of a permanent is DERIVED — the newest
   (highest CR 613.7 timestamp) active control effect wins (`GameData.deriveControllerOf`),
   with none active the permanent belongs to its default controller
   (`GameData.defaultControllerOf`: the `stolenCreatures` ownership record, else the card's
   `ownerId` stamped at setup, else the battlefield it sits on — hand-built test permanents
   and tokens carry no owner). Because the entire engine equates battlefield-list membership
   with control, `CreatureControlService.recomputeControl` PHYSICALLY MOVES the permanent
   between `playerBattlefields` lists eagerly whenever the derived controller changes (on
   effect creation, expiry, and source/aura departure) instead of computing it per query —
   the physical lists are thus always consistent with the derived answer, and the rest of
   the pass keeps reading membership. Moves keep the permanent's timestamp (CR 613.7c, no
   ETB) and set summoning sickness (CR 302.6). `CreatureControlService.reconcileControl`
   (invoked from `removeOrphanedAuras` after every battlefield removal and at the cleanup
   step) is the convergence point: it ensures every attached control Aura has its
   `WHILE_ATTACHED` effect, expires effects whose "for as long as" condition failed
   (source left / creator lost the source / no longer enchanted), and recomputes every
   permanent touched by a control effect or ownership record.
3. For each layer L3, L4, L5, L6, 7a, 7b, 7c, 7d **in order**: collect every continuous effect
   classified into that layer from all sources, order them per §2, and apply them **across
   ALL permanents** before moving to the next layer.
4. **Predicate evaluation during the pass:** when applying layer N, all predicates, filters,
   and dynamic counts evaluate against the `CharacteristicState`s **as of the layers already
   applied** — an Elf lord's "Elf" filter reads L4-resolved subtypes; Nightmare's 7a Swamp
   count sees Evil Presence's L4 land-type override. There is no recursion because layer N
   never reads layer >N state. The null-`FilterContext` recursion guard
   (`AmountEvaluationService` static contexts) is only PARTIALLY replaced (audited step 12):
   subtype/color/keyword predicate leaves answer from the states while a pass is active. Since
   step 16 the P/T predicate leaves and toughness-based amounts no longer fall back to intrinsic
   `Permanent` reads either — they go through `GameQueryService.powerForStaticFilter`, which
   reaches the fully layered number wherever that can be done without re-entering the assembly
   forever, and otherwise reads the 7b/7d results off the board. **Caveat, and the reason step 16
   did not close the stage's headline case:** a filter evaluated while the pass is still applying
   layers 4-6 gets the board-derived reading, because layer 7 has not run. That is the layer order
   for the effect itself. **Resolved in step 18, by deleting the case rather than the invariant:**
   `Tetsuko Umezawa, Fugitive` was never an instance of this — "creatures you control … can't be
   blocked" is a CR 613.11 rules-modifying effect applied *after* the whole layer system, not a
   layer-6 ability grant, and it now sits outside the pass with the ~50 other blocking/attacking/
   untap restrictions. No card in the pool has a genuine P/T-filtered layer-4/5/6 *ability* grant,
   so this invariant stands unchallenged and no "layer 7 ahead of L6" capability is scheduled.
5. State-based actions and all queries (`getEffectivePower`, `hasKeyword`, `isCreature`, ...)
   read the finished states.

**Implementation status (step 5):** `LayerSystemService` (engine, `service/effect/`) runs the
whole-battlefield pass for **layers 4, 5, and 6** (`LayeredBoardState`: per-permanent
`CharacteristicState`s, the resolved per-land type override, the permanents each layer 3 or 4 effect
applied to (`earlyTargets`), kept per effect instance so the later-layer parts of its ability apply to that set (CR 613.6),
the per-filter-instance layer-4 verdicts consumed per CR 613.6,
and the set of permanents whose color/ability state the
pass touched). Layer 4 is applied with hand-written semantics as in step 4. **Layers 5 and 6**
apply their classified instances (static abilities + floating effects) in CDA-first, then
(timestamp, position) order by invoking the legacy staticfx handlers into a throwaway
accumulator and harvesting the per-target result into the states (`applyStaticInstanceViaHandlers`
— all scope/filter logic stays in the handlers); floating one-shots (Incite, Merfolk
Trickster, Wings of Velis Vel grants, one-shot keyword removals) apply directly per affected
permanent. L5: additive grants add to the color set, setting effects replace it. L6: grants
add; removals take what the permanent has at that point; `LosesAllAbilitiesEffect` clears keywords,
protection, activated abilities and granted effects and records its timestamp; the object's
own `*/*` CDA is suppressed in 7a when its abilities were lost (Maro → 0/0) WITHOUT undoing
its earlier-layer contributions. The static-bonus assembly reads colors and abilities from the finished states alone
(`GameQueryService.colorsAndAbilities`): `keywords()` is the complete final keyword set (printed included),
`removedKeywords()` the seeded keywords the pass removed. It runs a static handler only for an effect that sets or
changes power and toughness in layer 7a or 7c (`LayerSystemService.appliesAfterThePass`), and discards what the handler
gives in layers 5 and 6: nothing reads that from the accumulator there.

**A permanent that isn't on the battlefield** is finished on a board as well (`GameQueryService.bonusOffTheBattlefield`):
- One that left keeps the bonus it had (`Permanent.lastKnownBonus`), so effects that start or end later change nothing
  about it (CR 608.2h). `DepartureService.snapshot` works it out for a whole batch before anything of it leaves, and
  `GameData.recordLastKnownBonus` puts it on the live object and on every copy a pending spell, ability or trigger record
  holds (`StackEntry.forEachPermanentSnapshot`: list a new kind of copy there). `AuraAttachmentService` does the same for
  the Auras a state-based sweep takes, all worked out before the first goes (CR 704.3), and `PhasingService` for what
  phases out, which stays what it was (CR 702.26b) until it phases in. Whatever takes a permanent off the battlefield
  another way has to record it too; a test that empties a battlefield list by hand records nothing, and its permanent is
  judged like the next kind.
- One without a record (it enters, the AI thinks of it, a card is looked at as a permanent) is judged as it would exist
  on the battlefield (CR 614.12), under the controller the caller names, else its owner: `beginPassWithEnteringPermanent`
  (§10) computes a whole board for that one question. Ask several of them inside one `withEnteringPermanent`, as
  `BoardEvaluator.creatureScore` does, and ask only once something in the game needs the answer.
- Judging one applies the static abilities in force, and one of a spell on the stack may ask about that spell, which has
  no state either: asked about an object while it is being judged, `bonusOffTheBattlefield` answers from its card alone.

A static ability the pass gives a permanent applies its own layer 6 part right away, or in its place in the order
(`applyGrantedAbility`): a granted lord, an Equipment's granted keyword, a Spacecraft's "other artifacts you control
have hexproof".
**`LayerSystemService.admitsConditionalWrapper`** lets the pass apply a conditional static ability in layers 3 to 7b,
in timestamp and dependency order with every other effect, when `ConditionBoardStability` says its condition (or, for an
`EnchantedPermanentConditionalEffect`, its filter) reads only what the board fingerprint (§10) hashes and what the
pass has worked out by that layer. Nothing else applies those layers, so test JVMs throw for a condition that isn't
admitted. It is judged against the board as of the effects applied so far; one that reads what layer 6 itself decides (a
keyword, "modified", a count of creatures, which a granted ability can raise) is a CR 613.8 dependency: it waits for
the effects that would change its answer. `ConditionBoardStability` is default-deny: list a new
condition, amount or filter there after checking what its evaluator reads, and hash what is missing in
`computeBoardFingerprint`. An input that changes often and that few cards read (unspent mana, who was way behind this
turn) is a `RareBoardInput`: hashed only while a permanent's own static ability reads it. A condition that
reads a power or toughness can't be admitted; "can't be blocked if its power is 1 or less" is a rule
of the game outside the layers (CR 613.11), so its card adds the rule itself and grants nothing. An ability's 7c part always runs in the assembly.
Two limits: layer 3 admits only a conditional `SetNameEffect`, and layer 4 only an
`EnchantedPermanentConditionalEffect` whose branches change nothing but types; one with a "loses all abilities" branch
is admitted to layer 6 whatever its filter reads.
`GameQueryService.hasKeyword` answers from `bonus.keywords()`;
`getEffectiveColors`/`getEffectiveColor(GameData, Permanent)`/`hasColor` are the layered color
queries used by protection (`hasProtectionFromSource` checks every source color), fear/
intimidate, color predicates, chosen-color boosts, convoke, and color-based damage prevention.
The pass registers itself on the ThreadLocal BEFORE computing (nested `computeStaticBonus`
calls made by handlers during L5/L6 read the states as of the layers applied so far; the bonus
memo is only used once the board is finished). **One-shot effects write nothing to the `Permanent`:**
a resolved colour, keyword, ability or "loses all abilities" effect is only its floating effect, applied at its
own timestamp, which is what drives ordering. Remaining direct
`Permanent.getEffectiveColor()` uses to clean up later: `ai/BoardEvaluator` (heuristics),
`Permanent.hasKeyword` direct callers
in null-`GameData` predicate fallbacks. The finished board is **memoized per `GameData` across
external queries** since step 13 (see §10 "Board cache" for the structural-fingerprint
invalidation contract); the per-target `StaticBonus` assembly still runs on every external
query. CR 613.8 dependency is implemented
for layers 4-6 since step 11 (see §8): a Xenograft grant with an earlier timestamp DOES apply
to an artifact a later March of the Machines animates, and existence-removals (Blood Moon on
an ability-granting land, a lose-all on a lord) beat timestamps; the changeling L4+L6 dual
classification (§7) remains as the cross-LAYER bridge dependency cannot provide.

**Implementation status (step 6 — layer 7a/7b/7c rules-accurate):** sublayer **7b** is
first-class: `LayerSystemService.applyLayer7b` (runs after L6) collects EVERY base-P/T setter
into one flat entry list sorted by (timestamp, position) and applies it per component into
`LayeredBoardState.basePt7b` — static setters (Lignify, Deep Freeze) harvested via their legacy
handlers at the attach timestamp; floating one-shot
`SetBasePowerToughnessEffect`s at their resolution timestamp; March of the Machines' MV/MV at
March's own timestamp (moved out of the assembly source loop), for the artifacts its layer-4 part animated; migrated animation base P/T (below). A setter with
no stated duration (an exchange of life and power — Evra, Tree of Redemption — a chosen form, an
as-enters base P/T) is a `PERMANENT` floating `SetBasePowerToughnessEffect` on the permanent with
the timestamp it got as it was made (CR 611.2a, 613.7b). Entries are per-component — a
power-only exchange leaves toughness to the earlier layers. **7a**:
`SetPowerToughnessToAmountSelfEffectHandler` now writes a base-P/T *override* instead of adding
onto a 0/0 base, and the assembly merges the 7b winner OVER it — a 7b setter beats the CDA in
layer order no matter the timestamps (`basePTSetterOverridesCda`); the lose-all 7a suppression
is unchanged. **7c**: counters and the permanent's perpetual modifier are its own storage; every
resolved "gets +X/+Y" is a floating `PowerToughnessBoostEffect` on the permanent
(`GameData.addPowerToughnessBoost`, amounts fixed as it begins, CR 608.2h; one per creature for a
group, CR 611.2c) that the assembly adds with the static boosts on top of whichever base won; `getEffectivePower(Permanent, StaticBonus)` trusts
`bonus.basePTOverridden()` unconditionally — the hardcoded "one-shot flag beats static setter"
guard is gone. `Permanent.getRawPower/getRawToughness` split into public
`getBasePower()/getBaseToughness()` + modifiers; the ladder **no longer decides layered
precedence** — it is the fallback for direct `Permanent` readers (views' raw term — the view
path is layered because `GameViewProjectionFactory` passes `gqs.getEffectivePower(p,bonus) −
p.getEffectivePower()` as the view bonus — plus last-known-information reads and the power/
toughness predicate leaves). No base-P/T or P/T-modifying effect is kept on the `Permanent`: a
departed permanent has them in its recorded bonus (`GameQueryService.ownPower/ownToughness` read the floating 7b and 7c
effects still on its id for a last-known read that recorded no power), and the mass setters add one floating 7b effect per
creature (CR 611.2c).

**Animations:** no animation writes a flag. Whatever its duration (until end of turn or combat, until your next
turn, `PERMANENT`, `WHILE_SOURCE_ON_BATTLEFIELD`), each characteristic an animation changes is its own floating effect
at the animation's timestamp (`AnimationSupport.addAnimationFloatingEffects`): card types, creature types, colours,
keywords, base P/T in 7b. "With all creature types" (Mutavault) is one `GrantAllCreatureTypesToOwnCreaturesEffect`, never
a `GrantSubtypeEffect` per type: hundreds of layer-4 instances make the dependency trials quadratic. Readers outside the pass ask `GameData.animatedByFloatingEffect`. "For as long as it has an [X]
counter on it" (Liege of the Tangle) is `GrantEffectsToCounterBearersEffect` bound to the targets: a counter alone never
changes a characteristic. **Cleanup debt — direct `Permanent.getEffectivePower()/
getEffectiveToughness()` callers that bypass the layered numbers** (the mana-spent-vs-P/T
checks of the trigger code were migrated to the
layered queries in step 7): the power/toughness predicate leaves (`PredicateEvaluationService`)
and `AmountEvaluationService` toughness-based amounts
— **all migrated in step 16** to `GameQueryService.powerForStaticFilter`, which keeps the direct
`Permanent` read only as the bottom tier (mid-pass, and as the cycle breaker);
and `PermanentViewFactory`'s raw term. The trigger pipeline's last-known power (`TriggerMatcher`,
`TriggeredAbilityStackService`) reads `Permanent.lastKnownPower/Toughness`, which every departure records from the
layered queries as the permanent leaves (CR 603.10a), so it includes a 7d switch (already corrected by the broadcast diff, which since step 7
also carries the 7d switch to the views).

**Implementation status (step 7 — layer 7d switches as floating effects):**
`Permanent.powerToughnessSwitched` is **deleted** — the first legacy field fully replaced by
floating effects with NO dual-write (nothing needed the intrinsic read: combat, SBAs,
power-based damage and the views all go through the layered queries, and the broadcast diff
carries the swap to `PermanentView`). Each resolution of `SwitchPowerToughnessEffect`
(Twisted Image, Turtleshell Changeling's own ability — the only producers in the card module)
adds ONE floating `L7D_SWITCH_PT` effect (`UNTIL_END_OF_TURN`, `affectedPermanentId` = the
switched permanent; expiry via the step-2 lifecycle). `LayerSystemService.applyLayer7d` (runs
after `applyLayer7b`) applies each active switch as its own step — since switches only swap,
all that survives is the per-permanent parity, kept in `LayeredBoardState.switchedPt7d` (odd
count = swapped; also vetoes the assembly's `StaticBonus.NONE` early-out). `StaticBonus` grew
`ptSwitched`, and `GameQueryService.getEffectivePower/getEffectiveToughness(Permanent,
StaticBonus)` now compute the FULL pre-switch power and toughness through 7c (7b winner or
legacy base, plus own modifiers, plus the bonus sum) and swap the finished values when the
parity is odd — CR 613.4d rules fix over the old flag implementation, which swapped
base+own-modifiers but added the static-bonus term post-swap, mis-assigning asymmetric static
boosts (a +2/+0 aura granted before a switch used to land on the switched power; it now
correctly follows the pre-switch power into toughness). `Permanent.getEffectivePower()/
getEffectiveToughness()` are plain pre-switch accessors (base + modifiers + counters) for the
debt-listed direct readers above.

**Implementation status (step 9 — layer 3 text changes, CR 612/613.1c):** text changes rewrite
the WORDS of an object's abilities and everything downstream (layers 4–7, protection, mana
abilities) sees the rewritten text. Each text change is a floating `TextChangeEffect(fromWord, toWord)` on the
permanent, made by Mind Bend's resolution (`ChoiceHandlerService`) with the stated duration (until end of
turn, or none: CR 611.2a, ending as the permanent leaves), read in timestamp order through
`GameData.textReplacements(permanentId)`, and NOT copiable (Clone copies the `Card`, never the target's
text changes — CR 707.2). Application lives in `TextChangeTransformer` (engine `service/effect/`, static
identity-preserving walk): effects, amounts, conditions, filters, subjects and target filters are records, so given
a `CardEffect` (or a `TargetFilter`, `SpellFilter`, `TriggeredAbility`) and the source's replacement list (applied in
order — they compose, replacement N applies to the output of N-1), it reads every record component, however deeply
wrapped, and rewrites each `CardColor`, `CardSubtype` and landwalk keyword (via the reverse of `Keyword.LANDWALK_MAP`)
that is the replaced word. A new effect type needs nothing. What isn't a word (CR 612.2) stays: a component marked
`@NotRulesText` (a choice bound in while resolving, a value a keyword's rules define), a collection of all five colors,
all five basic land types, the outlaws or a long list of choosable types; four of the five colors mean "other than" the
missing one, which is the word replaced. A string component marked `@RulesTextLabel` ("artifact creatures or white
creatures") has its words replaced too; other strings, `Card`s and `ActivatedAbility`s aren't entered.
An unchanged effect
comes back as the SAME instance — the pass's early-target and filter-verdict maps are identity-keyed.
Wiring: (a) `LayerSystemService.collectInstances` transforms every static-ability effect with its
source's replacements before any layer applies it; `EffectInstance` carries the transformed
effect plus the `original`, which keys `earlyTargets`
(the assembly looks effects up by the instance it iterates off the card's static abilities);
(b) `seedLegacyColorAndAbilityState` seeds the object's own printed protection with its
replacements applied, plus protection tied to that object's chosen-as-enters color; (c)
`applyTextChangesToPrintedSubtypes` applies replacements to the
object's own printed basic land types and creature types at seed time — a Mind Bent Forest IS an Island. Its mana
comes from the types the state has (CR 305.6), so a dual land keeps the type that wasn't changed; no
`landTypeOverrides` entry is made (that is for effects that set the type, CR 305.7); a spell on the stack reads its
changed type line through `TextChangeTransformer.typeLineSubtypes`; (d) both handler loops in
`PermanentFinisher.assembleStaticBonus` pass the transformed view to the legacy handlers, so what they do after the pass (7c boosts behind text-changed
filters, self CDAs counting a text-changed land word) follow the rewritten text too;
(e) the trigger pipeline (`TriggerIndex`'s listers, `EventAbilitySupport`, `SpellTriggers`, `EtbTriggerService`) reads each
of the permanent's own triggered abilities through `TextChangeTransformer.readTriggeredAbility` before matching: its
trigger conditions, options, effects and targets. A counter trigger keeps a changeable word ("a Human", "non-Hydra") in
its `qualifier`, not in the filter that is part of `watchKey()`. An ability another object's effect granted isn't part
of the permanent's text and isn't rewritten (CR 612.3), but a granting effect's own quoted ability is; (f)
`TargetLegalityService`'s resolution-time target checks read a spell's target restrictions (on permanents, spells and
cards) through its own `GameData.spellTextReplacements` (then the global change), so a text change
made to a spell on the stack can make its target illegal (Glamerdye on Soul Reap). Those
replacements, and `spellColorOverrides`, end when the spell is cast or leaves the stack without resolving
(`GameData.endSpellChanges`, CR 400.7), and are carried onto the permanent a permanent spell becomes (CR 400.7a). A copy
of the spell doesn't have them (`CopySupport`, CR 707.2). An activated ability keeps the text it was activated with
(CR 602.2a, 113.7a): `ActivationSources` lists a permanent's own abilities as its text reads
(`TextChangeTransformer.readActivatedAbilities`): costs, targets, restrictions and effects, so the activation and its
stack entry use the rewritten ability throughout. `ActivatedAbility.asPrinted()` is the ability its uses this turn and
"loses this ability" are recorded against.
(g) `GameQueryService`'s card readers (`cardHasType`, `cardHasSupertype`, `cardHasSubtype`/`getCardSubtypes`,
`getEffectiveCardColors`, `computeGrantedSubtypesForOwnedCreatureCard`) read a grant with a `cards` reach through its
source's own and global replacements, so a Mind Bent Celestial Dawn makes the cards in hand the new colour. Such a
grant (layers 4 and 5) goes on while its source has lost its abilities (layer 6), but not while the source is face down
or has become a basic land type (CR 305.7).
(h) `StaticAbilitiesInForce` returns the active statics already rewritten; anything
that reads a card's raw static effects passes them through `GameQueryService.asTextChanged`.
Chosen-as-enters colors stay handled by the resolution-time `chosenColor` update. **Known gap**: a reader
of `getCard().getStaticEffects()` that doesn't ask `asTextChanged` sees the printed words.
Text changes applied to a spell on the stack rewrite that stack entry's resolving effects immediately.
A rewritten effect is a new instance; `TextChangedEffects` links it to the printed one, through which the card's target
groups, its simultaneous steps and the entry's per-effect targets find it.
A text-changed filter that is shared across an ability's parts (CR 613.6 memo) gets
its layer-4 verdict recorded under the TRANSFORMED filter instance; the legacy funnel asks with
the original, misses, and re-evaluates — acceptable drift, no current card hits it.

**Implementation status (step 10 — layer 1 copy effects audited & integrated):** L1 stays
card-swap-based and is applied BEFORE the pass by construction: every copy application funnels
through `PermanentCopierService.applyCloneCopy`, which builds the runtime copy card from the
target's CURRENT `Card` only — the printed card as modified by other copy effects (a copy of a
copy picks up the first copy's card), never counters, never `Permanent` modifiers, never layered
state (CR 707.2) — and `CharacteristicState` seeds from `Permanent.card`, so copies re-enter the
pass with the copied identity automatically. "Copy with exceptions" is baked into the copy card
as part of the copiable value: Quicksilver Gargantuan's 7/7 override (with the CR 707.9d skip of
P/T-defining CDAs), Phyrexian Metamorph's added ARTIFACT type, Evil Twin's added ability
(`CloneService`), Cryptoplasm's retained upkeep ability (`MayCopyHandlerService`) — so a Clone
of a Quicksilver Gargantuan copy is a 7/7 (`QuicksilverGargantuanTest`). Every copy a
resolution makes, whatever its duration (until end of turn: Tilonalli's Skinshifter, Cytoshape; until your next turn:
Shapesharer, The Animus, Volrath the Shapestealer; for as long as the target remains tapped; until the next end step;
none: Mizzium Transreliquat's second ability), is one floating `ResolvedCopyEffect(copiedCard, preCopyCard)` (`L1_COPY`)
on the permanent alongside the card swap (`PermanentCopierService.beginCopy`, with `preCopyCard` from
`PermanentCopierService.preCopyCard`). It is the only copy state. As copies end (the duration clock ends those that end
together as one batch, `PermanentCopierService.endCopies`), the newest one left applies again (CR 613.7), or with none
left the permanent shows `preCopyCard`, so an OLDER effect ending cannot revert a NEWER still-active copy of any
duration. A newer permanent copy that isn't a floating effect (Mirrorform) or a merge updates what they keep
(`PermanentCopierService.updateCopies`). "And gains haste" with a copy is a layer-6 grant beside it, not part of the
copiable values (CR 707.9a; March from Velis Vel). The attachment copies are the same `ResolvedCopyEffect`s
(`AuraCopyService`): `WHILE_REMAINS_ATTACHED` for Blade of Shared Souls and Assimilation Aegis, `WHILE_ATTACHED` for
Metamorphic Alteration's static copy, Secret Invasion and Dinosaur Headdress, so a copy of any duration ending under a
newer one of another leaves the newer one in place. Revert at cleanup happens alongside damage removal, per the
official Tilonalli ruling. Cryptoplasm's copy is INDEFINITE (official ruling: "lasts
indefinitely") and correctly gets no duration marker. CR 611.2c verified against the official
Tilonalli ruling (2017-09-29): an effect that began to apply before the permanent became a copy
continues to apply — true structurally because pre-copy effects live on the `Permanent` (7c
modifiers/counters) or in `GameData.floatingEffects`, not on the swapped card
(`pumpBeforeCopyPersistsOnTheCopy` in `TilonallisSkinshifterTest`). **Out of scope / known
gaps:** tokens copying permanents (a face-down one's copiable values are
`PermanentCopierService.faceDownCopiableCard`), "enters as a copy"
replacement-effect timing beyond the current implementation
(`CloneService.prepareCloneReplacementEffect` resolves the choice mid-entry), stacking a UEOT
copy and an until-next-turn copy on the SAME permanent (the per-duration pre-copy card fields
don't compose as layered L1 timestamps would), and the runtime copy card is never re-frozen
after exception baking (`Card.freeze` hardening gap — the original card froze on `Permanent`
construction; the swap-in copy stays mutable so Cryptoplasm/Evil Twin can bake their extra
abilities after `applyCloneCopy`).

## 6. Sources of continuous effects

Each source is classified into one or more layers:

1. **Static abilities of battlefield permanents** — the existing `addStaticEffect` effects
   (anthems, lords, Blood Moon, Humility-likes, aura/equipment grants). See
   `STATIC_EFFECT_HANDLERS.md` for the current handler inventory that must be re-classified.
2. **Emblems** (`GameData.emblems`): sources without a permanent. The pass applies their keyword and ability grants in
   layer 6 (`LayerSystemService.applyEmblemGrant`) and their base P/T setters in 7b, with the emblem's timestamp
   (CR 613.7a); the assembly adds only their 7c boosts.
3. **Floating effects** created by resolved spells/abilities (`FloatingContinuousEffect`,
   stored on `GameData`). Every change a resolution makes to a permanent, a player, a card or the game rules
   is one of these, ended by its `Duration` (below); no `Permanent` or `GameData` field holds such a change.
   Control is derived from the floating layer-2 effects; `stolenCreatures` is only the ownership record,
   maintained by `recomputeControl`.

### Duration

A floating effect's **`Duration`** (`model.effect`) is how long it lasts (CR 611.2a): an `End` event that ends it
(`NEVER` for one with no stated duration), or, for a "for as long as" duration, an `AsLongAs` condition it lasts
while and ends for good once it stops holding (CR 611.2b). Every duration is one of its named constants:
`UNTIL_END_OF_TURN` (CR 514.2), `UNTIL_END_OF_COMBAT`, `UNTIL_YOUR_NEXT_TURN`, `UNTIL_END_OF_YOUR_NEXT_TURN`,
`THIS_TURN_AND_NEXT_TURN` (Peace Talks: the next turn's cleanup, whoever's it is),
the upkeep, untap-step, next-end-step, spell-cast and planeswalk ends, `PERMANENT`, the source-linked
`WHILE_SOURCE_ON_BATTLEFIELD` / `_CONTROLLED` / `_REMAINS` / `_TAPPED` / `_REMAINS_TAPPED` (these "for as long as"
durations also end as their source phases out, CR 702.26f), `UNTIL_SOURCE_LEAVES` for "until ~ leaves the battlefield"
(Oubliette's hold, Gaea's Liege; phasing out isn't leaving, CR 702.26d), `UNTIL_CONTROL_LOST` for "until you lose
control of" it (suspend's haste, CR 702.62a), `WHILE_REMAINS_ATTACHED` for a resolution's "for as long as this Equipment
remains attached to it" (Blade of Shared Souls; ends as the Equipment or the creature phases out), `WHILE_ATTACHED` for
attachment-backed effects, `WHILE_SOURCE_CARD_EXILED` (teach's and cipher's grants, ended by `GameData.removeFromExile`)
and `WHILE_FACE_DOWN` (ended by the clock as the permanent is turned face up). Compare durations with `equals`. `STATIC` marks the effect of a static ability (CR 611.3)
and is not valid for a floating effect.

Only `GameData`'s methods change `floatingEffects`: `addFloatingEffect` (stamps a new timestamp), `putFloatingEffect`
(keeps the effect's own, CR 613.7a), `expireFloatingEffects` and the `expire…` methods built on it,
`endFloatingEffect` and `replaceFloatingEffect`. Each reports the effect beginning or ending to the game's
`RulesObserver`, which the trigger ledger writes.

**Rules-modifying effects.** An effect a resolution makes that changes the rules rather than characteristics
("you can't lose life this turn", "creatures can't attack this turn", "prevent all damage that would be dealt to it this
turn", "you may cast spells as though they had flash") is a floating effect too (CR 611.2a). The layers skip it; it
applies after them, in timestamp order (CR 613.10 for players, 613.11 for game rules). Its payload is the resolving
effect record (with a field for what the resolution chose: a colour, a name, a card), on a player through
`FloatingContinuousEffect.onPlayer` (a `null` player is every player) or on one permanent through `onPermanent`, with
the `Duration` the card states. Readers ask `GameData.hasFloatingEffectOnPlayer` / `floatingEffectsOnPlayer` /
`floatingPlayerEffects`, `hasFloatingEffectOnPermanent` / `floatingEffectsOnPermanent`, `floatingEffectsOfTypes`
(whatever it applies to), and for damage prevention (CR 615) `hasPrevention…` / `preventionEffects…` by
`PreventionScope`. No `GameData` field or cleanup reset holds such an effect, and the clock ends
it (Runed Terror's per-player cleanup included). Several of one kind combine as the rule says: any of a set, the
newest (maximum life, fixed land colour), the strictest (a spell limit), a sum (damage bonuses).

**Indefinite grants.** "It's a black Zombie in addition to its other colors and types", "it gains haste" with no stated
duration, "it becomes an artifact in addition to its other types", "it enters with haste" (CR 614.1c) and "target land
becomes snow" are floating effects on the permanent with `Duration.PERMANENT` (CR 611.2a), stamped as they are made
(CR 613.7b) and applied in their layer in timestamp order: `GrantSubtypeEffect`, `GrantColorEffect`, `GrantKeywordEffect`,
`GrantCardTypeEffect` (mostly `Subjects.target()`; a floating payload applies to the permanent it is on, whatever its `PermanentSubject`) and `GrantSupertypeEffect` / `LoseSupertypeEffect`, floated by `GrantStaticEffectToPermanentsEffect`. A site
with no resolving entry at hand (a replacement as the permanent enters, a choice's continuation) uses
`GameData.addEffectOnPermanent(sourceCardName, sourcePermanentId, controllerId, effect, permanentId, duration)`. The
`Permanent` keeps none of them: an earlier "loses all abilities" (Humility) no longer removes a later grant, as it did
while the grants were seeded before every effect. Perpetual
changes are not effects: each card has one immutable `PerpetualChanges` (`GameData.perpetual(cardId)`, changed through
`GameData.changePerpetually`), which the board fingerprint hashes whole. The pass seeds them from `PerpetualChanges.keywords`, `PerpetualChanges.cardTypes`,
`PerpetualChanges.subtypes`, `PerpetualChanges.supertypes`, `PerpetualChanges.colors` (replacing the card's colours), the colours of
`PerpetualChanges.manaCostIncrease` and `PerpetualChanges.creatureTypesReplaced` by the permanent's own card, as part of its
characteristics; `PerpetualChanges.basePowerToughness` is a 7b entry read from its card, then its physical card. A
perpetual change belongs there, not in a card's printed fields, so a copy copies the printed values (CR 707.2).
A perpetually gained static ability (`PerpetualChanges.abilities`) is collected as an instance like a printed one,
with the permanent's timestamp, but is never characteristic-defining.
A card's view off the battlefield (hand, graveyard, a reveal) adds them in `GameViewProjectionFactory.withPerpetualCharacteristics`:
colours, mana cost, supertypes, `PerpetualChanges.basePowerToughness` with `PerpetualChanges.powerToughnessModifier`, and keywords.
Outside the layered pass a card's own colours, supertypes and mana cost are read through `GameData.colorsOf`, `supertypesOf`,
`manaCostOf` and `manaValueOf` (a permanent's mana value through `GameQueryService.getPermanentManaValue`), never off the `Card`. Tests give and read these grants through `testutil.PermanentGrants`.

**Keyword and protection grants with a duration.** "Gains flying until end of turn", "loses flying", "gains hexproof
until your next turn", "gains protection from red / from artifacts / from colorless / from each of your opponents /
from creatures your opponents control until end of turn" are floating effects on the permanent with the stated
`Duration` (CR 611.2a), applied in layer 6 in timestamp order with the static ones (CR 613.1f, 613.7):
`GrantKeywordEffect` and `RemoveKeywordEffect` (`Subjects.target()`), and `GrantEffectEffect(protection,
Subjects.target())` for every protection: `ProtectionFromColorsEffect`, `ProtectionFromCardTypesEffect`,
`ProtectionFromMulticoloredEffect.colorless()`, `ProtectionFromPlayersEffect` (players fixed as it resolves) and
`ProtectionFromPermanentsMatchingEffect` (with `opponentsOnly` the opponents are read at each check). "Loses protection
from black" takes black out of the protections granted so far and leaves their other colors (CR 702.16g); a later
grant of it counts again. A "loses all abilities" or "loses all protection" removes only the grants older
than it; `CharacteristicState.removeAllProtection` drops the protection abilities granted so far and marks the
permanent's own printed protection removed (`isPrintedProtectionRemoved`; the printed abilities precede every effect,
so no later grant brings them back), and `ProtectionRules.hasLostPrintedProtection` gates only the printed reads. Readers ask the
layered queries (`GameQueryService.hasKeyword`, `ProtectionRules.hasProtectionFrom…`, `computeStaticBonus(...).grantedEffects()`);
`Permanent.hasKeyword` is intrinsic only. The player chosen as a permanent enters (True-Name Nemesis, Guardian Archon)
is `Permanent.chosenPlayerIds`, read by `ProtectionFromChosenPlayerEffect`.

**P/T boosts and base P/T.** "Gets +2/+2 until end of turn" (or until end of combat, or your next turn) is a floating
`PowerToughnessBoostEffect` on the permanent (`GameData.addPowerToughnessBoost`), applied in sublayer 7c
(CR 613.4c); "has base power and toughness 1/1 until end of turn" and a base P/T with no stated duration (an exchange
of life and power, a chosen form) are floating `SetBasePowerToughnessEffect`s on it, applied in sublayer 7b in
timestamp order (CR 613.4b, 613.7); switching stays 7d, after both. An amount computed as the effect begins is fixed
(CR 608.2h), and a boost to a group is one effect per creature (CR 611.2c). Counters and perpetual modifiers are the
permanent's own. Tests give and read these through `testutil.PermanentGrants` (`boostUntilEndOfTurn`,
`powerBoostOf`, `basePowerToughnessUntilEndOfTurn`).

**Abilities.** "It gains '[ability]'" until end of turn, until end of combat, until the effect controller's next upkeep or
with no stated duration (Cipher, Dread Wight's removal ability, a token copy's added death ability, a land's added mana
ability) is a floating effect on the permanent (`GameData.grantAbilityToPermanent`, CR 611.2a), applied in layer 6 in
timestamp order (CR 613.1f, 613.7): a triggered ability as `GrantTriggeredAbilityEffect`, each effect of a static one as
`GrantEffectEffect`, an activated one as `GrantActivatedAbilityEffect` (`Subjects.target()`). "Loses all abilities"
(`LosesAllAbilitiesEffect`) and the removal of one kind of static ability ("loses 'prevent all damage…'", "loses all
'bands with other' abilities": `LosesStaticAbilitiesEffect` as the payload) are floating layer-6 effects too, so a
grant older than a removal is gone and a newer one stays; a rules restriction added as a non-ability
(`CharacteristicState.addNonAbilityEffect`, `GrantNonAbilityEffectEffect`: a resolution's "it can't be the target of …",
or another permanent's static rule about it, Zilortha) is never removed by a loss on
the permanent it applies to; a static one ends as its source loses its abilities (CR 613.8a). A resolution's rule that
changes no characteristic ("it can't be sacrificed this turn", "it can't be blocked this turn except by Walls") is in no
layer: `ApplyRuleToPermanentEffect` floats the static effect bare on the permanent and its reader asks for it there
(only a `TargetingRestrictionEffect` is wrapped, since targeting reads the layered state).
"Can't have [keyword]" (`CantHaveOrGainKeywordEffect`) is such a stated quality (CR 113.12), however it is granted: it takes the keyword
away and blocks every grant of it in the pass, older or newer, even after the permanent loses all abilities (CR 113.11).
A resolving effect gives a permanent only what it can gain (`GainableAbilities`, asked by every handler that creates a keyword
grant): it creates no floating effect for the rest, which therefore never appears once the restriction ends.
"Hexproof from [quality]" (a hexproof-like `TargetingRestrictionEffect`) is a hexproof ability (CR 702.11d): losing hexproof, being unable to
have it and "as though it didn't have hexproof" apply to it too (CR 702.11e). Targeting asks
`TargetabilityService`, which reads them through `GameQueryService.hexproofVariants`; hexproof itself is always `Keyword.HEXPROOF`.
A suspected permanent's menace and "can't block" (CR 701.60c) are layer-6 grants with the timestamp at which it became suspected
(`Permanent.becomeSuspected`), so a later loss of all abilities removes them and an earlier one doesn't. Readers ask the layered state
(`computeStaticBonus(...).grantedEffects()`, `grantedActivatedAbilities()`, `losesAllAbilities()`,
`GrantedTriggeredAbilitySupport`); the permanent's own abilities precede every effect, so readers of printed abilities
may ask `GameData.losesAllAbilitiesByEffect` / `removesOwnStaticAbility` instead. "Then this creature loses this ability"
is a `LoseThisActivatedAbilityEffect` naming the ability object, with no end (`GameData.hasLostActivatedAbility`). A
departed permanent's last-known copy records whether it had lost its printed abilities
(`Permanent.lastKnownLostPrintedAbilities`) and the departure the abilities granted it as the layers left them. Cipher's grant
lasts while the encoded card stays exiled (`WHILE_SOURCE_CARD_EXILED`, CR 702.99c). Perpetual abilities and keywords
(`PerpetualChanges.abilities`, one store of every ability kind, and `PerpetualChanges.keywords`) are part of the card: the pass seeds
them, so any "loses all abilities" removes them, and seeds none while the permanent is face down (CR 708.2a). A seeded or granted
`StaticBoostEffect` affects other permanents through the source pass and its own permanent once, through its self pass. Tests give and read these through `testutil.PermanentGrants`
(`abilityUntilEndOfTurn`, `ability`, `loseAllAbilitiesUntilEndOfTurn`, `grantedTriggerEffects`,
`grantedActivatedAbilities`).

An effect on a card outside the battlefield ("you may play that card this turn", "it gains flashback until end of
turn", "it is revealed until your next turn") is on that card through `onCard` (`affectedCardId`); it ends as the card
leaves its zone, where the engine calls `GameData.endFloatingEffectsOnCard`, because the card becomes a new object
(CR 400.7). Readers ask `floatingEffectsOnCard` / `hasFloatingEffectOnCard` or the named queries built on them
(`exilePlayPermission`, `grantedCardAbility`, …). A grant to every matching card locks its set as it begins: one effect
per card (CR 611.2c). An effect that applies later ("during your next turn", "during target player's next turn",
"during its controller's next combat", "after this turn", CR 702.185a) has a `Duration.start` other than `NOW`:
`addFloatingEffect` keeps it in `GameData.scheduledFloatingEffects`, where no query sees it, and the clock begins it
with its creation timestamp at the turn or combat its start names. "During that combat" of an added combat phase is
`Duration.duringCombatPhase(n)`: the turn's `n`-th combat phase, begun as that combat begins and ended at its end;
adding combat phases before it renumbers it (`GameData.replaceScheduledFloatingEffects`, CR 500.8), and one whose
combat never began is dropped as the next turn begins. "Only land creatures can attack during that combat" (Bumi,
Unleashed) and Illusionist's Gambit's must-attack and can't-attack-you are such effects, not triggered abilities. A
"skip your next …" effect (`SkipNextEffect`, CR 614.10) is a `PERMANENT` effect on the player, one per resolution,
used up as it applies (`GameData.applySkipNext`; two skip the next two, CR 614.10a). A shield with an amount ("prevent the next 3
damage", CR 615.7) carries the amount left; using part of it replaces it with a reduced copy (`replaceFloatingEffect`,
same place and timestamp), and a used-up or "next time" shield ends. A permanent's shields are such effects on it
(`onPermanent`): "prevent the next N damage" (`PreventDamageEffect`), each regeneration shield (`RegenerationShield`
with its rider, CR 701.19a), "destroy it instead of the next damage" and "remove all damage instead of the next
destruction" (the resolving effect itself), and they apply to that object only (CR 400.7). When several apply to one
event the affected player, or the affected permanent's controller, chooses one at a time (CR 616.1): each shield and
regeneration rider is its own option, identical ones one option. The "next spell you cast this turn" grants implement `NextMatchingSpellEffect` and end at
the matching cast (`Duration.UNTIL_MATCHING_SPELL_CAST`) or at cleanup.
"Exile it instead" replacements (CR 614.1a) are such effects too: on a permanent ("if that creature would die this
turn", `GameData.exileInsteadOfDying`, optionally linking the exiled card to its source; "if it would leave the
battlefield", whose timestamp tells whether a later loss of abilities removed it; "creatures dealt damage by it") and on
a card a resolution lets be cast (`exileInsteadOfGraveyard`): that one is on its caster, not on the card, because it
follows the card onto the stack as the spell it becomes, and is used up as the card is cast with it or exiled.
Permissions to play cards from outside the game (`permitPlayFromOutsideGame`, a single-play group ending for all its cards
when one is played) and "[matching] permanents don't untap during [that player's] next untap step"
(`restrictNextUntapStep`, matched as that step begins, CR 611.2c) are on a player.
Control of a player (CR 724) is a `ControlPlayerEffect` on the controlled player (`GameData.controlPlayer`):
Mindslaver's is `Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN`, begun by the clock as that player's next turn begins and
ended as the turn after it begins (CR 724.1, so it covers the cleanup steps); Secret of Bloodbending's is
`DURING_AFFECTED_CONTROLLERS_NEXT_COMBAT`; Word of Command's is ended where its window closes. A new one on a player
ends the older ones, begun or not, keeping an older promised extra turn when the new one promises one too (CR 724.1a;
Emrakul, the Promised End). `mindControlledPlayerId()` / `mindControllerPlayerId()` read the newest begun one;
the waiting ones are in `scheduledFloatingEffects` (tests read them with `WaitingEffects.turnControl`).
`ActingSeat` (`service/`) says whose decision a message is: a controller's message decides for the controlled player while
that player is the one deciding, and a controlled player's own decision is refused (CR 724.5). `GameService.act` applies
it to every decision command; conceding is not a decision, so a controlled player may still concede and their
controller can't make them (CR 724.6). The game state each player is sent offers plays for `ActingSeat.viewSeat`: for the whole control,
the controller is offered the controlled player's and the controlled player is offered none.

**The clock.** Nothing calls an expiry for a duration that ends at an event: `DurationClock` (`service/duration`) ends
those effects as `RulesEventPipeline` hands it each rules event batch, before the batch's abilities trigger, and undoes
what the effect kept on its permanent (a copy's card, a tap restriction, mirrored keywords). The events:
`TurnEvent.Began` (`UNTIL_YOUR_NEXT_TURN`), `TurnEvent.StepEnded` (`UNTIL_END_OF_COMBAT` as the combat phase ends,
`UNTIL_END_OF_CONTROLLERS_NEXT_UPKEEP`, CR 500.5), `TurnEvent.Cleanup` (`UNTIL_END_OF_TURN`,
`UNTIL_END_OF_YOUR_NEXT_TURN` control effects and `THIS_TURN_AND_NEXT_TURN` included, CR 514.2; Runed Terror's per-player share), `StepEvent`
(`UNTIL_CONTROLLERS_NEXT_UPKEEP`, `UNTIL_NEXT_END_STEP`), `TapEvent.UntappedDuringUntapStep`
(`UNTIL_CONTROLLERS_NEXT_UNTAP_STEP`), `PermanentChangeEvent` turning a permanent face up (`WHILE_FACE_DOWN`),
`SpellEvent.Cast` (the spell-cast ends) and `ActionEvent.Planeswalked`
(`UNTIL_PLANESWALK`). A test ends a duration the same way: `gd.rulesEvents.occur(new TurnEvent.Cleanup(...))`.
A "for as long as" duration (CR 611.2b) ends as its condition stops holding, so it ends where the state changes, not
at a batch: the engine tells the clock `sourceLeft` (`PermanentRemovalService`, the orphaned-Aura sweep),
`trackedPermanentPhasedOut` (`PhasingService`: a "for as long as" duration tracking a permanent that phases out ends,
its source or the permanent it affects, the permanent itself included, CR 702.26f; "until it leaves the battlefield",
"until you lose control of it" and an attachment a rule or static ability keeps do not, CR 702.26d, 702.26g),
`sourceUntapped` (`TapUntapSupport.untapPermanent`, the one path every untap takes — untap costs and choices too —
via `CreatureControlService.onSourcesUntapped`), `sourceUnattached`
(every site that unattaches or moves an Aura or Equipment, before or after it sets `attachedTo`) and
`sourceChangedControl` (`CreatureControlService`'s control move). Which effects need their creator to control the
source is the clock's (`SOURCE_CONTROLLED`, and source-linked control, goad, attack-requirement, lock and grant
effects). `DurationClock.holds` judges the same conditions on the board for the control reconciliation's safety net.
Every end, by event or by state, undoes what the effect kept, copies included; control is
recomputed by the caller. As a permanent leaves the battlefield, `affectedLeft` ends the effects on it whatever their
durations (CR 400.7); they stay readable as its last-known information through `GameData.floatingEffectsOnPermanent`
(`departedPermanentEffects`) until their own durations would have ended them.

## 7. Classification notes

`LayerClassifier` (engine, `service/effect/LayerClassifier.java`, static registry) maps every
continuous-effect type to the `Layer`s it contributes to:
`classify(CardEffect, boolean fromOwnStaticSlot)` returns a `LayerClassification(layers,
characteristicDefining, colorSetting)`; `possibleLayers(Class)` returns the per-type union for
coverage checks. `fromOwnStaticSlot` means source == affected AND the effect comes from the
object's own static abilities — the CDA criterion. Consumed by `LayerSystemService`
(currently for the layer-4 pass only; effect types that throw on classification are treated
as legacy-only and skipped by the pass). **Every new static effect must be registered there** —
`LayerClassifierTest` walks all `StaticEffectHandlerBean`s and fails on unclassified types.

Reasoning behind the non-obvious mappings:

- **One effect, several layers, ONE timestamp.** `StaticBoostEffect` with granted keywords →
  L6 + 7c (keywordless → 7c only). `AnimateNoncreatureArtifactsEffect` (March of the
  Machines, Opalescence) → L4 + 7b per CR 613.4: the artifact stays a creature via L4 even when a later 7b
  setter (Lignify/Diminish) overrides the MV-based base P/T. Its filter is judged once, in layer 4; the 7b
  (and Titania's Song's layer 6) part applies to the permanents that instance animated there (CR 613.6), so a
  second March that found an already animated artifact sets no base P/T on it. The 7b part keeps applying to that set
  after the source loses its abilities in layer 6 (CR 613.6: the effect is its own `sameAbilityEarlierPart`). A count
  threshold (Starfield of Nyx) is a `ConditionalEffect` around it: the condition is judged once, in layer 4, and the
  wrapper's 7b part applies to what it animated there (the set is keyed by the wrapped effect, so the assembly's handler
  finds it).
- **7a vs 7b.** `SetPowerToughnessToAmountEffect` from the creature's own static ability is the
  `*/*` characteristic-defining ability → 7a with the CDA flag; anywhere else (granted,
  one-shot) → 7b. `SetBasePowerToughnessEffect` ("has base power and toughness X/Y") is
  ALWAYS 7b, even self-applied.
- **Color additive vs setting** (`colorSetting` on the classification): `GrantColorEffect`
  follows its existing `overriding` flag. Verified against Scryfall oracle text 2026-07-10
  (cache AND live API): Deep Freeze is "is a blue Wall **in addition to** its other colors
  and types" → ADDITIVE (the migration plan's earlier assumption that Deep Freeze is setting
  was wrong; the card class's `overriding=false` matches the oracle — SevenLayerTest's
  `colorSetterReplacesNaturalColor` was corrected in step 5 to use Nim Deathmantle, the true
  setter, instead). Incite "becomes red" and Grand Architect "becomes blue" replace colors
  (CR 105.3) → `BecomeColorsEffect` is setting unless `additive` ("in addition", Indigo Faerie). Nim Deathmantle "is black"
  (no "in addition") → setting (`overriding=true`).
- **`AllLandsAreCreaturesEffect` is L4, plus L5 when it names a colour.** The pass applies all of it: layer 4
  records the lands it applied to (`recordStaticAnimation`), also those already creatures, and layers 5 and 7b give
  exactly these lands the colour and the base P/T, even when the source lost its abilities in between (CR 613.6). Kormus
  Bell ("All Swamps are 1/1 **black** creatures") additionally sets the colour — a land has no mana
  cost and is therefore colourless (CR 202.2), so without a layer-5 contribution a later-layer lord
  reading the layer-5 state (Bad Moon's "black creatures get +1/+1") would not see the black.
  Living Lands and Nature's Revolt pass no colour and classify
  as L4 + 7b (the fixed base P/T is a timestamped 7b entry, so a newer
  or older base-P/T setter such as Lignify or an animated Mishra's Factory wins by timestamp).
  `EnchantedPermanentBecomesCreatureEffect` with a named colour (Living Terrain's green) is likewise
  L4 + L5 + 7b; its colour is harvested in layer 5, so a later colour-setting effect replaces it.
- **Changeling keyword grants are L4 + L6** (`GrantKeywordEffect` whose keywords contain
  `CHANGELING` → both layers, one timestamp): "gains all creature types" defines the object's
  creature types (CR 702.73a), a layer-4 contribution — so an Elf lord with an EARLIER
  timestamp still boosts a creature that gains changeling later (Amoeboid Changeling, Wings
  of Velis Vel) without needing CR 613.8 dependency. Keywordless-changeling caveat: the
  keyword itself remains removable in L6; a lose-all also hides the L4 contribution for
  FLOATING changeling grants (subtype leaves check the state's keyword OR the intrinsic one —
  a NATURAL changeling under a lose-all keeps its types via the intrinsic check, per §3).
- **CDA flag on the card borrowers** (`GainKeywordsOfCreatureCardsExiledWithSourceEffect` with a
  `source()` recipient, `GainActivatedAbilitiesOfExiledCardsEffect` → L6 + CDA; the keyword form
  with another recipient, Eater of Virtue's equipped creature, is plain L6): strictly, CR 604.3a limits CDAs to colors/subtypes/power/toughness — an
  ability-adding effect is NOT a CR-legal CDA. The flag is a deliberate modeling decision from
  the migration plan: these self-scans read out-of-battlefield zones only, so applying them
  before the timestamp-ordered L6 effects cannot change any outcome (a later "loses all
  abilities" strips the scanned keywords either way; ordering among grants is commutative).
  Every self form of the family is flagged for consistency.
- **Blood Moon** (`NonbasicLandsBecomeTypeEffect`) is L4 ONLY: the affected land losing its
  printed abilities is a consequence of the land-type override itself (CR 305.7), not a
  separate L6 contribution. Since step 11 this is modeled concretely: every land-type setter
  (`setLandType`) marks the state `printedAbilitiesRemoved`, which kills the land's own
  static-ability effects from layer 4 onward (§8 "Dependency" — existence).
- **Ability grants are L6 regardless of the granted ability's content**:
  `GrantEffectEffect`, `GrantActivatedAbilityEffect`, `GrantEquipByManaValueEffect` add an
  ability to the object; what that ability later does is the ability's business.
  A granted `StaticBoostEffect` (Gemcutter Buccaneer's Treasures, the KHM Runes' "Equipment has 'Equipped
  creature gets +1/+1 and has trample'") applies its own layer-6 keywords at the later of the holder's and the
  grant's timestamps (CR 613.7a): inside the grant's application when the grant is later, otherwise deferred
  (`applyDeferredGrants`) until right after the holder's own layer-6 effects, so a holder stamped anew after the grant
  keeps the relative order (a Rune of Flight on a re-equipped Colossus Hammer: the Hammer's "loses flying" first, then
  the granted flying). A dependency trial leaves a deferred part out: it is an effect of its own with its own
  timestamp, not something the grant, or the next effect tried after it, does. `applyL6Instance` skips that part when a layer-6 "loses all abilities" with a later timestamp
  than the grant hits the new holder (`lostToLaterAbilityLoss`): the ability's effect depends on the removal
  (CR 613.8a), so neither its keywords nor its 7c boost apply.
- **Devotion modifiers use a special board-wide query value**: `IncreaseDevotionEffect` is
  classified with the static-effect registry so its self handler is collected after text changes,
  then its controller modifier is stored on `LayeredBoardState` before other characteristic
  changes are evaluated. `GameQueryService.getDevotionToColor` and
  `getDevotionToColors` are the only devotion reads that add this modifier; dynamic amounts and
  devotion conditions must use those helpers.
- **Wrappers classify by what they wrap.** `ConditionalEffect` delegates to `wrapped()`
  (passing `fromOwnStaticSlot` through); `EnchantedPermanentConditionalEffect` unions both
  branches, since which branch applies is game-state-dependent. Their declared
  `possibleLayers` union is L4–L7d (conditions never wrap copy/control effects), and a `ConditionalEffect` also spans L3
  for Awestruck Cygnet's "is named Radiant Swan".
  Classification alone does not admit a wrapper to the pass — see `admitsConditionalWrapper`
  (§5).
- **Subtypes follow their card type** (CR 205.1a, 205.3d). A layer-4 effect that sets or removes a card type calls
  `removeSubtypesOfLostCardTypes`: subtypes correlated with a missing card type are put aside in the
  `CharacteristicState` and return as soon as an effect gives that card type back (a Theros God that a newer Opalescence
  makes a creature is a God again), unless an effect that sets the same class of subtypes came in between. Once every
  layer-4 effect has applied, the same check runs over the whole board, so a creature type granted to a Vehicle with no
  duration is there only while the Vehicle is a creature. "Isn't a creature" is therefore
  `RemoveCardTypeFrom(Attached|Target)PermanentEffect(CREATURE, ...)`, never `SetCardTypesEffect` with the other types:
  that would also wipe card types other effects gave it.
- **`AnimatePermanentsEffect` is L4** (step 17): "~ becomes a P/T creature" from an object's own
  static ability, always behind a condition today (Rusted Relic, Warden of the Wall, every Spacecraft through
  `AnimatePermanentsEffect.spacecraft`). The creature card type and the granted subtypes/card types are the layer-4
  contribution; a fixed base P/T is applied in 7b and the keywords in layer 6 at the source's timestamp, and all of it
  is one ability (CR 613.6), so an older Humility stops neither. Put those keywords in the animation, not in a separate
  `GrantKeywordEffect`. No static self-animation sets a colour today, and the pass doesn't apply one.
  Outside a static ability the effect is a one-shot resolution (manlands, Crew) that registers its
  own floating 7b entry and never reaches classification.
- **One-shot continuous effects** (future floating effects) are classified alongside the
  statics: copy (`BecomeCopyOfTargetCreature*`,
  `CopyPermanentOnEnterEffect`) → L1; control
  (`GainControlOfTargetEffect`, `ControlEnchantedCreatureEffect`,
  `TargetPlayerGainsControlOfSourceCreatureEffect`) → L2; `ChangeColorTextEffect` (Mind Bend)
  → L3; `LoseAllCreatureTypesEffect` → L4; `BoostEffect.target` (Giant Growth) → 7c;
  `SwitchPowerToughnessEffect` → 7d.
- **Global text changes** (`AllColorWordsBecomeChosenColorEffect`, Swirl the Mists) are the one
  layer-3 effect with NO classifier entry and NO handler. They stamp nothing onto objects;
  instead `TextChangeTransformer.globalColorWordReplacements(gameData)` scans the battlefield and
  the derived replacements are appended after each object's own `TextReplacement`s at every
  transform site (`LayerSystemService.collectInstances`, `seedLegacyColorAndAbilityState`,
  `PermanentFinisher.assembleStaticBonusUnguarded`). Rewriting every colour word to one word, they
  subsume an object's own colour-word replacements regardless of relative timestamps. Because the
  substitution is derived, `Permanent.getChosenColor()` is part of the board-cache hash.
  Not covered: colour words on spells while they are still on the stack, and the printed-text
  strings shown in `PermanentViewFactory` / `GrantedAbilityViewFactory` (display only).

## 8. Dependency (CR 613.8)

Within one layer/sublayer, effect A is **dependent** on effect B when (1) both apply in the
same layer, and (2) applying B first would change (a) whether A exists, (b) what A applies to,
or (c) what A does. Dependent effects apply AFTER what they depend on, regardless of
timestamps; within a dependency **loop** the dependencies are ignored and its effects apply in
timestamp order (CR 613.8b). Implemented in `LayerSystemService.applyInDependencyOrder` for **layers 4, 5, and 6**
(step 11), running only when a layer has 2+ non-CDA instances — the 0/1 case (overwhelmingly
common) skips the machinery entirely.

### Doctrine: "what it does" means "what it attempts to do"

Verified against official rulings (web, 2026-07-10) before implementing, because it decides
the detection function:

- **"Loses all abilities" vs. a grant to the same creature is NOT a dependency** — Humility
  doctrine: ordering is pure timestamps; a grant with a later timestamp than the lose-all
  sticks (SevenLayerTest pins this). The lose-all always *attempts* the same thing ("remove
  all") even though the concrete removal set differs, so it does not "depend" on earlier
  grants. Consequently the detector must NOT compare concrete state deltas.
- **Blood Moon vs. Dryad-of-the-Ilysian-Grove-style additive land types is NOT a dependency
  either** — timestamps decide (Dryad after Blood Moon → lands have all basic types). The
  earlier plan-era assumption that these were dependent was wrong.
- **The real dependency drivers** are (a) **existence** — Blood Moon's land-type set removes an
  Urborg-style land's printed abilities as part of layer 4 itself (CR 305.7), so the Urborg
  grant applies after Blood Moon and never does anything, both orders; and (b) **applicability**
  — Xenograft's "creatures you control" set grows when March of the Machines animates an
  artifact in the same layer, so Xenograft applies after March regardless of timestamps
  (also the Mycosynth-Lattice-family shape).

### Algorithm: trial application over operation fingerprints

Before a layer's non-CDA instances apply (the CDA prefix applies first per CR 613.2b, outside
the dependency relation), `applyInDependencyOrder`:

1. Computes each instance A's **fingerprint**: trial-apply A onto `RecordingCharacteristicState`
   copies of the current states (a `CharacteristicState` subclass that logs every mutator call
   as a normalized operation string — `addKeyword:FLYING`, `loseAllAbilities` WITHOUT its
   concrete result, `removeSubtypesIf` opaquely) and collect the per-permanent operation lists.
   A state is copied when the trial first reads it (`TrialStates`); iterating the map copies the rest.
   The trial board copies the L4 filter verdicts (CR 613.6) and land-type overrides; the active
   pass's board is swapped to the trial board for the duration so legacy handlers and nested
   queries read the trial states; all bookkeeping lands on the trial board and is discarded.
2. For each ordered pair (A, B): recompute A's fingerprint in a world where B was applied
   first; if it differs from A's base fingerprint, **A depends on B**. Operation strings make
   this "what A attempts": a changed target set or a vanished application (existence) changes
   the fingerprint; a merely different concrete outcome does not. Pairs where B's own base
   fingerprint is empty are skipped (a no-op cannot change anything), and so are pairs where B's
   base trial wrote nothing A's base trial read: each base trial records a `DependencyFootprint`
   (state reads and writes per permanent and characteristic, where abilities are four of them:
   keywords, static abilities, activated abilities and whether the abilities were lost, so that a
   keyword grant isn't tried against everything whose source has abilities; side-table keys read through
   `ReadTrackingSet`/`ReadTrackingMap` and written as found by diffing the tables afterwards).
   Until A reads something B changed, A runs as in its base trial, so k Equipment granting to one
   creature cost k trials, not k². Test JVMs run with `-DverifyLayerDependencyPruning=true`,
   which also trial-applies the skipped pairs and throws when one is a dependency (all of them up to 32
   instances in a layer, above that an evenly spread sample of at most 1,024: `DependencyPairSample`);
   `-DdisableLayerDependencyPruning=true` turns the pruning off. `LayerDependencyPruningTest` makes that comparison
   on random boards of real cards, and `RecordingCharacteristicStateTest` checks that every value a mutator changes is
   recorded as written under what a reader of it records.
   The parts of one permanent's abilities are also tried together (`addDependenciesOnParts`): Song of the Dryads makes a
   permanent a land and a Forest with two instances, and only both take a nonland permanent's abilities (CR 305.7).
3. Topologically sorts (Kahn) preferring the collected (timestamp, position) order; when no
   remaining instance is dependency-free, a loop exists — per CR 613.8b the whole loop applies
   next in timestamp order (`firstClosedLoop`: the loop that waits for nothing outside itself,
   earliest member first). An instance that waits for a loop without being in it applies after it,
   even with an earlier timestamp.

**Existence** is modeled in the apply path itself (`staticSourceAbilitiesGone`), which is what
the trials detect: a static-ability instance is skipped when its source's state has
`printedAbilitiesRemoved` (set by `setLandType` as part of the L4 type change, CR 305.7 —
checked from layer 4 onward) or `losesAllAbilities` (an L6 removal — checked from **layer 6**
onward only: ability removal is not retroactive on layers 1-5, a changeling under a lose-all
keeps its types, §3). The same check gates the 7b static setters and — via
`assembleStaticBonus`'s per-source `sourceAbilitiesGone` skip — all layer-7 handler outputs:
a lose-all'd lord grants neither its keyword nor its 7c boost (Adaptive-Automaton-under-Humility
doctrine), and a Blood-Mooned land's static grants stop entirely.
**Exception (CR 613.6):** an effect that already started applying in an earlier layer keeps applying
to the same objects in later layers even if its ability is removed. A card declares that a 7b setter
or a grant and a layer-3 or layer-4 effect are one ability with `partOfSameAbilityAs(earlierPart)`, which the
`SameAbilityPart` effects have: `SetBasePowerToughnessEffect`, `GrantKeywordEffect`, `GrantTriggeredAbilityEffect`,
`GrantActivatedAbilityEffect` and `GrantEffectEffect`. A station band's other abilities are grants to the source linked to
its `AnimatePermanentsEffect.spacecraft` (CR 722.2b), those over other permanents too: the Spacecraft has the ability.
The argument is the exact instance passed to `addStaticEffect`, e.g. the `ConditionalEffect` wrapper
for Goddric (Graaz's "are Juggernauts ... base 5/3"). The 6 or 7b step then keeps it, per target,
only where `board.earlyTargets(earlierPart)` has the target — ungrouped effects are unchanged. A
grouped `ConditionalEffect(SetBasePowerToughnessEffect)` is admitted in 7b by `admitsConditionalWrapper`
so its entry takes part in the layered pass. A mana-value animation (`AnimateNoncreatureArtifactsEffect`, bare or
inside a `ConditionalEffect`) is its own layer-4 part, and so is an `EnchantedPermanentBecomesCreatureEffect` and an
`AnimatePermanentsEffect` over permanents its controller controls (Bello, Bard of the Brambles): Animate
Artifact sets the base P/T of exactly the artifacts that weren't creatures when its type change applied. Floating effects are the
one-shot results of already-resolved spells/abilities and exist independently of their source.

**The Cairn Wanderer distinction:** its graveyard-scanning keyword gain is applied CDA-first
per the engine's 613.2 modeling (§7), NOT via dependency — reading out-of-battlefield zones is
not a same-layer dependency on anything, so the CDA prefix stays outside the dependency
relation entirely.

The ability borrowers (`GainActivatedAbilitiesOfOwnCreaturesEffect`: Experiment Kraj, Marvin, Robaran
Mercenaries) are ordinary dependency-ordered layer-6 effects, not characteristic-defining scans. Only the
pass runs their handler; the static-bonus assembly never does, so a lender read mid-layer-6 supplies only
what layer 6 gave it so far. Borrowers lending to each other are a loop (CR 613.8b): of two Experiment
Krajs the earlier gains the later one's ability, the later gains both of the earlier one's, its own included.

Graveyard static effects that modify other battlefield permanents implement
`GraveyardStaticEffect`. The layered pass collects those effects from the controller's graveyard
as synthetic source instances, so their ordinary static handlers can evaluate battlefield scope
and conditions while the graveyard card remains outside the battlefield.

Instant and sorcery spells on the stack are static sources too (CR 113.6): an effect wrapped in
`WrappedStackStaticEffect` functions only while its spell is on the stack.
`LayerSystemService.stackStaticSources` lists those spells, copies included (a copy copies the
original's abilities, CR 707.2); the layered pass and the static-bonus assembly wrap each one in a
synthetic source (`Permanent.forSpellOnStack`, whose id is the spell's stack-object id, so a granted
ability's grant source names that spell or copy) controlled by the spell's controller, with the CR 613.7d timestamp the spell got
when it was put on the stack (`StackEntry.stackTimestamp`, stamped by `GameData`'s stack list). The
board fingerprint hashes those spells, so the cached board drops their effects when they leave the
stack. Torrent of Lava's granted "{T}: Prevent the next 1 damage ..." uses it, binding "this spell" to the
grant source when the ability is activated.

Face-up schemes in the command zone (`GameData.faceUpSchemes`) are static sources the same way
(CR 314.4): the layered pass and the static-bonus assembly in `PermanentFinisher` wrap each one in
a synthetic source owned and controlled by the scheme's owner, so an ordinary `STATIC` effect such as
`StaticBoostEffect(..., Subjects.creaturesYouControl())` applies from the command zone. A face-down scheme
(`faceDownCommandZoneCards`, i.e. in the scheme deck) contributes nothing; the board fingerprint
hashes that face-down flag so abandoning a scheme invalidates the cached board.

### Limits

- **Reevaluated after each application (CR 613.8c)**, but only when an applied instance wrote something a remaining one
  read. Example: Manor Gargoyle's "has indestructible as long as it has defender" doesn't depend on a later grant of defender
  until an earlier effect took defender away.
- **Register one printed type change as one effect.** Dependencies relate effect instances, so "nontoken creatures
  you control are Forest lands" split into a `source()` grant and an `otherCreaturesYouControl()` grant is ordered as
  two unrelated effects: another effect waits only for the half that already changes something at layer entry. Use the
  subject that includes the source (`creaturesYouControl()`); `scopeTargets` judges the source like any permanent.
- **Detection is only as good as the recorded operations:** an effect whose applicability or
  parameters hinge on state OUTSIDE `CharacteristicState` (side conditions read from
  `Permanent`/`GameData`, e.g. tapped-ness, counters, chosen values) produces identical
  fingerprints in both worlds — false negative. No same-layer pair in the current pool hits
  this.
- **Normalization false positives are harmless:** two effects granting the same
  already-present subtype detect as mutually dependent (add-op appears/disappears) — a loop,
  which falls back to timestamp order, and their outcomes commute anyway.
- **7b/7d are not dependency-ordered:** 7b setters' applicability cannot currently key on
  another 7b entry (base P/T lives outside `CharacteristicState` during collection), and 7d
  switches only contribute parity. Layers 1-3 are outside the pass (L1/L2 are storage-derived,
  L3 applies at collection time).
- The assembly's `sourceAbilitiesGone` skip leaves out the 7a and 7c parts of a stripped source. The self-handler loop applies what a source that lost its abilities does to itself only when
  it belongs to an ability that started to apply in layer 3 or 4 (`appliesDespiteAbilityLoss`, CR 613.6).

## 9. Known limitations

The CR 613 migration and the move of every resolution-made change onto floating effects are complete; §11 sums up
where the code stands. Open limitations:

- **Dependency limits** (§8): blind to applicability conditions living outside `CharacteristicState`; 7b/7d and layers 1-3
  are not dependency-ordered.
- **Names and types** come from the finished state alone: `GameQueryService.typeChange` turns it into the `StaticBonus`
  (subtypes gained and `removedSubtypes`, all card types when they changed, supertypes gained, the name). A type-changing
  effect has no static handler; only `applyL4Effect` applies it. A conditional one needs a condition
  `ConditionBoardStability` knows, else the pass leaves it out, and test JVMs throw.
- **L1 gaps**: tokens copying permanents (face-down ones: `PermanentCopierService.faceDownCopiableCard`), enters-as-copy replacement
  timing, and the unfrozen runtime copy card
  (`Card.freeze` hardening gap — also the board cache's one blind spot).
- **L2**: equipment auto-unattach on control revert happens only for reverts to the default controller.
- **L3 transformer coverage**: the readers listed under "Known gaps" in the layer-3 status note (§5) don't see
  rewritten text yet; a text-changed filter shared across an ability's parts misses the CR 613.6
  verdict memo in the legacy funnel (acceptable drift, no current card hits it).
- **Predicates without a static answer**: a static ability's filter may use only the permanent predicates that can be answered
  while the layers are computed (`StaticFilterEvaluator`, about half of them); any other throws an
  `IllegalArgumentException`. When a card needs one, work out its recursion-safe answer and add it there. Never let it
  fall through to the read without a game: that answers "false" for "controlled by" or "is blocked", which a test for a
  missing bonus doesn't notice.
- **Conditions in a dependency loop** (CR 613.8b) may be judged twice with different answers; no pair of cards does it.
- **Creature or not**: with a layered state, only the state's card types say so (`StaticEffectSupport.isEffectivelyCreature`,
  `GameQueryService.isCreature`), those a departed permanent's bonus recorded included.
  `GameQueryService.wouldEnterAsCreature`, for a card with no permanent, still reads the abilities sources print.

## 10. Board cache (cross-query memoization, step 13)

Every external `computeStaticBonus`/`landTypeOverrideFor` call runs `LayerSystemService.beginPass`,
which used to recompute the whole-battlefield board every time — the AI (MCTS simulation,
`BoardEvaluator`, `CombatSimulator`) hammers these queries. The finished
`LayeredBoardState` is now **memoized per `GameData`**: `beginPass` computes a structural
fingerprint of every input the board computation reads and reuses the cached board
(`LayerSystemService.BoardCache(fingerprint, board)`, stored in the opaque
`GameData.layeredBoardCache` slot — the domain module cannot reference the engine type) when
the fingerprint is unchanged. A permanent's finished `StaticBonus` is kept with the board only while everything it reads
is in the fingerprint (`ConditionBoardStability.settlesPowerToughness`, below); otherwise the assembly runs on every
external query, since it may read inputs the fingerprint deliberately does not cover (marked damage, turn and step
state, an amount that reads a power). Dynamic amounts used by
layer-7b base P/T setters are evaluated during board construction, so player life totals and recorded game losses are part
of the board fingerprint. So are the cards a look back in time leaves out of graveyard counts
(`graveyardLookBackExcludedCardIds`, while it isn't empty): the board computed as a batch's triggers are matched has a
threshold off that is on right after it. The wrappers the
pass collects (§5) are exactly those whose conditions read only fingerprinted state
— that is what `ConditionBoardStability` decides, so widening it means widening
`computeBoardFingerprint` too.

For read-only *batches* of queries there is `GameQueryService.withQueryScope(gameData, supplier)`:
it opens one pass around the whole batch (reusing an already-active pass when nested), so the
fingerprint is checked once and every `computeStaticBonus` inside hits the per-`Pass`
`bonusMemo` instead of re-assembling per query. The caller must not mutate game state inside
the scope — the memoized bonuses would go stale (same contract the nested-pass memo already
relies on). `CombatSimulator`'s attack/block searches use this to share one pass across all
`CreatureInfo` builds, block-legality queries, and creature scores of a decision.
`CombatDamageService` uses it for the first-strike check, the manual-assignment pre-check, and
— via `snapshotDamagePhase` — to capture per-combatant `CombatantStats` (P/T, combat keywords,
protection pairs) once per damage step; the dealing loop then runs on that pre-damage snapshot
(CR 510.4 simultaneity), while casualty determination stays on live queries so it sees infect
counters placed during the step. `GameQueryService.getEffectiveCombatDamage` also opens a scope
internally to share one pass across its power/toughness/battlefield-scan reads.
Every other question that asks the layers more than once opens a scope of its own too (cast and activation legality,
mana sources, targetability, one permanent's triggered abilities, the detection half of the state-based actions):
opening a pass with nothing changed still fingerprints the board, and tens of thousands of those per iteration were
half of the Hard AI's search. A scan whose finds resolve as it goes on (the tapped-for-mana triggers, CR 605.4a) can't
hold a scope; it asks in one whether anything is there to find (`EventAbilitySupport.anyPermanentWatches`).
`TargetTriggers.trigger` detects every becomes-the-target trigger of one targeting event inside
one scope (CR 603.2: they all trigger on the same event). Each target runs a scan of the
controller's battlefield per kind of becomes-the-target ability, so unscoped this was targets × scans × permanents fingerprints of an O(board)
hash — a 100-target Fireball over 100 creatures spent ~20 s re-confirming an unchanged board.
Detection writes inside the scope, but only state neither the board nor the assembly reads
(triggered abilities on the stack, log lines, queued choices/may abilities, once-per-turn
markers); the pending-target prompts it queues are started after the scope closes.
`LibraryTriggers` (a draw), `TapTriggers` (a permanent becoming tapped) and `RulesEventPipeline` (a zone-change
batch's observer and moving-object candidates; one attack, block, spell, control-change, crew, day/night, Room, Saga or
entry-caused-trigger event) detect in one scope each on the same terms. The tapped-for-mana events
stay unscoped: a triggered mana ability resolves as it triggers (CR 605.4a), and a later scan must see what it changed.
So do damage and combat damage detection (they record the turn's damage history, which static conditions read, as
they go), life events (a win check), actions (a player losing) and attachments ("as this becomes attached" choices).
A step or phase beginning finds and matches its candidates in one scope and puts the matched abilities on the stack
after it closes (an ended delayed ability is removed there). The read-only board lookups that judge each permanent in
turn open one scope each: `StaticAbilitiesInForce` (once a permanent can answer for the type asked about),
`BlockLegalityService.createBlockLegalityContext`, `AttackLegalityService`'s attack-target ids,
`CombatCostPaymentService`'s costs other permanents impose, `TurnProgressionService.hasRunedTerror`,
`DrawService`'s look-at-top-choose-one replacement source and
`ReplacementOrderService`'s search for what replaces an event.
A pass also memoizes each permanent's active static effects (`Pass.activeStaticEffects`, on the bonus memo's terms),
the board-wide yes/no scans (`Pass.boardScan`: `anyStaticEffect`,
the printed-effect presence checks in front of `isCreature`'s animation scans, and `anyManaAbilityLock` and the
board-wide tap-ability lock check in front of `canActivateManaAbility`'s per-source lock walks), and answers `findPermanentController` from a battlefield index it builds after a few lookups, each answer checked
against the battlefield it names. A question about static abilities asks
`StaticAbilitiesInForce` (`all(gameData, type)`, `controlledBy(gameData, playerId, type)`, `of(gameData, permanent, type)`
for one permanent's, `has(gameData, permanent, type)` whether it has one, `attachedTo(gameData, host, type)` for its
attachments' own) rather than looping over the
battlefields: it gives each effect in force with its permanent (null for a plane's or an emblem's) and its controller, printed
and granted ones, conditions judged, abilities the permanent lost left out. `InForce.sourceId` is the permanent's or plane's id
(null for an emblem), `sourceKey` also tells emblems apart, and `conditionContext` is what a condition inside the effect is
judged in; code without the reader injected takes it from `GameQueryService.staticAbilitiesInForce()`, and a unit test over a
mocked query service from `ActiveStaticEffectStubs`. `ownOf` gives a permanent's own without the granted ones and `grantedTo` the granted alone, for a
rule that treats the two apart. A replacement or prevention option built from an ability takes its key from `InForce.key` and its
label from `InForce.source`. `StaticAbilityReaderArchTest` fails for a method that takes the card of a
permanent, plane or emblem and reads `getStaticEffects()` off it; one that reads what is printed on purpose is named there with why. While a pass builds its board or a bonus is being
assembled (`isStaticEvaluationActive`) the granted ones are those the pass gave so far: such an answer isn't final and is
never memoized. The reader passes over every object whose static effects can't answer for the type (`Card.getStaticEffectTypes`,
computed with the card's ability index), and looks for granted ones only when something on the board says it grants the type
(`CardEffect.grantedStaticEffectTypes`): **an effect whose handler grants a static effect must name its types there**
(`GrantedStaticEffectTypesTest`), and a new place the layers take effects from belongs in `StaticAbilitiesInForce.anyGrantedTypes`. Test JVMs
run with `-DverifyStaticEffectTypes=true`, which compares each answer with one that passes over nothing and throws if they differ.
`ReplacementOrderService` collects each event's applicable replacement and prevention effects, previews the
pure ones and decides whether their order matters inside one scope (a candidate source's `applicable` and
`transform` change nothing): each `DamageCandidateSource` rule scans the battlefield, so unscoped every damage
event paid rules × permanents fingerprints.
State-based sweeps that act as they go (`AuraAttachmentService.removeOrphanedAuras`/`enforceAttachmentLegality`,
`StateTriggerService.checkStateTriggers`) judge permanents in one scope until they find one to act on, close it,
act, and open a new one for the rest: a clean board costs one fingerprint per sweep, and each later permanent is
still judged against the state the earlier action left. The read-only ones (the departure batch's Aura prediction,
the legend-rule search, the speed check) run in one scope each.
`DepartureService.gather`/`choose` find a departure batch's destruction and death replacement
questions inside one scope (both change nothing; the questions are asked once it closes) — each
permanent's lookups scan the whole board, so a 100-creature V.A.T.S. paid a fingerprint and an
assembly per permanent looked at, per creature. Performing the batch can't share one scope, since
the board changes between removals; instead each removal's read-only source scans
(the outcomes `ZoneMoveReplacementService` works out, the lost-printed-ability watcher record)
open their own, as does the batch's snapshot loop (`DepartureService.perform`, before anything is
published or removed). So does each batch of zone-change trigger
detection — `RulesEventPipeline` judges every observer's and moving object's ability for one batch of
zone-change events in one scope, since matching only puts abilities through the stack door (same
CR 603.2 argument and write audit as becomes-the-target), and `RulesEventPipeline.triggerEnteringObservers`, which runs
once per entering permanent, does too: unscoped, creating n tokens cost n × permanents fingerprints. State an assembly may read — the death counts and the
`graveyardLookBackExcludedCardIds` set/cleared around the look-back call — is written between those
scopes, never inside one; `removeFromBattlefield`'s last-known reads stay unscoped, because they write
the live permanent's `lastKnownPower` (read by `PermanentPowerDifferentFromBasePowerPredicate` while
it is still on the battlefield) and can destroy an attached permanent on unattach. Independent of
scopes, `assembleStaticBonusUnguarded` leaves out battlefield sources with nothing to apply — no
printed static effect, no static effect the pass granted them, no floating static grant to
themselves — so a target's assembly costs the board's static sources, not its size. (A handler that compares its target
with every permanent multiplies the two again: `StaticEffectSupport.applySharedCreatureTypeBoost`, Coat of Arms,
narrows by creature type before it asks whether a permanent is a creature, which can scan the board.) Which sources those are (and
their CR 613.7 order) doesn't depend on the target, and neither does what each of its abilities is once the pass is over: its handler, its
words after text changes, whether it functions there and whether the source still has it. `PermanentFinisher`
decides that once and keeps it on the finished board (`LayeredBoardState.finish`), so it lives exactly as long as the
fingerprint holds; a board computed for a hand, an entering permanent or an excluded protection keeps its own. Each
finish then only judges what is per target: whether the source is on the target's battlefield, and whether it is
the target itself. Abilities that do nothing in 7a or 7c aren't among them. Test JVMs run with `-DverifyStaticSourceCache=true`, which
collects again on every reuse and throws if the sources changed — a scope that mutates what the collection reads,
or an input the fingerprint misses, fails the test instead of reading stale sources. The finished board also keeps
each battlefield permanent's finished `StaticBonus` while `ConditionBoardStability.settlesPowerToughness` accepts every
ability in force that works in 7a or 7c, emblems' included, and the permanent's own: they read only what the fingerprint
covers. A new effect in those sublayers is refused until it is listed there; list it only when all it reads is hashed.
Not kept: an answer given in the middle of another finish, one for a permanent off the battlefield or for a named
controller, and any in a Planechase game. Test JVMs finish again on every reuse and throw when the bonus differs. The `bonusMemo` is keyed by
object identity, not id: a dying permanent's LKI snapshot (`leavingTogether`) shares the
live permanent's id but assembles on its own, so a scope that reads both never hands one the other's
bonus. Target legality runs scoped as well: `TargetLegalityService.checkMultiSpellTargets` (every
public overload funnels into the scoped one) and `checkSpellTargetGroup` at cast, and
`isTargetIllegalOnResolution` as a spell or ability resolves (its only writes are the entry's
illegal-target marks and a dropped primary target, which no layered read looks at) — each target's
protection, hexproof and "can't be the target of" checks are layered queries. Within it the
`SHARE_TOUGHNESS` recheck compares each legal target with the first. Note that
only `computeStaticBonus` and the `activeStateFor`-first queries (`hasLostPrintedAbilities`,
`hasLostAllAbilities`, subtype/keyword reads) answer from the scope's board — a direct nested
`beginPass` still fingerprints. A pass over an assumed hand nested in a scope (below) that
misses the cache reuses a board an earlier nested pass of the same scope computed for that fingerprint
(`Pass.nestedBoard`).

**A question about a hand the game doesn't have** (a spell is priced after it left the hand it is cast from, CR 601.2a, 601.2f)
changes no hand: `GameQueryService.withHand` opens a pass of its own that carries the assumed hand, and nested passes inherit
it. Everything that judges an amount, condition, filter, static ability or cost change reads hands through
`LayerSystemService.handOf`, never `GameData.playerHands` (`HandReadArchTest`); so does the fingerprint, so a board built for
one hand size is never served for the other. Such a pass never fills `layeredBoardCache`; the prices of every hand card in
one playability sweep share one nested board.

**A question about an entering permanent** (CR 614.12) changes no battlefield: `GameQueryService.withEnteringPermanent` opens a pass
whose layers have it (`Pass.enteringSlot`), last and with the newest timestamp (CR 613.7d). Lookups by id (`findPermanentById`,
`findPermanentController`) find it; scans of the battlefields don't, so nothing counts it. The pass computes a whole board and
never fills `layeredBoardCache`: ask only once something is there that needs the answer.
In 7a and 7c the permanent's own static abilities apply to it and to nothing else; in layers 3 to 6 they still reach
the others of that board, so ask such a pass about the entering permanent only.
Whatever a pass prepares by walking the battlefields has to do the entering slot too: full-text copies (Volrath's Shapeshifter)
are brought in line for it separately, with its own card in a graveyard ignored.

### Invalidation contract

There is **no mutation counter to bump** — this is a deliberate deviation from the original
"modCount in the mutation funnels" plan: step 12 documented many direct `Permanent` field
writers with no funnel (bucket-only keyword grants, animation flags, ...), and tests
(SevenLayerTest included) mutate battlefield lists and permanents directly. The honest scheme
is to **re-derive validity from the inputs themselves on every query**: the fingerprint hashes
battlefield composition/order, player life totals, every pass-read `Permanent` field (tap state, attachments,
counters, chosen values, P/T modifiers/overrides, animation state, granted/removed
keywords/colors/subtypes/types, lose-all flags, text replacements, persistent granted
activated abilities), the current `Card` identity (L1 copy swaps) plus, for unfrozen cards only,
printed values and the identity of each of its abilities (insurance for `TestCards.mutableCard` and
clone runtime copies; abilities are immutable and a change replaces one; a frozen card's mutators
throw, so identity covers it), the floating effects, graveyard/exile contents (CDA
scan inputs) and hand sizes (as the pass sees them, `handOf`), and `timestampCounter`. **The canonical input list lives in the
`computeBoardFingerprint` javadoc — extend it whenever the pass starts reading a new input.**
A stale fingerprint can only produce a false MISS (safe recompute); a false HIT requires a
64-bit hash collision on the same `GameData`. The fingerprint is O(board) cheap field reads
(~40 mixes per permanent), orders of magnitude cheaper than the pass it guards.

The flip side of the contract: **anything the fingerprint does not cover must not be read by
the board computation.** Conditional wrappers are the enforced case: the pass applies one only when
`ConditionBoardStability` lists its condition as reading hashed state. In the test JVMs `-DverifyConditionBoardStability=true` judges every listed condition again on each reuse of a
board and throws when its answer changed.

### Safety invariants

- **The finished board is read-only.** `l4FilterVerdicts` and the states are only written
  while `computeBoardState` runs; dependency trials swap in throwaway trial boards; assembly
  and predicate leaves only read. That is what makes sharing one board across queries (and
  threads — immutable entry, `volatile` publish, racing fillers overwrite benignly) sound.

### Display provenance (`LayeredBoardState.provenance`)

The board additionally records **per-source attribution lines** (`ModifierLine`, a domain
record) for the client's hover breakdown: the layer-6 application sites record keyword
grants/removals and lose-alls with their source as `GameText` (a face-down source named only to
the players who may look at it, CR 708.5; a floating effect's through
`FaceDownVisibility.effectSource`), `applyLayer7b` records every
base setter in resolved order (base lines fold last-wins per component downstream), and
`applyLayer7d` records each switch (parity derived from the line count). Provenance is a pure
function of the same fingerprinted inputs as the rest of the board (who controls a player is one,
since a face-down source is named to that player too, CR 724.4), so caching the board
caches it too; trial boards get their own discarded map. The assembly side lives in
`GameQueryService.explainStaticBonus`: it re-runs `assembleStaticBonus` with an explain
recorder that diffs the accumulator around each source's handlers (7c boosts, emblems,
conditional wrappers, the 7a self-CDA base), appends the board lines, and merges one line per
source (base/switch lines keep their order — folding is order-sensitive). Only
`GameViewProjectionFactory` calls it (per broadcast, per permanent); rules code and the AI never
pay the diffing cost, and `PermanentView.modifierLines` carries the result to the client, its
sources rendered once for everybody and again for each viewer where one names a face-down source
(`GameViewProjectionFactory.applyPrivateBoardText`).
The layer-6 board also keeps engine-internal source attribution for non-keyword effects granted
through `GrantEffectEffect` and for direct scoped protection grants from Auras/Equipment. View
construction filters that provenance against the final layered ability state, formats the
surviving effects (`GrantedAbilityViewFactory.create`) and renders them as `GrantedAbilityView`
records for each viewer (`GrantedAbilityViewFactory.render`), sending only their display text and
source name — raw `CardEffect` records never cross the wire. Chosen-color protection and temporary
unblockability are projected from their final runtime state; source attribution is omitted when
legacy storage did not retain it.
One-shot pumps (floating layer-7c boosts on the permanent) are
attributed to the card that made them; anything else unattributed the client reconciles as an
"Other effects" remainder against the aggregate fields, which stay authoritative. Pinned by
`ModifierExplanationTest`.
- **AI simulation copies start cold**: `simulationCopy()` builds a fresh `GameData` and never
  copies the slot, so a simulated board can never be served to the real game or vice versa
  (the shared-`Card` leak precedent). Pinned by `LayeredBoardCacheTest`.
- **Escape hatch**: `-DdisableLayerBoardCache=true` restores the recompute-every-query
  behavior (also how the benchmark measures before/after from one build).
- **Known gap**: mutating the one unfrozen runtime copy card in place after a query was
  cached would not invalidate (identity + printed values are hashed, added abilities only by
  relevant ability counts); today Cryptoplasm/Evil Twin exception baking happens inside the same
  resolution as the copy swap, so no query can intervene.

### Benchmark

`LayerPassBenchmarkTest` (application `layers/`, run with `-DlayerBench=true`, add
`-DdisableLayerBoardCache=true` for the pre-cache baseline): 24-permanent static-heavy board
(anthems, lords, Blood Moon, March, Maro, Nightmare, Lignify/Dub attachments), sweeps of 4
layered queries per permanent (96 external queries/sweep), time-boxed. 2026-07-10 numbers
(dev machine, test JVM `-XX:TieredStopAtLevel=1`; ratios are what matter):

| Scenario | before (cache off) | after (cache on) | speedup |
|---|---|---|---|
| steady state (no mutation between sweeps) | 6.2 sweeps/s ≈ 595 queries/s | 280.9 sweeps/s ≈ 26 970 queries/s | ~45× |
| one tap-toggle per sweep (recompute every sweep) | 6.2 sweeps/s ≈ 593 queries/s | 163.3 sweeps/s ≈ 15 678 queries/s | ~26× |

The mutating case still wins big because a sweep is 96 queries: before, every query recomputed
the board; after, only the first query after the mutation does.

2026-10-30, hashing frozen cards by identity only (no walk of each card's abilities per
fingerprint), same build otherwise: steady state 433.9 → 753.0 sweeps/s, one tap-toggle per sweep
351.5 → 538.0 sweeps/s.

---

## 11. Current state

- **Every change a resolution makes is a floating effect** with a `Duration` (§6): characteristics (copies, control,
  text, types, colours, abilities, keywords, protection, P/T) in their layers, rules changes on a player, a permanent,
  a card or the game after the layers (CR 613.10, 613.11). `GameData` alone changes `floatingEffects` (§6), and
  `DurationClock` ends each effect at its rules event or as its "for as long as" condition stops holding (CR 611.2a,
  611.2b). No `Permanent` or `GameData` field mirrors such an effect, and `Permanent`'s `GameData`-less accessors
  (`hasKeyword`, `getEffectiveColor(s)`, `getEffectivePower/Toughness`, the type checks) are intrinsic only: ask
  `GameQueryService` with a `GameData`. What a permanent did this turn is read from the turn history
  (`architecture/game-state.md`).
- **Delayed triggered abilities are not floating effects**: each is a `TemporaryGlobalTriggeredAbility`
  (`architecture/triggers.md`), including boons, watcher lists and opening-hand reveals.
- **Rules effects stay out of the layers.** A static blocking, attacking or untap restriction ("creatures you control
  with power 1 or less can't be blocked", Tetsuko Umezawa) has no `LayerClassifier` entry and no static handler; the
  legality services read it straight off the static abilities and judge its filter on the fully layered board
  (CR 613.11), so a P/T filter sees layer 7 (`ControlledCreaturesMatchingCantBeBlockedEffect`,
  `GameQueryService.controllerMakesMatchingCreaturesUnblockable`). No card has a P/T-filtered layer-4/5/6 grant, so
  "layer N never reads layer >N" (§5) holds.
- **Recursion safety is ambient**: `GameQueryService.isStaticEvaluationActive()` is true inside a static-bonus
  assembly or while `LayerSystemService.buildingBoard()` reports an unfinished board on this thread (the whole `Pass`
  parent chain); condition and amount evaluation then take their recursion-safe branch instead of re-entering the pass.
- **Basic land mana follows the layered land types**: `GameQueryService.intrinsicBasicLandManaColors` derives each
  colour from the effective basic land subtypes, so an added land type needs only `GrantSubtypeEffect`; a separate
  `GrantActivatedAbilityEffect` would leave a stale mana ability after a later effect replaces the type. It and
  `getOverriddenLandManaColors` are empty for a land that lost all its abilities, which keeps its types.
- **Tests**: `SevenLayerTest` (100/100) and `LayerDependencyTest` are the spec; `testutil.PermanentGrants` gives and
  reads floating grants; a test ends a duration by emitting its event (`gd.rulesEvents.occur(...)`).
- **History**: the per-step migration log (steps 1-20) is in `git show e59a9b3e0b:agent-docs/LAYER_SYSTEM.md`.
