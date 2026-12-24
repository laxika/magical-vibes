package com.github.laxika.magicalvibes.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
@InCopies(value = InCopies.Treatment.SHARED, why = "Never changed once made.")
public class Player {

    private final UUID id;
    private final String username;
}
