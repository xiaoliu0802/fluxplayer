package com.fluxplayer.app

data class Album(
    val id: String,
    val name: String,
    val artist: String,
    val count: Int,
    val coverId: String?,
    val demoRes: Int? = null,
)

data class Playlist(
    val id: String,
    val name: String,
    val count: Int,
    val coverId: String?,
    val demoRes: Int? = null,
)

data class Artist(
    val id: String,
    val name: String,
    val count: Int,
    val coverId: String?,
    val demoRes: Int? = null,
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Int,
    val coverId: String?,
    val albumId: String?,
    val demoRes: Int? = null,
    val suffix: String = "",
)

/** 流派：直接取服务器分类好的数据。 */
data class Genre(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
)
