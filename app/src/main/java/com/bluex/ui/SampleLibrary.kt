package com.bluex.ui

import com.bluex.data.model.Album
import com.bluex.data.model.Artist
import com.bluex.data.model.CoverColor
import com.bluex.data.model.Playlist
import com.bluex.data.model.Track

object SampleLibrary {
    val albums = listOf(
        Album("currents", "Currents", "Tame Impala", "2015", 13, "51 min", CoverColor.Moss),
        Album("random-access", "Random Access", "Daft Punk", "2013", 13, "74 min", CoverColor.Violet),
        Album("in-rainbows", "In Rainbows", "Radiohead", "2007", 10, "42 min", CoverColor.Blue),
        Album("hurry-up", "Hurry Up", "M83", "2011", 22, "73 min", CoverColor.Gold),
        Album("blonde", "Blonde", "Frank Ocean", "2016", 17, "60 min", CoverColor.Ember),
        Album("migration", "Migration", "Bonobo", "2017", 12, "62 min", CoverColor.Pine),
    )

    val tracks = listOf(
        Track("let-it-happen", "Let It Happen", "Tame Impala", "Currents", "7:47", color = CoverColor.Moss),
        Track("nangs", "Nangs", "Tame Impala", "Currents", "1:47", color = CoverColor.Moss),
        Track("the-moment", "The Moment", "Tame Impala", "Currents", "4:19", color = CoverColor.Moss),
        Track("yes-changing", "Yes I'm Changing", "Tame Impala", "Currents", "4:38", color = CoverColor.Moss),
        Track("midnight-city", "Midnight City", "M83", "Hurry Up, We're Dreaming", "4:06", color = CoverColor.Ember),
        Track("weird-fishes", "Weird Fishes", "Radiohead", "In Rainbows", "5:18", color = CoverColor.Blue),
    )

    val artists = listOf(
        Artist("radiohead", "Radiohead", 7, 42, CoverColor.Blue),
        Artist("tame-impala", "Tame Impala", 4, 28, CoverColor.Gold),
        Artist("m83", "M83", 6, 36, CoverColor.Ember),
        Artist("daft-punk", "Daft Punk", 5, 31, CoverColor.Violet),
        Artist("bonobo", "Bonobo", 8, 48, CoverColor.Pine),
    )

    val playlists = listOf(
        Playlist("late-night", "Late Night Drive", 42, CoverColor.Ember),
        Playlist("focus", "Focus / Deep Work", 88, CoverColor.Pine),
        Playlist("throwbacks", "Throwbacks", 120, CoverColor.Violet),
        Playlist("rainy", "Rainy Sunday", 34, CoverColor.Blue),
        Playlist("liked", "Liked Songs", 256, CoverColor.Moss),
    )
}
