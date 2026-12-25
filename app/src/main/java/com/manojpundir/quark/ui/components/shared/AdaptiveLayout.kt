/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package com.manojpundir.quark.ui.components.shared

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.manojpundir.quark.ui.theme.Dimensions
import com.manojpundir.quark.ui.utils.LocalWindowSizeClass
import com.manojpundir.quark.ui.utils.quarkWindowDpSize
import com.manojpundir.quark.ui.utils.isExpandedWidth
import com.manojpundir.quark.ui.utils.isMediumWidth

/** Widest a single column of rows grows, so it stays readable on a tablet or an unfolded foldable. */
val QuarkMaxContentWidth: Dp = 720.dp

private val MinLaneItemWidth = 240.dp
private val MinHeroArtworkSize = 180.dp
private val MaxHeroArtworkSize = 240.dp
private const val HERO_ARTWORK_FRACTION = 0.55f

/**
 * Width available to an adaptive section, measured from the window rather than the display so
 * split-screen and freeform windows lay out like the narrow devices they behave as.
 */
@Composable
fun quarkWindowWidth(): Dp = quarkWindowDpSize().width

/**
 * Width of one card in a horizontally scrolling lane of wide items: fills a phone with [peek] of
 * the next card showing, and stops growing at [maxWidth] on wider windows.
 */
@Composable
fun quarkLaneItemWidth(
    maxWidth: Dp,
    peek: Dp = 40.dp,
): Dp = quarkLaneItemWidthFor(quarkWindowWidth(), maxWidth, peek)

fun quarkLaneItemWidthFor(
    windowWidth: Dp,
    maxWidth: Dp,
    peek: Dp,
): Dp = (windowWidth - Dimensions.ContentPaddingHorizontal * 2 - peek).coerceIn(MinLaneItemWidth, maxWidth)

@Composable
fun quarkGridColumns(
    compact: Int,
    medium: Int,
    expanded: Int,
): Int {
    val windowSizeClass = LocalWindowSizeClass.current
    return when {
        windowSizeClass.isExpandedWidth -> expanded
        windowSizeClass.isMediumWidth -> medium
        else -> compact
    }
}

@Composable
fun quarkGridCellWidth(
    columns: Int,
    gap: Dp = Dimensions.ItemSpacing,
): Dp = quarkGridCellWidthFor(quarkWindowWidth(), columns, gap)

fun quarkGridCellWidthFor(
    windowWidth: Dp,
    columns: Int,
    gap: Dp,
): Dp = (windowWidth - Dimensions.ContentPaddingHorizontal * 2 - gap * (columns - 1)) / columns

/**
 * Artwork size for a collection or artist header: over half a phone, capped on wider windows so a
 * tablet header stays a header rather than a poster.
 */
@Composable
fun quarkHeroArtworkSize(): Dp = quarkHeroArtworkSizeFor(quarkWindowWidth())

fun quarkHeroArtworkSizeFor(windowWidth: Dp): Dp = (windowWidth * HERO_ARTWORK_FRACTION).coerceIn(MinHeroArtworkSize, MaxHeroArtworkSize)
