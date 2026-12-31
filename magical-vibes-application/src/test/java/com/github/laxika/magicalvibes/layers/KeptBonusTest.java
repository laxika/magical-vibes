package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KothOfTheHammer;
import com.github.laxika.magicalvibes.cards.o.OmnathLocusOfMana;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDamagedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The finished board keeps each permanent's finished bonus while the fingerprint covers all it reads. What the
 * fingerprint leaves out has to be read again on every query, from wherever an ability reads it.
 */
@CardUsed({GloriousAnthem.class, GrizzlyBears.class, KothOfTheHammer.class, OmnathLocusOfMana.class})
class KeptBonusTest extends BaseCardTest {

    private static final StaticBoostEffect DAMAGED_CREATURES_GET_BIGGER = new StaticBoostEffect(1, 1,
            Subjects.creaturesYouControl(), new PermanentIsDamagedPredicate());

    private Permanent add(UUID playerId, Card card) {
        card.setOwnerId(playerId);
        Permanent permanent = new Permanent(card);
        permanent.setTimestamp(gd.nextTimestamp());
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    private static Card cardWith(CardEffect effect) {
        Card card = new GloriousAnthem();
        card.addStaticEffect(effect);
        return card;
    }

    private void giveEmblem(CardEffect effect) {
        gd.emblems.add(new Emblem(player1.getId(), List.of(effect), new KothOfTheHammer(), List.of(),
                gd.nextTimestamp()));
    }

    @Test
    @DisplayName("A boost for damaged creatures counts as soon as damage is marked")
    void damageIsReadAgain() {
        add(player1.getId(), cardWith(DAMAGED_CREATURES_GET_BIGGER));
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        int undamaged = gqs.getEffectivePower(gd, bears);

        bears.setMarkedDamage(1);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(undamaged + 1);
    }

    @Test
    @DisplayName("An emblem's boost for damaged creatures counts as soon as damage is marked")
    void anEmblemReadsDamageAgain() {
        giveEmblem(DAMAGED_CREATURES_GET_BIGGER);
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        bears.setMarkedDamage(1);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("A plane's boost for damaged creatures counts as soon as damage is marked")
    void aPlaneReadsDamageAgain() {
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(cardWith(DAMAGED_CREATURES_GET_BIGGER), gd.nextTimestamp()));
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        int undamaged = gqs.getEffectivePower(gd, bears);

        bears.setMarkedDamage(1);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(undamaged + 1);
    }

    @Test
    @DisplayName("A boost for having a creature with power 4 or greater follows another creature's power, which follows its controller's mana")
    void anotherCreaturesPowerIsReadAgain() {
        add(player1.getId(), new OmnathLocusOfMana());
        Permanent bears = add(player1.getId(), cardWithCondition());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    private static Card cardWithCondition() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(
                new ControlsPermanent(new PermanentPowerAtLeastPredicate(4)),
                new StaticBoostEffect(1, 1, Subjects.source())));
        return card;
    }

    @Test
    @DisplayName("A creature as large as its controller's unspent green mana changes with the mana")
    void unspentManaIsReadAgain() {
        Permanent omnath = add(player1.getId(), new OmnathLocusOfMana());
        assertThat(gqs.getEffectivePower(gd, omnath)).isEqualTo(1);

        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(gqs.getEffectivePower(gd, omnath)).isEqualTo(3);
    }

    @Test
    @DisplayName("A simulated game doesn't answer from the bonuses kept for the game it was copied from")
    void aCopiedGameKeepsItsOwn() {
        Permanent anthem = add(player1.getId(), new GloriousAnthem());
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);

        GameData copy = gd.simulationCopy();
        List<Permanent> copied = copy.playerBattlefields.get(player1.getId());
        Permanent copiedBears = copied.stream().filter(p -> p.getId().equals(bears.getId())).findFirst().orElseThrow();
        assertThat(copy.layeredBoardCache).isNull();
        assertThat(gqs.getEffectivePower(copy, copiedBears)).isEqualTo(3);
        copied.removeIf(p -> p.getId().equals(anthem.getId()));

        assertThat(gqs.getEffectivePower(copy, copiedBears)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Nobody can change a bonus others are given too")
    void aBonusCannotBeChanged() {
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        giveEmblem(DAMAGED_CREATURES_GET_BIGGER);

        assertThatThrownBy(() -> gqs.computeStaticBonus(gd, bears).keywords().add(Keyword.FLYING))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
