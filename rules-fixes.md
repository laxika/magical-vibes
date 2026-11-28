# Rules fixes: the effect cleanup's open defects

A step-by-step plan for the 252 open defect lines in `refactors-to-do.md` entry 18 ("Rules defects seen during the effect
cleanup"). The lines are split into **runs**: one subagent each. Runs are grouped into **tracks** by the engine area they change.
Runs in one track go one after the other. Runs in different tracks go in parallel, a wave at a time, each agent in its own
worktree, and the orchestrator merges them.

To start, use the orchestrator prompt at the bottom. The brief for one agent is under "Agent brief".

## Line IDs

Each line has an ID: a group letter and its position in that group's list in entry 18 **as of commit `0e1a0e686aa`**. The IDs
stay valid after lines are deleted from entry 18, because they always refer to that commit.

| Letter | Entry 18 group |
|---|---|
| F | Face-down and lost-ability reads (12) |
| M | Two-player assumptions (`getOpponentId`, first seat) (17) |
| S | Simultaneity and APNAP (23) |
| E | Missing events or records (16) |
| T | Wrong targets and choices (22) |
| P | Payments and costs (25) |
| L | Layers and copy values (19) |
| H | Logs and hidden information (10) |
| O | Other (108) |

Print every line with its ID:

```
git show 0e1a0e686aa:refactors-to-do.md | awk 'BEGIN{split("F M S E T P L H O",k," ")} /^## 18\./{on=1} on&&/^---/{on=0} on&&/^#### /{g++; n=0} on&&g&&/^- /{n++; print k[g] n ": " substr($0,3)}'
```

Pipe it to `/usr/bin/grep -E '^(S1|S9|E5):'` for a run's lines. A few lines in entry 18 were cut off mid-sentence (L1 Wickerwing
Effigy, O63 Library of Leng, O66 Gix, O106 Sarulf). The full queue line, which says where the defect was seen and gives more
detail, is in `git show 3b0d60d42d4:effect-cleanup-queues.md` under "Defect queue". Grep it for the card or class name.

## Status

