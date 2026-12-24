package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.mockito.Mockito;

/** Reads what a mocked {@link PlayerInputService} was told to ask. */
public final class AskedChoices {

    private AskedChoices() {
    }

    /** The context of the last permanent choice begun on {@code playerInputService}, or {@code null} when none was. */
    public static PermanentChoiceContext lastPermanentChoiceContext(PlayerInputService playerInputService) {
        return Mockito.mockingDetails(playerInputService).getInvocations().stream()
                .flatMap(invocation -> java.util.Arrays.stream(invocation.getArguments()))
                .filter(PermanentChoiceContext.class::isInstance)
                .map(PermanentChoiceContext.class::cast)
                .reduce((earlier, later) -> later)
                .orElse(null);
    }
}
