package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Demystify;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SculptingSteel;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.StaticBonus;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArterialAlchemy.class, Demystify.class, GrizzlyBears.class, SculptingSteel.class})
class ArterialAlchemyTest extends BaseCardTest {

    private static final int BLOOD_ABILITY = 0;
    private static final int EQUIP_ABILITY = 1;

    @Test
    @DisplayName("Enters with one Blood token for each opponent")
    void createsBloodTokenForEachOpponent() {
        resolveAlchemy();

        List<Permanent> bloods = findPermanents(player1, "Blood");
        assertThat(bloods).hasSize(1);
        assertThat(bloods.getFirst().getCard().getType()).isEqualTo(CardType.ARTIFACT);
        assertThat(bloods.getFirst().getCard().getSubtypes()).contains(CardSubtype.BLOOD);
    }

    @Test
    @DisplayName("Blood tokens you control become Equipment with equip {2} and +2/+0")
    void bloodTokensGainEquipmentAbilities() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        StaticBonus bonus = gqs.computeStaticBonus(gd, blood);
        assertThat(bonus.grantedSubtypes()).contains(CardSubtype.EQUIPMENT);
        assertThat(bonus.grantedActivatedAbilities()).hasSize(1);
        assertThat(bonus.grantedActivatedAbilities().getFirst().getManaCost()).isEqualTo("{2}");

        blood.setAttachedTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Activating equip costs {2} and attaches the Blood token without tapping it")
    void equipAttachesBlood() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        equip(blood, bears);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(blood.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(blood.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("The granted equip ability can't target an opponent's creature")
    void equipCannotTargetOpponentsCreature() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(blood), EQUIP_ABILITY, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The granted equip ability can't be activated outside a main phase")
    void equipOnlyAtSorcerySpeed() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, indexOf(blood), EQUIP_ABILITY, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An attached Blood token keeps its own ability, and sacrificing it ends the bonus")
    void attachedBloodCanStillBeSacrificedToDraw() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        equip(blood, bears);
        harness.setHand(player1, List.of(new Demystify()));
        harness.setLibrary(player1, List.of(new SculptingSteel()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, indexOf(blood), BLOOD_ABILITY, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Blood");
        harness.assertInGraveyard(player1, "Demystify");
        harness.assertInHand(player1, "Sculpting Steel");
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Blood tokens become unattached and stay on the battlefield when Arterial Alchemy leaves")
    void bloodUnattachesWhenAlchemyLeaves() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        equip(blood, bears);
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Arterial Alchemy").getId());

        harness.assertInGraveyard(player1, "Arterial Alchemy");
        harness.assertOnBattlefield(player1, "Blood");
        assertThat(blood.getAttachedTo()).isNull();
        assertThat(gqs.hasEffectiveSubtype(gd, blood, CardSubtype.EQUIPMENT)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Two Arterial Alchemies give a creature equipped with one Blood token +4/+0")
    void multipleAlchemiesStack() {
        resolveAlchemy();
        harness.addToBattlefield(player1, new ArterialAlchemy());
        Permanent blood = findPermanents(player1, "Blood").getFirst();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        equip(blood, bears);

        assertThat(blood.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("A nontoken copy of a Blood token doesn't become Equipment")
    void nontokenBloodIsNotEquipment() {
        resolveAlchemy();
        Permanent blood = findPermanent(player1, "Blood");
        harness.setHand(player1, List.of(new SculptingSteel()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, blood.getId());

        Permanent copy = findPermanents(player1, "Blood").stream()
                .filter(permanent -> !permanent.getId().equals(blood.getId()))
                .findFirst().orElseThrow();
        assertThat(copy.getCard().isToken()).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, blood, CardSubtype.EQUIPMENT)).isTrue();

        assertThat(gqs.hasEffectiveSubtype(gd, copy, CardSubtype.EQUIPMENT)).isFalse();
        assertThat(gqs.computeStaticBonus(gd, copy).grantedActivatedAbilities()).isEmpty();
    }

    private void resolveAlchemy() {
        harness.setHand(player1, List.of(new ArterialAlchemy()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();
    }

    private void equip(Permanent blood, Permanent creature) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, indexOf(blood), EQUIP_ABILITY, null, creature.getId());
        harness.passBothPriorities();
    }

    private int indexOf(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
