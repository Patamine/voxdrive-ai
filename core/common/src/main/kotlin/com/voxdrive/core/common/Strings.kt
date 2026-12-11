package com.voxdrive.core.common

fun String.normalizeForMatch(): String =
    lowercase()
        .replace('é', 'e')
        .replace('è', 'e')
        .replace('ê', 'e')
        .replace('ë', 'e')
        .replace('à', 'a')
        .replace('â', 'a')
        .replace('î', 'i')
        .replace('ï', 'i')
        .replace('ô', 'o')
        .replace('ö', 'o')
        .replace('û', 'u')
        .replace('ü', 'u')
        .replace('ç', 'c')
        .trim()

fun String.withoutDiacritics(): String = normalizeForMatch()
