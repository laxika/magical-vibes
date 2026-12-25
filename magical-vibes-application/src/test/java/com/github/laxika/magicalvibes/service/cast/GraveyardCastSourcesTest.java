package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.a.AppealAuthority;
import com.github.laxika.magicalvibes.cards.e.ExplorationBroodship;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LurrusOfTheDreamDen;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which cards of a graveyard are judged for casts at all ({@link CastingPermissionService#cardsWithPossibleGraveyardCasts}): never
 * leaving out one that can be cast.
 */
@DisplayName("A graveyard card is judged for casts only while something could allow one")
class GraveyardCastSourcesTest extends BaseCardTest {

    private Set<UUID> judged() {
        return GameTestEngineContext.get().getBean(CastingPermissionService.class)
                .cardsWithPossibleGraveyardCasts(gd, player1.getId());
    }

    @Test
    @DisplayName("None while neither the cards nor the board could allow a cast")
    void noneWithoutASource() {
        harness.addToBattlefield(player1, new GloriousAnthem());
        assertThat(judged()).isEmpty();

        harness.setGraveyard(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new ThinkTwice()));
        assertThat(judged()).isEmpty();
    }

    @Test
    @DisplayName("Only the card with a graveyard cast of its own, on its other half too")
    void onlyACardWithItsOwnCast() {
        Card thinkTwice = new ThinkTwice();
        Card appeal = new AppealAuthority();
        harness.setGraveyard(player1, List.of(new Forest(), thinkTwice, new GrizzlyBears(), appeal));

        assertThat(judged()).containsExactlyInAnyOrder(thinkTwice.getId(), appeal.getId());
    }

    @Test
    @DisplayName("Only the card an effect gives flashback")
    void onlyACardWithAGrant() {
        Card giant = new HillGiant();
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), giant));
        CardEffect flashback = GrantedCardAbilityEffect.of(GrantedCardAbilityEffect.Ability.FLASHBACK);
        gd.addFloatingEffect(FloatingContinuousEffect.onCard(null, null, player1.getId(), flashback, giant.getId(),
                Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN));

        assertThat(judged()).containsExactly(giant.getId());
    }

    @Test
    @DisplayName("Every card while a permanent's static ability allows casts, also one that depends on a condition")
    void allWithAPermanentsAbility() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HillGiant()));
        harness.addToBattlefield(player1, new LurrusOfTheDreamDen());
        assertThat(judged()).hasSize(2);

        gd.playerBattlefields.get(player1.getId()).clear();
        assertThat(judged()).isEmpty();

        harness.addToBattlefield(player1, new ExplorationBroodship());
        assertThat(judged()).hasSize(2);
    }
}
