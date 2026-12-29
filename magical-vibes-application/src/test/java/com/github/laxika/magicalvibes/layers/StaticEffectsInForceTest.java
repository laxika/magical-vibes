package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AlexiosDeimosOfKosmos;
import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.a.AshlingTheLimitless;
import com.github.laxika.magicalvibes.cards.b.BloodSun;
import com.github.laxika.magicalvibes.cards.c.CloudspireCaptain;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.e.EidolonOfRhetoric;
import com.github.laxika.magicalvibes.cards.f.FalkenrathGorger;
import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HenzieToolboxTorre;
import com.github.laxika.magicalvibes.cards.h.HuntingVelociraptor;
import com.github.laxika.magicalvibes.cards.k.KunorosHoundOfAthreos;
import com.github.laxika.magicalvibes.cards.l.LierDiscipleOfTheDrowned;
import com.github.laxika.magicalvibes.cards.p.PhantomWarrior;
import com.github.laxika.magicalvibes.cards.p.PhyrexianRevoker;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SilverFurMaster;
import com.github.laxika.magicalvibes.cards.s.SkySkiff;
import com.github.laxika.magicalvibes.cards.s.SwarmIntelligence;
import com.github.laxika.magicalvibes.cards.t.TitaniasSong;
import com.github.laxika.magicalvibes.cards.t.TwinningStaff;
import com.github.laxika.magicalvibes.cards.v.ValiantEmberkin;
import com.github.laxika.magicalvibes.cards.y.YevaNaturesHerald;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A static ability is in force only while its permanent has it (CR 604.2), whichever rule reads it. */
@CardUsed({AirElemental.class, AlexiosDeimosOfKosmos.class, AshayaSoulOfTheWild.class, AshlingTheLimitless.class,
        BloodSun.class, CloudspireCaptain.class, CounselOfTheSoratami.class, EidolonOfRhetoric.class,
        FalkenrathGorger.class, Frogify.class, GrizzlyBears.class, HenzieToolboxTorre.class,
        HuntingVelociraptor.class, KunorosHoundOfAthreos.class, LierDiscipleOfTheDrowned.class, PhantomWarrior.class,
        PhyrexianRevoker.class, ProdigalPyromancer.class, Shock.class, SilverFurMaster.class, SkySkiff.class,
        SwarmIntelligence.class, TitaniasSong.class, TwinningStaff.class, ValiantEmberkin.class,
        YevaNaturesHerald.class})
class StaticEffectsInForceTest extends BaseCardTest {

    private List<HandAlternativeCost.Source> offered(Card card) {
        return gqs.handAlternativeCosts(gd, player1.getId(), card, null).stream()
                .map(HandAlternativeCost::source).toList();
    }