| Track | Runs | Status |
|---|---|---|
| 0 Owner and bookkeeping | 0 | moves done; owner questions asked after the last run |
| DM Damage | DM-1, DM-2, DM-3 | DM-1, DM-2, DM-3 done 2026-11-27 |
| FC Free casts and casting from other zones | FC-1, FC-2, FC-3, FC-4 | FC-1 to FC-4 done 2026-11-27 (FC-4: O86, O90, O91, N77 left) |
| CP Casting permissions and cost readers | CP-1 | CP-1 done 2026-11-27 (N11 left: needs N77; O14's Lukka subtype left) |
| MP Multiplayer opponent choices | MP-1, MP-2 | MP-1, MP-2 done 2026-11-27 (Triskaidekaphobia, H7 for the owner) |
| CT Counters | CT-1, CT-2 | CT-1, CT-2 done 2026-11-27 |
| EB Entry and leave batches | EB-1, EB-2, EB-3 | EB-1, EB-2, EB-3 done 2026-11-27 |
| PY Payments | PY-1, PY-2, PY-3 | PY-1, PY-2, PY-3 done 2026-11-27 |
| TR Triggers, subjects and targeting | TR-1, TR-2, TR-3 | TR-1, TR-2, TR-3 done 2026-11-27 (TR-3: T5's caller sweep left) |
| LS Library searches and reveals | LS-1, LS-2, LS-3 | LS-1, LS-2, LS-3 done 2026-11-27 (N89, N90 to MC-2e) |
| TK Tokens and copies | TK-1, TK-2 | TK-1 done 2026-11-27; TK-2 done 2026-11-27 (T1 left: choices keyed by their linking ability) |
| FD Face-down and hidden reads | FD-1, FD-2 | FD-1, FD-2 done 2026-11-27 (FD-2: H1 left, latent) |
| LY Layers, protection, text changes, linked abilities | LY-1 to LY-5 | LY-1 to LY-5 done 2026-11-27 (LY-5: L11 left, O33's copied readers of every link left) |
| DR Draws | DR-1 | DR-1 done 2026-11-27 (E6's plural "one of them" readers: owner question) |
| CB Combat | CB-1 | CB-1 done 2026-11-27 (M11's block half left: it needs multi-defender combat damage) |
| PP Perpetual changes | PP-1 | PP-1 done 2026-11-27 (L8, O47 left; O41's hand half left) |
| PL Each player chooses, then all act | PL-1 | PL-1 done 2026-11-27 (Gilded Ambusher's damage reading for the owner) |
| MC Single cards | MC-1, MC-2 | MC-1 done 2026-11-27 (O13's direct counter removals left; O81 for the owner); MC-2a, MC-2b, MC-2c, MC-2d done 2026-11-28 (MC-2b: N62's stack half is N92; MC-2c: N50 dropped; MC-2d: N25 dropped, N80 left); MC-2e done 2026-11-28 (S8 for the owner, N97 added); MC-2f done 2026-11-28 (N75 dropped; N81's activation half and N83's library half dropped); MC-2g done 2026-11-28 (N82, N91 to N97 fixed; N93's amount for the owner; N98, N99 left for later; N100 fixed by the orchestrator). MC-2 done; left: N80, N98, N99 |
| AI Hard / easy AI | AI-1, AI-2 | AI-1, AI-2 done 2026-11-27 |
| UI Frontend | UI-1 | UI-1 done 2026-11-27 |
| LG, CL Logs and non-rules cleanup | LG-1, CL-1 | CL-1, LG-1 done 2026-11-27 |
| FT Missing features | FT-1, FT-2 | FT-1, FT-2 done 2026-11-27 (N86 to MC-2e) |
| Z Close | Z | bookkeeping done 2026-11-28 (entry 18 held the 50 lines left; they were fixed or moved one by one and entry 18 closed 2026-11-28; full suite run still to ask) |

## Ground rules for every run

- **Rules accuracy first** (AGENTS.md). Read the line, then confirm it **with a test that fails on the current code** before you
  fix anything. Many lines say "Unverified" or "Unsure". If the test passes on the current code, the line is not a defect:
  drop it, keep the test as a pin if it covers something untested, and give the reason in the report.
- **The line is a lead, not a spec.** Read the code it names to the end. Check Oracle text with the Scryfall MCP `get_card` and
  rulings with `get_rulings`. Verify every CR number with the `rules` MCP `get_rule`, **including the numbers in the line
  itself**: some were written from memory. A line the rules and rulings don't settle becomes an owner question. Leave the code
  as it is, and put the question in the report.
- **Read first**: `AGENTS.md`, `agent-docs/ARCHITECTURE.md`, then only the topic file under `agent-docs/architecture/` that its
  table names for your area (`resolution.md` for anything a handler does). For what already exists, grep
  `agent-docs/architecture/effect-building-blocks.md`, `EFFECTS_INDEX.md` and `ORACLE_TEXT_EFFECT_MAP.md`. Never read them whole.
- **Reuse over creation.** Prefer an existing subject, step result, `Condition`, `DynamicAmount` or shared service (the damage
  pool, `ResolutionCostPaymentService`, `payFreeCastCostIncreases`, the entry batch, the leave batch) over a new class. Never add
  a parameter that only one card sets. A new effect or predicate gets its `agent-docs/` rows.
- **Grep every reader** of a class or method before changing it: engine, `magical-vibes-ai`, networking, application tests,
  card tests, `agent-docs/`, `.claude/skills/`. A shared handler serves cards with different rulings: when two cards need
  different answers, fix with a per-card component, not a handler-wide rule.
- **Tests.** Resolve real cards through the harness (`BaseCardTest`). Every method and `@Nested` class has a `@DisplayName`. No
  white-box wiring tests, and never assert Scryfall metadata. Use `setHand(List.of())` where the random opening hand could
  interfere, and `withAutoStop` rather than adjusting expectations. If unit tests exist for a service you extend, add tests there
  too.
- **What to run.** Run the tests of every handler and service you touched, plus the test classes of every card using a changed
  effect or service path (`python3 -I scripts/effect-inventory.py --tests-for <Class>...` prints the Gradle arguments). Use fully
  qualified names with no wildcards, and one `--tests` list per Gradle test task. Run one Gradle at a time per worktree, always
  with `bash ./gradlew`. Add the whole `magical-vibes-ai` module whenever the AI reads what you changed. Count results from the
  JUnit XML files by name. **Never run the full suite.** Compile every module's main and test sources and all card-test modules
  before reporting.
- **Don't regress** the invariants in `ARCHITECTURE.md` (card freezing, the layer system, thread safety, Jackson 3 imports,
  immutable views).
- **Shared docs.** Don't edit `rules-fixes.md`, `refactors-to-do.md`, `scripts/effect-audit-ledger.csv` or the
  `EffectCountRatchetTest` baselines. Put what they need in the report. `agent-docs/` rows for your own new or changed classes
  are yours to write.
- No banner comments. No `CONVERSION_VERSION` change unless you touch a mapping file AGENTS.md lists; if you do, say so. No
  commits.

## Sequential mode (owner's instruction, 2026-11-27)

The runs are being done one at a time, in wave-table order, each by one fresh agent working **directly on main** (no worktree,
no sync patch, no merge). So the shared-docs rule changes: the agent of a run does its own bookkeeping.

- It fills in its run's "Outcome" line and its track's Status row in this file.
- It deletes from `refactors-to-do.md` entry 18 every line it fixed or dropped. For a line it fixed only partly, it edits the line
  down to what is left. It updates the group's count in the heading.
- It appends each new owner question to entry 17's "Open questions", dated, with the run ID.
- It adds each new defect it saw and did not fix to the later run that owns that area, as the next free `N<n>` line (one
  sentence, "seen in <RUN>"), or to MC-2 if no run fits.
- It adds the ledger rows and moves the `EffectCountRatchetTest` baselines if it deleted or added effect classes.

The orchestrator reviews the diff, runs the architecture tests and a compile of every module, then commits and pushes the run. A
line that needs the owner's answer is left and collected for the end.

## How the orchestrator runs a wave

1. Pick up to **four engine runs** from different tracks whose "Avoid" lists don't name each other, plus **one off-engine run**
   (AI, UI, LG, CL). Follow the wave table below unless a run's outcome changes the picture.
2. Before launching, sync main's uncommitted state into each worktree. Write `git diff HEAD` to a patch, plus a tarball of the
   untracked files. Put the worktrees under the session scratchpad on `/`, because the ramdisk can't hold four.
3. Launch fresh agents: `Agent` with `model: opus`, `effort: medium` and `isolation: worktree` for engine and AI runs. LG-1,
   CL-1 and UI-1 can use `model: sonnet`. Each gets the agent brief with its run ID. Tell each agent to apply the sync patch,
   symlink `card-data-cache`, and never `git stash` (the stash is shared across worktrees).
4. Each agent reports in its final message. Agents can't write report files, so save each report yourself.
5. Merge each worktree into main:
   - Get the diff with `git -C <wt> diff --cached HEAD --binary`, excluding `card-data-cache`, and apply it with
     `git apply -3 --index`.
   - Use a member-level 3-way merge for big files that both sides changed. Resolve the hunks to one side before re-splitting a
     file, and fail loudly on an unterminated member.
   - Then remove the worktree and its branch.
6. Review every diff against the Oracle text, rulings and CR text the report cites. Watch for assertions flipped to match the
   engine, handler-wide rules serving one card, and duplicate edits.
7. Run a combined targeted sweep on main:
   - every test class the wave's reports ran;
   - the architecture tests;
   - the AI module.

   Rerun any failure singly on a HEAD worktree to tell a regression from a known failure.
8. Update the bookkeeping:
   - set this file's Status table and the run's "Outcome" line;
   - delete the fixed and dropped lines from entry 18 (the "Prompt to start it" there points here);
   - add the new owner questions to entry 17;
   - add the ledger rows and ratchet changes.

   Then ask the owner to commit.
9. Before a wave that follows a big shared-service change (DM-1, FC-1, MP-1, EB-1), prune the Gradle build cache entries that
   are more than 2 hours old.

### Wave table

| Wave | Engine runs | Off-engine run |
|---|---|---|
| 1 | DM-1, FC-1, MP-1, CT-1 | AI-1 |
| 2 | DM-2, FC-2, EB-1, PY-1 | AI-2 |
| 3 | DM-3, FC-3, EB-2, CT-2 | UI-1 |
| 4 | TR-1, LS-1, EB-3, PY-2 | CL-1 |
| 5 | TR-2, LS-2, TK-1, MP-2 | LG-1 |
| 6 | TR-3, TK-2, FD-1, PY-3 | |
| 7 | FD-2, LY-1, DR-1, CB-1 | |
| 8 | LY-2, LY-3, PP-1, CP-1 | |
| 9 | LY-4, LY-5, PL-1, MC-1 | |
| 10 | FT-1, FT-2, FC-4, LS-3, then MC-2a to MC-2g (one at a time) | |
| 11 | Z | |

## Runs

Each run lists its lines, the code it will likely touch (a guess to check, not a fence), what it must not run beside, and notes.
"Outcome" is filled in by the orchestrator.

### 0. Owner questions and bookkeeping (orchestrator, no agent)

**Ask the owner** about the lines the rules don't settle, or that need an infrastructure decision. Some are already waiting in
entry 17. Until the owner answers, each one stays in entry 18 and no run touches it.

- S12 Tribute's "paid" check when an opponent's Halving Season halves the counters.
- T13 Nowhere to Run: should any player's spells and abilities be ignored for hexproof, or only its controller's?
- L2 Should Esix's copies carry the replaced copy's instructions (the T1 rider exclusions)?
- P21 Development: does each accepting opponent let its controller draw a card?
- P25 Madame Null at power 0: the U3b orchestrator decision Q4 vs HEAD's "pay 0 life" pin.
- O11 Set exchanges vs "can't be controlled by other players".
- O21 A seeded game random source (about 180 `ThreadLocalRandom` sites).
- O23 Reality Twist on unlisted land types.
- O24 Boseiju's rider under a land-mana replacement.
- O82 Decoy Gambit when its caster can't draw.
- O93, O97 Teammates' attackers (battle cry, "attacking creatures get"). The engine has no team play, so the question is
  whether to keep these lines at all.
- O6 Cards with no printing identity (conjures, spellbook drafts, hand-built cards): an infrastructure decision.
- O85 The client chooser for an "[A] or [B]" additional cast cost: a missing feature, so should it move to
  `missing-features-to-do.md`?

**Move to entry 16** (effect-cleanup leftovers). These are folds, not rules defects: O18 (two graveyard free-cast offers), O19
(colour-effect merges), O30 (Transcantation's new-targets offer), O79 (Confiscation Coup / Behemoth records; Behemoth's reflexive
"that permanent" stays in entry 18 for MC-2) and O84 (the Demonic Hordes / Infernal Denizen folds; MP-2 takes Infernal Denizen's
opponent choice).

Outcome: 2026-11-27, O18, O19, O30, O79's fold part and O84 moved to entry 16's step-10 parts (O79's Behemoth line stays in
entry 18). The owner's questions are asked once every run is done (owner's instruction).

### DM. Damage

#### DM-1. Pre-pool checks and prevention onto the damage pool

Lines: O9 (about 25 handler pre-checks of `isPreventedFromDealingDamage` skip the damage event), O54 (about 28 handlers still
ask `isDamageSourcePreventedWithLog` / `isDamagePreventedForCreature` first), O57 (the pool's protection rule for fight / bite /
combat), O58 (`resolveAnyTargetDamage` ignores `damageCantBePreventedFromSource`), O62 (player `DamageEvent` has no
can't-be-redirected flag), E13 (Errant Minion and Power Leak deal 2 − X instead of preventing X), F7 (`DamagePreventionService`
per-source preventions and the Aura's printed statics: face-down and lost abilities), O55 (`triggering()` damage logged twice).

Likely touches: `DamageSupport`, `DamagePreventionService`, the damage handlers in `normalfx`, `PlayerDamage*`.
Avoid: LY-3.
Notes: The goal is one way for damage to be prevented, so that every prevention and replacement can be ordered (the D24 / D26
direction; read their Findings in `git show 3b0d60d42d4:effect-cleanup-refactor.md`). Do the handlers in batches by shape, and run
each batch's card tests.

Outcome: 2026-11-27. Fixed: O54, O55, E13, F7 (deleted from entry 18); O9 and O57 fixed for every effect handler and edited
down (O9: Bomb Squad's handler, an owner question in entry 17, and the combat damage step; O57: combat protection). Dropped: O58
(the pool already reads the source's "can't be prevented", pinned in `PrePoolDamageChecksTest`), O62 (no card deals can't-be-redirected
damage to a player; Lava Burst's applies to creatures only). About 35 handler and choice-completion pre-checks gone (CR 616.1);
`isDamageSourcePreventedWithLog` / `isDamagePreventedForCreature` deleted; the pool's protection rule covers any noncombat dealer;
Errant Minion / Power Leak float the paid X as a source-and-player shield; `DamagePreventionService`'s static scans read active
statics. No effect class added or deleted, so no ledger or ratchet change. Tests: 1,072 XML files, 8,968 tests, 0 failures.

#### DM-2. Simultaneous damage and damage results

Depends on: DM-1.
Lines: S1 (multi-dealer damage dealt one dealer at a time: the bite, Rakdos Charm's third mode, Judgment of Alexander), S9
(Disorder deals its damage as two events), S3 and S21 (Ezuri's Predation: the player chooses the pairs, the fights are
simultaneous, and "those creatures" are read when counted), S22 (excess damage ignores other damage dealt at the same time),
E5 (`DealDamageTo…` loses a player hit when a replacement-order prompt reruns it).

Likely touches: `DamageSupport.beginDamageEvent`, `SequenceEffect.simultaneous` / `addSimultaneousEffects`, bite and fight
carriers.
Avoid: TK-2.

Outcome: 2026-11-27. Fixed: S1 (an effect's several dealers, and the sources of a simultaneous event that share a recipient,
deal through `DamageSupport.dealAtOnce`: the recipient is dealt one `DamageDealtEvent.Part.RECIPIENT` event with the total and
the summed excess, each source a `Part.SOURCE` event, so "whenever this is dealt damage" / "whenever you're dealt damage" trigger
once; CR 603.2c, 120.10, the Boros Reckoner ruling; Alpha Brawl, Rakdos Charm and Judgment of Alexander's retaliation), S9
(Disorder's two steps are one simultaneous event; Shadowbane's player half now shares its shield with the creature half for the
open event, either order). Deleted from entry 18. Dropped: S22 (none of the five excess-to-controller cards shares a damage event
with another source, so no other source's damage is dealt at the same time; CR 120.4a), E5 (no reader can see it: the
DEAL_DAMAGE step readers of a player hit, Play with Fire, Mishra's War Machine, Minion of Leshrac and Rite of Consumption, read
one-event steps, and Chandra, Roaring Flame's −7 reads the entry's players-dealt-damage list, which a rerun keeps). Left: S3, S21
(Ezuri's Predation needs a "for each of those creatures, a different one of those tokens" pairing prompt, the same work as entry
16's `CreatedTokensFightDifferentOpponentCreaturesEffect` fold line; the choice is observable only when the tokens differ, e.g.
Chatterfang's Squirrels, ruling "anything else specified ... applies to both"; one step that counts, creates and pairs from one
list also settles S21). No effect class added or deleted, so no ledger or ratchet change. Tests: 528 XML files, 4,992 tests, 0 failures (312 card classes, 23 application classes with the architecture tests, the AI module).

#### DM-3. Damage sources and multipliers

Depends on: DM-2.
Lines: T14 (Eye for an Eye, Harm's Way, Jade Monolith, Shaman en-Kor, General's Regalia and Nova Pentacle build their own
damage-source lists; move them onto `ChooseDamageSourceEffect`), S17 (recipient multipliers vs controller / source multipliers
can't be ordered against each other), O8 (Pestilent Spirit, Forethought Amulet: "the source is a spell"), O20
(`PlayerDamageCandidateSource.context` ignores `explicitSource`), P18 (Gargantuan Gorilla, Bronze Bombshell, Elder Spawn: a
sacrificed source loses its Aura-granted keywords, because the snapshot is read at trigger time).

New line N10 (seen in DM-2): Shadowbane's "you and/or creatures you control" shield is shared between its player and creature
halves only inside a resolution (`playerSourceShieldsUsedInOpenEvent`), so a combat damage step where one chosen trampler damages
a blocker and its controller likely prevents only the first of the two (unverified).

Outcome: 2026-11-27. Fixed: S17 (every source, controller and recipient multiplier is its own pool option through
`GameQueryService.DamageMultiplier` lists and `DamageCandidateSource.multiplierRule`, so a "plus N" can go between Gisela's and
Goldnight Castigator's doublings or two Fiery Emancipations; CR 616.1; the int multiplier queries are now the lists' product),
T14 (the seven chosen-source handlers ask from `DamageSourceChoiceSupport.choosable`, CR 609.7a's full set: graveyard cards a
stack object targets, waiting shields' sources; Eye for an Eye's completion takes them too and no longer fails on an ability
source), O8's Forethought Amulet half (an ability of an instant or sorcery card is an instant or sorcery source: Resounding
Thunder's cycling trigger), O20 (a fought creature's damage redirected to a player is dealt through that creature's own entry,
`DamageEvent.dealtThrough`, so its lifelink applies; CR 120.1, 702.15b), N10 (Shadowbane's shared shield also covers a combat
damage step, CR 510.2). Deleted from entry 18. Dropped: P18 (a source sacrificed earlier in its own resolution already deals
damage with its layered last-known keywords, an Aura's lifelink included: `PermanentRemovalService` rewrites the resolving entry's
source snapshot; pinned in `GargantuanGorillaTest`, `ElderSpawnTest`), O8's Pestilent Spirit half (fixed by D19; pinned in
`PestilentSpiritTest`). The fold half of T14 (the six cards onto `ChooseDamageSourceEffect` plus a step reading the choice) is a
cleanup left for entry 16. No effect class added or deleted, so no ledger or ratchet change. Tests: 565 XML files, 5,382 tests,
0 failures (295 card classes, 148 application classes with the architecture tests, the AI module).

### FC. Free casts and casting from other zones

#### FC-1. Cost increases and the free-cast order

Lines: P6 and P10 (the library, exile, revealed-card, split-card and search free casts pay no cost increase: move them all onto
`payFreeCastCostIncreases` and its mana window), P12 (the free-cast queue asks for the cost-increase mana before modes and
targets), P11 (a mandatory exile free cast offers no kicker), O86 (the free-cast additional-cost chooser is asked after the
targets), H4 (a free cast refused by Teferi / Rule of Law logs "has no legal targets").

Likely touches: `ExileFreeCastQueueSupport`, `LibraryChoiceHandlerService.castCardWithoutPaying`,
`MayCastHandlerService.castRevealedCardWithoutPaying`, `SplitCardCastSupport`, `SpellCastingService`.
Avoid: LS-1, LS-2, CP-1.
Notes: Fold run 18b fixed the graveyard flow; start from it.

Outcome: 2026-11-27. Fixed: P6, P10, P11, H4 (deleted from entry 18); P12 fixed for the "no legal mode or target" case and
edited down (the free casts still ask for the mana before the target is chosen). Left: O86, moved to FC-3 (the chooser must come
before every free-cast flow's target prompt, which is FC-3's one additional-cost path; it changes play for no card). Every
resolution free cast now pays its cost increases (CR 601.2f) through `FreeCastCostIncreaseSupport.payOrAsk`, pool or mana window
(CR 601.2g): `PayFreeCastCostIncreaseEffect` carries a sealed `PausedCast` (exile, queue, hand, library search with its
`IfNotCast` destination, revealed card, library top card, split half) instead of `Resume` + `FreeCastKickerOffer`; the search,
revealed and split castability checks ask `payableWithManaAbilities`. The library-top free plays (`RevealTopCardMayPlayFreeEffect`:
Djinn of Wishes) were fixed too. A mandatory exile free cast offers a mana kicker (CR 601.2b). The library searches log why a
card can't be cast. No effect class added or deleted, so no ledger or ratchet change.

#### FC-2. Faces: Adventures, modal double-faced cards, split cards

Depends on: FC-1.
Lines: P7 (the library `CAST_WITHOUT_PAYING` flow offers no Adventure), T8 (`ImprovisationCapstoneCastChoice` has no face choice),
T9 (`ExileTopCardsAndMayCastSpellsEffect` checks an Adventure against the card's own mana value), P5
(`ExileTopCardMayPlayThisTurnEffect.withAnyManaType()` skips land cards that have an Adventure), P8 (a modal double-faced card
offered by a matching back face can be cast as either face), L6 (split cards' whole-card type and colour prohibitions, not
traced), O1 (casting checks left from runs 40 and 41: Scrycast, Knowledge Pool's "cast only during",
`SplitCardCastSupport.beginFromExile`, the may-cast offers' shared check, suspend's type restriction, and an ability leaving the
stack before it resolves).

Avoid: LS-1, LS-2.

Outcome: 2026-11-27. Fixed: P7, P8, T8, T9, P5, L6 (deleted from entry 18); O1 fixed in part and edited down (Knowledge Pool now
asks the chosen card's own "cast only during" and cast condition, per its ruling; `SplitCardCastSupport.beginFromExile` no longer
judges the whole split card, each half is judged as offered, CR 709.3a, which was also L6's one real case (Gaddock Teeg and
Fire // Ice); suspending asks every casting prohibition, CR 702.62a, 116.2f, 601.3). Left in O1: Scrycast (Biting Remark has no
Oracle data in Scryfall or MTGJSON, and the fix needs the scry answer and both AI strategies), the may-cast offers' shared check
and CR 608.2n's ability removal (not reached). An effect's cast now judges only the face cast (CR 716.3, 716.3a, 712.8b): the
library `CAST_WITHOUT_PAYING` flow carries each card's matching faces (`LibrarySearchParams.offeredFaces`, new `SpellFace`),
casts an Adventure (`LibraryCastSpellTarget.physicalCard`, `LibraryCast.physicalCard`/`faces`) and asks which face when both
match (`ChoiceContext.LibraryFreeCastFaceChoice`); the free-cast queue's producers offer through
`ExileFreeCastQueueSupport.offerFaces` (Primeval Spawn and the others on `ExileTopCardsAndMayCastSpellsEffect`, every
`CastCardsWithoutPayingManaCostEffect` card, which now also offers a land card's Adventure), the queue asks the face as it
reaches a card both of whose faces fit (`GameData.pendingFreeCastEitherFaceIds`, `ChoiceContext.FreeCastQueueFaceChoice`) and the
total cap counts the cheaper face. Mana of any type pays a land card's Adventure (`withAnyManaType`, the FIN towns' rulings). No
effect class added or deleted, so no ledger or ratchet change. New lines N11 (CP-1), N12 and N13 (FC-3).

#### FC-3. Additional costs outside the hand

Depends on: FC-2.
Lines: O87 (a graveyard play without paying, through `handlePlayFromGraveyardChoice`, pays no additional cast cost), O88 (a
library-top Bitter Triumph cast with cards in hand is refused), O89 (an exile cast of a "discard a card or pay" spell can't
choose the discard), O90 (a free cast doesn't offer an `AnyOfCost`'s graveyard-exile or forage alternative), O91 (exile and
library-top casts refuse tap, blight and graveyard-exile-or-mana spells), P17 (Flotsam // Jetsam refuses Bone Shards, Minion
Missile and Souls of the Lost), P19 (tap-escalate spells cast through a flashback grant pay no escalate taps).

Notes: One path for picking an additional cost in every cast zone is the aim. If that needs client work, stop at the server part
and report what the client needs (O85 is the owner's question).

Moved from FC-1: O86 (the free-cast "Choose how to pay the additional cost." chooser comes after the targets, CR 601.2b).

New line N4 (seen in FC-1): a graveyard play without paying its mana cost (`MayCastHandlerService.payGraveyardPlayCostIncrease`)
pays its cost increase from the pool only, with no mana-ability window (CR 601.2g); move it onto `FreeCastCostIncreaseSupport`.

New line N5 (seen in FC-1): an exile free cast offers its kicker only when the pool alone pays it
(`ExileFreeCastSupport.offerKickerForFreeCast`), with no mana-ability window (CR 601.2g), and never a kicker with a non-mana cost.

New line N6 (seen in FC-1): Invasion of Alara's chosen card whose cost increase isn't paid goes to the bottom
(`LibraryChoiceHandlerService.handleCastOneAndPutOtherIntoHandChoice`), though the other card already went to the hand, so the
player can't keep the uncast one instead.

New line N12 (seen in FC-2): the other free-cast queue producers don't offer through `ExileFreeCastQueueSupport.offerFaces`, so
they refuse a land card's Adventure or give no face choice: `ExileTopCardOfEachPlayersLibraryAndMayCastSpellsEffectHandler`,
`ExileRandomCardFromEachOpponentGraveyardMayCastFreeEffectHandler`, `EachPlayerExilesTopUntilNonlandAndMayCastSpellsEffectHandler`
and `PlarggAndNassariCardChoiceInteractionHandler` (CR 716.3).

New line N13 (seen in FC-2): `ExileTopCardsAndMayCastSpellsEffectHandler` judges a modal double-faced card by its front face only,
and the total cap counts the front's mana value, though Primeval Spawn's ruling lets its back face be cast and counted (CR 712.8b).

Outcome: 2026-11-27. Fixed: P19, P17, O87, O88, O89 (deleted from entry 18); O91 edited down (library top now takes an
"[A] or [B]" cost of sacrifice, mana, life and discard alternatives; tap, blight and graveyard-exile alternatives are still
refused from exile and library top). A flashback-granted graveyard cast validates and taps a tap escalate's permanents for each
mode beyond the first (CR 702.120a). A graveyard play without paying its mana cost (`handlePlayFromGraveyardChoice`: Horde of
Notions, Kaya, Jetsam) asks `ExileFreeCastQueueSupport.preparedCastCostsPayable` and pays through `beginSacrificeCostIfNeeded`
after the targets, permanent spells too (CR 601.2f, 601.2h; Jetsam's ruling); P17's CR 118.9d was the wrong citation. The
library-top and exile casts take `discardHandCardIndex` (`PlayCardRequest` already carried it; new `GameService` overloads,
the dispatch, `LibraryTopCastReplay`, `ExileCastReplay`), and the library top picks its alternative with
`chosenAlternative` (CR 601.2b, 119.4). Left, not reached: O86, O90, O91's rest, N4, N5, N12, N13, and N6 (only the declined
cost-increase case remains: the ruling keeps the uncast card in exile and lets the caster choose the hand card, which needs a
continuation after the cast attempt). No effect class added or deleted, so no ledger or ratchet change. New line N26 (MC-2).

#### FC-4. What FC-3 didn't reach

Depends on: FC-3.
Lines: O86 (the free-cast additional-cost chooser is asked after the targets), O90 (a free cast doesn't offer an `AnyOfCost`'s
graveyard-exile or forage alternative), O91's rest (exile and library-top casts refuse tap, blight and graveyard-exile options),
N4, N5, N6 (the declined-payment half: the uncast card stays in exile and the caster chooses the hand card), N12, N13. Read
FC-3's Outcome first. If a line needs client work, do the server part and add the client part to UI-1.

New line N32 (seen in CT-2): `SpellCastingService.removeOneCounter` pays a `CounterType.ANY` casting cost (Falco Spara,
Pactweaver's "removing a counter from a creature you control") by removing a -1/-1 counter, else a +1/+1 counter, so from a
creature with only other kinds (Falco's own shield counter) it removes nothing, and with several kinds the caster never chooses;
sure of the code, not tested.

New line N58 (seen in PY-3): `SpellCastingService`'s random, discard-X, discard-hand, buyback-random and morph face-up discard
costs move the card with `graveyardService.addCardToGraveyard`, not `discardCard`, so madness never exiles a card discarded for
them (CR 702.35a, madness applies to any discard); the chosen additional discard and escalate costs use `discardCard`. Sure of the
code, not tested.

New line N77 (seen in CP-1): no exile cast path casts an Adventure through a play permission (`playCardFromExile` casts the card
itself; the dispatch's `adventure` flag goes to the hand path), so `ExileTopCardMayPlayThisTurnEffect`'s `castOnly` can't give a
land card with an Adventure (the FIN towns, N11) a permission without also letting the land be played (CR 716.3, 716.3a).

New line N78 (seen in CP-1): the library free-cast flow (`LibraryChoiceHandlerService.freeCastRefusal`) asks
`canCastSpellFromZone` of a modal double-faced card's front face for either face, so Soulless Jailer lets cascade cast a
noncreature back face from exile (CR 712.8b, 601.3); sure of the code, not tested.

Outcome: 2026-11-27. Fixed: N58, N78, N13, N4, N6; N32, N12 and N5 in part. N58: every cast and activation cost discard
(random, discard-X, discard-hand, buyback, morph, retrace, jump-start, the alternative discards, and `AbilityActivationService`'s
hand, random and hand-ability discards) goes through `GraveyardService.discardCard`, so madness exiles the card (CR 702.35a).
N32: Falco's library-top cast already removes any kind (its shield-only case was pinned and passes; no card sends
`CounterType.ANY` to `removeOneCounter`); the caster now chooses the kind on a creature with several, as the exile cast did
(`ChoiceContext.LibraryTopCastCounterTypeChoice`, `LibraryTopCastReplay.chosenCounterTypes`, CR 601.2h). N78: the library flow
(`freeCastRefusal`, `legalModalOptions` with the cast's zone) and the free-cast queue's mode choice judge each modal double-faced
face by its own zone restrictions and prohibitions (CR 712.8c, 601.3): Soulless Jailer leaves Halvar's and Esika's creature
fronts. N13 and N12: `offerFaces` offers a modal double-faced card's faces that fit (`GameData.pendingFreeCastFrontFaceIds`, the
back alone in `pendingFreeCastAdventureIds`), its back face counts its own mana value against Primeval Spawn's total (its ruling),
and Kefka, Etali and Fevered Suspicion, and Plargg and Nassari offer through it (CR 716.3, 716.3a). N4: the graveyard casts and
plays without paying their mana cost pay through `FreeCastCostIncreaseSupport.payOrAsk` with the card still in the graveyard
(`PausedCast` `GraveyardSpellCast`, `GraveyardCardCast`, `GraveyardPlay`; CR 601.2f, 601.2g). N5: a free cast's mana kicker is
offered when mana abilities could pay it, and its question names the cost so they can be activated (CR 601.2g). N6: Invasion of
Alara asks a cost increase the pool can't pay before any card moves; declined, the caster chooses the hand card and the other
stays exiled (`CastOneOtherToHand`, its ruling). Left: O86 (the free-cast "[A] or [B]" chooser still comes after the targets:
moving it needs the chosen alternative carried through every free-cast target prompt, `ExileCastSpellTarget`,
`LibraryCastSpellTarget` and `GraveyardCastSpellTarget`, to `beginSacrificeCostIfNeeded`), O90 (needs a free-cast graveyard-exile
picker and a Food picker on the prepared entry), O91's rest (tap, blight and graveyard-exile alternatives from exile and library
top: the same pickers plus request fields), N77 and with it N11 and N12's Nathan Drake part (an exile cast of an Adventure through
a play permission; `ExileReducedCastSupport.castFromExileWithNormalCostDuringResolution` casts only the card), and N5's non-mana
kicker costs (a sacrifice, tap or discard kicker is still never offered to a free cast). No effect class added or deleted, so no
ledger or ratchet change; no `CONVERSION_VERSION` change. New lines N87, N88 (MC-2d).

### CP. Casting permissions and cost readers

#### CP-1. Permission and cost readers

Lines: F4 (Soulless Jailer reads `card.hasType(CREATURE)`, not the spell), F6 (`CastingPermissionService`'s spell-limit, Ethersworn
Canonist, most-recent-spell and land-restriction readers don't skip face-down sources), P13 (the per-target cost readers: lost
abilities and face down), P3 (Jaya Ballard's emblem grants flashback where the text permits a cast for its mana cost), O22
(Shaman's Trance, Tomik: judged by zone, not by owner), O14 (`hasLukkaExilePermission` matches the name, not the subtype), O15
(Mug's graveyard and exile permissions don't share "a spell").

Likely touches: `CastingPermissionService`, `CastingCostService`.
Avoid: FC-1.

New line N11 (seen in FC-2): `ExileTopCardMayPlayThisTurnEffect`'s "you may cast that card" (`castOnly`: Ragavan, Daxos) gives
a land card with an Adventure (the FIN towns) no permission, though the towns' rulings let such an effect cast the Adventure.

New line N37 (seen in PY-2): the castability readers of the any-mana permissions (`GameViewProjectionFactory`'s exile
`getAnyManaTypeExiledCardIds` and library-top checks, `GameActionAvailabilityService.canSpendAnyManaTypeToCast` with Xanathar's
library-top grant) check `canPayAsGeneric`, so an "as though it were mana of any color" permission (`AnyManaSpending`) shows a {C}
cost as castable with colored mana that the payment then refuses (CR 107.4c); read `CastingPermissionService.anyManaSpending`.

New line N52 (seen in TK-2): `StackEntryCastFromZonePredicate(Zone.HAND)` readers of "your hand" (Vega the Watcher's "from
anywhere other than your hand", the "cast from your hand" checks) can't tell another player's hand: a spell cast from an
opponent's hand (Sen Triplets' `playFromHandOf`) reads as cast from its caster's hand; unverified. Reversal of Fortune's copy
records no zone for that reason (TK-2).

New line N53 (seen in TK-2): a copy of a card parked in exile for its cast is still judged as cast from exile before it becomes
cast: `CopyImprintedCardAndMayCastCopyHandler`'s `castableFromExile`, Kefnet's `getCastCostModifier`/`paySpellManaCostFromNonHandZone`
with `Zone.EXILE`, so an exile restriction or cost change applies to a copy created in a hand or graveyard (CR 707.12).

Outcome: 2026-11-27. Fixed: F4, F6, O22, O15 (deleted from entry 18), N37, N52, N53; O14 edited down. F6: the spell-limit,
Rule of Law, Ethersworn Canonist, Mana Maze and Limited Resources readers skip face-down sources (CR 708.2a). F4: a resolution
cast from exile (`ExileFreeCastQueueSupport.castableFromExile`: the free-cast queue, Chandra, Vaan, the copy casts) now asks the
zone restrictions, judged by the face cast (Muse Vortex's Adventure under Soulless Jailer, CR 601.3, 716.3a); N78 is the library
flow's modal back face. N53: a copy waiting in exile is judged by its creation zone (`GameData.exileCastZone`: restrictions, the
exile cast's source zone, `IncreaseSpellCostEffectHandler`, Kefnet's may-cast, which now checks before paying; CR 707.12, Kefnet
ruling). O22: `PlayerRestriction.ofTheirOwn()` ("their graveyards", "their/your hand": Shaman's Trance, Avatar's Wrath,
Experimental Frenzy, Memory Vessel), read with the card's zone owner by `GameQueryService.canCastSpellFromZone`. O15: Mug's
graveyard permission and exile group share one quota (`GameData.shareExilePlayPermissionGroup`); the exile group was also
registered before its permissions, so it never applied. O14: Lukka's permission reads the live planeswalker type and skips
face-down permanents; the Lukka subtype half is left (`CardSubtype.LUKKA` needs a `CONVERSION_VERSION` bump). N37: castability
views ask `ManaCost.canPayWithSpending`; Xanathar's grant is "as though any color" (CR 107.4c, 609.4b). N52: `StackEntry.wasCastFrom`
reads a hand as the caster's own and `SpellEvents.cast` marks a spell cast from another player's hand as it becomes cast (Vega the
Watcher with Sen Triplets); Wash Away's "its owner's hand" is the new `StackEntryCastFromOwnersHandPredicate`. Dropped: P13 (no
card leaves an attached Aura face down or ability-less: an Aura that becomes a creature falls off, CR 303.4d, 704.5m), P3 (the
emblem already casts for the mana cost and not with flashback; pinned; the choice against a payable printed flashback is N80).
Left: N11 (needs N77, an exile Adventure cast). No effect class added or deleted, so no ledger or ratchet change; no
`CONVERSION_VERSION` change. New lines N77, N78 (FC-4), N79, N80 (MC-2).

### MP. Multiplayer opponent choices

#### MP-1. "An opponent" chosen in the middle of a resolution

Lines: M15 (seven cards choose "an opponent" after an exile, search or reveal inside a handler: Abstract Performance, Brilliant
Ultimatum, Hostile Negotiations, Ecological Appreciation, Threats Undetected, Turtles Forever, Verdant Mastery), with their
parts of M2, M3, M6, M7 and M8.

Notes: This needs a step that chooses an opponent between two halves of a resolution. First check what exists:
`ChoosePlayerEffect`, `playersThisWay(CHOOSE)` and entry 16's "first half prompts mid-step" cause. If the halves are
`blocked-step-model`, the piece built here should unblock them too: list those rows in the report. Test with three players.

Outcome: 2026-11-27. Fixed: M15 and M8 (deleted from entry 18), and the seven cards' parts of M2, M3, M6 and M7 (edited down;
what is left there is MP-2's). With two or more opponents the controller now chooses the opponent when the "an opponent"
instruction is applied (CR 608.2d; the Abstract Performance and Verdant Mastery rulings), after the exile, search, reveal or
face-up choice, through the new `ChosenOpponentSupport.chooseThen` (`ChosenOpponentFollowUp` records,
`ChosenOpponentContinuation` beans, `PermanentChoiceContext.ChooseOpponentThen`); with one opponent nothing is asked. The
stale first-seat `opponentId` fields of `PendingHostileNegotiations` and `TurtlesForeverSearchChoice` are gone;
`GameTestHarness.addOpponent(name)` seats a third player. None of the seven halves is a `blocked-step-model` row (they are
bespoke handlers and interactions), so no entry 16 row is unblocked. No effect class added or deleted, so no ledger or ratchet
change.

#### MP-2. `getOpponentId` and first-seat readers

Depends on: MP-1.
Lines: the rest of M1 (Elesh Norn's `areOpponentPermanentETBTriggersSuppressed`, Distant Memories, Infernal Denizen), M2 (Shared
Fate, Burning-Rune Demon, Captivating Glance's clash), M3 (Death or Glory, Deliver Unto Evil, Fateseal, Covenant of Minds,
Triskaidekaphobia), M4 (Galactus, Norn's Annex's tax), M5 (Favored Enemy), M6 (Memories Returning, Murmurs from Beyond), M7 (Zur's
Weirding), M9 (`TargetOpponentCreatesTokenEffect`, `OpponentGainsControlOfSourceCreatureEffect`), M12 (Ingenious Mastery), M16
(Wake to Slaughter), M17 (Vislor Turlough with 3+ players), O83 (Varchild's War-Riders, Wall of Shards: cumulative upkeep paid
to the first opponent), H7 (`getRevealedOpponentHand` returns one opponent's hand).

Avoid: PY-1 (Zur's Weirding and the cumulative upkeep payments).
Notes: If this run is too big, split it into MP-2a (M1 to M7) and MP-2b (the rest) and run them in parallel.

Outcome: 2026-11-27. Fixed, each with a three-player test that failed first: Infernal Denizen and Rogue Skycaptain (the
controller chooses the opponent as the ability resolves, `opponentToBeChosenFirst` and an engine-set `PlayerSubject` on
`OpponentMayGainControlOfCreatureYouControlEffect` / `OpponentGainsControlOfSourceCreatureEffect`; Rogue Skycaptain ruling,
CR 608.2d), Shared Fate (the drawer chooses among opponents with a card, each replaced draw: `ChosenOpponentSupport.askThen`,
`ChosenOpponentFollowUp.SharedFateExile`, `SharedFateLibraryContinuation`), Galactus (every opponent tied for the most life
satisfies it: `CombatAttackRequirementEffect.requiredAttackTargetIds` is now a set, read by `AttackLegalityService`), Norn's
Annex (each attacker pays the attacked player's Phyrexian tax: `CastingCostService.getPhyrexianAttackPaymentsPerCreature(..,
attackTargetId)`), Favored Enemy (`ChooseOpponentOnEnterEffect` + the note waiting for it; the noncreature spell path now asks
the as-enters opponent choice, `AsEntersInteractionService.beginOpponentChoiceAsEnters`; Jihad, Energy Vortex and Call to Arms take
that path too, untested with three players), Zur's Weirding (each other player who can pay is offered it in APNAP order, CR 101.4),
Ingenious Mastery (`ChoosePlayerEffect.opponent()` after the draw, `TargetOpponentCreatesTokenEffect.createdBy`, scry by
`playersThisWay(CHOOSE)`; its multiplayer ruling), Wake to Slaughter (`opponentToBeChosenFirst`), Varchild's War-Riders and
Wall of Shards (the opponent chosen per age counter: `OpponentGainsLifeCost(amount, payments)`, the player choice on
`PermanentChoiceContext.ResolutionCostPayment`; their rulings). Dropped: M17 Vislor Turlough (the three-player test passes on
HEAD; kept as a pin), and the parts of M1 to M6 already fixed before this run (Elesh Norn, Distant Memories, Burning-Rune
Demon, Captivating Glance, Death or Glory, Deliver Unto Evil, Fateseal, Covenant of Minds, Memories Returning, Murmurs from
Beyond: read in the code, three-player tests exist or were added). Left: Triskaidekaphobia (no player elimination) and H7
(one revealed opponent hand in the view): owner question in entry 17; M9's gift branch (the gift-opponent question); M1's
draw part (DR-1), M4's Nahiri part and M5's Stand or Fall (CB-1). New lines N48 (CB-1), N49 and N50 (MC-2). No effect class
added or deleted, so no ledger or ratchet change.

### CT. Counters

#### CT-1. Who puts a counter, and on whom

Lines: S13 (experience counters and `MultiPermanentChoiceHandlerService`'s poison counters name no placer: Vorinclex, Halving
Season), S14 (the 6-argument entering `replaceCounters` skips `appliesToAllPermanents` doublers on opponents' permanents), E11
(Suncleanser's player lock isn't asked by the spark cost, proliferate's player-counter writes and five other writers), O65 (The
Serpent Society's poison placer, Perplex's discard cause: settle by the CR, else an owner question).

Likely touches: `PermanentCounterSupport`, `LifeSupport.applyPoisonCounters`, the player-counter writers.

Outcome: 2026-11-27. Fixed: S13, S14, E11 (deleted from entry 18) and O65's poison half (edited down to Perplex, an owner
question in entry 17). Every write of a player counter goes through the new `LifeSupport.givePlayerCounters` (player lock, the
replacements for the named placer, log, "you put counters" event) with `GameQueryService.replacePlayerCounters(.., kind, ..,
placer)`: "you get" is put by the controller (CR 608.2c), proliferate's by the proliferating player (CR 701.34a), a doubling gives
counters (CR 701.10e), Bloatfly Swarm's by its controller, a ransom's by its payer (CR 118.12a), so The Serpent Society's ward
poison is halved by the ward controller's Vorinclex and doubled by the payer's. A positive spark cost can't be paid under
Suncleanser's lock (its ruling) and is replaced like a loyalty cost. The entering `replaceCounters` with a named placer applies
`appliesToAllPermanents` doublers (Primal Vigor on an opponent's unleash counter). Also fixed: proliferate skipped spark counters.
`ExperienceCountersEffectHandler`'s direct put already asked the lock (pinned). `replaceExperienceCounters` deleted. No effect
class added or deleted, so no ledger or ratchet change.

#### CT-2. Counter kinds

Depends on: CT-1.
Lines: P1 (Moxite Refinery's `CounterType.ANY` cost removes kinds in enum order), P20 (Chisei's counter removal takes the first
kind; P1 and P20 need one kind choice per counter, the `SourceCounterCostTypeChoice` generalised), O38 (SILVER treated as a
wildcard), O50 (the spore-counter cards use `FUNGUS`), O53 (`DistributeCountersAmongTargetsEffectHandler`'s delayed removals and
a hexproof gained meanwhile).

Outcome: 2026-11-27. Fixed: P1, O50. Dropped: P20, O38, O53. All deleted from entry 18. P1: Moxite Refinery's "remove X
counters" from a permanent with several kinds and more than X counters now asks the kind of each counter, one at a time
(CR 601.2h via 602.2b: the payer pays the cost), through `ChoiceContext.ControlledCounterCostTypeChoice`, which gained
`required` and `chosenSoFar` like `SourceCounterCostTypeChoice`; the forced picks are filled by one helper both choices share,
and `RemoveCounterFromControlledPermanentsCostHandler` spends `GameData.chosenCostCounterTypes`. O50: the 19 spore-counter cards
(Oracle "spore counter") now use `CounterType.SPORE`; only Sporogenesis and Mindbender Spores keep `FUNGUS` (CR 122.1: only
counters with the same name are interchangeable), so Thelon of Havenwood no longer counts fungus counters and Sporoloth Ancient's
granted ability spends Thallid Shell-Dweller's spore counters. P20 not a defect: since PY-1 the resolution-time removal asks the
payer the permanent and kind (Chisei's "ki counters" test already pins it). O38 unreachable: silver counters exist only on cards
exiled by Karn, Scion of Urza, and counters cease to exist when the card leaves exile (CR 122.2), so no permanent can have one;
`Permanent.setCounterCount` rejects SILVER. O53 not a defect: the delayed removal declares no target, so a shroud gained
meanwhile doesn't stop it (CR 603.7c; pinned in `SystemsOverrideTest`). New line N32 (FC-4). No effect class added or deleted,
so no ledger or ratchet change.

### EB. Entry and leave batches

#### EB-1. Through the entry batch

Lines: S4 (Glimpse of Tomorrow, Morphic Tide: each Aura in its own continuation), S7 (Unfinished Business's two attachments one
after the other), T19 (Zara's hand-to-battlefield put calls `handleCreatureEnteredBattlefield` directly), O35 (with two as-enters
choices in one batch, the second is skipped), O2 (outside the entry batch: Painter's Servant's as-enters colour through
`PutCardsOntoBattlefieldEffect`, Karlach, Knickknack Ouphe's Auras), O3 (Lim-Dûl's returned bestow Aura gets no host choice),
P4's Tevesh Szat part (the -10 puts commanders outside the entry batch).

Likely touches: `BattlefieldPlacementService`, the entry batch, `PutCardsOntoBattlefieldEffect`'s handler.
Avoid: TK-1, TK-2.

Outcome: 2026-11-27. Fixed: S4, S7, O35 (deleted from entry 18); O3 fixed for Lim-Dûl's head and edited down (the other
dying-creature return heads, moved to EB-2). S4: Morphic Tide and Glimpse of Tomorrow are now `MorphicTideEffect(PlayerSubject)`
(the shuffle in and the reveal of that many, recorded as REVEAL) then `PutCardsOntoBattlefieldEffect(revealedThisWay(...))` per batch
and `PutCardsIntoLibraryEffect.onBottom[InRandomOrder](revealedThisWay())`, so the Auras enter in one batch with the other
enchantments and enchant only what is already there (the Morphic Tide ruling, CR 303.4f); `MorphicTideAuraEffect`,
`MorphicTideBottomCardsEffect` and their handlers deleted (ledger rows added, ratchet 2857 / 2241). S7: Unfinished Business returns
the creature, then its attachments as one entry batch, two events (CR 608.2c, 603.2c; Tormod pins it); the entry batch now raises
the Equipment-attached event for an Equipment entering attached. O35: an entry batch asks its members' as-enters choices one after
the other (`BattlefieldEntryBatchSupport.continueAsEntersChoices`, `GameData.pendingEntryBatchAsEntersIds`, resumed by the input
epilogue), the "one or more enter" event open until all are done (CR 614.12). O3: Lim-Dûl's returned Aura card goes through the
entry batch (CR 303.4f, 303.4g); its bestow part is no defect (a bestow card is an Aura only when cast bestowed, CR 702.103b).
Dropped: T19 (Zara's put already gets every entry replacement from `place()`, a recruited Clone pinned), O2 (Painter's Servant fixed
in D19, pinned by Bringer of the Last Gift; Knickknack Ouphe fixed in fold run 7; Karlach's entry has no observable difference, its
perpetual "can't block" moved to PP-1 as N15), P4's Tevesh Szat part (the -10 is `PutCardsOntoBattlefieldEffect` through the entry
batch since fold run 4). New lines N14 (EB-2), N15 (PP-1). Tests: 683 XML files, 6,438 tests, 0 failures (546 card and application
classes with the architecture tests, the AI module).

#### EB-2. "As it would exist on the battlefield"

Depends on: EB-1.
Lines: L10 (`snapshotEnterTappedTypes` / `applyEnterTappedEffects` match printed types), L17 (`EnterPermanentsOfTypesTappedEffect.matching`
judges the permanent as it is), L7 (the returned-permanent animations of Brilliance Unleashed, Tune Up and The War in Heaven apply
after the permanent enters), O4 (Bad Wolf Bay's chaos ability; `CardsCantEnterBattlefieldFromZonesEffect` enforces only graveyard
and library).

Avoid: TK-1.

Moved from EB-1: O3's rest (`ReturnDyingCreatureToBattlefieldEffect`, `ReturnDyingCreatureToOwnerBattlefieldEffect` and
`ReturnDamagedCreaturesThatDiedUnderControlEffect` put an Aura card that died animated onto the battlefield with no host choice,
CR 303.4f, 303.4g; route them through the entry batch like Lim-Dûl's `ReturnDyingOpponentCreatureUnderYourControlEffectHandler`).

New line N14 (seen in EB-1): `GraveyardReturnSupport`'s mass returns (`handleCreatureEtbAndLegendRule` over `deferredEtbs`) ask each
returned permanent's as-enters choices in a loop that doesn't wait for an earlier one's open prompt, the O35 shape outside the
entry batch (CR 614.12); unverified.

Outcome: 2026-11-27. Fixed: L17, L7, O4, N14 and O3's two single-card heads (deleted from entry 18; O3 edited down to Krovikan
Vampire). L17: an enters-tapped (and enters-untapped) filter is judged inside the entering-permanent layer pass
(`BattlefieldPlacementService.entersMatching`, CR 614.12): Phyrexian Censor no longer taps a creature Xenograft makes Phyrexian.
L7: CR 611.2e: "is/it's [characteristic]" applies as it enters, "becomes" after. Brilliance Unleashed is two returns gated by the
new `TargetGraveyardCardMatches(CardPredicate, description)`, the noncreature one with Abuelo-style pre-entry
`battlefieldEffectGrants` (False Floor now taps the returned Sol Ring); The War in Heaven uses `withEntryAnimation` (Root Maze taps
its creatures); Tune Up ("becomes") is no defect, pinned. `AnimateReturnedPermanentIfNotCreatureEffect` and its handler deleted
(ledger row, ratchet 2856 / 2240). O4: Bad Wolf Bay floats `CardsCantEnterBattlefieldFromZonesEffect(null, {EXILE})` for the turn
(Oracle: "cards can't enter from exile this turn"); `isCardBlockedFromEnteringFromZone` reads floated ones and placement keeps a card
arriving from exile in exile (`keepCardThatCantEnterFromExile`). O3: `ReturnDyingCreatureToOwnerBattlefieldEffect` and
`ReturnDyingCreatureToBattlefieldEffect` send an Aura card through the entry batch with its riders (CR 303.4f, 303.4g; Luminous
Broodmoth, Nim Deathmantle). N14: the three `deferredEtbs` mass returns ask as-enters choices in turn through
`BattlefieldEntryBatchSupport.askAsEntersChoicesInTurn` (Rise of the Dark Realms, two Adaptive Automatons). Dropped: L10 (fixed in
D18 by `entersWithCardType`, pinned by False Floor's March test). Left: O3's Krovikan Vampire head (a mass return with control and
sacrifice links; needs the whole return moved onto the entry batch). New lines N27 (EB-3), N28, N31 (MC-2), N29 (LY-2), N30 (LG-1).
Tests: 1,627 XML files, 14,659 tests, 3 failures: `ReturnCardFromGraveyardEffectHandlerTest` (missing mock, fixed and rerun green
with the architecture tests, 11 files, 39 tests) and two `TergridGodOfFrightTest` cases that fail on HEAD too (N31).


#### EB-3. Leave batches and departures

Depends on: EB-2.
Lines: O107 (`ExileTargetPermanentEffectHandler`: several plain targets leave one by one, and non-set subjects get no single
event), O106 (Sarulf's exile), S6 (Kairi, Leadership Vacuum, Resounding Wave return one at a time), O78 (Bull Elephant,
Ovinomancer), O27 (Reality Scramble: `PutTargetOnBottomOfLibraryEffect` records no `DepartureResult`), S19
(`PutExiledCardsIntoOwnersGraveyardEffect` gives no graveyard-order prompt), O75 (Acererak's tokens and sacrifices).

Notes: For O78 and O75, first show that the difference is observable (a look-back trigger, a state check). If it isn't, drop
the line with the reason.

New line N27 (seen in EB-2): `GraveyardReturnSupport`'s other returns that place several cards themselves and then loop
`handleCreatureEtbAndLegendRule` over them (the steal-from-graveyards and exile-and-graveyard returns) ask each permanent's
as-enters choices without waiting for an earlier one's open prompt, the N14 shape (CR 614.12); unverified.

Outcome: 2026-11-27. Fixed: O107, O106, S6, O78, O27, N27 (deleted from entry 18). New shared step
`PermanentRemovalService.removeTogether(gameData, permanents, removal)`: two or more leave as one leave batch, each judged as all
were before any left (`performSimultaneousRemovals`; CR 603.2c, 603.10a, 608.2h). O107: `ExileTargetPermanentEffectHandler`'s
target path takes every target's last-known values first and exiles them together, and its non-set several-permanent subjects
get the snapshot too (Ulamog, Silence the Believers: Dour Port-Mage now sees Mind Stone leave as a creature under March of the
Machines / Animate Artifact). O106: Sarulf's exile through `removeTogether`. S6: Kairi's return
(`ReturnTargetPermanentsWithinTotalManaValueEffectHandler`) and Leadership Vacuum's commanders through `removeTogether`; Resounding
Wave was already dropped in D13. O78: a ransom's returned permanents (`ResolutionCostPaymentService.returnToHandTogether`, Bull
Elephant, Ovinomancer) leave as one event: Nefarious Imp triggered twice, now once. O27: Reality Scramble is
`PutTargetOnBottomOfLibraryEffect` then `RevealUntilCardPredicateRestOnBottomRandomEffect(CardSharesCardTypeWithPermanentsPredicate(
Subjects.targetDeclaredElsewhere()), BATTLEFIELD)`: the found card enters through the entry batch, so an Aura card gets a host
(CR 303.4f; it was lost before), with the target's last-known types (its ruling); the bespoke effect and handler deleted (ledger
row, ratchet 2855 / 2239; the AI keeps it NEUTRAL by `TargetPolarityClassifier.tradesTheTargetForOneSharingItsType`). N27: the
simultaneous puts of `GraveyardReturnSupport` (`putCardsOntoBattlefieldSimultaneously`, `...UnderController`,
`putCardsFromGraveyardAndExileOntoBattlefieldSimultaneously`, the Aura-retether placement, the pile placement) ask as-enters
choices in turn through `askAsEntersChoicesInTurn` with their "one or more enter" window (Patriarch's Bidding with two Adaptive
Automatons). Dropped: O75 (Acererak: no player acts and no trigger in the pool tells "sacrifices, then tokens" from simultaneous;
death triggers look back before both, entry triggers after both). Left: S19 as an owner question (entry 17: CR 404.3 ordering is
asked nowhere but the exchange; Dakra Mystic's part is no defect, one card per graveyard; the line edited down to Covenant of
Minds). New line N36 (MC-2). Tests: 741 XML files, 6,755 tests, 2 failures in the Mockito `ExileTargetPermanentEffectHandlerTest`
(the mocked `removeTogether` didn't run its removal; stubbed, rerun green with the architecture tests and
`PermanentRemovalServiceTest`, 18 files, 73 tests).

### PY. Payments

#### PY-1. Resolution-time payments and "unless"

Lines: P22 and O73 (a one-permanent sacrifice ransom asks the forced pick), P23 and O70 (the ransom logs "an untapped permanent"
and "a Aura"), P24 (`PayXManaCost` is paid with no answering prompt: K'rrik vs Lich's Duel Mastery), P25 (Madame Null at power
0; only if the owner has answered in step 0), O59 (K'rrik's life estimate in `UnlessPaysEffectHandler.canPay`), O64
(`WaterbendPaymentService.canPay` ignores mana not yet made), O76 (`UnlessPaysEffectHandler.nextStep` overwrites the accepted
players), O60 (the "unless" and "may pay" payments with no tax-paid event: Tariff, Winter's Chill, Forgotten Lore and the rest),
O72 (the delayed-trigger special-action payment and Tax Taker; settle from Tax Taker's Oracle text and rulings, else an owner
question), O69 (Ice Cave and Phyrexian / hybrid symbols), O71 (graveyard / exile / command-zone mana abilities during a may-pay
prompt; latent, fix only if cheap).

Likely touches: `ResolutionCostPaymentService`, `UnlessPaysEffectHandler`, `WaterbendPaymentService`.
Avoid: MP-2.

Outcome: 2026-11-27. Fixed: P22 and O73 (the one permanent a sacrifice ransom paid at once could take is sacrificed unasked,
CR 608.2d, unless its move to the graveyard has a death replacement question, whose pick still asks it first, CR 616.1; it is
recorded on the entry through the new `DestructionSupport.recordSacrificedOn`, so Three Dog's reflexive copy still reads it), P23
(`TapMultiplePermanentsCost.withDescription`: "taps an untapped creature", "another" for a source-excluding tap; 15 tap-ransom
cards), P24 (an X chosen while paying asks a Lich's Duel Mastery sacrifice's death replacements before its {B} is paid with life
under K'rrik, CR 119.4, 616.1: `Payment.replay`, an `InteractionAnswerReplay` of the X answer, `nextStep` waits as `PAYING`), O60
(Tariff, Winter's Chill, Fade Away, Tidal Flats, Heroism, Power Leak / Errant Minion and the per-creature untap of Magnetic
Mountain, Thelon's Curse, Mudslide and Dream Tides pay through `payManaFromPool` with the asking effect's controller as the taxing
player; `MultiPermanentChoiceContext.PayManaPerCreatureUntap.taxingPlayerId`; edited down to Reflect, latent). Deleted from entry 18:
P22, P23, P24, O73. Dropped (tests pass on HEAD, kept as pins): O59 (a K'rrik payer with only untapped Swamps is asked and pays,
`couldPossiblyPayMana` asks anyone with a mana source), O64 (likewise for ward—waterbend), O69 (Ice Cave: {G/P} paid with 2 life,
{R/W} with either colour; CR 107.4e, 107.4f), O70 (the pay path already reads "an Aura"; the paid-together `choose` prompt now uses
the article too); Forgotten Lore's payment is its own controller's, never a tax. Left: O71 (latent, not cheap), O72 (already in
entry 17 as U3b Q5; Tax Taker's text "pays a tax from a spell or permanent you control" doesn't define "tax"), O76 (latent: no card
has both), P25 (waits on the owner). `answerForcedPick` no longer throws when the one-permanent sacrifice was made unasked. No effect
class added or deleted, so no ledger or ratchet change; no `CONVERSION_VERSION` change.

#### PY-2. Mana: spending and producing

Depends on: PY-1.
Lines: P9 and P16 ("as though it were mana of any color" and "mana of any type" applied as the wrong thing, so coloured mana
can't pay {C}), P2 (Feather's {2} per creature is paid only from the pool), P15 (`getActivatedAbilityAdditionalGenericCost` with
a {0} equip or power-up), O25 (Caged Sun misses land mana abilities without {T}), O26 (`TappedLandManaSupport.producedManaTypes`'s
fallback adds mana for a tap that reported none), O37 (an `AwardAnyColorManaEffect` of amount 0 counts every colour), L14 (Kalain
and Coin of Mastery read cast-time mana snapshots by card id), P4's Charmed Pendant and Thran Portal parts.

Outcome: 2026-11-27. Fixed: P9 and P16 (one any-mana boolean served both wordings: a permission now carries `AnyManaSpending`,
`ANY_TYPE` paying {C} with any mana, CR 118.14, `AS_THOUGH_ANY_COLOR` leaving {C} to colorless mana, CR 107.4c; read by
`CastingPermissionService.anyManaSpending`, paid by the exile, graveyard and library-top paths; `.withManaAsThoughAnyColor()` on
`ExileTopCardMayPlayThisTurnEffect`, `AllowPlayCardsFromExileEffect`, `AllowCastFromCardsExiledWithSourceEffect`,
`ExileNonlandCardFromTargetHandOrGraveyardEffect`; Whispersteel's rider became `spendingManaAsThoughAnyColor()`, Hurl Through
Hell's `manaAsThoughAnyColor`, Siphon Insight's, Opposition Agent's and Share the Spoils' grants any color; 25 any-color card classes edited), P2 (Feather's
choice is bounded by the mana its controller could make and mana abilities may be activated while it asks, CR 605.3a), P15
(activation reductions lower increases too, also under a {0} paid rather than the cost: CR 601.2f, 118.9d, 602.2b; Bruenor +
Suppression Field + Nahiri, Fighter Class + Suppression Field), O37 (`ManaSourceColorSupport` skips an any-color ability that
would add no mana, CR 106.7; reuses `LandManaTypeSupport.producesAnyMana`), L14 (a permanent entering uncast clears its card's
Treasure and artifact cast snapshots, CR 400.7: a countered Kalain creature reanimated got its old counters). Dropped: L14's copy
half (a copy is a fresh card), O26 (every land-tap event reports the pool difference; no tap reaches the fallback), P4's Charmed
Pendant (fixed in D17, pinned) and Thran Portal (non-mana abilities cost no life; pinned with a chosen type). Left: O25 (Caged Sun
needs a "a land's ability adds mana" event beside `LandTappedForMana`, a trigger key, the collector and `PotentialManaService`'s
estimate; Calciform Pools and Rain of Filth are real cases). P4 edited down to Animation Module (PY-3). New lines N37 (CP-1), N38,
N39 (MC-2). No effect class added or deleted (`AnyManaSpending` is a model enum), so no ledger or ratchet change; no
`CONVERSION_VERSION` change.

#### PY-3. Life and discard costs

Depends on: PY-2.
Lines: O61 (the morph face-up life cost and the attack / block life taxes check `canPlayerLifeChange`, not `canPlayerLoseLife`),
O63 (Library of Leng's replacement is offered for a discard paid as a cost), P4's Animation Module part (offers only poison and
energy player counters).

Outcome: 2026-11-27. Fixed: O61 (a player who can't lose life can't pay life, CR 119.8: the morph face-up life cost, the attack
life tax, the Phyrexian attack tax and the block life tax check `canPlayerLoseLife`; the AI's attack and block life budgets
and the random test AI's read the same; Zombie Cutthroat, Sivitri, Norn's Annex and Heat Wave tests), O63 (no discard paid as a
cost gets Library of Leng's replacement, its ruling "costs aren't effects", CR 118.12, 118.12a: the new
`GameData.discardPaidAsCost`, set by `ResolutionCostPaymentService` for its discard prompt, random discard, discard-hand and
paid-together discards, read by `GraveyardService.findDiscardToLibraryReplacementSource`, cleared when the chosen discard chain
ends (`CardChoiceHandlerService.finishDiscardChoice`) and when the resolution ends; the activation discard cost, the
discard-this-card cost (cycling) and escalate pass `applyDiscardToLibraryReplacement=false`, madness still applying; Wild
Mongrel, cycling, Collective Brutality, Painful Quandary and Possessed Portal pins in `LibraryOfLengTest`), P4's Animation
Module part (a player target offers every kind of counter that player has, `PlayerCounterType`, CR 122.1:
`ChoiceContext.AddAnotherCounterTypeChoice.playerCounterTypes` replaces its poison and energy booleans). Deleted from entry 18:
P4's last part (Animation Module), O61, O63. New lines N58 (FC-4: madness skips several cast-cost discards), N59 (MC-2:
"may discard. If you do" built as a discard effect still offers Leng). No effect class added or deleted, so no ledger or
ratchet change; no `CONVERSION_VERSION` change.

### TR. Triggers, subjects and targeting

#### TR-1. Triggers

Lines: S10 (an additional trigger instance, made by `TriggerAwareStackList.add`'s copy, keeps the first instance's targets and
modes), F9 (`areCreatureDeathTriggersSuppressed`'s simultaneous-death scan), O51 (Voracious Brood: one trigger per card, not per
event), O56 ("this creature or another [X] enters" records no triggering permanent when the source triggers itself), O95
(`triggerOrderLabel` names a source-reading boost "target creature"), O39's trigger half (Coastal Piracy's to-player trigger has
no `AttackedTargetIsOpponent` condition; CB-1 takes it if CB-1 runs first).

Likely touches: `TriggerCollectionService`, `TriggeredAbilityQueueService`, `GameData.TriggerAwareStackList`.

New line N8 (seen in CT-1): `EnergyCountersEffectHandler` ("you get {E}") raises no "you put counters" event, so All Will Be
One doesn't trigger on its controller getting energy (its ruling: any time you put counters on a player).

Outcome: 2026-11-27. Fixed: F9, O39, O51, O56, O95, N8 (deleted from entry 18). Dropped: S10, not a defect: a doubled
trigger's extra instance is asked its own mode and target, because the stack door queues one prompt per instance
(`GameData.queueInteraction`), and the `TriggerAwareStackList.add` copy only clones an entry that chose nothing (pinned in
`PanharmoniconTest`: Flametongue Kavu with two targets, Tax Collector with two Arrest modes; CR 603.2d, 603.3c, 603.3d). F9: the
simultaneous-death scan skips a face-down Hushbringer (CR 708.2a). O39: the ally combat-damage collector judges an event
condition against the player dealt the damage, and the 14 implemented "deals combat damage to an opponent" cards that lacked
it get `AttackedTargetIsOpponent` (Coastal Piracy, Strixhaven Stadium, Kediss, Parapet Thrasher, Hydra Omnivore, Amarant
Coral, Mindscour Dragon, Rampaging Raptor, Super State, Questing Beast, Black Widow Intel Expert, Vincent's Chaos, Kosei's and
Human Torch's granted ones), so combat damage redirected to their controller (Reflect Damage, CR 614.9) doesn't trigger them.
O51: Voracious Brood is one "one or more from anywhere" trigger (CR 603.2c). O56: `EtbTriggerService` names the entering
permanent as the triggering permanent of a "this or another [X] enters" ability on its own entry
(`TriggeredAbility.alsoWatchesAnotherEntering`); no shipped card read it wrongly, since Scourge of Valkas and Hawkeye, Trick
Shot fall back to the source. O95: the "target creature gets" order label needs a target subject. N8: "you get {E}" goes
through `LifeSupport.givePlayerCounters`, so All Will Be One triggers. No effect class added or deleted, so no ledger or
ratchet change.


#### TR-2. Subjects and last-known information

Depends on: TR-1.
Lines: T2 (`CardSubject.TriggeringCards` reads no type for a card that left the zone its event put it in), T10
(`SubjectResolutionService.attachedId` with no source snapshot), O10 (`TriggeringPermanentPower` / `Toughness` prefer the
trigger-time value), O40 (Terminal Velocity's then-steps over `Subjects.source()`), E12 (`handleLookAtTopCardPutLandOrCreatureChoice`'s
Aura put records no RETURN step), S11 (`ParleyEffect`'s token form creates tokens inside its handler).

Likely touches: `SubjectResolutionService`, `DynamicAmount` readers, `MayMiscHandlerService`.
Avoid: FD-2.

Outcome: 2026-11-27. Fixed: T2, O10, E12 (deleted from entry 18). Dropped: T10, O40, S11. T2: `bindCardSubjects` reads the
cards a `triggeringCards()` subject names as they last existed once they left the zone the event put them in (CR 608.2h), so
"shares a card type with one of the discarded cards" still reads a discarded card exiled instead or moved since; Diviner of
Fates folds onto `SeekCardsToHandEffect(Fixed(1), CardSharesCardTypeWithCardsPredicate(triggeringCards()))` and
`SeekCardSharingCardTypeWithDiscardedCardsEffect` and its handler went (ledger row; ratchet 2854 records, 2238 handlers). O10:
a departing permanent's last-known power and toughness on the entries that target it or were triggered by it (and
`TriggeringPermanentPower`'s refreshed value) are its `lastKnownPower` / `lastKnownToughness`, judged with what left in the same
event still applying, not its power after an earlier member of the batch was already gone (Terror of the Peaks with a Benalish
Marshal leaving alongside, CR 608.2h, 603.10a); the resolving-entry gap is N40. E12: the top-card put's Aura branch goes through
the entry batch with a RETURN record (CR 303.4f), so Rulik's "if you don't put a card onto the battlefield" reads a put land
Aura; the dead Maelstrom-era `handleRevealedPermanentPutOntoBattlefieldOrBottomChoice`, `handleRevealTopCardMayBottomChoice`
and the three-argument overload went. T10: not a defect: `PermanentRemovalService` gives every entry whose source leaves a
source snapshot, also when the Aura and its host leave as one event (pinned in `SubjectResolutionServiceTest`). O40: not a
defect: the then-steps run with the put permanent as the entry's target, and `TerminalVelocityTest` already shows haste and
both granted triggers on it. S11: already fixed by defect run D14 (the token form queues the tokens and the draws as later
steps), pinned in `InnocuousResearcherTest` with Esix. New line N40 (MC-2).

#### TR-3. Target and choice prompts

Depends on: TR-2.
Lines: T5 (`beginAnyTargetChoice` and the permanent-or-player prompt don't drop what can't be chosen), T6 (a name prompt that
requires a type uses a copy's types), T20 (Descendants' Fury offers creatures that can't be sacrificed), T17
(`ExileGraveyardCardsEffect.defendingPlayerOnly` is never read), T22 (Rasaad's specialize target spec), T3 (Soundwave's "from their
graveyard"), O29 (`CounterSpellEffect` with several targets and `LIBRARY_TOP_OR_BOTTOM` opens overlapping prompts), O31 (Bow of
Nylea and The Moonbase: the activation path needs the `targetGraveyardCards` branch the cast path got in fold run 50c).

Outcome: 2026-11-27. Fixed: T20, T6 (deleted from entry 18). Dropped: T17, T22, T3, O29, O31. Left: T5 (edited down in entry
18). T20: "you may sacrifice one of them" with none of them sacrificeable isn't asked (CR 608.2d's own example: a player who
can't sacrifice can't choose that option); `MayEffectHandler` asks `ChoosePermanentsEffectHandler.couldSacrificeAny` for a
"may" led by a `toSacrifice()` choice (Descendants' Fury, two dealers under Assault Suits; the old lone-dealer test that
answered the "may" was rewritten). T6: a name prompt judges a face-up permanent by its own cards (its physical cards, and the
face it shows only when that face is theirs), so a Phyrexian Metamorph copying Grizzly Bears doesn't make "Grizzly Bears" an
artifact card name for Dispossess (CR 201.4a); `isNameExcludedByType` reads the same cards. T17: not a defect: the flag is read
through `choosesFromEventPlayersGraveyard` (`TriggeredAbilityStackService.graveyardOwner`), pinned three-player in
`GravenAbominationTest`. T22: not a defect: the trigger collector runs the effect's validator, which requires a card exiled with
this permanent; pinned in `RasaadMonkOfSelNeTest` (another exiled creature card isn't offered; with none, no prompt). T3: not a
defect: `graveyardOwner` narrows the opponent-graveyard target to the damaged player; pinned three-player in
`SoundwaveSonicSpyTest`. O29: no implemented card combines several counter targets with `LIBRARY_TOP_OR_BOTTOM` (Hinder has one
target), so nothing reaches it. O31: a fold prerequisite, not a rules defect: moved onto the Bow of Nylea and The Moonbase rows
of entry 16. T5: the prompts drop "can't be chosen" since D15; the sweep of about 415 callers that count or auto-pick before
prompting is left (only Glimpse the Unthinkable, a playtest card, has the ability). No effect class added or deleted, so no
ledger or ratchet change.

### LS. Library searches and reveals

#### LS-1. Whether to search, and the shuffle

Lines: E2 (may-searches have no "do you search?"), E3 (a same-name search with no match asks nothing; Haunting Echoes with nothing
exiled), E9 (a prevented search still shuffles), E10 (Last Light of Durin's Day always searches the library), E15 (Journey for the
Elixir doesn't shuffle after taking both cards from the graveyard).

Likely touches: `LibraryChoiceHandlerService`, `SearchLibraryAndOrGraveyardForCardToHandEffect`'s handler.
Avoid: FC-1, FC-2.

Outcome: 2026-11-27. Fixed: E2, E3, E9, E15 (deleted from entry 18). Left: E10, edited in entry 18 to its general form.
E2: an optional search of the basic-land queue (New Frontiers, Natural Balance, Weird Harvest, Veteran Explorer, From the
Ashes, ... 13 cards) and Settle the Wreckage first ask `PendingInteraction.MaySearchLibraryChoice` ("do you search?"): no is
not searching (no shuffle, Boldwyr Heavyweights ruling), yes then declining the pick is searching and finding nothing, so the
library is shuffled and search triggers fire (CR 701.23a, 701.23b). Settle the Wreckage no longer shuffles when the search is
prevented, nor searches automatically an empty library or one with no basic lands (Leonin Arbiter / Mindlock Orb ruling: "You
may search … then shuffle", you can't choose to search, so you won't shuffle). `LibrarySearchParams.declineSkipsShuffle`
(Settle's only setter) is deleted. E3: a same-name search for a named card that searches a library or hand with no match still
shows the searched zones (`MultiZoneExileChoice` with no choosable card, CR 701.23a); Haunting Echoes with nothing exiled is
dropped, not a defect: "for each card exiled this way, search" makes no search. E9: an "and/or" search with "if you search your
library this way, shuffle" doesn't shuffle a library that couldn't be searched, on a fruitless search or a decline (the same
rulings). E15: Journey for the Elixir is the two searches unshuffled plus `ShuffleLibraryEffect(false)`, so "then shuffle"
shuffles after two graveyard finds and under Leonin Arbiter. E10 left (too big for this run): every "and/or" search needs the
zones chosen before the pool is shown, which changes about 48 cards' tests. About 125 test methods in 38 card test classes
answer the new prompts. No effect class added or deleted, so no ledger or ratchet change.

#### LS-2. What a search and a draft record

Depends on: LS-1.
Lines: E7 (the library-search flows handled before the generic path record no found cards in SEARCH), E8 and H2 (the
`LibraryRevealChoice` drafts record no CONJURE step; Support Skyforge exiles the cards it didn't choose face up and names them),
O32 (Panglacial Wurm can be cast only on the first pick of a multi-pick search), T4 (Opposition Agent's player can take a cast-only
card; the AI's search strategy answers only for the searcher).

Avoid: FC-1, FC-2.

New line N35 (seen in LS-1): Journey for the Elixir's "search your library and graveyard" records a library search per
sub-search (twice, or never when both cards come from the graveyard), though the library is searched once (CR 701.23h).

E10 (left by LS-1, see its Outcome): every "and/or" search (Last Light of Durin's Day's hand and/or library, about 48
library-and/or-graveyard cards) chooses its zones before the pool is shown, so a pick of nothing isn't a library search and a pick
from another zone is.

Outcome: 2026-11-27. Fixed: E7, E8, H2, T4 (deleted from entry 18). Dropped: O32. Left: N35, E10. E7: the subtype and colour
picks (Gaea's Balance, Lotuslight Dancers, Conflux, ...) and Druid of the Emerald Grove's basic-land picks now add each found
card to the SEARCH outcome (a colour pick into the graveyard with that zone, CR 608.2c); the same-name, basic-land-queue and
`HAND_OR_GRAVEYARD` searches already recorded (fold run 13b, the generic path), and the held-out pools (Selective Adaptation,
the two-type looks) are looks, not searches. E8/H2: Adaptive Armorer and Masterpiece Vault draft through the plain
`SpellbookDraftChoice`, which records CONJURE and queues their `LibrarySelectionFollowUp` (`queueLibrarySelectionFollowUp`, now
public); Support Skyforge is the plain draft then `PerpetuallyGrantCardCharacteristicsEffect(artifact, creature)` over
`cardsThisWay(CONJURE)` ("becomes an artifact creature" keeps the other types, CR 205.1b). The cards not drafted go nowhere:
they were exiled face up and named (Armorer's and Vault's stayed in exile). Dragon Typhoon already drafted through the plain
prompt. `PerpetuallyMakeSelectedSpellbookCardArtifactCreatureEffect` and its handler and `makeSelectedArtifactCreature` are
deleted (ledger row, ratchet 2853 / 2237). On the way: a permanent drafted onto the battlefield runs its entry abilities
whatever its type, as the entry batch does (only a creature's did). T4: `LibrarySearchAiStrategy` answers for
`decidingPlayerId()`, so an AI that controls Opposition Agent chooses an opponent's find (the Agent's cast-only half was fixed
in D15). O32 dropped, not a defect: the Panglacial Wurm ruling "If you want to cast Panglacial Wurm while searching your
library, you must do so before you find any cards with the search effect". N35 and E10 left, one change: an "and" search
(Journey for the Elixir) searches the library whatever is found and, with its second sub-search, only once (CR 701.23h); an
"and/or" one chooses its zones first. Both need the zones chosen on `SearchLibraryAndOrGraveyardChoice` (about 48 cards'
tests) and a once-per-resolution search record. No owner question.

#### LS-3. "And/or" searches choose their zones

Depends on: LS-2.
Lines: E10 and N35, left by LS-1 and LS-2 (read both Outcomes): a zone choice on `SearchLibraryAndOrGraveyardChoice` before the
pool is shown (CR 701.23a; about 48 cards' tests answer the new prompt), and a library search recorded once per resolution for an
"and" search (Journey for the Elixir; CR 701.23h). Also N41 and N42 if they fall out of the same change.

Outcome: 2026-11-27. Fixed: E10 (deleted from entry 18), N35, N41. Dropped: N42. E10: every "and/or" search of the library with
another zone (`SearchLibraryAndOrGraveyardForCardToHandEffect`, `...ForCardToBattlefieldEffect`, `...ForCardsEffect`: Last Light
of Durin's Day, Dark Supplicant and 45 more) first asks `PendingInteraction.AndOrSearchZonesChoice`, "do you search your
library?" (an accept/decline, no client change), before any card is shown (CR 701.23a). Yes offers every zone's matches, records
and shuffles the library whatever is found, and may find nothing (the library could be searched alone, CR 701.23b); no offers the
other zones only, records and shuffles nothing, and a graveyard match must be found unless the hand is searched too or the text
says "you may" (the Dark Supplicant rulings). With the library searched, Opposition Agent's player picks and every find, from any
zone and for any destination, is exiled (its rulings; before, only a library card bound for the hand was). The AI answers yes.
N35/N41: Journey for the Elixir, Nissa's Encouragement and Verdant Crescendo's second search are
`SearchLibraryAndGraveyardForCardsToHandEffect(List<CardPredicate>)` (renamed from `...ForNamedCardsToHandEffect`, ledger row;
ratchet unchanged): an "and" search asks no zones, searches the library once and records it whatever is found (CR 701.23h; Journey
recorded two or none, Nissa three for three library picks and none from the graveyard or an empty library), takes a
graveyard-only match, offers a library match in a pick of the single search that also offers the graveyard's and must find one
when the graveyard holds one, and shuffles once, also under Leonin Arbiter (its ruling). On the way: `matchesToHandPick` lets a
card with all names match only a name pick. N42 dropped, not a defect: the Opposition Agent ruling "If such an effect refers to
the found cards, it can't see them in exile." New lines N89, N90 (MC-2e). No owner question. About 160 test methods in 47 card
test classes answer the new prompt.

### TK. Tokens and copies

#### TK-1. Token replacements

Lines: S15 (`TokenKindReplacements` and `JinnieFayTokenReplacements` read `event.controllerId()`'s battlefield), S16 and L5 (the
two fixed-order `getTokenMultiplier` callers: `CreateTokensAttachedToControlledCreaturesEffectHandler` and
`ReturnTargetCreatureToHandAndCreateTokenCopyEffectHandler`), L3 (Life of the Party and Wedding Ring offer no first-token-creation
replacement), L4 (a token copy of a source reads `cardToCopy`, not `copiableCard`), O68 (Timothar: only the last Bat is linked).

Avoid: EB-1, EB-2.
Notes: L2 (Esix's instructions) is the owner's. Don't change the rider exclusions T1 kept.

Outcome: 2026-11-27. Fixed (deleted from entry 18): S15, S16, L3, L4, L5, O68. S15: whose token-creation replacements apply is
judged after Crafty Cutpurse but before Gather Specimens (`tokenCreationReplacements` resolves the creator without the
entering-control change; the Chatterfang ruling), and `TokenKindReplacements` / `JinnieFayTokenReplacements` read that creator's
battlefield, Jinnie Fay asking that player. S16: Supplant Form's copy goes through `TokenCopySupport` (one ordered event; a
Chatterfang Squirrel now comes with it); `getTokenMultiplier` is gone. L5 and S16's other half: Asinine Antics and Twisted
Sewer-Witch create through the ordered event and insert the new internal step `AttachCreatedTokensToHostsEffect`, which attaches
the Roles once the creation finished, a doubler's to the same creature (Asinine Antics ruling). L4: `cardToCopy` returns the
copiable values (`copiableCard`'s logic, CR 707.2), so every token-copy and duplicate reader skips a became-a-creature, bestowed
or Licid form (Supplant Form on an animated Veiled Serpent makes an enchantment). L3: Wedding Ring's target and Life of the
Party's opponents are offered their own Mirrormind Crown / Moonlit Meditation / Esix (`replaceFirstTokenCreation` with a
creator, `PendingTokenCreationReplacement.creatorId`; CR 111.2, the line's 701.7a doesn't say who creates). O68: the new internal
step `LinkCreatedTokensToExiledCardsEffect` links every Bat the creation made (`Permanent.linkedExileSourceId`, read by
`exiledWithSource`). New owner question in entry 17 (Roles under Halving Season); new lines N43 to N47 (TK-2). Ratchet 2853/2237
to 2855/2239, two ledger rows.

#### TK-2. Copies of spells and permanents

Depends on: TK-1.
Lines: S18 (Precursor Golem, Ink-Treader Nephilim: the copies' controller doesn't choose the stack order), T11 (Kefnet, Reversal
of Fortune, Spellweaver Volute: the copy is cast in exile, not in the card's zone), T12 (The Clone Saga chapter II offers new
targets), O99 (`CloneService.exileCopiedCardAbility` exiles a card that left the graveyard and came back), T1
(`ChoosePermanentsEffect` keeps a lone chosen permanent as the source's chosen permanent).

Avoid: DM-2.

New line N43 (seen in TK-1): Timothar, Baron of Bats puts the Bat's "When this token deals combat damage to a player, sacrifice
it and return the exiled card" on the token's blueprint, so a copy of a Bat has it and sacrifices itself; the ruling says a copy
won't have the ability Timothar grants ("It gains"). `TimotharBaronOfBatsTest` "A copy of the Bat returns nothing" pins the
sacrifice.

New line N44 (seen in TK-1): `CreateTokenAttachedToTargetEffectHandler` and `CreateTokensAndAttachEquipmentEffectHandler` attach
nothing when their token creation stops for the replacement order (CR 616.1): `applyCreateToken` returns no ids then. The
fix TK-1 used for Asinine Antics is an inserted `AttachCreatedTokensToHostsEffect` step; the per-target loop of the first one
also starts the next target's creation while the order prompt is open.

New line N45 (seen in TK-1): a token creation Crafty Cutpurse redirects is still ordered by the original creator
(`TokenCreationEvent.chooserId()` is `controllerId`), though the Cutpurse ruling makes the tokens' would-be controller choose
among the effects (CR 616.1). Jinnie Fay's choice already goes to the would-be controller since TK-1.

New line N46 (seen in TK-1): Roles a doubler creates attached to one creature get one timestamp each as they are attached, so
CR 704.5z keeps the last one; the Asinine Antics ruling says that player chooses which Role to keep when two or more become
attached at the same time.

New line N47 (seen in TK-1): Life of the Party with three or more players: when an opponent accepts Esix's replacement (only on
their own turn), Esix's creature choice ends the resolution, so the copies of the opponents after them are never created
(`CreateTokenCopyOfSourceForEachOtherPlayerEffectHandler`).

Outcome: 2026-11-27. Fixed: S18, T11, T12, O99 (deleted from entry 18), N43, N44, N45, N47. S18: "copy it for each other
creature it could target" (Precursor Golem, Ink-Treader Nephilim, Zada, Mirrorwing Dragon) asks the copies' controller their
stacking order through the trigger-order prompt (`ChoiceContext.TriggerOrder`, labels "<spell> targeting <permanent>"; the
answer now renumbers the prompt's own labels); rulings. T11: a copy of a card parked in exile for its cast records the zone it
was created in (`GameData.castCopyCreationZones`: Kefnet the caster's hand, Spellweaver Volute a graveyard, the
`CopyImprintedCardAndMayCastCopyEffect` copies their card's zone), and `SpellEvents.cast` makes it the cast zone and the copy's
`sourceZone` (CR 707.12; Kefnet, Volute rulings). Reversal of Fortune's copy, in the opponent's hand, records none, so it keeps
reading as cast from elsewhere than its caster's hand (Vega the Watcher pinned; see N52). T12: The Clone Saga chapter II copies
`withoutNewTargetChoice()` (CR 707.10, 707.10c; mutate made it observable). O99: `CloneService.exileCopiedCardAbility` records
the copied card's graveyard stay (CR 400.7). N43: Timothar's Bat ability is granted by `GrantEffectToTargetEffect` over
`Subjects.createdThisResolution()`, so a copy of the Bat lacks it (ruling; the pin is now "a copy isn't sacrificed"). N44:
`CreateTokenAttachedToTargetEffectHandler` inserts `AttachCreatedTokensToHostsEffect` (and one `Subjects.named` step per later
host) when a creation stops for the replacement order; `CreateTokensAndAttachEquipmentEffectHandler` inserts the new internal
step `AttachEquipmentToCreatedTokensEffect`. N45: `ReplacementOrderService` asks a token creation's order of the would-be
controller after Crafty Cutpurse (ruling, CR 616.1). N47: when an Esix creature choice stops Life of the Party's creation, the
handler inserts the effect again `forCreators` the later players. Dropped: N46 (the Roles one creation attaches at once are
identical, so which one the controller keeps under CR 613.7m changes nothing). Left: T1 (the one `Permanent.chosenPermanentId`
outlives a copy effect and is written by 49 call sites in 28 files and read in 26: a copied "the chosen creature" ability reads a
choice it never made, CR 607.2d, 707.7; needs choices keyed by their linking ability; only Zenos yae Galvus reads
`ChoosePermanentsEffect`'s write). New lines N52, N53 (CP-1), N54 (MC-2). Ratchet 2855/2239 to 2856/2240, one ledger row.

### FD. Face-down and hidden reads

#### FD-1. Colours and static-set reads

Lines: F8 (`getEffectiveCardColors`' off-battlefield scan asks only the floating flag), F12 (Painter's Servant doesn't colour
cards off the battlefield or spells), F11 (`layeredQueryReads`' `matchesLeaf` uses printed keywords and types).

Likely touches: `GameQueryService`.
Avoid: PP-1.

New line N1 (seen in DM-1): `GameQueryService.hasAuraWithEffect` reads an attachment's printed statics with no lost-ability
check, so the other Aura and Equipment prevention steps share F7's defect.

New line N34 (seen in TR-1): `GameQueryService.countAdditionalCreatureDeathEffects` (Teysa Karlov's "triggers an additional
time") skips a static source only on the lost-abilities flag, not a face-down one, on the battlefield and in the
simultaneous-death scan (CR 708.2a); unverified.

Outcome: done 2026-11-27, all five fixed. F8: the off-battlefield colour scan asks `hasLostPrintedAbilities` (Painter's Servant
under Humility). F11: `StaticReads.matchesLeaf` takes the game data and `staticSubjectNames` judges every set leaf from the
layered queries (Daunting Defender protects a creature an effect made a Cleric; Katabatic Winds' attack half was already right,
pinned). F12: the query already coloured cards off the battlefield and spells; about 20 readers that bypassed it (Cottontail
Caretaker, Opal Titan's countered-spell colours, conspire, Guildmages' Forum, the red-spell mana copy, Vivid, colour-by-colour
search, hand colour choice, exiled and graveyard card colours, imprint and snow-mana predicates, stack colour predicates outside
targeting, damage-source colours) now read `getEffectiveCardColors`; `AnyColorManaChoiceSupport` left as N55. N1:
`hasAuraWithEffect` / `collectAuraEffects` skip a face-down attachment or one that lost its abilities (Immovable Rod on Whispersilk
Cloak). N34: Teysa Karlov's reader skips a face-down or Humility-affected source. New lines N55, N56, N57 (MC-2). No effect classes
added or deleted.

#### FD-2. Hidden faces

Lines: F2 (`cardsThisWay`, the copy, cast and name / mana-value readers and the entry batch's "can't enter" filter read a face-down
exiled card's hidden face), F3 (token copies of face-down permanents and other readers of real characteristics; not looked at, so
sweep first and report), T15 (the copy-service turn-face-up path doesn't check "can't be turned face up"), H1 (`cardsThisWay(REVEAL)`
names a card that a later step reordered), H9 (`GameViewProjectionFactory.collectFaceDownReveals` vs `mayLookAtExiledCard`;
`exilesHandsFaceDown` doesn't look inside `MayEffect`).

Avoid: TR-2.

Outcome: done 2026-11-27. T15 fixed: a masked creature (Illusionary Mask) that can't be turned face up (Unable to Scream,
Karlov Watchdog) stays face down when tapped or dealt damage and assigns combat damage as the face-down 2/2 (CR 101.2): the
state-based-action pass puts the domain's automatic flip back face down and asks `isTurnFaceUpPrevented`, and the combat flip
asks it first. H9 fixed: `FaceDownVisibility.exileViewers` / `mayLookAtExiledCard` are the one look rule (granted looks plus the
source's implicit look, a "you may" and a sequence looked into); the view, the prompts, the logs and the legendary-cast offers ask
it (Kayla's Music Box's card reached the music-box view but not `lookedAtExileCards` or prompts). F2 partly fixed: a filtered
`cardsThisWay` judges a card exiled face down as one with no characteristics (CR 406.3a); the cast, entry-batch and name /
mana-value readers were already right; the token-copy reader is left as a latent line. F3 dropped after the sweep: token copies
of face-down permanents already read copiable values (Clone Legion, Doppelgang, Helm of the Host pin it); the opaque-id half is
N62. H1 left: latent, no card; it needs a library-order stay across about 280 shuffle and reorder sites. New lines N60 to N63
(MC-2). No effect classes added or deleted.

### LY. Layers, protection, text changes, linked abilities

#### LY-1. Rules of the game vs granted abilities

Lines: F1 (Kappa Cannoneer, Lockjaw, Slicer, Full Steam Ahead, Vines of Vastwood: "can't be blocked / sacrificed / the target"
modelled as granted abilities that "loses all abilities" removes), F5 (Stoic Star-Captain, Zilortha), O105 (Rikku's "can't be
blocked by" floated as a granted ability).

Notes: One way to float a rule that is not an ability is the aim. Read `agent-docs/LAYER_SYSTEM.md`.

Outcome: done 2026-11-27. F1 fixed for Lockjaw, Slicer and Vines of Vastwood (Kappa Cannoneer was already fixed, Full Steam
Ahead is no defect: its Oracle grants the ability): "can't be blocked this turn", "it can't be sacrificed this turn" and "can't
be the target of spells or abilities your opponents control this turn" are rules the resolution makes (CR 611.2c), floated as
`GrantNonAbilityEffectEffect`, which a later "loses all abilities" leaves; Lockjaw uses `MakeCreatureUnblockableEffect.self()`,
Slicer the new `ApplyRuleToPermanentEffect`. O105 fixed: Rikku's "can't be blocked by creatures your opponents control" floats
the same way. F5 fixed: Stoic Star-Captain's crew / station bonus and Zilortha's lethal-damage rule are STATIC
`GrantNonAbilityEffectEffect`s over creatures you control (new static handler and self handler, `StaticBonusAccumulator`
channel, a dependency operation so the rule ends as its source loses its abilities, CR 613.8a); the crew and station readers read
the layered effects whatever the creature lost, and Zilortha's per-card reader fallback is gone. Garland, Royal Kidnapper's
"can't be sacrificed" had the same defect and was fixed the same way. New line N64 (MC-2). One effect record and three
handlers added (ledger row, ratchet moved to 2857 / 2243).

#### LY-2. Type-changing effects as floating effects

Lines: L15 (`BecomeCreatureEffect`, used by 24 cards, replaces the card instead of floating a type-changing effect and a P/T-setting
effect), L1 (Wickerwing Effigy; full line in the queue file), L9 (Starfield of Nyx: `isAnimatedByStarfield` ignores later type
removals, and `wouldEnterAsCreature` ignores Starfield).

Avoid: LY-1, LY-5.

New line N29 (seen in EB-2): a return's keyword grants ("it's a 3/3 Robot artifact creature with flying", Brilliance Unleashed,
Abuelo's Awakening) apply after the permanent enters: `GraveyardReturnSupport`'s pre-entry `battlefieldEffectGrants` cover only
colour, card types, subtypes and base P/T, though "has [characteristic]" applies as it enters (CR 611.2e); unverified.

Outcome: done 2026-11-27. Fixed L15, L1, L9 (deleted from entry 18). L15: `BecomeCreatureEffect`'s card swap made "becomes a 2/4
Soldier creature" a copiable value, so Cytoshape on an animated Opal Acrolith made it a 3/2 Gorilla Warrior (CR 613.1a, 613.1d,
707.2). The 22 self-animations are `AnimatePermanentsEffect.sourceBecomesCreature` (new factory: source, PERMANENT, type-overriding
floating layer-4/6/7b effects); Opal Guardian adds a floating protection grant, Dancing Sword is the non-overriding "artifact
creature" form (CR 205.1b) plus `LoseAllLandTypesEffect.subtypes({EQUIPMENT})`; "becomes an enchantment" (Opal Acrolith, Hidden
Stag) is `SetCardTypesEffect({ENCHANTMENT}, source())`. `BecomeCreatureEffect`, `BecomeEnchantmentEffect` and their handlers
deleted (ledger rows, ratchet 2855 / 2241). HiddenPredatorsTest's "Enchanted Evening keeps it an enchantment" asserted the swap:
an earlier Enchanted Evening loses to the newer type change (CR 613.7, 205.1a); rewritten with Enchanted Evening entering later.
L1: the stack-spell readers see Wickerwing Effigy's changes: `stackPower`/`stackToughness` read the 7b base override (Stern
Scolding can target a 4/3 made 1/1), `StackEntrySubtypeInPredicate` the granted subtypes, and every spell-colour reader goes
through the new `GameQueryService.getEffectiveSpellColors` (Neutralizing Blast counters a green spell made black). The subtype
half has no card that targets Birds; pinned by a `TargetLegalityServiceTest` case. L9: `wouldEnterAsCreature` counts Starfield of
Nyx's animation of the entered permanent (CR 603.10): Torpor Orb stops an Oblivion Ring that enters as the fifth enchantment.
Dropped: N29 (no implemented card observes when a return's keyword grant applies; Watcher of the Spheres already sees Abuelo's
flying; pinned). New line N71 (MC-2). Tests: 349 XML files, 3,545 tests, 4 failures (`TargetLegalityServiceTest` missing stub
for the new call, fixed), rerun with the architecture tests 129 files, 966 tests, 0 failures.

#### LY-3. Protection

Lines: L12 (`ProtectionFromColorsEffectHandler` gives a self-subject protection to the host when its source is attached), L13 (Mask
of Law and Grace, Shield of Duty and Reason, Strength of Isolation and Strength of Lunacy stay exempt from their own protection
when recoloured).

Avoid: DM-1.

New line N24 (seen in DM-3): `DamageSupport.isRedirectedToProtectedCreature` pre-checks a redirected event's protection from the
stack entry's source card, not from the event's `explicitSource`, so a fought creature's damage redirected to another creature
(Shaman en-Kor) is judged as the fight's source; the pool's `Protection` rule already reads the right source (unverified).

Outcome: done 2026-11-27. Fixed L12, L13, N24 (L12 and L13 deleted from entry 18). L12: a `null`-subject (self) fixed
protection stays the permanent's own while it is attached (CR 702.16a): `ProtectionFromColorsEffectHandler` no longer gives it
to the host, and the layer system's seeded-protection skip no longer depends on attachment (White Knight attached to Grizzly
Bears gave the Bears protection from black; no printed card reaches it). L13: `ProtectionFromColorsEffect`'s
`boolean doesNotRemoveAuras` is now `AuraRemoval` (`REMOVES` default, `KEEPS_THIS_AURA`, `KEEPS_AURAS`), and
`AuraAttachmentService` exempts an Aura from its own grant only when it is not `REMOVES` (CR 702.16c; Mask of Law and Grace
ruling 2004-10-04: changed to grant protection from white, it puts itself into the graveyard). The five colour Wards, Ward of
Lights, Pentarch Ward, Flickering Ward, Cho-Manno's Blessing, Floating Shield and Pledge of Loyalty print "doesn't remove this
Aura" and set `KEEPS_THIS_AURA`; Spectra Ward `KEEPS_AURAS`. Mask of Law and Grace, Shield of Duty and Reason, Strength of
Isolation and Strength of Lunacy now fall off when recoloured; Crown of Awe already did (its grant is a `GrantEffectEffect`).
Tattoo Ward's card-type form keeps its "protection from enchantments" exemption (only Tattoo Ward reaches it, and it prints the
clause). N24: `DamageSupport.isRedirectedToProtectedCreature` deleted; the pool's protection rule judges a redirected event by
its dealer (CR 702.16e): Tracker's ability with White Knight's return damage redirected to a Shaman en-Kor wearing Green Ward
was prevented as Tracker's green. Fights were already correct (each fighter deals through its own carrier entry). New line N72
(MC-2), a failure on HEAD. No effect class added or deleted, so no ledger or ratchet change.

#### LY-4. Text changes

Lines: L18 (`TextChangeTransformer` rewrites change effect identity, so a targeted trigger can lose its target group), L19 (a text
change on a spell on the stack, Sleight of Mind's `spellTextReplacements`), O94 (text changes reach only some boost amounts and
filters).

Outcome: done 2026-11-27. O94 fixed (deleted from entry 18): `TextChangeTransformer` rewrites every `BoostEffect` form's
amounts (`PermanentCount` through the scaling and gating amounts), target filter, set subject and landwalk keywords (CR 612.2):
Sleight of Mind on Valorous Charge boosts green creatures, Magical Hack on Mutilate counts Islands; `BoostEffect.withAmounts` lost
its last caller and was deleted. Attack and block triggers didn't read text changes at all (Magical Hack on Timbermaw Larva still
counted Forests): `AttackTriggers` and `BlockTriggers` list `TriggerIndex.textChangedPermanentAbilities`, and the Equipment
own-ability removals there and in `CombatDamageTriggers` match the text-changed abilities. Buccaneer's Bravado's "target Pirate"
was already right (the spell's target restriction is read through its text change; pinned). L19 dropped: a text change on a spell
reaches its resolution (Magical Hack on Nighthaze gives islandwalk; pinned). L18 dropped: a rewritten targeted effect is bound to
no target group, but the single-group, effect-class and entry-target fallbacks find its target; a scan of every card class found
15 with a text-changeable targeted spell or trigger effect, none in an ability of two target groups without an unchanged bound
effect (Erhnam Djinn and Aurelia, Exemplar of Justice pinned; documented in `LAYER_SYSTEM.md`). New line N81 (MC-2). No effect
class added or deleted, so no ledger or ratchet change.

#### LY-5. Borrowed and linked abilities

Lines: L11 (ability borrowers in a dependency loop are approximated by assembly order), O33 (Valki and other "becomes a copy" cards:
the copied return reads cards the copier exiled with its own abilities), O48 (Myr Welder, Territory Forge, Idris, Locus of
Enlightenment: printed exiles record no link), O49 (Prototype Portal's borrowed "X is the mana value of the exiled card").

Outcome: done 2026-11-27. O48 fixed (deleted from entry 18): each borrower reads only its own exile's cards (CR 607.2a). An
imprint exile (`ExileGraveyardCardsEffect.imprintingOnSource()`, `ExileTargetPermanentUntilSourceLeavesEffect(imprint)`) records
the new `CardSubject.ExiledWithSource.IMPRINT` link, the craft cost `ExiledWithSource.CRAFT` (CR 702.167c), Territory Forge its
printed exile's own link; Myr Welder, Territory Forge and Locus of Enlightenment read `exiledWithSourceBy(link, null)`, Idris's
handler only its imprint's card. A borrowed imprint exile doesn't imprint (`ExileGraveyardCardsEffect.notImprinting()`, in
`linkGainedEffect`), and Idris's activated abilities now go through the borrowers' linking. Myr Welder borrowing another Myr
Welder's imprint, Territory Forge and Idris borrowing Myr Welder's, and Locus crafted from a Myr Welder all gained Rod of Ruin's
ability from a card the borrowed ability exiled (Idris's +X/+X kept, 6/6). The layered board fingerprint lacked each exile's link
and face-down state, so a link written after the exile served a stale borrow; both are in it now. O49 fixed (deleted): a borrowed
ability's "the exiled card" of the lender's imprint refers to no card on the borrower (CR 607.1): with "X is its mana value" it is
granted but can't be activated (Prototype Portal's ruling: X undefined), otherwise that part does nothing; an imprinting exile
cost in the same ability links it to itself (Dollhouse of Horrors). Territory Forge and Myr Welder now have Prototype Portal's
ability (they had none), and Myr Welder's borrowed Mimic Vat ability no longer copies Myr Welder's own imprint (a token Mimic
Vat). O33 partly fixed (edited down in entry 18): Valki as a copy of Myr Welder borrowed Myr Welder's own ability from the card
Valki's enter ability exiled; the borrowers' links fix it. Left: a copied reader of every link (`exiledWithSource()`, about 200
cards) still sees the copier's own exiles, which needs every printed exile to record its own link; no two-player case was found
where a copied non-borrower reader observes it. L11 left (edited in entry 18): a later lender in a borrower loop supplies its
own borrowed abilities; a fix needs every borrower's lender graph to find the loop (CR 613.8b), more than this run. New lines
N82, N83 (MC-2). No effect class added or deleted, so no ledger or ratchet change.

### DR. Draws

#### DR-1. `DrawService`

Lines: M1's draw part (Notion Thief, Hullbreacher, Alms Collector look at one opponent), M13 (two such sources under different
opponents apply in seat order; the affected player should choose), F10 (Alms Collector, Words-return and Quantum Riddler readers
skip no face-down source), E4 (a draw replaced by exactly one draw still reveals), E6 (`DrawCardEffectHandler` records no cards when
a draw is replaced by drawing more), O101 (`EachOtherPlayerDrawsCardEffectHandler` draws in seat order, not APNAP).

Likely touches: `DrawService`, `DrawCardEffectHandler`, `EachOtherPlayerDrawsCardEffectHandler`.
Notes: O101 is the gift cards. The gift opponent is the owner's deferred question (entry 17), so fix only the draw order.

Outcome: 2026-11-27. Fixed, each with a test that failed first (deleted from entry 18): M13, F10, E4, E6, O101. Dropped: M1's
draw part (fixed in defect run D12; the three-player third-seat tests of Notion Thief, Hullbreacher and Alms Collector pass).
M13: with extra-draw replacements under different opponents (two Notion Thieves, a Thief and a Hullbreacher) the drawer chooses
one (`ChoiceContext.ExtraDrawRedirectChoice`), and a Thief's new drawer repeats that among those not yet applied, a Hullbreacher
included (CR 616.1, 616.1e, 616.1f, 614.5; Notion Thief's and Hullbreacher's rulings); Alms Collectors of different opponents
are a `DrawReplacementSourceChoice` (its ruling). F10: every DrawService source finder that checked only lost abilities now skips
a face-down source (`hasNoAbilities`; Alms Collector, Quantum Riddler, doublers, Zur's Weirding, the empty-library, first-extra
-draw and Sages finders), Forbidden Crypt reads `hasActiveStaticEffect` (CR 708.2a, 613.1f); the Words part dropped: the Words of
Worship / Wilding lookup by name only keys a floating replacement that doesn't depend on its source, and a face-down source
changes nothing (N66 is the real defect there). E4/E6: a draw's modified event draws count as drawn by the instruction (the DRAW
step and `CardsDrawnThisResolution`: The Royal Scions' and Ancient Excavation's rulings, CR 614.6), and only a draw no replacement
changed is "that card" (`GameData.unreplacedDrawnCardIds`, written by `DrawService` with `drawEventDepth`; Pact Weapon's ruling,
read by Pact Weapon and Jace, Mirror Mage). The entry 17 replaced-draw question is answered by those rulings; a new one asks about
the plural "one of them" readers. O101: `EachOtherPlayerDrawsCardEffectHandler` draws in APNAP order with every amount fixed first
(CR 101.4, 608.2h); the gift opponent stays the owner's. New lines N65, N66, N67 (MC-2). No effect class added or deleted, so no
ledger or ratchet change.

### CB. Combat

#### CB-1. Defending players and attack requirements

Lines: M11 (`handleDeclareBlockersStep`, `getBlockableAttackerIndices` and `defendingPlayerControlsMatchingPermanent` take the
defending player as `getOpponentId`), M10 (`MayEffect`'s `DEFENDING_PLAYER` doesn't read the recorded defending player; Soldevi
Heretic), M5 (Stand or Fall: "each defending player", and a floated `OnlyChosenCreaturesCanBlockEffect` on every player), M14
(`ReturnCardExiledWithSourceToBattlefieldEffectHandler`: an attacking creature with no attack target), M4's Nahiri part
(`MustAttackPlayerEffect`'s count), E14 (`CombatAttackService` throws for `MustAttackIfAbleEffect(defenderId)` instead of weighing
it against other requirements), O39 (Coastal Piracy and "deals combat damage to an opponent"), O36 (goading a creature the same
player already goaded adds another goad), H8 (`CantAttackThisTurnEffectHandler`'s set branch logs a face-down source's name and
binds no chosen values), S23 (`isCantAttackDueToGlobalRestriction`'s planechase branch; latent, fix only if cheap).
O39 was fixed in TR-1 (the `AttackedTargetIsOpponent` event condition on every "deals combat damage to an opponent" card).

Likely touches: `CombatBlockService`, `CombatAttackService`, `AttackLegalityService`, `ConditionEvaluationService`.
Notes: Test with three players.

New line N48 (seen in MP-2): `CombatAttackService.declareAttackers` raises the generic attack tax's tax-paid event (Ghostly
Prison, Windborn Muse) toward `getOpponentId`, not the attacked player whose permanent imposed it (CR 508.1h; matters with Tax
Taker); MP-2 made the Phyrexian part (Norn's Annex) per attacked player.

Outcome: 2026-11-27. Fixed, each with a test that failed first: M10's Soldevi Heretic (the opponent is the ability's second
target, `TargetOpponentMayDrawCardEffect(Subjects.targetPlayer(1))`, offered nothing once it became an illegal target, CR 608.2b;
`PreventDamageEffectHandler.nextToTarget` reads an ability's first target group), M14 (the returned creature attacks the lone
defender, else its controller chooses, through `ChooseAttackTargetsForCreatedTokensEffectHandler.chooseAttackTargets`, and it never
"attacked", CR 508.4), E14 (a `MustAttackIfAbleEffect(defenderId)` is a per-target requirement in `getRequiredAttackTargetIds`,
weighed by the CR 508.1d search; the per-creature "must attack the specified player" throw is gone), N48 (each attack tax's
tax-paid event goes to the player whose objects imposed it, CR 508.1h), and M11's condition part (every `DefendingPlayer…`
condition reads the player the creature attacks or is checked against attacking, and "can't attack unless defending player …" is
judged per attack target, CR 508.5, 802.2a: Vodalian Serpent, Robber of the Rich). Fixed, latent (no card, so no failing test):
H8's binding half (the set branch floats `lastingRule`) and S23 (the plane's filter context). Dropped: M5 (Stand or Fall, fixed
in fold run 14b, three-player test exists), M4's Nahiri part (fixed in D12, three-player test exists), M10's `DEFENDING_PLAYER`
half (fold run 5), O36 (the requirement readers already count one goad per goading player, CR 701.15d: a pin passes on HEAD; The
Beamtown Bullies' creature is a new object, CR 400.7), H8's redaction half (D12), O39 (TR-1). Left: M11's block half (each
attacked player declares blocks in APNAP order against only the creatures attacking them, CR 802.4, 802.4a, 802.4b), which needs
`CombatDamageService` to read more than one defending battlefield first, then the AI and the frontend; entry 18's line says what.
New lines N68 to N70 (MC-2). No effect class added or deleted, so no ledger or ratchet change.

### PP. Perpetual changes

#### PP-1. Perpetual changes follow the card

Lines: L16 (five perpetual handlers write into an exchanged card, which a copy then copies), O41 (`PerpetuallyGrantKeywordToSourceEffect`
puts the keyword onto a copy of the permanent's card and finds a card by id in any zone), O42
(`PerpetuallyGrantStaticEffectToSourceEffect`), O43 (`PerpetuallyBoostSourceEffect`'s graveyard path rewrites printed P/T), O45
(`RemovePerpetualTriggeredAbilityEffect`, Monoist Gravliner: found by id in any zone), O44 (Rothga reads a face-down spell's real X),
O47 (a perpetual evoke beside another perpetual alternative cost: `findGrantedAlternateCast` offers the first only), L8 (Thought
Partition and Hydroponics Architect write colour, mana cost and types into runtime copies).

Notes: Run PO's perpetual P/T store on graveyard cards (`PerpetuallyBoostCardEffect`) is the model: one perpetual store, read by
the layered pass, keyed so that a new object doesn't inherit it. Read its Findings section.
Avoid: FD-1.

New line N15 (seen in EB-1): Karlach's graveyard specialize return (`SpecializeKarlachEffectHandler.returnSpecializedCardFromGraveyard`)
gives "perpetually can't block" as a static on a runtime copy of the card, so the card loses it when it changes zones (O2's
Karlach part; its entry outside the entry batch has no observable effect).

Outcome: done 2026-11-27. Perpetual changes are written to the physical card's perpetual stores, not to a runtime copy a copy then
copies (CR 707.2; perpetual changes are digital-only, so the project rule in effect-building-blocks.md, not the CR, says what a copy
copies). Fixed, each with a test that failed first: L16 and O42 (Brokers' Safeguard's entry counter is a perpetual
`StaticAbility` the entry replacement reads; Switchgrass Grazer's two riders the same; Mischievous Lookout's cast-time change and
`PerpetuallyBecomeCreatureEffect` through `PerpetuallyBecomeCreatureEffectHandler.become`; Cogwork Progenitor's sought card keeps its
identity in hand; Gale and Craving of Yeenoghu are `PerpetuallyGrantAbilitiesEffect(sourceObjectCard(), StaticAbility.of(…))`, the
returned aura found as the entry's returned permanent, CR 400.7j; a granted `StaticBoostEffect` now boosts its own permanent once,
not twice), O41's battlefield half (the six cards on `PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(sourceObjectCard(), …)`,
a printed keyword counted as an instance already had, CR 113.2c), O44 (a face-down spell's power is 2, CR 702.37c, 708.2), O45
(Racketeer Boss and Pass the Torch lose the ability only while the spell or permanent is still that object; Monoist Gravliner's
stationing creature is the trigger's triggering permanent, CR 400.7), N15 (Karlach's "can't block" is a perpetual `StaticAbility`).
Dropped: O43 (fixed in run PO: `PerpetuallyBoostSourceEffect` folded into `PerpetuallyBoostCardEffect`, a layer-7c modifier, pinned by
`TomakulPhoenixTest`). Left: L8 (needs perpetual colour, set-mana-cost and supertype stores and every reader of a card's colour,
mana cost and supertypes outside the battlefield; Hydroponics Architect's subtype and trigger already have stores), O47 (the caster
choosing among several granted alternative costs needs a cast-request field naming the chosen one through `GameService`, the
websocket, the frontend and the AI; reachable: Aquatic Subtlety's evoke on a blue artifact creature duplicate Flames of Moradin conjured with its {R} cost), O41's hand half (N73). New lines N73 to
N76 (MC-2). `PerpetuallyGrantKeywordToSourceEffect` and `PerpetuallyGrantStaticEffectToSourceEffect` deleted with their handlers:
ledger rows added, ratchet 2,855 / 2,241 to 2,853 / 2,239.

### PL. Each player chooses, then all act

#### PL-1. Choices first, then one action

Lines: S2 (Disorienting Choice, Eumidian Wastewaker act at each player's answer), S5 (Ol Rin's Searing Light, Gilded Ambusher,
Dispersal, The Second Doctor, Kwain), S20 and O34 (Eumidian Wastewaker counts a land token, a land only on the battlefield, or a
land a replacement exiled).

Notes: First check what entry 16's "Each player chooses, then all act (blocked-player-loop)" cause still lacks. The piece built
here should serve those rows too: list them in the report.

Outcome: done 2026-11-27. S2 fixed: Eumidian Wastewaker's you-then-defending-player choices (mode, then the card or permanent) are
recorded first and the discards and the sacrifice happen together (its ruling, CR 101.4); Disorienting Choice was already fixed
(D13, pinned). S5 fixed: Gilded Ambusher and Dispersal (its ruling) now have every opponent choose before anything is exiled or
returned, Dispersal's discards chosen by all and made together; The Second Doctor and Kwain ask everyone before anyone draws
(CR 101.4, 121.2c); Ol Rin's was already fixed (D13). S20 dropped: already fixed in D19 (a land only on the battlefield, Ashaya,
pinned). O34 fixed: only land cards now in a graveyard count, so a discard Leyline of the Void exiles draws nothing (ruling). New
shared pieces: `ChoosePermanentsEffect.eachChoosesOne`, `EachPlayerMayEffect`, `PermanentHasGreatestManaValueAmongController
PermanentsPredicate`, `CreaturesCantAttackControllerUntilNextTurnEffect.duringTheirNextTurn`. Dispersal's, Kwain's and The Second
Doctor's effects deleted (records 2853 to 2851, handlers 2239 to 2238; ledger rows added). Owner question: Gilded Ambusher's
per-opponent or all-opponents damage total (entry 17). New line N84 (MC-2). No `CONVERSION_VERSION` change.

### MC. Single cards

#### MC-1

Lines: T7 and T18 (the opponent-owned processor head and Ulamog's Nullifier: piles, and random face-down picks), E16
(`CoinFlipService`'s Pokey d20 ignores dice advantage), O12 (Enduring Angel that can't transform), O13 (Fear of Sleep Paralysis'
lock vs other stun removals), O66 (Gix; full line in the queue file), O81 (Sword-Point Diplomacy's processing order, which its ruling
lets the caster choose).

Outcome: done 2026-11-27. T7 dropped (its processor-head half was no defect, D15; the Nullifier half is T18). T18 fixed: a
face-down pile is offered as up to two picks, each moving a random card of the pile. E16 fixed: Pokey's d20 counts Pixie Guide's extra
dice (the Pokey ruling); `D20RollService` counts them through `countPlayerControlledStaticEffects`, so a face-down Guide no longer adds
one. O12 fixed: a copy that can't transform still sets life to 3, then its controller loses (2021-09-24 ruling). O13 partly fixed: the
shared removals, moves and remove-all skip locked stun counters; the direct `setCounterCount` removals are left on the line. O66 fixed:
any creature hitting one of your opponents triggers, its controller pays and draws. O81 left: owner question (entry 17). N85 added.

#### MC-2

Split (orchestrator, 2026-11-27): MC-2 is run as seven sequential parts, after FC-4 and LS-3. Each part takes only its own IDs
below and writes its own "MC-2x:" paragraph under Outcome. N41 and N42 belong to LS-3; a part skips any line an earlier run's
Outcome already settled.

- MC-2a, the AI (`magical-vibes-ai`): N19, N20, N21, N22, N23.
- MC-2b, hidden information and colours: N33, N55, N56, N57, N60, N61, N62, N63, N85.
- MC-2c, multiplayer opponent readers and draws: N49, N50, N51, N65, N66, N67, N68, N69, N79.
- MC-2d, casting, costs and the stack: N16, N17, N25, N26, N38, N39, N59, N80, N87, N88, O25 (Caged Sun).
- MC-2e, zone moves and single cards: S3 and S21 (Ezuri's Predation), O5, O7, S8, O79's Behemoth part, N28, N36, N40, N54,
  N70, N84, N86, N89, N90.
- MC-2f, layers, perpetual changes and links: N64, N71, N73, N74, N75, N76, N81, N82, N83.
- MC-2g, lines the earlier parts added: N91, N92, N93, N94, N95, N96, N97, and any later N line no part lists.

Lines: O5 (Limitless Rekindling's pool), O7 (`ConjureCardToBattlefieldEffectHandler`: a conjured land gets no land-enter handling;
check that the handler still exists after run J), S8 (Mythweaver Poq's simultaneous duplicates: rulings first, else an owner
question), the Behemoth of Vault 0 part of O79 (a reflexive ability about an earlier target).

S3 and S21 (Ezuri's Predation, left by DM-2): build the "for each of those creatures, choose a different token" pairing prompt
(the same piece entry 16's `CreatedTokensFightDifferentOpponentCreaturesEffect` line needs), one step that counts, creates and
pairs from one list, and simultaneous fights.

New line N16 (seen in PY-1): Heroism's "prevent all combat damage that would be dealt by that creature" is registered with the
attacking creature's controller as the prevention's controller (`PreventCombatDamageFromAttackingCreaturesUnlessPaysHandler` passes
`ability.controllerId()`), not Heroism's controller (`ability.sourceControllerId()`, set since PY-1).

New line N17 (seen in PY-1): a `SacrificeMultiplePermanentsCost` ransom paid at once (Valgavoth, `counterUnlessSacrifices(n, ...)`)
still asks the pick when exactly that many permanents could be sacrificed; the one-permanent case is made unasked since PY-1 (the
CR 608.2d convention), the multi one would need the same death-replacement-question guard.

New line N19 (seen in AI-2): the AI picks a triggered ability's permanent target from the card's ETB and spell effects
(`AiDecisionEngine.answerEtbTargetPrompt` sends an attack trigger's `AttackTriggerTarget` to `chooseTarget(card)`) or with
`PermanentChoiceAiStrategy`'s "opponent's strongest creature first", never from the trigger's own effects, so Ballroom
Brawlers, Inspirit, Manifold Mouse, Ketria and Shaper Parasite aim their modal triggers by the wrong polarity.

New line N20 (seen in AI-2): the hard AI's MCTS is offered blocker declarations the engine rejects (`GameSimulator`'s
`BlockerDeclaration` actions always include no block, and single blocks of a menace attacker), so under a block requirement
(a menace attacker wearing Slayer's Cleaver) it can pick "no block" and fall back after the refusal; the candidates aren't
checked against `CombatBlockService`'s validation (CR 509.1c).

New line N21 (seen in AI-2): `SpellEvaluator.drawScore` gives "each player draws" no value whatever the player count, though
in a multiplayer game the AI's opponents draw several sets to its one.

New line N22 (seen in AI-2): the hard AI's damage board sweep (`DealDamageEffect.sweepsBoard()`,
`SpellEvaluator.evaluateBoardWipeDamage`) ignores the set's filter, so "damage to each creature without flying" is scored
over every creature on both battlefields.

New line N23 (seen in AI-2): `TargetPolarityClassifier`'s `DistributeCountersAmongTargetsEffect` rule reads only +1/+1 and
-1/-1 counters, not the other power/toughness kinds AI-2 gave the put-counter rule.

New line N25 (seen in DM-3): the "have it dealt to you instead" choice (`DamageSupport.queueCreatureDamageRedirectChoice`, the
`AllCreatureDamageRedirectChoice` rule) builds its prompt and redirected damage from the stack entry's source, not the event's
`explicitSource`, so a fought creature's damage accepted this way is dealt as the fight's source's (unverified).

New line N26 (seen in FC-3): a graveyard cast through a flashback grant (`SpellCastingService` graveyard path) refuses a mana,
discard or sacrifice escalate or entwine payment ("not supported from this zone"; Blessed Alliance after Past in Flames), though
CR 702.120a and 702.42a make it an additional cost paid with the alternative cost (read in the code, not tested).

New line N28 (seen in EB-2): `ReturnDyingCreatureToBattlefieldEffectHandler` (Nim Deathmantle, Scythe of the Wretched,
Oathkeeper, Meathook Massacre II) never asks `isCardBlockedFromEnteringFromZone`, so a Grafdigger's Cage doesn't stop its creature
return; unverified.

N31 (seen in EB-2): fixed by the orchestrator after EB-2 (the two Tergrid tests no longer answer a pick PY-1 made unasked).

New line N33 (seen in UI-1): a `GraveyardChoice` over a card pool that holds a hidden (face-down exiled) card is projected without cards, so the
client still guesses the pool as every graveyard's creature and artifact cards and can show the wrong cards or none; the fix is a
face-down placeholder view per hidden pool card (`CardViewFactory`'s face-down view), then the client's fallback can go.

New line N36 (seen in EB-3): handlers that move several permanents with their own loop of single removals and no leave batch or
simultaneous snapshot, so a later one is judged after an earlier one left (the O107 shape, CR 603.10a, 608.2h), among them
`ExileTargetCreaturesUntilSourceLeavesEffectHandler`, `ExileSourceAndCreaturesAndPlaneswalkersWithManaValueAtMostSourceCountersEffectHandler`,
`ExileTokensCreatedWithSourceEffectHandler`, `ReturnTargetPermanentsThenEffectHandler` and `FlickerEffectHandler` (17 handlers by a
grep); route each through `PermanentRemovalService.removeTogether`; unverified.

New line N38 (seen in PY-2): the cast-time mana snapshots keyed by card id (`GameData.spellCastTreasureManaSpent` and the other
`spellCast*` maps) are cleared only when the spell resolves, and `add*` merges, so a spell that leaves the stack unresolved
(countered into its owner's hand, Remand) and is cast again reads both casts' mana (Kalain, Coin of Mastery, converge); clear them
as the card leaves the stack or as a new cast begins; unverified.

New line N39 (seen in PY-2): `StackResolutionService.resolvePlaneswalkerSpell` and the battle path never call
`Permanent.setCast`, so a planeswalker or battle that entered from its cast spell reads as not cast (`isCast()`) to "if it was
cast" readers; unverified.

O25 (Caged Sun, left by PY-2, see its Outcome): a land's mana ability without {T} (Calciform Pools, Rain of Filth) raises no
"a land's ability causes you to add" event; needs that event beside `LandTappedForMana`, a trigger key, `TapTriggers` and
`PotentialManaService`'s estimate.

New line N40 (seen in TR-2): `PermanentRemovalService` refreshes a departing triggering permanent's last-known power and
toughness on the stack entries, trigger records and the parked entry, but not on `gameData.resolvingEntry`, so a triggering
permanent that leaves while its own ability resolves, after a change since the trigger, keeps its trigger-time power for
`TriggeringPermanentPower` (CR 608.2h); no card found that changes and then removes it mid-resolution; unverified.

New line N41 (seen in LS-2): Nissa's Encouragement (`SearchLibraryAndGraveyardForNamedCardsToHandEffectHandler`) shuffles
without recording a library search when every name is found in the graveyard, and with an empty library logs "Library is
shuffled" but neither records nor shuffles, though "search your library and graveyard" searches the library (CR 701.23a).

New line N42 (seen in LS-2): a card Opposition Agent's controller takes from a search (`handleOppositionAgentChoice`, before
`recordFoundCard`) isn't in the search's SEARCH outcome, so a later step about "the card found" reads nothing; unverified
whether a card exiled instead counts as found.

New line N49 (seen in MP-2): Sheltering Ancient's cumulative upkeep (`PutCounterOnOpponentCreatureCost`:
`ResolutionCostPaymentService.opponentCreaturesForCounter`, `MultiPermanentChoiceHandlerService.handleOpponentCreatureCounterPlacement`)
offers only `getOpponentId`'s creatures; "a creature an opponent controls" is any opponent's, chosen per age counter (CR 702.24a).

New line N50 (seen in MP-2): a noncreature permanent with `ChooseOpponentOnEnterEffect` put onto the battlefield by an effect,
not by its resolving spell, may still get no opponent choice with three or more players (MP-2 added it to
`StackResolutionService.processResolvedPermanentEtb`, the spell path); unverified.

New line N51 (seen in LG-1): `ClashSupport`'s outcome line says "No one won the clash." also when the other player's card had
the higher mana value, and `performClash` still reads the opponent as the first other seat in turn order (multiplayer).

New line N54 (seen in TK-2): `CreateTokenAttachedToTargetEffectHandler` records its CREATE_TOKEN step as it returns, so a
creation that stops for the replacement order (its tokens made and attached after the answer) records none, and a "when you do"
reader of it (Curse of the Werefox) sees no token.

New line N55 (seen in FD-1): `AnyColorManaChoiceSupport.imprintedCardColors` / `exiledCardColors` (the IMPRINTED_CARD_COLORS
and EXILED_CARD_COLORS mana restrictions) read an exiled card's printed colours, not `getEffectiveCardColors`, so Painter's
Servant's colour is missed (CR 613.1e); the class is static, its eight callers would pass the query service.

New line N56 (seen in FD-1): `CastingPermissionService.colorsWhenCast` (Mana Maze) takes the spell's printed colours when a
colour-change effect later applied to it, dropping a colour Painter's Servant or Celestial Dawn gave it as it was cast
(CR 613.1e). Unverified.

New line N57 (seen in FD-1): `PermanentRemovalService` records a simultaneously dying permanent's last-known colours from its
snapshot's card (`removalSnapshot.getCard().getColors()`), its printed colours, not the colours it had as it died (CR 608.2h).
Unverified.

New line N59 (seen in PY-3): a resolution-time "you may discard a card. If you do, ..." built as a discard effect (`MayEffect`
over `DiscardEffect`, `DiscardFollowUp.thenEffect`: Pack Guardian and the like) rather than through `ResolutionCostPaymentService`
is a cost too (CR 118.12), yet still offers Library of Leng's replacement; set `GameData.discardPaidAsCost` there. Unverified.

New line N60 (seen in FD-2): a masked creature (Illusionary Mask) dealt damage by a wither or infect source isn't turned face up:
`DamageSupport`'s counter-damage branch and `CombatDamageService`'s infect branch put -1/-1 counters without
`Permanent.addMarkedDamage`, the only place the flip happens. Sure of the code.

New line N61 (seen in FD-2): a masked creature that can't be turned face up is face up in the domain from the tap or damage until
the next state-based-action pass puts it back face down, so its face-up card's own "becomes tapped" or "is dealt damage"
abilities can trigger in that window (only Karlov Watchdog's case; Unable to Scream removes them). Sure of the code, low.

New line N62 (seen in FD-2): a face-down permanent's view carries its card's real id (`PermanentViewFactory.createFaceDownCardView`),
the same id the card had in a reveal or a public zone, so an opponent can tell which card it is (CR 708.5). Sure of the code.

New line N63 (seen in FD-2): hideaway's look belongs to the controller of the permanent that exiled the card (CR 702.75a), but
`FaceDownVisibility.exileViewers` gives it to the exiler and `CreatureControlService` adds viewers on a control change only for
Bane Alley Broker's and `ExileTopCardsToSourceEffect`'s exiles, so a stolen hideaway permanent's new controller can't look.
Sure of the code.

New line N64 (seen in LY-1): a STATIC `GrantEffectEffect` over a set whose Oracle text states the source's rule, not a quoted
ability or keyword (Wall Crawl's "Spiders you control ... can't be blocked by creatures with defender"; check the
`CantBeBlockedByCreaturesMatchingPredicateEffect`, `AssignCombatDamageAsThoughUnblockedEffect` and `CantLoseGameEffect` grants
among the 74 card files), is removed when the affected creature loses all abilities (CR 613.1f); each is a STATIC
`GrantNonAbilityEffectEffect` (Zilortha, Garland). Sure of Wall Crawl's code and text.

New line N65 (seen in DR-1): an Alms Collector draw instruction that starts while another draw choice is open
(`DrawService.resolveDrawCards`' `drawChoicePending` branch) queues the first collector's controller by APNAP order instead of
letting the drawer choose between collectors of different opponents (CR 616.1, Alms Collector's ruling). Sure of the code, rare.

New line N66 (seen in DR-1): Words of Worship's and Words of Wilding's pending "next draw" replacements are keyed by their
source permanent (`findBattlefieldPermanentNamed`), so once that source has left the battlefield the drawer is no longer asked to
order them against another Words replacement (CR 616.1); they should take fixed ids like Words of Wind and Words of Waste.
Sure of the code.

New line N67 (seen in DR-1): the draw a Notion Thief gives its controller is performed with `performDrawCard` directly, so the
new drawer's own draw replacements (Thought Reflection, Abundance, dredge) never see it, though the modified event is a draw
(CR 614.6, 616.1f). Sure of the code.

New line N68 (seen in CB-1): Sphinx's Tutelage's "target opponent mills two cards" takes the opponent as `getOpponentId`
(`MillOpponentRepeatOnSharedColorEffectHandler`) instead of a target, so with two opponents its controller can't choose and a
hexproof opponent is milled. Sure of the code.

New line N69 (seen in CB-1): `ConditionEvaluationService`'s `ControllerControlsMoreLandsThanOpponent` and
`ControlsMoreCreaturesThanOpponent` compare with `getOpponentId` only, not with each opponent. Unverified against the cards' Oracle
text.

New line N70 (seen in CB-1): `ReturnCardExiledWithSourceToBattlefieldEffectHandler` skips the attack-target choice of a creature it
returns attacking while another prompt is open (an entry prompt), so with two or more possible targets it stays attacking nothing
(CR 508.4). Sure of the code, rare.

New line N71 (seen in LY-2): `ReturnOpponentCreaturesFromGraveyardAsFoodEffectHandler` (Supper for Spiders) still makes each
returned card a Food by swapping in a runtime copy (`Permanent.becomeCreatureBaseCard`), the shape L15 removed from
`BecomeCreatureEffect`, so a later copy effect on the Food drops its Food types (CR 613.1a, 613.1d); unverified.

N72 (seen in LY-3): fixed by the orchestrator after LY-3. Not a Ward of Piety defect: LS-1's same-name search shows the searched zones
when nothing matches, and `WardOfPietyTest` and `ArcheryTrainingTest` cast Scour as a helper without answering that prompt; both
now answer it.

New line N73 (seen in PP-1): an ability of a card in a hand records no hand stay, so `SubjectResolutionService.sourceObjectCard`
looks in the hand, exile and graveyard; Heir to Dragonfire's card that went from the hand to a graveyard before its hand ability
resolved still gains its perpetual changes (O41's rest, CR 400.7). Sure of the code.

New line N74 (seen in PP-1): Switchgrass Grazer's attack trigger has `withInterveningIf(new SourceIsSaddled())`, but its Oracle text
deals the 1 damage on every attack and makes only the perpetual rider depend on "is saddled" (a plain "if", not one right after the
trigger condition, CR 603.4); `SwitchgrassGrazerTest.unsaddledAttackDoesNotTrigger` asserts the wrong behaviour. Sure.

New line N75 (seen in PP-1): Mischievous Lookout is wired with an entry-trigger grant (`GrantTriggeredAbilityToCastSpellEffect` of
`PerpetuallyBecomeCreatureEffect`) that `SpellCastingService` special-cases and never adds, making the change as the spell is cast,
as the Oracle text says; the card should name the cast-time change directly, and `PerpetuallyBecomeCreatureEffect` then has no user.

New line N76 (seen in PP-1): `PerpetuallyGrantCardCharacteristicsEffect` without `cards` grants to the source's card by id after the
source permanent left the battlefield (Second Little Pig bounced in response still becomes a Boar Spirit; Heir to Dragonfire), not
only while it is still that object (CR 400.7); `.to(Subjects.sourceObjectCard())` is the fix. Unverified by a test.

New line N79 (seen in CP-1): the card-less hand readers (`CastingPermissionService.isSpellCastingFromHandRestricted`,
`isLandPlayFromHandRestricted`) and Drannith Magistrate's `PlayersCantCastSpellsFromZonesEffect(nonHandZones)` can't tell another
player's hand, so a spell cast from it (Sen Triplets) is stopped by Experimental Frenzy and Memory Vessel ("your hand") and not by
Avatar's Wrath or Drannith ("anywhere other than their hands"); the zone owner must reach those readers. Unverified.

New line N80 (seen in CP-1): with Jaya Ballard's emblem, a card whose printed flashback cost can be paid is always cast with
flashback: the graveyard request can't choose the emblem's cast for its mana cost (CR 601.2b, 118.9a). Needs a request field and
the client.

New line N81 (seen in LY-4): text changes (CR 612.2) reach a battlefield trigger's effects but not its trigger condition or
intervening "if" (Sea Serpent's "when you control no Islands", Noggle Hedge-Mage's "if you control two or more Islands"), and not
the effects of state-triggered abilities (`StateTriggerService`) or activation-watching ones (`SpellTriggers.activated`), which list
`TriggerIndex.permanentAbilities` unchanged. Of the code, unverified by a test.

New line N82 (seen in LY-5): Idris's borrowed triggered abilities are granted verbatim (`GrantTriggeredAbilityEffect`): a borrowed
imprint trigger (Mimic Vat's) imprints Idris, changing its +X/+X, and a borrowed activated and triggered pair isn't linked to each
other (CR 607.5). Of the code, unverified by a test.

New line N83 (seen in LY-5): an exile that records a constant link (`ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect.
ABILITY_LINK`, `ExileTopCardOfOwnLibraryEffectHandler`'s) records it from a borrowed copy too, so Patchwork Crawler borrowing
another Patchwork Crawler's ability counts what that ability exiles as its own (CR 607.2a); `linkGainedEffect` can't rewrite it.
Of the code.

New line N84 (seen in PL-1): Eumidian Wastewaker makes its chosen discards and then the chosen sacrifice as a step departure, so a
CR 616.1 death replacement question about a sacrificed permanent is asked after the discards are made, not before the one
simultaneous event (`EumidianWastewakerEffectHandler.actTogether`; Torment of Hailfire's deferred form asks first and discards
after). Of the code, unverified by a test.

New line N85 (seen in MC-1): Ulamog's Despoiler's as-enters choice (`AsEntersInteractionService`,
`AsEntersOpponentExileToGraveyardEffect`) offers every opponent-owned exiled card by id through `beginMultiGraveyardChoice`, face-down
ones too: a face-down card should be a pick of its pile taking a random card of it (2015-08-25 ruling, as MC-1 did for Ulamog's
Nullifier with `sameFaceDownPile`), and the prompt may show the face-down cards' names. Of the code, unverified by a test.

New line N86 (seen in FT-1): a creature an effect makes block an attacker that is already blocked (Balduvian Warlord,
`SwapBlockingAssignmentsBetweenTwoCreaturesEffect`) triggers no "becomes blocked by a creature" ability (`EACH_BLOCKER`):
`CombatBlockService.applyBlockFromEffect` sends no blocked attacker then, and `BlockTriggers`' EFFECT branch calls every
becomes-blocked reader only for a newly blocked one, but CR 509.3d says it triggers if the blocker wasn't already blocking that
attacker (Sawtooth Ogre, Auras' "enchanted creature becomes blocked by a creature", No Quarter, the Ring's level 3). Of the
code, unverified by a test.

New line N87 (seen in FC-4): cascade casts a modal double-faced card's back face whatever its mana value
(`CascadeEffectHandler` sets no mana value limit on its free cast), though CR 702.85a allows the cast only if the resulting
spell's mana value is less than the cascading spell's; sure of the code for the back face, unverified for split halves.

New line N88 (seen in FC-4): Kefka, Dancing Mad records each exiled card's mana value as it is exiled
(`ExileRandomCardFromEachOpponentGraveyardMayCastFreeEffectHandler`'s `PendingFreeCastLifeLoss`), so a card cast as its Adventure
or back face makes its owner lose the card's mana value, not the spell's ("loses life equal to its mana value"); sure of the code.

New line N89 (seen in LS-3): `SearchZonesForCardNamedToBattlefieldEffect`'s "graveyard, hand, and/or library" searches (Gate to the
Afterlife; Arachnus Spinner; Mishra, Artificer Prodigy; Kassandra, Eagle Bearer; Say Its Name; Shaun & Rebecca, Agents; Agency
Outfitter) offer a zone only when it holds a match, so the zone choice reveals the library and the library can't be searched to
find nothing; they need `AndOrSearchZonesChoice` (CR 701.23a, the Dark Supplicant rulings); sure of the code.

New line N90 (seen in LS-3): Verdant Crescendo searches its library twice before its one "then shuffle" (`SearchLibraryEffect` then
`SearchLibraryAndGraveyardForCardsToHandEffect`), which is one search (CR 701.23h), but records two searches and shuffles twice;
sure of the code, unverified by a test.

New line N91 (seen in MC-2a): `AiDecisionEngine.sendBlockerDeclaration` falls back only when a non-empty declaration is
refused, so an empty one the engine refuses (a block requirement `enforceBlockRequirements` doesn't model) leaves the AI's
blocker declaration unanswered; sure of the code, unverified by a test.

New line N92 (seen in MC-2b): a face-down spell on the stack is still shown and targeted by its card's id
(`StackEntryViewFactory.createFaceDownSpell` takes `entry.getTargetableId()`, which is the card id for a spell, and its cast
cue's `Source.of(StackEntry)` too), so an opponent who saw that id in a reveal or a public zone knows what was cast face down
(CR 708.5); MC-2b gave face-down permanents their permanent's id, the spell needs an opaque targetable id that targeting and
the client both use. Sure of the code.

New line N93 (seen in MC-2b): a masked creature (Illusionary Mask) that deals noncombat damage (a fight, a bite) isn't turned
face up first and deals it as the face-down 2/2: only `CombatDamageService`'s combatant pass flips a masked creature that would
deal damage, `DamageSupport` flips only the one dealt damage. Of the code, unverified by a test.

New line N94 (seen in MC-2c): a draw instruction that waited behind a draw choice inside a modified event (the second of Alms
Collector's two draws, queued while the first's prompt is open) is resumed with `GameData.drawEventDepth` back at 0, so its
draw counts as unreplaced, "drawn by the instruction" for the E4/E6 readers (Pact Weapon, Jace, Mirror Mage); of the code,
unverified by a test.

New line N95 (seen in MC-2c): the Notion Thieves already applied to a draw (`GameData.extraDrawRedirectsAppliedToCurrentDraw`)
are kept only while the new drawer's replacement chain runs synchronously; if that chain pauses (Abundance's may, a dredge
choice, Blood Scrivener's sacrifice question) its resumption has forgotten them, so an already applied Thief can redirect the
same draw again (CR 614.5). Of the code, rare.

New line N96 (seen in MC-2d): a printed flashback cost with no mana and no tap part (Dread Return's "Flashback—Sacrifice three
creatures", a life-only flashback) pays no cost increase: `SpellCastingService.payFlashbackOrGraveyardCastCost`'s printed
branch pays `additionalCost` (Thalia, Guardian of Thraben's tax) only beside a mana or tap cost (CR 601.2f). Of the code,
unverified by a test.

New line N97 (seen in MC-2e, N89's rest): Agency Outfitter's "you may search your graveyard, hand and/or library for a card named
Magnifying Glass and/or a card named Thinking Cap" (`SearchZonesForCardNamedToBattlefieldEffect.resolveMultipleNames`) takes a
graveyard or hand match unasked and searches the library for every name still missing, so its controller can't leave the library
unsearched (no shuffle) or decline a hand match; it needs the `AndOrSearchZonesChoice` with a two-name pick (CR 701.23a, 701.23b);
sure of the code.

Outcome:

MC-2a: done 2026-11-28. Fixed: N19, N20, N21, N22, N23. N19: the AI's single target of a triggered ability
(`AttackTriggerTarget`) is judged by the ability's own effects (`AiTargetSelector.chooseTriggeredAbilityTarget`, CR 603.3d):
when they aim the other way than the card's spell and entry abilities, a harmful ability takes the most threatening opposing
permanent, a beneficial one the AI's most valuable, and with none on that side the other side's least valuable; otherwise the
card's judgement as before (Spider-Man, Web-Spinner aimed its own creature; Shaper Parasite, whose mode is chosen on
resolution per its 2007-02-01 ruling, is now aimed at an opponent). Of the line's cards only Shaper Parasite can target outside
its controller's board. N20: `GameSimulator` offers only blocker declarations the new
`CombatBlockService.obeysRestrictionsAndRequirements` accepts (CR 509.1b, 509.1c; menace is 702.111b), and with none left,
or for the auto-resolved step, the greedy blocks if legal, else the exhaustive search's. N21: "each player draws" is the AI's
draw less one per opponent (0 in two-player games). N22: a damage sweep's set filter (Tremor's "without flying") picks the
scored creatures on both sides, and the survival bonus counts what survives outside the set. N23: the distribute-counters
rule reads every power/toughness counter kind. No effect class added or deleted, so no ledger or ratchet change.

MC-2b: done 2026-11-28. Fixed: N33, N55, N56, N60, N61, N62 (the permanent half), N63, N85; dropped: N57. N55: Chrome Mox's
and Pit of Offerings' colour choice reads the exiled card through `getEffectiveCardColors` (Painter's Servant, CR 613.1e);
`AnyColorManaChoiceSupport`'s nine overloads are now the three that are called, each taking the query service. N56: the cast
event (`SpellEvents.cast`) records the colours a spell had as it was cast (`GameData.recordSpellColorsWhenCast`, colourless
when cast face down) and Mana Maze reads those (its 2004-10-04 ruling: the colour when announcement started), so a colour
Painter's Servant gave the spell survives Blind Seer's change. N57 dropped: the simultaneous-death snapshot's card is built by
`snapshotEffectivePermanentCard`, which already holds the effective colours (pinned: Teysa, Orzhov Scion counts a white creature
Painter's Servant made black when both die to Wrath of God). N60: wither and infect damage turns a masked creature face up
before its -1/-1 counters (`Permanent.turnFaceUpAsDealtDamage`, CR 120.3d) in `DamageSupport` and both combat branches. N61: a
masked creature that can't be turned face up (Karlov Watchdog) is put back face down before the batch's tap or damage events
are matched (`RulesEventPipeline.keepPreventedAutomaticTurnFaceUpsFaceDown`), so its face-up card's own triggers don't fire
(CR 101.2). N62: a face-down permanent's view, its abilities' source view and its cues carry the permanent's id, not the card's
(CR 708.5); the face-down spell's stack id is left as N92. N63: on a control change the new and old controllers may look at a
hideaway card (CR 702.75a, Howltooth Hollow's 2022-04-29 ruling; `ImprintFromTopCardsEffect.hideaway()`,
`ExileOneFromTopCardsFaceDownWithSourceEffect.hideaway()`, both the random-order form; Clone Shell's and Kayla's Music Box's
rulings keep the look with the exiler). N85: Ulamog's Despoiler offers a face-down pile as up to two picks that move random
cards of it, as Ulamog's Nullifier does (2015-08-25 ruling; `PutTwoOpponentOwnedExiledCardsIntoGraveyardEffectHandler.
twoCardOffer`, `withFaceDownPicksAtRandom` shared); its prompt already redacted the names. N33: a `GraveyardChoice` pool is
always sent, a card exiled face down as the "Face-down card" placeholder, and the client's guess from the graveyards is gone
(`game-choice.service.ts`, a pool card outside the graveyards is labelled Exile; spec added). New lines N92, N93. No effect class
added or deleted, so no ledger or ratchet change; no `CONVERSION_VERSION` change.

MC-2c: done 2026-11-28. Fixed, each with a test that failed first: N49, N51, N65, N66, N67, N68, N69, N79; dropped: N50. N68:
Sphinx's Tutelage's "target opponent" is a target (`MillOpponentRepeatOnSharedColorEffect` declares a player target, the card
an opponent filter), so with two opponents its controller chooses and a hexproof opponent can't be chosen (CR 603.3d). N69:
Monstrous Hound's, Mogg Toady's and Goblin Goon's comparison is with the defending player of each possible attack and, for a
block, with the attacking player (CR 508.5, 802.2a, 506.2; their Oracle text). N49: Sheltering Ancient's counters can go on any
opponent's creatures, chosen per age counter (its 2006-07-15 ruling, CR 702.24a; one finder,
`PermanentCounterSupport.opponentCreaturesThatCanReceiveCounter`). N51: the clash log names the opponent when the opponent won
(CR 701.30d), and the first-seat `performClash(gameData, player)` overload, used only by tests, is gone. N66: Words of Worship's
and Wilding's replacements take fixed choice ids like Wind and Waste, so the drawer still orders them after their source left
(CR 616.1). N67: the draw a Notion Thief gives its controller goes through that player's own draw replacements, the extra-draw
ones not yet applied included (CR 614.5, 616.1f; `GameData.extraDrawRedirectsAppliedToCurrentDraw`). N65: a draw instruction
that starts while a draw choice is open waits whole (`PendingCardDraw`, now the element of `GameData.pendingCardDraws`), so its
Quantum Riddler and Alms Collector replacements apply as it is performed and its drawer chooses between collectors of different
opponents (CR 616.1, Alms Collector's ruling). N79: the hand readers know when the hand is another player's (Sen Triplets'
foreign-hand play): Experimental Frenzy's "your hand" doesn't stop it, and Drannith Magistrate is now "anywhere other than their
hands" (`fromAnywhereBut(HAND).ofTheirOwn()`, like Avatar's Wrath), which does; the one-card
`PlayersCantCastSpellsFromZonesEffect(zones, boolean)` constructor is gone. N50 dropped: a noncreature permanent with
`ChooseOpponentOnEnterEffect` put onto the battlefield by an effect already asks (the entry batch's as-enters pass); pinned with
three-player Black Vise tests for Open the Vaults and Tinker. New lines N94, N95. No effect class added or deleted, so no ledger
or ratchet change; no `CONVERSION_VERSION` change.

MC-2d: done 2026-11-28. Fixed, each with a test that failed first: N16, N17, N26, N38, N39, N59, N87, N88, O25; dropped: N25;
left: N80. N16: Heroism's prevention is controlled by Heroism's controller (`ability.sourceControllerId()`); no reader of a
by-self prevention reads its controller yet, so the pin reads the floating effect. N17: a resolution-time
`SacrificeMultiplePermanentsCost` with exactly that many candidates, none with a death replacement question, is sacrificed together
unasked (CR 608.2d, 603.10a; Valgavoth, Hecatomb). N26: a graveyard cast pays a mana, sacrifice or discard escalate or entwine
(CR 702.120a, 702.42a, 601.2f): the mana goes into every graveyard mana branch (`payFlashbackOrGraveyardCastCost`'s
`escalateMana`), the sacrifices and discards are validated before anything is paid, asked first as cost sacrifices and paid after
the mana (Kaya's Guile's pin of the refusal rewritten; Solar Tide under Past in Flames). N38: `GameData.forgetEarlierCastSnapshots`
clears every cast-time snapshot of a card as each cast path (hand, graveyard, exile, library top) begins, not while a spell of that
card is on the stack or resolving (CR 400.7; Kalain after Remand). N39: planeswalker and battle spells enter through
`createEnteringPermanent`, so they record the cast, its zone, controller and mana (and entering counters, grants, a copy's token
status). N59: `DiscardEffectHandler` marks a discard a later unfiltered `HappenedThisWay.discarded()` (or its `NotCondition`)
reads as paid as a cost (CR 118.12 covers "does, doesn't, or can't", so Brain Pry's and Urgoros's mandatory forms too; Library of
Leng's ruling); Pack Guardian under Leng. N87: keyword cascade casts only a face whose mana value is less (CR 702.85a,
`mayCastManaValueAtMost`), and the library free cast now judges each modal double-faced face by its own mana value (CR 712.8c;
`LibraryChoiceHandlerService.castableFaces`, `ExileFreeCastQueueSupport.offerFaces` for an exiled hit);
Jodah's own trigger has no such clause (its 2022-09-09 ruling, either face). N88: Kefka's life loss reads the cast spell's mana
value from its stack entry (`StackEntry.getSpellManaValue`, matched by the physical card: Tibalt, 7). O25: a land's mana ability
without {T} emits `TapEvent.LandManaAbilityAddedMana` (direct and parked activations, `PendingManaActivation.withoutTap`); the new
`TapTrigger.TapEvent.ABILITY_ADDS_MANA` / `Triggers.landAbilityCausesYouToAddMana()` is matched by `TapTriggers` for it and for every
land tapped for mana; Caged Sun uses it (Rain of Filth, Calciform Pools; CR 106.12, 605.1a, 605.1b), Manabarbs still sees only taps,
and Moonsilver Key's triggered-mana-ability reader reads the new key. `PotentialManaService` models no Caged Sun bonus for any land,
so there was no estimate to extend. N25 dropped: Blood of the Martyr with Prey Upon already deals the fighter's damage as its own,
taken (lifelink) or declined (deathtouch and lifelink); pinned. N80 left, too big for this run: the choice of Jaya Ballard's
emblem over a payable printed flashback needs a request field threaded through the ~14 `playFlashbackSpell` overloads of
`GameService` and `SpellCastingService`, `GameData.GraveyardCastReplay`, `PlayCardRequestDispatchService` and the client. New line
N96. No effect class added or deleted, so no ledger or ratchet change; no `CONVERSION_VERSION` change.

MC-2e: done 2026-11-28. Fixed, each with a test that failed first: S3, O79 (Behemoth of Vault 0), N28, N40, N54, N70, N84,
N86, N89 (Gate to the Afterlife, Say Its Name, Mishra; Agency Outfitter's two names are N97), N90; dropped: S21, O5, O7, N36;
left: S8 (owner question, entry 17). S3: Ezuri's Predation's caster pairs its tokens with the opposing creatures and every fight
happens at once (its rulings; CR 701.14a): the new shared `EachFightsADifferentOneEffect(fighters, opponents)` asks, for each
creature of the smaller side, which of the other side's it fights (`PermanentChoiceContext.FightPairing`, unasked when the
candidates left are alike), the larger side's extras fight nothing (the Doubling Season ruling), and `FightSupport.fightTogether`
reads every power before dealing the damage as one event (`DamageSupport.dealAtOnce`); `CreatedTokensFightDifferentOpponent
CreaturesEffect` and its handler went (entry 16's line settled). O79: Behemoth is `UnlessPaysEffect.youMayPay(new PayEnergyCost(
new TargetManaValue()), QueueReflexiveAbilityEffect.aboutDeclaredTarget(new DestroyTargetPermanentEffect(Subjects.triggering()),
spec))`: a payer with too little energy isn't asked (CR 118.3) and the reflexive ability has no target, "that permanent" being the
dies trigger's target (its rulings); the new `aboutDeclaredTarget` makes the carrying ability declare the target, its record
non-targeting, and `Card.bindEffectToTargetGroup` no longer binds its inner effect; `PayEnergyThenDestroyTargetPermanentEffect`
and its handler went. N28: `ReturnDyingCreatureToBattlefieldEffectHandler` asks `isCardBlockedFromEnteringFromZone` (Nim
Deathmantle under Grafdigger's Cage). N40: `PermanentRemovalService` refreshes `gameData.resolvingEntry`'s last-known values of a
triggering permanent that leaves while its ability resolves (CR 608.2h; no card does it, pinned in `PermanentRemovalServiceTest`).
N54: a token-attached creation that stops for the replacement order records its CREATE_TOKEN step from the inserted
`AttachCreatedTokensToHostsEffect`, so Curse of the Werefox still fights under Anointed Procession and Tippy-Toe (the Role
creations attached to controlled creatures now record the step too). N70: a creature returned attacking while an entry prompt is
open gets its attack target chosen in a step spliced after the effect (`ChooseAttackTargetsForCreatedTokensEffect
.forEnteredAttacking`; CR 508.4; The Grim Captain returning a Clone with two opponents). N84: Eumidian Wastewaker asks the chosen
sacrifices' CR 616.1 death replacements before any card is discarded (`AsksDeathReplacementsFirst`, as Torment of Hailfire).
N86: a creature an effect makes block an already blocked attacker triggers its "becomes blocked by a creature" abilities
(`BlockTriggers`' EFFECT branch, CR 509.3d; Balduvian Warlord with Infiltration Lens); "becomes blocked" still needs a newly
blocked attacker (CR 509.3c). N89: the one-name "graveyard, hand, and/or library" searches are `SearchLibraryAndOrGraveyard
ForCardToBattlefieldEffect.inZones(name, GRAVEYARD, HAND, LIBRARY)`, which asks whether the library is searched first (CR 701.23a);
its handler binds `CardSharesNameWithTriggeringSpellPredicate` (Mishra), and `SearchZonesForCardNamedToBattlefieldEffect
.namedAsTriggeringSpell` went; Kassandra and Shaun & Rebecca say "and" and Arachnus Spinner already asks graveyard, library or
both, so they stay. N90: Verdant Crescendo's land search neither shuffles nor counts as a search of its own (CR 701.23h), so Ob
Nixilis, Unshackled triggers once. S21 dropped: between the count and the fights nothing can change which creatures the
opponents control (no player acts, no state-based actions, its ruling), so reading them at the fight is reading those creatures.
O5 dropped: fixed in defect run D22 (the 59 ECL instants and sorceries, tested). O7 dropped: the handler is gone and a conjured
land enters with its land-enter handling (pinned: Mythweaver Poq's duplicate Jwar Isle Refuge enters tapped and gains life).
N36 dropped: an effect's removals are already one rules-event batch (EffectResolutionService, CR 603.2c), so "one or more" and
look-back readers see one event even when the watcher leaves first (pinned: Dour Port-Mage under Ghostway and Paradoxical
Outcome); no card was found whose leave reader sees a characteristic an earlier member of the same removal gave a later one.
Tests: 591 XML files, 7,949 tests, 0 failures (the card classes of every changed effect and path and their helper users, 8
application classes, the architecture tests, the AI module). New line N97 (MC-2g). Ratchet 2850 / 2237 to 2849 / 2236, five ledger rows; no `CONVERSION_VERSION` change.

MC-2f: done 2026-11-28. Fixed, each with a test that failed first: N64, N71, N73, N74, N76, N81 (step, attack, block and state
triggers), N83 (Patchwork Crawler); dropped: N75; left: N82. N64: a source's unquoted rule over a set is a STATIC
`GrantNonAbilityEffectEffect`, which now takes `GrantEffectEffect`'s optional filter (text-changeable), and is reached inside a
`ConditionalEffect` too (`StaticEffectSupport`'s self path; `GameQueryService`'s legacy assembly merges the accumulator's
non-ability effects whatever the permanent lost, CR 613.1f): a sweep of the 113 `GrantEffectEffect` card files moved 25 cards
(Wall Crawl, Siege Behemoth, Ruxa, Zilortha, Apex of Ikoria, Graaz, Frost Fair Lure Fish, Detective of the Month, Herald of
Secret Streams, Serpent of Yawning Depths, Infiltrator's Magemark, Midnight Pathlighter, Shifting Sliver, Sonorous Howlbonder,
Tanglewalker, Dense Foliage, Spellbane Centaur, Melira, Guardian Beast, five Archetypes, Case of the Market Melee); quoted
abilities and keywords (Proud Wildbonder, Cloudsteel Kirin, Hish's daunt, the Questing Role) stay grants; Melira's reader
special case went. Ovinize on the affected creature failed first for Wall Crawl, Herald, Pathlighter and Detective; Melira's
passed (its reader special case). N71: Supper for Spiders is `PutCardsOntoBattlefieldEffect(cardsInGraveyards(eachOpponent(),
creature put there from the battlefield this turn)).underControlOf(you()).enteringWith(SetCardTypesEffect, GrantSubtypeEffect(FOOD,
overriding), GrantActivatedAbilityEffect)` like Vraska, the Silencer (its rulings; CR 613.1a, 613.1d, 707.2): a Food made a copy
of Ornithopter by Masterful Replication stays a noncreature Food artifact; its handler, effect and `Permanent`'s
`becomeCreatureBaseCard`/`ResultCard` went. N74: Switchgrass Grazer deals its 1 damage on every attack, only the perpetual rider
asks "is saddled" (a plain "if", CR 603.4): `DealDamageEffect.toAnyTarget(1)` + `ConditionalEffect(SourceIsSaddled,
PerpetuallyGrantAbilitiesEffect(cardsOf(thisWay(DEAL_DAMAGE, creature)), ...))`; the bespoke effect and handler went, the test that
asserted no trigger was rewritten. N76: `PerpetuallyGrantCardCharacteristicsEffect` without `cards` grants through
`sourceObjectCard` (a Second Little Pig bounced in response doesn't become a Spirit, CR 400.7). N73: a stays-in-hand ability records
its hand stay (`StackEntry.sourceHandEntryVersion`), read by `sourceObjectCard` (Heir to Dragonfire discarded, or discarded and
returned, before its ability resolves gains nothing). N81: `TextChangeTransformer.transformTriggeredAbility` rewrites a triggered
ability's effects, intervening "if" and event condition (new `ControlsPermanentCount` and `ActivePlayerControlsPermanent` cases)
and a state trigger's permanent filters, and `StateTriggerService` lists `textChangedPermanentAbilities` (Magical Hack's
Island-to-Swamp on Sea Serpent sacrifices it; Sleight of Mind's black-to-white on Urborg Stalker damages its controller; CR 612.1,
the line's 612.2 is about which words change). Its activation half dropped: no implemented activation watcher has a word the
visitor rewrites (their token colours are resolution-time parameters); other `Condition` types stay in LAYER_SYSTEM.md's known
gaps. N83: `ExileTargetCreatureCardFromGraveyardPutCounterOnSourceEffect` carries its link (`withAbilityLink`) and a borrowed copy
records the borrower's gained link (`linkGainedEffect`, CR 607.2a): a Patchwork Crawler with another Crawler's ability no longer
gains Prodigal Sorcerer's ability from the card that ability exiled. The `ExileTopCardOfOwnLibraryEffectHandler` half dropped:
nothing reads that constant link. N75 dropped: the cast-time change is right and pinned (on the stack, kept when countered,
`MischievousLookoutTest`); the entry-trigger-shaped wiring in `SpellCastingService` is a cleanup, not a rules defect. N82 left
(too big for this run), confirmed by a probe test: Idris with Mimic Vat imprinted, a creature dies, the borrowed trigger exiles it
and "returns each other card exiled with" the source, Idris's own imprinted Mimic Vat included (Idris drops to 3/3 and loses the
Vat's abilities). The fix needs a borrowed triggered ability linked like the activated ones: `linkGainedEffect` recursing through
`MayEffect`/`SequenceEffect`/`ConditionalEffect`, `ExileGraveyardCardsEffect` recording a gained link, `exiledWithSource()` of the
borrowed ability rewritten to `exiledWithSourceBy(link)`, and `CreateTokenCopyOfImprintedCardEffect` reading that link so the
borrowed pair stays linked (CR 607.5). Tests: 538 XML files, 6,713 tests, 1 failure (the N82 probe, removed); after it the architecture tests, the AI module and the touched classes: 138 files, 1,842 tests, 0 failures.
Ratchet 2849 / 2236 to 2847 / 2234, two ledger rows; no `CONVERSION_VERSION` change.

MC-2g: done 2026-11-28. Fixed, each with a test that failed first: N82, N91, N92, N93, N94, N95, N96, N97. N91: a blocker
declaration the engine refuses, an empty one too, falls back to one the engine's requirement search accepts
(`CombatBlockService.requirementObeyingDeclaration`, through `GameService`/`AiGameActions.requirementObeyingBlockers`; CR
509.1c): the AI no longer leaves a Canopy Stalker attack unanswered. N92: a face-down spell's `getTargetableId()` is an id of its
own, so its view, its cast cue and every target and choice name it by that id, and its card id is refused as a target (CR 708.5);
engine records that hold the card id find it with the new `StackEntry.isIdentifiedBy` (a mechanical sweep of 110
`getTargetableId().equals` readers). Three records keyed by the target id are now keyed by the card (Vexing Shusher's uncounterable
set, a spell's colour override, Ertai's Meddling's delay counters), and Reject Imperfection reads a face-down spell's countered
mana value by its stack id. The client already targets a stack entry by `StackEntryView.cardId`: no client change. About 20 tests
that targeted a face-down spell by its card id use `harness.stackIdOf(card)`. N93: a masked creature that would deal noncombat
damage (a bite, a fight, its own ability) is turned face up first, unless that is prevented (Karlov Watchdog)
(`DamageSupport.turnMaskedSourceFaceUp`; Illusionary Mask's Oracle text); the amount stays the power read as the effect began
(owner question, entry 17). N94: an Alms Collector's two draws stay the modified event when the first waits for a draw choice
(`PendingCardDraw.endOfModifiedEvent` keeps `drawEventDepth` until the waiting draws are done; CR 614.6). N95: the Notion Thieves
already applied to a draw are remembered past the new drawer's optional replacement (`GameData.pendingDrawExtraRedirectsApplied`,
CR 614.5). N96: a printed flashback cost with no mana and no tap part pays the cost increases (Dread Return under Thalia, Guardian
of Thraben; CR 601.2f). N97: Agency Outfitter asks whether the library is searched (`AndOrSearchZonesChoice`, CR 701.23a), then
offers one optional pick of up to one card of each name from graveyard, hand and the library if searched
(`SearchLibraryAndOrGraveyardChoice.differentNames`, which now also takes hand cards in a multi-card pick; CR 701.23b); a library
left unsearched isn't shuffled. N82: a borrowed triggered ability is linked like the activated ones: `linkGainedEffect` goes
through `MayEffect`, `SequenceEffect` and `ConditionalEffect`, a borrowed imprint exile records the gained link
(`ExileGraveyardCardsEffect.withAbilityLink`), "each other card exiled with it" reads that link, and the borrowed token-copy
ability reads the card that link exiled (`CreateTokenCopyOfImprintedCardEffect.ofCardExiledBy`), so Idris with Mimic Vat keeps
its exiled Vat and copies what the borrowed trigger exiled (CR 607.5). Tests: 1,819 XML files, 17,888 tests, 1 failure: Kefka,
Dancing Mad's back-face test, which fails on HEAD too (N100). No effect class added or deleted, so no ledger or ratchet change; no
`CONVERSION_VERSION` change.

Left for later (MC-2g; no later run takes these):

New line N98 (seen in MC-2g, N92): a face-down spell's target id is now its own stack id, not its card's; three handlers that
keyed a `GameData` record by the target id were found and fixed, but no full sweep was made of handlers that use
`entry.getTargetId()` of a spell target as a card id (a map key, `findCardById`, an exile lookup). Of the code.

New line N99 (seen in MC-2g, N94): a draw that another replacement made instead (a Notion Thief's redirect, Thought Reflection's
second draw) and that pauses for a draw choice resumes outside its modified event (`drawEventDepth` 1), so its card counts as
unreplaced (CR 614.6); no implemented "that card" reader can observe it. Of the code.

New line N100 (seen in MC-2g): `KefkaDancingMadTest`'s "A modal double-faced card cast as its back face makes its owner lose
the back face's mana value" fails on HEAD (fac4e16f191): Valki cast as Tibalt makes its owner lose 2 life, not 7
(`ExileFreeCastQueueSupport.applyPendingFreeCastLifeLosses` finds no stack entry by the physical card). A regression after MC-2d.
Fixed by the orchestrator after MC-2g: not a regression, the test failed at MC-2d's own commit (c9a5e836876). The exile modal cast put the raw back face on the stack with no physical card, so the entry wasn't the exiled card; `castPreparedSpell` now keeps the physical card for a modal back-face cast, as a hand cast does (CR 712.8c), on both the targeted and untargeted paths. Kefka and the 346 modal-face card-test classes pass.

### AI. Hard / easy AI (`magical-vibes-ai`)

#### AI-1. "Unless" and payment scoring

Lines: O67 (a ward or "counter unless" asked of the AI about its own spell scores negative), O74 (branches aimed at the payer
other than life loss are valued from the AI's side), O77 (an "unless" branch that sacrifices its own source scores as nothing;
`UpkeepRansomAiTest` pins today's parity), O80 (`UnlessPaysEffect.forEach` scores the branch as a whole), O28
(`PayFreeCastCostIncreaseEffect`'s "may" likely scores 0), P14 (`XValueChoiceAiStrategy` pays its whole life).

Outcome: 2026-11-27. Fixed: O67, O74, O77, O80, O28, P14 (deleted from entry 18). The hard AI scores an "unless" it is asked
through the new `SpellEvaluator.unlessPaymentValue`: a branch is read as its payer sees it (CR 118.12a); one written by
another player's ability is scored from that controller's side and its sign turned, so ward or Mana Leak on its own spell
(CR 702.21a) and a discard aimed at it (Tainted Specter) are its losses; a branch that sacrifices,
destroys, exiles, bounces or phases out the source is the source's value (Phantasmal Forces is kept, `UpkeepRansomAiTest`
flipped); "for each [object] … unless" is the object asked about (Cleansing: its own land kept, an opponent's not). A free
cast's cost increase is scored as the spell it casts. `XValueChoice` gained `lifePayment` (`XValueChoice.lifePayment`, used by
`EachPlayerPaysAnyManaEffect`'s LIFE and `EachPlayerPaysAnyLifeForTokensEffect`); the AI pays at most half its life (CR 119.4).
No effect class added or deleted, so no ledger or ratchet change.

#### AI-2. Targeting and value

Depends on: AI-1.
Lines: O92 (`BoostEffect.targetPermanent` declares a harmful spec whatever the sign; this is a domain change, so grep its readers),
O103 (`TargetPolarityClassifier` and the `ChooseOneFor…` records), O52 (Clash of the Eikons, Sigurd, Etched Host Doombringer,
Portent Tracker: a fixed-kind removal scored by kind), O108 (destroy all a target player controls, scored over both battlefields),
O98 (set damage has no value), O102 (`drawScore` for "each opponent draws"), T16 (the filtered must-be-blocked choice with
menace), T21 (Avatar's Wrath's airbend scored as single-target exile).

Notes: Keep any owner decision recorded in a line (O52: 2026-11-25). A change to a decision rule needs a pin test for the old
case it must keep.

New line N9 (seen in AI-1): an "unless" branch `SpellEvaluator` has no score for (Wand of Ith's `DiscardCardsEffect` of the
revealed card) is worth 0 to the hard AI either way, so it never pays to keep the card; unverified by a test.

Outcome: 2026-11-27. Fixed: O92, O103, O52, O108, O98, O102, T16, T21, N9 (deleted from entry 18). `BoostEffect`'s target
spec is harmful only when an amount lowers power or toughness (both target forms). `TargetPolarityClassifier` classifies the
two `ChooseOneFor…` records by their modes, reads every power/toughness counter kind (not only ±1/±1) and aims a branch
conditioned on "an opponent protects it" at the AI's own battle; the hard AI's `chooseAbilityTarget` and the simulator's
ability-target ranking now follow the classifier when it gives a direction, and a target filter that admits only the AI's own
permanents (Sigurd's "Saga you control") is aimed at its own board (O52's by-kind removal rule, the owner's 2026-11-25
decision, kept). `SpellEvaluator` scores a set an opponent controls (Simoon, "destroy all … target player controls") over
the opponents' battlefield only, "damage to each of up to N targets" per target, "each opponent draws" once per opponent,
Avatar's Wrath as a sweep sparing the AI's best creature (`AirbendTargetPermanentEffect.removalKind()` is EXILE only for a
target subject), and Wand of Ith's discard as the payer's lost card. A filtered "must be blocked by [X] if able" under menace
gets at least one matching blocker in the greedy pass, the exhaustive phase 1b and the Easy AI (CR 509.1c; Slayer's Cleaver
ruling). New lines N19 to N23 in MC-2. No effect class added or deleted, so no ledger or ratchet change.

### UI. Frontend

#### UI-1. Multi-permanent pick minimum

Lines: O17 (the client ignores `MULTI_PERMANENT_PICK`'s minimum and shows graveyards for an index pick over a pool;
`GameSimulator` answers a multi-pick with the first maximum).

Outcome: 2026-11-27. Fixed: O17's client half (deleted from entry 18). `GameChoiceService` kept `MULTI_PERMANENT_PICK`'s `minCount`
nowhere, so Confirm answered with fewer picks than the minimum; it now keeps it, guards `confirmMultiPermanentChoice` with
`canConfirmMultiPermanentChoice`, disables both Confirm buttons below it and shows "at least N" in the side prompt (first red:
`game-choice.service.spec.ts`, new, 3 specs). The graveyard index pick over a card pool: the client guessed the pool as every
graveyard's creature and artifact cards; the server now sends the pool (`InteractionPromptMessage.graveyardPoolIndexPick`, the
indices address it) when every card in it is in a graveyard, and the client shows exactly those (owner from the graveyard that
holds the card); a pool holding a card the server hides (face-down exile) is still sent without cards, as
`pooledIndexPickSendsNoCard` pins, and the client keeps its old guess for that case only (new line N33, in MC-2). Dropped: the
`GameSimulator` half (D20 stands: `limit(maxCount)` of the valid ids is a legal answer whenever a legal one exists; a rollout
fallback, not a rules defect). No effect class added or deleted, so no ledger or ratchet change; no `CONVERSION_VERSION` change.


### LG, CL. Logs and non-rules cleanup

#### LG-1. Log lines

Lines: H3 (`ChooseCardEffectHandler` logs a revealed card in hand unnamed; keep hidden-ness on the subject, since a zone check broke
Addle and Intuition before), H5 (`SetBasePowerToughnessEffectHandler` prints "null"), H6 (Shadow of Doubt logs nothing), H10
(`ClashSupport` doesn't name the player).

Avoid: CB-1 (H8 is there).

New line N2 (seen in DM-1): the Healing Grace shield's order-prompt label says "(Healing Grace)" for Errant Minion's shield too.

New line N18 (seen in PY-1): a tap ransom paid at once picks one permanent at a time with `MultiplePermanentTapCostHandler`'s
"Choose an untapped permanent to tap" whatever the cost's `description` (Raff Weatherlight Stalwart's creatures, Thousand Moons
Smithy's artifacts and/or creatures).

New line N30 (seen in EB-2): `ReturnTargetCardsFromGraveyardToBattlefieldEffectHandler.applyEntryAnimation` logs "becomes a X/X
creature" for an animation that only adds a card type (The War in Heaven's "they're artifacts").

Outcome: done 2026-11-27, all of H3, H5, H6, H10, N2, N18 and N30 fixed, each with a test that failed first. H3: `ChooseCardEffectHandler`
names a hand card of a `cardsThisWay(REVEAL)` subject (Addle) and keeps every other hand choice unnamed. H5: a one-sided setter's
set, opponents' and player-target lines say the side it sets (no card reaches them; a synthetic card in
`SetBasePowerToughnessLogTest`). H6: `GrantStaticEffectToPlayerEffectHandler` logs "<card> affects <players> <duration>". H10:
`ClashSupport` names the opponent. N2: the target-and-source shields carry their card's name and the order prompt reads it
(`DamagePreventionService.targetSourcePreventionShieldName`; `PreventDamageToTargetFromSourceChoice` got a `cardName`). N18:
`MultiplePermanentTapCostHandler.getPromptMessage` reads the cost's description. N30: `AnimationSupport.animatePermanently` logs
a type-only animation as "becomes an artifact". New line N51. No `CONVERSION_VERSION` change.

#### CL-1. Dead code and a misnamed test

Lines: O46 (`RevealedHandChoice.bottomThenDrawMode` / `discardThenDrawMode` are dead), O100 (`ActivatedAbilityExecutionService`'s
inline mana-ability draw branch is likely dead), O96 (`BoostEffectHandler`'s snapshot refresh changes nothing), O104
(`TheGrimCaptainsLockerTest.doesNotGrantEscapeToNonCreatureCards` doesn't test what its name says).

New line N3 (seen in DM-1): unused fields left in `DamageSupport`, `MultiPermanentChoiceHandlerService` and
`PermanentChoiceBattlefieldHandlerService`.

New line N7 (seen in MP-1): about 100 card test classes carry their own copy of a private `addOpponent` / `addThirdPlayer`
helper; they can use `GameTestHarness.addOpponent(name)` instead (Abstract Performance's, Hostile Negotiations' and Threats
Undetected's older test methods also have no `@DisplayName`).

Outcome: 2026-11-27. Done (deleted from entry 18): O46 (`RevealedHandChoice`'s `bottomThenDrawMode` and `discardThenDrawMode`
components, their branches in `CardChoiceHandlerService`, and the 17 positional constructors and callers; no caller ever passed
`true`), O100 (the `DrawCardEffect` / `ManaAbilityCardDrawingEffect` branches of the inline mana-ability resolution; the marker
interface `ManaAbilityCardDrawingEffect` deleted, `DrawCardEffect` implements `CardDrawingEffect`; `drawService` and
`playerInteractionSupport` fields of `ActivatedAbilityExecutionService` went with it), O96 (`BoostEffectHandler`'s snapshot
refresh; a departing permanent refreshes every waiting entry itself in `PermanentRemovalService`), O104 (the test now holds a
Shock plus four other cards, mana for the escape cost, and resolves the escape cast through the engine). N3 done: unused fields
removed from `DamageSupport` (`permanentRemovalService`, `permanentControlSupport`), `MultiPermanentChoiceHandlerService`
(`waterbendPaymentService`, `animationSupport`, `librarySearchSupport`) and `PermanentChoiceBattlefieldHandlerService`
(`permanentControlSupport`, `triggerTargetCollector`, `predicateEvaluationService`, `lifeSupport`, `drawService`). N7 partly: the
`@DisplayName`s of Abstract Performance's, Hostile Negotiations' and Threats Undetected's older methods added (those three
already use `GameTestHarness.addOpponent`); the 135 card-test classes with a private `addOpponent` / `addThirdPlayer` copy are
left (over the 30-file limit; many copies differ from the harness's, e.g. a fixed connection name or no session registration).

### FT. Missing features

#### FT-1. The Ring's levels 2 to 4

Lines: E1. The Ring tempts you: implement the remaining abilities, verified against the CR's Ring rule (find it with
`search_rules`) and the rulings of the tempting cards.

Outcome: E1 fixed (2026-11-27). CR 701.54c: the first time the Ring tempts a player they get an emblem named The Ring
(`RingTemptsYouEffectHandler` creates it through `CreateEmblemEffectHandler.createEmblem` with `RingState.EMBLEM`), whose three
triggered abilities exist from levels 2, 3 and 4 (event condition `ControllerRingLevelAtLeast`; the rulings: "the Ring gains its
abilities in order ... has that ability for the rest of the game") and read "your Ring-bearer" with the new
`PermanentIsRingBearerPredicate`: attack loot, each blocker sacrificed by its controller at end of combat (once per blocker,
CR 509.3d, the Sawtooth Ogre delayed shape), each opponent loses 3 on combat damage to a player. `AttackTriggers`' "a creature
you control attacks" and `BlockTriggers`' "a creature you control becomes blocked" now read the player's emblems (CR 114.4); the
latter also takes `EACH_BLOCKER`. Baneslayer Aspirant now counts The Ring as an emblem (pinned). Tests first failing: six in
`SlipOnTheRingTest$RingLevels`. Left: N86 (an effect-made extra blocker triggers no "becomes blocked by a creature"), to MC-2e.
No owner questions.

#### FT-2. A plot destination

Lines: O16 (Make Your Own Luck puts all three cards into hand, then plots the chosen one).

Outcome: O16 fixed (2026-11-27). Oracle: "You may exile a nonland card from among them. If you do, it becomes plotted. Put
the rest into your hand." The card is exiled from among the looked-at cards (from the library) and becomes plotted there
(CR 702.170c); only the rest go to hand. Make Your Own Luck is now `LookAtTopCardsEffect.mayExileOneMatchingRestToHand(3,
nonland)` then `PlotExiledCardsEffect(Subjects.cardsThisWay(StepKind.EXILE))`: a new chosen-`EXILE` / rest-`HAND` branch of
`LookAtTopCardsEffectHandler` opens a held-out `LibrarySearch` with the new `LibrarySearchParams.restToHand`, and
`LibraryChoiceHandlerService` now records a held-out look's chosen `EXILE` pick as the `EXILE` step (Psychic Surgery's and
Sealed Fate's picks included). `LookAtTopCardsAndPlotEffect` and its handler deleted (ledger row, ratchet 2851/2238 to
2850/2237). Test first failing: `MakeYourOwnLuckTest` "The plotted card is exiled from the library, not from the hand"
(Laelia, the Blade Reforged's library-exile trigger got no counter). No other card plots from a look (swept the card data
for "becomes plotted"). No owner questions, no new lines.

### Z. Close (orchestrator)

- Check that every ID has an outcome, or is waiting on the owner with its entry 17 question.
- Ask the owner for a full suite run.
- Rewrite entry 18 to hold only what is left (owner-waiting and newly found lines, with their IDs), and point its prompt at this
  file's history.
- Update `agent-docs/` for every new shared piece (effect-building-blocks.md first).
- Delete this file when nothing in it is open.

Outcome: 2026-11-28, bookkeeping. Audit of the 252 entry 18 IDs (at `0e1a0e686aa`): 164 fixed, 44 dropped (O18, O19, O30,
O31 and O84 moved to entry 16), 22 left, 22 waiting on the owner, none unaccounted. Of N1 to N100: 84 fixed, 8 dropped (N25, N29,
N36, N42, N46, N50, N57, N75), 8 left (N5's non-mana kickers, N7's test helpers, N11, N12's Nathan Drake part, N77, N80, N98,
N99). Left: F2, M11, T1, T5, P12, L8, L11, H1, O1, O3, O9 (its combat step; Bomb Squad is the owner's), O13, O14, O33, O47, O57,
O60, O71, O76, O86, O90, O91. Owner: M3, M9, S8, S12, S19, T13, P21, P25, L2, H7, O6, O11, O21, O23, O24, O65, O72, O81, O82,
O85, O93, O97. O41's hand half was fixed by N73 (MC-2f). Entry 18 rewritten to these 50 lines, each with its ID and the run
that left it (F 1, M 3, S 3, E 1, T 3, P 5, L 3, H 3, Other 28; N11 and N12's rest share N77's line); its prompt points here.
Entry 17: the step-0 questions for O6 and O93 / O97 had no item and were added; the count is 70 (it said 61). agent-docs rows
added for `QueueReflexiveAbilityEffect` (`aboutDeclaredTarget`), `EachFightsADifferentOneEffect` / `FightSupport.fightTogether`,
`GameQueryService.getEffectiveSpellColors` and `ChooseAttackTargetsForCreatedTokensEffect.forEnteredAttacking`; the other new
pieces already had rows. Not done yet: the full suite run (the owner's). This file stays until the owner questions are answered.

## Agent brief

Replace `<RUN>` with the run ID.

```
Do run <RUN> of rules-fixes.md. Read its "Ground rules for every run" and your run's section; print your lines with the
awk command under "Line IDs" and read each one's full queue line (git show 3b0d60d42d4:effect-cleanup-queues.md, grep the card
or class). Read AGENTS.md and agent-docs/ARCHITECTURE.md, then the agent-docs/architecture/ topic file for your area.
You work in a git worktree: first apply the sync patch and untracked-file tarball named here: <PATCH>, <TARBALL>, then
symlink card-data-cache from /mnt/ramdisk/magical-vibes. Never git stash, never touch the main checkout.
For each line: confirm it with a test that fails on the current code, then fix it; check Oracle text and rulings with the
Scryfall MCP and every CR number (the line's included) with get_rule. A line that isn't a defect is dropped with the reason;
one the rules and rulings don't settle is left unchanged as an owner question. Run only the tests the ground rules name, with
fully qualified class names, one Gradle at a time; never the full suite. Don't edit rules-fixes.md, refactors-to-do.md, the
ledger or the ratchet baselines. Don't commit.
End with a report in your final message: per line ID, fixed (the test that failed first, the Oracle text / ruling / CR rule),
dropped (why), or left (why, or the owner question); new or changed shared pieces and their agent-docs rows; files touched;
tests run, with counts from the XML; anything new you saw and did not fix.
```

## Orchestrator prompt

```
Run wave <N> of rules-fixes.md (or: run <RUN>). Read the file's "How the orchestrator runs a wave", the wave table and the runs
in the wave; check each run's "Depends on" is done. Launch one fresh agent per run with the agent brief (opus, medium effort,
worktree isolation; sonnet for LG/CL/UI), merge their worktrees into main, review the diffs, run the combined targeted sweep,
then update this file's Status and Outcome lines, entry 18 and entry 17, and tell me what changed and what needs my decision.
Don't commit until I say so.
```
