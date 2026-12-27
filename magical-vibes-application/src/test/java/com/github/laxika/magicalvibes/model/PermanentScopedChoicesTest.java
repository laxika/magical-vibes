package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("What a permanent's abilities chose")
class PermanentScopedChoicesTest {

    private final Permanent permanent = new Permanent(new Card());

    @Test
    @DisplayName("A permanent whose abilities chose nothing has no choices, for its own abilities and for gained ones")
    void nothingChosen() {
        assertThat(permanent.ownChoices()).isSameAs(ScopedChoices.NONE);
        assertThat(permanent.choicesFor("gained")).isSameAs(ScopedChoices.NONE);
    }

    @Test
    @DisplayName("Its own abilities read their own choice, and gained abilities don't")
    void ownChoiceIsReadByOwnAbilitiesOnly() {
        permanent.updateOwnChoices(choices -> choices.withColor(CardColor.RED));

        assertThat(permanent.ownChoices().color()).isEqualTo(CardColor.RED);
        assertThat(permanent.choicesFor("gained")).isSameAs(ScopedChoices.NONE);
    }

    @Test
    @DisplayName("Gained abilities read the choice made for them, and its own abilities don't")
    void gainedChoiceIsReadByGainedAbilitiesOnly() {
        permanent.updateChoices("gained", choices -> choices.withColor(CardColor.BLUE));

        assertThat(permanent.choicesFor("gained").color()).isEqualTo(CardColor.BLUE);
        assertThat(permanent.ownChoices()).isSameAs(ScopedChoices.NONE);
    }
}