    private void frogify(Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Frogify());
        aura.setAttachedTo(creature.getId());
    }

    /** Nontoken creatures are lands, and lands lose all abilities except mana abilities. */
    private void creaturesAreLandsWithoutAbilities(Player player) {
        harness.addToBattlefield(player, new AshayaSoulOfTheWild());
        harness.addToBattlefield(player, new BloodSun());
    }

    @Test
    @DisplayName("A permanent that lost its abilities to a static ability grants no evoke")
    void evokeGrantEndsWithTheAbility() {
        Permanent ashling = harness.addToBattlefieldAndReturn(player1, new AshlingTheLimitless());
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        assertThat(offered(elemental)).contains(HandAlternativeCost.Source.GRANTED_EVOKE);

        frogify(ashling);

        assertThat(offered(elemental)).doesNotContain(HandAlternativeCost.Source.GRANTED_EVOKE);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities grants no blitz")
    void blitzGrantEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new HenzieToolboxTorre());
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        assertThat(offered(elemental)).contains(HandAlternativeCost.Source.GRANTED_BLITZ);

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(offered(elemental)).doesNotContain(HandAlternativeCost.Source.GRANTED_BLITZ);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities grants no prowl")
    void prowlGrantEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new HuntingVelociraptor());
        HuntingVelociraptor dinosaur = new HuntingVelociraptor();
        harness.setHand(player1, List.of(dinosaur));
        assertThat(offered(dinosaur)).contains(HandAlternativeCost.Source.GRANTED_PROWL);

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(offered(dinosaur)).doesNotContain(HandAlternativeCost.Source.GRANTED_PROWL);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities grants no madness")
    void madnessGrantEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new FalkenrathGorger());
        FalkenrathGorger vampire = new FalkenrathGorger();
        assertThat(gqs.findGrantedMadnessCost(gd, player1.getId(), vampire)).isPresent();

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(gqs.findGrantedMadnessCost(gd, player1.getId(), vampire)).isEmpty();
    }

    @Test
    @DisplayName("An artifact that lost its abilities to a static ability adds no copies")
    void spellCopyReplacementEndsWithTheAbility() {
        harness.addToBattlefield(player1, new TwinningStaff());
        harness.addToBattlefield(player2, new TitaniasSong());
        harness.addToBattlefield(player1, new SwarmIntelligence());
        harness.setHand(player1, List.of(new CounselOfTheSoratami()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(1);
    }

    @Test
    @DisplayName("A creature that lost its abilities to a static ability doubles no becomes-the-target triggers")
    void targetTriggerDoublingEndsWithTheAbility() {
        Permanent emberkin = harness.addToBattlefieldAndReturn(player1, new ValiantEmberkin());
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        assertThat(additionalTargetTriggers(elemental)).isEqualTo(1);

        frogify(emberkin);

        assertThat(additionalTargetTriggers(elemental)).isZero();
    }

    private int additionalTargetTriggers(Permanent creature) {
        return gqs.countAdditionalTriggeredAbilityTriggersForAllyCreatureBecomesTarget(
                gd, player1.getId(), creature, creature);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities can be sacrificed")
    void sacrificeRestrictionEndsWithNonManaAbilities() {
        Permanent alexios = harness.addToBattlefieldAndReturn(player1, new AlexiosDeimosOfKosmos());
        assertThat(gqs.cantBeSacrificed(gd, alexios)).isTrue();

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(gqs.cantBeSacrificed(gd, alexios)).isFalse();
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities can be blocked")
    void evasionEndsWithNonManaAbilities() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new PhantomWarrior());
        assertThat(gqs.hasCantBeBlocked(gd, warrior)).isTrue();

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(gqs.hasCantBeBlocked(gd, warrior)).isFalse();
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities crews with its own power only")
    void crewBonusEndsWithNonManaAbilities() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new SkySkiff());
        Permanent captain = harness.addToBattlefieldAndReturn(player1, new CloudspireCaptain());
        int power = gqs.getEffectivePower(gd, captain);
        assertThat(gqs.getEffectivePowerForCrewOrSaddle(gd, vehicle, captain, true)).isEqualTo(power + 2);

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(gqs.getEffectivePowerForCrewOrSaddle(gd, vehicle, captain, true))
                .isEqualTo(gqs.getEffectivePower(gd, captain));
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities keeps nothing in the graveyard")
    void entryRestrictionEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new KunorosHoundOfAthreos());
        AirElemental elemental = new AirElemental();
        assertThat(gqs.isCardBlockedFromEnteringFromZone(gd, elemental, Zone.GRAVEYARD)).isTrue();

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(gqs.isCardBlockedFromEnteringFromZone(gd, elemental, Zone.GRAVEYARD)).isFalse();
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities doesn't limit the spells cast each turn")
    void spellLimitEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new EidolonOfRhetoric());
        creaturesAreLandsWithoutAbilities(player1);
        TurnHistoryFixtures.castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities lets no spell be cast as though it had flash")
    void flashGrantEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new YevaNaturesHerald());
        creaturesAreLandsWithoutAbilities(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities doesn't stop the abilities of the named card")
    void nameLockEndsWithNonManaAbilities() {
        Permanent revoker = harness.addToBattlefieldAndReturn(player1, new PhyrexianRevoker());
        revoker.setChosenName("Prodigal Pyromancer");
        addCreatureReady(player2, new ProdigalPyromancer());
        creaturesAreLandsWithoutAbilities(player1);

        harness.activateAbility(player2, 0, null, player1.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities gives graveyard cards no flashback")
    void flashbackGrantEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new LierDiscipleOfTheDrowned());
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        assertThat(harness.getCastingPermissionService().graveyardCastPermissions(gd, player1.getId(), shock))
                .isNotEmpty();

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(harness.getCastingPermissionService().graveyardCastPermissions(gd, player1.getId(), shock))
                .isEmpty();
    }

    @Test
    @DisplayName("A creature land that lost all abilities except mana abilities makes ninjutsu no cheaper")
    void ninjutsuReductionEndsWithNonManaAbilities() {
        harness.addToBattlefield(player1, new SilverFurMaster());
        assertThat(harness.getCastingCostService().getNinjutsuAbilityCostReduction(gd, player1.getId())).isEqualTo(1);

        creaturesAreLandsWithoutAbilities(player1);

        assertThat(harness.getCastingCostService().getNinjutsuAbilityCostReduction(gd, player1.getId())).isZero();
    }

    @Test
    @DisplayName("A face-down creature lets no spell be cast as though it had flash")
    void faceDownPermanentGrantsNoFlash() {
        harness.addToBattlefieldAndReturn(player1, new YevaNaturesHerald()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("A face-down creature makes ninjutsu no cheaper")
    void faceDownPermanentReducesNoNinjutsuCost() {
        harness.addToBattlefieldAndReturn(player1, new SilverFurMaster()).setFaceDown(2, 2, Set.of(CardType.CREATURE));

        assertThat(harness.getCastingCostService().getNinjutsuAbilityCostReduction(gd, player1.getId())).isZero();
    }
}
