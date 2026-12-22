package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.l.LeoninBola;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuriokGlaivemaster.class, Arrest.class, BludgeonBrawl.class, DarksteelRelic.class, LeoninBola.class})
class AuriokGlaivemasterTest extends BaseCardTest {

    @Test
    @DisplayName("Without equipment, Auriok Glaivemaster is a 1/1 without first strike")
    void withoutEquipmentHasNoBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("With equipment attached, Auriok Glaivemaster gets +1/+1 and first strike")
    void withEquipmentHasBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        equipment.setAttachedTo(glaivemaster.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Equipment controlled by another player still equips Auriok Glaivemaster")
    void equipmentControlledByOpponentStillGrantsBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninBola());
        equipment.setAttachedTo(glaivemaster.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("When equipment is detached, Auriok Glaivemaster loses the bonus")
    void afterEquipmentDetachedLosesBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        equipment.setAttachedTo(glaivemaster.getId());

        equipment.setAttachedTo(null);

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Multiple equipment grant the bonus once until the last equipment detaches")
    void multipleEquipmentGrantBonusOnlyOnce() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        first.setAttachedTo(glaivemaster.getId());
        second.setAttachedTo(glaivemaster.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();

        first.setAttachedTo(null);

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();

        second.setAttachedTo(null);

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Equipping grants the bonus on resolution, and unattaching the Equipment as a cost ends it at once")
    void bonusFollowsEquipAndUnattachCost() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent bola = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        Permanent target = addCreatureReady(player2, new AuriokGlaivemaster());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, null, glaivemaster.getId());
        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        harness.passBothPriorities();

        assertThat(bola.getAttachedTo()).isEqualTo(glaivemaster.getId());
        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();

        harness.activateAbility(player1, 0, 0, null, target.getId());

        assertThat(bola.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("An Aura attached to Auriok Glaivemaster does not make it equipped")
    void auraDoesNotGrantBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Arrest());
        aura.setAttachedTo(glaivemaster.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("An attached artifact that Bludgeon Brawl made an Equipment grants the bonus")
    void artifactMadeEquipmentGrantsBonus() {
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent relic = harness.addToBattlefieldAndReturn(player1, new DarksteelRelic());
        relic.setAttachedTo(glaivemaster.getId());

        // Darksteel Relic has mana value 0, so Bludgeon Brawl itself adds no power.
        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Equipment attached to another creature does not grant the bonus")
    void equipmentOnAnotherCreatureDoesNotGrantBonus() {
        Permanent glaivemaster = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent other = addCreatureReady(player1, new AuriokGlaivemaster());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninBola());
        equipment.setAttachedTo(glaivemaster.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, other, Keyword.FIRST_STRIKE)).isFalse();

        equipment.setAttachedTo(other.getId());

        assertThat(gqs.getEffectivePower(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, glaivemaster)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, glaivemaster, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, other, Keyword.FIRST_STRIKE)).isTrue();
    }
}
