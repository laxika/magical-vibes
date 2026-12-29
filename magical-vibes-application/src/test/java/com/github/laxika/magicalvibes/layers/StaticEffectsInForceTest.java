package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.a.AshlingTheLimitless;
import com.github.laxika.magicalvibes.cards.b.BloodSun;
import com.github.laxika.magicalvibes.cards.f.FalkenrathGorger;
import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.h.HenzieToolboxTorre;
import com.github.laxika.magicalvibes.cards.h.HuntingVelociraptor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A static ability is in force only while its permanent has it (CR 604.2), whichever rule reads it. */
@CardUsed({AirElemental.class, AshayaSoulOfTheWild.class, AshlingTheLimitless.class, BloodSun.class,
        FalkenrathGorger.class, Frogify.class, HenzieToolboxTorre.class, HuntingVelociraptor.class})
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
}
