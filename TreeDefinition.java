package com.bicbiomecraft.data;

public record TreeDefinition(
    String id,
    String displayName,
    String[] consolidatedFrom,
    String logBlockId,
    String leafBlockId,
    String saplingId,
    String hugeSaplingId,
    int minHeight,
    int maxHeight,
    int leafRadius,
    TreeShape shape,
    boolean hasVines,
    float branchChance
) {}
