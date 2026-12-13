package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.s.SoulTether;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WoodworkProdigySoulTether.class, SoulTether.class})
class WoodworkProdigySoulTetherTest extends BaseCardTest {

    @Test
    @DisplayName("Becomes prepared at the beginning of its controller's upkeep")
    void becomesPreparedOnUpkeep() {
        Permanent prodigy = addProdigy();

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(prodigy.isPrepared()).isTrue();
        assertThat(gd.findExiledCard(prodigy.getPreparedSpellCardId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger when it is already prepared")
    void noTriggerWhenAlreadyPrepared() {
        Permanent prodigy = addProdigy();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        UUID firstCopy = prodigy.getPreparedSpellCardId();

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(prodigy.getPreparedSpellCardId()).isEqualTo(firstCopy);
    }

    @Test
    @DisplayName("Does not become prepared on an opponent's upkeep")
    void notOnOpponentsUpkeep() {
        Permanent prodigy = addProdigy();

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(prodigy.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("Casting the prepared Soul Tether unprepares it and creates a Heartwood artifact token")
    void soulTetherCreatesHeartwood() {
        Permanent prodigy = addProdigy();
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castFromExile(player1, prodigy.getPreparedSpellCardId());
        assertThat(prodigy.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Heartwood").getCard().hasType(CardType.ARTIFACT)).isTrue();
    }

    private Permanent addProdigy() {
        Permanent prodigy = harness.addToBattlefieldAndReturn(player1, new WoodworkProdigySoulTether());
        prodigy.setSummoningSick(false);
        return prodigy;
    }
}
