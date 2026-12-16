package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ClassLevelUpEffect;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManaSpendRulesTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private CastingPermissionService castingPermissionService;

    private ManaSpendRules rules;
    private GameData gd;
    private UUID playerId;
    private ManaPool pool;
    private Card spell;

    @BeforeEach
    void setUp() {
        rules = new ManaSpendRules(gameQueryService, predicateEvaluationService, castingPermissionService);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        pool = new ManaPool();
        gd.playerManaPools.put(playerId, pool);
        spell = new Card();
    }

    private void spellHasTypes(CardType... types) {
        for (CardType type : CardType.values()) {
            boolean has = List.of(types).contains(type);
            lenient().when(gameQueryService.cardHasType(spell, type, gd, playerId)).thenReturn(has);
        }
    }

    private static ManaPayment spent(ManaRider rider, int amount) {
        return new ManaPayment(Map.of(new ManaUnit(ManaColor.RED, null, Set.of(rider),
                ManaProvenance.NONE, ManaExpiry.STEP), amount));
    }

    @Nested
    @DisplayName("Restricted mana a spell accepts")
    class AcceptedRestrictions {

        @Test
        @DisplayName("Accepts each restriction in the pool whose spell predicate the spell matches")
        void acceptsMatchingRestrictions() {
            ManaRestriction legendary = new ManaRestriction.LegendarySpells();
            ManaRestriction elves = new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF);
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            elves.applyTo(pool, ManaColor.GREEN, 1);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell),
                    eq(((ManaRestriction.SpellRestriction) legendary).spellPredicate()), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0)))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell),
                    eq(((ManaRestriction.SpellRestriction) elves).spellPredicate()), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0)))
                    .thenReturn(false);

            assertThat(rules.acceptedForSpell(gd, playerId, spell)).containsExactly(legendary);
        }

        @Test
        @DisplayName("Accepts nothing when the pool holds no restricted mana")
        void acceptsNothingWithoutRestrictedMana() {
            pool.add(ManaColor.WHITE, 2);

            assertThat(rules.acceptedForSpell(gd, playerId, spell)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Restricted mana a payment accepts")
    class PaymentAcceptance {

        private final ManaPaidFor activatedAbility =
                new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);

        @Test
        @DisplayName("Spell-only mana pays a spell and nothing else")
        void spellOnlyManaPaysOnlySpells() {
            ManaRestriction spells = new ManaRestriction.Spells();

            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, spells, activatedAbility)).isFalse();
            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.SpecialAction())).isFalse();
            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("Ability-only mana pays any activated ability but not a spell or special action")
        void abilityOnlyManaPaysAbilities() {
            ManaRestriction abilities = new ManaRestriction.Abilities();

            assertThat(rules.accepts(gd, playerId, abilities, activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.Ability(new Card(), null,
                    ManaPaidFor.AbilityKind.POWER_UP))).isTrue();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.Spell(spell))).isFalse();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Mana that can't be spent on spells pays abilities, special actions and resolution costs")
        void spellProhibitedManaPaysEverythingButSpells() {
            ManaRestriction notSpells = new ManaRestriction.SpellsProhibited();

            assertThat(rules.accepts(gd, playerId, notSpells, activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.SpecialAction())).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.ResolutionCost())).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Power-up mana pays only a power-up ability")
        void powerUpManaPaysOnlyPowerUp() {
            ManaRestriction powerUp = new ManaRestriction.PowerUpAbilities();

            assertThat(rules.accepts(gd, playerId, powerUp, new ManaPaidFor.Ability(new Card(), null,
                    ManaPaidFor.AbilityKind.POWER_UP))).isTrue();
            assertThat(rules.accepts(gd, playerId, powerUp, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Land-ability mana pays only an ability whose source is a land")
        void landAbilityManaPaysOnlyLandAbilities() {
            ManaRestriction landAbilities = new ManaRestriction.LandAbilities();
            Permanent land = new Permanent(new Card());
            Permanent artifact = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(land), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(artifact), any())).thenReturn(false);

            assertThat(rules.accepts(gd, playerId, landAbilities, ManaPaidFor.ability(land, false))).isTrue();
            assertThat(rules.accepts(gd, playerId, landAbilities, ManaPaidFor.ability(artifact, false))).isFalse();
            assertThat(rules.accepts(gd, playerId, landAbilities, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Mana for abilities of a subtype pays an ability of a permanent of it, never of a card elsewhere")
        void subtypeAbilityManaPaysOnlyBattlefieldSources() {
            ManaRestriction elementals = new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ELEMENTAL);
            Card elementalCard = new Card();
            Permanent elemental = new Permanent(new Card());
            Permanent goblin = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(elemental), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(goblin), any())).thenReturn(false);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(elementalCard), any(), any(), eq(gd),
                    eq(playerId))).thenReturn(true);

            assertThat(rules.accepts(gd, playerId, elementals, ManaPaidFor.ability(elemental, false))).isTrue();
            assertThat(rules.accepts(gd, playerId, elementals, ManaPaidFor.ability(goblin, false))).isFalse();
            assertThat(rules.accepts(gd, playerId, elementals,
                    new ManaPaidFor.Ability(elementalCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, elementals, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Mana for abilities of a subtype's sources also pays an ability of a card of it in hand (CR 109.2)")
        void subtypeSourceManaPaysAbilitiesOfCardsInAnyZone() {
            ManaRestriction dinosaurSources = new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.DINOSAUR, true);
            Card dinosaurCard = new Card();
            Card goblinCard = new Card();
            Permanent dinosaur = new Permanent(new Card());
            when(predicateEvaluationService.matchesCardPredicate(eq(dinosaurCard), any(), any(), eq(gd),
                    eq(playerId))).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(goblinCard), any(), any(), eq(gd),
                    eq(playerId))).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(dinosaur), any())).thenReturn(true);

            assertThat(rules.accepts(gd, playerId, dinosaurSources,
                    new ManaPaidFor.Ability(dinosaurCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, dinosaurSources,
                    new ManaPaidFor.Ability(goblinCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, dinosaurSources, ManaPaidFor.ability(dinosaur, false))).isTrue();
        }

        @Test
        @DisplayName("A source's subtype is read from the permanent, not its card, while it is on the battlefield")
        void sourceSubtypeOfAPermanentIsItsCurrentOne() {
            ManaRestriction allySources = new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.ALLY, true);
            Card printedAlly = new Card();
            Permanent noLongerAnAlly = new Permanent(printedAlly);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(noLongerAnAlly), any()))
                    .thenReturn(false);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(printedAlly), any(), any(), eq(gd),
                    eq(playerId))).thenReturn(true);

            assertThat(rules.accepts(gd, playerId, allySources, ManaPaidFor.ability(noLongerAnAlly, false))).isFalse();
        }

        @Test
        @DisplayName("Equipment mana pays an equip ability but no other ability of an Equipment")
        void equipmentManaPaysOnlyEquipAbilities() {
            ManaRestriction equipment = new ManaRestriction.EquipmentSpellsOrEquipAbilities();
            Permanent sword = new Permanent(new Card());
            ActivatedAbility equip = new ActivatedAbility(false, "{2}", List.of(new EquipEffect()), "Equip {2}");
            ActivatedAbility other = new ActivatedAbility(true, "{1}", List.of(), "{1}, {T}: Do something.");

            assertThat(rules.accepts(gd, playerId, equipment, ManaPaidFor.ability(sword, equip))).isTrue();
            assertThat(rules.accepts(gd, playerId, equipment, ManaPaidFor.ability(sword, other))).isFalse();
        }

        @Test
        @DisplayName("A class level bar's ability is paid for as a class level, not as an ordinary ability")
        void classLevelAbilityIsPaidForAsClassLevel() {
            Permanent talent = new Permanent(new Card());
            ActivatedAbility levelUp = new ActivatedAbility(false, "{1}{G}", List.of(new ClassLevelUpEffect(2)),
                    "{1}{G}: Level 2");

            assertThat(ManaPaidFor.ability(talent, levelUp)).isEqualTo(new ManaPaidFor.Ability(talent.getCard(), talent,
                    ManaPaidFor.AbilityKind.CLASS_LEVEL, levelUp));
        }

        @Test
        @DisplayName("Creature-source mana of a type pays a creature spell of it or an ability of a creature card of it")
        void subtypeCreatureSourceMana() {
            ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities vampires =
                    new ManaRestriction.SubtypeCreatureSourceSpellsOrAbilities(CardSubtype.VAMPIRE);
            Card vampireCard = new Card();
            when(predicateEvaluationService.matchesCardPredicate(eq(vampireCard),
                    eq(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.VAMPIRE).spellPredicate()), any(),
                    eq(gd), eq(playerId))).thenReturn(true);

            assertThat(rules.accepts(gd, playerId, vampires,
                    new ManaPaidFor.Ability(vampireCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, vampires, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Commander-only mana pays only for casting its player's own commander")
        void commanderManaPaysOnlyOwnCommander() {
            ManaRestriction commander = new ManaRestriction.CommanderSpells();
            gd.playerCommanders.put(playerId, List.of(spell));

            assertThat(rules.accepts(gd, playerId, commander, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, commander, new ManaPaidFor.Spell(new Card()))).isFalse();
            assertThat(rules.accepts(gd, playerId, commander, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Face-down spell mana pays a face-down spell but not the same card cast face up")
        void faceDownManaPaysOnlyFaceDownSpells() {
            ManaRestriction faceDown = new ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp();

            assertThat(rules.accepts(gd, playerId, faceDown, new ManaPaidFor.Spell(spell, true, false, 0))).isTrue();
            assertThat(rules.accepts(gd, playerId, faceDown, new ManaPaidFor.Spell(spell))).isFalse();
            assertThat(rules.accepts(gd, playerId, faceDown, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Morph-and-manifest mana turns a permanent face up only for a morph cost or a manifested card's mana cost")
        void morphManaPaysOnlyMorphAndManifestCosts() {
            ManaRestriction morph = new ManaRestriction.FaceDownSpellsOrTurnFaceUp();
            Permanent faceDown = new Permanent(new Card());

            assertThat(rules.accepts(gd, playerId, morph,
                    ManaPaidFor.turnFaceUp(faceDown, ManaPaidFor.FaceUpCost.MORPH))).isTrue();
            assertThat(rules.accepts(gd, playerId, morph,
                    ManaPaidFor.turnFaceUp(faceDown, ManaPaidFor.FaceUpCost.MANIFESTED_MANA_COST))).isTrue();
            assertThat(rules.accepts(gd, playerId, morph,
                    ManaPaidFor.turnFaceUp(faceDown, ManaPaidFor.FaceUpCost.DISGUISE))).isFalse();
            assertThat(rules.accepts(gd, playerId, morph,
                    ManaPaidFor.turnFaceUp(faceDown, ManaPaidFor.FaceUpCost.CLOAKED_MANA_COST))).isFalse();
            assertThat(rules.accepts(gd, playerId, morph, ManaPaidFor.unlockDoor(faceDown))).isFalse();
        }

        @Test
        @DisplayName("Turn-creatures-face-up mana turns a permanent face up only while it is a creature")
        void creatureFaceUpManaNeedsACreature() {
            ManaRestriction creatures = new ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp();
            Permanent creature = new Permanent(new Card());
            Permanent noncreature = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(noncreature), any()))
                    .thenReturn(false);

            assertThat(rules.accepts(gd, playerId, creatures,
                    ManaPaidFor.turnFaceUp(creature, ManaPaidFor.FaceUpCost.CLOAKED_MANA_COST))).isTrue();
            assertThat(rules.accepts(gd, playerId, creatures,
                    ManaPaidFor.turnFaceUp(noncreature, ManaPaidFor.FaceUpCost.DISGUISE))).isFalse();
        }

        @Test
        @DisplayName("Room mana unlocks a door but doesn't turn a permanent face up or pay another special action")
        void roomManaUnlocksDoors() {
            ManaRestriction room = new ManaRestriction.RoomSpellsOrUnlocks();
            Permanent permanent = new Permanent(new Card());

            assertThat(rules.accepts(gd, playerId, room, ManaPaidFor.unlockDoor(permanent))).isTrue();
            assertThat(rules.accepts(gd, playerId, room,
                    ManaPaidFor.turnFaceUp(permanent, ManaPaidFor.FaceUpCost.MORPH))).isFalse();
            assertThat(rules.accepts(gd, playerId, room, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Room mana pays a spell only when the spell is a Room")
        void roomManaPaysRoomSpells() {
            ManaRestriction room = new ManaRestriction.RoomSpellsOrUnlocks();
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0)))
                    .thenReturn(true, false);

            assertThat(rules.accepts(gd, playerId, room, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, room, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Turn-face-up mana pays every face-up cost but no spell, door or other special action")
        void turnFaceUpManaPaysOnlyTurningFaceUp() {
            ManaRestriction faceUp = new ManaRestriction.TurnPermanentsFaceUp();
            Permanent permanent = new Permanent(new Card());

            for (ManaPaidFor.FaceUpCost cost : ManaPaidFor.FaceUpCost.values()) {
                assertThat(rules.accepts(gd, playerId, faceUp, ManaPaidFor.turnFaceUp(permanent, cost))).isTrue();
            }
            assertThat(rules.accepts(gd, playerId, faceUp, ManaPaidFor.unlockDoor(permanent))).isFalse();
            assertThat(rules.accepts(gd, playerId, faceUp, new ManaPaidFor.SpecialAction())).isFalse();
            assertThat(rules.accepts(gd, playerId, faceUp, new ManaPaidFor.Spell(spell, true, false, 0))).isFalse();
        }

        @Test
        @DisplayName("Mana for any special action pays turning a permanent face up and unlocking a door")
        void specialActionManaPaysEverySpecialAction() {
            ManaRestriction notSpells = new ManaRestriction.SpellsProhibited();
            Permanent permanent = new Permanent(new Card());

            assertThat(rules.accepts(gd, playerId, notSpells,
                    ManaPaidFor.turnFaceUp(permanent, ManaPaidFor.FaceUpCost.MORPH))).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, ManaPaidFor.unlockDoor(permanent))).isTrue();
        }

        @Test
        @DisplayName("Kicked-only mana pays only for casting a kicked spell")
        void kickedManaPaysOnlyKickedSpells() {
            ManaRestriction kicked = new ManaRestriction.KickedCosts();

            assertThat(rules.accepts(gd, playerId, kicked, ManaPaidFor.Spell.kicked(spell, true))).isTrue();
            assertThat(rules.accepts(gd, playerId, kicked, new ManaPaidFor.Spell(spell))).isFalse();
            assertThat(rules.accepts(gd, playerId, kicked, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Kicked-or-instant-sorcery mana pays a kicked spell or an instant or sorcery spell")
        void kickedOrInstantSorceryMana() {
            ManaRestriction restriction = new ManaRestriction.KickedOrInstantSorceryCosts();
            Card creature = new Card();
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0)))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(creature), any(), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0)))
                    .thenReturn(false);

            assertThat(rules.accepts(gd, playerId, restriction, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, restriction, ManaPaidFor.Spell.kicked(creature, true))).isTrue();
            assertThat(rules.accepts(gd, playerId, restriction, new ManaPaidFor.Spell(creature))).isFalse();
            assertThat(rules.accepts(gd, playerId, restriction, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Mana restricted by the cost's shape is left to the pool, except mana that may pay for anything")
        void costShapeManaIsJudgedByThePool() {
            assertThat(rules.accepts(gd, playerId, new ManaRestriction.XCosts(), activatedAbility)).isFalse();
            assertThat(rules.accepts(gd, playerId, new ManaRestriction.CumulativeUpkeepCosts(),
                    new ManaPaidFor.ResolutionCost())).isFalse();
            assertThat(rules.accepts(gd, playerId, new ManaRestriction.ColoredCosts(), activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, new ManaRestriction.ColoredCosts(),
                    new ManaPaidFor.ResolutionCost())).isTrue();
        }

        @Test
        @DisplayName("Judges a spell's mana value with the X chosen for it")
        void judgesSpellWithItsX() {
            ManaRestriction.SpellRestriction manaValueFour = new ManaRestriction.ManaValueAtLeastFourSpells();
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(manaValueFour.spellPredicate()),
                    any(), eq(gd), eq(playerId), any(), any(), eq(3))).thenReturn(true);

            assertThat(rules.accepts(gd, playerId, manaValueFour, ManaPaidFor.Spell.of(spell, false, 3))).isTrue();
            assertThat(rules.accepts(gd, playerId, manaValueFour, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Instant-sorcery-or-Class-level mana pays a class level bar's ability and no other ability")
        void classLevelManaPaysOnlyClassLevelAbilities() {
            ManaRestriction classLevel = new ManaRestriction.InstantSorceryOrClassLevel();

            assertThat(rules.accepts(gd, playerId, classLevel, new ManaPaidFor.Ability(new Card(), null,
                    ManaPaidFor.AbilityKind.CLASS_LEVEL))).isTrue();
            assertThat(rules.accepts(gd, playerId, classLevel, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Creature-ability mana pays abilities of creatures on the battlefield, not of creature cards")
        void creatureAbilityManaNeedsACreaturePermanent() {
            ManaRestriction creatureAbilities = new ManaRestriction.CreatureAbilities();
            Card creatureCard = new Card();
            Permanent creature = new Permanent(creatureCard);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            lenient().when(gameQueryService.cardHasType(creatureCard, CardType.CREATURE, gd, playerId))
                    .thenReturn(true);

            assertThat(rules.accepts(gd, playerId, creatureAbilities, ManaPaidFor.ability(creature, false))).isTrue();
            assertThat(rules.accepts(gd, playerId, creatureAbilities, new ManaPaidFor.Ability(creatureCard, null,
                    ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
        }

        @Test
        @DisplayName("Creature-source ability mana pays abilities of creature cards outside the battlefield too")
        void creatureSourceAbilityManaPaysCreatureCards() {
            ManaRestriction creatureSources = new ManaRestriction.CreatureAbilities(true);
            Card creatureCard = new Card();
            Card sorceryCard = new Card();
            Permanent creature = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(gd, creature, new PermanentIsCreaturePredicate()))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(creatureCard, new CardTypePredicate(CardType.CREATURE),
                    null, gd, playerId)).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(sorceryCard, new CardTypePredicate(CardType.CREATURE),
                    null, gd, playerId)).thenReturn(false);

            assertThat(rules.accepts(gd, playerId, creatureSources, ManaPaidFor.ability(creature, false))).isTrue();
            assertThat(rules.accepts(gd, playerId, creatureSources, new ManaPaidFor.Ability(creatureCard, null,
                    ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, creatureSources, new ManaPaidFor.Ability(sorceryCard, null,
                    ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, creatureSources, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Opening a payment lets the pool spend exactly the restricted mana that payment accepts")
        void openPaymentSetsAcceptance() {
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.BLUE, 1);
            ManaPool.OpenPayment previous = new ManaPool.OpenPayment(Set.of(new ManaRestriction.CommanderSpells()),
                    null);
            pool.openPayment(previous);

            assertThat(rules.openPayment(gd, playerId, pool, activatedAbility)).isEqualTo(previous);
            assertThat(pool.getOpenPayment().accepted()).containsExactly(new ManaRestriction.Abilities());
        }

        @Test
        @DisplayName("A resolution-cost context accepts only the restricted mana resolution costs may spend")
        void resolutionCostContext() {
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);

            ManaSpendContext context = rules.contextFor(gd, playerId, new ManaPaidFor.ResolutionCost());

            assertThat(context.purpose()).isEqualTo(ManaSpendContext.Purpose.RESOLUTION_COST);
            assertThat(context.accepts(new ManaRestriction.SpellsProhibited())).isTrue();
            assertThat(context.accepts(new ManaRestriction.Spells())).isFalse();
        }
    }

    @Nested
    @DisplayName("Restricted mana judged by where and how a spell is cast")
    class CastZoneAndMethod {

        private final ManaPaidFor activatedAbility =
                new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);

        private ManaPaidFor.Spell castFrom(Card card, Zone zone) {
            return new ManaPaidFor.Spell(card).withCast(ManaPaidFor.CastFacts.from(zone));
        }

        private ManaPaidFor.Spell castFrom(Card card, Zone zone, ManaPaidFor.CastMethod method) {
            return new ManaPaidFor.Spell(card).withCast(new ManaPaidFor.CastFacts(zone, method));
        }

        @Test
        @DisplayName("Mana that can't be spent on spells from your hand pays every other payment")
        void nonHandManaPaysAllButSpellsFromYourHand() {
            ManaRestriction nonHand = new ManaRestriction.NonHandSpells();
            spell.setOwnerId(playerId);
            Card opponentsCard = new Card();
            opponentsCard.setOwnerId(UUID.randomUUID());

            assertThat(rules.accepts(gd, playerId, nonHand, castFrom(spell, Zone.HAND))).isFalse();
            assertThat(rules.accepts(gd, playerId, nonHand, castFrom(opponentsCard, Zone.HAND))).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHand, castFrom(spell, Zone.GRAVEYARD))).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHand, castFrom(spell, Zone.COMMAND))).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHand, activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHand, new ManaPaidFor.SpecialAction())).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHand, new ManaPaidFor.ResolutionCost())).isTrue();
        }

        @Test
        @DisplayName("Mana only for spells from anywhere but your hand pays no ability")
        void nonHandSpellOnlyManaPaysOnlySpellsFromElsewhere() {
            ManaRestriction nonHandOnly = new ManaRestriction.NonHandSpellsOnly();

            assertThat(rules.accepts(gd, playerId, nonHandOnly, castFrom(spell, Zone.LIBRARY))).isTrue();
            assertThat(rules.accepts(gd, playerId, nonHandOnly, castFrom(spell, Zone.HAND))).isFalse();
            assertThat(rules.accepts(gd, playerId, nonHandOnly, activatedAbility)).isFalse();
            assertThat(rules.accepts(gd, playerId, nonHandOnly, new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("Graveyard mana pays only a spell cast from its controller's own graveyard")
        void graveyardManaPaysOnlySpellsFromYourGraveyard() {
            ManaRestriction graveyard = new ManaRestriction.GraveyardSpells();
            spell.setOwnerId(playerId);
            Card opponentsCard = new Card();
            opponentsCard.setOwnerId(UUID.randomUUID());

            assertThat(rules.accepts(gd, playerId, graveyard, castFrom(spell, Zone.GRAVEYARD))).isTrue();
            assertThat(rules.accepts(gd, playerId, graveyard, castFrom(opponentsCard, Zone.GRAVEYARD))).isFalse();
            assertThat(rules.accepts(gd, playerId, graveyard, castFrom(spell, Zone.EXILE))).isFalse();
            assertThat(rules.accepts(gd, playerId, graveyard, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Flashback mana pays a spell with flashback from any graveyard, with or without paying flashback")
        void flashbackManaPaysSpellsWithFlashbackFromAGraveyard() {
            ManaRestriction flashback = new ManaRestriction.FlashbackSpellsFromGraveyard();
            Card withFlashback = new Card();
            withFlashback.addCastingOption(new FlashbackCast("{1}{R}"));

            assertThat(rules.accepts(gd, playerId, flashback,
                    castFrom(spell, Zone.GRAVEYARD, ManaPaidFor.CastMethod.FLASHBACK))).isTrue();
            assertThat(rules.accepts(gd, playerId, flashback, castFrom(withFlashback, Zone.GRAVEYARD))).isTrue();
            assertThat(rules.accepts(gd, playerId, flashback, castFrom(spell, Zone.GRAVEYARD))).isFalse();
            assertThat(rules.accepts(gd, playerId, flashback, castFrom(withFlashback, Zone.HAND))).isFalse();
        }

        @Test
        @DisplayName("Mana for spells you don't own pays only a spell another player owns")
        void nonOwnedManaPaysOnlySpellsOthersOwn() {
            ManaRestriction nonOwned = new ManaRestriction.NonOwnedSpells();
            spell.setOwnerId(playerId);
            Card opponentsCard = new Card();
            opponentsCard.setOwnerId(UUID.randomUUID());

            assertThat(rules.accepts(gd, playerId, nonOwned, castFrom(opponentsCard, Zone.EXILE))).isTrue();
            assertThat(rules.accepts(gd, playerId, nonOwned, castFrom(spell, Zone.EXILE))).isFalse();
            assertThat(rules.accepts(gd, playerId, nonOwned, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Mana for spells not from your starting deck rejects a card that began in it")
        void nonStartingDeckManaRejectsStartingDeckCards() {
            ManaRestriction notStartingDeck = new ManaRestriction.NonStartingDeckSpells();
            Card drafted = new Card();
            gd.startingDeckCardIds.computeIfAbsent(playerId, ignored -> new HashSet<>()).add(spell.getId());

            assertThat(rules.accepts(gd, playerId, notStartingDeck, castFrom(drafted, Zone.HAND))).isTrue();
            assertThat(rules.accepts(gd, playerId, notStartingDeck, castFrom(spell, Zone.HAND))).isFalse();
            assertThat(rules.accepts(gd, playerId, notStartingDeck, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Exile mana pays a spell cast from exile, and one exiled card's mana only that card")
        void exileManaPaysSpellsFromExile() {
            ManaRestriction exiled = new ManaRestriction.ExiledSpells();
            ManaRestriction exiledCard = new ManaRestriction.ExiledCardSpell(spell.getId());

            assertThat(rules.accepts(gd, playerId, exiled, castFrom(spell, Zone.EXILE))).isTrue();
            assertThat(rules.accepts(gd, playerId, exiled, castFrom(spell, Zone.GRAVEYARD))).isFalse();
            assertThat(rules.accepts(gd, playerId, exiledCard, castFrom(spell, Zone.EXILE))).isTrue();
            assertThat(rules.accepts(gd, playerId, exiledCard, castFrom(new Card(), Zone.EXILE))).isFalse();
            assertThat(rules.accepts(gd, playerId, exiledCard, castFrom(spell, Zone.HAND))).isFalse();
        }

        @Test
        @DisplayName("Foretell mana pays the foretell action and spells that have foretell, from anywhere")
        void foretellManaPaysForetellingAndForetellSpells() {
            ManaRestriction foretell = new ManaRestriction.ForetellSpells();
            Card withForetell = new Card();
            withForetell.addCastingOption(new ForetellCast("{1}{U}"));

            assertThat(rules.accepts(gd, playerId, foretell, ManaPaidFor.foretell())).isTrue();
            assertThat(rules.accepts(gd, playerId, foretell, castFrom(withForetell, Zone.HAND))).isTrue();
            assertThat(rules.accepts(gd, playerId, foretell, castFrom(withForetell, Zone.EXILE))).isTrue();
            assertThat(rules.accepts(gd, playerId, foretell, castFrom(spell, Zone.EXILE))).isFalse();
            assertThat(rules.accepts(gd, playerId, foretell, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Foretell-or-instant mana pays foretelling and instants, not a foretold creature")
        void foretellOrInstantSorceryMana() {
            ManaRestriction restriction = new ManaRestriction.ForetellOrInstantSorcery();
            Card withForetell = new Card();
            withForetell.addCastingOption(new ForetellCast("{1}{U}"));
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd),
                    eq(playerId), any(), any(), eq(0))).thenReturn(true);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(withForetell), any(), any(), eq(gd),
                    eq(playerId), any(), any(), eq(0))).thenReturn(false);

            assertThat(rules.accepts(gd, playerId, restriction, ManaPaidFor.foretell())).isTrue();
            assertThat(rules.accepts(gd, playerId, restriction, castFrom(spell, Zone.HAND))).isTrue();
            assertThat(rules.accepts(gd, playerId, restriction, castFrom(withForetell, Zone.EXILE))).isFalse();
        }

        @Test
        @DisplayName("Disturb-or-instant mana pays a spell cast with disturb but not the same card cast otherwise")
        void disturbOrInstantSorceryMana() {
            ManaRestriction restriction = new ManaRestriction.DisturbOrInstantSorcery();
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd),
                    eq(playerId), any(), any(), eq(0))).thenReturn(false);

            assertThat(rules.accepts(gd, playerId, restriction,
                    castFrom(spell, Zone.GRAVEYARD, ManaPaidFor.CastMethod.DISTURB))).isTrue();
            assertThat(rules.accepts(gd, playerId, restriction, castFrom(spell, Zone.GRAVEYARD))).isFalse();
            assertThat(rules.accepts(gd, playerId, restriction, ManaPaidFor.foretell())).isFalse();
        }

        @Test
        @DisplayName("A cast in progress from a graveyard paying its flashback cost is judged as that cast")
        void castFactsReadTheCastInProgress() {
            gd.castSourcePlayerId = playerId;
            gd.castSource = new CastSource.Graveyard(playerId, spell.getId(), "permission", null, null);
            gd.announcedAlternativeCostId = HandAlternativeCost.Source.FLASHBACK.id();

            assertThat(ManaSpendRules.castFacts(gd, playerId, Zone.HAND))
                    .isEqualTo(new ManaPaidFor.CastFacts(Zone.GRAVEYARD, ManaPaidFor.CastMethod.FLASHBACK));

            gd.announcedAlternativeCostId = HandAlternativeCost.Source.DISTURB.id();
            assertThat(ManaSpendRules.castFacts(gd, playerId, null))
                    .isEqualTo(new ManaPaidFor.CastFacts(Zone.GRAVEYARD, ManaPaidFor.CastMethod.DISTURB));
        }

        @Test
        @DisplayName("With no cast in progress, the zone given, a commander cast or the hand is the cast's zone")
        void castFactsWithoutACastInProgress() {
            assertThat(ManaSpendRules.castFacts(gd, playerId, Zone.EXILE)).isEqualTo(
                    ManaPaidFor.CastFacts.from(Zone.EXILE));
            assertThat(ManaSpendRules.castFacts(gd, playerId, null)).isEqualTo(ManaPaidFor.CastFacts.HAND);

            gd.commandCastPlayerId = playerId;
            assertThat(ManaSpendRules.castFacts(gd, playerId, null)).isEqualTo(
                    ManaPaidFor.CastFacts.from(Zone.COMMAND));
        }

        @Test
        @DisplayName("A spell payment that doesn't say its zone accepts the mana the cast in progress meets")
        void acceptedForJudgesTheCastInProgress() {
            ManaRestriction graveyard = new ManaRestriction.GraveyardSpells();
            graveyard.applyTo(pool, ManaColor.COLORLESS, 1);

            assertThat(rules.acceptedForSpell(gd, playerId, spell)).isEmpty();

            gd.castSourcePlayerId = playerId;
            gd.castSource = new CastSource.Graveyard(playerId, spell.getId(), "permission", null, null);
            assertThat(rules.acceptedForSpell(gd, playerId, spell)).containsExactly(graveyard);
        }
    }

    @Nested
    @DisplayName("Riders that fire")
    class FiringRiders {

        @Test
        @DisplayName("A haste rider fires for a creature spell and not for a sorcery")
        void hasteFiresForCreatures() {
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, new ManaRider.Haste(null, true));

            spellHasTypes(CardType.CREATURE);
            assertThat(rules.firingForSpell(gd, playerId, spell)).containsExactly(new ManaRider.Haste(null, true));

            spellHasTypes(CardType.SORCERY);
            assertThat(rules.firingForSpell(gd, playerId, spell)).isEmpty();
        }

        @Test
        @DisplayName("A subtype haste rider fires only for a creature spell with that subtype")
        void subtypeHasteNeedsSubtype() {
            ManaRider dragonHaste = new ManaRider.Haste(CardSubtype.DRAGON, true);
            spellHasTypes(CardType.CREATURE);
            when(gameQueryService.cardHasSubtype(spell, CardSubtype.DRAGON, gd, playerId)).thenReturn(false);

            assertThat(rules.firesForSpell(gd, playerId, spell, dragonHaste)).isFalse();
        }

        @Test
        @DisplayName("A red instant-or-sorcery copy rider fires only for a red instant or sorcery")
        void redCopyRiderNeedsRedInstantOrSorcery() {
            ManaRider redCopy = new ManaRider.Copy(ManaCopyRider.RED_INSTANT_OR_SORCERY_SPELL);
            spellHasTypes(CardType.INSTANT);
            when(gameQueryService.getEffectiveCardColors(gd, spell)).thenReturn(Set.of(CardColor.BLUE));

            assertThat(rules.firesForSpell(gd, playerId, spell, redCopy)).isFalse();

            when(gameQueryService.getEffectiveCardColors(gd, spell)).thenReturn(Set.of(CardColor.RED));
            assertThat(rules.firesForSpell(gd, playerId, spell, redCopy)).isTrue();
        }

        @Test
        @DisplayName("A non-Human counter rider doesn't fire for a Human creature spell")
        void nonHumanCounterSkipsHumans() {
            spellHasTypes(CardType.CREATURE);
            when(gameQueryService.cardHasSubtype(spell, CardSubtype.HUMAN, gd, playerId)).thenReturn(true);

            assertThat(rules.firesForSpell(gd, playerId, spell,
                    new ManaRider.AdditionalCounter(ManaRider.CounterSpells.NON_HUMAN_CREATURE))).isFalse();
        }

        @Test
        @DisplayName("Only a spell-or-ability copy rider fires for an ability, and none for a mana ability")
        void abilityFiresOnlySpellOrAbilityCopies() {
            ManaRider copy = new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY);
            pool.add(ManaColor.BLUE, 2);
            pool.addRider(ManaColor.BLUE, 1, copy);
            pool.addRider(ManaColor.BLUE, 1, new ManaRider.Riot());

            assertThat(ManaSpendRules.firingForAbility(pool, false)).containsExactly(copy);
            assertThat(ManaSpendRules.firingForAbility(pool, true)).isEmpty();
        }

        @Test
        @DisplayName("Spending firing riders first sets them on the pool and returns the previous ones")
        void spendFiringRidersFirstSetsPool() {
            ManaRider riot = new ManaRider.Riot();
            pool.add(ManaColor.GREEN, 1);
            pool.addRider(ManaColor.GREEN, 1, riot);
            spellHasTypes(CardType.CREATURE);

            assertThat(rules.spendFiringRidersFirst(gd, playerId, spell)).isEmpty();
            assertThat(pool.getFiringRiders()).containsExactly(riot);
        }
    }

    @Nested
    @DisplayName("Applying the riders of spent mana")
    class ApplyingRiders {

        @Test
        @DisplayName("Each spent unit of counter mana gives the creature spell one more counter")
        void eachCounterUnitAddsOneCounter() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell,
                    spent(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.CREATURE), 2));

            assertThat(gd.spellAdditionalEnterCounters).containsEntry(spell.getId(), 2);
        }

        @Test
        @DisplayName("Haste mana with no duration grants lasting haste; riot mana grants riot")
        void hasteAndRiotMarkTheSpell() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.Haste(null, false), 1));
            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.Riot(), 1));

            assertThat(gd.spellsGrantedHasteOnEntry).contains(spell.getId());
            assertThat(gd.spellsGrantedPermanentHasteOnEntry).contains(spell.getId());
            assertThat(gd.spellsGrantedRiotOnEntry).contains(spell.getId());
        }

        @Test
        @DisplayName("Instant-or-sorcery can't-be-countered mana doesn't make a creature spell uncounterable")
        void uncounterableRiderNeedsInstantOrSorcery() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CantBeCountered(true), 1));
            assertThat(gd.spellsMadeUncounterable).doesNotContain(spell.getId());

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CantBeCountered(false), 1));
            assertThat(gd.spellsMadeUncounterable).contains(spell.getId());
        }

        @Test
        @DisplayName("Commander counter mana spent on a card that isn't its caster's commander does nothing")
        void commanderCountersNeedOwnCommander() {
            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CommanderCounters(), 3));

            assertThat(gd.spellAdditionalEnterCounters).doesNotContainKey(spell.getId());
        }

        @Test
        @DisplayName("Commander counter mana gives a counter per unit per command-zone cast, the cast that paid it included")
        void commanderCountersCountCommandZoneCastsIncludingThisOne() {
            gd.playerCommanders.put(playerId, List.of(spell));
            gd.commanderTaxByCardId.put(spell.getId(), 4);

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CommanderCounters(), 1));

            assertThat(gd.spellAdditionalEnterCounters).containsEntry(spell.getId(), 2);
        }
    }

    @Nested
    @DisplayName("Artifact, Powerstone and Myr restricted mana")
    class ArtifactRestrictedMana {

        private final Card artifactCard = new Card();
        private final Permanent artifact = new Permanent(artifactCard);
        private final Permanent creature = new Permanent(new Card());

        private void spellIsArtifact(boolean artifactSpell) {
            CardPredicate artifactType = new CardTypePredicate(CardType.ARTIFACT);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(artifactType), any(),
                    eq(gd), eq(playerId), any(), any(), eq(0))).thenReturn(artifactSpell);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(spell),
                    eq(new CardNotPredicate(artifactType)), any(), eq(gd), eq(playerId), any(), any(), eq(0)))
                    .thenReturn(!artifactSpell);
        }

        private void artifactPermanentIs(Permanent permanent, boolean isArtifact) {
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(permanent), any()))
                    .thenReturn(isArtifact);
        }

        @Test
        @DisplayName("Artifact-spell-only mana pays an artifact spell but not a nonartifact spell or any ability")
        void artifactSpellOnlyMana() {
            ManaRestriction artifactSpells = new ManaRestriction.ArtifactSpellsOnly();
            spellIsArtifact(true);
            artifactPermanentIs(artifact, true);

            assertThat(rules.accepts(gd, playerId, artifactSpells, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, artifactSpells,
                    ManaPaidFor.ability(artifact, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, artifactSpells, new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("Mana for abilities of artifacts pays an artifact permanent's ability, not an artifact card's")
        void artifactAbilityManaNeedsPermanent() {
            ManaRestriction artifactAbilities = new ManaRestriction.ArtifactAbilities();
            artifactPermanentIs(artifact, true);
            artifactPermanentIs(creature, false);

            assertThat(rules.accepts(gd, playerId, artifactAbilities,
                    ManaPaidFor.ability(artifact, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, artifactAbilities,
                    ManaPaidFor.ability(creature, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, artifactAbilities,
                    new ManaPaidFor.Ability(artifactCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, artifactAbilities, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Mana for abilities of artifact sources also pays an artifact card's ability off the battlefield")
        void artifactSourceAbilityManaPaysCardAbility() {
            ManaRestriction artifactSources = new ManaRestriction.ArtifactAbilities(true);
            Card nonartifactCard = new Card();
            when(predicateEvaluationService.matchesCardPredicate(artifactCard, new CardTypePredicate(CardType.ARTIFACT),
                    null, gd, playerId)).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(nonartifactCard,
                    new CardTypePredicate(CardType.ARTIFACT), null, gd, playerId)).thenReturn(false);
            when(predicateEvaluationService.matchesPermanentPredicate(gd, artifact, new PermanentIsArtifactPredicate()))
                    .thenReturn(true);

            assertThat(rules.accepts(gd, playerId, artifactSources,
                    new ManaPaidFor.Ability(artifactCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, artifactSources,
                    new ManaPaidFor.Ability(nonartifactCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, artifactSources,
                    ManaPaidFor.ability(artifact, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
        }

        @Test
        @DisplayName("Artifact spell or artifact ability mana pays both, but no other spell")
        void artifactSpellOrArtifactAbilityMana() {
            ManaRestriction artifactOnly = new ManaRestriction.ArtifactSpells();
            spellIsArtifact(false);
            artifactPermanentIs(artifact, true);

            assertThat(rules.accepts(gd, playerId, artifactOnly,
                    ManaPaidFor.ability(artifact, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, artifactOnly, new ManaPaidFor.Spell(spell))).isFalse();
            assertThat(rules.accepts(gd, playerId, artifactOnly, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Artifact spell or ability mana pays any activated ability, but not a special action")
        void artifactSpellOrAnyAbilityMana() {
            ManaRestriction optimizer = new ManaRestriction.ArtifactSpellsOrAbilities();

            assertThat(rules.accepts(gd, playerId, optimizer,
                    ManaPaidFor.ability(creature, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, optimizer, new ManaPaidFor.SpecialAction())).isFalse();
            assertThat(rules.accepts(gd, playerId, optimizer, new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("Powerstone mana pays an artifact spell, any ability, a special action and a resolution cost")
        void powerstoneManaPaysAllButNonartifactSpells() {
            ManaRestriction powerstone = new ManaRestriction.NonartifactSpellsProhibited();
            spellIsArtifact(true);

            assertThat(rules.accepts(gd, playerId, powerstone, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, powerstone,
                    ManaPaidFor.ability(creature, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, powerstone, new ManaPaidFor.SpecialAction())).isTrue();
            assertThat(rules.accepts(gd, playerId, powerstone, new ManaPaidFor.ResolutionCost())).isTrue();
        }

        @Test
        @DisplayName("Powerstone mana can't pay a nonartifact spell")
        void powerstoneManaRejectsNonartifactSpell() {
            spellIsArtifact(false);

            assertThat(rules.accepts(gd, playerId, new ManaRestriction.NonartifactSpellsProhibited(),
                    new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Myr mana pays a Myr spell and a Myr permanent's ability, not a Myr card's ability")
        void myrMana() {
            ManaRestriction myr = new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR);
            Card myrCard = new Card();
            Permanent myrPermanent = new Permanent(myrCard);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), any(), any(), eq(gd), eq(playerId),
                    any(), any(), eq(0))).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(myrPermanent), any()))
                    .thenReturn(true);

            assertThat(rules.accepts(gd, playerId, myr, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, myr,
                    ManaPaidFor.ability(myrPermanent, ManaPaidFor.AbilityKind.ACTIVATED))).isTrue();
            assertThat(rules.accepts(gd, playerId, myr,
                    new ManaPaidFor.Ability(myrCard, null, ManaPaidFor.AbilityKind.ACTIVATED))).isFalse();
            assertThat(rules.accepts(gd, playerId, myr, new ManaPaidFor.ResolutionCost())).isFalse();
        }
    }

    @Nested
    @DisplayName("Spending permissions a payment has")
    class SpendingPermissions {

        private static final ManaSpendPermissions AS_THOUGH_ANY_COLOR =
                ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR);

        @Test
        @DisplayName("The payer's own permissions apply to every payment")
        void payerPermissionsApplyToEveryPayment() {
            when(gameQueryService.canSpendWhiteManaAsRed(gd, playerId)).thenReturn(true);
            when(gameQueryService.canSpendManaAsAnyColor(gd, playerId)).thenReturn(true);
            ManaSpendPermissions expected = new ManaSpendPermissions(true, false, false,
                    AnyManaSpending.AS_THOUGH_ANY_COLOR, false, false);

            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.Spell(spell))).isEqualTo(expected);
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.ResolutionCost())).isEqualTo(expected);
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.SpecialAction())).isEqualTo(expected);
        }

        @Test
        @DisplayName("Celestial Dawn's and False Dawn's permissions come from the payer")
        void whitePermissions() {
            when(gameQueryService.canSpendWhiteManaAsAnyColor(gd, playerId)).thenReturn(true);
            when(gameQueryService.canSpendWhiteManaAsAnyColorWithoutRestriction(gd, playerId)).thenReturn(true);

            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.ResolutionCost())).isEqualTo(
                    new ManaSpendPermissions(false, true, true, AnyManaSpending.NONE, false, false));
        }

        @Test
        @DisplayName("A permission to cast spells like it applies to the spell's payment only")
        void spellPermissionAppliesOnlyToSpell() {
            when(castingPermissionService.canSpendManaAsAnyColorToCastFromBattlefield(gd, playerId, spell))
                    .thenReturn(true);

            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.Spell(spell))).isEqualTo(AS_THOUGH_ANY_COLOR);
            assertThat(rules.permissionsFor(gd, playerId,
                    new ManaPaidFor.Ability(spell, null, ManaPaidFor.AbilityKind.ACTIVATED))).isEqualTo(
                    ManaSpendPermissions.NONE);
        }

        @Test
        @DisplayName("A card's perpetual permission applies to casting it")
        void perpetualPermission() {
            gd.perpetualAnyColorManaForCastCardIds.add(spell.getId());

            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.Spell(spell))).isEqualTo(AS_THOUGH_ANY_COLOR);
        }

        @Test
        @DisplayName("A source's permissions for its activated abilities apply to that ability, not a special action")
        void abilityPermissions() {
            Permanent source = new Permanent(new Card());
            ActivatedAbility ability = new ActivatedAbility(false, "{U}", List.of(), "test");
            when(gameQueryService.canSpendBlueManaAsAnyColorForActivatedAbilities(gd, source)).thenReturn(true);
            when(gameQueryService.canSpendManaAsAnyColorForActivatedAbilities(gd, source, ability)).thenReturn(true);

            assertThat(rules.permissionsFor(gd, playerId, ManaPaidFor.ability(source, ability))).isEqualTo(
                    new ManaSpendPermissions(false, false, false, AnyManaSpending.AS_THOUGH_ANY_COLOR, false, true));
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.SpecialAction())).isEqualTo(
                    ManaSpendPermissions.NONE);
        }

        @Test
        @DisplayName("The permissions a cast is given apply to its spell's payments until they are put back")
        void castPermissions() {
            ManaSpendPermissions previous = rules.allowForCast(gd, playerId, ManaSpendPermissions.snowManaAsAnyColor());

            assertThat(previous).isNull();
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.Spell(spell))).isEqualTo(
                    ManaSpendPermissions.snowManaAsAnyColor());
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.ResolutionCost())).isEqualTo(
                    ManaSpendPermissions.NONE);

            ManaSpendRules.restoreCastPermissions(gd, playerId, previous);
            assertThat(rules.permissionsFor(gd, playerId, new ManaPaidFor.Spell(spell))).isEqualTo(
                    ManaSpendPermissions.NONE);
        }

        @Test
        @DisplayName("Opening a payment opens its permissions, and a context for it carries them")
        void openPaymentAndContextCarryPermissions() {
            when(gameQueryService.canSpendWhiteManaAsRed(gd, playerId)).thenReturn(true);
            ManaPaidFor resolution = new ManaPaidFor.ResolutionCost();

            rules.openPayment(gd, playerId, pool, resolution);

            assertThat(pool.getOpenPermissions().whiteAsRed()).isTrue();
            assertThat(rules.contextFor(gd, playerId, resolution).permissions().whiteAsRed()).isTrue();
        }

        @Test
        @DisplayName("Opening only permissions keeps the restricted mana the open payment judged")
        void openPermissionsKeepsAcceptance() {
            when(gameQueryService.canSpendWhiteManaAsRed(gd, playerId)).thenReturn(true);
            pool.openPayment(new ManaPool.OpenPayment(Set.of(new ManaRestriction.Abilities()), null));

            rules.openPermissions(gd, playerId, pool, new ManaPaidFor.SpecialAction());

            assertThat(pool.getOpenPayment().accepted()).containsExactly(new ManaRestriction.Abilities());
            assertThat(pool.getOpenPermissions().whiteAsRed()).isTrue();
        }

        @Test
        @DisplayName("A payment opened on a copy leaves the pool as it is, and nothing to open leaves the pool itself")
        void withPaymentOpen() {
            ManaPaidFor resolution = new ManaPaidFor.ResolutionCost();

            assertThat(rules.withPaymentOpen(gd, playerId, pool, resolution, ManaSpendPermissions.NONE))
                    .isSameAs(pool);

            ManaPool opened = rules.withPaymentOpen(gd, playerId, pool, resolution,
                    ManaSpendPermissions.blueManaAsAnyColor());

            assertThat(opened).isNotSameAs(pool);
            assertThat(opened.getOpenPermissions()).isEqualTo(ManaSpendPermissions.blueManaAsAnyColor());
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("A payment made with permissions sees them as well as the open payment's, which come back after")
        void withPermissionsAddsToTheOpenPayment() {
            when(gameQueryService.canSpendWhiteManaAsRed(gd, playerId)).thenReturn(true);
            ManaPool.OpenPayment open = new ManaPool.OpenPayment(Set.of(new ManaRestriction.Abilities()),
                    ManaSpendPermissions.blueManaAsAnyColor());
            pool.openPayment(open);

            ManaPool.OpenPayment during = rules.withPermissions(gd, playerId, pool, new ManaPaidFor.ResolutionCost(),
                    pool::getOpenPayment);

            assertThat(during.accepted()).containsExactly(new ManaRestriction.Abilities());
            assertThat(during.permissions()).isEqualTo(
                    new ManaSpendPermissions(true, false, false, AnyManaSpending.NONE, false, true));
            assertThat(pool.getOpenPayment()).isSameAs(open);
        }

        @Test
        @DisplayName("With no payment open, a payment made with permissions judges restricted mana by what it pays for")
        void withPermissionsWithNothingOpen() {
            when(gameQueryService.canSpendWhiteManaAsRed(gd, playerId)).thenReturn(true);

            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.RED, 1);

            ManaPool.OpenPayment during = rules.withPermissions(gd, playerId, pool, new ManaPaidFor.ResolutionCost(),
                    pool::getOpenPayment);

            assertThat(during.accepted()).containsExactly(new ManaRestriction.SpellsProhibited());
            assertThat(during.spell()).isFalse();
            assertThat(during.permissions().whiteAsRed()).isTrue();
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("The open payment comes back even when the payment fails")
        void withPermissionsRestoresOnFailure() {
            Runnable failing = () -> {
                throw new IllegalStateException("Not enough mana");
            };

            assertThatThrownBy(() -> rules.withPermissions(gd, playerId, pool,
                    new ManaPaidFor.ResolutionCost(), failing)).isInstanceOf(IllegalStateException.class);

            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("Without rules, or without a pool, the payment runs as it is")
        void withPermissionsWithoutRulesOrPool() {
            assertThat(ManaSpendRules.withPermissions(null, gd, playerId, pool, new ManaPaidFor.ResolutionCost(),
                    pool::getOpenPayment)).isNull();
            assertThat(rules.withPermissions(gd, playerId, null, new ManaPaidFor.ResolutionCost(), () -> true)).isTrue();
            assertThat(ManaSpendRules.openedForQuestion(null, gd, playerId, pool, new ManaPaidFor.ResolutionCost()))
                    .isSameAs(pool);
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("A pool built for one question keeps the permissions opened on it")
        void openedForQuestionKeepsPermissions() {
            when(gameQueryService.canSpendManaAsAnyColor(gd, playerId)).thenReturn(true);

            ManaPool question = rules.openedForQuestion(gd, playerId, new ManaPool(pool), new ManaPaidFor.ResolutionCost());

            assertThat(question.getOpenPermissions()).isEqualTo(AS_THOUGH_ANY_COLOR);
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("Adding a spell's permissions returns the payment open before")
        void addPermissionsReturnsThePreviousPayment() {
            gd.perpetualAnyColorManaForCastCardIds.add(spell.getId());

            ManaPool.OpenPayment previous = rules.addPermissions(gd, playerId, pool, new ManaPaidFor.Spell(spell));

            assertThat(previous).isNull();
            assertThat(pool.getOpenPermissions()).isEqualTo(AS_THOUGH_ANY_COLOR);
        }
    }
}
